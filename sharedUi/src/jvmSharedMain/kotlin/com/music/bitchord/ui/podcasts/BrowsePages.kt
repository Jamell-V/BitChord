package com.music.bitchord.ui.podcasts

import com.music.bitchord.ui.artCorner
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import com.music.bitchord.ui.home.AddRequest
import com.music.bitchord.ui.home.AddTo
import com.music.bitchord.ui.components.prismChip
import com.music.bitchord.ui.home.Freshness
import kotlinx.coroutines.delay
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
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.LongForm
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.components.Cover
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
    book("Religion & Spirituality", 0xFF8C6D1F, "christian spiritual"),
    book("Young Adult", 0xFFE1118C), book("Kids & Family", 0xFFD84000, "children's"), book("Classics", 0xFF1E3264),
    book("Poetry", 0xFF8D67AB), book("Politics", 0xFF006450),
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
    }
    // Podcasts on their own, at once: they used to wait behind every book shelf.
    work.launch { preloadPodcasts() }
}

/** Endless rows of YouTube's long videos; reaching the end asks for the next page. */
private fun LazyListScope.videos(query: String, feed: Feed) {
    val rows = feed.songs.chunked(2)
    items(rows.size) { i ->
        if (i >= rows.size - 3) LaunchedEffect(feed.songs.size) { feed.more(query) }
        if (query.contains("audiobook", ignoreCase = true)) LaunchedEffect(rows[i].map { it.videoId }) {
            PodcastNav.warm?.invoke(rows[i].map { it.videoId })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rows[i].forEach { song ->
                Column(Modifier.weight(1f).clickable { PodcastNav.start(feed.songs.toList(), feed.songs.indexOf(song)) }) {
                    Box {
                        FramedCover(song.thumbnailUrl, song.title, Modifier.fillMaxWidth().aspectRatio(1f), 544)
                        if (query.contains("audiobook", ignoreCase = true)) Box(
                            Modifier.align(Alignment.TopEnd).padding(6.dp).size(34.dp).clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)).clickable {
                                    val had = Loved.has(song)
                                    AddTo.request = AddRequest(song.title, song.thumbnailUrl, listOf(song), if (had) "Remove from Your Audiobooks" else "Add to Your Audiobooks", had) { Loved.toggle(song) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (Loved.has(song)) com.music.bitchord.ui.icons.PrismGlyphs.Check else com.music.bitchord.ui.components.ThickIcons.Add, "Add audiobook",
                                tint = if (Loved.has(song)) com.music.bitchord.ui.components.PrismViolet else Color.White, modifier = Modifier.size(20.dp),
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
    val famous = famousBooks(category.title)
    Page(category.title, Color(category.color).copy(alpha = 0.25f)) {
        items(famous.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { BookCard(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Head("More full audiobooks on YouTube") }
        videos(query, feed)
    }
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
        color = if (on) Color.White else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape)
            .prismChip(on)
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
        val mine = Loved.shows.filter { it.genre == "Audiobook" }
        if (mine.isNotEmpty()) {
            Head("Your audiobooks")
            mine.chunked(3).forEach { ShowRow(it) }
        }
        Head("Audiobook categories")
        BookTiles(BookCategories)
    }
}

/** The categories shown as rows of their own on Home's "Audiobooks" chip. */
val HomeBookShelves: List<PodcastCategory> get() = BookCategories.drop(1).take(12)

/** One category's best known books in a row. */
@Composable
fun BookShelf(category: PodcastCategory) {
    val round = Freshness.round
    val famous = Freshness.pick(famousBooks(category.title).shuffled(kotlin.random.Random(round * 31 + category.title.hashCode())), 8, 6) { "b:${it.title}" }
    if (famous.isEmpty()) return
    Column {
        Box(Modifier.clickable { PodcastNav.open(PodcastPage.Books(category)) }) { Head(category.title) }
        com.music.bitchord.ui.components.ShelfRow(PaddingValues(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            items(famous.size) { i -> BookCard(famous[i], Modifier.width(com.music.bitchord.ui.components.fittedWidth(150.dp))) }
        }
    }
}

@Composable
internal fun AllBooksPage() {
    Page("Audiobooks", Color(0x401E3264)) { item { AudiobookCategories() } }
}

@Composable
internal fun LikedBooksPage() {
    val books = Loved.books
    val shows = Loved.shows.filter { it.genre == "Audiobook" }
    Page("Liked Audiobooks", Color(0x401E3264)) {
        if (books.isEmpty() && shows.isEmpty()) item { Note("Audiobooks you like show here.") }
        items(shows.chunked(3).size) { i -> ShowRow(shows.chunked(3)[i]) }
        items(books.chunked(2).size) { i ->
            val pair = books.chunked(2)[i]
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { book ->
                    Column(Modifier.weight(1f).clickable { PodcastNav.start(books, books.indexOf(book)) }) {
                        FramedCover(book.thumbnailUrl, book.title, Modifier.fillMaxWidth().aspectRatio(1f), 544)
                        Spacer(Modifier.height(6.dp))
                        Text(book.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(book.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val songCache = HashMap<String, List<Song>>()
private val chartLists = mutableStateListOf<ShelfItem>()

/** YouTube Music's chart playlists, or its playlists of top songs where it lists none. */
private suspend fun loadCharts() {
    if (chartLists.isNotEmpty()) return
    var found = YtMusicRepository.chartShelves().getOrNull().orEmpty().flatMap { it.items }.filter { it.browseId?.startsWith("VL") == true }
    if (found.size < 4) found = found + listOf("Top 100 songs global", "Top 50 songs this week", "Trending songs", "Biggest hits right now")
        .flatMap { playlistsFor(it).take(3) }
    if (chartLists.isEmpty()) chartLists.addAll(found.distinctBy { it.browseId })
}

private suspend fun playlistsFor(query: String): List<ShelfItem> =
    YtMusicRepository.search(query, com.music.bitchord.data.model.SearchFilter.PLAYLISTS).getOrNull().orEmpty()
        .mapNotNull { (it as? SearchResult.Browse)?.item }
        .filterNot { com.music.bitchord.data.ContentFilter.blocked(it.title, it.subtitle) || com.music.bitchord.data.ContentFilter.foreign(it.title, null) }
        .map { ShelfItem(it.title, "Playlist", it.thumbnailUrl, null, it.browseId) }

private val TileColors = listOf(0xFF1E3264, 0xFF5F8100, 0xFF006450, 0xFFE13300, 0xFFD84000, 0xFF27856A, 0xFF477D95, 0xFF503750, 0xFFE8105B, 0xFF8D67AB)

/** A square cover with its name under it, two to a row. */
@Composable
private fun GridCard(art: String?, title: String, under: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        Cover(art, title, Modifier.fillMaxWidth().aspectRatio(1f).clip(artCorner(8)), 544)
        Spacer(Modifier.height(6.dp))
        Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(under, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun <T> LazyListScope.grid(list: List<T>, card: @Composable (Int, T, Modifier) -> Unit) {
    val rows = list.chunked(2)
    items(rows.size) { i ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rows[i].forEachIndexed { j, item -> card(i * 2 + j, item, Modifier.weight(1f)) }
            if (rows[i].size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Music: YouTube Music's charts as cards, then the genres as tiles. */
@Composable
internal fun MusicPage() {
    LaunchedEffect(Unit) { loadCharts() }
    Page("Music", Color(0x40E13300)) {
        item { Head("Charts") }
        if (chartLists.isEmpty()) item { Note("Loading charts…") }
        grid(chartLists.toList()) { _, list, m ->
            GridCard(list.thumbnailUrl, list.title, "YouTube Music", m) { PodcastNav.open(PodcastPage.Chart(list.title, "b:${list.browseId}")) }
        }
        item { Head("Genres") }
        grid(Tags) { i, tag, m ->
            val title = tag.split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            Box(m.height(96.dp).clip(appCorner(8)).background(Color(TileColors[i % TileColors.size])).clickable { PodcastNav.open(PodcastPage.Chart(title, "tag:$tag")) }) {
                Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

private suspend fun songsOf(key: String): List<Song> {
    val list = if (key.startsWith("b:")) {
        YtMusicRepository.browseSongs(key.removePrefix("b:")).getOrNull()?.songs.orEmpty()
    } else {
        val tag = key.removePrefix("tag:")
        listOf("$tag hits", "top $tag songs").flatMap { q ->
            YtMusicRepository.search(q, com.music.bitchord.data.model.SearchFilter.SONGS).getOrNull().orEmpty()
                .mapNotNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }
        }
    }
    return com.music.bitchord.data.ContentFilter.songs(list)
        .filterNot { com.music.bitchord.data.ContentFilter.foreign(it.title, it.artist) }
        .distinctBy { it.videoId }
}

/** One chart or genre as cards: tapping one plays it, with the rest queued after it. */
@Composable
internal fun ChartPage(title: String, key: String) {
    val list by produceState(songCache[key], key) {
        if (value == null) value = songsOf(key).also { if (it.isNotEmpty()) songCache[key] = it }
    }
    Page(title, Color(0x40E13300)) {
        val songs = list
        if (songs == null) item { Note("Loading…") }
        else if (songs.isEmpty()) item { Note("Nothing came back. Try again later.") }
        else grid(songs) { i, song, m -> GridCard(song.thumbnailUrl, song.title, "${i + 1} • ${song.artist}", m) { PodcastNav.start(songs, i) } }
    }
}
