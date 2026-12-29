package app.aural.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aural.music.ui.theme.LocalAuralColors

/**
 * High-precision, crisp geometric vector iconography matching Aural's minimal red-black identity.
 */
object AuralIcons {

    val AuralWaveMark: ImageVector by lazy {
        ImageVector.Builder("AuralWaveMark", 24.dp, 24.dp, 24f, 24f).apply {
            val fill = SolidColor(Color.White)
            // Five symmetric rounded audio pulse bars matching the app launcher icon
            path(fill = fill) {
                moveTo(4.0f, 10.2f); arcTo(1.2f, 1.2f, 0f, false, true, 6.4f, 10.2f)
                lineTo(6.4f, 13.8f); arcTo(1.2f, 1.2f, 0f, false, true, 4.0f, 13.8f); close()
            }
            path(fill = fill) {
                moveTo(7.4f, 7.2f); arcTo(1.2f, 1.2f, 0f, false, true, 9.8f, 7.2f)
                lineTo(9.8f, 16.8f); arcTo(1.2f, 1.2f, 0f, false, true, 7.4f, 16.8f); close()
            }
            path(fill = fill) {
                moveTo(10.8f, 4.2f); arcTo(1.2f, 1.2f, 0f, false, true, 13.2f, 4.2f)
                lineTo(13.2f, 19.8f); arcTo(1.2f, 1.2f, 0f, false, true, 10.8f, 19.8f); close()
            }
            path(fill = fill) {
                moveTo(14.2f, 7.2f); arcTo(1.2f, 1.2f, 0f, false, true, 16.6f, 7.2f)
                lineTo(16.6f, 16.8f); arcTo(1.2f, 1.2f, 0f, false, true, 14.2f, 16.8f); close()
            }
            path(fill = fill) {
                moveTo(17.6f, 10.2f); arcTo(1.2f, 1.2f, 0f, false, true, 20.0f, 10.2f)
                lineTo(20.0f, 13.8f); arcTo(1.2f, 1.2f, 0f, false, true, 17.6f, 13.8f); close()
            }
        }.build()
    }

