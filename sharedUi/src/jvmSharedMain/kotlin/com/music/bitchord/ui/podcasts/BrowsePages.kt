package com.music.bitchord.ui.podcasts

import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyRow
import com.music.bitchord.ui.screens.shortTitle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import com.music.bitchord.ui.home.Loved
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.ListenBrainzCharts
import com.music.bitchord.data.LongForm
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.components.Cover
import com.music.bitchord.ui.components.officialArt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

private fun book(title: String, color: Long, query: String = title) = PodcastCategory(title, null, "$query full audiobook", color)

internal val BookCategories = listOf(
    book("All audiobooks", 0xFF1E3264, "best"), book("Nonfiction", 0xFF5F8100), book("Biography & Memoir", 0xFF006450, "biography memoir"),
    book("Business & Careers", 0xFFE13300, "business"), book("Self-Help", 0xFFD84000, "self help"), book("Money & Investing", 0xFF27856A, "money investing"),
    book("Fiction & Literature", 0xFF477D95, "fiction novel"), book("Mystery & Thriller", 0xFF503750, "mystery thriller"), book("Romance", 0xFFE8105B),
    book("Sci-Fi & Fantasy", 0xFF8D67AB, "science fiction fantasy"), book("Horror", 0xFF7D1D1D), book("Comedy & Humor", 0xFFAF2896, "comedy humor"),
    book("History", 0xFF777777), book("Philosophy", 0xFF503750), book("Science & Technology", 0xFF0D73EC, "science"),
    book("Health & Wellness", 0xFF27856A, "health"), book("Religion & Spirituality", 0xFF8C6D1F, "christian spiritual"),
    book("Young Adult", 0xFFE1118C), book("Kids & Family", 0xFFD84000, "children's"), book("Classics", 0xFF1E3264),
    book("Poetry", 0xFF8D67AB), book("True Crime", 0xFF503750), book("Politics", 0xFF006450),
)

/** ListenBrainz's own tags, which its listeners give the music. */
private val Tags = listOf(
    "pop", "hip hop", "r&b", "afrobeats", "amapiano", "rock", "country", "gospel", "reggae", "dancehall", "jazz", "soul",
    "blues", "electronic", "house", "dance", "indie", "folk", "classical", "latin", "k-pop", "metal", "punk", "funk",
)

private class Feed(query: String) {
    // Last time's answer is on the page at once; a fresh one takes its place when it lands.
    val songs = mutableStateListOf<Song>().apply { addAll(LongForm.saved(query)) }
    var next: String? = null
    var loading by mutableStateOf(false)
    var ended by mutableStateOf(false)
    var failed by mutableStateOf(false)
    private var fresh = false

    fun more(query: String) {
        if (loading || ended) return
        loading = true
        failed = false
        work.launch {
            runCatching {
                if (!fresh) {
                    val page = LongForm.search(query)
                    if (page != null && page.songs.isNotEmpty()) {
                        songs.clear()
                        songs.addAll(page.songs.distinctBy { it.videoId })
                        next = page.next
                        ended = page.next == null
                        fresh = true
                        return@runCatching
                    }
                    if (page == null || page.next == null) {
                        failed = true
                        return@runCatching
                    }
                    next = page.next
                    fresh = true
                }
                // A page can hold nothing new, so a few are read before giving up.
                repeat(4) {
                    val page = LongForm.search(query, next)
                    if (page == null) {
                        failed = true
                        return@runCatching
                    }
                    val new = page.songs.filter { n -> songs.none { it.videoId == n.videoId } }
                    songs.addAll(new)
                    next = page.next
                    ended = page.next == null
                    if (new.isNotEmpty() || ended) return@runCatching
                }
                ended = true
            }.onFailure { failed = true }
            loading = false
        }.invokeOnCompletion { loading = false }
    }

    /** Asks for the first page, once, however much was saved. */
    fun start(query: String) {
        if (!fresh) more(query)
    }
}

private val work = CoroutineScope(SupervisorJob() + Dispatchers.Main)
private val feedsByQuery = HashMap<String, Feed>()

@Composable
private fun rememberFeed(query: String): Feed = remember(query) { feedFor(query) }

private fun feedFor(query: String): Feed = feedsByQuery.getOrPut(query) { Feed(query) }

