package com.music.bitchord.ui.podcasts

import kotlinx.coroutines.async
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import com.music.bitchord.ui.artCorner
import com.music.bitchord.data.LibriVox
import kotlinx.coroutines.launch
import com.music.bitchord.data.model.artworkAt
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FileDownload
import com.music.bitchord.ui.home.AddRequest
import com.music.bitchord.ui.home.AddTo
import androidx.compose.ui.graphics.graphicsLayer
import com.music.bitchord.ui.components.Busy
import com.music.bitchord.ui.home.Freshness
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.PodcastEpisode
import com.music.bitchord.data.PodcastShow
import com.music.bitchord.data.Podcasts
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.components.Cover
import com.music.bitchord.ui.home.HomeCollections
import com.music.bitchord.ui.home.Loved
import com.music.bitchord.ui.player.PlayerBackHandler
import com.music.bitchord.ui.prismPage

/** A category: its chart when it has a genre number, else what a search for [term] finds. */
class PodcastCategory(val title: String, val genre: Int?, val term: String?, val color: Long)

sealed interface PodcastPage {
    data object Hub : PodcastPage
    data object AllCategories : PodcastPage
    data object Saved : PodcastPage
    data object LikedPodcasts : PodcastPage
    data object LikedBooks : PodcastPage
    data object Music : PodcastPage
    data object AllBooks : PodcastPage
    class Books(val category: PodcastCategory) : PodcastPage
    class Chart(val title: String, val key: String) : PodcastPage
    class Category(val category: PodcastCategory) : PodcastPage
    class Show(val show: PodcastShow) : PodcastPage
    class Episode(val show: PodcastShow, val episode: PodcastEpisode) : PodcastPage
}

/** Audiomix: songs say when they are on screen, so they are loaded before a tap. */
object SongWarm {
    var want: (String) -> Unit = {}
    var gone: (String) -> Unit = {}
}

@Composable
fun WarmWhileShown(videoId: String?) {
    if (videoId.isNullOrBlank()) return
    androidx.compose.runtime.DisposableEffect(videoId) {
        SongWarm.want(videoId)
        onDispose { SongWarm.gone(videoId) }
    }
}

/** The podcast pages open over the app, the last on top. */
object PodcastNav {
    val stack = mutableStateListOf<PodcastPage>()
    /** Set by the Home page, which holds the player. */
    var play: ((List<Song>, Int) -> Unit)? = null
    /** Fetches the start of these before anyone taps them. */
    var warm: ((List<String>) -> Unit)? = null

    /** Plays [songs] from [index], leaving a line in the log to trace a tap that does nothing. */
    fun start(songs: List<Song>, index: Int) {
        pendingId = songs.getOrNull(index)?.videoId
        println("AMX play ${songs.size} from $index player=${play != null} ${songs.getOrNull(index)?.videoId}")
        play?.invoke(songs, index)
    }

    /** What the player holds, so an episode's own button can show pause. */
    var playingId by mutableStateOf<String?>(null)
    var playing by mutableStateOf(false)
    var toggle: (() -> Unit)? = null
    /** Saves these for listening offline, filed under the show's name; set by the app. */
    var download: ((List<Song>, String) -> Unit)? = null
    /** Stops these part way; set by the app. */
    var cancel: ((List<Song>) -> Unit)? = null
    /** Hands a line of text to the phone's share sheet; set by the app. */
    var share: ((String) -> Unit)? = null
    /** Switches new-episode notices for a show on or off; set by the app. */
    var bell: ((PodcastShow) -> Unit)? = null
    /** What is already saved, and what is being saved now. */
    var saved by mutableStateOf<Set<String>>(emptySet())
    var saving by mutableStateOf<Set<String>>(emptySet())
    /** How much of each one being saved has arrived, 0 to 1. */
    var fractions by mutableStateOf<Map<String, Float>>(emptyMap())
    /** The player is fetching what it holds. */
    var loading by mutableStateOf(false)
    /** Tapped to play, and not with the player yet. */
    var pendingId by mutableStateOf<String?>(null)
    fun busy(id: String?) = id != null && (id == pendingId || (id == playingId && loading))

    /** Audiomix: the show or book each episode on screen came from, by its audio address. */
    val owners = java.util.concurrent.ConcurrentHashMap<String, PodcastShow>()

    /** The show or book a playing episode belongs to, found by name if it was saved in another run. */
    suspend fun showFor(song: Song): PodcastShow? = owners[song.videoId]
        ?: com.music.bitchord.ui.home.Loved.shows.firstOrNull { it.title.equals(song.artist, ignoreCase = true) }
        ?: Podcasts.search(song.artist).firstOrNull { it.title.equals(song.artist, ignoreCase = true) }

    fun open(page: PodcastPage) { stack.add(page) }
    fun back() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun close() = stack.clear()
}

private val Green = com.music.bitchord.ui.components.PrismViolet

