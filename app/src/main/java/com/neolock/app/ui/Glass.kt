package com.neolock.app.ui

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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.CardBevelStroke
import com.neolock.app.ui.theme.ControlBevelStroke
import com.neolock.app.ui.theme.NeoColors
import com.neolock.app.ui.theme.NeoMono
import com.neolock.app.ui.theme.NeoSans
import com.neolock.app.ui.theme.RaisedButtonBrush
import com.neolock.app.ui.theme.RaisedCardBrush
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Called whenever the user types, so the auto-lock idle timer is reset. */
val LocalInteraction = staticCompositionLocalOf<() -> Unit> { {} }

// ---------------------------------------------------------------- obsidian background

@Composable
fun AuroraBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to NeoColors.Bg1,
                    0.42f to Color(0xFF111218),
                    1.0f to NeoColors.Bg0,
                )
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                // Soft cool ambient light at top-center for matte obsidian depth
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF282B3A).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.04f),
                        radius = w * 0.95f,
                    ),
                    radius = w * 0.95f,
                    center = Offset(w * 0.5f, h * 0.04f),
                )
                // Subtle warm orange atmospheric whisper near top-right corner
                drawCircle(
                    Brush.radialGradient(
                        listOf(NeoColors.Orange.copy(alpha = 0.08f), Color.Transparent),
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

// ---------------------------------------------------------------- obsidian typography atoms

@Composable
fun EyebrowLabel(text: String, modifier: Modifier = Modifier) {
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
                .background(NeoColors.Orange)
        )
        Text(
            text = text.uppercase(),
            color = NeoColors.TextSecondary,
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
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = NeoColors.TextPrimary)) { append("Neo") }
        withStyle(SpanStyle(color = NeoColors.Orange)) { append("lock") }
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
    dotColor: Color = NeoColors.Mint,
    modifier: Modifier = Modifier,
    textColor: Color = NeoColors.TextSecondary,
) {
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
                            listOf(dotColor.copy(alpha = 0.55f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 1.6f,
                        ),
                        radius = size.minDimension * 1.6f,
                    )
                }
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            color = textColor,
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
            elevation = 10.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.65f),
            spotColor = Color.Black.copy(alpha = 0.72f),
        )
        .clip(shape)
        .background(RaisedCardBrush)
        .border(1.dp, CardBevelStroke, shape)
        .drawBehind {
            // Very subtle inner top sheen matching machined matte cards
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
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
    tint: Color = NeoColors.TextPrimary,
    size: Dp = 42.dp,
    badgeColor: Color? = null,
    glowColor: Color? = null,
) {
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
                            listOf(glowColor.copy(alpha = 0.30f), Color.Transparent),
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
                    elevation = 8.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.75f),
                )
                .clip(CircleShape)
                .background(RaisedButtonBrush)
                .border(1.dp, ControlBevelStroke, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
        }
        if (badgeColor != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(NeoColors.Bg1)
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
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn-press",
    )

    val bg = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0xFF232530), Color(0xFF1A1B23)))
        danger -> Brush.linearGradient(listOf(Color(0xFFFF7A86), NeoColors.Danger, Color(0xFFD6384C)))
        else -> BrandBrush
    }
    val borderBrush = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x06FFFFFF)))
        danger -> Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent))
        else -> Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x11000000)))
    }
    val fg = when {
        !enabled -> NeoColors.TextTertiary
        danger -> Color(0xFF1E0508)
        else -> NeoColors.OnBrand
    }
    val glowCol = if (danger) NeoColors.Danger else NeoColors.Orange

    Box(
        modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(glowCol.copy(alpha = 0.30f), Color.Transparent),
                        ),
                        topLeft = Offset(size.width * 0.06f, size.height * 0.28f),
                        size = Size(size.width * 0.88f, size.height * 0.9f),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    )
                }
            }
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = if (enabled) glowCol.copy(alpha = 0.35f) else Color.Transparent,
                spotColor = if (enabled) glowCol.copy(alpha = 0.45f) else Color.Transparent,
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
    color: Color = NeoColors.TextPrimary,
    enabled: Boolean = true,
) {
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
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(RaisedButtonBrush)
            .border(1.dp, ControlBevelStroke, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fg = if (enabled) color else NeoColors.TextTertiary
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
 * inside the cards of the Obsidian reference UI. Replaces all emoji badges.
 */
@Composable
fun GroupIconBadge(
    iconKey: String,
    groupTitle: String = "",
    size: Dp = 46.dp,
    tintOverride: Color? = null,
    active: Boolean = true,
) {
    val (vector, defaultTint) = remember(iconKey, groupTitle) { resolveGroupIcon(iconKey, groupTitle) }
    val tint = tintOverride ?: defaultTint
    IconWell(vector = vector, tint = tint, size = size, active = active)
}

@Composable
fun IconWell(
    vector: ImageVector,
    tint: Color = NeoColors.OrangeBright,
    size: Dp = 46.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val wellFill = if (active) {
        Brush.radialGradient(
            listOf(tint.copy(alpha = 0.22f), Color(0xFF14151C)),
        )
    } else {
        Brush.verticalGradient(listOf(Color(0xFF13141A), Color(0xFF191B23)))
    }
    Box(
        modifier
            .size(size)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = if (active) tint.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(CircleShape)
            .background(wellFill)
            .border(
                1.dp,
                if (active) Brush.verticalGradient(listOf(tint.copy(alpha = 0.36f), Color(0x0DFFFFFF)))
                else ControlBevelStroke,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vector,
            contentDescription = null,
            tint = if (active) tint else NeoColors.TextSecondary,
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
 * Machined obsidian dial vault emblem echoing the signature circular dial
 * of the Obsidian reference design, accented in luminous orange.
 */
@Composable
fun NeoLogo(size: Dp = 118.dp, sweep: Float = 240f) {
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
                    listOf(NeoColors.Orange.copy(alpha = 0.22f), Color.Transparent),
                    center = center,
                    radius = minDim * 0.60f,
                ),
                radius = minDim * 0.60f,
            )

            // Recessed dial housing ring
            drawCircle(
                color = NeoColors.SurfaceInset,
                radius = outerR + 3.dp.toPx(),
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0x38000000), Color(0x16FFFFFF))),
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
                    color = if (lit) NeoColors.OrangeBright.copy(alpha = if (isMajor) 0.72f else 0.38f)
                    else Color.White.copy(alpha = if (isMajor) 0.16f else 0.08f),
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
                color = NeoColors.Orange.copy(alpha = 0.22f),
                startAngle = startDeg,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to NeoColors.OrangeDeep,
                    0.5f to NeoColors.Orange,
                    0.85f to NeoColors.OrangeBright,
                    1.0f to NeoColors.OrangeDeep,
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
                color = NeoColors.Orange.copy(alpha = 0.38f),
                radius = 9.dp.toPx(),
                center = knobCenter,
            )
            drawCircle(
                color = NeoColors.OrangeThumbCore,
                radius = 5.dp.toPx(),
                center = knobCenter,
            )
            drawCircle(
                color = NeoColors.Orange,
                radius = 5.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Raised center matte obsidian disc
        Box(
            Modifier
                .size(size * 0.62f)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.8f),
                    spotColor = Color.Black.copy(alpha = 0.85f),
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF282B37), Color(0xFF16171E))
                    )
                )
                .border(1.dp, ControlBevelStroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Neolock",
                tint = NeoColors.OrangeBright,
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
            .drawBehind {
                drawRoundRect(
                    color = NeoColors.Orange.copy(alpha = 0.28f),
                    topLeft = Offset(-4.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width + 8.dp.toPx(), size.height + 6.dp.toPx()),
                    cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                )
            }
            .shadow(
                elevation = 14.dp,
                shape = shape,
                clip = false,
                ambientColor = NeoColors.Orange.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.75f),
            )
            .clip(shape)
            .background(BrandBrush)
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x11000000))),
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
        Icon(icon, null, tint = NeoColors.OnBrand, modifier = Modifier.size(20.dp))
        Text(
            text = text,
            color = NeoColors.OnBrand,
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
                    color = NeoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = NeoColors.TextSecondary,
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
                .background(NeoColors.Orange.copy(alpha = 0.85f))
        )
        Text(
            text = text.uppercase(),
            color = NeoColors.TextTertiary,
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
            Text(placeholder, color = NeoColors.TextTertiary, fontFamily = if (mono) NeoMono else NeoSans)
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
                    tint = NeoColors.TextSecondary,
                    modifier = Modifier.clip(CircleShape).clickable { show = !show }.padding(8.dp),
                )
            })
            else -> null
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = NeoColors.SurfaceInset,
            unfocusedContainerColor = NeoColors.SurfaceInset,
            errorContainerColor = NeoColors.SurfaceInset,
            focusedBorderColor = NeoColors.Orange,
            unfocusedBorderColor = Color(0x16FFFFFF),
            errorBorderColor = NeoColors.Danger,
            focusedLabelColor = NeoColors.OrangeBright,
            unfocusedLabelColor = NeoColors.TextSecondary,
            errorLabelColor = NeoColors.Danger,
            cursorColor = NeoColors.Orange,
            focusedTextColor = NeoColors.TextPrimary,
            unfocusedTextColor = NeoColors.TextPrimary,
            errorTextColor = NeoColors.TextPrimary,
        ),
    )
}

