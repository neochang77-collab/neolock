package com.neolock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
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

/** Static dark palette defaults (retained for non-composable callers). */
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

@Immutable
data class NeoPalette(
    val isDark: Boolean,

    // Canvas backgrounds
    val Bg0: Color,
    val BgMid: Color,
    val Bg1: Color,
    val Bg2: Color,
    val AmbientGlow: Color,
    val AmbientGlowAlpha: Float,
    val WarmWhisperAlpha: Float,

    // Raised & inset tactile surfaces
    val Surface: Color,
    val SurfaceRaisedTop: Color,
    val SurfaceRaisedBottom: Color,
    val SurfaceButtonTop: Color,
    val SurfaceButtonBottom: Color,
    val SurfaceInset: Color,
    val SurfaceInsetDeep: Color,
    val SurfaceDialog: Color,
    val SurfaceToast: Color,

    // Bevels & strokes
    val BevelLight: Color,
    val BevelMid: Color,
    val BevelDark: Color,
    val CardBorderTop: Color,
    val CardBorderMid: Color,
    val CardBorderBottom: Color,
    val ControlBorderTop: Color,
    val ControlBorderMid: Color,
    val ControlBorderBottom: Color,
    val InsetBorderTop: Color,
    val InsetBorderMid: Color,
    val InsetBorderBottom: Color,
    val CardTopSheen: Color,
    val FieldUnfocusedBorder: Color,
    val SwitchOffBorder: Color,
    val TrackBorder: Color,
    val StrengthEmptyBorder: Color,

    // Disabled / inactive control fills
    val DisabledBtnTop: Color,
    val DisabledBtnBottom: Color,
    val DisabledBtnBorderTop: Color,
    val DisabledBtnBorderBottom: Color,
    val SwitchOffThumbTop: Color,
    val SwitchOffThumbBottom: Color,
    val SwitchOffThumbBorder: Color,
    val SwitchInsetShadow: Color,

    // Icon well & picker fills
    val WellActiveBase: Color,
    val WellInactiveTop: Color,
    val WellInactiveBottom: Color,
    val WellBorderBottom: Color,
    val PickerUnselectedBorder: Color,

    // Dial logo fills & strokes
    val LogoDiscTop: Color,
    val LogoDiscBottom: Color,
    val LogoRingTop: Color,
    val LogoRingBottom: Color,
    val LogoTickMajorOff: Color,
    val LogoTickMinorOff: Color,

    // Shadows
    val ShadowAmbient: Color,
    val ShadowSpot: Color,
    val ButtonShadowAmbient: Color,
    val ButtonShadowSpot: Color,
    val WellShadowSpot: Color,
    val FabGlowAlpha: Float,
    val FabDropShadowAlpha: Float,
    val PrimaryGlowAlpha: Float,

    // Brand accent — luminous orange
    val Orange: Color,
    val OrangeBright: Color,
    val OrangeDeep: Color,
    val OrangeGlow: Color,
    val OrangeSoft: Color,
    val OrangeThumbCore: Color,
    val BrandGradStart: Color,
    val BrandGradMid: Color,
    val BrandGradEnd: Color,
    val BrandBorderTop: Color,
    val BrandBorderBottom: Color,

    // Secondary semantic accents
    val Mint: Color,
    val Amber: Color,
    val Danger: Color,
    val DangerGradStart: Color,
    val DangerGradEnd: Color,
    val OnDanger: Color,

    // Typography hierarchy
    val TextPrimary: Color,
    val TextSecondary: Color,
    val TextTertiary: Color,
    val OnBrand: Color,
) {
    val brandBrush: Brush
        get() = Brush.linearGradient(listOf(BrandGradStart, BrandGradMid, BrandGradEnd))

    val raisedCardBrush: Brush
        get() = Brush.verticalGradient(listOf(SurfaceRaisedTop, SurfaceRaisedBottom))

    val raisedButtonBrush: Brush
        get() = Brush.verticalGradient(listOf(SurfaceButtonTop, SurfaceButtonBottom))

    val cardBevelStroke: Brush
        get() = Brush.verticalGradient(listOf(CardBorderTop, CardBorderMid, CardBorderBottom))

    val controlBevelStroke: Brush
        get() = Brush.verticalGradient(listOf(ControlBorderTop, ControlBorderMid, ControlBorderBottom))

    val insetBevelStroke: Brush
        get() = Brush.verticalGradient(listOf(InsetBorderTop, InsetBorderMid, InsetBorderBottom))
}

