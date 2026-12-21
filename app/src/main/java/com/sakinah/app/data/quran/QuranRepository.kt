package com.sakinah.app.data.quran

import android.content.Context
import com.sakinah.app.domain.model.MushafLine
import com.sakinah.app.domain.model.QcfLine
import com.sakinah.app.domain.model.QcfSegment
import com.sakinah.app.domain.model.QuranAyah
import com.sakinah.app.domain.model.QuranCorpus
import com.sakinah.app.domain.model.QuranJuzEntry
import com.sakinah.app.domain.model.QuranSearchResult
import com.sakinah.app.domain.model.QuranSurah
import com.sakinah.app.domain.model.QuranTextNormalizer
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.domain.model.TafsirLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/**
 * Offline-first Quran repository.
 * - Complete 114 Surahs / 6,236 Ayahs + exact 604-page 15-line King Fahd Madani Mushaf line breaks
 *   are bundled locally inside `assets/quran_offline.json.gz`, `assets/quran_mushaf_lines.json.gz`,
 *   and `assets/quran_qcf_v1.json.gz`.
 * - Corpus is cached process-wide and parsed across all 3 assets in parallel so switching to Quran is instant.
 * - Tafsir (Arabic Al-Muyassar / English Al-Mukhtasar) is fetched on demand and cached persistently on disk.
 */
class QuranRepository(private val context: Context) {

    companion object {
        private val loadMutex = Mutex()
        @Volatile
        private var cachedCorpus: QuranCorpus? = null
        private val normalizedAyahCache = ConcurrentHashMap<String, String>(6236)

        /** Instant non-blocking read if the Quran corpus has already been parsed in this process. */
        fun peekCachedCorpus(): QuranCorpus? = cachedCorpus

        /** Silently pre-warms the full Quran corpus on Dispatchers.IO so opening the Quran tab is instant. */
        suspend fun preload(context: Context): QuranCorpus =
            QuranRepository(context.applicationContext).loadCorpus()
    }

    private val appContext = context.applicationContext

    private val tafsirCacheDir: File by lazy {
        File(appContext.cacheDir, "sakinah_tafsir_cache").apply { mkdirs() }
    }

