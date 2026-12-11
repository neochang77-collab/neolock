package com.neolock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object NeoColors {
    val Bg0 = Color(0xFF05070F)
    val Bg1 = Color(0xFF0B1022)
    val Cyan = Color(0xFF4FE3FF)
    val Violet = Color(0xFF8E7BFF)
    val Pink = Color(0xFFFF6FD8)
    val Mint = Color(0xFF5CF2B1)
    val Amber = Color(0xFFFFC857)
    val Danger = Color(0xFFFF6B7D)
    val TextPrimary = Color(0xFFF2F5FF)
    val TextSecondary = Color(0xFFA9B3D4)
    val TextTertiary = Color(0xFF7480A6)
    val Surface = Color(0xFF111832)
    val OnBrand = Color(0xFF04121C)
}

val BrandBrush: Brush get() = Brush.linearGradient(listOf(NeoColors.Cyan, NeoColors.Violet))

private val NeoScheme = darkColorScheme(
    primary = NeoColors.Cyan,
    onPrimary = NeoColors.OnBrand,
    secondary = NeoColors.Violet,
    tertiary = NeoColors.Pink,
    background = NeoColors.Bg0,
    onBackground = NeoColors.TextPrimary,
    surface = NeoColors.Surface,
    onSurface = NeoColors.TextPrimary,
    surfaceVariant = NeoColors.Surface,
    onSurfaceVariant = NeoColors.TextSecondary,
    error = NeoColors.Danger,
    outline = Color(0x33FFFFFF),
)

@Composable
fun NeolockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NeoScheme, typography = Typography(), content = content)
}
