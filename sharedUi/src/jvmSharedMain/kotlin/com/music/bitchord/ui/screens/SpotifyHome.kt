package com.music.bitchord.ui.screens

import com.music.bitchord.ui.components.prismChip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.contextClick
import com.music.bitchord.ui.components.longPressMenuClickable

private val SpotGreen = com.music.bitchord.ui.components.PrismViolet
private val SpotTile = Color(0xFF2A2A2A)
private val SpotChip = Color(0xFF2A2A2A)
private val SpotGrey = Color(0xFFB3B3B3)

/** Spotify's filter chips at the top of Home. */
@Composable
internal fun SpotifyChips() {
    var selected by remember { mutableIntStateOf(0) }
    val names = listOf("All", "Music", "Podcasts")
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp),
    ) {
        items(names.size) { i ->
            val on = selected == i
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .prismChip(on)
                    .clickable { selected = i }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(names[i], color = if (on) Color.White else MaterialTheme.colorScheme.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** The two-column grid of quick picks that opens Spotify's Home. */
@Composable
internal fun SpotifyQuickGrid(
    items: List<ShelfItem>,
    onClick: (ShelfItem) -> Unit,
    onLongPress: ((ShelfItem) -> Unit)?,
) {
    Column(
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.take(8).chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { item ->
                    Row(
                        Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(com.music.bitchord.ui.appCorner(6))
                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
                            .longPressMenuClickable(onClick = { onClick(item) }, onLongClick = onLongPress?.let { lp -> { lp(item) } }, markId = item.videoId)
                            .contextClick(onLongPress?.let { lp -> { lp(item) } }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpotCover(item, Modifier.size(56.dp), RoundedCornerShape(0.dp))
                        Text(
                            item.title,
                            modifier = Modifier.padding(horizontal = 10.dp),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SpotCover(item: ShelfItem, modifier: Modifier, shape: androidx.compose.ui.graphics.Shape) {
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))) {
        if (com.music.bitchord.ui.components.isLikedMusicId(item.browseId)) {
            com.music.bitchord.ui.components.LikedMusicArt(Modifier.fillMaxWidth().aspectRatio(1f))
            return@Box
        }
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
    }
}

/** A shelf the Spotify way: a big bold heading, then square covers with the name and a grey line under. */
@Composable
internal fun SpotifyShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
) {
    val tidal = com.music.bitchord.ui.Customize.appLook.value == 3
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            localizeShelfTitle(shelf.title) + if (tidal) "  \u203A" else "",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (tidal) Color(0xFF00FFFF) else MaterialTheme.colorScheme.onBackground,
            fontSize = if (tidal) 20.sp else 22.sp,
            fontWeight = if (tidal) FontWeight.Bold else FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        com.music.bitchord.ui.components.ShelfRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(shelf.items) { item ->
                val round = item.browseId?.startsWith("UC") == true
                Column(
                    Modifier
                        .width(com.music.bitchord.ui.components.fittedWidth(if (tidal) 130.dp else 150.dp))
                        .longPressMenuClickable(onClick = { onItemClick(item) }, onLongClick = onItemLongPress?.let { lp -> { lp(item) } }, markId = item.videoId)
                        .contextClick(onItemLongPress?.let { lp -> { lp(item) } }),
                ) {
                    SpotCover(item, Modifier.fillMaxWidth(), if (round) CircleShape else RoundedCornerShape(if (tidal) 2.dp else 6.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        item.title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (round) Modifier.fillMaxWidth() else Modifier,
                    )
                    val sub = localizeCardSubtitle(item.subtitle)
                    if (sub.isNotBlank()) {
                        Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
