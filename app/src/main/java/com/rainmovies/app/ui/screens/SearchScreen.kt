package com.rainmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.ui.components.RainEmptyState
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary
import com.rainmovies.core.AppResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenDetail: (type: String, id: String) -> Unit,
) {
    val settings by container.settingsStore.settings.collectAsState()
    val recentSearches by container.db.recentSearches.collectAsState()

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(320)
        val merged = coroutineScope {
            val catalogJob = async { container.catalogRepository.search(trimmed, settings) }
            val movieBoxJob = async { runCatching { container.api.searchMovieBox(trimmed) }.getOrDefault(emptyList()) }
            val archiveJob = async { container.archive.search(trimmed, page = 1, rows = 8) }

            val seen = mutableSetOf<String>()
            val out = mutableListOf<MediaSummary>()
            (catalogJob.await() as? AppResult.Success)?.data?.forEach {
                if (seen.add(it.id)) out.add(it)
            }
            movieBoxJob.await().forEach {
                if (seen.add(it.id)) out.add(it)
            }
            (archiveJob.await() as? AppResult.Success)?.data?.forEach {
                if (seen.add(it.id)) out.add(it)
            }
            out
        }
        results = merged
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search movies, series, anime, classics...", color = TextSecondary) },
                singleLine = true,
                shape = CircleShape,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0x55FFFFFF),
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0x14FFFFFF),
                    unfocusedContainerColor = Color(0x0FFFFFFF),
                ),
                modifier = Modifier.weight(1f),
            )
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else if (query.isBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recent Searches", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Clear",
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable { container.db.clearRecentSearches() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recentSearches.forEach { term ->
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x14FFFFFF))
                                        .border(1.dp, GlassBorder, CircleShape)
                                        .clickable { query = term }
                                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(term, color = Color.White, fontSize = 12.5.sp, maxLines = 1)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove $term",
                                        tint = TextSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { container.db.removeRecentSearch(term) }
                                            .padding(2.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                item {
                    Text(
                        text = "Popular Searches",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                    )
                }
                items(listOf("Interstellar", "Harry Potter", "Black Clover", "Jawan", "RRR", "Squid Game", "Night of the Living Dead")) { s ->
                    Text(
                        text = s,
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                query = s
                                container.db.addRecentSearch(s)
                            }
                            .padding(vertical = 12.dp),
                    )
                }
            }
        } else if (results.isEmpty()) {
            RainEmptyState(
                title = "No results for \"$query\"",
                message = "Try a shorter title, another spelling, or check your connection.",
                icon = Icons.Rounded.SearchOff,
                actionLabel = "Clear search",
                onAction = { query = "" },
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                items(results, key = { "${it.type}-${it.id}" }) { item ->
                    val isArchive = item.id.startsWith("archive:")
                    val isMovieBox = item.id.startsWith("mb:")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x10FFFFFF))
                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                container.db.addRecentSearch(query)
                                onOpenDetail(item.type, item.id)
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = item.poster,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(52.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141418)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.type.replaceFirstChar { it.uppercase() }, color = TextSecondary, fontSize = 12.sp)
                                if (item.year.isNotBlank()) Text("· ${item.year}", color = TextSecondary, fontSize = 12.sp)
                                if (!item.imdbRating.isNullOrBlank()) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = RainAmber, modifier = Modifier.size(12.dp))
                                    Text(item.imdbRating, color = RainAmber, fontSize = 12.sp)
                                }
                                if (isArchive) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(RainEmerald.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text("FREE MP4", color = RainEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (isMovieBox) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(com.rainmovies.app.ui.theme.RainBlue.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text("MOVIEBOX", color = com.rainmovies.app.ui.theme.RainBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
