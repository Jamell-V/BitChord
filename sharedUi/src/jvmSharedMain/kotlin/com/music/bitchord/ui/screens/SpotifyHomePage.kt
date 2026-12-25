package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.ContentFilter
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.pillCorner
import com.music.bitchord.ui.components.GridEntry
import com.music.bitchord.ui.components.GridPair
import com.music.bitchord.ui.components.ViewSwitch
import com.music.bitchord.ui.components.LikedMusicArt
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.fittedWidth
import com.music.bitchord.ui.components.longPressMenuClickable
import com.music.bitchord.ui.discover.DiscoverEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Audiomix: Home laid out as on Spotify — the pinned photo and chips, the quick grid,
 * then the same run of sections and card kinds, with audiobooks near the bottom.
 * Titles always wrap in full, and every row holds a whole number of cards.
 */

private val Green = Color(0xFF1ED760)
private val BigCard = 172.dp
private val SmallCard = 110.dp

/** Found once per app run. */
private val found = mutableStateMapOf<String, List<SearchResult>>()
private val stations = mutableStateMapOf<String, List<Song>>()
private val ownPlaylists = mutableStateMapOf<Int, List<ShelfItem>>()

/** Searches outlive a redraw of Home, so a change to what is wanted never cancels one half way. */
private val fetching = CoroutineScope(SupervisorJob() + Dispatchers.Main)
private val asked = mutableSetOf<String>()
/** Searches that came back with nothing after every try, so the page can offer to try again. */
private val failed = mutableStateMapOf<String, Boolean>()
/** A few at a time: asked for all at once, some searches fail and their section never shows. */
private val turns = Semaphore(4)

/** Runs [key]'s search once; a failed or empty one may be asked again later. */
private fun fetch(key: String) {
    if (key in found || !asked.add(key)) return
    failed.remove(key)
    fetching.launch {
        val filter = when (key.first()) {
            'a' -> SearchFilter.ALBUMS
            'r' -> SearchFilter.ARTISTS
            'p' -> SearchFilter.PLAYLISTS
            's' -> SearchFilter.SONGS
            else -> SearchFilter.VIDEOS
        }
        var tries = 0
        while (key !in found && tries < 3) {
            if (tries > 0) delay(2000L * tries)
            suspend fun ask() = ContentFilter.results(YtMusicRepository.search(key.drop(2), filter).getOrNull().orEmpty())
            val result = if (key.first() == 'v') ask() else turns.withPermit { ask() }
            if (result.isNotEmpty()) found[key] = result
            tries++
        }
        if (key !in found) failed[key] = true
        asked.remove(key)
    }
}

/** One card: a song to play, or an album, artist or playlist to open. */
private class Card(
    val key: String,
    val title: String,
    val subtitle: String,
    val art: String?,
    val label: String? = null,
    val round: Boolean = false,
    val item: ShelfItem,
    val song: Song? = null,
)

private fun Song.card(label: String? = null) = Card(
    videoId, title, artist, thumbnailUrl, label,
    item = ShelfItem(title, artist, thumbnailUrl, videoId, null), song = this,
)

private fun ShelfItem.card(label: String? = null, round: Boolean = false) = Card(
    videoId ?: browseId ?: title, title, subtitle, thumbnailUrl, label, round, item = this,
)

private fun albums(query: String): List<Card> = found["a:$query"].orEmpty().mapNotNull {
    (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ALBUM }?.let { b ->
        val by = b.subtitle.split("\u2022").map { p -> p.trim() }.filter { p -> p.isNotEmpty() }
        val kind = by.firstOrNull { p -> p == "Album" || p == "Single" || p == "EP" } ?: "Album"
        ShelfItem(b.title, by.firstOrNull { p -> p != kind && p.toIntOrNull() == null }.orEmpty(), b.thumbnailUrl, null, b.browseId).card(kind)
    }
}

private fun artists(query: String): List<Card> = found["r:$query"].orEmpty().mapNotNull {
    (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ARTIST }?.let { b ->
        ShelfItem(b.title, "", b.thumbnailUrl, null, b.browseId).card("Artist", round = true)
    }
}

