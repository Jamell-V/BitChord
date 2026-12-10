package com.music.bitchord.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * A soft light that drifts slowly behind a sheet, in the colours of the song that
 * is playing. Kept faint on purpose: it should be felt, not seen.
 */
@Composable
internal fun Modifier.softMovingLight(colors: List<Color>): Modifier {
    val t = rememberInfiniteTransition(label = "menuLight")
    val ph = t.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "ph",
    )
    val cols = if (colors.isEmpty()) listOf(Color(0xFF8AB4F8)) else colors
    return this.drawBehind {
        val w = size.width
        val h = size.height
        cols.take(3).forEachIndexed { i, c ->
            val a = ph.value + i * 2.1f
            val centre = Offset(
                w * (0.5f + 0.38f * kotlin.math.sin(a)),
                h * (0.30f + 0.22f * kotlin.math.cos(a * 1.3f)),
            )
            val r = w * 0.8f
            drawCircle(
                Brush.radialGradient(listOf(c.copy(alpha = 0.20f), Color.Transparent), centre, r),
                r, centre,
            )
        }
    }
}
