package com.sakinah.app.domain.model

data class QuranSurah(
    val number: Int,
    val arabicName: String,
    val basicArabicName: String,
    val englishName: String,
    val englishMeaning: String,
    val isMeccan: Boolean,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int,
    val searchArabicNormalized: String
)

data class QuranAyah(
    val surahNumber: Int,
    val numberInSurah: Int,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int,
    val arabicText: String,
    val englishText: String,
    val searchArabicNormalized: String
) {
    val key: String get() = "$surahNumber:$numberInSurah"
    val hizbNumber: Int get() = ((hizbQuarter - 1).coerceAtLeast(0) / 4) + 1
}

data class QuranJuzEntry(
    val juzNumber: Int,
    val startSurah: Int,
    val startAyah: Int,
    val startPage: Int
)

/** One exact line (1..15) of a real King Fahd Madani Mushaf page, broken into tappable verse segments. */
data class MushafLine(
    val lineNumber: Int,
    val segments: List<Pair<String, String>> // (verseKey "surah:ayah", textChunk)
)

/** One verse segment on a QCF V1 Madani Mushaf line, separating words glyphs from the verse-end medallion glyph. */
data class QcfSegment(
    val verseKey: String,
    val wordsGlyphs: String,
    val endGlyph: String
)

/** One exact line (1..15) of a QCF V1 Madani Mushaf page. */
data class QcfLine(
    val lineNumber: Int,
    val segments: List<QcfSegment>
)

data class QuranCorpus(
    val bismillah: String,
    val surahs: List<QuranSurah>,
    val ayahsBySurah: Map<Int, List<QuranAyah>>,
    val ayahsByPage: Map<Int, List<QuranAyah>>,
    val ayahsByKey: Map<String, QuranAyah>,
    val mushafLinesByPage: Map<Int, List<MushafLine>>,
    val qcfLinesByPage: Map<Int, List<QcfLine>> = emptyMap(),
    val juzEntries: List<QuranJuzEntry>
) {
    fun surah(number: Int): QuranSurah? = surahs.getOrNull(number - 1)
    fun ayahsForSurah(surahNumber: Int): List<QuranAyah> = ayahsBySurah[surahNumber].orEmpty()
    fun ayahsForPage(page: Int): List<QuranAyah> = ayahsByPage[page].orEmpty()
    fun linesForPage(page: Int): List<MushafLine> = mushafLinesByPage[page].orEmpty()
    fun qcfLinesForPage(page: Int): List<QcfLine> = qcfLinesByPage[page].orEmpty()
    fun ayahByKey(key: String): QuranAyah? = ayahsByKey[key]
}

enum class MushafNavMode {
    HORIZONTAL,
    VERTICAL
}

enum class MushafFontScale(val scaleFactor: Float) {
    SMALL(0.88f),
    MEDIUM(1.0f),
    LARGE(1.12f)
}

enum class MushafControlsMode {
    ON_TAP,
    ALWAYS_VISIBLE
}

enum class MushafTheme {
    DARK,
    SEPIA,
    LIGHT
}

enum class TafsirLanguage {
    ARABIC,
    ENGLISH
}

enum class RecitationStyle {
    MURATTAL,
    MUJAWWAD
}

enum class AudioRepeatMode {
    OFF,
    AYAH,
    PAGE
}

data class QuranReciter(
    val id: String,
    val englishName: String,
    val arabicName: String,
    val style: RecitationStyle,
    val everyAyahFolder: String
) {
    fun ayahAudioUrl(surahNumber: Int, ayahNumber: Int): String {
        val s = surahNumber.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$s$a.mp3"
    }
}

object QuranReciterCatalog {
    const val DEFAULT_ID: String = "alafasy"

