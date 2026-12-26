package com.music.bitchord.ui.replay

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.Share
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.stats.RankedEntry
import com.music.bitchord.data.stats.ReplaySummary
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Audiomix: the Replay story, in the manner of a year-in-music recap.
 *
 * A near-black screen with glowing heat-map rings rippling in from its edges; heavy,
 * rounded, coloured type set in the middle; swipe up to move on, like a video feed. Each
 * story is a run of small reveals: the minutes tallied with rising cheers, your genres,
 * your sound status, a countdown to your top song, a crate of albums to dig through, and
 * your top artists sealed in a trading-card pack that tears open. Your own songs play
 * under every page, shown in a chip at the top, with a speaker to mute them.
 */
@Composable
fun WrappedStories(
    summary: ReplaySummary,
    start: ReplayStoryPage,
    onClose: () -> Unit,
    onShare: (ReplayStoryPage) -> Unit,
    paused: Boolean = false,
    /** Plays a page's song from its chorus; null stops the music. */
    onSoundtrack: ((Song?) -> Unit)? = null,
    /** Whose Replay it is, for "Buckle up". */
    holder: String = "",
) {
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val pages = remember(summary, holder) { buildPages(summary, holder) }
    val first = remember(pages) { pages.indexOfFirst { it.share == start }.coerceAtLeast(0).let { if (start == ReplayStoryPage.INTRO) 0 else it } }
    val pager = rememberPagerState(initialPage = first) { pages.size }
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // One running clock for the rings' ripple.
    var clockMs by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val t0 = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            clockMs = (now - t0) / 1_000_000f
        }
    }

    val current = pager.currentPage
    // Each page plays out over its own time, then the feed moves on by itself.
    var timedPage by remember { mutableStateOf(-1) }
    if (timedPage != current) { timedPage = current; progress = 0f }
    LaunchedEffect(current, held, paused, pager.isScrollInProgress) {
        if (held || paused || pager.isScrollInProgress) return@LaunchedEffect
        val len = pages[current].ms
        val remaining = ((1f - progress) * len).toInt().coerceAtLeast(0)
        animate(progress, 1f, animationSpec = tween(remaining, easing = LinearEasing)) { v, _ -> progress = v }
        if (current == pages.lastIndex) onClose() else pager.animateScrollToPage(current + 1)
    }

    // The soundtrack follows the page on screen, or the card on top of a stack.
    var picked by remember { mutableStateOf<Song?>(null) }
    LaunchedEffect(current) { picked = null }
    val track = picked ?: pages[current].song
    LaunchedEffect(track?.videoId, muted) { onSoundtrack?.invoke(if (muted) null else track) }
    DisposableEffect(Unit) { onDispose { onSoundtrack?.invoke(null) } }

    Box(Modifier.fillMaxSize().background(Ink)) {
        VerticalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { i ->
            val p = pages[i]
            // How far into this page we are: pages already passed show finished.
            val t = when {
                reduceMotion -> 99_999f
                i == current -> progress * p.ms
                i < current -> 99_999f
                else -> 0f
            }
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { held = true; tryAwaitRelease(); held = false },
                        onLongPress = {},
                        onTap = {
                            scope.launch {
                                if (pager.currentPage == pages.lastIndex) onClose() else pager.animateScrollToPage(pager.currentPage + 1)
                            }
                        },
                    )
                },
            ) {
                Aura(p.rings, clockMs, still = reduceMotion)
                Rings(p.rings, clockMs, still = reduceMotion)
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp)
                        .padding(top = 72.dp, bottom = 96.dp),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalPickTrack provides { song -> if (i == pager.currentPage) picked = song }) {
                        p.draw(this, t)
                    }
                }
            }
        }

        // Top: back, the song playing (or the Audiomix mark), the speaker.
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                com.music.bitchord.ui.icons.PrismGlyphs.ArrowBack, "Close", tint = Color.White,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose).padding(10.dp),
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (track != null && !muted) {
                    Row(
                        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.Equalizer, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(
                            "${track.title} • ${track.artist}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).width(180.dp),
                        )
                    }
                } else {
                    Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.size(28.dp).clip(com.music.bitchord.ui.appCorner(8)))
                }
            }
            Icon(
                com.music.bitchord.ui.icons.PrismGlyphs.Share, "Share", tint = Color.White,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onShare(pages[current].share) }.padding(11.dp),
            )
            Icon(
                if (muted) com.music.bitchord.ui.icons.PrismGlyphs.VolumeOff else com.music.bitchord.ui.icons.PrismGlyphs.VolumeUp, "Sound", tint = Color.White,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { muted = !muted }.padding(10.dp),
            )
        }

        // Bottom: next, share, and the page's progress as one thin line.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp)) {
            Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Next", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Icon(
                    Icons.Rounded.ArrowDownward, "Next", tint = Color.White,
                    modifier = Modifier.padding(top = 4.dp).size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                        .clickable { scope.launch { if (pager.currentPage == pages.lastIndex) onClose() else pager.animateScrollToPage(pager.currentPage + 1) } }
                        .padding(9.dp),
                )
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Color.White))
            }
        }
    }
}

// ── Pages ───────────────────────────────────────────────────────────────────

private val Ink = Color(0xFF121212)
private val Lavender = Color(0xFFA9A2FF)
private val Lime = Color(0xFFCDEB72)
private val Butter = Color(0xFFF4D66B)
private val Salmon = Color(0xFFFF8A7A)
private val Mint = Color(0xFFA6EBC9)

/** Where the glowing rings ripple in from. */
private enum class RingAt { Both, Top, Bottom, Side, Oval }

private class Page(
    val ms: Float,
    val rings: RingAt,
    val song: Song?,
    val share: ReplayStoryPage,
    val shareable: Boolean = false,
    val draw: @Composable BoxScope.(t: Float) -> Unit,
)

