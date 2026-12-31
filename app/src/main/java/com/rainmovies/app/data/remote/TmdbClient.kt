package com.rainmovies.app.data.remote

import com.rainmovies.app.data.model.Episode
import com.rainmovies.app.data.model.MediaDetail
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.core.AppResult
import com.rainmovies.core.withRetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class VideoTrailer(
    val key: String,
    val name: String,
    val site: String,
    val type: String,
) {
    val youtubeUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true) && key.isNotBlank()) {
            "https://www.youtube.com/watch?v=$key"
        } else null
}

data class WatchProviderItem(
    val id: Int,
    val name: String,
    val logoUrl: String?,
)

data class WatchProvidersInfo(
    val region: String,
    val link: String?,
    val flatrate: List<WatchProviderItem> = emptyList(),
    val free: List<WatchProviderItem> = emptyList(),
    val ads: List<WatchProviderItem> = emptyList(),
    val rent: List<WatchProviderItem> = emptyList(),
    val buy: List<WatchProviderItem> = emptyList(),
) {
    val isEmpty: Boolean
        get() = flatrate.isEmpty() && free.isEmpty() && ads.isEmpty() && rent.isEmpty() && buy.isEmpty()
}

/**
 * TMDB v3 API adapter (uses the user's own API key from Settings -> tmdbApiKey).
 * Covers the standard TMDB v3 catalog, search, discover, detail, season, videos,
 * external_ids, and similar endpoints with TTL caching and retry.
 */
class TmdbClient {
    private val baseUrl = "https://api.themoviedb.org/3"
    private val imageBase = "https://image.tmdb.org/t/p"
    private val cacheTtlMs = 10 * 60 * 1000L // 10 min

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(val body: String, val savedAt: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private suspend fun getJson(path: String, apiKey: String): JSONObject = withContext(Dispatchers.IO) {
        val separator = if (path.contains("?")) "&" else "?"
        val url = "$baseUrl$path${separator}api_key=${URLEncoder.encode(apiKey.trim(), "UTF-8")}"
        val now = System.currentTimeMillis()
        cache[url]?.let { entry ->
            if (now - entry.savedAt < cacheTtlMs) {
                return@withContext JSONObject(entry.body)
            }
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "RainMoviesAndroid/1.0")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("TMDB HTTP ${res.code}")
            val body = res.body?.string().orEmpty()
            cache[url] = CacheEntry(body, now)
            JSONObject(body)
        }
    }

    fun clearCache() = cache.clear()

    private fun mapItem(o: JSONObject, fallbackType: String): MediaSummary {
        val rawType = o.optString("media_type").ifBlank { fallbackType }
        val type = if (rawType == "tv" || rawType == "series") "series" else "movie"
        val id = o.optInt("id", 0)
        val title = o.optString("title").ifBlank { o.optString("name", "Untitled") }
        val date = o.optString("release_date").ifBlank { o.optString("first_air_date", "") }
        val posterPath = o.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
        val backdropPath = o.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
        val vote = o.optDouble("vote_average", 0.0)
        return MediaSummary(
            id = "tmdb:$type:$id",
            type = type,
            name = title,
            poster = posterPath?.let { "$imageBase/w500$it" },
            background = backdropPath?.let { "$imageBase/w1280$it" },
            description = o.optString("overview", ""),
            year = date.split("-").firstOrNull()?.trim().orEmpty(),
            imdbRating = if (vote > 0.0) String.format("%.1f", vote) else null,
        )
    }

