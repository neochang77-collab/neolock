package com.neolock.app.ui

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.data.Strength
import com.neolock.app.ui.theme.NeoMono
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.NeoTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Called whenever the user types, so the auto-lock idle timer is reset. */
val LocalInteraction = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Draws a genuinely blurred rounded-rect shadow (glow or drop shadow) behind a composable.
 * Uses native BlurMaskFilter on Android 9+ (hardware-accelerated) and a smooth multi-layer
 * feathered falloff on Android 8.0–8.1 so shadows never look like hard unblurred rectangles.
 */
private fun Modifier.softBlurredShadow(
    color: Color,
    cornerRadius: Dp,
    blurRadius: Dp = 18.dp,
    offsetY: Dp = 6.dp,
    spreadX: Dp = 0.dp,
    spreadY: Dp = 0.dp,
): Modifier = this.drawBehind {
    if (color.alpha <= 0.004f) return@drawBehind
    val blurPx = blurRadius.toPx().coerceAtLeast(1f)
    val dy = offsetY.toPx()
    val sx = spreadX.toPx()
    val sy = spreadY.toPx()
    val rPx = cornerRadius.toPx()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        drawIntoCanvas { canvas ->
            val paint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                this.color = color.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            val left = -sx
            val top = -sy + dy
            val right = size.width + sx
            val bottom = size.height + sy + dy
            canvas.nativeCanvas.drawRoundRect(
                left,
                top,
                right,
                bottom,
                rPx.coerceAtMost((bottom - top) / 2f),
                rPx.coerceAtMost((bottom - top) / 2f),
                paint,
            )
        }
    } else {
        // Feathered Gaussian-like fallback for API 26–27
        val steps = 8
        for (i in steps downTo 1) {
            val t = i.toFloat() / steps
            val expand = blurPx * t * 0.72f
            val alpha = color.alpha * (1f - t) * (1f - t) * 0.42f
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(-sx - expand, -sy + dy - expand * 0.75f),
                size = Size(
                    size.width + (sx + expand) * 2f,
                    size.height + (sy + expand * 0.75f) * 2f,
                ),
                cornerRadius = CornerRadius(rPx + expand, rPx + expand),
            )
        }
    }
}

// ---------------------------------------------------------------- theme background

@Composable
fun AuroraBackground(content: @Composable BoxScope.() -> Unit) {
    val c = NeoTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to c.Bg1,
                    0.42f to c.BgMid,
                    1.0f to c.Bg0,
                )
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                // Soft ambient light at top-center for tactile depth
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.AmbientGlow.copy(alpha = c.AmbientGlowAlpha), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.04f),
                        radius = w * 0.95f,
                    ),
                    radius = w * 0.95f,
                    center = Offset(w * 0.5f, h * 0.04f),
                )
                // Subtle warm orange atmospheric whisper near top-right corner
                drawCircle(
                    Brush.radialGradient(
                        listOf(c.Orange.copy(alpha = c.WarmWhisperAlpha), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.08f),
                        radius = w * 0.65f,
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.88f, h * 0.08f),
                )
            },
        content = content,
    )
}

// ---------------------------------------------------------------- typography atoms

@Composable
fun EyebrowLabel(text: String, modifier: Modifier = Modifier) {
    val c = NeoTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .width(18.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(c.Orange)
        )
        Text(
            text = text.uppercase(),
            color = c.TextSecondary,
            fontFamily = NeoSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 2.2.sp,
        )
    }
}

@Composable
fun BrandWordmark(
    fontSize: TextUnit = 30.sp,
    modifier: Modifier = Modifier,
) {
    val c = NeoTheme.colors
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = c.TextPrimary)) { append("Neo") }
        withStyle(SpanStyle(color = c.Orange)) { append("lock") }
    }
    Text(
        text = text,
        modifier = modifier,
        fontFamily = NeoSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize,
        letterSpacing = (-0.8).sp,
        lineHeight = fontSize * 1.12f,
    )
}

