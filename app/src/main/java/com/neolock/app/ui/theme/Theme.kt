package com.neolock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.neolock.app.R

object NeoColors {
    // Deep matte obsidian canvas
    val Bg0 = Color(0xFF0E0F14)
    val Bg1 = Color(0xFF16171F)
    val Bg2 = Color(0xFF1C1E27)

    // Raised & inset tactile surfaces
    val Surface = Color(0xFF1C1E27)
    val SurfaceRaisedTop = Color(0xFF252732)
    val SurfaceRaisedBottom = Color(0xFF1A1B23)
    val SurfaceButtonTop = Color(0xFF2A2D3A)
    val SurfaceButtonBottom = Color(0xFF1C1E26)
    val SurfaceInset = Color(0xFF111218)
    val SurfaceInsetDeep = Color(0xFF0C0D12)
    val SurfaceDialog = Color(0xFF1E202A)

    // Subtle light/dark bevel strokes
    val BevelLight = Color(0x1CFFFFFF)
    val BevelMid = Color(0x0AFFFFFF)
    val BevelDark = Color(0x55000000)

    // Primary accent — luminous orange
    val Orange = Color(0xFFFF7F2A)
    val OrangeBright = Color(0xFFFFA45E)
    val OrangeDeep = Color(0xFFE0590B)
    val OrangeGlow = Color(0xFFFF8C3A)
    val OrangeSoft = Color(0x29FF7F2A)
    val OrangeThumbCore = Color(0xFFFFECE0)

    // Secondary semantic accents (matching restrained cool-teal security indicator)
    val Mint = Color(0xFF45E0C2)
    val Amber = Color(0xFFF5B642)
    val Danger = Color(0xFFFF5C6C)

    // Legacy semantic aliases kept minimal for clean readability
    val Cyan = Orange
    val Violet = OrangeDeep
    val Pink = Danger

    // Crisp typography hierarchy
    val TextPrimary = Color(0xFFF4F5F9)
    val TextSecondary = Color(0xFF9EA5BA)
    val TextTertiary = Color(0xFF686F85)

    // High-contrast ink on bright orange surfaces
    val OnBrand = Color(0xFF1A0C03)
}

@OptIn(ExperimentalTextApi::class)
val NeoSans: FontFamily = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)),
    ),
)

@OptIn(ExperimentalTextApi::class)
val NeoMono: FontFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

val BrandBrush: Brush
    get() = Brush.linearGradient(listOf(NeoColors.OrangeBright, NeoColors.Orange, NeoColors.OrangeDeep))

val RaisedCardBrush: Brush
    get() = Brush.verticalGradient(listOf(NeoColors.SurfaceRaisedTop, NeoColors.SurfaceRaisedBottom))

val RaisedButtonBrush: Brush
    get() = Brush.verticalGradient(listOf(NeoColors.SurfaceButtonTop, NeoColors.SurfaceButtonBottom))

val CardBevelStroke: Brush
    get() = Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color(0x0BFFFFFF), Color(0x1F000000)))

val ControlBevelStroke: Brush
    get() = Brush.verticalGradient(listOf(Color(0x24FFFFFF), Color(0x08FFFFFF), Color(0x26000000)))

val InsetBevelStroke: Brush
    get() = Brush.verticalGradient(listOf(Color(0x4D000000), Color(0x12000000), Color(0x14FFFFFF)))

val NeoTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NeoSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
    ),
)

private val NeoScheme = darkColorScheme(
    primary = NeoColors.Orange,
    onPrimary = NeoColors.OnBrand,
    secondary = NeoColors.OrangeBright,
    onSecondary = NeoColors.OnBrand,
    tertiary = NeoColors.Mint,
    background = NeoColors.Bg0,
    onBackground = NeoColors.TextPrimary,
    surface = NeoColors.Surface,
    onSurface = NeoColors.TextPrimary,
    surfaceVariant = NeoColors.SurfaceRaisedTop,
    onSurfaceVariant = NeoColors.TextSecondary,
    error = NeoColors.Danger,
    outline = NeoColors.BevelLight,
)

@Composable
fun NeolockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NeoScheme, typography = NeoTypography, content = content)
}
