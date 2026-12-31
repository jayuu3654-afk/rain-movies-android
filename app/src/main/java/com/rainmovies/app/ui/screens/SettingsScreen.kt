package com.rainmovies.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.TextSecondary

// Echo Music-style Grouped Settings Architecture
@Composable
fun SettingsScreen(container: AppContainer) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val settings by container.settingsStore.settings.collectAsState()

    var showDebridDialog by remember { mutableStateOf(false) }
    var showTmdbDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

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
            Text(
                text = "Rain Movies · Echo OLED Architecture",
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }

        // Appearance (Echo Music style)
        item {
            SettingsGroup(title = "Appearance") {
                SettingsToggleRow(
                    icon = Icons.Rounded.Palette,
                    title = "Pure Black OLED",
                    subtitle = "True #000000 background for AMOLED battery savings",
                    checked = settings.pureBlackOled,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(pureBlackOled = v) } },
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Glass Effects",
                    subtitle = "Translucent floating toolbar & sheet surfaces",
                    checked = settings.glassEffects,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(glassEffects = v) } },
                )
            }
        }

        // Player & Shield
        item {
            SettingsGroup(title = "Player & Security") {
                SettingsClickRow(
                    icon = Icons.Rounded.Dns,
                    title = "Default Server",
                    subtitle = when (settings.defaultServerId) {
                        "nontongo" -> "NontonGo (Recommended Default)"
                        "autoembed" -> "AutoEmbed (Global Verified)"
                        "vidlink" -> "VidLink (HD Movies)"
                        "2embed" -> "2Embed (Backup)"
                        else -> settings.defaultServerId
                    },
                    onClick = { showServerDialog = true },
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.Shield,
                    title = "Ad-Guard Shield (Strict)",
                    subtitle = "Block popup tabs, ad hosts & redirects permanently",
                    checked = settings.shieldStrict,
                    onCheckedChange = { v -> container.settingsStore.update { it.copy(shieldStrict = v) } },
                )
            }
        }

        // Content, International & Keys
        item {
            SettingsGroup(title = "World Cinema & Torrentio") {
                SettingsClickRow(
                    icon = Icons.Rounded.Public,
                    title = "TMDB API Key (Optional)",
                    subtitle = if (settings.tmdbApiKey.isNotBlank()) "Connected · Unlimited live discovery" else "Using built-in 21-language catalog",
                    onClick = { showTmdbDialog = true },
                )
                SettingsClickRow(
                    icon = Icons.Rounded.Key,
                    title = "Debrid Key (Optional)",
                    subtitle = if (settings.debridApiKey.isNotBlank()) "${settings.debridProvider.uppercase()} connected" else "Real-Debrid / TorBox / AllDebrid",
                    onClick = { showDebridDialog = true },
                )
            }
        }

        // Storage & Backup
        item {
            SettingsGroup(title = "Storage & Backup") {
                SettingsClickRow(
                    icon = Icons.Rounded.Backup,
                    title = "Export Backup JSON",
                    subtitle = "Copy Watchlist & History backup to clipboard",
                    onClick = {
                        clipboard.setText(AnnotatedString(container.db.exportBackupJson()))
                        Toast.makeText(context, "Backup JSON copied", Toast.LENGTH_SHORT).show()
                    },
                )
                SettingsClickRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear Watch History",
                    subtitle = "Removes all Continue Watching entries",
                    onClick = {
                        container.db.clearHistory()
                        Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
                    },
                )
                SettingsClickRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Reset Settings",
                    subtitle = "Restore default Echo OLED & NontonGo config",
                    onClick = {
                        container.settingsStore.reset()
                        Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }

        // About
        item {
            SettingsGroup(title = "About") {
                SettingsClickRow(
                    icon = Icons.Rounded.Info,
                    title = "Rain Movies Android",
                    subtitle = "v1.0.0 · Cinemeta + Torrentio + OpenSubtitles + ToonStream",
                    onClick = {},
                )
            }
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = Color(0xFF16161C),
            title = { Text("Default Server", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "nontongo" to "NontonGo (Best Overall)",
                        "autoembed" to "AutoEmbed (Verified Global)",
                        "vidlink" to "VidLink (HD Movies)",
                        "2embed" to "2Embed (Backup)",
                    ).forEach { (id, label) ->
                        Text(
                            text = "${if (settings.defaultServerId == id) "● " else "○ "}$label",
                            color = if (settings.defaultServerId == id) RainBlue else Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    container.settingsStore.update { it.copy(defaultServerId = id) }
                                    showServerDialog = false
                                }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("Close", color = RainBlue) }
            },
        )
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
                            Text(
                                lbl,
                                color = if (prov == id) Color.Black else Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (prov == id) Color.White else Color(0x22FFFFFF))
                                    .clickable { prov = id }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