private fun buildPages(s: ReplaySummary, holder: String): List<Page> = buildList {
    val songs = s.songs
    val top = songs.firstOrNull()?.song
    fun songOf(artist: String?): Song? = artist?.let { a -> songs.firstOrNull { it.song.artist.contains(a, ignoreCase = true) }?.song }
    val name = holder.ifBlank { "you" }

    add(Page(5_500f, RingAt.Both, top, ReplayStoryPage.INTRO) { t -> BuckleUp(name, t) })

    // The minutes, tallied.
    add(Page(4_000f, RingAt.Bottom, songs.getOrNull(1)?.song ?: top, ReplayStoryPage.MINUTES) { t ->
        Centered(t) { Big("You listened a lot this ${s.periodWord()}", Lime, 36.sp, t, 0f); Small("We kept a tally.", t, 600f) }
    })
    add(Page(8_000f, RingAt.Bottom, songs.getOrNull(1)?.song ?: top, ReplayStoryPage.MINUTES, shareable = true) { t -> Tally(s.minutes, t) })

    // Genres.
    if (s.genres.isNotEmpty()) {
        add(Page(4_000f, RingAt.Side, songs.getOrNull(2)?.song ?: top, ReplayStoryPage.GENRES) { t ->
            Centered(t) { Big("You jumped between ${s.genres.size} genres", Salmon, 36.sp, t, 0f); Small("Your calves must be sore.", t, 700f) }
        })
        add(Page(8_000f, RingAt.Bottom, songs.getOrNull(2)?.song ?: top, ReplayStoryPage.GENRES, shareable = true) { t -> GenreList(s.genres, t) })
    }

    // Sound status.
    val status = soundStatus(s)
    add(Page(4_500f, RingAt.Both, songs.getOrNull(3)?.song ?: top, ReplayStoryPage.HABITS) { t -> Chemistry(t) })
    add(Page(8_000f, RingAt.Oval, songs.getOrNull(3)?.song ?: top, ReplayStoryPage.HABITS, shareable = true) { t -> StatusReveal(status, t) })

    // The countdown to your top song.
    if (songs.isNotEmpty()) {
        add(Page(4_500f, RingAt.Top, songs.getOrNull(4)?.song ?: top, ReplayStoryPage.SONGS) { t ->
            Centered(t) {
                Big("${grouped(s.distinctSongs.toLong())} songs kept you company", Salmon, 34.sp, t, 0f)
                Small("But one rose above them all. Cue the countdown.", t, 900f)
            }
        })
        val count = songs.size.coerceAtMost(5)
        for (rank in count downTo 2) {
            val r = songs[rank - 1]
            add(Page(5_000f, RingAt.Top, r.song, ReplayStoryPage.SONGS) { t -> CoverReveal("#$rank", r.song.thumbnailUrl, r.song.title, r.song.artist, "You played this ${r.plays} times.", Salmon, t) })
        }
        val one = songs.first()
        add(Page(7_000f, RingAt.Both, one.song, ReplayStoryPage.SONGS, shareable = true) { t ->
            CoverReveal("Your top song", one.song.thumbnailUrl, one.song.title, one.song.artist, "${one.plays} plays, ${grouped(one.ms / 60_000)} minutes. Nothing came close.", Butter, t, big = true)
        })
        add(Page(8_000f, RingAt.Top, one.song, ReplayStoryPage.SONGS, shareable = true) { t -> RankedList("Your top songs", songs.take(5).map { Row4(it.song.thumbnailUrl, it.song.title, it.song.artist) }, Salmon, t) })
    }

    // The crate of albums.
    if (s.albums.isNotEmpty()) {
        add(Page(5_000f, RingAt.Both, songOf(s.albums.first().subtitle) ?: top, ReplayStoryPage.ALBUMS) { t -> Crate(s.distinctAlbums, s.albums.first().artworkUrl, t) })
        add(Page(30_000f, RingAt.Both, songOf(s.albums.first().subtitle) ?: top, ReplayStoryPage.ALBUMS, shareable = true) { t ->
            AlbumStack(s.albums.take(5).reversed(), songs.map { it.song }, t)
        })
        add(Page(8_000f, RingAt.Top, top, ReplayStoryPage.ALBUMS, shareable = true) { t -> RankedList("Your top albums", s.albums.take(5).map { Row4(it.artworkUrl, it.title, it.subtitle.orEmpty()) }, Lavender, t) })
    }

    // When you listen, as a ticket.
    s.peakHour?.let { hour ->
        add(Page(5_000f, RingAt.Oval, songs.getOrNull(1)?.song ?: top, ReplayStoryPage.HABITS) { t ->
            Centered(t) { Big("We booked you a one way ticket to your listening hour", Lime, 30.sp, t, 0f); Small("Window seat, you're welcome.", t, 900f) }
        })
        add(Page(7_000f, RingAt.Top, songs.getOrNull(1)?.song ?: top, ReplayStoryPage.HABITS, shareable = true) { t -> HourReveal(hour, s.hourOfDay, t) })
    }

    // The artists, sealed in a trading card pack.
    if (s.artists.isNotEmpty()) {
        add(Page(6_000f, RingAt.Bottom, songOf(s.artists.first().title) ?: top, ReplayStoryPage.ARTISTS) { t -> CardPack(s.distinctArtists, t) })
        val stack = s.artists.take(5).drop(1).reversed()
        if (stack.isNotEmpty()) {
            add(Page(30_000f, RingAt.Bottom, songOf(stack.first().title) ?: top, ReplayStoryPage.ARTISTS) { t ->
                ArtistStack(stack, s.artists.size.coerceAtMost(5), ::songOf, t, s.totalMs)
            })
        }
        val a1 = s.artists.first()
        add(Page(7_500f, RingAt.Bottom, songOf(a1.title) ?: top, ReplayStoryPage.ARTISTS, shareable = true) { t -> TopArtist(a1, songOf(a1.title), t, s.totalMs) })
        add(Page(8_000f, RingAt.Bottom, songOf(a1.title) ?: top, ReplayStoryPage.ARTISTS, shareable = true) { t -> ArtistCircles(s.artists.take(5), t) })
    }

    add(Page(9_000f, RingAt.Both, top, ReplayStoryPage.SUMMARY, shareable = true) { t -> Summary(s, name, t) })
}

