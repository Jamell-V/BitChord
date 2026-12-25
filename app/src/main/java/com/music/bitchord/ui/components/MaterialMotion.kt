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
    (fadeIn(tween(210, delayMillis = 60)) + scaleIn(tween(210, delayMillis = 60), initialScale = 0.96f))
        .togetherWith(fadeOut(tween(90)))

/** Prism's page slide (GPL-3.0-or-later): in from the side, the page under it drifting a quarter as far. */
internal fun prismSlide(forward: Boolean): ContentTransform {
    val ms = 360
    return if (forward) {
        (slideInHorizontally(tween(ms)) { it } + fadeIn(tween(ms / 2)))
            .togetherWith(slideOutHorizontally(tween(ms)) { -it / 4 } + fadeOut(tween(ms)))
    } else {
        (slideInHorizontally(tween(ms)) { -it / 4 } + fadeIn(tween(ms)))
            .togetherWith(slideOutHorizontally(tween(ms)) { it } + fadeOut(tween(ms / 2, delayMillis = ms / 2)))
    }
}
