package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.HomeDesigns
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Audiomix: the player's backdrop while a Home design is on. Four soft colour
 * clouds that slowly drift (or hold still), taken from the song's cover, from the
 * design's palette, or from both blended, per Settings › Now playing. Softness
 * pulls the colours toward a dusty, muted version of themselves. The colours are
 * kept in a mid range so the player's white text always stays readable.
 */
@Composable
internal fun DesignPlayerWash(imageUrl: String?, modifier: Modifier = Modifier) {
    val d = HomeDesigns.rememberActive() ?: return
    val source by Customize.playerFadeSource.collectAsStateWithLifecycle()
    val softness by Customize.playerSoftness.collectAsStateWithLifecycle()
    val moving by Customize.playerMoving.collectAsStateWithLifecycle()
    val p = d.palette
    val art = rememberArtworkColors(imageUrl)
    val designCols = listOf(p.accent, p.glow1, p.covers[0].first, p.glow2)
    val coverCols = art.colors.ifEmpty { designCols }
    val raw = List(4) { i ->
        val c = coverCols[i % coverCols.size]
        when (source) {
            1 -> designCols[i]
            2 -> lerp(c, designCols[i], 0.5f)
            else -> c
        }
    }
    val soft = (softness / 100f).coerceIn(0f, 1f)
    val target = raw.map { soften(it, soft) }
    val c0 by animateColorAsState(target[0], tween(1400), label = "wash0")
    val c1 by animateColorAsState(target[1], tween(1400), label = "wash1")
    val c2 by animateColorAsState(target[2], tween(1400), label = "wash2")
    val c3 by animateColorAsState(target[3], tween(1400), label = "wash3")
    val t = if (moving != 0) {
        val tr = rememberInfiniteTransition(label = "washMove")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart), label = "washT").value
    } else 0f
    Canvas(modifier) {
        val cols = listOf(c0, c1, c2, c3)
        val base = lerp(lerp(c0, c2, 0.5f), Color.Black, 0.35f)
        drawRect(base)
        val w = size.width
        val h = size.height
        val r = max(w, h) * 0.62f
        cols.forEachIndexed { i, c ->
            val a = 2f * PI.toFloat() * (t + i / 4f)
            val center = Offset(
                w * (0.5f + 0.34f * cos(a + i)),
                h * (0.42f + 0.30f * sin(a * (if (i % 2 == 0) 1f else -1f) + i * 0.7f)),
            )
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.85f), c.copy(alpha = 0f)), center, r), r, center)
        }
        // A gentle shade toward the bottom, under the controls.
        drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.32f)))
    }
}

private fun lum(c: Color) = c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f

/** Muted by [s] (0 = as it is, 1 = very dusty), then held between dim and mid so white text reads on it. */
private fun soften(c: Color, s: Float): Color {
    val l = lum(c)
    var out = lerp(c, Color(l, l, l), s * 0.55f)
    // A warm haze lifts very dark colours a little, so a soft wash never turns to black.
    out = lerp(out, Color(0.42f, 0.36f, 0.33f), s * 0.25f)
    val ol = lum(out)
    if (ol > 0.46f) {
        val k = 0.46f / ol
        out = Color(out.red * k, out.green * k, out.blue * k)
    } else if (ol < 0.10f) {
        out = lerp(out, Color(0.30f, 0.27f, 0.26f), 0.35f)
    }
    return out
}
