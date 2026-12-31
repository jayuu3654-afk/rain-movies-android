package com.rainmovies.app.data.model

data class MediaSummary(
    val id: String,
    val type: String, // "movie" or "series"
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val description: String = "",
    val year: String = "",
    val imdbRating: String? = null,
    val runtime: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val country: String? = null,
)

data class Episode(
    val id: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val overview: String = "",
    val thumbnail: String? = null,
)

data class MediaDetail(
    val summary: MediaSummary,
    val episodes: List<Episode> = emptyList(),
)

data class ParsedStream(
    val id: String,
    val filename: String,
    val provider: String,
    val resolution: String,
    val resolutionRank: Int,
    val quality: String,
    val hdr: List<String>,
    val codec: String,
    val audio: String,
    val seeders: Int,
    val sizeText: String,
    val languages: List<String>,
    val isCached: Boolean,
    val debridTag: String? = null,
    val infoHash: String? = null,
    val directUrl: String? = null,
    val magnetUrl: String? = null,
    val stremioUrl: String? = null,
    val vlcUrl: String? = null,
)

data class SubtitleTrack(
    val id: String,
    val url: String,
    val lang: String,
    val langLabel: String,
)

data class EmbedServer(
    val id: String,
    val label: String,
    val url: String,
    val source: String, // "global" or "toonstream"
    val tag: String,    // DEFAULT, HINDI, VERIFIED, HD, BACKUP
    val rank: Int,
)

data class WatchlistEntry(
    val imdbId: String,
    val type: String,
    val title: String,
    val poster: String? = null,
    val year: String = "",
    val rating: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

data class WatchHistoryEntry(
    val imdbId: String,
    val type: String,
    val title: String,
    val poster: String? = null,
    val season: Int = 1,
    val episode: Int = 1,
    val episodeTitle: String? = null,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastWatchedAt: Long = System.currentTimeMillis(),
)

data class AppSettings(
    val pureBlackOled: Boolean = true,
    val themeMode: String = "oled", // "oled" | "charcoal" | "nothing"
    val glassEffects: Boolean = true,
    val defaultServerId: String = "nontongo",
    val shieldStrict: Boolean = true,
    val skipSeconds: Int = 10,
    val autoPlayNext: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val maxDownloadCount: Int = 25, // -1 = unlimited
    val preferredSubtitleLang: String = "eng",
    val languages: Set<String> = setOf("all"),
    val providers: Set<String> = DEFAULT_PROVIDERS,
    val qualityExclusions: Set<String> = setOf("cam", "scr"),
    val sortBy: String = "qualityseeders",
    val debridProvider: String = "none",
    val debridApiKey: String = "",
    val tmdbApiKey: String = "",
)

val DEFAULT_PROVIDERS = setOf(
    "yts", "eztv", "rarbg", "1337x", "thepiratebay", "kickasstorrents",
    "torrentgalaxy", "magnetdl", "horriblesubs", "nyaasi", "tokyotosho",
    "anidex", "rutor", "rutracker", "comando", "bludv", "micoleaodublado",
    "mejorTorrent", "wolfmax4k", "cinecalidad",
)
