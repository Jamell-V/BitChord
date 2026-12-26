package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.border
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import com.music.bitchord.ui.home.Freshness
import com.music.bitchord.data.stats.ListeningStats
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.aspectRatio
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.Cover
import com.music.bitchord.ui.components.LikedCover
import com.music.bitchord.ui.components.officialArt
import com.music.bitchord.ui.components.isLikedMusicId
import com.music.bitchord.ui.theme.ArtworkPalette

/**
 * Audiomix: a playlist, album or Liked Songs page's top as Spotify draws it, on Prism's page:
 * the cover's colour washing down into the page, the cover in the middle, the name and its
 * lines on the left, then the row of small buttons with Shuffle and the big green Play.
 */
@Composable
internal fun SpotifyReleaseHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    songs: List<Song>,
    credit: String,
    meta: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    saved: Boolean?,
    onToggleLibrary: (() -> Unit)?,
    onDownloadAll: (() -> Unit)?,
    search: (@Composable (Modifier) -> Unit)? = null,
) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onBackground
    val page0 = MaterialTheme.colorScheme.background
    val wash = lerp(palette.accent, page0, 0.45f)
    val liked = isLikedMusicId(page.browseId)
    // Liked Songs and Downloaded wear one of their own most played songs' covers.
    val own = page.isCollectionPage()
    val hero = if (own) rememberCollectionCover(page, songs) else null
    Column(
        Modifier.fillMaxWidth()
            // Home's background on the usual look; elsewhere the cover's colour thins into the page.
            .then(if (com.music.bitchord.ui.Customize.appLook.value == 4) Modifier else Modifier.background(
                Brush.verticalGradient(
                    0f to wash, 0.2f to lerp(wash, page0, 0.2f), 0.4f to lerp(wash, page0, 0.48f),
                    0.6f to lerp(wash, page0, 0.74f), 0.8f to lerp(wash, page0, 0.92f).copy(alpha = 0.35f), 1f to page0.copy(alpha = 0f),
                ),
            )),
    ) {
        val kind = when {
            page.subtitle.startsWith("Podcast") -> "podcast"
            page.subtitle.startsWith("Audiobook") -> "audiobook"
            else -> "song"
        }
        val top = if (own) hero else officialArt(page.thumbnailUrl, page.title, "", kind)
        if (top != null) CollectionHero(top) else Spacer(Modifier.windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()).padding(top = 56.dp))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(if (liked) "Liked Songs" else page.title, color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 28.sp)
            if (credit.isNotBlank()) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text(credit.take(1).uppercase(), color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(credit, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (meta.isNotBlank()) {
                Text(meta, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp), maxLines = 2)
            }
            // The small buttons on the left, Shuffle and Play on the right.
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (saved != null && onToggleLibrary != null) {
                    Icon(
                        if (saved) com.music.bitchord.ui.icons.PrismGlyphs.CheckCircle else com.music.bitchord.ui.components.ThickIcons.AddCircle, if (saved) "Saved" else "Save",
                        tint = if (saved) MaterialTheme.colorScheme.primary else ink.copy(alpha = 0.75f),
                        modifier = Modifier.padding(end = 8.dp).size(48.dp).clip(CircleShape).border(1.5.dp, ink.copy(alpha = 0.35f), CircleShape).clickable(onClick = onToggleLibrary).padding(11.dp),
                    )
                }
                if (onDownloadAll != null) {
                    val active by com.music.bitchord.download.Downloads.active.collectAsStateWithLifecycle()
                    val kept by com.music.bitchord.download.Downloads.saved.collectAsStateWithLifecycle()
                    val done = songs.isNotEmpty() && songs.all { it.videoId in kept }
                    val busy = !done && songs.any { active[it.videoId] is com.music.bitchord.download.DownloadState.Running || active[it.videoId] is com.music.bitchord.download.DownloadState.Queued }
                    val fraction = if (!busy) null else songs.sumOf {
                        (if (it.videoId in kept) 1f else (active[it.videoId] as? com.music.bitchord.download.DownloadState.Running)?.fraction ?: 0f).toDouble()
                    }.toFloat() / songs.size
                    com.music.bitchord.ui.components.DownloadMark(done, fraction, ink.copy(alpha = 0.75f), 48.dp, "Download", Modifier.padding(end = 8.dp)) {
                        if (busy) songs.filter { it.videoId !in kept }.forEach { com.music.bitchord.download.Downloads.cancel(it.videoId) }
                        else if (!done) onDownloadAll()
                    }
                }
                // A list made on this phone has no address to share.
                if (!page.browseId.startsWith("local:")) Icon(
                    com.music.bitchord.ui.icons.PrismGlyphs.Share, "Share", tint = ink.copy(alpha = 0.75f),
                    modifier = Modifier.size(48.dp).clip(CircleShape).border(1.5.dp, ink.copy(alpha = 0.35f), CircleShape).clickable {
                        val id = page.browseId.removePrefix("VL")
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${page.title}\nhttps://music.youtube.com/playlist?list=$id")
                                },
                                page.title,
                            ),
                        )
                    }.padding(12.dp),
                )
                if (search != null && own) search(Modifier.weight(1f).padding(horizontal = 10.dp))
                else Spacer(Modifier.weight(1f))
                Icon(com.music.bitchord.ui.icons.BitChordIcons.Shuffle, "Shuffle", tint = ink.copy(alpha = 0.75f), modifier = Modifier.size(48.dp).clip(CircleShape).border(1.5.dp, ink.copy(alpha = 0.35f), CircleShape).clickable(onClick = onShuffle).padding(12.dp))
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(width = 68.dp, height = 56.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary).clickable(enabled = songs.isNotEmpty(), onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp)) }
            }
            if (search != null && !own) search(Modifier.fillMaxWidth().padding(bottom = 12.dp))
        }
    }
}