private fun playlists(query: String): List<Card> = found["p:$query"].orEmpty().mapNotNull {
    (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.PLAYLIST }?.let { b ->
        ShelfItem(b.title, "Playlist", b.thumbnailUrl, null, b.browseId).card()
    }
}

private fun spoken(query: String): List<Song> = spokenOrSongs("v:$query")

private fun spokenOrSongs(key: String): List<Song> = found[key].orEmpty().mapNotNull {
    when (it) {
        is SearchResult.Track -> it.song
        is SearchResult.TopTrack -> it.song
        else -> null
    }
}

private fun firstName(artist: String) = artist.substringBefore(",").substringBefore("&").substringBefore("\u2022").trim()

private fun names(songs: List<Song>, max: Int = 3): String {
    val all = songs.map { firstName(it.artist) }.filter { it.isNotBlank() }.distinct()
    return all.take(max).joinToString(", ") + if (all.size > max) " and more" else ""
}

/** One section of the page. */
private class Section(val id: String, val body: @Composable () -> Unit)

@Composable
internal fun SpotifyHomePage(
    listState: LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    refreshing: Boolean,
    feed: List<HomeShelf>,
    pool: List<Song>,
    picks: List<Song>,
    newReleases: List<Song>,
    newToYou: List<Song>,
    yearInMusic: com.music.bitchord.ui.YearInMusic?,
    listenerName: String?,
    signedIn: Boolean,
    avatarUrl: String?,
    onProfile: () -> Unit,
    headerExtra: @Composable () -> Unit,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShowRecents: () -> Unit,
    signIn: (@Composable () -> Unit)?,
    yearCard: (@Composable () -> Unit)?,
) {
    val chosen by HomeFilter.chosen.collectAsState()
    val hidden by com.music.bitchord.ui.HomeEdits.hidden.collectAsState()
    val order by com.music.bitchord.ui.HomeEdits.order.collectAsState()
    val discoverCovers by DiscoverEntry.covers.collectAsState()
    val custom = com.music.bitchord.ui.Customize
    val listView by custom.listView.collectAsState()
    // Each filter starts at its top, not wherever the last one had been scrolled to.
    var shownFilter by rememberSaveable { mutableIntStateOf(chosen) }
    LaunchedEffect(chosen) {
        if (shownFilter != chosen) listState.scrollToItem(0)
        shownFilter = chosen
    }

    val recentShelf = feed.firstOrNull {
        val t = it.title.lowercase()
        "recent" in t || "listen again" in t || "keep listening" in t
    }
    val history = yearInMusic?.songList?.mapNotNull { it.song }.orEmpty()
    val mine = (history + picks + pool + newReleases).distinctBy { it.videoId }
    // A new listener has little to go on: today's popular songs stand in until there is.
    val everySong = if (mine.size >= 12) mine else (mine + spokenOrSongs("s:top hits this week")).distinctBy { it.videoId }
    val topNames = (yearInMusic?.artistList?.map { it.name }.orEmpty() + everySong.map { firstName(it.artist) })
        .map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    fun artist(i: Int): String = topNames.getOrNull(i) ?: listOf("Top artists", "New artists", "Popular artists", "Rising artists", "Classic artists")[i % 5]
    val genre = yearInMusic?.genreList?.firstOrNull()?.first?.takeIf { yearInMusic?.genresFromArtists == false && it.isNotBlank() }
    val genreNames = (yearInMusic?.genreList?.takeIf { yearInMusic?.genresFromArtists == false }?.map { it.first }.orEmpty() + listOf("Pop", "Afrobeats", "Country", "Hip hop")).distinct().take(4)
    val moods = listOf("feel good", "workout", "chill", "road trip").map { "${genre ?: "Pop"} $it" }
    val decades = listOf("90s", "80s", "2000s", "70s").map { "$it ${genre ?: "hits"}" }
    val bookQueries = listOf("full audiobook", "full audiobook fiction", "self help audiobook full", "classic audiobook full", "business audiobook full")
    val showQueries = listOf("podcast full episode", "business podcast episode", "interview podcast episode", "comedy podcast episode", "history podcast episode")

    // Radio for the stations: seeded by one song from each of the top artists.
    val seeds = topNames.take(8).mapNotNull { n -> everySong.firstOrNull { firstName(it.artist).equals(n, true) } }

    fun seedName(i: Int): String = seeds.getOrNull(i)?.let { firstName(it.artist) } ?: artist(i)

    val wanted = buildList<String> {
        if (chosen == 3) bookQueries.forEach { add("v:$it") }
        if (chosen == 2) showQueries.forEach { add("v:$it") }
        add("s:top hits this week")
        add("v:${bookQueries[0]}"); add("v:${showQueries[0]}")
        repeat(4) { add("a:${artist(it)} album"); add("r:${artist(it)}") }
        repeat(3) { add("r:${seedName(it)}") }
        add("a:new album releases"); add("p:${artist(0)} mix"); add("p:${artist(1)} mix")
        (moods + decades).forEach { add("p:$it") }
        genreNames.forEach { add("p:$it mix") }
        add("a:new ${genre ?: "pop"} releases")
        add("v:${bookQueries[0]}"); add("v:${showQueries[0]}")
    }.distinct()
    LaunchedEffect(wanted) { wanted.forEach(::fetch) }
    LaunchedEffect(seeds.map { it.videoId }) {
        seeds.filter { it.videoId !in stations }.forEach { seed ->
            launch {
                val songs = YtMusicRepository.radio(seed.videoId).getOrNull().orEmpty()
                if (songs.isNotEmpty()) stations[seed.videoId] = songs
            }
        }
    }
    LaunchedEffect(signedIn, refreshing) {
        if (signedIn) YtMusicRepository.libraryPlaylists().getOrNull()?.let { ownPlaylists[0] = it }
    }

    // No card is shown twice on the page: each section takes only what is still unused.
    val used = HashSet<String>()
    fun take(cards: List<Card>, count: Int = 12): List<Card> =
        cards.asSequence().filter { it.key !in used }.distinctBy { it.key }.take(count).toList().onEach { used += it.key }

    fun open(card: Card, shelf: String, all: List<Card>) {
        val song = card.song
        if (song != null) {
            val songs = all.mapNotNull { it.song }
            onPlaySongs(songs, songs.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0))
        } else onItemClick(card.item, shelf)
    }
    val hold: (Card) -> Unit = { onItemLongPress?.invoke(it.item) }

    val sections = mutableListOf<Section>()
    val music = mutableListOf<Pair<String, List<Card>>>()
    fun row(title: String, cards: List<Card>, size: androidx.compose.ui.unit.Dp = BigCard, showAll: (() -> Unit)? = null, header: (@Composable () -> Unit)? = null, art: (@Composable (Card, Int) -> Unit)? = null, showTitle: Boolean = true) {
        if (cards.isEmpty()) return
        if (title != "Episodes you might like" && title != "Audiobooks for you") music += title to cards
        sections += Section(title) {
            Column {
                if (header != null) header() else Heading(title, showAll)
                ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                    items(cards, key = { it.key }) { card ->
                        val index = cards.indexOf(card)
                        val drawn: (@Composable () -> Unit)? = if (art != null) { { art(card, index) } } else null
                        CardView(card, fittedWidth(size), showTitle, drawn, { open(card, title, cards) }, { hold(card) })
                    }
                }
            }
        }
    }
    fun station(seed: Song?, title: String, name: String, colour: Color, id: String = title) {
        val songs = seed?.let { stations[it.videoId] } ?: return
        if (songs.size < 3) return
        used += "station:${seed.videoId}"
        sections += Section("station:$id") {
            Column {
                Heading(title)
                PreviewCard(
                    name = "$name Radio", by = "Audiomix", art = songs.first().thumbnailUrl,
                    count = songs.size, who = names(songs, 5), colour = colour,
                    onPlay = { onPlaySongs(songs, 0) },
                    onMore = { onItemLongPress?.invoke(songs.first().card().item) },
                )
            }
        }
    }
    fun more(i: Int): List<Card> = seeds.getOrNull(i)?.let { stations[it.videoId] }.orEmpty().let { songs ->
        songs.drop(1).distinctBy { firstName(it.artist) }.map { it.card("Single") }
    }

    // ---- the quick grid ----
    val liked = ShelfItem("Liked Songs", "Playlist", null, null, "VLLM").card()
    val downloaded = ShelfItem("Downloaded", "Playlist", null, null, "local:downloads").card()
    // YouTube's own "Liked Music" is the same list as Liked Songs, so it is never shown twice;
    // very long titles would not sit in a pill, and stay in Recents instead.
    fun tiles(cards: List<Card>) = cards.filterNot { it.isLikedMusic() }.filter { it.title.length <= 34 }.distinctBy { it.title.trim().lowercase() }
    val quick = listOf(liked, downloaded) + take(
        tiles(
            (recentShelf?.items.orEmpty().take(6).map { it.card() }) + ownPlaylists[0].orEmpty().take(3).map { it.card() } +
                albums("${artist(0)} album").take(2) + artists(artist(1)).take(1) + everySong.map { it.card() },
        ),
        6,
    )
    sections += Section("quick") { QuickGrid(quick) { open(it, "Home", quick) } }

    row("New releases for you", take(newReleases.map { it.card() } + albums("new album releases")))

    if (custom.showRecents.value != 0) {
        val recents = take((recentShelf?.items.orEmpty().map { it.card() } + history.map { it.card() }).filterNot { it.isLikedMusic() }, 12)
        row("Recents", recents, SmallCard, showAll = onShowRecents)
    }

    val mixes = buildHomeMixes(picks + pool + history + everySong)
    val mixCards = mixes.map { m ->
        Card(m.name, m.name, m.who, m.songs.first().thumbnailUrl, item = m.songs.first().card().item)
    }
    val madeTitle = "Made For " + (listenerName?.takeIf { it.isNotBlank() } ?: "You")
    sections += Section("Made For") {
        Column {
            Heading(madeTitle)
            ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                item(key = "discover") {
                    val card = Card("discover", "Discover", "New songs picked for you, each at its best part", discoverCovers.firstOrNull() ?: (newToYou + everySong).firstOrNull()?.thumbnailUrl, item = liked.item)
                    CardView(card, fittedWidth(BigCard), false, { BandArt(card.art, "Release Radar", Color(0xFF4B2BD6), Color.White) }, { DiscoverEntry.open.value = true }, {})
                }
                items(mixCards, key = { it.key }) { card ->
                    val index = mixCards.indexOf(card)
                    CardView(card, fittedWidth(BigCard), false, { BandArt(card.art, "Daily Mix %02d".format(index + 1), Color(0xFF00E5FF), Color.Black) }, { onPlaySongs(mixes[index].songs, 0) }, {})
                }
            }
        }
    }

    row("Albums featuring songs you like", take(albums("${artist(0)} album") + albums("${artist(1)} album"), 8))
    row("Jump back in", take(artists(artist(0)).take(1) + playlists("${artist(0)} mix").take(1) + artists(artist(2)).take(1) + playlists("${artist(1)} mix").take(1) + artists(artist(3)).take(1), 8))

    row("Episodes you might like", take(spoken("podcast full episode").map { it.card("Podcast") }, 8))

    fun avatarHeader(small: String, name: String): @Composable () -> Unit {
        val photo = artists(name).firstOrNull()
        return {
            AvatarHeading(small, name, photo?.art) { photo?.let { onItemClick(it.item, "Home") } }
        }
    }
    row("More like ${seedName(1)}", take(more(1), 10), header = avatarHeader("More like", seedName(1)))
    row("Albums by artists you follow", take(albums("${artist(2)} album") + albums("${artist(3)} album"), 8))

    station(seeds.getOrNull(0), "More like ${seedName(0)}", seedName(0), Color(0xFF2A2A2A))

    val radios = seeds.mapNotNull { seed -> stations[seed.videoId]?.takeIf { it.size >= 3 }?.let { seed to it } }
    if (radios.isNotEmpty()) {
        val cards = radios.map { (seed, songs) ->
            Card("radio:${seed.videoId}", firstName(seed.artist), names(songs), seed.thumbnailUrl, item = seed.card().item)
        }
        sections += Section("Recommended Stations") {
            Column {
                Heading("Recommended Stations")
                ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                    items(cards, key = { it.key }) { card ->
                        val index = cards.indexOf(card)
                        val songs = radios[index].second
                        val others = songs.filter { firstName(it.artist) != card.title }.distinctBy { firstName(it.artist) }
                        CardView(card, fittedWidth(BigCard), false, {
                            RadioArt(card.title, card.art, others.getOrNull(0)?.thumbnailUrl, others.getOrNull(1)?.thumbnailUrl, RadioColours[index % RadioColours.size])
                        }, { onPlaySongs(songs, 0) }, { hold(card) })
                    }
                }
            }
        }
    }

    if (custom.showPicks.value == 1) row("Recommended for today", take(picks.map { it.card() }))
    row("For fans of ${seedName(2)}", take(more(2), 10), header = avatarHeader("For fans of", seedName(2)))
    station(seeds.getOrNull(1), "More like ${seedName(1)} Radio", seedName(1), Color(0xFF6B332E))

    if (custom.showSongMix.value == 1) row("Top picks in new music", take(newToYou.map { it.card() }), showAll = { DiscoverEntry.open.value = true })

    row("Your playlists", take(ownPlaylists[0].orEmpty().map { it.card() }.filterNot { it.isLikedMusic() }))

    station(seeds.getOrNull(2), "Made for you", seedName(2), Color(0xFF59394A), "made-1")

    val throwbacks = take(decades.flatMap { playlists(it).take(1) }, 6)
    row("Throwback", throwbacks, showTitle = false, art = { card, index -> BigTextArt(card.art, decades.firstOrNull { d -> playlists(d).any { it.key == card.key } } ?: card.title) })

    val topMixes = genreNames.mapNotNull { g -> take(playlists("$g mix"), 1).firstOrNull()?.let { g to it } }
    row("Your top mixes", topMixes.map { it.second }, showTitle = false, art = { card, index ->
        StripeArt(card.art, "${topMixes[index].first} Mix", MixStripes[index % MixStripes.size])
    })

    station(seeds.getOrNull(3), "Made for you", seedName(3), Color(0xFF58310E), "made-2")

    row("${genre ?: "Pop"} for every mood", take(moods.flatMap { playlists(it).take(2) }, 8), showTitle = false, art = { card, _ ->
        BigTextArt(card.art, card.title)
    })

    // ---- audiobooks sit near the bottom ----
    row("Audiobooks for you", take(spoken("full audiobook").map { it.card("Audiobook") }, 10))
    row("New in ${genre ?: "Pop"}", take(albums("new ${genre ?: "pop"} releases"), 10))

    if (yearCard != null) sections += Section("year") { yearCard() }

    val groups: List<Pair<String, List<Card>>> = when (chosen) {
        1 -> listOf("Quick picks" to quick.drop(2)) + music        2 -> showQueries.mapIndexed { i, q ->
            listOf("Episodes you might like", "Business", "Interviews", "Comedy", "History")[i] to spoken(q).map { it.card("Podcast") }.distinctBy { it.key }.take(8)
        }
        3 -> bookQueries.mapIndexed { i, q ->
            listOf("Audiobooks for you", "Fiction", "Self help", "Classics", "Business")[i] to spoken(q).map { it.card("Audiobook") }.distinctBy { it.key }.take(8)
        }
        else -> emptyList()
    }.filter { it.second.isNotEmpty() }
    val filterKeys = when (chosen) {
        2 -> showQueries.map { "v:$it" }
        3 -> bookQueries.map { "v:$it" }
        else -> emptyList()
    }

    val shown: List<Section> = if (chosen == 0) {
        sections
            .filterNot { it.id.lowercase() in hidden }
            // The quick grid stays first; sections moved by hand go up or down from their place.
            .sortedByDescending { if (it.id == "quick") Int.MAX_VALUE else order[it.id.lowercase()] ?: 0 }
    } else buildList {
        if (groups.isNotEmpty()) add(Section("switch") {
            ViewSwitch(listView == 1, { com.music.bitchord.ui.CustomizeStore.set("list_view", if (it) 1 else 0) })
        })
        groups.forEach { (title, cards) ->
            add(Section("head:$title") { Heading(title) })
            if (listView == 1) cards.forEach { card ->
                add(Section("row:$title:${card.key}") { ListCard(card, { open(card, title, cards) }, { hold(card) }) })
            } else cards.chunked(2).forEach { pair ->
                add(Section("pair:$title:${pair.first().key}") {
                    GridPair(pair.map { card ->
                        GridEntry(
                            card.art, card.title, listOfNotNull(card.label, card.subtitle.takeIf { it.isNotBlank() }).joinToString(" \u2022 "),
                            round = card.round, onClick = { open(card, title, cards) }, onLongClick = { hold(card) },
                        )
                    })
                })
            }
        }
    }

    val page = shown.distinctBy { it.id }
    Column(Modifier.fillMaxSize()) {
        ChipsBar(chosen, avatarUrl, onProfile)
        if (refreshing) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = Green)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
            item(key = "extra") { headerExtra() }
            if (signIn != null) item(key = "sign-in") { signIn() }
            if (chosen > 0 && groups.isEmpty()) item(key = "finding") {
                val gaveUp = filterKeys.isNotEmpty() && filterKeys.all { it in failed }
                Text(
                    when {
                        gaveUp -> "Couldn't load. Tap to try again."
                        chosen == 2 -> "Finding podcasts\u2026"
                        chosen == 3 -> "Finding audiobooks\u2026"
                        else -> "Finding music\u2026"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = gaveUp) { filterKeys.forEach(::fetch) }.padding(32.dp),
                )
            }
            items(page, key = { it.id }) { section ->
                Box(Modifier.padding(bottom = if (chosen == 0) 28.dp else 0.dp)) {
                    if (chosen > 0 || section.id == "quick" || section.id == "year") section.body()
                    else com.music.bitchord.ui.components.HoldMenu(
                        title = section.id,
                        topBand = 44.dp,
                        actions = {
                            listOf(
                                com.music.bitchord.ui.components.HoldAction("Hide this section", icon = Icons.Rounded.VisibilityOff) { com.music.bitchord.ui.HomeEdits.hide(section.id) },
                                com.music.bitchord.ui.components.HoldAction("Move to the top", icon = Icons.Rounded.VerticalAlignTop) { com.music.bitchord.ui.HomeEdits.toTop(section.id) },
                                com.music.bitchord.ui.components.HoldAction("Move to the bottom", icon = Icons.Rounded.VerticalAlignBottom) { com.music.bitchord.ui.HomeEdits.toBottom(section.id) },
                            ) + if (com.music.bitchord.ui.HomeEdits.hidden.value.isNotEmpty()) {
                                listOf(com.music.bitchord.ui.components.HoldAction("Show hidden sections", icon = Icons.Rounded.Visibility) { com.music.bitchord.ui.HomeEdits.showAll() })
                            } else emptyList()
                        },
                    ) { section.body() }
                }
            }
        }
    }
}

