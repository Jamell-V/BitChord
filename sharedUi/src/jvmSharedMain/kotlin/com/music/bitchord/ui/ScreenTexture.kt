package com.music.bitchord.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** The grain on the app's own backgrounds: fine, but plainly there. */
const val GRAIN_ON_LIGHT = 0.12f
const val GRAIN_ON_DARK = 0.10f

private val grainCache = HashMap<Triple<Float, Int, Int>, ShaderBrush>()

/**
 * Audiomix: grain that drifts like sand on the wind. Two layers of specks slide past each
 * other at different speeds and angles, so the grain shimmers and flows rather than the
 * whole texture sliding as one sheet. [t] runs 0..1 and loops seamlessly: every offset is
 * a whole number of tiles by the end of the loop.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMovingGrain(strength: Float, speck: Int, t: Float) {
    val tile = (256 - 256 % speck).toFloat()
    val a = 2f * PI.toFloat() * t
    fun layer(brush: ShaderBrush, dx: Float, dy: Float) {
        val x = dx % tile
        val y = dy % tile
        drawContext.transform.translate(x, y)
        drawRect(brush, topLeft = Offset(-x - tile, -y - tile), size = androidx.compose.ui.geometry.Size(size.width + tile * 2, size.height + tile * 2))
        drawContext.transform.translate(-x, -y)
    }
    // The wind: across and a little down, with a gentle sway.
    layer(grainBrush(strength * 0.8f, speck), t * tile * 2f, t * tile + sin(a) * 10f)
    // A finer drift crossing it, so specks seem to tumble past one another.
    layer(grainBrush(strength * 0.5f, speck, seed = 29), -t * tile, t * tile * 2f + cos(a) * 8f)
}

/**
 * Audiomix: film grain. One small tile of light and dark specks covering every pixel,
 * made once per [strength] (0..1, the most any speck shows) and [speck] size, and repeated.
 */

/**
 * Audiomix: still grain everywhere, except in the band from [top] to [bottom] (the zone
 * where the cover fades away), where it drifts like sand. The band's edges are feathered
 * so the moving grain eases out into the still grain with no line between them.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGrainMovingIn(
    strength: Float, speck: Int, t: Float, top: Float, bottom: Float, still: Boolean = true,
) {
    val feather = (bottom - top) * 0.3f
    val mask = Brush.verticalGradient(
        0f to Color.Transparent,
        (top / size.height).coerceIn(0f, 1f) to Color.Transparent,
        ((top + feather) / size.height).coerceIn(0f, 1f) to Color.Black,
        ((bottom - feather) / size.height).coerceIn(0f, 1f) to Color.Black,
        (bottom / size.height).coerceIn(0f, 1f) to Color.Transparent,
        1f to Color.Transparent,
        startY = 0f, endY = size.height,
    )
    val bounds = androidx.compose.ui.geometry.Rect(Offset.Zero, size)
    if (still) {
        // The still grain, with the band cut out of it.
        drawContext.canvas.saveLayer(bounds, Paint())
        drawRect(grainBrush(strength, speck))
        drawRect(mask, blendMode = androidx.compose.ui.graphics.BlendMode.DstOut)
        drawContext.canvas.restore()
    }
    // The moving grain, only inside the band.
    drawContext.canvas.saveLayer(bounds, Paint())
    drawMovingGrain(strength, speck, t)
    drawRect(mask, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    drawContext.canvas.restore()
}

fun grainBrush(strength: Float, speck: Int = 2, seed: Int = 11): ShaderBrush = grainCache.getOrPut(Triple(strength, speck, seed)) {
    val size = 256 - 256 % speck
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    val random = Random(seed)
    var y = 0
    while (y < size) {
        var x = 0
        while (x < size) {
            val v = random.nextFloat() * 2f - 1f
            paint.color = (if (v > 0f) Color.White else Color.Black).copy(alpha = kotlin.math.abs(v) * strength)
            canvas.drawRect(x.toFloat(), y.toFloat(), x + speck.toFloat(), y + speck.toFloat(), paint)
            x += speck
        }
        y += speck
    }
    ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
}

/** The grains each theme can have as its own: strength and speck size. */
private val THEME_GRAINS = listOf(0.20f to 1, 0.12f to 2, 0.18f to 2, 0.14f to 3, 0.28f to 1)