/** The last cover each collection page wore, so the next visit wears another. */
private val worn = HashMap<String, String>()

@Composable
private fun rememberCollectionCover(page: DetailPage, songs: List<Song>): String? {
    var art by remember(page.browseId) { mutableStateOf<String?>(null) }
    LaunchedEffect(page.browseId, songs, Freshness.round) {
        val played = ListeningStats.mostPlayed()
        val rank = played.withIndex().associate { (i, track) -> track.id to i }
        // This page's songs, the most played first; an empty list borrows from all that was played.
        val mine = songs.filter { it.thumbnailUrl != null }.sortedBy { rank[it.videoId] ?: Int.MAX_VALUE }
            .mapNotNull { it.thumbnailUrl }.distinct().take(12)
        val choices = mine.ifEmpty { played.mapNotNull { it.art }.distinct().take(12) }
        if (art == null || art !in choices) {
            val next = choices.filter { it != worn[page.browseId] }.randomOrNull() ?: choices.firstOrNull()
            if (next != null) worn[page.browseId] = next
            art = next
            if (next != null && isLikedMusicId(page.browseId)) LikedCover.url = next
        }
    }
    return art
}

/**
 * The cover across the whole top, up behind the status bar, melting into the page at its
 * foot. It is laid out shorter than it draws, so the name and the songs ride up into the fade.
 */
@Composable
private fun CollectionHero(url: String) {
    MeltingCover(
        url,
        Modifier.fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (placeable.height - 72.dp.roundToPx()).coerceAtLeast(0)
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            .aspectRatio(1f),
    )
}

/** A picture whose lower half blurs and dissolves into the page behind it, with no edge. */
@Composable
internal fun MeltingCover(url: String?, modifier: Modifier, description: String? = null) {
    Box(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black,
                        0.5f to Color.Black,
                        0.64f to Color.Black.copy(alpha = 0.82f),
                        0.76f to Color.Black.copy(alpha = 0.5f),
                        0.88f to Color.Black.copy(alpha = 0.18f),
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        AsyncImage(url.artworkAt(1080), description, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        // A blur rising from the foot to half way up the picture.
        AsyncImage(
            url.artworkAt(1080), null, contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0.45f to Color.Transparent, 0.62f to Color.Black.copy(alpha = 0.7f), 0.76f to Color.Black),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .blur(28.dp, BlurredEdgeTreatment.Rectangle),
        )
    }
}