private fun cat(title: String, genre: Int?, color: Long, term: String? = null) = PodcastCategory(title, genre, term, color)

/** The categories the hub shows as tiles. */
internal val HubCategories = listOf(
    cat("Podcast Charts", null, 0xFF1E3264),
    cat("Educational", 1304, 0xFF477D95),
    cat("Documentary", 1543, 0xFF503750),
    cat("Comedy", 1303, 0xFFAF2896),
    cat("Pop Culture", null, 0xFFE1118C, "pop culture"),
    cat("Fitness & Nutrition", 1512, 0xFF27856A),
    cat("Celebrities", null, 0xFF777777, "celebrity interviews"),
    cat("Video games", 1509, 0xFF0D73EC),
    cat("Film", 1309, 0xFF1E3264),
)

private val AllCategories = listOf(
    "Arts & Entertainment" to listOf(cat("Arts & Entertainment", 1301, 0xFF8D67AB), cat("Comedy", 1303, 0xFFAF2896), cat("Film", 1309, 0xFF1E3264), cat("Pop Culture", null, 0xFFE1118C, "pop culture"), cat("Stories", 1483, 0xFF503750), cat("Video Games", 1509, 0xFF0D73EC)),
    "Business & Technology" to listOf(cat("Business & Technology", 1321, 0xFFE91429), cat("Economics", null, 0xFF27856A, "economics"), cat("Entrepreneurship", 1493, 0xFFD84000), cat("Finance", null, 0xFF006450, "personal finance"), cat("Investing", 1412, 0xFF1E3264), cat("Technology", 1318, 0xFF477D95)),
    "Educational" to listOf(cat("Educational", 1304, 0xFF477D95), cat("History", 1487, 0xFF006450), cat("Language", 1498, 0xFF8D67AB), cat("Philosophy", 1443, 0xFF503750), cat("Science", 1533, 0xFF0D73EC)),
    "Games" to listOf(cat("Games", 1507, 0xFFBA6A3C)),
    "Health & Lifestyle" to listOf(cat("Fitness & Nutrition", 1512, 0xFF27856A), cat("Self-improvement", 1500, 0xFFD84000), cat("Celebrities", null, 0xFF777777, "celebrity interviews"), cat("Documentary", 1543, 0xFF503750)),
    "Sports" to listOf(cat("Sports", 1545, 0xFF006450), cat("Baseball", 1549, 0xFFE91429), cat("Basketball", 1548, 0xFFD84000), cat("Boxing", null, 0xFF503750, "boxing"), cat("Golf", 1553, 0xFF27856A), cat("Hockey", 1550, 0xFF1E3264), cat("MMA", null, 0xFF777777, "mma"), cat("Rugby", 1552, 0xFF006450), cat("Soccer", 1546, 0xFF0D73EC), cat("Tennis", 1556, 0xFFBA6A3C), cat("Wrestling", 1555, 0xFFAF2896)),
    "True crime" to listOf(cat("True Crime", 1488, 0xFF503750)),
)

/** The shows that lead every list, before the charts. */
private val Famous = listOf(
    "The Diary Of A CEO", "The Mindset Mentor", "TED Talks Daily", "On Purpose with Jay Shetty",
    "The Mel Robbins Podcast", "Huberman Lab", "Hidden Brain", "Think Fast Talk Smart", "Stuff You Should Know",
)

internal suspend fun showsOf(category: PodcastCategory): List<PodcastShow> {
    val chart = if (category.term == null) Podcasts.top(category.genre) else emptyList()
    return chart.ifEmpty { Podcasts.search(category.term ?: category.title) }
}

/** The famous shows, filled in one by one. */
@Composable
private fun famousShows(): List<PodcastShow> {
    val shows by produceState(emptyList<PodcastShow>()) {
        val found = mutableListOf<PodcastShow>()
        Famous.forEach { name -> Podcasts.named(name)?.let { found += it; value = found.toList() } }
    }
    return shows
}

/** The shows given a heart. */
@Composable
private fun myShows(): List<PodcastShow> = Loved.shows.filter { it.genre != "Audiobook" }

private fun length(seconds: Int) = when {
    seconds <= 0 -> ""
    seconds >= 3600 -> "${seconds / 3600}h ${seconds % 3600 / 60}min"
    else -> "${(seconds / 60).coerceAtLeast(1)}min"
}

private fun clock(seconds: Int) = if (seconds <= 0) null else
    if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds % 3600 / 60, seconds % 60)
    else "%d:%02d".format(seconds / 60, seconds % 60)

/** An episode wears its show's published cover. */
private fun PodcastEpisode.song(show: PodcastShow): Song {
    PodcastNav.owners[audio] = show
    return Song(audio, title, show.title, show.art, clock(seconds))
}

@Composable
private fun ink() = MaterialTheme.colorScheme.onBackground

