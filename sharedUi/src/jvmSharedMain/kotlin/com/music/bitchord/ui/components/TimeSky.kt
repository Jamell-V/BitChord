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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import java.time.LocalTime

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
 * Audiomix: a soft wash behind the top of Home in the playing song's cover
 * colour, fading into the page. With nothing playing it follows the time of
 * day instead (dawn peach, day blue, golden hour, dusk lilac, night indigo).
 * It scrolls away with the page.
 */
@Composable
fun TimeOfDaySky(listState: LazyListState, coverUrl: String? = null, modifier: Modifier = Modifier) {
    var hour by remember { mutableStateOf(nowHours()) }
    LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(60_000); hour = nowHours() }
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val art = com.music.bitchord.ui.player.rememberArtworkColors(coverUrl)
    val seed = if (coverUrl != null) {
        art.colors.take(4).maxByOrNull { c ->
            val mx = maxOf(c.red, c.green, c.blue); val mn = minOf(c.red, c.green, c.blue)
            (mx - mn) * (1f - kotlin.math.abs((mx + mn) / 2f - 0.5f))
        }
    } else null
    val target = when {
        seed == null -> skyAt(hour)
        dark -> lerp(seed, Color.Black, 0.25f)
        else -> lerp(seed, Color.White, 0.3f)
    }
    val sky by androidx.compose.animation.animateColorAsState(target, androidx.compose.animation.core.tween(1400), label = "homeSky")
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
    }
}

private fun nowHours(): Float = LocalTime.now().let { it.hour + it.minute / 60f }
