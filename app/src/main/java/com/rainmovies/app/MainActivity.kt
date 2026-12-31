package com.rainmovies.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import com.rainmovies.app.ui.components.RainFloatingNavBar
import com.rainmovies.app.ui.screens.BrowseScreen
import com.rainmovies.app.ui.screens.DetailScreen
import com.rainmovies.app.ui.screens.HomeScreen
import com.rainmovies.app.ui.screens.LibraryScreen
import com.rainmovies.app.ui.screens.PlayerScreen
import com.rainmovies.app.ui.screens.SearchScreen
import com.rainmovies.app.ui.screens.SettingsScreen
import com.rainmovies.app.ui.theme.RainMoviesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // High-concurrency Coil ImageLoader (20 parallel posters/host + 120MB disk cache + RGB_565)
        Coil.setImageLoader {
            val imageOkHttp = OkHttpClient.Builder()
                .dispatcher(Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 20
                })
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            ImageLoader.Builder(applicationContext)
                .okHttpClient(imageOkHttp)
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.30)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(applicationContext.cacheDir, "rain_posters"))
                        .maxSizeBytes(120L * 1024 * 1024)
                        .build()
                }
                .respectCacheHeaders(false)
                .allowRgb565(true)
                .crossfade(120)
                .build()
        }

        setContent {
            val container = remember { AppContainer(applicationContext) }
            val settings by container.settingsStore.settings.collectAsState()
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val currentRoute = backStack?.destination?.route ?: "home"
            val showBottomBar = currentRoute in setOf("home", "browse", "world", "library", "settings")

            RainMoviesTheme(
                pureBlackOled = settings.pureBlackOled,
                themeMode = settings.themeMode,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            when (settings.themeMode.lowercase()) {
                                "charcoal" -> Color(0xFF0E0E12)
                                else -> Color.Black
                            },
                        ),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable("home") {
                            HomeScreen(
                                container = container,
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                                onOpenSearch = { navController.navigate("search") },
                                onQuickWatch = { m ->
                                    navController.navigate("player/${m.type}/${m.id}/${Uri.encode(m.name)}/1/1")
                                },
                            )
                        }
                        composable("browse") {
                            BrowseScreen(
                                container = container,
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                                onOpenSearch = { navController.navigate("search") },
                            )
                        }
                        composable("world") {
                            com.rainmovies.app.ui.screens.WorldScreen(
                                container = container,
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                                onOpenSearch = { navController.navigate("search") },
                            )
                        }
                        composable("library") {
                            LibraryScreen(
                                container = container,
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                                onOpenSearch = { navController.navigate("search") },
                            )
                        }
                        composable("settings") {
                            SettingsScreen(container = container)
                        }
                        composable("search") {
                            SearchScreen(
                                container = container,
                                onBack = { navController.popBackStack() },
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                            )
                        }
                        composable(
                            route = "detail/{type}/{id}",
                            arguments = listOf(
                                navArgument("type") { type = NavType.StringType },
                                navArgument("id") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val type = entry.arguments?.getString("type") ?: "movie"
                            val id = entry.arguments?.getString("id") ?: ""
                            DetailScreen(
                                container = container,
                                type = type,
                                imdbId = id,
                                onBack = { navController.popBackStack() },
                                onWatch = { t, imdb, title, s, e, direct ->
                                    val encodedDirect = if (direct.isNullOrBlank()) "" else "?direct=${Uri.encode(direct)}"
                                    navController.navigate("player/$t/$imdb/${Uri.encode(title)}/$s/$e$encodedDirect")
                                },
                            )
                        }
                        composable(
                            route = "player/{type}/{id}/{title}/{season}/{episode}?direct={direct}",
                            arguments = listOf(
                                navArgument("type") { type = NavType.StringType },
                                navArgument("id") { type = NavType.StringType },
                                navArgument("title") { type = NavType.StringType },
                                navArgument("season") { type = NavType.IntType; defaultValue = 1 },
                                navArgument("episode") { type = NavType.IntType; defaultValue = 1 },
                                navArgument("direct") { type = NavType.StringType; defaultValue = "" },
                            ),
                        ) { entry ->
                            PlayerScreen(
                                container = container,
                                type = entry.arguments?.getString("type") ?: "movie",
                                imdbId = entry.arguments?.getString("id") ?: "",
                                title = Uri.decode(entry.arguments?.getString("title") ?: "Rain Movies"),
                                initialSeason = entry.arguments?.getInt("season") ?: 1,
                                initialEpisode = entry.arguments?.getInt("episode") ?: 1,
                                directUrl = entry.arguments?.getString("direct")?.ifBlank { null }?.let { Uri.decode(it) },
                                onBack = { navController.popBackStack() },
                                onOpenDetail = { t, id -> navController.navigate("detail/$t/$id") },
                            )
                        }
                    }

                    if (showBottomBar) {
                        RainFloatingNavBar(
                            currentRoute = currentRoute,
                            onSelect = { route ->
                                if (route != currentRoute) {
                                    navController.navigate(route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}