    suspend fun loadCorpus(): QuranCorpus {
        cachedCorpus?.let { return it }
        return loadMutex.withLock {
            cachedCorpus?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                coroutineScope {
                    val offlineDeferred = async(Dispatchers.IO) { parseOfflineCorpus() }
                    val mushafLinesDeferred = async(Dispatchers.IO) { parseMushafLines() }
                    val qcfLinesDeferred = async(Dispatchers.IO) { parseQcfLines() }

                    val offline = offlineDeferred.await()
                    val mushafLinesByPage = mushafLinesDeferred.await()
                    val qcfLinesByPage = qcfLinesDeferred.await()

                    QuranCorpus(
                        bismillah = offline.bismillah,
                        surahs = offline.surahs,
                        ayahsBySurah = offline.ayahsBySurah,
                        ayahsByPage = offline.ayahsByPage,
                        ayahsByKey = offline.ayahsByKey,
                        mushafLinesByPage = mushafLinesByPage,
                        qcfLinesByPage = qcfLinesByPage,
                        juzEntries = offline.juzEntries
                    ).also { cachedCorpus = it }
                }
            }
        }
    }

    private data class ParsedOfflineCorpus(
        val bismillah: String,
        val surahs: List<QuranSurah>,
        val ayahsBySurah: Map<Int, List<QuranAyah>>,
        val ayahsByPage: Map<Int, List<QuranAyah>>,
        val ayahsByKey: Map<String, QuranAyah>,
        val juzEntries: List<QuranJuzEntry>
    )

    /**
     * Reads a JSON asset whether AGP stripped/decompressed its `.gz` suffix during APK packaging
     * or left it gzipped on disk (e.g., `quran_offline.json` vs `quran_offline.json.gz`).
     */
    private fun openJsonAsset(baseName: String): String {
        val raw = runCatching { appContext.assets.open(baseName) }
            .getOrElse { appContext.assets.open("$baseName.gz") }
        return java.io.PushbackInputStream(raw, 2).use { pb ->
            val b0 = pb.read()
            val b1 = pb.read()
            if (b1 != -1) pb.unread(b1)
            if (b0 != -1) pb.unread(b0)
            val isGzip = (b0 == 0x1F && b1 == 0x8B)
            val stream = if (isGzip) GZIPInputStream(pb, 16 * 1024) else pb
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    private fun parseOfflineCorpus(): ParsedOfflineCorpus {
        val jsonText = openJsonAsset("quran_offline.json")
        val root = JSONObject(jsonText)
        val bismillah = root.optString("b", "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
        val surahsArr = root.getJSONArray("s")

        val surahs = ArrayList<QuranSurah>(114)
        val ayahsBySurah = HashMap<Int, List<QuranAyah>>(114)
        val ayahsByPageMutable = HashMap<Int, MutableList<QuranAyah>>(604)
        val ayahsByKey = HashMap<String, QuranAyah>(6236)
        val juzStarts = HashMap<Int, QuranJuzEntry>(30)

        for (i in 0 until surahsArr.length()) {
            val sObj = surahsArr.getJSONObject(i)
            val sNum = sObj.getInt("n")
            val arName = sObj.getString("ar")
            val enName = sObj.getString("en")
            val enMeaning = sObj.getString("tr")
            val isMeccan = sObj.getString("rev") == "M"
            val ayahsArr = sObj.getJSONArray("a")
            val ayahs = ArrayList<QuranAyah>(ayahsArr.length())

            var startPage = 1
            var startJuz = 1
            for (j in 0 until ayahsArr.length()) {
                val aArr = ayahsArr.getJSONArray(j)
                val numInSurah = aArr.getInt(0)
                val page = aArr.getInt(1)
                val juz = aArr.getInt(2)
                val hizb = aArr.getInt(3)
                val arText = aArr.getString(4)
                val enText = aArr.getString(5)

                if (j == 0) {
                    startPage = page
                    startJuz = juz
                }
                if (!juzStarts.containsKey(juz)) {
                    juzStarts[juz] = QuranJuzEntry(
                        juzNumber = juz,
                        startSurah = sNum,
                        startAyah = numInSurah,
                        startPage = page
                    )
                }

                // Defer Arabic normalization of 6,236 ayahs until searchOffline() is invoked
                val ayah = QuranAyah(
                    surahNumber = sNum,
                    numberInSurah = numInSurah,
                    page = page,
                    juz = juz,
                    hizbQuarter = hizb,
                    arabicText = arText,
                    englishText = enText,
                    searchArabicNormalized = ""
                )
                ayahs.add(ayah)
                ayahsByKey[ayah.key] = ayah
                ayahsByPageMutable.getOrPut(page) { ArrayList() }.add(ayah)
            }

            surahs.add(
                QuranSurah(
                    number = sNum,
                    arabicName = arName,
                    basicArabicName = QuranTextNormalizer.toBasicArabicSurahName(arName),
                    englishName = enName,
                    englishMeaning = enMeaning,
                    isMeccan = isMeccan,
                    ayahCount = ayahs.size,
                    startPage = startPage,
                    startJuz = startJuz,
                    searchArabicNormalized = QuranTextNormalizer.normalizeArabic(arName)
                )
            )
            ayahsBySurah[sNum] = ayahs
        }

        val juzEntries = (1..30).mapNotNull { juzStarts[it] }
        return ParsedOfflineCorpus(
            bismillah = bismillah,
            surahs = surahs,
            ayahsBySurah = ayahsBySurah,
            ayahsByPage = ayahsByPageMutable,
            ayahsByKey = ayahsByKey,
            juzEntries = juzEntries
        )
    }

    private fun parseMushafLines(): Map<Int, List<MushafLine>> {
        val mushafLinesByPage = HashMap<Int, List<MushafLine>>(604)
        runCatching {
            val linesJson = openJsonAsset("quran_mushaf_lines.json")
            val pagesObj = JSONObject(linesJson)
            for (p in 1..604) {
                val pArr = pagesObj.optJSONArray(p.toString()) ?: continue
                val pLines = ArrayList<MushafLine>(pArr.length())
                for (li in 0 until pArr.length()) {
                    val lineEntry = pArr.getJSONArray(li)
                    val lineNum = lineEntry.getInt(0)
                    val segArr = lineEntry.getJSONArray(1)
                    val segs = ArrayList<Pair<String, String>>(segArr.length())
                    for (si in 0 until segArr.length()) {
                        val pair = segArr.getJSONArray(si)
                        segs.add(pair.getString(0) to pair.getString(1))
                    }
                    pLines.add(MushafLine(lineNumber = lineNum, segments = segs))
                }
                mushafLinesByPage[p] = pLines
            }
        }
        return mushafLinesByPage
    }

    private fun parseQcfLines(): Map<Int, List<QcfLine>> {
        val qcfLinesByPage = HashMap<Int, List<QcfLine>>(604)
        runCatching {
            val qcfJson = openJsonAsset("quran_qcf_v1.json")
            val qcfObj = JSONObject(qcfJson)
            for (p in 1..604) {
                val pArr = qcfObj.optJSONArray(p.toString()) ?: continue
                val pLines = ArrayList<QcfLine>(pArr.length())
                for (li in 0 until pArr.length()) {
                    val lineEntry = pArr.getJSONArray(li)
                    val lineNum = lineEntry.getInt(0)
                    val segArr = lineEntry.getJSONArray(1)
                    val segs = ArrayList<QcfSegment>(segArr.length())
                    for (si in 0 until segArr.length()) {
                        val triple = segArr.getJSONArray(si)
                        segs.add(
                            QcfSegment(
                                verseKey = triple.getString(0),
                                wordsGlyphs = triple.getString(1),
                                endGlyph = triple.optString(2, "")
                            )
                        )
                    }
                    pLines.add(QcfLine(lineNumber = lineNum, segments = segs))
                }
                qcfLinesByPage[p] = pLines
            }
        }
        return qcfLinesByPage
    }

    suspend fun searchOffline(query: String): QuranSearchResult = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext QuranSearchResult()
        val corpus = loadCorpus()

        // 1. Direct Surah:Ayah jump (e.g., "2:255")
        val refMatch = Regex("^(\\d{1,3})\\s*[:\\-]\\s*(\\d{1,3})$").matchEntire(trimmed)
        var directAyah: Pair<Int, Int>? = null
        if (refMatch != null) {
            val s = refMatch.groupValues[1].toIntOrNull()
            val a = refMatch.groupValues[2].toIntOrNull()
            if (s != null && a != null) {
                val surah = corpus.surah(s)
                if (surah != null && a in 1..surah.ayahCount) {
                    directAyah = s to a
                }
            }
        }

        // 2. Direct page jump ("255", "p 255", "page 255", "صفحة 255")
        val pageDigits = Regex("^(?:p|page|صفحة|ص)?\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)?.groupValues?.get(1)?.toIntOrNull()
        val directPage = pageDigits?.takeIf { it in 1..604 }

        // 3. Surah matching (number, English name/meaning, or normalized Arabic name)
        val qLower = trimmed.lowercase()
        val qAr = QuranTextNormalizer.normalizeArabic(trimmed)
        val matchingSurahs = corpus.surahs.filter { surah ->
            surah.number.toString() == trimmed ||
                surah.englishName.lowercase().contains(qLower) ||
                surah.englishMeaning.lowercase().contains(qLower) ||
                (qAr.isNotEmpty() && surah.searchArabicNormalized.contains(qAr))
        }

        // 4. Offline Ayah text search when query has >= 2 characters and isn't purely a number
        val matchingAyahs = ArrayList<QuranAyah>()
        if (trimmed.length >= 2 && pageDigits == null && directAyah == null) {
            val isArabicQuery = trimmed.any { it in '\u0600'..'\u06FF' }
            outer@ for (surah in corpus.surahs) {
                val ayahs = corpus.ayahsForSurah(surah.number)
                for (ayah in ayahs) {
                    val matched = if (isArabicQuery) {
                        if (qAr.length < 2) false else {
                            val norm = ayah.searchArabicNormalized.ifEmpty {
                                normalizedAyahCache.getOrPut(ayah.key) {
                                    QuranTextNormalizer.normalizeArabic(ayah.arabicText)
                                }
                            }
                            norm.contains(qAr)
                        }
                    } else {
                        ayah.englishText.lowercase().contains(qLower)
                    }
                    if (matched) {
                        matchingAyahs.add(ayah)
                        if (matchingAyahs.size >= 40) break@outer
                    }
                }
            }
        }

        QuranSearchResult(
            matchingSurahs = matchingSurahs,
            matchingAyahs = matchingAyahs,
            directPageJump = directPage,
            directAyahJump = directAyah
        )
    }

    /**
     * Fetches Tafsir for a specific [TafsirBook] in the app's active [language] (Arabic or English),
     * with disk caching in [tafsirCacheDir]:
     * - Arabic: fetches directly from jsDelivr CDN (`spa5k/tafsir_api`) with GitHub raw / AlQuran.cloud fallback.
     * - English: fetches native English edition where available (Al-Mukhtasar, Ibn Kathir), or translates
     *   the authoritative Arabic edition on demand (cached locally on disk).
     */
    suspend fun fetchTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        book: TafsirBook,
        language: AppLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        val langCode = if (language == AppLanguage.ARABIC) "ar" else "en"
        val cacheFile = File(tafsirCacheDir, "${book.id}_${langCode}_${surahNumber}_${ayahNumber}.txt")
        if (cacheFile.exists()) {
            val cached = runCatching { cacheFile.readText(Charsets.UTF_8) }.getOrNull()
            if (!cached.isNullOrBlank()) {
                return@withContext Result.success(cached)
            }
        }

        // Check legacy offline cache files for Muyassar (AR) / Mukhtasar (EN)
        val legacyFile = when {
            language == AppLanguage.ARABIC && book == TafsirBook.MUYASSAR ->
                File(tafsirCacheDir, "ar_muyassar_${surahNumber}_${ayahNumber}.txt")
            language == AppLanguage.ENGLISH && book == TafsirBook.MUKHTASAR ->
                File(tafsirCacheDir, "en_mokhtasar_${surahNumber}_${ayahNumber}.txt")
            else -> null
        }
        if (legacyFile != null && legacyFile.exists()) {
            val cached = runCatching { legacyFile.readText(Charsets.UTF_8) }.getOrNull()
            if (!cached.isNullOrBlank()) {
                return@withContext Result.success(cached)
            }
        }

        runCatching {
            val text = when (language) {
                AppLanguage.ARABIC -> fetchArabicTafsirForBook(surahNumber, ayahNumber, book)
                AppLanguage.ENGLISH -> {
                    val nativeSlug = book.englishSlug
                    if (nativeSlug != null) {
                        fetchFromCdnSlug(nativeSlug, surahNumber, ayahNumber)
                            ?: if (book == TafsirBook.MUKHTASAR) fetchEnglishMukhtasar(surahNumber, ayahNumber) else ""
                    } else {
                        val arabicSource = fetchArabicTafsirForBook(surahNumber, ayahNumber, book)
                        if (arabicSource.isBlank()) "" else translateArabicToEnglish(arabicSource)
                    }
                }
            }
            if (text.isBlank()) error("Empty Tafsir response")
            runCatching { cacheFile.writeText(text, Charsets.UTF_8) }
            text
        }
    }

    suspend fun fetchTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        tafsirLanguage: TafsirLanguage
    ): Result<String> {
        val appLang = if (tafsirLanguage == TafsirLanguage.ARABIC) AppLanguage.ARABIC else AppLanguage.ENGLISH
        val book = if (tafsirLanguage == TafsirLanguage.ARABIC) TafsirBook.MUYASSAR else TafsirBook.MUKHTASAR
        return fetchTafsir(surahNumber, ayahNumber, book, appLang)
    }

    private fun fetchArabicTafsirForBook(
        surahNumber: Int,
        ayahNumber: Int,
        book: TafsirBook
    ): String {
        val fromCdn = fetchFromCdnSlug(book.arabicSlug, surahNumber, ayahNumber)
        if (!fromCdn.isNullOrBlank()) return fromCdn
        if (book == TafsirBook.MUYASSAR) {
            return runCatching {
                val url = URL("https://api.alquran.cloud/v1/ayah/$surahNumber:$ayahNumber/ar.muyassar")
                val root = JSONObject(httpGet(url))
                cleanTafsirText(root.getJSONObject("data").getString("text"))
            }.getOrDefault("")
        }
        return ""
    }

    private fun fetchFromCdnSlug(
        slug: String,
        surahNumber: Int,
        ayahNumber: Int
    ): String? {
        val urls = listOf(
            "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$surahNumber/$ayahNumber.json",
            "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/$slug/$surahNumber/$ayahNumber.json"
        )
        for (endpoint in urls) {
            val txt = runCatching {
                val root = JSONObject(httpGet(URL(endpoint)))
                cleanTafsirText(root.optString("text", ""))
            }.getOrNull()
            if (!txt.isNullOrBlank()) return txt
        }
        return null
    }

    private fun translateArabicToEnglish(arabicText: String): String {
        // Split long classical Tafsir (e.g. Tabari / Sa'di) into <=1400-char chunks at sentence boundaries
        val chunks = mutableListOf<String>()
        var remaining = arabicText.trim()
        while (remaining.length > 1400) {
            val cut = remaining.lastIndexOfAny(charArrayOf('.', '۔', '،', '\n', ' '), startIndex = 1400)
                .takeIf { it > 400 } ?: 1400
            chunks += remaining.substring(0, cut).trim()
            remaining = remaining.substring(cut).trim()
        }
        if (remaining.isNotEmpty()) chunks += remaining

        val translatedParts = chunks.mapNotNull { chunk ->
            runCatching {
                val q = java.net.URLEncoder.encode(chunk, "UTF-8")
                val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=ar&tl=en&dt=t&q=$q")
                val raw = httpGet(url)
                val outer = org.json.JSONArray(raw)
                val segments = outer.optJSONArray(0) ?: return@runCatching null
                buildString {
                    for (i in 0 until segments.length()) {
                        val seg = segments.optJSONArray(i) ?: continue
                        val part = seg.optString(0, "")
                        if (part.isNotEmpty()) append(part)
                    }
                }.trim()
            }.getOrNull()
        }
        val joined = translatedParts.filter { it.isNotBlank() }.joinToString(" ").trim()
        return joined.ifBlank { arabicText }
    }

    private fun fetchEnglishMukhtasar(surahNumber: Int, ayahNumber: Int): String {
        val cdnUrls = listOf(
            "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/en-tafsir-al-mukhtasar/$surahNumber/$ayahNumber.json",
            "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/en-tafsir-al-mukhtasar/$surahNumber/$ayahNumber.json"
        )
        for (endpoint in cdnUrls) {
            val txt = runCatching {
                val root = JSONObject(httpGet(URL(endpoint)))
                cleanTafsirText(root.optString("text", ""))
            }.getOrNull()
            if (!txt.isNullOrBlank()) return txt
        }
        // Final fallback to QuranEnc
        val fallbackUrl = URL("https://quranenc.com/api/v1/translation/aya/english_mokhtasar/$surahNumber/$ayahNumber")
        val root = JSONObject(httpGet(fallbackUrl))
        val raw = root.getJSONObject("result").getString("translation").trim()
        return cleanTafsirText(raw.replace(Regex("^\\d+\\.\\s*"), ""))
    }

    private fun cleanTafsirText(raw: String): String =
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

    private fun httpGet(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 9000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SakinahAndroid/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
