package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.podcasts.PodcastCategory
import com.music.bitchord.ui.podcasts.PodcastNav
import com.music.bitchord.ui.podcasts.PodcastPage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.MoodGenre
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.discover.DiscoverEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Audiomix Explore, design 01 "Apple classic": Discover on top, then bold colour tiles for
 * every genre and every decade, each carrying a real, uncropped album cover from that
 * genre or decade. The covers are picked at random from what YouTube Music finds for the
 * category, so they change each time Explore is refreshed.
 */
internal class ExploreTile(val title: String, val query: String, val color: Long, val match: List<String>)

internal val ExploreGenres = listOf(
    ExploreTile("Country", "country", 0xFFC9762A, listOf("country")),
    ExploreTile("Hip-Hop", "hip hop", 0xFF2A2A33, listOf("hip-hop", "hip hop", "rap")),
    ExploreTile("R&B", "r&b", 0xFF6A2CB0, listOf("r&b")),
    ExploreTile("Soul", "soul", 0xFF8E2B2B, listOf("soul")),
    ExploreTile("Jazz", "jazz", 0xFF1D3557, listOf("jazz")),
    ExploreTile("Afrobeats", "afrobeats", 0xFF1F8A7E, listOf("afro", "african")),
    ExploreTile("Amapiano", "amapiano", 0xFF3F7D20, listOf("amapiano")),
    ExploreTile("Zambian", "zambian music", 0xFF198754, listOf("zambia")),
    ExploreTile("Gospel", "gospel", 0xFF8C6D1F, listOf("gospel", "christian")),
    ExploreTile("Reggae", "reggae", 0xFF2D6A4F, listOf("reggae")),
    ExploreTile("Dancehall", "dancehall", 0xFFD1495B, listOf("dancehall")),
    ExploreTile("Pop", "pop", 0xFFE4407A, listOf("pop")),
    ExploreTile("Rock", "rock", 0xFF3A3A3A, listOf("rock")),
    ExploreTile("Blues", "blues", 0xFF1E4D8C, listOf("blues")),
    ExploreTile("Classical", "classical music", 0xFF6B4E3D, listOf("classical")),
    ExploreTile("Electronic", "electronic dance", 0xFF3D2C8D, listOf("electronic", "dance")),
    ExploreTile("House", "house music", 0xFF0F6E8C, listOf("house")),
    ExploreTile("Latin", "latin", 0xFFD9482B, listOf("latin")),
    ExploreTile("K-Pop", "k-pop", 0xFFE05297, listOf("k-pop", "korean")),
    ExploreTile("Bongo Flava", "bongo flava", 0xFFB5501E, listOf("bongo")),
    ExploreTile("Kalindula", "kalindula", 0xFF7A5C14, listOf("kalindula")),
    ExploreTile("Rhumba", "congolese rumba", 0xFFA4243B, listOf("rumba", "rhumba")),
    ExploreTile("Gqom", "gqom", 0xFF22223B, listOf("gqom")),
    ExploreTile("Funk", "funk", 0xFFCC5A1E, listOf("funk")),
    ExploreTile("Disco", "disco", 0xFFB83280, listOf("disco")),
    ExploreTile("Metal", "metal", 0xFF2B2B2B, listOf("metal")),
    ExploreTile("Indie", "indie", 0xFF4F772D, listOf("indie", "alternative")),
    ExploreTile("Lo-fi", "lofi", 0xFF5E548E, listOf("lo-fi", "lofi")),
    ExploreTile("Folk", "folk", 0xFF8A6A3B, listOf("folk")),
    ExploreTile("Afro-soul", "afro soul", 0xFF7B3F61, listOf("afro soul")),
)

internal val ExploreDecades = listOf(
    ExploreTile("1950s", "1950s hits", 0xFF7D5A50, listOf("1950", "50s")),
    ExploreTile("1960s", "1960s hits", 0xFFD9603F, listOf("1960", "60s")),
    ExploreTile("1970s", "1970s hits", 0xFF9C5A1E, listOf("1970", "70s")),
    ExploreTile("1980s", "1980s hits", 0xFFE0006A, listOf("1980", "80s")),
    ExploreTile("1990s", "1990s hits", 0xFF2F6BD9, listOf("1990", "90s")),
    ExploreTile("2000s", "2000s hits", 0xFF0E9AA7, listOf("2000s")),
    ExploreTile("2010s", "2010s hits", 0xFF7B2CBF, listOf("2010")),
    ExploreTile("2020s", "2020s hits", 0xFF1B998B, listOf("2020")),
)

