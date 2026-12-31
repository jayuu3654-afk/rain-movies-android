package com.rainmovies.app.data.remote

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

data class ArchiveStreamInfo(
    val identifier: String,
    val title: String,
    val directUrl: String,
    val format: String,
    val sizeBytes: Long,
    val durationSec: Double?,
)

/**
 * Public-domain film provider backed by Internet Archive's open JSON APIs
 * (same catalog concept as MovieTube — direct HTTPS MP4 playback in ExoPlayer,
 * zero ads, zero embeds, no backend server needed).
 *
 * Existing Cinemeta / TMDB / ServerEngine providers remain completely untouched.
 */
class ArchiveProvider {
    private val searchUrl = "https://archive.org/advancedsearch.php"
    private val metadataUrl = "https://archive.org/metadata"
    private val downloadUrl = "https://archive.org/download"
    private val imgUrl = "https://archive.org/services/img"
    private val cacheTtlMs = 15 * 60 * 1000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(val body: String, val savedAt: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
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
            if (!res.isSuccessful) throw IllegalStateException("Archive.org HTTP ${res.code}")
            val body = res.body?.string().orEmpty()
            cache[url] = CacheEntry(body, now)
            JSONObject(body)
        }
    }

    fun clearCache() = cache.clear()

    private fun posterFor(identifier: String): String = "$imgUrl/$identifier"

    private fun mapDoc(doc: JSONObject): MediaSummary? {
        val identifier = doc.optString("identifier").trim()
        if (identifier.isBlank()) return null
        val title = doc.optString("title", identifier).trim().ifBlank { identifier }
        val year = when (val y = doc.opt("year")) {
            is Number -> y.toInt().toString()
            is String -> y.trim().take(4)
            else -> ""
        }
        val desc = when (val d = doc.opt("description")) {
            is String -> d.replace(Regex("<[^>]*>"), "").trim()
            else -> ""
        }
        val rating = doc.optDouble("avg_rating", 0.0).takeIf { it > 0.0 }
            ?.let { String.format("%.1f", it) }
        return MediaSummary(
            id = "archive:$identifier",
            type = "movie",
            name = title,
            poster = posterFor(identifier),
            background = posterFor(identifier),
            description = desc,
            year = year,
            imdbRating = rating,
            genres = listOf("Public Domain", "Archive.org"),
        )
    }

    suspend fun getPopular(page: Int = 1, rows: Int = 24): AppResult<List<MediaSummary>> =
        withRetry(attempts = 2) {
            val query = URLEncoder.encode("collection:(feature_films) AND mediatype:(movies)", "UTF-8")
            val fields = "fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&fl[]=downloads&fl[]=avg_rating"
            val url = "$searchUrl?q=$query&$fields&sort[]=downloads+desc&rows=$rows&page=${page.coerceAtLeast(1)}&output=json"
            val docs = getJson(url).optJSONObject("response")?.optJSONArray("docs") ?: return@withRetry emptyList()
            buildList {
                for (i in 0 until docs.length()) {
                    docs.optJSONObject(i)?.let { mapDoc(it) }?.let { add(it) }
                }
            }
        }

    suspend fun search(queryText: String, page: Int = 1, rows: Int = 24): AppResult<List<MediaSummary>> {
        val clean = queryText.trim()
        if (clean.isBlank()) return AppResult.Success(emptyList())
        return withRetry(attempts = 2) {
            val safe = clean.replace("\"", "")
            val q = URLEncoder.encode(
                "collection:(feature_films) AND mediatype:(movies) AND title:($safe)",
                "UTF-8",
            )
            val fields = "fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&fl[]=downloads&fl[]=avg_rating"
            val url = "$searchUrl?q=$q&$fields&sort[]=downloads+desc&rows=$rows&page=${page.coerceAtLeast(1)}&output=json"
            val docs = getJson(url).optJSONObject("response")?.optJSONArray("docs") ?: return@withRetry emptyList()
            buildList {
                for (i in 0 until docs.length()) {
                    docs.optJSONObject(i)?.let { mapDoc(it) }?.let { add(it) }
                }
            }
        }
    }

    suspend fun getDetail(identifier: String): AppResult<MediaDetail> =
        withRetry(attempts = 2) {
            val cleanId = identifier.removePrefix("archive:").trim()
            val json = getJson("$metadataUrl/${URLEncoder.encode(cleanId, "UTF-8")}")
            val meta = json.optJSONObject("metadata") ?: JSONObject()
            val title = meta.optString("title", cleanId)
            val year = meta.optString("year", meta.optString("date", "")).take(4)
            val desc = meta.optString("description", "").replace(Regex("<[^>]*>"), "").trim()
            val runtime = meta.optString("runtime").ifBlank { null }
            val summary = MediaSummary(
                id = "archive:$cleanId",
                type = "movie",
                name = title,
                poster = posterFor(cleanId),
                background = posterFor(cleanId),
                description = desc,
                year = year,
                runtime = runtime,
                genres = listOf("Public Domain", "Archive.org"),
            )
            MediaDetail(summary = summary, episodes = emptyList())
        }

    /**
     * Resolves the best direct playable video file URL from archive.org/metadata/{id}.
     * Prefers H.264/MPEG4 `.mp4`, then any `.mp4`, then `.mkv` / `.ogv`.
     */
    suspend fun getDirectPlayableStream(identifier: String): AppResult<ArchiveStreamInfo?> =
        withRetry(attempts = 2) {
            val cleanId = identifier.removePrefix("archive:").trim()
            val json = getJson("$metadataUrl/${URLEncoder.encode(cleanId, "UTF-8")}")
            val title = json.optJSONObject("metadata")?.optString("title", cleanId) ?: cleanId
            val files = json.optJSONArray("files") ?: return@withRetry null

            data class Candidate(
                val name: String,
                val format: String,
                val size: Long,
                val duration: Double?,
                val score: Int,
            )

            val candidates = mutableListOf<Candidate>()
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name")
                val lower = name.lowercase()
                val format = f.optString("format")
                val score = when {
                    lower.endsWith(".mp4") && format.contains("h.264", ignoreCase = true) -> 100
                    lower.endsWith(".mp4") && format.contains("mpeg4", ignoreCase = true) -> 90
                    lower.endsWith(".mp4") -> 80
                    lower.endsWith(".mkv") -> 60
                    lower.endsWith(".ogv") -> 40
                    else -> continue
                }
                val size = f.optString("size").toLongOrNull() ?: 0L
                val lengthSec = f.optString("length").toDoubleOrNull()
                candidates.add(Candidate(name, format, size, lengthSec, score))
            }

            val best = candidates.sortedWith(
                compareByDescending<Candidate> { it.score }
                    .thenByDescending { it.duration ?: 0.0 }
                    .thenByDescending { it.size },
            ).firstOrNull() ?: return@withRetry null

            val encodedName = best.name.split("/").joinToString("/") { segment ->
                URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
            ArchiveStreamInfo(
                identifier = cleanId,
                title = title,
                directUrl = "$downloadUrl/${URLEncoder.encode(cleanId, "UTF-8")}/$encodedName",
                format = best.format,
                sizeBytes = best.size,
                durationSec = best.duration,
            )
        }
}
