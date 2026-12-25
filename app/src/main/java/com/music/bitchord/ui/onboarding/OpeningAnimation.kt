package com.music.bitchord.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.music.bitchord.R
import kotlinx.coroutines.launch

private val Coral = Color(0xFFFF7A5C)
private val Rose = Color(0xFFFF2A86)

/**
 * Audiomix: the app opening on white. The logo springs up, soft rings of its pink and orange
 * spread out from it, a little equaliser dances, and the whole lifts away. Once per launch.
 */
@Composable
fun OpeningAnimation() {
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return
    val rise = remember { Animatable(0f) }
    val rings = remember { Animatable(0f) }
    val away = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { rise.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 220f)) }
        rings.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing))
        away.animateTo(1f, tween(320))
        done = true
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = 1f - away.value }.background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = rings.value
            repeat(3) { i ->
                val p = ((t - i * 0.18f) / (1f - i * 0.18f)).coerceIn(0f, 1f)
                if (p > 0f) {
                    drawCircle(
                        if (i == 1) Coral else Rose,
                        radius = 60.dp.toPx() + p * 260.dp.toPx(),
                        alpha = 0.28f * (1f - p),
                        style = Stroke((14f - 9f * p).dp.toPx()),
                    )
                }
            }
            // Five bars under the logo, rising and falling one after another.
            val wide = 6.dp.toPx()
            val gap = 7.dp.toPx()
            val foot = center.y + 108.dp.toPx()
            repeat(5) { i ->
                val h = (8 + 26 * kotlin.math.abs(kotlin.math.sin(t * 7f + i * 0.9f))).dp.toPx() * rise.value.coerceIn(0f, 1f)
                drawRoundRect(
                    if (i % 2 == 0) Rose else Coral,
                    topLeft = androidx.compose.ui.geometry.Offset(center.x - (5 * wide + 4 * gap) / 2 + i * (wide + gap), foot - h),
                    size = androidx.compose.ui.geometry.Size(wide, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(wide / 2),
                )
            }
        }
        Image(
            painterResource(R.drawable.ic_audiomix_logo),
            contentDescription = null,
            modifier = Modifier.size(128.dp).graphicsLayer {
                val s = 0.55f + 0.45f * rise.value + 0.25f * away.value
                scaleX = s
                scaleY = s
                alpha = rise.value.coerceIn(0f, 1f)
            },
        )
    }
}
