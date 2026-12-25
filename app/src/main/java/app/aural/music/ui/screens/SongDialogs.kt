package app.aural.music.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import java.util.Locale

@Composable
fun SongOptionsSheet(
    song: Song,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onEditMetadata: () -> Unit,
    onEditLyrics: () -> Unit,
    onShare: () -> Unit,
    onSetRingtone: () -> Unit,
    onHideFolder: () -> Unit,
    onShowInfo: () -> Unit
) {
    val colors = LocalAuralColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xF5121216) else Color(0xF8FFFFFF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                ArtworkThumbnail(song.displayArtworkUri, size = 54.dp, cornerRadius = 14.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${song.artist} · ${song.album}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${song.format} · ${song.bitrateKbps} kbps · ${Formatters.formatFileSize(song.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
            HorizontalDivider(color = colors.divider)
            Spacer(Modifier.height(4.dp))
            SheetActionRow(Icons.Rounded.QueuePlayNext, "Play next") { onPlayNext(); onDismiss() }
            SheetActionRow(Icons.Rounded.AddToQueue, "Add to queue") { onAddToQueue(); onDismiss() }
            SheetActionRow(
                if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (song.isFavorite) "Remove from Favorites" else "Add to Favorites"
            ) { onToggleFavorite(); onDismiss() }
            SheetActionRow(Icons.Rounded.PlaylistAdd, "Add to playlist") { onDismiss(); onAddToPlaylist() }
            SheetActionRow(Icons.Rounded.Edit, "Edit metadata & artwork") { onDismiss(); onEditMetadata() }
            SheetActionRow(Icons.Rounded.Lyrics, "Lyrics / LRC editor") { onDismiss(); onEditLyrics() }
            SheetActionRow(Icons.Rounded.Share, "Share audio file") { onShare(); onDismiss() }
            SheetActionRow(Icons.Rounded.NotificationsActive, "Set as ringtone") { onSetRingtone(); onDismiss() }
            SheetActionRow(Icons.Rounded.VisibilityOff, "Hide folder \"${song.folderName}\"") { onHideFolder(); onDismiss() }
            SheetActionRow(Icons.Rounded.Info, "File info & stats") { onDismiss(); onShowInfo() }
        }
    }
}

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalAuralColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(21.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
    }
}

@Composable
fun SongInfoDialog(song: Song, onDismiss: () -> Unit) {
    val colors = LocalAuralColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text("Track Information", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoKV("Title", song.title)
                InfoKV("Artist", song.artist)
                InfoKV("Album", song.album)
                InfoKV("Genre", song.genre)
                InfoKV("Year", if (song.year > 0) song.year.toString() else "Unknown")
                InfoKV("Format", "${song.format} (${song.mimeType})")
                InfoKV("Bitrate", "${song.bitrateKbps} kbps")
                InfoKV("Duration", Formatters.formatDuration(song.durationMs))
                InfoKV("File size", Formatters.formatFileSize(song.sizeBytes))
                InfoKV("Play count", "${song.playCount}")
                InfoKV("Last played", Formatters.formatRelativeTime(song.lastPlayedMs))
                song.replayGainTrackDb?.let { InfoKV("ReplayGain", String.format(Locale.US, "%+.2f dB", it)) }
                InfoKV("Path", song.filePath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = colors.accent) }
        }
    )
}

