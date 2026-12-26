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
import androidx.compose.ui.draw.shadow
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
 * Ambient background:
 * - Pure AMOLED mode: true OLED #000000 black with only an ultra-subtle optional accent glow aura.
 * - Dark / Light mode: blurred artwork backdrop + rich radial color gradients.
 */
@Composable
fun AmbientArtworkBackground(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    amoledAllowSubtleAura: Boolean = false
) {
    val colors = LocalAuralColors.current
    val blurRadius = (colors.blurIntensity.radiusDp * 2.4f).dp
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        if (colors.isAmoled) {
            if (amoledAllowSubtleAura && colors.glowEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.22f * intensity.coerceAtMost(1.2f)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.26f),
                            radius = size.width * 0.92f
                        )
                    )
                }
            }
        } else {
            if (artworkUri != null) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha((if (colors.isDark) 0.26f else 0.14f) * intensity)
                        .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurRadius) else Modifier)
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = (if (colors.isDark) 0.22f else 0.13f) * intensity),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.18f, h * 0.10f),
                        radius = w * 0.95f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accentSecondary.copy(alpha = (if (colors.isDark) 0.16f else 0.10f) * intensity),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.65f),
                        radius = w * 0.88f
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to colors.background.copy(alpha = if (colors.isDark) 0.40f else 0.28f),
                            1f to colors.background.copy(alpha = if (colors.isDark) 0.88f else 0.72f)
                        )
                    )
            )
        }
    }
}

