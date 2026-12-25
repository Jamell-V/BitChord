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
    private val episodeList = mutableStateListOf<Song>()
    private var read = false

    private fun load() {
        if (read) return
        val text = CustomizeStore.readText ?: return
        read = true
        text("loved_shows").orEmpty().lines().map { it.split('\t') }.filter { it.size == 6 }.forEach {
            showList += PodcastShow(it[0].toLongOrNull() ?: return@forEach, it[1], it[2], it[3], it[4], it[5].ifEmpty { null })
        }
        bookList += songsIn(text("loved_books"))
        val kept = text("loved_episodes")
        // Episodes saved before there was a heart to take back start out loved.
        episodeList += if (kept != null) songsIn(kept) else HomeCollections.episodes?.invoke().orEmpty()
    }

    private fun songsIn(text: String?) = text.orEmpty().lines().map { it.split('\t') }.filter { it.size == 5 }.map {
        Song(it[0], it[1], it[2], it[3].ifEmpty { null }, it[4].ifEmpty { null })
    }

    private fun keep(key: String, songs: List<Song>) {
        CustomizeStore.saveText?.invoke(key, songs.joinToString("\n") {
            listOf(it.videoId, clean(it.title), clean(it.artist), clean(it.thumbnailUrl), clean(it.durationText)).joinToString("\t")
        })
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

    private var accountLikes: List<Song>? = null

    /** The account's Liked songs, kept so that Home can learn from them as soon as it opens. */
    val liked: List<Song>
        get() = accountLikes ?: CustomizeStore.readText?.let { read -> songsIn(read("yt_liked")).also { accountLikes = it } }.orEmpty()

    fun rememberLiked(songs: List<Song>) {
        if (songs.isEmpty()) return
        accountLikes = songs.take(300)
        keep("yt_liked", songs.take(300))
    }

    val episodes: List<Song>
        get() { load(); return episodeList.filterNot { ContentFilter.blocked(it.title, it.artist) } }

    fun hasEpisode(song: Song) = episodes.any { it.videoId == song.videoId }

    fun toggle(book: Song) {
        load()
        if (!bookList.removeAll { it.videoId == book.videoId }) bookList.add(0, book)
        keep("loved_books", bookList)
    }

    fun toggleEpisode(song: Song) {
        load()
        if (!episodeList.removeAll { it.videoId == song.videoId }) episodeList.add(0, song)
        keep("loved_episodes", episodeList)
    }
}