/**
 * Tactile 3D neumorphic toggle switch matching the Obsidian reference design,
 * with a recessed dark track and glowing luminous orange sphere when active.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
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
        targetValue = if (checked) NeoColors.Orange.copy(alpha = 0.45f) else Color(0x1FFFFFFF),
        animationSpec = tween(200),
        label = "switch-border",
    )

    Box(
        Modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(RoundedCornerShape(50))
            .background(NeoColors.SurfaceInsetDeep)
            .drawBehind {
                // Inner warm orange backlight wash when ON
                if (glowAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                NeoColors.OrangeDeep.copy(alpha = 0.25f * glowAlpha),
                                NeoColors.Orange.copy(alpha = 0.50f * glowAlpha),
                            )
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                }
                // Subtle top inset shadow for recessed depth
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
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
                                listOf(NeoColors.Orange.copy(alpha = 0.55f * glowAlpha), Color.Transparent),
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
                    ambientColor = if (checked) NeoColors.Orange else Color.Black,
                    spotColor = Color.Black,
                )
                .clip(CircleShape)
                .background(
                    if (checked) {
                        Brush.radialGradient(
                            colors = listOf(NeoColors.OrangeThumbCore, NeoColors.OrangeBright, NeoColors.Orange),
                            center = Offset(10f, 10f),
                            radius = 52f,
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0xFF3A3D4D), Color(0xFF22242E))
                        )
                    }
                )
                .border(
                    0.8.dp,
                    if (checked) Color(0x66FFFFFF) else Color(0x22FFFFFF),
                    CircleShape,
                )
        )
    }
}

/**
 * Tactile glowing orange slider with recessed track and hollow glowing ring thumb,
 * matching the Smart Lights & Music System sliders in the Obsidian reference image.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObsidianSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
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
                                listOf(NeoColors.Orange.copy(alpha = 0.50f), Color.Transparent),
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
                        .background(NeoColors.SurfaceInsetDeep)
                        .border(3.dp, Brush.linearGradient(listOf(NeoColors.OrangeThumbCore, NeoColors.Orange)), CircleShape)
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
                    color = NeoColors.SurfaceInsetDeep,
                    cornerRadius = r,
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f),
                    cornerRadius = r,
                    style = Stroke(width = 0.8.dp.toPx()),
                )
                // Active glowing orange fill
                val fillW = (size.width * frac).coerceAtLeast(size.height)
                drawRoundRect(
                    color = NeoColors.Orange.copy(alpha = 0.28f),
                    topLeft = Offset(0f, -2.dp.toPx()),
                    size = Size(fillW, size.height + 4.dp.toPx()),
                    cornerRadius = r,
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(NeoColors.OrangeDeep, NeoColors.Orange, NeoColors.OrangeBright),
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
                    .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(Color(0xF01C1E27))
                    .border(1.dp, ControlBevelStroke, shape)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(NeoColors.Orange)
                )
                Text(
                    shown,
                    color = NeoColors.TextPrimary,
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
    val color = when (level) {
        Strength.Level.Weak -> NeoColors.Danger
        Strength.Level.Fair -> NeoColors.Amber
        Strength.Level.Good -> NeoColors.Orange
        Strength.Level.Strong -> NeoColors.Mint
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..4) {
            val filled = i <= level.bars
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (filled) color else NeoColors.SurfaceInsetDeep)
                    .then(
                        if (!filled) Modifier.border(0.5.dp, Color(0x14FFFFFF), RoundedCornerShape(50))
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
