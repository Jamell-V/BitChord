package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.PlayerDesign
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/* ---------------- Audiomix: the parts of the 200 player designs ---------------- */

private val FILLED = mapOf(
    "prev" to "M6 5h2.2v14H6zM20 5.6v12.8a.8.8 0 0 1-1.2.7L9.6 12.7a.8.8 0 0 1 0-1.4l9.2-6.4a.8.8 0 0 1 1.2.7z",
    "next" to "M15.8 5H18v14h-2.2zM4 5.6v12.8a.8.8 0 0 0 1.2.7l9.2-6.4a.8.8 0 0 0 0-1.4L5.2 4.9a.8.8 0 0 0-1.2.7z",
    "pause" to "M7.4 4.5h1.4a1.4 1.4 0 0 1 1.4 1.4v12.2a1.4 1.4 0 0 1-1.4 1.4H7.4A1.4 1.4 0 0 1 6 18.1V5.9a1.4 1.4 0 0 1 1.4-1.4zM15.2 4.5h1.4A1.4 1.4 0 0 1 18 5.9v12.2a1.4 1.4 0 0 1-1.4 1.4h-1.4a1.4 1.4 0 0 1-1.4-1.4V5.9a1.4 1.4 0 0 1 1.4-1.4z",
    "play" to "M7 4.8v14.4a1 1 0 0 0 1.5.86l12-7.2a1 1 0 0 0 0-1.72l-12-7.2A1 1 0 0 0 7 4.8z",
    "prev2" to "M11.5 6.2v11.6L3.6 12zM20.4 6.2v11.6L12.5 12z",
    "next2" to "M12.5 6.2v11.6l7.9-5.8zM3.6 6.2v11.6l7.9-5.8z",
)
private val STROKED = mapOf(
    "prev3" to "M15 5l-7 7 7 7",
    "next3" to "M9 5l7 7-7 7",
    "pause3" to "M8.5 5v14M15.5 5v14",
    "play3" to "M8 5.5v13l10-6.5z",
)
private val glyphCache = HashMap<String, ImageVector>()

