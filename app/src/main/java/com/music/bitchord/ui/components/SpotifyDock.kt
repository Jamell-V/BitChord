package com.music.bitchord.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.blur
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.rounded.SkipNext
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.player.PlayerDock

/** The phone's own "play on" panel: speakers, headphones and Bluetooth. */
private fun openOutputs(context: Context) {
    runCatching {
        context.startActivity(
            Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.recoverCatching {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** A cover colour made faint: its hue kept, washed into the page. */
private fun wash(colour: Color, light: Boolean, strength: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(colour.toArgb(), hsv)
    // A grey cover stays grey; any real colour is lifted enough to be seen.
    if (hsv[1] > 0.08f) hsv[1] = hsv[1].coerceIn(0.45f, 0.75f)
    hsv[2] = if (light) 0.92f else 0.55f
    val rich = Color(android.graphics.Color.HSVToColor(hsv))
    return lerp(if (light) Color.White else Color(0xFF15161A), rich, strength)
}

/** Long names slide past soft edges rather than a hard cut. */
private fun Modifier.softEdges(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = 10.dp.toPx() / size.width
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

/** Audiomix: the mini player, a card of its own washed in the cover's colours with the line along its foot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotifyMiniCard(
    /** The first and last tab's names: the card runs a little past the start of one and the end of the other. */
    edges: Pair<String, String>,
    tabCount: Int,
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    progress: () -> Float,
) {
    val context = LocalContext.current
    val colours = com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val first = colours.firstOrNull() ?: Color(0xFF8A93B0)
    val melt = tween<Color>(900)
    val line by animateColorAsState(lerp(wash(first, light, 1f), if (light) Color.Black else Color.White, 0.55f), melt, label = "miniLine")
    val ink = MaterialTheme.colorScheme.onBackground
    DisposableEffect(Unit) {
        DockState.miniShown.value = true
        onDispose { DockState.miniShown.value = false }
    }
    LaunchedEffect(song.thumbnailUrl) { DockState.cover.value = song.thumbnailUrl }
    // Home's lyrics card follows whatever this bar is playing.
    androidx.compose.runtime.SideEffect {
        MiniLyrics.progress = progress
        MiniLyrics.playing = isPlaying && !isLoading
        MiniLyrics.song = song
        MiniLyrics.open = onExpand
        com.music.bitchord.ui.screens.HomeSlots.lyrics = HomeLyrics
    }
    // Each name is centred in its share of the bar, so that is where its letters begin and end.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    fun half(name: String) = with(density) {
        measurer.measure(if (name == "Explore") "Browse" else name, TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1).size.width.toDp() / 2
    }
    val halfFirst = half(edges.first)
    val halfLast = half(edges.second)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val tabCentre = maxWidth / (tabCount.coerceAtLeast(1) * 2)
    Box(
        Modifier
            .padding(start = (tabCentre - halfFirst - 10.dp).coerceAtLeast(8.dp), end = (tabCentre - halfLast - 10.dp).coerceAtLeast(8.dp))
            .fillMaxWidth()
            .miniPlayerGestures(pull = pull, onNext = onNext, onPrevious = onPrevious, locked = controlsLocked, onBlocked = onBlockedControl)
            .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = line.copy(alpha = 0.35f), spotColor = line.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(18.dp))
            // The big player's own colours: the cover, blurred, under a soft veil.
            .background(if (light) Color(0xFFF4F2F0) else Color(0xFF1C1C1F))
            .border(1.dp, Color.White.copy(alpha = if (light) 0.7f else 0.08f), RoundedCornerShape(18.dp))
            .drawWithContent {
                drawContent()
                // The progress line, held in from the card's sides.
                // Fine as a hair at both tips and full in the middle, so it melts into the card.
                val inset = 14.dp.toPx()
                val thick = 4.5.dp.toPx()
                val long = size.width - inset * 2
                val y = size.height - 1.dp.toPx() - thick / 2
                fun taper(length: Float, colour: Color) {
                    if (length <= 1f) return
                    val t = minOf(48.dp.toPx(), length / 2)
                    val half = thick / 2
                    val from = inset
                    val to = inset + length
                    val shape = Path().apply {
                        moveTo(from, y)
                        cubicTo(from + t * 0.55f, y, from + t * 0.45f, y - half, from + t, y - half)
                        lineTo(to - t, y - half)
                        cubicTo(to - t * 0.45f, y - half, to - t * 0.55f, y, to, y)
                        cubicTo(to - t * 0.55f, y, to - t * 0.45f, y + half, to - t, y + half)
                        lineTo(from + t, y + half)
                        cubicTo(from + t * 0.45f, y + half, from + t * 0.55f, y, from, y)
                        close()
                    }
                    val edge = t / length
                    drawPath(shape, Brush.horizontalGradient(0f to colour.copy(alpha = 0f), edge to colour, 1f - edge to colour, 1f to colour.copy(alpha = 0f), startX = from, endX = to))
                }
                taper(long, ink.copy(alpha = 0.18f))
                taper(long * progress().coerceIn(0f, 1f), line)
            }
            .clickable(onClick = onExpand),
    ) {
        AnimatedContent(
            targetState = song.thumbnailUrl, transitionSpec = { fadeIn(tween(900)) togetherWith fadeOut(tween(900)) },
            modifier = Modifier.matchParentSize(), label = "miniCover",
        ) { art ->
            // A tiny copy stretched wide is already soft; the blur smooths what is left.
            AsyncImage(
                model = coil3.request.ImageRequest.Builder(context).data(art.artworkAt(226)).size(32).build(),
                contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize().blur(24.dp),
            )
        }
        Box(Modifier.matchParentSize().background(if (light) Color.White.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.4f)))
        Row(Modifier.padding(start = 6.dp, end = 12.dp, top = 9.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = song.thumbnailUrl.artworkAt(226), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).playerDockArt(dock, 9.dp).clip(RoundedCornerShape(9.dp)).background(ink.copy(alpha = 0.06f)),
        )
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            DockName(song.title, TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            DockName(song.artist, TextStyle(color = ink.copy(alpha = 0.65f), fontSize = 12.sp))
        }
        DockButton(onPlayPause) {
            if (isLoading) CircularProgressIndicator(Modifier.size(19.dp), color = ink, strokeWidth = 2.dp)
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play", tint = ink, modifier = Modifier.size(26.dp))
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        // Next is drawn a little to the left of the edge.
        Box(Modifier.offset(x = (-8).dp)) { DockButton({ if (controlsLocked) onBlockedControl() else onNext() }) { Icon(Icons.Rounded.SkipNext, "Next", tint = ink, modifier = Modifier.size(26.dp)) } }
        }
    }
    }
}

