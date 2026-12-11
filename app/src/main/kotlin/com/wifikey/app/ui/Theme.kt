package com.wifikey.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * WifiKey — "Obsidian Precision" Design System Tokens.
 * Deep navy-black surfaces paired with Electric Cyan & Vault Emerald accents.
 */
object WkColors {
    // Surfaces
    val BgAbyss = Color(0xFF060B14)
    val BgDeepNavy = Color(0xFF0A1222)
    val SurfaceObsidian = Color(0xFF0E172A)
    val SurfaceElevated = Color(0xFF14213B)
    val SurfaceInteractive = Color(0xFF192948)
    val SurfaceInput = Color(0xFF09101E)

    // Primary — Electric Cyan
    val CyanPrimary = Color(0xFF38BDF8)
    val CyanDeep = Color(0xFF0284C7)
    val CyanBright = Color(0xFF7DD3FC)
    val CyanContainer = Color(0xFF0C2D48)
    val CyanGlow = Color(0x2E38BDF8)

    // Secondary — Vault Emerald
    val EmeraldPrimary = Color(0xFF10B981)
    val EmeraldBright = Color(0xFF34D399)
    val EmeraldDeep = Color(0xFF059669)
    val EmeraldContainer = Color(0xFF073327)
    val EmeraldGlow = Color(0x2E10B981)

    // Tertiary — Diamond Amber & Nagad Brand
    val AmberDiamond = Color(0xFFFBBF24)
    val AmberDeep = Color(0xFFD97706)
    val AmberContainer = Color(0xFF362407)
    val NagadOrange = Color(0xFFF6921E)
    val NagadContainer = Color(0xFF382008)
    val BkashPink = Color(0xFFE2136E)
    val BkashContainer = Color(0xFF3B0D24)
    val RocketPurple = Color(0xFF8C3494)
    val RocketContainer = Color(0xFF2E1233)

    // Semantic Error
    val ErrorCoral = Color(0xFFF87171)
    val ErrorDeep = Color(0xFFDC2626)
    val ErrorContainer = Color(0xFF3B1219)

    // Typography Hierarchy
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    // Borders & Glass Highlights
    val BorderSubtle = Color(0xFF1E2D4A)
    val BorderHighlight = Color(0xFF2D446E)
    val GlassHighlightTop = Color(0x24FFFFFF)

    // Gradients
    val PrimaryGradient = Brush.linearGradient(listOf(CyanPrimary, CyanDeep))
    val EmeraldGradient = Brush.linearGradient(listOf(EmeraldBright, EmeraldDeep))
    val AmberGradient = Brush.linearGradient(listOf(AmberDiamond, AmberDeep))
    val CardBorderBrush = Brush.verticalGradient(listOf(GlassHighlightTop, BorderSubtle))
    val VaultCardBorderBrush = Brush.verticalGradient(listOf(EmeraldBright.copy(alpha = 0.45f), BorderSubtle))
    val CyanCardBorderBrush = Brush.verticalGradient(listOf(CyanPrimary.copy(alpha = 0.55f), BorderSubtle))
    val AmberGradientBorderBrush = Brush.verticalGradient(listOf(AmberDiamond.copy(alpha = 0.5f), BorderSubtle))
}

object WkDimens {
    val RadiusXs = 8.dp
    val RadiusSm = 10.dp
    val RadiusMd = 14.dp
    val RadiusLg = 18.dp
    val RadiusXl = 22.dp
    val Radius2Xl = 26.dp

    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 20.dp
    val Space2Xl = 24.dp
}

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = WkColors.CyanPrimary,
    onPrimary = Color(0xFF041E30),
    primaryContainer = WkColors.CyanContainer,
    onPrimaryContainer = WkColors.CyanBright,
    secondary = WkColors.EmeraldBright,
    onSecondary = Color(0xFF03281D),
    secondaryContainer = WkColors.EmeraldContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = WkColors.AmberDiamond,
    onTertiary = Color(0xFF3B2100),
    tertiaryContainer = WkColors.AmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = WkColors.BgAbyss,
    onBackground = WkColors.TextPrimary,
    surface = WkColors.SurfaceObsidian,
    onSurface = WkColors.TextPrimary,
    surfaceVariant = WkColors.SurfaceElevated,
    onSurfaceVariant = WkColors.TextSecondary,
    outline = WkColors.BorderSubtle,
    outlineVariant = WkColors.BorderHighlight,
    error = WkColors.ErrorCoral,
    onError = Color(0xFF450A0A),
    errorContainer = WkColors.ErrorContainer,
    onErrorContainer = Color(0xFFFECACA),
)

private val WkTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val WkShapes = Shapes(
    extraSmall = RoundedCornerShape(WkDimens.RadiusXs),
    small = RoundedCornerShape(WkDimens.RadiusSm),
    medium = RoundedCornerShape(WkDimens.RadiusMd),
    large = RoundedCornerShape(WkDimens.RadiusLg),
    extraLarge = RoundedCornerShape(WkDimens.RadiusXl),
)

@Composable
fun WifiKeyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianDarkColorScheme,
        typography = WkTypography,
        shapes = WkShapes,
        content = content,
    )
}
