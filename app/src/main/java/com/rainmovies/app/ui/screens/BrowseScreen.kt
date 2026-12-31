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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.remote.CatalogData
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private enum class FilterPickerType(val title: String) {
    GENRE("Genre"),
    COUNTRY("Country"),
    YEAR("Year"),
}

private fun matchesYearFilter(itemYear: String, filter: String): Boolean {
    if (filter == "All") return true
    val y = itemYear.take(4).toIntOrNull() ?: return false
    return when (filter) {
        "2010s" -> y in 2010..2019
        "2000s" -> y in 2000..2009
        "1990s" -> y in 1990..1999
        "Classic" -> y < 1990
        else -> itemYear.startsWith(filter)
    }
}

private fun matchesCountryFilter(item: MediaSummary, country: String): Boolean {
    if (country == "All") return true
    val c = item.country?.lowercase().orEmpty()
    if (c.isBlank()) return false
    return when (country) {
        "United States" -> c.contains("usa") || c.contains("united states")
        "United Kingdom" -> c.contains("uk") || c.contains("united kingdom")
        "Korea" -> c.contains("korea")
        else -> c.contains(country.lowercase())
    }
}

@Composable
fun BrowseScreen(
    container: AppContainer,
    onOpenDetail: (type: String, id: String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    // Tabs: Movie · Anime · TV · MovieBox
    var activeTab by remember { mutableStateOf("movie") }
    var mbSection by remember { mutableStateOf("all") } // all | movies | tv-series | animation
    var mbPage by remember { mutableStateOf(1) }
    var genre by remember { mutableStateOf("All") }
    var country by remember { mutableStateOf("All") }
    var year by remember { mutableStateOf("All") }
    var sort by remember { mutableStateOf("top") }

    var activePicker by remember { mutableStateOf<FilterPickerType?>(null) }

    var rawItems by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val hasActiveFilters = genre != "All" || country != "All" || year != "All"

    // Fetch catalog for selected tab, MovieBox sub-section & genre
    LaunchedEffect(activeTab, mbSection, genre, sort) {
        loading = true
        mbPage = 1
        rawItems = runCatching {
            when (activeTab) {
                "moviebox" -> {
                    val mobile = when (mbSection) {
                        "all" -> runCatching { container.movieBoxMobile.fetchAllIndia(1) }.getOrDefault(emptyList())
                        "movies" -> runCatching { container.movieBoxMobile.fetchTab(2, 1) }.getOrDefault(emptyList())
                        "tv-series" -> runCatching { container.movieBoxMobile.fetchTab(5, 1) }.getOrDefault(emptyList())
                        "animation" -> runCatching { container.movieBoxMobile.fetchTab(8, 1) }.getOrDefault(emptyList())
                        else -> emptyList()
                    }
                    if (mobile.isNotEmpty()) mobile
                    else if (mbSection == "all") container.api.getMovieBoxCatalog("all")
                    else container.api.getMovieBoxPage(mbSection, 1)
                }
                "anime" -> {
                    val animSeries = container.api.getCatalog("series", sort, "Animation", 0)
                    val animMovies = container.api.getCatalog("movie", sort, "Animation", 0)
                    val merged = (animSeries + animMovies).distinctBy { it.id }
                    if (genre == "All" || genre == "Animation") merged
                    else merged.filter { it.genres.any { g -> g.equals(genre, ignoreCase = true) } }
                }
                else -> container.api.getCatalog(activeTab, sort, genre, 0)
            }
        }.getOrDefault(emptyList())
        loading = false
    }

    val filteredItems by remember(rawItems, country, year) {
        derivedStateOf {
            rawItems.filter { item ->
                matchesYearFilter(item.year, year) &&
                    matchesCountryFilter(item, country)
            }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val canPaginate = activeTab != "anime" && (activeTab != "moviebox" || mbSection != "all")
            canPaginate && last >= filteredItems.size - 6 && rawItems.isNotEmpty() && !loadingMore && !loading
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            loadingMore = true
            val more = runCatching {
                if (activeTab == "moviebox") {
                    val nextPage = mbPage + 1
                    mbPage = nextPage
                    val tid = when (mbSection) {
                        "movies" -> 2
                        "tv-series" -> 5
                        "animation" -> 8
                        else -> 1
                    }
                    val mobile = runCatching { container.movieBoxMobile.fetchTab(tid, nextPage) }.getOrDefault(emptyList())
                    if (mobile.isNotEmpty()) mobile else container.api.getMovieBoxPage(mbSection, nextPage)
                } else {
                    container.api.getCatalog(activeTab, sort, genre, rawItems.size)
                }
            }.getOrDefault(emptyList())
            val seen = rawItems.map { it.id }.toSet()
            rawItems = rawItems + more.filter { it.id !in seen }
            loadingMore = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Header: Filter title + Search icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Filter",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                )
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, "Search", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }

            // Category Tabs: Movie · Anime · TV · MovieBox
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("movie" to "Movie", "anime" to "Anime", "series" to "TV", "moviebox" to "MovieBox").forEach { (id, label) ->
                    val selected = activeTab == id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { activeTab = id }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else TextSecondary,
                            fontSize = 15.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color.Transparent),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = Color(0x14FFFFFF),
                    modifier = Modifier
                        .border(1.dp, Color(0x22FFFFFF), CircleShape)
                        .clickable {
                            scope.launch { sort = if (sort == "top") "imdbRating" else "top" }
                        },
                ) {
                    Text(
                        text = if (sort == "top") "Popular" else "Top Rated",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // MovieBox Sub-sections (All / Movies / Series / Anime) with infinite pagination
            if (activeTab == "moviebox") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        "all" to "All (300+)",
                        "movies" to "Movies",
                        "tv-series" to "Series",
                        "animation" to "Anime",
                    ).forEach { (id, label) ->
                        val active = mbSection == id
                        Surface(
                            shape = CircleShape,
                            color = if (active) Color.White else Color(0x14FFFFFF),
                            modifier = Modifier.clickable { mbSection = id },
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            } else {
                // 3 Dropdown Pills: Genre ▾  Country ▾  Year ▾  + Reset Icon
                Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterDropdownPill(
                    label = if (genre == "All") "Genre" else genre,
                    active = genre != "All",
                    onClick = { activePicker = FilterPickerType.GENRE },
                )
                FilterDropdownPill(
                    label = if (country == "All") "Country" else country,
                    active = country != "All",
                    onClick = { activePicker = FilterPickerType.COUNTRY },
                )
                FilterDropdownPill(
                    label = if (year == "All") "Year" else year,
                    active = year != "All",
                    onClick = { activePicker = FilterPickerType.YEAR },
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        genre = "All"
                        country = "All"
                        year = "All"
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = "Reset Filters",
                        tint = if (hasActiveFilters) RainEmerald else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            }

            Spacer(Modifier.height(12.dp))

            // 3-column Poster Grid
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (filteredItems.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No matches for selected filters", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        if (hasActiveFilters) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.clickable {
                                    genre = "All"
                                    country = "All"
                                    year = "All"
                                },
                            ) {
                                Text("Reset Filters", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(filteredItems, key = { "${it.type}-${it.id}" }) { item ->
                        BrowseGridPosterCard(
                            item = item,
                            badgeLabel = when {
                                activeTab == "anime" -> "Anime"
                                item.type == "series" -> "TV"
                                else -> null
                            },
                            onClick = { onOpenDetail(item.type, item.id) },
                        )
                    }
                    if (loadingMore) {
                        item(span = { GridItemSpan(3) }) {
                            Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Dark Modal Picker for Genre / Country / Year
        activePicker?.let { picker ->
            val options = when (picker) {
                FilterPickerType.GENRE -> CatalogData.GENRES
                FilterPickerType.COUNTRY -> CatalogData.COUNTRIES
                FilterPickerType.YEAR -> CatalogData.YEARS
            }
            val selectedValue = when (picker) {
                FilterPickerType.GENRE -> genre
                FilterPickerType.COUNTRY -> country
                FilterPickerType.YEAR -> year
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE08080C))
                    .statusBarsPadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = picker.title,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { activePicker = null }) {
                            Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(options) { option ->
                            val isSelected = option == selectedValue
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0x22FFFFFF) else Color.Transparent)
                                    .clickable {
                                        when (picker) {
                                            FilterPickerType.GENRE -> genre = option
                                            FilterPickerType.COUNTRY -> country = option
                                            FilterPickerType.YEAR -> year = option
                                        }
                                        activePicker = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = option,
                                    color = if (isSelected) RainBlue else Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        item { Spacer(Modifier.height(100.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (active) Color(0x2B2997FF) else Color(0x14FFFFFF),
        modifier = Modifier
            .border(1.dp, if (active) RainBlue else Color(0x24FFFFFF), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                color = if (active) RainBlue else Color.White,
                fontSize = 12.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                null,
                tint = if (active) RainBlue else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun BrowseGridPosterCard(
    item: MediaSummary,
    badgeLabel: String?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF141418)),
        ) {
            val ctx = LocalContext.current
            val fastPoster = item.poster
                ?.replace("/poster/large/", "/poster/small/")
                ?.replace("/poster/medium/", "/poster/small/")
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data(fastPoster)
                    .size(200, 300)
                    .crossfade(false)
                    .build(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Bottom gradient for crisp rating legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))
                    ),
            )
            // Optional top-right badge (Anime / TV)
            if (!badgeLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xBB000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            // Bottom-right amber rating
            if (!item.imdbRating.isNullOrBlank()) {
                Text(
                    text = item.imdbRating,
                    color = RainAmber,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.name,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
        )
        val subtitle = listOfNotNull(
            item.genres.firstOrNull(),
            item.year.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
