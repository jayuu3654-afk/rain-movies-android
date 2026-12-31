package com.rainmovies.app

import android.content.Context
import com.rainmovies.app.data.local.LocalDatabase
import com.rainmovies.app.data.local.SettingsStore
import com.rainmovies.app.data.remote.ArchiveProvider
import com.rainmovies.app.data.remote.CatalogRepository
import com.rainmovies.app.data.remote.MovieBoxMobileClient
import com.rainmovies.app.data.remote.RainApiClient
import com.rainmovies.app.data.remote.ServerEngine
import com.rainmovies.app.data.remote.SubtitleProvider
import com.rainmovies.app.data.remote.TmdbClient

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore = SettingsStore(appContext)
    val db = LocalDatabase(appContext)

    // Remote provider layer (Phase 2 — all existing + new providers kept side-by-side)
    val api = RainApiClient(appContext.cacheDir)
    val movieBoxMobile = MovieBoxMobileClient()
    val tmdb = TmdbClient()
    val subtitles = SubtitleProvider()
    val archive = ArchiveProvider()
    val catalogRepository = CatalogRepository(
        cinemeta = api,
        tmdb = tmdb,
        subtitles = subtitles,
    )

    val serverEngine = ServerEngine(appContext)
}
