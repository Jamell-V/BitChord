package com.music.bitchord.ui.podcasts

import androidx.compose.runtime.mutableStateListOf
import com.music.bitchord.data.PodcastShow
import com.music.bitchord.ui.CustomizeStore

/** Audiomix: the shows and books whose new episodes are to be announced. */
object Bells {
    private val list = mutableStateListOf<PodcastShow>()
    private var read = false

    private fun load() {
        if (read) return
        val text = CustomizeStore.readText ?: return
        read = true
        text("bell_shows").orEmpty().lines().map { it.split('\t') }.filter { it.size == 6 }.forEach {
            list += PodcastShow(it[0].toLongOrNull() ?: return@forEach, it[1], it[2], it[3], it[4], it[5].ifEmpty { null })
        }
    }

    val shows: List<PodcastShow>
        get() { load(); return list.toList() }

    fun has(show: PodcastShow) = shows.any { it.id == show.id }

    /** Returns true when the show is now switched on. */
    fun toggle(show: PodcastShow): Boolean {
        load()
        val on = !list.removeAll { it.id == show.id }
        if (on) list.add(show)
        fun clean(v: String?) = v.orEmpty().replace('\t', ' ').replace('\n', ' ')
        CustomizeStore.saveText?.invoke("bell_shows", list.joinToString("\n") {
            listOf(it.id.toString(), clean(it.title), clean(it.author), clean(it.art), clean(it.genre), clean(it.feed)).joinToString("\t")
        })
        return on
    }
}
