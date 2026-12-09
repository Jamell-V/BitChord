package com.music.bitchord.ui.player

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Audiomix lyric effects, switched in Settings → Lyrics and kept in sync from
 * the app's settings store.
 *
 * - [liquidFlow]: a soft light rides the sweep across the words as they are
 *   sung, and the sung word lifts a little higher off the line.
 * - [sparkle]: tiny glimmers rise off the letters being sung.
 */
object LyricEffects {
    val liquidFlow = MutableStateFlow(false)
    val sparkle = MutableStateFlow(false)
}
