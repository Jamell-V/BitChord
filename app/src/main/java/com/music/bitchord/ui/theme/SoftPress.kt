package com.music.bitchord.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What a touch does: the thing under the finger gives a little and tints blue, at once. */
internal object SoftPress : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = SoftPressNode(interactionSource)
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = -7
}

private class SoftPressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val level = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var moving: Job? = null
            source.interactions.collect { touch ->
                if (touch !is PressInteraction) return@collect
                moving?.cancel()
                moving = launch {
                    level.animateTo(1f, tween(60))
                    if (touch !is PressInteraction.Press) level.animateTo(0f, tween(160))
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val p = level.value
        // A whole page or a big panel neither shrinks nor tints.
        if (p == 0f || size.height > 220.dp.toPx()) {
            drawContent()
            return
        }
        scale(1f - 0.045f * p) { this@draw.drawContent() }
        drawRect(Color(0xFF4C6FD0), alpha = 0.14f * p)
    }
}
