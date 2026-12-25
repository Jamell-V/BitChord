package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.player.rememberArtworkColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

/** What the mini player tells the navigation bar: whether it is up, and whose cover is playing. */
internal object DockState {
    val miniShown = MutableStateFlow(false)
    val cover = MutableStateFlow<String?>(null)
    @Volatile var merged: Boolean = false
}

/** The gap between the mini player and the bar: none when they are one card. */
@Composable
internal fun dockGap(): Dp = 0.dp

/**
 * Tints whatever is drawn, only where it is already drawn, with the colour of the cover that is
 * playing. Off when the "dynamic colours" switch in Navigation settings is off.
 */
@Composable
internal fun Modifier.dockTint(): Modifier {
    val on by Customize.navDynamic.collectAsStateWithLifecycle()
    if (on != 1) return this
    val cover by DockState.cover.collectAsStateWithLifecycle()
    val colours = rememberArtworkColors(cover).colors
    val tint by androidx.compose.animation.animateColorAsState(
        targetValue = (colours.firstOrNull() ?: Color.Transparent).copy(alpha = if (cover == null) 0f else 0.32f),
        animationSpec = tween(700),
        label = "dockTint",
    )
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(tint, blendMode = BlendMode.SrcAtop)
        }
}

/** The song's progress along the foot of the player card: 1 line, 2 glow, 3 dots. */
@Composable
internal fun MiniProgressLine(style: Int, progress: () -> Float, modifier: Modifier = Modifier) {
    if (style <= 0) return
    var raw by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            raw = progress().coerceIn(0f, 1f)
            delay(250)
        }
    }
    val shown by animateFloatAsState(raw, tween(260, easing = LinearEasing), label = "miniProgress")
    val colour = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Canvas(modifier.fillMaxWidth().height(if (style == 2) 14.dp else 5.dp)) {
        val h = size.height
        when (style) {
            1 -> {
                val bar = 2.dp.toPx()
                val y = (h - bar) / 2f
                drawRoundRect(track, Offset(0f, y), Size(size.width, bar), CornerRadius(bar / 2f))
                drawRoundRect(colour, Offset(0f, y), Size(size.width * shown, bar), CornerRadius(bar / 2f))
            }
            2 -> drawGlowBar(size.width * shown, size.width, h / 2f, 5.dp.toPx(), colour, track)
            else -> {
                val n = 28
                val r = 1.6.dp.toPx()
                val step = (size.width - 2 * r) / (n - 1)
                for (i in 0 until n) {
                    val on = (i + 0.5f) / n <= shown
                    drawCircle(if (on) colour else track, r, Offset(r + step * i, h / 2f))
                }
            }
        }
    }
}

/** One card for both: the tab bar as the lower half of the mini player's card. */
@Composable
internal fun MergedBottomBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navStyle by Customize.navStyle.collectAsStateWithLifecycle()
    val miniShown by DockState.miniShown.collectAsStateWithLifecycle()
    val r = 26.dp
    // Audiomix: the mini player floats just above, so the bar keeps all its corners.
    val shape = RoundedCornerShape(r)
    Box(
        modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT),
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape),
    ) {
        tabs.forEachIndexed { index, tab ->
            if (navStyle == 17) {
                SoftNavItem(index, tabs.size, tab, index == selectedIndex, { onTabSelected(index) }, onActiveTabTap, Modifier.weight(1f).padding(horizontal = 3.dp, vertical = 4.dp))
            } else BottomBarItem(
                tab = tab,
                selected = index == selectedIndex,
                glassSpec = spring(),
                onClick = { onTabSelected(index) },
                onActiveTabTap = onActiveTabTap,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
            )
        }
    }
        // The song's progress is the bar's own top edge, a wave running from the left.
        if (miniShown) WavyProgress(
            playing = MiniLyrics.playing,
            progress = MiniLyrics.progress,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).offset(y = (-4).dp).height(8.dp),
        )
    }
}
