package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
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
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    if (design != null) return designBackdrop(design)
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


/** Audiomix: a Home design's background — its soft glows and fades, and a fine grain where it has one. */
@Composable
private fun Modifier.designBackdrop(d: com.music.bitchord.ui.ActiveDesign): Modifier {
    val p = d.palette
    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val c0 = p.covers[0].first
        val c4 = p.covers[4].first
        // The grain is one small tile, made once and repeated, so scrolling costs nothing extra.
        val grainBrush = if (d.grain > 0f) {
            val n = 256
            val bmp = androidx.compose.ui.graphics.ImageBitmap(n, n)
            val canvas = androidx.compose.ui.graphics.Canvas(bmp)
            val paint = androidx.compose.ui.graphics.Paint()
            val r = java.util.Random(11)
            val a = d.grain * (if (p.dark) 0.16f else 0.11f)
            repeat(2600) {
                val light = r.nextBoolean()
                paint.color = if (light) Color.White.copy(alpha = a * 1.3f) else Color.Black.copy(alpha = a)
                val x = r.nextFloat() * n
                val y = r.nextFloat() * n
                canvas.drawRect(x, y, x + 1.6f, y + 1.6f, paint)
            }
            androidx.compose.ui.graphics.ShaderBrush(
                androidx.compose.ui.graphics.ImageShader(bmp, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated),
            )
        } else null
        onDrawBehind {
            when (d.background) {
                1 -> {
                    drawRect(Brush.radialGradient(listOf(p.glow1, Color.Transparent), center = Offset(w * 0.15f, 0f), radius = w * 1.1f))
                    drawRect(Brush.radialGradient(listOf(p.glow2, Color.Transparent), center = Offset(w, h * 0.3f), radius = w * 0.9f))
                }
                2 -> drawRect(Brush.verticalGradient(0f to p.glow1, 0.45f to p.page, startY = 0f, endY = h))
                3 -> {
                    drawRect(Brush.radialGradient(listOf(c0.copy(alpha = 0.55f), Color.Transparent), center = Offset(w * 0.8f, h * 0.08f), radius = w * 0.75f))
                    drawRect(Brush.radialGradient(listOf(c4.copy(alpha = 0.42f), Color.Transparent), center = Offset(0f, h * 0.6f), radius = w * 0.85f))
                }
                4 -> drawRect(Brush.verticalGradient(0f to p.page, 1f to p.glow1, startY = 0f, endY = h))
                5 -> drawRect(Brush.radialGradient(listOf(p.covers[1].first.copy(alpha = 0.7f), p.page), center = Offset(w * 0.5f, -h * 0.1f), radius = h * 0.6f))
            }
            if (grainBrush != null) drawRect(grainBrush)
        }
    }
}
