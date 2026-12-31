package com.rainmovies.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rainmovies.app.AppContainer
import com.rainmovies.app.data.model.AppSettings
import com.rainmovies.app.data.model.DEFAULT_PROVIDERS
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.RainEmerald
import com.rainmovies.app.ui.theme.TextSecondary

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    PLAYER("Player & Controls"),
    LANGUAGES("Languages"),
    TORRENTIO("Torrentio Filters"),
    DEBRID("Debrid & API Keys"),
    STORAGE("Storage & Backup"),
    ABOUT("About"),
}

private val AVAILABLE_LANGUAGES = listOf(
    "all" to "All Languages",
    "english" to "English",
    "hindi" to "Hindi",
    "japanese" to "Japanese",
    "korean" to "Korean",
    "spanish" to "Spanish",
    "french" to "French",
    "german" to "German",
    "tamil" to "Tamil",
    "telugu" to "Telugu",
    "malayalam" to "Malayalam",
    "italian" to "Italian",
    "portuguese" to "Portuguese",
    "russian" to "Russian",
    "chinese" to "Chinese",
    "arabic" to "Arabic",
    "turkish" to "Turkish",
    "polish" to "Polish",
)

private val SUBTITLE_LANGS = listOf(
    "eng" to "English",
    "hin" to "Hindi",
    "jpn" to "Japanese",
    "kor" to "Korean",
    "spa" to "Spanish",
    "fre" to "French",
    "ger" to "German",
    "tam" to "Tamil",
    "tel" to "Telugu",
    "ara" to "Arabic",
)

private val QUALITY_EXCLUSIONS = listOf(
    "cam" to "CAM",
    "scr" to "SCR / TS",
    "4k" to "4K / UHD",
    "1080p" to "1080p",
    "720p" to "720p",
    "480p" to "480p",
    "hdr" to "HDR",
    "dolbyvision" to "Dolby Vision",
)

private val SORT_OPTIONS = listOf(
    "qualityseeders" to "Quality + Seeders (Best)",
    "quality" to "Highest Quality First",
    "seeders" to "Most Seeders First",
    "size" to "Largest Size First",
)

private val DEFAULT_SERVER_OPTIONS = listOf(
    "nontongo" to "NontonGo (Recommended Default)",
    "autoembed" to "AutoEmbed (Verified Global)",
    "vidlink" to "VidLink (HD Movies)",
    "2embed" to "2Embed (Backup)",
)

