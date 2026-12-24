package com.music.bitchord.data.stats

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Audiomix: what this listener has already heard, and how much they like each artist,
 * so the radio and AutoPlay can play only songs that are new to them, picked by taste.
 *
 * "Heard" is anything this phone has played, finished or skipped, by id and by title
 * and artist (another upload of the same song is not new). Artists are weighted by
 * how long they have been listened to; much-skipped ones count against a song.
 */
object NewToYou {

    class Index(val ids: Set<String>, val keys: Set<String>, val artists: Map<String, Double>)

    @Volatile private var cached: Pair<Long, Index>? = null
    private const val FRESH_MS = 5 * 60_000L

    /** Forget the cached index, after a play has been recorded. */
    fun invalidate() { cached = null }

    suspend fun index(): Index = withContext(Dispatchers.IO) {
        cached?.takeIf { System.currentTimeMillis() - it.first < FRESH_MS }?.second?.let { return@withContext it }
        val all = ListeningStats.summary(ReplayPeriod.ALL_TIME)
        val ids = HashSet<String>()
        val keys = HashSet<String>()
        all.songs.forEach { r -> ids += r.song.videoId; keys += key(r.song) }
        ids += TasteMemory.knownIds()
        val top = all.artists.firstOrNull()?.ms?.coerceAtLeast(1L) ?: 1L
        val artists = all.artists.associate { it.title.lowercase() to it.ms.toDouble() / top }
        Index(ids, keys, artists).also { cached = System.currentTimeMillis() to it }
    }

    fun isHeard(s: Song, idx: Index): Boolean = s.videoId in idx.ids || key(s) in idx.keys

    /**
     * The songs in [candidates] this listener has never heard, best for their taste first.
     * The station's own order counts most (it is how close the song is to the seed);
     * an artist they already love lifts a song, a much-skipped artist sinks it.
     */
    fun rank(candidates: List<Song>, idx: Index): List<Song> {
        val n = candidates.size.coerceAtLeast(1)
        return candidates.asSequence()
            .distinctBy { it.videoId }
            .filterNot { isHeard(it, idx) }
            .filter { TasteMemory.skips(it.videoId) == 0 }
            .mapIndexed { i, s ->
                val artist = TasteMemory.artistKey(s)
                var score = 1.0 - i.toDouble() / n
                score += 0.5 * (idx.artists[artist] ?: 0.0)
                score -= 0.25 * TasteMemory.artistSkips(s)
                s to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinctBy(::key)
            .toList()
    }

    fun key(s: Song): String =
        s.title.lowercase().replace(Regex("""\s*[(\[].*?[)\]]"""), "").replace(Regex("[^a-z0-9]"), "") +
            "|" + (TasteMemory.artistKey(s) ?: "")
}