private fun ReplaySummary.periodWord(): String = when (period.name) {
    "TODAY" -> "day"; "THIS_WEEK" -> "week"; "THIS_MONTH" -> "month"; "ALL_TIME" -> "time"; else -> "year"
}

// ── Motion ──────────────────────────────────────────────────────────────────

private fun enter(t: Float, start: Float, dur: Float = 700f): Float =
    FastOutSlowInEasing.transform(((t - start) / dur).coerceIn(0f, 1f))

private fun pop(t: Float, start: Float, dur: Float = 800f): Float {
    val x = ((t - start) / dur).coerceIn(0f, 1f)
    val c = 1.7f
    return (1f + (c + 1f) * (x - 1f) * (x - 1f) * (x - 1f) + c * (x - 1f) * (x - 1f)).coerceAtLeast(0.001f)
}

private fun Modifier.rise(p: Float, by: Dp = 36.dp): Modifier = graphicsLayer {
    alpha = p; translationY = (1f - p) * by.toPx()
}

private fun Modifier.zoom(p: Float): Modifier = graphicsLayer { alpha = p.coerceIn(0f, 1f); scaleX = p; scaleY = p }

// ── Type ────────────────────────────────────────────────────────────────────

@Composable
private fun Big(text: String, color: Color, size: TextUnit, t: Float, at: Float, modifier: Modifier = Modifier) {
    Text(
        text, color = color, fontSize = size, lineHeight = size * 0.98f, fontWeight = FontWeight.Black,
        letterSpacing = (-0.01f * size.value).sp, textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().rise(enter(t, at)),
    )
}

@Composable
private fun Small(text: String, t: Float, at: Float, color: Color = Color.White) {
    Text(
        text, color = color.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp).rise(enter(t, at)),
    )
}

@Composable
private fun BoxScope.Centered(t: Float, content: @Composable () -> Unit) {
    Column(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { content() }
}

// ── The glowing rings ───────────────────────────────────────────────────────

private val Heat = listOf(
    Color(0xFF6A3BFF), Color(0xFF3D6BFF), Color(0xFF29D3F0), Color(0xFF3FE08E),
    Color(0xFFE5F25A), Color(0xFFFF5D5D), Color(0xFFC14DFF),
)

/**
 * Heat-map rings: bands of every colour, blurred soft, rippling outwards from just past an
 * edge of the screen and fading before they reach the middle, so the type sits on black.
 */
@Composable
private fun Rings(at: RingAt, ms: Float, still: Boolean) {
    Canvas(Modifier.fillMaxSize().blur(22.dp)) {
        val w = size.width
        val h = size.height
        val time = if (still) 0f else ms / 1000f
        fun emit(cx: Float, cy: Float, sx: Float, reach: Float) {
            val gap = w * 0.085f
            val shift = (time * gap * 0.45f) % gap
            var k = 0
            while (k < 16) {
                val r = k * gap + shift
                val fade = (1f - r / reach).coerceIn(0f, 1f)
                if (fade > 0f) {
                    // The colour walks round the bands as they ripple out.
                    val ci = ((k - (time * 0.45f).toInt()) % Heat.size + Heat.size) % Heat.size
                    val wob = sin(time * 0.8f + k * 0.7f) * gap * 0.25f
                    val rx = (r + wob) * sx
                    val ry = r + wob
                    drawOval(
                        Heat[ci].copy(alpha = 0.95f * fade),
                        topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2),
                        style = Stroke(width = gap * 0.62f),
                    )
                }
                k++
            }
        }
        when (at) {
            RingAt.Both -> { emit(w / 2, -h * 0.06f, 2.2f, h * 0.34f); emit(w / 2, h * 1.06f, 2.2f, h * 0.34f) }
            RingAt.Top -> emit(w / 2, -h * 0.08f, 2.4f, h * 0.42f)
            RingAt.Bottom -> emit(w / 2, h * 1.08f, 2.4f, h * 0.42f)
            RingAt.Side -> { emit(-w * 0.1f, h * 0.15f, 1.3f, w * 0.9f); emit(w * 1.1f, h * 0.95f, 1.3f, w * 0.8f) }
            RingAt.Oval -> {
                // A ring all round the edge, like a window looking in.
                for (k in 0 until 7) {
                    val inset = w * 0.03f + k * w * 0.028f
                    val ci = ((k + (time * 0.6f).toInt()) % Heat.size + Heat.size) % Heat.size
                    drawRoundRect(
                        Heat[ci].copy(alpha = 0.9f - k * 0.1f),
                        topLeft = Offset(inset, inset + h * 0.06f), size = Size(w - inset * 2, h * 0.86f - inset * 2),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.45f, w * 0.45f),
                        style = Stroke(width = w * 0.022f),
                    )
                }
            }
        }
    }
}

// ── Intro ───────────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.BuckleUp(name: String, t: Float) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Big("Buckle up, $name", Lavender, 40.sp, t, 200f)
        Spacer(Modifier.height(28.dp))
        // A finger, nudging upwards.
        val bob = sin(t / 1000f * 2f * PI.toFloat() * 0.9f) * 10f
        Icon(
            com.music.bitchord.ui.icons.PrismGlyphs.Touch, null, tint = Color.White,
            modifier = Modifier.size(54.dp).offset(y = bob.dp).rise(enter(t, 1200f)),
        )
        Text("Swipe up for more", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp).rise(enter(t, 1500f)))
    }
}

