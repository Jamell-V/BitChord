package com.music.bitchord.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.drawBehind
import com.music.bitchord.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.playback.MusicOnlyPlayback
import com.music.bitchord.ui.player.PlayerDock
import com.music.bitchord.ui.player.PlayerSkipGlyph
import com.music.bitchord.ui.player.PlayerSkipMotion
import com.music.bitchord.ui.player.rememberPlayerSkipMotion
import com.music.bitchord.ui.player.PlayerPlayPauseGlyph
import com.music.bitchord.ui.player.rememberPlayerPlayPauseMotion
import com.music.bitchord.ui.player.AndroidMusicVideo
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.animateDpAsState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The transport buttons' touch target. Material's default 48dp is what a bar
 * this slim is really made of, so it sets the height on its own.
 */
private val GLYPH_SLOT = 40.dp

/**
 * The play and skip glyphs themselves.
 *
 * Deliberately grown inside [GLYPH_SLOT] rather than by growing the slot: the
 * slot is level with the 40dp artwork opposite it, and it is the taller of the
 * two that sets the row's height — so a bigger slot would make the whole bar
 * taller, which is not what a bigger glyph is being asked for. At 32 there is
 * still 4dp of clearance to the slot's edge on every side.
 */
private val GLYPH_SIZE = 26.dp

/** The spinner that stands in for the play glyph, kept in proportion to it. */
private val SPINNER_SIZE = 22.dp

/**
 * The gap between the two transport controls.
 *
 * Material asks for at least 8dp between adjacent touch targets, and these had
 * none: two [GLYPH_SLOT] boxes sharing an edge, so the boundary between "pause"
 * and "skip" was a line with nothing either side of it. What space there looked
 * to be was only the margin each glyph keeps inside its own slot, and a thumb
 * lands on a target's edge far more often than it lands on a glyph's.
 *
 * Taken from the title's width rather than the bar's height, so nothing above
 * or below it moves.
 */
private val TRANSPORT_GAP = 8.dp

/**
 * Vertical padding, which with the 40dp artwork sets the bar's height at 56dp
 * and so its pill radius at 28.
 */
private val ROW_PADDING_VERTICAL = 8.dp

/**
 * Horizontal padding, deliberately larger than the vertical.
 *
 * A pill's ends are semicircles, so the edge nearest the artwork is not the
 * one beside it but the one curving away above and below it. At the artwork's
 * top corner that edge has already come 8.4dp in from the left — level with
 * where square corners would have put the whole side. Padding the ends by the
 * vertical figure would leave the artwork touching the curve; 12 clears it
 * with room, and reads as centred rather than jammed into the round.
 */
private val ROW_PADDING_HORIZONTAL = 12.dp

/**
 * The artwork's corner, on the 8dp every other thumbnail in the app carries.
 *
 * It used to be 7, picked so the bar's corner could sit concentric with it.
 * A pill has no corner to be concentric with — its radius is whatever half the
 * height happens to be — so that constraint is gone and the artwork can go
 * back to matching [SongRow].
 */
private val ART_CORNER = 8.dp

/** Distance that makes a horizontal drag an intentional track change. */
private val TRACK_SWIPE_THRESHOLD = 72.dp

/**
 * How much further a drag may go sideways than up and still be a pull. A
 * thumb swiping up from the bottom of the screen travels on an arc, and judged
 * level, 1:1, a good share of real pulls came out sideways — too short to skip
 * a track, so they did nothing at all. Steeper than about 34 degrees above
 * level is a pull.
 */
private const val PULL_BIAS = 1.5f

/**
 * The finger distance over which the bar's own rise slows to about half its
 * starting rate. It is the player that follows the finger; the bar gives a
 * little and then less, so the pull visibly takes hold of something before
 * the player has come up over it.
 */
private val PULL_LIFT_EASE = 72.dp

/** The bar's rise per pixel of finger as a pull starts. */
private const val PULL_LIFT_RATE = 0.5f

