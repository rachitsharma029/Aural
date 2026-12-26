package app.aural.music.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aural.music.model.AlbumGroup
import app.aural.music.model.ArtistGroup
import app.aural.music.model.GenreGroup
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.AuralIcons
import app.aural.music.ui.components.ExpressiveEmptyState
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.GlowingIconBadge
import app.aural.music.ui.components.SectionHeader
import app.aural.music.ui.components.SongRow
import app.aural.music.ui.components.categoryVisualForGenre
import app.aural.music.ui.theme.LocalAuralColors

@Composable
fun SearchScreen(
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    genres: List<GenreGroup>,
    playlists: List<Playlist>,
    currentSongId: Long?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onPlayQueue: (List<Song>, Int) -> Unit,
    onOpenGroup: (String, List<Song>) -> Unit,
    onSongMore: (Song) -> Unit
) {
    val colors = LocalAuralColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    val trimmed = query.trim().lowercase()

    val losslessSongs = remember(songs) { songs.filter { it.format in setOf("FLAC", "WAV", "ALAC") } }
    val favoriteSongs = remember(songs) { songs.filter { it.isFavorite } }
    val recentSongs = remember(songs) { songs.filter { it.lastPlayedMs > 0L }.sortedByDescending { it.lastPlayedMs } }
    val freshSongs = remember(songs) { songs.sortedByDescending { it.dateAddedSec }.take(30) }

    val matchingSongs = remember(songs, trimmed) {
        if (trimmed.isEmpty()) songs.take(20)
        else songs.filter {
            it.title.lowercase().contains(trimmed) ||
                it.artist.lowercase().contains(trimmed) ||
                it.album.lowercase().contains(trimmed) ||
                it.genre.lowercase().contains(trimmed)
        }
    }
    val matchingAlbums = remember(albums, trimmed) {
        if (trimmed.isEmpty()) albums.take(8)
        else albums.filter { it.title.lowercase().contains(trimmed) || it.artist.lowercase().contains(trimmed) }
    }
    val matchingArtists = remember(artists, trimmed) {
        if (trimmed.isEmpty()) artists.take(8)
        else artists.filter { it.name.lowercase().contains(trimmed) }
    }
    val matchingGenres = remember(genres, trimmed) {
        if (trimmed.isEmpty()) genres.take(8)
        else genres.filter { it.name.lowercase().contains(trimmed) }
    }
    val matchingPlaylists = remember(playlists, trimmed) {
        if (trimmed.isEmpty()) playlists.take(8)
        else playlists.filter { it.name.lowercase().contains(trimmed) }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuralDotBadge(text = "Instant Offline Search")
                Text("Search", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Songs, albums, artists, genres…", color = colors.textTertiary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.glassBorderTop.copy(alpha = 0.45f),
                        focusedContainerColor = if (colors.isAmoled) Color(0xFF0E0E14) else colors.glassFillTop.copy(alpha = if (colors.isDark) 0.18f else 0.85f),
                        unfocusedContainerColor = if (colors.isAmoled) Color(0xFF0A0A0F) else colors.glassFillTop.copy(alpha = if (colors.isDark) 0.14f else 0.75f),
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Expressive Browse Categories when idle
        if (trimmed.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("BROWSE CATEGORIES", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowseTile("Lossless", "${losslessSongs.size} Hi-Res", Icons.Rounded.GraphicEq, Color(0xFF32D2E6), Modifier.weight(1f)) {
                            onOpenGroup("Lossless Audio", losslessSongs)
                        }
                        BrowseTile("Favorites", "${favoriteSongs.size} tracks", AuralIcons.HeartBold, Color(0xFFFF375F), Modifier.weight(1f)) {
                            onOpenGroup("Favorites", favoriteSongs)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrowseTile("Recent", "${recentSongs.size} tracks", Icons.Rounded.History, Color(0xFF0A84FF), Modifier.weight(1f)) {
                            onOpenGroup("Recently Played", recentSongs)
                        }
                        BrowseTile("Fresh", "${freshSongs.size} tracks", Icons.Rounded.AutoAwesome, Color(0xFFBF5AF2), Modifier.weight(1f)) {
                            onOpenGroup("Recently Added", freshSongs)
                        }
                    }
                }
            }
        }

        item {
            val pills = listOf("All", "Songs", "Albums", "Artists", "Genres", "Playlists")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pills) { pill ->
                    GlassPill(label = pill, selected = filter == pill, onClick = { filter = pill })
                }
            }
        }

        if (filter in listOf("All", "Albums") && matchingAlbums.isNotEmpty()) {
            item { SectionHeader("Albums", modifier = Modifier.padding(horizontal = 20.dp)) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(matchingAlbums, key = { "alb_${it.title}_${it.artist}" }) { album ->
                        GlassCard(
                            shape = RoundedCornerShape(20.dp),
                            padding = PaddingValues(10.dp),
                            onClick = { onOpenGroup(album.title, album.songs) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ArtworkThumbnail(album.artworkUri, size = 48.dp, cornerRadius = 13.dp)
                                Column {
                                    Text(album.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artist} · ${album.songCount}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filter in listOf("All", "Artists") && matchingArtists.isNotEmpty()) {
            item { SectionHeader("Artists", modifier = Modifier.padding(horizontal = 20.dp)) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingArtists, key = { "art_${it.name}" }) { artist ->
                        GlassPill(
                            label = "${artist.name} (${artist.songCount})",
                            leadingIcon = Icons.Rounded.Person,
                            onClick = { onOpenGroup(artist.name, artist.songs) }
                        )
                    }
                }
            }
        }

        if (filter in listOf("All", "Genres") && matchingGenres.isNotEmpty()) {
            item { SectionHeader("Genres", modifier = Modifier.padding(horizontal = 20.dp)) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingGenres, key = { "gen_${it.name}" }) { genre ->
                        val vis = categoryVisualForGenre(genre.name)
                        GlassPill(
                            label = "${genre.name} (${genre.songCount})",
                            leadingIcon = vis.icon,
                            onClick = { onOpenGroup(genre.name, genre.songs) }
                        )
                    }
                }
            }
        }

        if (filter in listOf("All", "Playlists") && matchingPlaylists.isNotEmpty()) {
            item { SectionHeader("Playlists", modifier = Modifier.padding(horizontal = 20.dp)) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingPlaylists, key = { "pl_${it.id}" }) { pl ->
                        GlassPill(
                            label = "${pl.name} (${pl.songCount})",
                            leadingIcon = Icons.Rounded.QueueMusic,
                            onClick = { onOpenGroup(pl.name, pl.songs) }
                        )
                    }
                }
            }
        }

        if (filter in listOf("All", "Songs")) {
            item {
                SectionHeader(
                    title = if (trimmed.isEmpty()) "Quick Picks" else "Songs (${matchingSongs.size})",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (matchingSongs.isEmpty()) {
                item {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.Search,
                        title = "No matching tracks",
                        description = "Try searching by title, artist, album, or genre."
                    )
                }
            } else {
                itemsIndexed(matchingSongs, key = { _, s -> "sr_${s.id}" }) { idx, song ->
                    Box(Modifier.padding(horizontal = 10.dp)) {
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying && song.id == currentSongId,
                            onClick = { onPlayQueue(matchingSongs, idx) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun BrowseTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalAuralColors.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        padding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlowingIconBadge(icon = icon, tint = tint, size = 38.dp, iconSize = 19.dp, cornerRadius = 12.dp)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary), maxLines = 1)
                Text(subtitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
            }
        }
    }
}
