package com.music.bitchord.ui.components

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.Dp

import androidx.compose.runtime.compositionLocalOf

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * What a sideways shelf is wrapped in, on top of the row itself.
 *
 * Nothing on the phone, where a finger drags the row. A window's mouse can't
 * swipe sideways, so the desktop wraps each row in the arrows it pages with,
 * the drag that pulls it, and the horizontal wheel.
 */
interface ShelfRowChrome {
    @Composable
    fun Wrap(state: LazyListState, row: @Composable () -> Unit)
}

private object NoShelfRowChrome : ShelfRowChrome {
    @Composable
    override fun Wrap(state: LazyListState, row: @Composable () -> Unit) = row()
}

val LocalShelfRowChrome = staticCompositionLocalOf<ShelfRowChrome> { NoShelfRowChrome }

/** A sideways-scrolling shelf, in whatever the platform wraps one in — see [ShelfRowChrome].
 *
 * Snaps to each cell rather than stopping mid-card: a fling always settles with
 * a column aligned to the leading edge instead of leaving items cut in half.
 */
@OptIn(ExperimentalFoundationApi::class)
/** A swipe glides with the finger's own speed, then settles on a card quickly. */
@Composable
private fun rememberShelfFling(state: LazyListState): FlingBehavior {
    val decay = androidx.compose.animation.rememberSplineBasedDecay<Float>()
    return androidx.compose.runtime.remember(state, decay) {
        androidx.compose.foundation.gestures.snapping.snapFlingBehavior(
            snapLayoutInfoProvider = androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider(
                state, androidx.compose.foundation.gestures.snapping.SnapPosition.Start,
            ),
            decayAnimationSpec = decay,
            snapAnimationSpec = androidx.compose.animation.core.spring(stiffness = 650f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShelfRow(
    contentPadding: PaddingValues,
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    flingBehavior: FlingBehavior = rememberShelfFling(state),
    content: LazyListScope.() -> Unit,
) {
    // Audiomix: cards are sized so a whole number of them fits between the
    // margins, and the snap lines one up with the left margin, so no card is
    // ever left cut off at the right edge. See [fittedWidth].
    androidx.compose.foundation.layout.BoxWithConstraints {
        val dir = androidx.compose.ui.platform.LocalLayoutDirection.current
        val endPad = contentPadding.calculateEndPadding(dir)
        // A gap narrower than the right margin leaves a sliver of the next card
        // showing at the edge; as wide as the margin, it sits fully off screen.
        val gap = if (horizontalArrangement.spacing < endPad) endPad else horizontalArrangement.spacing
        val arrangement = if (gap == horizontalArrangement.spacing) horizontalArrangement else Arrangement.spacedBy(gap)
        val fit = if (maxWidth == Dp.Infinity) null else ShelfFit(
            inner = maxWidth - contentPadding.calculateStartPadding(dir) - endPad,
            spacing = gap,
        )
        CompositionLocalProvider(LocalShelfFit provides fit) {
            LocalShelfRowChrome.current.Wrap(state) {
                LazyRow(
                    modifier = modifier,
                    state = state,
                    contentPadding = contentPadding,
                    horizontalArrangement = arrangement,
                    flingBehavior = flingBehavior,
                    content = content,
                )
            }
        }
    }
}

/** Audiomix: the room a shelf's cards share, for [fittedWidth]. */
class ShelfFit(val inner: Dp, val spacing: Dp) {
    // Audiomix: cards always come two whole ones across a phone (more on a tablet).
    fun width(target: Dp): Dp = minOf(fitWidth(inner, target, spacing), (inner - spacing) / 2)
}

val LocalShelfFit = compositionLocalOf<ShelfFit?> { null }

/**
 * The card width nearest [target] that lets a whole number of cards fill the
 * row exactly, so none is cut at the edge. [target] itself outside a shelf.
 */
@Composable
fun fittedWidth(target: Dp): Dp = LocalShelfFit.current?.width(target) ?: target

/** How wide each of a whole number of cards near [target] must be to fill [inner] exactly. */
fun fitWidth(inner: Dp, target: Dp, spacing: Dp): Dp {
    if (inner <= 0.dp) return target
    val n = kotlin.math.max(1, kotlin.math.round((inner + spacing) / (target + spacing)).toInt())
    return (inner - spacing * (n - 1)) / n
}
