package com.music.bitchord.ui.replay

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.stats.ReplaySummary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Audiomix: the Replay story, rebuilt from scratch in the spirit of Wrapped 2026.
 *
 * Every slide sits on a living backdrop: an aura of colour that pulses like a beat, and
 * topographic contour lines that ripple slowly through it. The story tells your listening
 * as a run of reveals: the minutes counting up, your listening type, your top genre, your
 * songs, your number one song spinning on a record, your artists as a pack of trading
 * cards, your albums sliding out of their sleeves, the hour you play most, a receipt of
 * how it all adds up, and a poster to share.
 *
 * Tap the right side for the next slide, the left to go back, hold to pause, swipe to move.
 */
@Composable
fun WrappedStories(
    summary: ReplaySummary,
    start: ReplayStoryPage,
    onClose: () -> Unit,
    onShare: (ReplayStoryPage) -> Unit,
    paused: Boolean = false,
    /**
     * Plays a slide's soundtrack: one of your own top songs, from its chorus, for each
     * slide in turn. Null when the story closes, so the music stops with it.
     */
    onSoundtrack: ((com.music.bitchord.data.model.Song?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val slides = remember(summary) { wrappedSlides(summary) }
    var index by remember { mutableIntStateOf(slides.indexOfFirst { it.page == start }.coerceAtLeast(0)) }
    var held by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // One clock for the backdrop's pulse and ripples, always running.
    var clockMs by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val t0 = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            clockMs = (now - t0) / 1_000_000f
        }
    }

    fun goTo(target: Int) {
        if (target !in slides.indices) return
        progress = 0f
        index = target
    }
    fun step(ahead: Boolean) {
        if (ahead && index == slides.lastIndex) { onClose(); return }
        goTo(index + if (ahead) 1 else -1)
    }
    LaunchedEffect(index, held, paused) {
        if (held || paused) return@LaunchedEffect
        val remaining = ((1f - progress) * SLIDE_MS).toInt().coerceAtLeast(0)
        animate(progress, 1f, animationSpec = tween(remaining, easing = LinearEasing)) { v, _ -> progress = v }
        if (index == slides.lastIndex) onClose() else goTo(index + 1)
    }

    val slide = slides[index]
    // The soundtrack: a top song per slide, changing only when the song does.
    val track = remember(index, summary) { soundtrackFor(slide.kind, summary, index) }
    LaunchedEffect(track?.videoId) { onSoundtrack?.invoke(track) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onSoundtrack?.invoke(null) } }
    // How far into this slide we are, in milliseconds: every entrance is timed off it.
    val t = if (reduceMotion) 99_999f else progress * SLIDE_MS

    Box(Modifier.fillMaxSize().background(slide.theme.base)) {
        AuraBackdrop(slide.theme, clockMs, still = reduceMotion)
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { held = true; tryAwaitRelease(); held = false },
                        onLongPress = {},
                        onTap = { o -> step(o.x >= size.width * 0.3f) },
                    )
                }
                .pointerInput(Unit) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onHorizontalDrag = { c, a -> dragged += a; c.consume() },
                        onDragEnd = { if (abs(dragged) > 120f) step(ahead = dragged < 0) },
                    )
                },
        ) {
            Box(Modifier.fillMaxSize().padding(horizontal = 26.dp).padding(top = 64.dp, bottom = 84.dp)) {
                when (slide.kind) {
                    SlideKind.Intro -> IntroSlide(summary.localizedLabel(context), slide.theme, t)
                    SlideKind.Minutes -> MinutesSlide(summary, slide.theme, t)
                    SlideKind.Status -> StatusSlide(soundStatus(summary), slide.theme, t)
                    SlideKind.Genre -> GenreSlide(summary, slide.theme, t)
                    SlideKind.Songs -> SongsSlide(summary, slide.theme, t)
                    SlideKind.TopSong -> TopSongSlide(summary, slide.theme, t, clockMs)
                    SlideKind.Artists -> ArtistsSlide(summary, slide.theme, t)
                    SlideKind.Albums -> AlbumsSlide(summary, slide.theme, t)
                    SlideKind.Time -> TimeSlide(summary, slide.theme, t)
                    SlideKind.Receipt -> ReceiptSlide(summary, summary.localizedLabel(context), t)
                    SlideKind.Poster -> PosterSlide(summary, summary.localizedLabel(context), slide.theme, t)
                }
            }
            // The chrome: a segment per slide along the top, close and share.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                slides.indices.forEach { i ->
                    val f = when { i < index -> 1f; i == index -> progress; else -> 0f }
                    Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(slide.theme.ink.copy(alpha = 0.28f))) {
                        Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(slide.theme.ink))
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 26.dp, start = 18.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)))
                Text(
                    "REPLAY", color = slide.theme.ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
                    letterSpacing = 3.sp, modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                Icon(
                    Icons.Rounded.Close, "Close", tint = slide.theme.ink,
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClose).padding(8.dp),
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .clip(CircleShape)
                    .background(slide.theme.ink)
                    .clickable { onShare(slide.page) }
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Share, null, tint = slide.theme.base, modifier = Modifier.size(18.dp))
                    Text("Share", color = slide.theme.base, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

// ── The slides' order and colours ───────────────────────────────────────────

private enum class SlideKind { Intro, Minutes, Status, Genre, Songs, TopSong, Artists, Albums, Time, Receipt, Poster }

private data class Theme(val base: Color, val aura: List<Color>, val ink: Color, val pop: Color)

private data class Slide(val kind: SlideKind, val page: ReplayStoryPage, val theme: Theme)

private val Electric = Theme(Color(0xFF1A0B3D), listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFF22D3EE)), Color.White, Color(0xFFFDE047))
private val Lime = Theme(Color(0xFF0C2A12), listOf(Color(0xFFA3E635), Color(0xFF22C55E), Color(0xFFFDE047)), Color.White, Color(0xFFD9F99D))
private val Sunset = Theme(Color(0xFF3B0A0A), listOf(Color(0xFFFF6A3D), Color(0xFFFF2E63), Color(0xFFFFC93C)), Color.White, Color(0xFFFFE4B5))
private val Ocean = Theme(Color(0xFF041A33), listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFF2DD4BF)), Color.White, Color(0xFFA5F3FC))
private val Candy = Theme(Color(0xFFFFE4F1), listOf(Color(0xFFFF8AD8), Color(0xFFB794FF), Color(0xFF7DD3FC)), Color(0xFF2A0A3D), Color(0xFFDB2777))
private val Gold = Theme(Color(0xFF231400), listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFFDE68A)), Color.White, Color(0xFFFDE68A))
private val Mint = Theme(Color(0xFFE7FFF4), listOf(Color(0xFF34D399), Color(0xFF60A5FA), Color(0xFFFDE047)), Color(0xFF052E25), Color(0xFF059669))
private val Night = Theme(Color(0xFF050816), listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFE0E7FF)), Color.White, Color(0xFFC4B5FD))

