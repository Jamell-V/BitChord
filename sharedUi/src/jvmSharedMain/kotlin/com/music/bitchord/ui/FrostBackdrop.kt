package com.music.bitchord.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.artworkAt

/**
 * Prism's frosted backdrop (github.com/Yigder/Prism, GPL-3.0-or-later): the picture,
 * far out of focus, behind the whole page under a veil of the page's own colour.
 */
@Composable
fun FrostBackdrop(url: String?, modifier: Modifier = Modifier, veil: Float = 0.72f) {
    if (url == null) return
    val page = MaterialTheme.colorScheme.background
    Box(modifier.clipToBounds()) {
        // A tiny picture stretched large is soft already, on phones with no blur too.
        AsyncImage(
            url.artworkAt(60), null, contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
                .graphicsLayer { scaleX = 1.2f; scaleY = 1.2f }
                .drawWithContent {
                    drawContent()
                    drawRect(page.copy(alpha = veil))
                }
                .blur(48.dp),
        )
    }
}
