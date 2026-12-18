package com.music.bitchord.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

/**
 * The meteor progress bar: a soft track, and the played part burning brightest at the
 * playhead and fading away behind it, like a meteor's tail. All of the light stays inside
 * the bar itself; nothing glows around it. One drawing for every bar in the app that shows
 * progress, so they all match.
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
    drawLine(track, Offset(t / 2, centreY), Offset(width - t / 2, centreY), strokeWidth = t, cap = StrokeCap.Round)
    val h = head.coerceIn(0f, width)
    if (h <= t) return
    val hot = lerp(accent, Color.White, 0.55f)
    // The tail: dim where the song began, warming steadily, then white-hot at the head.
    drawLine(
        Brush.horizontalGradient(
            0f to accent.copy(alpha = 0.10f),
            0.45f to accent.copy(alpha = 0.32f),
            0.78f to accent.copy(alpha = 0.70f),
            0.93f to hot,
            1f to Color.White,
            startX = 0f, endX = h,
        ),
        Offset(t / 2, centreY), Offset(h - t / 2, centreY),
        strokeWidth = t, cap = StrokeCap.Round,
    )
    // The head itself, inside the bar's own thickness.
    drawCircle(Color.White, radius = t * 0.5f, center = Offset(h - t / 2, centreY))
}