/** Original Obsidian-Orange dark palette — preserved verbatim as default UI. */
val DarkNeoPalette = NeoPalette(
    isDark = true,

    Bg0 = NeoColors.Bg0,
    BgMid = Color(0xFF111218),
    Bg1 = NeoColors.Bg1,
    Bg2 = NeoColors.Bg2,
    AmbientGlow = Color(0xFF282B3A),
    AmbientGlowAlpha = 0.28f,
    WarmWhisperAlpha = 0.08f,

    Surface = NeoColors.Surface,
    SurfaceRaisedTop = NeoColors.SurfaceRaisedTop,
    SurfaceRaisedBottom = NeoColors.SurfaceRaisedBottom,
    SurfaceButtonTop = NeoColors.SurfaceButtonTop,
    SurfaceButtonBottom = NeoColors.SurfaceButtonBottom,
    SurfaceInset = NeoColors.SurfaceInset,
    SurfaceInsetDeep = NeoColors.SurfaceInsetDeep,
    SurfaceDialog = NeoColors.SurfaceDialog,
    SurfaceToast = Color(0xF01C1E27),

    BevelLight = NeoColors.BevelLight,
    BevelMid = NeoColors.BevelMid,
    BevelDark = NeoColors.BevelDark,
    CardBorderTop = Color(0x22FFFFFF),
    CardBorderMid = Color(0x0BFFFFFF),
    CardBorderBottom = Color(0x1F000000),
    ControlBorderTop = Color(0x24FFFFFF),
    ControlBorderMid = Color(0x08FFFFFF),
    ControlBorderBottom = Color(0x26000000),
    InsetBorderTop = Color(0x4D000000),
    InsetBorderMid = Color(0x12000000),
    InsetBorderBottom = Color(0x14FFFFFF),
    CardTopSheen = Color.White.copy(alpha = 0.08f),
    FieldUnfocusedBorder = Color(0x16FFFFFF),
    SwitchOffBorder = Color(0x1FFFFFFF),
    TrackBorder = Color.White.copy(alpha = 0.08f),
    StrengthEmptyBorder = Color(0x14FFFFFF),

    DisabledBtnTop = Color(0xFF232530),
    DisabledBtnBottom = Color(0xFF1A1B23),
    DisabledBtnBorderTop = Color(0x14FFFFFF),
    DisabledBtnBorderBottom = Color(0x06FFFFFF),
    SwitchOffThumbTop = Color(0xFF3A3D4D),
    SwitchOffThumbBottom = Color(0xFF22242E),
    SwitchOffThumbBorder = Color(0x22FFFFFF),
    SwitchInsetShadow = Color.Black.copy(alpha = 0.52f),

    WellActiveBase = Color(0xFF14151C),
    WellInactiveTop = Color(0xFF13141A),
    WellInactiveBottom = Color(0xFF191B23),
    WellBorderBottom = Color(0x0DFFFFFF),
    PickerUnselectedBorder = Color(0x10FFFFFF),

    LogoDiscTop = Color(0xFF282B37),
    LogoDiscBottom = Color(0xFF16171E),
    LogoRingTop = Color(0x38000000),
    LogoRingBottom = Color(0x16FFFFFF),
    LogoTickMajorOff = Color.White.copy(alpha = 0.16f),
    LogoTickMinorOff = Color.White.copy(alpha = 0.08f),

    ShadowAmbient = Color.Black.copy(alpha = 0.65f),
    ShadowSpot = Color.Black.copy(alpha = 0.72f),
    ButtonShadowAmbient = Color.Black.copy(alpha = 0.55f),
    ButtonShadowSpot = Color.Black.copy(alpha = 0.65f),
    WellShadowSpot = Color.Black.copy(alpha = 0.65f),
    FabGlowAlpha = 0.42f,
    FabDropShadowAlpha = 0.58f,
    PrimaryGlowAlpha = 0.34f,

    Orange = NeoColors.Orange,
    OrangeBright = NeoColors.OrangeBright,
    OrangeDeep = NeoColors.OrangeDeep,
    OrangeGlow = NeoColors.OrangeGlow,
    OrangeSoft = NeoColors.OrangeSoft,
    OrangeThumbCore = NeoColors.OrangeThumbCore,
    BrandGradStart = NeoColors.OrangeBright,
    BrandGradMid = NeoColors.Orange,
    BrandGradEnd = NeoColors.OrangeDeep,
    BrandBorderTop = Color(0x66FFFFFF),
    BrandBorderBottom = Color(0x11000000),

    Mint = NeoColors.Mint,
    Amber = NeoColors.Amber,
    Danger = NeoColors.Danger,
    DangerGradStart = Color(0xFFFF7A86),
    DangerGradEnd = Color(0xFFD6384C),
    OnDanger = Color(0xFF1E0508),

    TextPrimary = NeoColors.TextPrimary,
    TextSecondary = NeoColors.TextSecondary,
    TextTertiary = NeoColors.TextTertiary,
    OnBrand = NeoColors.OnBrand,
)

