package com.sakinah.app.data.quran

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import com.sakinah.app.domain.model.AudioRepeatMode
import com.sakinah.app.domain.model.QuranAyah
import com.sakinah.app.domain.model.QuranCorpus
import com.sakinah.app.domain.model.QuranReciter
import com.sakinah.app.domain.model.QuranReciterCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class QuranAudioState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentAyah: QuranAyah? = null,
    val reciter: QuranReciter = QuranReciterCatalog.byId(QuranReciterCatalog.DEFAULT_ID),
    val speed: Float = 1.0f,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    val hasError: Boolean = false
)

/**
 * Gapless streaming + automatic on-disk LRU cached Quran ayah-by-ayah audio controller.
 * - Pre-prepares and chains the upcoming ayah via `MediaPlayer.setNextMediaPlayer()` so ayah
 *   transitions flow continuously with zero stop/start gaps and zero buffering flicker.
 * - Deduplicates concurrent downloads and prefetches the next 4 ayahs in parallel on `Dispatchers.IO`.
 * - Automatically caches played ayahs under `cacheDir/quran_audio/` (150 MB cap) for offline replay.
 * - Holds Android AudioFocus continuously across transitions and pauses cleanly on calls / Athan.
 */
class QuranAudioPlayer(
    context: Context,
    private val corpus: QuranCorpus,
    initialReciter: QuranReciter,
    initialSpeed: Float
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cacheRoot = File(appContext.cacheDir, "quran_audio").apply { mkdirs() }
    private val offlineRoot = File(appContext.filesDir, "quran_audio_offline")
    private val downloadsSinceTrim = java.util.concurrent.atomic.AtomicInteger(0)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        QuranAudioState(
            reciter = initialReciter,
            speed = initialSpeed.coerceIn(0.75f, 1.5f)
        )
    )
    val state: StateFlow<QuranAudioState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var nextMediaPlayer: MediaPlayer? = null
    private var nextPreparedAyah: QuranAyah? = null
    private var playGeneration: Int = 0

    private var playJob: Job? = null
    private var nextPrepareJob: Job? = null
    private var prefetchJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus: Boolean = false

    private val inFlightDownloads = ConcurrentHashMap<String, Deferred<File?>>()

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            }
        }
    }

    fun syncPreferences(reciter: QuranReciter, speed: Float) {
        val clampedSpeed = speed.coerceIn(0.75f, 1.5f)
        val prev = _state.value
        if (prev.reciter.id == reciter.id && prev.speed == clampedSpeed) return
        _state.update { it.copy(reciter = reciter, speed = clampedSpeed) }
        if (prev.speed != clampedSpeed) {
            applySpeedToActivePlayer(clampedSpeed)
        }
        if (prev.reciter.id != reciter.id && prev.isActive && prev.currentAyah != null) {
            playAyah(prev.currentAyah)
        }
    }

    fun playSurah(surahNumber: Int) {
        val firstAyah = corpus.ayahsForSurah(surahNumber).firstOrNull() ?: return
        playAyah(firstAyah)
    }

    fun playAyah(ayah: QuranAyah) {
        playAyahInternal(ayah, seamlessTransition = false)
    }

    private fun playAyahInternal(ayah: QuranAyah, seamlessTransition: Boolean) {
        playJob?.cancel()
        nextPrepareJob?.cancel()
        val gen = ++playGeneration
        releasePlayersOnly()

        val reciter = _state.value.reciter
        val existingCached = peekCachedAyahFile(reciter, ayah.surahNumber, ayah.numberInSurah)
        _state.update {
            it.copy(
                isActive = true,
                isPlaying = seamlessTransition || existingCached != null,
                isBuffering = !seamlessTransition && existingCached == null,
                currentAyah = ayah,
                hasError = false
            )
        }

        playJob = scope.launch {
            // Only show a spinner during a seamless fallback if network download takes > 300ms
            val slowBufferHintJob = if (seamlessTransition && existingCached == null) {
                launch {
                    delay(300)
                    if (gen == playGeneration) {
                        _state.update { it.copy(isBuffering = true) }
                    }
                }
            } else null

            val file = existingCached ?: resolveOrDownloadAyah(reciter, ayah.surahNumber, ayah.numberInSurah)
            slowBufferHintJob?.cancel()

            if (gen != playGeneration) return@launch
            if (file == null) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        hasError = true
                    )
                }
                return@launch
            }
            startMediaPlayer(file, ayah, gen)
            prefetchUpcoming(reciter, ayah)
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        val mp = mediaPlayer
        if (current.isPlaying && mp != null) {
            pauseInternal()
        } else if (mp != null && !current.isBuffering) {
            ensureAudioFocus()
            runCatching {
                applySpeedToActivePlayer(current.speed)
                mp.start()
                _state.update { it.copy(isPlaying = true, hasError = false) }
            }.onFailure {
                current.currentAyah?.let(::playAyah)
            }
        } else {
            val target = current.currentAyah ?: corpus.ayahsForSurah(1).firstOrNull()
            if (target != null) playAyah(target)
        }
    }

    fun nextAyah() {
        val current = _state.value.currentAyah ?: return
        val next = findNextAyah(current) ?: run {
            stop()
            return
        }
        playAyah(next)
    }

    fun previousAyah() {
        val current = _state.value.currentAyah ?: return
        val prev = findPreviousAyah(current) ?: current
        playAyah(prev)
    }

    fun cycleRepeatMode(): AudioRepeatMode {
        val nextMode = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.AYAH
            AudioRepeatMode.AYAH -> AudioRepeatMode.PAGE
            AudioRepeatMode.PAGE -> AudioRepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = nextMode) }

        val mp = mediaPlayer
        val cur = _state.value.currentAyah
        if (mp != null && cur != null) {
            runCatching { mp.isLooping = (nextMode == AudioRepeatMode.AYAH) }
            clearNextPlayerOnly()
            if (nextMode != AudioRepeatMode.AYAH) {
                prepareAndChainNextPlayer(_state.value.reciter, cur, playGeneration)
            }
        }
        return nextMode
    }

    fun nextSpeedValue(): Float {
        val current = _state.value.speed
        val next = when {
            current < 0.9f -> 1.0f
            current < 1.15f -> 1.25f
            current < 1.4f -> 1.5f
            else -> 0.75f
        }
        _state.update { it.copy(speed = next) }
        applySpeedToActivePlayer(next)
        return next
    }

    fun stop() {
        playJob?.cancel()
        nextPrepareJob?.cancel()
        prefetchJob?.cancel()
        playGeneration++
        releasePlayersOnly()
        abandonAudioFocus()
        _state.update {
            it.copy(
                isActive = false,
                isPlaying = false,
                isBuffering = false,
                currentAyah = null,
                hasError = false
            )
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun pauseInternal() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
    }

    private fun startMediaPlayer(file: File, ayah: QuranAyah, gen: Int) {
        releasePlayersOnly()
        ensureAudioFocus()
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(audioAttributes)
            mp.setDataSource(file.absolutePath)
            mp.isLooping = (_state.value.repeatMode == AudioRepeatMode.AYAH)
            mp.setOnPreparedListener { prepared ->
                if (gen != playGeneration || mediaPlayer !== prepared) {
                    runCatching { prepared.release() }
                    return@setOnPreparedListener
                }
                runCatching {
                    val speed = _state.value.speed
                    if (speed != 1.0f) {
                        prepared.playbackParams = PlaybackParams().setSpeed(speed)
                    }
                }
                runCatching { prepared.start() }
                    .onSuccess {
                        _state.update {
                            it.copy(
                                isActive = true,
                                isPlaying = true,
                                isBuffering = false,
                                currentAyah = ayah,
                                hasError = false
                            )
                        }
                        if (_state.value.repeatMode != AudioRepeatMode.AYAH) {
                            prepareAndChainNextPlayer(_state.value.reciter, ayah, gen)
                        }
                    }
                    .onFailure {
                        releasePlayersOnly()
                        _state.update { it.copy(isPlaying = false, isBuffering = false, hasError = true) }
                    }
            }
            attachPlayerListeners(mp, ayah, gen)
            mp.prepareAsync()
        }.onFailure {
            releasePlayersOnly()
            _state.update { it.copy(isPlaying = false, isBuffering = false, hasError = true) }
        }
    }

    private fun attachPlayerListeners(mp: MediaPlayer, ayah: QuranAyah, gen: Int) {
        mp.setOnCompletionListener { finished ->
            if (gen != playGeneration || mediaPlayer !== finished) return@setOnCompletionListener
            handleAyahCompleted(finished, ayah, gen)
        }
        mp.setOnErrorListener { failed, _, _ ->
            if (gen != playGeneration || mediaPlayer !== failed) return@setOnErrorListener true
            _state.update { it.copy(isPlaying = false, isBuffering = false, hasError = true) }
            true
        }
    }

    private fun prepareAndChainNextPlayer(reciter: QuranReciter, currentAyah: QuranAyah, gen: Int) {
        nextPrepareJob?.cancel()
        clearNextPlayerOnly()
        val mode = _state.value.repeatMode
        if (mode == AudioRepeatMode.AYAH) return
        val upcoming = resolveNextAyahForMode(currentAyah, mode) ?: return

        nextPrepareJob = scope.launch {
            val nextFile = resolveOrDownloadAyah(reciter, upcoming.surahNumber, upcoming.numberInSurah)
                ?: return@launch
            if (gen != playGeneration || mediaPlayer == null) return@launch

            val preparedNext = withContext(Dispatchers.IO) {
                runCatching {
                    MediaPlayer().apply {
                        setAudioAttributes(audioAttributes)
                        setDataSource(nextFile.absolutePath)
                        prepare()
                    }
                }.getOrNull()
            } ?: return@launch

            if (gen != playGeneration || mediaPlayer == null || _state.value.repeatMode == AudioRepeatMode.AYAH) {
                runCatching { preparedNext.release() }
                return@launch
            }

            val chained = runCatching {
                mediaPlayer?.setNextMediaPlayer(preparedNext)
                true
            }.getOrDefault(false)

            if (chained) {
                nextMediaPlayer = preparedNext
                nextPreparedAyah = upcoming
            } else {
                runCatching { preparedNext.release() }
            }
        }
    }

    private fun handleAyahCompleted(finished: MediaPlayer, completed: QuranAyah, gen: Int) {
        val promoted = nextMediaPlayer
        val promotedAyah = nextPreparedAyah
        if (promoted != null && promotedAyah != null) {
            // Gapless hardware handoff: Android has already seamlessly started `promoted`
            nextMediaPlayer = null
            nextPreparedAyah = null
            mediaPlayer = promoted
            runCatching { finished.release() }

            val mode = _state.value.repeatMode
            runCatching { promoted.isLooping = (mode == AudioRepeatMode.AYAH) }
            val speed = _state.value.speed
            if (speed != 1.0f) {
                applySpeedToActivePlayer(speed)
            }
            attachPlayerListeners(promoted, promotedAyah, gen)

            _state.update {
                it.copy(
                    isActive = true,
                    isPlaying = true,
                    isBuffering = false,
                    currentAyah = promotedAyah,
                    hasError = false
                )
            }

            val reciter = _state.value.reciter
            if (mode != AudioRepeatMode.AYAH) {
                prepareAndChainNextPlayer(reciter, promotedAyah, gen)
            }
            prefetchUpcoming(reciter, promotedAyah)
            return
        }

        // Fallback if the next ayah wasn't pre-prepared yet (e.g., slow network right after jump)
        val upcoming = resolveNextAyahForMode(completed, _state.value.repeatMode)
        if (upcoming != null) {
            playAyahInternal(upcoming, seamlessTransition = true)
        } else {
            _state.update { it.copy(isPlaying = false, isBuffering = false) }
        }
    }

    private fun resolveNextAyahForMode(current: QuranAyah, mode: AudioRepeatMode): QuranAyah? = when (mode) {
        AudioRepeatMode.AYAH -> current
        AudioRepeatMode.PAGE -> {
            val next = findNextAyah(current)
            if (next != null && next.page == current.page) next
            else corpus.ayahsForPage(current.page).firstOrNull()
        }
        AudioRepeatMode.OFF -> findNextAyah(current)
    }

    private fun applySpeedToActivePlayer(speed: Float) {
        val mp = mediaPlayer ?: return
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = PlaybackParams().setSpeed(speed)
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    private fun findNextAyah(current: QuranAyah): QuranAyah? {
        val surahAyahs = corpus.ayahsForSurah(current.surahNumber)
        val nextInSurah = surahAyahs.firstOrNull { it.numberInSurah == current.numberInSurah + 1 }
        if (nextInSurah != null) return nextInSurah
        if (current.surahNumber < 114) {
            return corpus.ayahsForSurah(current.surahNumber + 1).firstOrNull()
        }
        return null
    }

    private fun findPreviousAyah(current: QuranAyah): QuranAyah? {
        if (current.numberInSurah > 1) {
            return corpus.ayahsForSurah(current.surahNumber)
                .firstOrNull { it.numberInSurah == current.numberInSurah - 1 }
        }
        if (current.surahNumber > 1) {
            return corpus.ayahsForSurah(current.surahNumber - 1).lastOrNull()
        }
        return null
    }

    private fun prefetchUpcoming(reciter: QuranReciter, current: QuranAyah) {
        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            val upcomingList = ArrayList<QuranAyah>(4)
            var cursor: QuranAyah? = current
            repeat(4) {
                cursor = cursor?.let(::findNextAyah)
                cursor?.let { upcomingList.add(it) }
            }
            for (target in upcomingList) {
                launch(Dispatchers.IO) {
                    resolveOrDownloadAyah(reciter, target.surahNumber, target.numberInSurah)
                }
            }
        }
    }

    private fun peekCachedAyahFile(reciter: QuranReciter, surah: Int, ayah: Int): File? {
        val reciterDir = File(cacheRoot, reciter.id)
        val fileName = "${surah.toString().padStart(3, '0')}${ayah.toString().padStart(3, '0')}.mp3"
        val target = File(reciterDir, fileName)
        return if (target.exists() && target.length() > 1024L) {
            target.setLastModified(System.currentTimeMillis())
            target
        } else {
            null
        }
    }

    private suspend fun resolveOrDownloadAyah(reciter: QuranReciter, surah: Int, ayah: Int): File? {
        peekCachedAyahFile(reciter, surah, ayah)?.let { return it }
        val key = "${reciter.id}:$surah:$ayah"
        val deferred = inFlightDownloads.computeIfAbsent(key) {
            scope.async(Dispatchers.IO) {
                try {
                    downloadAyahSync(reciter, surah, ayah)
                } finally {
                    inFlightDownloads.remove(key)
                }
            }
        }
        return deferred.await()
    }

    private fun downloadAyahSync(reciter: QuranReciter, surah: Int, ayah: Int): File? {
        val fileName = "${surah.toString().padStart(3, '0')}${ayah.toString().padStart(3, '0')}.mp3"
        // 1. Check permanent user-downloaded offline reciter library first (never evicted by LRU)
        val offlineTarget = File(File(offlineRoot, reciter.id), fileName)
        if (offlineTarget.exists() && offlineTarget.length() > 1024L) {
            return offlineTarget
        }

        // 2. Check automatic streaming LRU cache
        val reciterDir = File(cacheRoot, reciter.id).apply { mkdirs() }
        val target = File(reciterDir, fileName)
        if (target.exists() && target.length() > 1024L) {
            target.setLastModified(System.currentTimeMillis())
            return target
        }

        val tmp = File(reciterDir, "$fileName.${System.nanoTime()}.tmp")
        return runCatching {
            val url = URL(reciter.ayahAudioUrl(surah, ayah))
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SakinahAndroid/1.0")
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        input.copyTo(output)
                    }
                }
            } finally {
                conn.disconnect()
            }
            if (tmp.length() <= 1024L) {
                tmp.delete()
                return null
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            if (downloadsSinceTrim.incrementAndGet() % 15 == 0) {
                trimCacheIfNeeded()
            }
            target
        }.getOrElse {
            tmp.delete()
            null
        }
    }

    private fun trimCacheIfNeeded() {
        runCatching {
            val allFiles = cacheRoot.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".mp3") }
                .toList()
            var totalBytes = allFiles.sumOf { it.length() }
            if (totalBytes <= MAX_CACHE_BYTES) return
            val oldestFirst = allFiles.sortedBy { it.lastModified() }
            for (file in oldestFirst) {
                if (totalBytes <= TARGET_CACHE_BYTES) break
                val size = file.length()
                if (file.delete()) {
                    totalBytes -= size
                }
            }
        }
    }

    private fun ensureAudioFocus() {
        if (hasAudioFocus) return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        runCatching {
            val res = audioManager.requestAudioFocus(req)
            hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        }
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
        hasAudioFocus = false
    }

    private fun clearNextPlayerOnly() {
        val nextMp = nextMediaPlayer
        nextMediaPlayer = null
        nextPreparedAyah = null
        runCatching { mediaPlayer?.setNextMediaPlayer(null) }
        if (nextMp != null) {
            runCatching { nextMp.reset() }
            runCatching { nextMp.release() }
        }
    }

    private fun releasePlayersOnly() {
        val nextMp = nextMediaPlayer
        nextMediaPlayer = null
        nextPreparedAyah = null
        if (nextMp != null) {
            runCatching { nextMp.reset() }
            runCatching { nextMp.release() }
        }
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setNextMediaPlayer(null) }
            runCatching { mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    companion object {
        private const val MAX_CACHE_BYTES = 150L * 1024L * 1024L // 150 MB automatic LRU audio cache
        private const val TARGET_CACHE_BYTES = 110L * 1024L * 1024L
    }
}
