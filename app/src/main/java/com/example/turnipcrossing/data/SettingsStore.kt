package com.example.turnipcrossing.data

import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accentId: String = SettingsStore.defaultAccentId(),
    val accentArgb: Int = SettingsStore.DEFAULT_ACCENT_ARGB,
    val language: String = "",
    val showVisits: Boolean = true,
    val showGuide: Boolean = true,
    val showLocation: Boolean = true,
    val showMemo: Boolean = true,
    val showGameDate: Boolean = true,
    val showScreenshots: Boolean = true,
    val showIslandPlayer: Boolean = true,
    val showX: Boolean = true,
    val activeUserId: Long = 0L,
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val flow: StateFlow<Settings> = state.asStateFlow()

    fun setTheme(mode: ThemeMode) = update { copy(theme = mode) }
    fun setAccent(id: String) = update { copy(accentId = id) }
    fun setCustomAccent(argb: Int) = update { copy(accentId = ACCENT_CUSTOM, accentArgb = argb or 0xFF000000.toInt()) }
    fun setShowVisits(value: Boolean) = update { copy(showVisits = value) }
    fun setShowGuide(value: Boolean) = update { copy(showGuide = value) }
    fun setShowLocation(value: Boolean) = update { copy(showLocation = value) }
    fun setShowMemo(value: Boolean) = update { copy(showMemo = value) }
    fun setShowGameDate(value: Boolean) = update { copy(showGameDate = value) }
    fun setShowScreenshots(value: Boolean) = update { copy(showScreenshots = value) }
    fun setShowIslandPlayer(value: Boolean) = update { copy(showIslandPlayer = value) }
    fun setShowX(value: Boolean) = update { copy(showX = value) }
    fun setActiveUser(id: Long) = update { copy(activeUserId = id) }

    fun setLanguage(tag: String) {
        update { copy(language = tag) }
        applyLanguage(tag)
    }

    fun applySavedLanguage() = applyLanguage(flow.value.language)

    fun reset() {
        prefs.edit().clear().apply()
        state.value = Settings()
        applyLanguage("")
    }

    private fun update(block: Settings.() -> Settings) {
        val next = flow.value.block()
        prefs.edit()
            .putString(KEY_THEME, next.theme.name)
            .putString(KEY_ACCENT, next.accentId)
            .putInt(KEY_ACCENT_ARGB, next.accentArgb)
            .putString(KEY_LANG, next.language)
            .putBoolean(KEY_VISITS, next.showVisits)
            .putBoolean(KEY_GUIDE, next.showGuide)
            .putBoolean(KEY_LOCATION, next.showLocation)
            .putBoolean(KEY_MEMO, next.showMemo)
            .putBoolean(KEY_GAME_DATE, next.showGameDate)
            .putBoolean(KEY_SHOTS, next.showScreenshots)
            .putBoolean(KEY_ISLAND, next.showIslandPlayer)
            .putBoolean(KEY_X, next.showX)
            .putLong(KEY_USER, next.activeUserId)
            .apply()
        state.value = next
    }

    private fun read(): Settings {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        return Settings(
            theme = theme,
            accentId = prefs.getString(KEY_ACCENT, null) ?: defaultAccentId(),
            accentArgb = prefs.getInt(KEY_ACCENT_ARGB, DEFAULT_ACCENT_ARGB),
            language = prefs.getString(KEY_LANG, "") ?: "",
            showVisits = prefs.getBoolean(KEY_VISITS, true),
            showGuide = prefs.getBoolean(KEY_GUIDE, true),
            showLocation = prefs.getBoolean(KEY_LOCATION, true),
            showMemo = prefs.getBoolean(KEY_MEMO, true),
            showGameDate = prefs.getBoolean(KEY_GAME_DATE, true),
            showScreenshots = prefs.getBoolean(KEY_SHOTS, true),
            showIslandPlayer = prefs.getBoolean(KEY_ISLAND, true),
            showX = prefs.getBoolean(KEY_X, true),
            activeUserId = prefs.getLong(KEY_USER, 0L),
        )
    }

    private fun applyLanguage(tag: String) {
        val desired = if (tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        if (AppCompatDelegate.getApplicationLocales() != desired) {
            AppCompatDelegate.setApplicationLocales(desired)
        }
    }

    companion object {
        fun defaultAccentId(): String =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ACCENT_DYNAMIC else DEFAULT_ACCENT

        const val DEFAULT_ACCENT = "leaf"
        const val ACCENT_DYNAMIC = "dynamic"
        const val ACCENT_CUSTOM = "custom"
        const val DEFAULT_ACCENT_ARGB = 0xFF2F7D4A.toInt()
        private const val PREFS = "turnip_settings"
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_ACCENT_ARGB = "accent_argb"
        private const val KEY_LANG = "language"
        private const val KEY_VISITS = "show_visits"
        private const val KEY_GUIDE = "show_guide"
        private const val KEY_LOCATION = "show_location"
        private const val KEY_MEMO = "show_memo"
        private const val KEY_GAME_DATE = "show_game_date"
        private const val KEY_SHOTS = "show_shots"
        private const val KEY_ISLAND = "show_island"
        private const val KEY_X = "show_x"
        private const val KEY_USER = "active_user"
    }
}
