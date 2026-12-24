package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.discover.DiscoverEntry
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Audiomix: a few things from Spotify's Home, set into Audiomix's own Home in its own
 * colours: the filter chips on top, the quick grid of eight, and "Made for you" mixes.
 */
object HomeFilter {
    /** 0 All, 1 Music, 2 Podcasts, 3 New to you. */
    val chosen = MutableStateFlow(0)
    val names = listOf("All", "Music", "Podcasts", "New to you")

    /** A shelf of podcasts or episodes, by its title. */
    fun isPodcast(shelf: HomeShelf): Boolean {
        val t = shelf.title.lowercase()
        return "podcast" in t || "episode" in t || "show" in t
    }
}

/** The filter chips: each one changes what Home shows below it. */
@Composable
internal fun HomeFilterChips() {
    val chosen by HomeFilter.chosen.collectAsState()
    val ink = MaterialTheme.colorScheme.onBackground
    LazyRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
    ) {
        items(HomeFilter.names.size) { i ->
            val on = chosen == i
            Text(
                HomeFilter.names[i],
                color = if (on) MaterialTheme.colorScheme.background else ink,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) ink else ink.copy(alpha = 0.07f))
                    .clickable { HomeFilter.chosen.value = if (on && i != 0) 0 else i }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * The quick grid: eight of the albums, playlists and mixes on Home (the ones you go back
 * to first), two to a row, each opening just as it does in its own shelf.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeQuickGrid(
    shelves: List<HomeShelf>,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onDj: (() -> Unit)? = null,
) {
    val ordered = shelves.sortedByDescending { s ->
        val t = s.title.lowercase()
        when { "listen again" in t -> 3; "recent" in t -> 2; "quick picks" in t || "mix" in t -> 1; else -> 0 }
    }
    val liked = ShelfItem(title = "Liked Songs", subtitle = "Playlist", thumbnailUrl = null, videoId = null, browseId = "VLLM")
    val found = ordered.flatMap { s -> s.items.map { it to s.title } }
        .filterNot { (it, _) -> com.music.bitchord.ui.components.isLikedMusicId(it.browseId) }
        .sortedByDescending { (it, _) -> if (it.browseId != null) 1 else 0 }
        .distinctBy { (it, _) -> it.browseId ?: it.videoId ?: it.title }
    // Liked Songs first; the DJ takes the second place when there is one.
    val picks = (listOf(liked to "Home") + found).take(if (onDj != null) 7 else 8)
    if (picks.size < 4) return
    val ink = MaterialTheme.colorScheme.onBackground
    val tiles: List<Pair<ShelfItem, String>?> = if (onDj != null) listOf(picks.first(), null) + picks.drop(1) else picks
    Column(Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { pair ->
                    if (pair == null) {
                        DjTile(Modifier.weight(1f), onDj!!)
                        return@forEach
                    }
                    val (item, shelf) = pair
                    Row(
                        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(6.dp))
                            .background(ink.copy(alpha = 0.07f))
                            .combinedClickable(onClick = { onItemClick(item, shelf) }, onLongClick = onItemLongPress?.let { { it(item) } }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (com.music.bitchord.ui.components.isLikedMusicId(item.browseId)) {
                            com.music.bitchord.ui.components.LikedMusicArt(Modifier.size(56.dp))
                        } else {
                            AsyncImage(
                                item.thumbnailUrl.artworkAt(226), null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).background(ink.copy(alpha = 0.08f)),
                            )
                        }
                        Text(
                            item.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** One "Made for you" mix: its songs, cover, band colour and who is in it. */
internal class HomeMix(val name: String, val songs: List<Song>, val band: Color, val who: String)

private val MixBands = listOf(
    Color(0xFFE8115B), Color(0xFF1E3264), Color(0xFF8D67AB), Color(0xFF148A08),
    Color(0xFFE13300), Color(0xFF0D73EC), Color(0xFFBA5D07),
)

/**
 * Up to six Daily Mixes from the songs picked for this listener: songs are grouped by
 * artist, and each mix gathers a few artists, so every mix has its own sound.
 */
internal fun buildHomeMixes(pool: List<Song>): List<HomeMix> {
    val songs = pool.distinctBy { it.videoId }
    if (songs.size < 8) return emptyList()
    val count = (songs.size / 6).coerceIn(1, 6)
    val byArtist = songs.groupBy { it.artist.substringBefore(",").substringBefore("&").trim().lowercase() }
        .values.sortedByDescending { it.size }
    val buckets = List(count) { mutableListOf<Song>() }
    byArtist.forEachIndexed { i, group -> buckets[i % count] += group }
    return buckets.filter { it.size >= 3 }.mapIndexed { i, list ->
        val names = list.map { it.artist.substringBefore(",").trim() }.distinct()
        HomeMix(
            name = "Daily Mix ${i + 1}",
            songs = list,
            band = MixBands[i % MixBands.size],
            who = names.take(2).joinToString(", ") + if (names.size > 2) " and more" else "",
        )
    }
}

/** "Made for you": Discover first, then the Daily Mixes, each a cover with its coloured band. */
@Composable
internal fun MadeForYouRow(mixes: List<HomeMix>, onPlay: (List<Song>, Int) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val discoverCovers by DiscoverEntry.covers.collectAsState()
    Column(Modifier.padding(bottom = 18.dp)) {
        Text(
            "Made for you", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 10.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            item(key = "discover") {
                MixCard(
                    cover = discoverCovers.firstOrNull(), band = Color(0xFF7C5CFF), label = "Discover",
                    who = "New songs picked for you, each at its best part",
                ) { DiscoverEntry.open.value = true }
            }
            items(mixes, key = { it.name }) { mix ->
                MixCard(cover = mix.songs.first().thumbnailUrl.artworkAt(544), band = mix.band, label = mix.name, who = mix.who) {
                    onPlay(mix.songs, 0)
                }
            }
        }
    }
}

@Composable
private fun MixCard(cover: String?, band: Color, label: String, who: String, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(Modifier.width(150.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(150.dp).clip(RoundedCornerShape(6.dp)).background(band)) {
            if (cover != null) AsyncImage(cover, label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // Spotify's mix look: a coloured band along the bottom with the mix's name.
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(34.dp)
                    .background(Brush.verticalGradient(listOf(band.copy(alpha = 0.92f), band))),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp))
            }
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f)))
        }
        Text(
            who, color = ink.copy(alpha = 0.65f), fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** "New to you": the songs picked for you that you have never played, as a list. */
@Composable
internal fun NewToYouList(songs: List<Song>, onPlay: (List<Song>, Int) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val list = songs.distinctBy { it.videoId }.take(30)
    Column(Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("New to you", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "Discover", color = MaterialTheme.colorScheme.background, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(ink).clickable { DiscoverEntry.open.value = true }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        if (list.isEmpty()) {
            Text("New songs are still being found. Pull down to refresh.", color = ink.copy(alpha = 0.6f), fontSize = 14.sp)
        }
        list.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onPlay(list, i) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(s.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = 0.08f)))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(s.title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = ink.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** What the Podcasts chip shows when Home has no podcasts on it. */
@Composable
internal fun NoPodcasts() {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(Modifier.fillMaxWidth().padding(PAGE_GUTTER).aspectRatio(2.2f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("No podcasts on your Home right now.", color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("Search for a show to start one.", color = ink.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
    }
}


/** The DJ in the quick grid: Spotify's blue tile with its green ring. */
@Composable
private fun DjTile(modifier: Modifier, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        modifier.height(56.dp).clip(RoundedCornerShape(6.dp)).background(ink.copy(alpha = 0.07f)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).background(Color(0xFF1E57D6)), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.size(34.dp)) {
                drawArc(
                    Brush.sweepGradient(listOf(Color(0xFF1ED760), Color(0xFF9BF0E1), Color(0xFF1ED760))),
                    startAngle = 150f, sweepAngle = 300f, useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.width * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
        }
        Text("DJ", color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp))
    }
}

/** "Your own personal DJ": Spotify's big blue card with its green wave, starting the AI DJ. */
@Composable
internal fun SpotifyDjCard(on: Boolean, busy: Boolean, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(Modifier.padding(horizontal = PAGE_GUTTER).padding(bottom = 18.dp)) {
        Text("Your own personal DJ", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
        Box(
            Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1E57D6), Color(0xFF2D46B9))))
                .clickable(enabled = !busy, onClick = onClick),
        ) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val r = size.height * 0.62f
                drawArc(
                    Brush.sweepGradient(listOf(Color(0xFF1ED760), Color(0xFF9BF0E1), Color(0xFF1ED760))),
                    startAngle = 180f, sweepAngle = 200f, useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.5f - r, size.height * 0.18f),
                    size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.height * 0.11f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
            Text(
                "Beta", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(12.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    when { busy -> "Getting your DJ ready\u2026"; on -> "Your DJ is on. Tap to stop."; else -> "What's up, it's your DJ. I pick the music, so you don't have to. Just tap play." },
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.padding(start = 10.dp).size(30.dp).clip(RoundedCornerShape(50)).background(Color.White), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowForward, null,
                        tint = Color(0xFF1E57D6), modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
