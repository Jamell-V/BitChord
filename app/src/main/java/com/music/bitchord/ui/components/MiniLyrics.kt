package com.music.bitchord.ui.components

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