/**
 * The album cover each category shows, picked once a day and kept on the phone, so
 * Explore paints them at once and they change the next day rather than on every visit.
 * Kept in the app's cache folder (Android points java.io.tmpdir there).
 */
internal object ExploreCovers {
    private val found = ConcurrentHashMap<String, List<String>>()
    private val today = ConcurrentHashMap<String, String>()
    private val gate = Semaphore(4)
    private val file by lazy { java.io.File(System.getProperty("java.io.tmpdir") ?: ".", "audiomix_explore_covers.txt") }
    private fun day() = java.time.LocalDate.now().toString()
    @Volatile private var loadedDay: String? = null

    @Synchronized
    private fun loadToday() {
        val d = day()
        if (loadedDay == d) return
        today.clear()
        runCatching {
            val lines = file.readLines()
            if (lines.firstOrNull() == d) lines.drop(1).forEach { l ->
                val i = l.indexOf('\t')
                if (i > 0) today[l.substring(0, i)] = l.substring(i + 1)
            }
        }
        loadedDay = d
    }

    @Synchronized
    private fun save() {
        runCatching { file.writeText(day() + "\n" + today.entries.joinToString("\n") { "${it.key}\t${it.value}" }) }
    }

    /** Today's cover for [t] if it is already known, without asking anything. */
    fun cached(t: ExploreTile): String? { loadToday(); return today[t.query] }

    /** Today's cover for [t]: the kept one, or a new one picked at random from what YouTube Music finds. */
    suspend fun pick(t: ExploreTile): String? {
        cached(t)?.let { return it }
        val cover = of(t).randomOrNull() ?: return null
        today[t.query] = cover
        save()
        return cover
    }

    suspend fun of(t: ExploreTile): List<String> = found[t.query] ?: withContext(Dispatchers.IO) {
        if (t.query.startsWith("pod:")) {
            return@withContext com.music.bitchord.data.Podcasts.top(t.query.removePrefix("pod:").toInt().takeIf { it > 0 })
                .take(8).map { it.art }.also { if (it.isNotEmpty()) found[t.query] = it }
        }
        val published = when (t.query) {
            "podcast" -> com.music.bitchord.data.Podcasts.top(null).take(8).map { it.art }
            "audiobook" -> listOfNotNull(com.music.bitchord.data.OfficialArt.find("audiobook", "Pride and Prejudice", ""))
            "new music" -> com.music.bitchord.data.ListenBrainzCharts.topAlbums().mapNotNull { it.cover }.take(8)
            else -> emptyList()
        }
        if (published.isNotEmpty()) return@withContext published.also { found[t.query] = it }
        gate.withPermit {
            found[t.query] ?: run {
                val covers = com.music.bitchord.data.ContentFilter.results(YtMusicRepository.search("${t.query} albums", SearchFilter.ALBUMS).getOrNull().orEmpty())
                    .filterIsInstance<SearchResult.Browse>()
                    .mapNotNull { it.item.thumbnailUrl.artworkAt(544) }
                    .distinct()
                if (covers.isNotEmpty()) found[t.query] = covers
                covers
            }
        }
    }
}

/** Adds Discover and the Browse sections to Explore's list. */
internal fun LazyListScope.appleExplore(
    categories: List<MoodGenre>,
    refreshTick: Int,
    onCategoryClick: (MoodGenre) -> Unit,
    onSearch: ((String) -> Unit)?,
) {
    item(key = "discover") { ExploreDiscover(refreshTick) }
    // Audiomix: Podcasts, Audiobooks and the rest of Browse; no genre or year tiles.
    val open: (ExploreTile) -> Unit = { t -> if (!openPodcasts(t)) onSearch?.invoke(t.query) }
    BrowseSections.forEach { (heading, tiles) ->
        item(key = "explore-title-$heading") { SectionTitle(heading) }
        items(tiles.chunked(2), key = { "ex-" + it.first().title }) { row -> TileRow(row, 2, refreshTick, open) }
    }
    item(key = "end") { Spacer(Modifier.height(24.dp)) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 22.dp, bottom = 10.dp),
    )
}

