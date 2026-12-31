package com.rainmovies.domain.repository

import com.rainmovies.core.AppResult
import com.rainmovies.domain.model.BackupSummary
import com.rainmovies.domain.model.MediaCollection
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for local user library state (recent searches, custom collections,
 * watched episodes, and backup import/export).
 */
interface UserLibraryRepository {
    val recentSearches: StateFlow<List<String>>
    val collections: StateFlow<List<MediaCollection>>
    val watchedEpisodes: StateFlow<Set<String>>

    fun addRecentSearch(query: String)
    fun removeRecentSearch(query: String)
    fun clearRecentSearches()

    fun createCollection(name: String): MediaCollection
    fun deleteCollection(id: String)
    fun toggleItemInCollection(collectionId: String, imdbId: String): Boolean

    fun isEpisodeWatched(imdbId: String, season: Int, episode: Int): Boolean
    fun toggleEpisodeWatched(imdbId: String, season: Int, episode: Int): Boolean

    fun exportBackupJson(): String
    fun importBackupJson(rawJson: String): AppResult<BackupSummary>
}
