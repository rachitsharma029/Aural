package app.aural.music.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aural.music.model.Song
import app.aural.music.ui.theme.LocalAuralColors
import app.aural.music.util.Formatters
import coil.compose.AsyncImage

@Composable
fun rememberAuralHaptic(): () -> Unit {
    val view = LocalView.current
    val enabled = LocalAuralColors.current.hapticsEnabled
    return remember(view, enabled) {
        {
            if (enabled) {
                view.performHapticFeedback(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CLOCK_TICK
                    else HapticFeedbackConstants.VIRTUAL_KEY
                )
            }
        }
    }
}

/**
 * Full-bleed ambient artwork background with blurred dynamic color wash.
 * Keeps real glass depth on both API 31+ (RenderEffect blur) and API 26-30.
 */
@Composable
fun AmbientArtworkBackground(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val colors = LocalAuralColors.current
    val blurRadius = (colors.blurIntensity.radiusDp * 2.2f).dp
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha((if (colors.isDark) 0.24f else 0.14f) * intensity)
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurRadius) else Modifier)
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = (if (colors.isDark) 0.20f else 0.12f) * intensity),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.12f),
                    radius = w * 0.95f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accentSecondary.copy(alpha = (if (colors.isDark) 0.14f else 0.10f) * intensity),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.62f),
                    radius = w * 0.85f
                )
            )
        }
        // Subtle vignette so OLED black stays crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to colors.background.copy(alpha = if (colors.isDark) 0.42f else 0.30f),
                        1f to colors.background.copy(alpha = if (colors.isDark) 0.86f else 0.72f)
                    )
                )
        )
    }
}

/**
 * Translucent iOS Liquid Glass card with specular top highlight and hairline bevel border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tinted: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && colors.animationsEnabled) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )
    val bgBrush = Brush.verticalGradient(
        colors = if (tinted) {
            listOf(colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.18f), colors.glassFillBottom)
        } else {
            listOf(colors.glassFillTop, colors.glassFillBottom)
        }
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(colors.glassBorderTop, colors.glassBorderBottom)
    )
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgBrush, shape)
            .border(width = 0.85.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        haptic()
                        onClick()
                    }
                } else Modifier
            )
            .padding(padding),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color = LocalAuralColors.current.textPrimary,
    filled: Boolean = false,
    fillColor: Color = LocalAuralColors.current.accent
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && colors.animationsEnabled) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iconBtnScale"
    )
    val bg = if (filled) {
        Brush.verticalGradient(listOf(fillColor, fillColor.copy(alpha = 0.84f)))
    } else {
        Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (filled) Color.White.copy(alpha = 0.45f) else colors.glassBorderTop,
                        colors.glassBorderBottom
                    )
                ),
                shape = CircleShape
            )
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (filled) Color.White else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassPill(
    label: String,
    selected: Boolean = false,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.glassFillTop.copy(alpha = if (colors.isDark) 0.16f else 0.72f),
        animationSpec = tween(if (colors.animationsEnabled) 220 else 0),
        label = "pillBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        animationSpec = tween(if (colors.animationsEnabled) 220 else 0),
        label = "pillText"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .border(
                width = 0.75.dp,
                color = if (selected) Color.White.copy(alpha = 0.35f) else colors.glassBorderTop.copy(alpha = 0.6f),
                shape = CircleShape
            )
            .clickable(role = Role.Tab) {
                haptic()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun AuralDotBadge(
    text: String,
    isLive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val pulse = if (isLive && colors.animationsEnabled) {
        rememberInfiniteTransition(label = "dotPulse").animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "dotAlpha"
        ).value
    } else 1f

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = pulse))
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ArtworkThumbnail(
    artworkUri: String?,
    size: Dp = 52.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val sizedModifier = if (size == Dp.Unspecified) modifier else modifier.size(size)
    val iconSize = if (size == Dp.Unspecified) 44.dp else size * 0.42f
    Box(
        modifier = sizedModifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.accentSoft,
                        if (colors.isDark) Color(0xFF1A1A20) else Color(0xFFE6E8EF)
                    )
                )
            )
            .border(0.6.dp, colors.glassBorderTop.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(iconSize)
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isSelected -> colors.accentSoft
                    isCurrent -> colors.glassFillTop.copy(alpha = if (colors.isDark) 0.14f else 0.72f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(
                onClick = {
                    haptic()
                    onClick()
                },
                onLongClick = {
                    haptic()
                    onLongClick?.invoke()
                }
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) colors.accent else colors.textTertiary,
                modifier = Modifier.padding(end = 10.dp).size(22.dp)
            )
        }
        Box {
            ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 50.dp, cornerRadius = 13.dp)
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = if (isPlaying) "Playing" else "Current track",
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = if (isCurrent) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "· ${song.format}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        if (song.isFavorite && !selectionMode) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Favorite",
                tint = colors.accent,
                modifier = Modifier.size(14.dp).padding(end = 2.dp)
            )
        }
        Text(
            text = Formatters.formatDuration(song.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        if (!selectionMode && onMoreClick != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Song options",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Smooth custom Liquid Glass seek bar with spring thumb expansion.
 */
