package com.music.bitchord.data.stats

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.data.model.Song
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Audiomix: what the listener skips and what they let play, kept on this device.
 *
 * [ListeningStats] knows what was listened to, but not what was turned away.
 * The AI Mix needs both: a song played to the end is a vote for more like it,
 * a song skipped in its first half minute is a vote against it, and an artist
 * skipped again and again is one to play less of. Counts only, by video id and
 * by lead artist, capped so the file stays small.
 */
object TasteMemory {

    private const val PREFS = "audiomix_taste"
    private const val SKIPS = "skips"
    private const val DONE = "done"
    private const val ARTIST_SKIPS = "artist_skips"
    private const val LIMIT = 3000

    private var prefs: SharedPreferences? = null
    private val json = Json { ignoreUnknownKeys = true }
    private val skips = HashMap<String, Int>()
    private val done = HashMap<String, Int>()
    private val artistSkips = HashMap<String, Int>()
    private val lock = Any()

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        synchronized(lock) {
            load(p, SKIPS, skips)
            load(p, DONE, done)
            load(p, ARTIST_SKIPS, artistSkips)
        }
    }

    /** Turned away within its first half minute. */
    fun skipped(song: Song) = synchronized(lock) {
        skips.merge(song.videoId, 1, Int::plus)
        artistKey(song)?.let { artistSkips.merge(it, 1, Int::plus) }
        save()
    }

    /** Played far enough to count as a play. Also forgives an old skip. */
    fun finished(song: Song) = synchronized(lock) {
        done.merge(song.videoId, 1, Int::plus)
        forgive(skips, song.videoId)
        artistKey(song)?.let { forgive(artistSkips, it) }
        save()
    }

    private fun forgive(map: HashMap<String, Int>, key: String) {
        val n = map[key] ?: return
        if (n <= 1) {
            map.remove(key)
        } else {
            map[key] = n - 1
        }
    }

    /** Every song this device has finished or skipped: songs the listener already knows. */
    fun knownIds(): Set<String> = synchronized(lock) { skips.keys + done.keys }

    fun skips(videoId: String): Int = synchronized(lock) { skips[videoId] ?: 0 }
    fun finishes(videoId: String): Int = synchronized(lock) { done[videoId] ?: 0 }
    fun artistSkips(song: Song): Int = synchronized(lock) { artistKey(song)?.let { artistSkips[it] } ?: 0 }

    fun artistKey(song: Song): String? =
        ListeningStats.primaryArtist(song.artist)?.lowercase()?.takeIf { it.isNotBlank() }

    private fun load(p: SharedPreferences, key: String, into: HashMap<String, Int>) {
        val raw = p.getString(key, null) ?: return
        runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrNull()?.let { into.putAll(it) }
    }

    private fun save() {
        val p = prefs ?: return
        listOf(skips, done, artistSkips).forEach { m ->
            if (m.size > LIMIT) m.entries.sortedBy { it.value }.take(m.size - LIMIT).forEach { m.remove(it.key) }
        }
        p.edit()
            .putString(SKIPS, json.encodeToString(skips.toMap()))
            .putString(DONE, json.encodeToString(done.toMap()))
            .putString(ARTIST_SKIPS, json.encodeToString(artistSkips.toMap()))
            .apply()
    }
}
