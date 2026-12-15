package com.sakinah.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sakinah.app.domain.model.MushafControlsMode
import com.sakinah.app.domain.model.MushafFontScale
import com.sakinah.app.domain.model.MushafNavMode
import com.sakinah.app.domain.model.MushafTheme
import com.sakinah.app.domain.model.QuranBookmark
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.TafsirBook
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.sakinahQuranDataStore: DataStore<Preferences> by preferencesDataStore(name = "sakinah_quran")

class QuranPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PAGE = intPreferencesKey("last_page")
        val SAVED_POS_SURAH = intPreferencesKey("saved_pos_surah")
        val SAVED_POS_AYAH = intPreferencesKey("saved_pos_ayah")
        val SAVED_POS_PAGE = intPreferencesKey("saved_pos_page")
        val HAS_READ_BEFORE = booleanPreferencesKey("has_read_before")
        val NAV_MODE = stringPreferencesKey("mushaf_nav_mode")
        val FONT_SCALE = stringPreferencesKey("mushaf_font_scale")
        val CONTROLS_MODE = stringPreferencesKey("mushaf_controls_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("mushaf_keep_screen_on")
        val HAPTIC_PAGE_TURN = booleanPreferencesKey("mushaf_haptic_page_turn")
        val MUSHAF_THEME = stringPreferencesKey("mushaf_theme")
        val SELECTED_RECITER_ID = stringPreferencesKey("selected_reciter_id")
        val SELECTED_TAFSIR_BOOK = stringPreferencesKey("selected_tafsir_book")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val KHATMAH_ACTIVE = booleanPreferencesKey("khatmah_active")
        val KHATMAH_TARGET_DAYS = intPreferencesKey("khatmah_target_days")
        val KHATMAH_START_PAGE = intPreferencesKey("khatmah_start_page")
        val KHATMAH_START_DATE = stringPreferencesKey("khatmah_start_date")
        val KHATMAH_COMPLETED_PAGES = stringSetPreferencesKey("khatmah_completed_pages")
        val KHATMAH_TODAY_DATE = stringPreferencesKey("khatmah_today_date")
        val KHATMAH_PAGES_TODAY = intPreferencesKey("khatmah_pages_today")
        val KHATMAH_TODAY_ANCHOR_DATE = stringPreferencesKey("khatmah_today_anchor_date")
        val KHATMAH_TODAY_START_PAGE = intPreferencesKey("khatmah_today_start_page")
    }

    val progressFlow: Flow<QuranProgressState> = context.sakinahQuranDataStore.data
        .catch { e -> if (e is java.io.IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { prefs ->
        val today = LocalDate.now().toString()
        val storedDate = prefs[Keys.KHATMAH_TODAY_DATE] ?: ""
        val pagesToday = if (storedDate == today) (prefs[Keys.KHATMAH_PAGES_TODAY] ?: 0) else 0
        val completedPages = prefs[Keys.KHATMAH_COMPLETED_PAGES]
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 1..604 }
            ?.toSet()
            ?: emptySet()
        val kStart = (prefs[Keys.KHATMAH_START_PAGE] ?: 1).coerceIn(1, 604)
        val anchorDate = prefs[Keys.KHATMAH_TODAY_ANCHOR_DATE] ?: ""
        val anchorStart = (prefs[Keys.KHATMAH_TODAY_START_PAGE] ?: kStart).coerceIn(kStart, 604)

        QuranProgressState(
            lastSurah = (prefs[Keys.LAST_SURAH] ?: 1).coerceIn(1, 114),
            lastAyah = (prefs[Keys.LAST_AYAH] ?: 1).coerceAtLeast(1),
            lastPage = (prefs[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            savedPositionSurah = prefs[Keys.SAVED_POS_SURAH]?.coerceIn(1, 114),
            savedPositionAyah = prefs[Keys.SAVED_POS_AYAH]?.coerceAtLeast(1),
            savedPositionPage = prefs[Keys.SAVED_POS_PAGE]?.coerceIn(1, 604),
            hasReadBefore = prefs[Keys.HAS_READ_BEFORE] ?: false,
            navMode = prefs[Keys.NAV_MODE]?.let { runCatching { MushafNavMode.valueOf(it) }.getOrNull() } ?: MushafNavMode.HORIZONTAL,
            fontScale = prefs[Keys.FONT_SCALE]?.let { runCatching { MushafFontScale.valueOf(it) }.getOrNull() } ?: MushafFontScale.MEDIUM,
            controlsMode = prefs[Keys.CONTROLS_MODE]?.let { runCatching { MushafControlsMode.valueOf(it) }.getOrNull() } ?: MushafControlsMode.ON_TAP,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            hapticPageTurn = prefs[Keys.HAPTIC_PAGE_TURN] ?: false,
            mushafTheme = prefs[Keys.MUSHAF_THEME]?.let { runCatching { MushafTheme.valueOf(it) }.getOrNull() } ?: MushafTheme.DARK,
            selectedReciterId = prefs[Keys.SELECTED_RECITER_ID] ?: QuranReciterCatalog.DEFAULT_ID,
            selectedTafsirBook = prefs[Keys.SELECTED_TAFSIR_BOOK]
                ?.let { runCatching { TafsirBook.valueOf(it) }.getOrNull() }
                ?: TafsirBook.MUYASSAR,
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f),
            bookmarks = prefs[Keys.BOOKMARKS_JSON]?.let(::decodeBookmarks).orEmpty(),
            khatmahActive = prefs[Keys.KHATMAH_ACTIVE] ?: false,
            khatmahTargetDays = (prefs[Keys.KHATMAH_TARGET_DAYS] ?: 30).coerceIn(1, 365),
            khatmahStartPage = kStart,
            khatmahStartDateIso = prefs[Keys.KHATMAH_START_DATE] ?: today,
            khatmahCompletedPages = completedPages,
            khatmahTodayDate = today,
            khatmahPagesReadToday = pagesToday,
            khatmahTodayAnchorDate = anchorDate,
            khatmahTodayStartPage = anchorStart
        )
    }

    suspend fun updateLastRead(surahNumber: Int, ayahNumber: Int, page: Int) {
        context.sakinahQuranDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH] = surahNumber.coerceIn(1, 114)
            prefs[Keys.LAST_AYAH] = ayahNumber.coerceAtLeast(1)
            prefs[Keys.LAST_PAGE] = page.coerceIn(1, 604)
            prefs[Keys.HAS_READ_BEFORE] = true
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    suspend fun saveReadingPosition(surahNumber: Int, ayahNumber: Int, page: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceAtLeast(1)
        val safePage = page.coerceIn(1, 604)
        val today = LocalDate.now().toString()
        context.sakinahQuranDataStore.edit { prefs ->
            prefs[Keys.SAVED_POS_SURAH] = safeSurah
            prefs[Keys.SAVED_POS_AYAH] = safeAyah
            prefs[Keys.SAVED_POS_PAGE] = safePage
            prefs[Keys.LAST_SURAH] = safeSurah
            prefs[Keys.LAST_AYAH] = safeAyah
            prefs[Keys.LAST_PAGE] = safePage
            prefs[Keys.HAS_READ_BEFORE] = true
            if (prefs[Keys.KHATMAH_ACTIVE] == true) {
                applyKhatmahProgressLocked(prefs, safePage, today, fillFromAnchor = true)
            }
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    suspend fun clearReadingPosition() {
        context.sakinahQuranDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_POS_SURAH)
            prefs.remove(Keys.SAVED_POS_AYAH)
            prefs.remove(Keys.SAVED_POS_PAGE)
        }
    }

    suspend fun setNavMode(mode: MushafNavMode) {
        context.sakinahQuranDataStore.edit { it[Keys.NAV_MODE] = mode.name }
    }

    suspend fun setFontScale(scale: MushafFontScale) {
        context.sakinahQuranDataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }

    suspend fun setControlsMode(mode: MushafControlsMode) {
        context.sakinahQuranDataStore.edit { it[Keys.CONTROLS_MODE] = mode.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.sakinahQuranDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHapticPageTurn(enabled: Boolean) {
        context.sakinahQuranDataStore.edit { it[Keys.HAPTIC_PAGE_TURN] = enabled }
    }

    suspend fun setMushafTheme(theme: MushafTheme) {
        context.sakinahQuranDataStore.edit { it[Keys.MUSHAF_THEME] = theme.name }
    }

    suspend fun setSelectedReciter(reciterId: String) {
        context.sakinahQuranDataStore.edit { it[Keys.SELECTED_RECITER_ID] = reciterId }
    }

    suspend fun setSelectedTafsirBook(book: TafsirBook) {
        context.sakinahQuranDataStore.edit { it[Keys.SELECTED_TAFSIR_BOOK] = book.name }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.sakinahQuranDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.5f) }
    }

    suspend fun toggleBookmark(surahNumber: Int, ayahNumber: Int, page: Int) {
        val today = LocalDate.now().toString()
        context.sakinahQuranDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS_JSON]?.let(::decodeBookmarks).orEmpty().toMutableList()
            val idx = current.indexOfFirst { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
            if (idx >= 0) {
                current.removeAt(idx)
            } else {
                current.add(0, QuranBookmark(surahNumber, ayahNumber, page, System.currentTimeMillis()))
                if (prefs[Keys.KHATMAH_ACTIVE] == true) {
                    applyKhatmahProgressLocked(prefs, page.coerceIn(1, 604), today, fillFromAnchor = true)
                }
            }
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(current)
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    suspend fun startKhatmah(
        startPage: Int,
        durationDays: Int,
        startDateIso: String
    ) {
        val safeStart = startPage.coerceIn(1, 604)
        val today = LocalDate.now().toString()
        context.sakinahQuranDataStore.edit { prefs ->
            prefs[Keys.KHATMAH_ACTIVE] = true
            prefs[Keys.KHATMAH_START_PAGE] = safeStart
            prefs[Keys.KHATMAH_TARGET_DAYS] = durationDays.coerceIn(1, 365)
            prefs[Keys.KHATMAH_START_DATE] = startDateIso
            val preCompleted = if (safeStart > 1) (1 until safeStart).map { it.toString() }.toSet() else emptySet()
            prefs[Keys.KHATMAH_COMPLETED_PAGES] = preCompleted
            prefs[Keys.KHATMAH_TODAY_DATE] = today
            prefs[Keys.KHATMAH_PAGES_TODAY] = 0
            prefs[Keys.KHATMAH_TODAY_ANCHOR_DATE] = today
            prefs[Keys.KHATMAH_TODAY_START_PAGE] = safeStart
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    suspend fun endKhatmah() {
        context.sakinahQuranDataStore.edit { prefs ->
            prefs[Keys.KHATMAH_ACTIVE] = false
            prefs[Keys.KHATMAH_COMPLETED_PAGES] = emptySet()
            prefs[Keys.KHATMAH_PAGES_TODAY] = 0
            prefs[Keys.KHATMAH_TODAY_ANCHOR_DATE] = ""
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    suspend fun markPageRead(page: Int, fillFromAnchor: Boolean = false) {
        if (page !in 1..604) return
        val today = LocalDate.now().toString()
        context.sakinahQuranDataStore.edit { prefs ->
            applyKhatmahProgressLocked(prefs, page, today, fillFromAnchor = fillFromAnchor)
        }
        com.sakinah.app.widget.SakinahWidgetUpdater.updateQuranWidgetsAsync(context)
    }

    private fun applyKhatmahProgressLocked(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        page: Int,
        today: String,
        fillFromAnchor: Boolean
    ) {
        val kStart = (prefs[Keys.KHATMAH_START_PAGE] ?: 1).coerceIn(1, 604)
        val existing = prefs[Keys.KHATMAH_COMPLETED_PAGES]?.toMutableSet() ?: mutableSetOf()
        val prevDate = prefs[Keys.KHATMAH_TODAY_DATE] ?: ""
        var pagesToday = if (prevDate == today) (prefs[Keys.KHATMAH_PAGES_TODAY] ?: 0) else 0

        // Anchor today's daily start page once per calendar day before marking new pages
        val anchorDate = prefs[Keys.KHATMAH_TODAY_ANCHOR_DATE] ?: ""
        val anchorStart = if (anchorDate == today) {
            (prefs[Keys.KHATMAH_TODAY_START_PAGE] ?: kStart).coerceIn(kStart, 604)
        } else {
            val firstUnread = (kStart..604).firstOrNull { !existing.contains(it.toString()) } ?: 604
            prefs[Keys.KHATMAH_TODAY_ANCHOR_DATE] = today
            prefs[Keys.KHATMAH_TODAY_START_PAGE] = firstUnread
            firstUnread
        }

        if (fillFromAnchor && page >= anchorStart) {
            for (p in anchorStart..page) {
                if (existing.add(p.toString())) pagesToday += 1
            }
        } else {
            if (existing.add(page.toString())) pagesToday += 1
        }
        prefs[Keys.KHATMAH_COMPLETED_PAGES] = existing
        prefs[Keys.KHATMAH_TODAY_DATE] = today
        prefs[Keys.KHATMAH_PAGES_TODAY] = pagesToday
    }

    suspend fun togglePageRead(page: Int) {
        if (page !in 1..604) return
        val today = LocalDate.now().toString()
        context.sakinahQuranDataStore.edit { prefs ->
            val existing = prefs[Keys.KHATMAH_COMPLETED_PAGES]?.toMutableSet() ?: mutableSetOf()
            val prevDate = prefs[Keys.KHATMAH_TODAY_DATE] ?: ""
            var pagesToday = if (prevDate == today) (prefs[Keys.KHATMAH_PAGES_TODAY] ?: 0) else 0
            val key = page.toString()
            if (existing.contains(key)) {
                existing.remove(key)
                pagesToday = (pagesToday - 1).coerceAtLeast(0)
            } else {
                existing.add(key)
                pagesToday += 1
            }
            prefs[Keys.KHATMAH_COMPLETED_PAGES] = existing
            prefs[Keys.KHATMAH_TODAY_DATE] = today
            prefs[Keys.KHATMAH_PAGES_TODAY] = pagesToday
        }
    }

    private fun decodeBookmarks(raw: String): List<QuranBookmark> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            QuranBookmark(
                surahNumber = obj.getInt("s"),
                ayahNumber = obj.getInt("a"),
                page = obj.optInt("p", 1),
                savedAtMillis = obj.optLong("t", 0L)
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeBookmarks(bookmarks: List<QuranBookmark>): String {
        val arr = JSONArray()
        bookmarks.forEach { b ->
            arr.put(
                JSONObject()
                    .put("s", b.surahNumber)
                    .put("a", b.ayahNumber)
                    .put("p", b.page)
                    .put("t", b.savedAtMillis)
            )
        }
        return arr.toString()
    }
}
