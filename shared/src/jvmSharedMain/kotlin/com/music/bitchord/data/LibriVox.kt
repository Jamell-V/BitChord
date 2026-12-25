package com.music.bitchord.data

import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request

/**
 * Audiomix: full, human-read recordings of famous books from LibriVox, whose books are free for
 * anyone to hear. Each book comes with a feed of its chapters, so it plays like a show.
 */
object LibriVox {
    private val found = ConcurrentHashMap<String, PodcastShow>()

    suspend fun book(title: String, author: String, art: String?): PodcastShow? = found["$title|$author"] ?: withContext(Dispatchers.IO) {
        val writer = author.substringAfterLast(' ')
        sequenceOf(title, title.removePrefix("The ").removePrefix("A ")).distinct().firstNotNullOfOrNull { name ->
            ask(name, writer)
        }?.let { (id, feed) ->
            // Negative, so a book never shares an id with a podcast.
            PodcastShow(-id, title, author, art.orEmpty(), "Audiobook", feed)
        }?.also { found["$title|$author"] = it }
    }

    private fun ask(name: String, writer: String): Pair<Long, String>? = runCatching {
        val url = "https://librivox.org/api/feed/audiobooks/?format=json&limit=20&title=" + URLEncoder.encode("^$name", "UTF-8")
        Http.client.newCall(Request.Builder().url(url).header("User-Agent", "Audiomix").build()).execute().use { r ->
            if (!r.isSuccessful) return@use null
            Json.parseToJsonElement(r.body!!.string()).jsonObject["books"]!!.jsonArray.map { it.jsonObject }.firstNotNullOfOrNull { b ->
                val by = b["authors"]?.jsonArray?.joinToString(" ") { it.jsonObject["last_name"]?.jsonPrimitive?.content.orEmpty() }.orEmpty()
                val english = b["language"]?.jsonPrimitive?.content == "English"
                val id = b["id"]?.jsonPrimitive?.content?.toLongOrNull()
                val feed = b["url_rss"]?.jsonPrimitive?.content
                if (english && id != null && feed != null && by.contains(writer, ignoreCase = true)) id to feed else null
            }
        }
    }.getOrNull()
}
