package com.music.bitchord.ui.home

import androidx.compose.runtime.mutableStateListOf
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.CustomizeStore

/** Audiomix: what has been played, newest first, the moment it plays. Home's Recents. */
object RecentPlays {
    private const val KEEP = 200
    private const val KEY = "recent_plays"
    private val list = mutableStateListOf<Song>()
    private var read = false

    private fun load() {
        if (read) return
        val text = CustomizeStore.readText ?: return
        read = true
        list += text(KEY).orEmpty().lines().map { it.split('\t') }.filter { it.size == 5 }.map {
            Song(it[0], it[1], it[2], it[3].ifEmpty { null }, it[4].ifEmpty { null })
        }
    }

    val songs: List<Song>
        @Synchronized get() { load(); return list.toList() }

    @Synchronized
    fun played(song: Song) {
        load()
        if (list.firstOrNull()?.videoId == song.videoId) return
        list.removeAll { it.videoId == song.videoId }
        list.add(0, song)
        while (list.size > KEEP) list.removeAt(list.lastIndex)
        fun clean(s: String?) = s.orEmpty().replace('\t', ' ').replace('\n', ' ')
        CustomizeStore.saveText?.invoke(KEY, list.joinToString("\n") {
            listOf(it.videoId, clean(it.title), clean(it.artist), clean(it.thumbnailUrl), clean(it.durationText)).joinToString("\t")
        })
    }
}