private fun wrappedSlides(s: ReplaySummary): List<Slide> = buildList {
    add(Slide(SlideKind.Intro, ReplayStoryPage.INTRO, Electric))
    add(Slide(SlideKind.Minutes, ReplayStoryPage.MINUTES, Lime))
    add(Slide(SlideKind.Status, ReplayStoryPage.HABITS, Candy))
    if (s.genres.isNotEmpty()) add(Slide(SlideKind.Genre, ReplayStoryPage.GENRES, Sunset))
    add(Slide(SlideKind.Songs, ReplayStoryPage.SONGS, Ocean))
    add(Slide(SlideKind.TopSong, ReplayStoryPage.SONGS, Gold))
    if (s.artists.isNotEmpty()) add(Slide(SlideKind.Artists, ReplayStoryPage.ARTISTS, Electric))
    if (s.albums.isNotEmpty()) add(Slide(SlideKind.Albums, ReplayStoryPage.ALBUMS, Mint))
    if (s.peakHour != null) add(Slide(SlideKind.Time, ReplayStoryPage.HABITS, Night))
    add(Slide(SlideKind.Receipt, ReplayStoryPage.SUMMARY, Sunset))
    add(Slide(SlideKind.Poster, ReplayStoryPage.SUMMARY, Lime))
}

