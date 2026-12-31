package app.aural.music.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.BuildConfig
import app.aural.music.model.AccentPreset
import app.aural.music.model.AppFontPreset
import app.aural.music.model.AppIconStyle
import app.aural.music.model.DuplicateGroup
import app.aural.music.model.FolderGroup
import app.aural.music.model.LibraryStats
import app.aural.music.model.PlayHistoryEntry
import app.aural.music.model.ThemeMode
import app.aural.music.model.UserSettings
import app.aural.music.model.VisualizerStyle
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.AuralIcons
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.auralAnimatedClick
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.ui.theme.fontFamilyForPreset
import app.aural.music.util.AuralLinks
import app.aural.music.util.Formatters
import app.aural.music.util.UpdateCheckResult
import coil.compose.AsyncImage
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
    isCheckingUpdate: Boolean,
    updateResult: UpdateCheckResult?,
    bottomPadding: Dp,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onUpdateProfileAvatar: (Uri) -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescan: () -> Unit,
    onDetectDuplicates: () -> Unit,
    onIncludeFolder: (FolderGroup) -> Unit,
    onClearHistory: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportM3u: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSelectAppIcon: (AppIconStyle) -> Unit
) {
    val colors = LocalAuralColors.current
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdateProfileAvatar(uri)
    }

    val hiddenFolders = remember(folders) { folders.filter { it.isExcluded } }
    val appVersionDisplay = remember {
        BuildConfig.VERSION_NAME.removeSuffix("-debug").ifBlank { BuildConfig.VERSION_NAME }
    }

    val solidPresets = remember {
        listOf(
            AccentPreset.RED,
            AccentPreset.ORANGE,
            AccentPreset.PURPLE,
            AccentPreset.BLUE,
            AccentPreset.CYAN,
            AccentPreset.GREEN,
            AccentPreset.PINK
        )
    }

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
                AuralDotBadge(text = "Aural")
                Text("Settings", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)
            }
        }

        // Compact merged Profile + Library Summary Card
        item {
            GlassCard(
                tinted = true,
                shape = RoundedCornerShape(26.dp),
                padding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!settings.profileAvatarPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = "file://${settings.profileAvatarPath}",
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = settings.profileName.firstOrNull()?.uppercase() ?: "A",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.profileName,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Local listener · Tap photo to change",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                tint = colors.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = colors.accent.copy(alpha = 0.22f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatCell("SONGS", "${stats.totalSongs}")
                        StatCell("ALBUMS", "${stats.totalAlbums}")
                        StatCell("PLAYS", "${stats.totalPlays}")
                        StatCell("SIZE", Formatters.formatFileSize(stats.totalSizeBytes))
                    }
                }
            }
        }

        // Appearance (Red + Black default, customizable)
        item {
            SettingsSection("APPEARANCE") {
                Text("Theme", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val previewBg = when (mode) {
                            ThemeMode.AMOLED -> Color(0xFF000000)
                            ThemeMode.DARK -> Color(0xFF1A1A20)
                            ThemeMode.LIGHT -> Color(0xFFF2F2F7)
                            ThemeMode.SYSTEM -> Color(0xFF2B2B33)
                        }
                        val previewDot = if (selected) colors.accent else if (mode == ThemeMode.LIGHT) Color.Black else Color.White
                        GlassCard(
                            tinted = selected,
                            shape = RoundedCornerShape(16.dp),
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
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(previewBg)
                                        .border(0.75.dp, colors.borderSubtle, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(previewDot.copy(alpha = if (selected) 1f else 0.55f))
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

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = settings.accentPreset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(solidPresets) { preset ->
                        val selected = settings.accentPreset == preset
                        val swatchColor = Color(preset.colorHex)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .auralAnimatedClick(pressedScale = 0.88f) {
                                    onUpdateSettings { it.copy(accentPreset = preset) }
                                }
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                    else Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        label = "Artwork Color",
                        selected = settings.accentPreset == AccentPreset.DYNAMIC,
                        onClick = { onUpdateSettings { it.copy(accentPreset = AccentPreset.DYNAMIC) } }
                    )
                    GlassPill(
                        label = "Material You",
                        selected = settings.accentPreset == AccentPreset.MATERIAL_YOU,
                        onClick = { onUpdateSettings { it.copy(accentPreset = AccentPreset.MATERIAL_YOU) } }
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Icon Color", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = settings.appIconStyle.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AppIconStyle.entries) { iconStyle ->
                        val selected = settings.appIconStyle == iconStyle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .auralAnimatedClick(pressedScale = 0.90f) { onSelectAppIcon(iconStyle) }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(iconStyle.bgHex))
                                    .then(
                                        if (selected) Modifier.border(2.4.dp, colors.textPrimary, RoundedCornerShape(14.dp))
                                        else Modifier.border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AuralIcons.AuralWaveMark,
                                    contentDescription = iconStyle.label,
                                    tint = Color(iconStyle.barHex),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = iconStyle.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = if (selected) colors.accent else colors.textTertiary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Font", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = settings.fontPreset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AppFontPreset.entries) { font ->
                        val selected = settings.fontPreset == font
                        val previewFamily = fontFamilyForPreset(font)
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(shape)
                                .background(if (selected) colors.accentSoft else colors.surfaceSubtle)
                                .border(
                                    width = if (selected) 1.6.dp else 0.8.dp,
                                    color = if (selected) colors.accent else colors.borderSubtle,
                                    shape = shape
                                )
                                .auralAnimatedClick(pressedScale = 0.92f) {
                                    onUpdateSettings { it.copy(fontPreset = font) }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Aa",
                                fontFamily = previewFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = if (selected) colors.accent else colors.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = font.label,
                                fontFamily = previewFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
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
                    title = "Pure Black Widgets",
                    subtitle = "Use #000000 OLED home screen widgets",
                    checked = settings.amoledWidgets,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(amoledWidgets = v) } }
                )
                if (!hasRecordAudioPermission) {
                    SettingsActionRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Enable Live FFT Visualizer",
                        subtitle = "Optional mic session permission for real frequency bars",
                        onClick = onRequestMicPermission
                    )
                }
                SettingsToggleRow(
                    title = "Smooth Animations",
                    subtitle = "Control morphing & transition animations",
                    checked = settings.animationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(animationsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tap feedback on controls",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                )
            }
        }

        // Playback & Audio
        item {
            SettingsSection("PLAYBACK & AUDIO") {
                SettingsActionRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Equalizer & AudioFX",
                    subtitle = "5 / 10-band EQ, presets, bass & virtualizer",
                    onClick = onOpenEqualizer
                )
                SettingsToggleRow(
                    title = "Gapless Playback",
                    subtitle = "Seamless transitions between tracks",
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
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceSubtle
                        )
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
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceSubtle
                        )
                    )
                }
                SettingsToggleRow(
                    title = "Volume Normalization",
                    subtitle = "ReplayGain & loudness enhancer",
                    checked = settings.volumeNormalization,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(volumeNormalization = v) } }
                )
                SettingsToggleRow(
                    title = "Resume Last Queue",
                    subtitle = "Restore playback position on launch",
                    checked = settings.resumeLastOnLaunch,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(resumeLastOnLaunch = v) } }
                )
                SettingsToggleRow(
                    title = "Pause on Disconnect",
                    subtitle = "Stop audio when headphones unplug",
                    checked = settings.pauseOnDisconnect,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pauseOnDisconnect = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-skip Corrupted",
                    subtitle = "Skip missing or unreadable files cleanly",
                    checked = settings.skipCorruptedTracks,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(skipCorruptedTracks = v) } }
                )
            }
        }

        // Library & Backup
        item {
            SettingsSection("LIBRARY & BACKUP") {
                SettingsActionRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isScanning) "Scanning local storage…" else "Rescan Music Library",
                    subtitle = scanStatus ?: "MP3, FLAC, WAV, AAC, OGG, Opus & M4A",
                    onClick = onRescan
                )
                SettingsToggleRow(
                    title = "Auto-scan on Launch",
                    subtitle = "Refresh MediaStore when opening Aural",
                    checked = settings.autoScanOnStart,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoScanOnStart = v) } }
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Min Track Duration", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${settings.minDurationSeconds}s", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                    Slider(
                        value = settings.minDurationSeconds.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(minDurationSeconds = v.toInt()) } },
                        valueRange = 0f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceSubtle
                        )
                    )
                }
                SettingsActionRow(
                    icon = Icons.Rounded.FileCopy,
                    title = "Duplicate Detection",
                    subtitle = if (isDetectingDuplicates) "Scanning checksums…" else "${duplicates.size} group(s) found",
                    onClick = { onDetectDuplicates(); showDuplicatesDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.History,
                    title = "Playback History (${history.size})",
                    subtitle = "View recently played tracks",
                    onClick = { showHistoryDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear History",
                    subtitle = "Clears history log only, never deletes files",
                    onClick = onClearHistory
                )
                HorizontalDivider(color = colors.divider)
                SettingsActionRow(
                    icon = Icons.Rounded.Backup,
                    title = "Export Backup (JSON)",
                    subtitle = "Save playlists, favorites, lyrics & settings",
                    onClick = onExportBackup
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Restore,
                    title = "Restore Backup (JSON)",
                    subtitle = "Import a saved Aural backup",
                    onClick = onImportBackup
                )
                SettingsActionRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Import M3U Playlist",
                    subtitle = "Match local songs from .m3u / .m3u8 files",
                    onClick = onImportM3u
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.FolderOff, null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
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

        // Support & Updates Section (placed neatly at bottom)
        item {
            SettingsSection("SUPPORT & UPDATES") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accentSoft)
                        .border(0.9.dp, colors.accent.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                        .auralAnimatedClick(pressedScale = 0.97f) { onOpenUrl(AuralLinks.BUY_ME_A_CHAI_URL) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AuralIcons.ChaiCup,
                            contentDescription = "Buy Me A Chai",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buy Me A Chai",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Support ${AuralLinks.DEV_HANDLE}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ArrowOutward,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                SettingsActionRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = if (isCheckingUpdate) "Checking for updates…" else "Check for Update",
                    subtitle = "v$appVersionDisplay · GitHub Releases",
                    trailing = if (isCheckingUpdate) {
                        {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = onCheckForUpdates
                )
            }
        }

        // About Developer Card
        item {
            SettingsSection("ABOUT") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0C0C0F))
                            .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AuralIcons.AuralWaveMark,
                            contentDescription = "Aural",
                            tint = colors.accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aural v$appVersionDisplay",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Minimal local music player · No ads or tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

                SettingsActionRow(
                    icon = AuralIcons.GitHubMark,
                    title = "Developer",
                    subtitle = "${AuralLinks.DEV_HANDLE} · Open GitHub repository",
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = { onOpenUrl(AuralLinks.GITHUB_REPO_URL) }
                )

                SettingsActionRow(
                    icon = AuralIcons.InstagramMark,
                    title = "Instagram",
                    subtitle = "${AuralLinks.DEV_HANDLE} · Updates & new builds",
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = { onOpenUrl(AuralLinks.INSTAGRAM_URL) }
                )

                SettingsActionRow(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Open-Source Licenses",
                    subtitle = "Compose, Media3, Room, Coil, Bundled Fonts, JAudioTagger",
                    onClick = { showLicensesDialog = true }
                )
            }
        }
    }

    // Update Check Dialog
    if (isCheckingUpdate || updateResult != null) {
        AlertDialog(
            onDismissRequest = onDismissUpdateDialog,
            containerColor = colors.surfaceCard,
            title = {
                Text(
                    text = when {
                        isCheckingUpdate -> "Checking for Updates"
                        updateResult is UpdateCheckResult.UpdateAvailable -> "Update Available"
                        updateResult is UpdateCheckResult.UpToDate -> "Up to Date"
                        else -> "Update Check Failed"
                    },
                    color = colors.textPrimary
                )
            },
            text = {
                when {
                    isCheckingUpdate -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text("Fetching latest release from GitHub…", color = colors.textSecondary)
                    }
                    updateResult is UpdateCheckResult.UpdateAvailable -> Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "v${updateResult.latestVersion} is available (installed: v${updateResult.currentVersion})",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent
                        )
                        if (updateResult.notes.isNotBlank()) {
                            LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                                item {
                                    Text(
                                        text = updateResult.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    updateResult is UpdateCheckResult.UpToDate -> Text(
                        text = "You're running the latest version of Aural (v${updateResult.currentVersion}).",
                        color = colors.textSecondary
                    )
                    updateResult is UpdateCheckResult.Error -> Text(
                        text = updateResult.message,
                        color = colors.textSecondary
                    )
                    else -> Unit
                }
            },
            dismissButton = {
                if (updateResult is UpdateCheckResult.UpdateAvailable || updateResult is UpdateCheckResult.Error) {
                    TextButton(onClick = onDismissUpdateDialog) {
                        Text("Close", color = colors.textSecondary)
                    }
                }
            },
            confirmButton = {
                when (updateResult) {
                    is UpdateCheckResult.UpdateAvailable -> Button(
                        onClick = {
                            onOpenUrl(updateResult.downloadUrl)
                            onDismissUpdateDialog()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                    ) { Text("Download") }
                    is UpdateCheckResult.Error -> Button(
                        onClick = {
                            onOpenUrl(updateResult.releaseUrl)
                            onDismissUpdateDialog()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                    ) { Text("Open Releases") }
                    else -> TextButton(onClick = onDismissUpdateDialog) {
                        Text("OK", color = colors.accent)
                    }
                }
            }
        )
    }

    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(settings.profileName) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text("Edit Profile", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(32) },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlassPill(
                        label = "Pick Avatar Photo",
                        onClick = {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = { onUpdateProfileName(name.trim()); showEditProfileDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White)
                ) { Text("Save") }
            }
        )
    }

    if (showDuplicatesDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicatesDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text("Duplicate Tracks", color = colors.textPrimary) },
            text = {
                if (isDetectingDuplicates) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                } else if (duplicates.isEmpty()) {
                    Text("No duplicate audio files detected.", color = colors.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            containerColor = colors.surfaceCard,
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
                                Spacer(Modifier.width(8.dp))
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

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text("Open-Source Licenses", color = colors.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val libs = listOf(
                        "Inter, Outfit, Space Grotesk, Plus Jakarta Sans, Sora & JetBrains Mono" to "SIL Open Font License 1.1",
                        "AndroidX Compose, Room, DataStore, Navigation, Core, Palette" to "Apache License 2.0",
                        "AndroidX Media3 (ExoPlayer & Session)" to "Apache License 2.0",
                        "Coil (coil-compose)" to "Apache License 2.0",
                        "Kotlin Coroutines & Kotlinx Serialization" to "Apache License 2.0",
                        "JAudioTagger 3.0.1" to "LGPL v2.1"
                    )
                    items(libs) { (name, lic) ->
                        Column {
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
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
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.accent,
            modifier = Modifier.padding(start = 6.dp)
        )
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
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textTertiary,
                uncheckedTrackColor = colors.surfaceSubtle
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = LocalAuralColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .auralAnimatedClick(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    val colors = LocalAuralColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}
