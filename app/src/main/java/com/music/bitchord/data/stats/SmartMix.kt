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
 * Audiomix AI Mix: new songs, chosen from this device's own listening.
 *
 * Only songs the listener has never played. The history is used to learn their
 * taste, not to repeat it:
 *
 * 1. Taste. Every song in the listening history gets a weight: plays and minutes
 *    this month count most, all-time plays count too, songs played to the end
 *    count more, and songs or artists the listener keeps skipping count less
 *    ([TasteMemory]).
 * 2. Seeds. Up to eight songs are drawn by that weight, at most two per artist,
 *    so the mix covers the whole of the listener's taste rather than one corner.
 * 3. Sound-alikes. For each seed, YouTube Music's own station: the songs it
 *    judges closest in sound, era, mood and style to that one song.
 * 4. Agreement. A new song that turns up in the stations of several different
 *    favourites matches the listener's taste as a whole, not just one song, so
 *    it scores much higher. Higher in a station scores higher. Artists the
 *    listener already plays score a little higher; skipped songs and much-skipped
 *    artists lower.
 * 5. Anything already played — by id or by the same title and artist — is left
 *    out, the rest ordered by score with no artist twice in a row. Automix then
 *    times and blends every transition.
 *
 * It learns simply by being used: every play and skip changes the next mix.
 */
object SmartMix {

    const val NAME = "AI Mix"

    class NoHistory : IllegalStateException("No listening history yet")

    /**
     * What Home shows: [picks] for the big cards at the top — mostly new finds
     * with a few favourites mixed in — and [mix], the Song Mix list, new songs only.
     */
    data class HomeMix(val picks: List<Song>, val mix: List<Song>)

    /**
     * [account] is what the listener's YouTube Music account already shows them —
     * Home feed songs — and [accountHeard] the ones it says they have played
     * (Listen again, Recents). Used alongside this phone's own history, and on
     * their own on a fresh install, so the mix is never empty for lack of plays.
     */
    suspend fun buildHome(
        account: List<Song> = emptyList(),
        accountHeard: Set<String> = emptySet(),
    ): Result<HomeMix> = withContext(Dispatchers.IO) {
        runCatching {
            val (liked, discoveries) = compute(70, account, accountHeard)
            val pickNew = discoveries.take(9)
            val favourites = pickSeeds(liked, 3)
            val picks = ArrayList<Song>()
            val n = ArrayDeque(pickNew)
            val f = ArrayDeque(favourites)
            var i = 0
            while (n.isNotEmpty() || f.isNotEmpty()) {
                val fav = i % 4 == 2 && f.isNotEmpty()
                picks += if (fav || n.isEmpty()) f.removeFirst() else n.removeFirst()
                i++
            }
            // Settings → Customize: how long the Song Mix is, and whether a few
            // favourites are mixed in among the new songs.
            var mixList = discoveries.drop(pickNew.size).take(com.music.bitchord.ui.Customize.songMixLength())
            if (com.music.bitchord.ui.Customize.discovery.value == 1) {
                val favs = ArrayDeque(pickSeeds(liked, mixList.size / 4))
                mixList = mixList.flatMapIndexed { i, s -> if (i % 4 == 3 && favs.isNotEmpty()) listOf(favs.removeFirst(), s) else listOf(s) }
            }
            val mix = spreadArtists(mixList)
            HomeMix(
                picks = picks.map { it.copy(radioName = PICKS_NAME, playbackSource = PICKS_NAME) },
                mix = mix.map { it.copy(radioName = NAME, playbackSource = NAME) },
            )
        }
    }

    const val PICKS_NAME = "Picks"

    const val DJ_NAME = "AI DJ"

    /**
     * Audiomix AI DJ: the single best new song of each artist the listener's
     * taste points to, best artist first. "New" means never played on this
     * phone or the account and not in the liked songs — [liked] are used to
     * learn taste and then left out, like everything already heard.
     */
    suspend fun buildDj(
        account: List<Song>,
        accountHeard: Set<String>,
        liked: List<Song>,
        limit: Int = 30,
    ): Result<List<Song>> = withContext(Dispatchers.IO) {
        runCatching {
            val likedIds = liked.map { it.videoId }.toSet()
            val (_, ranked) = compute(
                limit = limit * 4,
                account = (account + liked).distinctBy { it.videoId },
                accountHeard = accountHeard + likedIds,
            )
            val likedKeys = liked.map(::songKey).toHashSet()
            ranked
                .filter { it.videoId !in likedIds && songKey(it) !in likedKeys }
                .distinctBy { TasteMemory.artistKey(it) ?: it.videoId }
                .take(limit)
                .map { it.copy(radioName = DJ_NAME, playbackSource = DJ_NAME) }
        }
    }

    suspend fun build(limit: Int = 50): Result<List<Song>> = withContext(Dispatchers.IO) {
        runCatching {
            spreadArtists(compute(limit).second).map { it.copy(radioName = NAME, playbackSource = NAME) }
        }
    }

