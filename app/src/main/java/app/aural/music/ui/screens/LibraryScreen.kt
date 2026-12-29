package app.aural.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aural.music.model.AlbumGroup
import app.aural.music.model.ArtistGroup
import app.aural.music.model.FolderGroup
import app.aural.music.model.GenreGroup
import app.aural.music.model.LibraryTab
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.model.SortDirection
import app.aural.music.model.SortOption
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.ExpressiveEmptyState
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassIconButton
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.GlowingIconBadge
import app.aural.music.ui.components.SongRow
import app.aural.music.ui.components.categoryVisualForGenre
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters

data class SongCollectionView(
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val playlist: Playlist? = null
)

@Composable
fun LibraryScreen(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    genres: List<GenreGroup>,
    folders: List<FolderGroup>,
    playlists: List<Playlist>,
    sortOption: SortOption,
    sortDirection: SortDirection,
    onChangeSort: (SortOption, SortDirection) -> Unit,
    currentSongId: Long?,
    isPlaying: Boolean,
    activeCollection: SongCollectionView?,
    onOpenCollection: (SongCollectionView?) -> Unit,
    bottomPadding: Dp,
    onPlayQueue: (List<Song>, Int, Boolean?) -> Unit,
    onSongMore: (Song) -> Unit,
    onCreatePlaylist: () -> Unit,
    onEditPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onExportPlaylistM3u: (Playlist) -> Unit,
    onImportM3u: () -> Unit,
    onToggleFolderExclusion: (FolderGroup) -> Unit,
    onRemoveFromPlaylist: (Playlist, Long) -> Unit,
    // Multi-selection actions
    onMultiAddToQueue: (List<Song>) -> Unit,
    onMultiAddToPlaylist: (List<Song>) -> Unit,
    onMultiFavorite: (List<Song>) -> Unit,
    onMultiShare: (List<Song>) -> Unit
) {
    val colors = LocalAuralColors.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val selectionMode = selectedIds.isNotEmpty()
    val favorites = remember(songs) { songs.filter { it.isFavorite } }

    fun toggleSelect(songId: Long) {
        selectedIds = if (songId in selectedIds) selectedIds - songId else selectedIds + songId
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeCollection != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = { onOpenCollection(null); selectedIds = emptySet() },
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeCollection.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeCollection.subtitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                    activeCollection.playlist?.let { pl ->
                        GlassIconButton(
                            icon = Icons.Rounded.FileUpload,
                            contentDescription = "Export M3U",
                            onClick = { onExportPlaylistM3u(pl) },
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Edit playlist",
                            onClick = { onEditPlaylist(pl) },
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        AuralDotBadge(text = "${songs.size} local tracks")
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedTab == LibraryTab.PLAYLISTS) {
                            GlassIconButton(
                                icon = Icons.Rounded.FileDownload,
                                contentDescription = "Import M3U playlist",
                                onClick = onImportM3u,
                                size = 40.dp,
                                iconSize = 19.dp
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Create playlist",
                                onClick = onCreatePlaylist,
                                size = 40.dp,
                                iconSize = 20.dp,
                                filled = true
                            )
                        } else {
                            Box {
                                GlassIconButton(
                                    icon = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Sort songs",
                                    onClick = { sortMenuOpen = true },
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                DropdownMenu(
                                    expanded = sortMenuOpen,
                                    onDismissRequest = { sortMenuOpen = false }
                                ) {
                                    SortOption.entries.forEach { opt ->
                                        val isCur = opt == sortOption
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (isCur) "${opt.label} (${if (sortDirection == SortDirection.ASC) "↑" else "↓"})"
                                                    else opt.label
                                                )
                                            },
                                            onClick = {
                                                val nextDir = if (isCur && sortDirection == SortDirection.ASC) {
                                                    SortDirection.DESC
                                                } else SortDirection.ASC
                                                onChangeSort(opt, nextDir)
                                                sortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Multi-selection action bar
            if (selectionMode) {
                val activeList = activeCollection?.songs ?: if (selectedTab == LibraryTab.FAVORITES) favorites else songs
                val pickedSongs = activeList.filter { it.id in selectedIds }
                GlassCard(
                    tinted = true,
                    shape = RoundedCornerShape(18.dp),
                    padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel selection", tint = colors.textPrimary)
                            }
                            Text(
                                "${selectedIds.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Row {
                            IconButton(onClick = { selectedIds = activeList.map { it.id }.toSet() }) {
                                Icon(Icons.Rounded.CheckBox, contentDescription = "Select all", tint = colors.textPrimary)
                            }
                            IconButton(onClick = { onMultiAddToQueue(pickedSongs); selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.AddToQueue, contentDescription = "Add to queue", tint = colors.textPrimary)
                            }
                            IconButton(onClick = { onMultiAddToPlaylist(pickedSongs); selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = colors.textPrimary)
                            }
                            IconButton(onClick = { onMultiFavorite(pickedSongs); selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = colors.accent)
                            }
                            IconButton(onClick = { onMultiShare(pickedSongs); selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textPrimary)
                            }
                        }
                    }
                }
            } else if (activeCollection == null) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LibraryTab.entries) { tab ->
                        GlassPill(
                            label = tab.label,
                            selected = selectedTab == tab,
                            onClick = { onSelectTab(tab) }
                        )
                    }
                }
            }
        }

        // Body with smooth forward/back slide animation
        AnimatedContent(
            targetState = activeCollection,
            transitionSpec = {
                val enteringCollection = targetState != null
                val dir = if (enteringCollection) 1 else -1
                val dur = if (colors.animationsEnabled) 250 else 0
                (fadeIn(tween(dur)) + slideInHorizontally(tween(dur)) { it * dir / 6 }) togetherWith
                    (fadeOut(tween(dur / 2 + 40)) + slideOutHorizontally(tween(dur)) { -it * dir / 8 })
            },
            label = "libraryCollectionTransition"
        ) { currentCollection ->
        if (currentCollection != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (currentCollection.songs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassCard(
                                tinted = true,
                                shape = RoundedCornerShape(16.dp),
                                padding = PaddingValues(vertical = 12.dp),
                                onClick = { onPlayQueue(currentCollection.songs, 0, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                            }
                            GlassCard(
                                shape = RoundedCornerShape(16.dp),
                                padding = PaddingValues(vertical = 12.dp),
                                onClick = { onPlayQueue(currentCollection.songs.shuffled(), 0, true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }
                if (currentCollection.songs.isEmpty()) {
                    item {
                        EmptyLibraryNotice("No tracks in this collection yet.")
                    }
                } else {
                    itemsIndexed(currentCollection.songs, key = { idx, s -> "col_${idx}_${s.id}" }) { idx, song ->
                        Box(Modifier.padding(horizontal = 10.dp)) {
                            SongRow(
                                song = song,
                                isCurrent = song.id == currentSongId,
                                isPlaying = isPlaying && song.id == currentSongId,
                                selectionMode = selectionMode,
                                isSelected = song.id in selectedIds,
                                onClick = {
                                    if (selectionMode) toggleSelect(song.id)
                                    else onPlayQueue(currentCollection.songs, idx, false)
                                },
                                onLongClick = { toggleSelect(song.id) },
                                onMoreClick = {
                                    onSongMore(song)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            when (selectedTab) {
                LibraryTab.ALL_SONGS -> SongsListBody(
                    songs = songs,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    bottomPadding = bottomPadding,
                    onToggleSelect = ::toggleSelect,
                    onPlay = { idx -> onPlayQueue(songs, idx, false) },
                    onMore = onSongMore
                )

                LibraryTab.FAVORITES -> SongsListBody(
                    songs = favorites,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    bottomPadding = bottomPadding,
                    onToggleSelect = ::toggleSelect,
                    onPlay = { idx -> onPlayQueue(favorites, idx, false) },
                    onMore = onSongMore,
                    emptyText = "Tap the heart on any song to save it here."
                )

                LibraryTab.ALBUMS -> {
                    if (albums.isEmpty()) EmptyLibraryNotice("No albums indexed yet.")
                    else LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(albums, key = { "${it.title}|${it.artist}" }) { album ->
                            GlassCard(
                                shape = RoundedCornerShape(22.dp),
                                padding = PaddingValues(10.dp),
                                onClick = {
                                    onOpenCollection(
                                        SongCollectionView(
                                            title = album.title,
                                            subtitle = "${album.artist} · ${album.songCount} tracks",
                                            songs = album.songs
                                        )
                                    )
                                }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ArtworkThumbnail(
                                        artworkUri = album.artworkUri,
                                        size = Dp.Unspecified,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                    )
                                    Text(album.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artist} · ${album.songCount}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    if (artists.isEmpty()) EmptyLibraryNotice("No artists indexed yet.")
                    else LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(artists, key = { it.name }) { artist ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                padding = PaddingValues(12.dp),
                                onClick = {
                                    onOpenCollection(
                                        SongCollectionView(
                                            title = artist.name,
                                            subtitle = "${artist.albumCount} albums · ${artist.songCount} tracks",
                                            songs = artist.songs
                                        )
                                    )
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ArtworkThumbnail(artist.artworkUri, size = 48.dp, cornerRadius = 24.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${artist.albumCount} albums · ${artist.songCount} tracks", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.GENRES -> {
                    if (genres.isEmpty()) EmptyLibraryNotice("No genres indexed yet.")
                    else LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(genres, key = { it.name }) { genre ->
                            val vis = categoryVisualForGenre(genre.name, colors.accent)
                            GlassCard(
                                shape = RoundedCornerShape(22.dp),
                                padding = PaddingValues(14.dp),
                                onClick = {
                                    onOpenCollection(
                                        SongCollectionView(
                                            title = genre.name,
                                            subtitle = "${genre.songCount} tracks",
                                            songs = genre.songs
                                        )
                                    )
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        GlowingIconBadge(icon = vis.icon, tint = vis.color, size = 42.dp, iconSize = 21.dp, cornerRadius = 14.dp)
                                        Text(genre.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    }
                                    Text("${genre.songCount} TRACKS", style = MaterialTheme.typography.labelSmall, color = vis.color)
                                }
                            }
                        }
                    }
                }

                LibraryTab.FOLDERS -> {
                    if (folders.isEmpty()) EmptyLibraryNotice("No music folders detected yet.")
                    else LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(folders, key = { it.path }) { folder ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                onClick = {
                                    if (!folder.isExcluded) {
                                        onOpenCollection(
                                            SongCollectionView(
                                                title = folder.name,
                                                subtitle = "${folder.songCount} tracks · ${Formatters.formatFileSize(folder.totalSizeBytes)}",
                                                songs = folder.songs
                                            )
                                        )
                                    }
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (folder.isExcluded) Icons.Rounded.FolderOff else Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = if (folder.isExcluded) colors.textTertiary else colors.accent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (folder.isExcluded) colors.textTertiary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${folder.songCount} tracks · ${Formatters.formatFileSize(folder.totalSizeBytes)}" +
                                                if (folder.isExcluded) " · HIDDEN" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onToggleFolderExclusion(folder) }) {
                                        Icon(
                                            imageVector = if (folder.isExcluded) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (folder.isExcluded) "Show folder" else "Hide folder",
                                            tint = if (folder.isExcluded) colors.accent else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    if (playlists.isEmpty()) {
                        EmptyLibraryNotice("Tap + to create a custom playlist or import an .m3u file.")
                    } else LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            GlassCard(
                                shape = RoundedCornerShape(18.dp),
                                padding = PaddingValues(12.dp),
                                onClick = {
                                    onOpenCollection(
                                        SongCollectionView(
                                            title = pl.name,
                                            subtitle = "${pl.songCount} tracks · ${Formatters.formatTotalDurationHuman(pl.totalDurationMs)}",
                                            songs = pl.songs,
                                            playlist = pl
                                        )
                                    )
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ArtworkThumbnail(
                                        artworkUri = pl.artworkPath?.let { "file://$it" }
                                            ?: pl.songs.firstOrNull { it.displayArtworkUri != null }?.displayArtworkUri,
                                        size = 54.dp,
                                        cornerRadius = 14.dp
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${pl.songCount} tracks · ${Formatters.formatTotalDurationHuman(pl.totalDurationMs)}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    }
                                    IconButton(onClick = { onEditPlaylist(pl) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SongsListBody(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    bottomPadding: Dp,
    onToggleSelect: (Long) -> Unit,
    onPlay: (Int) -> Unit,
    onMore: (Song) -> Unit,
    emptyText: String = "No songs indexed yet. Grant audio permission and rescan."
) {
    if (songs.isEmpty()) {
        EmptyLibraryNotice(emptyText)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(songs, key = { _, s -> s.id }) { idx, song ->
            Box(Modifier.padding(horizontal = 10.dp)) {
                SongRow(
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isPlaying = isPlaying && song.id == currentSongId,
                    selectionMode = selectionMode,
                    isSelected = song.id in selectedIds,
                    onClick = {
                        if (selectionMode) onToggleSelect(song.id) else onPlay(idx)
                    },
                    onLongClick = { onToggleSelect(song.id) },
                    onMoreClick = { onMore(song) }
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(message: String) {
    val colors = LocalAuralColors.current
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(36.dp))
            Text(message, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        }
    }
}
