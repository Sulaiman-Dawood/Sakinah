package com.sakinah.app.data.quran

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads and permanently caches official King Fahd Complex QCF V1 Madani Mushaf page fonts (p1.ttf..p604.ttf).
 *
 * Resolution order for any page `p` (1..604):
 * 1. In-memory ConcurrentHashMap (instant, zero disk I/O — safe on UI thread)
 * 2. Bundled offline asset `assets/mushaf_v1/p{p}.ttf` (instant, zero network, loaded on IO)
 * 3. Permanent disk cache `filesDir/mushaf_v1/p{p}.ttf` (offline forever after first fetch, loaded on IO)
 * 4. One-time download from fast global jsDelivr edge CDN with raw.githubusercontent.com fallback,
 *    deduplicated per page so concurrent renders and prefetches never duplicate I/O.
 */
object MushafFontCache {
    private val CDN_BASES = listOf(
        "https://cdn.jsdelivr.net/gh/quran/quran.com-frontend-next@master/public/fonts/quran/hafs/v1/ttf",
        "https://raw.githubusercontent.com/quran/quran.com-frontend-next/master/public/fonts/quran/hafs/v1/ttf"
    )

    private val memoryCache = ConcurrentHashMap<Int, FontFamily>()
    private val inFlight = ConcurrentHashMap<Int, Deferred<FontFamily?>>()
    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Pure RAM lookup with zero filesystem or asset I/O — safe to call during Compose composition. */
    fun getMemoryCached(page: Int): FontFamily? = memoryCache[page]

    fun getCachedIfAvailable(context: Context, page: Int): FontFamily? {
        memoryCache[page]?.let { return it }
        return loadLocalOnly(context.applicationContext, page)
    }

    private fun loadLocalOnly(appContext: Context, page: Int): FontFamily? {
        memoryCache[page]?.let { return it }
        val diskFile = fontFileFor(appContext, page)
        if (diskFile.exists() && diskFile.length() > 4_000L) {
            runCatching {
                val tf = Typeface.createFromFile(diskFile)
                FontFamily(tf).also { memoryCache[page] = it }
            }.getOrNull()?.let { return it }
        }
        return runCatching {
            val tf = Typeface.createFromAsset(appContext.assets, "mushaf_v1/p$page.ttf")
            FontFamily(tf).also { memoryCache[page] = it }
        }.getOrNull()
    }

    suspend fun loadOrDownload(context: Context, page: Int): FontFamily? {
        if (page !in 1..604) return null
        memoryCache[page]?.let { return it }

        val appContext = context.applicationContext
        val deferred = inFlight.computeIfAbsent(page) {
            cacheScope.async(Dispatchers.IO) {
                try {
                    loadLocalOnly(appContext, page)?.let { return@async it }
                    val diskFile = fontFileFor(appContext, page)
                    val tmpFile = File(diskFile.parentFile, "p$page.ttf.tmp")
                    val downloaded = downloadFromCdns(page, diskFile, tmpFile)
                    if (downloaded && diskFile.exists()) {
                        runCatching {
                            val tf = Typeface.createFromFile(diskFile)
                            FontFamily(tf).also { memoryCache[page] = it }
                        }.getOrNull()
                    } else {
                        null
                    }
                } finally {
                    inFlight.remove(page)
                }
            }
        }
        return deferred.await()
    }

    /**
     * Concurrently warms memory & disk font caches around [centerPage] so page turns are instant.
     */
    fun prefetchWindow(context: Context, centerPage: Int, scope: CoroutineScope = cacheScope) {
        val appContext = context.applicationContext
        val targets = listOf(
            centerPage,
            centerPage + 1,
            centerPage - 1,
            centerPage + 2,
            centerPage + 3,
            centerPage - 2,
            centerPage + 4
        ).filter { it in 1..604 && !memoryCache.containsKey(it) }

        for (p in targets) {
            scope.launch(Dispatchers.IO) {
                loadOrDownload(appContext, p)
            }
        }
    }

    private fun downloadFromCdns(page: Int, diskFile: File, tmpFile: File): Boolean {
        diskFile.parentFile?.mkdirs()
        for (base in CDN_BASES) {
            val ok = runCatching {
                val conn = (URL("$base/p$page.ttf").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Sakinah-Android/1.0")
                }
                try {
                    if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching false
                    conn.inputStream.use { input ->
                        tmpFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (tmpFile.length() > 4_000L) {
                        if (diskFile.exists()) diskFile.delete()
                        tmpFile.renameTo(diskFile)
                    } else {
                        tmpFile.delete()
                        false
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    private val BUNDLED_PAGES = setOf(1, 2, 3, 293, 562, 601, 602, 604)

    fun isPageAvailableOffline(context: Context, page: Int): Boolean {
        if (page in BUNDLED_PAGES) return true
        val diskFile = fontFileFor(context.applicationContext, page)
        return diskFile.exists() && diskFile.length() > 4_000L
    }

    fun countAvailablePages(context: Context): Int {
        val dir = File(context.applicationContext.filesDir, "mushaf_v1")
        val diskPages = dir.listFiles()
            ?.filter { it.name.startsWith("p") && it.name.endsWith(".ttf") && it.length() > 4_000L }
            ?.mapNotNull { it.name.removePrefix("p").removeSuffix(".ttf").toIntOrNull() }
            ?.toSet()
            ?: emptySet()
        return (diskPages + BUNDLED_PAGES).size.coerceAtMost(604)
    }

    fun downloadedBytes(context: Context): Long {
        val dir = File(context.applicationContext.filesDir, "mushaf_v1")
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun clearDownloadedFonts(context: Context) {
        val dir = File(context.applicationContext.filesDir, "mushaf_v1")
        dir.listFiles()?.forEach { it.delete() }
        memoryCache.clear()
    }

    private fun fontFileFor(context: Context, page: Int): File =
        File(File(context.filesDir, "mushaf_v1"), "p$page.ttf")
}