/** Porcelain-Orange light palette — tactile alabaster counterpart matching the obsidian DNA. */
val LightNeoPalette = NeoPalette(
    isDark = false,

    Bg0 = Color(0xFFEBECEF),
    BgMid = Color(0xFFF1F2F6),
    Bg1 = Color(0xFFF7F8FB),
    Bg2 = Color(0xFFFFFFFF),
    AmbientGlow = Color(0xFFFFFFFF),
    AmbientGlowAlpha = 0.78f,
    WarmWhisperAlpha = 0.10f,

    Surface = Color(0xFFFFFFFF),
    SurfaceRaisedTop = Color(0xFFFFFFFF),
    SurfaceRaisedBottom = Color(0xFFF5F6FA),
    SurfaceButtonTop = Color(0xFFFFFFFF),
    SurfaceButtonBottom = Color(0xFFEDEFF5),
    SurfaceInset = Color(0xFFE8EAF0),
    SurfaceInsetDeep = Color(0xFFDDE0E8),
    SurfaceDialog = Color(0xFFFFFFFF),
    SurfaceToast = Color(0xF5FFFFFF),

    BevelLight = Color(0x1A181C28),
    BevelMid = Color(0x0E181C28),
    BevelDark = Color(0x24181C28),
    CardBorderTop = Color(0xFFFFFFFF),
    CardBorderMid = Color(0x14181C28),
    CardBorderBottom = Color(0x22181C28),
    ControlBorderTop = Color(0xFFFFFFFF),
    ControlBorderMid = Color(0x18181C28),
    ControlBorderBottom = Color(0x26181C28),
    InsetBorderTop = Color(0x24181C28),
    InsetBorderMid = Color(0x0F181C28),
    InsetBorderBottom = Color(0xCCFFFFFF),
    CardTopSheen = Color.White.copy(alpha = 0.90f),
    FieldUnfocusedBorder = Color(0x20181C28),
    SwitchOffBorder = Color(0x24181C28),
    TrackBorder = Color(0x18181C28),
    StrengthEmptyBorder = Color(0x1C181C28),

    DisabledBtnTop = Color(0xFFE5E7EE),
    DisabledBtnBottom = Color(0xFFDADDE6),
    DisabledBtnBorderTop = Color(0x22FFFFFF),
    DisabledBtnBorderBottom = Color(0x1A181C28),
    SwitchOffThumbTop = Color(0xFFFFFFFF),
    SwitchOffThumbBottom = Color(0xFFEFF1F6),
    SwitchOffThumbBorder = Color(0x1E181C28),
    SwitchInsetShadow = Color(0xFF181C28).copy(alpha = 0.14f),

    WellActiveBase = Color(0xFFF6F7FA),
    WellInactiveTop = Color(0xFFECEEF3),
    WellInactiveBottom = Color(0xFFE3E6EE),
    WellBorderBottom = Color(0x18181C28),
    PickerUnselectedBorder = Color(0x1C181C28),

    LogoDiscTop = Color(0xFFFFFFFF),
    LogoDiscBottom = Color(0xFFECEEF4),
    LogoRingTop = Color(0x1E181C28),
    LogoRingBottom = Color(0xCCFFFFFF),
    LogoTickMajorOff = Color(0xFF181C28).copy(alpha = 0.24f),
    LogoTickMinorOff = Color(0xFF181C28).copy(alpha = 0.11f),

    ShadowAmbient = Color(0xFF1B2032).copy(alpha = 0.10f),
    ShadowSpot = Color(0xFF1B2032).copy(alpha = 0.14f),
    ButtonShadowAmbient = Color(0xFF1B2032).copy(alpha = 0.10f),
    ButtonShadowSpot = Color(0xFF1B2032).copy(alpha = 0.14f),
    WellShadowSpot = Color(0xFF1B2032).copy(alpha = 0.13f),
    FabGlowAlpha = 0.34f,
    FabDropShadowAlpha = 0.18f,
    PrimaryGlowAlpha = 0.28f,

    Orange = Color(0xFFEA5E0C),
    OrangeBright = Color(0xFFC94D05),
    OrangeDeep = Color(0xFFB34000),
    OrangeGlow = Color(0xFFFF7F2A),
    OrangeSoft = Color(0x1FEA5E0C),
    OrangeThumbCore = Color(0xFFFFF4EC),
    BrandGradStart = Color(0xFFFF9A4D),
    BrandGradMid = Color(0xFFFF7A21),
    BrandGradEnd = Color(0xFFE0590B),
    BrandBorderTop = Color(0x88FFFFFF),
    BrandBorderBottom = Color(0x22000000),

    Mint = Color(0xFF0A826C),
    Amber = Color(0xFFA16200),
    Danger = Color(0xFFC81E32),
    DangerGradStart = Color(0xFFFF6B79),
    DangerGradEnd = Color(0xFFC81E32),
    OnDanger = Color(0xFFFFFFFF),

    TextPrimary = Color(0xFF151720),
    TextSecondary = Color(0xFF52596E),
    TextTertiary = Color(0xFF646C82),
    OnBrand = Color(0xFF1A0C03),
)

