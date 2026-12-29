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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.abs
import kotlin.math.sin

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
 * Clean solid opaque background — NO blur, NO frosted wash, NO glassmorphism.
 */
@Composable
fun AmbientArtworkBackground(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    amoledAllowSubtleAura: Boolean = false
) {
    val colors = LocalAuralColors.current
    Box(modifier = modifier.fillMaxSize().background(colors.background))
}

/**
 * GPU-accelerated 120Hz-friendly spring press bounce modifier.
 */
@Composable
fun Modifier.auralPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    val colors = LocalAuralColors.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && colors.animationsEnabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Drop-in animated click modifier with spring bounce, subtle accent ripple, and haptic tick.
 */
fun Modifier.auralAnimatedClick(
    pressedScale: Float = 0.96f,
    role: Role? = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    this
        .auralPressScale(interactionSource, pressedScale)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(color = colors.accent.copy(alpha = 0.22f)),
            role = role
        ) {
            haptic()
            onClick()
        }
}

/**
 * Clean solid minimal rounded card with 120Hz spring press bounce and subtle ripple.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tinted: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = if (tinted) colors.accentSoft else colors.surfaceCard
    val borderColor = if (tinted) colors.accent.copy(alpha = 0.45f) else colors.borderSubtle

    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.auralPressScale(interactionSource, 0.97f) else Modifier)
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.06f), spotColor = Color.Black.copy(alpha = 0.05f))
                } else Modifier
            )
            .clip(shape)
            .background(bgColor, shape)
            .border(width = 0.8.dp, color = borderColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = colors.accent.copy(alpha = 0.20f)),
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
    Box(
        modifier = modifier
            .size(size)
            .auralPressScale(interactionSource, 0.88f)
            .clip(CircleShape)
            .background(if (filled) fillColor else colors.surfaceSubtle, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (filled) Color.White.copy(alpha = 0.30f) else colors.accent.copy(alpha = 0.24f)),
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

/**
 * Bold solid morphing Play/Pause control (Circle <-> Squircle) with 120Hz spring bounce.
 */
@Composable
fun ExpressivePlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    iconSize: Dp = 36.dp
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val corner by animateDpAsState(
        targetValue = if (isPlaying) size * 0.30f else size / 2f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "playMorph"
    )
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .auralPressScale(interactionSource, 0.90f)
            .clip(shape)
            .background(colors.accent, shape)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.28f)),
                role = Role.Button
            ) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) AuralIcons.PauseBold else AuralIcons.PlayBold,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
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
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surfaceSubtle,
        animationSpec = tween(if (colors.animationsEnabled) 180 else 0),
        label = "pillBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textPrimary,
        animationSpec = tween(if (colors.animationsEnabled) 180 else 0),
        label = "pillText"
    )
    Row(
        modifier = modifier
            .auralPressScale(interactionSource, 0.92f)
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (selected) Color.White.copy(alpha = 0.26f) else colors.accent.copy(alpha = 0.22f)),
                role = Role.Tab
            ) {
                haptic()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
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
            initialValue = 0.50f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "dotAlpha"
        ).value
    } else 1f

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = pulse))
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textSecondary
        )
    }
}

