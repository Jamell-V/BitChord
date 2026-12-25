package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.MoodGenre

/** Names of the Explore card looks, in the order Settings lists them. */
val ExploreStyleNames = listOf("Tall posters", "Neon night", "Aurora glass", "Soft pastel", "Outline and dot", "Story rings", "Neon photo", "Soft tile", "Arch window", "Colour wash", "Quiet line", "Polaroid", "Split card", "Cover photo", "Photo title")

private val Ink = Color(0xFF15100E)

private fun emojiFor(title: String): String {
    val t = title.lowercase()
    return when {
        "chill" in t -> "☕"
        "christmas" in t -> "🎄"
        "commute" in t -> "🚌"
        "energ" in t -> "⚡"
        "feel" in t -> "☀️"
        "focus" in t -> "🎧"
        "gaming" in t -> "🎮"
        "hanukkah" in t -> "🕎"
        "party" in t -> "🎉"
        "romance" in t -> "💕"
        "sad" in t -> "🌧️"
        "sleep" in t -> "🌙"
        "workout" in t -> "💪"
        "african" in t -> "🌍"
        else -> "🎵"
    }
}

/** How many cards go across for [style]. */
fun exploreColumnsFor(style: Int, base: Int): Int = if (style == 0 || style == 5) maxOf(3, base) else if (style == 10) 1 else base

@Composable
private fun Cover(url: String?, modifier: Modifier = Modifier) {
    if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}

/** One Explore card in [style]. The caller makes it clickable. */
@Composable
fun ExploreCard(item: MoodGenre, style: Int, modifier: Modifier = Modifier) {
    val liquid by com.music.bitchord.ui.Customize.liquidAll.collectAsState()
    // Liquid glass: a bright edge and a soft sheen across every card.
    val glassy = if (liquid == 1 && style != 5) {
        Modifier.clip(com.music.bitchord.ui.appCorner(26)).drawWithContent {
            drawContent()
            drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent, Color.White.copy(alpha = 0.10f))))
        }.border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.5f))), com.music.bitchord.ui.appCorner(26))
    } else Modifier
    ExploreCardBody(item, style, modifier.then(glassy))
}

@Composable
private fun ExploreCardBody(item: MoodGenre, style: Int, modifier: Modifier) {
    val a = remember(item.stripeColor, item.title) { item.stripeColor?.let { Color(it.toInt()) } ?: fallbackMoodColor(item.title) }
    val b = remember(a) { lerp(a, Color.Black, 0.45f) }
    when (style) {
        1 -> NeonNight(item, a, modifier)
        2 -> AuroraGlass(item, a, modifier)
        3 -> SoftPastel(item, a, modifier)
        4 -> OutlineDot(item, a, modifier)
        5 -> StoryRing(item, a, b, modifier)
        6 -> NeonPhoto(item, a, modifier)
        in 7..12 -> DrawnCard(item, style, a, modifier)
        13 -> CoverPhoto(item, a, modifier)
        14 -> CoverPhotoTitle(item, a, modifier)
        else -> Poster(item, a, b, modifier)
    }
}

@Composable
private fun Poster(item: MoodGenre, a: Color, b: Color, modifier: Modifier) {
    Column(
        modifier.aspectRatio(0.84f).clip(com.music.bitchord.ui.appCorner(26))
            .background(Brush.verticalGradient(listOf(a, b))).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(20)).background(b)) { Cover(item.thumbnailUrl, Modifier.fillMaxSize()) }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.padding(bottom = 4.dp).clip(com.music.bitchord.ui.appCorner(14)).background(Color.White.copy(alpha = 0.25f)).padding(horizontal = 12.dp, vertical = 5.dp)) {
            FitText(item.title, 14.sp, Color.White, FontWeight.Black, 1)
        }
    }
}

