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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.PlayerDesign
import com.music.bitchord.ui.PlayerDesigns
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Audiomix: the player's backdrop while a player design is on — the design's own fade
 * (cover melt, mesh, halo, paper, split colour…), in its palette, with the song's cover
 * colours where Settings › Now playing asks for them, softened and slowly drifting.
 *
 * It also sets [PlayerInk]: dark ink on a light design so the player reads as drawn,
 * white while lyrics or the queue are open, which keep their own white text.
 */
@Composable
internal fun DesignPlayerWash(imageUrl: String?, dim: Boolean, modifier: Modifier = Modifier) {
    val d = PlayerDesigns.rememberActive()
    if (d == null) {
        SideEffect { PlayerInk.color = Color.White }
        return
    }
    val source by Customize.playerFadeSource.collectAsStateWithLifecycle()
    val softness by Customize.playerSoftness.collectAsStateWithLifecycle()
    val moving by Customize.playerMoving.collectAsStateWithLifecycle()
    val p = d.colours
    val art = rememberArtworkColors(imageUrl)
    val (dc1, dc2) = p.covers[d.coverColours % p.covers.size]
    val coverCols = art.colors
    // Where the colours come from: the song's cover, the design, or both mixed.
    fun pick(designColour: Color, k: Int): Color {
        val c = coverCols.getOrNull(k % max(1, coverCols.size)) ?: return designColour
        return when (source) {
            1 -> designColour
            2 -> lerp(c, designColour, 0.5f)
            else -> lerp(c, designColour, 0.25f)
        }
    }
    val soft = (softness / 100f).coerceIn(0f, 1f)
    val darkMode = p.dark || dim
    fun calm(c: Color): Color {
        // Softness pulls a colour toward the page; dim mode keeps everything deep enough for white text.
        var out = lerp(c, p.page, soft * 0.45f)
        if (dim && !p.dark) out = lerp(out, Color(0xFF2A2420), 0.55f)
        return out
    }
    val page = if (dim && !p.dark) lerp(p.page, Color(0xFF2A2420), 0.78f) else p.page
    val c1 by animateColorAsState(calm(pick(dc1, 0)), tween(1400), label = "pw1")
    val c2 by animateColorAsState(calm(pick(dc2, 1)), tween(1400), label = "pw2")
    val g1 by animateColorAsState(calm(p.glow1), tween(900), label = "pwg")
    val ac by animateColorAsState(calm(p.accent), tween(900), label = "pwa")
    val pg by animateColorAsState(page, tween(600), label = "pwp")
    val ink = if (darkMode) Color.White else p.fg
    SideEffect { PlayerInk.color = ink }
    val t = if (moving != 0) {
        rememberInfiniteTransition(label = "pwMove")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(28_000, easing = LinearEasing), RepeatMode.Restart), label = "pwT").value
    } else {
        0f
    }
    val grain = remember { List(2600) { Offset(Random(it).nextFloat(), Random(it * 31 + 7).nextFloat()) } }
    Canvas(modifier) {
        drawFade(d, pg, c1, c2, g1, ac, t)
        if (d.grain || d.fade == 5) {
            val pts = grain.map { Offset(it.x * size.width, it.y * size.height) }
            drawPoints(pts, PointMode.Points, if (darkMode) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f), strokeWidth = 2.2f)
        }
    }
}

private fun DrawScope.glow(c: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
    val center = Offset(cx, cy)
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)), center, r), r, center)
}

private fun DrawScope.drawFade(d: PlayerDesign, page: Color, c1: Color, c2: Color, g1: Color, ac: Color, t: Float) {
    val w = size.width
    val h = size.height
    val a = 2f * PI.toFloat() * t
    // A small drift for the moving setting.
    fun dx(k: Int) = w * 0.06f * cos(a + k * 1.7f)
    fun dy(k: Int) = h * 0.04f * sin(a * (if (k % 2 == 0) 1f else -1f) + k)
    drawRect(page)
    when (d.fade) {
        0 -> drawRect(Brush.verticalGradient(0f to lerp(c2, page, 0.35f), 0.6f to lerp(c2, page, 0.55f), 1f to lerp(c1, page, 0.5f)))
        1 -> {
            drawRect(lerp(c1, page, 0.4f))
            glow(c1, 0.9f, w * 0.25f + dx(0), h * 0.25f + dy(0), w * 0.9f)
            glow(c2, 0.85f, w * 0.8f + dx(1), h * 0.6f + dy(1), w * 0.95f)
            glow(g1, 0.6f, w * 0.3f + dx(2), h * 0.9f + dy(2), w * 0.8f)
        }
        2 -> {
            glow(c1, 0.55f, w * 0.15f + dx(0), h * 0.2f + dy(0), w * 0.75f)
            glow(g1, 0.9f, w * 0.9f + dx(1), h * 0.35f + dy(1), w * 0.7f)
            glow(c2, 0.45f, w * 0.3f + dx(2), h * 0.85f + dy(2), w * 0.85f)
            glow(ac, 0.35f, w * 0.85f + dx(3), h * 0.9f + dy(3), w * 0.6f)
        }
        3 -> drawRect(Brush.verticalGradient(0f to lerp(c1, page, 0.25f), 0.45f to lerp(c1, page, 0.55f), 1f to page))
        4 -> glow(c1, 0.75f, w * 0.5f + dx(0), h * 0.3f + dy(0), w * 0.95f)
        5 -> drawRect(Brush.verticalGradient(0f to g1, 0.5f to page, 1f to lerp(g1, c2, 0.3f)))
        6 -> {
            glow(c1, 0.6f, w * 0.2f + dx(0), h * 0.3f + dy(0), w * 0.8f)
            glow(ac, 0.35f, w * 0.75f + dx(1), h * 0.55f + dy(1), w * 0.7f)
            glow(c2, 0.45f, w * 0.35f + dx(2), h * 0.85f + dy(2), w * 0.8f)
        }
        7 -> {
            var y = 0f
            val line = Color.Black.copy(alpha = 0.025f)
            while (y < h) { drawRect(line, Offset(0f, y), Size(w, 1f)); y += 4f * density }
        }
        8 -> drawRect(Brush.verticalGradient(0f to g1, 0.48f to page, 1f to lerp(ac, page, 0.72f)))
        9 -> {
            glow(c1, 0.7f, w * 0.5f + dx(0), h * 0.92f + dy(0), w * 0.9f)
            glow(g1, 0.8f, w * 0.15f + dx(1), h * 0.1f + dy(1), w * 0.7f)
        }
        10 -> Unit
        11 -> drawRoundRect(
            Brush.verticalGradient(listOf(lerp(c1, page, 0.15f), lerp(c1, page, 0.45f)), 0f, h * 0.58f),
            Offset(0f, -60f), Size(w, h * 0.58f + 60f), CornerRadius(36f * density),
        )
        12 -> {
            glow(c1, 0.8f, w * 0.95f + dx(0), h * 0.12f + dy(0), w * 0.8f)
            glow(ac, 0.35f, w * 0.05f + dx(1), h * 0.92f + dy(1), w * 0.7f)
        }
    }
}
