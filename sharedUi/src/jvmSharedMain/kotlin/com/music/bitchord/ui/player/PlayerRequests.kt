package com.music.bitchord.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Asks from the player's menu that the player itself answers. One player per process. */
object PlayerRequests {
    /** The speakers and TVs sheet. */
    var output by mutableStateOf(false)

    /** Immersive mode: the cover over the whole screen with the words on it. */
    var immersive by mutableStateOf(false)
}