// ── The tally ───────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.Tally(minutes: Long, t: Float) {
    // The count climbs in three leaps, cheering louder each time.
    val stops = listOf(0.04f, 0.3f, 1f)
    val cheers = listOf("Nice", "Stupendous", "Wow wow wow wow")
    val colors = listOf(Mint, Lime, Butter)
    val step = ((t - 300f) / 2_200f).toInt().coerceIn(0, 2)
    val within = enter(t, 300f + step * 2_200f, 1_600f)
    val from = if (step == 0) 0f else stops[step - 1]
    val value = (minutes * (from + (stops[step] - from) * within)).toLong()
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(cheers[step], color = colors[step], fontWeight = FontWeight.Black, fontSize = 24.sp, modifier = Modifier.zoom(pop(t, 300f + step * 2_200f, 600f)))
        Spacer(Modifier.height(18.dp))
        Text(grouped(value), color = colors[step], fontWeight = FontWeight.Black, fontSize = 72.sp, letterSpacing = (-2).sp, maxLines = 1)
        Spacer(Modifier.height(16.dp))
        Text("minutes listened", color = colors[step], fontWeight = FontWeight.Black, fontSize = 26.sp)
    }
}

// ── Genres ──────────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.GenreList(genres: List<RankedEntry>, t: Float) {
    Column(Modifier.align(Alignment.Center).fillMaxWidth()) {
        Big("Your top genres", Salmon, 26.sp, t, 0f)
        Spacer(Modifier.height(18.dp))
        genres.take(5).forEachIndexed { i, g ->
            val p = enter(t, 500f + i * 220f)
            Column(Modifier.rise(p)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.3f)))
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                    Text(g.title, color = Salmon, fontWeight = FontWeight.Black, fontSize = if (i == 0) 24.sp else 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(if (i == 0) com.music.bitchord.ui.icons.PrismGlyphs.Equalizer else com.music.bitchord.ui.icons.PrismGlyphs.Play, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.3f)))
    }
}

// ── Sound status ────────────────────────────────────────────────────────────

private data class Status(val name: String, val line: String)

private fun soundStatus(s: ReplaySummary): Status {
    val share = s.artists.firstOrNull()?.ms?.toFloat()?.div(s.totalMs.coerceAtLeast(1)) ?: 0f
    val hour = s.peakHour
    val topPlays = s.songs.firstOrNull()?.plays ?: 0
    return when {
        share >= 0.30f -> Status("Ride or Die", "Once an artist has you, they keep you. ${(share * 100).toInt()}% of your time went to ${s.artists.first().title}.")
        topPlays >= 30 -> Status("On Repeat", "Why move on from a perfect song? You played your favourite $topPlays times.")
        hour != null && (hour >= 21 || hour <= 3) -> Status("After Hours", "The world goes quiet and your music gets louder. Most of it played at night.")
        s.distinctArtists >= 40 && share < 0.15f -> Status("Open Relationship", "Why commit to one sound when you've got so much love to give? ${s.distinctArtists} artists and counting.")
        hour != null && hour in 5..9 -> Status("Sunrise Session", "You wake up and press play. Mornings belong to your music.")
        else -> Status("Mood Matcher", "Whatever the moment needs, you find the song for it.")
    }
}

@Composable
private fun BoxScope.Chemistry(t: Float) {
    // Glossy hearts and charms floating in, top and bottom.
    Glossy(Modifier.align(Alignment.TopStart).offset(x = 6.dp, y = 0.dp).size(110.dp), t, 0f, Salmon, Lavender, heart = true)
    Glossy(Modifier.align(Alignment.TopEnd).offset(y = 30.dp).size(130.dp), t, 200f, Lime, Color(0xFF3FE08E), heart = false)
    Glossy(Modifier.align(Alignment.BottomStart).offset(x = 20.dp).size(120.dp), t, 400f, Color(0xFFFF5D9E), Butter, heart = true)
    Glossy(Modifier.align(Alignment.BottomEnd).size(100.dp), t, 600f, Color(0xFF29D3F0), Lavender, heart = false)
    Centered(t) { Big("You and your music had chemistry", Lime, 32.sp, t, 300f); Small("So, what's your sound status?", t, 1000f) }
}

/** A glossy, iridescent charm: a heart, or a padlock. */
@Composable
private fun Glossy(modifier: Modifier, t: Float, at: Float, a: Color, b: Color, heart: Boolean) {
    val p = pop(t, at, 900f)
    val spin = sin((t + at) / 1000f * 1.6f) * 8f
    Canvas(modifier.graphicsLayer { scaleX = p; scaleY = p; rotationZ = spin; alpha = p.coerceIn(0f, 1f) }) {
        val w = size.width
        val fill = Brush.linearGradient(listOf(a, b, a), start = Offset(0f, 0f), end = Offset(w, w))
        if (heart) {
            val path = Path().apply {
                moveTo(w / 2, w * 0.88f)
                cubicTo(w * -0.05f, w * 0.55f, w * 0.15f, w * 0.05f, w / 2, w * 0.28f)
                cubicTo(w * 0.85f, w * 0.05f, w * 1.05f, w * 0.55f, w / 2, w * 0.88f)
                close()
            }
            drawPath(path, fill)
            drawPath(path, Color.White.copy(alpha = 0.35f), style = Stroke(w * 0.03f))
        } else {
            drawArc(Color.White.copy(alpha = 0.9f), 180f, 180f, false, topLeft = Offset(w * 0.28f, w * 0.08f), size = Size(w * 0.44f, w * 0.5f), style = Stroke(w * 0.08f))
            drawRoundRect(fill, topLeft = Offset(w * 0.18f, w * 0.36f), size = Size(w * 0.64f, w * 0.54f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f))
            drawCircle(Color.Black.copy(alpha = 0.6f), w * 0.07f, Offset(w / 2, w * 0.6f))
        }
        // The shine across the top.
        drawCircle(Color.White.copy(alpha = 0.45f), w * 0.08f, Offset(w * 0.35f, w * 0.38f))
    }
}

