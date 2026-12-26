package com.music.bitchord.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val Rose = Color(0xFFE59AB0)
private val Peach = Color(0xFFF2B99A)
private val Lilac = Color(0xFFB9ACE0)
private val Sage = Color(0xFF9CC3B0)
private val Sky = Color(0xFF9DBBE3)

/** A soft, slowly drifting wash of colour behind the whole tour. */
@Composable
internal fun SoftBackdrop(base: Color, modifier: Modifier = Modifier) {
    val drift by rememberInfiniteTransition(label = "drift").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    Canvas(modifier.fillMaxSize()) {
        drawRect(base)
        fun glow(colour: Color, x: Float, y: Float, r: Float) {
            val c = Offset(size.width * x, size.height * y)
            val radius = size.width * r
            drawCircle(Brush.radialGradient(listOf(colour.copy(alpha = 0.38f), Color.Transparent), c, radius), radius, c)
        }
        glow(Rose, 0.1f + 0.25f * drift, 0.12f, 0.85f)
        glow(Lilac, 0.95f - 0.2f * drift, 0.38f + 0.08f * drift, 0.9f)
        glow(Peach, 0.2f + 0.15f * drift, 0.85f - 0.06f * drift, 0.85f)
        glow(Sky, 0.85f, 0.95f - 0.12f * drift, 0.7f)
    }
}