    val reciters: List<QuranReciter> = listOf(
        QuranReciter("alafasy", "Mishary Rashid Alafasy", "مشاري راشد العفاسي", RecitationStyle.MURATTAL, "Alafasy_128kbps"),
        QuranReciter("husary", "Mahmoud Khalil Al-Husary", "محمود خليل الحصري", RecitationStyle.MURATTAL, "Husary_128kbps"),
        QuranReciter("husary_mujawwad", "Mahmoud Khalil Al-Husary", "محمود خليل الحصري", RecitationStyle.MUJAWWAD, "Husary_128kbps_Mujawwad"),
        QuranReciter("minshawi_murattal", "Mohamed Siddiq El-Minshawi", "محمد صديق المنشاوي", RecitationStyle.MURATTAL, "Minshawy_Murattal_128kbps"),
        QuranReciter("minshawi_mujawwad", "Mohamed Siddiq El-Minshawi", "محمد صديق المنشاوي", RecitationStyle.MUJAWWAD, "Minshawy_Mujawwad_192kbps"),
        QuranReciter("abdulbasit_murattal", "Abdul Basit Abdus Samad", "عبد الباسط عبد الصمد", RecitationStyle.MURATTAL, "Abdul_Basit_Murattal_192kbps"),
        QuranReciter("abdulbasit_mujawwad", "Abdul Basit Abdus Samad", "عبد الباسط عبد الصمد", RecitationStyle.MUJAWWAD, "Abdul_Basit_Mujawwad_128kbps"),
        QuranReciter("muaiqly", "Maher Al-Muaiqly", "ماهر المعيقلي", RecitationStyle.MURATTAL, "MaherAlMuaiqly128kbps"),
        QuranReciter("dosari", "Yasser Al-Dosari", "ياسر الدوسري", RecitationStyle.MURATTAL, "Yasser_Ad-Dussary_128kbps"),
        QuranReciter("shuraim", "Saud Al-Shuraim", "سعود الشريم", RecitationStyle.MURATTAL, "Saood_ash-Shuraym_128kbps"),
        QuranReciter("sudais", "Abdur-Rahman As-Sudais", "عبد الرحمن السديس", RecitationStyle.MURATTAL, "Abdurrahmaan_As-Sudais_192kbps"),
        QuranReciter("qatami", "Nasser Al-Qatami", "ناصر القطامي", RecitationStyle.MURATTAL, "Nasser_Alqatami_128kbps"),
        QuranReciter("ghamdi", "Saad Al-Ghamdi", "سعد الغامدي", RecitationStyle.MURATTAL, "Ghamadi_40kbps"),
        QuranReciter("ajmy", "Ahmed Al-Ajmy", "أحمد بن علي العجمي", RecitationStyle.MURATTAL, "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net"),
        QuranReciter("juhany", "Abdullah Awad Al-Juhany", "عبد الله عواد الجهني", RecitationStyle.MURATTAL, "Abdullaah_3awwaad_Al-Juhaynee_128kbps"),
        QuranReciter("hudhaify", "Ali Al-Hudhaify", "علي الحذيفي", RecitationStyle.MURATTAL, "Hudhaify_128kbps"),
        QuranReciter("ayyoub", "Muhammad Ayyoub", "محمد أيوب", RecitationStyle.MURATTAL, "Muhammad_Ayyoub_128kbps"),
        QuranReciter("jibreel", "Muhammad Jibreel", "محمد جبريل", RecitationStyle.MURATTAL, "Muhammad_Jibreel_128kbps"),
        QuranReciter("budair", "Salah Al-Budair", "صلاح البدير", RecitationStyle.MURATTAL, "Salah_Al_Budair_128kbps"),
        QuranReciter("abbad", "Fares Abbad", "فارس عباد", RecitationStyle.MURATTAL, "Fares_Abbad_64kbps")
    )

    fun byId(id: String?): QuranReciter =
        reciters.firstOrNull { it.id == id } ?: reciters.first()
}

data class QuranBookmark(
    val surahNumber: Int,
    val ayahNumber: Int,
    val page: Int,
    val savedAtMillis: Long = System.currentTimeMillis()
) {
    val key: String get() = "$surahNumber:$ayahNumber"
}

