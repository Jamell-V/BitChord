package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/*
 * Audiomix: the look and motion of Orion Store (github.com/RookieEnough/Orion-Store, GPL-3.0) —
 * tonal colour pairs, round tinted icon bubbles, scalloped "cookie" and petal shapes that turn
 * slowly, squash-on-press and rise-in entrances — rebuilt here for this app's Compose version.
 */

/** The accent of the Settings page being shown; rows and headers take their colour from it. */
val LocalPageAccent = compositionLocalOf { Color(0xFF6366F1) }

/** A pastel container and a legible icon tone of [c], in light and in dark. */
@Composable
fun tonal(c: Color): Pair<Color, Color> {
    val hsl = hslOf(c)
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sat = (hsl[1] * 0.7f).coerceAtMost(0.75f)
    return Color.hsl(hsl[0], sat, if (light) 0.88f else 0.26f) to Color.hsl(hsl[0], hsl[1].coerceAtMost(0.8f), if (light) 0.32f else 0.82f)
}

private fun hslOf(c: Color): FloatArray {
    val r = c.red; val g = c.green; val b = c.blue
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val l = (mx + mn) / 2f
    val d = mx - mn
    if (d < 1e-4f) return floatArrayOf(0f, 0f, l)
    val s = d / (1f - abs(2f * l - 1f))
    val h = when (mx) { r -> 60f * (((g - b) / d) % 6f); g -> 60f * ((b - r) / d + 2f); else -> 60f * ((r - g) / d + 4f) }
    return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l)
}

/** The Settings-style 40dp circle in [c]'s tonal pair, with [icon] in it. */
@Composable
fun TonalIcon(icon: ImageVector, c: Color, size: Dp = 40.dp) {
    val (bg, fg) = tonal(c)
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size * 0.55f), tint = fg)
    }
}

/** Kinds of soft shape: scalloped cookies, petals, clovers, a sun, a gem, a pill-like blob. */
enum class OrionShape(val points: Int, val depth: Float, val sharpness: Float) {
    Cookie9(9, 0.08f, 1f), Cookie6(6, 0.09f, 1f), Cookie4(4, 0.12f, 1f), Flower(8, 0.18f, 0.6f),
    Clover(4, 0.28f, 0.5f), Sunny(12, 0.07f, 1.6f), Gem(6, 0.04f, 2.5f), Burst(10, 0.12f, 1.4f), Blob(3, 0.06f, 1f),
}

/** [kind] as a Shape, turned by [turn] degrees. */
class PolyShape(private val kind: OrionShape, private val turn: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r = minOf(cx, cy)
        val path = Path()
        val steps = 180
        for (i in 0..steps) {
            val t = 2f * PI.toFloat() * i / steps
            val wave = cos(kind.points * t)
            // sharpness > 1 points the lobes, < 1 rounds them out.
            val shaped = sign(wave) * abs(wave).pow(1f / kind.sharpness)
            val rr = r * (1f - kind.depth + kind.depth * shaped)
            val a = t + turn * PI.toFloat() / 180f
            val x = cx + rr * cos(a); val y = cy + rr * sin(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A shape that turns slowly forever, filled with [color]: the hero ornament of a page. */
@Composable
fun Spinner(kind: OrionShape, color: Color, size: Dp, modifier: Modifier = Modifier, periodMs: Int = 30_000) {
    val turn by rememberInfiniteTransition(label = "spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "spinTurn",
    )
    Box(modifier.size(size).graphicsLayer { rotationZ = turn }.background(color, PolyShape(kind)))
}

/** Squash-on-press with a springy return, for cards, rows and tiles. */
@Composable
fun Modifier.springClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val k by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    return this.graphicsLayer { scaleX = k; scaleY = k }.clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

/** Rise-and-fade entrance, once, staggered by [index] (only the first screenful moves). */
@Composable
fun Modifier.reveal(index: Int = 0): Modifier {
    if (index > 8) return this
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index.coerceIn(0, 8) * 45L)
        p.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow))
        done = true
    }
    return graphicsLayer { alpha = p.value.coerceIn(0f, 1f); translationY = (1f - p.value) * 28.dp.toPx() }
}

/**
 * Audiomix: a thin waveform that breathes while music plays and rests when it's paused —
 * for the mini player, so you can see music is on at a glance.
 */
@Composable
fun MiniWave(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, (2f * PI).toFloat(), infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "waveT",
    )
    val calm by animateFloatAsState(if (playing) 1f else 0.25f, tween(500), label = "waveCalm")
    androidx.compose.foundation.Canvas(modifier) {
        val bars = 28
        val gap = size.width / bars
        val w = (gap * 0.45f).coerceAtLeast(1.5f)
        for (i in 0 until bars) {
            val phase = if (playing) t else 0.6f
            val v = 0.35f + 0.65f * abs(sin(phase * (1f + (i % 3) * 0.35f) + i * 0.7f) * cos(i * 0.31f + phase * 0.5f))
            val h = size.height * (0.25f + 0.75f * v * calm)
            val x = i * gap + gap / 2f
            drawLine(
                color.copy(alpha = 0.35f + 0.5f * v),
                androidx.compose.ui.geometry.Offset(x, (size.height - h) / 2f),
                androidx.compose.ui.geometry.Offset(x, (size.height + h) / 2f),
                strokeWidth = w,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
    }
}