private fun Card.isLikedMusic() = item.browseId == "LM" || item.browseId == "VLLM" || title.equals("Liked Music", true) || title.equals("Liked Songs", true)

/** A filtered page's card as a row. */
@Composable
private fun ListCard(card: Card, onClick: () -> Unit, onHold: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().longPressMenuClickable(onClick = onClick, onLongClick = onHold, markId = card.item.videoId)
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            card.art.artworkAt(226), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(if (card.round) CircleShape else appCorner(6)).background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(card.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
            val under = listOfNotNull(card.label, card.subtitle.takeIf { it.isNotBlank() }).joinToString(" \u2022 ")
            if (under.isNotEmpty()) Text(under, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun isLight() = MaterialTheme.colorScheme.background.luminance() > 0.5f

/** The photo and the chips, pinned above the feed. */
@Composable
private fun ChipsBar(chosen: Int, avatarUrl: String?, onProfile: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val chip = if (isLight()) ink.copy(alpha = 0.08f) else Color(0xFF2A2A2A)
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(chip).clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
            if (avatarUrl != null) AsyncImage(avatarUrl, "Profile", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(Icons.Rounded.Person, "Profile", tint = ink, modifier = Modifier.size(20.dp))
        }
        listOf("All" to 3f, "Music" to 5f, "Podcasts" to 7f, "Audiobooks" to 9f).forEachIndexed { i, (name, share) ->
            val on = chosen == i
            Box(
                Modifier.weight(share + 3f).height(33.dp).clip(RoundedCornerShape(50))
                    .background(if (on) Green else chip)
                    .clickable { HomeFilter.chosen.value = if (on) 0 else i },
                contentAlignment = Alignment.Center,
            ) {
                Text(name, color = if (on) Color.Black else ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, softWrap = false)
            }
        }
    }
}

@Composable
private fun Heading(title: String, showAll: (() -> Unit)? = null) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ink, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.5).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (showAll != null) {
            Text(
                "Show all", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = showAll).padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
            )
        }
    }
}

