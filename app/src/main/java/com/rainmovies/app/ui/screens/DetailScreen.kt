package com.rainmovies.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.Episode
import com.rainmovies.app.data.model.MediaDetail
import com.rainmovies.app.data.model.ParsedStream
import com.rainmovies.app.data.model.WatchlistEntry
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary

@Composable
fun DetailScreen(
    container: AppContainer,
    type: String,
    imdbId: String,
    onBack: () -> Unit,
    onWatch: (type: String, imdbId: String, title: String, season: Int, episode: Int, directUrl: String?) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val settings by container.settingsStore.settings.collectAsState()
    val watchlist by container.db.watchlist.collectAsState()

    var detail by remember { mutableStateOf<MediaDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var selectedSeason by remember { mutableIntStateOf(1) }
    var selectedEpisode by remember { mutableStateOf<Episode?>(null) }

    var streams by remember { mutableStateOf<List<ParsedStream>>(emptyList()) }
    var loadingStreams by remember { mutableStateOf(false) }

    // Torrentio Filter Chips
    var streamFilter by remember { mutableStateOf("All") }
    val filterOptions = listOf("All", "4K", "1080p", "720p", "HDR", "Cached")

    LaunchedEffect(type, imdbId) {
        loading = true
        val res = runCatching { container.api.getDetail(type, imdbId) }.getOrNull()
        detail = res
        val firstEp = res?.episodes?.firstOrNull()
        if (firstEp != null) {
            selectedSeason = firstEp.season
            selectedEpisode = firstEp
        }
        loading = false
    }

    LaunchedEffect(type, imdbId, detail?.summary?.name, selectedEpisode, settings.providers, settings.languages, settings.debridApiKey, settings.qualityExclusions, settings.sortBy) {
        if (type == "series" && selectedEpisode == null && detail?.episodes?.isNotEmpty() == true) return@LaunchedEffect
        loadingStreams = true
        val torrentioStreams = runCatching {
            container.api.getStreams(
                type = type,
                imdbId = imdbId,
                settings = settings,
                season = selectedEpisode?.season,
                episode = selectedEpisode?.episode,
            )
        }.getOrDefault(emptyList())
        val movieBoxTitle = detail?.summary?.name.orEmpty()
        val mbStreams = if (movieBoxTitle.isNotBlank()) {
            runCatching {
                container.api.getMovieBoxStreams(
                    title = movieBoxTitle,
                    type = type,
                    season = selectedEpisode?.season ?: 1,
                    episode = selectedEpisode?.episode ?: 1,
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        streams = mbStreams + torrentioStreams
        loadingStreams = false
    }

    val filteredStreams = remember(streams, streamFilter) {
        when (streamFilter) {
            "4K" -> streams.filter { it.resolution.contains("4K", ignoreCase = true) || it.resolution.contains("2160", ignoreCase = true) }
            "1080p" -> streams.filter { it.resolution.contains("1080", ignoreCase = true) }
            "720p" -> streams.filter { it.resolution.contains("720", ignoreCase = true) }
            "HDR" -> streams.filter { it.hdr.isNotEmpty() }
            "Cached" -> streams.filter { it.isCached || it.directUrl != null }
            else -> streams
        }
    }

    if (loading) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    val summary = detail?.summary
    if (summary == null) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Title not found", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.clickable(onClick = onBack)) {
                    Text("Go Back", color = Color.Black, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                }
            }
        }
        return
    }

    val saved = watchlist.any { it.imdbId == summary.id }
    val seasons = remember(detail) { detail?.episodes?.map { it.season }?.distinct()?.sorted().orEmpty() }
    val seasonEps = remember(detail, selectedSeason) {
        detail?.episodes?.filter { it.season == selectedSeason }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentPadding = PaddingValues(bottom = 48.dp),
    ) {
        // Backdrop
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                AsyncImage(
                    model = summary.background ?: summary.poster,
                    contentDescription = summary.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x66000000),
                                0.5f to Color(0x44000000),
                                1f to Color.Black,
                            )
                        ),
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0x88000000)),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
            }
        }

        // Info & CTAs
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(type.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (!summary.imdbRating.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = RainAmber, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(summary.imdbRating, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (summary.year.isNotBlank()) Text(summary.year, color = TextSecondary, fontSize = 12.5.sp)
                    if (!summary.runtime.isNullOrBlank()) Text("· ${summary.runtime}", color = TextSecondary, fontSize = 12.5.sp)
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = summary.name,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp,
                )

                if (summary.genres.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(summary.genres.joinToString(" · "), color = TextSecondary, fontSize = 12.5.sp)
                }

                if (summary.description.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(summary.description, color = Color(0xCCFFFFFF), fontSize = 13.5.sp, lineHeight = 20.sp)
                }

                if (summary.cast.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Cast: ${summary.cast.take(5).joinToString(", ")}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onWatch(
                                    type,
                                    imdbId,
                                    summary.name,
                                    selectedEpisode?.season ?: 1,
                                    selectedEpisode?.episode ?: 1,
                                    null,
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (type == "series" && selectedEpisode != null) {
                                    "Watch S${selectedEpisode!!.season}E${selectedEpisode!!.episode}"
                                } else {
                                    "Watch Now"
                                },
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0x1FFFFFFF),
                        modifier = Modifier
                            .border(1.dp, GlassBorder, CircleShape)
                            .clickable {
                                container.db.toggleWatchlist(
                                    WatchlistEntry(summary.id, summary.type, summary.name, summary.poster, summary.year, summary.imdbRating)
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (saved) Icons.Rounded.Check else Icons.Rounded.Bookmark, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (saved) "Saved" else "Save", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Series Seasons & Episodes
        if (type == "series" && seasons.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                Text(
                    "Episodes",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(seasons) { s ->
                        val active = s == selectedSeason
                        Surface(
                            shape = CircleShape,
                            color = if (active) Color.White else Color(0x14FFFFFF),
                            modifier = Modifier.clickable {
                                selectedSeason = s
                                selectedEpisode = detail?.episodes?.firstOrNull { it.season == s }
                            },
                        ) {
                            Text(
                                "Season $s",
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            items(seasonEps, key = { it.id }) { ep ->
                val isCurrent = selectedEpisode?.id == ep.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) Color(0x2B2997FF) else Color(0x10FFFFFF))
                        .border(1.dp, if (isCurrent) Color(0x662997FF) else Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                        .clickable {
                            selectedEpisode = ep
                            onWatch(type, imdbId, summary.name, ep.season, ep.episode, null)
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = ep.thumbnail ?: summary.poster,
                        contentDescription = ep.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(96.dp)
                            .height(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF141418)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("EP ${ep.episode}", color = RainBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(ep.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (ep.overview.isNotBlank()) {
                            Text(ep.overview, color = TextSecondary, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Torrentio Streams + Filter Chips
        item {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Torrentio Streams", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                if (!loadingStreams) {
                    Text("${filteredStreams.size}/${streams.size}", color = TextSecondary, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filterOptions) { chip ->
                    val active = streamFilter == chip
                    Surface(
                        shape = CircleShape,
                        color = if (active) Color.White else Color(0x14FFFFFF),
                        modifier = Modifier
                            .border(1.dp, if (active) Color.White else Color(0x18FFFFFF), CircleShape)
                            .clickable { streamFilter = chip },
                    ) {
                        Text(
                            chip,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (loadingStreams) {
            item {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp))
                }
            }
        } else if (filteredStreams.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (streams.isEmpty()) "No Torrentio streams found. Try Watch Now." else "No streams match \"$streamFilter\".",
                        color = TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        } else {
            items(filteredStreams.take(30), key = { it.id }) { stream ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x10FFFFFF))
                        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (stream.resolution == "4K") Color(0x33FBBF24) else Color(0x332997FF))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(stream.resolution, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        if (stream.isCached) {
                            Text(stream.debridTag ?: "DIRECT", color = RainEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                        if (stream.hdr.isNotEmpty()) {
                            Text(stream.hdr.joinToString(" "), color = RainAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        if (stream.codec.isNotBlank()) Text(stream.codec, color = TextSecondary, fontSize = 10.5.sp)
                        if (stream.audio.isNotBlank()) Text(stream.audio, color = TextSecondary, fontSize = 10.5.sp)
                        stream.languages.take(2).forEach {
                            Text(it, color = Color(0xFF7DD3FC), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stream.filename, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "👤 ${stream.seeders} · ${stream.sizeText.ifBlank { "?" }} · ${stream.provider}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (stream.directUrl != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.clickable {
                                        onWatch(type, imdbId, summary.name, selectedEpisode?.season ?: 1, selectedEpisode?.episode ?: 1, stream.directUrl)
                                    },
                                ) {
                                    Text("Play", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                                }
                            }
                            if (stream.magnetUrl != null) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(stream.magnetUrl))
                                        Toast.makeText(context, "Magnet copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(stream.magnetUrl)))
                                        }.onFailure {
                                            Toast.makeText(context, "Install VLC or Stremio to open magnet", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
