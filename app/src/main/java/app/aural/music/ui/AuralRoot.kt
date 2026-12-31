package app.aural.music.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.aural.music.model.LibraryTab
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.model.VisualizerStyle
import app.aural.music.ui.components.AmbientArtworkBackground
import app.aural.music.ui.components.FloatingBottomNav
import app.aural.music.ui.components.GlassMiniPlayer
import app.aural.music.ui.components.MainNavTab
import app.aural.music.ui.screens.AddToPlaylistDialog
import app.aural.music.ui.screens.EqualizerSheet
import app.aural.music.ui.screens.HomeScreen
import app.aural.music.ui.screens.LibraryScreen
import app.aural.music.ui.screens.LyricsEditorDialog
import app.aural.music.ui.screens.MetadataEditorDialog
import app.aural.music.ui.screens.NowPlayingSheet
import app.aural.music.ui.screens.PermissionScreen
import app.aural.music.ui.screens.PlaylistEditorDialog
import app.aural.music.ui.screens.SearchScreen
import app.aural.music.ui.screens.SettingsScreen
import app.aural.music.ui.screens.SleepTimerDialog
import app.aural.music.ui.screens.SongCollectionView
import app.aural.music.ui.screens.SongInfoDialog
import app.aural.music.ui.screens.SongOptionsSheet
import app.aural.music.ui.theme.AuralTheme
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.AndroidActions

