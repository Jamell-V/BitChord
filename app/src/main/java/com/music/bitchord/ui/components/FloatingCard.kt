package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
@Composable
internal fun FloatingCard(content: @Composable ColumnScope.() -> Unit) {
    val look by Customize.appLook.collectAsStateWithLifecycle()
    if (look != 4) {
        Column(Modifier.fillMaxWidth(), content = content)
        return
    }
    val tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f)
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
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
