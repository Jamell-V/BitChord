package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.YearInMusic
import com.music.bitchord.ui.components.PAGE_GUTTER

/** Text that shrinks until nothing is cut off, so it fits whatever size the card is. */
@Composable
internal fun FitText(
    text: String,
    startSize: TextUnit,
    color: Color,
    weight: FontWeight = FontWeight.Bold,
    maxLines: Int = 2,
    modifier: Modifier = Modifier,
) {
    var size by remember(text, startSize) { mutableStateOf(startSize) }
    val family = MaterialTheme.typography.bodyLarge.fontFamily
    Text(
        text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontFamily = family,
        fontWeight = weight,
        lineHeight = size * 1.12f,
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        softWrap = true,
        onTextLayout = { r -> if ((r.hasVisualOverflow || r.didOverflowHeight) && size.value > 9f) size = (size.value * 0.9f).sp },
    )
}

/**
 * A Replay card about one thing: the artist, the song, the album or the genres of
 * the year. It takes its colours from that thing's cover, not from the app theme.
 */
@Composable
internal fun SubjectCard(
    page: Int,
    data: YearInMusic,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    widthFrac: Float,
    height: Dp,
) {
    val glass by Customize.replayGlass.collectAsState()
    val opacity by Customize.glassOpacity.collectAsState()
    val cover = when (page) {
        1 -> data.topArtistCover
        2 -> data.topSongCover
        3 -> data.topAlbumCover
        else -> data.topArtistCover ?: data.topSongCover ?: data.topAlbumCover
    }
    val cols = com.music.bitchord.ui.player.rememberArtworkColors(cover).colors
    val a = cols.getOrElse(0) { Color(0xFF6D4AFF) }
    val b = cols.getOrElse(1) { a }
    val dark = lerp(a, Color.Black, 0.45f)
    val dark2 = lerp(b, Color.Black, 0.30f)
    val label: String
    val title: String
    val sub: String
    when (page) {
        1 -> { label = "ARTIST OF THE YEAR"; title = data.topArtist ?: "Your top artist"; sub = "%,d minutes together".format(data.topArtistMinutes) }
        2 -> { label = "SONG OF THE YEAR"; title = data.topSong ?: "Your top song"; sub = data.topSongArtist ?: "" }
        3 -> { label = "ALBUM OF THE YEAR"; title = data.topAlbum ?: "Your top album"; sub = data.topAlbumArtist ?: "" }
        else -> { label = "YOUR TOP GENRES"; title = data.genres.firstOrNull()?.first ?: "Your sound"; sub = data.genres.drop(1).take(3).joinToString("  ·  ") { "${it.first} ${it.second}%" } }
    }
    val k = (height.value / 430f).coerceIn(0.45f, 1.5f)
    val alpha = if (glass == 1) 0.45f + 0.55f * opacity / 100f else 1f
    Box(
        Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth(widthFrac)
            .height(height)
            .clip(shape)
            .background(Brush.linearGradient(listOf(dark.copy(alpha = alpha), dark2.copy(alpha = alpha))))
            .replayDecor(a, b)
            .glassSheen(glass == 1, opacity)
            .replayShine()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxSize().padding((16f * k.coerceAtLeast(0.7f)).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val art = (height.value * 0.62f).coerceIn(70f, 220f).dp
            if (cover != null && page != 4) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(art).clip(RoundedCornerShape(if (page == 1) 200.dp else 16.dp)),
                )
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                FitText(label, (12f * k.coerceAtLeast(0.8f)).sp, Color.White.copy(alpha = 0.75f), FontWeight.ExtraBold, 1)
                Spacer(Modifier.height(6.dp))
                FitText(title, (30f * k).sp.let { if (it.value < 16f) 16.sp else it }, Color.White, FontWeight.Black, 3, Modifier.fillMaxWidth())
                if (sub.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    FitText(sub, (15f * k).sp.let { if (it.value < 11f) 11.sp else it }, Color.White.copy(alpha = 0.85f), FontWeight.SemiBold, 2, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
