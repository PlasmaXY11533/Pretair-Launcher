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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pretair.launcher.R
import com.pretair.launcher.data.LauncherSettings
import com.pretair.launcher.data.UiStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import java.io.File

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
    val cornerRadiusScale: Float = 1.0f,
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
        val glassTintAlpha = (effectiveOpacity * if (isHovered) 0.38f else 0.24f).coerceIn(0.12f, 0.54f)
        val baseTint = when {
            isAccentTinted -> lerp(Color(0xFF141B28), appearance.accent, if (isHovered) 0.34f else 0.20f)
            isHovered -> lerp(Color(0xFF1F2A3C), appearance.accent, 0.18f)
            else -> lerp(Color(0xFF131822), appearance.accent, 0.09f)
        }

        // Specular outer rim: bright top-left light catch -> subtle translucent mid -> colored bottom-right bounce
        val specularRim = if (isHovered) {
            Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.80f),
                0.32f to Color.White.copy(alpha = 0.28f),
                0.68f to appearance.accentBright.copy(alpha = 0.48f),
                1.0f to appearance.accent.copy(alpha = 0.65f)
            )
        } else {
            Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.55f),
                0.28f to Color.White.copy(alpha = 0.14f),
                0.65f to Color.White.copy(alpha = 0.05f),
                1.0f to appearance.accentBright.copy(alpha = if (isAccentTinted) 0.45f else 0.28f)
            )
        }

        val shadowMod = this.shadow(
            elevation = if (isHovered) 18.dp else 10.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.42f),
            spotColor = if (isHovered || isAccentTinted) {
                appearance.accent.copy(alpha = 0.32f)
            } else {
                Color.Black.copy(alpha = 0.48f)
            }
        )

        val hazeMod = if (useHazeBackdrop && appearance.hazeState != null) {
            shadowMod.clip(shape).hazeChild(
                state = appearance.hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = glassTintAlpha)),
                    blurRadius = appearance.glassBlurDp.coerceIn(10f, 36f).dp,
                    noiseFactor = 0.035f
                )
            )
        } else {
            shadowMod.clip(shape).background(baseTint.copy(alpha = (glassTintAlpha + 0.22f).coerceAtMost(0.84f)))
        }

        hazeMod
            // Vertical glass body depth (luminous top meniscus -> clear center -> refracted bottom pool)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (isHovered) 0.22f else 0.14f),
                    0.26f to Color.White.copy(alpha = if (isHovered) 0.07f else 0.04f),
                    0.72f to Color.Transparent,
                    1.0f to lerp(Color.Black, appearance.accent, 0.22f).copy(alpha = if (isHovered) 0.14f else 0.18f)
                )
            )
            // Diagonal optical sheen reflection across the curved glass pane
            .background(
                Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = if (isHovered) 0.18f else 0.11f),
                    0.38f to Color.White.copy(alpha = 0.02f),
                    0.58f to Color.Transparent,
                    1.0f to appearance.accentBright.copy(alpha = if (isHovered) 0.12f else 0.06f)
                )
            )
            // Crisp inner top edge bevel (gives real 3D glass thickness)
            .drawWithContent {
                drawContent()
                val topInset = borderWidth.toPx().coerceAtLeast(1f) + 1f
                drawLine(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.18f to Color.White.copy(alpha = if (isHovered) 0.42f else 0.26f),
                        0.5f to Color.White.copy(alpha = if (isHovered) 0.55f else 0.34f),
                        0.82f to Color.White.copy(alpha = if (isHovered) 0.24f else 0.12f),
                        1.0f to Color.Transparent
                    ),
                    start = Offset(0f, topInset),
                    end = Offset(size.width, topInset),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            .border(width = borderWidth, brush = specularRim, shape = shape)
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

val Ndot77FontFamily: FontFamily = FontFamily(
    Font(resId = R.font.ndot_77, weight = FontWeight.Normal)
)

private fun resolveFontFamily(settings: LauncherSettings): FontFamily {
    return when (settings.fontId) {
        "system" -> FontFamily.SansSerif
        "mono" -> FontFamily.Monospace
        "custom" -> {
            val file = settings.customFontPath?.let { File(it) }?.takeIf { it.exists() }
            if (file != null) {
                runCatching {
                    FontFamily(android.graphics.Typeface.createFromFile(file))
                }.getOrDefault(Ndot77FontFamily)
            } else {
                Ndot77FontFamily
            }
        }
        else -> Ndot77FontFamily
    }
}

private fun buildPretairTypography(fontFamily: FontFamily, fontScale: Float, isDotFont: Boolean): Typography {
    // Dot-matrix fonts (like Ndot 77) have slightly larger visual x-height and wider glyphs,
    // so we gently balance font size & letter-spacing while preserving crisp VR readability.
    val baseFactor = (if (isDotFont) 0.94f else 1.0f) * fontScale.coerceIn(0.85f, 1.25f)
    val trackBoost = if (isDotFont) 0.35f else 0f

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.Bold,
            fontSize = (26f * baseFactor).sp,
            lineHeight = (33f * baseFactor).sp,
            letterSpacing = (trackBoost - 0.1f).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (20f * baseFactor).sp,
            lineHeight = (27f * baseFactor).sp,
            letterSpacing = trackBoost.sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (16f * baseFactor).sp,
            lineHeight = (22f * baseFactor).sp,
            letterSpacing = trackBoost.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14.5f * baseFactor).sp,
            lineHeight = (21f * baseFactor).sp,
            letterSpacing = (trackBoost * 0.6f).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * baseFactor).sp,
            lineHeight = (19.5f * baseFactor).sp,
            letterSpacing = (trackBoost * 0.5f).sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.Medium,
            fontSize = (13.5f * baseFactor).sp,
            lineHeight = (19f * baseFactor).sp,
            letterSpacing = (trackBoost * 0.7f).sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.Medium,
            fontSize = (12f * baseFactor).sp,
            lineHeight = (16.5f * baseFactor).sp,
            letterSpacing = (0.2f + trackBoost * 0.6f).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = if (isDotFont) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (10.5f * baseFactor).sp,
            lineHeight = (14f * baseFactor).sp,
            letterSpacing = (0.4f + trackBoost * 0.6f).sp
        )
    )
}

@Composable
fun PretairTheme(
    settings: LauncherSettings = LauncherSettings(),
    hazeState: HazeState? = null,
    content: @Composable () -> Unit
) {
    val fontFamily = remember(settings.fontId, settings.customFontPath) {
        resolveFontFamily(settings)
    }
    val typography = remember(fontFamily, settings.fontScale, settings.fontId) {
        val isDot = settings.fontId == "ndot77" || settings.fontId.isBlank()
        buildPretairTypography(fontFamily, settings.fontScale, isDot)
    }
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
            cornerRadiusScale = settings.cornerRadiusScale.coerceIn(0.25f, 1.4f),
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

    val strings = remember(settings.appLanguage) { stringsForLanguage(settings.appLanguage) }
    CompositionLocalProvider(
        LocalPretairAppearance provides appearance,
        LocalPretairStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
