package com.music.bitchord.ui.replay

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.stats.ReplaySummary
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.MeshPalette
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.replay.year.Burst
import com.music.bitchord.ui.replay.year.CountUp
import com.music.bitchord.ui.replay.year.FloatingSparks
import com.music.bitchord.ui.replay.year.HapticBeats
import com.music.bitchord.ui.replay.year.KineticText
import com.music.bitchord.ui.replay.year.LocalSlideClock
import com.music.bitchord.ui.replay.year.OrbitRings
import com.music.bitchord.ui.replay.year.SlideClock
import com.music.bitchord.ui.replay.year.accentOf
import com.music.bitchord.ui.replay.year.breathe
import com.music.bitchord.ui.replay.year.enter
import com.music.bitchord.ui.replay.year.shake
import com.music.bitchord.ui.replay.year.slam
import com.music.bitchord.ui.replay.year.window
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The Replay as a run of full-screen, animated cards you tap through.
 *
 * ## Why a story rather than a scroll
 *
 * The page below this already has every number on it, ranked and scrollable, and
 * that is the right shape for looking something up. It is the wrong shape for
 * being *told* something: a scroll gives every fact the same weight and lets the
 * eye run past the one that matters. A story gives each fact the whole screen
 * and a few seconds of nobody else's attention.
 *
 * ## The presentation
 *
 * Each card is staged like an award reveal: a line that sets it up arrives word
 * by word, the figure or the cover is slammed in with a burst of confetti and a
 * ring of light behind it, then the evidence (the rest of the chart, the
 * supporting numbers) cascades in after it. Every movement is a function of one
 * clock per card ([SlideClock]), the same toolkit the year Replay uses, so
 * holding the card freezes the whole scene and the progress bar stops with it.
 *
 * ## The mechanics people already know
 *
 * Tap the right of the screen to move on, the left to go back, hold anywhere to
 * stop the clock, swipe to move by hand, back or the cross to leave. None of it
 * is explained on screen: it is the same everywhere, and explaining it would be
 * the first thing on a page whose whole job is to be effortless.
 *
 * The auto-advance closes the Replay after the last card rather than before it,
 * so the share button stays reachable.
 */
