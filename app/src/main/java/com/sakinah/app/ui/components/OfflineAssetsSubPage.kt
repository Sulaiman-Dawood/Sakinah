package com.sakinah.app.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.data.quran.MushafFontCache
import com.sakinah.app.data.quran.QuranRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.QuranReciter
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.RecitationStyle
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.SakinahLocalization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val TOTAL_QURAN_AYAHS = 6236

private data class ReciterStorageInfo(
    val downloadedAyahs: Int = 0,
    val bytes: Long = 0L
)

private data class OfflineStorageSnapshot(
    val mushafPagesAvailable: Int = 8,
    val mushafBytes: Long = 0L,
    val tafsirDownloaded: Set<TafsirBook> = emptySet(),
    val tafsirBytesByBook: Map<TafsirBook, Long> = emptyMap(),
    val reciterStats: Map<String, ReciterStorageInfo> = emptyMap(),
    val audioCacheBytes: Long = 0L
) {
    val totalTafsirBytes: Long
        get() = tafsirBytesByBook.values.sum()

    val totalReciterOfflineBytes: Long
        get() = reciterStats.values.sumOf { it.bytes }
}

private fun estimatedReciterSizeMb(reciter: QuranReciter): Double {
    val folder = reciter.everyAyahFolder.lowercase(Locale.US)
    val base = when {
        folder.contains("192kbps") -> 1100.0
        folder.contains("128kbps") -> 750.0
        folder.contains("64kbps") -> 400.0
        folder.contains("48kbps") -> 300.0
        folder.contains("40kbps") -> 260.0
        folder.contains("32kbps") -> 210.0
        else -> 400.0
    }
    return if (reciter.style == RecitationStyle.MUJAWWAD) (base * 1.2) else base
}

private suspend fun scanOfflineStorage(context: Context): OfflineStorageSnapshot = withContext(Dispatchers.IO) {
    val app = context.applicationContext
    val mushafPages = MushafFontCache.countAvailablePages(app)
    val mushafBytes = MushafFontCache.downloadedBytes(app)

    val tafsirDir = File(app.cacheDir, "sakinah_tafsir_cache")
    val tafsirFiles = tafsirDir.listFiles().orEmpty()
    val tafsirBytesMap = mutableMapOf<TafsirBook, Long>()
    for (book in TafsirBook.entries) {
        val arPrefix = "${book.id}_ar_"
        val enPrefix = "${book.id}_en_"
        val flagName = "${book.id}_offline_complete.flag"
        var bytes = 0L
        tafsirFiles.forEach { f ->
            if (!f.isFile) return@forEach
            val n = f.name
            if (n.startsWith(arPrefix) ||
                n.startsWith(enPrefix) ||
                n == flagName ||
                (book == TafsirBook.MUYASSAR && n.startsWith("ar_muyassar_")) ||
                (book == TafsirBook.MUKHTASAR && n.startsWith("en_mokhtasar_"))
            ) {
                bytes += f.length()
            }
        }
        tafsirBytesMap[book] = bytes
    }
    val tafsirDownloaded = TafsirBook.entries.filter { isTafsirBookDownloadedOffline(app, it) }.toSet()

    val offlineAudioRoot = File(app.filesDir, "quran_audio_offline")
    val reciterStats = buildMap {
        for (reciter in QuranReciterCatalog.reciters) {
            val dir = File(offlineAudioRoot, reciter.id)
            if (dir.exists()) {
                var count = 0
                var bytes = 0L
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".mp3") && f.length() > 1024L) {
                        count += 1
                        bytes += f.length()
                    }
                }
                if (count > 0 || bytes > 0L) {
                    put(reciter.id, ReciterStorageInfo(count, bytes))
                }
            }
        }
    }

    val audioDir = File(app.cacheDir, "quran_audio")
    val audioBytes = audioDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    OfflineStorageSnapshot(
        mushafPagesAvailable = mushafPages,
        mushafBytes = mushafBytes,
        tafsirDownloaded = tafsirDownloaded,
        tafsirBytesByBook = tafsirBytesMap,
        reciterStats = reciterStats,
        audioCacheBytes = audioBytes
    )
}

