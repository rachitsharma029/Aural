package app.aural.music.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.model.LibraryStats
import app.aural.music.model.Song
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassIconButton
import app.aural.music.ui.components.SectionHeader
import app.aural.music.ui.components.SongRow
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import java.util.Calendar

@Composable
fun HomeScreen(
    songs: List<Song>,
    stats: LibraryStats,
    currentSongId: Long?,
    isPlaying: Boolean,
    isScanning: Boolean,
    bottomPadding: Dp,
    onPlayQueue: (List<Song>, Int, Boolean?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onRescan: () -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenSmartList: (String, List<Song>) -> Unit
) {
    val colors = LocalAuralColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Late night listening"
        }
    }

    val recentlyPlayed = remember(songs) {
        songs.filter { it.lastPlayedMs > 0L }.sortedByDescending { it.lastPlayedMs }.take(20)
    }
    val recentlyAdded = remember(songs) {
        songs.sortedByDescending { it.dateAddedSec }.take(20)
    }
    val mostPlayed = remember(songs) {
        songs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(20)
    }
    val favorites = remember(songs) {
        songs.filter { it.isFavorite }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        AuralDotBadge(
                            text = if (isPlaying) "Aural · Now Playing" else "Aural · Offline",
                            isLive = isPlaying
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isScanning) {
                            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            GlassIconButton(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = "Rescan library",
                                onClick = onRescan,
                                size = 42.dp,
                                iconSize = 20.dp
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle all",
                            onClick = { if (songs.isNotEmpty()) onPlayQueue(songs.shuffled(), 0, true) },
                            size = 42.dp,
                            iconSize = 20.dp,
                            filled = songs.isNotEmpty()
                        )
                    }
                }

                // Minimal liquid glass search bar
                GlassCard(
                    shape = RoundedCornerShape(18.dp),
                    padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = onOpenSearch,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Search songs, albums, artists, playlists…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Empty state if no local music found
        if (songs.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    padding = PaddingValues(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (isScanning) "Scanning your device…" else "No local audio found yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Copy MP3, FLAC, WAV, AAC, OGG, Opus or M4A tracks onto your phone and tap rescan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "RESCAN STORAGE",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier
                                .clickable(onClick = onRescan)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            // Smart Playlists 2x2 Grid
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartPlaylistTile(
                            title = "Recently Played",
                            count = "${recentlyPlayed.size} tracks",
                            icon = Icons.Rounded.History,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Recently Played", recentlyPlayed) }
                        )
                        SmartPlaylistTile(
                            title = "Most Played",
                            count = "${mostPlayed.size} tracks",
                            icon = Icons.Rounded.TrendingUp,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Most Played", mostPlayed) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartPlaylistTile(
                            title = "Recently Added",
                            count = "${recentlyAdded.size} tracks",
                            icon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Recently Added", recentlyAdded) }
                        )
                        SmartPlaylistTile(
                            title = "Favorites",
                            count = "${favorites.size} tracks",
                            icon = Icons.Rounded.Favorite,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Favorites", favorites) }
                        )
                    }
                }
            }

            // Library mini telemetry bar (Nothing OS touch)
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(18.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    onClick = onOpenLibrary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStat("TRACKS", "${stats.totalSongs}")
                        MiniStat("ALBUMS", "${stats.totalAlbums}")
                        MiniStat("ARTISTS", "${stats.totalArtists}")
                        MiniStat("SIZE", Formatters.formatFileSize(stats.totalSizeBytes))
                    }
                }
            }

            if (recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recently Played",
                        subtitle = "JUMP BACK IN",
                        actionText = "See all",
                        onAction = { onOpenSmartList("Recently Played", recentlyPlayed) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                item {
                    HorizontalSongCarousel(
                        songs = recentlyPlayed,
                        onSongClick = { idx -> onPlayQueue(recentlyPlayed, idx, false) }
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Recently Added",
                    subtitle = "FRESH ON DEVICE",
                    actionText = "See all",
                    onAction = { onOpenSmartList("Recently Added", recentlyAdded) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            item {
                HorizontalSongCarousel(
                    songs = recentlyAdded,
                    onSongClick = { idx -> onPlayQueue(recentlyAdded, idx, false) }
                )
            }

            if (mostPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Most Played",
                        subtitle = "YOUR ROTATION",
                        actionText = "See all",
                        onAction = { onOpenSmartList("Most Played", mostPlayed) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                itemsIndexed(
                    items = mostPlayed.take(5),
                    key = { _, s -> "top_${s.id}" }
                ) { index, song ->
                    Box(Modifier.padding(horizontal = 10.dp)) {
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying && song.id == currentSongId,
                            onClick = { onPlayQueue(mostPlayed, index, false) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Favorites",
                        subtitle = "${favorites.size} LOVED TRACKS",
                        actionText = "Play all",
                        onAction = { onPlayQueue(favorites, 0, false) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                item {
                    HorizontalSongCarousel(
                        songs = favorites,
                        onSongClick = { idx -> onPlayQueue(favorites, idx, false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartPlaylistTile(
    title: String,
    count: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalAuralColors.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        padding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = count.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HorizontalSongCarousel(
    songs: List<Song>,
    onSongClick: (Int) -> Unit
) {
    val colors = LocalAuralColors.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(songs.take(15), key = { _, s -> "car_${s.id}" }) { index, song ->
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                padding = PaddingValues(10.dp),
                onClick = { onSongClick(index) },
                modifier = Modifier.width(146.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArtworkThumbnail(
                        artworkUri = song.displayArtworkUri,
                        size = 126.dp,
                        cornerRadius = 15.dp
                    )
                    Column {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    val colors = LocalAuralColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}