@Composable
private fun soft() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
internal fun Head(title: String, modifier: Modifier = Modifier) {
    Text(title, color = ink(), fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = modifier.padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 12.dp))
}

/** Three square covers across, each whole, with the show and its maker under it. */
/** A show's or book's art held within its card, so the rounded corners never cut it. */
@Composable
internal fun FramedCover(url: String?, label: String?, modifier: Modifier, px: Int = 544, inset: androidx.compose.ui.unit.Dp = 6.dp) {
    Box(modifier.clip(artCorner(8)).background(ink().copy(alpha = 0.07f)).padding(inset)) {
        // The whole picture, square-cornered and clear of the frame's curve: nothing of it is cut.
        coil3.compose.AsyncImage(
            url.artworkAt(px), label, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun ShowRow(shows: List<PodcastShow>) {
    androidx.compose.runtime.LaunchedEffect(shows) { shows.forEach { runCatching { Podcasts.feed(it) } } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shows.forEach { show ->
            Column(Modifier.weight(1f).clickable { PodcastNav.open(PodcastPage.Show(show)) }) {
                FramedCover(show.art, show.title, Modifier.fillMaxWidth().aspectRatio(1f), 544)
                Spacer(Modifier.height(6.dp))
                Text(show.title, color = ink(), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(show.author, color = soft(), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        repeat(3 - shows.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun CategoryTile(category: PodcastCategory, modifier: Modifier) {
    val cover by produceState<String?>(null, category.title) {
        // A different show on each tile, where charts overlap.
        value = showsOf(category).let { it.getOrNull(category.title.length % 3) ?: it.firstOrNull() }?.art
    }
    Box(modifier.height(96.dp).clip(appCorner(8)).background(Color(category.color)).clickable { PodcastNav.open(PodcastPage.Category(category)) }) {
        if (cover != null) Cover(cover, null, Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 6.dp).size(60.dp).rotate(18f).clip(artCorner(4)), 226)
        Text(category.title, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(10.dp).fillMaxWidth(0.86f))
    }
}

@Composable
private fun Pill(label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            label, color = ink(), fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).border(1.5.dp, ink().copy(alpha = 0.35f), CircleShape).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun EpisodeItem(show: String, art: String?, song: Song, about: String, line: String, onOpen: () -> Unit, onPlay: () -> Unit, linkShow: Boolean = true, onShare: (() -> Unit)? = null) {
    com.music.bitchord.ui.components.WarmOnScreen(song.videoId)
    // The cover and the show's name lead to the show's own page.
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val toShow = if (!linkShow) Modifier else Modifier.clickable {
        scope.launch { PodcastNav.showFor(song)?.let { PodcastNav.open(PodcastPage.Show(it)) } }
    }
    val saved = Loved.hasEpisode(song)
    val current = PodcastNav.playingId == song.videoId
    val sounding = current && PodcastNav.playing
    val busy = PodcastNav.busy(song.videoId)
    // A play that never arrives stops turning after a while.
    androidx.compose.runtime.LaunchedEffect(PodcastNav.pendingId) {
        if (PodcastNav.pendingId == song.videoId) { kotlinx.coroutines.delay(20_000); PodcastNav.pendingId = null }
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FramedCover(art, null, Modifier.size(56.dp).then(toShow), 226, 4.dp)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(song.title, color = ink(), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(show, color = soft(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = toShow)
            }
        }
        if (about.isNotBlank()) Text(about.replace('\n', ' '), color = soft(), fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(line, color = soft(), fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (onShare != null) {
                Ring(onClick = onShare) { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Share, "Share", tint = ink(), modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
            }
            DownloadButton(listOf(song), show, "Download episode")
            Spacer(Modifier.width(12.dp))
            Ring(on = saved, onClick = {
                AddTo.request = AddRequest(song.title, song.thumbnailUrl ?: art, listOf(song), if (saved) "Remove from Your Episodes" else "Add to Your Episodes", saved) { Loved.toggleEpisode(song) }
            }) {
                Icon(if (saved) com.music.bitchord.ui.icons.PrismGlyphs.Check else com.music.bitchord.ui.components.ThickIcons.Add, "Add episode", tint = if (saved) Green else ink(), modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).background(ink()).clickable { if (current) PodcastNav.toggle?.invoke() else onPlay() }, contentAlignment = Alignment.Center) {
                if (busy) Busy(20.dp, MaterialTheme.colorScheme.background)
                else Icon(if (sounding) com.music.bitchord.ui.icons.PrismGlyphs.Pause else com.music.bitchord.ui.icons.PrismGlyphs.Play, if (sounding) "Pause" else "Play", tint = MaterialTheme.colorScheme.background)
            }
        }
    }
}

/** Audiomix: a button drawn as a ring. */
@Composable
private fun Ring(modifier: Modifier = Modifier, on: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier.size(38.dp).clip(CircleShape).border(1.5.dp, if (on) Green else ink().copy(alpha = 0.35f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The download ring: its line follows how much has arrived, then it turns into a blue tick. */
@Composable
private fun DownloadButton(songs: List<Song>, show: String, label: String) {
    val done = songs.isNotEmpty() && songs.all { it.videoId in PodcastNav.saved }
    val busy = !done && songs.any { it.videoId in PodcastNav.saving }
    // For "download all", every episode is an equal share of the ring.
    val fraction = if (!busy) null else songs.sumOf { (if (it.videoId in PodcastNav.saved) 1f else PodcastNav.fractions[it.videoId] ?: 0f).toDouble() }.toFloat() / songs.size
    com.music.bitchord.ui.components.DownloadMark(done, fraction, ink(), 38.dp, label) {
        when {
            busy -> PodcastNav.cancel?.invoke(songs.filter { it.videoId in PodcastNav.saving })
            songs.isNotEmpty() && !done -> PodcastNav.download?.invoke(songs.filterNot { it.videoId in PodcastNav.saved }, show)
        }
    }
}

@Composable
internal fun Note(text: String) = Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
    if (text.endsWith('\u2026')) { Busy(18.dp); Spacer(Modifier.width(12.dp)) }
    Text(text, color = soft(), fontSize = 14.sp)
}

/** One page: the back arrow, then its list. */
@Composable
internal fun Page(title: String, tint: Color = Color.Transparent, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    // Home's own background shows through: no colour of the page's own.
    Column(Modifier.fillMaxSize().windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { PodcastNav.back() }, contentAlignment = Alignment.Center) {
                Icon(com.music.bitchord.ui.icons.PrismGlyphs.ArrowBack, "Back", tint = ink())
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 180.dp)) {
            item { Text(title, color = ink(), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 4.dp)) }
            content()
        }
    }
}

@Composable
private fun HubPage() {
    val shows = famousShows()
    Page("Podcasts", Color(0x40006450)) {
        item { Head("Categories") }
        items(HubCategories.chunked(2)) { pair ->
            Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { CategoryTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Pill("See all categories") { PodcastNav.open(PodcastPage.AllCategories) } }
        item { Pill("Your Episodes") { PodcastNav.open(PodcastPage.Saved) } }
        item { Head("Popular shows") }
        items(shows.chunked(3)) { ShowRow(it) }
    }
}

@Composable
private fun AllCategoriesPage() {
    Page("All categories") {
        AllCategories.forEach { (heading, list) ->
            item { Head(heading) }
            items(list) { category ->
                Text(category.title, color = ink(), fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable { PodcastNav.open(PodcastPage.Category(category)) }.padding(horizontal = 16.dp, vertical = 14.dp))
            }
        }
    }
}

@Composable
private fun ShowPage(show: PodcastShow) {
    var tab by remember { mutableIntStateOf(0) }
    var reversed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val book = show.genre == "Audiobook"
    val feed by produceState(false to null as com.music.bitchord.data.PodcastFeed?, show.id) { value = true to Podcasts.feed(show) }
    val like by produceState(emptyList<PodcastShow>(), tab == 2) {
        if (tab == 2) value = Podcasts.search(show.genre.ifEmpty { show.title }).filter { it.id != show.id }
    }
    // Rating and categories, where the directory publishes them.
    val facts by produceState<com.music.bitchord.data.ShowFacts?>(null, show.id) { if (!book) value = Podcasts.facts(show) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets())) {
        Box(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp).size(40.dp).clip(CircleShape).background(ink().copy(alpha = 0.08f)).clickable { PodcastNav.back() }, contentAlignment = Alignment.Center) {
            Icon(com.music.bitchord.ui.icons.PrismGlyphs.ArrowBack, "Back", tint = ink())
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 180.dp)) {
        item {
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ink().copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(com.music.bitchord.ui.icons.PrismGlyphs.Search, null, tint = ink(), modifier = Modifier.size(22.dp))
                Box(Modifier.padding(start = 12.dp).weight(1f)) {
                    if (query.isEmpty()) Text(if (book) "Find in this book" else "Find in this show", color = soft(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    BasicTextField(
                        query, { query = it; tab = 0 }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = ink(), fontSize = 15.sp), cursorBrush = SolidColor(ink()),
                    )
                }
                if (query.isNotEmpty()) Icon(com.music.bitchord.ui.icons.PrismGlyphs.Close, "Clear", tint = ink(), modifier = Modifier.size(20.dp).clickable { query = "" })
            }
        }
        item {
            Row(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                FramedCover(show.art, show.title, Modifier.size(124.dp), 544)
                Column(Modifier.padding(start = 16.dp)) {
                    Text(show.title, color = ink(), fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Text(show.author, color = ink(), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item {
            val parts = buildList {
                facts?.rating?.takeIf { it.isNotBlank() }?.let { add("\u2606 $it") }
                addAll(facts?.genres?.takeIf { it.isNotEmpty() } ?: listOfNotNull(show.genre.takeIf { it.isNotBlank() }))
            }
            if (parts.isNotEmpty()) Text(parts.joinToString(" \u2022 "), color = soft(), fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 16.dp).padding(top = 14.dp))
        }
        item {
            val following = Loved.has(show)
            val rung = Bells.has(show)
            Row(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val episodes = feed.second?.episodes.orEmpty()
                // The small cover: the newest episode, a tap away.
                Box(
                    Modifier.size(width = 34.dp, height = 44.dp).clip(RoundedCornerShape(8.dp)).border(1.5.dp, ink().copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .clickable { episodes.firstOrNull()?.let { PodcastNav.start(episodes.map { e -> e.song(show) }, 0) } },
                ) { Cover(episodes.firstOrNull()?.art ?: show.art, null, Modifier.fillMaxSize(), 226) }
                Spacer(Modifier.width(16.dp))
                Text(
                    if (following) "Following" else "Follow", color = ink(), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).border(1.5.dp, ink().copy(alpha = if (following) 0.6f else 0.35f), CircleShape)
                        .clickable { Loved.toggle(show) }.padding(horizontal = 22.dp, vertical = 9.dp),
                )
                Spacer(Modifier.width(14.dp))
                Ring(on = rung, onClick = { PodcastNav.bell?.invoke(show) }) {
                    Icon(if (rung) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone, "New episode notifications", tint = if (rung) Green else ink(), modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                DownloadButton(episodes.map { it.song(show) }, show.title, "Download all episodes")
            }
        }
        item {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                (if (book) listOf("Chapters", "About") else listOf("Episodes", "About", "More like this")).forEachIndexed { i, name ->
                    Column(Modifier.width(IntrinsicSize.Max).clickable { tab = i }) {
                        Text(name, color = if (tab == i) ink() else soft(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if (tab == i) Green else Color.Transparent))
                    }
                }
            }
        }
        val (asked, got) = feed
        when (tab) {
            0 -> if (got == null || got.episodes.isEmpty()) {
                item { Note(if (asked) "This show's episodes could not be loaded." else "Loading episodes…") }
            } else {
                val episodes = (if (reversed) got.episodes.reversed() else got.episodes)
                    .filter { query.isBlank() || it.title.contains(query.trim(), true) || it.about.contains(query.trim(), true) }
                item {
                    Row(
                        Modifier.clickable(enabled = !book) { reversed = !reversed }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.Customize, null, tint = ink(), modifier = Modifier.size(22.dp))
                        Text(
                            if (book) "Full book \u2022 ${got.episodes.size} parts" else if (reversed) "All episodes \u2022 Oldest" else "All episodes \u2022 Newest",
                            color = ink(), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                if (episodes.isEmpty()) item { Note("Nothing here matches \"$query\".") }
                items(episodes) { episode ->
                    EpisodeItem(
                        show.title, show.art, episode.song(show), episode.about,
                        listOf(episode.date, length(episode.seconds)).filter { it.isNotBlank() }.joinToString(" • "),
                        onOpen = { PodcastNav.open(PodcastPage.Episode(show, episode)) },
                        onPlay = { PodcastNav.start(episodes.map { it.song(show) }, episodes.indexOf(episode)) },
                        linkShow = false,
                    )
                }
            }
            1 -> item { Note(got?.about?.ifBlank { null } ?: if (asked) "No description for this show." else "Loading…") }
            else -> items(like) { other ->
                Row(Modifier.fillMaxWidth().clickable { PodcastNav.open(PodcastPage.Show(other)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FramedCover(other.art, other.title, Modifier.size(64.dp), 226, 4.dp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(other.title, color = ink(), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Podcast • ${other.author}", color = soft(), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (other.genre.isNotBlank()) Text(other.genre, color = soft(), fontSize = 12.sp)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun EpisodePage(show: PodcastShow, episode: PodcastEpisode) {
    var all by remember { mutableStateOf(false) }
    Page(episode.title, Color(0x40884433)) {
        item {
            Text(
                show.title, color = ink(), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { PodcastNav.open(PodcastPage.Show(show)) }.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        item {
            EpisodeItem(
                show.title, show.art, episode.song(show), "",
                listOf(episode.date, length(episode.seconds)).filter { it.isNotBlank() }.joinToString(" • "),
                onOpen = { PodcastNav.open(PodcastPage.Show(show)) }, onPlay = { PodcastNav.start(listOf(episode.song(show)), 0) },
                onShare = { PodcastNav.share?.invoke("${episode.title} \u2022 ${show.title}\n${episode.audio}") },
            )
        }
        item {
            Text(
                episode.about, color = soft(), fontSize = 14.sp, lineHeight = 21.sp,
                maxLines = if (all) Int.MAX_VALUE else 6, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (!all && episode.about.length > 200) item { Text("see more", color = ink(), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.clickable { all = true }.padding(horizontal = 16.dp, vertical = 8.dp)) }
    }
}

@Composable
private fun SavedPage() {
    val songs = Loved.episodes
    Page("Your Episodes", Color(0x40006450)) {
        item { Note(if (songs.isEmpty()) "Episodes you give a heart show here." else "${songs.size} saved") }
        items(songs) { song ->
            val play = { PodcastNav.start(songs, songs.indexOf(song)); Unit }
            EpisodeItem(song.artist, song.thumbnailUrl, song, "", song.durationText.orEmpty(), onOpen = play, onPlay = play)
        }
    }
}

@Composable
private fun LikedPodcastsPage() {
    val shows = myShows()
    val songs = Loved.episodes
    Page("Liked Podcasts", Color(0x40006450)) {
        if (shows.isEmpty() && songs.isEmpty()) item { Note("Podcasts and episodes you like show here.") }
        if (shows.isNotEmpty()) {
            item { Head("Shows") }
            items(shows.chunked(3)) { ShowRow(it) }
        }
        if (songs.isNotEmpty()) item { Head("Episodes") }
        items(songs) { song ->
            val play = { PodcastNav.start(songs, songs.indexOf(song)); Unit }
            EpisodeItem(song.artist, song.thumbnailUrl, song, "", song.durationText.orEmpty(), onOpen = play, onPlay = play)
        }
    }
}

/** The podcast pages, drawn over the app and under its bottom bar. */
@Composable
fun PodcastOverlay() {
    val page = PodcastNav.stack.lastOrNull() ?: return
    PlayerBackHandler(true) { PodcastNav.back() }
    // Each page keeps its place while a page above it is open.
    val places = rememberSaveableStateHolder()
    Box(
        Modifier.fillMaxSize().prismPage(MaterialTheme.colorScheme.background)
            // Taps stop here rather than reaching the page underneath.
            .clickable(remember { MutableInteractionSource() }, null) {},
    ) {
        places.SaveableStateProvider(PodcastNav.stack.size) {
            key(page) {
                // Each page opened comes in as Material's do: fading up and growing into place.
                val shown = remember { androidx.compose.animation.core.Animatable(0f) }
                androidx.compose.runtime.LaunchedEffect(Unit) { shown.animateTo(1f, androidx.compose.animation.core.tween(220)) }
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value; scaleX = 0.96f + 0.04f * shown.value; scaleY = scaleX }) {
                when (page) {
                    PodcastPage.Hub -> HubPage()
                    PodcastPage.AllCategories -> AllCategoriesPage()
                    PodcastPage.Saved -> SavedPage()
                    PodcastPage.LikedPodcasts -> LikedPodcastsPage()
                    PodcastPage.LikedBooks -> LikedBooksPage()
                    PodcastPage.Music -> MusicPage()
                    PodcastPage.AllBooks -> AllBooksPage()
                    is PodcastPage.Books -> BooksPage(page.category)
                    is PodcastPage.Chart -> ChartPage(page.title, page.key)
                    is PodcastPage.Category -> CategoryPage(page.category)
                    is PodcastPage.Show -> ShowPage(page.show)
                    is PodcastPage.Episode -> EpisodePage(page.show, page.episode)
                }
                }
            }
        }
    }
}

/** A row of shows that scrolls sideways, for Home. */
@Composable
private fun ShowStrip(shows: List<PodcastShow>) {
    androidx.compose.runtime.LaunchedEffect(shows) { shows.forEach { runCatching { Podcasts.feed(it) } } }
    com.music.bitchord.ui.components.ShelfRow(PaddingValues(horizontal = 16.dp), Arrangement.spacedBy(14.dp)) {
        items(shows.size) { i ->
            val show = shows[i]
            val side = com.music.bitchord.ui.components.fittedWidth(150.dp)
            Column(Modifier.width(side).clickable { PodcastNav.open(PodcastPage.Show(show)) }) {
                FramedCover(show.art, show.title, Modifier.size(side), 544)
                Spacer(Modifier.height(8.dp))
                Text(show.title, color = ink(), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Podcast • ${show.author}", color = soft(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** "Popular podcasts" on Home's first page. */
@Composable
fun PopularPodcasts() {
    val shows = freshShows(famousShows(), 6)
    if (shows.isEmpty()) return
    Column {
        Head("Popular podcasts")
        ShowStrip(shows)
    }
}

/** [count] of [shows] not shown before; dealt again on each refresh. */
@Composable
private fun freshShows(shows: List<PodcastShow>, count: Int): List<PodcastShow> {
    val round = Freshness.round
    return Freshness.pick(shows.shuffled(kotlin.random.Random(round * 31 + shows.size)), count) { "p:${it.id}" }
}

/**
 * The newest episodes from a different hand of shows on every refresh: one of yours,
 * then others out of the chart and the famous ones. On Home, audiobooks sit among them.
 */
@Composable
fun NewEpisodes(mixBooks: Boolean = false) {
    val round = Freshness.round
    val mine = myShows()
    val famous = famousShows()
    val top by produceState<List<PodcastShow>?>(null) { value = runCatching { Podcasts.top(null) }.getOrDefault(emptyList()) }
    val chart = top ?: return
    val pool = (chart + famous).distinctBy { it.id }.shuffled(kotlin.random.Random(round * 57 + 11))
    val shows = (mine.shuffled(kotlin.random.Random(round)).take(1) + Freshness.pick(pool, 4) { "n:${it.id}" }).distinctBy { it.id }
    val latest by produceState(emptyList<Pair<PodcastShow, PodcastEpisode>>(), shows.map { it.id }) {
        value = shows.mapNotNull { show -> Podcasts.feed(show)?.episodes?.firstOrNull()?.let { show to it } }
    }
    val books = if (!mixBooks) emptyList() else Freshness.pick(
        famousBooks("All audiobooks").shuffled(kotlin.random.Random(round * 13 + 5)), 2, 2,
    ) { "nb:${it.title}" }
    if (latest.isEmpty()) return
    Column {
        Head("New episodes")
        latest.forEachIndexed { i, (show, episode) ->
            EpisodeItem(
                show.title, show.art, episode.song(show), episode.about,
                listOf(episode.date, length(episode.seconds)).filter { it.isNotBlank() }.joinToString(" • "),
                onOpen = { PodcastNav.open(PodcastPage.Episode(show, episode)) },
                onPlay = { PodcastNav.start(listOf(episode.song(show)), 0) },
            )
            // A book after the first episode, and another after the third.
            if (i == 0 || i == 2) books.getOrNull(i / 2)?.let { BookLine(it) }
        }
    }
}

/** What a large preview card shows for an episode or an audiobook. */
internal class Spoken(val song: Song, val line: String, val about: String, val open: () -> Unit)

/** One new episode to hear a little of: your own show's when you have one. */
@Composable
internal fun spotlightEpisode(): Spoken? {
    val round = Freshness.round
    val mine = myShows()
    val top by produceState(emptyList<PodcastShow>()) { value = runCatching { Podcasts.top(null) }.getOrDefault(emptyList()) }
    val shows = (mine + top).distinctBy { it.id }
    val found by produceState<Pair<PodcastShow, PodcastEpisode>?>(null, round, shows.isEmpty()) {
        // A few are tried, as some feeds will not answer.
        for (show in shows.shuffled(kotlin.random.Random(round * 19 + 3)).take(4)) {
            val episode = Podcasts.feed(show)?.episodes?.firstOrNull() ?: continue
            value = show to episode
            break
        }
    }
    val (show, episode) = found ?: return null
    return Spoken(
        episode.song(show),
        show.title + " \u2022 " + listOf(episode.date, length(episode.seconds)).filter { it.isNotBlank() }.joinToString(" \u2022 "),
        episode.about,
    ) { PodcastNav.open(PodcastPage.Episode(show, episode)) }
}

/** A well-known audiobook to hear a little of, from its first chapter. */
@Composable
internal fun spotlightBook(): Spoken? {
    val round = Freshness.round
    val book = androidx.compose.runtime.remember(round) { famousBooks("All audiobooks").shuffled(kotlin.random.Random(round * 23 + 9)).firstOrNull() } ?: return null
    val art = com.music.bitchord.ui.components.officialArt(null, "${book.title} by ${book.author}", "", "audiobook")
    val found by produceState<Triple<PodcastShow, PodcastEpisode, String>?>(null, book.title, art) {
        if (art == null) return@produceState
        val show = runCatching { LibriVox.book(book.title, book.author, art) }.getOrNull() ?: return@produceState
        val feed = Podcasts.feed(show) ?: return@produceState
        value = feed.episodes.firstOrNull()?.let { Triple(show, it, feed.about) }
    }
    val (show, chapter, about) = found ?: return null
    return Spoken(
        Song(chapter.audio, book.title, book.author, art, clock(chapter.seconds)),
        "Audiobook \u2022 ${book.author}",
        about,
    ) { PodcastNav.open(PodcastPage.Show(show)) }
}

/** Home's "Podcasts" chip: your shows first, then the famous ones, then the chart. */
@Composable
fun PodcastsHome() {
    val mine = myShows()
    val famous = famousShows()
    val top by produceState(emptyList<PodcastShow>()) { value = Podcasts.top(null) }
    // Every refresh, shows not seen yet.
    val popular = freshShows((famous + top).distinctBy { it.id }, 9)
    val categories = AllCategories.flatMap { it.second }.distinctBy { it.title.lowercase() }
    Column {
        if (mine.isNotEmpty()) {
            Head("Favourite podcasts")
            mine.chunked(3).forEach { ShowRow(it) }
        }
        Head("All podcasts")
        if (popular.isEmpty()) Note("Loading shows…") else ShowStrip(popular)
        Head("Podcast categories")
        categories.chunked(2).forEach { pair ->
            Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { CategoryTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Pill("Your Episodes") { PodcastNav.open(PodcastPage.Saved) }
        NewEpisodes()
        if (top.isNotEmpty()) {
            Head("Top podcasts")
            freshShows(top.filter { t -> popular.none { it.id == t.id } }, 30).chunked(3).forEach { ShowRow(it) }
        }
    }
}

/** The first covers of the Podcasts page, fetched as the app opens so they are there when it is. */
@Composable
fun WarmPodcastCovers() {
    val context = coil3.compose.LocalPlatformContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        runCatching {
            val shows = Famous.mapNotNull { Podcasts.named(it) } + Podcasts.top(null).take(30)
            shows.distinctBy { it.id }.forEach { show ->
                coil3.SingletonImageLoader.get(context).enqueue(
                    coil3.request.ImageRequest.Builder(context).data(show.art.artworkAt(544)).build(),
                )
            }
        }
    }
}

/** The charts, the famous shows and their episodes, read before any podcast page is opened. */
internal suspend fun preloadPodcasts() {
    runCatching {
        // The lists the page draws first, side by side; the long feeds after.
        val famous = kotlinx.coroutines.coroutineScope {
            val top = async { Podcasts.top(null) }
            val named = Famous.map { name -> async { Podcasts.named(name) } }
            top.await()
            named.mapNotNull { it.await() }
        }
        famous.forEach { Podcasts.feed(it) }
        HubCategories.forEach {
            showsOf(it)
            kotlinx.coroutines.delay(1500)
        }
    }
}

/**
 * The Search tab's Podcasts and Audiobooks filters: shows for podcasts; for audiobooks the
 * well-known books by name, then full-length recordings. Before anything is typed it offers
 * the popular ones.
 */
@Composable
fun SpokenSearch(query: String, books: Boolean, modifier: Modifier, bottom: androidx.compose.ui.unit.Dp) {
    var shows by androidx.compose.runtime.remember(books) { androidx.compose.runtime.mutableStateOf<List<PodcastShow>?>(null) }
    var readings by androidx.compose.runtime.remember(books) { androidx.compose.runtime.mutableStateOf<List<Song>?>(null) }
    androidx.compose.runtime.LaunchedEffect(query, books) {
        // What is on screen stays until the new answer is here, so nothing flashes.
        if (books) {
            if (query.isEmpty()) { readings = emptyList(); return@LaunchedEffect }
            readings = null
            kotlinx.coroutines.delay(200)
            com.music.bitchord.data.LongForm.quick("$query audiobook") { songs -> readings = songs }
        } else {
            if (query.isEmpty()) {
                shows = runCatching { Podcasts.top(null) }.getOrDefault(emptyList()).take(40)
                return@LaunchedEffect
            }
            shows = Podcasts.known(query).ifEmpty { null }
            kotlinx.coroutines.delay(200)
            val answer = runCatching { Podcasts.quick(query) }.getOrDefault(emptyList())
            if (answer.isNotEmpty() || shows == null) shows = answer
        }
    }
    val known = androidx.compose.runtime.remember(query, books) {
        if (!books) emptyList()
        else if (query.isEmpty()) famousBooks("All audiobooks")
        else BookCategories.flatMap { famousBooks(it.title) }.distinctBy { it.title }
            .filter { it.title.contains(query, true) || it.author.contains(query, true) }
    }
    androidx.compose.foundation.lazy.LazyColumn(modifier, contentPadding = PaddingValues(bottom = bottom)) {
        if (books) {
            if (query.isEmpty()) item { Head("Popular audiobooks") }
            items(known, key = { "k:" + it.title }) { BookLine(it) }
            val songs = readings
            if (songs == null) item { Note("Searching\u2026") }
            else if (songs.isNotEmpty()) {
                item { Head("Full recordings") }
                items(songs, key = { "r:" + it.videoId }) { song ->
                    val play = { PodcastNav.start(songs, songs.indexOf(song)); Unit }
                    EpisodeItem(song.artist, song.thumbnailUrl, song, "", song.durationText.orEmpty(), onOpen = play, onPlay = play)
                }
            } else if (query.isNotEmpty() && known.isEmpty()) item { Note("No audiobooks found.") }
        } else {
            val found = shows
            if (query.isEmpty()) item { Head("Popular podcasts") }
            if (found == null) item { Note("Searching\u2026") }
            else if (found.isEmpty()) item { Note("No podcasts found.") }
            else items(found, key = { "p:" + it.id }) { show ->
                Row(Modifier.fillMaxWidth().clickable { PodcastNav.open(PodcastPage.Show(show)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FramedCover(show.art, null, Modifier.size(56.dp), 226, 4.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(show.title, color = ink(), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Podcast \u2022 ${show.author}", color = soft(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
