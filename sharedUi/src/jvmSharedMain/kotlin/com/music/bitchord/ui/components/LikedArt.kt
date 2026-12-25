package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.artworkAt

/** Audiomix: YouTube's Liked Music playlist ids. */
fun isLikedMusicId(id: String?): Boolean = id == "LM" || id == "VLLM"

/** The cover Liked Songs wears now: that of a liked song played most. */
object LikedCover {
    var url by mutableStateOf<String?>(null)
}

/** Audiomix: the Liked Songs cover, taken from the liked songs themselves. */
@Composable
fun LikedMusicArt(modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer)) {
        LikedCover.url?.let {
            AsyncImage(it.artworkAt(544), null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
    }
}