@Composable
fun GlassSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayFraction = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(if (isDragging) 8.dp else 5.dp, label = "trackH")
    val thumbRadius by animateDpAsState(if (isDragging) 9.dp else 6.dp, label = "thumbR")
    val density = LocalDensity.current

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeek(dragFraction)
                    },
                    onDragCancel = { isDragging = false }
                )
            }
    ) {
        val hPx = with(density) { trackHeight.toPx() }
        val rPx = with(density) { thumbRadius.toPx() }
        val yCenter = size.height / 2f
        val top = yCenter - hPx / 2f
        val corner = CornerRadius(hPx / 2f, hPx / 2f)

        // Track background
        drawRoundRect(
            color = if (colors.isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(0f, top),
            size = Size(size.width, hPx),
            cornerRadius = corner
        )
        // Filled progress
        val fillW = (size.width * displayFraction).coerceIn(0f, size.width)
        if (fillW > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                topLeft = Offset(0f, top),
                size = Size(fillW, hPx),
                cornerRadius = corner
            )
        }
        // Specular thumb
        drawCircle(
            color = Color.White,
            radius = rPx,
            center = Offset(fillW.coerceIn(rPx, size.width - rPx), yCenter)
        )
    }
}

enum class MainNavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    SEARCH("Search", Icons.Rounded.Search),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

/**
 * Floating iOS Liquid Glass mini-player positioned right above the bottom nav pill.
 */
@Composable
fun GlassMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (colors.isDark) Color(0xCC1E1E24) else Color(0xE6FFFFFF),
                        if (colors.isDark) Color(0xD8121216) else Color(0xD9F2F3F7)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(listOf(colors.glassBorderTop, colors.glassBorderBottom)),
                shape = RoundedCornerShape(24.dp)
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                    onDragEnd = {
                        if (dragAccumulator < -90f) {
                            haptic()
                            onNext()
                        }
                    }
                )
            }
            .clickable {
                haptic()
                onOpenNowPlaying()
            }
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 46.dp, cornerRadius = 13.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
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
                GlassIconButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = onPlayPause,
                    size = 40.dp,
                    iconSize = 22.dp,
                    filled = true
                )
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    onClick = onNext,
                    size = 38.dp,
                    iconSize = 20.dp
                )
            }
            // Progress hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(colors.divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)))
                )
            }
        }
    }
}

/**
 * Floating iOS-inspired translucent bottom navigation pill with spring-animated active indicator.
 */
@Composable
fun FloatingBottomNav(
    selectedTab: MainNavTab,
    onSelect: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val tabs = MainNavTab.entries
    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val activeIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (colors.isDark) Color(0xCC1A1A20) else Color(0xE8FFFFFF),
                            if (colors.isDark) Color(0xE00D0D11) else Color(0xDCF0F1F6)
                        )
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(listOf(colors.glassBorderTop, colors.glassBorderBottom)),
                    shape = RoundedCornerShape(32.dp)
                )
                .padding(5.dp)
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
        ) {
            if (containerWidthPx > 0f) {
                val tabWidthDp = with(density) { (containerWidthPx / tabs.size).toDp() }
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidthDp * activeIndex,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "navPillOffset"
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            if (colors.isDark) Color.White.copy(alpha = 0.14f)
                            else colors.accent.copy(alpha = 0.14f)
                        )
                        .border(
                            0.7.dp,
                            if (colors.isDark) Color.White.copy(alpha = 0.22f)
                            else colors.accent.copy(alpha = 0.28f),
                            RoundedCornerShape(27.dp)
                        )
                )
            }
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val active = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (active) colors.accent else colors.textTertiary,
                        animationSpec = tween(if (colors.animationsEnabled) 200 else 0),
                        label = "tabTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(27.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptic()
                                onSelect(tab)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.2.sp,
                                fontSize = 10.sp
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
