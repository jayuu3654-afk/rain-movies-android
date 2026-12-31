package com.rainmovies.app.data.local

import android.content.Context
import com.rainmovies.app.data.model.WatchHistoryEntry
import com.rainmovies.app.data.model.WatchlistEntry
import com.rainmovies.core.AppError
import com.rainmovies.core.AppResult
import com.rainmovies.domain.model.BackupSummary
import com.rainmovies.domain.model.MediaCollection
import com.rainmovies.domain.model.WatchedEpisodeKey
import com.rainmovies.domain.repository.UserLibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalDatabase(context: Context) : UserLibraryRepository {
    private val prefs = context.getSharedPreferences("rain_movies_db", Context.MODE_PRIVATE)

    private val _watchlist = MutableStateFlow(readWatchlist())
    val watchlist: StateFlow<List<WatchlistEntry>> = _watchlist.asStateFlow()

    private val _history = MutableStateFlow(readHistory())
    val history: StateFlow<List<WatchHistoryEntry>> = _history.asStateFlow()

    private val _recentSearches = MutableStateFlow(readRecentSearches())
    override val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _collections = MutableStateFlow(readCollections())
    override val collections: StateFlow<List<MediaCollection>> = _collections.asStateFlow()

    private val _watchedEpisodes = MutableStateFlow(readWatchedEpisodes())
    override val watchedEpisodes: StateFlow<Set<String>> = _watchedEpisodes.asStateFlow()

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
        val trimmed = current.take(80)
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

    override fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val next = (_recentSearches.value.filterNot { it.equals(clean, ignoreCase = true) })
            .let { listOf(clean) + it }
            .take(20)
        _recentSearches.value = next
        saveRecentSearches(next)
    }

    override fun removeRecentSearch(query: String) {
        val next = _recentSearches.value.filterNot { it.equals(query, ignoreCase = true) }
        _recentSearches.value = next
        saveRecentSearches(next)
    }

    override fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        prefs.edit().remove("recentSearches").apply()
    }

    override fun createCollection(name: String): MediaCollection {
        val now = System.currentTimeMillis()
        val created = MediaCollection(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Untitled Collection" },
            itemIds = emptyList(),
            createdAt = now,
            updatedAt = now,
        )
        val next = listOf(created) + _collections.value
        _collections.value = next
        saveCollections(next)
        return created
    }

    override fun deleteCollection(id: String) {
        val next = _collections.value.filterNot { it.id == id }
        _collections.value = next
        saveCollections(next)
    }

    override fun toggleItemInCollection(collectionId: String, imdbId: String): Boolean {
        var added = false
        val now = System.currentTimeMillis()
        val next = _collections.value.map { col ->
            if (col.id != collectionId) {
                col
            } else {
                val items = col.itemIds.toMutableList()
                added = if (items.contains(imdbId)) {
                    items.remove(imdbId)
                    false
                } else {
                    items.add(0, imdbId)
                    true
                }
                col.copy(itemIds = items, updatedAt = now)
            }
        }
        _collections.value = next
        saveCollections(next)
        return added
    }

    override fun isEpisodeWatched(imdbId: String, season: Int, episode: Int): Boolean {
        val key = WatchedEpisodeKey(imdbId, season, episode).asStorageKey()
        return _watchedEpisodes.value.contains(key)
    }

    override fun toggleEpisodeWatched(imdbId: String, season: Int, episode: Int): Boolean {
        val key = WatchedEpisodeKey(imdbId, season, episode).asStorageKey()
        val next = _watchedEpisodes.value.toMutableSet()
        val marked = if (next.contains(key)) {
            next.remove(key)
            false
        } else {
            next.add(key)
            true
        }
        _watchedEpisodes.value = next
        saveWatchedEpisodes(next)
        return marked
    }

    override fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "RainMoviesAndroid")
        root.put("schemaVersion", 2)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("watchlist", JSONArray(prefs.getString("watchlist", "[]")))
        root.put("history", JSONArray(prefs.getString("history", "[]")))
        root.put("collections", JSONArray(prefs.getString("collections", "[]")))
        root.put("watchedEpisodes", JSONArray(_watchedEpisodes.value.toList()))
        root.put("recentSearches", JSONArray(_recentSearches.value))
        return root.toString(2)
    }

    override fun importBackupJson(rawJson: String): AppResult<BackupSummary> {
        return try {
            val root = JSONObject(rawJson)
            val watchlistArr = root.optJSONArray("watchlist") ?: JSONArray()
            val historyArr = root.optJSONArray("history") ?: JSONArray()
            val collectionsArr = root.optJSONArray("collections") ?: JSONArray()
            val watchedArr = root.optJSONArray("watchedEpisodes") ?: JSONArray()
            val searchesArr = root.optJSONArray("recentSearches") ?: JSONArray()

            prefs.edit()
                .putString("watchlist", watchlistArr.toString())
                .putString("history", historyArr.toString())
                .putString("collections", collectionsArr.toString())
                .putString("watchedEpisodes", watchedArr.toString())
                .putString("recentSearches", searchesArr.toString())
                .apply()

            _watchlist.value = readWatchlist()
            _history.value = readHistory()
            _collections.value = readCollections()
            _watchedEpisodes.value = readWatchedEpisodes()
            _recentSearches.value = readRecentSearches()

            AppResult.Success(
                BackupSummary(
                    watchlistCount = _watchlist.value.size,
                    historyCount = _history.value.size,
                    collectionsCount = _collections.value.size,
                    watchedEpisodesCount = _watchedEpisodes.value.size,
                ),
            )
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Parse("Invalid backup JSON: ${t.message ?: "parse error"}"))
        }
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
                    .put("addedAt", it.addedAt),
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
                    .put("lastWatchedAt", it.lastWatchedAt),
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun readRecentSearches(): List<String> {
        return try {
            val arr = JSONArray(prefs.getString("recentSearches", "[]"))
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).trim().ifBlank { null }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveRecentSearches(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("recentSearches", arr.toString()).apply()
    }

    private fun readCollections(): List<MediaCollection> {
        return try {
            val arr = JSONArray(prefs.getString("collections", "[]"))
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val ids = mutableListOf<String>()
                o.optJSONArray("itemIds")?.let { items ->
                    for (j in 0 until items.length()) {
                        items.optString(j).ifBlank { null }?.let { ids.add(it) }
                    }
                }
                MediaCollection(
                    id = o.getString("id"),
                    name = o.optString("name", "Collection"),
                    itemIds = ids,
                    createdAt = o.optLong("createdAt", 0L),
                    updatedAt = o.optLong("updatedAt", 0L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCollections(list: List<MediaCollection>) {
        val arr = JSONArray()
        list.forEach { col ->
            val ids = JSONArray()
            col.itemIds.forEach { ids.put(it) }
            arr.put(
                JSONObject()
                    .put("id", col.id)
                    .put("name", col.name)
                    .put("itemIds", ids)
                    .put("createdAt", col.createdAt)
                    .put("updatedAt", col.updatedAt),
            )
        }
        prefs.edit().putString("collections", arr.toString()).apply()
    }

    private fun readWatchedEpisodes(): Set<String> {
        return try {
            val arr = JSONArray(prefs.getString("watchedEpisodes", "[]"))
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).ifBlank { null }
            }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun saveWatchedEpisodes(set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        prefs.edit().putString("watchedEpisodes", arr.toString()).apply()
    }
}
