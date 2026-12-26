package com.music.bitchord.data

import java.io.File
import kotlinx.coroutines.withTimeoutOrNull
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Audiomix: long videos from YouTube itself, a page at a time with no end set here. */
object LongForm {
    class Page(val songs: List<Song>, val next: String?)

    /** Why youtube.com last gave nothing, for the page to say. */
    @Volatile var trouble: String = ""

    private val folder by lazy { File(System.getProperty("java.io.tmpdir") ?: ".", "audiomix_longform").apply { mkdirs() } }
    private fun fileFor(query: String) = File(folder, Integer.toHexString(query.hashCode()) + ".txt")

    /** What [query] gave last time, so its page has something on it the moment it opens. */
    fun saved(query: String): List<Song> = runCatching {
        fileFor(query).readLines().map { it.split('\t') }.filter { it.size == 5 }
            .map { Song(it[0], it[1], it[2], it[3].ifEmpty { null }, it[4].ifEmpty { null }) }
            .filter { real(query, it) }
            .also { mark(query, it) }
    }.getOrDefault(emptyList())

    private val junk = Regex("""#|\bshorts?\b|\bA\.?I\.?\b|instrumental|summary|trailer|reaction|bonus chapter|\b(chapter|part|episode) \d""", RegexOption.IGNORE_CASE)
    private val bookWords = Regex("""audio ?book|full book|unabridged""", RegexOption.IGNORE_CASE)

    /**
     * Only what the page says it holds: a book is a full-length recording that calls itself one,
     * an episode is a real sit-down length. Clips, chapters, hashtag posts and AI reads are left out.
     */
    private fun real(query: String, song: Song): Boolean {
        if (ContentFilter.blocked(song.title, song.artist)) return false
        val seconds = song.durationText?.split(':')?.fold(0) { all, n -> all * 60 + (n.trim().toIntOrNull() ?: 0) } ?: 0
        return if (query.contains("book", true)) {
            seconds >= 2_400 && bookWords.containsMatchIn(song.title) && !junk.containsMatchIn(song.title)
        } else seconds >= 600 && !junk.containsMatchIn(song.title.replace(Regex("""(?i)\b(part|episode) \d+|#\d+"""), ""))
    }

    /** So the covers know a book from a show. */
    private fun mark(query: String, songs: List<Song>) = songs.forEach { OfficialArt.longForm[it.videoId] = query.contains("book", true) }

    private fun save(query: String, songs: List<Song>) = runCatching {
        fileFor(query).writeText(songs.take(40).joinToString("\n") { s ->
            listOf(s.videoId, s.title, s.artist, s.thumbnailUrl.orEmpty(), s.durationText.orEmpty())
                .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') }
        })
    }

    suspend fun search(query: String, next: String? = null): Page? = withContext(Dispatchers.IO) {
        // youtube.com is given only so long before YouTube Music is asked instead.
        val answer = withTimeoutOrNull(12_000) {
            runCatching { Innertube.youtubeSearch(query, next) }
                .onFailure { trouble = it.message.orEmpty().lineSequence().firstOrNull().orEmpty().take(160) }
                .getOrNull()
        }
        val songs = mutableListOf<Song>()
        var token: String? = null
        fun walk(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    for (kind in listOf("videoRenderer", "videoWithContextRenderer", "compactVideoRenderer")) {
                        (e[kind] as? JsonObject)?.let { video(it)?.let(songs::add); return }
                    }
                    (e["lockupViewModel"] as? JsonObject)?.let { lockup(it)?.let(songs::add); return }
                    (e["continuationCommand"] as? JsonObject)?.let { c -> c["token"].string()?.let { token = it } }
                    e.values.forEach(::walk)
                }
                is JsonArray -> e.forEach(::walk)
                else -> {}
            }
        }
        answer?.let(::walk)
        val page = if (songs.isEmpty() && next == null) {
            if (answer != null) trouble = "youtube.com sent no videos"
            fromMusic(query)
        } else if (answer == null) null
        else Page(songs.filter { real(query, it) }, token)
        page?.let { mark(query, it.songs) }
        if (next == null && page != null && page.songs.isNotEmpty()) save(query, page.songs)
        page
    }

    private val found = java.util.concurrent.ConcurrentHashMap<String, List<Song>>()

    /**
     * For a search box: YouTube Music and youtube.com are asked at once, and [show] is given
     * what there is as soon as either answers, then again with the other's added.
     */
    suspend fun quick(query: String, show: (List<Song>) -> Unit) {
        val kept = found[query] ?: saved(query)
        if (kept.isNotEmpty()) {
            mark(query, kept)
            show(kept)
            if (found.containsKey(query)) return
        }
        var all = kept
        fun add(songs: List<Song>) {
            if (songs.isEmpty()) return
            mark(query, songs)
            all = (all + songs).distinctBy { it.videoId }
            show(all)
        }
        kotlinx.coroutines.coroutineScope {
            launch { add(fromMusic(query)?.songs.orEmpty()) }
            launch { add(search(query)?.songs.orEmpty()) }
        }
        if (all.isNotEmpty()) found[query] = all
        show(all)
    }

    /** The newer shape of a search result. */
    private fun lockup(o: JsonObject): Song? {
        val id = o["contentId"].string()?.takeIf { it.length == 11 } ?: return null
        val meta = (o["metadata"] as? JsonObject)?.get("lockupMetadataViewModel") as? JsonObject ?: return null
        val title = (meta["title"] as? JsonObject)?.get("content").string() ?: return null
        val texts = mutableListOf<String>()
        fun gather(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    e["content"].string()?.let(texts::add)
                    e["text"].string()?.let(texts::add)
                    e.values.forEach(::gather)
                }
                is JsonArray -> e.forEach(::gather)
                else -> {}
            }
        }
        meta["metadata"]?.let(::gather)
        val by = texts.firstOrNull().orEmpty()
        texts.clear()
        o["contentImage"]?.let(::gather)
        val length = texts.firstOrNull { Regex("\\d+(:\\d\\d)+").matches(it) } ?: return null
        return Song(id, title, by, "https://i.ytimg.com/vi/$id/hqdefault.jpg", length)
    }

    /** YouTube Music's videos, when youtube.com itself will not answer: one page only. */
    private suspend fun fromMusic(query: String): Page? {
        val found = listOf(false, true).firstNotNullOfOrNull { signedIn ->
            runCatching { YtMusicRepository.shelfSearch(query, SearchFilter.VIDEOS, signedIn) }.getOrNull()?.takeIf { it.isNotEmpty() }
        } ?: return null
        val songs = ContentFilter.results(found).mapNotNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }
        return Page(songs.filter { real(query, it) }, null)
    }

    private fun JsonElement?.string() = (this as? JsonPrimitive)?.contentOrNull

    /** `{"simpleText": …}` or `{"runs": [{"text": …}]}`. */
    private fun JsonElement?.words(): String? {
        val o = this as? JsonObject ?: return null
        return o["simpleText"].string() ?: (o["runs"] as? JsonArray)?.joinToString("") { (it as? JsonObject)?.get("text").string().orEmpty() }
    }

    private fun video(o: JsonObject): Song? {
        val id = o["videoId"].string() ?: return null
        // No length means a live stream: not a book or an episode.
        val length = o["lengthText"].words() ?: return null
        return Song(
            id, o["title"].words() ?: o["headline"].words() ?: return null, o["ownerText"].words() ?: o["longBylineText"].words() ?: o["shortBylineText"].words().orEmpty(),
            "https://i.ytimg.com/vi/$id/hqdefault.jpg", length,
        )
    }
}
