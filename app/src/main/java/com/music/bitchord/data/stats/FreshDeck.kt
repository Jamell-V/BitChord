package com.music.bitchord.data.stats

import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.time.LocalDate
import kotlin.random.Random

/**
 * Audiomix: the songs for Tonight's deck — new releases you have never played,
 * picked the way Spotify's Release Radar and Discover Weekly pick them.
 *
 * 1. Your artists. The artists you play most this month and all time, weighted
 *    by plays (Release Radar starts from who you follow and play).
 * 2. Their neighbours. Each artist page lists "Fans might also like". An artist
 *    that several of your favourites point to is one your taste as a whole
 *    agrees on, so it scores higher — the collaborative-filtering step
 *    Discover Weekly is known for.
 * 3. Fresh releases only. From your artists and their neighbours, the singles
 *    and albums dated this year or last; older catalogue is left out.
 * 4. A song or two from each, never one you have played (by id or by the same
 *    title and artist) and nothing you keep skipping.
 * 5. Ranked by newness, how much you like the artist (or how many of your
 *    artists point to them), and a little chance, then spread so the same
 *    artist never comes twice in a row and at most twice in the deck.
 */
object FreshDeck {

    data class Pick(val song: Song, val year: Int)

    suspend fun build(limit: Int = 40, round: Int = 0, exclude: Set<String> = emptySet()): Result<List<Pick>> = withContext(Dispatchers.IO) {
        runCatching {
            val thisYear = LocalDate.now().year
            val month = ListeningStats.summary(ReplayPeriod.THIS_MONTH)
            val all = ListeningStats.summary(ReplayPeriod.ALL_TIME)

            // 1. Your artists, by weight.
            val weight = LinkedHashMap<String, Double>()
            val ids = HashMap<String, String?>()
            month.artists.take(40).forEach { a -> weight.merge(a.title.lowercase(), 2.0 + a.plays * 0.3, Double::plus); ids.putIfAbsent(a.title.lowercase(), a.browseId) }
            all.artists.take(60).forEach { a -> weight.merge(a.title.lowercase(), 1.0 + a.plays * 0.05, Double::plus); ids.putIfAbsent(a.title.lowercase(), a.browseId) }
            if (weight.isEmpty()) throw SmartMix.NoHistory()
            // Each round reaches further down your artists, so a new round finds new songs.
            val ordered = weight.entries.sortedByDescending { it.value }
            val seeds = (ordered.drop(round * 7).take(7).ifEmpty { ordered.shuffled().take(7) })

            val gate = Semaphore(4)
            suspend fun page(name: String, id: String?) = gate.withPermit {
                val browseId = id ?: YtMusicRepository.findArtistPageId(name).getOrNull() ?: return@withPermit null
                YtMusicRepository.artistLanding(browseId).getOrNull()
            }

            val seedPages = coroutineScope { seeds.map { (n, _) -> async { n to page(n, ids[n]) } }.awaitAll() }

            // 2. Neighbours: how many of your artists point to each.
            val known = weight.keys
            val votes = HashMap<String, Double>()
            val neighbourIds = HashMap<String, String>()
            seedPages.forEach { (n, p) ->
                p?.sections?.filter { it.isRelated() }?.flatMap { it.items }?.forEach { item ->
                    val key = item.title.lowercase()
                    val id = item.browseId ?: return@forEach
                    if (key in known) return@forEach
                    votes.merge(key, weight[n] ?: 1.0, Double::plus)
                    neighbourIds.putIfAbsent(key, id)
                }
            }
            val neighbours = votes.entries.sortedByDescending { it.value * Random.nextDouble(0.85, 1.15) }.take(10)
            val neighbourPages = coroutineScope { neighbours.map { (n, _) -> async { n to page(n, neighbourIds[n]) } }.awaitAll() }

            // 3. Fresh releases from both.
            data class Release(val item: ShelfItem, val year: Int, val single: Boolean, val affinity: Double)
            val releases = ArrayList<Release>()
            fun collect(name: String, p: com.music.bitchord.data.model.ArtistPage?, affinity: Double) {
                p?.sections?.filter { it.isReleases() }?.forEach { shelf ->
                    val single = shelf.title.contains("single", true) || shelf.title.contains("EP", false)
                    shelf.items.forEach { item ->
                        val year = yearOf(item.subtitle) ?: return@forEach
                        if (year >= thisYear - 1 - round / 4 && item.browseId != null) releases += Release(item, year, single, affinity)
                    }
                }
            }
            seedPages.forEach { (n, p) -> collect(n, p, 1.0 + (weight[n] ?: 0.0) / 10.0) }
            neighbourPages.forEach { (n, p) -> collect(n, p, 0.8 + (votes[n] ?: 0.0) / 8.0) }
            val chosen = releases.distinctBy { it.item.browseId }
                .sortedWith(compareByDescending<Release> { it.year }.thenByDescending { it.affinity })
                .take(30)

            // 4. A song or two from each, unheard.
            val heardIds = all.songs.map { it.song.videoId }.toHashSet() + TasteMemory.knownIds() + exclude
            val heardKeys = all.songs.map { key(it.song) }.toHashSet()
            val found = coroutineScope {
                chosen.map { r ->
                    async {
                        gate.withPermit {
                            val songs = YtMusicRepository.browseSongs(r.item.browseId!!).getOrNull()?.songs.orEmpty()
                            songs.filter { it.videoId !in heardIds && key(it) !in heardKeys && TasteMemory.skips(it.videoId) == 0 }
                                .take(if (r.single) 1 else 2)
                                .map { s ->
                                    val sc = (if (r.year == thisYear) 2.0 else 1.0) * r.affinity *
                                        Random.nextDouble(0.85, 1.15) / (1.0 + 0.3 * TasteMemory.artistSkips(s))
                                    Triple(s.copy(thumbnailUrl = s.thumbnailUrl ?: r.item.thumbnailUrl), r.year, sc)
                                }
                        }
                    }
                }.awaitAll().flatten()
            }

            // 5. Rank and spread.
            val perArtist = HashMap<String?, Int>()
            // Newest year first: this year's songs lead, last year's only fill in
            // when this year has fewer than a deck's worth. Within a year, by score.
            val thisYears = found.count { it.second == thisYear }
            val ranked = found
                .filter { it.first.videoId !in exclude }
                .filter { it.second == thisYear || thisYears < 15 || round > 0 }
                .sortedWith(compareByDescending<Triple<Song, Int, Double>> { it.second }.thenByDescending { it.third })
                .distinctBy { key(it.first) }
                .filter { (s, _, _) -> (perArtist.merge(TasteMemory.artistKey(s), 1, Int::plus) ?: 1) <= 2 }
                .take(limit)
            ranked.map { Pick(it.first, it.second) }.groupBy { it.year }.toSortedMap(compareByDescending { it })
                .values.flatMap { spread(it) }
        }
    }

