package com.rainmovies.app

import android.content.Context
import com.rainmovies.app.data.local.LocalDatabase
import com.rainmovies.app.data.local.SettingsStore
import com.rainmovies.app.data.remote.RainApiClient
import com.rainmovies.app.data.remote.ServerEngine

class AppContainer(context: Context) {
    val settingsStore = SettingsStore(context.applicationContext)
    val db = LocalDatabase(context.applicationContext)
    val api = RainApiClient(context.applicationContext.cacheDir)
    val serverEngine = ServerEngine(context.applicationContext)
}