@Composable
fun ReplayStories(
    summary: ReplaySummary,
    start: ReplayStoryPage,
    onClose: () -> Unit,
    /** Shares the card that was on screen when the button was pressed. */
    onShare: (ReplayStoryPage) -> Unit,
    /**
     * Holds the clock while something is up in front of the story.
     *
     * The share sheet is the case: it covers the lower half of the card, takes a
     * second to draw its picture, and behind it the story was still counting
     * down — so by the time anyone had chosen an app, the card they were sending
     * was two cards further on than the one on screen.
     */
    paused: Boolean = false,
) {
    // A category with nothing in it has no card: an empty page in the middle of
    // a story reads as the app having lost something.
    val pages = remember(summary) {
        ReplayStoryPage.ordered.filter { page ->
            when (page) {
                ReplayStoryPage.ALBUMS -> summary.albums.isNotEmpty()
                ReplayStoryPage.GENRES -> summary.genres.isNotEmpty()
                else -> true
            }
        }
    }
    val context = LocalContext.current
    val reduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    var index by remember { mutableIntStateOf(pages.indexOf(start).coerceAtLeast(0)) }
    var forward by remember { mutableStateOf(true) }
    var held by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // The haptics of the card on screen: its own animations write the beats down
    // as it composes (see [SlideClock.beat]) and they are struck here as the
    // card's clock passes them, so every landing is felt on the frame it is seen.
    val haptics = rememberHaptics()
    val beats = remember(index) { HapticBeats() }
    LaunchedEffect(index, beats) {
        var last = -1f
        snapshotFlow { progress * PAGE_MILLIS }.collect { now ->
            val hit = beats.strongestBetween(last, now)
            last = now
            // With motion reduced nothing slides or counts, so only landings are felt.
            if (hit != null && !(reduceMotion && hit == Haptic.Tick)) haptics.play(hit)
        }
    }

    val page = pages.getOrElse(index) { ReplayStoryPage.INTRO }
    val artwork = summary.storyArtwork(page)
    // Rotated per card, so the backdrop is visibly a different colour on every one.
    val palette = rememberArtworkColors(artwork).rotated(storyHue(page))

    fun goTo(target: Int) {
        if (target !in pages.indices) return
        forward = target > index
        // Reset in the same frame the card changes, or the new card's clock
        // would read the old value and start part way through its entrance.
        progress = 0f
        index = target
    }

    fun step(ahead: Boolean) {
        // On the last card, a forward tap closes the Replay instead of staying put.
        if (ahead && index == pages.lastIndex) {
            onClose()
            return
        }
        goTo(index + if (ahead) 1 else -1)
    }

    LaunchedEffect(index, held, paused, reduceMotion) {
        if (held || paused) return@LaunchedEffect
        // Resumed from where the hold left it rather than restarted, so letting
        // go does not hand back a card that was nearly finished.
        val remaining = ((1f - progress) * PAGE_MILLIS).toInt().coerceAtLeast(0)
        animate(progress, 1f, animationSpec = tween(remaining, easing = LinearEasing)) { value, _ ->
            progress = value
        }
        if (index == pages.lastIndex) onClose() else goTo(index + 1)
    }

    // The system bars are kept outside the frame rather than padded for inside
    // it: the card is a fixed canvas and its own margins are part of the design.
    // What is behind it runs on to every edge in the card's own colours.
    CompositionLocalProvider(
        LocalTextStyle provides TextStyle(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF17171A))) {
            ReplayBackdrop(palette, key = page.name, live = !reduceMotion)
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                StoryFrame {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        held = true
                                        tryAwaitRelease()
                                        held = false
                                    },
                                    // Without it every press-and-release is a tap,
                                    // so holding to stop the clock turned the page.
                                    onLongPress = {},
                                    onTap = { offset -> step(offset.x >= size.width * BACK_ZONE) },
                                )
                            }
                            .pointerInput(Unit) {
                                var dragged = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { dragged = 0f },
                                    onHorizontalDrag = { change, amount ->
                                        dragged += amount
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (abs(dragged) > SWIPE_PX) step(ahead = dragged < 0)
                                    },
                                )
                            },
                    ) {
                        AnimatedContent(
                            targetState = index,
                            transitionSpec = { pageInto(pages[targetState], forward, reduceMotion) },
                            label = "replay-story",
                        ) { shown ->
                            val shownPage = pages.getOrElse(shown) { ReplayStoryPage.INTRO }
                            val live = shown == index
                            val shownPalette = rememberArtworkColors(summary.storyArtwork(shownPage))
                                .rotated(storyHue(shownPage))
                            val accent = remember(shownPalette) { accentOf(shownPalette) }
                            val confetti = remember(shownPalette) { confettiOf(shownPalette) }
                            // A card on its way out stays as it finished rather
                            // than replaying its entrance as it leaves.
                            val clock = remember(live, reduceMotion, beats) {
                                if (live) SlideClock({ progress * PAGE_MILLIS }, reduceMotion, beats)
                                else SlideClock({ Float.MAX_VALUE / 4f }, reduceMotion)
                            }
                            CompositionLocalProvider(LocalSlideClock provides clock) {
                                StoryPage(shownPage, summary, accent, confetti)
                            }
                        }

                        StoryChrome(
                            label = summary.localizedLabel(context),
                            count = pages.size,
                            current = index,
                            progress = { progress },
                            onClose = onClose,
                            onShare = { onShare(page) },
                        )
                    }
                }
            }
        }
    }
}

/** The backdrop: the card's mesh kept moving, soft lights drifting, and enough ink for white type. */
@Composable
private fun ReplayBackdrop(palette: MeshPalette, key: String, live: Boolean) {
    MeshGradientBackground(palette = palette, trackKey = key, animated = live, continuous = live)
    if (live) FloatingSparks()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.42f),
                    0.35f to Color.Black.copy(alpha = 0.08f),
                    1.0f to Color.Black.copy(alpha = 0.38f),
                ),
            ),
    )
}

/**
 * How a card arrives. Not one slide for all of them: the run alternates between
 * zooming through, rising up and sweeping across, so turning a card feels like a
 * cut in a show rather than a page in a document.
 */