data class QuranProgressState(
    val lastSurah: Int = 1,
    val lastAyah: Int = 1,
    val lastPage: Int = 1,
    val savedPositionSurah: Int? = null,
    val savedPositionAyah: Int? = null,
    val savedPositionPage: Int? = null,
    val hasReadBefore: Boolean = false,
    val navMode: MushafNavMode = MushafNavMode.HORIZONTAL,
    val fontScale: MushafFontScale = MushafFontScale.MEDIUM,
    val controlsMode: MushafControlsMode = MushafControlsMode.ON_TAP,
    val keepScreenOn: Boolean = false,
    val hapticPageTurn: Boolean = false,
    val mushafTheme: MushafTheme = MushafTheme.DARK,
    val selectedReciterId: String = QuranReciterCatalog.DEFAULT_ID,
    val playbackSpeed: Float = 1.0f,
    val bookmarks: List<QuranBookmark> = emptyList(),
    val khatmahActive: Boolean = false,
    val khatmahTargetDays: Int = 30,
    val khatmahStartPage: Int = 1,
    val khatmahStartDateIso: String = "",
    val khatmahCompletedPages: Set<Int> = emptySet(),
    val khatmahTodayDate: String = "",
    val khatmahPagesReadToday: Int = 0,
    val khatmahTodayAnchorDate: String = "",
    val khatmahTodayStartPage: Int = 1
) {
    val hasSavedPosition: Boolean
        get() = savedPositionSurah != null && savedPositionAyah != null && savedPositionPage != null

    val totalPlanPages: Int
        get() = (604 - khatmahStartPage.coerceIn(1, 604) + 1).coerceAtLeast(1)

    val dailyPageGoal: Int
        get() = if (khatmahTargetDays <= 0) 0 else ((totalPlanPages + khatmahTargetDays - 1) / khatmahTargetDays)

    val firstUnreadKhatmahPage: Int
        get() = (khatmahStartPage.coerceIn(1, 604)..604).firstOrNull { !khatmahCompletedPages.contains(it) }
            ?: 604

    val todayWirdStartPage: Int
        get() = if (khatmahTodayAnchorDate.isNotBlank() && khatmahTodayAnchorDate == khatmahTodayDate) {
            khatmahTodayStartPage.coerceIn(khatmahStartPage.coerceIn(1, 604), 604)
        } else {
            firstUnreadKhatmahPage
        }

    val todayWirdEndPage: Int
        get() = (todayWirdStartPage + dailyPageGoal.coerceAtLeast(1) - 1).coerceAtMost(604)

    val todayWirdTotalPages: Int
        get() = (todayWirdEndPage - todayWirdStartPage + 1).coerceAtLeast(1)

    val todayWirdCompletedCount: Int
        get() = (todayWirdStartPage..todayWirdEndPage).count { khatmahCompletedPages.contains(it) }

    val isTodayWirdGoalReached: Boolean
        get() = khatmahActive && todayWirdCompletedCount >= todayWirdTotalPages

    private val khatmahDayIndex: Int
        get() {
            val today = runCatching { java.time.LocalDate.parse(khatmahTodayDate) }
                .getOrNull() ?: java.time.LocalDate.now()
            val start = runCatching { java.time.LocalDate.parse(khatmahStartDateIso) }
                .getOrNull() ?: today
            val elapsed = java.time.temporal.ChronoUnit.DAYS.between(start, today).toInt() + 1
            return elapsed.coerceIn(1, khatmahTargetDays.coerceAtLeast(1))
        }

    val khatmahDaysLeft: Int
        get() {
            val totalDays = khatmahTargetDays.coerceAtLeast(1)
            val today = runCatching { java.time.LocalDate.parse(khatmahTodayDate) }
                .getOrNull() ?: java.time.LocalDate.now()
            val start = runCatching { java.time.LocalDate.parse(khatmahStartDateIso) }
                .getOrNull() ?: today
            val end = start.plusDays((totalDays - 1).toLong())
            val inclusiveLeft = (java.time.temporal.ChronoUnit.DAYS.between(today, end).toInt() + 1).coerceAtLeast(0)
            return if (isTodayWirdGoalReached) (inclusiveLeft - 1).coerceAtLeast(0) else inclusiveLeft
        }

    val khatmahPlanPagesCompleted: Int
        get() {
            val sp = khatmahStartPage.coerceIn(1, 604)
            return (sp..604).count { khatmahCompletedPages.contains(it) }
        }

    val khatmahExpectedPagesBeforeToday: Int
        get() = (dailyPageGoal.coerceAtLeast(1) * (khatmahDayIndex - 1)).coerceAtMost(totalPlanPages)

    val khatmahExpectedPagesByToday: Int
        get() = (dailyPageGoal.coerceAtLeast(1) * khatmahDayIndex).coerceAtMost(totalPlanPages)

    /** Pages read beyond today's cumulative target (> 0 means ahead of target). */
    val khatmahPagesAhead: Int
        get() = (khatmahPlanPagesCompleted - khatmahExpectedPagesByToday).coerceAtLeast(0)

    /** Pages behind prior days' cumulative schedule (> 0 means behind target from earlier days). */
    val khatmahPagesBehindPrior: Int
        get() = (khatmahExpectedPagesBeforeToday - khatmahPlanPagesCompleted).coerceAtLeast(0)

    /** Exact pages needed to reach / return to today's cumulative daily target. */
    val khatmahPagesToDailyTarget: Int
        get() = (khatmahExpectedPagesByToday - khatmahPlanPagesCompleted).coerceAtLeast(0)

    val khatmahPercent: Int
        get() = ((khatmahCompletedPages.size.coerceIn(0, 604) * 100f) / 604f).toInt()

    fun isBookmarked(surahNumber: Int, ayahNumber: Int): Boolean =
        bookmarks.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
}

data class QuranSearchResult(
    val matchingSurahs: List<QuranSurah> = emptyList(),
    val matchingAyahs: List<QuranAyah> = emptyList(),
    val directPageJump: Int? = null,
    val directAyahJump: Pair<Int, Int>? = null
)

object QuranTextNormalizer {
    private val arabicDiacritics = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")

    fun normalizeArabic(input: String): String {
        val stripped = arabicDiacritics.replace(input, "")
        return buildString(stripped.length) {
            for (ch in stripped) {
                when (ch) {
                    '\u0622', '\u0623', '\u0625', '\u0671' -> append('\u0627')
                    '\u0629' -> append('\u0647')
                    '\u0649' -> append('\u064A')
                    else -> append(ch)
                }
            }
        }.trim()
    }

    /**
     * Converts ornate Uthmani Surah titles like "سُورَةُ ٱلْفَاتِحَةِ" into clean basic Arabic names ("الفاتحة").
     */
    fun toBasicArabicSurahName(ornateName: String): String {
        val preFixed = ornateName
            .replace("\u0627\u0653", "\u0622")
            .replace("\u0671", "\u0627")
        val clean = arabicDiacritics.replace(preFixed, "").trim()
        return clean.removePrefix("سورة ").trim()
    }

    /** Formats a verse number inside traditional Quranic ornate end-of-ayah numerals. */
    fun formatAyahMedallion(number: Int): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val digits = number.toString().map { ch ->
            if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
        }.joinToString("")
        return "﴿$digits﴾"
    }
}
