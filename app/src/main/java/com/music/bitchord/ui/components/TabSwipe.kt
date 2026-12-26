package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Audiomix: swipe left or right to move between the tabs of the bottom bar. The
 * page follows the finger. Rows that scroll sideways and songs that swipe keep
 * their own gesture: they take the finger before the page does.
 */
fun Modifier.tabSwipe(enabled: Boolean, index: Int, count: Int, onSwipe: (Int) -> Unit): Modifier = composed {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val at by rememberUpdatedState(index)
    val go by rememberUpdatedState(onSwipe)
    this
        .graphicsLayer { translationX = offset.value }
        .then(
            if (!enabled) Modifier else Modifier.pointerInput(count) {
                val velocity = VelocityTracker()
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { velocity.resetTracking(); dragged = offset.value },
                    onDragCancel = { scope.launch { offset.animateTo(0f, spring(stiffness = 700f)) } },
                    onDragEnd = {
                        val speed = velocity.calculateVelocity().x
                        val wide = size.width.toFloat()
                        val flung = abs(speed) > 700f && speed * dragged > 0f
                        val step = if (flung || abs(dragged) > wide * 0.25f) (if (dragged < 0f) 1 else -1) else 0
                        val next = at + step
                        scope.launch {
                            if (step == 0 || next !in 0 until count) {
                                offset.animateTo(0f, spring(stiffness = 700f))
                            } else {
                                offset.animateTo(-step * wide, tween(110, easing = FastOutLinearInEasing))
                                go(next)
                                offset.snapTo(step * wide)
                                offset.animateTo(0f, tween(190, easing = LinearOutSlowInEasing))
                            }
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    velocity.addPosition(change.uptimeMillis, change.position)
                    // Nothing past the first or last tab: the page only gives a little.
                    val off = (at == 0 && dragged + amount > 0f) || (at == count - 1 && dragged + amount < 0f)
                    dragged += if (off) amount * 0.25f else amount
                    val to = dragged
                    scope.launch { offset.snapTo(to) }
                }
            },
        )
}