/**
 * How far the bar rises for [pulled] pixels of finger: [PULL_LIFT_RATE] of the
 * finger to begin with, slowing the further it goes — a rubber band with no
 * end to it, so the bar keeps creeping up for as long as the finger does
 * rather than meeting a ceiling. Its rate is RATE / sqrt(1 + pulled / ease).
 */
private fun pullLift(pulled: Float, ease: Float): Float =
    if (pulled <= 0f || ease <= 0f) {
        0f
    } else {
        PULL_LIFT_RATE * 2f * ease * (sqrt(1f + pulled / ease) - 1f)
    }

/**
 * Pulling the mini player up into the full player, the way the full player is
 * pulled back down into it: the player follows the finger the whole way, and
 * on release carries on to whichever end the gesture meant — open for a flick
 * upwards or for most of the way up, closed for anything less.
 *
 * Implemented by the host, which owns the player's sheet.
 */
interface MiniPlayerPull {
    /** The finger moved this far, in pixels — negative is upwards. */
    fun drag(delta: Float)

    /** The finger lifted, moving this fast in pixels a second. */
    fun release(velocity: Float)
}

/**
 * Both of the bar's drags, for both mini-player materials: sideways through
 * the queue — a left swipe advances, a right one goes back, matching the full
 * player's artwork — and up into the player through [pull].
 *
 * One detector rather than one per axis, so a gesture is decided once, by the
 * way it is heading as it passes the touch slop. Two detectors raced each
 * other to their own axis's slop, and the sideways one was asked first — see
 * [PULL_BIAS] for what that did to pulls. The tap to expand is left to the
 * clickable, and is cancelled by this consuming the drag, as it was before.
 *
 * Under a pull the bar itself rises with it, less and less ([pullLift]), so this goes
 * where the bar's own transforms start: the finger is read outside that lift,
 * so a rising bar doesn't take distance off the finger it is following.
 *
 * Track swipes wait until the finger lifts, so one long gesture never skips
 * more than one item.
 */
