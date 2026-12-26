package com.music.bitchord.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.ui.graphics.vector.ImageVector
import com.music.bitchord.ui.home.Loved
import com.music.bitchord.ui.podcasts.PodcastNav
import com.music.bitchord.ui.podcasts.PodcastPage
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.LikedMusicArt
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.isLikedMusicId
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Audiomix: Your Library laid out as Spotify's: the title with a + to make a playlist,
 * chips for Playlists, Podcasts, Albums and Artists, a "Recents" row with the list/grid
 * switch, then everything as one list, Liked Songs first, artists in circles.
 */
object SpotifyLibraryState {
    /** -1 everything, else the chip: 0 Playlists, 1 Podcasts, 2 Albums, 3 Artists. */
    val chip = MutableStateFlow(-1)
    val grid = MutableStateFlow(false)
    val chips = listOf("Playlists", "Podcasts", "Albums", "Artists")
}

private fun kindOf(shelf: HomeShelf): Int {
    val t = shelf.title.lowercase()
    return when {
        "podcast" in t || "episode" in t -> 1
        "album" in t || "single" in t || "ep" == t -> 2
        "artist" in t || "subscription" in t -> 3
        else -> 0
    }
}

private fun isArtist(item: ShelfItem) = item.browseId?.startsWith("UC") == true

/** One row of the library: the item, what kind it is, and its line under the name. */
private class LibraryEntry(val item: ShelfItem, val kind: Int, val line: String, val icon: ImageVector? = null, val open: (() -> Unit)? = null)

private const val TOP_ARTISTS = 10
/** A folder on this phone: no chip of its own. */
private const val FOLDER = -2

internal fun LazyListScope.spotifyLibrary(
    shelves: List<HomeShelf>,
    likedCount: Int,
    links: List<LibraryLink>,
    deviceItems: List<ShelfItem>,
    replay: @Composable () -> Unit,
    topArtists: List<String>,
    chip: Int,
    grid: Boolean,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
) {
    item(key = "sp-lib-head") { LibraryHeader(onNewPlaylist) }
    item(key = "sp-lib-chips") { LibraryChips() }
    item(key = "sp-lib-replay") { replay() }
    item(key = "sp-lib-sort") { LibrarySortRow() }
    val kinds = listOf("Playlist", "Podcast", "Album", "Artist")
    val liked = LibraryEntry(
        ShelfItem(title = "Liked Songs", subtitle = "", thumbnailUrl = null, videoId = null, browseId = "VLLM"),
        0, "Playlist" + if (likedCount > 0) " \u2022 $likedCount songs" else "",
    )
    val shows = Loved.shows.filter { it.genre != "Audiobook" }
    val episodes = Loved.episodes
    val bookShows = Loved.shows.filter { it.genre == "Audiobook" }
    val books = Loved.books
    val podcasts = LibraryEntry(
        ShelfItem(title = "Liked Podcasts", subtitle = "", thumbnailUrl = shows.firstOrNull()?.art ?: episodes.firstOrNull()?.thumbnailUrl, videoId = null, browseId = "audiomix:podcasts"),
        1, counted(shows.size, "show") + " \u2022 " + counted(episodes.size, "episode"),
        Icons.Rounded.Podcasts,
    ) { PodcastNav.open(PodcastPage.LikedPodcasts) }
    val audiobooks = LibraryEntry(
        ShelfItem(title = "Liked Audiobooks", subtitle = "", thumbnailUrl = books.firstOrNull()?.thumbnailUrl ?: bookShows.firstOrNull()?.art, videoId = null, browseId = "audiomix:audiobooks"),
        0, "Playlist \u2022 " + counted(books.size + bookShows.size, "audiobook"),
        com.music.bitchord.ui.icons.PrismGlyphs.Headphones,
    ) { PodcastNav.open(PodcastPage.LikedBooks) }
    val saved = shelves.flatMap { s ->
        val k = kindOf(s)
        s.items.filterNot { isLikedMusicId(it.browseId) }.map { item ->
            val kind = if (isArtist(item)) 3 else k
            LibraryEntry(item, kind, listOfNotNull(kinds[kind], item.subtitle.takeIf { it.isNotBlank() && !it.equals(kinds[kind], true) }).joinToString(" \u2022 "))
        }
    }.distinctBy { it.item.browseId ?: it.item.videoId ?: it.item.title }
    // Only the ten artists listened to most, after everything else.
    val rank = topArtists.withIndex().associate { it.value.lowercase() to it.index }
    val (artists, others) = saved.partition { it.kind == 3 }
    // One row an artist: the one that counts your songs, never a second one counting subscribers.
    val oneEach = artists.groupBy { it.item.title.trim().lowercase() }.values.map { same ->
        val e = same.firstOrNull { "song" in it.item.subtitle.lowercase() } ?: same.first()
        if ("subscriber" in e.item.subtitle.lowercase()) LibraryEntry(e.item, 3, "Artist") else e
    }
    // Local music then Downloads, straight under Liked Audiobooks.
    val (marked, folders) = links.partition { it.logo != null }
    val folderEntries = folders
        .sortedBy { when (it.item.browseId) { "local:all" -> 0; "local:downloads" -> 1; else -> 2 } }
        .map { link -> LibraryEntry(link.item, FOLDER, link.item.subtitle.ifBlank { "Folder" }, link.icon) { onItemClick(link.item) } }
    val all = listOf(liked, podcasts, audiobooks) + folderEntries + others +
        deviceItems.map { LibraryEntry(it, 2, "On this phone") } +
        oneEach.sortedBy { rank[it.item.title.lowercase()] ?: Int.MAX_VALUE }.take(TOP_ARTISTS)
    val shown = if (chip < 0) all else all.filter { it.kind == chip }
    // One lazy row each, so only what is on screen is drawn.
    if (grid) {
        val rows = shown.chunked(3)
        items(rows.size) { i ->
            Row(Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rows[i].forEach { e -> GridEntry(e, Modifier.weight(1f), onItemClick, onItemLongPress) }
                repeat(3 - rows[i].size) { Spacer(Modifier.weight(1f)) }
            }
        }
    } else {
        items(shown.size) { i -> ListEntry(shown[i], onItemClick, onItemLongPress) }
    }
    if (chip < 0) items(marked.size) { i -> LinkEntry(marked[i], onItemClick) }
    if (shown.isEmpty()) {
        item {
            Text(
                "Nothing here yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                modifier = Modifier.padding(PAGE_GUTTER),
            )
        }
    }
    item { Spacer(Modifier.height(16.dp)) }
}

