package app.aural.music.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.aural.music.R
import app.aural.music.model.AccentPreset
import app.aural.music.model.BlurIntensity
import app.aural.music.model.ThemeMode

/**
 * Bundled Inter v4 static typeface — SF Pro Display-style neo-grotesque
 * with razor-sharp bold display proportions across Android 7.0–16 offline.
 */
val AuralDisplayFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

@Immutable
data class AuralColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val background: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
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
    val accentGlow: Color,
    val divider: Color,
    val danger: Color,
    val success: Color,
    val blurIntensity: BlurIntensity,
    val animationsEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val glowEnabled: Boolean
)

val LocalAuralColors = staticCompositionLocalOf {
    AuralColors(
        isDark = true,
        isAmoled = true,
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF08080A),
        surfaceCard = Color(0xFF0A0A0E),
        glassFillTop = Color(0x1CFFFFFF),
        glassFillBottom = Color(0x0AFFFFFF),
        glassBorderTop = Color(0x36FFFFFF),
        glassBorderBottom = Color(0x12FFFFFF),
        glassHighlight = Color(0x22FFFFFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xC7FFFFFF),
        textTertiary = Color(0x80FFFFFF),
        accent = Color(0xFFFF375F),
        accentSecondary = Color(0xFF0A84FF),
        accentSoft = Color(0x2BFF375F),
        accentGlow = Color(0x66FF375F),
        divider = Color(0x1FFFFFFF),
        danger = Color(0xFFFF453A),
        success = Color(0xFF30D158),
        blurIntensity = BlurIntensity.MEDIUM,
        animationsEnabled = true,
        hapticsEnabled = true,
        glowEnabled = true
    )
}

private val AuralTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 41.sp,
        letterSpacing = (-1.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 37.sp,
        letterSpacing = (-1.1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.9).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.25).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = AuralDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.75.sp,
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
    glowEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isDark = when (themeMode) {
        ThemeMode.AMOLED -> true
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val useMaterialYou = accentPreset == AccentPreset.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val matYouScheme = if (useMaterialYou) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val targetAccent = when {
        matYouScheme != null -> matYouScheme.primary
        accentPreset == AccentPreset.DYNAMIC -> dynamicPrimary
        else -> Color(accentPreset.colorHex)
    }
    val targetSecondary = when {
        matYouScheme != null -> matYouScheme.tertiary
        accentPreset == AccentPreset.DYNAMIC -> dynamicSecondary
        else -> shiftHueSlightly(targetAccent)
    }

    val animMs = if (animationsEnabled) 450 else 0
    val accent = animateColorAsState(targetAccent, tween(animMs), label = "accent").value
    val accentSecondary = animateColorAsState(targetSecondary, tween(animMs), label = "accent2").value

    val glassAlpha = blurIntensity.glassAlpha
    val auralColors = when {
        isAmoled -> AuralColors(
            isDark = true,
            isAmoled = true,
            background = Color(0xFF000000),
            surfaceElevated = Color(0xFF070709),
            surfaceCard = Color(0xFF0B0B0F),
            glassFillTop = Color(0x20FFFFFF),
            glassFillBottom = Color(0x09FFFFFF),
            glassBorderTop = Color(0x36FFFFFF),
            glassBorderBottom = Color(0x10FFFFFF),
            glassHighlight = Color(0x1FFFFFFF),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xCCFFFFFF),
            textTertiary = Color(0x88FFFFFF),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = accent.copy(alpha = 0.22f),
            accentGlow = if (glowEnabled) accent.copy(alpha = 0.45f) else Color.Transparent,
            divider = Color(0x1DFFFFFF),
            danger = Color(0xFFFF453A),
            success = Color(0xFF30D158),
            blurIntensity = blurIntensity,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = glowEnabled
        )
        isDark -> AuralColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF0C0C12),
            surfaceElevated = Color(0xFF16161F),
            surfaceCard = Color(0xFF1C1C26),
            glassFillTop = Color.White.copy(alpha = (glassAlpha * 0.92f).coerceAtMost(0.28f)),
            glassFillBottom = Color.White.copy(alpha = glassAlpha * 0.45f),
            glassBorderTop = Color.White.copy(alpha = 0.26f),
            glassBorderBottom = Color.White.copy(alpha = 0.08f),
            glassHighlight = Color.White.copy(alpha = 0.16f),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xC2FFFFFF),
            textTertiary = Color(0x7AFFFFFF),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = accent.copy(alpha = 0.22f),
            accentGlow = if (glowEnabled) accent.copy(alpha = 0.32f) else Color.Transparent,
            divider = Color.White.copy(alpha = 0.10f),
            danger = Color(0xFFFF453A),
            success = Color(0xFF30D158),
            blurIntensity = blurIntensity,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = glowEnabled
        )
        else -> AuralColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF3F4F8),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceCard = Color(0xFFFFFFFF),
            glassFillTop = Color.White.copy(alpha = (0.76f + glassAlpha * 0.4f).coerceAtMost(0.95f)),
            glassFillBottom = Color.White.copy(alpha = (0.60f + glassAlpha * 0.4f).coerceAtMost(0.88f)),
            glassBorderTop = Color.White.copy(alpha = 0.96f),
            glassBorderBottom = Color.Black.copy(alpha = 0.07f),
            glassHighlight = Color.White.copy(alpha = 0.72f),
            textPrimary = Color(0xFF0A0A0E),
            textSecondary = Color(0xB80A0A0E),
            textTertiary = Color(0x780A0A0E),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = accent.copy(alpha = 0.14f),
            accentGlow = if (glowEnabled) accent.copy(alpha = 0.24f) else Color.Transparent,
            divider = Color.Black.copy(alpha = 0.07f),
            danger = Color(0xFFD70015),
            success = Color(0xFF248A3D),
            blurIntensity = blurIntensity,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = glowEnabled
        )
    }

    val materialScheme = when {
        matYouScheme != null && isAmoled -> matYouScheme.copy(
            background = Color.Black,
            surface = Color(0xFF070709),
            surfaceVariant = Color(0xFF101014),
            primary = accent,
            secondary = accentSecondary
        )
        matYouScheme != null -> matYouScheme
        isDark -> darkColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceElevated,
            surfaceVariant = auralColors.surfaceCard,
            onPrimary = Color.White,
            onBackground = auralColors.textPrimary,
            onSurface = auralColors.textPrimary,
            error = auralColors.danger
        )
        else -> lightColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceElevated,
            surfaceVariant = auralColors.surfaceCard,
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

private fun shiftHueSlightly(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        ),
        hsv
    )
    hsv[0] = (hsv[0] + 34f) % 360f
    hsv[1] = hsv[1].coerceIn(0.45f, 0.90f)
    hsv[2] = hsv[2].coerceIn(0.75f, 0.98f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