private const val SLIDE_MS = 9_000f

// ── Motion helpers ──────────────────────────────────────────────────────────

/** 0..1 of an entrance that starts at [start] ms into the slide and takes [dur]. */
private fun enter(t: Float, start: Float, dur: Float = 650f): Float =
    FastOutSlowInEasing.transform(((t - start) / dur).coerceIn(0f, 1f))

/** An overshooting pop, 0..~1.08..1. */
private fun pop(t: Float, start: Float, dur: Float = 700f): Float {
    val x = ((t - start) / dur).coerceIn(0f, 1f)
    val c = 1.9f
    return 1f + (c + 1f) * (x - 1f).let { it * it * it } + c * (x - 1f).let { it * it }
}

private fun Modifier.rise(p: Float, by: Dp = 40.dp): Modifier = graphicsLayer {
    alpha = p
    translationY = (1f - p) * by.toPx()
}

private fun Modifier.scaleIn(p: Float): Modifier = graphicsLayer {
    alpha = p.coerceIn(0f, 1f)
    scaleX = p; scaleY = p
}

@Composable
private fun Huge(text: String, color: Color, size: TextUnit, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, maxLines: Int = 3) {
    Text(
        text, color = color, fontSize = size, lineHeight = size * 0.92f, fontWeight = FontWeight.Black,
        letterSpacing = (-0.03f * size.value).sp, textAlign = align, maxLines = maxLines,
        overflow = TextOverflow.Ellipsis, modifier = modifier,
    )
}

@Composable
private fun Kick(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text.uppercase(), color = color, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 2.5.sp, modifier = modifier)
}


// ── The backdrop: a pulsing aura with contour lines rippling through it ─────

@Composable
private fun AuraBackdrop(theme: Theme, ms: Float, still: Boolean) {
    val beat = if (still) 0f else (sin(ms / 1000f * 2f * PI.toFloat() * 0.9f) * 0.5f + 0.5f)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().blur(60.dp)) {
            val w = size.width
            val h = size.height
            theme.aura.forEachIndexed { i, c ->
                val a = ms / 1000f * (0.18f + i * 0.07f) + i * 2.1f
                val center = Offset(w * (0.5f + 0.32f * cos(a)), h * (0.42f + 0.28f * sin(a * 1.3f)))
                val r = w * (0.55f + 0.08f * beat + i * 0.05f)
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.85f), Color.Transparent), center, r), r, center)
            }
        }
        // Topographic contour lines, breathing outwards like a sound wave.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c = Offset(w * 0.72f, h * 0.3f)
            val time = ms / 1000f
            for (k in 0 until 14) {
                val base = w * 0.09f + k * w * 0.075f
                val p = Path()
                var first = true
                var a = 0f
                while (a <= 2f * PI.toFloat() + 0.01f) {
                    val wob = sin(a * 3f + time * 0.6f + k * 0.4f) * w * 0.018f +
                        sin(a * 5f - time * 0.9f + k) * w * 0.010f + beat * w * 0.006f * (k % 3)
                    val r = base + wob
                    val x = c.x + cos(a) * r * 1.15f
                    val y = c.y + sin(a) * r
                    if (first) { p.moveTo(x, y); first = false } else p.lineTo(x, y)
                    a += 0.09f
                }
                p.close()
                drawPath(p, theme.ink.copy(alpha = 0.10f - k * 0.004f), style = Stroke(width = 1.4.dp.toPx()))
            }
        }
    }
}