private fun pageInto(page: ReplayStoryPage, forward: Boolean, reduceMotion: Boolean): ContentTransform {
    if (reduceMotion) return fadeIn(tween(220)) togetherWith fadeOut(tween(180))
    val enterMs = 460
    val exitMs = 340
    return when (page.ordinal % 5) {
        0 -> (scaleIn(tween(enterMs), initialScale = if (forward) 0.82f else 1.18f) + fadeIn(tween(enterMs))) togetherWith
            (scaleOut(tween(exitMs), targetScale = if (forward) 1.2f else 0.85f) + fadeOut(tween(exitMs)))
        1 -> (slideInVertically(tween(enterMs + 40)) { if (forward) it / 2 else -it / 2 } + fadeIn(tween(enterMs))) togetherWith
            (slideOutVertically(tween(exitMs)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(exitMs)))
        2 -> (slideInHorizontally(tween(enterMs)) { if (forward) it else -it } + fadeIn(tween(enterMs / 2))) togetherWith
            (slideOutHorizontally(tween(exitMs)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(exitMs)))
        3 -> (scaleIn(tween(enterMs + 100), initialScale = 0.45f, transformOrigin = TransformOrigin(1f, 0f)) + fadeIn(tween(enterMs))) togetherWith
            (scaleOut(tween(exitMs), targetScale = 1.45f, transformOrigin = TransformOrigin(0f, 1f)) + fadeOut(tween(exitMs)))
        else -> (slideInHorizontally(tween(enterMs + 40)) { if (forward) it / 2 else -it / 2 } + scaleIn(tween(enterMs), initialScale = 0.8f) + fadeIn(tween(enterMs))) togetherWith
            (scaleOut(tween(exitMs), targetScale = 0.7f) + slideOutHorizontally(tween(exitMs)) { if (forward) -it else it } + fadeOut(tween(exitMs)))
    }
}

/**
 * Holds a story to 9:16 whatever shape the screen is.
 *
 * A story is a fixed canvas, not a responsive layout: the type sizes, the
 * collage offsets and the room the headline is allowed are all set against one
 * set of proportions, and a 20:9 phone stretches that into a column with a hole
 * in the middle while a tablet flattens it. It is also the shape the shared
 * image comes out as, so a card the user sends looks like the card they were
 * looking at when they tapped share.
 *
 * Fitted rather than filled — whichever of width and height runs out first is
 * the one that sets the size, and the rest is letterboxing.
 */
@Composable
internal fun StoryFrame(alignTop: Boolean = false, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = if (alignTop) Alignment.TopCenter else Alignment.Center) {
        val fitsByWidth = maxWidth / maxHeight < STORY_ASPECT
        Box(
            Modifier
                .then(if (fitsByWidth) Modifier.fillMaxWidth() else Modifier.fillMaxHeight())
                .aspectRatio(STORY_ASPECT),
        ) {
            content()
        }
    }
}

/**
 * The furniture that doesn't move between cards: the run of progress segments,
 * the two words saying what this is, and share and close.
 *
 * Drawn over the cards rather than inside each one so it stays put while the
 * cards change under it — a header that animated with its card would read as
 * eight headers rather than one.
 */
@Composable
private fun StoryChrome(
    label: String,
    count: Int,
    current: Int,
    progress: () -> Float,
    onClose: () -> Unit,
    onShare: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { index ->
                // Only the current segment reads the clock, so only it redraws per frame.
                if (index == current) {
                    Segment(fraction = progress(), modifier = Modifier.weight(1f))
                } else {
                    Segment(fraction = if (index < current) 1f else 0f, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (label.length == 4 && label.all { it.isDigit() }) {
                    "Replay ${label.takeLast(2)}"
                } else {
                    "Replay · $label"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W800,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = com.music.bitchord.ui.icons.PrismGlyphs.Share,
                contentDescription = stringResource(R.string.share_my_replay),
                tint = Color.White,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onShare).padding(6.dp),
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = com.music.bitchord.ui.icons.PrismGlyphs.Close,
                contentDescription = stringResource(R.string.close_replay),
                tint = Color.White,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onClose).padding(6.dp),
            )
        }
    }
}

@Composable
internal fun Segment(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(2.5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.28f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(2.5.dp)
                .background(Color.White),
        )
    }
}

// ── One card ────────────────────────────────────────────────────────────────

