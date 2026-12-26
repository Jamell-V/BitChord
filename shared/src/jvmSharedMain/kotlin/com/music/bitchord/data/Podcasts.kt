package com.music.bitchord.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Request
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import java.io.File
import java.net.URLEncoder
import javax.xml.parsers.SAXParserFactory

class PodcastShow(val id: Long, val title: String, val author: String, val art: String, val genre: String = "", val feed: String? = null)

class PodcastEpisode(val title: String, val about: String, val date: String, val seconds: Int, val audio: String, val art: String?)

class PodcastFeed(val about: String, val episodes: List<PodcastEpisode>)

/** A show's rating as Apple publishes it ("4.9 (13K)", or blank) and the categories it sits in. */
class ShowFacts(val rating: String, val genres: List<String>)

/**
 * Audiomix: real podcasts. Shows, charts and covers come from Apple's open podcast
 * directory, and the episodes from each show's own feed.
 */
object Podcasts {
    private val json = Json { ignoreUnknownKeys = true }
    private val folder by lazy { File(System.getProperty("java.io.tmpdir") ?: ".", "audiomix_podcasts").apply { mkdirs() } }
    private val lists = java.util.concurrent.ConcurrentHashMap<String, List<PodcastShow>>()
    private val feeds = java.util.concurrent.ConcurrentHashMap<String, PodcastFeed>()

    private fun JsonElement?.obj() = this as? JsonObject
    private fun JsonElement?.list() = (this as? JsonArray) ?: listOfNotNull(this as? JsonObject)
    private fun JsonElement?.text() = (this as? JsonPrimitive)?.contentOrNull

    /** The answer for [url], kept for a day: the directory allows only so many questions. */
    private fun ask(url: String): JsonObject? {
        val kept = File(folder, Integer.toHexString(url.hashCode()) + ".json")
        val fresh = kept.exists() && System.currentTimeMillis() - kept.lastModified() < 86_400_000L
        fun read(text: String) = runCatching { json.parseToJsonElement(text).obj() }.getOrNull()
        if (fresh) read(kept.readText())?.let { return it }
        // An older answer is shown at once and renewed behind it.
        if (kept.exists()) read(kept.readText())?.let { old ->
            kotlin.concurrent.thread(isDaemon = true) { fetch(url, kept) }
            return old
        }
        return fetch(url, kept)?.let(::parsed)
    }

    private fun parsed(text: String) = runCatching { json.parseToJsonElement(text).obj() }.getOrNull()

