package app.aural.music.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.aural.music.AuralApp
import app.aural.music.data.AuralRepository
import app.aural.music.duplicates.DuplicateDetector
import app.aural.music.model.AlbumGroup
import app.aural.music.model.ArtistGroup
import app.aural.music.model.DuplicateGroup
import app.aural.music.model.EqPreset
import app.aural.music.model.EqState
import app.aural.music.model.FolderGroup
import app.aural.music.model.GenreGroup
import app.aural.music.model.LibraryStats
import app.aural.music.model.LyricsData
import app.aural.music.model.PlayHistoryEntry
import app.aural.music.model.Playlist
import app.aural.music.model.Song
import app.aural.music.model.SortDirection
import app.aural.music.model.SortOption
import app.aural.music.model.UserSettings
import app.aural.music.playback.PlaybackController
import app.aural.music.playback.PlaybackUiState
import app.aural.music.playback.VisualizerFrame
import app.aural.music.BuildConfig
import app.aural.music.model.AppIconStyle
import app.aural.music.util.AndroidActions
import app.aural.music.util.AppIconManager
import app.aural.music.util.ArtworkColors
import app.aural.music.util.ArtworkUtils
import app.aural.music.util.Formatters
import app.aural.music.util.UpdateCheckResult
import app.aural.music.util.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as AuralApp).container
    private val repo = container.repository
    private val prefs = container.preferences
    val playback = PlaybackController(app)

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, UserSettings()
    )

    val eqState: StateFlow<EqState> = combine(
        prefs.eqStateFlow,
        container.activeEqCapabilities
    ) { saved, caps ->
        saved.copy(
            hwEqSupported = caps.hwEqSupported,
            hwEqBandCount = caps.hwEqBandCount,
            hwMinLevelMb = caps.hwMinLevelMb,
            hwMaxLevelMb = caps.hwMaxLevelMb,
            tenBandSupported = caps.tenBandSupported,
            bassSupported = caps.bassSupported,
            virtualizerSupported = caps.virtualizerSupported
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EqState())

    val customEqPresets: StateFlow<List<EqPreset>> = repo.customEqPresetsFlow.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )

    val allSongs: StateFlow<List<Song>> = combine(
        repo.songsFlow,
        settings
    ) { songs, s ->
        AuralRepository.sortSongs(songs, s.sortOption, s.sortDirection)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderGroup>> = repo.allFoldersFlow.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )

    val playlists: StateFlow<List<Playlist>> = repo.playlistsFlow.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )

    val history: StateFlow<List<PlayHistoryEntry>> = repo.historyFlow.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )

    val albums: StateFlow<List<AlbumGroup>> = combine(repo.songsFlow) { (songs) ->
        repo.albumsOf(songs)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val artists: StateFlow<List<ArtistGroup>> = combine(repo.songsFlow) { (songs) ->
        repo.artistsOf(songs)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val genres: StateFlow<List<GenreGroup>> = combine(repo.songsFlow) { (songs) ->
        repo.genresOf(songs)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val stats: StateFlow<LibraryStats> = combine(repo.songsFlow, playlists) { songs, pls ->
        repo.statsOf(songs, pls.size)
    }.stateIn(viewModelScope, SharingStarted.Lazily, LibraryStats())

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val visualizerFrame: StateFlow<VisualizerFrame> = container.visualizer.frame
    val sleepRemainingMs: StateFlow<Long> = container.sleepTimerRemainingMs
    val sleepEndOfTrack: StateFlow<Boolean> = container.sleepAtEndOfTrack

    val currentSong: StateFlow<Song?> = combine(allSongs, playback.state) { songs, ps ->
        val id = ps.currentSongId ?: return@combine null
        songs.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val queueSongs: StateFlow<List<Song>> = combine(allSongs, playback.state) { songs, ps ->
        val byId = songs.associateBy { it.id }
        ps.queueIds.mapNotNull { byId[it] }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _artworkColors = MutableStateFlow(ArtworkUtils.DefaultColors)
    val artworkColors: StateFlow<ArtworkColors> = _artworkColors.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanStatus = MutableStateFlow<String?>(null)
    val scanStatus: StateFlow<String?> = _scanStatus.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val _lyrics = MutableStateFlow<LyricsData?>(null)
    val lyrics: StateFlow<LyricsData?> = _lyrics.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _isDetectingDuplicates = MutableStateFlow(false)
    val isDetectingDuplicates: StateFlow<Boolean> = _isDetectingDuplicates.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateResult: StateFlow<UpdateCheckResult?> = _updateResult.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _audioOutputName = MutableStateFlow(Formatters.getActiveAudioOutputName(app))
    val audioOutputName: StateFlow<String> = _audioOutputName.asStateFlow()

    private var lastArtworkExtractedUri: String? = null
    private var lastLyricsSongId: Long = -1L

    init {
        playback.connect()

        // Extract dynamic palette colors + load lyrics whenever current song changes
        viewModelScope.launch {
            currentSong.collect { song ->
                val artUri = song?.displayArtworkUri
                if (artUri != lastArtworkExtractedUri) {
                    lastArtworkExtractedUri = artUri
                    _artworkColors.value = ArtworkUtils.extractColors(getApplication(), artUri)
                }
                if (song != null && song.id != lastLyricsSongId) {
                    lastLyricsSongId = song.id
                    _lyrics.value = container.metadataEngine.loadLyricsForSong(song)
                }
                _audioOutputName.value = Formatters.getActiveAudioOutputName(getApplication())
            }
        }

        viewModelScope.launch {
            container.playbackErrors.collect { msg ->
                _toastMessages.tryEmit(msg)
            }
        }
    }

    override fun onCleared() {
        playback.disconnect()
        super.onCleared()
    }

    fun scanLibrary(silent: Boolean = false) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            val result = container.scanner.scanDeviceMusic(settings.value.minDurationSeconds)
            _isScanning.value = false
            _scanError.value = result.errorMessage
            val msg = result.errorMessage ?: "Indexed ${result.scannedCount} tracks in ${result.elapsedMs}ms"
            _scanStatus.value = msg
            if (result.errorMessage != null) _toastMessages.tryEmit(result.errorMessage)
        }
    }

    fun updateProfileName(name: String) {
        updateSettings { it.copy(profileName = name.trim().ifBlank { "Listener" }) }
        _toastMessages.tryEmit("Profile name updated.")
    }

    fun updateProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyImageToInternal(uri, "profile_avatar_${System.currentTimeMillis()}.jpg")
            if (savedPath != null) {
                updateSettings { it.copy(profileAvatarPath = savedPath) }
                _toastMessages.tryEmit("Profile photo updated.")
            } else {
                _toastMessages.tryEmit("Could not read selected image.")
            }
        }
    }

    fun refreshAudioOutput() {
        _audioOutputName.value = Formatters.getActiveAudioOutputName(getApplication())
    }

    fun playFromSearchQuery(query: String) {
        val trimmed = query.trim().lowercase()
        val songs = allSongs.value
        if (songs.isEmpty()) return
        val matched = if (trimmed.isEmpty()) songs else songs.filter {
            it.title.lowercase().contains(trimmed) ||
                it.artist.lowercase().contains(trimmed) ||
                it.album.lowercase().contains(trimmed) ||
                it.genre.lowercase().contains(trimmed)
        }
        if (matched.isNotEmpty()) {
            playback.playQueue(matched, 0, shuffle = trimmed.isEmpty())
        } else {
            _toastMessages.tryEmit("No tracks matching \"$query\".")
        }
    }

    fun refreshLyrics(song: Song) {
        viewModelScope.launch {
            _lyrics.value = container.metadataEngine.loadLyricsForSong(song)
        }
    }

    fun saveLyrics(song: Song, rawText: String) {
        viewModelScope.launch {
            val res = container.metadataEngine.saveLyrics(song, rawText)
            _lyrics.value = container.metadataEngine.loadLyricsForSong(song)
            _toastMessages.tryEmit(res.message)
        }
    }

    fun saveMetadata(
        song: Song,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        newArtworkUri: Uri?
    ) {
        viewModelScope.launch {
            val res = container.metadataEngine.saveMetadata(song, title, artist, album, genre, year, newArtworkUri)
            _toastMessages.tryEmit(res.message)
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            repo.toggleFavorite(songId)
            app.aural.music.widget.AuralWidgetActions.refreshFromCache(getApplication())
        }
    }

    fun setFavorites(songIds: List<Long>, favorite: Boolean) {
        viewModelScope.launch {
            songIds.forEach { repo.setFavorite(it, favorite) }
            app.aural.music.widget.AuralWidgetActions.refreshFromCache(getApplication())
            _toastMessages.tryEmit(
                if (favorite) "Added ${songIds.size} tracks to Favorites." else "Removed ${songIds.size} tracks from Favorites."
            )
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { prefs.updateSettings(transform) }
    }

    fun setAppIconStyle(style: AppIconStyle) {
        if (settings.value.appIconStyle == style) return
        updateSettings { it.copy(appIconStyle = style) }
        AppIconManager.applyIcon(getApplication(), style)
        _toastMessages.tryEmit("App icon set to ${style.label}. Home screen may take a moment to refresh.")
    }

    fun setSort(option: SortOption, direction: SortDirection) {
        updateSettings { it.copy(sortOption = option, sortDirection = direction) }
    }

    fun updateEq(transform: (EqState) -> EqState) {
        viewModelScope.launch { prefs.updateEq(transform) }
    }

    fun applyEqPreset(preset: EqPreset) {
        updateEq { it.copy(enabled = true, activePresetId = preset.id, bandLevelsMb = preset.bandsMb) }
    }

    fun saveCustomEqPreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val saved = repo.saveCustomEqPreset(name, eqState.value.bandLevelsMb)
            updateEq { it.copy(activePresetId = saved.id) }
            _toastMessages.tryEmit("Saved preset \"${saved.name}\".")
        }
    }

    fun deleteCustomEqPreset(id: String) {
        viewModelScope.launch {
            repo.deleteCustomEqPreset(id)
            if (eqState.value.activePresetId == id) {
                updateEq { it.copy(activePresetId = "flat") }
            }
        }
    }

    fun createPlaylist(name: String, description: String = "", artworkUri: Uri? = null, initialSongs: List<Long> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val artPath = artworkUri?.let { copyImageToInternal(it, "pl_${System.currentTimeMillis()}.jpg") }
            repo.createPlaylist(name, description, artPath, initialSongs)
            _toastMessages.tryEmit("Created playlist \"$name\".")
        }
    }

    fun updatePlaylist(playlist: Playlist, name: String, description: String, artworkUri: Uri?) {
        viewModelScope.launch {
            val artPath = if (artworkUri != null) {
                copyImageToInternal(artworkUri, "pl_${playlist.id}_${System.currentTimeMillis()}.jpg")
            } else playlist.artworkPath
            repo.updatePlaylist(playlist.id, name, description, artPath)
            _toastMessages.tryEmit("Updated playlist \"$name\".")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(id)
            _toastMessages.tryEmit("Playlist deleted.")
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch {
            repo.addSongsToPlaylist(playlistId, songIds)
            _toastMessages.tryEmit("Added ${songIds.size} track(s) to playlist.")
        }
    }

    fun removeSongFromPlaylist(playlist: Playlist, songId: Long) {
        viewModelScope.launch {
            val updated = playlist.songs.map { it.id }.filter { it != songId }
            repo.replacePlaylistSongs(playlist.id, updated)
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val ids = queueSongs.value.map { it.id }
        if (ids.isEmpty()) return
        createPlaylist(name.ifBlank { "Queue Playlist" }, initialSongs = ids)
    }

    fun excludeFolder(path: String, name: String) {
        viewModelScope.launch {
            repo.excludeFolder(path, name)
            _toastMessages.tryEmit("Hidden folder \"$name\".")
        }
    }

    fun includeFolder(path: String, name: String) {
        viewModelScope.launch {
            repo.includeFolder(path)
            _toastMessages.tryEmit("Restored folder \"$name\".")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            _toastMessages.tryEmit("Playback history cleared.")
        }
    }

    fun detectDuplicates() {
        viewModelScope.launch {
            _isDetectingDuplicates.value = true
            val found = withContext(Dispatchers.IO) {
                DuplicateDetector.detect(allSongs.value, computeHashes = true)
            }
            _duplicates.value = found
            _isDetectingDuplicates.value = false
            _toastMessages.tryEmit(
                if (found.isEmpty()) "No duplicate files found."
                else "Found ${found.size} duplicate group(s)."
            )
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = container.backupManager.exportBackupToUri(uri)
            _toastMessages.tryEmit(res.getOrElse { it.message ?: "Backup export failed." })
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = container.backupManager.importBackupFromUri(uri)
            _toastMessages.tryEmit(res.getOrElse { it.message ?: "Backup restore failed." })
        }
    }

    fun exportPlaylistM3u(playlist: Playlist, uri: Uri) {
        viewModelScope.launch {
            val res = container.backupManager.exportPlaylistM3u(playlist, uri)
            _toastMessages.tryEmit(res.getOrElse { it.message ?: "M3U export failed." })
        }
    }

    fun importPlaylistM3u(uri: Uri, name: String) {
        viewModelScope.launch {
            val res = container.backupManager.importPlaylistM3u(uri, name, allSongs.value)
            _toastMessages.tryEmit(res.getOrElse { it.message ?: "M3U import failed." })
        }
    }

    fun shareSongs(songs: List<Song>) {
        AndroidActions.shareSongs(getApplication(), songs).onFailure {
            _toastMessages.tryEmit(it.message ?: "Unable to share audio file.")
        }
    }

    fun setRingtone(song: Song) {
        AndroidActions.setAsRingtone(getApplication(), song)
            .onSuccess { _toastMessages.tryEmit(it) }
            .onFailure { _toastMessages.tryEmit(it.message ?: "Failed to set ringtone.") }
    }

    fun emitMessage(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun checkForUpdates() {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateResult.value = null
            _updateResult.value = UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            _isCheckingUpdate.value = false
        }
    }

    fun dismissUpdateDialog() {
        _updateResult.value = null
        _isCheckingUpdate.value = false
    }

    fun openExternalUrl(url: String) {
        AndroidActions.openUrl(getApplication(), url).onFailure {
            _toastMessages.tryEmit("No app found to open link.")
        }
    }

    fun attachVisualizerIfNeeded(active: Boolean) {
        container.visualizer.attach(container.audioSessionId.value, active && playbackState.value.isPlaying)
    }

    private suspend fun copyImageToInternal(uri: Uri, fileName: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null
            val dir = File(getApplication<Application>().filesDir, "playlist_artwork").apply { mkdirs() }
            val out = File(dir, fileName)
            FileOutputStream(out).use { it.write(bytes) }
            out.absolutePath
        }.getOrNull()
    }
}
