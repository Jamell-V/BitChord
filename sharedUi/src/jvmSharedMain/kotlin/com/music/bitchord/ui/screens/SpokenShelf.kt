package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.PAGE_GUTTER
import androidx.compose.material3.MaterialTheme

/** Found once per app run, so scrolling Home does not search again. */
private val spokenKept = mutableMapOf<String, List<Song>>()

private val SpokenColours = listOf(0xFF7D1418, 0xFF4A4A4E, 0xFF7A3514, 0xFF1E3A5F, 0xFF2D4A35)

/** Audiobooks or podcast episodes as tall colour cards, one to a row, every title in full. */
@Composable
internal fun SpokenShelf(heading: String, query: String, count: Int, onPlay: (List<Song>, Int) -> Unit) {
    var songs by remember(query) { mutableStateOf(spokenKept[query].orEmpty()) }
    LaunchedEffect(query) {
        if (songs.isEmpty()) {
            val found = com.music.bitchord.data.ContentFilter.results(YtMusicRepository.search(query, SearchFilter.VIDEOS).getOrNull().orEmpty())
                .mapNotNull {
                    when (it) {
                        is SearchResult.Track -> it.song
                        is SearchResult.TopTrack -> it.song
                        else -> null
                    }
                }
                .distinctBy { it.videoId }
            if (found.isNotEmpty()) spokenKept[query] = found
            songs = found
        }
    }
    if (songs.isEmpty()) return
    Column(
        Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(heading, color = MaterialTheme.colorScheme.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        songs.take(count).forEachIndexed { index, song ->
            val shape = com.music.bitchord.ui.appCorner(12)
            Row(
                Modifier.fillMaxWidth()
                    .shadow(6.dp, shape)
                    .clip(shape)
                    .background(Color(SpokenColours[index % SpokenColours.size]))
                    .clickable { onPlay(songs, index) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    song.thumbnailUrl.artworkAt(226), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(80.dp).clip(com.music.bitchord.ui.appCorner(6)),
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(song.title, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(song.artist.ifBlank { null }, song.durationText).joinToString(" \u2022 "),
                        color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 17.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
