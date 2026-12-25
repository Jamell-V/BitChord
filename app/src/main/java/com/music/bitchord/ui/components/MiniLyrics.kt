package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import kotlin.math.PI
import kotlin.math.sin

/** Audiomix: what the mini player needs to sing along, set by the model and the player. */
object MiniLyrics {
    var lines by mutableStateOf<List<LyricLine>?>(null)
    var position: PlaybackPosition? = null
    /** 0..1 along the song, and whether it runs: for the line on the bar's top edge. */
    var progress: () -> Float = { 0f }
    var playing by mutableStateOf(false)
    var song by mutableStateOf<Song?>(null)
    var open: () -> Unit = {}
}

/** The playhead carried forward between the player's readings, a frame at a time. */
internal fun playhead(): Long {
    val at = MiniLyrics.position ?: return 0L
    val since = if (at.isPlaying == true) (System.nanoTime() - at.sampledAtNanos) / 1_000_000 else 0L
    return at.positionMs + since.coerceIn(0L, 2_000L)
}

/**
 * The song's name while paused. While it plays, the line being sung: each line rises into place
 * on a soft spring as the last one lifts away, and lights up word by word.
 */
@Composable
fun MiniLyricsText(song: Song, playing: Boolean, modifier: Modifier = Modifier) {
    val lines = MiniLyrics.lines?.takeIf { all -> all.any { it.timeMs > 0 } }
    var now by remember { mutableLongStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(playing, lines) {
        while (playing && lines != null) withFrameNanos { now = playhead() }
    }
    // Which line, kept apart from the clock so the page only turns when the line does.
    val index by remember(lines) { androidx.compose.runtime.derivedStateOf { lines?.indexOfLast { it.timeMs <= now } ?: -1 } }
    val shown = if (playing && lines != null) index else -1
    AnimatedContent(
        targetState = shown,
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            val soft = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            (slideInVertically(soft) { it * 3 / 4 } + fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + scaleIn(initialScale = 0.94f, transformOrigin = TransformOrigin(0f, 0.5f)))
                .togetherWith(slideOutVertically(soft) { -it * 3 / 4 } + fadeOut(spring(stiffness = Spring.StiffnessMedium)) + scaleOut(targetScale = 0.94f, transformOrigin = TransformOrigin(0f, 0.5f)))
        },
        label = "miniLyric",
    ) { i ->
        val line = lines?.getOrNull(i)
        val ink = MaterialTheme.colorScheme.onBackground
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            if (line == null) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(song.title, color = ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = ink.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                val text = if (line.isGap) "\u266A \u266A \u266A" else line.text
                val lit = litChars(line, lines.getOrNull(i + 1)?.timeMs, now, text.length)
                Text(
                    buildAnnotatedString {
                        for ((from, to, alpha) in listOf(Triple(0, lit, 1f), Triple(lit, lit + 3, 0.65f), Triple(lit + 3, text.length, 0.38f))) {
                            val a = from.coerceIn(0, text.length)
                            val b = to.coerceIn(a, text.length)
                            if (b > a) withStyle(SpanStyle(color = ink.copy(alpha = alpha))) { append(text.substring(a, b)) }
                        }
                    },
                    fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** How much of [line] has been sung: by its own word timings, else spread over its time. */
internal fun litChars(line: LyricLine, nextMs: Long?, now: Long, length: Int): Int {
    if (line.isWordSynced) {
        val spans = line.wordSpans
        var lit = 0
        line.words.forEachIndexed { i, word -> if (word.startMs <= now) lit = spans[i].last + 1 }
        return lit.coerceIn(0, length)
    }
    val end = line.sungUntilMs ?: nextMs ?: (line.timeMs + 4_000)
    val through = (now - line.timeMs).toFloat() / (end - line.timeMs).coerceAtLeast(400L)
    return (length * through * 1.15f).toInt().coerceIn(0, length)
}

/** The song's progress as a fine, small wave: it flows while playing and lies flat when paused. */
@Composable
fun WavyProgress(playing: Boolean, progress: () -> Float, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    var phase by remember { mutableFloatStateOf(0f) }
    var at by remember { mutableFloatStateOf(0f) }
    val height by androidx.compose.animation.core.animateFloatAsState(if (playing) 1f else 0f, androidx.compose.animation.core.tween(600), label = "waveHeight")
    androidx.compose.runtime.LaunchedEffect(playing) {
        at = progress().coerceIn(0f, 1f)
        var last = 0L
        while (playing) withFrameNanos {
            val passed = if (last == 0L) 0f else (it - last) / 1_000_000_000f
            last = it
            phase = (phase + passed * 3.6f) % (2f * PI.toFloat())
            // Glides to each new reading rather than stepping to it; a seek jumps.
            val to = progress().coerceIn(0f, 1f)
            at = if (kotlin.math.abs(to - at) > 0.02f) to else at + (to - at) * (passed * 6f).coerceAtMost(1f)
        }
    }
    val idle by produceState(0f, playing) {
        while (!playing) {
            value = progress().coerceIn(0f, 1f)
            kotlinx.coroutines.delay(300)
        }
    }
    // Its own layer, so the moving wave redraws nothing else.
    Canvas(modifier.graphicsLayer {}) {
        val mid = size.height / 2f
        val stroke = 2.5.dp.toPx()
        val tall = 1.4.dp.toPx() * height
        val length = 18.dp.toPx()
        val end = (size.width * if (playing) at else idle).coerceIn(0f, size.width)
        fun y(x: Float) = mid + sin(x / length * 2f * PI.toFloat() - phase) * tall
        drawLine(ink.copy(alpha = 0.14f), Offset(end, mid), Offset(size.width, mid), stroke, StrokeCap.Round)
        val wave = Path()
        var x = 0f
        wave.moveTo(0f, y(0f))
        while (x < end) {
            x = minOf(x + 1.5f, end)
            wave.lineTo(x, y(x))
        }
        drawPath(wave, ink.copy(alpha = 0.8f), style = Stroke(stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawCircle(ink, stroke * 1.4f, Offset(end, y(end)))
    }
}
