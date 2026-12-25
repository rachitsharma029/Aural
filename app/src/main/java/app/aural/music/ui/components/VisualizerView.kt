package app.aural.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import app.aural.music.model.VisualizerStyle
import app.aural.music.playback.VisualizerFrame
import app.aural.music.ui.theme.LocalAuralColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Animated audio visualizer supporting Spectrum bars, smooth Waveform, and Nothing-OS Dot Matrix.
 * Uses real Android Visualizer FFT/Waveform data when granted, with a graceful harmonic fallback.
 */
@Composable
fun AudioVisualizerView(
    style: VisualizerStyle,
    frame: VisualizerFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    if (style == VisualizerStyle.OFF) return
    val colors = LocalAuralColors.current
    val phase by rememberInfiniteTransition(label = "vizPhase").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "vizAngle"
    )

    val useLive = frame.isLiveCapture && isPlaying

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val brush = Brush.verticalGradient(
            listOf(colors.accent, colors.accentSecondary)
        )

        when (style) {
            VisualizerStyle.SPECTRUM -> {
                val count = 28
                val gap = w * 0.015f
                val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(3f)
                for (i in 0 until count) {
                    val mag = if (useLive) {
                        val idx = (i * frame.spectrum.size / count).coerceIn(frame.spectrum.indices)
                        frame.spectrum[idx].coerceIn(0.08f, 1f)
                    } else if (isPlaying) {
                        val wave = abs(sin(phase * 1.8f + i * 0.42f)) * 0.55f +
                            abs(sin(phase * 0.9f - i * 0.23f)) * 0.35f + 0.10f
                        wave.coerceIn(0.08f, 0.95f)
                    } else {
                        0.08f
                    }
                    val barH = h * mag
                    val x = i * (barW + gap)
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, (h - barH) / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            VisualizerStyle.WAVEFORM -> {
                val samples = 48
                val path = Path()
                val midY = h / 2f
                val amp = h * 0.40f
                for (i in 0 until samples) {
                    val t = i.toFloat() / (samples - 1)
                    val x = t * w
                    val valNorm = if (useLive) {
                        frame.waveform[i.coerceIn(frame.waveform.indices)]
                    } else if (isPlaying) {
                        (sin(phase * 2.1f + t * 12f) * 0.55f + sin(phase * 1.3f - t * 6.5f) * 0.35f) *
                            sin(t * PI).toFloat()
                    } else {
                        0f
                    }
                    val y = midY + valNorm * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.DOT_MATRIX -> {
                val cols = 20
                val rows = 9
                val cellW = w / cols
                val cellH = h / rows
                val dotRadius = minOf(cellW, cellH) * 0.28f
                for (c in 0 until cols) {
                    val mag = if (useLive) {
                        val idx = (c * frame.spectrum.size / cols).coerceIn(frame.spectrum.indices)
                        frame.spectrum[idx].coerceIn(0.12f, 1f)
                    } else if (isPlaying) {
                        (abs(sin(phase * 1.6f + c * 0.5f)) * 0.65f +
                            abs(sin(phase * 0.8f - c * 0.28f)) * 0.25f + 0.12f).coerceIn(0.12f, 1f)
                    } else {
                        0.16f
                    }
                    val activeRows = (mag * rows).toInt().coerceIn(1, rows)
                    val startRow = (rows - activeRows) / 2
                    for (r in 0 until rows) {
                        val cx = cellW * (c + 0.5f)
                        val cy = cellH * (r + 0.5f)
                        val active = r in startRow until (startRow + activeRows)
                        val dotColor = when {
                            active && (r == startRow || r == startRow + activeRows - 1) && c % 4 == 0 -> colors.accent
                            active -> if (colors.isDark) Color.White.copy(alpha = 0.90f) else colors.accent.copy(alpha = 0.85f)
                            else -> if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
                        }
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }

            VisualizerStyle.OFF -> Unit
        }
    }
}