@Composable
fun StatusDotLabel(
    text: String,
    dotColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    textColor: Color = Color.Unspecified,
) {
    val c = NeoTheme.colors
    val dot = if (dotColor == Color.Unspecified) c.Mint else dotColor
    val fg = if (textColor == Color.Unspecified) c.TextSecondary else textColor
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(dot.copy(alpha = if (c.isDark) 0.55f else 0.35f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 1.6f,
                        ),
                        radius = size.minDimension * 1.6f,
                    )
                }
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = text,
            color = fg,
            fontFamily = NeoSans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- tactile surfaces

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = NeoTheme.colors
    val shape = RoundedCornerShape(corner)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card-press",
    )

    var m = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(
            elevation = if (c.isDark) 10.dp else 8.dp,
            shape = shape,
            clip = false,
            ambientColor = c.ShadowAmbient,
            spotColor = c.ShadowSpot,
        )
        .clip(shape)
        .background(c.raisedCardBrush)
        .border(1.dp, c.cardBevelStroke, shape)
        .drawBehind {
            // Very subtle inner top sheen matching machined matte cards
            drawLine(
                color = c.CardTopSheen,
                start = Offset(corner.toPx() * 0.7f, 1.5f),
                end = Offset(size.width - corner.toPx() * 0.7f, 1.5f),
                strokeWidth = 1.dp.toPx(),
            )
        }
    if (onClick != null) {
        m = m.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    }
    Column(m.padding(contentPadding), content = content)
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 42.dp,
    badgeColor: Color? = null,
    glowColor: Color? = null,
) {
    val c = NeoTheme.colors
    val resolvedTint = if (tint == Color.Unspecified) c.TextPrimary else tint
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "icon-press",
    )

    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (glowColor != null) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(glowColor.copy(alpha = if (c.isDark) 0.30f else 0.22f), Color.Transparent),
                            center = center,
                            radius = this.size.minDimension * 0.95f,
                        ),
                        radius = this.size.minDimension * 0.95f,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (c.isDark) 8.dp else 6.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = c.ShadowAmbient,
                    spotColor = c.ShadowSpot,
                )
                .clip(CircleShape)
                .background(c.raisedButtonBrush)
                .border(1.dp, c.controlBevelStroke, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription, tint = resolvedTint, modifier = Modifier.size(size * 0.48f))
        }
        if (badgeColor != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(c.Bg1)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    danger: Boolean = false,
) {
    val c = NeoTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn-press",
    )

    val bg = when {
        !enabled -> Brush.verticalGradient(listOf(c.DisabledBtnTop, c.DisabledBtnBottom))
        danger -> Brush.linearGradient(listOf(c.DangerGradStart, c.Danger, c.DangerGradEnd))
        else -> c.brandBrush
    }
    val borderBrush = when {
        !enabled -> Brush.verticalGradient(listOf(c.DisabledBtnBorderTop, c.DisabledBtnBorderBottom))
        danger -> Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent))
        else -> Brush.verticalGradient(listOf(c.BrandBorderTop, c.BrandBorderBottom))
    }
    val fg = when {
        !enabled -> c.TextTertiary
        danger -> c.OnDanger
        else -> c.OnBrand
    }
    val glowCol = if (danger) c.Danger else c.Orange

    Box(
        modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (enabled) {
                    Modifier
                        .softBlurredShadow(
                            color = glowCol.copy(alpha = c.PrimaryGlowAlpha),
                            cornerRadius = 20.dp,
                            blurRadius = 16.dp,
                            offsetY = 6.dp,
                            spreadX = (-6).dp,
                            spreadY = (-2).dp,
                        )
                        .softBlurredShadow(
                            color = Color.Black.copy(alpha = if (c.isDark) 0.35f else 0.12f),
                            cornerRadius = 20.dp,
                            blurRadius = 12.dp,
                            offsetY = 5.dp,
                            spreadX = (-4).dp,
                            spreadY = (-2).dp,
                        )
                } else Modifier
            )
            .clip(shape)
            .background(bg)
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !loading,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = fg, strokeWidth = 2.5.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp))
                Text(
                    text,
                    color = fg,
                    fontFamily = NeoSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.1.sp,
                )
            }
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icon: ImageVector? = null,
    color: Color = Color.Unspecified,
    enabled: Boolean = true,
) {
    val c = NeoTheme.colors
    val resolvedColor = if (color == Color.Unspecified) c.TextPrimary else color
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "ghost-press",
    )

    Box(
        modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (c.isDark) 8.dp else 6.dp,
                shape = shape,
                clip = false,
                ambientColor = c.ButtonShadowAmbient,
                spotColor = c.ButtonShadowSpot,
            )
            .clip(shape)
            .background(c.raisedButtonBrush)
            .border(1.dp, c.controlBevelStroke, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fg = if (enabled) resolvedColor else c.TextTertiary
            if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp))
            Text(
                text,
                color = fg,
                fontFamily = NeoSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

/**
 * Tactile circular vector icon well matching the recessed/glowing wells
 * inside the cards of the NeoLock UI. Replaces all emoji badges.
 */
@Composable
fun GroupIconBadge(
    iconKey: String,
    groupTitle: String = "",
    colorKey: String = "",
    size: Dp = 46.dp,
    tintOverride: Color? = null,
    active: Boolean = true,
) {
    val c = NeoTheme.colors
    val (vector, defaultTint) = remember(iconKey, groupTitle, colorKey, c.isDark) {
        resolveGroupIcon(iconKey, groupTitle, colorKey = colorKey, isDark = c.isDark)
    }
    val tint = tintOverride ?: defaultTint
    IconWell(vector = vector, tint = tint, size = size, active = active)
}

@Composable
fun IconWell(
    vector: ImageVector,
    tint: Color = Color.Unspecified,
    size: Dp = 46.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val c = NeoTheme.colors
    val resolvedTint = if (tint == Color.Unspecified) c.OrangeBright else tint
    val wellFill = if (active) {
        Brush.radialGradient(
            listOf(
                resolvedTint.copy(alpha = if (c.isDark) 0.22f else 0.16f),
                c.WellActiveBase,
            ),
        )
    } else {
        Brush.verticalGradient(listOf(c.WellInactiveTop, c.WellInactiveBottom))
    }
    Box(
        modifier
            .size(size)
            .shadow(
                elevation = if (c.isDark) 6.dp else 4.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = if (active) resolvedTint.copy(alpha = if (c.isDark) 0.25f else 0.16f) else c.ButtonShadowAmbient,
                spotColor = c.WellShadowSpot,
            )
            .clip(CircleShape)
            .background(wellFill)
            .border(
                1.dp,
                if (active) Brush.verticalGradient(
                    listOf(
                        resolvedTint.copy(alpha = if (c.isDark) 0.36f else 0.32f),
                        c.WellBorderBottom,
                    )
                ) else c.controlBevelStroke,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vector,
            contentDescription = null,
            tint = if (active) resolvedTint else c.TextSecondary,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

/** Backwards-compatible alias forwarding to vector IconWell (no emojis rendered). */
@Composable
fun EmojiBadge(emoji: String, size: Dp = 46.dp) {
    GroupIconBadge(iconKey = emoji, size = size)
}

/**
 * Machined dial vault emblem echoing the signature circular dial
 * of NeoLock, accented in luminous orange in both dark and light modes.
 */
@Composable
fun NeoLogo(size: Dp = 118.dp, sweep: Float = 240f) {
    val c = NeoTheme.colors
    Box(
        Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val outerR = minDim * 0.47f
            val tickOuterR = minDim * 0.43f
            val tickInnerR = minDim * 0.39f
            val arcR = minDim * 0.47f

            // Subtle ambient orange halo behind dial
            drawCircle(
                Brush.radialGradient(
                    listOf(c.Orange.copy(alpha = if (c.isDark) 0.22f else 0.16f), Color.Transparent),
                    center = center,
                    radius = minDim * 0.60f,
                ),
                radius = minDim * 0.60f,
            )

            // Recessed dial housing ring
            drawCircle(
                color = c.SurfaceInset,
                radius = outerR + 3.dp.toPx(),
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(c.LogoRingTop, c.LogoRingBottom)),
                radius = outerR + 3.dp.toPx(),
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // Precision tick marks around perimeter
            val ticks = 40
            val startDeg = -225f
            val totalDeg = 270f
            for (i in 0..ticks) {
                val frac = i.toFloat() / ticks
                val deg = startDeg + frac * totalDeg
                val rad = Math.toRadians(deg.toDouble())
                val isMajor = i % 5 == 0
                val inner = if (isMajor) tickInnerR - 2.dp.toPx() else tickInnerR
                val lit = deg <= startDeg + sweep
                val p1 = Offset(
                    center.x + (cos(rad) * inner).toFloat(),
                    center.y + (sin(rad) * inner).toFloat(),
                )
                val p2 = Offset(
                    center.x + (cos(rad) * tickOuterR).toFloat(),
                    center.y + (sin(rad) * tickOuterR).toFloat(),
                )
                drawLine(
                    color = if (lit) c.OrangeBright.copy(alpha = if (isMajor) 0.72f else 0.38f)
                    else if (isMajor) c.LogoTickMajorOff else c.LogoTickMinorOff,
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Luminous orange outer arc
            val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
            val arcSize = Size(arcR * 2, arcR * 2)
            drawArc(
                color = c.Orange.copy(alpha = if (c.isDark) 0.22f else 0.18f),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to c.OrangeDeep,
                    0.5f to c.Orange,
                    0.85f to c.OrangeGlow,
                    1.0f to c.OrangeDeep,
                ),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            // Glowing dial endpoint ring
            val endRad = Math.toRadians((startDeg + sweep).toDouble())
            val knobCenter = Offset(
                center.x + (cos(endRad) * arcR).toFloat(),
                center.y + (sin(endRad) * arcR).toFloat(),
            )
            drawCircle(
                color = c.Orange.copy(alpha = if (c.isDark) 0.38f else 0.28f),
                radius = 9.dp.toPx(),
                center = knobCenter,
            )
            drawCircle(
                color = c.OrangeThumbCore,
                radius = 5.dp.toPx(),
                center = knobCenter,
            )
            drawCircle(
                color = c.Orange,
                radius = 5.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Raised center matte disc
        Box(
            Modifier
                .size(size * 0.62f)
                .shadow(
                    elevation = if (c.isDark) 12.dp else 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = c.ShadowAmbient,
                    spotColor = c.ShadowSpot,
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(c.LogoDiscTop, c.LogoDiscBottom))
                )
                .border(1.dp, c.controlBevelStroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Neolock",
                tint = c.OrangeBright,
                modifier = Modifier.size(size * 0.27f),
            )
        }
    }
}

// ---------------------------------------------------------------- floating action pill

@Composable
fun FloatingAddPill(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = NeoTheme.colors
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "fab-press",
    )

    Row(
        modifier
            .navigationBarsPadding()
            .padding(20.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // Soft, genuinely blurred orange ambient glow underneath the pill
            .softBlurredShadow(
                color = c.Orange.copy(alpha = c.FabGlowAlpha),
                cornerRadius = 32.dp,
                blurRadius = 18.dp,
                offsetY = 6.dp,
                spreadX = (-2).dp,
                spreadY = (-2).dp,
            )
            // Soft blurred grounding drop shadow for crisp elevation
            .softBlurredShadow(
                color = Color.Black.copy(alpha = c.FabDropShadowAlpha),
                cornerRadius = 32.dp,
                blurRadius = 14.dp,
                offsetY = 8.dp,
                spreadX = (-4).dp,
                spreadY = (-3).dp,
            )
            .clip(shape)
            .background(c.brandBrush)
            .border(
                1.dp,
                Brush.verticalGradient(listOf(c.BrandBorderTop, c.BrandBorderBottom)),
                shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = c.OnBrand, modifier = Modifier.size(20.dp))
        Text(
            text = text,
            color = c.OnBrand,
            fontFamily = NeoSans,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            letterSpacing = 0.1.sp,
        )
    }
}

// ---------------------------------------------------------------- screen frame

@Composable
fun ScreenFrame(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = NeoTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) {
                GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 42.dp)
            }
            if (leading != null) leading()
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = c.TextSecondary,
                        fontFamily = NeoSans,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        content()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = NeoTheme.colors
    Row(
        modifier = modifier.padding(start = 6.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .width(10.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(c.Orange.copy(alpha = 0.85f))
        )
        Text(
            text = text.uppercase(),
            color = c.TextTertiary,
            fontFamily = NeoSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
        )
    }
}

@Composable
fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.34f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = NeoSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
        )
    }
}

// ---------------------------------------------------------------- recessed inputs

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    mono: Boolean = false,
    isError: Boolean = false,
    maskInput: Boolean = false,
) {
    val c = NeoTheme.colors
    var show by remember { mutableStateOf(false) }
    val touch = LocalInteraction.current
    OutlinedTextField(
        value = value,
        onValueChange = { touch(); onValueChange(it) },
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                label,
                fontFamily = NeoSans,
                fontWeight = FontWeight.Medium,
            )
        },
        placeholder = if (placeholder.isNotEmpty()) ({
            Text(placeholder, color = c.TextTertiary, fontFamily = if (mono) NeoMono else NeoSans)
        }) else null,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else 8,
        isError = isError,
        visualTransformation = if ((password && !show) || maskInput) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }, onGo = { onDone?.invoke() }),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = if (mono) NeoMono else NeoSans,
            fontWeight = FontWeight.Medium,
            letterSpacing = if (mono) 0.4.sp else 0.sp,
        ),
        trailingIcon = when {
            trailing != null -> trailing
            password -> ({
                Icon(
                    if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (show) "Hide" else "Show",
                    tint = c.TextSecondary,
                    modifier = Modifier.clip(CircleShape).clickable { show = !show }.padding(8.dp),
                )
            })
            else -> null
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = c.SurfaceInset,
            unfocusedContainerColor = c.SurfaceInset,
            errorContainerColor = c.SurfaceInset,
            focusedBorderColor = c.Orange,
            unfocusedBorderColor = c.FieldUnfocusedBorder,
            errorBorderColor = c.Danger,
            focusedLabelColor = c.OrangeBright,
            unfocusedLabelColor = c.TextSecondary,
            errorLabelColor = c.Danger,
            cursorColor = c.Orange,
            focusedTextColor = c.TextPrimary,
            unfocusedTextColor = c.TextPrimary,
            errorTextColor = c.TextPrimary,
        ),
    )
}

