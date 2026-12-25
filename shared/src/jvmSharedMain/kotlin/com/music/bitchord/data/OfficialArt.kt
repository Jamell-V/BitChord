package com.music.bitchord.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URLEncoder

/**
 * Audiomix: the published cover of a song, podcast or audiobook, from Apple's open
 * search, for where YouTube only has a frame of a video.
 */
object OfficialArt {
    private val json = Json { ignoreUnknownKeys = true }
    /** "" is a search that found no cover, so it is not asked again. */
    private val known = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val turns = Semaphore(2)

    fun cached(kind: String, title: String, artist: String): String? = known["$kind|$title|$artist"]?.ifEmpty { null }

    /** [kind] is "song", "podcast" or "audiobook". */
    suspend fun find(kind: String, title: String, artist: String): String? {
        val key = "$kind|$title|$artist"
        known[key]?.let { return it.ifEmpty { null } }
        val plain = title.substringBefore(" (").substringBefore(" [").substringBefore(" | ").trim()
        if (plain.isEmpty()) return null
        return turns.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    val media = when (kind) { "podcast" -> "podcast"; "audiobook" -> "audiobook"; else -> "music&entity=song" }
                    val term = URLEncoder.encode("$plain ${artist.substringBefore(',')}".trim(), "UTF-8")
                    val request = Request.Builder().url("https://itunes.apple.com/search?term=$term&media=$media&limit=5").build()
                    Http.client.newCall(request).execute().use { r ->
                        // A refusal says nothing about the cover: ask again another time.
                        if (!r.isSuccessful) return@use null
                        val rows = json.parseToJsonElement(r.body!!.string()).jsonObject["results"]!!.jsonArray.map { it.jsonObject }
                        val wanted = AppleCatalogue.matchKey(if (kind == "song") artist.substringBefore(',').substringBefore('&') else plain)
                        val row = rows.firstOrNull { o ->
                            val field = if (kind == "song") "artistName" else "collectionName"
                            val got = AppleCatalogue.matchKey(o[field]?.jsonPrimitive?.content.orEmpty())
                            wanted.isNotEmpty() && got.isNotEmpty() && (got.contains(wanted) || wanted.contains(got))
                        }
                        val url = (row?.get("artworkUrl600") ?: row?.get("artworkUrl100"))?.jsonPrimitive?.content
                            ?.replace("100x100bb", "600x600bb")
                        known[key] = url.orEmpty()
                        url
                    }
                }.getOrNull()
            }
        }
    }
}
