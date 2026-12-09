package com.music.bitchord.ui.screens

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

internal val LyricAnimNames = listOf("Classic", "Zoom", "Slide", "Focus fade", "Rise", "Tilt", "Bounce", "Soft blur", "Word wave", "Letter wave", "Big swell", "Ripple")

/** A small live sample of a lyric animation: three lines, the sung one moving down every moment. */
@Composable
internal fun LyricsAnimPreview(style: Int) {
    var active by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            active = (active + 1) % 3
        }
    }
    val lines = listOf("Feel the rhythm", "Moving all night", "Don’t ever stop")
    Column(
        Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF3A2A4A), Color(0xFF1E2438))))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        lines.forEachIndexed { i, text ->
            val on = i == active
            val sung = i < active
            val act by animateFloatAsState(if (on) 1f else 0f, tween(420, easing = LinearOutSlowInEasing), label = "pa")
            val bounce by animateFloatAsState(if (on) 1f else 0.9f, spring(dampingRatio = 0.38f, stiffness = 260f), label = "pb")
            val classic by animateFloatAsState(if (on) 1f else 0.94f, tween(420), label = "pc")
            if (style >= 8) {
                WavePreviewLine(text, style, on)
                return@forEachIndexed
            }
            Text(
                text,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
                fontWeight = FontWeight.Black,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (style == 7) Modifier.blur((6f * (1f - act)).dp) else Modifier)
                    .graphicsLayer {
                        val sc = when (style) {
                            1 -> 0.82f + 0.24f * act
                            3, 7 -> 1f
                            6 -> bounce
                            else -> classic
                        }
                        scaleX = sc
                        scaleY = sc
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        alpha = if (style == 3) 0.25f + 0.75f * act else 0.35f + 0.65f * act
                        if (style == 2) translationX = (1f - act) * 28.dp.toPx()
                        if (style == 4) translationY = (1f - act) * 12.dp.toPx()
                        if (style == 5) {
                            rotationX = (if (sung) 1f else -1f) * (1f - act) * 28f
                            cameraDistance = 14f * density
                        }
                    },
            )
        }
    }
}

/** A sample line whose words or letters ride a wave while it is the sung line. */
@Composable
private fun WavePreviewLine(text: String, style: Int, on: Boolean) {
    val letters = style == 9 || style == 11
    val amp = when (style) { 8 -> 5f; 9 -> 4.5f; 10 -> 9f; else -> 3.5f }
    val period = when (style) { 8 -> 1500; 9 -> 1300; 10 -> 2200; else -> 850 }
    val step = when (style) { 8 -> 0.8f; 9 -> 0.5f; 10 -> 0.55f; else -> 0.7f }
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable<Float>(
            androidx.compose.animation.core.tween(period, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "wp",
    )
    val env by animateFloatAsState(if (on) 1f else 0f, tween(400), label = "we")
    val pieces = if (letters) text.map { it.toString() } else text.split(" ").mapIndexed { i, w -> if (i == 0) w else " $w" }
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        pieces.forEachIndexed { i, piece ->
            Text(
                piece,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.35f + 0.65f * env),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    val h = 0.5f + 0.5f * kotlin.math.sin(phase - i * step)
                    translationY = -amp.dp.toPx() * env * h * h
                },
            )
        }
    }
}
