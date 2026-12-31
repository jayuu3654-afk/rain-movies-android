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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.remote.CatalogData
import com.rainmovies.app.ui.components.PosterCard
import com.rainmovies.app.ui.components.RainChipsRow
import com.rainmovies.app.ui.components.TopSearchBarHeader
import kotlinx.coroutines.launch

@Composable
fun BrowseScreen(
    container: AppContainer,
    onOpenDetail: (type: String, id: String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var mediaType by remember { mutableStateOf("movie") }
    var genre by remember { mutableStateOf("All") }
    var sort by remember { mutableStateOf("top") }
    var items by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(mediaType, genre, sort) {
        loading = true
        items = runCatching { container.api.getCatalog(mediaType, sort, genre, 0) }
            .getOrDefault(emptyList())
        loading = false
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= items.size - 6 && items.isNotEmpty() && !loadingMore && !loading
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            loadingMore = true
            val more = runCatching { container.api.getCatalog(mediaType, sort, genre, items.size) }
                .getOrDefault(emptyList())
            val seen = items.map { it.id }.toSet()
            items = items + more.filter { it.id !in seen }
            loadingMore = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        TopSearchBarHeader(title = "Browse", onSearchClick = onOpenSearch)

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("movie" to "Movies", "series" to "Series").forEach { (id, label) ->
                val active = mediaType == id
                Surface(
                    shape = CircleShape,
                    color = if (active) Color.White else Color(0x14FFFFFF),
                    modifier = Modifier.clickable { mediaType = id },
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.Black else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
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
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        RainChipsRow(
            chips = CatalogData.GENRES,
            selected = genre,
            onSelect = { genre = it },
        )
        Spacer(Modifier.height(12.dp))

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(items, key = { "${it.type}-${it.id}" }) { item ->
                    PosterCard(
                        item = item,
                        cardWidth = 120.dp,
                        onClick = { onOpenDetail(item.type, item.id) },
                    )
                }
                if (loadingMore) {
                    item(span = { GridItemSpan(3) }) {
                        Box(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
