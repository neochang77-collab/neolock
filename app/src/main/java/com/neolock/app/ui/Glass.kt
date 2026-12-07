package com.neolock.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neolock.app.ui.theme.BrandBrush
import com.neolock.app.ui.theme.NeoColors
import kotlinx.coroutines.delay

/** Called whenever the user types, so the auto-lock idle timer is reset. */
val LocalInteraction = staticCompositionLocalOf<() -> Unit> { {} }

// ---------------------------------------------------------------- background

@Composable
fun AuroraBackground(content: @Composable BoxScope.() -> Unit) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val p by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora-p",
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NeoColors.Bg1, NeoColors.Bg0)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val r1 = w * 1.0f
                val c1 = Offset(w * (0.05f + 0.25f * p), h * (0.06f + 0.05f * p))
                drawCircle(
                    Brush.radialGradient(listOf(NeoColors.Violet.copy(alpha = 0.40f), Color.Transparent), center = c1, radius = r1),
                    radius = r1, center = c1,
                )
                val r2 = w * 0.95f
                val c2 = Offset(w * (0.95f - 0.25f * p), h * (0.92f - 0.06f * p))
                drawCircle(
                    Brush.radialGradient(listOf(NeoColors.Cyan.copy(alpha = 0.30f), Color.Transparent), center = c2, radius = r2),
                    radius = r2, center = c2,
                )
                val r3 = w * 0.6f
                val c3 = Offset(w * (0.9f - 0.1f * p), h * (0.42f + 0.08f * p))
                drawCircle(
                    Brush.radialGradient(listOf(NeoColors.Pink.copy(alpha = 0.16f), Color.Transparent), center = c3, radius = r3),
                    radius = r3, center = c3,
                )
            },
        content = content,
    )
}

// ---------------------------------------------------------------- glass surfaces

private val glassFill get() = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.04f)))
private val glassStroke get() = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.18f))
)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    var m = modifier.clip(shape).background(glassFill).border(1.dp, glassStroke, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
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
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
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
    val bg = when {
        !enabled -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.10f)))
        danger -> Brush.linearGradient(listOf(NeoColors.Danger, NeoColors.Pink))
        else -> BrandBrush
    }
    val fg = if (enabled) NeoColors.OnBrand else NeoColors.TextTertiary
    Box(
        modifier
            .height(54.dp)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = NeoColors.OnBrand, strokeWidth = 2.5.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
                Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
    Box(
        modifier
            .height(52.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Text(text, color = if (enabled) color else NeoColors.TextTertiary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

@Composable
fun EmojiBadge(emoji: String, size: Dp = 48.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(Brush.linearGradient(listOf(NeoColors.Cyan.copy(alpha = 0.22f), NeoColors.Violet.copy(alpha = 0.22f))))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (size.value * 0.46f).sp)
    }
}

@Composable
fun NeoLogo(size: Dp = 108.dp) {
    Box(
        Modifier
            .size(size)
            .drawBehind {
                val r = this.size.minDimension
                drawCircle(
                    Brush.radialGradient(
                        listOf(NeoColors.Violet.copy(alpha = 0.55f), Color.Transparent),
                        center = center, radius = r * 0.95f,
                    ),
                    radius = r * 0.95f,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size * 0.74f)
                .clip(RoundedCornerShape(size * 0.24f))
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))))
                .border(
                    1.2.dp,
                    Brush.linearGradient(listOf(NeoColors.Cyan, NeoColors.Violet)),
                    RoundedCornerShape(size * 0.24f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Lock, null, tint = NeoColors.Cyan, modifier = Modifier.size(size * 0.38f))
        }
    }
}

// ---------------------------------------------------------------- screen frame

@Composable
fun ScreenFrame(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (onBack != null) GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NeoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            actions()
        }
        content()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(start = 6.dp, top = 14.dp, bottom = 6.dp),
        color = NeoColors.TextTertiary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
    )
}

@Composable
fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.40f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- inputs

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
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder, color = NeoColors.TextTertiary) }) else null,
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
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default
        ),
        trailingIcon = when {
            trailing != null -> trailing
            password -> ({
                Icon(
                    if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (show) "Hide" else "Show",
                    tint = NeoColors.TextSecondary,
                    modifier = Modifier.clip(CircleShape).clickable { show = !show }.padding(6.dp),
                )
            })
            else -> null
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White.copy(alpha = 0.07f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
            errorContainerColor = Color.White.copy(alpha = 0.05f),
            focusedBorderColor = NeoColors.Cyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            errorBorderColor = NeoColors.Danger,
            focusedLabelColor = NeoColors.Cyan,
            unfocusedLabelColor = NeoColors.TextSecondary,
            errorLabelColor = NeoColors.Danger,
            cursorColor = NeoColors.Cyan,
            focusedTextColor = NeoColors.TextPrimary,
            unfocusedTextColor = NeoColors.TextPrimary,
            errorTextColor = NeoColors.TextPrimary,
        ),
    )
}

@Composable
fun GlassSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = NeoColors.Cyan.copy(alpha = 0.85f),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = NeoColors.TextSecondary,
            uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
            uncheckedBorderColor = Color.White.copy(alpha = 0.25f),
        ),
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
            Box(
                Modifier
                    .clip(shape)
                    .background(Color(0xE6141B38))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(shown, color = NeoColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun StrengthMeter(level: com.neolock.app.data.Strength.Level, modifier: Modifier = Modifier) {
    val color = when (level) {
        com.neolock.app.data.Strength.Level.Weak -> NeoColors.Danger
        com.neolock.app.data.Strength.Level.Fair -> NeoColors.Amber
        com.neolock.app.data.Strength.Level.Good -> NeoColors.Cyan
        com.neolock.app.data.Strength.Level.Strong -> NeoColors.Mint
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..4) {
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (i <= level.bars) color else Color.White.copy(alpha = 0.12f))
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(level.label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
