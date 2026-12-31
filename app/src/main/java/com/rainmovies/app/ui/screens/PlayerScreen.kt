package com.rainmovies.app.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.EmbedServer
import com.rainmovies.app.data.model.Episode
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.data.model.SubtitleTrack
import com.rainmovies.app.data.model.WatchHistoryEntry
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary
import java.io.ByteArrayInputStream
import kotlinx.coroutines.delay

private val AD_HOSTS = listOf(
    "doubleclick.net", "googlesyndication.com", "adservice.google", "googletagmanager.com",
    "google-analytics.com", "popads.net", "popcash.net", "propellerads.com", "adsterra.com",
    "highperformanceformat.com", "exoclick.com", "clickadu.com", "monetag.com", "acscdn.com",
    "bvtpk.com", "onclickads", "onclkds", "admaven", "popunder", "juicyads", "trafficjunky",
    "trafficstars", "hilltopads", "mgid.com", "taboola.com", "outbrain.com", "histats.com",
    "yandex.ru/ads", "mc.yandex", "bets", "1xbet", "betway", "parimatch", "mostbet",
    "melbet", "stake.com", "casino", "gambling", "pushwhy", "notix.io", "pushame",
    "alwingulla", "a-ads.com", "adnxs.com", "criteo.com", "pubmatic.com", "rubiconproject",
    "syndication.realsrv", "realsrv.com", "profitabledisplaynetwork", "effectivegatecpm",
    "pl2", "dtscout", "tsyndicate", "wpncdn", "lzj23", "pemsrv",
)

private val SAFE_PLAYER_HOSTS = listOf(
    "nontongo", "vidmario", "vidfast", "vidnest", "autoembed", "vidlink", "2embed", "abyssplayer", "abyss.to",
    "hydrax", "megacloud", "vidcloud", "streamtape", "dood", "mixdrop", "filemoon",
    "cloudflare", "workers.dev", "jsdelivr", "gstatic", "googleapis", "recaptcha",
    "hcaptcha", "jwplayer", "jwpcdn", "plyr.io", "hls", "mp4", "m3u8", "cdn",
)

private val ANTI_POPUP_JS = """
    (function() {
        try {
            window.open = function() { return null; };
            if (window.top !== window.self) { return; }
            document.addEventListener('click', function(e) {
                var a = e.target && e.target.closest ? e.target.closest('a') : null;
                if (a && a.target === '_blank') {
                    e.preventDefault();
                    e.stopPropagation();
                }
            }, true);
        } catch (err) {}
    })();
""".trimIndent()

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private fun hostMatchesRoot(host: String, rootUrl: String): Boolean {
    val rootHost = runCatching { Uri.parse(rootUrl).host?.lowercase().orEmpty() }.getOrDefault("")
    if (rootHost.isBlank() || host.isBlank()) return false
    val baseDomain = rootHost.split(".").takeLast(2).joinToString(".")
    return host == rootHost || host.endsWith(".$baseDomain")
}

private fun isAllowedNavigation(targetHost: String, activeServerUrl: String): Boolean {
    if (targetHost.isBlank()) return false
    if (AD_HOSTS.any { targetHost.contains(it) }) return false
    if (hostMatchesRoot(targetHost, activeServerUrl)) return true
    if (SAFE_PLAYER_HOSTS.any { targetHost.contains(it) }) return true
    return false
}

