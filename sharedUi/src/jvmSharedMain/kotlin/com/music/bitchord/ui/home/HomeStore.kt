package com.music.bitchord.ui.home

import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow

/** Audiomix: what Home last found, kept on the phone so it is on screen the moment the app opens. */
object HomeCache {
    private const val FIELD = "\u001F"
    private const val ROW = "\u001D"
    private const val KEY = "\u001E"

    private fun clean(text: String?) = text.orEmpty().filterNot { it == '\u001F' || it == '\u001D' || it == '\u001E' }

    fun write(all: Map<String, List<SearchResult>>): String = all.entries.joinToString(KEY) { (key, rows) ->
        key + ROW + rows.take(20).joinToString(ROW) { row ->
            when (row) {
                is SearchResult.Track -> song(row.song)
                is SearchResult.TopTrack -> song(row.song)
                is SearchResult.Browse -> with(row.item) {
                    listOf("b", browseId, title, subtitle, thumbnailUrl, type.name).joinToString(FIELD) { clean(it) }
                }
            }
        }
    }

    private fun song(s: Song) = listOf("s", s.videoId, s.title, s.artist, s.thumbnailUrl, s.durationText, s.albumId)
        .joinToString(FIELD) { clean(it) }

    fun read(text: String?): Map<String, List<SearchResult>> = text.orEmpty().split(KEY).mapNotNull { block ->
        val parts = block.split(ROW)
        val rows = parts.drop(1).mapNotNull { line ->
            val f = line.split(FIELD)
            fun at(i: Int) = f.getOrNull(i).orEmpty()
            when (at(0)) {
                "s" -> SearchResult.Track(
                    Song(at(1), at(2), at(3), at(4).ifEmpty { null }, at(5).ifEmpty { null }, albumId = at(6).ifEmpty { null }),
                )
                "b" -> runCatching { BrowseType.valueOf(at(5)) }.getOrNull()?.let {
                    SearchResult.Browse(BrowseItem(at(1), at(2), at(3), at(4).ifEmpty { null }, it))
                }
                else -> null
            }
        }
        if (parts[0].isBlank() || rows.isEmpty()) null else parts[0] to rows
    }.toMap()
}

/** One of Home's own mixes, stations or shows, opened as a page. */
class HomeCollection(val title: String, val subtitle: String, val art: String?, val songs: List<Song>)

object HomeCollections {
    const val PREFIX = "local:home:"
    private val all = java.util.concurrent.ConcurrentHashMap<String, HomeCollection>()

    /** Keeps [c] and gives back the card that opens it. */
    fun card(id: String, c: HomeCollection): ShelfItem {
        val browseId = PREFIX + id
        all[browseId] = c
        return ShelfItem(c.title, c.subtitle, c.art, null, browseId)
    }

    fun get(browseId: String): HomeCollection? = all[browseId]

    /** Set by the app: the episodes and books saved with the add button. */
    @Volatile var episodes: (() -> List<Song>)? = null

    /** Set by the app: what is being listened to now, best first. */
    @Volatile var taste: (suspend () -> List<Song>)? = null

    /** Set by the app: the songs kept on the phone. */
    @Volatile var downloads: (suspend () -> List<Song>)? = null

    /** Set by the app: the ListenBrainz token from Settings, or blank. */
    @Volatile var listenBrainzToken: (() -> String)? = null

    /** Set by the app: keeps these songs in the library as a playlist. */
    @Volatile var save: ((String, List<Song>) -> Unit)? = null
}

/** The short listen behind a card's "Preview" pill; the app supplies the player. */
object CardPreview {
    /** The card being previewed, and the song heard right now. */
    val now = MutableStateFlow<Pair<String, String>?>(null)
    @Volatile var start: ((String, List<Song>) -> Unit)? = null
    @Volatile var stop: (() -> Unit)? = null
    /** Loads a card's first sound ahead of the tap. */
    @Volatile var warm: ((List<Song>) -> Unit)? = null
    /** Lets go of it once the card has left the screen. */
    @Volatile var cool: ((List<Song>) -> Unit)? = null
}
