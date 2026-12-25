package com.music.bitchord.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Audiomix: what the world is playing, from ListenBrainz (listenbrainz.org), the open
 * listening database. Covers are the releases' own, from the Cover Art Archive.
 */
object ListenBrainzCharts {
    /** One line of a chart. [kind] is "song", "album" or "artist". */
    class Entry(val title: String, val artist: String, val cover: String?, val kind: String)

    private const val API = "https://api.listenbrainz.org/1"
    private val json = Json { ignoreUnknownKeys = true }

    private fun JsonElement?.obj() = this as? JsonObject
    private fun JsonElement?.list() = (this as? kotlinx.serialization.json.JsonArray).orEmpty()
    private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull

    private suspend fun get(path: String, token: String? = null): JsonObject? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(API + path)
                .header("User-Agent", "Audiomix (github.com/Jamell-V/BitChord)")
                .apply { if (!token.isNullOrBlank()) header("Authorization", "Token $token") }
                .build()
            Http.client.newCall(request).execute().use { r ->
                if (r.code != 200) null else r.body?.string()?.let { json.parseToJsonElement(it).obj() }
            }
        }.getOrNull()
    }

    private fun cover(row: JsonObject): String? {
        val release = row.text("caa_release_mbid") ?: return null
        val id = row.text("caa_id") ?: return null
        return "https://coverartarchive.org/release/$release/$id-500.jpg"
    }

    private suspend fun chart(what: String, field: String, kind: String, whose: String = "sitewide", range: String = "week"): List<Entry> =
        get("/stats/$whose/$what?count=100&range=$range")?.get("payload").obj()?.get(what).list()
            .mapNotNull { row ->
                val o = row.obj() ?: return@mapNotNull null
                val title = o.text(field) ?: return@mapNotNull null
                Entry(title, if (kind == "artist") "" else o.text("artist_name").orEmpty(), cover(o), kind)
            }
            .filterNot { ContentFilter.blocked(it.title, it.artist) }
            // The same song is counted once for each release it is on.
            .distinctBy { it.title.lowercase() + "|" + it.artist.lowercase() }

    suspend fun topSongs(range: String = "week") = chart("recordings", "track_name", "song", range = range)
    suspend fun topAlbums(range: String = "week") = chart("releases", "release_name", "album", range = range)
    suspend fun topArtists(range: String = "week") = chart("artists", "artist_name", "artist", range = range)

    /** Songs ListenBrainz listeners have tagged [tag], the most played among them. */
    suspend fun tagSongs(tag: String): List<Entry> = withContext(Dispatchers.IO) {
        fun q(text: String) = java.net.URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        val picks = runCatching {
            val request = Request.Builder().url("$API/lb-radio/tags?tag=${q(tag)}&operator=OR&pop_begin=60&pop_end=100&count=100")
                .header("User-Agent", "Audiomix (github.com/Jamell-V/BitChord)").build()
            Http.client.newCall(request).execute().use { r -> if (r.code != 200) null else json.parseToJsonElement(r.body!!.string()) }
        }.getOrNull().list().mapNotNull { it.obj()?.text("recording_mbid") }.distinct().take(50)
        if (picks.isEmpty()) return@withContext emptyList()
        val known = get("/metadata/recording?recording_mbids=${picks.joinToString(",")}&inc=artist%20release") ?: return@withContext emptyList()
        picks.mapNotNull { id ->
            val row = known[id].obj() ?: return@mapNotNull null
            val release = row["release"].obj()
            Entry(
                row["recording"].obj()?.text("name") ?: return@mapNotNull null,
                row["artist"].obj()?.text("name").orEmpty(),
                release?.let(::cover), "song",
            )
        }.filterNot { ContentFilter.blocked(it.title, it.artist) }
    }

    /** This week's releases that have a cover, the most listened first. */
    suspend fun freshReleases(): List<Entry> =
        get("/explore/fresh-releases/?days=7&future=false&sort=release_date")?.get("payload").obj()?.get("releases").list()
            .mapNotNull { it.obj() }
            .sortedByDescending { it.text("listen_count")?.toIntOrNull() ?: 0 }
            .mapNotNull { o ->
                val art = cover(o) ?: return@mapNotNull null
                Entry(o.text("release_name") ?: return@mapNotNull null, o.text("artist_credit_name").orEmpty(), art, "album")
            }
            .take(25)

    /** What [user] has played most this month. */
    suspend fun topSongsOf(user: String) =
        chart("recordings", "track_name", "song", "user/" + java.net.URLEncoder.encode(user, "UTF-8").replace("+", "%20"), "month")

    /** Whose [token] this is. */
    suspend fun userName(token: String): String? = get("/validate-token", token)?.text("user_name")

    /** The playlists ListenBrainz makes for [user] each week, newest first: name and id. */
    suspend fun madeFor(user: String): List<Pair<String, String>> =
        get("/user/${java.net.URLEncoder.encode(user, "UTF-8").replace("+", "%20")}/playlists/createdfor")?.get("playlists").list()
            .mapNotNull { row ->
                val p = row.obj()?.get("playlist").obj() ?: return@mapNotNull null
                val id = p.text("identifier")?.trimEnd('/')?.substringAfterLast('/') ?: return@mapNotNull null
                (p.text("title")?.substringBefore(" for ") ?: return@mapNotNull null) to id
            }
            .distinctBy { it.first }

    /** The songs on one playlist: title and artist. */
    suspend fun tracks(playlist: String, token: String): List<Pair<String, String>> =
        get("/playlist/$playlist", token)?.get("playlist").obj()?.get("track").list().mapNotNull { row ->
            val o = row.obj() ?: return@mapNotNull null
            (o.text("title") ?: return@mapNotNull null) to o.text("creator").orEmpty()
        }
}
