package com.music.bitchord.ui.home

import androidx.compose.runtime.mutableStateListOf
import com.music.bitchord.data.ContentFilter
import com.music.bitchord.data.PodcastShow
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.CustomizeStore

/** Audiomix: the podcasts and audiobooks given a heart. Nothing else is called a favourite. */
object Loved {
    private val showList = mutableStateListOf<PodcastShow>()
    private val bookList = mutableStateListOf<Song>()
    private var read = false

    private fun load() {
        if (read) return
        val text = CustomizeStore.readText ?: return
        read = true
        text("loved_shows").orEmpty().lines().map { it.split('\t') }.filter { it.size == 6 }.forEach {
            showList += PodcastShow(it[0].toLongOrNull() ?: return@forEach, it[1], it[2], it[3], it[4], it[5].ifEmpty { null })
        }
        text("loved_books").orEmpty().lines().map { it.split('\t') }.filter { it.size == 5 }.forEach {
            bookList += Song(it[0], it[1], it[2], it[3].ifEmpty { null }, it[4].ifEmpty { null })
        }
    }

    private fun clean(text: String?) = text.orEmpty().replace('\t', ' ').replace('\n', ' ')

    val shows: List<PodcastShow>
        get() { load(); return showList.filterNot { ContentFilter.blocked(it.title, it.author) } }

    val books: List<Song>
        get() { load(); return bookList.filterNot { ContentFilter.blocked(it.title, it.artist) } }

    fun has(show: PodcastShow) = shows.any { it.id == show.id }
    fun has(book: Song) = books.any { it.videoId == book.videoId }

    fun toggle(show: PodcastShow) {
        load()
        if (!showList.removeAll { it.id == show.id }) showList.add(0, show)
        CustomizeStore.saveText?.invoke("loved_shows", showList.joinToString("\n") {
            listOf(it.id.toString(), clean(it.title), clean(it.author), clean(it.art), clean(it.genre), clean(it.feed)).joinToString("\t")
        })
    }

    fun toggle(book: Song) {
        load()
        if (!bookList.removeAll { it.videoId == book.videoId }) bookList.add(0, book)
        CustomizeStore.saveText?.invoke("loved_books", bookList.joinToString("\n") {
            listOf(it.videoId, clean(it.title), clean(it.artist), clean(it.thumbnailUrl), clean(it.durationText)).joinToString("\t")
        })
    }
}