@Composable
private fun BoxScope.StatusReveal(st: Status, t: Float) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your sound status", color = Lime, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.rise(enter(t, 0f)))
        Big(st.name, Lime, 34.sp, t, 300f)
        Spacer(Modifier.height(22.dp))
        Glossy(Modifier.size(190.dp), t, 900f, Color(0xFFFF6FB5), Color(0xFF6A3BFF), heart = true)
        Spacer(Modifier.height(22.dp))
        Small(st.line, t, 1800f)
    }
}

// ── Covers, counted down ───────────────────────────────────────────────────

@Composable
private fun BoxScope.CoverReveal(kicker: String, art: String?, title: String, sub: String, line: String, color: Color, t: Float, big: Boolean = false) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        val p = pop(t, 0f, 900f)
        AsyncImage(
            art, null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(if (big) 310.dp else 290.dp)
                .graphicsLayer { scaleX = p; scaleY = p; rotationZ = (1f - enter(t, 0f, 900f)) * -12f; alpha = p.coerceIn(0f, 1f) }
                .clip(com.music.bitchord.ui.appCorner(4)).background(Color.White.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.height(22.dp))
        Text(kicker, color = color, fontWeight = FontWeight.Black, fontSize = if (big) 18.sp else 22.sp, modifier = Modifier.rise(enter(t, 600f)))
        Big(title, color, 28.sp, t, 800f)
        Text(sub, color = color.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp).rise(enter(t, 1000f)))
        Small(line, t, 1500f)
    }
}

private data class Row4(val art: String?, val title: String, val sub: String)

@Composable
private fun BoxScope.RankedList(head: String, rows: List<Row4>, color: Color, t: Float) {
    Column(Modifier.align(Alignment.Center).fillMaxWidth()) {
        Big(head, color, 26.sp, t, 0f)
        Spacer(Modifier.height(20.dp))
        rows.forEachIndexed { i, r ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp).graphicsLayer { val p = enter(t, 400f + i * 220f); alpha = p; translationX = (1f - p) * 220f },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                AsyncImage(r.art, null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.08f)))
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(r.title, color = color, fontWeight = FontWeight.Black, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(r.sub, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ── The crate ───────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.Crate(albums: Int, art: String?, t: Float) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
            // Sleeves stacked in a crate, the front one carrying a record.
            for (k in 3 downTo 0) {
                val p = enter(t, k * 160f, 700f)
                Box(
                    Modifier.size(250.dp).offset(x = (k * 6).dp, y = (-k * 8).dp)
                        .graphicsLayer { alpha = p; translationY = (1f - p) * 160f }
                        .clip(com.music.bitchord.ui.appCorner(6))
                        .background(Brush.linearGradient(listOf(Color(0xFF2A1F6B), Color(0xFF0E0B22))))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), com.music.bitchord.ui.appCorner(6)),
                )
            }
            val spin = t / 10f
            Box(
                Modifier.size(190.dp).graphicsLayer { rotationZ = spin; alpha = enter(t, 800f) }.clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF6A3BFF), Color(0xFF1A1450), Color(0xFF6A3BFF), Color(0xFF0B0A1E)))),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(art, null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(CircleShape))
            }
        }
        Spacer(Modifier.height(26.dp))
        Big("You played ${grouped(albums.toLong())} albums", Lavender, 32.sp, t, 1000f)
        Small("Dig through your crate to find your number one.", t, 1500f)
    }
}

// ── Listening hour ─────────────────────────────────────────────────────────

