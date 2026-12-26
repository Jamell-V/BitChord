package com.music.bitchord.ui.screens

// Audiomix: the artist page, laid out as Spotify has it, in the colours of Home. Parts come from
// Prism Music (GPL-3.0, https://github.com/yigder/Prism).

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.SearchFilter
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SubscriptionState
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.model.playingRowMatcher
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.detailSkeleton
import com.music.bitchord.ui.components.fittedWidth
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import java.io.File

/** See-through fill with a light top edge: Prism's frosted pane. */
@Composable
private fun Modifier.frost(dark: Boolean, shape: androidx.compose.ui.graphics.Shape, strength: Float = 1f): Modifier =
    clip(shape).background(Color.White.copy(alpha = (if (dark) 0.10f else 0.55f) * strength))
        .border(0.7.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.7f), Color.White.copy(alpha = 0.02f))), shape)

private fun releaseYear(item: ShelfItem): Int? = Regex("\\b(19|20)\\d{2}\\b").find(item.subtitle)?.value?.toIntOrNull()

/** Prism's shelf order: albums, singles, live, appears on, playlists, anything else, similar artists. Videos are left out. */
private fun shelfPlace(title: String): Int {
    val t = title.lowercase()
    return when {
        t.startsWith("album") -> 0
        "single" in t || t == "eps" -> 1
        "live" in t -> 2
        "featured" in t || "appears" in t -> 3
        t.startsWith("playlist") -> 4
        "like" in t || "similar" in t || "related" in t -> 9
        else -> 5
    }
}

