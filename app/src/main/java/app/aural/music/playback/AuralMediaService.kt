package app.aural.music.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import app.aural.music.AuralApp
import app.aural.music.MainActivity
import app.aural.music.R
import app.aural.music.data.prefs.SavedPlaybackState
import app.aural.music.model.RepeatModeOption
import app.aural.music.model.Song
import app.aural.music.widget.AuralWidgetActions
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
class AuralMediaService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaLibrarySession: MediaLibrarySession? = null

    private var tickerJob: Job? = null
    private var fadeInJob: Job? = null
    private var sleepEndTimeMs: Long = 0L
    private var lastSavedAtMs: Long = 0L

    private var currentSongIdForCount: Long = -1L
    private var accumulatedPlayMs: Long = 0L
    private var countedCurrentTrack: Boolean = false
    private var currentCrossfadeSeconds: Int = 0
    private var currentSkipCorrupted: Boolean = true
    private var currentNormalizeEnabled: Boolean = false
    private var currentPauseOnDisconnect: Boolean = true
    private var activeReplayGainDb: Float? = null

    private val container get() = (application as AuralApp).container

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Tuned buffer for low RAM and snappy offline local playback
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 30_000, 1_500, 3_000)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setLoadControl(loadControl)
            .build()

        player.addListener(playerListener)

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_now_playing", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setSessionActivity(sessionActivityIntent)
            .build()

        observePreferences()
        startTicker()
        restorePlaybackStateIfEnabled()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AuralWidgetActions.ACTION_WIDGET_CMD) {
            promoteTemporarilyForWidgetCommand()
            when (intent.getStringExtra(AuralWidgetActions.EXTRA_CMD)) {
                AuralWidgetActions.CMD_PLAY_PAUSE -> {
                    if (player.isPlaying) {
                        player.pause()
                    } else if (player.mediaItemCount > 0) {
                        if (player.playbackState == Player.STATE_IDLE) {
                            player.prepare()
                        }
                        player.play()
                    } else {
                        stopForegroundCompat()
                    }
                }
                AuralWidgetActions.CMD_NEXT -> if (player.hasNextMediaItem()) player.seekToNextMediaItem()
                AuralWidgetActions.CMD_PREV -> {
                    if (player.currentPosition > 3_000L) player.seekTo(0L)
                    else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
                }
                AuralWidgetActions.CMD_TOGGLE_FAV -> {
                    val sid = currentSongId()
                    if (sid > 0L) {
                        serviceScope.launch(Dispatchers.IO) {
                            container.repository.toggleFavorite(sid)
                            pushWidgetUpdate()
                        }
                    }
                }
                AuralWidgetActions.CMD_PLAY_SONG -> {
                    val targetId = intent.getLongExtra(AuralWidgetActions.EXTRA_SONG_ID, -1L)
                    if (targetId > 0L) {
                        serviceScope.launch {
                            val song = withContext(Dispatchers.IO) { container.repository.getSongOnce(targetId) }
                            if (song != null) {
                                player.setMediaItem(song.toMediaItem())
                                player.prepare()
                                player.play()
                                pushWidgetUpdate()
                            }
                        }
                    }
                }
            }
            pushWidgetUpdate()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                PLAYBACK_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun promoteTemporarilyForWidgetCommand() {
        runCatching {
            val title = player.currentMediaItem?.mediaMetadata?.title?.toString()
                ?: getString(R.string.app_name)
            val notification = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_widget_play)
                .setContentTitle(title)
                .setContentText(getString(R.string.widget_tap_open))
                .setSilent(true)
                .setOngoing(player.isPlaying)
                .build()
            startForeground(WIDGET_FG_NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistPlaybackState()
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistPlaybackState()
        tickerJob?.cancel()
        fadeInJob?.cancel()
        container.visualizer.release()
        container.audioEffects.release()
        mediaLibrarySession?.release()
        mediaLibrarySession = null
        player.removeListener(playerListener)
        player.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observePreferences() {
        serviceScope.launch {
            container.preferences.settingsFlow.collect { settings ->
                currentCrossfadeSeconds = settings.crossfadeSeconds
                currentSkipCorrupted = settings.skipCorruptedTracks
                currentNormalizeEnabled = settings.volumeNormalization
                currentPauseOnDisconnect = settings.pauseOnDisconnect
                player.setHandleAudioBecomingNoisy(settings.pauseOnDisconnect)
                if ((player.playbackParameters.speed - settings.playbackSpeed).let { it < -0.01f || it > 0.01f }) {
                    player.playbackParameters = PlaybackParameters(settings.playbackSpeed.coerceIn(0.5f, 2.0f))
                }
                applyAudioEffects()
            }
        }
        serviceScope.launch {
            container.preferences.eqStateFlow.collect { eq ->
                container.audioEffects.applyState(eq, currentNormalizeEnabled, activeReplayGainDb)
                container.activeEqCapabilities.value = container.audioEffects.lastState
            }
        }
    }

    private fun applyAudioEffects() {
        val sid = player.audioSessionId
        if (sid > 0) {
            container.audioSessionId.value = sid
            serviceScope.launch {
                val eq = container.preferences.getEqStateOnce()
                container.audioEffects.attachToSession(sid, eq, currentNormalizeEnabled, activeReplayGainDb)
                container.activeEqCapabilities.value = container.audioEffects.lastState
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(250L)
                val isPlaying = player.isPlaying
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.coerceAtLeast(0L)

                // Play count tracking
                val songId = currentSongId()
                if (songId != currentSongIdForCount) {
                    currentSongIdForCount = songId
                    accumulatedPlayMs = 0L
                    countedCurrentTrack = false
                }
                if (isPlaying && songId > 0L && !countedCurrentTrack) {
                    accumulatedPlayMs += 250L
                    val threshold = if (dur in 1..60_000L) dur / 2 else 30_000L
                    if (accumulatedPlayMs >= threshold) {
                        countedCurrentTrack = true
                        launch(Dispatchers.IO) { container.repository.recordPlay(songId) }
                    }
                }

                // Sleep timer countdown & gentle fade-out in final 10s
                val now = System.currentTimeMillis()
                var effectiveVolume = 1f
                if (sleepEndTimeMs > 0L) {
                    val remaining = (sleepEndTimeMs - now).coerceAtLeast(0L)
                    container.sleepTimerRemainingMs.value = remaining
                    if (remaining == 0L) {
                        sleepEndTimeMs = 0L
                        player.pause()
                        effectiveVolume = 1f
                    } else if (remaining <= 10_000L && isPlaying) {
                        effectiveVolume = (remaining / 10_000f).coerceIn(0.05f, 1f)
                    }
                }

                // Crossfade tail volume ramp
                if (isPlaying && currentCrossfadeSeconds > 0 && dur > currentCrossfadeSeconds * 2_000L) {
                    val timeLeft = (dur - pos).coerceAtLeast(0L)
                    val fadeWindowMs = currentCrossfadeSeconds * 1_000L
                    if (timeLeft in 1..fadeWindowMs && player.hasNextMediaItem()) {
                        val frac = (timeLeft.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                        val curve = sin(frac * Math.PI / 2.0).toFloat()
                        effectiveVolume = minOf(effectiveVolume, curve.coerceIn(0.03f, 1f))
                    }
                }

                if (fadeInJob?.isActive != true) {
                    player.volume = effectiveVolume
                }

                // Periodic playback recovery snapshot every 5s
                if (now - lastSavedAtMs > 5_000L && player.mediaItemCount > 0) {
                    persistPlaybackState()
                    lastSavedAtMs = now
                }
            }
        }
    }

    private fun triggerFadeInIfCrossfading() {
        if (currentCrossfadeSeconds <= 0) {
            player.volume = 1f
            return
        }
        fadeInJob?.cancel()
        fadeInJob = serviceScope.launch {
            val steps = 16
            val stepDelay = (currentCrossfadeSeconds * 450L / steps).coerceIn(30L, 180L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                val curve = (1f - cos(frac * Math.PI / 2.0).toFloat()).coerceIn(0.05f, 1f)
                player.volume = curve
                delay(stepDelay)
            }
            player.volume = 1f
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            applyAudioEffects()
            container.visualizer.attach(audioSessionId, player.isPlaying)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                applyAudioEffects()
                container.visualizer.attach(player.audioSessionId, true)
            } else {
                container.visualizer.release()
                persistPlaybackState()
            }
            pushWidgetUpdate()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (container.sleepAtEndOfTrack.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                container.sleepAtEndOfTrack.value = false
                player.pause()
            }
            val songId = currentSongId()
            if (songId > 0L) {
                serviceScope.launch {
                    val song = withContext(Dispatchers.IO) { container.repository.getSongOnce(songId) }
                    activeReplayGainDb = if (song != null && currentNormalizeEnabled) {
                        withContext(Dispatchers.IO) {
                            val (track, album) = container.metadataEngine.extractReplayGainIfNeeded(song)
                            track ?: album
                        }
                    } else null
                    applyAudioEffects()
                }
            }
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                triggerFadeInIfCrossfading()
            }
            pushWidgetUpdate()
            persistPlaybackState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && container.sleepAtEndOfTrack.value) {
                container.sleepAtEndOfTrack.value = false
            }
            pushWidgetUpdate()
        }

        override fun onPlayerError(error: PlaybackException) {
            val title = player.currentMediaItem?.mediaMetadata?.title?.toString() ?: "audio file"
            container.playbackErrors.tryEmit("Unable to play \"$title\" (${error.errorCodeName})")
            if (currentSkipCorrupted && player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }
    }

    private fun currentSongId(): Long {
        return player.currentMediaItem?.mediaId?.toLongOrNull() ?: -1L
    }

    private fun pushWidgetUpdate() {
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val songId = currentSongId()
        val isPlaying = player.isPlaying
        serviceScope.launch(Dispatchers.IO) {
            val isFav = if (songId > 0L) {
                runCatching { container.repository.getSongOnce(songId)?.isFavorite ?: false }.getOrDefault(false)
            } else false
            AuralWidgetActions.saveAndPushState(
                context = this@AuralMediaService,
                songId = songId,
                title = meta?.title?.toString().orEmpty(),
                artist = meta?.artist?.toString().orEmpty(),
                artworkUri = meta?.artworkUri?.toString(),
                isPlaying = isPlaying,
                isFavorite = isFav
            )
        }
    }

    private fun persistPlaybackState() {
        val count = player.mediaItemCount
        if (count == 0) return
        val ids = (0 until minOf(count, 500)).mapNotNull { i ->
            player.getMediaItemAt(i).mediaId.toLongOrNull()
        }
        val state = SavedPlaybackState(
            queueIds = ids,
            currentIndex = player.currentMediaItemIndex.coerceIn(0, (ids.size - 1).coerceAtLeast(0)),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                else -> RepeatModeOption.OFF
            }
        )
        serviceScope.launch(Dispatchers.IO) {
            container.preferences.savePlaybackState(state)
        }
    }

    private fun restorePlaybackStateIfEnabled() {
        serviceScope.launch {
            val settings = container.preferences.getSettingsOnce()
            if (!settings.resumeLastOnLaunch) return@launch
            val saved = container.preferences.getSavedPlaybackState()
            if (saved.queueIds.isEmpty()) return@launch
            val library = withContext(Dispatchers.IO) {
                container.repository.songsFlow.first()
            }
            val byId = library.associateBy { it.id }
            val items = saved.queueIds.mapNotNull { byId[it]?.toMediaItem() }
            if (items.isEmpty()) return@launch
            val safeIndex = saved.currentIndex.coerceIn(0, items.lastIndex)
            player.shuffleModeEnabled = saved.shuffleEnabled
            player.repeatMode = when (saved.repeatMode) {
                RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
                RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
                RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            }
            player.setMediaItems(items, safeIndex, saved.positionMs.coerceAtLeast(0L))
            player.prepare()
            player.playWhenReady = false
            pushWidgetUpdate()
        }
    }

    private val libraryCallback = object : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                .add(SessionCommand(CMD_SET_SLEEP_MINUTES, Bundle.EMPTY))
                .add(SessionCommand(CMD_SLEEP_END_TRACK, Bundle.EMPTY))
                .add(SessionCommand(CMD_CANCEL_SLEEP, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                CMD_SET_SLEEP_MINUTES -> {
                    val minutes = args.getInt(ARG_MINUTES, 0)
                    container.sleepAtEndOfTrack.value = false
                    sleepEndTimeMs = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
                    container.sleepTimerRemainingMs.value = if (minutes > 0) minutes * 60_000L else 0L
                }
                CMD_SLEEP_END_TRACK -> {
                    sleepEndTimeMs = 0L
                    container.sleepTimerRemainingMs.value = 0L
                    container.sleepAtEndOfTrack.value = true
                }
                CMD_CANCEL_SLEEP -> {
                    sleepEndTimeMs = 0L
                    container.sleepTimerRemainingMs.value = 0L
                    container.sleepAtEndOfTrack.value = false
                    player.volume = 1f
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(NODE_ROOT)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("Aural")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch {
                val songs = withContext(Dispatchers.IO) { container.repository.songsFlow.first() }
                val playlists = withContext(Dispatchers.IO) { container.repository.playlistsFlow.first() }
                val items: List<MediaItem> = when (parentId) {
                    NODE_ROOT -> listOf(
                        folderNode(NODE_RECENT, "Recently Played"),
                        folderNode(NODE_FAVORITES, "Favorites"),
                        folderNode(NODE_ALL_SONGS, "All Songs"),
                        folderNode(NODE_ALBUMS, "Albums"),
                        folderNode(NODE_PLAYLISTS, "Playlists")
                    )
                    NODE_RECENT -> songs.filter { it.lastPlayedMs > 0L }
                        .sortedByDescending { it.lastPlayedMs }.take(50).map { it.toMediaItem() }
                    NODE_FAVORITES -> songs.filter { it.isFavorite }.map { it.toMediaItem() }
                    NODE_ALL_SONGS -> songs.take(200).map { it.toMediaItem() }
                    NODE_ALBUMS -> container.repository.albumsOf(songs).map {
                        folderNode("album:${it.title}||${it.artist}", "${it.title} — ${it.artist}")
                    }
                    NODE_PLAYLISTS -> playlists.map {
                        folderNode("playlist:${it.id}", "${it.name} (${it.songCount})")
                    }
                    else -> when {
                        parentId.startsWith("album:") -> {
                            val parts = parentId.removePrefix("album:").split("||")
                            val title = parts.getOrNull(0).orEmpty()
                            val artist = parts.getOrNull(1).orEmpty()
                            songs.filter { it.album == title && it.artist == artist }.map { it.toMediaItem() }
                        }
                        parentId.startsWith("playlist:") -> {
                            val id = parentId.removePrefix("playlist:").toLongOrNull()
                            playlists.firstOrNull { it.id == id }?.songs?.map { it.toMediaItem() }.orEmpty()
                        }
                        else -> emptyList()
                    }
                }
                future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
            }
            return future
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<MutableList<MediaItem>>()
            serviceScope.launch {
                val songsById = withContext(Dispatchers.IO) {
                    container.repository.songsFlow.first().associateBy { it.id }
                }
                val resolved = mediaItems.mapNotNull { item ->
                    if (item.localConfiguration != null) item
                    else item.mediaId.toLongOrNull()?.let { id -> songsById[id]?.toMediaItem() }
                }.toMutableList()
                future.set(resolved)
            }
            return future
        }

        private fun folderNode(id: String, title: String): MediaItem {
            return MediaItem.Builder()
                .setMediaId(id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .build()
                )
                .build()
        }
    }

    companion object {
        const val CMD_SET_SLEEP_MINUTES = "app.aural.music.SET_SLEEP_MINUTES"
        const val CMD_SLEEP_END_TRACK = "app.aural.music.SLEEP_END_TRACK"
        const val CMD_CANCEL_SLEEP = "app.aural.music.CANCEL_SLEEP"
        const val ARG_MINUTES = "minutes"
        private const val PLAYBACK_CHANNEL_ID = "aural_playback"
        private const val WIDGET_FG_NOTIFICATION_ID = 1001

        private const val NODE_ROOT = "aural_root"
        private const val NODE_RECENT = "aural_recent"
        private const val NODE_FAVORITES = "aural_favorites"
        private const val NODE_ALL_SONGS = "aural_all"
        private const val NODE_ALBUMS = "aural_albums"
        private const val NODE_PLAYLISTS = "aural_playlists"
    }
}

fun Song.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setGenre(genre)
        .setRecordingYear(year.takeIf { it > 0 })
        .setArtworkUri(displayArtworkUri?.let(Uri::parse))
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
        .setExtras(
            bundleOf(
                "durationMs" to durationMs,
                "format" to format,
                "bitrateKbps" to bitrateKbps,
                "filePath" to filePath
            )
        )
        .build()

    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(Uri.parse(contentUri))
        .setMimeType(mimeType.takeIf { it.startsWith("audio/") })
        .setMediaMetadata(metadata)
        .build()
}
