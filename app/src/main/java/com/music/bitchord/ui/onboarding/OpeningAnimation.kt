package com.music.bitchord.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.ui.screens.HomeShown
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val Coral = Color(0xFFFF7A5C)
private val Rose = Color(0xFFFF2A86)
private val Ink = Color(0xFF1B1418)
private const val NAME = "Audiomix"

/** A long, gentle settle: quick away from rest, very slow into place. */
private val Silk = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Audiomix: the app opening on white. A soft bloom of the logo's pink and orange opens behind it,
 * the logo settles into place and the name follows letter by letter. It stays until Home has its
 * whole page ready, then melts away, so nothing is seen loading. Once per launch.
 */
@Composable
fun OpeningAnimation() {
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return
    val logo = remember { Animatable(0f) }
    val bloom = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val away = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, tween(900, easing = Silk)) }
        launch { bloom.animateTo(1f, tween(1_600, easing = Silk)) }
        delay(220)
        name.animateTo(1f, tween(850, easing = Silk))
        delay(150)
        // Wait for Home, but never for long: offline or another start page.
        withTimeoutOrNull(1_800) { snapshotFlow { HomeShown.ready }.first { it } }
        away.animateTo(1f, tween(520, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        done = true
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - away.value }
            .background(Color.White)
            // Taps stay here while it covers the page.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = bloom.value
            val reach = 130.dp.toPx() + 150.dp.toPx() * t
            fun glow(colour: Color, dx: Float, dy: Float) {
                val at = Offset(center.x + dx, center.y + dy - 30.dp.toPx())
                drawCircle(
                    Brush.radialGradient(listOf(colour.copy(alpha = 0.26f * t), Color.Transparent), center = at, radius = reach),
                    radius = reach,
                    center = at,
                )
            }
            // The two drift past each other as they open.
            glow(Rose, (-70 + 34 * t).dp.toPx(), (-36 * t).dp.toPx())
            glow(Coral, (70 - 34 * t).dp.toPx(), (40 * t).dp.toPx())
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                val s = 1f + 0.08f * away.value
                scaleX = s
                scaleY = s
            },
        ) {
            Image(
                painterResource(R.drawable.ic_audiomix_logo),
                contentDescription = null,
                modifier = Modifier.size(124.dp).graphicsLayer {
                    val s = 0.82f + 0.18f * logo.value
                    scaleX = s
                    scaleY = s
                    alpha = (logo.value * 1.4f).coerceAtMost(1f)
                },
            )
            Spacer(Modifier.height(18.dp))
            Row {
                NAME.forEachIndexed { i, letter ->
                    Text(
                        letter.toString(),
                        color = Ink,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        modifier = Modifier.graphicsLayer {
                            val p = ((name.value - i * 0.06f) / (1f - (NAME.length - 1) * 0.06f)).coerceIn(0f, 1f)
                            alpha = p
                            translationY = (1f - p) * 14.dp.toPx()
                        },
                    )
                }
            }
        }
    }
}