/**
 * Material 3 Expressive + iOS Glassmorphism + AMOLED card surface.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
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
        targetValue = if (pressed && colors.animationsEnabled) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )
    val bgBrush = when {
        tinted -> Brush.verticalGradient(
            listOf(
                colors.accent.copy(alpha = if (colors.isAmoled) 0.22f else if (colors.isDark) 0.30f else 0.16f),
                if (colors.isAmoled) Color(0xFF0A0A0E) else colors.glassFillBottom
            )
        )
        colors.isAmoled -> Brush.verticalGradient(
            listOf(Color(0xFF0F0F14), Color(0xFF07070A))
        )
        else -> Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }
    val borderBrush = Brush.verticalGradient(
        if (tinted && colors.isAmoled && colors.glowEnabled) {
            listOf(colors.accent.copy(alpha = 0.55f), colors.glassBorderBottom)
        } else {
            listOf(colors.glassBorderTop, colors.glassBorderBottom)
        }
    )
    Box(
        modifier = modifier
            .scale(scale)
            .then(
                if (!colors.isDark) Modifier.shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.06f))
                else Modifier
            )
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
        targetValue = if (pressed && colors.animationsEnabled) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "iconBtnScale"
    )
    val bg = when {
        filled -> Brush.linearGradient(listOf(fillColor, fillColor.copy(alpha = 0.82f)))
        colors.isAmoled -> Brush.verticalGradient(listOf(Color(0xFF15151B), Color(0xFF0A0A0E)))
        else -> Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .then(
                if (filled && colors.glowEnabled) {
                    Modifier.shadow(14.dp, CircleShape, ambientColor = fillColor, spotColor = fillColor)
                } else Modifier
            )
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

/**
 * Material 3 Expressive morphing Play/Pause control:
 * Morphs smoothly between Circle (paused) and rounded squircle (playing) with spring feedback.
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
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && colors.animationsEnabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "playScale"
    )
    val corner by animateDpAsState(
        targetValue = if (isPlaying) size * 0.32f else size / 2f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "playMorph"
    )
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .then(
                if (colors.glowEnabled) {
                    Modifier.shadow(22.dp, shape, ambientColor = colors.accent, spotColor = colors.accent)
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
            )
            .border(1.dp, Color.White.copy(alpha = 0.38f), shape)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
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
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> colors.accent
            colors.isAmoled -> Color(0xFF101016)
            else -> colors.glassFillTop.copy(alpha = if (colors.isDark) 0.18f else 0.78f)
        },
        animationSpec = tween(if (colors.animationsEnabled) 200 else 0),
        label = "pillBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        animationSpec = tween(if (colors.animationsEnabled) 200 else 0),
        label = "pillText"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .border(
                width = 0.8.dp,
                color = if (selected) Color.White.copy(alpha = 0.35f) else colors.glassBorderTop.copy(alpha = 0.55f),
                shape = CircleShape
            )
            .clickable(role = Role.Tab) {
                haptic()
                onClick()
            }
            .padding(horizontal = 15.dp, vertical = 9.dp),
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
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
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
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .then(
                    if (colors.glowEnabled && isLive) Modifier.shadow(6.dp, CircleShape, ambientColor = colors.accent, spotColor = colors.accent)
                    else Modifier
                )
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
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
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
    cornerRadius: Dp = 15.dp,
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
                        if (colors.isAmoled) Color(0xFF0C0C10)
                        else if (colors.isDark) Color(0xFF1A1A22)
                        else Color(0xFFE6E8EF)
                    )
                )
            )
            .border(0.65.dp, colors.glassBorderTop.copy(alpha = 0.40f), shape),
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
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isSelected -> colors.accentSoft
                    isCurrent && colors.isAmoled -> Color(0xFF0E0E14)
                    isCurrent -> colors.glassFillTop.copy(alpha = if (colors.isDark) 0.16f else 0.78f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (isCurrent) Modifier.border(0.7.dp, colors.accent.copy(alpha = 0.45f), shape) else Modifier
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
            ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 52.dp, cornerRadius = 14.dp)
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.52f)),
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
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.divider)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = song.format,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.3.sp),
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
    val thumbRadius by animateDpAsState(if (isDragging) 10.dp else 6.5.dp, label = "thumbR")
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
            color = if (colors.isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.13f),
            topLeft = Offset(0f, top),
            size = Size(size.width, hPx),
            cornerRadius = corner
        )
        val fillW = (size.width * displayFraction).coerceIn(0f, size.width)
        if (fillW > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                topLeft = Offset(0f, top),
                size = Size(fillW, hPx),
                cornerRadius = corner
            )
        }
        if (colors.glowEnabled) {
            drawCircle(
                color = colors.accent.copy(alpha = 0.35f),
                radius = rPx * 1.8f,
                center = Offset(fillW.coerceIn(rPx, size.width - rPx), yCenter)
            )
        }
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
    PROFILE("Profile", Icons.Rounded.Person),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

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
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .then(
                if (colors.glowEnabled && colors.isAmoled) {
                    Modifier.shadow(16.dp, shape, ambientColor = colors.accent.copy(alpha = 0.35f), spotColor = colors.accent.copy(alpha = 0.35f))
                } else if (!colors.isDark) {
                    Modifier.shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.10f))
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    when {
                        colors.isAmoled -> listOf(Color(0xF20D0D12), Color(0xF8050507))
                        colors.isDark -> listOf(Color(0xE020202A), Color(0xE8131319))
                        else -> listOf(Color(0xF2FFFFFF), Color(0xE8F3F4F9))
                    }
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    if (colors.isAmoled && colors.glowEnabled) listOf(colors.accent.copy(alpha = 0.42f), colors.glassBorderBottom)
                    else listOf(colors.glassBorderTop, colors.glassBorderBottom)
                ),
                shape = shape
            )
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
                ArtworkThumbnail(artworkUri = song.displayArtworkUri, size = 48.dp, cornerRadius = 14.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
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
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassIconButton(
                    icon = if (isPlaying) AuralIcons.PauseBold else AuralIcons.PlayBold,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = onPlayPause,
                    size = 42.dp,
                    iconSize = 20.dp,
                    filled = true
                )
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = AuralIcons.NextBold,
                    contentDescription = "Next track",
                    onClick = onNext,
                    size = 38.dp,
                    iconSize = 19.dp
                )
            }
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
    val shape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .then(
                    if (!colors.isDark) Modifier.shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.08f))
                    else Modifier
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        when {
                            colors.isAmoled -> listOf(Color(0xF50B0B10), Color(0xFA030305))
                            colors.isDark -> listOf(Color(0xDE1E1E28), Color(0xEC111117))
                            else -> listOf(Color(0xF2FFFFFF), Color(0xE8F1F2F7))
                        }
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(listOf(colors.glassBorderTop, colors.glassBorderBottom)),
                    shape = shape
                )
                .padding(5.dp)
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
        ) {
            if (containerWidthPx > 0f) {
                val tabWidthDp = with(density) { (containerWidthPx / tabs.size).toDp() }
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidthDp * activeIndex,
                    animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                    label = "navPillOffset"
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(29.dp))
                        .background(
                            if (colors.isAmoled) colors.accent.copy(alpha = 0.20f)
                            else if (colors.isDark) Color.White.copy(alpha = 0.14f)
                            else colors.accent.copy(alpha = 0.14f)
                        )
                        .border(
                            0.8.dp,
                            if (colors.isAmoled || !colors.isDark) colors.accent.copy(alpha = 0.42f)
                            else Color.White.copy(alpha = 0.22f),
                            RoundedCornerShape(29.dp)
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
                            .clip(RoundedCornerShape(29.dp))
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
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.1.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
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
