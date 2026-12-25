package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Audiomix: the circle that turns wherever something is on its way. */
@Composable
internal fun Busy(size: Dp = 22.dp, color: Color = MaterialTheme.colorScheme.onBackground) {
    CircularProgressIndicator(Modifier.size(size), color = color, strokeWidth = 2.5.dp)
}