@Composable
private fun InfoKV(k: String, v: String) {
    val colors = LocalAuralColors.current
    Column {
        Text(k.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Text(v, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

@Composable
fun MetadataEditorDialog(
    song: Song,
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, album: String, genre: String, year: Int, artUri: Uri?) -> Unit
) {
    val colors = LocalAuralColors.current
    var title by remember(song.id) { mutableStateOf(song.title) }
    var artist by remember(song.id) { mutableStateOf(song.artist) }
    var album by remember(song.id) { mutableStateOf(song.album) }
    var genre by remember(song.id) { mutableStateOf(song.genre) }
    var yearText by remember(song.id) { mutableStateOf(if (song.year > 0) song.year.toString() else "") }
    var pickedArtUri by remember(song.id) { mutableStateOf<Uri?>(null) }

    val artPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedArtUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text("Edit Metadata", color = colors.textPrimary) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArtworkThumbnail(
                            artworkUri = pickedArtUri?.toString() ?: song.displayArtworkUri,
                            size = 64.dp,
                            cornerRadius = 16.dp
                        )
                        GlassPill(
                            label = "Change Artwork",
                            leadingIcon = Icons.Rounded.Image,
                            onClick = {
                                artPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }
                item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(artist, { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(album, { album = it }, label = { Text("Album") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(yearText, { yearText = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, artist, album, genre, yearText.toIntOrNull() ?: 0, pickedArtUri)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) { Text("Save") }
        }
    )
}

@Composable
fun LyricsEditorDialog(
    song: Song,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalAuralColors.current
    var text by remember(song.id, initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text("Edit Lyrics / LRC", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Supports plain text or synced timestamps like [00:14.20]First line.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("[00:10.00]Paste or write lyrics here…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) { Text("Save Lyrics") }
        }
    )
}

@Composable
fun PlaylistEditorDialog(
    existing: Playlist? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, artworkUri: Uri?) -> Unit
) {
    val colors = LocalAuralColors.current
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var artUri by remember(existing?.id) { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) artUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text(if (existing == null) "New Playlist" else "Edit Playlist", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ArtworkThumbnail(
                        artworkUri = artUri?.toString() ?: existing?.artworkPath?.let { "file://$it" },
                        size = 60.dp,
                        cornerRadius = 15.dp
                    )
                    GlassPill(
                        label = "Pick Cover",
                        leadingIcon = Icons.Rounded.Image,
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }
                OutlinedTextField(name, { name = it }, label = { Text("Playlist name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name, description, artUri); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) { Text(if (existing == null) "Create" else "Save") }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    songCount: Int,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNew: (String) -> Unit
) {
    val colors = LocalAuralColors.current
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text("Add $songCount track(s) to Playlist", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New playlist…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = newName.isNotBlank(),
                        onClick = { onCreateNew(newName); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) { Text("Add") }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        GlassCard(
                            shape = RoundedCornerShape(14.dp),
                            padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = { onSelectPlaylist(pl); onDismiss() }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium)
                                Text("${pl.songCount}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = colors.textSecondary) }
        }
    )
}

@Composable
fun SleepTimerDialog(
    remainingMs: Long,
    endOfTrack: Boolean,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val colors = LocalAuralColors.current
    var customMin by remember { mutableStateOf("20") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF151519) else Color.White,
        title = { Text("Sleep Timer", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (remainingMs > 0L || endOfTrack) {
                    GlassCard(tinted = true, shape = RoundedCornerShape(14.dp), padding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (endOfTrack) "Stops after current track" else "Stopping in ${Formatters.formatDuration(remainingMs)}",
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                "OFF",
                                color = colors.accent,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.clickable { onCancelTimer(); onDismiss() }
                            )
                        }
                    }
                }
                val presets = listOf(5, 15, 30, 45, 60)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    presets.take(3).forEach { m ->
                        GlassPill("${m}m", onClick = { onSelectMinutes(m); onDismiss() }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    presets.drop(3).forEach { m ->
                        GlassPill("${m}m", onClick = { onSelectMinutes(m); onDismiss() }, modifier = Modifier.weight(1f))
                    }
                    GlassPill("End", onClick = { onEndOfTrack(); onDismiss() }, modifier = Modifier.weight(1f))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customMin,
                        onValueChange = { customMin = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = (customMin.toIntOrNull() ?: 0) > 0,
                        onClick = { onSelectMinutes(customMin.toInt()); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) { Text("Set") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = colors.textSecondary) }
        }
    )
}
