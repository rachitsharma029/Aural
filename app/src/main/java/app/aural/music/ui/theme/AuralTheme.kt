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
import androidx.compose.runtime.remember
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
import app.aural.music.model.AppFontPreset
import app.aural.music.model.BlurIntensity
import app.aural.music.model.ThemeMode

/**
 * Bundled SIL OFL offline static font families (API 24–36 compatible).
 */
val AuralDisplayFont = FontFamily(
    Font(R.font.inter_medium, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.Medium),
    Font(R.font.inter_bold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private val OutfitFont = FontFamily(
    Font(R.font.outfit_medium, FontWeight.Normal),
    Font(R.font.outfit_semibold, FontWeight.Medium),
    Font(R.font.outfit_bold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
    Font(R.font.outfit_extrabold, FontWeight.ExtraBold)
)

private val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Normal),
    Font(R.font.space_grotesk_semibold, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
    Font(R.font.space_grotesk_bold, FontWeight.ExtraBold)
)

private val PlusJakartaFont = FontFamily(
    Font(R.font.plus_jakarta_medium, FontWeight.Normal),
    Font(R.font.plus_jakarta_semibold, FontWeight.Medium),
    Font(R.font.plus_jakarta_bold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_extrabold, FontWeight.ExtraBold)
)

private val SoraFont = FontFamily(
    Font(R.font.sora_medium, FontWeight.Normal),
    Font(R.font.sora_semibold, FontWeight.Medium),
    Font(R.font.sora_bold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
    Font(R.font.sora_extrabold, FontWeight.ExtraBold)
)

private val JetBrainsMonoFont = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Normal),
    Font(R.font.jetbrains_mono_semibold, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
    Font(R.font.jetbrains_mono_bold, FontWeight.ExtraBold)
)

fun fontFamilyForPreset(preset: AppFontPreset): FontFamily = when (preset) {
    AppFontPreset.INTER -> AuralDisplayFont
    AppFontPreset.OUTFIT -> OutfitFont
    AppFontPreset.SPACE_GROTESK -> SpaceGroteskFont
    AppFontPreset.PLUS_JAKARTA -> PlusJakartaFont
    AppFontPreset.SORA -> SoraFont
    AppFontPreset.JETBRAINS_MONO -> JetBrainsMonoFont
    AppFontPreset.SYSTEM -> FontFamily.Default
}

@Immutable
data class AuralColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val background: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val borderSubtle: Color,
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
        surfaceElevated = Color(0xFF0A0A0C),
        surfaceCard = Color(0xFF111114),
        surfaceSubtle = Color(0xFF1B1B20),
        borderSubtle = Color(0xFF232329),
        glassFillTop = Color(0xFF111114),
        glassFillBottom = Color(0xFF111114),
        glassBorderTop = Color(0xFF232329),
        glassBorderBottom = Color(0xFF232329),
        glassHighlight = Color(0xFF1B1B20),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB8B8C0),
        textTertiary = Color(0xFF7D7D87),
        accent = Color(0xFFFF1F3D),
        accentSecondary = Color(0xFFFF5269),
        accentSoft = Color(0xFF290C11),
        accentGlow = Color.Transparent,
        divider = Color(0xFF1F1F24),
        danger = Color(0xFFFF3B30),
        success = Color(0xFF30D158),
        blurIntensity = BlurIntensity.LOW,
        animationsEnabled = true,
        hapticsEnabled = true,
        glowEnabled = false
    )
}

/**
 * Dynamic bold typography scale applied across all Material 3 components,
 * dialogs, menus, buttons, tabs, lists, lyrics, and headings.
 */
private fun buildAuralTypography(preset: AppFontPreset): Typography {
    val family = fontFamilyForPreset(preset)
    val scale = when (preset) {
        AppFontPreset.JETBRAINS_MONO -> 0.89f
        AppFontPreset.SORA -> 0.94f
        else -> 1.0f
    }
    val trackTight = if (preset == AppFontPreset.JETBRAINS_MONO) 0.55f else 1.0f
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (36f * scale).sp,
            lineHeight = (40f * scale).sp,
            letterSpacing = (-1.2f * trackTight).sp
        ),
        displayMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (32f * scale).sp,
            lineHeight = (36f * scale).sp,
            letterSpacing = (-1.0f * trackTight).sp
        ),
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (30f * scale).sp,
            lineHeight = (35f * scale).sp,
            letterSpacing = (-0.9f * trackTight).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (27f * scale).sp,
            lineHeight = (32f * scale).sp,
            letterSpacing = (-0.75f * trackTight).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * scale).sp,
            lineHeight = (27f * scale).sp,
            letterSpacing = (-0.5f * trackTight).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (19f * scale).sp,
            lineHeight = (24f * scale).sp,
            letterSpacing = (-0.35f * trackTight).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * scale).sp,
            lineHeight = (25f * scale).sp,
            letterSpacing = (-0.4f * trackTight).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (16f * scale).sp,
            lineHeight = (21f * scale).sp,
            letterSpacing = (-0.25f * trackTight).sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (14f * scale).sp,
            lineHeight = (19f * scale).sp,
            letterSpacing = (-0.2f * trackTight).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * scale).sp,
            lineHeight = (21f * scale).sp,
            letterSpacing = (-0.2f * trackTight).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * scale).sp,
            lineHeight = (18f * scale).sp,
            letterSpacing = (-0.1f * trackTight).sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * scale).sp,
            lineHeight = (16f * scale).sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (14f * scale).sp,
            lineHeight = (18f * scale).sp,
            letterSpacing = (-0.1f * trackTight).sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (12f * scale).sp,
            lineHeight = (15f * scale).sp,
            letterSpacing = 0.1.sp,
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (10.5f * scale).sp,
            lineHeight = (13f * scale).sp,
            letterSpacing = (if (preset == AppFontPreset.JETBRAINS_MONO) 0.25f else 0.6f).sp,
            fontFeatureSettings = "tnum"
        )
    )
}