@Composable
private fun NeonNight(item: MoodGenre, a: Color, modifier: Modifier) {
    val shape = com.music.bitchord.ui.appCorner(28)
    Box(
        modifier.aspectRatio(1.45f)
            .shadow(10.dp, shape, ambientColor = a, spotColor = a)
            .clip(shape).background(Color(0xFF171722)).border(1.5.dp, a, shape),
    ) {
        Cover(item.thumbnailUrl, Modifier.align(Alignment.TopEnd).padding(14.dp).size(62.dp).clip(CircleShape).border(3.dp, a, CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 12.dp, bottom = 14.dp)) {
            FitText(item.title, 21.sp, Color.White, FontWeight.Black, 1, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AuroraGlass(item: MoodGenre, a: Color, modifier: Modifier) {
    val shape = com.music.bitchord.ui.appCorner(28)
    Box(modifier.aspectRatio(1.4f).clip(shape).background(a)) {
        Cover(item.thumbnailUrl, Modifier.fillMaxSize().blur(14.dp))
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(a.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.25f)))))
        Text("PLAYLISTS", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
        Row(
            Modifier.align(Alignment.BottomCenter).padding(10.dp).fillMaxWidth().height(58.dp)
                .clip(com.music.bitchord.ui.appCorner(22)).background(Color.White.copy(alpha = 0.22f))
                .border(1.dp, Color.White.copy(alpha = 0.5f), com.music.bitchord.ui.appCorner(22)).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(com.music.bitchord.ui.appCorner(13)).border(2.dp, Color.White.copy(alpha = 0.8f), com.music.bitchord.ui.appCorner(13))) { Cover(item.thumbnailUrl, Modifier.fillMaxSize()) }
            Spacer(Modifier.width(10.dp))
            FitText(item.title, 17.sp, Color.White, FontWeight.Black, 1, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SoftPastel(item: MoodGenre, a: Color, modifier: Modifier) {
    Box(modifier.aspectRatio(1.4f).clip(com.music.bitchord.ui.appCorner(28)).background(lerp(a, Color.White, 0.72f))) {
        Cover(item.thumbnailUrl, Modifier.padding(14.dp).size(54.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape))
        Box(Modifier.align(Alignment.TopEnd).padding(14.dp).clip(CircleShape).background(Ink).padding(horizontal = 11.dp, vertical = 5.dp)) {
            Text("▶ Play", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1)
        }
        Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 12.dp, bottom = 14.dp)) {
            FitText(item.title, 21.sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OutlineDot(item: MoodGenre, a: Color, modifier: Modifier) {
    val shape = com.music.bitchord.ui.appCorner(26)
    Box(modifier.aspectRatio(1.7f).clip(shape).background(Color.White).border(3.dp, a, shape)) {
        Box(Modifier.align(Alignment.TopEnd).padding(16.dp).size(18.dp).clip(CircleShape).background(a))
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FitText(item.title, 19.sp, Ink, FontWeight.Black, 1, Modifier.weight(1f))
            Text(emojiFor(item.title), fontSize = 26.sp)
        }
    }
}

@Composable
private fun StoryRing(item: MoodGenre, a: Color, b: Color, modifier: Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // A thin, clean single-colour ring instead of a thick sweep gradient.
        Box(
            Modifier.fillMaxWidth(0.80f).aspectRatio(1f)
                .clip(CircleShape)
                .border(2.5.dp, a, CircleShape)
                .padding(3.5.dp),
        ) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(b)) { Cover(item.thumbnailUrl, Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.height(6.dp))
        FitText(item.title, 14.sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth(0.9f))
    }
}

/** Just the cover photo, with the category name under it. */
@Composable
private fun CoverPhoto(item: MoodGenre, a: Color, modifier: Modifier) {
    val fg = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(com.music.bitchord.ui.appCorner(24)).background(lerp(a, Color.Black, 0.25f))) {
            Cover(item.thumbnailUrl, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(8.dp))
        FitText(item.title, 14.sp, fg, FontWeight.Bold, 1, Modifier.fillMaxWidth())
    }
}

/** The cover photo fills the card, with the category name over the bottom. */
@Composable
private fun CoverPhotoTitle(item: MoodGenre, a: Color, modifier: Modifier) {
    Box(modifier.aspectRatio(1f).clip(com.music.bitchord.ui.appCorner(24)).background(lerp(a, Color.Black, 0.25f))) {
        Cover(item.thumbnailUrl, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))))
        Box(Modifier.align(Alignment.BottomStart).padding(12.dp).fillMaxWidth()) {
            FitText(item.title, 16.sp, Color.White, FontWeight.Black, 2, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun NeonPhoto(item: MoodGenre, a: Color, modifier: Modifier) {
    val shape = com.music.bitchord.ui.appCorner(28)
    Box(
        modifier.aspectRatio(1.5f)
            .shadow(10.dp, shape, ambientColor = a, spotColor = a)
            .clip(shape).background(Color(0xFF222222)).border(3.dp, a, shape),
    ) {
        Cover(item.thumbnailUrl, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 12.dp, bottom = 14.dp)) {
            FitText(item.title, 20.sp, Color.White, FontWeight.Black, 1, Modifier.fillMaxWidth())
        }
    }
}

/** A small sample of [style] for Settings. */
@Composable
fun ExploreStylePreview(style: Int, modifier: Modifier = Modifier) {
    val samples = remember {
        listOf(
            MoodGenre("Chill", "a", null, null, 0xFF8FA9E0),
            MoodGenre("Party", "b", null, null, 0xFFB57AE6),
            MoodGenre("Focus", "c", null, null, 0xFFB5B5B5),
        )
    }
    val cols = if (style == 0 || style == 5) 3 else 2
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        samples.take(cols).forEach { ExploreCard(it, style, Modifier.weight(1f)) }
    }
}


/**
 * Audiomix: the Explore cards made for the Home designs — the design's own soft colours,
 * and a drawn mark for each mood or genre (a cup for Chill, a moon for Sleep…) in place
 * of emoji. Six looks: soft tile, arch window, colour wash, quiet line, polaroid, split.
 */
@Composable
private fun DrawnCard(item: MoodGenre, style: Int, moodColour: Color, modifier: Modifier) {
    val d = com.music.bitchord.ui.HomeDesigns.active()
    val p = d?.palette
    val fg = p?.fg ?: androidx.compose.material3.MaterialTheme.colorScheme.onBackground
    val mute = p?.mute ?: androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val card = p?.card ?: androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val page = p?.page ?: androidx.compose.material3.MaterialTheme.colorScheme.background
    val pair = p?.covers?.get((item.title.hashCode() and 0x7fffffff) % p.covers.size)
    val c1 = pair?.first ?: lerp(moodColour, Color.White, 0.55f)
    val c2 = pair?.second ?: lerp(moodColour, Color.Black, 0.1f)
    val accent = p?.accent ?: moodColour
    val mark = com.music.bitchord.ui.AudiomixGlyphs.glyph(
        com.music.bitchord.ui.AudiomixGlyphs.moodName(item.title),
        com.music.bitchord.ui.AudiomixGlyphs.weightFor(d?.icons ?: 0),
    )
    @Composable
    fun Mark(tint: Color, size: androidx.compose.ui.unit.Dp, mod: Modifier = Modifier) =
        androidx.compose.material3.Icon(mark, null, tint = tint, modifier = mod.size(size))
    val dark = p?.dark == true
    when (style) {
        7 -> Box(modifier.aspectRatio(1.25f).clip(com.music.bitchord.ui.appCorner(24)).background(card).padding(14.dp)) {
            Box(Modifier.size(44.dp).clip(com.music.bitchord.ui.appCorner(15)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) { Mark(accent, 24.dp) }
            Cover(item.thumbnailUrl, Modifier.align(Alignment.TopEnd).size(38.dp).clip(CircleShape))
            FitText(item.title, 18.sp, fg, FontWeight.Bold, 1, Modifier.align(Alignment.BottomStart).fillMaxWidth())
        }
        8 -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(0.9f)
                    .clip(RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 10, bottomStartPercent = 10))
                    .background(Brush.verticalGradient(listOf(c1, c2))),
            ) {
                Cover(item.thumbnailUrl, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, c2.copy(alpha = 0.55f)))))
                Mark(Color.White, 26.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
            }
            Spacer(Modifier.height(8.dp))
            FitText(item.title, 15.sp, fg, FontWeight.Bold, 1, Modifier.fillMaxWidth())
        }
        9 -> Box(modifier.aspectRatio(1.35f).clip(com.music.bitchord.ui.appCorner(26)).background(Brush.linearGradient(listOf(c1, c2))).padding(14.dp)) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) { Mark(lerp(c2, Color.Black, 0.35f), 24.dp) }
            FitText(item.title, 20.sp, if (dark) Color.White else lerp(c2, Color.Black, 0.6f), FontWeight.Bold, 1, Modifier.align(Alignment.BottomStart).fillMaxWidth())
        }
        10 -> Row(
            modifier.fillMaxWidth().height(64.dp).clip(com.music.bitchord.ui.appCorner(20)).background(page)
                .border(1.dp, fg.copy(alpha = 0.1f), com.music.bitchord.ui.appCorner(20)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mark(accent, 26.dp)
            Spacer(Modifier.width(14.dp))
            FitText(item.title, 17.sp, fg, FontWeight.SemiBold, 1, Modifier.weight(1f))
            Cover(item.thumbnailUrl, Modifier.size(40.dp).clip(com.music.bitchord.ui.appCorner(12)))
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.Icon(com.music.bitchord.ui.AudiomixGlyphs.glyph("chevron"), null, tint = mute, modifier = Modifier.size(18.dp))
        }
        11 -> Column(modifier.clip(com.music.bitchord.ui.appCorner(6)).background(if (dark) card else Color.White).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Brush.linearGradient(listOf(c1, c2)))) {
                Cover(item.thumbnailUrl, Modifier.fillMaxSize())
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) { Mark(accent, 17.dp) }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                item.title, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            )
        }
        else -> Row(modifier.aspectRatio(1.7f).clip(com.music.bitchord.ui.appCorner(24))) {
            Box(Modifier.weight(1f).fillMaxHeight().background(c1).padding(12.dp)) {
                Mark(lerp(c2, Color.Black, 0.4f), 26.dp)
                FitText(item.title, 16.sp, lerp(c2, Color.Black, 0.6f), FontWeight.Bold, 2, Modifier.align(Alignment.BottomStart).fillMaxWidth())
            }
            Box(Modifier.weight(1f).fillMaxHeight().background(c2)) { Cover(item.thumbnailUrl, Modifier.fillMaxSize()) }
        }
    }
}
