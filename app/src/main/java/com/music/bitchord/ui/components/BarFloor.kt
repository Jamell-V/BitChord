package com.music.bitchord.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.PrismPage

/**
 * The page's own background, in step with what is behind, so a bar wearing it
 * has no edge to see. [fade] eases the page's content out into it from above.
 */
@Composable
internal fun Modifier.barFloor(fade: Dp): Modifier {
    val page = MaterialTheme.colorScheme.background
    var at by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { at = it.positionInRoot() }
        // A separate layer only where the fade needs one: it costs time on every frame.
        .graphicsLayer { if (fade > 0.dp) compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            clipRect {
                drawRect(page)
                PrismPage.picture?.let { picture -> translate(-at.x, -at.y) { drawImage(picture) } }
            }
            if (fade > 0.dp) {
                val to = fade.toPx()
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = to),
                    size = Size(size.width, to),
                    blendMode = BlendMode.DstIn,
                )
            }
            drawContent()
        }
}