private suspend fun downloadReciterOffline(
    context: Context,
    reciter: QuranReciter,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val corpus = QuranRepository.preload(context.applicationContext)
        val reciterDir = File(File(context.applicationContext.filesDir, "quran_audio_offline"), reciter.id)
            .apply { mkdirs() }
        val allAyahs = corpus.surahs.flatMap { surah ->
            (1..surah.ayahCount).map { ayahNum -> surah.number to ayahNum }
        }
        val missing = allAyahs.filter { (s, a) ->
            val fileName = "${s.toString().padStart(3, '0')}${a.toString().padStart(3, '0')}.mp3"
            val f = File(reciterDir, fileName)
            !(f.exists() && f.length() > 1024L)
        }
        var done = allAyahs.size - missing.size
        onProgress((done.toFloat() / allAyahs.size.coerceAtLeast(1)).coerceIn(0f, 1f))

        for (batch in missing.chunked(6)) {
            if (!isActive) return@runCatching false
            coroutineScope {
                batch.map { (s, a) ->
                    async(Dispatchers.IO) {
                        val fileName = "${s.toString().padStart(3, '0')}${a.toString().padStart(3, '0')}.mp3"
                        val target = File(reciterDir, fileName)
                        val tmp = File(reciterDir, "$fileName.tmp")
                        runCatching {
                            val conn = (URL(reciter.ayahAudioUrl(s, a)).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 10_000
                                readTimeout = 15_000
                                instanceFollowRedirects = true
                                setRequestProperty("User-Agent", "Sakinah-Android/0.0.2")
                            }
                            try {
                                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                                    conn.inputStream.use { input ->
                                        FileOutputStream(tmp).use { output -> input.copyTo(output) }
                                    }
                                    if (tmp.length() > 1024L) {
                                        if (target.exists()) target.delete()
                                        tmp.renameTo(target)
                                    } else {
                                        tmp.delete()
                                    }
                                }
                            } finally {
                                conn.disconnect()
                            }
                        }.onFailure { tmp.delete() }
                    }
                }.awaitAll()
            }
            done += batch.size
            onProgress((done.toFloat() / allAyahs.size.coerceAtLeast(1)).coerceIn(0f, 1f))
        }
        true
    }.getOrDefault(false)
}

internal suspend fun downloadArabicTafsirAll(
    context: Context,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        onProgress(0.08f)
        val conn = (URL("https://api.alquran.cloud/v1/quran/ar.muyassar").openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("User-Agent", "Sakinah-Android/0.0.2")
        }
        val raw = try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching false
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
        onProgress(0.45f)
        val surahs = JSONObject(raw).optJSONObject("data")?.optJSONArray("surahs") ?: return@runCatching false
        val cacheDir = File(context.applicationContext.cacheDir, "sakinah_tafsir_cache").apply { mkdirs() }
        val total = surahs.length().coerceAtLeast(1)
        for (i in 0 until surahs.length()) {
            if (!isActive) return@runCatching false
            val surah = surahs.optJSONObject(i) ?: continue
            val sNum = surah.optInt("number", 0)
            val ayahs = surah.optJSONArray("ayahs") ?: continue
            for (j in 0 until ayahs.length()) {
                val ayah = ayahs.optJSONObject(j) ?: continue
                val aNum = ayah.optInt("numberInSurah", 0)
                val txt = ayah.optString("text").trim()
                if (sNum > 0 && aNum > 0 && txt.isNotEmpty()) {
                    File(cacheDir, "ar_muyassar_${sNum}_${aNum}.txt").writeText(txt, Charsets.UTF_8)
                }
            }
            onProgress(0.45f + 0.55f * ((i + 1).toFloat() / total))
        }
        true
    }.getOrDefault(false)
}