/** "More like" over an artist's round photo. */
@Composable
private fun AvatarHeading(small: String, name: String, photo: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = PAGE_GUTTER).padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            photo.artworkAt(226), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(small, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            Text(name, color = MaterialTheme.colorScheme.onBackground, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Two to a row: raised pills, the cover set into the left end, the full title beside it. */
@Composable
private fun QuickGrid(cards: List<Card>, onClick: (Card) -> Unit) {
    val light = isLight()
    val ink = MaterialTheme.colorScheme.onBackground
    val shape = pillCorner()
    val coverShape = pillCorner()
    // A lit top and a shaded foot give the pill its depth; the shadow under it stays faint.
    val face = Brush.verticalGradient(if (light) listOf(Color(0xFFFFFFFF), Color(0xFFF4EDEB)) else listOf(Color(0xFF333333), Color(0xFF242424)))
    val edge = Brush.verticalGradient(
        if (light) listOf(Color.White, Color(0xFFDDD2CF)) else listOf(Color.White.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.4f)),
    )
    val shade = Color.Black.copy(alpha = if (light) 0.35f else 0.8f)
    Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { card ->
                    Row(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min = 58.dp)
                            .shadow(5.dp, shape, ambientColor = shade, spotColor = shade)
                            .clip(shape).background(face).border(1.dp, edge, shape)
                            .clickable { onClick(card) }
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val art = Modifier.size(48.dp).clip(if (card.round) CircleShape else coverShape)
                        when (card.item.browseId) {
                            "VLLM" -> LikedMusicArt(art)
                            "local:downloads" -> Box(art.background(Color(0xFF0B6B47)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.DownloadForOffline, null, tint = Green, modifier = Modifier.size(26.dp))
                            }
                            else -> AsyncImage(
                                card.art.artworkAt(226), null, contentScale = ContentScale.Crop,
                                modifier = art.background(ink.copy(alpha = 0.08f)),
                            )
                        }
                        Text(
                            card.title, color = ink, fontWeight = FontWeight.Bold,
                            fontSize = if (card.title.length > 24) 11.5.sp else 13.sp,
                            lineHeight = if (card.title.length > 24) 14.sp else 16.sp,
                            modifier = Modifier.weight(1f).padding(start = 8.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CardView(
    card: Card,
    width: androidx.compose.ui.unit.Dp,
    showTitle: Boolean,
    art: (@Composable () -> Unit)?,
    onClick: () -> Unit,
    onHold: () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.width(width).longPressMenuClickable(onClick = onClick, onLongClick = onHold, markId = card.item.videoId)) {
        Box(Modifier.size(width).clip(if (card.round) CircleShape else com.music.bitchord.ui.appCorner(8)).background(ink.copy(alpha = 0.08f))) {
            if (art != null) art() else when (card.item.browseId) {
                "VLLM" -> LikedMusicArt(Modifier.fillMaxSize())
                else -> AsyncImage(card.art.artworkAt(544), card.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(10.dp))
        card.label?.let { Text(it, color = grey, fontSize = 14.sp, lineHeight = 20.sp) }
        if (showTitle) Text(card.title, color = ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
        if (card.subtitle.isNotBlank()) Text(card.subtitle, color = grey, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

/** A mix cover with its name on a coloured plate near the bottom. */
@Composable
private fun BandArt(cover: String?, name: String, plate: Color, ink: Color) {
    Box(Modifier.fillMaxSize().background(Color(0xFF12314A))) {
        AsyncImage(cover.artworkAt(544), name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Text(
            name, color = ink, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 12.dp, end = 8.dp).background(plate).padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** A cover with a big white title written over its lower part. */
@Composable
private fun BigTextArt(cover: String?, title: String) {
    Box(Modifier.fillMaxSize()) {
        AsyncImage(cover.artworkAt(544), title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        Text(
            title.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
        )
    }
}

/** "Your top mixes": a coloured strip across the bottom, with a thin tab at its left. */
@Composable
private fun StripeArt(cover: String?, name: String, colour: Color) {
    Box(Modifier.fillMaxSize()) {
        AsyncImage(cover.artworkAt(544), name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 10.dp).heightIn(min = 28.dp)) {
            Box(Modifier.width(7.dp).height(28.dp).background(colour))
            Spacer(Modifier.width(7.dp))
            Text(
                name, color = Color.Black, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).heightIn(min = 28.dp).background(colour).padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

private val RadioColours = listOf(0xFF93EEDB, 0xFFFF9CA8, 0xFFFFDB7E, 0xFF8FBEF5, 0xFFF79BD3, 0xFFFFE64D, 0xFFFF7565).map { Color(it) }
private val MixStripes = listOf(Color(0xFFD5DAFF), Color(0xFFFF9F94), Color(0xFFFFD2D7), Color(0xFF9BF0E1))

/** A station cover: its colour, three round photos and the name in big letters. */
@Composable
private fun RadioArt(name: String, centre: String?, left: String?, right: String?, colour: Color) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(colour)) {
        val w = maxWidth
        @Composable
        fun face(url: String?, size: androidx.compose.ui.unit.Dp, x: androidx.compose.ui.unit.Dp) {
            AsyncImage(
                url.artworkAt(226), null, contentScale = ContentScale.Crop,
                modifier = Modifier.padding(start = x, top = w * 0.43f - size / 2).size(size).clip(CircleShape).border(2.dp, colour, CircleShape),
            )
        }
        face(left, w * 0.36f, 2.dp)
        face(right, w * 0.36f, w * 0.64f - 2.dp)
        face(centre, w * 0.52f, w * 0.24f)
        Text(
            "RADIO", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(9.dp),
        )
        Text(
            name, color = Color.Black, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}

/** The large coloured card: cover, name, how many songs, Preview, add and play. */
@Composable
private fun PreviewCard(name: String, by: String, art: String?, count: Int, who: String, colour: Color, onPlay: () -> Unit, onMore: () -> Unit) {
    val soft = Color.White.copy(alpha = 0.75f)
    Column(
        Modifier.padding(horizontal = PAGE_GUTTER).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(16)).background(colour)
            .clickable(onClick = onPlay).padding(16.dp),
    ) {
        Row {
            AsyncImage(art.artworkAt(226), null, contentScale = ContentScale.Crop, modifier = Modifier.size(88.dp).shadow(8.dp).clip(com.music.bitchord.ui.appCorner(4)))
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(name, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                Text(by, color = soft, fontSize = 14.sp)
            }
            Icon(Icons.Rounded.MoreVert, "More", tint = soft, modifier = Modifier.size(24.dp).clickable(onClick = onMore))
        }
        Spacer(Modifier.height(16.dp))
        Text("$count songs \u2022 $who", color = soft, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Preview playlist", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onPlay)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(24.dp).border(1.5.dp, Color.White, CircleShape).clip(CircleShape).clickable(onClick = onMore), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, "Add", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(20.dp))
            Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(22.dp))
            }
        }
    }
}