@Composable
internal fun Modifier.miniPlayerGestures(
    pull: MiniPlayerPull?,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    /** Listening in a party whose host holds the controls. Swipes say so instead of skipping. */
    locked: Boolean = false,
    onBlocked: () -> Unit = {},
    /** The sideways give, when the card around the bar draws it so the navigation moves too. */
    sideways: androidx.compose.runtime.MutableFloatState? = null,
): Modifier {
    // Playback state updates can recompose the bar while a finger is down.
    // Keep the gesture coroutine alive through those updates while still
    // dispatching to the latest controller callbacks when the drag finishes.
    val currentPull by rememberUpdatedState(pull)
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentLocked by rememberUpdatedState(locked)
    val currentOnBlocked by rememberUpdatedState(onBlocked)
    val scope = rememberCoroutineScope()
    // Read at draw only, in the layer below: a pull moves the bar without
    // recomposing it.
    val lift = remember { mutableFloatStateOf(0f) }
    // Sideways the bar gives a little with the finger, then wobbles back as the song changes.
    val shift = sideways ?: remember { mutableFloatStateOf(0f) }
    val settle = remember { arrayOfNulls<Job>(1) }
    return pointerInput(Unit) {
        val trackThreshold = TRACK_SWIPE_THRESHOLD.toPx()
        val liftEase = PULL_LIFT_EASE.toPx()
        val maxVelocity = viewConfiguration.maximumFlingVelocity
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val pointer = down.id
            // Up to the slop: which way this is heading, or nothing at all.
            var start: PointerInputChange? = null
            var vertical = false
            while (start == null) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer }
                    ?: return@awaitEachGesture
                // Lifted inside the slop is a tap, and the tap is the clickable's.
                if (!change.pressed || change.isConsumed) return@awaitEachGesture
                val moved = change.position - down.position
                if (moved.getDistance() < viewConfiguration.touchSlop) continue
                vertical = moved.y < 0f && abs(moved.x) < -moved.y * PULL_BIAS
                // Downwards has nothing to do on the bar, and nor has a pull
                // with no player to pull: left as they always were, a drag that
                // ends inside the bar still counts as its tap.
                if (!vertical && abs(moved.x) < abs(moved.y)) return@awaitEachGesture
                if (vertical && currentPull == null) return@awaitEachGesture
                change.consume()
                start = change
            }
            val slopped = start ?: return@awaitEachGesture

            if (!vertical) {
                var dragged = slopped.position.x - down.position.x
                // Read before consuming: a consumed change reports no movement.
                val finished = drag(pointer) { change ->
                    dragged += change.positionChange().x
                    change.consume()
                    shift.floatValue = dragged * 0.3f
                }
                settle[0]?.cancel()
                settle[0] = scope.launch {
                    animate(
                        initialValue = shift.floatValue,
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessMedium),
                    ) { value, _ -> shift.floatValue = value }
                }
                if (!finished) return@awaitEachGesture
                val crossed = dragged <= -trackThreshold || dragged >= trackThreshold
                when {
                    currentLocked -> if (crossed) currentOnBlocked()
                    dragged <= -trackThreshold -> currentOnNext()
                    dragged >= trackThreshold -> currentOnPrevious()
                }
                return@awaitEachGesture
            }

            val target = currentPull ?: return@awaitEachGesture
            settle[0]?.cancel()
            val tracker = VelocityTracker()
            tracker.addPointerInputChange(down)
            tracker.addPointerInputChange(slopped)
            // The player gets all of it from the touch down, slop included, so
            // it starts out level with the finger. The bar starts from here,
            // from nothing: lifted by the slop as well, it jumped a few pixels
            // in one frame before it began to follow.
            target.drag(slopped.position.y - down.position.y)
            var pulled = 0f
            val finished = drag(pointer) { change ->
                val delta = change.positionChange().y
                change.consume()
                tracker.addPointerInputChange(change)
                pulled -= delta
                target.drag(delta)
                lift.floatValue = pullLift(pulled, liftEase)
            }
            target.release(
                if (finished) tracker.calculateVelocity().y.coerceIn(-maxVelocity, maxVelocity) else 0f,
            )
            // Let go, the bar springs home: under the player on its way up, or
            // in full view if the pull fell short and the player went back.
            val from = lift.floatValue
            settle[0] = scope.launch {
                animate(
                    initialValue = from,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) { value, _ -> lift.floatValue = value }
            }
        }
    }.graphicsLayer {
        translationY = -lift.floatValue
        if (sideways == null) translationX = shift.floatValue
    }
}

/**
 * The mini player's cover as one end of the player opening and closing — see
 * [PlayerDock]. Shared by both mini-player materials.
 *
 * Reports where it is on being placed, and nothing more: the coordinates are
 * the same object for as long as the cover is on screen, and the player turns
 * them into a position only on the frames it is actually flying to them, so a
 * bar folding and unfolding on every scroll pays nothing for this.
 *
 * Stands aside while the player's own artwork is on its way to or from here.
 * Read at draw, off the sheet's offset — a layer property per frame of the
 * sheet's travel, never a recomposition of the bar.
 */
@Composable
internal fun Modifier.playerDockArt(dock: PlayerDock?, corner: Dp): Modifier {
    if (dock == null) return this
    val placed = remember { arrayOfNulls<LayoutCoordinates>(1) }
    DisposableEffect(dock) {
        onDispose { placed[0]?.let(dock::releaseMiniArt) }
    }
    return this
        .onPlaced { coordinates ->
            placed[0] = coordinates
            dock.reportMiniArt(coordinates, corner)
        }
        .graphicsLayer { alpha = if (dock.coversMiniArt) 0f else 1f }
}

/** The mini player's cover for a music video: 16:9 at the cover's 40dp height. */
private val VIDEO_ART_WIDTH = 71.dp

