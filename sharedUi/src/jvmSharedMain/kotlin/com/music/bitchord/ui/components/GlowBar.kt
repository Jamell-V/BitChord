package com.music.bitchord.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp

/**
 * The glow progress bar: a soft track, the played part warming from the accent to
 * white at the playhead, and a long soft bloom of light trailing from the head.
 * One drawing for every bar in the app that shows progress, so they all match.
 */
fun DrawScope.drawGlowBar(
    head: Float,
    width: Float,
    centreY: Float,
    thickness: Float,
    accent: Color,
    track: Color,
) {
    val t = thickness
    val warm = lerp(accent, Color.White, 0.12f)
    drawLine(track, Offset(t / 2, centreY), Offset(width - t / 2, centreY), strokeWidth = t, cap = StrokeCap.Round)
    val h = head.coerceIn(0f, width)
    if (h <= t) return
    // Bloom first, under the bar: a wide ellipse of light centred on the head.
    withTransform({ scale(scaleX = 5.2f, scaleY = 1f, pivot = Offset(h, centreY)) }) {
        val r = t * 2.6f
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.55f), warm.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(h, centreY), radius = r,
            ),
            radius = r, center = Offset(h, centreY),
        )
    }
    drawLine(
        Brush.horizontalGradient(
            0f to warm.copy(alpha = 0.95f),
            0.55f to warm,
            1f to Color.White,
            startX = 0f, endX = h,
        ),
        Offset(t / 2, centreY), Offset(h, centreY),
        strokeWidth = t, cap = StrokeCap.Round,
    )
    drawCircle(Color.White, radius = t * 0.5f, center = Offset(h, centreY))
}
