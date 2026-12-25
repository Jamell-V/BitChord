package com.music.bitchord.data

import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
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

    suspend fun search(query: String, next: String? = null): Page? = withContext(Dispatchers.IO) {
        val answer = runCatching { Innertube.youtubeSearch(query, next) }
            .onFailure { trouble = it.message.orEmpty().lineSequence().firstOrNull().orEmpty().take(160) }
            .getOrNull()
            ?: return@withContext if (next == null) fromMusic(query) else null
        val songs = mutableListOf<Song>()
        var token: String? = null
        fun walk(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    (e["videoRenderer"] as? JsonObject)?.let { video(it)?.let(songs::add); return }
                    (e["continuationCommand"] as? JsonObject)?.let { c -> c["token"].string()?.let { token = it } }
                    e.values.forEach(::walk)
                }
                is JsonArray -> e.forEach(::walk)
                else -> {}
            }
        }
        walk(answer)
        if (songs.isEmpty() && next == null) return@withContext fromMusic(query)
        Page(songs.filterNot { ContentFilter.blocked(it.title, it.artist) }, token)
    }

    /** YouTube Music's videos, when youtube.com itself will not answer: one page only. */
    private suspend fun fromMusic(query: String): Page? {
        val found = listOf(false, true).firstNotNullOfOrNull { signedIn ->
            runCatching { YtMusicRepository.shelfSearch(query, SearchFilter.VIDEOS, signedIn) }.getOrNull()?.takeIf { it.isNotEmpty() }
        } ?: return null
        val songs = ContentFilter.results(found).mapNotNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }
        return Page(songs, null)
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
            id, o["title"].words() ?: return null, o["ownerText"].words() ?: o["longBylineText"].words().orEmpty(),
            "https://i.ytimg.com/vi/$id/hqdefault.jpg", length,
        )
    }
}
