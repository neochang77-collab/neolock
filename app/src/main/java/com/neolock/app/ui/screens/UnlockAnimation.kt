package com.neolock.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.neolock.app.ui.theme.NeoTheme
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

/** The vault dial: turns as you type or drag, spins while checking, and the shackle lifts on success. */
@Composable
fun VaultDial(length: Int, busy: Boolean, opening: Boolean, modifier: Modifier = Modifier) {
    val c = NeoTheme.colors
    val accent = c.OrangeBright
    // Dark keeps the obsidian dial; light uses a porcelain face with a recessed hub.
    val face = if (c.isDark) Color(0xFF0E0F14) else c.Surface
    val hub = if (c.isDark) Color(0xFF1F212C) else c.SurfaceInset
    var target by remember { mutableFloatStateOf(0f) }
    var previous by remember { mutableIntStateOf(0) }
    val gather = remember { Animatable(0f) }
    LaunchedEffect(length) {
        if (length != previous) target += if (length > previous) 24f else -24f
        previous = length
        gather.snapTo(0f)
        gather.animateTo(1f, tween(900, easing = LinearEasing))
    }
    LaunchedEffect(busy) {
        if (busy) for (step in listOf(220f, -160f, 90f)) { target += step; delay(430) }
    }
    val angle by animateFloatAsState(target, tween(430), label = "dial")
    val fill by animateFloatAsState(
        if (opening) 1f else if (length == 0) 0.78f else minOf(0.2f + length * 0.08f, 1f), tween(500), label = "arc",
    )
    val lift by animateFloatAsState(if (opening) -9f else 0f, spring(dampingRatio = 0.4f), label = "shackle")
    val shackle = remember { svg("M106 118v-13a14 14 0 0 1 28 0v13h-7v-13a7 7 0 0 0-14 0v13z") }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }

    Canvas(
        modifier.size(154.dp).pointerInput(Unit) {
            detectDragGestures { change, _ ->
                fun at(p: Offset) = Math.toDegrees(atan2(p.y - size.height / 2f, p.x - size.width / 2f).toDouble()).toFloat()
                target += (at(change.position) - at(change.previousPosition) + 540f) % 360f - 180f
                change.consume()
            }
        },
    ) {
        scale(size.width / 240f, pivot = Offset.Zero) {
            val mid = Offset(120f, 120f)
            drawCircle(face, 106f, mid)
            if (!c.isDark) drawCircle(c.BevelMid, 106f, mid, style = Stroke(2f))
            drawArc(accent, 135f, fill * 270f, false, Offset(22f, 22f), Size(196f, 196f), style = Stroke(5f, cap = StrokeCap.Round))
            rotate(angle, mid) {
                for (i in 0 until 46) rotate(-135f + i * 6f, mid) {
                    val tick = when {
                        i / 45f <= fill -> accent.copy(alpha = 0.8f)
                        c.isDark -> accent.copy(alpha = 0.15f)
                        i % 5 == 0 -> c.LogoTickMajorOff
                        else -> c.LogoTickMinorOff
                    }
                    drawLine(tick,
                        Offset(120f, 32f), Offset(120f, if (i % 5 == 0) 47f else 41f), if (i % 5 == 0) 3f else 1.5f)
                }
            }
            val a = Math.toRadians(fill * 270.0 - 225.0)
            val knob = Offset(120f + 98f * cos(a).toFloat(), 120f + 98f * sin(a).toFloat())
            drawCircle(accent, 12f, knob)
            drawCircle(Color(0xFFFFE9DC), 6f, knob)
            drawCircle(hub, 62f, mid)
            rotate(0f, mid) {
                drawContext.transform.translate(0f, lift)
                drawPath(shackle, accent)
                drawContext.transform.translate(0f, -lift)
            }
            drawRoundRect(accent, Offset(101f, 114f), Size(38f, 31f), androidx.compose.ui.geometry.CornerRadius(5f))
            drawCircle(hub, 4.5f, Offset(120f, 129f))
            // Random cipher glyphs spiral in, never the typed characters.
            val t = gather.value
            if (t < 1f) {
                paint.color = accent.copy(alpha = minOf(1f, t * 4f) * (1f - t * t * t)).toArgb()
                paint.textSize = 22f
                for (i in 0 until 14) {
                    val r = (200f + (i * 37) % 160) * (1f - t * t)
                    val g = i * 2.4f + t * 3f
                    drawContext.canvas.nativeCanvas.drawText("#$%&*@?01".substring(i % 9, i % 9 + 1),
                        120f + cos(g) * r, 120f + sin(g) * r, paint)
                }
            }
        }
    }
}

/** Fingerprint button: ridges light up with a sweeping scan line while the phone checks your finger. */
@Composable
fun FingerprintButton(scanning: Boolean, matched: Boolean, onClick: () -> Unit) {
    val accent = NeoTheme.colors.OrangeBright
    val idle = if (NeoTheme.colors.isDark) Color(0xFF6B7188) else Color(0xFF9AA0B2)
    val ridges = remember {
        listOf("M14 24a18 18 0 0 1 36 0v8", "M14 32v8", "M20 48V24a12 12 0 0 1 24 0v14q0 8 6 10",
            "M26 54V25a6 6 0 0 1 12 0v15q0 9 5 14", "M32 25v18q0 8 3 14", "M20 53v3").map(::svg)
    }
    val lit by animateFloatAsState(if (scanning || matched) 1f else 0f, tween(1300), label = "ridges")
    val loop = rememberInfiniteTransition(label = "scan")
    val sweep by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "line")
    val ping by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(700)), label = "ping")
    Canvas(Modifier.size(72.dp).clip(CircleShape).clickable(onClickLabel = "Unlock with fingerprint", onClick = onClick)) {
        val stroke = Stroke(2.6f, cap = StrokeCap.Round)
        drawCircle(accent.copy(alpha = if (scanning) 1f - ping else 0.3f), size.width / 2f - 2f, style = Stroke(4f))
        val inset = size.width * 0.14f
        drawContext.transform.translate(inset, inset)
        scale((size.width - inset * 2) / 64f, pivot = Offset.Zero) {
            ridges.forEach { path ->
                drawPath(path, idle, style = stroke)
                val measure = PathMeasure().apply { setPath(path, false) }
                val part = Path()
                measure.getSegment(0f, measure.length * lit, part, true)
                if (lit > 0f) drawPath(part, accent, style = stroke)
            }
            if (scanning) drawLine(accent, Offset(4f, 8f + 48f * sweep), Offset(60f, 8f + 48f * sweep), 2f)
        }
    }
}
