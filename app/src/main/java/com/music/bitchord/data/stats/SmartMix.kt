package com.music.bitchord.data.stats

import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Audiomix AI Mix: a queue built from this device's own listening.
 *
 * 1. Taste. Every song in the listening history gets a weight: plays and minutes
 *    this month count most, all-time plays count too, and songs the listener
 *    keeps skipping ([TasteMemory]) are pushed down or left out.
 * 2. Seeds. A handful of songs are drawn by that weight (so the mix is different
 *    every time, but always leans to what is played most).
 * 3. Discovery. YouTube Music's own station for each seed is fetched. A song that
 *    turns up in several of them, near the top, by an artist the listener already
 *    plays, scores higher; skipped songs and much-skipped artists score lower.
 * 4. Blend. Roughly one favourite to every two new finds, never the same artist
 *    twice in a row. The player's Automix then times and blends the transitions.
 *
 * It learns simply by being used: every play and skip changes the weights the
 * next mix is built from. Nothing leaves the device except the station requests.
 */
object SmartMix {

    const val NAME = "AI Mix"

    class NoHistory : IllegalStateException("No listening history yet")

    suspend fun build(limit: Int = 40): Result<List<Song>> = withContext(Dispatchers.IO) {
        runCatching {
            val month = ListeningStats.summary(ReplayPeriod.THIS_MONTH)
            val all = ListeningStats.summary(ReplayPeriod.ALL_TIME)

            val known = HashMap<String, Song>()
            val weight = HashMap<String, Double>()
            all.songs.forEach { r ->
                known[r.song.videoId] = r.song
                weight.merge(r.song.videoId, r.plays * 0.5 + r.ms / 600_000.0, Double::plus)
            }
            month.songs.forEach { r ->
                known[r.song.videoId] = r.song
                weight.merge(r.song.videoId, r.plays * 2.0 + r.ms / 300_000.0, Double::plus)
            }
            val liked = weight.mapNotNull { (id, w) ->
                val song = known[id] ?: return@mapNotNull null
                val skips = TasteMemory.skips(id)
                if (skips >= 3) return@mapNotNull null
                val bonus = 1.0 + 0.2 * TasteMemory.finishes(id).coerceAtMost(10)
                song to w * bonus / (1.0 + skips + 0.3 * TasteMemory.artistSkips(song))
            }.filter { it.second > 0.0 }
            if (liked.isEmpty()) throw NoHistory()

            val favouriteArtists = (month.artists.take(15) + all.artists.take(15))
                .map { it.title.lowercase() }
                .toSet()

            val seeds = weightedPick(liked, 5)
            val stations = coroutineScope {
                seeds.map { seed -> async { YtMusicRepository.radio(seed.videoId).getOrNull().orEmpty() } }.awaitAll()
            }

            val score = HashMap<String, Double>()
            val found = LinkedHashMap<String, Song>()
            stations.forEach { station ->
                val size = station.size.coerceAtLeast(1)
                station.forEachIndexed { i, s ->
                    if (s.videoId in known || seeds.any { it.videoId == s.videoId }) return@forEachIndexed
                    found.putIfAbsent(s.videoId, s)
                    score.merge(s.videoId, 1.0 + 0.6 * (1.0 - i.toDouble() / size), Double::plus)
                }
            }
            val discoveries = found.values.mapNotNull { s ->
                val skips = TasteMemory.skips(s.videoId)
                if (skips >= 2) return@mapNotNull null
                var sc = score[s.videoId] ?: 0.0
                if (TasteMemory.artistKey(s) in favouriteArtists) sc += 0.8
                sc -= 1.5 * skips + 0.3 * TasteMemory.artistSkips(s)
                s to sc * Random.nextDouble(0.85, 1.15)
            }.sortedByDescending { it.second }.map { it.first }

            val favourites = weightedPick(liked, (limit * 0.35).toInt().coerceAtLeast(3))

            val blended = ArrayList<Song>()
            val f = ArrayDeque(favourites)
            val d = ArrayDeque(discoveries)
            var turn = 0
            while (blended.size < limit && (f.isNotEmpty() || d.isNotEmpty())) {
                val wantFavourite = turn % 3 == 0
                val from = if ((wantFavourite && f.isNotEmpty()) || d.isEmpty()) f else d
                blended += from.removeFirst()
                turn++
            }
            spreadArtists(blended.distinctBy { it.videoId }).map {
                it.copy(radioName = NAME, playbackSource = NAME)
            }
        }
    }

    /** Draws [n] different songs, each chosen with a chance in proportion to its weight. */
    private fun weightedPick(pool: List<Pair<Song, Double>>, n: Int): List<Song> {
        val left = pool.toMutableList()
        val out = ArrayList<Song>()
        while (out.size < n && left.isNotEmpty()) {
            var r = Random.nextDouble() * left.sumOf { it.second }
            val i = left.indexOfFirst { r -= it.second; r <= 0 }.let { if (it < 0) left.lastIndex else it }
            out += left.removeAt(i).first
        }
        return out
    }

    /** Moves a song forward or back so the same lead artist never plays twice in a row. */
    private fun spreadArtists(songs: List<Song>): List<Song> {
        val list = songs.toMutableList()
        for (i in 1 until list.size) {
            if (TasteMemory.artistKey(list[i]) != TasteMemory.artistKey(list[i - 1])) continue
            val j = (i + 1 until list.size).firstOrNull {
                TasteMemory.artistKey(list[it]) != TasteMemory.artistKey(list[i - 1])
            } ?: continue
            val moved = list.removeAt(j)
            list.add(i, moved)
        }
        return list
    }
}
