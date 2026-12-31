package com.rainmovies.app.data.remote

import com.rainmovies.app.data.model.AppSettings
import com.rainmovies.app.data.model.Episode
import com.rainmovies.app.data.model.MediaDetail
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.model.ParsedStream
import com.rainmovies.app.data.model.SubtitleTrack
import com.rainmovies.app.data.parser.StreamParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class RainApiClient(cacheDir: File? = null) {
    private val client = OkHttpClient.Builder()
        .apply {
            if (cacheDir != null) {
                cache(Cache(File(cacheDir, "rain_http_cache"), 25L * 1024 * 1024))
            }
        }
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cinemeta = "https://v3-cinemeta.strem.io"
    private val torrentio = "https://torrentio.strem.fun"
    private val opensubs = "https://opensubtitles-v3.strem.io"
    private val movieboxApi = "https://rain-moviebox-api.vercel.app"

    private data class CacheEntry<T>(val data: T, val expiresAt: Long)

    private val catalogCache = ConcurrentHashMap<String, CacheEntry<List<MediaSummary>>>()
    private val detailCache = ConcurrentHashMap<String, CacheEntry<MediaDetail>>()
    private val worldCache = ConcurrentHashMap<String, CacheEntry<List<MediaSummary>>>()
    private val ttlMs = 15L * 60 * 1000 // 15 min in-memory cache

    private suspend fun getJson(url: String, maxAgeSeconds: Int = 600): JSONObject = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "RainMoviesAndroid/1.0")
            .cacheControl(CacheControl.Builder().maxAge(maxAgeSeconds, TimeUnit.SECONDS).build())
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}")
            JSONObject(res.body?.string().orEmpty())
        }
    }

    fun getCachedCatalog(
        type: String,
        catalog: String = "top",
        genre: String? = null,
        skip: Int = 0,
    ): List<MediaSummary>? {
        val key = "$type|$catalog|${genre ?: "All"}|$skip"
        return catalogCache[key]?.data
    }

    fun getCachedWorldTitles(langCode: String, type: String): List<MediaSummary>? {
        return worldCache["$langCode|$type"]?.data
    }

    fun getCachedMovieBoxCatalog(section: String = "movies"): List<MediaSummary>? {
        return catalogCache["moviebox|$section"]?.data
    }

    suspend fun getMovieBoxCatalog(section: String = "movies"): List<MediaSummary> = withContext(Dispatchers.IO) {
        val key = "moviebox|$section"
        val now = System.currentTimeMillis()
        catalogCache[key]?.let { if (it.expiresAt > now) return@withContext it.data }

        if (section == "all") {
            val json = getJson("$movieboxApi/home", maxAgeSeconds = 900)
            val secs = json.optJSONArray("sections") ?: return@withContext emptyList()
            val blocked = setOf("Adult Animation", "BL Story")
            val seen = mutableSetOf<String>()
            val out = mutableListOf<MediaSummary>()
            for (i in 0 until secs.length()) {
                val sec = secs.getJSONObject(i)
                val secName = sec.optString("section")
                if (blocked.any { secName.contains(it, ignoreCase = true) }) continue
                val items = sec.optJSONArray("items") ?: continue
                for (j in 0 until items.length()) {
                    val o = items.getJSONObject(j)
                    val name = o.optString("name")
                    if (name.isBlank()) continue
                    val subjectId = o.optString("subject_id")
                    if (subjectId.isBlank()) continue
                    if (!seen.add(subjectId)) continue
                    val slug = o.optString("slug")
                    val isTv = secName.contains("Series", ignoreCase = true) ||
                        secName.contains("Drama", ignoreCase = true) ||
                        secName.contains("Anime", ignoreCase = true) ||
                        secName.contains("Shows", ignoreCase = true)
                    out.add(
                        MediaSummary(
                            id = "mb:$subjectId:$slug",
                            type = if (isTv) "series" else "movie",
                            name = name,
                            poster = o.optString("poster_url").ifBlank { null },
                            imdbRating = o.optString("rating").ifBlank { null },
                            year = secName.take(18),
                        )
                    )
                }
            }
            if (out.isNotEmpty()) {
                catalogCache[key] = CacheEntry(out, now + ttlMs)
            }
            return@withContext out
        }

        val json = getJson("$movieboxApi/$section", maxAgeSeconds = 600)
        val arr = json.optJSONArray("items") ?: return@withContext emptyList()
        val list = (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val name = o.optString("name").ifBlank { return@mapNotNull null }
            val subjectId = o.optString("subject_id").ifBlank { return@mapNotNull null }
            val slug = o.optString("slug")
            val isTv = section == "tv-series"
            MediaSummary(
                id = "mb:$subjectId:$slug",
                type = if (isTv) "series" else "movie",
                name = name,
                poster = o.optString("poster_url").ifBlank { null },
                imdbRating = o.optString("rating").ifBlank { null },
                year = o.optString("badge").ifBlank { "MovieBox" },
            )
        }
        if (list.isNotEmpty()) {
            catalogCache[key] = CacheEntry(list, now + ttlMs)
        }
        list
    }

    suspend fun getMovieBoxPage(section: String, page: Int = 1): List<MediaSummary> = withContext(Dispatchers.IO) {
        val key = "moviebox|$section|p$page"
        val now = System.currentTimeMillis()
        catalogCache[key]?.let { if (it.expiresAt > now) return@withContext it.data }

        val json = getJson("$movieboxApi/$section?page=$page", maxAgeSeconds = 600)
        val arr = json.optJSONArray("items") ?: return@withContext emptyList()
        val isTv = section == "tv-series"
        val out = mutableListOf<MediaSummary>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("name")
            if (name.isBlank()) continue
            val subjectId = o.optString("subject_id")
            if (subjectId.isBlank()) continue
            val slug = o.optString("slug")
            out.add(
                MediaSummary(
                    id = "mb:$subjectId:$slug",
                    type = if (isTv) "series" else "movie",
                    name = name,
                    poster = o.optString("poster_url").ifBlank { null },
                    imdbRating = o.optString("rating").ifBlank { null },
                    year = o.optString("badge").ifBlank { "MovieBox" },
                )
            )
        }
        if (out.isNotEmpty()) {
            catalogCache[key] = CacheEntry(out, now + ttlMs)
        }
        out
    }

    suspend fun searchMovieBox(query: String, page: Int = 1): List<MediaSummary> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = runCatching { getJson("$movieboxApi/search?q=$q&page=$page", maxAgeSeconds = 600) }.getOrNull()
            ?: return@withContext emptyList()
        val arr = json.optJSONArray("items") ?: return@withContext emptyList()
        val out = mutableListOf<MediaSummary>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("name")
            if (name.isBlank()) continue
            val subjectId = o.optString("subject_id")
            if (subjectId.isBlank()) continue
            val slug = o.optString("slug")
            out.add(
                MediaSummary(
                    id = "mb:$subjectId:$slug",
                    type = "movie",
                    name = name,
                    poster = o.optString("poster_url").ifBlank { null },
                    imdbRating = o.optString("rating").ifBlank { null },
                    year = "MovieBox",
                )
            )
        }
        out
    }

    private fun parseSummary(o: JSONObject, fallbackType: String): MediaSummary {
        val release = o.optString("releaseInfo", o.optString("year", ""))
        val genres = mutableListOf<String>()
        o.optJSONArray("genres")?.let { a -> for (i in 0 until a.length()) genres.add(a.optString(i)) }
        val cast = mutableListOf<String>()
        o.optJSONArray("cast")?.let { a -> for (i in 0 until a.length()) cast.add(a.optString(i)) }
        return MediaSummary(
            id = o.optString("id", ""),
            type = o.optString("type", fallbackType).ifBlank { fallbackType },
            name = o.optString("name", "Untitled"),
            poster = o.optString("poster").ifBlank { null },
            background = o.optString("background").ifBlank { null },
            description = o.optString("description", ""),
            year = release.split("–", "-").firstOrNull()?.trim().orEmpty(),
            imdbRating = o.optString("imdbRating").ifBlank { null },
            runtime = o.optString("runtime").ifBlank { null },
            genres = genres,
            cast = cast,
            country = o.optString("country").ifBlank { null },
        )
    }

    suspend fun getCatalog(
        type: String,
        catalog: String = "top",
        genre: String? = null,
        skip: Int = 0,
    ): List<MediaSummary> {
        val key = "$type|$catalog|${genre ?: "All"}|$skip"
        val now = System.currentTimeMillis()
        catalogCache[key]?.let { if (it.expiresAt > now) return it.data }

        val extras = mutableListOf<String>()
        if (!genre.isNullOrBlank() && genre != "All") {
            extras.add("genre=${URLEncoder.encode(genre, "UTF-8")}")
        }
        if (skip > 0) extras.add("skip=$skip")
        val extra = if (extras.isNotEmpty()) "/${extras.joinToString("&")}" else ""
        val json = getJson("$cinemeta/catalog/$type/$catalog$extra.json")
        val metas = json.optJSONArray("metas") ?: return emptyList()
        val list = (0 until metas.length()).mapNotNull { i ->
            val m = parseSummary(metas.getJSONObject(i), type)
            if (m.id.isNotBlank()) m else null
        }
        if (list.isNotEmpty()) {
            catalogCache[key] = CacheEntry(list, now + ttlMs)
        }
        return list
    }

    suspend fun search(query: String): List<MediaSummary> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        if (q.isBlank()) return@withContext emptyList()
        val mJob = async { runCatching { getJson("$cinemeta/catalog/movie/top/search=$q.json") }.getOrNull() }
        val sJob = async { runCatching { getJson("$cinemeta/catalog/series/top/search=$q.json") }.getOrNull() }
        val seen = mutableSetOf<String>()
        val out = mutableListOf<MediaSummary>()
        listOf(mJob.await() to "movie", sJob.await() to "series").forEach { (json, type) ->
            val arr = json?.optJSONArray("metas") ?: return@forEach
            for (i in 0 until arr.length()) {
                val item = parseSummary(arr.getJSONObject(i), type)
                if (item.id.isNotBlank() && seen.add(item.id)) out.add(item)
            }
        }
        out
    }

    suspend fun getDetail(type: String, imdbId: String): MediaDetail {
        val key = "$type|$imdbId"
        val now = System.currentTimeMillis()
        detailCache[key]?.let { if (it.expiresAt > now) return it.data }

        if (imdbId.startsWith("mb:")) {
            val parts = imdbId.split(":", limit = 3)
            val slug = parts.getOrNull(2).orEmpty()
            val json = getJson("$movieboxApi/detail/${URLEncoder.encode(slug, "UTF-8")}", maxAgeSeconds = 1800)
            val subj = json.optJSONObject("data")?.optJSONObject("subject") ?: JSONObject()
            val cover = subj.optJSONObject("cover")?.optString("url").orEmpty().ifBlank { null }
            val genres = subj.optString("genre").split(",").map { it.trim() }.filter { it.isNotBlank() }
            val summary = MediaSummary(
                id = imdbId,
                type = if (subj.optInt("subjectType", 1) == 2) "series" else "movie",
                name = subj.optString("title", "MovieBox Title"),
                poster = cover,
                background = cover,
                description = subj.optString("description", ""),
                year = subj.optString("releaseDate", "").take(4),
                imdbRating = subj.optString("imdbRatingValue").ifBlank { null },
                genres = genres,
            )
            val detail = MediaDetail(summary, emptyList())
            detailCache[key] = CacheEntry(detail, now + ttlMs)
            return detail
        }

        val json = getJson("$cinemeta/meta/$type/${URLEncoder.encode(imdbId, "UTF-8")}.json", maxAgeSeconds = 3600)
        val meta = json.getJSONObject("meta")
        val summary = parseSummary(meta, type)
        val eps = mutableListOf<Episode>()
        meta.optJSONArray("videos")?.let { arr ->
            for (i in 0 until arr.length()) {
                val v = arr.getJSONObject(i)
                val s = v.optInt("season", 0)
                val e = v.optInt("episode", v.optInt("number", 0))
                if (s > 0 && e > 0) {
                    eps.add(
                        Episode(
                            id = v.optString("id", "$imdbId:$s:$e"),
                            season = s,
                            episode = e,
                            title = v.optString("title", v.optString("name", "Episode $e")),
                            overview = v.optString("overview", v.optString("description", "")),
                            thumbnail = v.optString("thumbnail").ifBlank { null },
                        )
                    )
                }
            }
        }
        val detail = MediaDetail(summary, eps.sortedWith(compareBy({ it.season }, { it.episode })))
        detailCache[key] = CacheEntry(detail, now + ttlMs)
        return detail
    }

    suspend fun getWorldTitles(langCode: String, type: String, tmdbKey: String): List<MediaSummary> =
        withContext(Dispatchers.IO) {
            val key = "$langCode|$type"
            val now = System.currentTimeMillis()
            if (tmdbKey.isBlank()) {
                worldCache[key]?.let { if (it.expiresAt > now) return@withContext it.data }
            }

            if (tmdbKey.isNotBlank()) {
                val discovered = runCatching {
                    val endpoint = if (type == "series") "tv" else "movie"
                    val json = getJson(
                        "https://api.themoviedb.org/3/discover/$endpoint?api_key=${URLEncoder.encode(tmdbKey, "UTF-8")}&with_original_language=$langCode&sort_by=popularity.desc&page=1"
                    )
                    val results = json.optJSONArray("results") ?: JSONArray()
                    (0 until minOf(results.length(), 15)).map { idx ->
                        async {
                            val r = results.getJSONObject(idx)
                            val ext = runCatching {
                                getJson("https://api.themoviedb.org/3/$endpoint/${r.getInt("id")}/external_ids?api_key=${URLEncoder.encode(tmdbKey, "UTF-8")}")
                            }.getOrNull()
                            val imdb = ext?.optString("imdb_id")?.ifBlank { null } ?: return@async null
                            val rel = r.optString("release_date", r.optString("first_air_date", ""))
                            MediaSummary(
                                id = imdb,
                                type = type,
                                name = r.optString("title", r.optString("name", "Untitled")),
                                poster = r.optString("poster_path").takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" },
                                background = r.optString("backdrop_path").takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/original$it" },
                                description = r.optString("overview", ""),
                                year = rel.take(4),
                                imdbRating = r.optDouble("vote_average", 0.0).takeIf { it > 0 }?.let { String.format("%.1f", it) },
                            )
                        }
                    }.awaitAll().filterNotNull()
                }.getOrNull()
                if (!discovered.isNullOrEmpty()) {
                    worldCache[key] = CacheEntry(discovered, now + ttlMs)
                    return@withContext discovered
                }
            }

            val lang = CatalogData.WORLD_LANGUAGES.firstOrNull { it.code == langCode }
                ?: CatalogData.WORLD_LANGUAGES.first()
            val ids = if (type == "series") lang.series else lang.movies

            // Run curated IMDb lookups + Cinemeta language search in parallel for 20-40+ rich unique titles
            val curatedJob = async {
                ids.map { id ->
                    async { runCatching { getDetail(type, id).summary }.getOrNull() }
                }.awaitAll().filterNotNull()
            }
            val searchJob = async {
                val query = when (langCode) {
                    "hi" -> if (type == "series") "Hindi" else "Bollywood"
                    "ja" -> if (type == "series") "Anime" else "Japanese"
                    "ko" -> if (type == "series") "Korean" else "Korea"
                    else -> lang.label
                }
                val encoded = URLEncoder.encode(query, "UTF-8")
                runCatching {
                    val json = getJson("$cinemeta/catalog/$type/top/search=$encoded.json", maxAgeSeconds = 1800)
                    val arr = json.optJSONArray("metas") ?: JSONArray()
                    (0 until arr.length()).mapNotNull { i ->
                        val m = parseSummary(arr.getJSONObject(i), type)
                        if (m.id.isNotBlank()) m else null
                    }
                }.getOrDefault(emptyList())
            }

            val list = (curatedJob.await() + searchJob.await())
                .distinctBy { it.id }
                .filter { !it.poster.isNullOrBlank() }
            if (list.isNotEmpty()) {
                worldCache[key] = CacheEntry(list, now + ttlMs)
            }
            list
        }

    suspend fun getStreams(
        type: String,
        imdbId: String,
        settings: AppSettings,
        season: Int? = null,
        episode: Int? = null,
    ): List<ParsedStream> {
        val parts = mutableListOf<String>()
        if (settings.providers.isNotEmpty()) parts.add("providers=${settings.providers.joinToString(",")}")
        if (settings.sortBy.isNotBlank()) parts.add("sort=${settings.sortBy}")
        if (settings.qualityExclusions.isNotEmpty()) parts.add("qualityfilter=${settings.qualityExclusions.joinToString(",")}")
        val langs = settings.languages.filter { it != "all" }
        if (langs.isNotEmpty()) parts.add("language=${langs.joinToString(",")}")
        if (settings.debridProvider != "none" && settings.debridApiKey.isNotBlank()) {
            parts.add("${settings.debridProvider}=${URLEncoder.encode(settings.debridApiKey.trim(), "UTF-8")}")
        }
        val config = parts.joinToString("|")
        val target = if (type == "series" && season != null && episode != null) "$imdbId:$season:$episode" else imdbId
        val url = if (config.isNotBlank()) "$torrentio/$config/stream/$type/$target.json" else "$torrentio/stream/$type/$target.json"
        val json = getJson(url)
        val arr = json.optJSONArray("streams") ?: return emptyList()
        return (0 until arr.length()).map { i -> StreamParser.parse(arr.getJSONObject(i), i, imdbId, type) }
    }

    suspend fun getSubtitles(
        type: String,
        imdbId: String,
        season: Int? = null,
        episode: Int? = null,
    ): List<SubtitleTrack> {
        val target = if (type == "series" && season != null && episode != null) "$imdbId:$season:$episode" else imdbId
        val json = getJson("$opensubs/subtitles/$type/$target.json")
        val arr = json.optJSONArray("subtitles") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val u = o.optString("url").ifBlank { return@mapNotNull null }
            val l = o.optString("lang", "unknown")
            SubtitleTrack(o.optString("id", "$l-$i"), u, l, l.uppercase())
        }
    }

    suspend fun getMovieBoxStreams(
        title: String,
        type: String,
        season: Int = 1,
        episode: Int = 1,
    ): List<ParsedStream> = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(title.trim(), "UTF-8")
        val searchJson = runCatching { getJson("$movieboxApi/search?q=$encoded", maxAgeSeconds = 600) }.getOrNull()
            ?: return@withContext emptyList()
        val items = searchJson.optJSONArray("items") ?: return@withContext emptyList()
        if (items.length() == 0) return@withContext emptyList()

        // Pick best matching title
        val normTitle = title.lowercase().replace(Regex("[^a-z0-9]"), "")
        var best: JSONObject = items.getJSONObject(0)
        for (i in 0 until minOf(items.length(), 8)) {
            val cand = items.getJSONObject(i)
            val candName = cand.optString("name").lowercase().replace(Regex("[^a-z0-9]"), "")
            if (candName == normTitle) {
                best = cand
                break
            }
        }
        val subjectId = best.optString("subject_id").ifBlank { return@withContext emptyList() }
        val slug = best.optString("slug").ifBlank { return@withContext emptyList() }
        val se = if (type == "series") season else 0
        val ep = if (type == "series") episode else 0

        val streamJson = runCatching {
            getJson(
                "$movieboxApi/api/stream/$subjectId?detail_path=${URLEncoder.encode(slug, "UTF-8")}&se=$se&ep=$ep",
                maxAgeSeconds = 300,
            )
        }.getOrNull() ?: return@withContext emptyList()

        val out = mutableListOf<ParsedStream>()
        val sources = streamJson.optJSONArray("sources") ?: JSONArray()
        for (i in 0 until sources.length()) {
            val s = sources.getJSONObject(i)
            val u = s.optString("url")
            if (u.isBlank()) continue
            val duration = s.optInt("duration", 0)
            // Skip short trailer/promo clips
            if (duration in 1..119) continue
            val resNum = s.optInt("resolution", 0)
            val resLabel = if (resNum >= 2160) "4K" else if (resNum > 0) "${resNum}p" else "HD"
            val bytes = s.optString("size").toLongOrNull() ?: 0L
            val sizeText = if (bytes > 0L) String.format("%.0f MB", bytes / (1024.0 * 1024.0)) else ""
            out.add(
                ParsedStream(
                    id = "mb-$subjectId-$i",
                    filename = "${best.optString("name", title)} · MovieBox $resLabel",
                    provider = "MovieBox",
                    resolution = resLabel,
                    resolutionRank = when {
                        resNum >= 2160 -> 4
                        resNum >= 1080 -> 3
                        resNum >= 720 -> 2
                        else -> 1
                    },
                    quality = s.optString("format", "MP4"),
                    hdr = emptyList(),
                    codec = s.optString("codec", "H264").uppercase(),
                    audio = "",
                    seeders = 999,
                    sizeText = sizeText,
                    languages = listOf("EN"),
                    isCached = true,
                    debridTag = "MOVIEBOX",
                    directUrl = u,
                )
            )
        }
        val hls = streamJson.optJSONArray("hls") ?: JSONArray()
        for (i in 0 until hls.length()) {
            val h = hls.optJSONObject(i)
            val u = h?.optString("url").orEmpty().ifBlank { hls.optString(i) }
            if (u.isBlank()) continue
            out.add(
                ParsedStream(
                    id = "mb-hls-$subjectId-$i",
                    filename = "${best.optString("name", title)} · MovieBox HLS",
                    provider = "MovieBox",
                    resolution = "HD",
                    resolutionRank = 2,
                    quality = "HLS",
                    hdr = emptyList(),
                    codec = "M3U8",
                    audio = "",
                    seeders = 999,
                    sizeText = "Adaptive",
                    languages = listOf("EN"),
                    isCached = true,
                    debridTag = "MOVIEBOX",
                    directUrl = u,
                )
            )
        }
        out
    }
}
