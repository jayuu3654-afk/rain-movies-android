package com.rainmovies.app.data.remote

import com.rainmovies.app.data.model.SubtitleTrack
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

/**
 * Isolated subtitle provider using OpenSubtitles v3 Stremio addon API
 * with TTL caching, retry/backoff, and language label formatting.
 */
class SubtitleProvider {
    private val baseUrl = "https://opensubtitles-v3.strem.io"
    private val cacheTtlMs = 15 * 60 * 1000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(val tracks: List<SubtitleTrack>, val savedAt: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    suspend fun getSubtitles(
        type: String,
        imdbId: String,
        season: Int = 1,
        episode: Int = 1,
        preferredLang: String = "eng",
    ): AppResult<List<SubtitleTrack>> {
        val mediaType = if (type == "series") "series" else "movie"
        val idPart = if (mediaType == "series") "$imdbId:$season:$episode" else imdbId
        val cacheKey = "$mediaType:$idPart"
        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (now - entry.savedAt < cacheTtlMs) {
                return AppResult.Success(sortByPreferred(entry.tracks, preferredLang))
            }
        }

        return withRetry(attempts = 2) {
            withContext(Dispatchers.IO) {
                val url = "$baseUrl/subtitles/$mediaType/${URLEncoder.encode(idPart, "UTF-8")}.json"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RainMoviesAndroid/1.0")
                    .build()
                val body = client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw IllegalStateException("Subtitles HTTP ${res.code}")
                    res.body?.string().orEmpty()
                }
                val arr = JSONObject(body).optJSONArray("subtitles") ?: return@withContext emptyList()
                val tracks = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val subUrl = o.optString("url")
                        if (subUrl.isBlank()) continue
                        val lang = o.optString("lang", "und").lowercase()
                        add(
                            SubtitleTrack(
                                id = o.optString("id", "$cacheKey:$i"),
                                url = subUrl,
                                lang = lang,
                                langLabel = langToLabel(lang),
                            ),
                        )
                    }
                }
                cache[cacheKey] = CacheEntry(tracks, now)
                sortByPreferred(tracks, preferredLang)
            }
        }
    }

    fun clearCache() = cache.clear()

    private fun sortByPreferred(tracks: List<SubtitleTrack>, preferredLang: String): List<SubtitleTrack> {
        val pref = preferredLang.lowercase()
        return tracks.sortedWith(
            compareByDescending<SubtitleTrack> {
                it.lang == pref || it.lang.startsWith(pref.take(2))
            }.thenBy { it.langLabel },
        )
    }

    private fun langToLabel(code: String): String = when (code.lowercase()) {
        "eng", "en" -> "English"
        "hin", "hi" -> "Hindi"
        "ben", "bn" -> "Bengali"
        "spa", "es" -> "Spanish"
        "fra", "fr" -> "French"
        "deu", "ger", "de" -> "German"
        "jpn", "ja" -> "Japanese"
        "kor", "ko" -> "Korean"
        "ara", "ar" -> "Arabic"
        "por", "pt" -> "Portuguese"
        "rus", "ru" -> "Russian"
        "ita", "it" -> "Italian"
        else -> code.uppercase()
    }
}
