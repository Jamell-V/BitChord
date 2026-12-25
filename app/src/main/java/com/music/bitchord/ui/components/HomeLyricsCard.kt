package com.music.bitchord.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.ui.Customize

/** Audiomix: Home's lyrics card, as handed to the page. */
internal val HomeLyrics: @Composable () -> Unit = { HomeLyricsCard() }

private val CARD_HEIGHT = 230.dp

/**
 * The playing song's words in one card: the sung line large and bright, lighting up as it goes,
 * the others soft and out of focus, the whole column gliding up on a slow spring.
 */
@Composable
private fun HomeLyricsCard() {
    val wanted by Customize.homeLyrics.collectAsStateWithLifecycle()
    val song = MiniLyrics.song ?: return
    // A book or a show has no words to sing.
    val parts = song.durationText?.split(":").orEmpty()
    val long = song.videoId.startsWith("https://") || parts.size >= 3 ||
        (parts.size == 2 && (parts[0].toIntOrNull() ?: 0) >= 20)
    if (wanted != 1 || long) return
    val lines = MiniLyrics.lines?.takeIf { all -> all.any { it.timeMs > 0 } }
    val tint = com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors.firstOrNull() ?: Color(0xFF3A3F4F)
    // Deep enough for white words whatever the cover's colour.
    val top = lerp(tint, Color.Black, 0.25f)
    val bottom = lerp(tint, Color.Black, 0.55f)
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .clickable { MiniLyrics.open() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Lyrics", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text("${song.title} \u2022 ${song.artist}", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (lines == null) {
            Text(
                "No synced lyrics for this song yet", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp),
            )
        } else {
            Words(lines, Modifier.padding(top = 10.dp).fillMaxWidth().height(CARD_HEIGHT))
        }
    }
}

@Composable
private fun Words(lines: List<LyricLine>, modifier: Modifier) {
    val playing = MiniLyrics.playing
    var now by remember { mutableLongStateOf(playhead()) }
    LaunchedEffect(playing, lines) {
        now = playhead()
        while (playing) withFrameNanos { now = playhead() }
    }
    val current by remember(lines) { derivedStateOf { lines.indexOfLast { it.timeMs <= now }.coerceAtLeast(0) } }
    val state = rememberLazyListState()
    LaunchedEffect(current, lines) {
        // One line stays above the sung one.
        val to = (current - 1).coerceAtLeast(0)
        val seen = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == to }
        if (seen == null) {
            state.scrollToItem(to)
        } else {
            state.animateScrollBy(
                (seen.offset - state.layoutInfo.viewportStartOffset).toFloat(),
                spring(dampingRatio = 0.9f, stiffness = 55f),
            )
        }
    }
    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize(), state = state, userScrollEnabled = false,
            // Room below, so the last line can rise too.
            contentPadding = PaddingValues(bottom = CARD_HEIGHT),
        ) {
            items(lines.size) { i ->
                val line = lines[i]
                val on = i == current
                val scale by animateFloatAsState(if (on) 1f else 0.9f, spring(dampingRatio = 0.75f, stiffness = 120f), label = "lineScale")
                val alpha by animateFloatAsState(if (on) 1f else if (i < current) 0.25f else 0.42f, spring(stiffness = 90f), label = "lineAlpha")
                val soft by animateDpAsState(if (on) 0.dp else 1.5.dp, spring(stiffness = 90f), label = "lineBlur")
                val text = if (line.isGap) "\u266A \u266A \u266A" else line.text
                val lit = if (on) litChars(line, lines.getOrNull(i + 1)?.timeMs, now, text.length) else text.length
                Text(
                    buildAnnotatedString {
                        for ((from, to, a) in listOf(Triple(0, lit, 1f), Triple(lit, lit + 4, 0.65f), Triple(lit + 4, text.length, 0.4f))) {
                            val s = from.coerceIn(0, text.length)
                            val e = to.coerceIn(s, text.length)
                            if (e > s) withStyle(SpanStyle(color = Color.White.copy(alpha = a))) { append(text.substring(s, e)) }
                        }
                    },
                    fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .blur(soft, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
                )
            }
        }
    }
}
