package com.rainmovies.domain.model

/**
 * Echo Music–style theme options for RainMoviesAndroid.
 */
enum class ThemeMode(val id: String, val label: String) {
    OLED("oled", "OLED Black"),
    CHARCOAL("charcoal", "Charcoal Dark"),
    NOTHING("nothing", "Nothing Mono");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: OLED
    }
}

/**
 * Automatic offline cache / download limit presets (matches Echo Music EnumDialog pattern).
 */
enum class DownloadLimit(val count: Int, val label: String) {
    TEN(10, "10 items"),
    TWENTY_FIVE(25, "25 items"),
    FIFTY(50, "50 items"),
    HUNDRED(100, "100 items"),
    UNLIMITED(-1, "Unlimited");

    companion object {
        fun fromCount(count: Int): DownloadLimit =
            entries.firstOrNull { it.count == count } ?: TWENTY_FIVE
    }
}

/**
 * Custom user-created collection (e.g., "Weekend Sci-Fi", "Anime Hindi").
 */
data class MediaCollection(
    val id: String,
    val name: String,
    val itemIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Tracks a single episode watched state inside a series.
 */
data class WatchedEpisodeKey(
    val imdbId: String,
    val season: Int,
    val episode: Int,
) {
    fun asStorageKey(): String = "$imdbId:s${season}e$episode"
}

/**
 * Lightweight backup summary returned after importing/exporting local data.
 */
data class BackupSummary(
    val watchlistCount: Int,
    val historyCount: Int,
    val collectionsCount: Int,
    val watchedEpisodesCount: Int,
)
