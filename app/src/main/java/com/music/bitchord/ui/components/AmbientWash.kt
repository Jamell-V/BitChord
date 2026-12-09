package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Audiomix, the way Dial paints its pages: a few big soft peach and rose blobs
 * that drift slowly behind everything, and optionally a light fall of soft
 * dots. Drawn straight onto the page background as plain gradients, stepped
 * about 20 times a second so it costs next to nothing while scrolling.
 */
@Composable
fun Modifier.ambientWash(
    primary: Color,
    secondary: Color,
    blobs: Boolean,
    falling: Boolean,
    animate: Boolean,
): Modifier {
    if (!blobs && !falling) return this
    val phase = remember { mutableFloatStateOf(0.15f) }
    if (animate) {
        LaunchedEffect(Unit) {
            val cycle = 60_000L
            val start = withFrameNanos { it } - (phase.floatValue * cycle * 1_000_000L).toLong()
            while (true) {
                delay(50)
                val now = withFrameNanos { it }
                phase.floatValue = ((now - start) / 1_000_000L % cycle) / cycle.toFloat()
            }
        }
    }
    val seeds = remember {
        val r = java.util.Random(7)
        List(26) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.4f, 1.5f + r.nextFloat() * 3.5f) }
    }
    return this.drawBehind {
        val t = phase.floatValue * 2f * PI.toFloat()
        val w = size.width
        val h = size.height
        if (blobs) {
            val radius = max(w, h) * 0.78f
            val list = listOf(
                Triple(Offset(w * (0.5f + 0.38f * sin(t)), h * (0.30f + 0.26f * sin(2f * t + 0.6f))), primary, 0.55f),
                Triple(Offset(w * (0.5f + 0.38f * cos(2f * t + 1.3f)), h * (0.62f + 0.28f * sin(t + 2.2f))), secondary, 0.50f),
                Triple(Offset(w * (0.5f + 0.40f * sin(3f * t + 2.4f)), h * (0.48f + 0.32f * cos(t + 0.9f))), primary, 0.40f),
            )
            list.forEach { (c, col, a) ->
                drawCircle(
                    Brush.radialGradient(
                        listOf(col.copy(alpha = a), col.copy(alpha = a * 0.45f), Color.Transparent),
                        center = c, radius = radius,
                    ),
                    radius, c,
                )
            }
        }
        if (falling) {
            val u = phase.floatValue
            seeds.forEach { s ->
                // Each dot falls at its own speed and sways a little; the wrap joins up so it never jumps.
                val speed = (s[2] * 6f).toInt().coerceAtLeast(2)
                val y = ((s[1] + u * speed) % 1f) * (h + 40f) - 20f
                val x = w * s[0] + sin(t * 3f + s[0] * 9f) * 12f
                val r = s[3].dp.toPx()
                drawCircle(secondary.copy(alpha = 0.22f), r * 2.4f, Offset(x, y))
                drawCircle(Color.White.copy(alpha = 0.55f), r, Offset(x, y))
            }
        }
    }
}
