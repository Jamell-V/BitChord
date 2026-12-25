package com.music.bitchord.data

import com.music.bitchord.data.innertube.Innertube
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

    suspend fun search(query: String, next: String? = null): Page? = withContext(Dispatchers.IO) {
        val answer = runCatching { Innertube.youtubeSearch(query, next) }.getOrNull() ?: return@withContext null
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
        Page(songs.filterNot { ContentFilter.blocked(it.title, it.artist) }, token)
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