internal suspend fun downloadEnglishTafsirAll(
    context: Context,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val cacheDir = File(context.applicationContext.cacheDir, "sakinah_tafsir_cache").apply { mkdirs() }
        var okSurahs = 0
        for (sNum in 1..114) {
            if (!isActive) return@runCatching false
            val conn = (URL("https://quranenc.com/api/v1/translation/sura/english_mokhtasar/$sNum").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", "Sakinah-Android/0.0.2")
            }
            val raw = try {
                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else null
            } finally {
                conn.disconnect()
            }
            if (raw != null) {
                val arr = JSONObject(raw).optJSONArray("result")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val aNum = item.optString("aya").toIntOrNull() ?: continue
                        val txt = item.optString("translation").trim()
                        if (txt.isNotEmpty()) {
                            File(cacheDir, "en_mokhtasar_${sNum}_${aNum}.txt").writeText(txt, Charsets.UTF_8)
                        }
                    }
                    okSurahs += 1
                }
            }
            onProgress(sNum / 114f)
        }
        okSurahs >= 100
    }.getOrDefault(false)
}

private fun cleanOfflineTafsirText(raw: String): String =
    raw.replace(Regex("(?i)<\\s*br\\s*/?>"), "\n")
        .replace(Regex("(?i)</\\s*(p|div|li|h[1-6]|blockquote)\\s*>"), "\n\n")
        .replace(Regex("(?i)<\\s*(p|div|li|h[1-6]|blockquote)[^>]*>"), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t\\r]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

internal fun isTafsirBookDownloadedOffline(context: Context, book: TafsirBook): Boolean {
    val cacheDir = File(context.applicationContext.cacheDir, "sakinah_tafsir_cache")
    if (File(cacheDir, "${book.id}_offline_complete.flag").exists()) return true
    val files = cacheDir.listFiles().orEmpty()
    val arPrefix = "${book.id}_ar_"
    val arCount = files.count { f ->
        f.name.startsWith(arPrefix) || (book == TafsirBook.MUYASSAR && f.name.startsWith("ar_muyassar_"))
    }
    if (arCount < 5500) return false
    if (book.englishSlug != null) {
        val enPrefix = "${book.id}_en_"
        val enCount = files.count { f ->
            f.name.startsWith(enPrefix) || (book == TafsirBook.MUKHTASAR && f.name.startsWith("en_mokhtasar_"))
        }
        if (enCount < 5000) return false
    }
    return true
}

private suspend fun downloadTafsirEditionFromCdn(
    cacheDir: File,
    slug: String,
    filePrefix: String,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        var okSurahs = 0
        var processed = 0
        for (batch in (1..114).chunked(6)) {
            if (!isActive) return@runCatching false
            val batchResults = coroutineScope {
                batch.map { sNum ->
                    async(Dispatchers.IO) {
                        val urls = listOf(
                            "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$sNum.json",
                            "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/$slug/$sNum.json"
                        )
                        for (endpoint in urls) {
                            val raw = runCatching {
                                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 10_000
                                    readTimeout = 15_000
                                    setRequestProperty("Accept", "application/json")
                                    setRequestProperty("User-Agent", "SakinahAndroid/1.0")
                                }
                                try {
                                    if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                                        conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                    } else null
                                } finally {
                                    conn.disconnect()
                                }
                            }.getOrNull()
                            if (raw != null) {
                                val ayahs = runCatching { JSONObject(raw).optJSONArray("ayahs") }.getOrNull()
                                if (ayahs != null && ayahs.length() > 0) {
                                    for (i in 0 until ayahs.length()) {
                                        val item = ayahs.optJSONObject(i) ?: continue
                                        val aNum = item.optInt("ayah", 0)
                                        val txt = cleanOfflineTafsirText(item.optString("text", ""))
                                        if (aNum > 0 && txt.isNotEmpty()) {
                                            File(cacheDir, "${filePrefix}_${sNum}_${aNum}.txt")
                                                .writeText(txt, Charsets.UTF_8)
                                        }
                                    }
                                    return@async true
                                }
                            }
                        }
                        false
                    }
                }.awaitAll()
            }
            okSurahs += batchResults.count { it }
            processed += batch.size
            onProgress((processed / 114f).coerceIn(0f, 1f))
        }
        okSurahs >= 100
    }.getOrDefault(false)
}