@Composable
private fun StoryPage(page: ReplayStoryPage, summary: ReplaySummary, accent: Color, confetti: List<Color>) {
    val context = LocalContext.current
    val headline = remember(page, summary, context) { summary.storyHeadline(context, page) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
            .padding(top = CHROME_HEIGHT + 6.dp, bottom = 20.dp),
    ) {
        when (page) {
            ReplayStoryPage.INTRO -> Intro(summary, headline, confetti)
            ReplayStoryPage.MINUTES -> Minutes(summary, headline, accent, confetti)
            ReplayStoryPage.SONGS -> Leaderboard(summary, headline, accent, confetti, page)
            ReplayStoryPage.ARTISTS -> Leaderboard(summary, headline, accent, confetti, page)
            ReplayStoryPage.ALBUMS -> Leaderboard(summary, headline, accent, confetti, page)
            ReplayStoryPage.GENRES -> Genres(summary, headline, accent, confetti)
            ReplayStoryPage.HABITS -> Habits(summary, headline, accent)
            ReplayStoryPage.SUMMARY -> Recap(summary, headline, accent)
        }
    }
}

// ── Type ────────────────────────────────────────────────────────────────────

private val SetupStyle = TextStyle(fontSize = 28.sp, lineHeight = 33.sp, letterSpacing = (-0.4).sp)
private val HugeType = TextStyle(fontWeight = FontWeight.W900, letterSpacing = (-2.2).sp, color = Color.White)
private val DetailStyle = TextStyle(fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.W600, color = Color.White)

private fun huge(size: TextUnit) = HugeType.copy(fontSize = size, lineHeight = size * 0.95f)

/** The small tracked label above a reveal, like a category on an award card. */
@Composable
private fun Kicker(text: String, accent: Color, start: Long) {
    val clock = LocalSlideClock.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.enter(clock, start, fromY = 16.dp, haptic = null),
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.W800, letterSpacing = 2.4.sp),
            color = Color.White.copy(alpha = 0.88f),
        )
    }
}

// ── The cards ───────────────────────────────────────────────────────────────

@Composable
private fun ColumnScope.Intro(summary: ReplaySummary, headline: List<HeadlineRun>, confetti: List<Color>) {
    val clock = LocalSlideClock.current
    val reveal = 900L
    KineticText(headline, start = 140, style = SetupStyle)
    Spacer(Modifier.weight(1f))
    Box(Modifier.fillMaxWidth().height(320.dp)) {
        Burst(at = reveal, colors = confetti, modifier = Modifier.matchParentSize(), count = 48, seed = 3)
        ArtworkCollage(summary)
    }
    Spacer(Modifier.weight(1f))
    Text(
        text = stringResource(R.string.replay_private_counting),
        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.W600),
        color = Color.White.copy(alpha = 0.55f),
        modifier = Modifier.enter(clock, reveal + 500),
    )
}

@Composable
private fun ColumnScope.Minutes(summary: ReplaySummary, headline: List<HeadlineRun>, accent: Color, confetti: List<Color>) {
    val clock = LocalSlideClock.current
    val context = LocalContext.current
    val minutes = summary.totalMs / 60_000
    val reveal = 420L
    val countFor = 1_900L
    val landed = reveal + countFor
    clock.beat(landed, Haptic.Slam)

    KineticText(
        listOf(HeadlineRun(stringResource(R.string.replay_minutes_start).trim(), bold = true)),
        start = 140,
        style = SetupStyle,
    )
    Spacer(Modifier.weight(0.7f))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        OrbitRings(start = reveal, color = accent, modifier = Modifier.matchParentSize().aspectRatio(1f))
        Burst(at = landed, colors = confetti, modifier = Modifier.matchParentSize())
        Column(Modifier.shake(clock, landed)) {
            val digits = grouped(minutes).length
            CountUp(
                target = minutes,
                start = reveal,
                duration = countFor,
                style = huge(
                    when {
                        digits > 6 -> 82.sp
                        digits > 4 -> 96.sp
                        else -> 112.sp
                    },
                ),
                modifier = Modifier
                    .enter(clock, reveal, duration = 320, fromY = 0.dp, fromScale = 0.6f)
                    .graphicsLayer {
                        // A punch as the figure lands.
                        val p = window(clock.elapsed(), landed, 380)
                        val s = 1f + 0.12f * sin(p * PI.toFloat())
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
                format = ::grouped,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = pluralStringResource(
                        R.plurals.replay_minutes_word,
                        minutes.toInt().coerceAtLeast(0),
                    ),
                    style = huge(40.sp),
                    color = accent,
                    modifier = Modifier.enter(clock, reveal + 300),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.replay_minutes_end).trim(),
                    style = huge(40.sp),
                    modifier = Modifier.enter(clock, reveal + 420),
                )
            }
        }
    }
    Spacer(Modifier.weight(1f))
    Text(
        // "That's 0 hours" is what an unconditional hours line says for the first
        // afternoon of listening, so under an hour the plays are the only figure.
        text = buildString {
            if (summary.hours >= 1) {
                append(context.getString(R.string.replay_hours_across, grouped(summary.hours)))
                append(", ")
            } else {
                append(context.getString(R.string.replay_across))
            }
            append(
                context.resources.getQuantityString(
                    R.plurals.replay_play_count,
                    summary.totalPlays,
                    grouped(summary.totalPlays.toLong()),
                ),
            )
            if (summary.peakHour != null) {
                append(", mostly around ")
                append(formatHour(context, summary.peakHour!!))
                append(".")
            } else {
                append(".")
            }
        },
        style = DetailStyle.copy(fontWeight = FontWeight.W500),
        color = Color.White.copy(alpha = 0.78f),
        modifier = Modifier.enter(clock, landed + 350),
    )
}