private val TABS = listOf("Music", "Albums", "Playlists")

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun PrismArtistPage(
    page: DetailPage,
    palette: ArtworkPalette,
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onPlay: (List<Song>) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShowAll: (HomeShelf) -> Unit,
    subscription: SubscriptionState?,
    onToggleSubscription: (() -> Unit)?,
) {
    val context = LocalContext.current
    // Home's own page, whatever the photo's colours are.
    val scheme = MaterialTheme.colorScheme
    val paper = scheme.background
    val ink = scheme.onBackground
    val soft = scheme.onSurfaceVariant
    val dark = paper.luminance() < 0.5f
    val look = palette.copy(background = paper, onBackground = ink, onBackgroundVariant = soft, accent = scheme.primary)
    // YouTube calls them "monthly audience".
    val audience = page.monthlyListenerCount?.let {
        val count = it.replace(Regex("(?i)\\s*monthly\\s+(audience|listeners)"), "").trim()
        "$count monthly listeners"
    }
        ?: page.subscriberCountText
    var info by remember(page.browseId) { mutableStateOf(false) }
    var tab by rememberSaveable(page.browseId) { mutableStateOf(0) }

    val shelves = remember(page.sections) {
        page.sections.filterNot { it.title.contains("video", ignoreCase = true) }.sortedBy { shelfPlace(it.title) }
    }
    val albumShelves = shelves.filter { shelfPlace(it.title) <= 2 }
    val playlistShelves = shelves.filter { shelfPlace(it.title) in 3..4 }
    val otherShelves = shelves.filter { shelfPlace(it.title) in listOf(5, 9) }
    val latest = remember(page.sections) {
        page.sections.flatMap { it.items }.filter { it.browseId?.startsWith("MPRE") == true }.maxByOrNull { releaseYear(it) ?: 0 }
    }
    // Playlists made for or featuring the artist, beyond those on the artist's own page.
    var found by remember(page.browseId) { mutableStateOf<List<ShelfItem>?>(null) }
    LaunchedEffect(page.browseId, page.title) {
        val rows = YtMusicRepository.search(page.title, SearchFilter.PLAYLISTS).getOrNull() ?: return@LaunchedEffect
        found = com.music.bitchord.data.ContentFilter.results(rows).mapNotNull { (it as? SearchResult.Browse)?.item?.let { b -> ShelfItem(b.title, b.subtitle, b.thumbnailUrl, null, b.browseId) } }
    }

    // Your own songs by this artist: the ones liked, then the others played on this phone.
    val ratings by com.music.bitchord.data.LikeState.overrides.collectAsStateWithLifecycle()
    var heard by remember(page.browseId) { mutableStateOf(emptyList<com.music.bitchord.data.stats.TrackEntry>()) }
    LaunchedEffect(page.browseId) { heard = com.music.bitchord.data.stats.ListeningStats.mostPlayed() }
    fun theirs(artist: String, artistId: String?): Boolean =
        artistId == page.browseId || artist.split(",", "&", " feat. ", " ft. ", " x ").any { it.trim().equals(page.title.trim(), ignoreCase = true) }
    val played = remember(heard, page.browseId) {
        heard.filter { theirs(it.artist, it.artistId) }.map { Song(it.id, it.title, it.artist, it.art) }
    }
    val likedHere = remember(ratings, played, page.browseId) {
        val liked = com.music.bitchord.data.model.LikeStatus.LIKE
        (com.music.bitchord.ui.home.Loved.liked.filter { theirs(it.artist, null) && (ratings[it.videoId] ?: liked) == liked } +
            played.filter { ratings[it.videoId] == liked }).distinctBy { it.videoId }
    }
    val playedHere = remember(played, likedHere) {
        val already = likedHere.mapTo(HashSet()) { it.videoId }
        played.filterNot { it.videoId in already }
    }
    var allLiked by rememberSaveable(page.browseId) { mutableStateOf(false) }
    var allPlayed by rememberSaveable(page.browseId) { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize().background(paper)) {
        val heroHeight = minOf(maxWidth * 0.8f, maxHeight * 0.5f)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
            item(key = "header") {
                com.music.bitchord.ui.components.PictureHold("cover:${page.browseId}", what = "artist photo") {
                    Box(Modifier.fillMaxWidth().height(heroHeight)) {
                        MeltingCover(page.thumbnailUrl, Modifier.matchParentSize(), page.title)
                        // Darkened above only, for the clock and back button; the foot melts into the page.
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.25f to Color.Transparent),
                            ),
                        )
                        ArtistName(page.title, ink, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp))
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    audience?.let { Text(it, color = soft, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp)) }
                    // Follow and Play as two matching pills, the row centred.
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (latest != null) {
                            Art(latest.thumbnailUrl, Modifier.size(width = 30.dp, height = 40.dp).clip(RoundedCornerShape(6.dp)).border(1.5.dp, soft, RoundedCornerShape(6.dp)).clickable { onItemClick(latest) })
                            Spacer(Modifier.width(14.dp))
                        }
                        val pill: @Composable (String, () -> Unit) -> Unit = { label, onClick ->
                            Box(
                                Modifier.width(112.dp).clip(CircleShape).border(1.dp, soft.copy(alpha = 0.6f), CircleShape).clickable(onClick = onClick).padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(label, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        }
                        if (subscription != null) {
                            pill(if (subscription.subscribed) "Following" else "Follow") { onToggleSubscription?.invoke() }
                            Spacer(Modifier.width(10.dp))
                        }
                        pill("Play") { if (songs.isNotEmpty()) onPlay(songs) }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.size(48.dp).clip(CircleShape).clickable { if (songs.isNotEmpty()) onShuffle(songs) }, contentAlignment = Alignment.Center) {
                            Icon(com.music.bitchord.ui.icons.PrismGlyphs.Shuffle, "Shuffle", tint = soft, modifier = Modifier.size(28.dp))
                        }
                    }
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        TABS.forEachIndexed { index, name ->
                            Column(
                                Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max).clickable { tab = index }.padding(top = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(name, color = if (tab == index) ink else soft, fontSize = 16.sp, fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth().height(3.dp).background(if (tab == index) scheme.primary else Color.Transparent))
                            }
                        }
                    }
                }
            }

            fun cards(key: String, heading: String, entries: List<ShelfItem>, all: HomeShelf? = null) {
                if (entries.isEmpty()) return
                item(key = "head-$key") { Header(heading, ink, soft, all?.let { { onShowAll(it) } }) }
                itemsIndexed(entries.chunked(2), key = { row, _ -> "$key-$row" }) { _, pair ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        pair.forEach { item ->
                            Column(Modifier.weight(1f).combinedClickable(onClick = { onItemClick(item) }, onLongClick = { onItemLongPress?.invoke(item) })) {
                                Art(item.thumbnailUrl, Modifier.fillMaxWidth().aspectRatio(1f).clip(com.music.bitchord.ui.artCorner(10)))
                                Text(item.title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                                Text(releaseYear(item)?.toString() ?: item.subtitle, color = soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            fun yours(key: String, heading: String, list: List<Song>, all: Boolean, more: () -> Unit) {
                if (list.isEmpty()) return
                item(key = "head-$key") {
                    Header(heading, ink, soft, if (list.size > 5) more else null)
                }
                val shown = if (all) list else list.take(5)
                val current = playingRowMatcher(shown, currentSong)
                itemsIndexed(shown, key = { index, _ -> "$key-$index" }) { index, song ->
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { onSongClick(list, index) }, onLongClick = { onSongLongPress(song) })
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Art(song.thumbnailUrl, Modifier.size(50.dp).clip(com.music.bitchord.ui.artCorner(6)))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(song.title, color = if (current(song) && isPlaying) scheme.primary else ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { onSongLongPress(song) }, contentAlignment = Alignment.Center) {
                            Icon(com.music.bitchord.ui.icons.PrismGlyphs.MoreVertical, "More", tint = soft, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            fun none(text: String) {
                item(key = "none") { Text(text, color = soft, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) }
            }

            when (tab) {
                0 -> {
                    when (val state = page.songs) {
                        is UiState.Loading -> detailSkeleton(true)
                        is UiState.Error -> item(key = "error") { MessageState(state.message) }
                        is UiState.Success -> if (state.data.isNotEmpty()) {
                            val top = state.data.take(10)
                            val current = playingRowMatcher(top, currentSong)
                            item(key = "popular") { Header("Popular", ink, soft, null) }
                            itemsIndexed(top, key = { index, _ -> "top-$index" }) { index, song ->
                                com.music.bitchord.ui.podcasts.WarmWhileShown(song.videoId)
                                Row(
                                    Modifier.fillMaxWidth().combinedClickable(onClick = { onSongClick(top, index) }, onLongClick = { onSongLongPress(song) })
                                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${index + 1}", color = ink, fontSize = 14.sp, modifier = Modifier.width(28.dp))
                                    Art(song.thumbnailUrl, Modifier.size(50.dp).clip(com.music.bitchord.ui.artCorner(6)))
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text(song.title, color = if (current(song) && isPlaying) scheme.primary else ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(song.albumName ?: song.artist, color = soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(Modifier.size(40.dp).clip(CircleShape).clickable { onSongLongPress(song) }, contentAlignment = Alignment.Center) {
                                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.MoreVertical, "More", tint = soft, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }
                    // Prism's order: yours first, then the releases, the playlists and similar artists.
                    yours("played", "Essentials for you", playedHere, allPlayed) { allPlayed = !allPlayed }
                    yours("liked", "Your liked songs", likedHere, allLiked) { allLiked = !allLiked }
                    (albumShelves + playlistShelves + otherShelves).forEachIndexed { place, shelf ->
                        val round = shelfPlace(shelf.title) == 9
                        item(key = "shelf-$place") {
                            Header(if (round) "Similar artists" else if (shelfPlace(shelf.title) == 3) "Featuring ${page.title}" else shelf.title, ink, soft, if (shelf.items.size > 5) ({ onShowAll(shelf) }) else null)
                            ShelfRow(state = rememberLazyListState(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(shelf.items.take(10)) { item ->
                                    val width = fittedWidth(if (round) 128.dp else 150.dp)
                                    Column(
                                        Modifier.width(width).combinedClickable(onClick = { onItemClick(item) }, onLongClick = { onItemLongPress?.invoke(item) }),
                                        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
                                    ) {
                                        Art(item.thumbnailUrl, Modifier.size(width).clip(if (round) CircleShape else com.music.bitchord.ui.artCorner(10)))
                                        Text(item.title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                    item(key = "about") { AboutCard(page, shelves, look, dark) { info = true } }
                }
                1 -> {
                    albumShelves.forEachIndexed { place, shelf -> cards("album-$place", shelf.title, shelf.items, shelf.takeIf { it.items.size > 5 }) }
                    if (albumShelves.all { it.items.isEmpty() }) none("No albums yet.")
                }
                else -> {
                    playlistShelves.forEachIndexed { place, shelf ->
                        cards("list-$place", if (shelfPlace(shelf.title) == 3) "Featuring ${page.title}" else shelf.title, shelf.items, shelf.takeIf { it.items.size > 5 })
                    }
                    val shown = playlistShelves.flatMap { it.items }.map { it.browseId }.toSet()
                    val more = found.orEmpty().filter { it.browseId !in shown }.distinctBy { it.browseId }
                    cards("more", "Playlists with ${page.title}", more)
                    if (shown.isEmpty() && more.isEmpty()) none(if (found == null) "Looking for playlists\u2026" else "No playlists yet.")
                }
            }
        }
    }

    if (info) ModalBottomSheet(onDismissRequest = { info = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            Text(page.title, color = scheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            facts(page, shelves).forEach { (label, value) ->
                Spacer(Modifier.height(14.dp))
                Text(label, color = scheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(value, color = scheme.onSurface, fontSize = 15.sp)
            }
            page.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(18.dp))
                Text(it, color = scheme.onSurface, fontSize = 14.sp, lineHeight = 20.sp)
            }
            Spacer(Modifier.height(20.dp))
            if (page.browseId.startsWith("UC")) Text(
                "Share artist", color = scheme.primary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/channel/${page.browseId}")
                    }
                    context.startActivity(Intent.createChooser(send, page.title))
                }.padding(vertical = 10.dp),
            )
        }
    }
}

/** The name large over the foot of the photo, whole, made smaller only when it has to be. */
@Composable
private fun ArtistName(name: String, color: Color, modifier: Modifier) {
    var size by remember(name) { mutableStateOf(46f) }
    Text(
        name, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.1f).sp,
        fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02f).em, maxLines = 2,
        onTextLayout = { if (it.hasVisualOverflow && size > 22f) size *= 0.9f },
    )
}

@Composable
private fun Header(title: String, ink: Color, soft: Color, onMore: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onMore != null) Modifier.clickable(onClick = onMore) else Modifier)
            .padding(start = 16.dp, end = 12.dp, top = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, modifier = Modifier.weight(1f))
        if (onMore != null) Text("See all", color = soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Art(url: String?, modifier: Modifier) {
    AsyncImage(model = url.artworkAt(544), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.background(Color.Gray.copy(alpha = 0.2f)))
}

private fun facts(page: DetailPage, shelves: List<HomeShelf>): List<Pair<String, String>> {
    val releases = shelves.filter { shelfPlace(it.title) <= 1 }.joinToString(" · ") { "${it.items.size} ${it.title.lowercase()}" }
    return listOfNotNull(
        page.monthlyListenerCount?.let { "LISTENERS" to it },
        page.subscriberCountText?.let { "SUBSCRIBERS" to it },
        releases.takeIf { it.isNotEmpty() }?.let { "RELEASES" to it },
    )
}

@Composable
private fun AboutCard(page: DetailPage, shelves: List<HomeShelf>, palette: ArtworkPalette, dark: Boolean, onMore: () -> Unit) {
    val facts = facts(page, shelves)
    val bio = page.description?.takeIf { it.isNotBlank() }
    if (facts.isEmpty() && bio == null) return
    Column(Modifier.fillMaxWidth()) {
        Text("About ${page.title}", color = palette.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp))
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().frost(dark, RoundedCornerShape(22.dp)).clickable(onClick = onMore).padding(16.dp)) {
            if (bio != null) {
                Text(bio, color = palette.onBackground, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text("MORE", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
            }
            facts.forEachIndexed { index, (label, value) ->
                if (index > 0 || bio != null) HorizontalDivider(color = palette.onBackground.copy(alpha = 0.12f))
                Text(label, color = palette.onBackgroundVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp))
                Text(value, color = palette.onBackground, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
            }
        }
    }
}
