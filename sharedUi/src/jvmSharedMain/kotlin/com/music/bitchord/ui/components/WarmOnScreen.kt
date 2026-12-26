package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Audiomix: what is on screen is got ready, so a tap on it starts at once. */
@Composable
fun WarmOnScreen(id: String?) {
    if (id.isNullOrBlank()) return
    LaunchedEffect(id) {
        kotlinx.coroutines.delay(250)
        com.music.bitchord.ui.podcasts.PodcastNav.warm?.invoke(listOf(id))
    }
}