/**
 * A number one with its runners-up: the top cover is revealed like a winner,
 * then the rest of the top five cascades in underneath as the evidence.
 */
@Composable
private fun ColumnScope.Leaderboard(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    accent: Color,
    confetti: List<Color>,
    page: ReplayStoryPage,
) {
    val clock = LocalSlideClock.current
    val context = LocalContext.current
    val rows = remember(summary, page) {
        when (page) {
            ReplayStoryPage.ARTISTS -> summary.artistRows(STORY_ROWS)
            ReplayStoryPage.ALBUMS -> summary.albumRows(STORY_ROWS)
            else -> summary.songRows(STORY_ROWS)
        }
    }
    val lead = rows.firstOrNull() ?: return
    val circular = page == ReplayStoryPage.ARTISTS
    val shape = if (circular) CircleShape else com.music.bitchord.ui.appCorner(12)
    val reveal = 760L
    val kicker = stringResource(
        when (page) {
            ReplayStoryPage.ARTISTS -> R.string.top_artist
            ReplayStoryPage.ALBUMS -> R.string.top_album
            else -> R.string.top_song
        },
    )

    KineticText(headline, start = 120, style = SetupStyle)
    Spacer(Modifier.height(12.dp))
    Kicker(kicker, accent, start = 520)
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            OrbitRings(start = reveal, color = accent, modifier = Modifier.size(168.dp))
            Burst(at = reveal + 300, colors = confetti, modifier = Modifier.size(190.dp), seed = page.ordinal)
            Cover(
                url = lead.artworkUrl,
                fallbackText = lead.title,
                size = 112.dp,
                shape = shape,
                px = HEADER_ART_PX,
                elevated = true,
                modifier = Modifier
                    .breathe(clock, reveal + 800)
                    .slam(clock, reveal, from = 2.2f),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = lead.title,
                style = TextStyle(fontSize = 24.sp, lineHeight = 27.sp, fontWeight = FontWeight.W900, letterSpacing = (-0.8).sp),
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.enter(clock, reveal + 420, fromY = 24.dp),
            )
            lead.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = DetailStyle.copy(fontSize = 16.sp),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.enter(clock, reveal + 520, fromY = 20.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatListening(context, lead.ms) + " · " + context.resources.getQuantityString(
                    R.plurals.replay_play_count,
                    lead.plays,
                    grouped(lead.plays.toLong()),
                ),
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.W700),
                color = accent,
                modifier = Modifier.enter(clock, reveal + 640, fromY = 20.dp),
            )
        }
    }
    Spacer(Modifier.weight(1f))
    rows.drop(1).forEachIndexed { index, row ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .enter(
                    clock,
                    start = reveal + 820L + index * 170L,
                    duration = 560,
                    fromX = 120.dp,
                    fromY = 0.dp,
                    fromRotation = 2.5f,
                    haptic = Haptic.Tap,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.rank.toString(),
                style = huge(28.sp).copy(letterSpacing = (-1).sp),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.width(30.dp),
            )
            Cover(
                url = row.artworkUrl,
                fallbackText = row.title,
                size = 40.dp,
                shape = if (circular) CircleShape else com.music.bitchord.ui.appCorner(8),
                px = ROW_ART_PX,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = row.title,
                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.W800),
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatListening(context, row.ms),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.W700),
                color = Color.White.copy(alpha = 0.58f),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ColumnScope.Genres(summary: ReplaySummary, headline: List<HeadlineRun>, accent: Color, confetti: List<Color>) {
    val clock = LocalSlideClock.current
    val context = LocalContext.current
    val rows = remember(summary) { summary.genreRows(STORY_ROWS) }
    val lead = rows.firstOrNull() ?: return
    val reveal = 700L

    KineticText(headline, start = 120, style = SetupStyle)
    Spacer(Modifier.height(12.dp))
    Kicker(stringResource(R.string.top_genre), accent, start = 500)
    Spacer(Modifier.weight(0.5f))
    Box {
        Burst(at = reveal + 200, colors = confetti, modifier = Modifier.matchParentSize(), seed = 5)
        Column(Modifier.fillMaxWidth().clipToBounds().shake(clock, reveal)) {
            // A long name ("Bollywood", "Singer-Songwriter") shrinks to the width
            // of the card rather than running off its edge.
            BasicText(
                lead.title.replaceFirstChar { it.titlecase() },
                style = huge(64.sp).copy(lineHeight = 0.95.em, color = accent),
                maxLines = 2,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 30.sp, maxFontSize = 64.sp, stepSize = 1.sp),
                modifier = Modifier.slam(clock, reveal, from = 2.0f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatListening(context, lead.ms),
                style = DetailStyle.copy(fontSize = 20.sp),
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.enter(clock, reveal + 420),
            )
        }
    }
    Spacer(Modifier.height(18.dp))
    rows.drop(1).forEachIndexed { index, row ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .enter(
                    clock,
                    start = reveal + 650L + index * 160L,
                    duration = 560,
                    fromX = if (index % 2 == 0) (-160).dp else 160.dp,
                    fromY = 0.dp,
                    haptic = Haptic.Tap,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.rank.toString(),
                style = huge(26.sp).copy(letterSpacing = (-0.8).sp),
                color = accent,
                modifier = Modifier.width(32.dp),
            )
            Text(
                text = row.title.replaceFirstChar { it.titlecase() },
                style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.W800),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatListening(context, row.ms),
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.W700),
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
    Spacer(Modifier.weight(0.6f))
}

