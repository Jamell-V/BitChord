package com.music.bitchord.ui.components

// Audiomix: immersive mode, after Prism Music's (GPL-3.0, https://github.com/yigder/Prism): the
// cover fills the screen and the words play over it a line at a time, as in a lyric video.

import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.icons.PrismGlyphs
import kotlinx.coroutines.delay

private val lineShadow = Shadow(Color.Black.copy(alpha = 0.55f), blurRadius = 18f)

/**
 * Drawn in a window of its own, so nothing of the player can sit over it. A tap brings up the
 * song and the controls for a few seconds; a swipe changes the song; a drag down leaves.
 */
@Composable
fun ImmersivePlayer(
    song: Song,
    lyrics: List<LyricLine>?,
    position: () -> Long,
    duration: () -> Long,
    playing: () -> Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExit: () -> Unit,
) {
    Dialog(onDismissRequest = onExit, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.apply {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setDimAmount(0f)
                addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    attributes = attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
                }
                WindowCompat.getInsetsController(this, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose {}
        }

        var now by remember(song.videoId) { mutableStateOf(position()) }
        var length by remember(song.videoId) { mutableStateOf(1L) }
        var isPlaying by remember { mutableStateOf(playing()) }
        val read by rememberUpdatedState(position)
        LaunchedEffect(song.videoId) {
            while (true) {
                now = read()
                length = duration().coerceAtLeast(1L)
                isPlaying = playing()
                delay(100)
            }
        }
        var controls by remember { mutableStateOf(true) }
        var poke by remember { mutableIntStateOf(0) }
        LaunchedEffect(controls, poke) { if (controls) { delay(4000); controls = false } }
        var pull by remember { mutableFloatStateOf(0f) }
        var swipe by remember { mutableFloatStateOf(0f) }
        val next by rememberUpdatedState(onNext)
        val previous by rememberUpdatedState(onPrevious)
        val exit by rememberUpdatedState(onExit)

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .graphicsLayer { translationY = pull.coerceAtLeast(0f) }
                .pointerInput(Unit) { detectTapGestures(onTap = { controls = !controls }) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (pull > 220f) exit(); pull = 0f },
                        onDragCancel = { pull = 0f },
                    ) { change, amount -> change.consume(); pull += amount }
                }
                .pointerInput(Unit) {
                    val mark = 72.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragEnd = { if (swipe <= -mark) next() else if (swipe >= mark) previous(); swipe = 0f },
                        onDragCancel = { swipe = 0f },
                    ) { change, amount -> change.consume(); swipe += amount }
                },
        ) {
            AsyncImage(
                song.thumbnailUrl.artworkAt(1200), null,
                Modifier.fillMaxSize().graphicsLayer { translationX = swipe * 0.35f },
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f), 0.28f to Color.Black.copy(alpha = 0.34f),
                        0.5f to Color.Black.copy(alpha = 0.55f), 0.72f to Color.Black.copy(alpha = 0.4f), 1f to Color.Black.copy(alpha = 0.72f),
                    ),
                ),
            )
            LineAtATime(song, lyrics, { now }, now, Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 28.dp))

            // How far through the song: a hairline along the very bottom.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).drawBehind {
                    drawRect(Color.White.copy(alpha = 0.12f))
                    drawRect(Color.White.copy(alpha = 0.85f), size = Size(size.width * (now.toFloat() / length).coerceIn(0f, 1f), size.height))
                },
            )

            AnimatedVisibility(
                controls, Modifier.align(Alignment.TopCenter).padding(top = 48.dp, start = 28.dp, end = 28.dp),
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 2 }, exit = fadeOut(tween(300)),
            ) {
                Column(Modifier.glass(RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(song.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            AnimatedVisibility(
                controls, Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp),
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 2 }, exit = fadeOut(tween(300)),
            ) {
                Row(Modifier.glass(CircleShape).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Glyph(PrismGlyphs.Previous, "Previous") { poke++; onPrevious() }
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(Color.White).clickable { poke++; onPlayPause() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (isPlaying) PrismGlyphs.Pause else PrismGlyphs.Play, if (isPlaying) "Pause" else "Play", Modifier.size(26.dp), tint = Color.Black) }
                    Glyph(PrismGlyphs.Next, "Next") { poke++; onNext() }
                    Glyph(PrismGlyphs.FullscreenExit, "Leave immersive mode", onExit)
                }
            }
        }
    }
}

private fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape): Modifier =
    clip(shape).background(Color.Black.copy(alpha = 0.22f)).background(Color.White.copy(alpha = 0.10f))
        .border(0.7.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.02f))), shape)

@Composable
private fun Glyph(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(24.dp), tint = Color.White)
    }
}

/** The line being sung, large and centred, rising into place; the one to come small under it. */
@Composable
private fun LineAtATime(song: Song, lyrics: List<LyricLine>?, clock: () -> Long, now: Long, modifier: Modifier) {
    val lines = lyrics.orEmpty()
    val synced = lines.any { it.timeMs > 0 }
    // -1 before the first line, and for words that carry no times: the song's name stays up.
    val index = if (synced) lines.indexOfLast { it.timeMs <= now } else -1
    AnimatedContent(
        index, modifier,
        transitionSpec = {
            (fadeIn(tween(420, easing = FastOutSlowInEasing)) + slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                (fadeOut(tween(260)) + slideOutVertically(tween(420, easing = FastOutSlowInEasing)) { -it / 3 }) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "immersiveLine",
    ) { i ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val line = lines.getOrNull(i)
            val big = TextStyle(fontSize = 31.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, shadow = lineShadow)
            when {
                line == null -> {
                    Text(song.title, color = Color.White, style = big.copy(fontWeight = FontWeight.Normal), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(song.artist, color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp, maxLines = 1)
                }
                line.isGap -> Text("\u266a", color = Color.White.copy(alpha = 0.7f), style = big)
                else -> {
                    Text(line.text, color = Color.White, style = big, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                    // How far through the line the song is, growing from the middle.
                    val end = line.sungUntilMs ?: lines.getOrNull(i + 1)?.timeMs ?: (line.timeMs + 4000)
                    Box(
                        Modifier.padding(top = 14.dp).width(140.dp).height(3.dp).clip(CircleShape).drawBehind {
                            val done = ((clock() - line.timeMs).toFloat() / (end - line.timeMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                            drawRect(Color.White.copy(alpha = 0.18f))
                            val wide = size.width * done
                            drawRect(Color.White, topLeft = androidx.compose.ui.geometry.Offset((size.width - wide) / 2, 0f), size = Size(wide, size.height))
                        },
                    )
                }
            }
            lines.drop(i + 1).firstOrNull { !it.isGap }?.takeIf { synced }?.let {
                Spacer(Modifier.height(18.dp))
                Text(
                    it.text, color = Color.White.copy(alpha = 0.5f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, shadow = lineShadow),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
