package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.OfficialArt
import com.music.bitchord.data.model.artworkAt

private fun isVideoFrame(url: String?) = url != null && "ytimg.com" in url

/**
 * The published cover to show: [url] itself when it is already a cover, and for a video
 * frame, a podcast or an audiobook the cover found for [title] (else [url]).
 */
@Composable
fun officialArt(url: String?, title: String, artist: String = "", kind: String = "song"): String? {
    val wanted = kind != "song" || url == null || isVideoFrame(url)
    val found by produceState(if (wanted) OfficialArt.cached(kind, title, artist) else null, kind, title, artist, wanted) {
        value = if (wanted) OfficialArt.find(kind, title, artist) else null
    }
    return found ?: url
}

/**
 * [officialArt] for a card as it is labelled: a subtitle of "Podcast • show" or
 * "Audiobook • reader" says what to look for.
 */
@Composable
fun cardArt(url: String?, title: String, subtitle: String): String? {
    val said = subtitle.substringBefore(" \u2022 ")
    val who = subtitle.substringAfter(" \u2022 ", "")
    return when {
        said == "Audiobook" -> officialArt(url, title, "", "audiobook")
        // An episode wears its show's cover.
        said == "Podcast" -> officialArt(url, who.ifEmpty { title }, "", "podcast")
        // "Song \u2022 artist" names its artist second.
        else -> officialArt(url, title, if (said == "Song" || said == "Video" || said == "Episode") who else subtitle)
    }
}

/** A cover shown whole: nothing of it is cropped, and a wide picture rests on a soft copy of itself. */
@Composable
fun Cover(url: String?, label: String?, modifier: Modifier = Modifier, px: Int = 544) {
    val sized = url.artworkAt(px)
    Box(modifier) {
        if (isVideoFrame(url)) {
            AsyncImage(sized, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(18.dp).alpha(0.45f))
        }
        AsyncImage(sized, label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    }
}
