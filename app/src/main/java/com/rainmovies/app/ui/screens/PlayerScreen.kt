package com.rainmovies.app.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.EmbedServer
import com.rainmovies.app.data.model.Episode
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.model.WatchHistoryEntry
import com.rainmovies.app.ui.components.MediaRail
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary
import java.io.ByteArrayInputStream

private val AD_HOSTS = listOf(
    "doubleclick.net", "googlesyndication.com", "adservice.google", "popads.net",
    "popcash.net", "propellerads.com", "adsterra.com", "highperformanceformat.com",
    "exoclick.com", "clickadu.com", "monetag.com", "acscdn.com", "bvtpk.com",
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerScreen(
    container: AppContainer,
    type: String,
    imdbId: String,
    title: String,
    initialSeason: Int,
    initialEpisode: Int,
    directUrl: String?,
    onBack: () -> Unit,
    onOpenDetail: (type: String, id: String) -> Unit,
) {
    val context = LocalContext.current
    val settings by container.settingsStore.settings.collectAsState()

    var season by remember { mutableIntStateOf(initialSeason) }
    var episode by remember { mutableIntStateOf(initialEpisode) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var recommendations by remember { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var subCount by remember { mutableIntStateOf(0) }

    var servers by remember { mutableStateOf<List<EmbedServer>>(emptyList()) }
    var activeServer by remember { mutableStateOf<EmbedServer?>(null) }
    var serverMenuExpanded by remember { mutableStateOf(false) }

    // Save to watch history immediately
    LaunchedEffect(imdbId, season, episode) {
        container.db.recordHistory(
            WatchHistoryEntry(imdbId = imdbId, type = type, title = title, season = season, episode = episode)
        )
    }

    // Build unified servers (NontonGo #1 default, Abyss Hindi, AutoEmbed, VidLink, 2Embed)
    LaunchedEffect(imdbId, title, type, season, episode, settings.defaultServerId) {
        val list = container.serverEngine.buildServers(
            title = title,
            type = type,
            imdbId = imdbId,
            season = season,
            episode = episode,
            preferredDefaultId = settings.defaultServerId,
        )
        servers = list
        if (activeServer == null || list.none { it.id == activeServer?.id }) {
            activeServer = list.firstOrNull()
        } else {
            activeServer = list.firstOrNull { it.id == activeServer?.id } ?: list.firstOrNull()
        }
    }

    LaunchedEffect(imdbId, type) {
        if (type == "series") {
            episodes = runCatching { container.api.getDetail(type, imdbId).episodes }.getOrDefault(emptyList())
        }
        recommendations = runCatching {
            container.api.getCatalog(type, "top").filter { it.id != imdbId }.take(12)
        }.getOrDefault(emptyList())
        subCount = runCatching {
            container.api.getSubtitles(type, imdbId, season, episode).size
        }.getOrDefault(0)
    }

    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }
    val seasonEps = remember(episodes, season) { episodes.filter { it.season == season } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding(),
    ) {
        // Frosted Top Player Bar (3-dot server selector + persistent Shield toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xE60A0A0E))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (directUrl != null) "Direct ExoPlayer Stream" else if (type == "series") "Season $season · Episode $episode" else (activeServer?.label ?: "Player"),
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                )
            }

            if (directUrl == null) {
                // Persistent Ad-Guard Shield pill
                Surface(
                    shape = CircleShape,
                    color = if (settings.shieldStrict) Color(0x2834D399) else Color(0x18FFFFFF),
                    modifier = Modifier
                        .border(1.dp, if (settings.shieldStrict) Color(0x5534D399) else GlassBorder, CircleShape)
                        .clickable {
                            container.settingsStore.update { it.copy(shieldStrict = !it.shieldStrict) }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            null,
                            tint = if (settings.shieldStrict) RainEmerald else Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (settings.shieldStrict) "Strict" else "Smart",
                            color = if (settings.shieldStrict) RainEmerald else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // 3-Dot Server Menu
                Box {
                    IconButton(onClick = { serverMenuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, null, tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = serverMenuExpanded,
                        onDismissRequest = { serverMenuExpanded = false },
                        containerColor = Color(0xFF16161C),
                    ) {
                        servers.forEach { srv ->
                            val isSel = srv.id == activeServer?.id
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            srv.label,
                                            color = if (isSel) RainBlue else Color.White,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(srv.tag, color = TextSecondary, fontSize = 10.sp)
                                    }
                                },
                                trailingIcon = if (isSel) ({ Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(16.dp)) }) else null,
                                onClick = {
                                    activeServer = srv
                                    serverMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        // Video Engine Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
        ) {
            if (!directUrl.isNullOrBlank()) {
                // ENGINE A: Native Media3 ExoPlayer (Direct HTTPS / HLS / MP4 / Debrid)
                val exoPlayer = remember(directUrl) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(directUrl))
                        prepare()
                        playWhenReady = true
                    }
                }
                DisposableEffect(exoPlayer) {
                    onDispose {
                        container.db.recordHistory(
                            WatchHistoryEntry(
                                imdbId = imdbId,
                                type = type,
                                title = title,
                                season = season,
                                episode = episode,
                                progressMs = exoPlayer.currentPosition,
                                durationMs = exoPlayer.duration.coerceAtLeast(0L),
                            )
                        )
                        exoPlayer.release()
                    }
                }
                AndroidView(
                    factory = {
                        PlayerView(it).apply {
                            player = exoPlayer
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (activeServer != null) {
                // ENGINE B: Ad-Guard Sandboxed WebView (NontonGo / Abyss / AutoEmbed / VidLink / 2Embed)
                val targetUrl = activeServer!!.url
                val shieldOn = settings.shieldStrict
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            setBackgroundColor(android.graphics.Color.BLACK)
                            this.settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                setSupportMultipleWindows(false) // blocks popup tabs!
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    if (shieldOn) {
                                        val host = request?.url?.host?.lowercase().orEmpty()
                                        if (AD_HOSTS.any { host.contains(it) }) {
                                            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    if (scheme != "http" && scheme != "https") return true // block intent:// hijack
                                    val host = request?.url?.host?.lowercase().orEmpty()
                                    if (shieldOn && AD_HOSTS.any { host.contains(it) }) return true
                                    return false
                                }
                            }
                            loadUrl(targetUrl)
                        }
                    },
                    update = { webView ->
                        if (webView.tag != targetUrl) {
                            webView.tag = targetUrl
                            webView.loadUrl(targetUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Status strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0E))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Subtitles, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Text("$subCount OpenSubtitles ready", color = TextSecondary, fontSize = 11.5.sp)
            }
            if (servers.size > 1 && directUrl == null) {
                Text(
                    "Next Server →",
                    color = RainBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        val idx = servers.indexOfFirst { it.id == activeServer?.id }
                        activeServer = servers[(idx + 1) % servers.size]
                    },
                )
            }
        }

        // Below Player: Seasons & Episodes + More Like This
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            if (type == "series" && seasons.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(14.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(seasons) { s ->
                            val active = s == season
                            Surface(
                                shape = CircleShape,
                                color = if (active) Color.White else Color(0x14FFFFFF),
                                modifier = Modifier.clickable { season = s },
                            ) {
                                Text(
                                    "Season $s",
                                    color = if (active) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(seasonEps, key = { it.id }) { ep ->
                            val active = ep.season == season && ep.episode == episode
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) Color(0x332997FF) else Color(0x12FFFFFF),
                                modifier = Modifier
                                    .border(1.dp, if (active) RainBlue else Color(0x16FFFFFF), RoundedCornerShape(12.dp))
                                    .clickable {
                                        season = ep.season
                                        episode = ep.episode
                                    },
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).width(120.dp)) {
                                    Text("EP ${ep.episode}", color = RainBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(ep.title, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (recommendations.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    MediaRail(
                        title = "More Like This",
                        items = recommendations,
                        onItemClick = { onOpenDetail(it.type, it.id) },
                    )
                }
            }
        }
    }
}
