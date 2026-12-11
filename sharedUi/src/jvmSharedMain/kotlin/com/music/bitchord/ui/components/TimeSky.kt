package com.music.bitchord.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin

/** Audiomix: the sky colour for an hour of the day (fractional hours). */
private fun skyAt(h: Float): Color {
    val stops = listOf(
        0f to Color(0xFF2B2F5C), 5f to Color(0xFF3B3A6E), 6.5f to Color(0xFFF6C4A8),
        9f to Color(0xFFCFE3F2), 15f to Color(0xFFCFE3F2), 17f to Color(0xFFF5C9A0),
        19f to Color(0xFFC9B2D9), 20.5f to Color(0xFF4A4680), 24f to Color(0xFF2B2F5C),
    )
    for (i in 0 until stops.size - 1) {
        val (a, ca) = stops[i]; val (b, cb) = stops[i + 1]
        if (h in a..b) return lerp(ca, cb, (h - a) / (b - a))
    }
    return stops.first().second
}

/**
 * Audiomix: a soft time-of-day sky behind the top of Home — dawn peach, day
 * blue, golden hour, dusk lilac, night indigo — with a small sun or moon
 * that crosses it through the day. It scrolls away with the page.
 */
@Composable
fun TimeOfDaySky(listState: LazyListState, modifier: Modifier = Modifier) {
    var hour by remember { mutableStateOf(nowHours()) }
    LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(60_000); hour = nowHours() }
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val sky = skyAt(hour)
    val isDay = hour in 6f..19.5f
    Canvas(
        modifier
            .fillMaxWidth()
            .height(300.dp)
            .graphicsLayer {
                val gone = listState.firstVisibleItemIndex > 0
                val off = if (gone) 1000f else listState.firstVisibleItemScrollOffset.toFloat()
                translationY = -off
                alpha = if (gone) 0f else (1f - off / 900f).coerceIn(0f, 1f)
            },
    ) {
        val a = if (dark) 0.45f else 0.75f
        drawRect(Brush.verticalGradient(listOf(sky.copy(alpha = a), sky.copy(alpha = a * 0.5f), Color.Transparent)))
        // Sun from 6 to 19.5, moon the rest of the night, on a gentle arc.
        val t = if (isDay) (hour - 6f) / 13.5f else (((hour - 19.5f + 24f) % 24f) / 10.5f)
        val x = size.width * (0.12f + 0.76f * t)
        val y = size.height * (0.42f - 0.22f * sin(PI * t).toFloat())
        val r = 22.dp.toPx()
        if (isDay) {
            val sun = if (hour > 16f || hour < 8f) Color(0xFFFFC98A) else Color(0xFFFFE6A6)
            drawCircle(Brush.radialGradient(listOf(sun.copy(alpha = 0.55f), Color.Transparent), Offset(x, y), r * 2.6f), r * 2.6f, Offset(x, y))
            drawCircle(sun, r, Offset(x, y))
        } else {
            val moon = Color(0xFFEDEBF7)
            drawCircle(Brush.radialGradient(listOf(moon.copy(alpha = 0.35f), Color.Transparent), Offset(x, y), r * 2.4f), r * 2.4f, Offset(x, y))
            drawCircle(moon, r * 0.85f, Offset(x, y))
            drawCircle(sky.copy(alpha = 1f), r * 0.72f, Offset(x + r * 0.38f, y - r * 0.2f))
        }
    }
}

private fun nowHours(): Float = LocalTime.now().let { it.hour + it.minute / 60f }