/** One line of the mini player: shown whole when it fits; only a longer one scrolls, fading at its sides. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockName(text: String, style: TextStyle) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val long = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width > constraints.maxWidth
        Text(
            text, style = style, maxLines = 1, softWrap = false,
            modifier = if (long) Modifier.softEdges().basicMarquee(iterations = Int.MAX_VALUE).padding(horizontal = 2.dp) else Modifier,
        )
    }
}

@Composable
private fun DockButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** The tabs on a see-through fade: the page stays faintly visible behind them. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotifyTabs(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
    onLongPressBar: () -> Unit,
) {
    val page = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to page.copy(alpha = 0.35f), 0.45f to page.copy(alpha = 0.82f), 1f to page.copy(alpha = 0.96f)))
            .windowInsetsPadding(floatingBarInsets)
            .padding(top = 0.dp),
    ) {
        tabs.forEachIndexed { index, tab ->
            val on = index == selectedIndex
            val color = if (on) ink else ink.copy(alpha = 0.55f)
            Column(
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onLongClick = onLongPressBar,
                    ) {
                        com.music.bitchord.ui.podcasts.PodcastNav.close()
                        if (on) onActiveTabTap() else onTabSelected(index)
                    }
                    .padding(top = 3.dp, bottom = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(templateIcon(tab.icon, tabs.size) ?: tab.icon, tab.label, tint = color, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    if (tab.label == "Explore") "Browse" else tab.label,
                    color = color, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
                )
            }
        }
    }
}