@Composable
fun MiniEqualizerBars(
    isPlaying: Boolean,
    tint: Color = LocalAuralColors.current.accent,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val phase = if (isPlaying && colors.animationsEnabled) {
        rememberInfiniteTransition(label = "eqBars").animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "eqPhase"
        ).value
    } else 0f

    Canvas(modifier = modifier.size(width = 18.dp, height = 16.dp)) {
        val barW = size.width / 5f
        for (i in 0 until 3) {
            val frac = if (isPlaying) {
                (0.30f + 0.65f * abs(sin(phase + i * 1.15f))).coerceIn(0.25f, 1f)
            } else 0.28f
            val h = size.height * frac
            val x = i * barW * 1.85f
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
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
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.accent,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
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
            .background(colors.surfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AuralIcons.AuralWaveMark,
            contentDescription = null,
            tint = colors.accent.copy(alpha = 0.72f),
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
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .auralPressScale(interactionSource, 0.975f)
            .clip(shape)
            .background(
                when {
                    isSelected -> colors.accentSoft
                    isCurrent -> colors.surfaceCard
                    else -> Color.Transparent
                }
            )
            .then(
                if (isCurrent) Modifier.border(0.9.dp, colors.accent.copy(alpha = 0.5f), shape) else Modifier
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.accent.copy(alpha = 0.16f)),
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
            ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 52.dp, cornerRadius = 13.dp)
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    MiniEqualizerBars(isPlaying = isPlaying, tint = colors.accent)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isCurrent) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = song.format,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.2.sp),
                        color = colors.textTertiary
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        if (song.isFavorite && !selectionMode) {
            Icon(
                imageVector = AuralIcons.HeartBold,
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
    val trackHeight by animateDpAsState(if (isDragging) 10.dp else 6.dp, label = "trackH")
    val thumbRadius by animateDpAsState(if (isDragging) 10.dp else 7.dp, label = "thumbR")
    val density = LocalDensity.current

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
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

        drawRoundRect(
            color = colors.surfaceSubtle,
            topLeft = Offset(0f, top),
            size = Size(size.width, hPx),
            cornerRadius = corner
        )
        val fillW = (size.width * displayFraction).coerceIn(0f, size.width)
        if (fillW > 0f) {
            drawRoundRect(
                color = colors.accent,
                topLeft = Offset(0f, top),
                size = Size(fillW, hPx),
                cornerRadius = corner
            )
        }
        drawCircle(
            color = if (colors.isDark) Color.White else colors.accent,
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
 * Clean solid opaque mini-player bar (zero glass/blur).
 */
@Composable
fun GlassMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val haptic = rememberAuralHaptic()
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .shadow(if (colors.isDark) 8.dp else 10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.18f))
            .clip(shape)
            .background(colors.surfaceElevated, shape)
            .border(width = 0.9.dp, color = colors.borderSubtle, shape = shape)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                    onDragEnd = {
                        if (dragAccumulator < -90f) {
                            haptic(); onNext()
                        } else if (dragAccumulator > 90f) {
                            haptic(); onPrevious()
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
                ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 48.dp, cornerRadius = 12.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPlaying) {
                            MiniEqualizerBars(isPlaying = true, tint = colors.accent, modifier = Modifier.size(14.dp, 12.dp))
                        }
                    }
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassIconButton(
                    icon = if (isPlaying) AuralIcons.PauseBold else AuralIcons.PlayBold,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = onPlayPause,
                    size = 40.dp,
                    iconSize = 19.dp,
                    filled = true
                )
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = AuralIcons.NextBold,
                    contentDescription = "Next track",
                    onClick = onNext,
                    size = 38.dp,
                    iconSize = 18.dp
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(colors.surfaceSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(colors.accent)
                )
            }
        }
    }
}

/**
 * Clean solid opaque bottom navigation bar (zero translucency/glass).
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
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(if (colors.isDark) 6.dp else 10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.14f))
                .clip(shape)
                .background(colors.surfaceElevated, shape)
                .border(width = 0.9.dp, color = colors.borderSubtle, shape = shape)
                .padding(5.dp)
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
        ) {
            if (containerWidthPx > 0f) {
                val tabWidthDp = with(density) { (containerWidthPx / tabs.size).toDp() }
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidthDp * activeIndex,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                    label = "navPillOffset"
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(25.dp))
                        .background(colors.accentSoft)
                )
            }
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val active = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (active) colors.accent else colors.textTertiary,
                        animationSpec = tween(if (colors.animationsEnabled) 180 else 0),
                        label = "tabTint"
                    )
                    val tabInteraction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .auralPressScale(tabInteraction, 0.90f)
                            .clip(RoundedCornerShape(25.dp))
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = ripple(color = colors.accent.copy(alpha = 0.20f)),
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
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.ExtraBold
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
