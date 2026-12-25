package app.aural.music.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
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
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val isConnected: Boolean = false
)

class PlaybackController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, AuralMediaService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }.onSuccess { controller ->
                mediaController = controller
                controller.addListener(listener)
                syncFromPlayer(controller)
                startProgressLoop()
            }
        }, MoreExecutors.directExecutor())
    }

    fun disconnect() {
        progressJob?.cancel()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                mediaController?.let { p ->
                    if (p.isPlaying) {
                        _state.value = _state.value.copy(
                            positionMs = p.currentPosition.coerceAtLeast(0L),
                            durationMs = p.duration.coerceAtLeast(_state.value.durationMs)
                        )
                    }
                }
                delay(200L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val count = player.mediaItemCount
        val queue = (0 until count).mapNotNull { player.getMediaItemAt(it).mediaId.toLongOrNull() }
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        _state.value = PlaybackUiState(
            currentSongId = player.currentMediaItem?.mediaId?.toLongOrNull(),
            queueIds = queue,
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeat,
            playbackSpeed = player.playbackParameters.speed,
            isConnected = true
        )
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean? = null) {
        val p = mediaController ?: return
        if (songs.isEmpty()) return
        val items = songs.map { it.toMediaItem() }
        shuffle?.let { p.shuffleModeEnabled = it }
        p.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        p.prepare()
        p.play()
        syncFromPlayer(p)
    }

    fun playSongUri(uri: android.net.Uri, title: String) {
        val p = mediaController ?: return
        val item = MediaItem.Builder()
            .setMediaId("-1")
            .setUri(uri)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist("Local audio")
                    .build()
            )
            .build()
        p.setMediaItem(item)
        p.prepare()
        p.play()
    }

    fun togglePlayPause() {
        val p = mediaController ?: return
        if (p.isPlaying) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_IDLE && p.mediaItemCount > 0) p.prepare()
            p.play()
        }
    }

    fun next() {
        val p = mediaController ?: return
        if (p.hasNextMediaItem()) p.seekToNextMediaItem()
    }

    fun previous() {
        val p = mediaController ?: return
        if (p.currentPosition > 3_000L) p.seekTo(0L)
        else if (p.hasPreviousMediaItem()) p.seekToPreviousMediaItem()
        else p.seekTo(0L)
    }

    fun seekTo(positionMs: Long) {
        val p = mediaController ?: return
        p.seekTo(positionMs.coerceAtLeast(0L))
        _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val p = mediaController ?: return
        p.shuffleModeEnabled = !p.shuffleModeEnabled
        syncFromPlayer(p)
    }

    fun cycleRepeatMode(): RepeatModeOption {
        val p = mediaController ?: return RepeatModeOption.OFF
        val next = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        p.repeatMode = next
        syncFromPlayer(p)
        return when (next) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val p = mediaController ?: return
        val clamped = speed.coerceIn(0.5f, 2.0f)
        p.playbackParameters = PlaybackParameters(clamped)
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    fun playNextInQueue(song: Song) {
        val p = mediaController ?: return
        if (p.mediaItemCount == 0) {
            playQueue(listOf(song), 0)
            return
        }
        val insertAt = (p.currentMediaItemIndex + 1).coerceAtMost(p.mediaItemCount)
        p.addMediaItem(insertAt, song.toMediaItem())
        syncFromPlayer(p)
    }

    fun addToQueueEnd(songs: List<Song>) {
        val p = mediaController ?: return
        if (songs.isEmpty()) return
        if (p.mediaItemCount == 0) {
            playQueue(songs, 0)
            return
        }
        p.addMediaItems(songs.map { it.toMediaItem() })
        syncFromPlayer(p)
    }

    fun skipToQueueIndex(index: Int) {
        val p = mediaController ?: return
        if (index in 0 until p.mediaItemCount) {
            p.seekTo(index, 0L)
            p.prepare()
            p.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val p = mediaController ?: return
        if (index in 0 until p.mediaItemCount) {
            p.removeMediaItem(index)
            syncFromPlayer(p)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val p = mediaController ?: return
        if (fromIndex in 0 until p.mediaItemCount && toIndex in 0 until p.mediaItemCount && fromIndex != toIndex) {
            p.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(p)
        }
    }

    fun clearUpcomingQueue() {
        val p = mediaController ?: return
        val cur = p.currentMediaItemIndex
        if (cur >= 0 && cur + 1 < p.mediaItemCount) {
            p.removeMediaItems(cur + 1, p.mediaItemCount)
            syncFromPlayer(p)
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
