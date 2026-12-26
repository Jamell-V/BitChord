package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.windowInsetsPadding
import com.music.bitchord.ui.artCorner
import com.music.bitchord.ui.home.AddRequest
import com.music.bitchord.ui.home.AddTo
import com.music.bitchord.ui.components.prismChip
import kotlinx.coroutines.flow.first
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.zIndex
import com.music.bitchord.ui.components.Busy
import com.music.bitchord.ui.home.Freshness
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import com.music.bitchord.ui.home.CardPreview
import com.music.bitchord.ui.home.HomeCache
import com.music.bitchord.ui.home.HomeCollection
import com.music.bitchord.ui.home.HomeCollections
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.Job
import kotlin.random.Random
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.SideEffect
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
import com.music.bitchord.data.ListenBrainzCharts
import com.music.bitchord.ui.components.Cover
import com.music.bitchord.ui.components.cardArt
import com.music.bitchord.ui.components.officialArt
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.prismPage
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

private val Green = com.music.bitchord.ui.components.PrismViolet
private val BigCard = 172.dp
private val SmallCard = 172.dp

/**
 * Everything Home has found, kept on the phone between runs so it is on screen at once.
 * Keys start with what they hold: a albums, r artists, p playlists, s songs, v videos,
 * t a station's songs, k the tracks of one album or playlist.
 */
private val found = mutableStateMapOf<String, List<SearchResult>>()
private val ownPlaylists = mutableStateMapOf<Int, List<ShelfItem>>()

/** Searches outlive a redraw of Home, so a change to what is wanted never cancels one half way. */
private val fetching = CoroutineScope(SupervisorJob() + Dispatchers.Main)
private val asked = mutableSetOf<String>()
/** What has been found afresh this run; the rest is from last time and is asked for again. */
private val fresh = mutableSetOf<String>()
/** Searches that came back with nothing after every try, so the page can offer to try again. */
private val failed = mutableStateMapOf<String, Boolean>()
/** A few at a time: asked for all at once, some searches fail and their section never shows. */
private val turns = Semaphore(6)
/** Which way of asking last worked: with the account, or without. */
private var signedFirst = false
/** Changes only on a pull to refresh, and is remembered: it deals the page. */
private var round by mutableIntStateOf((System.currentTimeMillis() / 60_000L % 9_973L).toInt())
private var saving: Job? = null
/**
 * What this deal of the page chose. It stays exactly so until a pull to refresh, however
 * much arrives later; nothing on screen swaps places or covers by itself.
 */
private val held = HashMap<String, List<Card>>()
private val heldOther = HashMap<String, List<Any>>()
private var heldFor = -1
/** The deal whose things have arrived: the page is drawn all at once, then left alone. */
private var readyFor by mutableIntStateOf(-1)
/** The deal that is on screen: the one before it stays until everything of the next is in. */
private var shownFor by mutableIntStateOf(-1)
/** What is on screen, kept while the next deal loads. */
private var onScreen: List<Section> = emptyList()
private var onScreenTab = 0

/** Set once Home has a whole page to show; the opening animation waits for it. */
object HomeShown {
    var ready by androidx.compose.runtime.mutableStateOf(false)
}
private var cacheRead = false
private var homeTaps by mutableIntStateOf(0)
private var seenTaps = 0

/** The Home button: back to All and the top. Nothing is dealt again; only a pull to refresh does that. */
fun newHomeDeal() {
    HomeFilter.chosen.value = 0
    homeTaps++
}

private var redeals by mutableIntStateOf(0)
private var seenRedeals = 0

/** A content switch in Settings was flipped: Home is dealt again when it next shows. */
fun dealHomeAgain() {
    redeals++
}

private var roundRead = false

/** The deal of the last run, so reopening the app shows the same page. */
private fun recallRound() {
    if (roundRead) return
    val read = com.music.bitchord.ui.CustomizeStore.readText ?: return
    roundRead = true
    read("home_round")?.toIntOrNull()?.let { round = it }
}
/** ListenBrainz's charts, and the playlists it makes for whoever's token is in Settings. */
private val charts = mutableStateMapOf<String, List<ListenBrainzCharts.Entry>>()
private val madeFor = mutableStateMapOf<String, List<Pair<String, String>>>()

private fun fetchCharts(token: String) {
    fun chart(key: String, ask: suspend () -> List<ListenBrainzCharts.Entry>) {
        if (key in charts || !asked.add("lb:$key")) return
        fetching.launch {
            val rows = ask()
            if (rows.isNotEmpty()) charts[key] = rows
            asked.remove("lb:$key")
        }
    }
    if (latest.isEmpty() && asked.add("yt:new")) fetching.launch {
        val items = com.music.bitchord.data.YtMusicRepository.homeSupplement("FEmusic_new_releases").getOrNull().orEmpty()
            .flatMap { it.items }.filter { it.browseId?.startsWith("MPRE") == true }
        if (items.isNotEmpty()) { latest.clear(); latest.addAll(items.distinctBy { it.browseId }) }
        asked.remove("yt:new")
    }
    if (token.isNotBlank() && token !in madeFor && asked.add("lb:you")) fetching.launch {
        ListenBrainzCharts.userName(token)?.let { user ->
            val mine = ListenBrainzCharts.topSongsOf(user)
            if (mine.isNotEmpty()) charts["mine:$token"] = mine
            val lists = ListenBrainzCharts.madeFor(user)
            if (lists.isNotEmpty()) madeFor[token] = lists
        }
        asked.remove("lb:you")
    }
}

/** The song on YouTube Music that a chart line names. */
private suspend fun songFor(title: String, artist: String): Song? = turns.withPermit {
    YtMusicRepository.shelfSearch("$title $artist", SearchFilter.SONGS, signedFirst)
        .firstNotNullOfOrNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }
}

private fun readCache() {
    if (cacheRead) return
    val read = com.music.bitchord.ui.CustomizeStore.readText ?: return
    cacheRead = true
    HomeCache.read(read("home_cache")).forEach { (key, rows) ->
        val kept = if (key.startsWith("k:")) rows else ContentFilter.results(rows)
        if (kept.isNotEmpty() && key !in found) found[key] = kept
    }
}

private fun keep() {
    saving?.cancel()
    saving = fetching.launch {
        delay(1500)
        val latest = found.entries.toList().takeLast(90).associate { it.key to it.value }
        com.music.bitchord.ui.CustomizeStore.saveText?.invoke("home_cache", HomeCache.write(latest))
    }
}

/** Runs [key]'s search once a run; a failed or empty one may be asked again later. */
private fun fetch(key: String) {
    if (key in fresh || !asked.add(key)) return
    failed.remove(key)
    fetching.launch {
        val filter = when (key.first()) {
            'a' -> SearchFilter.ALBUMS
            'r' -> SearchFilter.ARTISTS
            'p' -> SearchFilter.PLAYLISTS
            's' -> SearchFilter.SONGS
            else -> SearchFilter.VIDEOS
        }
        suspend fun ask(signed: Boolean) =
            ContentFilter.results(YtMusicRepository.shelfSearch(key.drop(2), filter, signed))
        var tries = 0
        while (key !in fresh && tries < 3) {
            if (tries > 0) delay(1500L * tries)
            val result = turns.withPermit {
                val first = signedFirst
                ask(first).ifEmpty { ask(!first).also { if (it.isNotEmpty()) signedFirst = !first } }
            }
            if (result.isNotEmpty()) {
                found[key] = result
                fresh += key
                keep()
            }
            tries++
        }
        if (key !in found) failed[key] = true
        asked.remove(key)
    }
}

