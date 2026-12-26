package app.aural.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.model.AccentPreset
import app.aural.music.model.BlurIntensity
import app.aural.music.model.DuplicateGroup
import app.aural.music.model.FolderGroup
import app.aural.music.model.LibraryStats
import app.aural.music.model.PlayHistoryEntry
import app.aural.music.model.ThemeMode
import app.aural.music.model.UserSettings
import app.aural.music.model.VisualizerStyle
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: UserSettings,
    stats: LibraryStats,
    folders: List<FolderGroup>,
    history: List<PlayHistoryEntry>,
    duplicates: List<DuplicateGroup>,
    isDetectingDuplicates: Boolean,
    isScanning: Boolean,
    scanStatus: String?,
    hasRecordAudioPermission: Boolean,
    bottomPadding: Dp,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescan: () -> Unit,
    onDetectDuplicates: () -> Unit,
    onIncludeFolder: (FolderGroup) -> Unit,
    onClearHistory: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportM3u: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    val colors = LocalAuralColors.current
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showDecodersDialog by remember { mutableStateOf(false) }

    val hiddenFolders = remember(folders) { folders.filter { it.isExcluded } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AuralDotBadge(text = "Aural v2.0.0 · M3 Expressive")
                Text("Settings", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)
            }
        }

        // Appearance
        item {
            SettingsSection("APPEARANCE & AMOLED") {
                Text("Theme Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val previewBg = when (mode) {
                            ThemeMode.AMOLED -> Color(0xFF000000)
                            ThemeMode.DARK -> Color(0xFF14141D)
                            ThemeMode.LIGHT -> Color(0xFFF3F4F8)
                            ThemeMode.SYSTEM -> Color(0xFF282834)
                        }
                        val previewText = if (mode == ThemeMode.LIGHT) Color(0xFF0A0A0E) else Color.White
                        GlassCard(
                            tinted = selected,
                            shape = RoundedCornerShape(18.dp),
                            padding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(previewBg)
                                        .then(
                                            if (selected) Modifier.padding(2.dp) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) colors.accent else previewText.copy(alpha = 0.6f))
                                    )
                                }
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Accent Color & Material You", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AccentPreset.entries) { preset ->
                        GlassPill(
                            label = preset.label,
                            selected = settings.accentPreset == preset,
                            onClick = { onUpdateSettings { it.copy(accentPreset = preset) } }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Glass Blur Intensity", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlurIntensity.entries.forEach { blur ->
                        GlassPill(
                            label = blur.label,
                            selected = settings.blurIntensity == blur,
                            onClick = { onUpdateSettings { it.copy(blurIntensity = blur) } }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Visualizer Style", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VisualizerStyle.entries) { style ->
                        GlassPill(
                            label = style.label,
                            selected = settings.visualizerStyle == style,
                            onClick = { onUpdateSettings { it.copy(visualizerStyle = style) } }
                        )
                    }
                }
                SettingsToggleRow(
                    title = "Glowing AMOLED Icons & Shadows",
                    subtitle = "Subtle radiant accent glow on OLED pure-black controls",
                    checked = settings.glowEffectsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(glowEffectsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "OLED-Optimized Dark Widgets",
                    subtitle = "Use true #000000 pure-black widget surfaces",
                    checked = settings.amoledWidgets,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(amoledWidgets = v) } }
                )
                if (!hasRecordAudioPermission) {
                    SettingsActionRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Enable Live FFT Visualizer",
                        subtitle = "Optional audio-session permission for real frequency capture.",
                        onClick = onRequestMicPermission
                    )
                }
                SettingsToggleRow(
                    title = "Smooth Animations",
                    subtitle = "Expressive morphing controls and breathing album artwork",
                    checked = settings.animationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(animationsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle vibration on controls and gestures",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                )
            }
        }

        // Playback & AudioFX
        item {
            SettingsSection("PLAYBACK & AUDIO") {
                SettingsActionRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Equalizer & AudioFX",
                    subtitle = "5-band / 10-band EQ, presets, bass, treble & virtualizer",
                    onClick = onOpenEqualizer
                )
                SettingsToggleRow(
                    title = "Gapless Playback",
                    subtitle = "Seamless track transitions for albums & live sets",
                    checked = settings.gaplessPlayback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(gaplessPlayback = v) } }
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crossfade", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                    Slider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(crossfadeSeconds = v.toInt()) } },
                        valueRange = 0f..12f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = colors.accent)
                    )
                }
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            String.format(Locale.US, "%.2f×", settings.playbackSpeed),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                    Slider(
                        value = settings.playbackSpeed,
                        onValueChange = { v -> onUpdateSettings { it.copy(playbackSpeed = (v * 20).toInt() / 20f) } },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = colors.accent)
                    )
                }
                SettingsToggleRow(
                    title = "Volume Normalization",
                    subtitle = "Apply ReplayGain tags & loudness enhancer",
                    checked = settings.volumeNormalization,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(volumeNormalization = v) } }
                )
                SettingsToggleRow(
                    title = "Resume Last Queue on Launch",
                    subtitle = "Restore playback position after app restart",
                    checked = settings.resumeLastOnLaunch,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(resumeLastOnLaunch = v) } }
                )
                SettingsToggleRow(
                    title = "Pause on Headphone Disconnect",
                    subtitle = "Stop audio when wired or Bluetooth disconnects",
                    checked = settings.pauseOnDisconnect,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pauseOnDisconnect = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-skip Corrupted Files",
                    subtitle = "Advance cleanly if a file is missing or unreadable",
                    checked = settings.skipCorruptedTracks,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(skipCorruptedTracks = v) } }
                )
            }
        }

        // Library & Scanner
        item {
            SettingsSection("LIBRARY & SCANNER") {
                SettingsActionRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isScanning) "Scanning local storage…" else "Rescan Music Library",
                    subtitle = scanStatus ?: "Detect MP3, FLAC, WAV, AAC, OGG, Opus & M4A files",
                    onClick = onRescan
                )
                SettingsToggleRow(
                    title = "Auto-scan on Launch",
                    subtitle = "Refresh MediaStore index when opening Aural",
                    checked = settings.autoScanOnStart,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoScanOnStart = v) } }
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Minimum Track Duration", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${settings.minDurationSeconds}s", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                    Slider(
                        value = settings.minDurationSeconds.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(minDurationSeconds = v.toInt()) } },
                        valueRange = 0f..60f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = colors.accent)
                    )
                }
                SettingsActionRow(
                    icon = Icons.Rounded.FileCopy,
                    title = "Duplicate File Detection",
                    subtitle = if (isDetectingDuplicates) "Scanning checksums…" else "Find exact & matching tracks (${duplicates.size} groups)",
                    onClick = { onDetectDuplicates(); showDuplicatesDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.History,
                    title = "Playback History (${history.size})",
                    subtitle = "View recent listening timestamps",
                    onClick = { showHistoryDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear Playback History",
                    subtitle = "Remove recent history log without deleting files",
                    onClick = onClearHistory
                )
                if (hiddenFolders.isNotEmpty()) {
                    HorizontalDivider(color = colors.divider)
                    Text("HIDDEN FOLDERS (${hiddenFolders.size})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    hiddenFolders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.FolderOff, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                                Text(folder.name, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onIncludeFolder(folder) }) {
                                Icon(Icons.Rounded.Visibility, contentDescription = "Restore folder", tint = colors.accent)
                            }
                        }
                    }
                }
            }
        }

        // Library Statistics
        item {
            SettingsSection("STATISTICS") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatCell("SONGS", "${stats.totalSongs}")
                    StatCell("ALBUMS", "${stats.totalAlbums}")
                    StatCell("ARTISTS", "${stats.totalArtists}")
                    StatCell("PLAYLISTS", "${stats.totalPlaylists}")
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatCell("GENRES", "${stats.totalGenres}")
                    StatCell("DURATION", Formatters.formatTotalDurationHuman(stats.totalDurationMs))
                    StatCell("PLAYS", "${stats.totalPlays}")
                    StatCell("STORAGE", Formatters.formatFileSize(stats.totalSizeBytes))
                }
                if (stats.formatBreakdown.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("AUDIO FORMATS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    val maxCount = stats.formatBreakdown.maxOf { it.second }.coerceAtLeast(1)
                    stats.formatBreakdown.take(6).forEach { (fmt, count) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(fmt, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.divider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(count.toFloat() / maxCount.toFloat())
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Backup & M3U
        item {
            SettingsSection("BACKUP & PLAYLISTS") {
                SettingsActionRow(
                    icon = Icons.Rounded.Backup,
                    title = "Export Backup (JSON)",
                    subtitle = "Save playlists, favorites, stats, lyrics, edits & settings",
                    onClick = onExportBackup
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Restore,
                    title = "Restore Backup (JSON)",
                    subtitle = "Restore previously exported Aural backup",
                    onClick = onImportBackup
                )
                SettingsActionRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Import M3U / M3U8 Playlist",
                    subtitle = "Matches local tracks by file path or filename",
                    onClick = onImportM3u
                )
            }
        }

        // Privacy & About
        item {
            SettingsSection("PRIVACY & ABOUT") {
                SettingsActionRow(
                    icon = Icons.Rounded.Lock,
                    title = "Zero Internet Permission",
                    subtitle = "No account, no analytics, no telemetry. 100% offline-first.",
                    onClick = {}
                )
                SettingsActionRow(
                    icon = Icons.Rounded.AutoGraph,
                    title = "Audio Decoder Diagnostics",
                    subtitle = "Inspect device hardware codec support (MP3/FLAC/WAV/AAC/OGG/Opus)",
                    onClick = { showDecodersDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Info,
                    title = "About Aural v2.0.0",
                    subtitle = "Changelog, developer info & build details",
                    onClick = { showInfoDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Open-Source Licenses",
                    subtitle = "AndroidX, Compose, Media3, Inter Font, Room, Coil, JAudioTagger",
                    onClick = { showLicensesDialog = true }
                )
            }
        }
    }

    if (showDuplicatesDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicatesDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Duplicate Tracks", color = colors.textPrimary) },
            text = {
                if (isDetectingDuplicates) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                } else if (duplicates.isEmpty()) {
                    Text("No duplicate audio files detected.", color = colors.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(duplicates, key = { it.key }) { group ->
                            GlassCard(shape = RoundedCornerShape(14.dp), padding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(group.reason.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    group.songs.forEach { s ->
                                        Text(
                                            "• ${s.title} (${s.format} · ${Formatters.formatFileSize(s.sizeBytes)})\n  ${s.folderName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDuplicatesDialog = false }) { Text("Close", color = colors.accent) }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Playback History", color = colors.textPrimary) },
            text = {
                if (history.isEmpty()) {
                    Text("No playback history yet.", color = colors.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history.take(50), key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.song.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.song.artist, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
                                }
                                Text(
                                    Formatters.formatRelativeTime(entry.playedAtMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close", color = colors.accent) }
            }
        )
    }

    if (showDecodersDialog) {
        val decoders = remember { Formatters.listSupportedAudioDecoders() }
        AlertDialog(
            onDismissRequest = { showDecodersDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Audio Decoders", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    decoders.forEach { dec ->
                        Column {
                            Text(
                                "${if (dec.supported) "●" else "○"} ${dec.label} (${dec.mimeType})",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (dec.supported) colors.textPrimary else colors.textTertiary
                            )
                            Text(dec.decoderName, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDecodersDialog = false }) { Text("Close", color = colors.accent) }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Aural v2.0.0", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Offline-first Android music player crafted with Material 3 Expressive design, iOS-inspired SF-style bold typography, and true Pure AMOLED #000000 optimization.",
                        color = colors.textSecondary
                    )
                    Text("DEVELOPER", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Text("rachitsharma029 · GitHub Release v2.0.0", color = colors.textPrimary)
                    Text("CHANGELOG v2.0.0", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Text(
                        "• Material 3 Expressive UI + bundled Inter v4 SF Pro Display-style font\n" +
                            "• True Pure AMOLED (#000000) mode + Light / Dark / System switching\n" +
                            "• Material You dynamic colors (Android 12+) & radiant icon glow\n" +
                            "• New local Profile page with avatar, stats, format bars & activity\n" +
                            "• Interactive 2×2, 4×2, 4×4, Recently Played & Favorites OLED widgets\n" +
                            "• Morphing Play/Pause button, skeleton loading & custom bold icons",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Close", color = colors.accent) }
            }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = if (colors.isAmoled) Color(0xFF0A0A0E) else if (colors.isDark) Color(0xFF151519) else Color.White,
            title = { Text("Open-Source Licenses", color = colors.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val libs = listOf(
                        "Inter v4 Typeface (rsms/inter)" to "SIL Open Font License 1.1",
                        "AndroidX Compose, Room, DataStore, Navigation, Core, Palette" to "Apache License 2.0",
                        "AndroidX Media3 (ExoPlayer & Session)" to "Apache License 2.0",
                        "Coil (coil-compose)" to "Apache License 2.0",
                        "Kotlin Coroutines & Kotlinx Serialization" to "Apache License 2.0",
                        "JAudioTagger 3.0.1" to "LGPL v2.1"
                    )
                    items(libs) { (name, lic) ->
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            Text(lic, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close", color = colors.accent) }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = LocalAuralColors.current
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = colors.accent, modifier = Modifier.padding(start = 6.dp))
        GlassCard(shape = RoundedCornerShape(24.dp), padding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAuralColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalAuralColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    val colors = LocalAuralColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}
