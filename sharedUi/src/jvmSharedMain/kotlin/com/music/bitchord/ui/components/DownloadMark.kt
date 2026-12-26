package com.music.bitchord.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Audiomix: the download button everywhere. A heavy arrow in a ring; while the file comes down
 * it shows pause and a blue line runs round the ring as far as it has got; once saved, a filled
 * blue tick. Pausing brings the arrow back.
 *
 * [fraction] is null when nothing is downloading; 0 while the length is not yet known, and the
 * line then turns on the spot.
 */
@Composable
fun DownloadMark(done: Boolean, fraction: Float?, ink: Color, size: Dp, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shown by animateFloatAsState(fraction ?: 0f, tween(300), label = "download")
    val turning = fraction != null && fraction <= 0f
    val spin = if (turning) {
        val turn by rememberInfiniteTransition(label = "wait").animateFloat(
            0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "turn",
        )
        turn
    } else 0f
    val ring = when {
        done -> Modifier.background(PrismViolet)
        fraction == null -> Modifier.border(1.5.dp, ink.copy(alpha = 0.35f), CircleShape)
        else -> Modifier.drawWithContent {
            drawContent()
            val wide = 3.dp.toPx()
            val at = Offset(wide / 2, wide / 2)
            val box = Size(this.size.width - wide, this.size.height - wide)
            drawArc(ink.copy(alpha = 0.18f), 0f, 360f, false, at, box, style = Stroke(wide))
            drawArc(PrismViolet, spin - 90f, if (turning) 90f else 360f * shown.coerceIn(0.02f, 1f), false, at, box, style = Stroke(wide, cap = StrokeCap.Round))
        }
    }
    Box(modifier.size(size).clip(CircleShape).then(ring).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(
            when { done -> com.music.bitchord.ui.icons.PrismGlyphs.Check; fraction != null -> com.music.bitchord.ui.icons.PrismGlyphs.Pause; else -> ThickIcons.Download },
            when { done -> "Downloaded"; fraction != null -> "Pause download"; else -> label },
            tint = if (done) Color.White else if (fraction != null) PrismViolet else ink, modifier = Modifier.size(size * 0.55f),
        )
    }
}
