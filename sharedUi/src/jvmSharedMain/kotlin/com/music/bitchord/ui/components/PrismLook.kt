package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Audiomix: Prism's colour, where a single one is wanted. */
val PrismViolet = Color(0xFF6A44F0)

/** Prism's split light, the ring round whatever is chosen. */
val PrismRing = Brush.linearGradient(
    listOf(Color(0xFFFF4D5E), Color(0xFFFF9F43), Color(0xFFFFD84D), Color(0xFF3DDC97), Color(0xFF36B8FF), Color(0xFF7C5CFF)),
)

/** A chip as Prism draws one: frosted glass, and the chosen one lifted inside the ring of light. */
@Composable
fun Modifier.prismChip(on: Boolean): Modifier {
    val cs = MaterialTheme.colorScheme
    val light = cs.background.luminance() > 0.5f
    val fill = if (light) Color.White.copy(alpha = if (on) 0.96f else 0.62f) else Color.White.copy(alpha = if (on) 0.18f else 0.07f)
    val frosted = clip(CircleShape).background(fill)
    return if (on) frosted.border(1.8.dp, PrismRing, CircleShape)
    else frosted.border(1.dp, cs.onBackground.copy(alpha = 0.10f), CircleShape)
}