    private fun HomeShelf.isRelated() = title.contains("fans might", true) || title.contains("similar", true) || title.contains("also like", true)
    private fun HomeShelf.isReleases() = title.contains("album", true) || title.contains("single", true) || title.contains("EP", false) || title.contains("release", true)

    private fun yearOf(text: String): Int? = Regex("""\b(19|20)\d{2}\b""").find(text)?.value?.toIntOrNull()

    private fun key(s: Song): String =
        s.title.lowercase().replace(Regex("""\s*[(\[].*?[)\]]"""), "").replace(Regex("[^a-z0-9]"), "") +
            "|" + (TasteMemory.artistKey(s) ?: "")

    private fun spread(list: List<Pick>): List<Pick> {
        val out = list.toMutableList()
        for (i in 1 until out.size) {
            if (TasteMemory.artistKey(out[i].song) != TasteMemory.artistKey(out[i - 1].song)) continue
            val j = (i + 1 until out.size).firstOrNull {
                TasteMemory.artistKey(out[it].song) != TasteMemory.artistKey(out[i - 1].song)
            } ?: continue
            out.add(i, out.removeAt(j))
        }
        return out
    }
}

/**
 * Audiomix: Home's hold on the fresh deck — built once, and topped up with
 * another round whenever the cards near the end, so the deck never runs dry.
 */
class FreshDeckHolder(private val scope: kotlinx.coroutines.CoroutineScope) {
    var picks by androidx.compose.runtime.mutableStateOf<List<FreshDeck.Pick>>(emptyList())
        private set
    val songs: List<Song> get() = picks.map { it.song }
    val years: Map<String, Int> get() = picks.associate { it.song.videoId to it.year }
    private var loading = false
    private var round = 0

    /**
     * Adds another round of songs. Every song ever dealt is kept out of later
     * rounds — by id and by title and artist — so nothing ever comes back. A
     * round that finds nothing new tries the next one straight away.
     */
    fun load() {
        if (loading) return
        loading = true
        scope.launch {
            var tries = 0
            while (tries < 4) {
                val have = picks.map { it.song.videoId }.toHashSet()
                val names = picks.map { it.song.title.lowercase() + "|" + it.song.artist.lowercase() }.toHashSet()
                val more = FreshDeck.build(round = round++, exclude = have).getOrNull().orEmpty()
                    .filter { it.song.videoId !in have && (it.song.title.lowercase() + "|" + it.song.artist.lowercase()) !in names }
                if (more.isNotEmpty()) { picks = picks + more; break }
                tries++
            }
            loading = false
        }
    }

    private var warmJob: kotlinx.coroutines.Job? = null
    private val warmed = HashSet<String>()

    /**
     * Gets the stream for the front card [front] and the one after it ready ahead of time, so a
     * tap or a shuffle starts playing at once instead of waiting on the lookup. One at a time and
     * after a short wait, so it never competes with the song that is starting now.
     */
    fun warm(front: Int) {
        warmJob?.cancel()
        warmJob = scope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(WARM_DELAY_MS)
            for (i in front..front + 1) {
                val id = songs.getOrNull(i)?.videoId ?: continue
                if (id in warmed) continue
                runCatching { com.music.bitchord.data.innertube.StreamResolver.resolve(id) }
                    .onSuccess { warmed += id }
            }
        }
    }

    private companion object {
        const val WARM_DELAY_MS = 4_000L
    }
}
