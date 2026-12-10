package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Audiomix: when the tab bar slides away on scroll, the mini player slides down with it and stops at
 * the place the tab bar's own face stood, so it keeps the same gap from the screen's bottom edge.
 */
internal class MiniSlide(private val footPx: Float, private val gapPx: Float) {
    private val barHeight = IntArray(1)

    /** Goes on the tab bar: remembers how tall it is, edge space included. */
    val bar: Modifier = Modifier.onSizeChanged { barHeight[0] = it.height }

    /** Goes on the mini player; [away] is 0 with the tab bar in place and 1 once it is gone. */
    fun mini(away: () -> Float): Modifier = Modifier.graphicsLayer {
        val face = (barHeight[0] - footPx).coerceAtLeast(0f)
        translationY = away() * (face + if (DockState.merged) 0f else gapPx)
    }
}

@Composable
internal fun rememberMiniSlide(): MiniSlide {
    val density = LocalDensity.current
    val inset = floatingBarInsets.getBottom(density).toFloat()
    val foot = inset + with(density) { NAV_BAR_LIFT.toPx() }
    val gap = with(density) { 8.dp.toPx() }
    return remember(foot, gap) { MiniSlide(foot, gap) }
}