@Composable
fun SettingsScreen(container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsState()
    val watchlist by container.db.watchlist.collectAsState()
    val history by container.db.history.collectAsState()

    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            if (targetState == SettingsPage.ROOT) {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 3 } + fadeOut())
            } else {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 4 } + fadeOut())
            }
        },
        label = "settings_nav",
    ) { page ->
        when (page) {
            SettingsPage.ROOT -> SettingsRootScreen(
                settings = settings,
                watchlistCount = watchlist.size,
                historyCount = history.size,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onNavigate = { currentPage = it },
            )
            SettingsPage.APPEARANCE -> AppearanceSettingsPage(
                container = container,
                settings = settings,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.PLAYER -> PlayerSettingsPage(
                container = container,
                settings = settings,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.LANGUAGES -> LanguagesSettingsPage(
                container = container,
                settings = settings,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.TORRENTIO -> TorrentioSettingsPage(
                container = container,
                settings = settings,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.DEBRID -> DebridSettingsPage(
                container = container,
                settings = settings,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.STORAGE -> StorageSettingsPage(
                container = container,
                watchlistCount = watchlist.size,
                historyCount = history.size,
                onBack = { currentPage = SettingsPage.ROOT },
            )
            SettingsPage.ABOUT -> AboutSettingsPage(
                onBack = { currentPage = SettingsPage.ROOT },
            )
        }
    }
}

@Composable
private fun SettingsRootScreen(
    settings: AppSettings,
    watchlistCount: Int,
    historyCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNavigate: (SettingsPage) -> Unit,
) {
    val q = searchQuery.trim().lowercase()

    data class NavEntry(
        val group: String,
        val page: SettingsPage,
        val icon: ImageVector,
        val iconTint: Color,
        val title: String,
        val subtitle: String,
        val keywords: String,
    )

    val entries = listOf(
        NavEntry(
            group = "Interface",
            page = SettingsPage.APPEARANCE,
            icon = Icons.Rounded.Palette,
            iconTint = Color(0xFFBF5AF2),
            title = "Appearance",
            subtitle = "${settings.themeMode.replaceFirstChar { it.uppercase() }} · Glass ${if (settings.glassEffects) "ON" else "OFF"}",
            keywords = "theme oled black charcoal nothing glass ui dark",
        ),
        NavEntry(
            group = "Playback",
            page = SettingsPage.PLAYER,
            icon = Icons.Rounded.PlayCircle,
            iconTint = RainBlue,
            title = "Player & Controls",
            subtitle = "${settings.defaultServerId.replaceFirstChar { it.uppercase() }} · Shield ${if (settings.shieldStrict) "Strict" else "Smart"} · ${settings.skipSeconds}s skip",
            keywords = "server nontongo autoembed shield adblock skip speed pip subtitles",
        ),
        NavEntry(
            group = "Discovery & Streams",
            page = SettingsPage.LANGUAGES,
            icon = Icons.Rounded.Language,
            iconTint = Color(0xFF30D158),
            title = "Languages",
            subtitle = if ("all" in settings.languages) "All Languages" else settings.languages.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } },
            keywords = "hindi english japanese korean tamil telugu spanish world cinema",
        ),
        NavEntry(
            group = "Discovery & Streams",
            page = SettingsPage.TORRENTIO,
            icon = Icons.Rounded.FilterList,
            iconTint = Color(0xFFFF9F0A),
            title = "Torrentio Filters",
            subtitle = "${settings.providers.size} indexers · ${settings.qualityExclusions.size} excluded",
            keywords = "torrentio providers yts nyaasi 1337x cam scr 4k hdr sort seeders",
        ),
        NavEntry(
            group = "Discovery & Streams",
            page = SettingsPage.DEBRID,
            icon = Icons.Rounded.Key,
            iconTint = Color(0xFF64D2FF),
            title = "Debrid & API Keys",
            subtitle = buildString {
                append(if (settings.debridApiKey.isNotBlank()) "${settings.debridProvider.uppercase()} linked" else "No Debrid key")
                append(" · ")
                append(if (settings.tmdbApiKey.isNotBlank()) "TMDB linked" else "Built-in catalog")
            },
            keywords = "real-debrid torbox alldebrid tmdb api key token direct",
        ),
        NavEntry(
            group = "Data & System",
            page = SettingsPage.STORAGE,
            icon = Icons.Rounded.Storage,
            iconTint = Color(0xFFFF453A),
            title = "Storage & Backup",
            subtitle = "$watchlistCount saved · $historyCount watched",
            keywords = "export backup json clear history reset storage",
        ),
        NavEntry(
            group = "Data & System",
            page = SettingsPage.ABOUT,
            icon = Icons.Rounded.Info,
            iconTint = Color(0xFF98989D),
            title = "About",
            subtitle = "Rain Movies v1.1.0 · Echo OLED Suite",
            keywords = "version about credits cinemeta opensubtitles toonstream",
        ),
    )

    val filtered = if (q.isEmpty()) entries else entries.filter {
        it.title.lowercase().contains(q) ||
            it.subtitle.lowercase().contains(q) ||
            it.keywords.contains(q)
    }
    val grouped = filtered.groupBy { it.group }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search settings...", color = TextSecondary, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF14141A),
                    unfocusedContainerColor = Color(0xFF121217),
                    focusedBorderColor = RainBlue.copy(alpha = 0.6f),
                    unfocusedBorderColor = Color(0x16FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (grouped.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("No settings match \"$searchQuery\"", color = TextSecondary, fontSize = 14.sp)
                }
            }
        } else {
            grouped.forEach { (groupTitle, items) ->
                item(key = groupTitle) {
                    SettingsGroup(title = groupTitle) {
                        items.forEachIndexed { idx, entry ->
                            SettingsNavRow(
                                icon = entry.icon,
                                iconTint = entry.iconTint,
                                title = entry.title,
                                subtitle = entry.subtitle,
                                onClick = { onNavigate(entry.page) },
                            )
                            if (idx < items.lastIndex) SettingsDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    val themes = listOf(
        Triple("oled", "Pure Black OLED", "True #000000 for AMOLED displays"),
        Triple("charcoal", "Charcoal Dark", "Soft #121216 elevated dark surface"),
        Triple("nothing", "Minimal Contrast", "Crisp high-contrast dark theme"),
    )

    SettingsSubPageScaffold(title = "Appearance", onBack = onBack) {
        item {
            // Live Theme Preview Card
            val previewBg = when (settings.themeMode) {
                "oled" -> Color.Black
                "charcoal" -> Color(0xFF14141A)
                else -> Color(0xFF0A0A0D)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(previewBg)
                    .border(1.dp, if (settings.glassEffects) Color(0x33FFFFFF) else Color(0x14FFFFFF), RoundedCornerShape(22.dp))
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RainBlue.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Palette, null, tint = RainBlue)
                    }
                    Column {
                        Text("Live Preview", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(
                            "${settings.themeMode.replaceFirstChar { it.uppercase() }} · Glass ${if (settings.glassEffects) "enabled" else "flat"}",
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = "Theme Mode") {
                themes.forEachIndexed { idx, (id, title, subtitle) ->
                    val selected = settings.themeMode == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                container.settingsStore.update {
                                    it.copy(themeMode = id, pureBlackOled = id == "oled")
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                    if (idx < themes.lastIndex) SettingsDivider()
                }
            }
        }

        item {
            SettingsGroup(title = "Surfaces") {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Glass Effects",
                    subtitle = "Translucent borders & floating controls",
                    checked = settings.glassEffects,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(glassEffects = v) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerSettingsPage(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    var showServerDialog by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(title = "Player & Controls", onBack = onBack) {
        item {
            SettingsGroup(title = "Streaming Engine") {
                SettingsClickRow(
                    icon = Icons.Rounded.Dns,
                    title = "Default Server",
                    subtitle = DEFAULT_SERVER_OPTIONS.firstOrNull { it.first == settings.defaultServerId }?.second ?: settings.defaultServerId,
                    onClick = { showServerDialog = true },
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Shield,
                    title = "Ad-Guard Shield (Strict)",
                    subtitle = "Block popup tabs, ad hosts & intent redirects",
                    checked = settings.shieldStrict,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(shieldStrict = v) } },
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.FastForward,
                    title = "Auto-Play Next Episode",
                    subtitle = "Automatically advance when an episode ends",
                    checked = settings.autoPlayNext,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(autoPlayNext = v) } },
                )
            }
        }

        item {
            SettingsGroup(title = "Double-Tap Skip Duration") {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        val active = settings.skipSeconds == sec
                        FilterChipPill(
                            label = "${sec}s",
                            selected = active,
                            onClick = { container.settingsStore.update { it.copy(skipSeconds = sec) } },
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = "Default Playback Speed") {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        val active = settings.defaultPlaybackSpeed == spd
                        FilterChipPill(
                            label = "${spd}x",
                            selected = active,
                            onClick = { container.settingsStore.update { it.copy(defaultPlaybackSpeed = spd) } },
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = "Preferred Subtitles") {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Subtitles, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("OpenSubtitles default language", color = TextSecondary, fontSize = 12.sp)
                }
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SUBTITLE_LANGS.forEach { (code, name) ->
                        FilterChipPill(
                            label = name,
                            selected = settings.preferredSubtitleLang == code,
                            onClick = { container.settingsStore.update { it.copy(preferredSubtitleLang = code) } },
                        )
                    }
                }
            }
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = Color(0xFF16161C),
            title = { Text("Default Server", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DEFAULT_SERVER_OPTIONS.forEach { (id, label) ->
                        val selected = settings.defaultServerId == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    container.settingsStore.update { it.copy(defaultServerId = id) }
                                    showServerDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                color = if (selected) RainBlue else Color.White,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("Close", color = RainBlue) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguagesSettingsPage(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    SettingsSubPageScaffold(title = "Languages", onBack = onBack) {
        item {
            Text(
                "Select preferred audio/catalog languages for Torrentio streams & discovery.",
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }
        item {
            SettingsGroup(title = "Preferred Languages") {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AVAILABLE_LANGUAGES.forEach { (id, label) ->
                        val selected = id in settings.languages
                        FilterChipPill(
                            label = label,
                            selected = selected,
                            onClick = {
                                container.settingsStore.update { s ->
                                    val next = if (id == "all") {
                                        setOf("all")
                                    } else {
                                        val base = s.languages - "all"
                                        val toggled = if (id in base) base - id else base + id
                                        if (toggled.isEmpty()) setOf("all") else toggled
                                    }
                                    s.copy(languages = next)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TorrentioSettingsPage(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    SettingsSubPageScaffold(title = "Torrentio Filters", onBack = onBack) {
        item {
            SettingsGroup(title = "Sort Order") {
                SORT_OPTIONS.forEachIndexed { idx, (id, label) ->
                    val selected = settings.sortBy == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { container.settingsStore.update { it.copy(sortBy = id) } }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, color = if (selected) RainBlue else Color.White, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Rounded.Check, null, tint = RainBlue, modifier = Modifier.size(18.dp))
                    }
                    if (idx < SORT_OPTIONS.lastIndex) SettingsDivider()
                }
            }
        }

        item {
            SettingsGroup(title = "Exclude Qualities") {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUALITY_EXCLUSIONS.forEach { (id, label) ->
                        val excluded = id in settings.qualityExclusions
                        FilterChipPill(
                            label = if (excluded) "✕ $label" else label,
                            selected = excluded,
                            activeColor = Color(0xFFFF453A),
                            onClick = {
                                container.settingsStore.update { s ->
                                    val next = if (id in s.qualityExclusions) s.qualityExclusions - id else s.qualityExclusions + id
                                    s.copy(qualityExclusions = next)
                                }
                            },
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = "Indexers (${settings.providers.size}/${DEFAULT_PROVIDERS.size})") {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DEFAULT_PROVIDERS.sorted().forEach { prov ->
                        val active = prov in settings.providers
                        FilterChipPill(
                            label = prov.uppercase(),
                            selected = active,
                            onClick = {
                                container.settingsStore.update { s ->
                                    val next = if (prov in s.providers) {
                                        if (s.providers.size > 1) s.providers - prov else s.providers
                                    } else {
                                        s.providers + prov
                                    }
                                    s.copy(providers = next)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebridSettingsPage(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    var showDebridDialog by remember { mutableStateOf(false) }
    var showTmdbDialog by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(title = "Debrid & API Keys", onBack = onBack) {
        item {
            SettingsGroup(title = "Direct Cached Streaming") {
                SettingsClickRow(
                    icon = Icons.Rounded.Key,
                    title = "Debrid Service",
                    subtitle = if (settings.debridApiKey.isNotBlank()) "${settings.debridProvider.uppercase()} connected · Direct ExoPlayer" else "Real-Debrid / TorBox / AllDebrid (Optional)",
                    onClick = { showDebridDialog = true },
                )
            }
        }
        item {
            SettingsGroup(title = "Discovery Metadata") {
                SettingsClickRow(
                    icon = Icons.Rounded.Public,
                    title = "TMDB API Key",
                    subtitle = if (settings.tmdbApiKey.isNotBlank()) "Connected · Unlimited live discovery" else "Optional · Using built-in 21-language catalog",
                    onClick = { showTmdbDialog = true },
                )
            }
        }
    }

    if (showTmdbDialog) {
        var input by remember { mutableStateOf(settings.tmdbApiKey) }
        AlertDialog(
            onDismissRequest = { showTmdbDialog = false },
            containerColor = Color(0xFF16161C),
            title = { Text("Optional TMDB v3 Key", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Paste TMDB API key") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    container.settingsStore.update { it.copy(tmdbApiKey = input.trim()) }
                    showTmdbDialog = false
                }) { Text("Save", color = RainBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showTmdbDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }

    if (showDebridDialog) {
        var key by remember { mutableStateOf(settings.debridApiKey) }
        var prov by remember { mutableStateOf(if (settings.debridProvider == "none") "realdebrid" else settings.debridProvider) }
        AlertDialog(
            onDismissRequest = { showDebridDialog = false },
            containerColor = Color(0xFF16161C),
            title = { Text("Debrid API Key", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("realdebrid" to "RD", "torbox" to "TorBox", "alldebrid" to "AD").forEach { (id, lbl) ->
                            FilterChipPill(
                                label = lbl,
                                selected = prov == id,
                                onClick = { prov = id },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        placeholder = { Text("Paste API token") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    container.settingsStore.update {
                        it.copy(
                            debridProvider = if (key.isBlank()) "none" else prov,
                            debridApiKey = key.trim(),
                        )
                    }
                    showDebridDialog = false
                }) { Text("Save", color = RainBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showDebridDialog = false }) { Text("Cancel", color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun StorageSettingsPage(
    container: AppContainer,
    watchlistCount: Int,
    historyCount: Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    SettingsSubPageScaffold(title = "Storage & Backup", onBack = onBack) {
        item {
            SettingsGroup(title = "Local Library Summary") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$watchlistCount", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("Watchlist", color = TextSecondary, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$historyCount", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("History", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            SettingsGroup(title = "Actions") {
                SettingsClickRow(
                    icon = Icons.Rounded.Backup,
                    title = "Export Backup JSON",
                    subtitle = "Copy Watchlist & History backup to clipboard",
                    onClick = {
                        clipboard.setText(AnnotatedString(container.db.exportBackupJson()))
                        Toast.makeText(context, "Backup JSON copied", Toast.LENGTH_SHORT).show()
                    },
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear Watch History",
                    subtitle = "Removes all Continue Watching entries",
                    onClick = {
                        container.db.clearHistory()
                        Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
                    },
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Reset All Settings",
                    subtitle = "Restore default OLED, NontonGo & Torrentio config",
                    onClick = {
                        container.settingsStore.reset()
                        Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(onBack: () -> Unit) {
    SettingsSubPageScaffold(title = "About", onBack = onBack) {
        item {
            SettingsGroup(title = "Application") {
                SettingsClickRow(
                    icon = Icons.Rounded.Info,
                    title = "Rain Movies Android",
                    subtitle = "Version 1.1.0 · R8 Minified Release",
                    onClick = {},
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.Speed,
                    title = "Playback Engines",
                    subtitle = "Media3 ExoPlayer (PiP + Gestures + Subs) + Ad-Guard WebView",
                    onClick = {},
                )
                SettingsDivider()
                SettingsClickRow(
                    icon = Icons.Rounded.Public,
                    title = "Data Providers",
                    subtitle = "Cinemeta · Torrentio · OpenSubtitles v3 · ToonStream Index",
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun SettingsSubPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
            }
        }
        content()
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title.uppercase(),
            color = TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF121217))
                .border(1.dp, Color(0x16FFFFFF), RoundedCornerShape(22.dp)),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, end = 16.dp)
            .height(0.5.dp)
            .background(Color(0x18FFFFFF)),
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsClickRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = RainBlue),
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    activeColor: Color = RainBlue,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) activeColor.copy(alpha = 0.22f) else Color(0x14FFFFFF),
        modifier = Modifier
            .border(1.dp, if (selected) activeColor else Color(0x18FFFFFF), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) activeColor else Color.White,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
