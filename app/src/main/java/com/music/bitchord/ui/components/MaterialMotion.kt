package com.music.bitchord.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith

/** Material's "fade through": the old page leaves quickly, the new one grows softly into place. */
internal fun materialThrough(): ContentTransform =
    (fadeIn(tween(210, delayMillis = 60)) + scaleIn(tween(210, delayMillis = 60), initialScale = 0.96f))
        .togetherWith(fadeOut(tween(90)))
