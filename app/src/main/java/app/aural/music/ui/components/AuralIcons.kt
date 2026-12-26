package app.aural.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aural.music.ui.theme.LocalAuralColors

/**
 * Custom bold, rounded iOS SF-Symbols-inspired music iconography.
 */
object AuralIcons {

    val PlayBold: ImageVector by lazy {
        ImageVector.Builder("PlayBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(7.2f, 4.9f)
                curveTo(7.2f, 3.6f, 8.65f, 2.8f, 9.75f, 3.5f)
                lineTo(20.1f, 10.6f)
                curveTo(21.1f, 11.25f, 21.1f, 12.75f, 20.1f, 13.4f)
                lineTo(9.75f, 20.5f)
                curveTo(8.65f, 21.2f, 7.2f, 20.4f, 7.2f, 19.1f)
                close()
            }
        }.build()
    }

    val PauseBold: ImageVector by lazy {
        ImageVector.Builder("PauseBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6.2f, 4.8f)
                curveTo(6.2f, 3.9f, 6.9f, 3.2f, 7.8f, 3.2f)
                lineTo(9.4f, 3.2f)
                curveTo(10.3f, 3.2f, 11.0f, 3.9f, 11.0f, 4.8f)
                lineTo(11.0f, 19.2f)
                curveTo(11.0f, 20.1f, 10.3f, 20.8f, 9.4f, 20.8f)
                lineTo(7.8f, 20.8f)
                curveTo(6.9f, 20.8f, 6.2f, 20.1f, 6.2f, 19.2f)
                close()
                moveTo(13.0f, 4.8f)
                curveTo(13.0f, 3.9f, 13.7f, 3.2f, 14.6f, 3.2f)
                lineTo(16.2f, 3.2f)
                curveTo(17.1f, 3.2f, 17.8f, 3.9f, 17.8f, 4.8f)
                lineTo(17.8f, 19.2f)
                curveTo(17.8f, 20.1f, 17.1f, 20.8f, 16.2f, 20.8f)
                lineTo(14.6f, 20.8f)
                curveTo(13.7f, 20.8f, 13.0f, 20.1f, 13.0f, 19.2f)
                close()
            }
        }.build()
    }

    val NextBold: ImageVector by lazy {
        ImageVector.Builder("NextBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4.0f, 6.2f)
                curveTo(4.0f, 5.1f, 5.2f, 4.4f, 6.1f, 5.0f)
                lineTo(13.2f, 9.8f)
                lineTo(13.2f, 6.2f)
                curveTo(13.2f, 5.1f, 14.4f, 4.4f, 15.3f, 5.0f)
                lineTo(21.4f, 10.7f)
                curveTo(22.1f, 11.3f, 22.1f, 12.7f, 21.4f, 13.3f)
                lineTo(15.3f, 19.0f)
                curveTo(14.4f, 19.6f, 13.2f, 18.9f, 13.2f, 17.8f)
                lineTo(13.2f, 14.2f)
                lineTo(6.1f, 19.0f)
                curveTo(5.2f, 19.6f, 4.0f, 18.9f, 4.0f, 17.8f)
                close()
            }
        }.build()
    }

    val PrevBold: ImageVector by lazy {
        ImageVector.Builder("PrevBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20.0f, 6.2f)
                curveTo(20.0f, 5.1f, 18.8f, 4.4f, 17.9f, 5.0f)
                lineTo(10.8f, 9.8f)
                lineTo(10.8f, 6.2f)
                curveTo(10.8f, 5.1f, 9.6f, 4.4f, 8.7f, 5.0f)
                lineTo(2.6f, 10.7f)
                curveTo(1.9f, 11.3f, 1.9f, 12.7f, 2.6f, 13.3f)
                lineTo(8.7f, 19.0f)
                curveTo(9.6f, 19.6f, 10.8f, 18.9f, 10.8f, 17.8f)
                lineTo(10.8f, 14.2f)
                lineTo(17.9f, 19.0f)
                curveTo(18.8f, 19.6f, 20.0f, 18.9f, 20.0f, 17.8f)
                close()
            }
        }.build()
    }

    val HeartBold: ImageVector by lazy {
        ImageVector.Builder("HeartBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12.0f, 20.6f)
                curveTo(11.6f, 20.6f, 11.2f, 20.45f, 10.9f, 20.2f)
                curveTo(6.0f, 16.2f, 2.8f, 13.2f, 2.8f, 9.3f)
                curveTo(2.8f, 6.2f, 5.2f, 3.8f, 8.1f, 3.8f)
                curveTo(9.8f, 3.8f, 11.2f, 4.6f, 12.0f, 5.9f)
                curveTo(12.8f, 4.6f, 14.2f, 3.8f, 15.9f, 3.8f)
                curveTo(18.8f, 3.8f, 21.2f, 6.2f, 21.2f, 9.3f)
                curveTo(21.2f, 13.2f, 18.0f, 16.2f, 13.1f, 20.2f)
                curveTo(12.8f, 20.45f, 12.4f, 20.6f, 12.0f, 20.6f)
                close()
            }
        }.build()
    }

    val WaveformBold: ImageVector by lazy {
        ImageVector.Builder("WaveformBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                // 5 crisp rounded capsule bars
                moveTo(3.5f, 10.0f); lineTo(5.5f, 10.0f); lineTo(5.5f, 14.0f); lineTo(3.5f, 14.0f); close()
                moveTo(7.4f, 6.0f); lineTo(9.4f, 6.0f); lineTo(9.4f, 18.0f); lineTo(7.4f, 18.0f); close()
                moveTo(11.1f, 3.5f); lineTo(13.1f, 3.5f); lineTo(13.1f, 20.5f); lineTo(11.1f, 20.5f); close()
                moveTo(14.8f, 7.2f); lineTo(16.8f, 7.2f); lineTo(16.8f, 16.8f); lineTo(14.8f, 16.8f); close()
                moveTo(18.5f, 10.0f); lineTo(20.5f, 10.0f); lineTo(20.5f, 14.0f); lineTo(18.5f, 14.0f); close()
            }
        }.build()
    }

    val VinylBold: ImageVector by lazy {
        ImageVector.Builder("VinylBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2.5f)
                curveTo(6.75f, 2.5f, 2.5f, 6.75f, 2.5f, 12f)
                curveTo(2.5f, 17.25f, 6.75f, 21.5f, 12f, 21.5f)
                curveTo(17.25f, 21.5f, 21.5f, 17.25f, 21.5f, 12f)
                curveTo(21.5f, 6.75f, 17.25f, 2.5f, 12f, 2.5f)
                close()
                moveTo(12f, 15.2f)
                curveTo(10.23f, 15.2f, 8.8f, 13.77f, 8.8f, 12f)
                curveTo(8.8f, 10.23f, 10.23f, 8.8f, 12f, 8.8f)
                curveTo(13.77f, 8.8f, 15.2f, 10.23f, 15.2f, 12f)
                curveTo(15.2f, 13.77f, 13.77f, 15.2f, 12f, 15.2f)
                close()
            }
        }.build()
    }
}

