package com.music.bitchord.ui.components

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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.music.bitchord.ui.player.SungLyricLine
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.ui.Customize

/** Audiomix: Home's lyrics card, as handed to the page. */
internal val HomeLyrics: @Composable () -> Unit = { HomeLyricsCard() }

private val CARD_HEIGHT = 140.dp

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
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text("${song.title} \u2022 ${song.artist}", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (lines == null) {
            Text(
                "No synced lyrics for this song yet", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            Words(lines, Modifier.padding(top = 4.dp).fillMaxWidth().height(CARD_HEIGHT))
        }
    }
}

@Composable
private fun Words(lines: List<LyricLine>, modifier: Modifier) {
    val playing = MiniLyrics.playing
    val clock = remember { mutableLongStateOf(playhead()) }
    LaunchedEffect(playing, lines) {
        clock.longValue = playhead()
        while (playing) withFrameNanos { clock.longValue = playhead() }
    }
    val current by remember(lines) { derivedStateOf { lines.indexOfLast { it.timeMs <= clock.longValue }.coerceAtLeast(0) } }
    val state = rememberLazyListState()
    LaunchedEffect(current, lines) {
        // The sung line rests in the middle of the card.
        fun sung() = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == current }
        if (sung() == null) state.scrollToItem(current)
        val item = sung() ?: return@LaunchedEffect
        val info = state.layoutInfo
        val room = ((info.viewportSize.height - item.size) / 2).coerceAtLeast(0)
        state.animateScrollBy(
            (item.offset - info.viewportStartOffset - room).toFloat(),
            spring(dampingRatio = 0.9f, stiffness = 90f),
        )
    }
    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize(), state = state, userScrollEnabled = false,
            // Room above and below, so the first and last lines can reach the middle too.
            contentPadding = PaddingValues(vertical = CARD_HEIGHT / 2),
        ) {
            items(lines.size) { i ->
                val line = lines[i]
                val on = i == current
                val alpha by animateFloatAsState(if (on) 1f else if (i < current) 0.35f else 0.6f, label = "lineAlpha")
                val turned = Modifier.fillMaxWidth().padding(vertical = 5.dp).graphicsLayer { this.alpha = alpha }
                val style = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                when {
                    line.isGap -> Text("\u266A \u266A \u266A", color = Color.White, style = style, modifier = turned)
                    line.isWordSynced -> SungLyricLine(line, clock, style, on, turned)
                    else -> Text(line.text, color = Color.White, style = style, modifier = turned)
                }
            }
        }
    }
}