// ── 1. Intro ────────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.IntroSlide(label: String, th: Theme, t: Float) {
    Column(Modifier.align(Alignment.CenterStart)) {
        Kick("Your $label", th.pop, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(14.dp))
        listOf("YOUR", "YEAR", "IN", "SOUND").forEachIndexed { i, word ->
            val p = enter(t, 350f + i * 220f, 700f)
            Huge(
                word, if (i == 1) th.pop else th.ink, 78.sp,
                Modifier.graphicsLayer {
                    alpha = p
                    translationX = (1f - p) * (if (i % 2 == 0) -260f else 260f)
                },
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Let's look back at everything you played.", color = th.ink.copy(alpha = 0.85f),
            fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.rise(enter(t, 1500f)),
        )
    }
}

// ── 2. Minutes ──────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.MinutesSlide(s: ReplaySummary, th: Theme, t: Float) {
    val count = (s.minutes * enter(t, 700f, 2200f)).toLong()
    Column(Modifier.align(Alignment.CenterStart)) {
        Huge("You pressed play for", th.ink, 34.sp, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(18.dp))
        Huge(grouped(count), th.pop, 96.sp, Modifier.scaleIn(pop(t, 600f, 900f).coerceAtLeast(0.01f)), maxLines = 1)
        Huge("minutes", th.ink, 44.sp, Modifier.rise(enter(t, 1100f)))
        Spacer(Modifier.height(26.dp))
        val days = s.totalMs / 86_400_000f
        val line = if (days >= 1f) "That's %.1f whole days of music.".format(days) else "That's ${s.hours} hours of music."
        Box(
            Modifier.rise(enter(t, 3000f)).clip(CircleShape).background(th.ink.copy(alpha = 0.16f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) { Text(line, color = th.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        Spacer(Modifier.height(12.dp))
        Text(
            "${grouped(s.totalPlays.toLong())} plays · ${grouped(s.distinctSongs.toLong())} songs · ${grouped(s.distinctArtists.toLong())} artists",
            color = th.ink.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.rise(enter(t, 3500f)),
        )
    }
}

// ── 3. Listening type ──────────────────────────────────────────────────────

private data class Status(val emoji: String, val name: String, val line: String)

private fun soundStatus(s: ReplaySummary): Status {
    val topShare = s.artists.firstOrNull()?.ms?.toFloat()?.div(s.totalMs.coerceAtLeast(1)) ?: 0f
    val hour = s.peakHour
    val topSongPlays = s.songs.firstOrNull()?.plays ?: 0
    return when {
        topShare >= 0.30f -> Status("💛", "The Loyalist", "When you love an artist, you stay. ${s.artists.first().title} had your heart all the way.")
        topSongPlays >= 30 -> Status("🔁", "The Repeater", "One song can carry a whole season. You played your favourite $topSongPlays times.")
        hour != null && (hour >= 21 || hour <= 3) -> Status("🌙", "The Night Owl", "Your music comes alive after dark. The late hours are your favourite.")
        hour != null && hour in 5..9 -> Status("🌅", "The Early Riser", "You start the day with sound. Mornings belong to your music.")
        s.distinctArtists >= 40 && topShare < 0.15f -> Status("🧭", "The Explorer", "Always hunting for the next sound. ${s.distinctArtists} artists and counting.")
        else -> Status("🎧", "The Mood Maker", "You pick the song for the moment, every moment.")
    }
}

@Composable
private fun BoxScope.StatusSlide(st: Status, th: Theme, t: Float) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Kick("Your listening type", th.pop, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(22.dp))
        Box(
            Modifier.size(170.dp).scaleIn(pop(t, 500f, 900f).coerceAtLeast(0.01f))
                .graphicsLayer { rotationZ = (1f - enter(t, 500f, 900f)) * -30f }
                .clip(CircleShape).background(th.pop.copy(alpha = 0.16f))
                .border(3.dp, th.pop, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(st.emoji, fontSize = 84.sp) }
        Spacer(Modifier.height(26.dp))
        Huge(st.name, th.ink, 48.sp, Modifier.rise(enter(t, 1400f)), align = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text(
            st.line, color = th.ink.copy(alpha = 0.85f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, lineHeight = 23.sp, modifier = Modifier.rise(enter(t, 2000f)),
        )
    }
}

// ── 4. Genre ────────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.GenreSlide(s: ReplaySummary, th: Theme, t: Float) {
    val total = s.genres.sumOf { it.ms }.coerceAtLeast(1)
    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth()) {
        Kick("Your top genre", th.pop, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(10.dp))
        Huge(s.genres.first().title, th.ink, 64.sp, Modifier.scaleIn(pop(t, 400f, 800f).coerceAtLeast(0.01f)), maxLines = 2)
        Spacer(Modifier.height(30.dp))
        s.genres.take(5).forEachIndexed { i, g ->
            val share = g.ms.toFloat() / total
            val p = enter(t, 1400f + i * 260f, 900f)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).rise(p), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", color = th.pop, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.width(30.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.title, color = th.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                    Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(th.ink.copy(alpha = 0.18f))) {
                        Box(Modifier.fillMaxWidth((share * p).coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(if (i == 0) th.pop else th.ink))
                    }
                }
                Text("${(share * 100).toInt()}%", color = th.ink, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

// ── 5. Top songs ────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.SongsSlide(s: ReplaySummary, th: Theme, t: Float) {
    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth()) {
        Huge("Your top songs", th.ink, 46.sp, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(22.dp))
        s.songs.take(5).forEachIndexed { i, r ->
            val p = enter(t, 700f + i * 300f, 700f)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .graphicsLayer { alpha = p; translationX = (1f - p) * 300f },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${i + 1}", color = if (i == 0) th.pop else th.ink.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Black, fontSize = if (i == 0) 40.sp else 28.sp, modifier = Modifier.width(44.dp),
                )
                AsyncImage(
                    model = r.song.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(if (i == 0) 66.dp else 54.dp).clip(RoundedCornerShape(10.dp)).background(th.ink.copy(alpha = 0.15f)),
                )
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(r.song.title, color = th.ink, fontWeight = FontWeight.Black, fontSize = if (i == 0) 19.sp else 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r.song.artist, color = th.ink.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${r.plays}×", color = th.ink.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

// ── 6. The number one song, spinning on a record ───────────────────────────

@Composable
private fun BoxScope.TopSongSlide(s: ReplaySummary, th: Theme, t: Float, clockMs: Float) {
    val top = s.songs.firstOrNull() ?: return
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Kick("Your song of the year", th.pop, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(270.dp).scaleIn(pop(t, 400f, 1000f).coerceAtLeast(0.01f)), contentAlignment = Alignment.Center) {
            // The record, sliding out from behind the sleeve and spinning.
            val slide = enter(t, 1300f, 900f)
            Box(
                Modifier.size(240.dp).offset(x = (slide * 60f).dp)
                    .graphicsLayer { rotationZ = clockMs / 12f }
                    .clip(CircleShape).background(Color(0xFF111111)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    var r = size.minDimension * 0.22f
                    while (r < size.minDimension / 2) {
                        drawCircle(Color.White.copy(alpha = 0.06f), r, style = Stroke(1f)); r += 5f
                    }
                }
                AsyncImage(top.song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(84.dp).clip(CircleShape))
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color.Black))
            }
            AsyncImage(
                top.song.thumbnailUrl, null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(230.dp).offset(x = (-slide * 40f).dp).clip(RoundedCornerShape(14.dp)).background(th.ink.copy(alpha = 0.2f)),
            )
        }
        Spacer(Modifier.height(26.dp))
        Huge(top.song.title, th.ink, 38.sp, Modifier.rise(enter(t, 2100f)), align = TextAlign.Center, maxLines = 2)
        Text(top.song.artist, color = th.ink.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.rise(enter(t, 2400f)))
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.rise(enter(t, 2800f)).clip(CircleShape).background(th.pop).padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text("Played ${top.plays} times · ${grouped(top.ms / 60_000)} min", color = th.base, fontWeight = FontWeight.Black, fontSize = 14.sp) }
    }
}

// ── 7. Top artists, as a pack of trading cards ─────────────────────────────

@Composable
private fun BoxScope.ArtistsSlide(s: ReplaySummary, th: Theme, t: Float) {
    val artists = s.artists.take(5)
    Column(Modifier.align(Alignment.TopStart).fillMaxWidth()) {
        Huge("Your top artists", th.ink, 44.sp, Modifier.rise(enter(t, 100f)))
        Text("Your pack just dropped.", color = th.ink.copy(alpha = 0.8f), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.rise(enter(t, 400f)))
    }
    Box(Modifier.align(Alignment.Center).padding(top = 70.dp).fillMaxWidth().height(380.dp), contentAlignment = Alignment.Center) {
        // Fanned out behind, the numbers two to five.
        artists.drop(1).reversed().forEachIndexed { ri, a ->
            val i = artists.size - 1 - ri
            val p = enter(t, 700f + i * 180f, 700f)
            val angle = listOf(0f, -16f, 16f, -30f, 30f)[i]
            TradingCard(
                a.title, a.artworkUrl, i + 1, a.ms, th, small = true,
                modifier = Modifier.graphicsLayer {
                    rotationZ = angle * p
                    translationX = angle * 5.2f * p
                    translationY = (1f - p) * 500f + abs(angle) * 1.6f
                    alpha = p
                },
            )
        }
        // The number one, flipping over to face you.
        val flip = enter(t, 1700f, 1000f)
        artists.firstOrNull()?.let { a ->
            TradingCard(
                a.title, a.artworkUrl, 1, a.ms, th, small = false,
                modifier = Modifier.graphicsLayer {
                    rotationY = (1f - flip) * 180f
                    cameraDistance = 14f * density
                    alpha = if (flip <= 0f) 0f else 1f
                    scaleX = 0.85f + 0.15f * flip; scaleY = 0.85f + 0.15f * flip
                },
            )
        }
    }
}

@Composable
private fun TradingCard(name: String, art: String?, rank: Int, ms: Long, th: Theme, small: Boolean, modifier: Modifier) {
    val w = if (small) 170.dp else 210.dp
    Column(
        modifier.width(w).aspectRatio(0.7f).clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(th.aura[0], th.aura[1])))
            .border(3.dp, th.pop, RoundedCornerShape(18.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#$rank", color = th.pop, fontWeight = FontWeight.Black, fontSize = if (small) 16.sp else 20.sp)
            Spacer(Modifier.weight(1f))
            Text("★".repeat((6 - rank).coerceIn(1, 5)), color = th.pop, fontSize = 11.sp)
        }
        AsyncImage(
            art, null, contentScale = ContentScale.Crop,
            modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.2f)),
        )
        Text(name, color = Color.White, fontWeight = FontWeight.Black, fontSize = if (small) 14.sp else 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${grouped(ms / 60_000)} minutes", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ── 8. Top albums, sliding out of their sleeves ────────────────────────────

@Composable
private fun BoxScope.AlbumsSlide(s: ReplaySummary, th: Theme, t: Float) {
    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth()) {
        Huge("Your record box", th.ink, 44.sp, Modifier.rise(enter(t, 100f)))
        Text("The albums you kept coming back to.", color = th.ink.copy(alpha = 0.8f), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.rise(enter(t, 400f)))
        Spacer(Modifier.height(22.dp))
        s.albums.take(4).forEachIndexed { i, a ->
            val p = enter(t, 800f + i * 350f, 800f)
            val out = enter(t, 1300f + i * 350f, 900f)
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp).rise(p, 80.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(84.dp, 76.dp)) {
                    Box(
                        Modifier.size(72.dp).offset(x = (out * 22f).dp, y = 2.dp).clip(CircleShape).background(Color(0xFF111111)),
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(24.dp).clip(CircleShape).background(th.pop)) }
                    AsyncImage(a.artworkUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(76.dp).clip(RoundedCornerShape(8.dp)).background(th.ink.copy(alpha = 0.15f)))
                }
                Column(Modifier.padding(start = 26.dp).weight(1f)) {
                    Text(a.title, color = th.ink, fontWeight = FontWeight.Black, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(a.subtitle.orEmpty(), color = th.ink.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("#${i + 1}", color = th.pop, fontWeight = FontWeight.Black, fontSize = 22.sp)
            }
        }
    }
}