@Composable
fun AuralTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    fontPreset: AppFontPreset = AppFontPreset.INTER,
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
        ThemeMode.AMOLED, ThemeMode.DARK -> true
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
        else -> blendColors(targetAccent, Color.White, 0.24f)
    }

    val animMs = if (animationsEnabled) 280 else 0
    val accent = animateColorAsState(targetAccent, tween(animMs), label = "accent").value
    val accentSecondary = animateColorAsState(targetSecondary, tween(animMs), label = "accent2").value

    // Minimal pure-black + accent surface system (default: Obsidian #000000 + Crimson Red #FF1F3D)
    val auralColors = when {
        isAmoled -> AuralColors(
            isDark = true,
            isAmoled = true,
            background = Color(0xFF000000),
            surfaceElevated = Color(0xFF0A0A0C),
            surfaceCard = Color(0xFF111114),
            surfaceSubtle = Color(0xFF1B1B20),
            borderSubtle = blendColors(Color(0xFF1F1F24), accent, 0.14f),
            glassFillTop = Color(0xFF111114),
            glassFillBottom = Color(0xFF111114),
            glassBorderTop = blendColors(Color(0xFF1F1F24), accent, 0.14f),
            glassBorderBottom = blendColors(Color(0xFF1F1F24), accent, 0.14f),
            glassHighlight = Color(0xFF1B1B20),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFB8B8C0),
            textTertiary = Color(0xFF7D7D87),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = blendColors(Color(0xFF101013), accent, 0.18f),
            accentGlow = Color.Transparent,
            divider = Color(0xFF1E1E24),
            danger = Color(0xFFFF3B30),
            success = Color(0xFF30D158),
            blurIntensity = BlurIntensity.LOW,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = false
        )
        isDark -> AuralColors(
            isDark = true,
            isAmoled = false,
            background = Color(0xFF0E0E12),
            surfaceElevated = Color(0xFF18181E),
            surfaceCard = Color(0xFF1E1E25),
            surfaceSubtle = Color(0xFF2A2A34),
            borderSubtle = blendColors(Color(0xFF2A2A34), accent, 0.12f),
            glassFillTop = Color(0xFF1A1A21),
            glassFillBottom = Color(0xFF1A1A21),
            glassBorderTop = blendColors(Color(0xFF2A2A34), accent, 0.12f),
            glassBorderBottom = blendColors(Color(0xFF2A2A34), accent, 0.12f),
            glassHighlight = Color(0xFF2A2A34),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFC5C5CE),
            textTertiary = Color(0xFF8E8E98),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = blendColors(Color(0xFF1E1E25), accent, 0.22f),
            accentGlow = Color.Transparent,
            divider = Color(0xFF2C2C36),
            danger = Color(0xFFFF453A),
            success = Color(0xFF30D158),
            blurIntensity = BlurIntensity.LOW,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = false
        )
        else -> AuralColors(
            isDark = false,
            isAmoled = false,
            background = Color(0xFFF2F2F7),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceCard = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFE5E5EA),
            borderSubtle = Color(0xFFDADAE2),
            glassFillTop = Color(0xFFFFFFFF),
            glassFillBottom = Color(0xFFFFFFFF),
            glassBorderTop = Color(0xFFDADAE2),
            glassBorderBottom = Color(0xFFDADAE2),
            glassHighlight = Color(0xFFE5E5EA),
            textPrimary = Color(0xFF000000),
            textSecondary = Color(0xFF48484A),
            textTertiary = Color(0xFF8E8E93),
            accent = accent,
            accentSecondary = accentSecondary,
            accentSoft = blendColors(Color(0xFFFFFFFF), accent, 0.14f),
            accentGlow = Color.Transparent,
            divider = Color(0xFFE2E2E8),
            danger = Color(0xFFD70015),
            success = Color(0xFF248A3D),
            blurIntensity = BlurIntensity.LOW,
            animationsEnabled = animationsEnabled,
            hapticsEnabled = hapticsEnabled,
            glowEnabled = false
        )
    }

    val materialScheme = when {
        matYouScheme != null && isAmoled -> matYouScheme.copy(
            background = Color.Black,
            surface = Color(0xFF141418),
            surfaceVariant = Color(0xFF1E1E24),
            primary = accent,
            secondary = accentSecondary
        )
        matYouScheme != null -> matYouScheme
        isDark -> darkColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceCard,
            surfaceVariant = auralColors.surfaceSubtle,
            onPrimary = Color.White,
            onBackground = auralColors.textPrimary,
            onSurface = auralColors.textPrimary,
            error = auralColors.danger
        )
        else -> lightColorScheme(
            primary = accent,
            secondary = accentSecondary,
            background = auralColors.background,
            surface = auralColors.surfaceCard,
            surfaceVariant = auralColors.surfaceSubtle,
            onPrimary = Color.White,
            onBackground = auralColors.textPrimary,
            onSurface = auralColors.textPrimary,
            error = auralColors.danger
        )
    }

    val typography = remember(fontPreset) { buildAuralTypography(fontPreset) }

    CompositionLocalProvider(LocalAuralColors provides auralColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            content = content
        )
    }
}

private fun blendColors(base: Color, tint: Color, fraction: Float): Color {
    val inv = 1f - fraction
    return Color(
        red = base.red * inv + tint.red * fraction,
        green = base.green * inv + tint.green * fraction,
        blue = base.blue * inv + tint.blue * fraction,
        alpha = 1f
    )
}