    private suspend fun getList(path: String, fallbackType: String, apiKey: String): AppResult<List<MediaSummary>> =
        withRetry(attempts = 2) {
            val json = getJson(path, apiKey)
            val arr = json.optJSONArray("results") ?: return@withRetry emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val mediaType = o.optString("media_type")
                    if (mediaType == "person") continue
                    add(mapItem(o, fallbackType))
                }
            }
        }

    suspend fun getTrendingMovies(apiKey: String, page: Int = 1) =
        getList("/trending/movie/week?page=$page", "movie", apiKey)

    suspend fun getPopularMovies(apiKey: String, page: Int = 1) =
        getList("/movie/popular?page=$page", "movie", apiKey)

    suspend fun getNowPlayingMovies(apiKey: String, page: Int = 1) =
        getList("/movie/now_playing?page=$page", "movie", apiKey)

    suspend fun getTopRatedMovies(apiKey: String, page: Int = 1) =
        getList("/movie/top_rated?page=$page", "movie", apiKey)

    suspend fun getUpcomingMovies(apiKey: String, page: Int = 1) =
        getList("/movie/upcoming?page=$page", "movie", apiKey)

    suspend fun getTrendingTv(apiKey: String, page: Int = 1) =
        getList("/trending/tv/week?page=$page", "tv", apiKey)

    suspend fun getPopularTv(apiKey: String, page: Int = 1) =
        getList("/tv/popular?page=$page", "tv", apiKey)

    suspend fun getTopRatedTv(apiKey: String, page: Int = 1) =
        getList("/tv/top_rated?page=$page", "tv", apiKey)

    suspend fun getAiringTodayTv(apiKey: String, page: Int = 1) =
        getList("/tv/airing_today?page=$page", "tv", apiKey)

    suspend fun getOnTheAirTv(apiKey: String, page: Int = 1) =
        getList("/tv/on_the_air?page=$page", "tv", apiKey)

    suspend fun searchMulti(query: String, apiKey: String, page: Int = 1): AppResult<List<MediaSummary>> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        if (q.isBlank()) return AppResult.Success(emptyList())
        return getList("/search/multi?query=$q&page=$page", "movie", apiKey)
    }

    suspend fun discover(
        type: String,
        apiKey: String,
        genreIds: String? = null,
        year: Int? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1,
    ): AppResult<List<MediaSummary>> {
        val t = if (type == "series" || type == "tv") "tv" else "movie"
        val params = buildString {
            append("?sort_by=${URLEncoder.encode(sortBy, "UTF-8")}&page=$page")
            if (!genreIds.isNullOrBlank()) append("&with_genres=${URLEncoder.encode(genreIds, "UTF-8")}")
            if (year != null) {
                if (t == "movie") append("&primary_release_year=$year")
                else append("&first_air_date_year=$year")
            }
        }
        return getList("/discover/$t$params", t, apiKey)
    }

    suspend fun getSimilar(type: String, tmdbId: Int, apiKey: String): AppResult<List<MediaSummary>> {
        val t = if (type == "series" || type == "tv") "tv" else "movie"
        return getList("/$t/$tmdbId/similar", t, apiKey)
    }

    suspend fun getVideos(type: String, tmdbId: Int, apiKey: String): AppResult<List<VideoTrailer>> =
        withRetry(attempts = 2) {
            val t = if (type == "series" || type == "tv") "tv" else "movie"
            val json = getJson("/$t/$tmdbId/videos", apiKey)
            val arr = json.optJSONArray("results") ?: return@withRetry emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        VideoTrailer(
                            key = o.optString("key"),
                            name = o.optString("name"),
                            site = o.optString("site"),
                            type = o.optString("type"),
                        ),
                    )
                }
            }
        }

    suspend fun getImdbId(type: String, tmdbId: Int, apiKey: String): AppResult<String?> =
        withRetry(attempts = 2) {
            val t = if (type == "series" || type == "tv") "tv" else "movie"
            val json = getJson("/$t/$tmdbId/external_ids", apiKey)
            json.optString("imdb_id").takeIf { it.startsWith("tt") }
        }

    suspend fun getTvSeasonEpisodes(
        tmdbId: Int,
        seasonNumber: Int,
        apiKey: String,
        imdbIdForKey: String? = null,
    ): AppResult<List<Episode>> = withRetry(attempts = 2) {
        val json = getJson("/tv/$tmdbId/season/$seasonNumber", apiKey)
        val arr = json.optJSONArray("episodes") ?: return@withRetry emptyList()
        val idPrefix = imdbIdForKey ?: "tmdb:series:$tmdbId"
        buildList {
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                val epNum = e.optInt("episode_number", i + 1)
                val stillPath = e.optString("still_path").takeIf { it.isNotBlank() && it != "null" }
                add(
                    Episode(
                        id = "$idPrefix:$seasonNumber:$epNum",
                        season = seasonNumber,
                        episode = epNum,
                        title = e.optString("name", "Episode $epNum"),
                        overview = e.optString("overview", ""),
                        thumbnail = stillPath?.let { "$imageBase/w500$it" },
                    ),
                )
            }
        }
    }

    suspend fun getDetail(type: String, tmdbId: Int, apiKey: String): AppResult<MediaDetail> =
        withRetry(attempts = 2) {
            val t = if (type == "series" || type == "tv") "tv" else "movie"
            val json = getJson("/$t/$tmdbId", apiKey)
            val base = mapItem(json, t)
            val genres = mutableListOf<String>()
            json.optJSONArray("genres")?.let { a ->
                for (i in 0 until a.length()) a.optJSONObject(i)?.optString("name")?.let { genres.add(it) }
            }
            val runtime = when (t) {
                "movie" -> json.optInt("runtime", 0).takeIf { it > 0 }?.let { "${it}m" }
                else -> json.optInt("number_of_seasons", 0).takeIf { it > 0 }?.let { "$it seasons" }
            }
            MediaDetail(
                summary = base.copy(genres = genres, runtime = runtime),
                episodes = emptyList(),
            )
        }

    /**
     * Where-to-watch availability (JustWatch data via TMDB v3).
     * Note: Attribute TMDB/JustWatch in UI when displaying this data.
     */
    suspend fun getWatchProviders(
        type: String,
        tmdbId: Int,
        apiKey: String,
        region: String = "IN",
    ): AppResult<WatchProvidersInfo> = withRetry(attempts = 2) {
        val t = if (type == "series" || type == "tv") "tv" else "movie"
        val json = getJson("/$t/$tmdbId/watch/providers", apiKey)
        val results = json.optJSONObject("results")
        val regionCode = region.uppercase()
        val regionObj = results?.optJSONObject(regionCode)
            ?: results?.optJSONObject("US")
            ?: return@withRetry WatchProvidersInfo(region = regionCode, link = null)

        fun parseList(key: String): List<WatchProviderItem> {
            val arr = regionObj.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val logo = o.optString("logo_path").takeIf { it.isNotBlank() && it != "null" }
                    add(
                        WatchProviderItem(
                            id = o.optInt("provider_id", 0),
                            name = o.optString("provider_name", "Provider"),
                            logoUrl = logo?.let { "$imageBase/w154$it" },
                        ),
                    )
                }
            }
        }

        WatchProvidersInfo(
            region = if (results?.has(regionCode) == true) regionCode else "US",
            link = regionObj.optString("link").takeIf { it.isNotBlank() },
            flatrate = parseList("flatrate"),
            free = parseList("free"),
            ads = parseList("ads"),
            rent = parseList("rent"),
            buy = parseList("buy"),
        )
    }
}