/** A station's songs ("t:") or the tracks of one album or playlist ("k:"). */
private fun fetchTracks(key: String) {
    if (key in fresh || !asked.add(key)) return
    fetching.launch {
        val id = key.drop(2)
        val songs = turns.withPermit {
            if (key.first() == 't') YtMusicRepository.radio(id).getOrNull().orEmpty()
            else YtMusicRepository.browseSongs(id).getOrNull()?.songs.orEmpty()
        }
        if (songs.isNotEmpty()) {
            found[key] = ContentFilter.songs(songs).take(30).map { SearchResult.Track(it) }
            keep()
        }
        // Tried once for this deal of the page, whether it answered or not.
        fresh += key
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

/** The years a release may carry and still be called new: this one, and in January the last one too. */
private val newYears: List<String> = java.time.LocalDate.now().let { d -> if (d.monthValue == 1) listOf("${d.year}", "${d.year - 1}") else listOf("${d.year}") }

/** YouTube Music's own new albums and singles. */
private val latest = androidx.compose.runtime.mutableStateListOf<ShelfItem>()

/** This year's albums and singles off the pages of artists known to be real. */
private val fromArtists = mutableStateMapOf<String, List<Pair<String, ShelfItem>>>()

private fun fetchReleases(name: String) {
    if (name in fromArtists || !asked.add("new:$name")) return
    fetching.launch {
        turns.withPermit {
            val artist = YtMusicRepository.search(name, SearchFilter.ARTISTS).getOrNull().orEmpty()
                .firstNotNullOfOrNull { (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ARTIST && b.title.equals(name, true) } }
            val page = artist?.let { YtMusicRepository.artistPage(it.browseId).getOrNull() }
            if (page != null) {
                fromArtists[name] = page.sections.flatMap { it.items }
                    .filter { it.browseId?.startsWith("MPRE") == true && it.subtitle.split("\u2022").any { p -> p.trim() in newYears } }
                    .take(2).map { name to it }
            }
        }
        asked.remove("new:$name")
    }
}

private fun albums(query: String, onlyNew: Boolean = false): List<Card> = found["a:$query"].orEmpty().mapNotNull {
    (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ALBUM && (!onlyNew || b.subtitle.split("\u2022").any { p -> p.trim() in newYears }) }?.let { b ->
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

private fun spokenOrSongs(key: String): List<Song> = found[key].orEmpty().mapNotNull {
    when (it) {
        is SearchResult.Track -> it.song
        is SearchResult.TopTrack -> it.song
        else -> null
    }
}

/** A well-known show or book: what it is called, what to ask for, and the words its uploads carry. */
private class Known(val name: String, val query: String, val match: String) {
    /** Whole words only, so "ted" is never found inside another name. */
    val words = Regex("\\b" + Regex.escape(match) + "(x| talks?)?\\b", RegexOption.IGNORE_CASE)
}

private val KnownShows = listOf(
    Known("TED Talks Daily", "ted talks daily", "ted"),
    Known("The Diary Of A CEO", "the diary of a ceo podcast", "diary of a ceo"),
    Known("Mind Mentor", "mind mentor podcast", "mind mentor"),
    Known("The Mel Robbins Podcast", "mel robbins podcast", "mel robbins"),
    Known("On Purpose with Jay Shetty", "jay shetty on purpose podcast", "jay shetty"),
    Known("Huberman Lab", "huberman lab podcast", "huberman"),
    Known("The School of Greatness", "school of greatness podcast", "school of greatness"),
    Known("Modern Wisdom", "modern wisdom podcast", "modern wisdom"),
)

/** Famous books that are free for anyone to read aloud. */
private val KnownBooks = listOf(
    Known("As a Man Thinketh", "as a man thinketh audiobook", "thinketh"),
    Known("The Richest Man in Babylon", "richest man in babylon audiobook", "babylon"),
    Known("The Art of War", "art of war sun tzu audiobook", "art of war"),
    Known("Meditations", "meditations marcus aurelius audiobook", "meditations"),
    Known("The Science of Getting Rich", "science of getting rich audiobook", "getting rich"),
    Known("The Prophet", "the prophet kahlil gibran audiobook", "prophet"),
    Known("Pride and Prejudice", "pride and prejudice audiobook", "pride and prejudice"),
    Known("Sherlock Holmes", "adventures of sherlock holmes audiobook", "sherlock"),
)

private fun seconds(text: String?): Int? = text?.split(":")?.map { it.trim().toIntOrNull() ?: return null }?.fold(0) { all, n -> all * 60 + n }

/**
 * Only the real show or book: uploads that name it and are long enough to be it, and the
 * show's own channel ahead of anyone who copied it.
 */
private fun episodes(known: Known, atLeast: Int): List<Song> {
    val all = spokenOrSongs("v:${known.query}").filter {
        (known.words.containsMatchIn(it.title) || known.words.containsMatchIn(it.artist)) &&
            (seconds(it.durationText) ?: atLeast) >= atLeast
    }
    if (known !in KnownShows) {
        val own = all.filter { known.words.containsMatchIn(it.artist) }
        return if (own.size >= 3) own else all
    }
    // A show is its own uploads only: "Ted Nugent" and "CannaBus TeD" are not TED.
    val own = all.filter {
        val by = it.artist.trim()
        if (known.match != "ted") known.words.containsMatchIn(by)
        else by.equals("TED", true) || by.startsWith("TEDx", true) || by.startsWith("TED Talks", true)
    }
    // Uploads by others are only let in when they name the show in full.
    return own.ifEmpty { all.filter { it.title.contains(known.name, ignoreCase = true) } }
}

private fun showCard(known: Known, label: String, atLeast: Int): Card? {
    val songs = episodes(known, atLeast)
    val art = songs.firstOrNull()?.thumbnailUrl ?: return null
    val item = HomeCollections.card("known-${known.match}", HomeCollection(known.name, label, art, songs))
    return Card("known:${known.match}", known.name, label, art, item = item)
}

/** A book or a talk is not a song, so it seeds nothing and sits in no music row. */
private fun Song.isLong(): Boolean {
    val parts = durationText?.split(":").orEmpty()
    return isBook() || parts.size >= 3 || (parts.size == 2 && (parts[0].trim().toIntOrNull() ?: 0) >= 20) || videoId.startsWith("https://")
}

/** The same recording under another upload counts as the same song. */
private val bracketed = Regex("\\([^)]*\\)|\\[[^\\]]*]")
private val sameNames = HashMap<String, String>()
private fun Song.sameAs(): String = sameNames.getOrPut("$title|$artist") {
    title.lowercase().replace(bracketed, "").trim() + "|" + firstName(artist).lowercase()
}

private fun Song.isBook() = listOf(title, artist).any { it.contains("audiobook", true) || it.contains("audio book", true) }

private fun firstName(artist: String) = artist.substringBefore(",").substringBefore("&").substringBefore("\u2022").trim()

private fun names(songs: List<Song>, max: Int = 3): String {
    val all = songs.map { firstName(it.artist) }.filter { it.isNotBlank() }.distinct()
    return all.take(max).joinToString(", ") + if (all.size > max) " and more" else ""
}

/** What the app itself draws on this page. */
object HomeSlots {
    var lyrics by mutableStateOf<(@Composable () -> Unit)?>(null)
}

/** One section of the page. */
/** A row with fewer cards than this is left off. */
private const val FEWEST = 3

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
    remember { recallRound() }
    LaunchedEffect(Unit) { com.music.bitchord.ui.CustomizeStore.saveText?.invoke("home_round", round.toString()) }
    // Audiomix: whatever is tapped shows a turning circle until the player has it.
    @Suppress("NAME_SHADOWING")
    val onPlaySongs: (List<Song>, Int) -> Unit = { songs, at ->
        com.music.bitchord.ui.podcasts.PodcastNav.pendingId = songs.getOrNull(at)?.videoId
        onPlaySongs(songs, at)
    }
    remember { readCache() }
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
    // What has been played lately leads, so the page follows the listener.
    var taste by remember { mutableStateOf(emptyList<Song>()) }
    LaunchedEffect(refreshing, round) { taste = HomeCollections.taste?.invoke().orEmpty().filterNot { it.isLong() } }
    // Liked songs teach the most; another language is offered only for an artist that was liked.
    val likes = com.music.bitchord.ui.home.Loved.liked.filterNot { it.isLong() }
    val likedArtists = likes.map { firstName(it.artist).lowercase() }.toSet()
    fun wrongTongue(title: String, artist: String?) =
        firstName(artist.orEmpty()).lowercase() !in likedArtists && com.music.bitchord.data.ContentFilter.foreign(title, artist)
    var downloads by remember { mutableStateOf(emptyList<Song>()) }
    LaunchedEffect(refreshing, round) { downloads = HomeCollections.downloads?.invoke().orEmpty().filterNot { it.isLong() } }
    // Only well-known artists are offered, and those of liked or downloaded songs.
    val ownNames = (likes + downloads).map { firstName(it.artist) }.toSet()
    fun sure(artist: String?) = com.music.bitchord.ui.home.TasteArtists.trusted(artist, ownNames)
    val learnt = (taste.filterNot { wrongTongue(it.title, it.artist) } + likes.shuffled(Random(round)).take(60) + downloads.shuffled(Random(round)).take(30))
        .filter { sure(it.artist) }.distinctBy { it.videoId }
    val history = learnt.ifEmpty { yearInMusic?.songList?.mapNotNull { it.song }.orEmpty().filter { sure(it.artist) && !wrongTongue(it.title, it.artist) } }
    // With enough plays to go on, nothing generic is put on the page.
    val learned = history.size >= 5
    // Each deal asks a little differently, so there is always something not yet seen.
    val angle = listOf("", " new", " best", " latest", " greatest hits", " live", " remix", " deluxe", " acoustic", " essentials")
    fun angled(salt: Int) = angle[Math.floorMod(round + salt, angle.size)]
    val topQuery = listOf("top hits this week", "new songs this week", "trending songs", "viral hits", "new afrobeats", "amapiano new", "new hip hop songs", "new r&b songs", "new gospel songs", "new dancehall", "new pop songs", "zambian music new")
        .let { it[Math.floorMod(round, it.size)] }
    val mine = (history + picks + pool + if (learned) emptyList() else newReleases).distinctBy { it.videoId }.filter { sure(it.artist) && !it.isLong() && !wrongTongue(it.title, it.artist) }
    // A new listener has little to go on: today's popular songs stand in until there is.
    // Songs by the picked artists, one of each in turn.
    val liking = com.music.bitchord.ui.home.TasteArtists.picked.take(8).map { name ->
        spokenOrSongs("s:$name").filter { firstName(it.artist).equals(name, true) && !it.isLong() }.take(6)
    }
    val tastes = (0 until 6).flatMap { n -> liking.mapNotNull { it.getOrNull(n) } }
    val found0 = if (learned || mine.size >= 12) mine else (mine + spokenOrSongs("s:$topQuery").filter { com.music.bitchord.ui.home.TasteArtists.trusted(it.artist) }).distinctBy { it.videoId }
    val everySong = (if (learned) found0.take(6) + tastes + found0.drop(6) else tastes + found0).distinctBy { it.videoId }
    // Who is played now counts double beside who is liked.
    val weight = HashMap<String, Int>()
    taste.forEach { weight.merge(firstName(it.artist).lowercase(), 2, Int::plus) }
    likes.forEach { weight.merge(firstName(it.artist).lowercase(), 1, Int::plus) }
    val topNames = history.map { firstName(it.artist) }.sortedByDescending { weight[it.lowercase()] ?: 0 }
        .ifEmpty { everySong.map { firstName(it.artist) } }
        .map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        // Those picked on first opening lead until there is listening to go on, then stay close behind.
        .let { played ->
            val picks = com.music.bitchord.ui.home.TasteArtists.picked
            (if (learned) played.take(3) + picks.take(4) + played.drop(3) else picks + played).distinctBy { it.lowercase() }
        }
    fun artist(i: Int): String = topNames.getOrNull(i) ?: listOf("Top artists", "New artists", "Popular artists", "Rising artists", "Classic artists")[i % 5]
    val genre = yearInMusic?.genreList?.firstOrNull()?.first?.takeIf { yearInMusic?.genresFromArtists == false && it.isNotBlank() }
    val genreNames = (yearInMusic?.genreList?.takeIf { yearInMusic?.genresFromArtists == false }?.map { it.first }.orEmpty() ).ifEmpty { topNames.drop(4).take(4) }.distinct().take(4)
    fun deal(salt: Int) = Random(round * 31 + salt)
    // The rows built round an artist take a different one of yours on every refresh.
    val turn = topNames.take(24).shuffled(deal(11))
    fun turned(i: Int): String = turn.getOrNull(i) ?: artist(i)
    if (heldFor != round) {
        held.clear()
        heldOther.clear()
        heldFor = round
    }
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> kept(slot: String, make: () -> List<T>): List<T> =
        heldOther[slot] as List<T>? ?: make().also { if (readyFor == round && it.isNotEmpty()) heldOther[slot] = it }
    val moods = listOf("feel good", "workout", "chill", "road trip", "party", "late night", "focus", "morning")
        .shuffled(deal(1)).take(4).map { "${genre ?: "Pop"} $it" }
    val decades = listOf("90s", "80s", "2000s", "70s", "2010s", "60s").shuffled(deal(2)).take(4).map { "$it ${genre ?: "hits"}" }
    val bookQueries = KnownBooks.map { it.query }
    val showQueries = KnownShows.map { it.query }
    // A favourite is what was given a heart, never something that was only played.
    val saved = HomeCollections.episodes?.invoke().orEmpty()
    val myBooks = (com.music.bitchord.ui.home.Loved.books + saved.filter { it.isBook() })
        .filterNot { com.music.bitchord.data.ContentFilter.blocked(it.title, it.artist) }
        .distinctBy { it.videoId }.take(8).map { it.card("Audiobook") }
    val showCards = KnownShows.mapNotNull { showCard(it, "Podcast", 300) }
    val bookCards = KnownBooks.mapNotNull { showCard(it, "Audiobook", 1200) }
    val bookStarts = KnownBooks.take(8).mapNotNull { episodes(it, 1200).firstOrNull()?.videoId }
    LaunchedEffect(bookStarts) { com.music.bitchord.ui.podcasts.PodcastNav.warm?.invoke(bookStarts) }

    // Radio for the stations: seeded by one song from each of the top artists.
    val discovered = remember(round) {
        found.filterKeys { it.startsWith("t:") }.values.flatten().mapNotNull { (it as? SearchResult.Track)?.song }
            .filter { sure(it.artist) }.filterNot { it.isLong() || wrongTongue(it.title, it.artist) || Freshness.seen("s:" + it.sameAs()) }
    }
    val own = topNames.take(10).shuffled(deal(4)).mapNotNull { n -> everySong.filter { firstName(it.artist).equals(n, true) }.shuffled(deal(6)).firstOrNull() }
    val others = discovered.shuffled(deal(7)).distinctBy { firstName(it.artist).lowercase() }.take(5)
    // The listener's own and newly found, turn about.
    val seeds = kept("seeds") { (0 until maxOf(own.size, others.size)).flatMap { listOfNotNull(own.getOrNull(it), others.getOrNull(it)) }.distinctBy { it.videoId } }

    fun seedName(i: Int): String = seeds.getOrNull(i)?.let { firstName(it.artist) } ?: artist(i)

    // Everything the chips show is asked for as Home opens, so a tap on one finds it there.
    val wanted = buildList<String> {
        com.music.bitchord.ui.home.TasteArtists.picked.take(8).forEach { add("s:$it") }
        bookQueries.forEach { add("v:$it") }
        showQueries.forEach { add("v:$it") }
        add("s:$topQuery")
        repeat(4) { add("a:${artist(it)} album${angled(it)}"); add("r:${artist(it)}") }
        repeat(4) { add("a:${turned(it)} album${angled(it)}"); add("r:${turned(it)}") }
        add("p:${turned(0)} mix${angled(1)}"); add("p:${turned(1)} mix${angled(2)}")
        repeat(3) { add("r:${seedName(it)}") }
        add("p:${artist(0)} mix${angled(1)}"); add("p:${artist(1)} mix${angled(2)}"); add("p:${seedName(2)} mix${angled(3)}")
        genreNames.forEach { add("p:$it mix${angled(4)}") }
        repeat(4) { add("a:${artist(it)} new album") }
        if (genre != null) {
            (moods + decades).forEach { add("p:$it") }
            add("a:new $genre releases")
        }
    }.distinct()
    LaunchedEffect(wanted) { wanted.forEach(::fetch) }
    com.music.bitchord.ui.podcasts.WarmPodcastCovers()
    LaunchedEffect(Unit) {
        com.music.bitchord.ui.podcasts.preloadShelves()
    }
    val token = HomeCollections.listenBrainzToken?.invoke().orEmpty()
    LaunchedEffect(token, refreshing) { fetchCharts(token) }
    LaunchedEffect(seeds.map { it.videoId }) { seeds.take(8).forEach { fetchTracks("t:${it.videoId}") } }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            Freshness.refresh()
            round++
            com.music.bitchord.ui.CustomizeStore.saveText?.invoke("home_round", round.toString())
            fresh.clear()
            wanted.forEach(::fetch)
        }
    }
    LaunchedEffect(signedIn, refreshing) {
        if (signedIn) YtMusicRepository.libraryPlaylists().getOrNull()?.let { ownPlaylists[0] = it }
    }

    LaunchedEffect(redeals) {
        if (seenRedeals != redeals) {
            seenRedeals = redeals
            Freshness.refresh()
            round++
            com.music.bitchord.ui.CustomizeStore.saveText?.invoke("home_round", round.toString())
            fresh.clear()
            wanted.forEach(::fetch)
        }
    }

    val wantedNow = androidx.compose.runtime.rememberUpdatedState(wanted)
    LaunchedEffect(homeTaps) {
        if (seenTaps != homeTaps) {
            seenTaps = homeTaps
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(round) {
        wantedNow.value.forEach(::fetch)
        if (readyFor != round) {
            kotlinx.coroutines.delay(40)
            kotlinx.coroutines.withTimeoutOrNull(1_200) {
                androidx.compose.runtime.snapshotFlow { wantedNow.value.all { it in found || it in failed } }.first { it }
            }
            readyFor = round
        }
    }
    val ready = readyFor == round
    // No card and no song is shown twice on the page: each section takes only what is still unused.
    val used = HashSet<String>()
    /** The titles already on the page, so a song, its single and its album never show twice. */
    val titles = HashSet<String>()
    fun named(c: Card) = (if (c.round) "artist:" else "") + c.title.substringBefore(" (").substringBefore(" [").trim().lowercase()
    val justPlayed = com.music.bitchord.ui.home.RecentPlays.songs
    // Recents has these, so nothing else offers them.
    val heard = HashSet<String>()
    if (custom.showRecents.value != 0) justPlayed.take(12).forEach { titles += named(it.card()); heard += it.sameAs() }
    // Two songs off one album look like the same thing twice, so a cover is used once.
    val covers = HashSet<String>()
    fun unheard(songs: List<Song>) = songs.filter { sure(it.artist) }.filterNot { wrongTongue(it.title, it.artist) }.distinctBy { it.sameAs() }.filter { it.sameAs() !in heard }
        .let { all -> all.filterNot { Freshness.seen("s:" + it.sameAs()) }.ifEmpty { all } }
    fun claim(songs: List<Song>) = songs.onEach { heard += it.sameAs(); Freshness.mark("s:" + it.sameAs()) }
    var dealt = 10
    // What other sections already hold is taken, so a late arrival never doubles it.
    held.values.forEach { list -> list.forEach { c -> used += c.key; titles += named(c); c.art?.let { covers += it }; c.song?.let { heard += it.sameAs() } } }
    fun take(slot: String, cards: List<Card>, count: Int = 12, mix: Boolean = true, least: Int = 3): List<Card> {
        if (!ready) return emptyList()
        val kept = held[slot].orEmpty()
        if (kept.size >= count) return kept
        // Playlists of one's own, and audiobooks, are not artists to be judged.
        val judged = slot != "t12" && slot != "t19"
        val free = cards.filter { c ->
            !judged || c.item.browseId?.let { it == "VLLM" || it.startsWith("local:") } == true ||
                when {
                    c.song != null -> sure(c.song.artist)
                    c.round -> sure(c.title)
                    else -> c.subtitle.split("\u2022").any { sure(it.trim()) }
                }
        }.filterNot { c ->
            // Songs only: a video clip is reached from the player's video button.
            c.label != "Podcast" && c.label != "Audiobook" && c.label != "Episode" &&
                (c.item.isVideo || c.song?.isVideo == true) && c.song?.isLong() != true
        }.filterNot { com.music.bitchord.data.ContentFilter.blocked(it.title, it.subtitle, it.song?.artist) || wrongTongue(it.title, it.song?.artist ?: it.subtitle) }.filter { it.key !in used && (it.song == null || it.song.sameAs() !in heard) && (it.art == null || it.art !in covers) && named(it) !in titles }
            .distinctBy { named(it) }
            .distinctBy { it.song?.sameAs() ?: it.key }.distinctBy { it.art ?: it.key }
        dealt++
        val order = if (mix) free.shuffled(deal(slot.hashCode())) else free
        val more = Freshness.pick(order, count - kept.size, (least - kept.size).coerceAtLeast(0)) { c -> c.song?.let { "s:" + it.sameAs() } ?: ("c:" + c.key) }.onEach {
            used += it.key
            titles += named(it)
            it.art?.let { art -> covers += art }
            it.song?.let { song -> heard += song.sameAs() }
        }
        return (kept + more).also { if (it.isNotEmpty()) held[slot] = it }
    }

    fun stationSongs(seed: Song): List<Song> = spokenOrSongs("t:${seed.videoId}")
    /** A single, an audiobook or a show has a page of its own, like an album. */
    fun page(id: String, title: String, subtitle: String, art: String?, songs: List<Song>, shelf: String) =
        onItemClick(HomeCollections.card(id, HomeCollection(title, subtitle, art, songs)), shelf)

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun open(card: Card, shelf: String, all: List<Card>) {
        val song = card.song
        if (song != null && card.label in PagedKinds) {
            val more = all.mapNotNull { it.song }.filter { it.videoId != song.videoId && firstName(it.artist) == firstName(song.artist) }
            val songs = listOf(song) + if (card.label == "Single") emptyList() else more
            // One song is simply played; a page is only for a list to choose from.
            if (songs.size == 1) onPlaySongs(songs, 0)
            else page(song.videoId, song.title, "${card.label} \u2022 ${song.artist}", song.thumbnailUrl, songs, shelf)
        } else if (song != null) {
            val songs = all.mapNotNull { it.song }
            onPlaySongs(songs, songs.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0))
        } else {
            val id = card.item.browseId
            val local = id?.let { HomeCollections.get(it) }?.songs
            when {
                local?.size == 1 -> onPlaySongs(local, 0)
                id != null && card.label == "Single" -> scope.launch {
                    val songs = YtMusicRepository.browseSongs(id).getOrNull()?.songs.orEmpty()
                    if (songs.size == 1) onPlaySongs(songs, 0) else onItemClick(card.item, shelf)
                }
                else -> onItemClick(card.item, shelf)
            }
        }
    }
    // A list made here has no menu of its own.
    val hold: (Card) -> Unit = { if (it.item.browseId?.startsWith(HomeCollections.PREFIX) != true) onItemLongPress?.invoke(it.item) }

    val sections = mutableListOf<Section>()
    val music = mutableListOf<Pair<String, List<Card>>>()
    fun row(title: String, cards: List<Card>, size: androidx.compose.ui.unit.Dp = BigCard, showAll: (() -> Unit)? = null, header: (@Composable () -> Unit)? = null, art: (@Composable (Card, Int) -> Unit)? = null, showTitle: Boolean = true) {
        if (cards.size < FEWEST) return
        if (title != "Popular podcasts" && title != "Audiobooks for you") music += title to cards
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
    fun preview(id: String, title: String, data: Preview?) {
        if (data == null || data.songs.isEmpty()) return
        sections += Section("preview:$id") {
            Column {
                Heading(title)
                PreviewCard(
                    data,
                    onOpen = { if (data.songs.size == 1) onPlaySongs(data.songs, 0) else onItemClick(data.item, "Home") },
                    onPlay = { onPlaySongs(data.songs, 0) },
                    // A list made here has no menu of its own, so its first song's is shown.
                    onMore = {
                        onItemLongPress?.invoke(
                            if (data.item.browseId?.startsWith(HomeCollections.PREFIX) == true) data.songs.first().card().item else data.item,
                        )
                    },
                )
            }
        }
    }
    fun spokenCard(id: String, book: Boolean) {
        sections += Section("preview:$id") {
            val found = if (book) com.music.bitchord.ui.podcasts.spotlightBook() else com.music.bitchord.ui.podcasts.spotlightEpisode()
            if (found != null) {
                val song = found.song
                PreviewCard(
                    Preview(id + song.videoId, song.title, found.line, song.thumbnailUrl, listOf(song), if (book) "audiobook" else "episode", ShelfItem(song.title, found.line, song.thumbnailUrl, song.videoId, null), found.about),
                    onOpen = found.open,
                    onPlay = { com.music.bitchord.ui.podcasts.PodcastNav.start(listOf(song), 0) },
                    onMore = found.open,
                )
            }
        }
    }
    fun station(seed: Song?, title: String, name: String, id: String = title) {
        if (!ready || seed == null) return
        val songs = kept("station:$id") { unheard(stationSongs(seed)).take(25).takeIf { it.size >= 3 }.orEmpty() }
        if (songs.size < 3) return
        claim(songs)
        val art = songs.first().thumbnailUrl
        val who = names(songs, 5)
        val item = HomeCollections.card("radio-${seed.videoId}", HomeCollection("$name Radio", who, art, songs))
        preview(id, title, Preview("radio-${seed.videoId}", "$name Radio", "Audiomix", art, songs, "playlist", item))
    }
    /** An album or playlist card: its tracks are read so it can list and preview them. */
    fun releasePreview(card: Card?, name: String, line: String, kind: String): Preview? {
        val id = card?.item?.browseId ?: return null
        val made = HomeCollections.get(id)?.songs
        if (made == null) fetchTracks("k:$id")
        val songs = (made ?: spokenOrSongs("k:$id")).filter { sure(it.artist) }
        return Preview(id, name, line, card.art, songs, kind, card.item)
    }
    fun more(i: Int): List<Card> = seeds.getOrNull(i)?.let { stationSongs(it) }.orEmpty().let { songs ->
        songs.drop(1).filter { sure(it.artist) && it.sameAs() !in heard }.distinctBy { firstName(it.artist) }.map { it.card("Single") }
    }

    /** A playlist found by searching may hold anyone, so only its songs by known artists are kept. */
    fun clean(cards: List<Card>): List<Card> = cards.mapNotNull { card ->
        val id = card.item.browseId ?: return@mapNotNull null
        fetchTracks("k:$id")
        val songs = spokenOrSongs("k:$id").filter { sure(it.artist) && !wrongTongue(it.title, it.artist) }.distinctBy { it.sameAs() }
        if (songs.size < 5) return@mapNotNull null
        val art = songs.first().thumbnailUrl
        val item = HomeCollections.card("clean-$id", HomeCollection(card.title, "Playlist", art, songs))
        Card(card.key, card.title, names(songs), art, item = item)
    }

    fun chartCards(key: String, entries: List<ListenBrainzCharts.Entry>): List<Card> = entries.mapIndexed { i, e ->
        Card("lb:$key:${e.title}:${e.artist}", e.title, e.artist, e.cover, round = e.kind == "artist", item = ShelfItem(e.title, e.artist, e.cover, null, null))
    }
    /** A chart line is found on YouTube Music when it is tapped. */
    fun openChart(entry: ListenBrainzCharts.Entry, shelf: String) {
        fetching.launch {
            if (entry.kind == "song") {
                songFor(entry.title, entry.artist)?.let { onPlaySongs(listOf(it), 0) }
            } else {
                val (filter, type) = if (entry.kind == "artist") SearchFilter.ARTISTS to BrowseType.ARTIST else SearchFilter.ALBUMS to BrowseType.ALBUM
                turns.withPermit { YtMusicRepository.shelfSearch("${entry.title} ${entry.artist}".trim(), filter, signedFirst) }
                    .firstNotNullOfOrNull { (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == type } }
                    ?.let { b -> onItemClick(ShelfItem(b.title, b.subtitle, b.thumbnailUrl, null, b.browseId), shelf) }
            }
        }
    }
    fun chartRow(title: String, key: String) {
        if (!ready) return
        val entries = kept("chart:$key") { Freshness.pick(charts[key].orEmpty().filter { sure(if (it.kind == "artist") it.title else it.artist) }.filterNot { com.music.bitchord.data.ContentFilter.blocked(it.title, it.artist) || wrongTongue(it.title, it.artist) }.shuffled(deal(key.hashCode())), 12) { "l:${it.title}|${it.artist}" } }
        if (entries.size < FEWEST) return
        val cards = chartCards(key, entries)
        sections += Section(title) {
            Column {
                Heading(title)
                ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                    items(cards.size) { i ->
                        val card = cards[i]
                        // No published picture for an artist here: YouTube Music's own photo.
                        val photo = if (entries[i].kind == "artist") {
                            LaunchedEffect(card.title) { fetch("r:${card.title}") }
                            artists(card.title).firstOrNull()?.art
                        } else officialArt(card.art, card.title, card.subtitle)
                        CardView(card, fittedWidth(BigCard), true, { Cover(photo, card.title, Modifier.fillMaxSize()) }, { openChart(entries[i], title) }, {})
                    }
                }
            }
        }
    }
    /** A weekly playlist: its songs are found, then it opens as a page. */
    fun openWeekly(name: String, id: String) {
        fetching.launch {
            val songs = ListenBrainzCharts.tracks(id, token).filter { sure(it.second) }.take(30).mapNotNull { (t, a) -> songFor(t, a) }
            if (songs.isNotEmpty()) page("lb-$id", name, "ListenBrainz", songs.first().thumbnailUrl, songs, "ListenBrainz")
        }
    }

    // ---- the quick grid ----
    val liked = ShelfItem("Liked Songs", "Playlist", null, null, "VLLM").card()
    val downloaded = ShelfItem("Downloaded", "Playlist", null, null, "local:downloads").card()
    // YouTube's own "Liked Music" is the same list as Liked Songs, so it is never shown twice;
    // very long titles would not sit in a pill, and stay in Recents instead.
    // One tile to an artist; those not shown before are offered first.
    fun tiles(cards: List<Card>) = cards.filterNot { it.isLikedMusic() }.filter { it.title.length <= 60 }
        .sortedBy { c -> c.song?.let { Freshness.seen("s:" + it.sameAs()) } ?: Freshness.seen("c:" + c.key) }
        .distinctBy { c -> c.song?.let { firstName(it.artist).lowercase() } ?: c.key }
        .distinctBy { shortTitle(it.title).trim().lowercase() }
    val quick = listOf(liked, downloaded) + take("quick",
        tiles(
            (recentShelf?.items.orEmpty().take(6).map { it.card() }) + ownPlaylists[0].orEmpty().take(3).map { it.card() } +
                albums("${artist(0)} album${angled(0)}").take(2) + artists(artist(1)).take(1) + everySong.map { it.card() } +
                found.entries.asSequence().filter { it.key.startsWith("s:") || it.key.startsWith("t:") }.flatMap { it.value.asSequence() }.mapNotNull { (it as? SearchResult.Track)?.song }.filterNot { it.isLong() || it.isBook() }.take(90).map { it.card() }.toList(),
        ),
        4,
        mix = false,
        least = 4,
    )
    sections += Section("quick") { QuickGrid(quick) { open(it, "Home", quick) } }
    sections += Section("lyrics") { HomeSlots.lyrics?.invoke() }

    val favourites = topNames.take(20).map { it.lowercase() }.toSet()
    // New releases come only from artists who are played, liked, picked or widely known.
    val mineToo = topNames.take(30)
    val releaseNames = remember(round, mineToo.take(14), com.music.bitchord.ui.home.TasteArtists.picked) {
        (com.music.bitchord.ui.home.TasteArtists.picked.take(10) + mineToo.take(14) +
            com.music.bitchord.ui.home.TasteArtists.kinds.flatMap { it.second }.shuffled(Random(round * 7 + 3)).take(30)).distinctBy { it.lowercase() }
    }
    LaunchedEffect(releaseNames) { releaseNames.forEach(::fetchReleases) }
    val fresher = releaseNames.flatMap { fromArtists[it].orEmpty() }.map { (by, item) -> item.copy(subtitle = by).card("New") }
    row("New releases for you", take("t1", fresher +
        latest.filter { com.music.bitchord.ui.home.TasteArtists.trusted(it.subtitle.split("\u2022").map { p -> p.trim() }.firstOrNull { p -> p != "Album" && p != "Single" && p != "EP" }, mineToo) }
            .map { it.card("New") }))

    if (custom.showRecents.value != 0) {
        // What was played, in the order it was played; older history only fills the end.
        val recents = (justPlayed.map { it.card() } + recentShelf?.items.orEmpty().map { it.card() } + history.map { it.card() })
            .filterNot { it.isLikedMusic() }.distinctBy { it.song?.videoId ?: it.key }.distinctBy { named(it) }.take(12)
        row("Recents", recents, SmallCard, showAll = onShowRecents)
    }

    // Mixes are made of what the radios of your artists play, beside your own songs.
    val related = seeds.take(8).flatMap { stationSongs(it).take(8) }.filterNot { it.isLong() }
    val mixes = kept("mixes") { if (ready) buildHomeMixes(unheard(related + picks.filterNot { it.isLong() } + pool.filterNot { it.isLong() } + everySong)) else emptyList() }
    mixes.forEach { claim(it.songs) }
    val mixCards = mixes.map { m ->
        Card(m.name, m.name, m.who, m.songs.first().thumbnailUrl, item = m.songs.first().card().item)
    }
    val madeTitle = "Made For " + (listenerName?.takeIf { it.isNotBlank() } ?: "You")
    // Discover alone would be a row of one.
    if (mixCards.size >= FEWEST - 1) sections += Section("Made For") {
        Column {
            Heading(madeTitle)
            ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                item(key = "discover") {
                    val card = Card("discover", "Discover", "New songs picked for you", discoverCovers.firstOrNull() ?: (newToYou + everySong).firstOrNull()?.thumbnailUrl, item = liked.item)
                    CardView(card, fittedWidth(BigCard), false, { BandArt(card.art, "Release Radar", Color(0xFF4B2BD6), Color.White) }, { DiscoverEntry.open.value = true }, {})
                }
                items(mixCards, key = { it.key }) { card ->
                    val index = mixCards.indexOf(card)
                    CardView(card, fittedWidth(BigCard), false, { BandArt(card.art, "Daily Mix %02d".format(index + 1), Color(0xFF00E5FF), Color.Black) }, {
                        val m = mixes[index]
                        page("mix-$index", m.name, m.who, m.songs.first().thumbnailUrl, m.songs, "Made For")
                    }, {})
                }
            }
        }
    }

    row("Albums featuring songs you like", take("t4", albums("${turned(0)} album${angled(0)}") + albums("${turned(1)} album"), 8))
    row("Jump back in", take("t5", artists(turned(0)).take(1) + clean(playlists("${turned(0)} mix${angled(1)}").take(3)).take(1) + artists(turned(2)).take(1) + clean(playlists("${turned(1)} mix${angled(2)}").take(3)).take(1) + artists(turned(3)).take(1), 8))

    spokenCard("episode", book = false)

    sections += Section("New episodes") { com.music.bitchord.ui.podcasts.NewEpisodes(mixBooks = true) }

    fun avatarHeader(small: String, name: String): @Composable () -> Unit {
        val photo = artists(name).firstOrNull()
        return {
            AvatarHeading(small, name, photo?.art) { photo?.let { onItemClick(it.item, "Home") } }
        }
    }
    row("More like ${seedName(1)}", take("t6", more(1), 10), header = avatarHeader("More like", seedName(1)))
    row("Albums by artists you follow", take("t7", albums("${turned(2)} album${angled(2)}") + albums("${turned(3)} album${angled(3)}"), 8))

    val featured = take("t8", albums("${artist(0)} album${angled(0)}"), 1).firstOrNull()
    preview("album", "More like ${artist(0)}", releasePreview(featured, featured?.subtitle?.ifBlank { artist(0) } ?: artist(0), featured?.let { "${it.title} \u2022 ${it.label ?: "Album"}" }.orEmpty(), (featured?.label ?: "Album").lowercase()))

    // Stations: the artists played most, then well-known ones of the same kind.
    val kinds = com.music.bitchord.ui.home.TasteArtists.kinds
    val near = kinds.filter { (_, names) -> topNames.take(8).any { t -> names.any { it.equals(t, true) } } }.ifEmpty { kinds }.flatMap { it.second }
    val stationNames = (topNames.filter { sure(it) }.take(5) + near.shuffled(deal(8)).take(8)).distinctBy { it.lowercase() }.take(10)
    fun ownSongs(name: String) = spokenOrSongs("s:$name").filter { firstName(it.artist).equals(name, true) && !it.isLong() }
    LaunchedEffect(stationNames) { stationNames.forEach { fetch("s:$it") } }
    val stationSeeds = stationNames.mapNotNull { ownSongs(it).firstOrNull()?.videoId }
    LaunchedEffect(stationSeeds) { stationSeeds.forEach { fetchTracks("t:$it") } }
    val made = stationNames.mapNotNull { n -> (heldOther["radio:$n"] as List<*>?)?.filterIsInstance<Song>()?.let { n to claim(it) } }.toMap()
    val radios = stationNames.mapNotNull { name ->
        val base = ownSongs(name)
        val seed = base.firstOrNull() ?: return@mapNotNull null
        val songs = made[name] ?: kept("radio:$name") {
            val around = stationSongs(seed)
            if (!ready || around.isEmpty()) emptyList()
            else unheard(base.take(6) + around).shuffled(deal(name.hashCode()))
                .distinctBy { it.sameAs() }.take(20).takeIf { it.size >= 5 }.orEmpty()
        }.also { claim(it) }
        if (songs.isEmpty()) null else seed to songs
    }.take(8)
    if (radios.size >= FEWEST) {
        val cards = radios.map { (seed, songs) ->
            Card("radio:${seed.videoId}", firstName(seed.artist), names(songs, 4), seed.thumbnailUrl, item = seed.card().item)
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
                        }, {
                            page("radio-${radios[index].first.videoId}", "${card.title} Radio", card.subtitle, card.art, songs, "Recommended Stations")
                        }, { hold(card) })
                    }
                }
            }
        }
    }

    if (custom.showPicks.value == 1) row("Recommended for today", take("t9", picks.map { it.card() }))
    row("For fans of ${seedName(2)}", take("t10", more(2), 10), header = avatarHeader("For fans of", seedName(2)))
    station(seeds.getOrNull(1), "More like ${seedName(1)} Radio", seedName(1))

    if (custom.showSongMix.value == 1) row("Top picks in new music", take("t11", newToYou.map { it.card() }), showAll = { DiscoverEntry.open.value = true })

    row("Your playlists", take("t12", ownPlaylists[0].orEmpty().map { it.card() }.filterNot { it.isLikedMusic() }))

    station(seeds.getOrNull(2), "Made for you", seedName(2), "made-1")

    val fans = take("t13", clean(playlists("${seedName(2)} mix${angled(3)}").take(3)), 1).firstOrNull()
    preview("fans", "For fans of ${seedName(2)}", releasePreview(fans, fans?.title.orEmpty(), "Playlist", "playlist"))

    val throwbacks = take("t14", decades.flatMap { clean(playlists(it).take(3)).take(1) }, 6)
    row("Throwback", throwbacks, showTitle = false, art = { card, index -> BigTextArt(card.art, decades.firstOrNull { d -> playlists(d).any { it.key == card.key } } ?: card.title) })

    // An audiobook has its turn every other refresh.
    if (round % 2 == 0) spokenCard("audiobook", book = true)

    val topMixes = genreNames.mapNotNull { g -> take("t15:$g", clean(playlists("$g mix").take(3)), 1).firstOrNull()?.let { g to it } }
    // Mixes of your artists' radios fill the row out, so there is never only one.
    val artistMixes = seeds.take(8).mapNotNull { seed ->
        val songs = kept("topmix:${seed.videoId}") { if (ready) stationSongs(seed).filter { sure(it.artist) }.distinctBy { it.sameAs() }.take(20).takeIf { it.size >= 5 }.orEmpty() else emptyList() }
        if (songs.isEmpty()) return@mapNotNull null
        val name = firstName(seed.artist)
        val item = HomeCollections.card("topmix-${seed.videoId}", HomeCollection("$name Mix", names(songs), seed.thumbnailUrl, songs))
        name to Card("topmix:${seed.videoId}", "$name Mix", names(songs), seed.thumbnailUrl, item = item)
    }
    val allMixes = (topMixes + artistMixes).distinctBy { it.first.lowercase() }.take(8)
    row("Your top mixes", allMixes.map { it.second }, showTitle = false, art = { card, index ->
        StripeArt(card.art, "${allMixes[index].first} Mix", MixStripes[index % MixStripes.size])
    })

    station(seeds.getOrNull(3), "Made for you", seedName(3), "made-2")
    val single = more(3).firstOrNull()?.song
    if (single != null) {
        val item = HomeCollections.card(single.videoId, HomeCollection(single.title, "Single \u2022 ${single.artist}", single.thumbnailUrl, listOf(single)))
        preview("single", "More like ${seedName(3)}", Preview(single.videoId, firstName(single.artist), "${single.title} \u2022 Single", single.thumbnailUrl, listOf(single), "single", item))
    }

    // Songs that sit near what you already play, a different artist's circle in each row.
    for (i in 3..6) {
        val seed = seeds.getOrNull(i) ?: continue
        row("Because you listen to ${seedName(i)}", take("t16:$i", stationSongs(seed).drop(1).distinctBy { firstName(it.artist) }.map { it.card() }, 10))
    }

    if (genre != null) {
        val throwbacks = take("t17", decades.flatMap { clean(playlists(it).take(3)).take(1) }, 6)
        row("Throwback", throwbacks, showTitle = false, art = { card, index -> BigTextArt(card.art, decades.firstOrNull { d -> playlists(d).any { it.key == card.key } } ?: card.title) })
        row("$genre for every mood", take("t18", moods.flatMap { clean(playlists(it).take(3)) }, 8), showTitle = false, art = { card, _ -> BigTextArt(card.art, card.title) })
    }

    // ---- audiobooks sit near the bottom ----
    chartRow("Your top songs this month", "mine:$token")
    madeFor[token]?.takeIf { it.size >= FEWEST }?.let { lists ->
        sections += Section("ListenBrainz for you") {
            Column {
                Heading("ListenBrainz for you")
                ShelfRow(PaddingValues(horizontal = PAGE_GUTTER), Arrangement.spacedBy(16.dp)) {
                    items(lists.size) { i ->
                        val (name, id) = lists[i]
                        val card = Card("lbyou:$id", name, "Made from your listens", null, item = ShelfItem(name, "ListenBrainz", null, null, null))
                        CardView(card, fittedWidth(BigCard), false, {
                            Box(Modifier.fillMaxSize().background(MixStripes[i % MixStripes.size]), contentAlignment = Alignment.Center) {
                                Text(name, color = Color.Black, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp))
                            }
                        }, { openWeekly(name, id) }, {})
                    }
                }
            }
        }
    }
    if (!learned) sections += Section("Popular podcasts") { com.music.bitchord.ui.podcasts.PopularPodcasts() }
    row("Audiobooks for you", if (learned) myBooks else myBooks + take("t19", bookCards, 8))
    if (genre != null) row("New in $genre", take("t20", albums("new $genre releases", true), 10))


    val groups: List<Pair<String, List<Card>>> = when (chosen) {
        1 -> listOf("Quick picks" to quick.drop(2)) + music        3 -> listOf("Your favourites" to myBooks, "Famous audiobooks" to bookCards)
        else -> emptyList()
    }.filter { it.second.isNotEmpty() }
    val filterKeys = when (chosen) {
        2 -> showQueries.map { "v:$it" }
        3 -> bookQueries.map { "v:$it" }
        else -> emptyList()
    }

    // Every section has its own fixed place: a refresh changes what is in it, never where it is.
    val foot = setOf("Popular podcasts", "Audiobooks for you", "New in $genre", "year")
    val placed = sections.filter { it.id !in foot } + sections.filter { it.id in foot }

    val shown: List<Section> = if (chosen == 0) {
        placed
            .filterNot { it.id.lowercase() in hidden }
            // The quick grid stays first; sections moved by hand go up or down from their place.
            .sortedByDescending { if (it.id == "quick") Int.MAX_VALUE else if (it.id == "lyrics") Int.MAX_VALUE - 1 else order[it.id.lowercase()] ?: 0 }
    } else if (chosen == 2) listOf(Section("podcasts-home") { com.music.bitchord.ui.podcasts.PodcastsHome() })
    else buildList {
        if (chosen == 3) {
            add(Section("book-categories") { com.music.bitchord.ui.podcasts.AudiobookCategories() })
            com.music.bitchord.ui.podcasts.HomeBookShelves.forEach { shelf ->
                add(Section("books-${shelf.title}") { com.music.bitchord.ui.podcasts.BookShelf(shelf) })
            }
        }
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

    SideEffect { com.music.bitchord.ui.podcasts.PodcastNav.play = onPlaySongs }

    val next = shown.distinctBy { it.id }
    val show = ready && shownFor == round
    if (show) SideEffect { onScreen = next; onScreenTab = chosen; HomeShown.ready = true }
    val page = if (show) next else if (onScreenTab == chosen) onScreen else emptyList()
    // A new deal is shown only once its songs, lists and covers are all in.
    val arts = androidx.compose.runtime.rememberUpdatedState(music.take(10).flatMap { row -> row.second.take(3).mapNotNull { it.art } })
    val context = coil3.compose.LocalPlatformContext.current
    LaunchedEffect(round, ready) {
        if (!ready || shownFor == round) return@LaunchedEffect
        val refresh = onScreen.isNotEmpty()
        // Radios and station lists are only asked for once the first lists are in.
        kotlinx.coroutines.withTimeoutOrNull(if (refresh) 6_000L else 2_500L) {
            var quiet = 0
            while (quiet < 4) {
                delay(100)
                quiet = if (asked.isEmpty()) quiet + 1 else 0
            }
        }
        val loader = coil3.SingletonImageLoader.get(context)
        kotlinx.coroutines.withTimeoutOrNull(2_500) {
            kotlinx.coroutines.coroutineScope {
                arts.value.forEach { art ->
                    launch { loader.execute(coil3.request.ImageRequest.Builder(context).data(art.artworkAt(544)).build()) }
                }
            }
        }
        shownFor = round
        if (refresh) listState.scrollToItem(0)
    }
    Column(Modifier.fillMaxSize()) {
        ChipsBar(chosen, avatarUrl, onProfile)
        if (refreshing || (!show && page.isNotEmpty())) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(26.dp), color = Green, strokeWidth = 2.5.dp)
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
            item(key = "extra") { headerExtra() }
            if (signIn != null) item(key = "sign-in") { signIn() }
            if (page.isEmpty() && !show && chosen != 2) items(3, key = { "loading-$it" }) { Waiting() }
            else if (chosen > 0 && chosen != 2 && groups.isEmpty()) {
                val gaveUp = filterKeys.isNotEmpty() && filterKeys.all { it in failed }
                if (gaveUp) item(key = "finding") {
                    Text(
                        "Couldn't load. Tap to try again.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable { filterKeys.forEach(::fetch) }.padding(32.dp),
                    )
                } else items(3, key = { "waiting-$it" }) { Waiting() }
            }
            items(if (chosen == 2) next else page, key = { it.id }) { section ->
                Box(Modifier.padding(bottom = if (chosen == 0) 28.dp else 0.dp)) {
                    if (chosen > 0 || section.id == "quick" || section.id == "year") section.body()
                    else com.music.bitchord.ui.components.HoldMenu(
                        title = section.id,
                        topBand = 44.dp,
                        actions = {
                            listOf(
                                com.music.bitchord.ui.components.HoldAction("Hide this section", icon = com.music.bitchord.ui.icons.PrismGlyphs.Hidden) { com.music.bitchord.ui.HomeEdits.hide(section.id) },
                                com.music.bitchord.ui.components.HoldAction("Move to the top", icon = Icons.Rounded.VerticalAlignTop) { com.music.bitchord.ui.HomeEdits.toTop(section.id) },
                                com.music.bitchord.ui.components.HoldAction("Move to the bottom", icon = Icons.Rounded.VerticalAlignBottom) { com.music.bitchord.ui.HomeEdits.toBottom(section.id) },
                            ) + if (com.music.bitchord.ui.HomeEdits.hidden.value.isNotEmpty()) {
                                listOf(com.music.bitchord.ui.components.HoldAction("Show hidden sections", icon = com.music.bitchord.ui.icons.PrismGlyphs.Visible) { com.music.bitchord.ui.HomeEdits.showAll() })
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
    com.music.bitchord.ui.components.WarmOnScreen(card.song?.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(card.song?.videoId ?: card.item.videoId)
    Row(
        Modifier.fillMaxWidth().longPressMenuClickable(onClick = onClick, onLongClick = onHold, markId = card.item.videoId)
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(
            coverOf(card), null,
            Modifier.size(64.dp).clip(if (card.round) CircleShape else artCorner(6)).background(MaterialTheme.colorScheme.surfaceVariant), 226,
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(shortTitle(card.title), color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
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
        Modifier.fillMaxWidth().prismPage(MaterialTheme.colorScheme.background).windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(chip).clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
            if (avatarUrl != null) AsyncImage(avatarUrl, "Profile", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(com.music.bitchord.ui.icons.PrismGlyphs.Person, "Profile", tint = ink, modifier = Modifier.size(20.dp))
        }
        listOf("All" to 3f, "Music" to 5f, "Podcasts" to 7f, "Audiobooks" to 9f).forEachIndexed { i, (name, share) ->
            val on = chosen == i
            Box(
                Modifier.weight(share + 3f).height(33.dp).prismChip(on)
                    .clickable { HomeFilter.chosen.value = if (on) 0 else i },
                contentAlignment = Alignment.Center,
            ) {
                Text(name, color = if (on) Color.White else ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, softWrap = false)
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
                "Show all", color = if (ink.luminance() < 0.5f) Color(0xFF001A4D) else Color(0xFFDBE1FF), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp).clip(CircleShape)
                    .background(if (ink.luminance() < 0.5f) Color(0xFFDCE2FA) else Color(0xFF2F3B66))
                    .clickable(onClick = showAll).padding(horizontal = 14.dp, vertical = 7.dp),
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

/** Two to a row: flat pills, the cover set into the left end, the full title beside it. */
@Composable
private fun QuickGrid(cards: List<Card>, onClick: (Card) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    // Tile and cover take the same share of their height as a corner (Settings, Home screen),
    // so the cover's curve always stays in proportion to the tile's.
    val shape = pillCorner()
    val face = if (isLight()) ink.copy(alpha = 0.07f) else Color(0xFF2A2A2A)
    Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { card ->
                    com.music.bitchord.ui.podcasts.WarmWhileShown(card.song?.videoId ?: card.item.videoId)
                    Row(
                        Modifier.weight(1f).height(58.dp)
                            .clip(shape).background(face)
                            .clickable { onClick(card) }
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val art = Modifier.size(48.dp).clip(shape)
                        when (card.item.browseId) {
                            "VLLM" -> com.music.bitchord.ui.components.CollectionArt(liked = true, art)
                            "local:downloads" -> com.music.bitchord.ui.components.CollectionArt(liked = false, art)
                            else -> Cover(coverOf(card), null, art.background(ink.copy(alpha = 0.08f)), 226)
                        }
                        // Every pill is one size: a long name shows what fits.
                        Text(
                            shortTitle(card.title), color = ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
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
    com.music.bitchord.ui.components.WarmOnScreen(card.song?.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(card.song?.videoId ?: card.item.videoId)
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.width(width).longPressMenuClickable(onClick = onClick, onLongClick = onHold, markId = card.item.videoId)) {
        Box(Modifier.size(width).clip(if (card.round) CircleShape else com.music.bitchord.ui.artCorner(8)).background(ink.copy(alpha = 0.08f))) {
            if (com.music.bitchord.ui.podcasts.PodcastNav.busy(card.song?.videoId)) Box(
                Modifier.align(Alignment.Center).zIndex(1f).size(44.dp).clip(CircleShape).background(Color(0xB3000000)),
                contentAlignment = Alignment.Center,
            ) { Busy(24.dp, Color.White) }
            if (art != null) art() else when (card.item.browseId) {
                "VLLM" -> LikedMusicArt(Modifier.fillMaxSize())
                // A show's or book's art sits within its card, so no corner of it is cut.
                else -> if (card.label == "Podcast" || card.label == "Audiobook") {
                    com.music.bitchord.ui.podcasts.FramedCover(coverOf(card), card.title, Modifier.fillMaxSize())
                } else Cover(coverOf(card), card.title, Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(10.dp))
        card.label?.let { Text(it, color = grey, fontSize = 14.sp, lineHeight = 20.sp) }
        if (showTitle) Text(shortTitle(card.title), color = ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (card.subtitle.isNotBlank()) Text(card.subtitle, color = grey, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** A mix cover with its name on a coloured plate near the bottom. */
@Composable
private fun BandArt(cover: String?, name: String, plate: Color, ink: Color) {
    Box(Modifier.fillMaxSize().background(Color(0xFF12314A))) {
        Cover(cover, name, Modifier.fillMaxSize())
        CoverPill(name, plate, ink, Modifier.align(Alignment.BottomCenter))
    }
}

/** A cover's name in a centred, fully rounded pill. */
@Composable
private fun CoverPill(name: String, colour: Color, ink: Color, modifier: Modifier) {
    Text(
        name, color = ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, maxLines = 2,
        modifier = modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
            .clip(pillCorner()).background(colour)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/** A cover with a big white title written over its lower part. */
@Composable
private fun BigTextArt(cover: String?, title: String) {
    Box(Modifier.fillMaxSize()) {
        Cover(cover, title, Modifier.fillMaxSize())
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
        Cover(cover, name, Modifier.fillMaxSize())
        CoverPill(name, colour, Color.Black, Modifier.align(Alignment.BottomCenter))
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

private val PagedKinds = setOf("Single", "Audiobook", "Podcast")

/** The published cover for a card: a show's or book's own, or a song's where YouTube has a video frame. */
@Composable
private fun coverOf(card: Card): String? {
    val kind = card.label ?: card.subtitle.substringBefore(" \u2022 ")
    // An episode is looked up by its show.
    val line = if (kind == "Podcast" && card.song != null) "Podcast \u2022 ${card.song.artist}" else card.label ?: card.subtitle
    return cardArt(card.art, card.title, line)
}

/** What one large preview card shows, and the page it opens. */
private class Preview(
    val id: String,
    val name: String,
    val line: String,
    val art: String?,
    val songs: List<Song>,
    val kind: String,
    val item: ShelfItem,
    /** Set for an episode or audiobook card, which tells what it is about instead of listing songs. */
    val about: String? = null,
)

/**
 * The large card in the colour of its own cover: cover, name, what is on it, the Preview
 * pill, add and play. A tap anywhere else opens its page.
 */
@Composable
private fun PreviewCard(data: Preview, onOpen: () -> Unit, onPlay: () -> Unit, onMore: () -> Unit) {
    val soft = Color.White.copy(alpha = 0.75f)
    val palette = rememberArtworkPalette(data.art, dark = true)
    val colour = lerp(palette.accent, Color.Black, 0.55f)
    val now by CardPreview.now.collectAsState()
    val playing = now?.takeIf { it.first == data.id }?.second
    var added by remember(data.id) { mutableStateOf(false) }
    LaunchedEffect(data.id) { CardPreview.warm?.invoke(data.songs) }
    DisposableEffect(data.id) {
        onDispose {
            if (CardPreview.now.value?.first == data.id) CardPreview.stop?.invoke()
            CardPreview.cool?.invoke(data.songs)
        }
    }
    Column(
        Modifier.padding(horizontal = PAGE_GUTTER).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(10)).background(colour)
            .clickable(onClick = onOpen).padding(14.dp),
    ) {
        Row {
            Cover(if (data.about != null) data.art else officialArt(data.art, data.line.substringBefore(" \u2022 "), data.name), null, Modifier.size(80.dp).clip(com.music.bitchord.ui.artCorner(4)), 226)
            Column(Modifier.weight(1f).padding(start = 14.dp, top = 2.dp)) {
                Text(data.name, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                Text(data.line, color = soft, fontSize = 14.sp, lineHeight = 19.sp)
            }
            Icon(com.music.bitchord.ui.icons.PrismGlyphs.MoreVertical, "More", tint = soft, modifier = Modifier.size(24.dp).clickable(onClick = onMore))
        }
        Spacer(Modifier.height(14.dp))
        val count = if (data.songs.size == 1) "1 song" else "${data.songs.size} songs"
        Text(
            data.about ?: ("$count \u2022 " + data.songs.take(8).joinToString(" \u2022 ") { it.title }),
            color = soft, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f))
                        .clickable { if (playing != null) CardPreview.stop?.invoke() else CardPreview.start?.invoke(data.id, data.songs) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // As Spotify has it: a muted speaker before, three moving bars while heard.
                    if (playing != null) Bars() else MutedSpeaker()
                    Spacer(Modifier.width(8.dp))
                    Text(
                        playing ?: "Preview ${data.kind}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, softWrap = false,
                        modifier = if (playing != null) Modifier.weight(1f, fill = false).basicMarquee(iterations = Int.MAX_VALUE) else Modifier,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .clickable {
                        val song = data.songs.first()
                        if (data.about != null) {
                            val book = data.kind == "audiobook"
                            AddTo.request = AddRequest(data.name, data.art, data.songs, if (book) "Add to Your Library" else "Add to Your Episodes", added) {
                                if (book) com.music.bitchord.ui.home.Loved.toggle(song) else com.music.bitchord.ui.home.Loved.toggleEpisode(song)
                                added = !added
                            }
                        } else AddTo.request = AddRequest(data.name, data.songs.firstOrNull()?.thumbnailUrl, data.songs, if (added) "Added to Your Library" else "Add to Your Library", added) {
                            HomeCollections.save?.invoke(data.name, data.songs)
                            added = true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
            Box(
                Modifier.size(30.dp).clip(CircleShape)
                    .then(if (added) Modifier.background(Green) else Modifier.border(1.5.dp, Color.White, CircleShape))
                    ,
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (added) com.music.bitchord.ui.icons.PrismGlyphs.Check else com.music.bitchord.ui.components.ThickIcons.Add, "Add to library", tint = if (added) Color.Black else Color.White, modifier = Modifier.size(18.dp))
            }
            }
            Spacer(Modifier.width(10.dp))
            val nav = com.music.bitchord.ui.podcasts.PodcastNav
            val mineNow = data.songs.any { it.videoId == nav.playingId }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White)
                    .clickable { CardPreview.stop?.invoke(); if (mineNow) nav.toggle?.invoke() else onPlay() },
                contentAlignment = Alignment.Center,
            ) {
                val pause = mineNow && nav.playing
                if (data.songs.any { nav.busy(it.videoId) }) Busy(24.dp, Color.Black)
                else Icon(if (pause) com.music.bitchord.ui.icons.PrismGlyphs.Pause else com.music.bitchord.ui.icons.PrismGlyphs.Play, if (pause) "Pause" else "Play", tint = Color.Black, modifier = Modifier.size(28.dp))
            }
        }
    }
}

/** Three bars that rise and fall while a preview is heard. */
@Composable
private fun Bars() {
    val t by rememberInfiniteTransition(label = "bars").animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "bars",
    )
    Canvas(Modifier.size(18.dp)) {
        val u = size.width / 18f
        floatArrayOf(0.5f, 0.75f, 1f).forEachIndexed { i, most ->
            val h = 13f * u * most * (0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(t + i * 1.7f)))
            drawRect(Color.White, Offset((3f + i * 4.8f) * u, 15.5f * u - h), Size(2.4f * u, h))
        }
    }
}

/** Spotify's muted speaker, traced point for point: an outlined horn and a small cross. */
@Composable
private fun MutedSpeaker() {
    Canvas(Modifier.size(20.dp).semantics { contentDescription = "Preview sound" }) {
        val u = size.width / 450f
        val line = Stroke(width = 34f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val horn = Path().apply {
            moveTo(260f * u, 38f * u)
            lineTo(260f * u, 411f * u)
            lineTo(55f * u, 291f * u)
            cubicTo(12f * u, 266f * u, 12f * u, 183f * u, 55f * u, 158f * u)
            close()
        }
        drawPath(horn, Color.White, style = line)
        drawLine(Color.White, Offset(333f * u, 178f * u), Offset(425f * u, 268f * u), line.width, StrokeCap.Round)
        drawLine(Color.White, Offset(425f * u, 178f * u), Offset(333f * u, 268f * u), line.width, StrokeCap.Round)
    }
}

/** An episode as its own row: cover, title in full, the show, add, length and play. */
@Composable
private fun EpisodeRow(card: Card, onOpen: () -> Unit, onPlay: () -> Unit) {
    com.music.bitchord.ui.components.WarmOnScreen(card.song?.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(card.song?.videoId ?: card.item.videoId)
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val added = card.song?.let { com.music.bitchord.ui.home.Loved.hasEpisode(it) } == true
    val art = coverOf(card)
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = PAGE_GUTTER, vertical = 9.dp)) {
        com.music.bitchord.ui.podcasts.FramedCover(coverOf(card), null, Modifier.size(95.dp), 226)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(shortTitle(card.title), color = ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
            Text(card.subtitle, color = grey, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (added) com.music.bitchord.ui.icons.PrismGlyphs.CheckCircle else com.music.bitchord.ui.components.ThickIcons.AddCircle, "Save episode",
                    tint = if (added) Green else grey,
                    modifier = Modifier.size(26.dp).clip(CircleShape).clickable {
                        card.song?.let { song ->
                            AddTo.request = AddRequest(card.title, art, listOf(song), if (added) "Remove from Your Episodes" else "Add to Your Episodes", added) {
                                com.music.bitchord.ui.home.Loved.toggleEpisode(song)
                            }
                        }
                    },
                )
                Text(card.song?.durationText.orEmpty(), color = grey, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Box(Modifier.size(32.dp).clip(CircleShape).background(ink).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
                    if (com.music.bitchord.ui.podcasts.PodcastNav.busy(card.song?.videoId)) Busy(16.dp, MaterialTheme.colorScheme.background)
                    else Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, "Play", tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

/** Where cards will be, while the first search on a new phone is on its way. */
@Composable
private fun Waiting() {
    val grey = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f)
    Row(Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(2) {
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(com.music.bitchord.ui.appCorner(8)).background(grey))
                Box(Modifier.padding(top = 10.dp).fillMaxWidth(0.8f).height(14.dp).clip(RoundedCornerShape(50)).background(grey))
                Box(Modifier.padding(top = 8.dp).fillMaxWidth(0.5f).height(12.dp).clip(RoundedCornerShape(50)).background(grey))
            }
        }
    }
}
