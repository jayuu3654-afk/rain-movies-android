package com.rainmovies.app.data.local

import android.content.Context
import com.rainmovies.app.data.model.WatchHistoryEntry
import com.rainmovies.app.data.model.WatchlistEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class LocalDatabase(context: Context) {
    private val prefs = context.getSharedPreferences("rain_movies_db", Context.MODE_PRIVATE)

    private val _watchlist = MutableStateFlow(readWatchlist())
    val watchlist: StateFlow<List<WatchlistEntry>> = _watchlist.asStateFlow()

    private val _history = MutableStateFlow(readHistory())
    val history: StateFlow<List<WatchHistoryEntry>> = _history.asStateFlow()

    fun isInWatchlist(imdbId: String): Boolean = _watchlist.value.any { it.imdbId == imdbId }

    fun toggleWatchlist(entry: WatchlistEntry): Boolean {
        val current = _watchlist.value.toMutableList()
        val idx = current.indexOfFirst { it.imdbId == entry.imdbId }
        val added = if (idx >= 0) {
            current.removeAt(idx)
            false
        } else {
            current.add(0, entry.copy(addedAt = System.currentTimeMillis()))
            true
        }
        _watchlist.value = current
        saveWatchlist(current)
        return added
    }

    fun recordHistory(entry: WatchHistoryEntry) {
        val current = _history.value.filterNot { it.imdbId == entry.imdbId }.toMutableList()
        current.add(0, entry.copy(lastWatchedAt = System.currentTimeMillis()))
        val trimmed = current.take(40)
        _history.value = trimmed
        saveHistory(trimmed)
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove("history").apply()
    }

    fun clearWatchlist() {
        _watchlist.value = emptyList()
        prefs.edit().remove("watchlist").apply()
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "RainMoviesAndroid")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("watchlist", JSONArray(prefs.getString("watchlist", "[]")))
        root.put("history", JSONArray(prefs.getString("history", "[]")))
        return root.toString(2)
    }

    private fun readWatchlist(): List<WatchlistEntry> {
        return try {
            val arr = JSONArray(prefs.getString("watchlist", "[]"))
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WatchlistEntry(
                    imdbId = o.getString("imdbId"),
                    type = o.optString("type", "movie"),
                    title = o.optString("title", "Untitled"),
                    poster = o.optString("poster").ifBlank { null },
                    year = o.optString("year", ""),
                    rating = o.optString("rating").ifBlank { null },
                    addedAt = o.optLong("addedAt", 0L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveWatchlist(list: List<WatchlistEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("imdbId", it.imdbId)
                    .put("type", it.type)
                    .put("title", it.title)
                    .put("poster", it.poster ?: "")
                    .put("year", it.year)
                    .put("rating", it.rating ?: "")
                    .put("addedAt", it.addedAt)
            )
        }
        prefs.edit().putString("watchlist", arr.toString()).apply()
    }

    private fun readHistory(): List<WatchHistoryEntry> {
        return try {
            val arr = JSONArray(prefs.getString("history", "[]"))
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WatchHistoryEntry(
                    imdbId = o.getString("imdbId"),
                    type = o.optString("type", "movie"),
                    title = o.optString("title", "Untitled"),
                    poster = o.optString("poster").ifBlank { null },
                    season = o.optInt("season", 1),
                    episode = o.optInt("episode", 1),
                    episodeTitle = o.optString("episodeTitle").ifBlank { null },
                    progressMs = o.optLong("progressMs", 0L),
                    durationMs = o.optLong("durationMs", 0L),
                    lastWatchedAt = o.optLong("lastWatchedAt", 0L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveHistory(list: List<WatchHistoryEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("imdbId", it.imdbId)
                    .put("type", it.type)
                    .put("title", it.title)
                    .put("poster", it.poster ?: "")
                    .put("season", it.season)
                    .put("episode", it.episode)
                    .put("episodeTitle", it.episodeTitle ?: "")
                    .put("progressMs", it.progressMs)
                    .put("durationMs", it.durationMs)
                    .put("lastWatchedAt", it.lastWatchedAt)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }
}
