package app.aural.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.lyrics.LrcParser
import app.aural.music.model.LyricsData
import app.aural.music.model.RepeatModeOption
import app.aural.music.model.Song
import app.aural.music.model.VisualizerStyle
import app.aural.music.playback.PlaybackUiState
import app.aural.music.playback.VisualizerFrame
import app.aural.music.ui.components.AmbientArtworkBackground
import app.aural.music.ui.components.ArtworkThumbnail
import app.aural.music.ui.components.AudioVisualizerView
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.components.GlassIconButton
import app.aural.music.ui.components.GlassPill
import app.aural.music.ui.components.GlassSeekBar
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import java.util.Locale

private enum class NowPlayingPanel(val label: String) {
    ART("Art"),
    LYRICS("Lyrics"),
    VISUALIZER("Visuals"),
    QUEUE("Queue")
}

@Composable
fun NowPlayingSheet(
    song: Song,
    playback: PlaybackUiState,
    queueSongs: List<Song>,
    lyrics: LyricsData?,
    visualizerFrame: VisualizerFrame,
    visualizerStyle: VisualizerStyle,
    audioOutputName: String,
    sleepRemainingMs: Long,
    sleepEndOfTrack: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyricsEditor: () -> Unit,
    onOpenOverflow: () -> Unit,
    onChangeVisualizerStyle: (VisualizerStyle) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onSaveQueueAsPlaylist: () -> Unit
) {
    val colors = LocalAuralColors.current
    var panel by remember { mutableStateOf(NowPlayingPanel.ART) }
    val artScale by animateFloatAsState(
        targetValue = if (playback.isPlaying || !colors.animationsEnabled) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "artBreath"
    )
    val durationMs = playback.durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
    val progress = (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        AmbientArtworkBackground(artworkUri = song.displayArtworkUri, intensity = 1.6f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    onClick = onClose,
                    size = 42.dp,
                    iconSize = 24.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AuralDotBadge(
                        text = if (playback.isPlaying) "${song.format} · ${song.bitrateKbps} kbps" else "Paused",
                        isLive = playback.isPlaying
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(12.dp))
                        Text(
                            text = audioOutputName,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                GlassIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Track options",
                    onClick = onOpenOverflow,
                    size = 42.dp,
                    iconSize = 22.dp
                )
            }

            // Mode selector pills
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NowPlayingPanel.entries.forEach { p ->
                        GlassPill(
                            label = p.label,
                            selected = panel == p,
                            onClick = { panel = p }
                        )
                    }
                }
            }

            // Main adaptive center stage (Art / Lyrics / Visualizer / Queue)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(targetState = panel, label = "npCenter") { target ->
                    when (target) {
                        NowPlayingPanel.ART -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .aspectRatio(1f)
                                        .scale(artScale)
                                        .shadow(28.dp, RoundedCornerShape(32.dp), ambientColor = colors.accent, spotColor = colors.accent)
                                ) {
                                    ArtworkThumbnail(
                                        artworkUri = song.displayArtworkUri,
                                        size = 340.dp,
                                        cornerRadius = 32.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (visualizerStyle != VisualizerStyle.OFF) {
                                    Spacer(Modifier.height(14.dp))
                                    Box(modifier = Modifier.fillMaxWidth(0.75f).height(28.dp)) {
                                        AudioVisualizerView(
                                            style = visualizerStyle,
                                            frame = visualizerFrame,
                                            isPlaying = playback.isPlaying
                                        )
                                    }
                                }
                            }
                        }

                        NowPlayingPanel.LYRICS -> {
                            LyricsPanel(
                                lyrics = lyrics,
                                positionMs = playback.positionMs,
                                onSeek = onSeek,
                                onEdit = onOpenLyricsEditor
                            )
                        }

                        NowPlayingPanel.VISUALIZER -> {
                            GlassCard(
                                shape = RoundedCornerShape(28.dp),
                                padding = PaddingValues(18.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (visualizerFrame.isLiveCapture) "LIVE FFT CAPTURE" else "AMBIENT AUDIO WAVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
                                        Icon(Icons.Rounded.GraphicEq, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 18.dp)
                                    ) {
                                        AudioVisualizerView(
                                            style = if (visualizerStyle == VisualizerStyle.OFF) VisualizerStyle.SPECTRUM else visualizerStyle,
                                            frame = visualizerFrame,
                                            isPlaying = playback.isPlaying
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(
                                                VisualizerStyle.SPECTRUM,
                                                VisualizerStyle.WAVEFORM,
                                                VisualizerStyle.DOT_MATRIX
                                            ).forEach { st ->
                                                GlassPill(
                                                    label = st.label,
                                                    selected = visualizerStyle == st,
                                                    onClick = { onChangeVisualizerStyle(st) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        NowPlayingPanel.QUEUE -> {
                            QueuePanel(
                                queueSongs = queueSongs,
                                currentIndex = playback.currentIndex,
                                onJump = onJumpToQueueIndex,
                                onRemove = onRemoveQueueItem,
                                onMove = onMoveQueueItem,
                                onClearUpcoming = onClearUpcoming,
                                onSaveAsPlaylist = onSaveQueueAsPlaylist
                            )
                        }
                    }
                }
            }

            // Track info + Favorite + Seek + Primary controls + Utility dock
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${song.artist} — ${song.album}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassIconButton(
                        icon = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (song.isFavorite) "Remove favorite" else "Add favorite",
                        onClick = onToggleFavorite,
                        tint = if (song.isFavorite) colors.accent else colors.textPrimary,
                        size = 44.dp
                    )
                }

                // Seek bar + elapsed / remaining
                Column {
                    GlassSeekBar(
                        progress = progress,
                        onSeek = { frac -> onSeek((frac * durationMs).toLong()) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = Formatters.formatDuration(playback.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = Formatters.formatRemaining(playback.positionMs, durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary
                        )
                    }
                }

                // Transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        onClick = onToggleShuffle,
                        tint = if (playback.shuffleEnabled) colors.accent else colors.textSecondary,
                        size = 44.dp,
                        iconSize = 20.dp
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        onClick = onPrevious,
                        size = 54.dp,
                        iconSize = 28.dp
                    )
                    GlassIconButton(
                        icon = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        onClick = onPlayPause,
                        size = 72.dp,
                        iconSize = 36.dp,
                        filled = true
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        onClick = onNext,
                        size = 54.dp,
                        iconSize = 28.dp
                    )
                    GlassIconButton(
                        icon = if (playback.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        onClick = onCycleRepeat,
                        tint = if (playback.repeatMode != RepeatModeOption.OFF) colors.accent else colors.textSecondary,
                        size = 44.dp,
                        iconSize = 20.dp
                    )
                }

                // Bottom liquid glass quick dock
                GlassCard(
                    shape = RoundedCornerShape(22.dp),
                    padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2g×", playback.playbackSpeed),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (playback.playbackSpeed != 1.0f) colors.accent else colors.textPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onCycleSpeed)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        IconButton(onClick = onOpenEq) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = colors.textPrimary)
                        }
                        IconButton(onClick = onOpenSleepTimer) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Sleep timer",
                                    tint = if (sleepRemainingMs > 0 || sleepEndOfTrack) colors.accent else colors.textPrimary
                                )
                            }
                        }
                        IconButton(onClick = { panel = if (panel == NowPlayingPanel.LYRICS) NowPlayingPanel.ART else NowPlayingPanel.LYRICS }) {
                            Icon(
                                Icons.Rounded.Lyrics,
                                contentDescription = "Lyrics",
                                tint = if (panel == NowPlayingPanel.LYRICS) colors.accent else colors.textPrimary
                            )
                        }
                        IconButton(onClick = { panel = if (panel == NowPlayingPanel.QUEUE) NowPlayingPanel.ART else NowPlayingPanel.QUEUE }) {
                            Icon(
                                Icons.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = if (panel == NowPlayingPanel.QUEUE) colors.accent else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    lyrics: LyricsData?,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    onEdit: () -> Unit
) {
    val colors = LocalAuralColors.current
    val listState = rememberLazyListState()
    val lines = lyrics?.lines.orEmpty()
    val activeIdx = remember(lines, positionMs) {
        if (lyrics?.isSynced == true) LrcParser.findActiveLineIndex(lines, positionMs) else -1
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
        }
    }

    GlassCard(
        shape = RoundedCornerShape(28.dp),
        padding = PaddingValues(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (lyrics != null && lyrics.source != "None") "LYRICS · ${lyrics.source.uppercase()}" else "LYRICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
                GlassPill(label = "Edit", leadingIcon = Icons.Rounded.Edit, onClick = onEdit)
            }
            Spacer(Modifier.height(10.dp))
            if (lines.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No lyrics found for this track.", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Add a sibling .lrc file, embed lyrics tags, or tap Edit to paste synced lyrics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(lines, key = { i, l -> "${i}_${l.timeMs}" }) { index, line ->
                        val isActive = index == activeIdx
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isActive) 22.sp else 18.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = when {
                                isActive -> colors.textPrimary
                                lyrics?.isSynced == false -> colors.textPrimary.copy(alpha = 0.88f)
                                else -> colors.textTertiary
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = lyrics?.isSynced == true && line.timeMs >= 0L) {
                                    onSeek(line.timeMs)
                                }
                                .padding(vertical = 2.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(
    queueSongs: List<Song>,
    currentIndex: Int,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onSaveAsPlaylist: () -> Unit
) {
    val colors = LocalAuralColors.current
    GlassCard(
        shape = RoundedCornerShape(28.dp),
        padding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("UP NEXT · ${queueSongs.size}", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onSaveAsPlaylist, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Save queue as playlist", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onClearUpcoming, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = "Clear upcoming", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            if (queueSongs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Queue is empty.", color = colors.textSecondary)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(queueSongs, key = { i, s -> "q_${i}_${s.id}" }) { index, item ->
                        val isCur = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCur) colors.accentSoft else Color.Transparent)
                                .clickable { onJump(index) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkThumbnail(item.displayArtworkUri, size = 40.dp, cornerRadius = 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium),
                                    color = if (isCur) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(item.artist, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (index < queueSongs.lastIndex) {
                                IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