@Composable
private fun ColumnScope.Habits(summary: ReplaySummary, headline: List<HeadlineRun>, accent: Color) {
    val context = LocalContext.current
    val reveal = 620L
    KineticText(headline, start = 120, style = SetupStyle)
    Spacer(Modifier.weight(0.7f))
    if (summary.distinctAlbums > 0) {
        HabitStat(
            value = grouped(summary.distinctAlbums.toLong()),
            label = stringResource(R.string.different_albums),
            accent = accent,
            start = reveal,
            countTo = summary.distinctAlbums.toLong(),
        )
    }
    summary.busiestDay?.let {
        HabitStat(
            value = formatDay(context, it),
            label = stringResource(R.string.your_biggest_day, formatListening(context, summary.busiestDayMs)),
            accent = accent,
            start = reveal + 450L,
        )
    }
    summary.peakHour?.let {
        HabitStat(
            value = formatHour(context, it),
            label = stringResource(R.string.when_you_listen_the_most),
            accent = accent,
            start = reveal + 900L,
        )
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun HabitStat(
    value: String,
    label: String,
    accent: Color,
    start: Long,
    countTo: Long? = null,
) {
    val clock = LocalSlideClock.current
    Column(Modifier.padding(bottom = 20.dp)) {
        if (countTo != null) {
            CountUp(
                target = countTo,
                start = start,
                duration = 1_200,
                style = huge(54.sp),
                color = accent,
                modifier = Modifier.enter(clock, start, duration = 300, fromY = 0.dp, fromScale = 0.7f),
                format = ::grouped,
            )
        } else {
            Text(
                text = value,
                style = huge(54.sp),
                color = accent,
                modifier = Modifier.slam(clock, start, from = 1.8f),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = DetailStyle.copy(fontWeight = FontWeight.W500),
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.enter(clock, start + 180, fromY = 16.dp, haptic = null),
        )
    }
}

@Composable
private fun ColumnScope.Recap(summary: ReplaySummary, headline: List<HeadlineRun>, accent: Color) {
    val clock = LocalSlideClock.current
    KineticText(headline, start = 120, style = SetupStyle)

    val topSong = summary.songs.firstOrNull()
    val topArtist = summary.artists.firstOrNull()
    val topAlbum = summary.albums.firstOrNull()
    val topGenre = summary.genres.firstOrNull()
    val minutesLabel = stringResource(R.string.minutes)
    val topSongLabel = stringResource(R.string.top_song)
    val topArtistLabel = stringResource(R.string.top_artist)
    val topAlbumLabel = stringResource(R.string.top_album)
    val topGenreLabel = stringResource(R.string.top_genre)

    val rows = listOfNotNull(
        minutesLabel to formatMinutes(summary.totalMs),
        topSong?.let { topSongLabel to it.song.title },
        topArtist?.let { topArtistLabel to it.title },
        topAlbum?.let { topAlbumLabel to it.title },
        topGenre?.let { topGenreLabel to it.title },
    )

    Spacer(Modifier.weight(0.35f))
    rows.forEachIndexed { index, (label, value) ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .enter(
                    clock,
                    start = 560L + index * 160L,
                    duration = 560,
                    fromX = 110.dp,
                    fromY = 0.dp,
                    haptic = Haptic.Tap,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.W700),
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(92.dp),
            )
            Text(
                text = value,
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.W900, letterSpacing = (-0.4).sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(Modifier.weight(1f))
    Text(
        text = stringResource(R.string.tap_share_for_picture),
        style = DetailStyle.copy(fontWeight = FontWeight.W500),
        color = Color.White.copy(alpha = 0.62f),
        modifier = Modifier.enter(clock, 560L + rows.size * 160L + 300L),
    )
}

// ── Pieces ──────────────────────────────────────────────────────────────────

@Composable
internal fun Cover(
    url: String?,
    fallbackText: String,
    size: Dp,
    shape: Shape,
    px: Int,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
) {
    val base = modifier
        .size(size)
        .let { if (elevated) it.shadow(18.dp, shape, clip = false) else it }
        .clip(shape)
    when {
        url != null -> AsyncImage(
            model = url.artworkAt(px),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )
        fallbackText.isNotBlank() -> Box(base) { InitialTile(fallbackText, size, shape) }
        else -> Box(base.background(Color.White.copy(alpha = 0.10f)))
    }
}

/**
 * The scatter of covers and faces the opening cards are built around.
 *
 * Deliberately hand-placed rather than laid out. A grid of the top six looks
 * like a search result; the point of this is to look like a pile of records
 * someone has been through, which needs overlap, rotation and inconsistent
 * sizes — none of which any layout the framework offers will produce, and all of
 * which are stable here because the offsets are fractions of the box rather than
 * pixel positions.
 *
 * Each piece drops into place one after the other with a little overshoot, then
 * drifts slowly for as long as the card is up, so the opening card is never
 * quite still.
 *
 * Artists come back as circles and releases as squares, which is the same
 * distinction every music app makes and the only label these need.
 */
@Composable
private fun ArtworkCollage(summary: ReplaySummary, modifier: Modifier = Modifier) {
    val clock = LocalSlideClock.current
    val covers = remember(summary) {
        summary.songs.mapNotNull { it.song.thumbnailUrl }.distinct().take(3)
    }
    val faces = remember(summary) {
        summary.artists.mapNotNull { it.artworkUrl }.distinct()
            .filterNot { it in covers }
            .take(3)
    }
    if (covers.isEmpty() && faces.isEmpty()) return

    BoxWithConstraints(modifier.fillMaxWidth().height(300.dp)) {
        val w = maxWidth
        val h = maxHeight
        // Top-left corner as a fraction of the box, then the size and the tilt.
        // Every anchor is chosen so `fraction * width + size` lands inside the
        // box on the narrowest frame this is drawn in — a piece cropped by the
        // edge reads as a layout that overflowed, not as a pile.
        val squares = listOf(
            Triple(0.24f to 0.28f, 176.dp, -4f),
            Triple(0.04f to 0.08f, 92.dp, -10f),
            Triple(0.63f to 0.03f, 78.dp, 8f),
        )
        val circles = listOf(
            Triple(0.02f to 0.64f, 64.dp, 0f),
            Triple(0.73f to 0.36f, 82.dp, 0f),
            Triple(0.45f to 0.76f, 70.dp, 0f),
        )
        covers.forEachIndexed { index, url ->
            val (position, size, angle) = squares[index]
            val start = 420L + index * 190L
            if (index == 0) clock.beat(start + 320L, Haptic.Tap)
            Cover(
                url = url,
                fallbackText = "",
                size = size,
                shape = com.music.bitchord.ui.appCorner(6),
                px = CARD_ART_PX,
                modifier = Modifier
                    .offset(x = w * position.first, y = h * position.second)
                    .rotate(angle)
                    .enter(
                        clock,
                        start = start,
                        duration = 760,
                        fromY = 90.dp,
                        fromScale = 0.35f,
                        fromRotation = angle * 2.2f,
                        haptic = null,
                    )
                    .drift(clock, phase = index * 1.9f, amount = if (index == 0) 7.dp else 10.dp, periodMs = if (index == 0) 4_200f else 3_400f),
                elevated = true,
            )
        }
        faces.forEachIndexed { index, url ->
            val (position, size, _) = circles[index]
            val start = 720L + index * 190L
            Cover(
                url = url,
                fallbackText = "",
                size = size,
                shape = CircleShape,
                px = CARD_ART_PX,
                modifier = Modifier
                    .offset(x = w * position.first, y = h * position.second)
                    .enter(
                        clock,
                        start = start,
                        duration = 760,
                        fromY = 70.dp,
                        fromScale = 0.35f,
                        haptic = null,
                    )
                    .drift(clock, phase = 1.3f + index * 2.1f, amount = 9.dp, periodMs = 3_800f),
                elevated = true,
            )
        }
    }
}

/** A slow float, so a piece on a card is never quite still. Read in a layer, so it costs no composition. */
private fun Modifier.drift(clock: SlideClock, phase: Float, amount: Dp = 8.dp, periodMs: Float = 3_600f): Modifier =
    this.graphicsLayer {
        if (clock.reduceMotion) return@graphicsLayer
        val after = clock.elapsed()
        if (after < 400f) return@graphicsLayer
        translationY = sin(after / periodMs * 2f * PI.toFloat() + phase) * amount.toPx()
        rotationZ = sin(after / periodMs * PI.toFloat() + phase) * 1.2f
    }

/** Confetti colours from the card's own mesh, lifted so they read against the dark backdrop. */
private fun confettiOf(palette: MeshPalette): List<Color> {
    val hsl = FloatArray(3)
    return palette.colors.map { color ->
        ColorUtils.colorToHSL(color.toArgb(), hsl)
        hsl[1] = hsl[1].coerceAtLeast(0.6f)
        hsl[2] = 0.68f
        Color(ColorUtils.HSLToColor(hsl))
    } + Color.White
}

/** [this] with every colour turned [degrees] around the wheel, tone untouched. */
internal fun MeshPalette.rotated(degrees: Float): MeshPalette {
    if (degrees == 0f) return this
    return MeshPalette(
        colors.map { color ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(color.toArgb(), hsl)
            hsl[0] = (hsl[0] + degrees) % 360f
            Color(ColorUtils.HSLToColor(hsl))
        },
    )
}

/**
 * How much room [StoryChrome] takes above a card's content — the cross, the
 * segments and the two words, measured rather than guessed at because the
 * chrome is drawn over the cards and cannot push anything down.
 */
internal val CHROME_HEIGHT = 64.dp

/** How far down a chart a card goes. */
private const val STORY_ROWS = 5

/**
 * The shape of a story card, everywhere. See [StoryFrame] for why it is fixed
 * rather than following the screen.
 */
private const val STORY_ASPECT = 9f / 16f

/** How long a card holds before moving on, unless a finger is on the screen. */
private const val PAGE_MILLIS = 15_000f

/** The share of the width that means "back" — the left edge, as everywhere else. */
internal const val BACK_ZONE = 0.32f

/** How far a horizontal drag has to go before it turns the card. */
private const val SWIPE_PX = 120f
