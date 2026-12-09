package com.music.bitchord.ui.replay.year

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.sin
import kotlin.random.Random

/** Soft lights that drift up the whole screen behind the cards, the way Wrapped keeps the page alive. */
@Composable
internal fun FloatingSparks() {
    val transition = rememberInfiniteTransition(label = "sparks")
    val t by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sparks-t",
    )
    val rnd = remember { Random(11) }
    val seeds = remember { List(34) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat(), rnd.nextFloat()) } }
    Canvas(Modifier.fillMaxSize()) {
        seeds.forEach { p ->
            val speed = (1f + (p[2] * 4f).toInt()) // whole cycles per loop, so the loop is seamless
            val y = 1f - ((t * speed + p[1]) % 1f)
            val x = p[0] + 0.03f * sin((t * 6.2831855f * speed) + p[3] * 6.28f)
            val fade = (sin(y * 3.1415927f)).coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = 0.22f * fade * p[2]),
                radius = (3f + 9f * p[2]) * density,
                center = Offset(x * size.width, y * size.height),
            )
        }
    }
}
