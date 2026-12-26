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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aural.music.model.LibraryStats
import app.aural.music.model.PlayHistoryEntry
import app.aural.music.model.Song
import app.aural.music.model.UserSettings
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.ExpressiveEmptyState
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.SectionHeader
import app.aural.music.ui.components.SongRow
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import coil.compose.AsyncImage

/**
 * Local-only offline Profile page (zero account, zero network).
 * Shows listening identity, telemetry stats, top tracks, audio format breakdown, and recent activity.
 */
@Composable
fun ProfileScreen(
    settings: UserSettings,
    stats: LibraryStats,
    history: List<PlayHistoryEntry>,
    currentSongId: Long?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onUpdateProfileName: (String) -> Unit,
    onUpdateProfileAvatar: (Uri) -> Unit,
    onPlayQueue: (List<Song>, Int) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenEqualizer: () -> Unit,
    onExportBackup: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAuralColors.current
    var showEditName by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdateProfileAvatar(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AuralDotBadge(text = "Local Offline Profile · Private")
                Text("Profile", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)

                // Hero Profile Card
                GlassCard(
                    tinted = true,
                    shape = RoundedCornerShape(30.dp),
                    padding = PaddingValues(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .then(
                                    if (colors.glowEnabled) Modifier.shadow(16.dp, CircleShape, ambientColor = colors.accent, spotColor = colors.accent)
                                    else Modifier
                                )
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(colors.accent, colors.accentSecondary)))
                                .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                .clickable {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = settings.profileName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Lock, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Stored strictly on device",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            GlassPill(
                                label = "Edit Profile",
                                leadingIcon = Icons.Rounded.Edit,
                                onClick = { showEditName = true }
                            )
                        }
                    }
                }
            }
        }

        // Expressive Stats Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard("TOTAL PLAYS", "${stats.totalPlays}", "Across library", Modifier.weight(1f))
                    ProfileStatCard("LIBRARY TIME", Formatters.formatTotalDurationHuman(stats.totalDurationMs), "${stats.totalSongs} tracks", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard("STORAGE USED", Formatters.formatFileSize(stats.totalSizeBytes), "${stats.totalAlbums} albums", Modifier.weight(1f))
                    ProfileStatCard("PLAYLISTS", "${stats.totalPlaylists}", "${stats.totalArtists} artists", Modifier.weight(1f))
                }
            }
        }

        // Quick Action Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPill(
                    label = "Equalizer",
                    leadingIcon = Icons.Rounded.Equalizer,
                    selected = true,
                    onClick = onOpenEqualizer,
                    modifier = Modifier.weight(1f)
                )
                GlassPill(
                    label = "Backup JSON",
                    leadingIcon = Icons.Rounded.Backup,
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Audio Formats Breakdown
        if (stats.formatBreakdown.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(26.dp),
                    padding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text("AUDIO FORMATS", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                        val maxCount = stats.formatBreakdown.maxOf { it.second }.coerceAtLeast(1)
                        stats.formatBreakdown.take(6).forEach { (fmt, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(fmt, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Text("$count tracks", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.divider)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(count.toFloat() / maxCount.toFloat())
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Played Songs
        if (stats.topSongs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Most Played",
                    subtitle = "All-time favorites",
                    actionText = "Play all",
                    onAction = { onPlayQueue(stats.topSongs, 0) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            itemsIndexed(stats.topSongs.take(5), key = { _, s -> "ptop_${s.id}" }) { idx, song ->
                Box(Modifier.padding(horizontal = 10.dp)) {
                    SongRow(
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying && song.id == currentSongId,
                        onClick = { onPlayQueue(stats.topSongs, idx) },
                        onMoreClick = { onSongMore(song) }
                    )
                }
            }
        }

        // Recent Listening Activity
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Last played",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        if (history.isEmpty()) {
            item {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.History,
                    title = "No listening history yet",
                    description = "Play any track for 30 seconds to build your offline listening stats.",
                    actionLabel = "Open Settings",
                    onAction = onOpenSettings
                )
            }
        } else {
            itemsIndexed(history.take(10), key = { _, h -> "ph_${h.id}" }) { _, entry ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    padding = PaddingValues(10.dp),
                    onClick = { onPlayQueue(listOf(entry.song), 0) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArtworkThumbnail(entry.song.displayArtworkUri, size = 44.dp, cornerRadius = 12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(entry.song.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.song.artist, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(Formatters.formatRelativeTime(entry.playedAtMs), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    }
                }
            }
        }
    }

    if (showEditName) {
        var name by remember { mutableStateOf(settings.profileName) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = if (colors.isAmoled) Color(0xFF0E0E12) else if (colors.isDark) Color(0xFF1A1A22) else Color.White,
            title = { Text("Edit Local Profile", color = colors.textPrimary) },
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
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text("Cancel", color = colors.textSecondary) } },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = { onUpdateProfileName(name.trim()); showEditName = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) { Text("Save") }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    GlassCard(modifier = modifier, shape = RoundedCornerShape(22.dp), padding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.accent)
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = colors.textPrimary, maxLines = 1)
            Text(caption, style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary, maxLines = 1)
        }
    }
}