private fun counted(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"

@Composable
private fun LibraryHeader(onNewPlaylist: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Library", color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Icon(com.music.bitchord.ui.components.ThickIcons.Add, "New playlist", tint = ink, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onNewPlaylist).padding(10.dp))
    }
}

@Composable
private fun LibraryChips() {
    val chip by SpotifyLibraryState.chip.collectAsState()
    val ink = MaterialTheme.colorScheme.onBackground
    // Three fill the width exactly; the next begins past the edge and is seen on swiping, never cut.
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp)) {
        val wide = (maxWidth - PAGE_GUTTER * 4) / 3
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(PAGE_GUTTER),
        ) {
            items(SpotifyLibraryState.chips.size) { i ->
                val on = chip == i
                Text(
                    SpotifyLibraryState.chips[i],
                    color = if (on) MaterialTheme.colorScheme.background else ink, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.width(wide).clip(RoundedCornerShape(50))
                        .background(if (on) ink else ink.copy(alpha = 0.07f))
                        .clickable { SpotifyLibraryState.chip.value = if (on) -1 else i }
                        .padding(horizontal = 4.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun LibrarySortRow() {
    val ink = MaterialTheme.colorScheme.onBackground
    val grid by SpotifyLibraryState.grid.collectAsState()
    Row(Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(com.music.bitchord.ui.icons.PrismGlyphs.Sort, null, tint = ink, modifier = Modifier.size(16.dp))
        Text("Recents", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp).weight(1f))
        Icon(
            if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView, if (grid) "List" else "Grid", tint = ink,
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable { SpotifyLibraryState.grid.value = !grid }.padding(11.dp),
        )
    }
}

@Composable
private fun EntryArt(e: LibraryEntry, modifier: Modifier) {
    val item = e.item
    val ink = MaterialTheme.colorScheme.onBackground
    val shape = if (e.kind == 3) CircleShape else com.music.bitchord.ui.appCorner(4)
    Box(modifier.clip(shape).background(ink.copy(alpha = 0.08f))) {
        if (e.icon != null && item.thumbnailUrl == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Icon(e.icon, null, tint = ink.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth(0.45f).aspectRatio(1f))
            }
        } else if (isLikedMusicId(item.browseId)) LikedMusicArt(Modifier.fillMaxWidth().aspectRatio(1f))
        else AsyncImage(item.thumbnailUrl.artworkAt(226), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListEntry(e: LibraryEntry, onClick: (ShelfItem) -> Unit, onLongPress: (ShelfItem) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = { e.open?.invoke() ?: onClick(e.item) }, onLongClick = { if (e.open == null) onLongPress(e.item) })
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryArt(e, Modifier.size(64.dp))
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(e.item.title, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(e.line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridEntry(e: LibraryEntry, modifier: Modifier, onClick: (ShelfItem) -> Unit, onLongPress: (ShelfItem) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(modifier.combinedClickable(onClick = { e.open?.invoke() ?: onClick(e.item) }, onLongClick = { if (e.open == null) onLongPress(e.item) })) {
        EntryArt(e, Modifier.fillMaxWidth())
        Text(e.item.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Text(e.line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LinkEntry(link: LibraryLink, onClick: (ShelfItem) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().clickable { onClick(link.item) }.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).clip(com.music.bitchord.ui.appCorner(4)).background(ink.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(link.icon, null, tint = ink, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(link.item.title, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(link.item.subtitle.ifBlank { "Folder" }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
        }
    }
}
