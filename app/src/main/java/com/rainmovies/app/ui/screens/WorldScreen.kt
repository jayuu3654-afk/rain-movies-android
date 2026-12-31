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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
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
import com.rainmovies.app.ui.theme.TextSecondary

@Composable
fun WorldScreen(
    container: AppContainer,
    onOpenDetail: (type: String, id: String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val settings by container.settingsStore.settings.collectAsState()
    var langLabel by remember { mutableStateOf("🇮🇳 Hindi") }
    var mediaType by remember { mutableStateOf("movie") }
    var items by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    val chips = remember { CatalogData.WORLD_LANGUAGES.map { "${it.flag} ${it.label}" } }
    val selectedLang = remember(langLabel) {
        CatalogData.WORLD_LANGUAGES.firstOrNull { "${it.flag} ${it.label}" == langLabel }
            ?: CatalogData.WORLD_LANGUAGES.first()
    }

    LaunchedEffect(selectedLang.code, mediaType, settings.tmdbApiKey) {
        loading = true
        items = runCatching {
            container.api.getWorldTitles(selectedLang.code, mediaType, settings.tmdbApiKey)
        }.getOrDefault(emptyList())
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        TopSearchBarHeader(title = "World Cinema", onSearchClick = onOpenSearch)

        Text(
            text = "21 international languages · ${if (settings.tmdbApiKey.isNotBlank()) "TMDB Live" else "Built-in World Catalog"}",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(10.dp))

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
        }

        Spacer(Modifier.height(12.dp))
        RainChipsRow(chips = chips, selected = langLabel, onSelect = { langLabel = it })
        Spacer(Modifier.height(14.dp))

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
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
