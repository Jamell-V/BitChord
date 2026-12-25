package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.ContentFilter
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.fittedWidth
import com.music.bitchord.ui.components.longPressMenuClickable

private suspend fun find(query: String, filter: SearchFilter, type: BrowseType): List<ShelfItem> {
    val rows = YtMusicRepository.shelfSearch(query, filter, false)
        .ifEmpty { YtMusicRepository.shelfSearch(query, filter, true) }
    return ContentFilter.results(rows).mapNotNull {
        val b = (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == type } ?: return@mapNotNull null
        ShelfItem(b.title, b.subtitle, b.thumbnailUrl, null, b.browseId)
    }
}

/** Audiomix: "More by" the artist and "You might also like", at the foot of an album. */
@Composable
internal fun MoreByArtist(credit: String, current: String, onClick: (ShelfItem) -> Unit, onHold: ((ShelfItem) -> Unit)?) {
    val artist = credit.substringBefore(",").substringBefore("&").substringBefore("\u2022").trim()
    if (artist.isEmpty()) return
    val albums by produceState(emptyList<ShelfItem>(), artist) {
        value = find("$artist album", SearchFilter.ALBUMS, BrowseType.ALBUM)
            .filter { it.browseId != current && it.subtitle.contains(artist, ignoreCase = true) }.take(10)
    }
    val lists by produceState(emptyList<ShelfItem>(), artist) {
        value = find("$artist mix", SearchFilter.PLAYLISTS, BrowseType.PLAYLIST).take(10)
    }
    Column(Modifier.fillMaxWidth()) {
        CardRow("More by $artist", albums, onClick, onHold)
        CardRow("You might also like", lists, onClick, onHold)
    }
}

@Composable
private fun CardRow(title: String, items: List<ShelfItem>, onClick: (ShelfItem) -> Unit, onHold: ((ShelfItem) -> Unit)?) {
    if (items.isEmpty()) return
    val ink = MaterialTheme.colorScheme.onBackground
    Spacer(Modifier.height(24.dp))
    Text(
        title, color = ink, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
    )
    ShelfRow(PaddingValues(horizontal = 16.dp), Arrangement.spacedBy(14.dp)) {
        items(items.size) { i ->
            val item = items[i]
            val width = fittedWidth(150.dp)
            Column(Modifier.width(width).longPressMenuClickable(onClick = { onClick(item) }, onLongClick = { onHold?.invoke(item) })) {
                AsyncImage(
                    item.thumbnailUrl.artworkAt(544), item.title, contentScale = ContentScale.Crop,
                    modifier = Modifier.width(width).height(width).clipCorner(),
                )
                Text(item.title, color = ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Text(item.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun Modifier.clipCorner(): Modifier = this.then(Modifier.clip(com.music.bitchord.ui.appCorner(8)))