/**
 * Tactile 3D neumorphic toggle switch with a recessed track
 * and glowing luminous orange sphere when active.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = NeoTheme.colors
    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 22.dp
    val pad = 4.dp

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - pad else pad,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "switch-x",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(220),
        label = "switch-glow",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) c.Orange.copy(alpha = 0.45f) else c.SwitchOffBorder,
        animationSpec = tween(200),
        label = "switch-border",
    )

    Box(
        Modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(RoundedCornerShape(50))
            .background(c.SurfaceInsetDeep)
            .drawBehind {
                // Inner warm orange backlight wash when ON
                if (glowAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                c.OrangeDeep.copy(alpha = (if (c.isDark) 0.25f else 0.18f) * glowAlpha),
                                c.Orange.copy(alpha = (if (c.isDark) 0.50f else 0.36f) * glowAlpha),
                            )
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                }
                // Subtle top inset shadow for recessed depth
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(c.SwitchInsetShadow, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.45f,
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
            }
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .drawBehind {
                    if (glowAlpha > 0.01f) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(c.Orange.copy(alpha = (if (c.isDark) 0.55f else 0.35f) * glowAlpha), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 1.15f,
                            ),
                            radius = size.minDimension * 1.15f,
                        )
                    }
                }
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (checked) c.Orange else c.ButtonShadowAmbient,
                    spotColor = c.ButtonShadowSpot,
                )
                .clip(CircleShape)
                .background(
                    if (checked) {
                        Brush.radialGradient(
                            colors = listOf(c.OrangeThumbCore, c.OrangeGlow, c.Orange),
                            center = Offset(10f, 10f),
                            radius = 52f,
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(c.SwitchOffThumbTop, c.SwitchOffThumbBottom)
                        )
                    }
                )
                .border(
                    0.8.dp,
                    if (checked) Color(0x66FFFFFF) else c.SwitchOffThumbBorder,
                    CircleShape,
                )
        )
    }
}

/**
 * Tactile glowing orange slider with recessed track and hollow glowing ring thumb.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObsidianSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val c = NeoTheme.colors
    val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier,
        thumb = {
            Box(
                Modifier
                    .size(24.dp)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(c.Orange.copy(alpha = if (c.isDark) 0.50f else 0.34f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.9f,
                            ),
                            radius = size.minDimension * 0.9f,
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (c.isDark) c.SurfaceInsetDeep else c.Surface)
                        .border(3.dp, Brush.linearGradient(listOf(c.OrangeThumbCore, c.Orange)), CircleShape)
                )
            }
        },
        track = {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                // Recessed inactive track
                drawRoundRect(
                    color = c.SurfaceInsetDeep,
                    cornerRadius = r,
                )
                drawRoundRect(
                    color = c.TrackBorder,
                    cornerRadius = r,
                    style = Stroke(width = 0.8.dp.toPx()),
                )
                // Active glowing orange fill
                val fillW = (size.width * frac).coerceAtLeast(size.height)
                drawRoundRect(
                    color = c.Orange.copy(alpha = if (c.isDark) 0.28f else 0.20f),
                    topLeft = Offset(0f, -2.dp.toPx()),
                    size = Size(fillW, size.height + 4.dp.toPx()),
                    cornerRadius = r,
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(c.OrangeDeep, c.Orange, c.OrangeGlow),
                        endX = fillW,
                    ),
                    size = Size(fillW, size.height),
                    cornerRadius = r,
                )
            }
        },
    )
}

// ---------------------------------------------------------------- toast & strength

@Composable
fun ToastHost(text: String?, id: Long?, onDone: () -> Unit) {
    val c = NeoTheme.colors
    var shown by remember { mutableStateOf("") }
    if (text != null) shown = text
    LaunchedEffect(id) {
        if (id != null) {
            delay(2400)
            onDone()
        }
    }
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut(),
    ) {
        Box(
            Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 28.dp, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(50)
            Row(
                Modifier
                    .shadow(16.dp, shape, ambientColor = c.ShadowAmbient, spotColor = c.ShadowSpot)
                    .clip(shape)
                    .background(c.SurfaceToast)
                    .border(1.dp, c.controlBevelStroke, shape)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.Orange)
                )
                Text(
                    shown,
                    color = c.TextPrimary,
                    fontFamily = NeoSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun StrengthMeter(level: Strength.Level, modifier: Modifier = Modifier) {
    val c = NeoTheme.colors
    val color = when (level) {
        Strength.Level.Weak -> c.Danger
        Strength.Level.Fair -> c.Amber
        Strength.Level.Good -> c.Orange
        Strength.Level.Strong -> c.Mint
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..4) {
            val filled = i <= level.bars
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (filled) color else c.SurfaceInsetDeep)
                    .then(
                        if (!filled) Modifier.border(0.5.dp, c.StrengthEmptyBorder, RoundedCornerShape(50))
                        else Modifier
                    )
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            level.label,
            color = color,
            fontFamily = NeoSans,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
