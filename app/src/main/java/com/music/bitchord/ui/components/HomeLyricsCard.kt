package com.music.bitchord.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.sin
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
    val colors = blendColors(com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors)
    // The song's colours drift slowly into one another behind the words.
    val drift by rememberInfiniteTransition(label = "blend").animateFloat(
        0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "drift",
    )
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .drawBehind {
                drawRect(colors[0])
                fun glow(color: Color, x: Float, y: Float) {
                    val at = Offset(size.width * x, size.height * y)
                    drawRect(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = at, radius = size.width * 0.75f))
                }
                glow(colors[1], 0.2f + 0.2f * cos(drift), 0.2f + 0.25f * sin(drift))
                glow(colors[2], 0.8f - 0.2f * sin(drift), 0.75f + 0.2f * cos(drift))
                glow(colors[3], 0.55f + 0.35f * cos(drift + 2.4f), 0.5f + 0.4f * sin(drift + 2.4f))
            }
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
                // Lines not being sung sit softly out of focus, the far ones more so.
                val soft by animateDpAsState(if (on) 0.dp else if (kotlin.math.abs(i - current) == 1) 2.dp else 3.5.dp, label = "lineBlur")
                val turned = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .blur(soft, BlurredEdgeTreatment.Unbounded).graphicsLayer { this.alpha = alpha }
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

/**
 * Four rich colours for the card from the cover's own: each kept colourful and deep enough for
 * white words. A black-and-white cover has no colour to give, so it gets dusk blues and plums.
 */
private fun blendColors(cover: List<Color>): List<Color> {
    val hsv = FloatArray(3)
    val own = cover.mapNotNull {
        android.graphics.Color.colorToHSV(it.toArgb(), hsv)
        if (hsv[1] < 0.15f || hsv[2] < 0.08f) null
        else Color.hsv(hsv[0], hsv[1].coerceIn(0.55f, 0.85f), hsv[2].coerceIn(0.45f, 0.62f))
    }.distinct()
    if (own.isEmpty()) return listOf(Color(0xFF26345F), Color(0xFF4B3A7A), Color(0xFF1F5F6B), Color(0xFF6B2F55))
    // Too few colours: neighbours of the first fill the rest.
    android.graphics.Color.colorToHSV(own[0].toArgb(), hsv)
    val more = listOf(40f, -35f, 80f).map { Color.hsv((hsv[0] + it + 360f) % 360f, hsv[1], hsv[2] * 0.9f) }
    return (own + more).take(4)
}
