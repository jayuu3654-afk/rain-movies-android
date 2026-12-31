package com.rainmovies.app.data.remote

import com.rainmovies.app.data.model.AppSettings
import com.rainmovies.app.data.model.MediaDetail
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.model.SubtitleTrack
import com.rainmovies.core.AppResult
import com.rainmovies.core.withRetry

/**
 * Unified catalog repository that prefers the user's TMDB v3 API key when configured
 * and seamlessly falls back to Cinemeta (RainApiClient) with retry & error wrapping.
 */
class CatalogRepository(
    private val cinemeta: RainApiClient,
    private val tmdb: TmdbClient,
    private val subtitles: SubtitleProvider,
) {
    suspend fun getTrending(type: String, settings: AppSettings, page: Int = 1): AppResult<List<MediaSummary>> {
        val key = settings.tmdbApiKey.trim()
        if (key.isNotBlank()) {
            val res = if (type == "series") tmdb.getTrendingTv(key, page) else tmdb.getTrendingMovies(key, page)
            if (res is AppResult.Success && res.data.isNotEmpty()) return res
        }
        val skip = ((page - 1).coerceAtLeast(0)) * 20
        return withRetry(attempts = 2) { cinemeta.getCatalog(type, "top", skip = skip) }
    }

    suspend fun getPopular(type: String, settings: AppSettings, page: Int = 1): AppResult<List<MediaSummary>> {
        val key = settings.tmdbApiKey.trim()
        if (key.isNotBlank()) {
            val res = if (type == "series") tmdb.getPopularTv(key, page) else tmdb.getPopularMovies(key, page)
            if (res is AppResult.Success && res.data.isNotEmpty()) return res
        }
        val skip = ((page - 1).coerceAtLeast(0)) * 20
        return withRetry(attempts = 2) { cinemeta.getCatalog(type, "top", skip = skip) }
    }

    suspend fun getTopRated(type: String, settings: AppSettings, page: Int = 1): AppResult<List<MediaSummary>> {
        val key = settings.tmdbApiKey.trim()
        if (key.isNotBlank()) {
            val res = if (type == "series") tmdb.getTopRatedTv(key, page) else tmdb.getTopRatedMovies(key, page)
            if (res is AppResult.Success && res.data.isNotEmpty()) return res
        }
        val skip = ((page - 1).coerceAtLeast(0)) * 20
        return withRetry(attempts = 2) { cinemeta.getCatalog(type, "imdbRating", skip = skip) }
    }

    suspend fun search(query: String, settings: AppSettings): AppResult<List<MediaSummary>> {
        val clean = query.trim()
        if (clean.isBlank()) return AppResult.Success(emptyList())
        val key = settings.tmdbApiKey.trim()
        if (key.isNotBlank()) {
            val tmdbRes = tmdb.searchMulti(clean, key)
            if (tmdbRes is AppResult.Success && tmdbRes.data.isNotEmpty()) return tmdbRes
        }
        return withRetry(attempts = 2) { cinemeta.search(clean) }
    }

    suspend fun getDetail(type: String, id: String, settings: AppSettings): AppResult<MediaDetail> {
        val key = settings.tmdbApiKey.trim()
        if (id.startsWith("tmdb:") && key.isNotBlank()) {
            val tmdbId = id.substringAfterLast(":").toIntOrNull()
            if (tmdbId != null) {
                return tmdb.getDetail(type, tmdbId, key)
            }
        }
        return withRetry(attempts = 2) { cinemeta.getDetail(type, id) }
    }

    suspend fun getSubtitles(
        type: String,
        imdbId: String,
        season: Int = 1,
        episode: Int = 1,
        settings: AppSettings,
    ): AppResult<List<SubtitleTrack>> = subtitles.getSubtitles(
        type = type,
        imdbId = imdbId,
        season = season,
        episode = episode,
        preferredLang = settings.preferredSubtitleLang,
    )

    fun clearAllCaches() {
        tmdb.clearCache()
        subtitles.clearCache()
    }
}