@Composable
private fun BoxScope.HourReveal(hour: Int, hours: List<Long>, t: Float) {
    val label = when (hour) { 0 -> "Midnight"; in 1..11 -> "$hour AM"; 12 -> "Midday"; else -> "${hour - 12} PM" }
    val max = (hours.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Column(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your listening hour", color = Lime, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.rise(enter(t, 0f)))
        Big(label, Lime, 64.sp, t, 300f)
        Small(
            when (hour) { in 5..11 -> "Because you start the day with a song. Early and bright."; in 12..16 -> "Because the afternoon is when you turn it up."; in 17..20 -> "Because evenings were made for winding down with music."; else -> "Because the night is yours, and so is the soundtrack." },
            t, 900f,
        )
        Spacer(Modifier.height(26.dp))
        Row(Modifier.fillMaxWidth().height(120.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            hours.forEachIndexed { h, v ->
                val p = enter(t, 1300f + h * 35f, 500f)
                Box(
                    Modifier.weight(1f).fillMaxHeight((v.toFloat() / max * p).coerceAtLeast(0.03f)).clip(RoundedCornerShape(3.dp))
                        .background(if (h == hour) Lime else Color.White.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

// ── The trading card pack ──────────────────────────────────────────────────

private val Holo = Brush.linearGradient(listOf(Color(0xFF9EF0FF), Color(0xFFE7B8FF), Color(0xFFFFF3B0), Color(0xFFB8FFD9), Color(0xFFC7B8FF)))

@Composable
private fun BoxScope.CardPack(artists: Int, t: Float) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Big("You listened to ${grouped(artists.toLong())} artists", Lavender, 30.sp, t, 0f)
        Small("Your top five are sealed inside.", t, 500f)
        Spacer(Modifier.height(26.dp))
        // The pack drops in, shimmers, then its top tears away.
        val drop = pop(t, 900f, 900f)
        val tear = enter(t, 3600f, 700f)
        val sheen = ((t / 1600f) % 1f)
        Box(Modifier.width(270.dp).aspectRatio(0.7f).graphicsLayer { scaleX = drop; scaleY = drop; alpha = drop.coerceIn(0f, 1f) }) {
            Box(Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(6)).background(Holo).padding(14.dp)) {
                Column {
                    Text("Your\nTop 5\nArtists", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 50.sp, lineHeight = 46.sp, letterSpacing = (-1.5).sp)
                    Spacer(Modifier.weight(1f))
                    Row {
                        Text("TRADING CARD PACK", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        Text("#1-5", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
                Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.align(Alignment.TopEnd).size(22.dp).clip(com.music.bitchord.ui.appCorner(6)))
            }
            // The shimmer sweeping across the foil.
            Canvas(Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(6))) {
                val x = size.width * (sheen * 2f - 0.5f)
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent), start = Offset(x - 80f, 0f), end = Offset(x + 80f, size.height)))
            }
            // The torn-off strip, flying up and away.
            Box(
                Modifier.fillMaxWidth().height(18.dp).graphicsLayer { translationY = -tear * 260f; rotationZ = -tear * 18f; alpha = 1f - tear * 0.8f }
                    .background(Holo),
            )
        }
    }
}

@Composable
private fun BoxScope.ArtistCard(a: RankedEntry, rank: Int, topSong: Song?, t: Float, totalMs: Long) {
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("#$rank", color = Lavender, fontWeight = FontWeight.Black, fontSize = 22.sp, modifier = Modifier.rise(enter(t, 0f)))
        Spacer(Modifier.height(16.dp))
        // The card slides out of the pack, back first, then flips to face you.
        val flip = enter(t, 900f, 900f)
        val inP = enter(t, 0f, 800f)
        Box(
            Modifier.width(240.dp).aspectRatio(0.78f)
                .graphicsLayer { translationY = (1f - inP) * 400f; rotationY = (1f - flip) * 180f; cameraDistance = 16f * density }
                .clip(com.music.bitchord.ui.appCorner(22))
                .background(if (flip < 0.5f) Holo else Brush.verticalGradient(listOf(Color(0xFF7B6CF6), Color(0xFF4B3FC4))))
                .border(2.dp, Color.White.copy(alpha = 0.35f), com.music.bitchord.ui.appCorner(22))
                .padding(16.dp),
        ) {
            if (flip >= 0.5f) Column(Modifier.graphicsLayer { rotationY = 180f * 0f }) {
                Text(a.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp, lineHeight = 30.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.5f)))
                Spacer(Modifier.height(10.dp))
                Row {
                    Stat("MINUTES", grouped(a.ms / 60_000), Modifier.weight(1f))
                    Stat("TRACKS PLAYED", grouped(a.plays.toLong()), Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    Stat("SHARE OF TIME", "${(a.ms * 100f / totalMs.coerceAtLeast(1)).toInt()}%", Modifier.weight(1f))
                    Stat("LISTENING POWER", "${(1000 - rank * 37).coerceAtLeast(500)}/1000", Modifier.weight(1f))
                }
                Spacer(Modifier.weight(1f))
                if (topSong != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(topSong.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(com.music.bitchord.ui.appCorner(4)))
                    Column(Modifier.padding(start = 8.dp)) {
                        Text("TOP SONG", color = Color.White.copy(alpha = 0.7f), fontSize = 8.sp, fontWeight = FontWeight.Black)
                        Text(topSong.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Swipe up for the next card", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.rise(enter(t, 1800f)))
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun BoxScope.TopArtist(a: RankedEntry, topSong: Song?, t: Float, totalMs: Long) {
    // Sparkles twinkling round the number one card.
    Canvas(Modifier.fillMaxSize()) {
        for (k in 0 until 14) {
            val x = size.width * ((k * 0.37f + 0.1f) % 1f)
            val y = size.height * ((k * 0.61f + 0.2f) % 1f)
            val tw = (sin(t / 300f + k) * 0.5f + 0.5f)
            val r = 6f + 10f * tw
            drawLine(Color(0xFFB8F2FF).copy(alpha = tw), Offset(x - r, y), Offset(x + r, y), strokeWidth = 3f)
            drawLine(Color(0xFFB8F2FF).copy(alpha = tw), Offset(x, y - r), Offset(x, y + r), strokeWidth = 3f)
        }
    }
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Big("Your top artist", Lavender, 28.sp, t, 0f)
        Small("You spent ${grouped(a.ms / 60_000)} minutes with them.", t, 500f)
        Spacer(Modifier.height(18.dp))
        val p = pop(t, 900f, 1000f)
        Column(
            Modifier.width(310.dp).graphicsLayer { scaleX = p; scaleY = p; alpha = p.coerceIn(0f, 1f) }
                .clip(com.music.bitchord.ui.appCorner(22)).background(Holo).padding(4.dp)
                .clip(com.music.bitchord.ui.appCorner(19)).background(Brush.verticalGradient(listOf(Color(0xFF7B6CF6), Color(0xFF4B3FC4)))).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(a.artworkUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(200.dp).clip(CircleShape).border(3.dp, Color.White.copy(alpha = 0.6f), CircleShape))
            Spacer(Modifier.height(12.dp))
            Text(a.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${(a.ms * 100f / totalMs.coerceAtLeast(1)).toInt()}% of everything you played", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            topSong?.let { Text("Top song: ${it.title}", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun BoxScope.ArtistCircles(artists: List<RankedEntry>, t: Float) {
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18))
            .background(Brush.verticalGradient(listOf(Color(0xFF3A2D8F), Color(0xFF1C1640)))).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Your top artists", color = Lavender, fontWeight = FontWeight.Black, fontSize = 24.sp)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(190.dp)) {
            val spots = listOf(Triple(0.0f, 0.0f, 118), Triple(0.55f, 0.08f, 92), Triple(0.04f, 0.62f, 66), Triple(0.38f, 0.6f, 62), Triple(0.7f, 0.62f, 58))
            artists.forEachIndexed { i, a ->
                val (x, y, d) = spots[i]
                val p = pop(t, 300f + i * 200f, 700f)
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    AsyncImage(
                        a.artworkUrl, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.offset(maxWidth * x, maxHeight * y).size(d.dp).graphicsLayer { scaleX = p; scaleY = p }.clip(CircleShape).background(Color.White.copy(alpha = 0.1f)),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        artists.forEachIndexed { i, a ->
            Text("${i + 1} ${a.title}", color = Lavender, fontWeight = FontWeight.Black, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(enter(t, 1300f + i * 150f)))
        }
    }
}

// ── The summary ─────────────────────────────────────────────────────────────

@Composable
private fun BoxScope.Summary(s: ReplaySummary, name: String, t: Float) {
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth().zoom(0.92f + 0.08f * enter(t, 0f, 700f))
            .clip(com.music.bitchord.ui.appCorner(20)).background(Color(0xFF1C1C1C)).border(1.dp, Color.White.copy(alpha = 0.12f), com.music.bitchord.ui.appCorner(20)).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.size(28.dp).clip(com.music.bitchord.ui.appCorner(8)))
            Text("Audiomix Replay", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
        }
        Spacer(Modifier.height(14.dp))
        AsyncImage(
            s.artists.firstOrNull()?.artworkUrl ?: s.songs.firstOrNull()?.song?.thumbnailUrl, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(com.music.bitchord.ui.appCorner(10)).background(Color.White.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.height(14.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text("Top Artists", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                s.artists.take(5).forEachIndexed { i, a -> Text("${i + 1} ${a.title}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(enter(t, 500f + i * 120f))) }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Top Songs", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                s.songs.take(5).forEachIndexed { i, r -> Text("${i + 1} ${r.song.title}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.rise(enter(t, 800f + i * 120f))) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text("Minutes Listened", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(grouped(s.minutes), color = Lime, fontWeight = FontWeight.Black, fontSize = 28.sp)
            }
            s.genres.firstOrNull()?.let { g ->
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Top Genre", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(g.title, color = Salmon, fontWeight = FontWeight.Black, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ── Soundtrack from inside a page ───────────────────────────────────────────

/** Lets a page change the song, for the card on top of a stack. */
private val LocalPickTrack = androidx.compose.runtime.staticCompositionLocalOf<(Song?) -> Unit> { {} }

// ── The aura: big soft pools of colour drifting under the rings ─────────────

@Composable
private fun Aura(at: RingAt, ms: Float, still: Boolean) {
    val time = if (still) 0f else ms / 1000f
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val pools = when (at) {
            RingAt.Top -> listOf(Heat[0] to Offset(0.2f, 0.05f), Heat[2] to Offset(0.85f, 0.15f), Heat[5] to Offset(0.5f, 0.35f))
            RingAt.Bottom -> listOf(Heat[3] to Offset(0.2f, 0.95f), Heat[0] to Offset(0.85f, 0.85f), Heat[6] to Offset(0.5f, 0.65f))
            RingAt.Side -> listOf(Heat[5] to Offset(0.05f, 0.2f), Heat[4] to Offset(0.95f, 0.8f), Heat[1] to Offset(0.5f, 0.5f))
            RingAt.Oval -> listOf(Heat[6] to Offset(0.5f, 0.1f), Heat[2] to Offset(0.5f, 0.9f), Heat[4] to Offset(0.1f, 0.5f))
            RingAt.Both -> listOf(Heat[0] to Offset(0.25f, 0.08f), Heat[3] to Offset(0.75f, 0.92f), Heat[5] to Offset(0.85f, 0.25f), Heat[2] to Offset(0.15f, 0.75f))
        }
        pools.forEachIndexed { k, (c, o) ->
            val cx = w * (o.x + 0.12f * sin(time * 0.35f + k * 1.7f))
            val cy = h * (o.y + 0.06f * sin(time * 0.27f + k * 2.3f))
            val r = w * (0.75f + 0.12f * sin(time * 0.5f + k))
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.42f), c.copy(alpha = 0f)), Offset(cx, cy), r), r, Offset(cx, cy))
        }
    }
}

// ── A stack of cards: swipe the top one away, tap to flip it ───────────────

@Composable
private fun SwipeStack(
    count: Int,
    width: Dp,
    ratio: Float,
    onTop: (Int) -> Unit,
    front: @Composable (Int) -> Unit,
    back: @Composable (Int) -> Unit,
) {
    var top by remember { mutableStateOf(0) }
    val drag = remember { androidx.compose.animation.core.Animatable(0f) }
    var flipped by remember(top) { mutableStateOf(false) }
    val flip by androidx.compose.animation.core.animateFloatAsState(
        if (flipped) 180f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 260f), label = "flip",
    )
    val scope = rememberCoroutineScope()
    LaunchedEffect(top) { if (top < count) onTop(top) }
    Box(Modifier.width(width).aspectRatio(ratio), contentAlignment = Alignment.Center) {
        // Drawn back to front: the cards under the top one peek out, tilted.
        for (k in (count - 1) downTo top) {
            val depth = k - top
            val isTop = depth == 0
            val pull = (kotlin.math.abs(drag.value) / 600f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isTop) {
                            translationX = drag.value
                            rotationZ = drag.value / 22f
                            rotationY = flip
                            cameraDistance = 16f * density
                        } else {
                            // The next cards rise up as the top one leaves.
                            val d = depth - pull
                            scaleX = 1f - 0.05f * d; scaleY = 1f - 0.05f * d
                            translationY = 26.dp.toPx() * d
                            rotationZ = (if (k % 2 == 0) 3f else -3f) * d
                        }
                    }
                    .then(
                        if (isTop) Modifier.pointerInput(top) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { c, amount -> c.consume(); scope.launch { drag.snapTo(drag.value + amount) } },
                                onDragEnd = {
                                    scope.launch {
                                        if (kotlin.math.abs(drag.value) > 220f) {
                                            drag.animateTo(if (drag.value > 0) 1600f else -1600f, tween(260))
                                            top++
                                            drag.snapTo(0f)
                                        } else {
                                            drag.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 300f))
                                        }
                                    }
                                },
                            )
                        }.pointerInput(top) { detectTapGestures(onTap = { flipped = !flipped }) } else Modifier,
                    ),
            ) {
                if (isTop && flip > 90f) {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { back(k) }
                } else front(k)
            }
        }
        if (top >= count) {
            Text("That's the pack. Swipe up.", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}

// ── Top artists, as a stack of cards ───────────────────────────────────────

@Composable
private fun BoxScope.ArtistStack(stack: List<RankedEntry>, first: Int, songOf: (String?) -> Song?, t: Float, totalMs: Long) {
    val pick = LocalPickTrack.current
    var shown by remember { mutableStateOf(0) }
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("#${first - shown.coerceAtMost(stack.lastIndex)}", color = Lavender, fontWeight = FontWeight.Black, fontSize = 26.sp, modifier = Modifier.rise(enter(t, 0f)))
        Spacer(Modifier.height(14.dp))
        Box(Modifier.rise(enter(t, 200f, 900f), by = 200.dp)) {
            SwipeStack(
                count = stack.size, width = 300.dp, ratio = 0.74f,
                onTop = { i -> shown = i; pick(songOf(stack[i].title)) },
                front = { i -> ArtistFront(stack[i], first - i, songOf(stack[i].title)) },
                back = { i -> ArtistBack(stack[i], first - i, songOf(stack[i].title), totalMs) },
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("Tap to flip\nSwipe sideways for the next card", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.rise(enter(t, 900f)))
    }
}

private val CardFace = Brush.verticalGradient(listOf(Color(0xFF8E80FF), Color(0xFF5B4BE0), Color(0xFF3F31B8)))

@Composable
private fun ArtistFront(a: RankedEntry, rank: Int, topSong: Song?) {
    Box(Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(26)).background(Holo).padding(5.dp).clip(com.music.bitchord.ui.appCorner(22)).background(CardFace)) {
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            AsyncImage(
                a.artworkUrl, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).border(3.dp, Color.White.copy(alpha = 0.5f), CircleShape).background(Color.White.copy(alpha = 0.1f)),
            )
            Spacer(Modifier.weight(1f))
            Text(a.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 32.sp, lineHeight = 32.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 8.dp)) {
                Stat("RANK", "#$rank", Modifier.weight(1f))
                Stat("MINUTES", grouped(a.ms / 60_000), Modifier.weight(1f))
            }
        }
        Image(painterResource(R.drawable.ic_audiomix_logo), null, Modifier.align(Alignment.TopEnd).padding(12.dp).size(24.dp).clip(com.music.bitchord.ui.appCorner(7)))
    }
}

@Composable
private fun ArtistBack(a: RankedEntry, rank: Int, topSong: Song?, totalMs: Long) {
    Box(Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(26)).background(Holo).padding(5.dp).clip(com.music.bitchord.ui.appCorner(22)).background(CardFace)) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text(a.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp, lineHeight = 30.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.5f)))
            Spacer(Modifier.height(14.dp))
            Row { Stat("MINUTES", grouped(a.ms / 60_000), Modifier.weight(1f)); Stat("TRACKS PLAYED", grouped(a.plays.toLong()), Modifier.weight(1f)) }
            Spacer(Modifier.height(14.dp))
            Row {
                Stat("SHARE OF TIME", "${(a.ms * 100f / totalMs.coerceAtLeast(1)).toInt()}%", Modifier.weight(1f))
                Stat("LISTENING POWER", "${(1000 - rank * 37).coerceAtLeast(500)}/1000", Modifier.weight(1f))
            }
            Spacer(Modifier.weight(1f))
            if (topSong != null) Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(topSong.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(com.music.bitchord.ui.appCorner(6)))
                Column(Modifier.padding(start = 10.dp)) {
                    Text("TOP SONG", color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Text(topSong.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ── Top albums, a crate to flip through ────────────────────────────────────

@Composable
private fun BoxScope.AlbumStack(albums: List<RankedEntry>, songs: List<Song>, t: Float) {
    val pick = LocalPickTrack.current
    var shown by remember { mutableStateOf(0) }
    val n = albums.size
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        val a = albums[shown.coerceAtMost(n - 1)]
        val rank = n - shown.coerceAtMost(n - 1)
        Text(if (rank == 1) "Your top album" else "Your #$rank album", color = Lavender, fontWeight = FontWeight.Black, fontSize = 20.sp)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.rise(enter(t, 0f, 900f), by = 200.dp)) {
            SwipeStack(
                count = n, width = 290.dp, ratio = 1f,
                onTop = { i ->
                    shown = i
                    val al = albums[i]
                    pick(songs.firstOrNull { it.albumName.equals(al.title, true) } ?: songs.firstOrNull { s -> al.subtitle?.let { s.artist.contains(it, true) } == true })
                },
                front = { i ->
                    AsyncImage(albums[i].artworkUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(6)).background(Color(0xFF2A1F6B)))
                },
                back = { i ->
                    Column(
                        Modifier.fillMaxSize().clip(com.music.bitchord.ui.appCorner(6)).background(CardFace).padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(albums[i].title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 26.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(albums[i].subtitle.orEmpty(), color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        Row { Stat("MINUTES", grouped(albums[i].ms / 60_000), Modifier.weight(1f)); Stat("PLAYS", grouped(albums[i].plays.toLong()), Modifier.weight(1f)) }
                    }
                },
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(a.title, color = Lavender, fontWeight = FontWeight.Black, fontSize = 26.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(a.subtitle.orEmpty(), color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("← Swipe to browse →   ·   Tap to flip", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
    }
}
