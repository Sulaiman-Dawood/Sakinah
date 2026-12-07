package com.sakinah.app

import com.sakinah.app.domain.model.QuranBookmark
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranTextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

class QuranModelsTest {

    @Test
    fun normalizerStripsDiacriticsAndFormatsMedallion() {
        assertEquals("بسم الله الرحمن الرحيم", QuranTextNormalizer.normalizeArabic("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"))
        assertEquals("﴿٢٥٥﴾", QuranTextNormalizer.formatAyahMedallion(255))
        assertEquals("الفاتحة", QuranTextNormalizer.toBasicArabicSurahName("سُورَةُ ٱلْفَاتِحَةِ"))
        assertEquals("آل عمران", QuranTextNormalizer.toBasicArabicSurahName("سُورَةُ آلِ عِمْرَانَ"))
    }

    @Test
    fun khatmahDailyGoalAndPercentAreAccurate() {
        val state = QuranProgressState(
            khatmahTargetDays = 30,
            khatmahCompletedPages = (1..302).toSet(),
            bookmarks = listOf(QuranBookmark(2, 255, 42))
        )
        assertEquals(21, state.dailyPageGoal)
        assertEquals(50, state.khatmahPercent)
        assertTrue(state.isBookmarked(2, 255))
        assertFalse(state.isBookmarked(1, 1))
    }

    @Test
    fun bundledOfflineQuranAssetIsCompleteAndClean() {
        val asset = File("src/main/assets/quran_offline.json.gz")
        assertTrue("Offline Quran asset must exist at ${asset.absolutePath}", asset.exists())

        val rawJson = GZIPInputStream(asset.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
        assertFalse("Asset must not contain UTF-8 BOM", rawJson.contains("\uFEFF"))
        assertTrue("Asset must start with Bismillah header", rawJson.startsWith("{\"b\":\"بِسْمِ"))

        // Verify all 114 surahs present
        val surahCount = Regex("\\{\"n\":\\d+,\"ar\":\"").findAll(rawJson).count()
        assertEquals(114, surahCount)

        // Verify all 6,236 ayahs, 604 Madani pages, and 30 Juz present
        val ayahMatches = Regex("\\[(\\d+),(\\d+),(\\d+),(\\d+),\"").findAll(rawJson)
        var totalAyahs = 0
        val pages = HashSet<Int>()
        val juzSet = HashSet<Int>()
        for (m in ayahMatches) {
            totalAyahs += 1
            pages.add(m.groupValues[2].toInt())
            juzSet.add(m.groupValues[3].toInt())
        }
        assertEquals(6236, totalAyahs)
        assertEquals(604, pages.size)
        assertEquals(30, juzSet.size)

        // Verify Al-Baqarah 2:1 has Bismillah cleanly stripped (starts directly with الٓمٓ)
        assertTrue(rawJson.contains("[1,2,1,1,\"الٓمٓ\""))
    }

    @Test
    fun bundledMushafLinesAssetHasAll604MadaniPages() {
        val asset = File("src/main/assets/quran_mushaf_lines.json.gz")
        assertTrue("Offline Mushaf lines asset must exist at ${asset.absolutePath}", asset.exists())

        val rawJson = GZIPInputStream(asset.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
        // Verify all 604 page keys "1": .. "604": exist
        for (p in 1..604) {
            assertTrue("Missing Mushaf line layout for page $p", rawJson.contains("\"$p\":["))
        }
        // Verify Page 1 starts with Al-Fatihah 1:1 and Page 3 has Al-Baqarah 2:6
        assertTrue(rawJson.contains("\"1:1\""))
        assertTrue(rawJson.contains("\"2:6\""))
        assertTrue(rawJson.contains("\"114:6\""))
    }
}

