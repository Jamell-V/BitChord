package com.music.bitchord.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

/** Audiomix: how round cards are, from Settings: 0 square, 60 the default, 100 roundest. */
object Corners {
    var level by mutableIntStateOf(60)
}

/** A card's corner: [base] is the size it was drawn with before the roundness setting. */
fun appCorner(base: Int): RoundedCornerShape = RoundedCornerShape(((2f + base * 0.45f) * Corners.level / 60f).dp)

/** The top tiles: full pills at the default and above. */
fun pillCorner(): RoundedCornerShape = RoundedCornerShape(percent = (Corners.level * 50 / 60).coerceIn(0, 50))

/** Album art, as "Cover corners" in Settings has it: square, rounded, or very round. */
@Composable
fun artCorner(base: Int): RoundedCornerShape {
    val corners by Customize.coverCorners.collectAsState()
    return when (corners) {
        0 -> RoundedCornerShape(0.dp)
        2 -> RoundedCornerShape(percent = 24)
        else -> appCorner(base + 8)
    }
}
