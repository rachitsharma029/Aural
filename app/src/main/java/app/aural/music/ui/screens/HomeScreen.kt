package app.aural.music.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.model.ArtistGroup
import app.aural.music.model.LibraryStats
import app.aural.music.model.Song
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.AuralIcons
import app.aural.music.ui.components.ExpressiveEmptyState
import app.aural.music.ui.components.ExpressiveErrorBanner
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassIconButton
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.GlowingIconBadge
import app.aural.music.ui.components.SectionHeader
import app.aural.music.ui.components.SkeletonLibraryPreview
import app.aural.music.ui.components.SongRow
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import coil.compose.AsyncImage
import java.util.Calendar

@Composable
fun HomeScreen(
    songs: List<Song>,
    artists: List<ArtistGroup>,
    stats: LibraryStats,
    profileName: String,
    profileAvatarPath: String?,
    currentSongId: Long?,
    isPlaying: Boolean,
    isScanning: Boolean,
    scanError: String?,
    bottomPadding: Dp,
    onPlayQueue: (List<Song>, Int, Boolean?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProfile: () -> Unit,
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
            else -> "Late night"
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
    val heroSong = remember(currentSongId, recentlyPlayed, recentlyAdded) {
        songs.firstOrNull { it.id == currentSongId }
            ?: recentlyPlayed.firstOrNull()
            ?: recentlyAdded.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Expressive iOS-style Large Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AuralDotBadge(
                            text = if (isPlaying) "Aural · Playing" else if (colors.isAmoled) "Aural · AMOLED" else "Aural · Offline",
                            isLive = isPlaying
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isScanning) {
                            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.4.dp,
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
                        // Profile Avatar pill
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(colors.accent, colors.accentSecondary)))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                .clickable(onClick = onOpenProfile),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profileAvatarPath != null) {
                                AsyncImage(
                                    model = "file://$profileAvatarPath",
                                    contentDescription = "Open profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = profileName.firstOrNull()?.uppercase() ?: "A",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Sleek Search Pill
                GlassCard(
                    shape = CircleShape,
                    padding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onOpenSearch,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Search songs, albums, artists…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!scanError.isNullOrBlank()) {
            item {
                ExpressiveErrorBanner(message = scanError, actionLabel = "Rescan", onRetry = onRescan)
            }
        }

        if (songs.isEmpty()) {
            item {
                if (isScanning) {
                    SkeletonLibraryPreview()
                } else {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Your offline library is empty",
                        description = "Copy MP3, FLAC, WAV, AAC, OGG, Opus, or M4A music files onto your phone and rescan.",
                        actionLabel = "Scan Local Music",
                        onAction = onRescan
                    )
                }
            }
        } else {
            // Expressive Featured Hero Card
            heroSong?.let { song ->
                item {
                    GlassCard(
                        tinted = true,
                        shape = RoundedCornerShape(30.dp),
                        padding = PaddingValues(16.dp),
                        onClick = {
                            val idx = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                            onPlayQueue(songs, idx, false)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ArtworkThumbnail(
                                artworkUri = song.displayArtworkUri,
                                size = 94.dp,
                                cornerRadius = 22.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (song.id == currentSongId && isPlaying) "NOW PLAYING" else "QUICK PICK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${song.artist} · ${song.format}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassPill(
                                        label = "Play",
                                        selected = true,
                                        leadingIcon = AuralIcons.PlayBold,
                                        onClick = {
                                            val idx = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                            onPlayQueue(songs, idx, false)
                                        }
                                    )
                                    GlassPill(
                                        label = "Shuffle",
                                        leadingIcon = Icons.Rounded.Shuffle,
                                        onClick = { onPlayQueue(songs.shuffled(), 0, true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 Expressive Category Tiles with AMOLED glowing icon badges
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SmartCategoryTile(
                            title = "Recent",
                            count = "${recentlyPlayed.size} tracks",
                            icon = Icons.Rounded.History,
                            tint = Color(0xFF0A84FF),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Recently Played", recentlyPlayed) }
                        )
                        SmartCategoryTile(
                            title = "Top Played",
                            count = "${mostPlayed.size} tracks",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            tint = Color(0xFFFF6B35),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Most Played", mostPlayed) }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SmartCategoryTile(
                            title = "New Added",
                            count = "${recentlyAdded.size} tracks",
                            icon = Icons.Rounded.AutoAwesome,
                            tint = Color(0xFFBF5AF2),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Recently Added", recentlyAdded) }
                        )
                        SmartCategoryTile(
                            title = "Favorites",
                            count = "${favorites.size} tracks",
                            icon = AuralIcons.HeartBold,
                            tint = Color(0xFFFF375F),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSmartList("Favorites", favorites) }
                        )
                    }
                }
            }

            // Compact Library Telemetry Pill
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(22.dp),
                    padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    onClick = onOpenLibrary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStat("SONGS", "${stats.totalSongs}")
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
                        subtitle = "Jump back in",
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
                    subtitle = "Fresh on device",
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

            if (artists.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Artists",
                        subtitle = "Your collection",
                        actionText = "Library",
                        onAction = onOpenLibrary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(artists.take(12), key = { "hart_${it.name}" }) { artist ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .width(86.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenSmartList(artist.name, artist.songs) }
                                    .padding(4.dp)
                            ) {
                                ArtworkThumbnail(artist.artworkUri, size = 76.dp, cornerRadius = 38.dp)
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (mostPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Heavy Rotation",
                        subtitle = "Most played",
                        actionText = "See all",
                        onAction = { onOpenSmartList("Most Played", mostPlayed) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                itemsIndexed(mostPlayed.take(5), key = { _, s -> "top_${s.id}" }) { index, song ->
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
                        subtitle = "${favorites.size} loved tracks",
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
private fun SmartCategoryTile(
    title: String,
    count: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalAuralColors.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        padding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlowingIconBadge(icon = icon, tint = tint, size = 40.dp, iconSize = 20.dp, cornerRadius = 13.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = count.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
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
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(songs.take(15), key = { _, s -> "car_${s.id}" }) { index, song ->
            GlassCard(
                shape = RoundedCornerShape(24.dp),
                padding = PaddingValues(10.dp),
                onClick = { onSongClick(index) },
                modifier = Modifier.width(156.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    ArtworkThumbnail(
                        artworkUri = song.displayArtworkUri,
                        size = 136.dp,
                        cornerRadius = 17.dp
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
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = colors.textTertiary
        )
    }
}
