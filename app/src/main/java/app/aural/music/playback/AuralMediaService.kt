package app.aural.music.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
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
import java.io.File
import java.io.FileInputStream
import kotlin.math.cos
import kotlin.math.sin

data class ServicePlaybackSnapshot(
    val currentSongId: Long?,
    val queueIds: List<Long>,
    val currentIndex: Int,
    val isPlaying: Boolean,
    val isBuffering: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: RepeatModeOption,
    val playbackSpeed: Float,
    val engineName: String,
    val diagnostic: String?
)

@OptIn(UnstableApi::class)
class AuralMediaService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var player: ExoPlayer
        private set
    private var mediaLibrarySession: MediaLibrarySession? = null

    // Direct AudioFocus management so OEM AUDIOFOCUS_REQUEST_FAILED never silently locks playback at 0:00
    private val audioManager by lazy { getSystemService(AudioManager::class.java) }
    private var audioFocusRequest: AudioFocusRequest? = null
    private var pausedByTransientFocusLoss: Boolean = false
    private var pausedByPermanentFocusLoss: Boolean = false
    private var currentVolume: Float = 1f

    // Native Stagefright MediaPlayer fallback engine (used automatically if ExoPlayer fails or stalls)
    private var fallbackPlayer: MediaPlayer? = null
    private var fallbackPrepared: Boolean = false
    private var fallbackPlaying: Boolean = false
    private var fallbackBuffering: Boolean = false
    private var fallbackDurationMs: Long = 0L
    private var fallbackPositionMs: Long = 0L
    private var fallbackSpeed: Float = 1.0f
    private var fallbackQueueSongs: List<Song> = emptyList()
    private var fallbackCurrentIndex: Int = 0
    private var fallbackUriOnly: Uri? = null
    private var fallbackUriTitle: String = ""
    @Volatile var isUsingFallback: Boolean = false
        private set

    private var activeQueueSongs: List<Song> = emptyList()
    private var activeQueueIndex: Int = 0
    private var sourceStage: PlaybackSourceStage = PlaybackSourceStage.PRIMARY_URI
    private var sourceStageSongId: Long = -1L
    private var stallAccumMs: Long = 0L
    private var lastStallSongId: Long = -1L
    private var fallbackTriedForSongId: Long = -1L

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
    @Volatile private var hasExplicitPlaybackRequest: Boolean = false

    private val container get() = (application as AuralApp).container

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByPermanentFocusLoss = true
                pausedByTransientFocusLoss = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (isCurrentlyPlaying()) {
                    pausedByTransientFocusLoss = true
                    pauseInternal()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                setActiveVolume(0.25f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                pausedByPermanentFocusLoss = false
                setActiveVolume(currentVolume)
                if (pausedByTransientFocusLoss) {
                    pausedByTransientFocusLoss = false
                    resumeInternal()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Explicit extractors with CBR seeking + software decoder fallback for local files
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        val dataSourceFactory = DefaultDataSource.Factory(this)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)

        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 30_000, 250, 500)
            .build()

        // handleAudioFocus = false: managed manually below so AUDIOFOCUS_REQUEST_FAILED never blocks playback
        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ false)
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

        mediaLibrarySession = runCatching {
            MediaLibrarySession.Builder(this, player, libraryCallback)
                .setSessionActivity(sessionActivityIntent)
                .build()
        }.onFailure { err ->
            container.playbackDiagnostic.value = "MediaSession init failed: ${err.message}"
        }.getOrNull()

        container.activeMediaService = this
        observePreferences()
        startTicker()

        val pending = container.pendingPlayRequest
        container.pendingPlayRequest = null
        if (pending != null) {
            playSongsNow(pending.songs, pending.startIndex, pending.shuffle)
        } else {
            restorePlaybackStateIfEnabled()
        }
    }

    private fun requestPlaybackFocus() {
        pausedByPermanentFocusLoss = false
        pausedByTransientFocusLoss = false
        runCatching {
            val mgr = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        PlatformAudioAttributes.Builder()
                            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { audioFocusRequest = it }
                mgr.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                mgr.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            }
        }
    }

    private fun abandonPlaybackFocus() {
        runCatching {
            val mgr = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { mgr.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                mgr.abandonAudioFocus(audioFocusListener)
            }
        }
    }

    private fun setActiveVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        if (isUsingFallback) {
            runCatching { fallbackPlayer?.setVolume(clamped, clamped) }
        } else {
            player.volume = clamped
        }
    }

    private fun isCurrentlyPlaying(): Boolean {
        return if (isUsingFallback) fallbackPlaying else player.isPlaying
    }

    private fun resetSourceTracking(songId: Long) {
        sourceStageSongId = songId
        sourceStage = PlaybackSourceStage.PRIMARY_URI
        stallAccumMs = 0L
        lastStallSongId = songId
        fallbackTriedForSongId = -1L
    }

    /**
     * Direct in-process playback path — bypasses Binder IPC limits and ensures
     * ExoPlayer prepares immediately, with automatic MediaStore/File/MediaPlayer fallbacks.
     */
    fun playSongsNow(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        hasExplicitPlaybackRequest = true
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        activeQueueSongs = songs
        activeQueueIndex = safeIndex
        fallbackQueueSongs = songs
        fallbackCurrentIndex = safeIndex
        fallbackUriOnly = null
        val targetSong = songs[safeIndex]

        releaseFallbackPlayer(updateEngineState = false)
        resetSourceTracking(targetSong.id)
        container.playbackDiagnostic.value = null
        container.playbackEngineName.value = "ExoPlayer"
        requestPlaybackFocus()

        val items = songs.map { it.toMediaItem() }
        shuffle?.let { player.shuffleModeEnabled = it }
        currentVolume = 1f
        player.volume = 1f

        val exoOk = runCatching {
            player.setMediaItems(items, safeIndex, 0L)
            player.prepare()
            player.playWhenReady = true
            player.play()
        }.onFailure { err ->
            val msg = "ExoPlayer start error: ${err.javaClass.simpleName}: ${err.message}"
            container.playbackDiagnostic.value = msg
            startFallbackMediaPlayer(targetSong, reason = msg)
        }.isSuccess

        if (exoOk) {
            pushWidgetUpdate()
            persistPlaybackState()
        }
    }

    fun playUriNow(uri: Uri, title: String) {
        hasExplicitPlaybackRequest = true
        activeQueueSongs = emptyList()
        fallbackQueueSongs = emptyList()
        fallbackUriOnly = uri
        fallbackUriTitle = title
        releaseFallbackPlayer(updateEngineState = false)
        resetSourceTracking(-1L)
        container.playbackDiagnostic.value = null
        container.playbackEngineName.value = "ExoPlayer"
        requestPlaybackFocus()

        val item = MediaItem.Builder()
            .setMediaId("-1")
            .setUri(uri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist("Local audio")
                    .setIsPlayable(true)
                    .build()
            )
            .build()
        currentVolume = 1f
        player.volume = 1f

        runCatching {
            player.setMediaItem(item)
            player.prepare()
            player.playWhenReady = true
            player.play()
        }.onFailure { err ->
            startFallbackUriPlayer(uri, title, "ExoPlayer URI error: ${err.message}")
        }
        pushWidgetUpdate()
    }

    fun retryCurrentTrack() {
        val song = activeSong()
        if (song != null && activeQueueSongs.isNotEmpty()) {
            val idx = activeQueueSongs.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: activeQueueIndex
            playSongsNow(activeQueueSongs, idx, shuffle = null)
        } else if (fallbackUriOnly != null) {
            playUriNow(fallbackUriOnly!!, fallbackUriTitle)
        } else if (player.mediaItemCount > 0) {
            requestPlaybackFocus()
            container.playbackDiagnostic.value = null
            player.prepare()
            player.playWhenReady = true
            player.play()
        }
    }

    fun togglePlayPauseActive() {
        if (isUsingFallback) {
            val fp = fallbackPlayer
            if (fp != null && fallbackPrepared) {
                if (fallbackPlaying) {
                    pauseInternal()
                } else {
                    requestPlaybackFocus()
                    resumeInternal()
                }
            } else {
                retryCurrentTrack()
            }
            pushWidgetUpdate()
            return
        }

        if (player.isPlaying) {
            pauseInternal()
        } else if (player.playerError != null) {
            retryCurrentTrack()
        } else if (player.mediaItemCount > 0) {
            requestPlaybackFocus()
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
                player.prepare()
            }
            player.playWhenReady = true
            player.play()
            stallAccumMs = 0L
        }
        pushWidgetUpdate()
    }

    private fun pauseInternal() {
        if (isUsingFallback) {
            runCatching {
                fallbackPlayer?.let { fp ->
                    if (fallbackPrepared && fp.isPlaying) {
                        fallbackPositionMs = fp.currentPosition.toLong().coerceAtLeast(0L)
                        fp.pause()
                    }
                }
            }
            fallbackPlaying = false
            stopForegroundCompat()
        } else {
            player.pause()
        }
        persistPlaybackState()
    }

    private fun resumeInternal() {
        if (isUsingFallback) {
            runCatching {
                fallbackPlayer?.let { fp ->
                    if (fallbackPrepared) {
                        fp.start()
                        fallbackPlaying = true
                        updateFallbackForegroundNotification(activeSong()?.title ?: fallbackUriTitle, activeSong()?.artist ?: "Local audio")
                    }
                }
            }
        } else {
            player.playWhenReady = true
            player.play()
        }
    }

    fun seekToActive(positionMs: Long) {
        val safe = positionMs.coerceAtLeast(0L)
        if (isUsingFallback) {
            fallbackPositionMs = safe
            runCatching {
                if (fallbackPrepared) {
                    fallbackPlayer?.seekTo(safe.toInt().coerceAtLeast(0))
                }
            }
        } else {
            player.seekTo(safe)
        }
    }

    fun nextActive() {
        if (isUsingFallback) {
            if (fallbackQueueSongs.isNotEmpty() && fallbackCurrentIndex + 1 < fallbackQueueSongs.size) {
                playSongsNow(fallbackQueueSongs, fallbackCurrentIndex + 1, shuffle = null)
            }
            return
        }
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            val idx = player.currentMediaItemIndex.coerceAtLeast(0)
            activeQueueIndex = idx
            activeSong()?.let { resetSourceTracking(it.id) }
            container.playbackDiagnostic.value = null
            player.prepare()
            player.playWhenReady = true
            player.play()
        }
    }

    fun previousActive() {
        if (isUsingFallback) {
            if (fallbackPositionMs > 3_000L) {
                seekToActive(0L)
            } else if (fallbackQueueSongs.isNotEmpty() && fallbackCurrentIndex > 0) {
                playSongsNow(fallbackQueueSongs, fallbackCurrentIndex - 1, shuffle = null)
            } else {
                seekToActive(0L)
            }
            return
        }
        if (player.currentPosition > 3_000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            val idx = player.currentMediaItemIndex.coerceAtLeast(0)
            activeQueueIndex = idx
            activeSong()?.let { resetSourceTracking(it.id) }
            container.playbackDiagnostic.value = null
            player.prepare()
            player.playWhenReady = true
            player.play()
        } else {
            player.seekTo(0L)
        }
    }

    fun skipToQueueIndexActive(index: Int) {
        if (isUsingFallback) {
            if (index in fallbackQueueSongs.indices) {
                playSongsNow(fallbackQueueSongs, index, shuffle = null)
            }
            return
        }
        if (index in 0 until player.mediaItemCount) {
            activeQueueIndex = index
            container.playbackDiagnostic.value = null
            player.seekTo(index, 0L)
            activeSong()?.let { resetSourceTracking(it.id) }
            player.prepare()
            player.playWhenReady = true
            player.play()
        }
    }

    fun setPlaybackSpeedActive(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        fallbackSpeed = clamped
        if (isUsingFallback) {
            runCatching {
                fallbackPlayer?.let { fp ->
                    if (fallbackPrepared) {
                        fp.playbackParams = PlaybackParams().setSpeed(clamped)
                    }
                }
            }
        } else {
            player.playbackParameters = PlaybackParameters(clamped)
        }
    }

    fun snapshotState(): ServicePlaybackSnapshot {
        return if (isUsingFallback) {
            val song = fallbackQueueSongs.getOrNull(fallbackCurrentIndex)
            val pos = runCatching {
                if (fallbackPrepared) fallbackPlayer?.currentPosition?.toLong()?.coerceAtLeast(0L) else fallbackPositionMs
            }.getOrNull() ?: fallbackPositionMs
            ServicePlaybackSnapshot(
                currentSongId = song?.id ?: if (fallbackUriOnly != null) -1L else null,
                queueIds = fallbackQueueSongs.map { it.id },
                currentIndex = fallbackCurrentIndex.coerceAtLeast(0),
                isPlaying = fallbackPlaying,
                isBuffering = fallbackBuffering,
                positionMs = pos,
                durationMs = fallbackDurationMs.coerceAtLeast(song?.durationMs ?: 0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = currentRepeatOption(),
                playbackSpeed = fallbackSpeed,
                engineName = container.playbackEngineName.value,
                diagnostic = container.playbackDiagnostic.value
            )
        } else {
            val count = player.mediaItemCount
            val queue = (0 until count).mapNotNull { player.getMediaItemAt(it).mediaId.toLongOrNull() }
            ServicePlaybackSnapshot(
                currentSongId = player.currentMediaItem?.mediaId?.toLongOrNull(),
                queueIds = queue,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = currentRepeatOption(),
                playbackSpeed = player.playbackParameters.speed,
                engineName = container.playbackEngineName.value,
                diagnostic = container.playbackDiagnostic.value
            )
        }
    }

    private fun currentRepeatOption(): RepeatModeOption = when (player.repeatMode) {
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        else -> RepeatModeOption.OFF
    }

    private fun activeSong(): Song? {
        val sid = currentSongId()
        if (sid > 0L) {
            activeQueueSongs.firstOrNull { it.id == sid }?.let { return it }
            fallbackQueueSongs.firstOrNull { it.id == sid }?.let { return it }
        }
        return if (isUsingFallback) {
            fallbackQueueSongs.getOrNull(fallbackCurrentIndex)
        } else {
            activeQueueSongs.getOrNull(player.currentMediaItemIndex)
        }
    }

    private fun releaseFallbackPlayer(updateEngineState: Boolean = true) {
        runCatching {
            fallbackPlayer?.setOnPreparedListener(null)
            fallbackPlayer?.setOnErrorListener(null)
            fallbackPlayer?.setOnCompletionListener(null)
            fallbackPlayer?.stop()
            fallbackPlayer?.release()
        }
        fallbackPlayer = null
        fallbackPrepared = false
        fallbackPlaying = false
        fallbackBuffering = false
        fallbackDurationMs = 0L
        fallbackPositionMs = 0L
        isUsingFallback = false
        if (updateEngineState) {
            container.playbackEngineName.value = "ExoPlayer"
        }
    }

    private fun startFallbackMediaPlayer(song: Song, reason: String) {
        if (fallbackTriedForSongId == song.id && isUsingFallback) return
        fallbackTriedForSongId = song.id

        // Pause ExoPlayer cleanly before handing off to Stagefright MediaPlayer
        runCatching {
            player.playWhenReady = false
            player.stop()
        }
        releaseFallbackPlayer(updateEngineState = false)

        isUsingFallback = true
        fallbackBuffering = true
        fallbackPlaying = false
        fallbackDurationMs = song.durationMs
        fallbackPositionMs = 0L
        fallbackCurrentIndex = activeQueueSongs.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: 0
        fallbackQueueSongs = if (activeQueueSongs.isNotEmpty()) activeQueueSongs else listOf(song)
        container.playbackEngineName.value = "MediaPlayer"
        container.playbackDiagnostic.value = "Switching to native player ($reason)"

        val mp = MediaPlayer()
        fallbackPlayer = mp
        mp.setAudioAttributes(
            PlatformAudioAttributes.Builder()
                .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        mp.setOnPreparedListener { readyMp ->
            fallbackPrepared = true
            fallbackBuffering = false
            fallbackDurationMs = readyMp.duration.toLong().coerceAtLeast(song.durationMs)
            runCatching {
                if (fallbackSpeed != 1.0f) {
                    readyMp.playbackParams = PlaybackParams().setSpeed(fallbackSpeed)
                }
            }
            readyMp.setVolume(currentVolume, currentVolume)
            runCatching { readyMp.start() }
            fallbackPlaying = runCatching { readyMp.isPlaying }.getOrDefault(true)
            container.playbackDiagnostic.value = "Playing via native MediaPlayer"
            updateFallbackForegroundNotification(song.title, song.artist)
            pushWidgetUpdate()
        }
        mp.setOnCompletionListener {
            fallbackPlaying = false
            if (container.sleepAtEndOfTrack.value) {
                container.sleepAtEndOfTrack.value = false
                stopForegroundCompat()
                pushWidgetUpdate()
                return@setOnCompletionListener
            }
            when (currentRepeatOption()) {
                RepeatModeOption.ONE -> {
                    seekToActive(0L)
                    resumeInternal()
                }
                RepeatModeOption.ALL -> {
                    if (fallbackQueueSongs.isNotEmpty()) {
                        val nextIdx = (fallbackCurrentIndex + 1) % fallbackQueueSongs.size
                        playSongsNow(fallbackQueueSongs, nextIdx, shuffle = null)
                    }
                }
                RepeatModeOption.OFF -> {
                    if (fallbackCurrentIndex + 1 < fallbackQueueSongs.size) {
                        playSongsNow(fallbackQueueSongs, fallbackCurrentIndex + 1, shuffle = null)
                    } else {
                        stopForegroundCompat()
                        pushWidgetUpdate()
                    }
                }
            }
        }
        mp.setOnErrorListener { _, what, extra ->
            fallbackBuffering = false
            fallbackPlaying = false
            val errMsg = "Playback failed for \"${song.title}\" ($reason; MediaPlayer $what/$extra)"
            container.playbackDiagnostic.value = errMsg
            container.playbackErrors.tryEmit(errMsg)
            stopForegroundCompat()
            pushWidgetUpdate()
            true
        }

        val dataSourceError = tryAttachFallbackDataSource(mp, song)
        if (dataSourceError != null) {
            releaseFallbackPlayer(updateEngineState = false)
            val errMsg = "Cannot open \"${song.title}\" (${song.format}): $dataSourceError"
            container.playbackDiagnostic.value = errMsg
            container.playbackErrors.tryEmit(errMsg)
            return
        }

        runCatching {
            mp.prepareAsync()
        }.onFailure { err ->
            releaseFallbackPlayer(updateEngineState = false)
            val errMsg = "Native player prepare failed for \"${song.title}\": ${err.message}"
            container.playbackDiagnostic.value = errMsg
            container.playbackErrors.tryEmit(errMsg)
        }
    }

    private fun startFallbackUriPlayer(uri: Uri, title: String, reason: String) {
        runCatching {
            player.playWhenReady = false
            player.stop()
        }
        releaseFallbackPlayer(updateEngineState = false)
        isUsingFallback = true
        fallbackBuffering = true
        fallbackPlaying = false
        container.playbackEngineName.value = "MediaPlayer"
        container.playbackDiagnostic.value = "Switching to native player ($reason)"

        val mp = MediaPlayer()
        fallbackPlayer = mp
        mp.setAudioAttributes(
            PlatformAudioAttributes.Builder()
                .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        mp.setOnPreparedListener { readyMp ->
            fallbackPrepared = true
            fallbackBuffering = false
            fallbackDurationMs = readyMp.duration.toLong().coerceAtLeast(0L)
            readyMp.start()
            fallbackPlaying = true
            container.playbackDiagnostic.value = "Playing via native MediaPlayer"
            updateFallbackForegroundNotification(title, "Local audio")
        }
        mp.setOnErrorListener { _, what, extra ->
            fallbackBuffering = false
            fallbackPlaying = false
            val errMsg = "Unable to play \"$title\" (MediaPlayer $what/$extra)"
            container.playbackDiagnostic.value = errMsg
            container.playbackErrors.tryEmit(errMsg)
            stopForegroundCompat()
            true
        }
        val err = runCatching {
            mp.setDataSource(this, uri)
            mp.prepareAsync()
        }.exceptionOrNull()
        if (err != null) {
            releaseFallbackPlayer(updateEngineState = false)
            val msg = "Unable to open \"$title\": ${err.message}"
            container.playbackDiagnostic.value = msg
            container.playbackErrors.tryEmit(msg)
        }
    }

    private fun tryAttachFallbackDataSource(mp: MediaPlayer, song: Song): String? {
        val errors = mutableListOf<String>()
        val candidates = buildList<Pair<String, () -> Unit>> {
            val primary = runCatching { Uri.parse(song.contentUri) }.getOrNull()
            if (primary != null) {
                add("contentUri" to { mp.setDataSource(this@AuralMediaService, primary) })
            }
            if (song.id > 0L) {
                val extUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, song.id)
                if (extUri.toString() != song.contentUri) {
                    add("externalUri" to { mp.setDataSource(this@AuralMediaService, extUri) })
                }
            }
            if (song.filePath.isNotBlank()) {
                val file = File(song.filePath)
                if (file.exists()) {
                    add("filePath" to { mp.setDataSource(song.filePath) })
                    add("fd" to {
                        FileInputStream(file).use { fis ->
                            mp.setDataSource(fis.fd)
                        }
                    })
                }
            }
        }

        for ((label, attach) in candidates) {
            runCatching { mp.reset() }
            runCatching {
                mp.setAudioAttributes(
                    PlatformAudioAttributes.Builder()
                        .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            }
            val result = runCatching { attach() }
            if (result.isSuccess) return null
            errors.add("$label=${result.exceptionOrNull()?.javaClass?.simpleName}")
        }
        return errors.joinToString(", ").ifBlank { "no readable audio source" }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AuralWidgetActions.ACTION_WIDGET_CMD) {
            promoteTemporarilyForWidgetCommand()
            when (intent.getStringExtra(AuralWidgetActions.EXTRA_CMD)) {
                AuralWidgetActions.CMD_PLAY_PAUSE -> togglePlayPauseActive()
                AuralWidgetActions.CMD_NEXT -> nextActive()
                AuralWidgetActions.CMD_PREV -> previousActive()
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
                        hasExplicitPlaybackRequest = true
                        serviceScope.launch {
                            val song = withContext(Dispatchers.IO) { container.repository.getSongOnce(targetId) }
                            if (song != null) {
                                playSongsNow(listOf(song), 0, false)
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

    private fun updateFallbackForegroundNotification(title: String, artist: String) {
        runCatching {
            val openIntent = PendingIntent.getActivity(
                this,
                1,
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("open_now_playing", true)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_widget_play)
                .setContentTitle(title.ifBlank { getString(R.string.app_name) })
                .setContentText(artist.ifBlank { getString(R.string.widget_tap_open) })
                .setContentIntent(openIntent)
                .setSilent(true)
                .setOngoing(true)
                .build()
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, WIDGET_FG_NOTIFICATION_ID, notification, fgType)
        }
    }

    private fun promoteTemporarilyForWidgetCommand() {
        runCatching {
            val title = activeSong()?.title
                ?: player.currentMediaItem?.mediaMetadata?.title?.toString()
                ?: getString(R.string.app_name)
            val notification = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_widget_play)
                .setContentTitle(title)
                .setContentText(getString(R.string.widget_tap_open))
                .setSilent(true)
                .setOngoing(isCurrentlyPlaying())
                .build()
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, WIDGET_FG_NOTIFICATION_ID, notification, fgType)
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
        val keepAlive = if (isUsingFallback) fallbackPlaying else (player.playWhenReady && player.mediaItemCount > 0)
        if (!keepAlive) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (container.activeMediaService === this) {
            container.activeMediaService = null
        }
        persistPlaybackState()
        abandonPlaybackFocus()
        tickerJob?.cancel()
        fadeInJob?.cancel()
        releaseFallbackPlayer(updateEngineState = false)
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
                    setPlaybackSpeedActive(settings.playbackSpeed)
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
        val sid = if (isUsingFallback) {
            fallbackPlayer?.audioSessionId ?: 0
        } else {
            player.audioSessionId
        }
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
                val snap = snapshotState()
                val isPlaying = snap.isPlaying
                val pos = snap.positionMs
                val dur = snap.durationMs
                val songId = snap.currentSongId ?: -1L

                // Stall watchdog: if ExoPlayer stays stuck at 0:00 with playWhenReady=true for 3.5s, switch to MediaPlayer
                if (
                    !isUsingFallback &&
                    hasExplicitPlaybackRequest &&
                    player.playWhenReady &&
                    !player.isPlaying &&
                    !pausedByTransientFocusLoss &&
                    !pausedByPermanentFocusLoss &&
                    (player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY) &&
                    songId > 0L
                ) {
                    if (lastStallSongId != songId) {
                        lastStallSongId = songId
                        stallAccumMs = 0L
                    }
                    stallAccumMs += 250L
                    if (stallAccumMs >= 3_500L && fallbackTriedForSongId != songId) {
                        val song = activeSong()
                        if (song != null) {
                            val diag = PlaybackFallbackUtils.formatDiagnostic(
                                engine = "ExoPlayer",
                                stateLabel = PlaybackFallbackUtils.exoStateLabel(player.playbackState),
                                playWhenReady = player.playWhenReady,
                                suppressionReason = player.playbackSuppressionReason,
                                errorDetail = "stalled at ${pos}ms",
                                format = song.format
                            )
                            startFallbackMediaPlayer(song, reason = diag)
                        }
                    }
                } else if (isPlaying) {
                    stallAccumMs = 0L
                }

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

                val now = System.currentTimeMillis()
                var effectiveVolume = 1f
                if (sleepEndTimeMs > 0L) {
                    val remaining = (sleepEndTimeMs - now).coerceAtLeast(0L)
                    container.sleepTimerRemainingMs.value = remaining
                    if (remaining == 0L) {
                        sleepEndTimeMs = 0L
                        pauseInternal()
                        effectiveVolume = 1f
                    } else if (remaining <= 10_000L && isPlaying) {
                        effectiveVolume = (remaining / 10_000f).coerceIn(0.05f, 1f)
                    }
                }

                if (!isUsingFallback && isPlaying && currentCrossfadeSeconds > 0 && dur > currentCrossfadeSeconds * 2_000L) {
                    val timeLeft = (dur - pos).coerceAtLeast(0L)
                    val fadeWindowMs = currentCrossfadeSeconds * 1_000L
                    if (timeLeft in 1..fadeWindowMs && player.hasNextMediaItem()) {
                        val frac = (timeLeft.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                        val curve = sin(frac * Math.PI / 2.0).toFloat()
                        effectiveVolume = minOf(effectiveVolume, curve.coerceIn(0.03f, 1f))
                    }
                }

                if (fadeInJob?.isActive != true) {
                    currentVolume = effectiveVolume
                    setActiveVolume(effectiveVolume)
                }

                if (now - lastSavedAtMs > 5_000L && snap.queueIds.isNotEmpty()) {
                    persistPlaybackState()
                    lastSavedAtMs = now
                }
            }
        }
    }

    private fun triggerFadeInIfCrossfading() {
        if (currentCrossfadeSeconds <= 0) {
            currentVolume = 1f
            setActiveVolume(1f)
            return
        }
        fadeInJob?.cancel()
        fadeInJob = serviceScope.launch {
            val steps = 16
            val stepDelay = (currentCrossfadeSeconds * 450L / steps).coerceIn(30L, 180L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                val curve = (1f - cos(frac * Math.PI / 2.0).toFloat()).coerceIn(0.05f, 1f)
                currentVolume = curve
                setActiveVolume(curve)
                delay(stepDelay)
            }
            currentVolume = 1f
            setActiveVolume(1f)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (!isUsingFallback) {
                applyAudioEffects()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isUsingFallback) return
            if (isPlaying) {
                stallAccumMs = 0L
                container.playbackDiagnostic.value = null
                container.playbackEngineName.value = "ExoPlayer"
                applyAudioEffects()
            } else {
                container.visualizer.release()
                persistPlaybackState()
            }
            pushWidgetUpdate()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (isUsingFallback) return
            if (container.sleepAtEndOfTrack.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                container.sleepAtEndOfTrack.value = false
                player.pause()
            }
            val songId = currentSongId()
            if (songId > 0L) {
                if (songId != sourceStageSongId) {
                    resetSourceTracking(songId)
                }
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
            if (isUsingFallback) return
            if (playbackState == Player.STATE_ENDED && container.sleepAtEndOfTrack.value) {
                container.sleepAtEndOfTrack.value = false
            }
            if (playbackState == Player.STATE_READY && player.playWhenReady && !player.isPlaying && player.playbackSuppressionReason != 0) {
                container.playbackDiagnostic.value = PlaybackFallbackUtils.formatDiagnostic(
                    engine = "ExoPlayer",
                    stateLabel = "READY",
                    playWhenReady = player.playWhenReady,
                    suppressionReason = player.playbackSuppressionReason,
                    format = activeSong()?.format
                )
            }
            pushWidgetUpdate()
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (isUsingFallback) return
            if (playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
                container.playbackDiagnostic.value = PlaybackFallbackUtils.formatDiagnostic(
                    engine = "ExoPlayer",
                    stateLabel = PlaybackFallbackUtils.exoStateLabel(player.playbackState),
                    playWhenReady = player.playWhenReady,
                    suppressionReason = playbackSuppressionReason,
                    format = activeSong()?.format
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (isUsingFallback) return
            val currentItem = player.currentMediaItem
            val songId = currentSongId()
            val song = activeSong()
            val filePath = song?.filePath
                ?: currentItem?.mediaMetadata?.extras?.getString("filePath").orEmpty()
            val externalUri = if (songId > 0L) {
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
            } else null
            val currentUri = currentItem?.localConfiguration?.uri
            val file = filePath.takeIf { it.isNotBlank() }?.let(::File)
            val fileReadable = file != null && file.exists()

            if (songId != sourceStageSongId) {
                sourceStageSongId = songId
                sourceStage = PlaybackSourceStage.PRIMARY_URI
            }

            val next = PlaybackFallbackUtils.nextStage(
                current = sourceStage,
                hasMediaStoreId = externalUri != null,
                mediaStoreUriDiffers = externalUri != null && externalUri != currentUri,
                hasReadableFilePath = fileReadable
            )
            sourceStage = next

            when (next) {
                PlaybackSourceStage.MEDIASTORE_EXTERNAL_URI -> {
                    if (currentItem != null && externalUri != null) {
                        container.playbackDiagnostic.value = "Retrying MediaStore URI (${error.errorCodeName})"
                        replaceAndRetryExo(currentItem, externalUri)
                        return
                    }
                }
                PlaybackSourceStage.FILE_URI -> {
                    if (currentItem != null && file != null) {
                        container.playbackDiagnostic.value = "Retrying direct file (${error.errorCodeName})"
                        replaceAndRetryExo(currentItem, Uri.fromFile(file))
                        return
                    }
                }
                PlaybackSourceStage.MEDIA_PLAYER_FALLBACK -> {
                    if (song != null) {
                        startFallbackMediaPlayer(song, error.errorCodeName)
                        return
                    } else if (currentUri != null) {
                        val title = currentItem.mediaMetadata.title?.toString() ?: "audio file"
                        startFallbackUriPlayer(currentUri, title, error.errorCodeName)
                        return
                    }
                }
                PlaybackSourceStage.EXHAUSTED, PlaybackSourceStage.PRIMARY_URI -> Unit
            }

            val title = currentItem?.mediaMetadata?.title?.toString() ?: "audio file"
            val msg = "Unable to play \"$title\" (${error.errorCodeName})"
            container.playbackDiagnostic.value = msg
            container.playbackErrors.tryEmit(msg)
            if (currentSkipCorrupted && player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }
    }

    private fun replaceAndRetryExo(currentItem: MediaItem, newUri: Uri) {
        val fallbackItem = currentItem.buildUpon()
            .setUri(newUri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(newUri).build())
            .setMimeType(null)
            .build()
        val idx = player.currentMediaItemIndex.coerceAtLeast(0)
        player.replaceMediaItem(idx, fallbackItem)
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    private fun currentSongId(): Long {
        if (isUsingFallback) {
            return fallbackQueueSongs.getOrNull(fallbackCurrentIndex)?.id ?: -1L
        }
        return player.currentMediaItem?.mediaId?.toLongOrNull() ?: -1L
    }

    private fun pushWidgetUpdate() {
        val song = activeSong()
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val songId = currentSongId()
        val isPlaying = isCurrentlyPlaying()
        serviceScope.launch(Dispatchers.IO) {
            val isFav = if (songId > 0L) {
                runCatching { container.repository.getSongOnce(songId)?.isFavorite ?: false }.getOrDefault(false)
            } else false
            AuralWidgetActions.saveAndPushState(
                context = this@AuralMediaService,
                songId = songId,
                title = song?.title ?: meta?.title?.toString().orEmpty(),
                artist = song?.artist ?: meta?.artist?.toString().orEmpty(),
                artworkUri = song?.displayArtworkUri ?: meta?.artworkUri?.toString(),
                isPlaying = isPlaying,
                isFavorite = isFav
            )
        }
    }

    private fun persistPlaybackState() {
        val snap = snapshotState()
        if (snap.queueIds.isEmpty()) return
        val state = SavedPlaybackState(
            queueIds = snap.queueIds.take(500),
            currentIndex = snap.currentIndex.coerceIn(0, (snap.queueIds.size - 1).coerceAtLeast(0)),
            positionMs = snap.positionMs.coerceAtLeast(0L),
            shuffleEnabled = snap.shuffleEnabled,
            repeatMode = snap.repeatMode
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
            val library = withContext(Dispatchers.IO) { container.repository.songsFlow.first() }
            if (hasExplicitPlaybackRequest || player.mediaItemCount > 0 || isUsingFallback) return@launch
            val byId = library.associateBy { it.id }
            val restoredSongs = saved.queueIds.mapNotNull { byId[it] }
            if (restoredSongs.isEmpty()) return@launch
            if (hasExplicitPlaybackRequest || player.mediaItemCount > 0 || isUsingFallback) return@launch
            val items = restoredSongs.map { it.toMediaItem() }
            val safeIndex = saved.currentIndex.coerceIn(0, items.lastIndex)
            activeQueueSongs = restoredSongs
            activeQueueIndex = safeIndex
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

    private suspend fun resolveMediaItems(mediaItems: List<MediaItem>): MutableList<MediaItem> {
        val songsById = withContext(Dispatchers.IO) {
            container.repository.songsFlow.first().associateBy { it.id }
        }
        return mediaItems.mapNotNull { item ->
            val reqUri = item.requestMetadata.mediaUri
            val id = item.mediaId.toLongOrNull()
            when {
                item.localConfiguration != null -> item
                id != null && songsById[id] != null -> songsById[id]!!.toMediaItem()
                id != null && id > 0L -> withContext(Dispatchers.IO) {
                    container.repository.getSongOnce(id)?.toMediaItem()
                }
                reqUri != null -> item.buildUpon().setUri(reqUri).build()
                else -> null
            }
        }.toMutableList()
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
                    currentVolume = 1f
                    setActiveVolume(1f)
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
                future.set(resolveMediaItems(mediaItems))
            }
            return future
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = com.google.common.util.concurrent.SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                val resolved = resolveMediaItems(mediaItems)
                val safeIdx = if (resolved.isEmpty()) 0 else startIndex.coerceIn(0, resolved.lastIndex)
                future.set(MediaSession.MediaItemsWithStartPosition(resolved, safeIdx, startPositionMs.coerceAtLeast(0L)))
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
    val uri = runCatching { Uri.parse(contentUri) }.getOrNull()?.takeIf { it.scheme != null }
        ?: if (id > 0L) ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
        else Uri.fromFile(File(filePath))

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

    // Omit setMimeType so ExoPlayer sniffs MP3/FLAC/WAV/AAC/OGG/Opus/M4A reliably
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(metadata)
        .build()
}