private var preloaded = false

/** Fills every category quietly as the app opens, two at a time, so none is waited for. */
fun preloadShelves() {
    if (preloaded) return
    preloaded = true
    work.launch {
        BookCategories.chunked(2).forEach { pair ->
            pair.map { c -> c.term.orEmpty() }.forEach { feedFor(it).start(it) }
            var waited = 0
            while (pair.any { feedFor(it.term.orEmpty()).loading } && waited++ < 60) delay(500)
        }
        preloadPodcasts()
    }
}

/** Endless rows of YouTube's long videos; reaching the end asks for the next page. */
private fun LazyListScope.videos(query: String, feed: Feed) {
    val rows = feed.songs.chunked(2)
    items(rows.size) { i ->
        if (i >= rows.size - 3) LaunchedEffect(feed.songs.size) { feed.more(query) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rows[i].forEach { song ->
                Column(Modifier.weight(1f).clickable { PodcastNav.start(feed.songs.toList(), feed.songs.indexOf(song)) }) {
                    Box {
                        Cover(song.thumbnailUrl, song.title, Modifier.fillMaxWidth().aspectRatio(1f).clip(appCorner(8)), 544)
                        if (query.contains("audiobook", ignoreCase = true)) Box(
                            Modifier.align(Alignment.TopEnd).padding(6.dp).size(34.dp).clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)).clickable { Loved.toggle(song) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (Loved.has(song)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Love audiobook",
                                tint = if (Loved.has(song)) Color(0xFF1ED760) else Color.White, modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(song.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(song.artist, song.durationText).joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (rows[i].size == 1) Spacer(Modifier.weight(1f))
        }
    }
    item {
        LaunchedEffect(query) { feed.start(query) }
        when {
            feed.failed -> Text("YouTube did not answer. Tap to try again.\n${LongForm.trouble}", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { feed.more(query) }.padding(16.dp))
            feed.ended && feed.songs.isEmpty() -> Text("Nothing was found here.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            !feed.ended -> Text("Loading more…", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
        }
    }
}

/** A category's own page of audiobooks. */
@Composable
internal fun BooksPage(category: PodcastCategory) {
    val query = category.term.orEmpty()
    val feed = rememberFeed(query)
    Page(category.title, Color(category.color).copy(alpha = 0.25f)) { videos(query, feed) }
}

/** A podcast category: the directory's shows, then YouTube's, without end. */
@Composable
internal fun CategoryPage(category: PodcastCategory) {
    val shows by produceState<List<com.music.bitchord.data.PodcastShow>?>(null, category.title) { value = showsOf(category) }
    val query = "${category.term ?: category.title} podcast"
    val feed = rememberFeed(query)
    var onYouTube by remember(category.title) { mutableStateOf(false) }
    Page(category.title, Color(category.color).copy(alpha = 0.25f)) {
        item {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Shows", !onYouTube) { onYouTube = false }
                Chip("From YouTube", onYouTube) { onYouTube = true }
            }
        }
        if (onYouTube) videos(query, feed) else when {
            shows == null -> item { Note("Loading shows…") }
            shows!!.isEmpty() -> item { Note("Shows could not be loaded. Check your connection and open this again.") }
            else -> items(shows!!.chunked(3)) { ShowRow(it) }
        }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        color = if (on) Color.Black else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape)
            .background(if (on) Color(0xFF1ED760) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp),
    )
}

@Composable
private fun BookTiles(list: List<PodcastCategory>) {
    Column {
        list.chunked(2).forEach { pair ->
            Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { category ->
                    Box(
                        Modifier.weight(1f).height(96.dp).clip(appCorner(8)).background(Color(category.color))
                            .clickable { PodcastNav.open(PodcastPage.Books(category)) },
                    ) {
                        Text(category.title, color = Color.White, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(12.dp))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Every audiobook category, on Home's "Audiobooks" chip. */
@Composable
fun AudiobookCategories() {
    Column {
        Head("Audiobook categories")
        BookTiles(BookCategories)
    }
}

/** The categories shown as rows of their own on Home's "Audiobooks" chip. */
val HomeBookShelves: List<PodcastCategory> get() = BookCategories.drop(1).take(12)

/** One category's books in a row that goes on as it is scrolled. */
@Composable
fun BookShelf(category: PodcastCategory) {
    val query = category.term.orEmpty()
    val feed = rememberFeed(query)
    LaunchedEffect(query) { feed.start(query) }
    Column {
        Box(Modifier.clickable { PodcastNav.open(PodcastPage.Books(category)) }) { Head(category.title) }
        if (feed.failed && feed.songs.isEmpty()) Text(
            "YouTube did not answer. Tap to try again.\n${LongForm.trouble}", color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable { feed.more(query) }.padding(16.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(feed.songs.size) { i ->
                val song = feed.songs[i]
                if (i >= feed.songs.size - 3) LaunchedEffect(feed.songs.size) { feed.more(query) }
                Column(Modifier.width(150.dp).clickable { PodcastNav.start(feed.songs.toList(), i) }) {
                    Cover(song.thumbnailUrl, song.title, Modifier.size(150.dp).clip(appCorner(8)), 544)
                    Spacer(Modifier.height(6.dp))
                    Text(shortTitle(song.title), color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun AllBooksPage() {
    Page("Audiobooks", Color(0x401E3264)) { item { AudiobookCategories() } }
}

private val chartCache = HashMap<String, List<ListenBrainzCharts.Entry>>()

/** Music as ListenBrainz orders it: its charts, and its listeners' genre tags. */
@Composable
internal fun MusicPage() {
    Page("Music", Color(0x40E13300)) {
        item { Head("Charts") }
        items(
            listOf(
                "Top songs this week" to "songs:week", "Top songs this month" to "songs:month", "Top songs this year" to "songs:year",
                "Top songs of all time" to "songs:all_time", "Fresh releases" to "fresh",
            ),
        ) { (title, key) -> Line(title) { PodcastNav.open(PodcastPage.Chart(title, key)) } }
        item { Head("Genres") }
        items(Tags) { tag ->
            val title = tag.split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            Line(title) { PodcastNav.open(PodcastPage.Chart(title, "tag:$tag")) }
        }
    }
}

@Composable
private fun Line(title: String, onClick: () -> Unit) {
    Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp))
}

private suspend fun entries(key: String): List<ListenBrainzCharts.Entry> = when {
    key == "fresh" -> ListenBrainzCharts.freshReleases()
    key.startsWith("tag:") -> ListenBrainzCharts.tagSongs(key.removePrefix("tag:"))
    else -> ListenBrainzCharts.topSongs(key.substringAfter(':'))
}

/** The song on YouTube Music that a chart line names. */
private suspend fun find(entry: ListenBrainzCharts.Entry): Song? =
    YtMusicRepository.search("${entry.title} ${entry.artist}", com.music.bitchord.data.model.SearchFilter.SONGS).getOrNull().orEmpty()
        .firstNotNullOfOrNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }

/** One chart or genre: tapping a line plays it, with the lines after it queued. */
@Composable
internal fun ChartPage(title: String, key: String) {
    val list by produceState(chartCache[key], key) {
        if (value == null) value = entries(key).also { if (it.isNotEmpty()) chartCache[key] = it }
    }
    var finding by remember { mutableStateOf<String?>(null) }
    Page(title, Color(0x40E13300)) {
        val rows = list
        if (rows == null) item { Note("Loading from ListenBrainz…") }
        else if (rows.isEmpty()) item { Note("ListenBrainz sent nothing back. Try again later.") }
        else items(rows.size) { i ->
            val entry = rows[i]
            Row(
                Modifier.fillMaxWidth().clickable {
                    finding = entry.title
                    work.launch {
                        // The tapped song and the next few, looked up together so it starts soon.
                        val songs = rows.drop(i).take(6).map { e -> async { find(e) } }.awaitAll()
                        if (finding == entry.title) {
                            val found = songs.filterNotNull()
                            if (found.isNotEmpty()) PodcastNav.start(found, 0)
                            finding = null
                        }
                    }
                }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.width(34.dp))
                Cover(officialArt(entry.cover, entry.title, entry.artist), null, Modifier.size(56.dp).clip(appCorner(6)), 226)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(entry.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (finding == entry.title) "Finding…" else entry.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