/**
 * Downloads a [TafsirBook] for offline use, automatically fetching both its Arabic and English
 * editions when available so switching app languages works seamlessly without separate downloads.
 */
internal suspend fun downloadTafsirBookAll(
    context: Context,
    book: TafsirBook,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    val cacheDir = File(context.applicationContext.cacheDir, "sakinah_tafsir_cache").apply { mkdirs() }
    val enSlug = book.englishSlug
    val hasEnglish = enSlug != null

    val arOk = downloadTafsirEditionFromCdn(
        cacheDir = cacheDir,
        slug = book.arabicSlug,
        filePrefix = "${book.id}_ar"
    ) { p -> onProgress(if (hasEnglish) p * 0.5f else p) } ||
        (book == TafsirBook.MUYASSAR && downloadArabicTafsirAll(context) { p ->
            onProgress(if (hasEnglish) p * 0.5f else p)
        })

    if (!arOk || !isActive) return@withContext false

    val enOk = if (enSlug != null) {
        downloadTafsirEditionFromCdn(
            cacheDir = cacheDir,
            slug = enSlug,
            filePrefix = "${book.id}_en"
        ) { p -> onProgress(0.5f + p * 0.5f) } ||
            (book == TafsirBook.MUKHTASAR && downloadEnglishTafsirAll(context) { p ->
                onProgress(0.5f + p * 0.5f)
            })
    } else {
        true
    }

    if (enOk) {
        runCatching { File(cacheDir, "${book.id}_offline_complete.flag").writeText("1") }
    }
    enOk
}

