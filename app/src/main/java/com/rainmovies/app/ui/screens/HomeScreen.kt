package com.rainmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.model.WatchlistEntry
import com.rainmovies.app.ui.components.MediaRail
import com.rainmovies.app.ui.components.RainSkeletonHeroBanner
import com.rainmovies.app.ui.components.RainSkeletonPosterRow
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.core.AppResult
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenDetail: (type: String, id: String) -> Unit,
    onOpenSearch: () -> Unit,
    onQuickWatch: (MediaSummary) -> Unit,
) {
    val settings by container.settingsStore.settings.collectAsState()
    val history by container.db.history.collectAsState()
    val watchlist by container.db.watchlist.collectAsState()

    var trendingMovies by remember { mutableStateOf(container.api.getCachedCatalog("movie", "top").orEmpty()) }
    var movieBoxMovies by remember { mutableStateOf(container.api.getCachedMovieBoxCatalog("movies").orEmpty()) }
    var popularSeries by remember { mutableStateOf(container.api.getCachedCatalog("series", "top").orEmpty()) }
    var topRated by remember { mutableStateOf(container.api.getCachedCatalog("movie", "imdbRating").orEmpty()) }
    var action by remember { mutableStateOf(container.api.getCachedCatalog("movie", "top", "Action").orEmpty()) }
    var sciFi by remember { mutableStateOf(container.api.getCachedCatalog("movie", "top", "Sci-Fi").orEmpty()) }
    var hindi by remember { mutableStateOf(container.api.getCachedWorldTitles("hi", "movie").orEmpty()) }
    var kdrama by remember { mutableStateOf(container.api.getCachedWorldTitles("ko", "series").orEmpty()) }
    var anime by remember { mutableStateOf(container.api.getCachedWorldTitles("ja", "series").orEmpty()) }
    var archiveFree by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(trendingMovies.isEmpty()) }

    // Progressive parallel loading: each rail renders the instant its own call finishes
    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                val res = runCatching { container.api.getCatalog("movie", "top") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) trendingMovies = res
                loading = false
            }
            launch {
                val mobile = runCatching { container.movieBoxMobile.fetchAllIndia(1) }.getOrDefault(emptyList())
                val res = if (mobile.isNotEmpty()) mobile else runCatching { container.api.getMovieBoxCatalog("all") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) movieBoxMovies = res
            }
            launch {
                val res = runCatching { container.api.getCatalog("series", "top") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) popularSeries = res
            }
            launch {
                val res = runCatching { container.api.getCatalog("movie", "imdbRating") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) topRated = res
            }
            launch {
                val res = runCatching { container.api.getCatalog("movie", "top", "Action") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) action = res
            }
            launch {
                val res = runCatching { container.api.getCatalog("movie", "top", "Sci-Fi") }.getOrDefault(emptyList())
                if (res.isNotEmpty()) sciFi = res
            }
            launch {
                val res = runCatching { container.api.getWorldTitles("hi", "movie", settings.tmdbApiKey) }.getOrDefault(emptyList())
                if (res.isNotEmpty()) hindi = res
            }
            launch {
                val res = runCatching { container.api.getWorldTitles("ko", "series", settings.tmdbApiKey) }.getOrDefault(emptyList())
                if (res.isNotEmpty()) kdrama = res
            }
            launch {
                val res = runCatching { container.api.getWorldTitles("ja", "series", settings.tmdbApiKey) }.getOrDefault(emptyList())
                if (res.isNotEmpty()) anime = res
            }
            launch {
                val res = container.archive.getPopular(page = 1, rows = 18)
                if (res is AppResult.Success && res.data.isNotEmpty()) {
                    archiveFree = res.data
                }
            }
        }
    }

    // Strictly deduplicate across all rails so zero movies repeat between categories
    val uniqueRails = remember(
        trendingMovies, movieBoxMovies, popularSeries, hindi, topRated, kdrama, anime, action, sciFi
    ) {
        val seen = mutableSetOf<String>()
        fun takeUnique(src: List<MediaSummary>, limit: Int = 20): List<MediaSummary> {
            val out = mutableListOf<MediaSummary>()
            for (item in src) {
                if (seen.add("${item.type}:${item.id}")) {
                    out.add(item)
                    if (out.size >= limit) break
                }
            }
            return out
        }
        mapOf(
            "trending" to takeUnique(trendingMovies, 18),
            "moviebox" to takeUnique(movieBoxMovies, 18),
            "series" to takeUnique(popularSeries, 18),
            "hindi" to takeUnique(hindi, 18),
            "topRated" to takeUnique(topRated, 18),
            "kdrama" to takeUnique(kdrama, 18),
            "anime" to takeUnique(anime, 18),
            "action" to takeUnique(action, 18),
            "sciFi" to takeUnique(sciFi, 18),
        )
    }

    val hero = remember(uniqueRails) {
        val list = uniqueRails["trending"].orEmpty()
        list.firstOrNull { !it.background.isNullOrBlank() } ?: list.firstOrNull()
    }

    val continueItems = remember(history) {
        history.map {
            MediaSummary(
                id = it.imdbId,
                type = it.type,
                name = it.title,
                poster = it.poster,
                year = if (it.type == "series") "S${it.season}E${it.episode}" else "",
            )
        }
    }
    val progressMap = remember(history) {
        history.associate {
            it.imdbId to if (it.durationMs > 0) (it.progressMs.toFloat() / it.durationMs.toFloat()) else 0.15f
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
    ) {
        // Hero Spotlight
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .background(Color.Black),
            ) {
                if (hero != null) {
                    AsyncImage(
                        model = hero.background ?: hero.poster,
                        contentDescription = hero.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x55000000),
                                    0.45f to Color(0x66000000),
                                    1f to Color.Black,
                                )
                            ),
                    )
                }

                // Floating top brand + search pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rain Movies",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0x66000000),
                        modifier = Modifier
                            .border(1.dp, GlassBorder, CircleShape)
                            .clickable(onClick = onOpenSearch),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Search", color = Color(0xDDFFFFFF), fontSize = 12.5.sp)
                        }
                    }
                }

                if (hero != null) {
                    val saved = watchlist.any { it.imdbId == hero.id }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x33FFFFFF))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(hero.type.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (!hero.imdbRating.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = RainAmber, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("${hero.imdbRating} IMDb", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            if (hero.year.isNotBlank()) {
                                Text(hero.year, color = Color(0xBBFFFFFF), fontSize = 12.sp)
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = hero.name,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (hero.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = hero.description,
                                color = Color(0xBBFFFFFF),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.clickable { onQuickWatch(hero) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Play Now", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0x33FFFFFF),
                                modifier = Modifier
                                    .border(1.dp, GlassBorder, CircleShape)
                                    .clickable {
                                        container.db.toggleWatchlist(
                                            WatchlistEntry(hero.id, hero.type, hero.name, hero.poster, hero.year, hero.imdbRating)
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        if (saved) Icons.Rounded.Check else Icons.Rounded.Bookmark,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (saved) "Saved" else "Watchlist", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                                }
                            }
                        }
                    }
                } else if (loading) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 64.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        RainSkeletonHeroBanner()
                        RainSkeletonPosterRow(count = 4)
                    }
                }
            }
        }

        if (continueItems.isNotEmpty()) {
            item {
                MediaRail(
                    title = "Continue Watching",
                    items = continueItems,
                    progressMap = progressMap,
                    onItemClick = { onOpenDetail(it.type, it.id) },
                )
            }
        }

        item { MediaRail("Trending Movies", uniqueRails["trending"].orEmpty(), { onOpenDetail(it.type, it.id) }, "Popular worldwide") }
        item {
            MediaRail(
                title = "MovieBox Live",
                items = uniqueRails["moviebox"].orEmpty(),
                onItemClick = { item ->
                    if (item.id.startsWith("mb:")) onQuickWatch(item)
                    else onOpenDetail(item.type, item.id)
                },
                subtitle = "Direct via rain-moviebox-api.vercel.app",
            )
        }
        item { MediaRail("Popular Series", uniqueRails["series"].orEmpty(), { onOpenDetail(it.type, it.id) }, "Binge-worthy shows") }
        if (archiveFree.isNotEmpty()) {
            item { MediaRail("Free Classics (Archive.org)", archiveFree, { onOpenDetail(it.type, it.id) }, "Public domain · Direct MP4") }
        }
        item { MediaRail("Bollywood & Hindi", uniqueRails["hindi"].orEmpty(), { onOpenDetail(it.type, it.id) }, "Hindi cinema & hits") }
        item { MediaRail("Top Rated", uniqueRails["topRated"].orEmpty(), { onOpenDetail(it.type, it.id) }, "Highest IMDb rated") }
        item { MediaRail("Korean Drama", uniqueRails["kdrama"].orEmpty(), { onOpenDetail(it.type, it.id) }, "K-Drama favorites") }
        item { MediaRail("Anime & Japanese", uniqueRails["anime"].orEmpty(), { onOpenDetail(it.type, it.id) }) }
        item { MediaRail("Action", uniqueRails["action"].orEmpty(), { onOpenDetail(it.type, it.id) }) }
        item { MediaRail("Sci-Fi", uniqueRails["sciFi"].orEmpty(), { onOpenDetail(it.type, it.id) }) }
    }
}