// ── 9. When you listen ──────────────────────────────────────────────────────

@Composable
private fun BoxScope.TimeSlide(s: ReplaySummary, th: Theme, t: Float) {
    val hour = s.peakHour ?: return
    val label = when (hour) { 0 -> "12 AM"; in 1..11 -> "$hour AM"; 12 -> "12 PM"; else -> "${hour - 12} PM" }
    val max = s.hourOfDay.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth()) {
        Kick("Your favourite hour", th.pop, Modifier.rise(enter(t, 100f)))
        Spacer(Modifier.height(8.dp))
        Huge(label, th.ink, 96.sp, Modifier.scaleIn(pop(t, 400f, 900f).coerceAtLeast(0.01f)))
        Text(
            when (hour) { in 5..11 -> "Your music starts the day."; in 12..16 -> "Afternoons are for music."; in 17..20 -> "Evenings sound better with you."; else -> "The night is when you listen most." },
            color = th.ink.copy(alpha = 0.85f), fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.rise(enter(t, 1200f)),
        )
        Spacer(Modifier.height(28.dp))
        // A day of listening, hour by hour, rising like an equaliser.
        Row(Modifier.fillMaxWidth().height(130.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            s.hourOfDay.forEachIndexed { h, v ->
                val p = enter(t, 1600f + h * 40f, 600f)
                Box(
                    Modifier.weight(1f).fillMaxHeight((v.toFloat() / max * p).coerceAtLeast(0.03f))
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(if (h == hour) th.pop else th.ink.copy(alpha = 0.45f)),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            listOf("12 AM", "6 AM", "12 PM", "6 PM").forEach { Text(it, color = th.ink.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.weight(1f)) }
        }
        s.busiestDay?.let { day ->
            Spacer(Modifier.height(20.dp))
            val pretty = runCatching {
                java.time.LocalDate.parse(day).format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM"))
            }.getOrDefault(day)
            Box(Modifier.rise(enter(t, 3000f)).clip(CircleShape).background(th.ink.copy(alpha = 0.16f)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Biggest day: $pretty · ${grouped(s.busiestDayMs / 60_000)} min", color = th.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

// ── 10. The receipt ────────────────────────────────────────────────────────

@Composable
private fun BoxScope.ReceiptSlide(s: ReplaySummary, label: String, t: Float) {
    val ink = Color(0xFF1B1B1B)
    val print = enter(t, 300f, 2600f)
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth(0.9f)
            .graphicsLayer { translationY = (1f - print) * -900f; rotationZ = -2f }
            .background(Color(0xFFFAF7F0))
            .padding(horizontal = 22.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val mono = FontFamily.Monospace
        Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
        Text("AUDIOMIX REPLAY", color = ink, fontFamily = mono, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
        Text(label.uppercase(), color = ink.copy(alpha = 0.6f), fontFamily = mono, fontSize = 11.sp)
        Dashes(ink)
        @Composable fun line(k: String, v: String, bold: Boolean = false) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            Text(k, color = ink, fontFamily = mono, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Normal, modifier = Modifier.weight(1f))
            Text(v, color = ink, fontFamily = mono, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Bold)
        }
        s.songs.take(5).forEachIndexed { i, r -> line("${i + 1}. ${r.song.title.take(18)}", "${r.plays}x") }
        Dashes(ink)
        line("PLAYS", grouped(s.totalPlays.toLong()))
        line("SONGS", grouped(s.distinctSongs.toLong()))
        line("ARTISTS", grouped(s.distinctArtists.toLong()))
        line("ALBUMS", grouped(s.distinctAlbums.toLong()))
        s.genres.firstOrNull()?.let { line("TOP GENRE", it.title.take(14).uppercase()) }
        Dashes(ink)
        line("TOTAL MINUTES", grouped(s.minutes), bold = true)
        Dashes(ink)
        Text("THANK YOU FOR LISTENING", color = ink, fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        // A barcode, for the look of it.
        Row(Modifier.padding(top = 10.dp).height(34.dp)) {
            repeat(46) { k -> Box(Modifier.width(if (k % 3 == 0) 3.dp else 1.5.dp).fillMaxHeight().padding(end = 1.dp).background(if (k % 5 == 2) Color.Transparent else ink)) }
        }
    }
}

@Composable
private fun Dashes(ink: Color) {
    Canvas(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(1.dp)) {
        drawLine(ink.copy(alpha = 0.5f), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    }
}

// ── 11. The poster ─────────────────────────────────────────────────────────

@Composable
private fun BoxScope.PosterSlide(s: ReplaySummary, label: String, th: Theme, t: Float) {
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth()
            .scaleIn((0.9f + 0.1f * enter(t, 100f, 800f)))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(th.aura[0], th.aura[1])))
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)))
            Text("MY $label REPLAY".uppercase(), color = Color(0xFF0C2A12), fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.sp, modifier = Modifier.padding(start = 10.dp))
        }
        Spacer(Modifier.height(16.dp))
        AsyncImage(
            s.artists.firstOrNull()?.artworkUrl ?: s.songs.firstOrNull()?.song?.thumbnailUrl, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.2f)),
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("TOP ARTISTS", color = Color(0xFF0C2A12), fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)
                s.artists.take(5).forEachIndexed { i, a ->
                    Text("${i + 1} ${a.title}", color = Color(0xFF0C2A12), fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(enter(t, 600f + i * 150f)))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("TOP SONGS", color = Color(0xFF0C2A12), fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)
                s.songs.take(5).forEachIndexed { i, r ->
                    Text("${i + 1} ${r.song.title}", color = Color(0xFF0C2A12), fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(enter(t, 900f + i * 150f)))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("MINUTES", color = Color(0xFF0C2A12), fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Huge(grouped(s.minutes), Color(0xFF0C2A12), 34.sp)
            }
            s.genres.firstOrNull()?.let { g ->
                Column(Modifier.weight(1f)) {
                    Text("TOP GENRE", color = Color(0xFF0C2A12), fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Huge(g.title, Color(0xFF0C2A12), 26.sp, maxLines = 1)
                }
            }
        }
    }
}


/** Which of your own songs plays under each slide. */
private fun soundtrackFor(kind: SlideKind, s: ReplaySummary, index: Int): com.music.bitchord.data.model.Song? {
    val songs = s.songs.map { it.song }
    if (songs.isEmpty()) return null
    fun pick(i: Int) = songs[i.coerceIn(0, songs.lastIndex)]
    return when (kind) {
        SlideKind.Intro, SlideKind.Songs, SlideKind.TopSong, SlideKind.Poster -> pick(0)
        SlideKind.Minutes -> pick(1)
        SlideKind.Status -> pick(2)
        SlideKind.Genre -> pick(3)
        // The top artist's own most played song.
        SlideKind.Artists -> s.artists.firstOrNull()?.title?.let { a -> songs.firstOrNull { it.artist.contains(a, ignoreCase = true) } } ?: pick(1)
        SlideKind.Albums -> s.albums.firstOrNull()?.title?.let { a -> songs.firstOrNull { it.albumName.equals(a, ignoreCase = true) } } ?: pick(2)
        SlideKind.Time -> pick(4)
        SlideKind.Receipt -> pick(1)
    }
}
