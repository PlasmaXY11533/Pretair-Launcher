package com.pretair.launcher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pretair.launcher.data.LauncherSettings
import com.pretair.launcher.data.UiStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

data class AccentPreset(
    val name: String,
    val hex: Long
)

object PretairColors {
    val Background = Color(0xFF121418)
    val BackgroundDeep = Color(0xFF0D0F13)
    val Surface = Color(0xFF1E222A)
    val SurfaceHover = Color(0xFF262C38)
    val SurfaceElevated = Color(0xFF181C23)
    val SurfaceVariant = Color(0xFF252A34)
    val Border = Color(0xFF2B313E)
    val BorderSubtle = Color(0xFF232833)

    val Accent = Color(0xFF4C8DFF)
    val AccentSoft = Color(0x294C8DFF)
    val AccentBright = Color(0xFF7CABFF)

    val TextPrimary = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFF9AA4B5)
    val TextMuted = Color(0xFF6B7485)

    val Success = Color(0xFF34D399)
    val SuccessSoft = Color(0x2234D399)
    val Warning = Color(0xFFFBBF24)
    val WarningSoft = Color(0x22FBBF24)
    val Danger = Color(0xFFF87171)
    val DangerSoft = Color(0x24F87171)
    val VrBadge = Color(0xFF818CF8)
    val VrBadgeSoft = Color(0x29818CF8)

    val AccentPresets = listOf(
        AccentPreset("Horizon", 0xFF4C8DFF),
        AccentPreset("Violet", 0xFF8B5CF6),
        AccentPreset("Cyan", 0xFF22D3EE),
        AccentPreset("Emerald", 0xFF34D399),
        AccentPreset("Coral", 0xFFFF6B6B),
        AccentPreset("Amber", 0xFFF59E0B),
        AccentPreset("Rose", 0xFFF472B6),
        AccentPreset("Silver", 0xFF94A3B8)
    )

    val BackgroundPresets = listOf(
        AccentPreset("Obsidian", 0xFF121418),
        AccentPreset("Midnight", 0xFF0E1525),
        AccentPreset("Deep Space", 0xFF141022),
        AccentPreset("Abyssal", 0xFF0D1B1E),
        AccentPreset("Forest", 0xFF0E1A14),
        AccentPreset("Plum", 0xFF1C101A),
        AccentPreset("Charcoal", 0xFF1A1614),
        AccentPreset("OLED Black", 0xFF07080A)
    )
}

@Immutable
data class PretairAppearance(
    val uiStyle: UiStyle = UiStyle.MATERIAL3,
    val accent: Color = PretairColors.Accent,
    val accentBright: Color = PretairColors.AccentBright,
    val accentSoft: Color = PretairColors.AccentSoft,
    val tonalBackground: Color = PretairColors.Background,
    val tonalSurface: Color = PretairColors.Surface,
    val tonalSurfaceHover: Color = PretairColors.SurfaceHover,
    val tonalSurfaceElevated: Color = PretairColors.SurfaceElevated,
    val tonalBorder: Color = PretairColors.Border,
    val uiScale: Float = 1.0f,
    val iconScale: Float = 1.15f,
    val tintIconsWithAccent: Boolean = false,
    val surfaceOpacity: Float = 0.92f,
    val glassBlurDp: Float = 22f,
    val hazeState: HazeState? = null
) {
    val isLiquidGlass: Boolean
        get() = uiStyle == UiStyle.LIQUID_GLASS
}

val LocalPretairAppearance = staticCompositionLocalOf { PretairAppearance() }