@Composable
fun AuralRoot(
    viewModel: MainViewModel,
    hasStoragePermission: Boolean,
    needsNotificationPermission: Boolean,
    hasRecordAudioPermission: Boolean,
    initialOpenNowPlaying: Boolean,
    onRequestStorageAndNotification: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val artworkColors by viewModel.artworkColors.collectAsState()
    val songs by viewModel.allSongs.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val genres by viewModel.genres.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val history by viewModel.history.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val eqState by viewModel.eqState.collectAsState()
    val customPresets by viewModel.customEqPresets.collectAsState()
    val playback by viewModel.playbackState.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val queueSongs by viewModel.queueSongs.collectAsState()
    val lyrics by viewModel.lyrics.collectAsState()
    val visualizerFrame by viewModel.visualizerFrame.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanStatus by viewModel.scanStatus.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val duplicates by viewModel.duplicates.collectAsState()
    val isDetectingDuplicates by viewModel.isDetectingDuplicates.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateResult by viewModel.updateResult.collectAsState()
    val sleepRemainingMs by viewModel.sleepRemainingMs.collectAsState()
    val sleepEndOfTrack by viewModel.sleepEndOfTrack.collectAsState()
    val audioOutputName by viewModel.audioOutputName.collectAsState()

    var currentTab by remember { mutableStateOf(MainNavTab.HOME) }
    var libraryTab by remember { mutableStateOf(LibraryTab.ALL_SONGS) }
    var activeCollection by remember { mutableStateOf<SongCollectionView?>(null) }
    var showNowPlaying by remember { mutableStateOf(initialOpenNowPlaying) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var metadataSong by remember { mutableStateOf<Song?>(null) }
    var lyricsSong by remember { mutableStateOf<Song?>(null) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var addToPlaylistSongs by remember { mutableStateOf<List<Song>?>(null) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }
    var pendingM3uExportPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? -> uri?.let(viewModel::exportBackup) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> uri?.let(viewModel::importBackup) }

    val importM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri).substringBeforeLast('.').ifBlank { "Imported Playlist" }
            viewModel.importPlaylistM3u(uri, fileName)
        }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri: Uri? ->
        val pl = pendingM3uExportPlaylist
        if (uri != null && pl != null) viewModel.exportPlaylistM3u(pl, uri)
        pendingM3uExportPlaylist = null
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(hasStoragePermission, settings.autoScanOnStart) {
        if (hasStoragePermission && settings.autoScanOnStart && songs.isEmpty()) {
            viewModel.scanLibrary(silent = true)
        }
    }

    LaunchedEffect(showNowPlaying, playback.isPlaying, settings.visualizerStyle, hasRecordAudioPermission) {
        viewModel.attachVisualizerIfNeeded(
            showNowPlaying && settings.visualizerStyle != VisualizerStyle.OFF && hasRecordAudioPermission
        )
    }

    var nowPlayingBackProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = showNowPlaying) { progress ->
        try {
            progress.collect { backEvent ->
                nowPlayingBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            nowPlayingBackProgress = 0f
            showNowPlaying = false
        } catch (_: CancellationException) {
            nowPlayingBackProgress = 0f
        }
    }

    BackHandler(enabled = !showNowPlaying && (activeCollection != null || currentTab != MainNavTab.HOME)) {
        when {
            activeCollection != null -> activeCollection = null
            currentTab != MainNavTab.HOME -> currentTab = MainNavTab.HOME
        }
    }

    AuralTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset,
        fontPreset = settings.fontPreset,
        dynamicPrimary = artworkColors.primary,
        dynamicSecondary = artworkColors.secondary,
        blurIntensity = settings.blurIntensity,
        animationsEnabled = settings.animationsEnabled,
        hapticsEnabled = settings.hapticsEnabled,
        glowEnabled = settings.glowEffectsEnabled
    ) {
        if (!hasStoragePermission) {
            PermissionScreen(
                needsNotificationPermission = needsNotificationPermission,
                onGrantClick = onRequestStorageAndNotification,
                onOpenSettings = { AndroidActions.openAppSettings(context) }
            )
            return@AuralTheme
        }

        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val hasMiniPlayer = currentSong != null
        val contentBottomPadding = navBarBottom + 94.dp + (if (hasMiniPlayer) 82.dp else 0.dp)

        Box(modifier = Modifier.fillMaxSize()) {
            AmbientArtworkBackground(artworkUri = currentSong?.displayArtworkUri)

            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val dur = if (settings.animationsEnabled) 260 else 0
                    val shift = if (forward) 1 else -1
                    (fadeIn(tween(dur)) +
                        slideInHorizontally(tween(dur)) { it * shift / 10 } +
                        scaleIn(tween(dur), initialScale = 0.985f)) togetherWith
                        (fadeOut(tween(dur / 2 + 40)) +
                            slideOutHorizontally(tween(dur)) { -it * shift / 12 } +
                            scaleOut(tween(dur), targetScale = 0.985f))
                },
                label = "mainTabTransition"
            ) { tab ->
                when (tab) {
                    MainNavTab.HOME -> HomeScreen(
                    songs = songs,
                    artists = artists,
                    profileName = settings.profileName,
                    profileAvatarPath = settings.profileAvatarPath,
                    currentSongId = currentSong?.id,
                    isPlaying = playback.isPlaying,
                    isScanning = isScanning,
                    scanError = scanError,
                    bottomPadding = contentBottomPadding,
                    onPlayQueue = { list, idx, shuffle -> viewModel.playback.playQueue(list, idx, shuffle) },
                    onOpenSearch = { currentTab = MainNavTab.SEARCH },
                    onOpenLibrary = { currentTab = MainNavTab.LIBRARY },
                    onOpenProfile = { currentTab = MainNavTab.SETTINGS },
                    onRescan = { viewModel.scanLibrary(silent = false) },
                    onSongMore = { menuSong = it },
                    onOpenSmartList = { title, list ->
                        activeCollection = SongCollectionView(title = title, subtitle = "${list.size} tracks", songs = list)
                        currentTab = MainNavTab.LIBRARY
                    }
                )

                MainNavTab.LIBRARY -> LibraryScreen(
                    selectedTab = libraryTab,
                    onSelectTab = { libraryTab = it },
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    genres = genres,
                    folders = folders,
                    playlists = playlists,
                    sortOption = settings.sortOption,
                    sortDirection = settings.sortDirection,
                    onChangeSort = viewModel::setSort,
                    currentSongId = currentSong?.id,
                    isPlaying = playback.isPlaying,
                    activeCollection = activeCollection,
                    onOpenCollection = { activeCollection = it },
                    bottomPadding = contentBottomPadding,
                    onPlayQueue = { list, idx, shuffle -> viewModel.playback.playQueue(list, idx, shuffle) },
                    onSongMore = { menuSong = it },
                    onCreatePlaylist = { showCreatePlaylist = true },
                    onEditPlaylist = { editingPlaylist = it },
                    onDeletePlaylist = { pl ->
                        viewModel.deletePlaylist(pl.id)
                        if (activeCollection?.playlist?.id == pl.id) activeCollection = null
                    },
                    onExportPlaylistM3u = { pl ->
                        pendingM3uExportPlaylist = pl
                        exportM3uLauncher.launch("${pl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m3u8")
                    },
                    onImportM3u = { importM3uLauncher.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "text/plain", "*/*")) },
                    onToggleFolderExclusion = { folder ->
                        if (folder.isExcluded) viewModel.includeFolder(folder.path, folder.name)
                        else viewModel.excludeFolder(folder.path, folder.name)
                    },
                    onRemoveFromPlaylist = viewModel::removeSongFromPlaylist,
                    onMultiAddToQueue = { list ->
                        viewModel.playback.addToQueueEnd(list)
                        viewModel.emitMessage("Added ${list.size} track(s) to queue.")
                    },
                    onMultiAddToPlaylist = { list -> addToPlaylistSongs = list },
                    onMultiFavorite = { list -> viewModel.setFavorites(list.map { it.id }, true) },
                    onMultiShare = viewModel::shareSongs
                )

                MainNavTab.SEARCH -> SearchScreen(
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    genres = genres,
                    playlists = playlists,
                    currentSongId = currentSong?.id,
                    isPlaying = playback.isPlaying,
                    bottomPadding = contentBottomPadding,
                    onPlayQueue = { list, idx -> viewModel.playback.playQueue(list, idx) },
                    onOpenGroup = { title, list ->
                        activeCollection = SongCollectionView(title, "${list.size} tracks", list)
                        currentTab = MainNavTab.LIBRARY
                    },
                    onSongMore = { menuSong = it }
                )

                MainNavTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    stats = stats,
                    folders = folders,
                    history = history,
                    duplicates = duplicates,
                    isDetectingDuplicates = isDetectingDuplicates,
                    isScanning = isScanning,
                    scanStatus = scanStatus,
                    hasRecordAudioPermission = hasRecordAudioPermission,
                    isCheckingUpdate = isCheckingUpdate,
                    updateResult = updateResult,
                    bottomPadding = contentBottomPadding,
                    onUpdateSettings = viewModel::updateSettings,
                    onUpdateProfileName = viewModel::updateProfileName,
                    onUpdateProfileAvatar = viewModel::updateProfileAvatar,
                    onOpenEqualizer = { showEqSheet = true },
                    onRescan = { viewModel.scanLibrary(silent = false) },
                    onDetectDuplicates = viewModel::detectDuplicates,
                    onIncludeFolder = { f -> viewModel.includeFolder(f.path, f.name) },
                    onClearHistory = viewModel::clearHistory,
                    onExportBackup = { exportBackupLauncher.launch("aural_backup_v2.json") },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    onImportM3u = { importM3uLauncher.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "text/plain", "*/*")) },
                    onRequestMicPermission = onRequestMicPermission,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onDismissUpdateDialog = viewModel::dismissUpdateDialog,
                    onOpenUrl = viewModel::openExternalUrl,
                    onSelectAppIcon = viewModel::setAppIconStyle
                )
            }
            }

            // Floating Mini Player anchored cleanly above 4-tab Floating Navigation Bar
            currentSong?.let { song ->
                val dur = playback.durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
                val progress = (playback.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                AnimatedVisibility(
                    visible = !showNowPlaying,
                    enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) { it / 2 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                ) {
                    GlassMiniPlayer(
                        song = song,
                        isPlaying = playback.isPlaying,
                        progress = progress,
                        onOpenNowPlaying = { viewModel.refreshAudioOutput(); showNowPlaying = true },
                        onPlayPause = { viewModel.playback.togglePlayPause() },
                        onNext = { viewModel.playback.next() },
                        onPrevious = { viewModel.playback.previous() }
                    )
                }
            }

            // Floating Solid Bottom Navigation
            AnimatedVisibility(
                visible = !showNowPlaying,
                enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { it },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingBottomNav(
                    selectedTab = currentTab,
                    onSelect = { tab ->
                        if (tab == currentTab && tab == MainNavTab.LIBRARY) activeCollection = null
                        currentTab = tab
                    }
                )
            }

            // Full-Screen Now Playing Sheet with 120Hz spring motion & predictive back gesture
            AnimatedVisibility(
                visible = showNowPlaying && currentSong != null,
                enter = slideInVertically(spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = nowPlayingBackProgress
                            scaleX = 1f - 0.08f * p
                            scaleY = 1f - 0.08f * p
                            translationY = size.height * 0.14f * p
                            alpha = 1f - 0.22f * p
                        }
                ) {
                currentSong?.let { song ->
                    NowPlayingSheet(
                        song = song,
                        playback = playback,
                        queueSongs = queueSongs,
                        lyrics = lyrics,
                        visualizerFrame = visualizerFrame,
                        visualizerStyle = settings.visualizerStyle,
                        audioOutputName = audioOutputName,
                        sleepRemainingMs = sleepRemainingMs,
                        sleepEndOfTrack = sleepEndOfTrack,
                        onClose = { showNowPlaying = false },
                        onPlayPause = { viewModel.playback.togglePlayPause() },
                        onPrevious = { viewModel.playback.previous() },
                        onNext = { viewModel.playback.next() },
                        onSeek = { viewModel.playback.seekTo(it) },
                        onToggleShuffle = { viewModel.playback.toggleShuffle() },
                        onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                        onToggleFavorite = { viewModel.toggleFavorite(song.id) },
                        onCycleSpeed = {
                            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                            val curIdx = speeds.indexOfFirst { kotlin.math.abs(it - playback.playbackSpeed) < 0.06f }
                            val nextSpeed = speeds[(curIdx + 1) % speeds.size]
                            viewModel.playback.setPlaybackSpeed(nextSpeed)
                            viewModel.updateSettings { it.copy(playbackSpeed = nextSpeed) }
                        },
                        onOpenEq = { showEqSheet = true },
                        onOpenSleepTimer = { showSleepDialog = true },
                        onOpenLyricsEditor = {
                            viewModel.refreshLyrics(song)
                            lyricsSong = song
                        },
                        onOpenOverflow = { menuSong = song },
                        onChangeVisualizerStyle = { st -> viewModel.updateSettings { it.copy(visualizerStyle = st) } },
                        onJumpToQueueIndex = { viewModel.playback.skipToQueueIndex(it) },
                        onRemoveQueueItem = { viewModel.playback.removeFromQueue(it) },
                        onMoveQueueItem = { from, to -> viewModel.playback.moveQueueItem(from, to) },
                        onClearUpcoming = { viewModel.playback.clearUpcomingQueue() },
                        onSaveQueueAsPlaylist = { showSaveQueueDialog = true },
                        onRetryPlayback = { viewModel.playback.retryCurrent() }
                    )
                }
                }
            }

            // Theme-matched borderless floating toast pill
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = if (showNowPlaying) 24.dp else if (hasMiniPlayer) 160.dp else 88.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
            ) { data ->
                val colors = LocalAuralColors.current
                val shape = RoundedCornerShape(16.dp)
                Surface(
                    shape = shape,
                    color = if (colors.isDark) colors.surfaceSubtle else colors.surfaceElevated,
                    contentColor = colors.textPrimary,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        data.visuals.actionLabel?.let { actionLabel ->
                            TextButton(
                                onClick = { data.performAction() },
                                colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(text = actionLabel)
                            }
                        }
                    }
                }
            }
        }

        // Modals & Bottom Sheets
        menuSong?.let { song ->
            SongOptionsSheet(
                song = song,
                onDismiss = { menuSong = null },
                onPlayNext = { viewModel.playback.playNextInQueue(song); viewModel.emitMessage("Queued next: ${song.title}") },
                onAddToQueue = { viewModel.playback.addToQueueEnd(listOf(song)); viewModel.emitMessage("Added to queue.") },
                onToggleFavorite = { viewModel.toggleFavorite(song.id) },
                onAddToPlaylist = { addToPlaylistSongs = listOf(song) },
                onEditMetadata = { metadataSong = song },
                onEditLyrics = { viewModel.refreshLyrics(song); lyricsSong = song },
                onShare = { viewModel.shareSongs(listOf(song)) },
                onSetRingtone = { viewModel.setRingtone(song) },
                onHideFolder = { viewModel.excludeFolder(song.folderPath, song.folderName) },
                onShowInfo = { infoSong = song }
            )
        }

        metadataSong?.let { song ->
            MetadataEditorDialog(
                song = song,
                onDismiss = { metadataSong = null },
                onSave = { t, a, al, g, y, art -> viewModel.saveMetadata(song, t, a, al, g, y, art) }
            )
        }

        lyricsSong?.let { song ->
            LyricsEditorDialog(
                song = song,
                initialText = if (lyrics?.songId == song.id) lyrics?.rawText.orEmpty() else "",
                onDismiss = { lyricsSong = null },
                onSave = { raw -> viewModel.saveLyrics(song, raw) }
            )
        }

        infoSong?.let { song ->
            SongInfoDialog(song = song, onDismiss = { infoSong = null })
        }

        addToPlaylistSongs?.let { items ->
            AddToPlaylistDialog(
                playlists = playlists,
                songCount = items.size,
                onDismiss = { addToPlaylistSongs = null },
                onSelectPlaylist = { pl -> viewModel.addSongsToPlaylist(pl.id, items.map { it.id }) },
                onCreateNew = { name -> viewModel.createPlaylist(name, initialSongs = items.map { it.id }) }
            )
        }

        if (showCreatePlaylist) {
            PlaylistEditorDialog(
                existing = null,
                onDismiss = { showCreatePlaylist = false },
                onConfirm = { name, desc, art -> viewModel.createPlaylist(name, desc, art) }
            )
        }

        editingPlaylist?.let { pl ->
            PlaylistEditorDialog(
                existing = pl,
                onDismiss = { editingPlaylist = null },
                onConfirm = { name, desc, art -> viewModel.updatePlaylist(pl, name, desc, art) }
            )
        }

        if (showEqSheet) {
            EqualizerSheet(
                eqState = eqState,
                customPresets = customPresets,
                normalizationEnabled = settings.volumeNormalization,
                onDismiss = { showEqSheet = false },
                onUpdateEq = viewModel::updateEq,
                onApplyPreset = viewModel::applyEqPreset,
                onSaveCustomPreset = viewModel::saveCustomEqPreset,
                onDeleteCustomPreset = viewModel::deleteCustomEqPreset,
                onToggleNormalization = { on -> viewModel.updateSettings { it.copy(volumeNormalization = on) } }
            )
        }

        if (showSleepDialog) {
            SleepTimerDialog(
                remainingMs = sleepRemainingMs,
                endOfTrack = sleepEndOfTrack,
                onDismiss = { showSleepDialog = false },
                onSelectMinutes = { viewModel.playback.setSleepTimerMinutes(it) },
                onEndOfTrack = { viewModel.playback.setSleepAtEndOfTrack() },
                onCancelTimer = { viewModel.playback.cancelSleepTimer() }
            )
        }

        if (showSaveQueueDialog) {
            var qName by remember { mutableStateOf("Queue Mix") }
            val colors = LocalAuralColors.current
            AlertDialog(
                onDismissRequest = { showSaveQueueDialog = false },
                containerColor = colors.surfaceCard,
                title = { Text("Save Queue as Playlist", color = colors.textPrimary) },
                text = {
                    OutlinedTextField(value = qName, onValueChange = { qName = it }, label = { Text("Playlist name") }, singleLine = true)
                },
                dismissButton = { TextButton(onClick = { showSaveQueueDialog = false }) { Text("Cancel", color = colors.textSecondary) } },
                confirmButton = {
                    Button(
                        enabled = qName.isNotBlank(),
                        onClick = { viewModel.saveQueueAsPlaylist(qName); showSaveQueueDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) { Text("Save") }
                }
            )
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty()
}
