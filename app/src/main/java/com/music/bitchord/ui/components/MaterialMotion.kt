package com.music.bitchord.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

/** Material's "fade through": the old page leaves quickly, the new one grows softly into place. */
internal fun materialThrough(): ContentTransform =
    (fadeIn(tween(160, delayMillis = 30)) + scaleIn(tween(160, delayMillis = 30), initialScale = 0.97f))
        .togetherWith(fadeOut(tween(60)))

/** Prism's page slide (GPL-3.0-or-later): in from the side, the page under it drifting a quarter as far. */
internal fun prismSlide(forward: Boolean): ContentTransform {
    val ms = 300
    // Quick off the mark and a long soft landing.
    val soft = androidx.compose.animation.core.CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    return if (forward) {
        (slideInHorizontally(tween(ms, easing = soft)) { it } + fadeIn(tween(ms / 2)))
            .togetherWith(slideOutHorizontally(tween(ms, easing = soft)) { -it / 4 } + fadeOut(tween(ms)))
    } else {
        (slideInHorizontally(tween(ms, easing = soft)) { -it / 4 } + fadeIn(tween(ms)))
            .togetherWith(slideOutHorizontally(tween(ms, easing = soft)) { it } + fadeOut(tween(ms / 2, delayMillis = ms / 2)))
    }
}