@Composable
private fun TileRow(row: List<ExploreTile>, columns: Int, tick: Int, onClick: (ExploreTile) -> Unit) {
    Row(
        Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        row.forEach { t -> GenreTile(t, columns, tick, Modifier.weight(1f)) { onClick(t) } }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/**
 * A bold colour tile: the name at the top, a whole album cover tilted in the corner. The
 * cover sits fully inside the tile with room to spare, so nothing of it is ever cut off.
 */
@Composable
private fun GenreTile(t: ExploreTile, columns: Int, tick: Int, modifier: Modifier, onClick: () -> Unit) {
    // Today's cover: shown at once when it is already kept, else found and kept for the day.
    var cover by remember(t.query) { mutableStateOf(ExploreCovers.cached(t)) }
    LaunchedEffect(t.query) { if (cover == null) cover = ExploreCovers.pick(t) }
    val color = Color(t.color)
    val small = columns >= 3
    Box(
        modifier
            .aspectRatio(if (small) 0.82f else 1.25f)
            .clip(com.music.bitchord.ui.appCorner(16))
            .background(Brush.linearGradient(listOf(color, lerpDark(color))))
            .clickable(onClick = onClick),
    ) {
        Text(
            t.title, color = Color.White, fontWeight = FontWeight.Bold,
            fontSize = if (small) 16.sp else 18.sp, lineHeight = 21.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp)
                // Small enough to stay under a two-line name.
                .fillMaxWidth(if (small) 0.62f else 0.38f)
                .aspectRatio(1f)
                .rotate(8f)
                .shadow(10.dp, com.music.bitchord.ui.appCorner(8))
                .clip(com.music.bitchord.ui.appCorner(8))
                .background(Color.White.copy(alpha = 0.18f)),
        ) {
            if (cover != null) {
                AsyncImage(cover, t.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

private fun lerpDark(c: Color): Color = androidx.compose.ui.graphics.lerp(c, Color.Black, 0.25f)

/** The Discover card: a cover picture behind it that changes with each refresh. */
@Composable
private fun ExploreDiscover(tick: Int) {
    val preview by DiscoverEntry.covers.collectAsState()
    val ready by DiscoverEntry.ready.collectAsState()
    var genreCover by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tick) {
        if (preview.isEmpty()) genreCover = ExploreCovers.of(ExploreGenres.random()).randomOrNull()
    }
    val picture = remember(preview, tick, genreCover) { preview.randomOrNull() ?: genreCover }
    Box(
        Modifier
            .padding(horizontal = PAGE_GUTTER)
            .fillMaxWidth()
            .height(176.dp)
            .clip(com.music.bitchord.ui.appCorner(24))
            .background(Color(0xFF15131C))
            .clickable { DiscoverEntry.open.value = true },
    ) {
        if (picture != null) {
            AsyncImage(picture, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.72f)))))
        DiscoverText(ready)
    }
}

@Composable
private fun BoxScope.DiscoverText(ready: Boolean) {
    Text(
        "NEW TO YOU", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
        modifier = Modifier.align(Alignment.TopStart).padding(18.dp),
    )
    Column(Modifier.align(Alignment.BottomStart).padding(18.dp).fillMaxWidth(0.68f)) {
        Text("Discover", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Swipe through songs you've never heard. Each plays its best part.", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 17.sp)
    }
    Box(
        Modifier.align(Alignment.BottomEnd).padding(18.dp).clip(CircleShape).background(Color.White).padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (ready) Text("Start", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        else Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(8.dp))
            Text("Start", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

/**
 * Audiomix: Spotify's Browse sections under the search box, each a colour tile with a cover;
 * a tap searches for it. Podcasts and Audiobooks come first; there are no genre or year tiles.
 */
private fun browseTile(title: String, query: String, color: Long) = ExploreTile(title, query, color, emptyList())

private val BrowseSections = listOf(
    "Browse all" to listOf(
        browseTile("Music", "new music", 0xFFE13300),
        browseTile("Podcasts", "podcast", 0xFF006450),
        browseTile("Audiobooks", "audiobook", 0xFF1E3264),
    ),
    "Podcasts" to listOf(
        browseTile("Podcast Charts", "pod:0", 0xFF1E3264),
        browseTile("Arts & Entertainment", "pod:1301", 0xFF8D67AB),
        browseTile("Business & Technology", "pod:1321", 0xFFE91429),
        browseTile("Comedy", "pod:1303", 0xFFE91429),
        browseTile("Educational", "pod:1304", 0xFFE1118C),
        browseTile("History", "pod:1487", 0xFF006450),
    ),
    "Audiobooks" to listOf(
        browseTile("Nonfiction", "nonfiction audiobook", 0xFF5F8100),
        browseTile("Biography & Memoir", "biography audiobook", 0xFF006450),
        browseTile("Business & Careers", "business audiobook", 0xFFE13300),
        browseTile("Comedy & Humor", "comedy audiobook", 0xFFE8105B),
        browseTile("Fiction & Literature", "fiction audiobook", 0xFF477D95),
        browseTile("History", "history audiobook", 0xFF777777),
    ),
    "More for you" to listOf(
        browseTile("Made For You", "daily mix", 0xFF8D67AB),
        browseTile("New Releases", "new releases", 0xFFD84000),
        browseTile("Fresh Finds", "fresh finds", 0xFFE8008C),
        browseTile("Upcoming Releases", "upcoming releases", 0xFF006450),
        browseTile("Charts", "top charts", 0xFF8D67AB),
        browseTile("Trending", "trending", 0xFFAF2896),
    ),
    "Moods & Activities" to listOf(
        browseTile("Mood", "mood", 0xFFE1118C),
        browseTile("Workout Music", "workout", 0xFF777777),
        browseTile("Chill", "chill", 0xFFBA6A3C),
        browseTile("Sleep", "sleep", 0xFF1E3264),
        browseTile("Party", "party", 0xFF8D67AB),
        browseTile("At Home", "at home", 0xFF477D95),
    ),
    "Explore" to listOf(
        browseTile("Discover", "discover weekly", 0xFF8D67AB),
        browseTile("Radio", "radio", 0xFFE1118C),
        browseTile("Surround Sound", "surround sound", 0xFFE91429),
        browseTile("Educational", "educational", 0xFF477D95),
        browseTile("Documentary", "documentary", 0xFF503750),
    ),
)

/** The Podcasts tile and its categories open the podcast pages rather than a search. */
private fun openPodcasts(t: ExploreTile): Boolean {
    val page = when {
        t.query == "podcast" -> PodcastPage.Hub
        t.query == "new music" -> PodcastPage.Music
        t.query == "audiobook" -> PodcastPage.AllBooks
        t.query.endsWith(" audiobook") -> PodcastPage.Books(PodcastCategory(t.title, null, "${t.query.removeSuffix(" audiobook")} full audiobook", t.color))
        t.query.startsWith("pod:") -> {
            val genre = t.query.removePrefix("pod:").toInt().takeIf { it > 0 }
            PodcastPage.Category(PodcastCategory(t.title, genre, null, t.color))
        }
        else -> return false
    }
    PodcastNav.open(page)
    return true
}

internal fun LazyListScope.browseAll(onPick: (String) -> Unit) {
    val open: (ExploreTile) -> Unit = { t -> if (!openPodcasts(t)) onPick(t.query) }
    item(key = "discover-new") { DiscoverSomethingNew(onPick) }
    BrowseSections.forEach { (heading, tiles) ->
        item(key = "browse-title-$heading") { SectionTitle(heading) }
        items(tiles.chunked(2), key = { "ba-" + it.first().title }) { row -> TileRow(row, 2, 0, open) }
    }
    item(key = "browse-all-end") { Spacer(Modifier.height(24.dp)) }
}

/** Three tall cards, a different three each day, each a tag to step into. */
@Composable
private fun DiscoverSomethingNew(onPick: (String) -> Unit) {
    val three = remember { ExploreGenres.shuffled(kotlin.random.Random(java.time.LocalDate.now().toEpochDay())).take(3) }
    Column {
        SectionTitle("Discover something new")
        Row(Modifier.padding(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            three.forEach { t ->
                var cover by remember(t.query) { mutableStateOf(ExploreCovers.cached(t)) }
                LaunchedEffect(t.query) { if (cover == null) cover = ExploreCovers.pick(t) }
                Box(
                    Modifier.weight(1f).aspectRatio(0.6f).clip(com.music.bitchord.ui.appCorner(10))
                        .background(Color(t.color)).clickable { onPick(t.query) },
                ) {
                    if (cover != null) AsyncImage(cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
                    Text(
                        "#" + t.title.lowercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp,
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                }
            }
        }
    }
}
