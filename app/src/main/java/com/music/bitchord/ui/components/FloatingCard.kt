package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.Customize

/**
 * Audiomix: the mini player and the navigation bar as one card floating over the page, clear of
 * the bottom and both sides. The other looks keep their own bars.
 */
/** How far the card is being swiped sideways: set by the mini player, drawn by the whole card. */
internal val LocalCardShift = compositionLocalOf<MutableFloatState?> { null }

@Composable
internal fun FloatingCard(away: () -> Float = { 0f }, content: @Composable ColumnScope.() -> Unit) {
    val look by Customize.appLook.collectAsStateWithLifecycle()
    if (look != 4) {
        Column(Modifier.fillMaxWidth(), content = content)
        return
    }
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    val shape = RoundedCornerShape(28.dp)
    val shift = remember { mutableFloatStateOf(0f) }
    CompositionLocalProvider(LocalCardShift provides shift) {
    Column(
        Modifier
            .fillMaxWidth()
            // Mini player and navigation are one piece: swiped together, hidden together.
            .graphicsLayer {
                translationX = shift.floatValue
                translationY = size.height * away() * 1.1f
            }
            .windowInsetsPadding(floatingBarInsets)
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape)
            .drawWithContent {
                drawContent()
                drawRect(tint)
            },
        content = content,
    )
    }
}