/**
 * Glowing icon container optimized for AMOLED pure-black surfaces and Material 3 Expressive cards.
 */
@Composable
fun GlowingIconBadge(
    icon: ImageVector,
    tint: Color,
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (colors.glowEnabled && colors.isDark) {
            Canvas(modifier = Modifier.size(size * 1.45f)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(tint.copy(alpha = if (colors.isAmoled) 0.34f else 0.22f), Color.Transparent)
                    )
                )
            }
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.14f))
                .border(0.75.dp, tint.copy(alpha = if (colors.isAmoled) 0.50f else 0.30f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

data class CategoryVisual(
    val icon: ImageVector,
    val color: Color
)

fun categoryVisualForGenre(genre: String): CategoryVisual {
    val g = genre.lowercase()
    return when {
        "rock" in g || "metal" in g || "punk" in g -> CategoryVisual(Icons.Rounded.Whatshot, Color(0xFFFF453A))
        "pop" in g || "dance" in g -> CategoryVisual(Icons.Rounded.AutoAwesome, Color(0xFFFF375F))
        "hip" in g || "rap" in g || "trap" in g -> CategoryVisual(Icons.Rounded.GraphicEq, Color(0xFFFF9F0A))
        "elec" in g || "edm" in g || "house" in g || "techno" in g -> CategoryVisual(Icons.Rounded.Headphones, Color(0xFF32D2E6))
        "jazz" in g || "blues" in g || "soul" in g || "r&b" in g -> CategoryVisual(Icons.Rounded.NightlightRound, Color(0xFFBF5AF2))
        "class" in g || "piano" in g || "soundtrack" in g || "ambient" in g -> CategoryVisual(Icons.Rounded.Piano, Color(0xFF64D2FF))
        "lo-fi" in g || "lofi" in g || "chill" in g || "indie" in g -> CategoryVisual(Icons.Rounded.Radio, Color(0xFF30D158))
        "podcast" in g || "audio" in g -> CategoryVisual(Icons.Rounded.QueueMusic, Color(0xFF5E5CE6))
        "album" in g -> CategoryVisual(Icons.Rounded.Album, Color(0xFFFF6B35))
        else -> CategoryVisual(Icons.Rounded.MusicNote, Color(0xFF0A84FF))
    }
}
