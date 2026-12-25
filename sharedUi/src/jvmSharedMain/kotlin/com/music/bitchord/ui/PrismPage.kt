package com.music.bitchord.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** Audiomix: the screen-sized picture of Prism's background, made by the app. */
object PrismPage {
    var picture by mutableStateOf<ImageBitmap?>(null)
}

/** A page's floor: Prism's background where there is one, else [fallback]. */
fun Modifier.prismPage(fallback: Color): Modifier = clipToBounds().drawBehind {
    drawRect(fallback)
    PrismPage.picture?.let { drawImage(it) }
}
