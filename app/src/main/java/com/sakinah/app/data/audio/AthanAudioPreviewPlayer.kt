package com.sakinah.app.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.sakinah.app.R
import com.sakinah.app.domain.model.Muezzin
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerAlertSound

/**
 * Plays real bundled audio recordings from res/raw via Android MediaPlayer:
 * - Sakinah Notification (R.raw.sakinah_notification)
 * - Takbiratayn MP3 clips from each authentic Muezzin
 */
object AthanAudioPreviewPlayer {

    @Volatile
    private var activePlayer: MediaPlayer? = null

    @RawRes
    fun rawResIdForMuezzinTakbir(muezzin: Muezzin): Int = when (muezzin) {
        Muezzin.MAKKAH_ALI_MULLA -> R.raw.takbir_makkah_ali_mulla
        Muezzin.MADINAH_ESSAM_BUKHARI -> R.raw.takbir_madinah_essam_bukhari
        Muezzin.MISHARY_ALAFASY -> R.raw.takbir_mishary_alafasy
        Muezzin.ABDUL_BASIT -> R.raw.takbir_abdul_basit
        Muezzin.MUHAMMAD_RIFAT -> R.raw.takbir_muhammad_rifat
        Muezzin.NASSER_AL_QATAMI -> R.raw.takbir_nasser_al_qatami
        Muezzin.MANSOUR_AL_ZAHRANI -> R.raw.takbir_mansour_al_zahrani
        Muezzin.AL_AQSA -> R.raw.takbir_al_aqsa
    }

    @RawRes
    fun rawResIdFor(tone: NotificationTone, muezzin: Muezzin): Int = when (tone) {
        NotificationTone.SAKINAH_CHIME -> R.raw.sakinah_notification
        NotificationTone.TAKBIR_ONLY -> rawResIdForMuezzinTakbir(muezzin)
    }

    @RawRes
    fun rawResIdForPrayerSound(sound: PrayerAlertSound): Int? = when (sound) {
        PrayerAlertSound.SYSTEM_DEFAULT -> R.raw.sakinah_notification
        PrayerAlertSound.SILENT -> null
        else -> sound.muezzin?.let(::rawResIdForMuezzinTakbir)
    }

    @Synchronized
    fun stop() {
        val player = activePlayer
        activePlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    @Synchronized
    fun playPrayerSoundPreview(
        context: Context,
        sound: PrayerAlertSound,
        onComplete: () -> Unit = {}
    ) {
        stop()
        val resId = rawResIdForPrayerSound(sound) ?: run {
            onComplete()
            return
        }
        val contentType = if (sound == PrayerAlertSound.SYSTEM_DEFAULT) {
            AudioAttributes.CONTENT_TYPE_SONIFICATION
        } else {
            AudioAttributes.CONTENT_TYPE_SPEECH
        }
        playRawResource(context, resId, contentType, onComplete)
    }

    @Synchronized
    fun playPreview(
        context: Context,
        tone: NotificationTone,
        muezzin: Muezzin,
        onComplete: () -> Unit
    ) {
        stop()
        val resId = rawResIdFor(tone, muezzin)
        val contentType = if (tone == NotificationTone.SAKINAH_CHIME) {
            AudioAttributes.CONTENT_TYPE_SONIFICATION
        } else {
            AudioAttributes.CONTENT_TYPE_SPEECH
        }
        playRawResource(context, resId, contentType, onComplete)
    }

    private fun playRawResource(
        context: Context,
        @RawRes resId: Int,
        contentType: Int,
        onComplete: () -> Unit
    ) {
        try {
            val player = MediaPlayer()
            activePlayer = player
            context.resources.openRawResourceFd(resId).use { afd ->
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(contentType)
                        .build()
                )
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            player.setOnCompletionListener { mp ->
                runCatching { mp.release() }
                if (activePlayer === mp) activePlayer = null
                onComplete()
            }
            player.setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                if (activePlayer === mp) activePlayer = null
                onComplete()
                true
            }
            player.prepare()
            player.start()
        } catch (_: Throwable) {
            stop()
            onComplete()
        }
    }
}