private fun setImmersiveFullscreen(activity: Activity?, enabled: Boolean) {
    val act = activity ?: return
    val window = act.window
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (enabled) {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}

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
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val settings by container.settingsStore.settings.collectAsState()

    var season by remember { mutableIntStateOf(initialSeason) }
    var episode by remember { mutableIntStateOf(initialEpisode) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var recommendations by remember {
        mutableStateOf(
            container.api.getCachedCatalog(type, "top")?.filter { it.id != imdbId }?.take(18).orEmpty()
        )
    }
    var subtitles by remember { mutableStateOf<List<SubtitleTrack>>(emptyList()) }
    var activeSubtitle by remember { mutableStateOf<SubtitleTrack?>(null) }

    var servers by remember { mutableStateOf<List<EmbedServer>>(emptyList()) }
    var activeServer by remember { mutableStateOf<EmbedServer?>(null) }
    var serverMenuExpanded by remember { mutableStateOf(false) }
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var subtitleMenuExpanded by remember { mutableStateOf(false) }
    var blockedCount by remember { mutableIntStateOf(0) }

    // True Fullscreen state (for BOTH ExoPlayer & WebView HTML5 customView)
    var isFullscreen by remember { mutableStateOf(false) }
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var playbackSpeed by remember(settings.defaultPlaybackSpeed) { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }

    // Gesture HUD overlay states
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudType by remember { mutableStateOf("") }
    var gestureHudToken by remember { mutableIntStateOf(0) }

    // Exit fullscreen cleanly on Back press
    BackHandler(enabled = isFullscreen || customVideoView != null) {
        if (customVideoView != null) {
            customViewCallback?.onCustomViewHidden()
            customVideoView = null
            customViewCallback = null
        }
        isFullscreen = false
        setImmersiveFullscreen(activity, false)
    }

    LaunchedEffect(isFullscreen) {
        setImmersiveFullscreen(activity, isFullscreen)
    }

    DisposableEffect(Unit) {
        onDispose {
            setImmersiveFullscreen(activity, false)
        }
    }

    LaunchedEffect(gestureHudToken) {
        if (gestureHudText != null) {
            delay(900)
            gestureHudText = null
        }
    }

    LaunchedEffect(imdbId, season, episode) {
        container.db.recordHistory(
            WatchHistoryEntry(imdbId = imdbId, type = type, title = title, season = season, episode = episode)
        )
    }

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

    LaunchedEffect(imdbId, type, season, episode) {
        if (type == "series" && episodes.isEmpty()) {
            episodes = runCatching { container.api.getDetail(type, imdbId).episodes }.getOrDefault(emptyList())
        }
        if (recommendations.isEmpty()) {
            recommendations = runCatching {
                container.api.getCatalog(type, "top").filter { it.id != imdbId }.take(18)
            }.getOrDefault(emptyList())
        }
        subtitles = runCatching {
            container.api.getSubtitles(type, imdbId, season, episode)
        }.getOrDefault(emptyList())
    }

    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }
    val seasonEps = remember(episodes, season) { episodes.filter { it.season == season } }

    val exoPlayer = remember(directUrl) {
        if (directUrl.isNullOrBlank()) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(directUrl))
            setPlaybackSpeed(playbackSpeed)
            prepare()
            playWhenReady = true
        }
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        exoPlayer?.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(exoPlayer, activeSubtitle) {
        val player = exoPlayer ?: return@LaunchedEffect
        val url = directUrl ?: return@LaunchedEffect
        val sub = activeSubtitle ?: return@LaunchedEffect
        val pos = player.currentPosition.coerceAtLeast(0L)
        val mime = if (sub.url.contains(".vtt", ignoreCase = true)) MimeTypes.TEXT_VTT else MimeTypes.APPLICATION_SUBRIP
        val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
            .setMimeType(mime)
            .setLanguage(sub.lang)
            .setLabel(sub.langLabel)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val item = MediaItem.Builder()
            .setUri(url)
            .setSubtitleConfigurations(listOf(subConfig))
            .build()
        player.setMediaItem(item, pos)
        player.prepare()
        player.playWhenReady = true
    }

    DisposableEffect(exoPlayer, settings.autoPlayNext, episodes, season, episode) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && settings.autoPlayNext && type == "series") {
                    val idx = episodes.indexOfFirst { it.season == season && it.episode == episode }
                    val next = if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
                    if (next != null) {
                        season = next.season
                        episode = next.episode
                        Toast.makeText(context, "Playing S${next.season}E${next.episode}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        exoPlayer?.addListener(listener)
        onDispose { exoPlayer?.removeListener(listener) }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer?.let { p ->
                container.db.recordHistory(
                    WatchHistoryEntry(
                        imdbId = imdbId,
                        type = type,
                        title = title,
                        season = season,
                        episode = episode,
                        progressMs = p.currentPosition,
                        durationMs = p.duration.coerceAtLeast(0L),
                    )
                )
                p.release()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier),
        ) {
            // Minimal Clean Top Bar (hidden in fullscreen)
            if (!isFullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF07070A))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            title,
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (directUrl != null) "Direct · ${playbackSpeed}x"
                            else buildString {
                                if (type == "series") append("S$season·E$episode · ")
                                append(activeServer?.label ?: "Player")
                                if (blockedCount > 0) append(" · $blockedCount blocked")
                            },
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }

                    if (directUrl != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                        IconButton(onClick = {
                            runCatching {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9))
                                    .build()
                                activity.enterPictureInPictureMode(params)
                            }
                        }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.PictureInPictureAlt, "PiP", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }

                    if (directUrl == null) {
                        Surface(
                            shape = CircleShape,
                            color = if (settings.shieldStrict) Color(0x2834D399) else Color(0x18FFFFFF),
                            modifier = Modifier
                                .border(1.dp, if (settings.shieldStrict) Color(0x6634D399) else GlassBorder, CircleShape)
                                .clickable {
                                    container.settingsStore.update { it.copy(shieldStrict = !it.shieldStrict) }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    null,
                                    tint = if (settings.shieldStrict) RainEmerald else Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (settings.shieldStrict) "Strict" else "Smart",
                                    color = if (settings.shieldStrict) RainEmerald else Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Box {
                            IconButton(onClick = { serverMenuExpanded = true }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.MoreVert, "Servers", tint = Color.White, modifier = Modifier.size(20.dp))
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
            }

            // Video Engine Surface (clean FIT scaling — NO unwanted zoom!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                    .background(Color.Black),
            ) {
                if (exoPlayer != null) {
                    AndroidView(
                        factory = {
                            PlayerView(it).apply {
                                player = exoPlayer
                                this.resizeMode = resizeMode
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                            }
                        },
                        update = { view -> view.resizeMode = resizeMode },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Gesture layer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(settings.skipSeconds, exoPlayer) {
                                detectTapGestures(
                                    onDoubleTap = { offset ->
                                        val skipMs = settings.skipSeconds * 1000L
                                        if (offset.x < size.width / 2f) {
                                            exoPlayer.seekTo((exoPlayer.currentPosition - skipMs).coerceAtLeast(0L))
                                            gestureHudType = "seek"
                                            gestureHudText = "⏪ -${settings.skipSeconds}s"
                                        } else {
                                            val maxDur = exoPlayer.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                                            exoPlayer.seekTo((exoPlayer.currentPosition + skipMs).coerceAtMost(maxDur))
                                            gestureHudType = "seek"
                                            gestureHudText = "⏩ +${settings.skipSeconds}s"
                                        }
                                        gestureHudToken++
                                    }
                                )
                            }
                            .pointerInput(activity) {
                                var startX = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { startX = it.x },
                                    onVerticalDrag = { _, dragAmount ->
                                        val delta = -dragAmount / (size.height.coerceAtLeast(1) * 1.4f)
                                        if (startX < size.width / 2f && activity != null) {
                                            val lp = activity.window.attributes
                                            val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                            val next = (cur + delta).coerceIn(0.05f, 1.0f)
                                            lp.screenBrightness = next
                                            activity.window.attributes = lp
                                            gestureHudType = "brightness"
                                            gestureHudText = "${(next * 100).toInt()}%"
                                            gestureHudToken++
                                        } else {
                                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                            val step = if (delta > 0.03f) 1 else if (delta < -0.03f) -1 else 0
                                            if (step != 0) {
                                                val next = (curVol + step).coerceIn(0, maxVol)
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                                gestureHudType = "volume"
                                                gestureHudText = "${(next * 100 / maxVol)}%"
                                                gestureHudToken++
                                            }
                                        }
                                    }
                                )
                            },
                    )

                    if (gestureHudText != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC121217),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (gestureHudType) {
                                    "brightness" -> Icon(Icons.Rounded.BrightnessHigh, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    "volume" -> Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(gestureHudText!!, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (activeServer != null) {
                    val targetUrl = activeServer!!.url
                    val shieldStrict = settings.shieldStrict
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
                                    builtInZoomControls = false
                                    displayZoomControls = false
                                    setSupportZoom(false) // prevents accidental pinch/auto zoom!
                                    setSupportMultipleWindows(true) // paired with onCreateWindow -> false to swallow popups
                                    javaScriptCanOpenWindowsAutomatically = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: android.os.Message?,
                                    ): Boolean {
                                        blockedCount++
                                        return false // strictly block ALL popup tabs!
                                    }

                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        if (view == null) return
                                        if (customVideoView != null) {
                                            callback?.onCustomViewHidden()
                                            return
                                        }
                                        customVideoView = view
                                        customViewCallback = callback
                                        isFullscreen = true
                                    }

                                    override fun onHideCustomView() {
                                        customVideoView = null
                                        customViewCallback = null
                                        isFullscreen = false
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        view?.evaluateJavascript(ANTI_POPUP_JS, null)
                                    }

                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): WebResourceResponse? {
                                        if (shieldStrict) {
                                            val host = request?.url?.host?.lowercase().orEmpty()
                                            val full = request?.url?.toString()?.lowercase().orEmpty()
                                            if (AD_HOSTS.any { host.contains(it) || full.contains(it) }) {
                                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                            }
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return true
                                        val scheme = uri.scheme?.lowercase().orEmpty()
                                        if (scheme != "http" && scheme != "https") {
                                            blockedCount++
                                            return true // block intent://, market://, etc.
                                        }
                                        val host = uri.host?.lowercase().orEmpty()
                                        val currentServerUrl = (view?.tag as? String) ?: targetUrl
                                        if (AD_HOSTS.any { host.contains(it) }) {
                                            blockedCount++
                                            return true
                                        }
                                        // Strict mode blocks ALL unknown top-level redirects!
                                        if (shieldStrict && request.isForMainFrame && !isAllowedNavigation(host, currentServerUrl)) {
                                            blockedCount++
                                            return true
                                        }
                                        return false
                                    }
                                }
                                tag = targetUrl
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

            // Clean Action Strip below player (hidden in fullscreen)
            if (!isFullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0E))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Subtitles
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (activeSubtitle != null) RainBlue.copy(alpha = 0.2f) else Color(0x14FFFFFF))
                                    .clickable(enabled = subtitles.isNotEmpty()) { subtitleMenuExpanded = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Subtitles, null, tint = if (activeSubtitle != null) RainBlue else TextSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    activeSubtitle?.langLabel ?: "${subtitles.size} Subs",
                                    color = if (activeSubtitle != null) RainBlue else TextSecondary,
                                    fontSize = 11.5.sp,
                                )
                            }
                            DropdownMenu(
                                expanded = subtitleMenuExpanded,
                                onDismissRequest = { subtitleMenuExpanded = false },
                                containerColor = Color(0xFF16161C),
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Off", color = if (activeSubtitle == null) RainBlue else Color.White) },
                                    onClick = {
                                        activeSubtitle = null
                                        subtitleMenuExpanded = false
                                    },
                                )
                                subtitles.take(15).forEach { sub ->
                                    val isSel = sub.id == activeSubtitle?.id
                                    DropdownMenuItem(
                                        text = { Text("${sub.langLabel} (${sub.lang.uppercase()})", color = if (isSel) RainBlue else Color.White, maxLines = 1) },
                                        trailingIcon = if (isSel) ({ Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(16.dp)) }) else null,
                                        onClick = {
                                            activeSubtitle = sub
                                            subtitleMenuExpanded = false
                                            if (exoPlayer == null) {
                                                Toast.makeText(context, "Subtitle active in direct ExoPlayer", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (exoPlayer != null) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x14FFFFFF))
                                        .clickable { speedMenuExpanded = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Speed, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Text("${playbackSpeed}x", color = Color.White, fontSize = 11.5.sp)
                                }
                                DropdownMenu(
                                    expanded = speedMenuExpanded,
                                    onDismissRequest = { speedMenuExpanded = false },
                                    containerColor = Color(0xFF16161C),
                                ) {
                                    SPEED_OPTIONS.forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x", color = if (spd == playbackSpeed) RainBlue else Color.White) },
                                            onClick = {
                                                playbackSpeed = spd
                                                speedMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x14FFFFFF))
                                    .clickable {
                                        resizeMode = when (resizeMode) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.AspectRatio, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Fill"
                                        else -> "Fit"
                                    },
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (servers.size > 1 && directUrl == null) {
                            Text(
                                "Next →",
                                color = RainBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    val idx = servers.indexOfFirst { it.id == activeServer?.id }
                                    activeServer = servers[(idx + 1) % servers.size]
                                },
                            )
                        }
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                "Fullscreen",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Below Player: Seasons/Episodes + YouTube-style Recommended Scroll Feed
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 36.dp),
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
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "Up Next & Similar",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                        items(recommendations, key = { "${it.type}-${it.id}" }) { rec ->
                            YouTubeStyleRecRow(
                                item = rec,
                                onClick = { onOpenDetail(rec.type, rec.id) },
                            )
                        }
                    }
                }
            }
        }

        // True Fullscreen HTML5 Custom Video Overlay (for WebView embeds!)
        customVideoView?.let { videoView ->
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        (videoView.parent as? ViewGroup)?.removeView(videoView)
                        addView(
                            videoView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxSize().background(Color.Black),
            )
        }
    }
}

@Composable
private fun YouTubeStyleRecRow(
    item: MediaSummary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418)),
        ) {
            AsyncImage(
                model = item.background ?: item.poster,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (!item.imdbRating.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = RainAmber, modifier = Modifier.size(10.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(item.imdbRating, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                item.year.takeIf { it.isNotBlank() },
                item.genres.firstOrNull(),
                item.type.uppercase(),
            ).joinToString(" · ")
            Text(
                text = meta,
                color = TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