/** Frosted mini player that rides just above the floating tab bar. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    hazeState: HazeState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    /** @see com.music.bitchord.data.listentogether.ListenTogether.State.controlsLocked */
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    /** Where the player's artwork lands when it closes into this bar. */
    dock: PlayerDock? = null,
    /** Dragging the bar up into the player. */
    pull: MiniPlayerPull? = null,
    /** False while the expanded player covers this bar. */
    animationsActive: Boolean = true,
    modifier: Modifier = Modifier,
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)? = null,
    /** 0..1 along the song, for the progress line. */
    progress: () -> Float = { 0f },
    /** 0 with the tab bar in place, 1 once it has slid away. */
    away: () -> Float = { 0f },
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val nextMotion = rememberPlayerSkipMotion(active = animationsActive, reduceMotion = reduceAnimation)
    val playPauseMotion = rememberPlayerPlayPauseMotion(
        isPlaying = isPlaying,
        active = animationsActive && !isLoading,
        reduceMotion = reduceAnimation,
    )
    // percent rather than a dp figure, so the corner stays exactly half the
    // height if the row's contents ever change it — which is what keeps a pill
    // a pill instead of a rounded rectangle. Same idiom as [FloatingBottomBar]
    // directly below it, so the two shapes are the same family.
    // Audiomix: the Spotify look turns the pill into a rounded card tinted with the cover's colour.
    val spotifyLook by com.music.bitchord.ui.Customize.appLook.collectAsStateWithLifecycle()
    val spotify = spotifyLook == 1 || spotifyLook == 3 || spotifyLook == 4
    val coverTint = com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors.firstOrNull() ?: Color(0xFF3A3F4F)
    val navStyle by com.music.bitchord.ui.Customize.navStyle.collectAsStateWithLifecycle()
    // Audiomix: the mini player wears the same look as the navigation bar.
    val navLook = miniNavLook(navStyle, MaterialTheme.colorScheme.surface)
    val merged by com.music.bitchord.ui.Customize.navMerge.collectAsStateWithLifecycle()
    // Audiomix: a chosen Home design brings its own mini player: card, glass, pill, line or a floating circle.
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    val dm = if (design != null && merged != 1) (if (design.mini == 5) 3 else design.mini) else -1
    val dpal = design?.palette
    val miniPad by com.music.bitchord.ui.Customize.miniHeight.collectAsStateWithLifecycle()
    val miniBarPick = com.music.bitchord.ui.Customize.miniBar.collectAsStateWithLifecycle().value
    val miniProgress = com.music.bitchord.ui.Customize.miniFromYear(com.music.bitchord.ui.Customize.yearProgress.collectAsStateWithLifecycle().value)
    androidx.compose.runtime.DisposableEffect(Unit) {
        DockState.miniShown.value = true
        onDispose { DockState.miniShown.value = false }
    }
    androidx.compose.runtime.LaunchedEffect(song.thumbnailUrl) { DockState.cover.value = song.thumbnailUrl }
    val awayNow by remember { androidx.compose.runtime.derivedStateOf { away() } }
    androidx.compose.runtime.SideEffect { DockState.merged = false }
    val inkScheme = if (dm == 2 && dpal != null) {
        MaterialTheme.colorScheme.copy(onBackground = dpal.page, onSurface = dpal.page, onSurfaceVariant = dpal.page.copy(alpha = 0.7f))
    } else if (dm >= 0) {
        MaterialTheme.colorScheme
    } else if (navLook?.light == true) {
        val dark = Color(0xFF14161A)
        MaterialTheme.colorScheme.copy(onBackground = dark, onSurface = dark, onSurfaceVariant = dark.copy(alpha = 0.6f))
    } else {
        MaterialTheme.colorScheme
    }
    val shape = when {
        dm == 0 -> com.music.bitchord.ui.appCorner(22)
        dm == 1 -> com.music.bitchord.ui.appCorner(24)
        dm == 2 || dm == 4 -> RoundedCornerShape(percent = 50)
        dm == 3 -> RoundedCornerShape(0.dp)
        // Audiomix: no shape of its own: it is the top of the bar below.
        else -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    }
    Box(
        modifier = modifier
            .then(if (dm >= 0) Modifier.dockTint() else Modifier)
            .padding(horizontal = if (dm == 2) 40.dp else if (dm == 3 || dm < 0) 0.dp else NAV_BAR_GUTTER)
            // Ahead of the surface, so a pull lifts the whole of it, frost and all.
            .miniPlayerGestures(
                pull = pull,
                onNext = {
                    haptics.play(Haptic.SkipNext)
                    onNext()
                },
                onPrevious = {
                    haptics.play(Haptic.SkipPrevious)
                    onPrevious()
                },
                locked = controlsLocked,
                onBlocked = onBlockedControl, sideways = com.music.bitchord.ui.components.LocalCardShift.current)
            .then(
                if (dm == 4) {
                    Modifier.fillMaxWidth().wrapContentWidth(Alignment.End).size(62.dp)
                        .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                } else if (dm == 0 || dm == 1 || dm == 2) {
                    Modifier.shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f))
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (dm >= 0 && dpal != null) {
                    Modifier.background(
                        when (dm) {
                            1 -> if (dpal.dark) Color.White.copy(alpha = 0.09f).compositeOver(dpal.page) else Color.White.copy(alpha = 0.72f).compositeOver(dpal.page)
                            2 -> dpal.fg
                            3 -> dpal.page
                            4 -> dpal.card
                            else -> dpal.card
                        },
                    )
                } else {
                    Modifier
                },
            )
            // Audiomix: the page's own background, so the player and the bar read as one.
            .then(
                if (dm < 0) {
                    val shade = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.055f)
                    // No line: the top curves down at both sides, shaded softly into the bar below.
                    Modifier.barFloor(0.dp)
                        .drawBehind { drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(shade, Color.Transparent))) }
                        .padding(top = 2.dp, start = 12.dp, end = 12.dp)
                } else {
                    Modifier
                },
            )
            .then(
                if (dm == 1) {
                    Modifier.border(1.dp, Color.White.copy(alpha = if (dpal?.dark == true) 0.12f else 0.9f), shape)
                } else if (dm == 3 && dpal != null) {
                    Modifier.border(0.5.dp, dpal.fg.copy(alpha = 0.08f), shape)
                } else {
                    Modifier
                },
            )
            // Deliberately silent: the whole bar is the target, so it catches
            // stray taps meant for the page behind it, and the sheet rising is
            // its own confirmation. The glyphs on it still buzz.
            // No press shade or shrink: the dark square it left behind showed before the player rose.
            .clickable(interactionSource = null, indication = null, onClick = onExpand),
    ) {
        if (dm == 4) {
            // The floating circle: just the cover, with the play state on it.
            MiniPlayerArtwork(song, autoMixArtwork)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(if (isPlaying) com.music.bitchord.ui.icons.PrismGlyphs.Pause else com.music.bitchord.ui.icons.PrismGlyphs.Play, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            return@Box
        }
        MaterialTheme(colorScheme = inkScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        // Audiomix: while lyrics run, the cover, buttons and progress line step aside for them.
        androidx.compose.runtime.SideEffect {
            MiniLyrics.progress = progress
            MiniLyrics.playing = isPlaying && !isLoading
            MiniLyrics.song = song
            MiniLyrics.open = onExpand
            com.music.bitchord.ui.screens.HomeSlots.lyrics = HomeLyrics
        }
        val ink = MaterialTheme.colorScheme.onBackground
        // Audiomix: the name on top; below it the progress wave with the buttons on its line.
        val twoRows = dm < 0
        val title: @Composable (Modifier) -> Unit = { m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(song.title, color = ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = ink.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val buttons: @Composable () -> Unit = {
            if (isLoading) {
                Box(Modifier.size(GLYPH_SLOT), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onBackground,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(SPINNER_SIZE),
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        haptics.play(if (isPlaying) Haptic.Pause else Haptic.Resume)
                        playPauseMotion.onTap()
                        onPlayPause()
                    },
                    modifier = Modifier.size(GLYPH_SLOT),
                ) {
                    PlayerPlayPauseGlyph(
                        motion = playPauseMotion,
                        play = com.music.bitchord.ui.icons.PrismGlyphs.Play,
                        pause = com.music.bitchord.ui.icons.PrismGlyphs.Pause,
                        playPainter = rememberVectorPainter(com.music.bitchord.ui.icons.PrismGlyphs.Play),
                        pausePainter = rememberVectorPainter(com.music.bitchord.ui.icons.PrismGlyphs.Pause),
                        contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(GLYPH_SIZE),
                    )
                }
            }
            Spacer(Modifier.width(TRANSPORT_GAP))
            // Faded and inert rather than removed while the host holds the
            // controls, so the bar keeps its shape — see [controlsLocked].
            IconButton(
                onClick = {
                    haptics.play(Haptic.SkipNext)
                    nextMotion.onTap()
                    onNext()
                },
                enabled = !controlsLocked,
                modifier = Modifier.size(GLYPH_SLOT),
            ) {
                MiniPlayerNextGlyph(
                    motion = nextMotion,
                    tint = MaterialTheme.colorScheme.onBackground
                        .copy(alpha = if (controlsLocked) 0.3f else 1f),
                )
            }
        }
        val art: @Composable () -> Unit = {
            // A music video plays here at its own 16:9, as the web player's
            // mini player does, rather than cropped into the square cover.
            val showsPicture = song.isVideo && MusicOnlyPlayback.showsPicture(song.videoId)
            val artWidth by animateDpAsState(
                targetValue = if (showsPicture && !VideoThumbnails.square) VIDEO_ART_WIDTH else 30.dp,
                label = "miniArtWidth",
            )
            Box(
                modifier = Modifier
                    .size(width = artWidth, height = 30.dp)
                    .playerDockArt(dock, ART_CORNER)
                    .clip(RoundedCornerShape(percent = 50))
                    .thumbnailBorder(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                MiniPlayerArtwork(song, autoMixArtwork)
                // A music video keeps playing in the cover's place, cropped to
                // it, as the web player's mini player does — the full player,
                // when it is up, takes the picture over.
                if (showsPicture) {
                    AndroidMusicVideo(
                        videoId = song.videoId,
                        fit = false,
                        onRenderedChanged = {},
                        modifier = Modifier.fillMaxSize(),
                        priority = 0,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }
        if (twoRows) {
            // Only the wave and the buttons; the wave ends about over "Your Library".
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).height(40.dp).padding(horizontal = ROW_PADDING_HORIZONTAL),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WavyProgress(MiniLyrics.playing, MiniLyrics.progress, Modifier.weight(0.7f).padding(start = 22.dp).height(10.dp))
                Row(Modifier.weight(0.3f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { buttons() }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().height(46.dp).padding(horizontal = ROW_PADDING_HORIZONTAL),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                art()
                title(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) { buttons() }
            }
        }
        }
    }
}

@Composable
internal fun MiniPlayerArtwork(song: Song, autoMixArtwork: (@Composable (String?, Modifier) -> Unit)?) {
    val model = rememberRemoteArtworkUrl(song)?.artworkAt(ROW_ART_PX)
    val modifier = Modifier.fillMaxSize()
    if (autoMixArtwork != null) {
        autoMixArtwork(model, modifier)
    } else {
        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}

/**
 * The full player's skip-forward glyph, at the mini player's scale.
 *
 * Sized against the play glyph beside it the way the full player sizes it
 * against its own play button — about half as wide again and two thirds as
 * tall — and squashed by the same 0.85, so the two players' next buttons
 * read as one glyph at two sizes. Shared with the glass bar's docked player.
 */
@Composable
internal fun MiniPlayerNextGlyph(tint: Color, motion: PlayerSkipMotion) {
    PlayerSkipGlyph(
        motion = motion,
        contentDescription = stringResource(R.string.widget_next),
        tint = tint,
        modifier = Modifier
            .size(NEXT_GLYPH_SIZE)
            .graphicsLayer { scaleY = 0.85f },
    )
}

private val NEXT_GLYPH_SIZE = 21.dp