    /** The listener's weighted favourites and the ranked new finds. */
    private suspend fun compute(
        limit: Int,
        account: List<Song> = emptyList(),
        accountHeard: Set<String> = emptySet(),
    ): Pair<List<Pair<Song, Double>>, List<Song>> {
        run {
            val month = ListeningStats.summary(ReplayPeriod.THIS_MONTH)
            val all = ListeningStats.summary(ReplayPeriod.ALL_TIME)

            val history = HashMap<String, Song>()
            val weight = HashMap<String, Double>()
            all.songs.forEach { r ->
                history[r.song.videoId] = r.song
                weight.merge(r.song.videoId, r.plays * 0.5 + r.ms / 600_000.0, Double::plus)
            }
            month.songs.forEach { r ->
                history[r.song.videoId] = r.song
                weight.merge(r.song.videoId, r.plays * 2.0 + r.ms / 300_000.0, Double::plus)
            }
            val liked = weight.mapNotNull { (id, w) ->
                val song = history[id] ?: return@mapNotNull null
                val skips = TasteMemory.skips(id)
                if (skips >= 3) return@mapNotNull null
                val bonus = 1.0 + 0.2 * TasteMemory.finishes(id).coerceAtMost(10)
                song to w * bonus / (1.0 + skips + 0.3 * TasteMemory.artistSkips(song))
            }.filter { it.second > 0.0 }.toMutableList()
            // The account's own songs count too: played ones strongly, the rest
            // (what YouTube already recommends) lightly.
            account.distinctBy { it.videoId }.forEach { song ->
                if (song.videoId in weight || TasteMemory.skips(song.videoId) >= 3) return@forEach
                liked += song to if (song.videoId in accountHeard) 1.5 else 0.6
            }
            if (liked.isEmpty()) throw NoHistory()

            // Everything already heard, by id and by "title|artist" so another
            // upload of the same song does not sneak back in.
            val heardIds = history.keys + TasteMemory.knownIds() + accountHeard
            val heardKeys = (history.values + account.filter { it.videoId in accountHeard }).map(::songKey).toHashSet()

            val favouriteArtists = (month.artists.take(20) + all.artists.take(20))
                .map { it.title.lowercase() }
                .toSet()

            val seeds = pickSeeds(liked, 12)
            // Songs YouTube already put in front of the listener are not new finds either.
            val shownIds = account.map { it.videoId }.toSet()
            val stations = coroutineScope {
                seeds.map { seed -> async { YtMusicRepository.radio(seed.videoId).getOrNull().orEmpty() } }.awaitAll()
            }

            val found = LinkedHashMap<String, Song>()
            val score = HashMap<String, Double>()
            val agreement = HashMap<String, Int>()
            stations.forEach { station ->
                val size = station.size.coerceAtLeast(1)
                station.forEachIndexed { i, s ->
                    if (s.videoId in heardIds || s.videoId in shownIds || songKey(s) in heardKeys) return@forEachIndexed
                    found.putIfAbsent(s.videoId, s)
                    agreement.merge(s.videoId, 1, Int::plus)
                    score.merge(s.videoId, 0.6 * (1.0 - i.toDouble() / size), Double::plus)
                }
            }
            // Audiomix: a second step, the stations of the strongest new finds, so the mix
            // reaches songs a little further from the listener's usual ones, still in their taste.
            val hop = agreement.entries.sortedByDescending { it.value }.take(4).map { it.key }
            val second = coroutineScope {
                hop.map { id -> async { YtMusicRepository.radio(id).getOrNull().orEmpty() } }.awaitAll()
            }
            second.forEach { station ->
                val size = station.size.coerceAtLeast(1)
                station.forEachIndexed { i, s ->
                    if (s.videoId in heardIds || s.videoId in shownIds || songKey(s) in heardKeys) return@forEachIndexed
                    found.putIfAbsent(s.videoId, s)
                    score.merge(s.videoId, 0.35 * (1.0 - i.toDouble() / size), Double::plus)
                    if (s.videoId !in agreement) agreement[s.videoId] = 0
                }
            }
            val ranked = found.values.mapNotNull { s ->
                val skips = TasteMemory.skips(s.videoId)
                if (skips >= 1) return@mapNotNull null
                val agree = (agreement[s.videoId] ?: 1).coerceAtLeast(0)
                var sc = (score[s.videoId] ?: 0.0) + 1.6 * agree
                if (TasteMemory.artistKey(s) in favouriteArtists) sc += 0.6
                sc -= 0.4 * TasteMemory.artistSkips(s)
                s to sc * Random.nextDouble(0.9, 1.1)
            }.sortedByDescending { it.second }
                .map { it.first }
                .distinctBy(::songKey)
                .take(limit)

            return liked to ranked
        }
    }

    private fun songKey(s: Song): String =
        s.title.lowercase().replace(Regex("""\s*[(\[].*?[)\]]"""), "").replace(Regex("[^a-z0-9]"), "") +
            "|" + (TasteMemory.artistKey(s) ?: "")

    /** Draws up to [n] seeds by weight, no more than two from one artist. */
    private fun pickSeeds(pool: List<Pair<Song, Double>>, n: Int): List<Song> {
        val left = pool.toMutableList()
        val out = ArrayList<Song>()
        val perArtist = HashMap<String?, Int>()
        while (out.size < n && left.isNotEmpty()) {
            var r = Random.nextDouble() * left.sumOf { it.second }
            val i = left.indexOfFirst { r -= it.second; r <= 0 }.let { if (it < 0) left.lastIndex else it }
            val song = left.removeAt(i).first
            val artist = TasteMemory.artistKey(song)
            if ((perArtist[artist] ?: 0) >= 2) continue
            perArtist.merge(artist, 1, Int::plus)
            out += song
        }
        return out
    }

    /** Moves a song forward so the same lead artist never plays twice in a row. */
    private fun spreadArtists(songs: List<Song>): List<Song> {
        val list = songs.toMutableList()
        for (i in 1 until list.size) {
            if (TasteMemory.artistKey(list[i]) != TasteMemory.artistKey(list[i - 1])) continue
            val j = (i + 1 until list.size).firstOrNull {
                TasteMemory.artistKey(list[it]) != TasteMemory.artistKey(list[i - 1])
            } ?: continue
            list.add(i, list.removeAt(j))
        }
        return list
    }
}