/** One of the player designs' glyphs, drawn as in the pictures. */
internal fun playerGlyph(k: String): ImageVector = glyphCache.getOrPut(k) {
    val b = ImageVector.Builder(name = k, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    val f = FILLED[k]
    if (f != null) {
        b.addPath(addPathNodes(f), fill = SolidColor(Color.Black))
    } else {
        b.addPath(addPathNodes(STROKED.getValue(k)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round)
    }
    b.build()
}

private fun onColour(c: Color, ink: Color): Color = if (c.luminance() > 0.62f) Color(0xFF2A2420) else Color.White

/** Previous, play/pause and next in the player design's own style. */
@Composable
internal fun PlayerDesignTransport(
    d: PlayerDesign,
    isPlaying: Boolean,
    isLoading: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val p = d.colours
    val ink = PlayerInk.color
    val darkInk = PlayerInk.dark
    val ac = p.accent
    val page = if (darkInk) p.page else Color(0xFF1E1A17)
    val (pv, nx) = when (d.buttons) {
        3, 7 -> "prev2" to "next2"
        8 -> "prev3" to "next3"
        else -> "prev" to "next"
    }
    val pz = if (d.buttons == 8) (if (isPlaying) "pause3" else "play3") else (if (isPlaying) "pause" else "play")

    @Composable
    fun skip(k: String, enabled: Boolean, size: Dp, onClick: () -> Unit, frame: Modifier = Modifier) {
        Box(
            frame.clip(CircleShape).clickable(enabled = enabled, onClick = onClick).padding(6.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(playerGlyph(k), null, tint = ink.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(size)) }
    }

    @Composable
    fun middle(bg: Color, fg: Color, shape: Shape, size: Dp, extra: Modifier = Modifier, glyph: Dp = size * 0.42f) {
        Box(
            Modifier.then(extra).size(size).clip(shape).background(bg).clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) CircularProgressIndicator(color = fg, strokeWidth = 3.dp, modifier = Modifier.size(size * 0.36f))
            else Icon(playerGlyph(pz), null, tint = fg, modifier = Modifier.size(glyph))
        }
    }

    val gap = when (d.buttons) { 2, 6 -> 24.dp; 9 -> 14.dp; 3, 8 -> 44.dp; else -> 36.dp }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (d.buttons) {
            0 -> {
                skip(pv, previousEnabled, 34.dp, onPrevious)
                middle(if (darkInk) Color.White else ink, if (darkInk) ink else page, CircleShape, 82.dp, Modifier.shadow(12.dp, CircleShape, clip = false))
                skip(nx, nextEnabled, 34.dp, onNext)
            }
            1 -> {
                skip(pv, previousEnabled, 32.dp, onPrevious)
                middle(ac, onColour(ac, ink), CircleShape, 80.dp, Modifier.shadow(14.dp, CircleShape, clip = false, ambientColor = ac, spotColor = ac))
                skip(nx, nextEnabled, 32.dp, onNext)
            }
            2 -> {
                skip(pv, previousEnabled, 22.dp, onPrevious, Modifier.size(56.dp).border(1.5.dp, ink.copy(alpha = 0.3f), CircleShape))
                middle(Color.Transparent, ink, CircleShape, 80.dp, Modifier.border(2.dp, ink, CircleShape))
                skip(nx, nextEnabled, 22.dp, onNext, Modifier.size(56.dp).border(1.5.dp, ink.copy(alpha = 0.3f), CircleShape))
            }
            3 -> {
                skip(pv, previousEnabled, 42.dp, onPrevious)
                middle(Color.Transparent, ink, CircleShape, 76.dp, glyph = 62.dp)
                skip(nx, nextEnabled, 42.dp, onNext)
            }
            4 -> {
                skip(pv, previousEnabled, 32.dp, onPrevious)
                middle(ink, if (darkInk) p.page else Color(0xFF1E1A17), RoundedCornerShape(26.dp), 80.dp)
                skip(nx, nextEnabled, 32.dp, onNext)
            }
            5 -> Row(
                Modifier.clip(RoundedCornerShape(40.dp)).background(if (darkInk) Color.White.copy(alpha = 0.6f) else ink.copy(alpha = 0.1f))
                    .border(1.dp, ink.copy(alpha = 0.1f), RoundedCornerShape(40.dp)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                skip(pv, previousEnabled, 26.dp, onPrevious, Modifier.size(60.dp))
                middle(ac, onColour(ac, ink), CircleShape, 70.dp)
                skip(nx, nextEnabled, 26.dp, onNext, Modifier.size(60.dp))
            }
            6 -> {
                val base = if (darkInk) lerp(p.page, Color.White, 0.25f) else lerp(p.page, Color.White, 0.05f)
                skip(pv, previousEnabled, 22.dp, onPrevious, Modifier.shadow(8.dp, CircleShape).size(60.dp).background(base, CircleShape))
                middle(base, ac, CircleShape, 84.dp, Modifier.shadow(10.dp, CircleShape, clip = false))
                skip(nx, nextEnabled, 22.dp, onNext, Modifier.shadow(8.dp, CircleShape).size(60.dp).background(base, CircleShape))
            }
            7 -> {
                skip(pv, previousEnabled, 22.dp, onPrevious, Modifier.padding(end = 10.dp))
                middle(ink, if (darkInk) p.page else Color(0xFF1E1A17), CircleShape, 92.dp, Modifier.shadow(16.dp, CircleShape, clip = false))
                skip(nx, nextEnabled, 22.dp, onNext, Modifier.padding(start = 10.dp))
            }
            8 -> {
                skip(pv, previousEnabled, 22.dp, onPrevious)
                middle(Color.Transparent, ink, CircleShape, 56.dp, glyph = 32.dp)
                skip(nx, nextEnabled, 22.dp, onNext)
            }
            9 -> {
                skip(pv, previousEnabled, 26.dp, onPrevious, Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(ink.copy(alpha = 0.08f)))
                middle(ac, onColour(ac, ink), RoundedCornerShape(20.dp), 78.dp)
                skip(nx, nextEnabled, 26.dp, onNext, Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(ink.copy(alpha = 0.08f)))
            }
            else -> {
                skip(pv, previousEnabled, 30.dp, onPrevious)
                val fg = if (darkInk) p.page else Color(0xFF1E1A17)
                Row(
                    Modifier.clip(RoundedCornerShape(32.dp)).background(ink).clickable(onClick = onPlayPause).padding(horizontal = 26.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(playerGlyph(if (isPlaying) "pause" else "play"), null, tint = fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isPlaying) "Pause" else "Play", color = fg, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                }
                skip(nx, nextEnabled, 30.dp, onNext)
            }
        }
    }
}

/** The bottom row's container in the player design's style: shape, fill and edge (null edge for none). */
internal data class CapsuleLook(val shape: Shape, val fill: Color, val edge: Color?)

internal fun capsuleLook(d: PlayerDesign): CapsuleLook {
    val ink = PlayerInk.color
    val glass = if (PlayerInk.dark) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
    return when (d.capsule) {
        0 -> CapsuleLook(CircleShape, glass, ink.copy(alpha = 0.12f))
        1 -> CapsuleLook(RoundedCornerShape(20.dp), ink.copy(alpha = 0.07f), null)
        5 -> CapsuleLook(RoundedCornerShape(24.dp), ink.copy(alpha = 0.06f), null)
        4 -> CapsuleLook(CircleShape, Color.Transparent, ink.copy(alpha = 0.10f))
        else -> CapsuleLook(CircleShape, Color.Transparent, null)
    }
}

/**
 * The progress bar in the player design's style, drawn over the real seek bar (which
 * stays underneath, invisible, for dragging). [t] is 0..1 played.
 */
internal fun DrawScope.drawDesignBar(d: PlayerDesign, t: Float, ink: Color, accent: Color) {
    val w = size.width
    val cy = size.height / 2f
    val dp = density
    val track = ink.copy(alpha = 0.16f)
    val x = w * t.coerceIn(0f, 1f)
    fun line(c: Color, from: Float, to: Float, thick: Float) {
        if (to > from) drawRoundRect(c, Offset(from, cy - thick / 2), Size(to - from, thick), CornerRadius(thick / 2))
    }
    when (d.bar) {
        0 -> { line(track, 0f, w, 3 * dp); line(ink, 0f, x, 3 * dp) }
        1 -> { line(track, 0f, w, 12 * dp); line(accent, 0f, x, 12 * dp) }
        2 -> {
            val n = 32
            for (k in 0 until n) {
                val on = k.toFloat() / n < t
                val cx = (w - 7 * dp) * k / (n - 1) + 3.5f * dp
                drawCircle(if (on) accent else ink.copy(alpha = 0.2f), (if (on) 3.5f else 2.5f) * dp, Offset(cx, cy))
            }
        }
        3 -> {
            val n = 46
            for (k in 0 until n) {
                val hgt = (6 + abs(sin(k * 1.7f) * 18 + sin(k * 0.6f) * 8)) * dp * 0.8f
                val cx = (w - 3.4f * dp) * k / (n - 1)
                drawRoundRect(if (k.toFloat() / n < t) accent else ink.copy(alpha = 0.18f), Offset(cx, cy - hgt / 2), Size(3.4f * dp, hgt), CornerRadius(2 * dp))
            }
        }
        4 -> {
            val n = 12
            val gap = 5 * dp
            val seg = (w - gap * (n - 1)) / n
            for (k in 0 until n) line(if ((k + 0.5f) / n < t) ink else ink.copy(alpha = 0.15f), k * (seg + gap), k * (seg + gap) + seg, 6 * dp)
        }
        5 -> {
            line(ink.copy(alpha = 0.18f), x, w, 3 * dp)
            val path = Path()
            var px = 0f
            path.moveTo(0f, cy)
            while (px <= x) { path.lineTo(px, cy + sin(px / (7 * dp)) * 4 * dp); px += 2 * dp }
            drawPath(path, accent, style = Stroke(3 * dp, cap = StrokeCap.Round))
            drawCircle(accent, 6.5f * dp, Offset(x, cy))
        }
        6, 7 -> {
            line(track, 0f, w, 4 * dp)
            drawRoundRect(accent.copy(alpha = 0.35f), Offset(0f, cy - 6 * dp), Size(x, 12 * dp), CornerRadius(6 * dp))
            line(accent, 0f, x, 4 * dp)
        }
        8 -> {
            line(track, 0f, w, 4 * dp); line(ink, 0f, x, 4 * dp)
            drawCircle(Color.Black.copy(alpha = 0.12f), 9 * dp, Offset(x, cy + 1.5f * dp))
            drawCircle(if (PlayerInk.dark) Color.White else ink, 8 * dp, Offset(x, cy))
        }
        9 -> {
            var px = 0f
            while (px < w) {
                drawRect(if (px < x) accent else ink.copy(alpha = 0.25f), Offset(px, cy - 1.5f * dp), Size(minOf(6 * dp, w - px), 3 * dp))
                px += 11 * dp
            }
        }
        10 -> {
            drawRoundRect(ink.copy(alpha = 0.08f), Offset(0f, cy - 13 * dp), Size(w, 26 * dp), CornerRadius(13 * dp))
            drawRoundRect(accent.copy(alpha = 0.5f), Offset(0f, cy - 13 * dp), Size(maxOf(x, 26 * dp), 26 * dp), CornerRadius(13 * dp))
        }
        11 -> {
            line(track, 0f, w, 4 * dp); line(accent, 0f, x, 4 * dp)
            val s = 9 * dp
            val heart = Path().apply {
                moveTo(x, cy + s * 0.8f)
                cubicTo(x - s * 1.6f, cy - s * 0.1f, x - s * 0.9f, cy - s * 1.3f, x, cy - s * 0.45f)
                cubicTo(x + s * 0.9f, cy - s * 1.3f, x + s * 1.6f, cy - s * 0.1f, x, cy + s * 0.8f)
                close()
            }
            drawPath(heart, accent)
        }
        12 -> {
            line(ink.copy(alpha = 0.15f), 0f, w, 2 * dp); line(ink.copy(alpha = 0.7f), 0f, x, 2 * dp)
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.6f), accent.copy(alpha = 0f)), Offset(x, cy), 16 * dp), 16 * dp, Offset(x, cy))
            drawCircle(accent, 6 * dp, Offset(x, cy))
        }
        13 -> {
            val n = 60
            for (k in 0 until n) {
                val hgt = (if (k % 5 == 0) 16 else 9) * dp
                val cx = (w - 2 * dp) * k / (n - 1)
                drawRoundRect(if (k.toFloat() / n < t) accent else ink.copy(alpha = 0.2f), Offset(cx, cy - hgt / 2), Size(2 * dp, hgt), CornerRadius(dp))
            }
        }
        else -> { line(ink.copy(alpha = 0.1f), 0f, w, 2 * dp); line(ink.copy(alpha = 0.55f), 0f, x, 2 * dp) }
    }
}

@Suppress("unused")
private fun wobble(a: Float) = cos(a)
