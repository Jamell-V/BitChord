package com.music.bitchord.ui.discover

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow

/** Audiomix: opens the Discover feed (new songs, a short snippet each) from anywhere. */
object DiscoverEntry {
    val open = MutableStateFlow(false)

    /** Covers of the songs Discover has ready, for the card's background picture. */
    val covers = MutableStateFlow<List<String>>(emptyList())

    /** Whether Discover's songs are loaded, so it opens at once. */
    val ready = MutableStateFlow(false)

    /** Bumped when Explore is pulled to refresh: Discover finds a new set of songs. */
    val refresh = MutableStateFlow(0)
}

/** The Discover card on Home: a soft, moving colour card that opens the snippet feed. */
@Composable
fun DiscoverCard(modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "discover").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    val shape = com.music.bitchord.ui.appCorner(26)
    Box(
        modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .background(Color(0xFF15131C))
            .drawBehind {
                val w = size.width
                val h = size.height
                fun pool(c: Color, x: Float, y: Float, r: Float) {
                    val o = Offset(w * x, h * y)
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.85f), c.copy(alpha = 0f)), o, w * r), w * r, o)
                }
                pool(Color(0xFF7C5CFF), 0.15f + 0.2f * t, 0.2f, 0.45f)
                pool(Color(0xFFFF5D8F), 0.85f - 0.25f * t, 0.9f, 0.40f)
                pool(Color(0xFF2EC27E), 0.55f, 0.1f + 0.6f * t, 0.30f)
            }
            .clickable { DiscoverEntry.open.value = true }
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text("Discover", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Swipe through songs you've never heard, picked for you. Each plays its best part.",
                    color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 16.dp, vertical = 9.dp),
            ) { Text("Start", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        }
    }
}
