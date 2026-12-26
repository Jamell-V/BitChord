package com.music.bitchord.ui.components

import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Audiomix: the app's blue, taken from the pictures you sent. */
val PrismViolet = Color(0xFF3B5BA8)

/** A button as in those pictures: soft blue-grey, and deep blue once chosen. */
@Composable
fun Modifier.prismChip(on: Boolean): Modifier {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val fill by animateColorAsState(
        if (on) PrismViolet else Color.Transparent,
        spring(stiffness = 500f), label = "chip",
    )
    // Audiomix: a pill not chosen is a ring.
    val ring = if (on) Color.Transparent else if (light) Color(0x59000000) else Color(0x66FFFFFF)
    return clip(CircleShape).background(fill).border(1.5.dp, ring, CircleShape)
}