    /** [url]'s answer off the network, kept in [kept] when it reads as one. */
    private fun fetch(url: String, kept: File): String? {
        val body = runCatching {
            Http.client.newCall(Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
        }.getOrNull()
        if (body != null && parsed(body) != null) runCatching { kept.writeText(body) }
        return body
    }

    private fun rows(url: String): List<PodcastShow> = ask(url)?.get("results").list().mapNotNull { row ->
        val o = row.obj() ?: return@mapNotNull null
        PodcastShow(
            o["collectionId"].text()?.toLongOrNull() ?: return@mapNotNull null,
            o["collectionName"].text() ?: return@mapNotNull null,
            o["artistName"].text().orEmpty(),
            o["artworkUrl600"].text() ?: o["artworkUrl100"].text() ?: return@mapNotNull null,
            o["primaryGenreName"].text().orEmpty(),
            o["feedUrl"].text(),
        )
    }.filterNot { ContentFilter.blocked(it.title, it.author) }

    suspend fun search(term: String): List<PodcastShow> = withContext(Dispatchers.IO) {
        lists["s:$term"] ?: rows("https://itunes.apple.com/search?media=podcast&limit=200&term=" + URLEncoder.encode(term, "UTF-8"))
            .also { if (it.isNotEmpty()) lists["s:$term"] = it }
    }

    private val quickLists = java.util.concurrent.ConcurrentHashMap<String, List<PodcastShow>>()

    /** The first screenful for [term]: a much smaller answer than [search], so it lands sooner. */
    suspend fun quick(term: String): List<PodcastShow> = withContext(Dispatchers.IO) {
        val key = term.lowercase()
        quickLists[key] ?: rows("https://itunes.apple.com/search?media=podcast&limit=40&term=" + URLEncoder.encode(key, "UTF-8"))
            .also { if (it.isNotEmpty()) quickLists[key] = it }
    }

    /** Shows already fetched whose name or maker holds [term], to show while the answer travels. */
    fun known(term: String): List<PodcastShow> = (quickLists.values + lists.values).flatten()
        .filter { it.title.contains(term, true) || it.author.contains(term, true) }
        .distinctBy { it.id }.take(40)

    /** The chart of one genre, or of everything when [genre] is null. */
    suspend fun top(genre: Int?): List<PodcastShow> = withContext(Dispatchers.IO) {
        lists["t:$genre"] ?: ask("https://itunes.apple.com/us/rss/toppodcasts/limit=200/" + (genre?.let { "genre=$it/" } ?: "") + "json")
            ?.get("feed").obj()?.get("entry").list().mapNotNull { row ->
                val o = row.obj() ?: return@mapNotNull null
                val art = o["im:image"].list().lastOrNull().obj()?.get("label").text() ?: return@mapNotNull null
                PodcastShow(
                    o["id"].obj()?.get("attributes").obj()?.get("im:id").text()?.toLongOrNull() ?: return@mapNotNull null,
                    o["im:name"].obj()?.get("label").text() ?: return@mapNotNull null,
                    o["im:artist"].obj()?.get("label").text().orEmpty(),
                    art.replace(Regex("/\\d+x\\d+bb"), "/600x600bb"),
                    o["category"].obj()?.get("attributes").obj()?.get("label").text().orEmpty(),
                )
            }.filterNot { ContentFilter.blocked(it.title, it.author) }
            .also { if (it.isNotEmpty()) lists["t:$genre"] = it }
    }

    private val factsKept = java.util.concurrent.ConcurrentHashMap<Long, ShowFacts>()

    suspend fun facts(show: PodcastShow): ShowFacts = withContext(Dispatchers.IO) {
        factsKept[show.id] ?: run {
            val row = ask("https://itunes.apple.com/lookup?id=${show.id}")?.get("results").list().firstOrNull().obj()
            val genres = (row?.get("genres") as? JsonArray)?.mapNotNull { it.text() }.orEmpty().filter { it != "Podcasts" }.take(3)
            val page = runCatching {
                Http.client.newCall(Request.Builder().url("https://podcasts.apple.com/us/podcast/id${show.id}").header("User-Agent", "Mozilla/5.0").build())
                    .execute().use { if (it.isSuccessful) it.body?.string() else null }
            }.getOrNull()
            ShowFacts(page?.let { rating(it) }.orEmpty(), genres).also { if (page != null) factsKept[show.id] = it }
        }
    }

    /** The rating written on a show's page, in whichever of the usual forms it takes; blank when none. */
    internal fun rating(page: String): String {
        fun find(pattern: String) = Regex(pattern).find(page)?.groupValues?.get(1)
        val stars = find("\"ratingAverage\"\\s*:\\s*([0-5](?:\\.\\d)?)") ?: find("\"ratingValue\"\\s*:\\s*\"?([0-5](?:\\.\\d)?)")
        val count = find("\"(?:totalNumberOfRatings|ratingCount|reviewCount)\"\\s*:\\s*\"?(\\d+(?:\\.\\d)?[KM]?)")
        if (stars != null && stars.toDouble() > 0) {
            val many = count?.toIntOrNull()?.let { if (it >= 1000) "${it / 1000}K" else it.toString() } ?: count
            return if (many == null) stars else "$stars ($many)"
        }
        return Regex(">\\s*([1-5]\\.\\d) \\((\\d+(?:\\.\\d)?[KM]?)\\)").find(page)?.let { "${it.groupValues[1]} (${it.groupValues[2]})" }.orEmpty()
    }

    /** The show called [name], as the directory has it. */
    suspend fun named(name: String): PodcastShow? {
        val wanted = AppleCatalogue.matchKey(name)
        return search(name).firstOrNull { AppleCatalogue.matchKey(it.title).contains(wanted) }
    }

    /** The newest episodes in [show]'s own feed. */
    suspend fun feed(show: PodcastShow): PodcastFeed? = withContext(Dispatchers.IO) {
        val url = show.feed ?: rows("https://itunes.apple.com/lookup?id=${show.id}").firstOrNull()?.feed ?: return@withContext null
        feeds[url] ?: (keptFeed(url, 3_600_000L) ?: runCatching {
            Http.client.newCall(Request.Builder().url(url).header("User-Agent", "Audiomix").build()).execute().use { r ->
                if (!r.isSuccessful) null else parse(InputSource(r.body!!.byteStream()), if ("librivox.org" in url) 500 else 60)
            }
        }.getOrNull()?.also { keep(url, it) } ?: keptFeed(url, Long.MAX_VALUE))?.also { feeds[url] = it }
    }

    private fun feedFile(url: String) = File(folder, Integer.toHexString(url.hashCode()) + ".feed")

    private fun clean(text: String?) = text.orEmpty().replace('\u0001', ' ').replace('\u0002', ' ')

    /** A feed's newest episodes are kept on the phone, so its page opens with them there. */
    private fun keep(url: String, feed: PodcastFeed) = runCatching {
        feedFile(url).writeText((listOf(clean(feed.about)) + feed.episodes.map {
            listOf(it.title, it.about, it.date, it.seconds.toString(), it.audio, it.art.orEmpty()).joinToString("\u0001") { v -> clean(v) }
        }).joinToString("\u0002"))
    }

    private fun keptFeed(url: String, age: Long): PodcastFeed? = runCatching {
        val file = feedFile(url)
        if (!file.exists() || System.currentTimeMillis() - file.lastModified() > age) return null
        val parts = file.readText().split('\u0002')
        PodcastFeed(parts.first(), parts.drop(1).map { it.split('\u0001') }.filter { it.size == 6 }.map {
            PodcastEpisode(it[0], it[1], it[2], it[3].toIntOrNull() ?: 0, it[4], it[5].ifEmpty { null })
        })
    }.getOrNull()

    private class Enough : SAXException("enough")

    /** A feed can run to thousands of episodes: reading stops after the newest sixty. */
    private fun parse(source: InputSource, most: Int): PodcastFeed {
        var about = ""
        val episodes = mutableListOf<PodcastEpisode>()
        val item = mutableMapOf<String, String>()
        var inItem = false
        val text = StringBuilder()
        val handler = object : DefaultHandler() {
            override fun startElement(uri: String, local: String, name: String, attributes: Attributes) {
                text.setLength(0)
                when (name.ifEmpty { local }) {
                    "item" -> { inItem = true; item.clear() }
                    "enclosure" -> attributes.getValue("url")?.let { item["audio"] = it }
                    "itunes:image" -> if (inItem) attributes.getValue("href")?.let { item["art"] = it }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (text.length < 4000) text.append(ch, start, length)
            }

            override fun endElement(uri: String, local: String, name: String) {
                val tag = name.ifEmpty { local }
                val value = text.toString().trim()
                text.setLength(0)
                if (!inItem) {
                    if (tag == "description" && about.isEmpty()) about = plain(value)
                    return
                }
                when (tag) {
                    "title", "description", "pubDate", "itunes:duration" -> item[tag] = value
                    "item" -> {
                        inItem = false
                        val audio = item["audio"]?.replaceFirst("http://", "https://")
                        val title = item["title"]
                        if (audio != null && title != null) episodes += PodcastEpisode(
                            title,
                            plain(item["description"].orEmpty()),
                            item["pubDate"].orEmpty().substringAfter(", ").split(' ').take(3).joinToString(" "),
                            item["itunes:duration"].orEmpty().split(':').fold(0) { sum, part -> sum * 60 + (part.trim().toDoubleOrNull()?.toInt() ?: 0) },
                            audio,
                            item["art"],
                        )
                        if (episodes.size >= most) throw Enough()
                    }
                }
            }
        }
        try {
            SAXParserFactory.newInstance().newSAXParser().parse(source, handler)
        } catch (_: Enough) {
        }
        return PodcastFeed(about, episodes)
    }

    private fun plain(html: String) = html
        .replace(Regex("(?i)<br\\s*/?>|</p>"), "\n").replace(Regex("<[^>]*>"), "")
        .replace(Regex("&amp;(?=#?\\w+;)"), "&")
        .replace(Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);")) { entity(it.groupValues[1]) ?: it.value }
        .replace(Regex("\n{3,}"), "\n\n").trim()

    private val entities = mapOf(
        "nbsp" to " ", "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "rsquo" to "\u2019", "lsquo" to "\u2018", "rdquo" to "\u201D", "ldquo" to "\u201C",
        "ndash" to "\u2013", "mdash" to "\u2014", "hellip" to "\u2026", "bull" to "\u2022", "eacute" to "\u00E9",
    )

    private fun entity(name: String): String? {
        if (!name.startsWith("#")) return entities[name]
        val code = if (name.startsWith("#x") || name.startsWith("#X")) name.drop(2).toIntOrNull(16) else name.drop(1).toIntOrNull()
        return code?.takeIf { it in 9..0x10FFFF }?.let { String(Character.toChars(it)) }
    }
}