val LocalNeoPalette = staticCompositionLocalOf { DarkNeoPalette }

object NeoTheme {
    val colors: NeoPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNeoPalette.current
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

private val NeoDarkScheme = darkColorScheme(
    primary = DarkNeoPalette.Orange,
    onPrimary = DarkNeoPalette.OnBrand,
    secondary = DarkNeoPalette.OrangeBright,
    onSecondary = DarkNeoPalette.OnBrand,
    tertiary = DarkNeoPalette.Mint,
    background = DarkNeoPalette.Bg0,
    onBackground = DarkNeoPalette.TextPrimary,
    surface = DarkNeoPalette.Surface,
    onSurface = DarkNeoPalette.TextPrimary,
    surfaceVariant = DarkNeoPalette.SurfaceRaisedTop,
    onSurfaceVariant = DarkNeoPalette.TextSecondary,
    error = DarkNeoPalette.Danger,
    outline = DarkNeoPalette.BevelLight,
)

private val NeoLightScheme = lightColorScheme(
    primary = LightNeoPalette.Orange,
    onPrimary = LightNeoPalette.OnBrand,
    secondary = LightNeoPalette.OrangeBright,
    onSecondary = LightNeoPalette.OnBrand,
    tertiary = LightNeoPalette.Mint,
    background = LightNeoPalette.Bg0,
    onBackground = LightNeoPalette.TextPrimary,
    surface = LightNeoPalette.Surface,
    onSurface = LightNeoPalette.TextPrimary,
    surfaceVariant = LightNeoPalette.SurfaceRaisedTop,
    onSurfaceVariant = LightNeoPalette.TextSecondary,
    error = LightNeoPalette.Danger,
    outline = LightNeoPalette.BevelLight,
)

@Composable
fun NeolockTheme(
    lightMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (lightMode) LightNeoPalette else DarkNeoPalette
    val scheme = if (lightMode) NeoLightScheme else NeoDarkScheme
    CompositionLocalProvider(LocalNeoPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = NeoTypography, content = content)
    }
}
