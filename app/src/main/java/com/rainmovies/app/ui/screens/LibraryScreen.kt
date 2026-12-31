package com.rainmovies.app.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.ui.components.PosterCard
import com.rainmovies.app.ui.components.TopSearchBarHeader
import com.rainmovies.app.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    container: AppContainer,
    onOpenDetail: (type: String, id: String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val watchlist by container.db.watchlist.collectAsState()
    val history by container.db.history.collectAsState()
    var tab by remember { mutableStateOf("watchlist") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        TopSearchBarHeader(title = "Library", onSearchClick = onOpenSearch)

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("watchlist" to "Watchlist (${watchlist.size})", "history" to "History (${history.size})").forEach { (id, label) ->
                val active = tab == id
                Surface(
                    shape = CircleShape,
                    color = if (active) Color.White else Color(0x14FFFFFF),
                    modifier = Modifier.clickable { tab = id },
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
        }

        Spacer(Modifier.height(14.dp))

        val items = if (tab == "watchlist") {
            watchlist.map {
                MediaSummary(it.imdbId, it.type, it.title, it.poster, year = it.year, imdbRating = it.rating)
            }
        } else {
            history.map {
                MediaSummary(
                    it.imdbId,
                    it.type,
                    it.title,
                    it.poster,
                    year = if (it.type == "series") "S${it.season}E${it.episode}" else "",
                )
            }
        }

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 90.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (tab == "watchlist") Icons.Rounded.BookmarkBorder else Icons.Rounded.History,
                        null,
                        tint = Color(0x44FFFFFF),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (tab == "watchlist") "Your watchlist is empty" else "No watch history yet",
                        color = TextSecondary,
                        fontSize = 15.sp,
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(items, key = { "${it.type}-${it.id}" }) { item ->
                    PosterCard(item = item, cardWidth = 120.dp, onClick = { onOpenDetail(item.type, item.id) })
                }
            }
        }
    }
}