@Composable
internal fun OfflineAssetsSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    fun fmtMb(mb: Double): String = dig(
        if (mb >= 100.0) String.format(Locale.US, "%.0f MB", mb)
        else String.format(Locale.US, "%.1f MB", mb)
    )
    fun bytesToMb(bytes: Long): Double = bytes / (1024.0 * 1024.0)

    var snapshot by remember { mutableStateOf(OfflineStorageSnapshot()) }
    var refreshKey by remember { mutableIntStateOf(0) }

    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        snapshot = scanOfflineStorage(context)
    }

    fun startMushafFontDownload() {
        if (activeDownloadId != null) return
        activeDownloadId = "mushaf_fonts"
        downloadProgress = snapshot.mushafPagesAvailable / 604f
        statusBanner = null
        activeJob = scope.launch {
            val missing = withContext(Dispatchers.IO) {
                (1..604).filter { !MushafFontCache.isPageAvailableOffline(context, it) }
            }
            var completed = 604 - missing.size
            for (batch in missing.chunked(6)) {
                if (!isActive) break
                coroutineScope {
                    batch.map { page ->
                        async(Dispatchers.IO) {
                            MushafFontCache.loadOrDownload(context, page) != null
                        }
                    }.awaitAll()
                }
                completed += batch.size
                downloadProgress = (completed / 604f).coerceIn(0f, 1f)
            }
            activeDownloadId = null
            activeJob = null
            refreshKey += 1
        }
    }

    fun startTafsirBookDownload(book: TafsirBook) {
        if (activeDownloadId != null) return
        activeDownloadId = "tafsir_${book.id}"
        downloadProgress = 0.02f
        statusBanner = null
        activeJob = scope.launch {
            val ok = downloadTafsirBookAll(context, book) { p -> downloadProgress = p }
            activeDownloadId = null
            activeJob = null
            if (!ok) {
                statusBanner = if (isAr) "تعذّر تنزيل التفسير، تحقق من الاتصال بالإنترنت" else "Download failed, check your connection"
            }
            refreshKey += 1
        }
    }

    fun startReciterDownload(reciter: QuranReciter) {
        if (activeDownloadId != null) return
        val id = "reciter_${reciter.id}"
        activeDownloadId = id
        val already = snapshot.reciterStats[reciter.id]?.downloadedAyahs ?: 0
        downloadProgress = (already / TOTAL_QURAN_AYAHS.toFloat()).coerceIn(0.01f, 1f)
        statusBanner = null
        activeJob = scope.launch {
            val ok = downloadReciterOffline(context, reciter) { p -> downloadProgress = p }
            activeDownloadId = null
            activeJob = null
            if (!ok && isActive) {
                statusBanner = if (isAr) "توقف التنزيل، يمكنك الاستئناف في أي وقت" else "Download paused, you can resume anytime"
            }
            refreshKey += 1
        }
    }

    fun cancelDownload() {
        activeJob?.cancel()
        activeJob = null
        activeDownloadId = null
        refreshKey += 1
    }

    val totalDownloadedMb = bytesToMb(
        snapshot.mushafBytes +
            snapshot.totalTafsirBytes +
            snapshot.totalReciterOfflineBytes +
            snapshot.audioCacheBytes
    )
    var reciterSearchQuery by remember { mutableStateOf("") }
    val filteredReciters = remember(reciterSearchQuery) {
        val q = reciterSearchQuery.trim()
        if (q.isEmpty()) {
            QuranReciterCatalog.reciters
        } else {
            val qLower = q.lowercase()
            val qAr = com.sakinah.app.domain.model.QuranTextNormalizer.normalizeArabic(q)
            QuranReciterCatalog.reciters.filter { r ->
                r.englishName.lowercase().contains(qLower) ||
                    com.sakinah.app.domain.model.QuranTextNormalizer.normalizeArabic(r.arabicName).contains(qAr)
            }
        }
    }

    SettingsSubPageScaffold(
        title = if (isAr) "تنزيل الموارد" else "Offline Assets",
        subtitle = if (isAr) {
            "المساحة المستخدمة: ${fmtMb(totalDownloadedMb)}"
        } else {
            "Downloaded storage: ${fmtMb(totalDownloadedMb)}"
        },
        onBack = onBack
    ) {
        if (statusBanner != null) {
            item(key = "assets_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        color = DimensionTokens.SnowWhite,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // 1. Mushaf Fonts & Tafsir
        item(key = "assets_mushaf_tafsir") {
            SettingsGroupCard(
                title = if (isAr) "المصحف والتفسير" else "Mushaf & Tafsir",
                isRaining = isRaining
            ) {
                val mushafDone = snapshot.mushafPagesAvailable >= 604
                    AssetDownloadRow(
                        title = if (isAr) "خطوط المصحف" else "Mushaf Fonts",
                        subtitle = if (mushafDone) {
                            if (isAr) "مكتمل · ${fmtMb(bytesToMb(snapshot.mushafBytes))}" else "Downloaded · ${fmtMb(bytesToMb(snapshot.mushafBytes))}"
                        } else {
                            if (isAr) {
                                "${dig("${snapshot.mushafPagesAvailable} / 604")} صفحة"
                            } else {
                                "${snapshot.mushafPagesAvailable} / 604 pages"
                            }
                        },
                        sizeBadge = fmtMb(52.0),
                        isDownloaded = mushafDone,
                        isDownloading = activeDownloadId == "mushaf_fonts",
                        progress = if (activeDownloadId == "mushaf_fonts") downloadProgress else 0f,
                        anyDownloading = activeDownloadId != null,
                        isAr = isAr,
                        onDownload = ::startMushafFontDownload,
                        onCancel = ::cancelDownload,
                        onClear = if (snapshot.mushafBytes > 0L) {
                            {
                                scope.launch(Dispatchers.IO) {
                                    MushafFontCache.clearDownloadedFonts(context)
                                    refreshKey += 1
                                }
                            }
                        } else null
                    )

                    TafsirBook.entries.forEach { book ->
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        val bookDone = snapshot.tafsirDownloaded.contains(book)
                        val bookBytes = snapshot.tafsirBytesByBook[book] ?: 0L
                        val downloadId = "tafsir_${book.id}"
                        AssetDownloadRow(
                            title = book.localizedName(lang),
                            subtitle = if (bookDone) {
                                if (isAr) "مكتمل · ${fmtMb(bytesToMb(bookBytes))}" else "Downloaded · ${fmtMb(bytesToMb(bookBytes))}"
                            } else {
                                book.localizedDescription(lang)
                            },
                            sizeBadge = dig("~${fmtMb(book.estimatedSizeMb)}"),
                            isDownloaded = bookDone,
                            isDownloading = activeDownloadId == downloadId,
                            progress = if (activeDownloadId == downloadId) downloadProgress else 0f,
                            anyDownloading = activeDownloadId != null,
                            isAr = isAr,
                            onDownload = { startTafsirBookDownload(book) },
                            onCancel = ::cancelDownload,
                            onClear = if (bookBytes > 0L) {
                                {
                                    scope.launch(Dispatchers.IO) {
                                        val dir = File(context.applicationContext.cacheDir, "sakinah_tafsir_cache")
                                        val arPrefix = "${book.id}_ar_"
                                        val enPrefix = "${book.id}_en_"
                                        val flagName = "${book.id}_offline_complete.flag"
                                        dir.listFiles()?.forEach { f ->
                                            val n = f.name
                                            if (n.startsWith(arPrefix) ||
                                                n.startsWith(enPrefix) ||
                                                n == flagName ||
                                                (book == TafsirBook.MUYASSAR && n.startsWith("ar_muyassar_")) ||
                                                (book == TafsirBook.MUKHTASAR && n.startsWith("en_mokhtasar_"))
                                            ) {
                                                f.delete()
                                            }
                                        }
                                        refreshKey += 1
                                    }
                                }
                            } else null
                        )
                    }
            }
        }

        // 2. Per-Reciter Offline Downloads
        item(key = "assets_reciters_search") {
            SakinahSearchBar(
                query = reciterSearchQuery,
                onQueryChange = { reciterSearchQuery = it },
                placeholder = if (isAr) "ابحث عن قارئ…" else "Search reciters…"
            )
        }

        item(key = "assets_reciters") {
            SettingsGroupCard(
                title = if (isAr) "تلاوات القرّاء" else "Quran Reciters",
                isRaining = isRaining
            ) {
                if (filteredReciters.isEmpty()) {
                    Text(
                        text = if (isAr) "لا يوجد قارئ مطابق" else "No matching reciters",
                        color = DimensionTokens.Ash,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    filteredReciters.forEachIndexed { idx, reciter ->
                        if (idx > 0) {
                            HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        }
                        val stat = snapshot.reciterStats[reciter.id]
                        val downloadedAyahs = stat?.downloadedAyahs ?: 0
                        val downloadedBytes = stat?.bytes ?: 0L
                        val isComplete = downloadedAyahs >= TOTAL_QURAN_AYAHS
                        val estMb = estimatedReciterSizeMb(reciter)
                        val subtitle = when {
                            isComplete -> if (isAr) {
                                "مكتمل · ${fmtMb(bytesToMb(downloadedBytes))}"
                            } else {
                                "Downloaded · ${fmtMb(bytesToMb(downloadedBytes))}"
                            }
                            downloadedAyahs > 0 -> if (isAr) {
                                "${dig("$downloadedAyahs / $TOTAL_QURAN_AYAHS")} آية · ${fmtMb(bytesToMb(downloadedBytes))}"
                            } else {
                                "$downloadedAyahs / $TOTAL_QURAN_AYAHS ayahs · ${fmtMb(bytesToMb(downloadedBytes))}"
                            }
                            else -> ""
                        }
                        val downloadId = "reciter_${reciter.id}"
                        AssetDownloadRow(
                            title = if (isAr) reciter.arabicName else reciter.englishName,
                            subtitle = subtitle,
                            sizeBadge = "~${fmtMb(estMb)}",
                            isDownloaded = isComplete,
                            isDownloading = activeDownloadId == downloadId,
                            progress = if (activeDownloadId == downloadId) downloadProgress else 0f,
                            anyDownloading = activeDownloadId != null,
                            isAr = isAr,
                            onDownload = { startReciterDownload(reciter) },
                            onCancel = ::cancelDownload,
                            onClear = if (downloadedBytes > 0L) {
                                {
                                    scope.launch(Dispatchers.IO) {
                                        File(File(context.applicationContext.filesDir, "quran_audio_offline"), reciter.id)
                                            .deleteRecursively()
                                        refreshKey += 1
                                    }
                                }
                            } else null
                        )
                    }
                }
            }
        }

        // 3. Streaming Audio Cache
        item(key = "assets_audio_cache") {
            SettingsGroupCard(
                title = if (isAr) "ذاكرة التلاوات المؤقتة" else "Streaming Audio Cache",
                isRaining = isRaining
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "التلاوات المستمع إليها مؤخراً" else "Recently Played Audio Cache",
                                color = DimensionTokens.SnowWhite,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = fmtMb(bytesToMb(snapshot.audioCacheBytes)),
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
                            )
                        }
                        if (snapshot.audioCacheBytes > 0L) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                                    .clickable {
                                        scope.launch(Dispatchers.IO) {
                                            File(context.applicationContext.cacheDir, "quran_audio").deleteRecursively()
                                            refreshKey += 1
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isAr) "مسح" else "Clear",
                                    color = DimensionTokens.Bone,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                }
            }
        }

        // 4. Included Bundled Offline Assets
        item(key = "assets_included") {
            SettingsGroupCard(
                title = if (isAr) "مضمّنة للعمل بدون إنترنت" else "Included Offline",
                isRaining = isRaining
            ) {
                BundledAssetRow(
                        title = if (isAr) "نص القرآن الكريم وتخطيط المصحف" else "Full Quran Text & Mushaf Layout",
                        sizeLabel = fmtMb(1.8),
                        readyLabel = if (isAr) "جاهز" else "Included"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    BundledAssetRow(
                        title = if (isAr) "مكتبة الأذكار والأدعية والرقية" else "Athkar, Dua & Ruqyah Catalog",
                        sizeLabel = fmtMb(0.4),
                        readyLabel = if (isAr) "جاهز" else "Included"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    BundledAssetRow(
                        title = if (isAr) "أصوات الأذان والمؤذنين" else "Adhan & Muezzin Audio Clips",
                        sizeLabel = fmtMb(3.2),
                        readyLabel = if (isAr) "جاهز" else "Included"
                    )
            }
        }
    }
}

@Composable
private fun AssetDownloadRow(
    title: String,
    subtitle: String,
    sizeBadge: String,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    progress: Float,
    anyDownloading: Boolean,
    isAr: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onClear: (() -> Unit)?
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = sizeBadge,
                        color = DimensionTokens.Bone.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = DimensionTokens.Ash,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                isDownloading -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                            .clickable(onClick = onCancel)
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isAr) "إيقاف" else "Stop",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                isDownloaded -> {
                    if (onClear != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                                .clickable(enabled = !anyDownloading, onClick = onClear)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isAr) "مسح" else "Clear",
                                color = DimensionTokens.Bone,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                            .background(if (anyDownloading) Color.White.copy(alpha = 0.06f) else DimensionTokens.SnowWhite)
                            .clickable(enabled = !anyDownloading, onClick = onDownload)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isAr) "تنزيل" else "Download",
                            color = if (anyDownloading) DimensionTokens.Slate else DimensionTokens.Graphite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (isDownloading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(DimensionTokens.SnowWhite)
                )
            }
        }
    }
}

@Composable
private fun BundledAssetRow(
    title: String,
    sizeLabel: String,
    readyLabel: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sizeLabel,
                color = DimensionTokens.Ash,
                fontSize = 11.5.sp
            )
        }
        Text(
            text = readyLabel,
            color = DimensionTokens.Bone.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
