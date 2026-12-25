package com.music.bitchord.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.bitchord.data.model.Song

/** What a plus was tapped on: the app answers with its sheet of places to add it. */
class AddRequest(
    val title: String,
    val art: String?,
    val songs: List<Song>,
    /** The first row, for keeping the thing itself. */
    val keepLabel: String,
    val kept: Boolean,
    val keep: () -> Unit,
)

object AddTo {
    var request by mutableStateOf<AddRequest?>(null)
}
