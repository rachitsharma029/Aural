package app.aural.music.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import app.aural.music.AuralApp
import app.aural.music.PendingPlayRequest
import app.aural.music.model.RepeatModeOption
import app.aural.music.model.Song
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentSongId: Long? = null,
    val queueIds: List<Long> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val isConnected: Boolean = false,
    val engineName: String = "ExoPlayer",
    val diagnostic: String? = null
)

class PlaybackController(private val context: Context) {

    private val appContainer = (context.applicationContext as AuralApp).container
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncNow()
        }
    }

    private fun activePlayer(): Player? {
        return appContainer.activeMediaService?.player ?: mediaController
    }

    fun connect() {
        if (controllerFuture != null) {
            startProgressLoop()
            return
        }
        runCatching {
            context.startService(Intent(context, AuralMediaService::class.java))
        }.onFailure { err ->
            appContainer.playbackDiagnostic.value = "Service start failed: ${err.message}"
        }
        val token = SessionToken(context, ComponentName(context, AuralMediaService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(listener)
                    syncNow()
                    startProgressLoop()
                }
                .onFailure { err ->
                    controllerFuture = null
                    mediaController = null
                    if (appContainer.activeMediaService == null) {
                        appContainer.playbackDiagnostic.value = "MediaController bind failed: ${err.message}"
                    }
                }
        }, MoreExecutors.directExecutor())
        startProgressLoop()
    }

    fun disconnect() {
        progressJob?.cancel()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                syncNow()
                delay(200L)
            }
        }
    }

    private fun syncNow() {
        val service = appContainer.activeMediaService
        if (service != null) {
            val snap = service.snapshotState()
            _state.value = PlaybackUiState(
                currentSongId = snap.currentSongId,
                queueIds = snap.queueIds,
                currentIndex = snap.currentIndex,
                isPlaying = snap.isPlaying,
                isBuffering = snap.isBuffering,
                positionMs = snap.positionMs,
                durationMs = snap.durationMs,
                shuffleEnabled = snap.shuffleEnabled,
                repeatMode = snap.repeatMode,
                playbackSpeed = snap.playbackSpeed,
                isConnected = true,
                engineName = snap.engineName,
                diagnostic = snap.diagnostic
            )
            return
        }

        val controller = mediaController ?: run {
            val diag = appContainer.playbackDiagnostic.value
            if (diag != _state.value.diagnostic) {
                _state.value = _state.value.copy(diagnostic = diag)
            }
            return
        }
        val count = controller.mediaItemCount
        val queue = (0 until count).mapNotNull { controller.getMediaItemAt(it).mediaId.toLongOrNull() }
        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        _state.value = PlaybackUiState(
            currentSongId = controller.currentMediaItem?.mediaId?.toLongOrNull(),
            queueIds = queue,
            currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0),
            isPlaying = controller.isPlaying,
            isBuffering = controller.playbackState == Player.STATE_BUFFERING && controller.playWhenReady,
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            durationMs = controller.duration.coerceAtLeast(0L),
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = repeat,
            playbackSpeed = controller.playbackParameters.speed,
            isConnected = true,
            engineName = appContainer.playbackEngineName.value,
            diagnostic = appContainer.playbackDiagnostic.value
        )
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, songs.lastIndex)
        val service = appContainer.activeMediaService
        if (service != null) {
            service.playSongsNow(songs, safeIdx, shuffle)
            syncNow()
            return
        }
        // Service not yet ready: queue request and start service immediately
        appContainer.pendingPlayRequest = PendingPlayRequest(songs, safeIdx, shuffle)
        appContainer.playbackDiagnostic.value = "Starting playback service…"
        _state.value = _state.value.copy(
            currentSongId = songs[safeIdx].id,
            queueIds = songs.map { it.id },
            currentIndex = safeIdx,
            durationMs = songs[safeIdx].durationMs,
            isPlaying = false,
            isBuffering = true,
            diagnostic = "Starting playback service…"
        )
        runCatching {
            context.startService(Intent(context, AuralMediaService::class.java))
        }.onFailure { err ->
            val msg = "Unable to start playback service: ${err.message}"
            appContainer.playbackDiagnostic.value = msg
            appContainer.playbackErrors.tryEmit(msg)
        }
        connect()
    }

    fun playSongUri(uri: android.net.Uri, title: String) {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.playUriNow(uri, title)
            syncNow()
            return
        }
        connect()
        val p = mediaController ?: return
        p.setMediaItem(
            androidx.media3.common.MediaItem.Builder()
                .setMediaId("-1")
                .setUri(uri)
                .setRequestMetadata(androidx.media3.common.MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist("Local audio")
                        .setIsPlayable(true)
                        .build()
                )
                .build()
        )
        p.prepare()
        p.playWhenReady = true
        p.play()
    }

    fun retryCurrent() {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.retryCurrentTrack()
            syncNow()
        } else {
            connect()
        }
    }

    fun togglePlayPause() {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.togglePlayPauseActive()
            syncNow()
            return
        }
        connect()
    }

    fun next() {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.nextActive()
            syncNow()
            return
        }
        val p = activePlayer() ?: return
        if (p.hasNextMediaItem()) p.seekToNextMediaItem()
        syncNow()
    }

    fun previous() {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.previousActive()
            syncNow()
            return
        }
        val p = activePlayer() ?: return
        if (p.currentPosition > 3_000L) p.seekTo(0L)
        else if (p.hasPreviousMediaItem()) p.seekToPreviousMediaItem()
        else p.seekTo(0L)
        syncNow()
    }

    fun seekTo(positionMs: Long) {
        val safe = positionMs.coerceAtLeast(0L)
        val service = appContainer.activeMediaService
        if (service != null) {
            service.seekToActive(safe)
            _state.value = _state.value.copy(positionMs = safe)
            return
        }
        val p = activePlayer() ?: return
        p.seekTo(safe)
        _state.value = _state.value.copy(positionMs = safe)
    }

    fun toggleShuffle() {
        val p = activePlayer() ?: return
        p.shuffleModeEnabled = !p.shuffleModeEnabled
        syncNow()
    }

    fun cycleRepeatMode(): RepeatModeOption {
        val p = activePlayer() ?: return RepeatModeOption.OFF
        val next = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        p.repeatMode = next
        syncNow()
        return when (next) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val service = appContainer.activeMediaService
        if (service != null) {
            service.setPlaybackSpeedActive(clamped)
            _state.value = _state.value.copy(playbackSpeed = clamped)
            return
        }
        val p = activePlayer() ?: return
        p.playbackParameters = PlaybackParameters(clamped)
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    fun playNextInQueue(song: Song) {
        val p = activePlayer() ?: run { playQueue(listOf(song), 0); return }
        if (p.mediaItemCount == 0) {
            playQueue(listOf(song), 0)
            return
        }
        val insertAt = (p.currentMediaItemIndex + 1).coerceAtMost(p.mediaItemCount)
        p.addMediaItem(insertAt, song.toMediaItem())
        syncNow()
    }

    fun addToQueueEnd(songs: List<Song>) {
        if (songs.isEmpty()) return
        val p = activePlayer() ?: run { playQueue(songs, 0); return }
        if (p.mediaItemCount == 0) {
            playQueue(songs, 0)
            return
        }
        p.addMediaItems(songs.map { it.toMediaItem() })
        syncNow()
    }

    fun skipToQueueIndex(index: Int) {
        val service = appContainer.activeMediaService
        if (service != null) {
            service.skipToQueueIndexActive(index)
            syncNow()
            return
        }
        val p = activePlayer() ?: return
        if (index in 0 until p.mediaItemCount) {
            p.seekTo(index, 0L)
            p.prepare()
            p.playWhenReady = true
            p.play()
            syncNow()
        }
    }

    fun removeFromQueue(index: Int) {
        val p = activePlayer() ?: return
        if (index in 0 until p.mediaItemCount) {
            p.removeMediaItem(index)
            syncNow()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val p = activePlayer() ?: return
        if (fromIndex in 0 until p.mediaItemCount && toIndex in 0 until p.mediaItemCount && fromIndex != toIndex) {
            p.moveMediaItem(fromIndex, toIndex)
            syncNow()
        }
    }

    fun clearUpcomingQueue() {
        val p = activePlayer() ?: return
        val cur = p.currentMediaItemIndex
        if (cur >= 0 && cur + 1 < p.mediaItemCount) {
            p.removeMediaItems(cur + 1, p.mediaItemCount)
            syncNow()
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        val p = mediaController ?: return
        p.sendCustomCommand(
            SessionCommand(AuralMediaService.CMD_SET_SLEEP_MINUTES, Bundle.EMPTY),
            bundleOf(AuralMediaService.ARG_MINUTES to minutes)
        )
    }

    fun setSleepAtEndOfTrack() {
        val p = mediaController ?: return
        p.sendCustomCommand(
            SessionCommand(AuralMediaService.CMD_SLEEP_END_TRACK, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }

    fun cancelSleepTimer() {
        val p = mediaController ?: return
        p.sendCustomCommand(
            SessionCommand(AuralMediaService.CMD_CANCEL_SLEEP, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }
}
