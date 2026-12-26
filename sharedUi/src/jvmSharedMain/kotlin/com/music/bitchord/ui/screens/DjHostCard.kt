package com.music.bitchord.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.components.PAGE_GUTTER

/**
 * Audiomix: the AI DJ on Home — a blue card with a ring that breathes while the
 * DJ talks or listens. Tap the card to start or stop the DJ; the round button at
 * the end speaks to it (and cuts it off if it is talking).
 *
 * [phase]: 0 resting, 1 the DJ is talking, 2 it is listening.
 */
@Composable
fun DjHostCard(
    on: Boolean,
    phase: Int,
    onClick: () -> Unit,
    onMic: () -> Unit,
) {
    val shape = com.music.bitchord.ui.appCorner(22)
    val clock = rememberInfiniteTransition(label = "djRing")
    val breathe by clock.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val active = phase != 0
    Box(
        Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth()
            .height(250.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF0E62C9), Color(0xFF0A4FA8))))
            .clickable(onClick = onClick),
    ) {
        Text(
            "Beta",
            modifier = Modifier
                .padding(16.dp)
                .clip(com.music.bitchord.ui.appCorner(6))
                .background(Color(0xFF062B63))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Canvas(Modifier.fillMaxSize()) {
            val d = size.width * 0.5f
            val sc = if (active) 1f + 0.035f * breathe else 1f
            val r = d * sc
            val top = 18.dp.toPx()
            val stroke = 20.dp.toPx()
            drawArc(
                Brush.verticalGradient(
                    listOf(Color(0xFF1FE58D), Color(0xFF16C778), Color(0x001FE58D)),
                    startY = top, endY = top + r,
                ),
                startAngle = 150f, sweepAngle = 240f, useCenter = false,
                topLeft = Offset((size.width - r) / 2f, top),
                size = Size(r, r),
                style = Stroke(stroke, cap = StrokeCap.Butt),
            )
        }
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 22.dp, end = 86.dp, bottom = 22.dp),
        ) {
            Text(
                when (phase) {
                    1 -> "Your AI DJ is talking…"
                    2 -> "Listening… go ahead."
                    else -> if (on) "Your AI DJ is on." else "Hey hey, it’s your AI DJ."
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (on) "Tap the mic to talk, or the card to stop." else "Got your favorite music.",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 26.sp),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF9DBDF0),
                maxLines = 2,
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 22.dp)
                .size(56.dp)
                .graphicsLayer {
                    val s = if (phase == 2) 1f + 0.08f * breathe else 1f
                    scaleX = s; scaleY = s
                }
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = if (on) onMic else onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when {
                    !on -> com.music.bitchord.ui.icons.PrismGlyphs.ArrowForward
                    phase == 1 -> Icons.Rounded.Stop
                    else -> com.music.bitchord.ui.icons.PrismGlyphs.Mic
                },
                null, tint = Color.Black, modifier = Modifier.size(28.dp),
            )
        }
    }
}