    val PlayBold: ImageVector by lazy {
        ImageVector.Builder("PlayBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(7.6f, 4.85f)
                curveTo(7.6f, 3.62f, 8.95f, 2.87f, 10.0f, 3.52f)
                lineTo(19.65f, 10.67f)
                curveTo(20.6f, 11.28f, 20.6f, 12.72f, 19.65f, 13.33f)
                lineTo(10.0f, 20.48f)
                curveTo(8.95f, 21.13f, 7.6f, 20.38f, 7.6f, 19.15f)
                close()
            }
        }.build()
    }

    val PauseBold: ImageVector by lazy {
        ImageVector.Builder("PauseBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6.4f, 5.0f)
                curveTo(6.4f, 4.0f, 7.15f, 3.25f, 8.15f, 3.25f)
                lineTo(9.35f, 3.25f)
                curveTo(10.35f, 3.25f, 11.1f, 4.0f, 11.1f, 5.0f)
                lineTo(11.1f, 19.0f)
                curveTo(11.1f, 20.0f, 10.35f, 20.75f, 9.35f, 20.75f)
                lineTo(8.15f, 20.75f)
                curveTo(7.15f, 20.75f, 6.4f, 20.0f, 6.4f, 19.0f)
                close()
                moveTo(12.9f, 5.0f)
                curveTo(12.9f, 4.0f, 13.65f, 3.25f, 14.65f, 3.25f)
                lineTo(15.85f, 3.25f)
                curveTo(16.85f, 3.25f, 17.6f, 4.0f, 17.6f, 5.0f)
                lineTo(17.6f, 19.0f)
                curveTo(17.6f, 20.0f, 16.85f, 20.75f, 15.85f, 20.75f)
                lineTo(14.65f, 20.75f)
                curveTo(13.65f, 20.75f, 12.9f, 20.0f, 12.9f, 19.0f)
                close()
            }
        }.build()
    }

    val NextBold: ImageVector by lazy {
        ImageVector.Builder("NextBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4.2f, 6.4f)
                curveTo(4.2f, 5.32f, 5.38f, 4.66f, 6.3f, 5.24f)
                lineTo(13.1f, 9.7f)
                lineTo(13.1f, 6.4f)
                curveTo(13.1f, 5.32f, 14.28f, 4.66f, 15.2f, 5.24f)
                lineTo(21.15f, 10.68f)
                curveTo(21.85f, 11.3f, 21.85f, 12.7f, 21.15f, 13.32f)
                lineTo(15.2f, 18.76f)
                curveTo(14.28f, 19.34f, 13.1f, 18.68f, 13.1f, 17.6f)
                lineTo(13.1f, 14.3f)
                lineTo(6.3f, 18.76f)
                curveTo(5.38f, 19.34f, 4.2f, 18.68f, 4.2f, 17.6f)
                close()
            }
        }.build()
    }

    val PrevBold: ImageVector by lazy {
        ImageVector.Builder("PrevBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19.8f, 6.4f)
                curveTo(19.8f, 5.32f, 18.62f, 4.66f, 17.7f, 5.24f)
                lineTo(10.9f, 9.7f)
                lineTo(10.9f, 6.4f)
                curveTo(10.9f, 5.32f, 9.72f, 4.66f, 8.8f, 5.24f)
                lineTo(2.85f, 10.68f)
                curveTo(2.15f, 11.3f, 2.15f, 12.7f, 2.85f, 13.32f)
                lineTo(8.8f, 18.76f)
                curveTo(9.72f, 19.34f, 10.9f, 18.68f, 10.9f, 17.6f)
                lineTo(10.9f, 14.3f)
                lineTo(17.7f, 18.76f)
                curveTo(18.62f, 19.34f, 19.8f, 18.68f, 19.8f, 17.6f)
                close()
            }
        }.build()
    }

    val HeartBold: ImageVector by lazy {
        ImageVector.Builder("HeartBold", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12.0f, 20.6f)
                curveTo(11.58f, 20.6f, 11.18f, 20.44f, 10.86f, 20.18f)
                curveTo(6.0f, 16.18f, 2.8f, 13.18f, 2.8f, 9.28f)
                curveTo(2.8f, 6.18f, 5.22f, 3.8f, 8.12f, 3.8f)
                curveTo(9.82f, 3.8f, 11.2f, 4.62f, 12.0f, 5.94f)
                curveTo(12.8f, 4.62f, 14.18f, 3.8f, 15.88f, 3.8f)
                curveTo(18.78f, 3.8f, 21.2f, 6.18f, 21.2f, 9.28f)
                curveTo(21.2f, 13.18f, 18.0f, 16.18f, 13.14f, 20.18f)
                curveTo(12.82f, 20.44f, 12.42f, 20.6f, 12.0f, 20.6f)
                close()
            }
        }.build()
    }

    /** Clean steaming chai cup vector for Buy Me A Chai. */
    val ChaiCup: ImageVector by lazy {
        ImageVector.Builder("ChaiCup", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Cup body
                moveTo(4.0f, 9.5f)
                lineTo(16.5f, 9.5f)
                lineTo(16.5f, 14.5f)
                curveTo(16.5f, 17.5f, 14.1f, 19.6f, 11.2f, 19.6f)
                lineTo(9.3f, 19.6f)
                curveTo(6.4f, 19.6f, 4.0f, 17.5f, 4.0f, 14.5f)
                close()
                // Handle
                moveTo(16.5f, 11.0f)
                lineTo(18.4f, 11.0f)
                curveTo(20.0f, 11.0f, 21.0f, 12.0f, 21.0f, 13.4f)
                curveTo(21.0f, 14.8f, 20.0f, 15.8f, 18.4f, 15.8f)
                lineTo(16.5f, 15.8f)
                // Steam wisps
                moveTo(8.0f, 6.6f)
                curveTo(8.0f, 5.4f, 9.0f, 5.1f, 8.6f, 3.6f)
                moveTo(12.2f, 6.6f)
                curveTo(12.2f, 5.4f, 13.2f, 5.1f, 12.8f, 3.6f)
                // Saucer
                moveTo(4.5f, 21.3f)
                lineTo(16.0f, 21.3f)
            }
        }.build()
    }

    /** Crisp minimal GitHub icon mark. */
    val GitHubMark: ImageVector by lazy {
        ImageVector.Builder("GitHubMark", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(12.0f, 2.0f)
                curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                curveTo(2.0f, 16.42f, 4.87f, 20.17f, 8.84f, 21.5f)
                curveTo(9.34f, 21.58f, 9.52f, 21.28f, 9.52f, 21.02f)
                curveTo(9.52f, 20.78f, 9.51f, 20.14f, 9.51f, 19.3f)
                curveTo(6.73f, 19.91f, 6.14f, 17.96f, 6.14f, 17.96f)
                curveTo(5.68f, 16.81f, 5.03f, 16.5f, 5.03f, 16.5f)
                curveTo(4.12f, 15.88f, 5.1f, 15.9f, 5.1f, 15.9f)
                curveTo(6.1f, 15.97f, 6.63f, 16.93f, 6.63f, 16.93f)
                curveTo(7.52f, 18.45f, 8.97f, 18.01f, 9.54f, 17.76f)
                curveTo(9.63f, 17.11f, 9.89f, 16.67f, 10.18f, 16.42f)
                curveTo(7.95f, 16.17f, 5.62f, 15.31f, 5.62f, 11.48f)
                curveTo(5.62f, 10.39f, 6.01f, 9.5f, 6.65f, 8.8f)
                curveTo(6.55f, 8.55f, 6.2f, 7.53f, 6.75f, 6.15f)
                curveTo(6.75f, 6.15f, 7.59f, 5.88f, 9.5f, 7.17f)
                curveTo(10.3f, 6.95f, 11.15f, 6.84f, 12.0f, 6.84f)
                curveTo(12.85f, 6.84f, 13.7f, 6.95f, 14.5f, 7.17f)
                curveTo(16.41f, 5.88f, 17.25f, 6.15f, 17.25f, 6.15f)
                curveTo(17.8f, 7.53f, 17.45f, 8.55f, 17.35f, 8.8f)
                curveTo(17.99f, 9.5f, 18.38f, 10.39f, 18.38f, 11.48f)
                curveTo(18.38f, 15.32f, 16.04f, 16.16f, 13.81f, 16.41f)
                curveTo(14.17f, 16.72f, 14.49f, 17.33f, 14.49f, 18.26f)
                curveTo(14.49f, 19.6f, 14.48f, 20.68f, 14.48f, 21.02f)
                curveTo(14.48f, 21.29f, 14.66f, 21.6f, 15.17f, 21.5f)
                curveTo(19.14f, 20.16f, 22.0f, 16.42f, 22.0f, 12.0f)
                curveTo(22.0f, 6.48f, 17.52f, 2.0f, 12.0f, 2.0f)
                close()
            }
        }.build()
    }

    /** Crisp minimal Instagram camera icon mark. */
    val InstagramMark: ImageVector by lazy {
        ImageVector.Builder("InstagramMark", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 3.0f)
                lineTo(16.5f, 3.0f)
                curveTo(19.0f, 3.0f, 21.0f, 5.0f, 21.0f, 7.5f)
                lineTo(21.0f, 16.5f)
                curveTo(21.0f, 19.0f, 19.0f, 21.0f, 16.5f, 21.0f)
                lineTo(7.5f, 21.0f)
                curveTo(5.0f, 21.0f, 3.0f, 19.0f, 3.0f, 16.5f)
                lineTo(3.0f, 7.5f)
                curveTo(3.0f, 5.0f, 5.0f, 3.0f, 7.5f, 3.0f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f
            ) {
                moveTo(12.0f, 8.2f)
                arcTo(3.8f, 3.8f, 0f, true, true, 11.99f, 8.2f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(17.2f, 6.0f)
                arcTo(1.1f, 1.1f, 0f, true, true, 17.19f, 6.0f)
                close()
            }
        }.build()
    }
}