fun Modifier.pretairSurface(
    appearance: PretairAppearance,
    shape: Shape,
    isHovered: Boolean = false,
    isAccentTinted: Boolean = false,
    useHazeBackdrop: Boolean = true,
    borderWidth: Dp = if (isHovered) 2.dp else 1.dp
): Modifier {
    val effectiveOpacity = appearance.surfaceOpacity.coerceIn(0.22f, 1.0f)

    return if (appearance.isLiquidGlass) {
        val glassTintAlpha = (effectiveOpacity * if (isHovered) 0.42f else 0.30f).coerceIn(0.14f, 0.58f)
        val baseTint = when {
            isAccentTinted -> lerp(Color(0xFF1A2230), appearance.accent, if (isHovered) 0.34f else 0.22f)
            isHovered -> lerp(Color(0xFF263042), appearance.accent, 0.16f)
            else -> lerp(Color(0xFF1B202A), appearance.accent, 0.08f)
        }
        val specularBrush = if (isHovered) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.60f),
                    appearance.accentBright.copy(alpha = 0.55f),
                    appearance.accent.copy(alpha = 0.45f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.08f),
                    appearance.accent.copy(alpha = if (isAccentTinted) 0.36f else 0.18f)
                )
            )
        }

        val hazeMod = if (useHazeBackdrop && appearance.hazeState != null) {
            this.clip(shape).hazeChild(
                state = appearance.hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = glassTintAlpha)),
                    blurRadius = appearance.glassBlurDp.coerceIn(8f, 36f).dp,
                    noiseFactor = 0.02f
                )
            )
        } else {
            this.clip(shape).background(baseTint.copy(alpha = (glassTintAlpha + 0.25f).coerceAtMost(0.88f)))
        }

        hazeMod
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isHovered) 0.16f else 0.10f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Black.copy(alpha = 0.08f)
                    )
                )
            )
            .border(width = borderWidth, brush = specularBrush, shape = shape)
    } else {
        // Modern Material 3 Expressive tonal surface
        val baseSurface = when {
            isHovered -> appearance.tonalSurfaceHover
            isAccentTinted -> lerp(appearance.tonalSurface, appearance.accent, 0.10f)
            else -> appearance.tonalSurface
        }.copy(alpha = effectiveOpacity)

        val borderColor = when {
            isHovered -> appearance.accent
            isAccentTinted -> appearance.accent.copy(alpha = 0.35f)
            else -> appearance.tonalBorder
        }

        this
            .clip(shape)
            .background(baseSurface)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (isHovered) appearance.accent.copy(alpha = 0.12f)
                        else if (isAccentTinted) appearance.accent.copy(alpha = 0.07f)
                        else Color.White.copy(alpha = 0.025f),
                        Color.Transparent
                    )
                )
            )
            .border(width = borderWidth, color = borderColor, shape = shape)
    }
}

private val PretairTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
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
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun PretairTheme(
    settings: LauncherSettings = LauncherSettings(),
    hazeState: HazeState? = null,
    content: @Composable () -> Unit
) {
    val appearance = remember(settings, hazeState) {
        val accent = Color(settings.accentColorHex)
        val baseBg = Color(settings.backgroundColorHex)
        val accentBright = lerp(accent, Color.White, 0.28f)
        val tonalBg = lerp(baseBg, accent, 0.03f)
        val tonalSurface = lerp(lerp(baseBg, Color.White, 0.065f), accent, 0.055f)
        val tonalSurfaceHover = lerp(lerp(baseBg, Color.White, 0.115f), accent, 0.11f)
        val tonalSurfaceElevated = lerp(lerp(baseBg, Color.White, 0.045f), accent, 0.045f)
        val tonalBorder = lerp(lerp(baseBg, Color.White, 0.14f), accent, 0.14f)

        PretairAppearance(
            uiStyle = settings.uiStyle,
            accent = accent,
            accentBright = accentBright,
            accentSoft = accent.copy(alpha = 0.18f),
            tonalBackground = tonalBg,
            tonalSurface = tonalSurface,
            tonalSurfaceHover = tonalSurfaceHover,
            tonalSurfaceElevated = tonalSurfaceElevated,
            tonalBorder = tonalBorder,
            uiScale = settings.uiScale.coerceIn(0.8f, 1.3f),
            iconScale = settings.iconScale.coerceIn(0.85f, 1.4f),
            tintIconsWithAccent = settings.tintIconsWithAccent,
            surfaceOpacity = settings.surfaceOpacity.coerceIn(0.25f, 1.0f),
            glassBlurDp = settings.glassBlurDp.coerceIn(8f, 36f),
            hazeState = hazeState
        )
    }

    val colorScheme = remember(appearance) {
        darkColorScheme(
            primary = appearance.accent,
            onPrimary = Color.White,
            primaryContainer = lerp(Color(0xFF1A2233), appearance.accent, 0.32f),
            onPrimaryContainer = lerp(appearance.accent, Color.White, 0.72f),
            secondary = PretairColors.VrBadge,
            onSecondary = Color(0xFF101322),
            secondaryContainer = Color(0xFF272D45),
            onSecondaryContainer = Color(0xFFDDE1FF),
            background = appearance.tonalBackground,
            onBackground = PretairColors.TextPrimary,
            surface = appearance.tonalSurface,
            onSurface = PretairColors.TextPrimary,
            surfaceVariant = appearance.tonalSurfaceHover,
            onSurfaceVariant = PretairColors.TextSecondary,
            outline = appearance.tonalBorder,
            outlineVariant = PretairColors.BorderSubtle,
            error = PretairColors.Danger,
            onError = Color(0xFF2B0B0B)
        )
    }

    CompositionLocalProvider(LocalPretairAppearance provides appearance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PretairTypography,
            content = content
        )
    }
}
