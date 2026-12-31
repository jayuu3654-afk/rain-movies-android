package com.rainmovies.app.data.local

import android.content.Context
import com.rainmovies.app.data.model.AppSettings
import com.rainmovies.app.data.model.DEFAULT_PROVIDERS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("rain_movies_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    fun reset() {
        val def = AppSettings()
        _settings.value = def
        save(def)
    }

    private fun load(): AppSettings {
        val pureBlack = prefs.getBoolean("pureBlackOled", true)
        val themeMode = prefs.getString("themeMode", if (pureBlack) "oled" else "charcoal")
            ?: if (pureBlack) "oled" else "charcoal"
        return AppSettings(
            pureBlackOled = pureBlack,
            themeMode = themeMode,
            glassEffects = prefs.getBoolean("glassEffects", true),
            defaultServerId = prefs.getString("defaultServerId", "nontongo") ?: "nontongo",
            shieldStrict = prefs.getBoolean("shieldStrict", true),
            skipSeconds = prefs.getInt("skipSeconds", 10),
            autoPlayNext = prefs.getBoolean("autoPlayNext", true),
            defaultPlaybackSpeed = prefs.getFloat("defaultPlaybackSpeed", 1.0f),
            maxDownloadCount = prefs.getInt("maxDownloadCount", 25),
            preferredSubtitleLang = prefs.getString("preferredSubtitleLang", "eng") ?: "eng",
            languages = prefs.getStringSet("languages", setOf("all"))?.toSet() ?: setOf("all"),
            providers = prefs.getStringSet("providers", DEFAULT_PROVIDERS)?.toSet() ?: DEFAULT_PROVIDERS,
            qualityExclusions = prefs.getStringSet("qualityExclusions", setOf("cam", "scr"))?.toSet() ?: setOf("cam", "scr"),
            sortBy = prefs.getString("sortBy", "qualityseeders") ?: "qualityseeders",
            debridProvider = prefs.getString("debridProvider", "none") ?: "none",
            debridApiKey = prefs.getString("debridApiKey", "") ?: "",
            tmdbApiKey = prefs.getString("tmdbApiKey", "") ?: "",
        )
    }

    private fun save(s: AppSettings) {
        prefs.edit()
            .putBoolean("pureBlackOled", s.pureBlackOled)
            .putString("themeMode", s.themeMode)
            .putBoolean("glassEffects", s.glassEffects)
            .putString("defaultServerId", s.defaultServerId)
            .putBoolean("shieldStrict", s.shieldStrict)
            .putInt("skipSeconds", s.skipSeconds)
            .putBoolean("autoPlayNext", s.autoPlayNext)
            .putFloat("defaultPlaybackSpeed", s.defaultPlaybackSpeed)
            .putInt("maxDownloadCount", s.maxDownloadCount)
            .putString("preferredSubtitleLang", s.preferredSubtitleLang)
            .putStringSet("languages", s.languages)
            .putStringSet("providers", s.providers)
            .putStringSet("qualityExclusions", s.qualityExclusions)
            .putString("sortBy", s.sortBy)
            .putString("debridProvider", s.debridProvider)
            .putString("debridApiKey", s.debridApiKey)
            .putString("tmdbApiKey", s.tmdbApiKey)
            .apply()
    }
}
