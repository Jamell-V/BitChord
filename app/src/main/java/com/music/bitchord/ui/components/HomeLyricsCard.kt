package com.music.bitchord.ui.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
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

private val CARD_HEIGHT = 132.dp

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
    val tints = blendColors(com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors)
    // One song's colours melt into the next's.
    val colors = List(3) { animateColorAsState(tints[it], tween(900), label = "tint$it").value }
    val ink = MaterialTheme.colorScheme.onBackground
    // With no words being sung the colours wander gently from place to place; while the
    // words play they rest where they are.
    val idle = lines == null || !MiniLyrics.playing
    var drift by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(idle) {
        if (!idle) return@LaunchedEffect
        var last = -1L
        while (true) withFrameNanos { now ->
            if (last >= 0) drift = ((drift + (now - last) / 1e9 / 12.0 * 2 * Math.PI) % (2 * Math.PI)).toFloat()
            last = now
        }
    }
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            // The same curve as the tiles above (58 dp high), at every "corners" setting.
            .clip(RoundedCornerShape((58f * (com.music.bitchord.ui.Corners.level * 50 / 60).coerceIn(0, 50) / 100f).dp))
            // Barely there, like the tiles above: a faint wash with a different colour to each side.
            .drawBehind {
                drawRect(ink.copy(alpha = 0.04f))
                fun glow(color: Color, x: Float, y: Float) {
                    val at = Offset(size.width * x, size.height * y)
                    drawRect(Brush.radialGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0f)), center = at, radius = size.width * 0.6f))
                }
                glow(colors[0], 0.25f + 0.3f * cos(drift), 0.4f + 0.45f * sin(drift))
                glow(colors[1], 0.75f - 0.3f * sin(drift), 0.6f + 0.45f * cos(drift))
                glow(colors[2], 0.5f + 0.25f * cos(drift + 2.4f), 0.5f + 0.5f * sin(drift + 2.4f))
            }
            .clickable { MiniLyrics.open() }
            .padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
        Text("${song.title} \u2022 ${song.artist}", color = ink.copy(alpha = 0.5f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (lines == null) {
            Text(
                "No synced lyrics for this song yet", color = ink.copy(alpha = 0.45f), fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            Words(lines, Modifier.padding(top = 4.dp).fillMaxWidth().height(CARD_HEIGHT))
        }
    }
}

@Composable
private fun Words(lines: List<LyricLine>, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f)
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
    // No edge above or below: the words come up out of nothing and melt away again, the
    // column itself fading to clear over its top and bottom.
    Box(
        modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.10f to Color.Black.copy(alpha = 0.18f),
                        0.27f to Color.Black,
                        0.73f to Color.Black,
                        0.90f to Color.Black.copy(alpha = 0.18f),
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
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
                val style = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
                when {
                    line.isGap -> Text("\u266A \u266A \u266A", color = ink, style = style, modifier = turned)
                    line.isWordSynced -> SungLyricLine(line, clock, style, on, turned, ink)
                    else -> Text(line.text, color = ink, style = style, modifier = turned)
                }
            }
        }
    }
}

/**
 * Three light colours for the card from the cover's own, whatever the song. A cover with
 * no colour to give gets its own greys, so the card still matches it.
 */
private fun blendColors(cover: List<Color>): List<Color> {
    val hsv = FloatArray(3)
    val own = cover.mapNotNull {
        android.graphics.Color.colorToHSV(it.toArgb(), hsv)
        if (hsv[1] < 0.06f || hsv[2] < 0.08f) null
        else Color.hsv(hsv[0], hsv[1].coerceIn(0.4f, 0.8f), hsv[2].coerceIn(0.65f, 0.95f))
    }.distinct()
    if (own.isEmpty()) return (cover.ifEmpty { listOf(Color.Gray) }).let { c -> List(3) { c[it % c.size] } }
    // Too few colours: neighbours of the first fill the rest.
    android.graphics.Color.colorToHSV(own[0].toArgb(), hsv)
    val more = listOf(45f, -40f).map { Color.hsv((hsv[0] + it + 360f) % 360f, hsv[1], hsv[2]) }
    return (own + more).take(3)
}
