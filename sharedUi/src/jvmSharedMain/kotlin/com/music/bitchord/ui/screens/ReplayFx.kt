package com.music.bitchord.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** A soft light that sweeps across a Replay card every few seconds. */
@Composable
internal fun Modifier.replayShine(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val t = rememberInfiniteTransition(label = "replayShine")
    val phase = t.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val x = phase.value * w
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                start = Offset(x - w * 0.25f, 0f),
                end = Offset(x + w * 0.05f, size.height),
            ),
        )
    }
}

/** Glass: a faint highlight and a thin bright edge over a card. Opacity 0..100 sets how strong. */
@Composable
internal fun Modifier.glassSheen(enabled: Boolean, opacity: Int): Modifier {
    if (!enabled) return this
    val a = (opacity / 100f).coerceIn(0f, 1f)
    return this.drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f * a + 0.03f), Color.Transparent, Color.White.copy(alpha = 0.05f * a)),
            ),
        )
        drawRect(Color.White.copy(alpha = 0.10f + 0.20f * a), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
    }
}

/** Little drifting circles behind a card, in the card's own colours. */
@Composable
internal fun Modifier.replayDecor(c1: Color, c2: Color): Modifier {
    val t = rememberInfiniteTransition(label = "replayDecor")
    val ph = t.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
        label = "ph",
    )
    return this.drawBehind {
        val w = size.width
        val h = size.height
        for (i in 0 until 5) {
            val a = ph.value + i * 1.3f
            val cx = w * (0.15f + 0.7f * ((i * 0.23f + 0.1f) % 1f)) + 14.dp.toPx() * kotlin.math.sin(a)
            val cy = h * (0.2f + 0.6f * ((i * 0.37f + 0.2f) % 1f)) + 14.dp.toPx() * kotlin.math.cos(a * 1.2f)
            val r = h * (0.10f + 0.05f * (i % 3))
            drawCircle(
                Brush.radialGradient(listOf((if (i % 2 == 0) c1 else c2).copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), r),
                r, Offset(cx, cy),
            )
        }
        for (i in 0 until 6) {
            val a = ph.value * 2f + i * 1.7f
            val x = w * ((i * 0.19f + 0.07f) % 1f)
            val y = h * (0.1f + 0.8f * ((i * 0.41f) % 1f))
            drawCircle(Color.White.copy(alpha = 0.10f + 0.10f * kotlin.math.sin(a)), 2.dp.toPx(), Offset(x, y))
        }
    }
}
