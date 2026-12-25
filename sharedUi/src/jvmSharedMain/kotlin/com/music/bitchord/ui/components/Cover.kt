package com.music.bitchord.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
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
    // What a card opened with is what it keeps; a cover found later is there next time.
    val opened = remember(kind, title, artist, url) { if (wanted) OfficialArt.cached(kind, title, artist) ?: url else url }
    return opened ?: found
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

/**
 * A cover that fills its card edge to edge. YouTube's smaller thumbnails are 4:3 with black bars
 * above and below a wide picture, so those are enlarged until the bars fall outside the card.
 */
@Composable
fun Cover(url: String?, label: String?, modifier: Modifier = Modifier, px: Int = 544) {
    var bars by remember(url) { mutableStateOf(false) }
    Box(modifier.clipToBounds()) {
        AsyncImage(
            url.artworkAt(px), label, contentScale = ContentScale.Crop,
            onSuccess = {
                val image = it.result.image
                bars = isVideoFrame(url) && image.height > 0 && image.width * 3 == image.height * 4
            },
            modifier = Modifier.fillMaxSize().scale(if (bars) 4f / 3f else 1f),
        )
    }
}
