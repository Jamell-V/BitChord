package com.music.bitchord.ui.components

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Audiomix: the songs marked by holding them, on whatever page they were held. While any
 * are marked, a tap on a song (or anything else that has a hold) marks or unmarks it
 * instead of playing it — see [longPressMenuClickable].
 */
object SongMarks {
    /** Marked songs, in the order they were marked. */
    val songs = MutableStateFlow<List<Song>>(emptyList())
    val marking: Boolean get() = songs.value.isNotEmpty()
    fun has(videoId: String) = songs.value.any { it.videoId == videoId }
    fun toggle(song: Song) {
        songs.value = if (has(song.videoId)) songs.value.filterNot { it.videoId == song.videoId } else songs.value + song
    }
    fun clear() { songs.value = emptyList() }
}
