package app.aural.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.aural.music.model.AccentPreset
import app.aural.music.model.BlurIntensity
import app.aural.music.model.ThemeMode

@Immutable
data class AuralColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceElevated: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentSoft: Color,
    val divider: Color,
    val danger: Color,
    val blurIntensity: BlurIntensity,
    val animationsEnabled: Boolean,
    val hapticsEnabled: Boolean
)

val LocalAuralColors = staticCompositionLocalOf {
    AuralColors(
        isDark = true,
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF141418),
        glassFillTop = Color(0x30FFFFFF),
        glassFillBottom = Color(0x16FFFFFF),
        glassBorderTop = Color(0x47FFFFFF),
        glassBorderBottom = Color(0x12FFFFFF),
        glassHighlight = Color(0x28FFFFFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xB8FFFFFF),
        textTertiary = Color(0x70FFFFFF),
        accent = Color(0xFFFF3B30),
        accentSecondary = Color(0xFF4DA6FF),
        accentSoft = Color(0x33FF3B30),
        divider = Color(0x1FFFFFFF),
        danger = Color(0xFFFF453A),
        blurIntensity = BlurIntensity.MEDIUM,
        animationsEnabled = true,
        hapticsEnabled = true
    )
}

private val AuralTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.0.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun AuralTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    dynamicPrimary: Color,
    dynamicSecondary: Color,
    blurIntensity: BlurIntensity,
    animationsEnabled: Boolean,
    hapticsEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val targetAccent = if (accentPreset == AccentPreset.DYNAMIC) dynamicPrimary else Color(accentPreset.colorHex)
    val targetSecondary = if (accentPreset == AccentPreset.DYNAMIC) dynamicSecondary else targetAccent.copy(alpha = 0.72f)
    val animDuration = if (animationsEnabled) 550 else 0
    val accent = animateColorAsState(targetAccent, tween(animDuration), label = "accent").value
    val accentSecondary = animateColorAsState(targetSecondary, tween(animDuration), label = "accent2").value

    val glassAlpha = blurIntensity.glassAlpha
    val auralColors = if (isDark) {
        AuralColors(
            isDark = true,
            background = Color(0xFF000000),
            surfaceElevated = Color(0xFF101014),
            glassFillTop = Color.White.copy(alpha = glassAlpha * 0.88f),
            glassFillBottom = Color.White.copy(alpha = glassAlpha * 0.42f),
            glassBorderTop = Color.White.copy(alpha = 0.28f),
            glassBorderBottom = Color.White.copy(alpha = 0.08f),
            glassHighlight = Color.White.copy(alpha = 0.14f),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xBFFFFFFF),
            textTertiary = Color(0x73FFFFFF),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = accent.copy(alpha = 0.22f),
            divider = Color.White.copy(alpha = 0.10f),
            danger = Color(0xFFFF453A),
            blurIntensity = blurIntensity,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled
        )
    } else {
        AuralColors(
            isDark = false,
            background = Color(0xFFF4F5F8),
            surfaceElevated = Color(0xFFFFFFFF),
            glassFillTop = Color.White.copy(alpha = (0.68f + glassAlpha * 0.5f).coerceAtMost(0.92f)),
            glassFillBottom = Color.White.copy(alpha = (0.50f + glassAlpha * 0.4f).coerceAtMost(0.82f)),
            glassBorderTop = Color.White.copy(alpha = 0.90f),
            glassBorderBottom = Color.Black.copy(alpha = 0.08f),
            glassHighlight = Color.White.copy(alpha = 0.65f),
            textPrimary = Color(0xFF0E0E11),
            textSecondary = Color(0xB30E0E11),
            textTertiary = Color(0x700E0E11),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = accent.copy(alpha = 0.15f),
            divider = Color.Black.copy(alpha = 0.08f),
            danger = Color(0xFFD70015),
            blurIntensity = blurIntensity,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled
        )
    }

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceElevated,
            onPrimary = Color.White,
            onBackground = auralColors.textPrimary,
            onSurface = auralColors.textPrimary,
            error = auralColors.danger
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceElevated,
            onPrimary = Color.White,
            onBackground = auralColors.textPrimary,
            onSurface = auralColors.textPrimary,
            error = auralColors.danger
        )
    }

    CompositionLocalProvider(LocalAuralColors provides auralColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AuralTypography,
            content = content
        )
    }
}