/** The grain and grey veil chosen in Settings, laid over the whole app. Touches pass straight through. */
@Composable
fun ScreenTexture(content: @Composable () -> Unit) {
    val grain by Customize.screenGrain.collectAsState()
    val grey by Customize.screenGrey.collectAsState()
    val home by Customize.homeDesign.collectAsState()
    val player by Customize.playerDesign.collectAsState()
    val backdrop by Customize.backdrop.collectAsState()
    // Every theme has a number, so "its own grain" is the same each time it is worn.
    val theme = (home + maxOf(player, 0) * 3 + backdrop).mod(THEME_GRAINS.size)
    // Audiomix: the chosen background sits under every page, so it shows on all of them.
    val quiet = Backdrops.all.getOrNull(backdrop - 1)
    val grainSpec = remember(grain, theme) {
        when (grain) {
            1 -> 0.15f to 2
            2 -> 0.24f to 2
            3 -> 0.36f to 2
            4 -> GRAIN_ON_LIGHT to 2
            5 -> 0.22f to 1
            6 -> 0.18f to 3
            7 -> THEME_GRAINS[theme]
            // Audiomix: barely there, one pixel per speck, about 2% light either way. You feel it more than see it.
            8 -> 0.065f to 1
            else -> null
        }
    }
    val brush = remember(grainSpec) { grainSpec?.let { grainBrush(it.first, it.second) } }
    // Audiomix: the soft drifting colours and the falling dots are laid over the
    // whole app, so they show on every page and in every theme, light or dark.
    val soft by Customize.softBackground.collectAsState()
    val falling by Customize.fallingDots.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val peach = remember(accent) { lerp(Color(0xFFFFB08F), accent, 0.18f) }
    val rose = remember(accent) { lerp(Color(0xFFF08AA0), accent, 0.25f) }
    val phase = remember { mutableFloatStateOf(0.15f) }
    val drifting = soft == 1 || falling == 1
    if (drifting) {
        LaunchedEffect(Unit) {
            val cycle = 60_000L
            val start = withFrameNanos { it } - (phase.floatValue * cycle * 1_000_000L).toLong()
            while (true) {
                kotlinx.coroutines.delay(50)
                val now = withFrameNanos { it }
                phase.floatValue = ((now - start) / 1_000_000L % cycle) / cycle.toFloat()
            }
        }
    }
    val dots = remember {
        val r = Random(7)
        List(26) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.4f, 1.5f + r.nextFloat() * 3.5f) }
    }
    Box(
        Modifier.fillMaxSize().drawBehind { if (quiet != null) drawBackdrop(quiet) }.drawWithContent {
            drawContent()
            if (soft == 1) {
                val t = phase.floatValue * 2f * PI.toFloat()
                val w = size.width
                val h = size.height
                val radius = max(w, h) * 0.78f
                val blobs = listOf(
                    Triple(Offset(w * (0.5f + 0.38f * sin(t)), h * (0.30f + 0.26f * sin(2f * t + 0.6f))), peach, 0.16f),
                    Triple(Offset(w * (0.5f + 0.38f * cos(2f * t + 1.3f)), h * (0.62f + 0.28f * sin(t + 2.2f))), rose, 0.15f),
                    Triple(Offset(w * (0.5f + 0.40f * sin(3f * t + 2.4f)), h * (0.48f + 0.32f * cos(t + 0.9f))), peach, 0.12f),
                )
                blobs.forEach { (c, col, a) ->
                    drawCircle(
                        Brush.radialGradient(
                            listOf(col.copy(alpha = a), col.copy(alpha = a * 0.45f), Color.Transparent),
                            center = c, radius = radius,
                        ),
                        radius, c,
                    )
                }
            }
            if (falling == 1) {
                val u = phase.floatValue
                val t = phase.floatValue * 2f * PI.toFloat()
                dots.forEach { s ->
                    val speed = (s[2] * 6f).toInt().coerceAtLeast(2)
                    val y = ((s[1] + u * speed) % 1f) * (size.height + 40f) - 20f
                    val x = size.width * s[0] + sin(t * 3f + s[0] * 9f) * 12f
                    val r = s[3].dp.toPx()
                    drawCircle(rose.copy(alpha = 0.18f), r * 2.4f, Offset(x, y))
                    drawCircle(Color.White.copy(alpha = 0.45f), r, Offset(x, y))
                }
            }
            if (grey > 0) drawRect(Color(0xFF8C8C8C), alpha = if (grey == 1) 0.12f else 0.24f)
            // Still on every page: only the player's fade zone moves (see the player wash).
            if (brush != null) drawRect(brush)
        },
        propagateMinConstraints = true,
    ) { content() }
}