/**
 * Crisp solid minimal icon badge themed cleanly with the active accent color.
 */
@Composable
fun GlowingIconBadge(
    icon: ImageVector,
    tint: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuralColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (colors.isDark) tint.copy(alpha = 0.16f) else tint.copy(alpha = 0.12f))
            .border(0.8.dp, tint.copy(alpha = 0.28f), shape),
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

data class CategoryVisual(
    val icon: ImageVector,
    val color: Color
)

fun categoryVisualForGenre(genre: String, accentColor: Color = Color(0xFFFF1F3D)): CategoryVisual {
    val g = genre.lowercase()
    val icon = when {
        "rock" in g || "metal" in g || "punk" in g -> Icons.Rounded.Whatshot
        "pop" in g || "dance" in g -> Icons.Rounded.AutoAwesome
        "hip" in g || "rap" in g || "trap" in g -> Icons.Rounded.GraphicEq
        "elec" in g || "edm" in g || "house" in g || "techno" in g -> Icons.Rounded.Headphones
        "jazz" in g || "blues" in g || "soul" in g || "r&b" in g -> Icons.Rounded.NightlightRound
        "class" in g || "piano" in g || "soundtrack" in g || "ambient" in g -> Icons.Rounded.Piano
        "lo-fi" in g || "lofi" in g || "chill" in g || "indie" in g -> Icons.Rounded.Radio
        "podcast" in g || "audio" in g -> Icons.AutoMirrored.Rounded.QueueMusic
        "album" in g -> Icons.Rounded.Album
        else -> Icons.Rounded.MusicNote
    }
    return CategoryVisual(icon, accentColor)
}
