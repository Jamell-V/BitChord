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
private class LibraryEntry(val item: ShelfItem, val kind: Int, val line: String)

internal fun LazyListScope.spotifyLibrary(
    shelves: List<HomeShelf>,
    likedCount: Int,
    links: List<LibraryLink>,
    deviceItems: List<ShelfItem>,
    replay: @Composable () -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
) {
    item(key = "sp-lib-head") { LibraryHeader(onNewPlaylist) }
    item(key = "sp-lib-chips") { LibraryChips() }
    item(key = "sp-lib-replay") { replay() }
    item(key = "sp-lib-sort") { LibrarySortRow() }
    item(key = "sp-lib-list") {
        val chip by SpotifyLibraryState.chip.collectAsState()
        val grid by SpotifyLibraryState.grid.collectAsState()
        val kinds = listOf("Playlist", "Podcast", "Album", "Artist")
        val liked = LibraryEntry(
            ShelfItem(title = "Liked Songs", subtitle = "", thumbnailUrl = null, videoId = null, browseId = "VLLM"),
            0, "Playlist" + if (likedCount > 0) " \u2022 $likedCount songs" else "",
        )
        val all = listOf(liked) + shelves.flatMap { s ->
            val k = kindOf(s)
            s.items.filterNot { isLikedMusicId(it.browseId) }.map { item ->
                val kind = if (isArtist(item)) 3 else k
                LibraryEntry(item, kind, listOfNotNull(kinds[kind], item.subtitle.takeIf { it.isNotBlank() && !it.equals(kinds[kind], true) }).joinToString(" \u2022 "))
            }
        }.distinctBy { it.item.browseId ?: it.item.videoId ?: it.item.title } +
            deviceItems.map { LibraryEntry(it, 2, "On this phone") }
        val shown = if (chip < 0) all else all.filter { it.kind == chip }
        Column(Modifier.padding(bottom = 16.dp)) {
            if (grid) {
                shown.chunked(3).forEach { row ->
                    Row(Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { e -> GridEntry(e, Modifier.weight(1f), onItemClick, onItemLongPress) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                shown.forEach { e -> ListEntry(e, onItemClick, onItemLongPress) }
            }
            if (chip < 0 && links.isNotEmpty()) {
                links.forEach { link -> LinkEntry(link, onItemClick) }
            }
            if (shown.isEmpty()) {
                Text(
                    "Nothing here yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.padding(PAGE_GUTTER),
                )
            }
        }
    }
}

@Composable
private fun LibraryHeader(onNewPlaylist: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Your Library", color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.Add, "New playlist", tint = ink, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onNewPlaylist).padding(10.dp))
    }
}

@Composable
private fun LibraryChips() {
    val chip by SpotifyLibraryState.chip.collectAsState()
    val ink = MaterialTheme.colorScheme.onBackground
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
    ) {
        items(SpotifyLibraryState.chips.size) { i ->
            val on = chip == i
            Text(
                SpotifyLibraryState.chips[i],
                color = if (on) MaterialTheme.colorScheme.background else ink, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (on) ink else ink.copy(alpha = 0.07f))
                    .clickable { SpotifyLibraryState.chip.value = if (on) -1 else i }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun LibrarySortRow() {
    val ink = MaterialTheme.colorScheme.onBackground
    val grid by SpotifyLibraryState.grid.collectAsState()
    Row(Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = ink, modifier = Modifier.size(16.dp))
        Text("Recents", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp).weight(1f))
        Icon(
            if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView, if (grid) "List" else "Grid", tint = ink,
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable { SpotifyLibraryState.grid.value = !grid }.padding(11.dp),
        )
    }
}

@Composable
private fun EntryArt(item: ShelfItem, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val shape = if (isArtist(item)) CircleShape else com.music.bitchord.ui.appCorner(4)
    Box(modifier.clip(shape).background(ink.copy(alpha = 0.08f))) {
        if (isLikedMusicId(item.browseId)) LikedMusicArt(Modifier.fillMaxWidth().aspectRatio(1f))
        else AsyncImage(item.thumbnailUrl.artworkAt(226), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListEntry(e: LibraryEntry, onClick: (ShelfItem) -> Unit, onLongPress: (ShelfItem) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = { onClick(e.item) }, onLongClick = { onLongPress(e.item) })
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryArt(e.item, Modifier.size(64.dp))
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
    Column(modifier.combinedClickable(onClick = { onClick(e.item) }, onLongClick = { onLongPress(e.item) })) {
        EntryArt(e.item, Modifier.fillMaxWidth())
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
