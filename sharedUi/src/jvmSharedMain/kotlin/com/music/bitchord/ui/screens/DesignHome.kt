package com.music.bitchord.ui.screens

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.combinedClickable
import com.music.bitchord.ui.title
import com.music.bitchord.ui.inText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.ActiveDesign
import com.music.bitchord.ui.DesignPalette
import com.music.bitchord.ui.HomeLive
import com.music.bitchord.ui.YearInMusic
import com.music.bitchord.ui.YearPlayerControls
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/* ---------------- Audiomix: the top of Home in one of the 20 design layouts ----------------
 * Built from what the app really knows: the song playing, your year, your top songs and
 * artists, your listening by hour, the lyrics of the song playing and the Did you know facts.
 */

/** Everything the layouts can show. */
class DesignHomeData(
    val year: YearInMusic?,
    val current: Song?,
    val isPlaying: Boolean,
    val player: YearPlayerControls?,
    val picks: List<Song>,
    val onPlayPicks: ((Int) -> Unit)?,
    val onOpenPlayer: (() -> Unit)?,
    val onOpenYear: (() -> Unit)?,
    val onPlaySongs: ((List<Song>, Int) -> Unit)?,
    val onOpenArtist: ((String, String) -> Unit)?,
    val name: String?,
    /** Audiomix: songs you have never played, for the swipeable cards; [onMoreNew] fetches more. */
    val newSongs: List<Song> = emptyList(),
    val onPlayNew: ((Int) -> Unit)? = null,
    val onMoreNew: (() -> Unit)? = null,
    /** Audiomix: gets card [Int]'s song ready ahead of time, so it starts at once when it comes to the front. */
    val onWarmNew: ((Int) -> Unit)? = null,
    /** Audiomix: the release year of each deck song, by video id. */
    val newYears: Map<String, Int> = emptyMap(),
)

private val Serif = FontFamily.Serif

private fun designShape(shape: Int, base: Dp): Shape = when (shape) {
    1 -> CircleShape
    2 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 12, bottomStartPercent = 12)
    3 -> RoundedCornerShape(base * 0.45f)
    4 -> RoundedCornerShape(topStartPercent = 42, topEndPercent = 50, bottomEndPercent = 45, bottomStartPercent = 38)
    5 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 8)
    else -> RoundedCornerShape(base)
}

private fun art(p: DesignPalette, i: Int) = Brush.linearGradient(listOf(p.covers[i % 6].first, p.covers[i % 6].second))

/** A cover: the real artwork where there is one, the palette's soft gradient where there is not. */
@Composable
private fun Cover(url: String?, p: DesignPalette, i: Int, size: Dp, shape: Shape, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(shape).background(art(p, i))) {
        if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

private fun Modifier.card(p: DesignPalette, r: Dp = 26.dp): Modifier {
    val shadowCol = if (p.dark) Color.Black.copy(alpha = 0.35f) else Color(0xFF5A3C23).copy(alpha = 0.10f)
    return this.shadow(14.dp, RoundedCornerShape(r), ambientColor = shadowCol, spotColor = shadowCol).clip(RoundedCornerShape(r)).background(p.card)
}

@Composable
private fun T(text: String, color: Color, size: TextUnit, weight: FontWeight = FontWeight.Normal, serif: Boolean = false, italic: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier, align: TextAlign? = null, spacing: TextUnit = TextUnit.Unspecified) {
    // One-line text shrinks a little until it fits, rather than being cut off.
    var fit by remember(text, size) { androidx.compose.runtime.mutableFloatStateOf(1f) }
    Text(
        text, modifier, color = color, fontSize = size * fit, fontWeight = weight, fontFamily = if (serif) Serif else null,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, maxLines = lines, overflow = TextOverflow.Ellipsis,
        textAlign = align, letterSpacing = spacing, lineHeight = size * fit * 1.25f, softWrap = lines > 1,
        onTextLayout = { r -> if (lines == 1 && r.didOverflowWidth && fit > 0.72f) fit -= 0.06f },
    )
}

@Composable
private fun TOld(text: String, color: Color, size: TextUnit, weight: FontWeight = FontWeight.Normal, serif: Boolean = false, italic: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier, align: TextAlign? = null, spacing: TextUnit = TextUnit.Unspecified) {
    Text(
        text, modifier, color = color, fontSize = size, fontWeight = weight, fontFamily = if (serif) Serif else null,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, maxLines = lines, overflow = TextOverflow.Ellipsis,
        textAlign = align, letterSpacing = spacing, lineHeight = size * 1.25f,
    )
}

private fun minutesText(m: Long) = "%,d".format(m)
private fun greeting(): String = when (LocalTime.now().hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
/** Audiomix: the big words over Tonight's cards follow the clock. */
private fun timeGreeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..20 -> "Good evening"; else -> "Good night"
}
private fun dateLine(): String {
    val d = LocalDate.now()
    return "${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} · ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}"
}

/* ---------------- building blocks ---------------- */

@Composable
private fun HeaderGreet(d: ActiveDesign, data: DesignHomeData, serif: Boolean = false, title: String? = null, sub: String? = null) {
    val p = d.palette
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 66.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(sub ?: dateLine(), p.mute, 13.sp, FontWeight.Medium)
            T(title ?: (greeting() + (data.name?.let { ", ${it.substringBefore(' ')}" } ?: "")), p.fg, 28.sp, if (serif) FontWeight.SemiBold else FontWeight.Bold, serif, lines = 2)
        }
    }
}

@Composable
private fun HeaderCenter(d: ActiveDesign, kicker: String, title: String, italic: Boolean = false) {
    val p = d.palette
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(kicker.uppercase(), p.mute, 11.sp, FontWeight.SemiBold, spacing = 3.sp)
        T(title, p.fg, 32.sp, FontWeight.Medium, serif = true, italic = italic, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun HeaderBar(d: ActiveDesign, title: String, serif: Boolean = false) {
    val p = d.palette
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        T(title, p.fg, 27.sp, FontWeight.Bold, serif, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun HeaderDate(d: ActiveDesign) {
    val p = d.palette
    val day = LocalDate.now()
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
        T("${day.dayOfMonth}", p.fg, 58.sp, FontWeight.Medium, serif = true)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.padding(bottom = 8.dp)) {
            T("${day.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase()} · ${day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase()}", p.mute, 12.sp, FontWeight.SemiBold, spacing = 1.5.sp)
            T(greeting().replace("Good ", "").replaceFirstChar { it.uppercase() } + " listening", p.fg, 17.sp, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HeaderWords(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val today = data.year?.last7?.lastOrNull()?.second ?: 0L
    val top = data.year?.topArtist
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            pushStyle(androidx.compose.ui.text.SpanStyle(color = p.fg, fontWeight = FontWeight.SemiBold)); append("${greeting()}${data.name?.let { ", ${it.substringBefore(' ')}" } ?: ""}. "); pop()
            pushStyle(androidx.compose.ui.text.SpanStyle(color = p.mute))
            append(if (today > 0) "You’ve listened for ${today / 60} h ${today % 60} min today" else "Nothing played yet today")
            if (top != null) { append(", mostly "); pop(); pushStyle(androidx.compose.ui.text.SpanStyle(color = p.accent)); append(top) }
            pop(); append(".")
        },
        fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun Title(d: ActiveDesign, text: String, serif: Boolean = false, caps: Boolean = false) {
    val p = d.palette
    if (caps) T(text.uppercase(), p.mute, 12.sp, FontWeight.SemiBold, spacing = 1.6.sp, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp))
    else T(text, p.fg, 18.sp, if (serif) FontWeight.SemiBold else FontWeight.Bold, serif, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp))
}

@Composable
private fun PlayButton(bg: Color, fg: Color, size: Dp, playing: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.36f)) {
            if (playing) {
                val w = this.size.width * 0.3f
                drawRoundRect(fg, topLeft = Offset(this.size.width * 0.1f, 0f), size = androidx.compose.ui.geometry.Size(w, this.size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 3))
                drawRoundRect(fg, topLeft = Offset(this.size.width * 0.6f, 0f), size = androidx.compose.ui.geometry.Size(w, this.size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 3))
            } else {
                val path = Path().apply { moveTo(this@Canvas.size.width * 0.15f, 0f); lineTo(this@Canvas.size.width, this@Canvas.size.height / 2f); lineTo(this@Canvas.size.width * 0.15f, this@Canvas.size.height); close() }
                drawPath(path, fg)
            }
        }
    }
}

@Composable
private fun SkipButton(color: Color, forward: Boolean, onClick: () -> Unit) {
    Canvas(Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onClick).padding(7.dp)) {
        val w = size.width
        val h = size.height
        val path = Path()
        if (forward) { path.moveTo(0f, 0f); path.lineTo(w * 0.75f, h / 2f); path.lineTo(0f, h); path.close(); drawRect(color, Offset(w * 0.8f, 0f), androidx.compose.ui.geometry.Size(w * 0.18f, h)) }
        else { path.moveTo(w, 0f); path.lineTo(w * 0.25f, h / 2f); path.lineTo(w, h); path.close(); drawRect(color, Offset(w * 0.02f, 0f), androidx.compose.ui.geometry.Size(w * 0.18f, h)) }
        drawPath(path, color)
    }
}

@Composable
private fun Progress(d: ActiveDesign, data: DesignHomeData, track: Color, fill: Color, height: Dp = 4.dp) {
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(data.isPlaying) { while (data.isPlaying) { kotlinx.coroutines.delay(1000); tick++ } }
    val tk = tick
    val f = (data.player?.progress?.invoke() ?: 0f).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(f).height(height).clip(CircleShape).background(fill))
    }
}

@Composable
private fun NowPlayingCard(d: ActiveDesign, data: DesignHomeData, glass: Boolean = false) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull()
    val bg = if (glass) (if (p.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.6f)) else p.card
    Column(
        Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 28.dp).background(bg)
            .clickable { data.onOpenPlayer?.invoke() }.padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(s?.thumbnailUrl, p, 0, 64.dp, designShape(d.shape, 14.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(if (data.current != null) "NOW PLAYING" else "PICK UP HERE", p.mute, 11.sp, FontWeight.SemiBold, spacing = 1.3.sp)
                T(s?.title ?: "Nothing playing yet", p.fg, 18.sp, FontWeight.Bold)
                T(s?.artist ?: "Pick a song to start", p.mute, 13.5.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Progress(d, data, p.fg.copy(alpha = 0.1f), p.accent)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            SkipButton(p.fg, false) { data.player?.onPrevious?.invoke() }
            PlayButton(p.fg, p.page, 52.dp, data.isPlaying) { if (data.player != null) data.player.onPlayPause() else data.onPlayPicks?.invoke(0) }
            SkipButton(p.fg, true) { data.player?.onNext?.invoke() }
        }
    }
}

@Composable
private fun ArtworkCard(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull()
    Box(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().height(300.dp).card(p, 32.dp).background(art(p, 2)).clickable { data.onOpenPlayer?.invoke() }) {
        if (s?.thumbnailUrl != null) AsyncImage(s.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            T(if (data.current != null) "NOW PLAYING" else "FOR YOU", Color.White.copy(alpha = 0.8f), 11.sp, FontWeight.SemiBold, spacing = 1.4.sp)
            T(s?.title ?: "Your evening mix", Color.White, 24.sp, FontWeight.Bold)
            T(s?.artist ?: "", Color.White.copy(alpha = 0.85f), 14.sp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Progress(d, data, Color.White.copy(alpha = 0.35f), Color.White, 3.dp) }
                Spacer(Modifier.width(12.dp))
                PlayButton(Color.White.copy(alpha = 0.92f), Color(0xFF2A2420), 44.dp, data.isPlaying) { if (data.player != null) data.player.onPlayPause() else data.onPlayPicks?.invoke(0) }
            }
        }
    }
}

@Composable
private fun VinylCard(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull()
    Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 28.dp).clickable { data.onOpenPlayer?.invoke() }.padding(end = 18.dp, top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.offset(x = (-36).dp)) { Vinyl(s?.thumbnailUrl, p, 150.dp, data.isPlaying) }
        Column(Modifier.weight(1f).offset(x = (-20).dp)) {
            T("ON THE TURNTABLE", p.mute, 11.sp, FontWeight.SemiBold, spacing = 1.3.sp)
            T(s?.title ?: "Nothing spinning yet", p.fg, 21.sp, FontWeight.SemiBold, serif = true, lines = 2, modifier = Modifier.padding(vertical = 4.dp))
            T(s?.artist ?: "", p.mute, 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SkipButton(p.fg, false) { data.player?.onPrevious?.invoke() }
                PlayButton(p.fg, p.page, 40.dp, data.isPlaying) { if (data.player != null) data.player.onPlayPause() else data.onPlayPicks?.invoke(0) }
                SkipButton(p.fg, true) { data.player?.onNext?.invoke() }
            }
        }
    }
}

@Composable
private fun Vinyl(url: String?, p: DesignPalette, size: Dp, spinning: Boolean) {
    val angle = if (spinning) {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "vinyl")
        t.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.LinearEasing)), label = "spin").value
    } else 0f
    Box(Modifier.size(size).rotate(angle), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color(0xFF1D1A18))
            var r = this.size.minDimension / 2f - 4f
            while (r > this.size.minDimension * 0.2f) { drawCircle(Color(0xFF2C2825), r, style = Stroke(0.8f)); r -= 3.2f }
        }
        Cover(url, p, 3, size * 0.38f, CircleShape)
        Box(Modifier.size(size * 0.05f).clip(CircleShape).background(Color(0xFF1D1A18)))
    }
}

@Composable
private fun RingCard(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull()
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(data.isPlaying) { while (data.isPlaying) { kotlinx.coroutines.delay(1000); tick++ } }
    val tk = tick
    val f = (data.player?.progress?.invoke() ?: 0f).coerceIn(0f, 1f)
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 30.dp).clickable { data.onOpenPlayer?.invoke() }.padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(p.fg.copy(alpha = 0.1f), style = Stroke(4.dp.toPx()), radius = this.size.minDimension / 2f - 4.dp.toPx())
                drawArc(p.accent, -90f, 360f * f, false, topLeft = Offset(4.dp.toPx(), 4.dp.toPx()), size = androidx.compose.ui.geometry.Size(this.size.width - 8.dp.toPx(), this.size.height - 8.dp.toPx()), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
            Cover(s?.thumbnailUrl, p, 4, 142.dp, CircleShape)
        }
        T(s?.title ?: "Nothing playing yet", p.fg, 19.sp, FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, start = 16.dp, end = 16.dp), align = TextAlign.Center)
        T(s?.artist ?: "", p.mute, 13.5.sp)
    }
}

@Composable
private fun MiniContinue(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull() ?: return
    Row(
        Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(22)).background(p.accent.copy(alpha = 0.09f))
            .border(1.dp, p.accent.copy(alpha = 0.16f), com.music.bitchord.ui.appCorner(22)).clickable { data.onOpenPlayer?.invoke() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(s.thumbnailUrl, p, 0, 48.dp, CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            T(s.title, p.fg, 15.sp, FontWeight.Bold)
            T(if (data.current != null) (if (data.isPlaying) "Playing" else "Paused") else s.artist, p.mute, 12.5.sp)
        }
        PlayButton(p.accent, com.music.bitchord.ui.HomeDesigns.onAccent(p.accent), 40.dp, data.isPlaying) { if (data.player != null && data.current != null) data.player.onPlayPause() else data.onPlayPicks?.invoke(0) }
    }
}

@Composable
private fun YearCard(d: ActiveDesign, data: DesignHomeData, variant: Int) {
    val p = d.palette
    val y = data.year ?: return
    val open = Modifier.clickable { data.onOpenYear?.invoke() }
    when (variant % 4) {
        0 -> Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 28.dp).background(art(p, 0)).then(open).padding(18.dp)) {
            T(if (y.periodLabel.isEmpty()) "YOUR YEAR IN MUSIC" else "YOUR ${y.title.uppercase()} IN MUSIC", Color.White.copy(alpha = 0.85f), 11.sp, FontWeight.SemiBold, spacing = 1.4.sp)
            T("${minutesText(y.minutes)} min", Color.White, 34.sp, FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            y.topArtist?.let { T("Mostly $it", Color.White.copy(alpha = 0.85f), 13.sp) }
            Spacer(Modifier.height(14.dp))
            Bars(y.months, Color.White.copy(alpha = 0.55f), 36.dp)
        }
        1 -> Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 26.dp).then(open).padding(18.dp)) {
            T(if (y.periodLabel.isEmpty()) "This year" else y.title, p.mute, 12.sp, FontWeight.SemiBold)
            T("${minutesText(y.minutes)} min", p.fg, 30.sp, FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            LineChart(y.months, p.accent, Modifier.fillMaxWidth().height(64.dp))
        }
        2 -> Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 26.dp).then(open).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val goal = ((y.minutes / 60_000f) * 100).coerceIn(4f, 100f)
            Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(p.fg.copy(alpha = 0.1f), style = Stroke(8.dp.toPx()), radius = this.size.minDimension / 2f - 4.dp.toPx())
                    drawArc(p.accent, -90f, 3.6f * goal, false, topLeft = Offset(4.dp.toPx(), 4.dp.toPx()), size = androidx.compose.ui.geometry.Size(this.size.width - 8.dp.toPx(), this.size.height - 8.dp.toPx()), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                }
                T("${goal.toInt()}%", p.fg, 16.sp, FontWeight.Bold)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                T("Towards 60,000 minutes", p.mute, 12.sp, FontWeight.SemiBold)
                T("${minutesText(y.minutes)} min", p.fg, 24.sp, FontWeight.Bold)
                T("${y.songs} songs · ${y.artists} artists", p.mute, 13.sp)
            }
        }
        else -> Column(Modifier.fillMaxWidth().then(open).padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 4.dp)) {
            T("MINUTES THIS YEAR", p.mute, 12.sp, FontWeight.SemiBold, spacing = 1.6.sp)
            T(minutesText(y.minutes), p.fg, 64.sp, FontWeight.Medium, serif = true)
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(1.dp).background(p.fg.copy(alpha = 0.15f)))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                listOf("${y.songs}" to "songs", "${y.artists}" to "artists", "${y.genreList.size}" to "genres").forEach { (a, b) ->
                    Row(verticalAlignment = Alignment.Bottom) { T(a, p.fg, 17.sp, FontWeight.Bold); T(" $b", p.mute, 13.sp) }
                }
            }
        }
    }
}

@Composable
private fun Bars(values: List<Long>, color: Color, h: Dp) {
    val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Row(Modifier.fillMaxWidth().height(h), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        values.forEach { v -> Box(Modifier.weight(1f).fillMaxHeight((v.toFloat() / max).coerceIn(0.08f, 1f)).clip(com.music.bitchord.ui.appCorner(4)).background(color)) }
    }
}


@Composable
private fun LineChart(values: List<Long>, color: Color, modifier: Modifier) {
    val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val step = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * step, size.height - (v / max) * size.height * 0.85f - 4f) }
        val line = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]; cubicTo((a.x + b.x) / 2, a.y, (a.x + b.x) / 2, b.y, b.x, b.y) } }
        val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)))
        drawPath(line, color, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** The lyric of the song playing: the line being sung now, or a line of the chorus. */
@Composable
private fun LyricQuote(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val lines by HomeLive.lyrics.collectAsState()
    val s = data.current ?: return
    if (lines.isEmpty()) return
    val pick = lines.getOrNull(lines.size / 3)?.second ?: return
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 28.dp).clickable { data.onOpenPlayer?.invoke() }.padding(horizontal = 20.dp, vertical = 22.dp)) {
        T("“", p.accent, 40.sp, FontWeight.Bold, serif = true, modifier = Modifier.height(30.dp))
        T(pick, p.fg, 22.sp, FontWeight.Medium, serif = true, lines = 4, modifier = Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(s.thumbnailUrl, p, 0, 32.dp, CircleShape)
            Spacer(Modifier.width(10.dp))
            Column { T(s.title, p.fg, 12.5.sp, FontWeight.Bold); T(s.artist, p.mute, 12.sp) }
        }
    }
}

@Composable
private fun LiveLyrics(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val lines by HomeLive.lyrics.collectAsState()
    val s = data.current ?: return
    if (lines.isEmpty()) return
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(data.isPlaying) { while (true) { kotlinx.coroutines.delay(500); tick++ } }
    val tk = tick
    val total = lines.last().first + 4000L
    val now = ((data.player?.progress?.invoke() ?: 0f) * total).toLong()
    val at = lines.indexOfLast { it.first <= now }.coerceAtLeast(0)
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 28.dp).background(art(p, 4)).clickable { data.onOpenPlayer?.invoke() }.padding(20.dp)) {
        Row { T("LYRICS", Color.White.copy(alpha = 0.85f), 11.sp, FontWeight.SemiBold, spacing = 1.4.sp, modifier = Modifier.weight(1f)); T(s.title, Color.White.copy(alpha = 0.85f), 11.sp, FontWeight.SemiBold) }
        Spacer(Modifier.height(12.dp))
        lines.getOrNull(at - 1)?.let { T(it.second, Color.White.copy(alpha = 0.45f), 16.sp, FontWeight.Bold, lines = 2) }
        T(lines[at].second, Color.White, 22.sp, FontWeight.ExtraBold, lines = 3, modifier = Modifier.padding(vertical = 4.dp))
        lines.getOrNull(at + 1)?.let { T(it.second, Color.White.copy(alpha = 0.45f), 16.sp, FontWeight.Bold, lines = 2) }
    }
}

@Composable
private fun Fact(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val y = data.year ?: return
    val online by com.music.bitchord.ui.OnlineFacts.facts.collectAsState()
    val facts = remember(y, online) { didYouKnow(y, online) }
    if (facts.isEmpty()) return
    var at by remember { androidx.compose.runtime.mutableIntStateOf(FactCursor.take()) }
    LaunchedEffect(facts.size) { while (true) { kotlinx.coroutines.delay(9000); at = FactCursor.take() } }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().card(p, 24.dp).clickable { at = FactCursor.take() }.padding(horizontal = 18.dp, vertical = 16.dp)) {
        Box(Modifier.clip(CircleShape).background(p.accent.copy(alpha = 0.13f)).padding(horizontal = 15.dp, vertical = 7.dp)) { T("Did you know", p.accent, 13.sp, FontWeight.Bold) }
        T(facts[((at % facts.size) + facts.size) % facts.size], p.fg, 15.sp, FontWeight.Medium, lines = 6, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Shelf(d: ActiveDesign, data: DesignHomeData, size: Dp = 128.dp, vinyl: Boolean = false) {
    val p = d.palette
    val songs = data.picks
    if (songs.isEmpty()) return
    // Sized so a whole number of covers fits the width and snaps to the margin: nothing is cut at the edge.
    com.music.bitchord.ui.components.ShelfRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(songs.take(12)) { i, s ->
            val w = com.music.bitchord.ui.components.fittedWidth(size)
            Column(Modifier.width(w).markable(s) { data.onPlayPicks?.invoke(i) }, horizontalAlignment = if (d.shape == 1 || vinyl) Alignment.CenterHorizontally else Alignment.Start) {
                if (vinyl) Vinyl(s.thumbnailUrl, p, w, false) else Cover(s.thumbnailUrl, p, i, w, designShape(d.shape, 18.dp))
                T(s.title, p.fg, 13.5.sp, FontWeight.SemiBold, modifier = Modifier.padding(top = 9.dp), align = if (d.shape == 1 || vinyl) TextAlign.Center else null)
                T(s.artist, p.mute, 12.sp, align = if (d.shape == 1 || vinyl) TextAlign.Center else null)
            }
        }
    }
}

@Composable
private fun Artists(d: ActiveDesign, data: DesignHomeData, size: Dp = 74.dp, ring: Boolean = false, arch: Boolean = false) {
    val p = d.palette
    val list = data.year?.artistList.orEmpty()
    if (list.isEmpty()) return
    com.music.bitchord.ui.components.ShelfRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(if (arch) 12.dp else 16.dp)) {
        itemsIndexed(list) { i, a ->
            val w = com.music.bitchord.ui.components.fittedWidth(if (arch) 110.dp else size)
            val open = Modifier.clickable { a.browseId?.let { id -> data.onOpenArtist?.invoke(id, a.name) } }
            if (arch) {
                Box(Modifier.width(w).height(w * 1.36f).clip(RoundedCornerShape(topStart = w / 2, topEnd = w / 2, bottomStart = 18.dp, bottomEnd = 18.dp)).background(art(p, i + 1)).then(open)) {
                    if (a.cover != null) AsyncImage(a.cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f))))
                    T(a.name, Color.White, 12.5.sp, FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
                }
            } else Column(Modifier.width(w).then(open), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(w).then(if (ring) Modifier.border(2.5.dp, Brush.sweepGradient(listOf(p.accent, p.covers[1].second, p.accent)), CircleShape).padding(5.dp) else Modifier),
                ) { Cover(a.cover, p, i + 2, if (ring) w - 10.dp else w, if (ring) CircleShape else designShape(if (d.shape == 0) 1 else d.shape, w / 4)) }
                T(if (ring) a.name.substringBefore(' ') else a.name, p.fg, 12.sp, FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp), align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun TopList(d: ActiveDesign, data: DesignHomeData, count: Int = 3, numbered: Boolean = false, offset: Int = 0) {
    val p = d.palette
    val list = data.year?.songList.orEmpty().drop(offset).take(count)
    if (list.isEmpty()) return
    val songs = data.year?.songList.orEmpty().mapNotNull { it.song }
    Column(Modifier.padding(horizontal = 22.dp)) {
        list.forEachIndexed { i, s ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(p.fg.copy(alpha = 0.07f)))
            Row(Modifier.fillMaxWidth().markable(s.song) { if (songs.isNotEmpty()) data.onPlaySongs?.invoke(songs, (i + offset).coerceAtMost(songs.size - 1)) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (numbered) T("${i + 1 + offset}", p.mute, 17.sp, serif = true, modifier = Modifier.width(24.dp))
                Cover(s.cover, p, i + offset, 48.dp, designShape(d.shape, 10.dp))
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) { T(s.title, p.fg, 15.sp, FontWeight.SemiBold); T(s.artist, p.mute, 12.5.sp) }
                T("${s.plays} plays", p.mute, 12.sp)
            }
        }
    }
}

@Composable
private fun QuickGrid(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val list = data.year?.songList.orEmpty().take(4)
    if (list.isEmpty()) return
    val songs = data.year?.songList.orEmpty().mapNotNull { it.song }
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.chunked(2).forEachIndexed { r, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { c, s ->
                    val i = r * 2 + c
                    Row(Modifier.weight(1f).card(p, 16.dp).markable(s.song) { if (songs.isNotEmpty()) data.onPlaySongs?.invoke(songs, i.coerceAtMost(songs.size - 1)) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(s.cover, p, i, 46.dp, com.music.bitchord.ui.appCorner(11))
                        Spacer(Modifier.width(10.dp))
                        Column { T(s.title, p.fg, 13.sp, FontWeight.SemiBold); T(s.artist, p.mute, 11.5.sp) }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Moods(d: ActiveDesign, data: DesignHomeData, tiles: Boolean = false) {
    val p = d.palette
    val g = data.year?.genreList.orEmpty().map { it.first }.ifEmpty { listOf("Slow evening", "Front porch", "Road trip", "Sunday morning") }
    if (tiles) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            g.take(4).chunked(2).forEachIndexed { r, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { c, name ->
                        Box(Modifier.weight(1f).height(86.dp).clip(com.music.bitchord.ui.appCorner(22)).background(art(p, r * 2 + c)).clickable { moodTap(data, name) }.padding(14.dp), contentAlignment = Alignment.BottomStart) {
                            T(name, Color.White, 15.sp, FontWeight.Bold)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        // Wrapped onto as many lines as they need, so no chip is cut at the edge.
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            g.forEachIndexed { i, name ->
                Row(Modifier.card(p, 99.dp).clickable { moodTap(data, name) }.padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(art(p, i)))
                    Spacer(Modifier.width(8.dp))
                    Text(name, color = p.fg, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Hero(d: ActiveDesign, data: DesignHomeData, height: Dp = 230.dp, serif: Boolean = false, kicker: String = "MADE FOR YOU", title: String = "Your mix for today", index: Int = 1) {
    val p = d.palette
    val cover = data.picks.getOrNull(index)?.thumbnailUrl
    Box(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().height(height).card(p, 30.dp).background(art(p, index)).clickable { data.onPlayPicks?.invoke(0) }) {
        if (cover != null) AsyncImage(cover, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xFF1E140C).copy(alpha = 0.55f))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            T(kicker, Color.White.copy(alpha = 0.85f), 11.sp, FontWeight.SemiBold, spacing = 1.4.sp)
            T(title, Color.White, 26.sp, if (serif) FontWeight.SemiBold else FontWeight.Bold, serif, lines = 2)
            T(data.picks.take(3).joinToString(", ") { it.artist }, Color.White.copy(alpha = 0.85f), 13.sp)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(18.dp)) { PlayButton(Color.White.copy(alpha = 0.9f), Color(0xFF2A2420), 46.dp, false) { data.onPlayPicks?.invoke(0) } }
    }
}

/** One place in the fan: where a cover sits, how it leans, how big, and how near. */
private data class FanSlot(val x: Float, val y: Float, val rot: Float, val scale: Float)

private val FAN_SLOTS = listOf(
    FanSlot(0f, 6f, 0f, 1f),       // front
    FanSlot(-80f, 24f, -18f, 0.94f), // back left
    FanSlot(80f, 24f, 16f, 0.94f),   // back right
)

/** Audiomix: the songs Tonight's cards deal from, and how far the deck has turned. */
private fun fanList(data: DesignHomeData) = if (data.newSongs.isNotEmpty()) data.newSongs else data.picks


private fun playFan(data: DesignHomeData, i: Int) {
    val list = fanList(data)
    if (list.isEmpty()) return
    val at = i.takeIf { it in list.indices } ?: return
    if (data.newSongs.isNotEmpty()) data.onPlayNew?.invoke(at) else data.onPlayPicks?.invoke(at)
}

/**
 * Audiomix: three fanned covers of songs you have never played. Swipe either way
 * and the deck shuffles: the front cover glides out to the side and tucks in
 * behind while the left one comes forward — following your finger, then
 * settling on a soft spring. Each cover keeps its own picture as it moves, so
 * nothing blinks. Round and round for ever; more new songs are fetched near
 * the end. Tap the front to play.
 */
@Composable
private fun Fan(d: ActiveDesign, data: DesignHomeData, deck: androidx.compose.runtime.MutableIntState) {
    val p = d.palette
    val fresh = data.newSongs.isNotEmpty()
    val list = fanList(data)
    if (list.isEmpty()) return
    // A new deck starts at its top; more songs added to the end keep your place.
    LaunchedEffect(list.firstOrNull()?.videoId) { deck.intValue = 0 }
    var t by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var dir by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var dragged by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var moving by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val width = with(androidx.compose.ui.platform.LocalDensity.current) { 300.dp.toPx() }
    val at = deck.intValue
    // Never round again: as the deck nears its end, more new songs are fetched.
    LaunchedEffect(at, list.size) {
        if (list.size - at < 8) data.onMoreNew?.invoke()
    }
    val settle = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.86f, stiffness = 140f)
    // The swipe handler outlives this composition; it reads the newest songs through this.
    val latest by androidx.compose.runtime.rememberUpdatedState(data)
    fun finish(target: Float) {
        moving?.cancel()
        moving = scope.launch {
            androidx.compose.animation.core.animate(t, target, animationSpec = settle) { v, _ -> t = v }
            if (target == 1f) {
                deck.intValue = deck.intValue + 1; t = 0f
                // The cover that comes to the front starts playing.
                playFan(latest, deck.intValue)
            }
        }
    }
    Box(
        Modifier.fillMaxWidth().height(230.dp).pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { moving?.cancel(); dragged = t * width * dir },
                onDragEnd = { finish(if (t > 0.22f && deck.intValue + 1 < fanList(latest).size) 1f else 0f) },
                onDragCancel = { finish(0f) },
            ) { change, dx ->
                change.consume()
                dragged += dx
                if (dragged != 0f) dir = if (dragged > 0) 1f else -1f
                t = (kotlin.math.abs(dragged) / width).coerceIn(0f, 0.95f)
            }
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        val wave = kotlin.math.sin(Math.PI * t).toFloat()
        listOf(2, 1, 0).forEach { k ->
            val s = list.getOrNull(at + k)
            androidx.compose.runtime.key(s?.videoId, at + k) {
                val from = FAN_SLOTS[k]
                val to = FAN_SLOTS[(k + 2) % 3]
                fun mix(a: Float, b: Float) = a + (b - a) * t
                val z = when (k) { 0 -> 3f - 3f * t; 1 -> 1f + 2f * t; else -> 2f - t }
                Box(
                    Modifier
                        .zIndex(z)
                        .graphicsLayer {
                            translationX = (mix(from.x, to.x) + if (k == 0) dir * wave * 150f else 0f).dp.toPx()
                            translationY = (mix(from.y, to.y) - if (k == 0) wave * 14f else 0f).dp.toPx()
                            rotationZ = mix(from.rot, to.rot) + if (k == 0) dir * 10f * wave else 0f
                            val sc = mix(from.scale, to.scale) - if (k == 0) 0.06f * wave else 0f
                            scaleX = sc; scaleY = sc
                        }
                        .clickable { if (k == 0) playFan(data, at) else if (at + 1 < list.size) { dir = if (k == 1) -1f else 1f; finish(1f) } },
                ) {
                    if (s != null) Cover(s.thumbnailUrl, p, k, 150.dp, designShape(d.shape, 20.dp), Modifier.card(p, 20.dp))
                    else Box(Modifier.size(150.dp).card(p, 20.dp), contentAlignment = Alignment.Center) { T("Finding more…", p.mute, 12.sp) }
                }
            }
        }
        val top = list.getOrNull(at + if (t > 0.5f) 1 else 0) ?: list[at.coerceAtMost(list.lastIndex)]
        androidx.compose.animation.Crossfade(top, Modifier.align(Alignment.BottomCenter).zIndex(4f), label = "fanTitle") { song ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(song.title, p.fg, 17.sp, FontWeight.Bold, lines = 1)
                T(if (fresh) "${song.artist}  · ${data.newYears[song.videoId]?.let { "$it release" } ?: "new to you"} · swipe" else "${song.artist}  · swipe to shuffle", p.mute, 13.sp, lines = 1)
            }
        }
    }
}

/** Audiomix: Up next under Tonight's cards — the next songs waiting in the deck, not yet on the cards, changing as you shuffle. */
@Composable
private fun FanUpNext(d: ActiveDesign, data: DesignHomeData, deck: androidx.compose.runtime.MutableIntState) {
    val p = d.palette
    val list = fanList(data)
    if (list.isEmpty()) return
    val at = deck.intValue
    Column(Modifier.padding(horizontal = 22.dp)) {
        (3..4).forEach { n ->
            val s = list.getOrNull(at + n) ?: return@forEach
            if (n > 3) Box(Modifier.fillMaxWidth().height(1.dp).background(p.fg.copy(alpha = 0.07f)))
            androidx.compose.animation.AnimatedContent(
                targetState = s,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(380)) +
                        androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(380)) { it / 3 }) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(220))
                },
                label = "upNext$n",
            ) { song ->
                Row(Modifier.fillMaxWidth().markable(song) { playFan(data, at + n) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(song.thumbnailUrl, p, n, 48.dp, designShape(d.shape, 10.dp))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) { T(song.title, p.fg, 15.sp, FontWeight.SemiBold, lines = 1); T(song.artist, p.mute, 12.5.sp, lines = 1) }
                    if (data.newSongs.isNotEmpty()) T(data.newYears[song.videoId]?.toString() ?: "new", p.mute, 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Stats(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val y = data.year ?: return
    val today = y.last7.lastOrNull()?.second ?: 0L
    Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        listOf((if (today >= 60) "${today / 60}h ${today % 60}m" else "${today}m") to "today", "${y.songs}" to "songs", "${y.artists}" to "artists").forEach { (a, b) ->
            Column(Modifier.weight(1f).card(p, 20.dp).clickable { data.onOpenYear?.invoke() }.padding(14.dp)) { T(a, p.fg, 20.sp, FontWeight.Bold); T(b, p.mute, 12.sp) }
        }
    }
}

/** Your day: how much you listened in the morning, afternoon and evening, with your top covers. */
@Composable
private fun Timeline(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val y = data.year ?: return
    val h = y.hours
    fun sum(r: IntRange) = r.sumOf { h.getOrNull(it) ?: 0L }
    val parts = listOf(Triple("Morning", sum(5..11), 0), Triple("Afternoon", sum(12..17), 2), Triple("Evening", sum(18..23) + sum(0..4), 4))
    val covers = y.songList.map { it.cover }
    Column(Modifier.padding(horizontal = 22.dp)) {
        parts.forEachIndexed { n, (k, mins, i) ->
            Row(Modifier.clip(com.music.bitchord.ui.appCorner(14)).clickable { data.onOpenYear?.invoke() }.padding(bottom = 16.dp)) {
                Box(Modifier.padding(top = 4.dp).size(12.dp).clip(CircleShape).background(if (n == 2) p.accent else p.page).border(2.dp, p.accent, CircleShape))
                Spacer(Modifier.width(14.dp))
                Column {
                    T(k, p.mute, 12.sp, FontWeight.SemiBold)
                    T("${minutesText(mins)} minutes ${data.year?.inText ?: "this year"}", p.fg, 15.5.sp, FontWeight.Bold, modifier = Modifier.padding(top = 1.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (0..2).forEach { j -> Cover(covers.getOrNull((i + j) % covers.size.coerceAtLeast(1)), p, i + j, 58.dp, designShape(d.shape, 12.dp)) } }
                }
            }
        }
    }
}

@Composable
private fun Bento(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val y = data.year
    val s = data.current ?: data.picks.firstOrNull()
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.height(186.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().clip(com.music.bitchord.ui.appCorner(26)).background(art(p, 0)).clickable { data.onOpenYear?.invoke() }.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                T("THIS YEAR", Color.White.copy(alpha = 0.85f), 11.sp, FontWeight.SemiBold, spacing = 1.2.sp)
                Column { T(minutesText(y?.minutes ?: 0), Color.White, 30.sp, FontWeight.Bold); T("minutes", Color.White.copy(alpha = 0.85f), 12.sp) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).fillMaxWidth().card(p, 24.dp).clickable { data.onOpenPlayer?.invoke() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(s?.thumbnailUrl, p, 1, 50.dp, designShape(d.shape, 12.dp))
                    Spacer(Modifier.width(10.dp))
                    Column { T(s?.title ?: "Nothing yet", p.fg, 13.sp, FontWeight.Bold); T(if (data.isPlaying) "Playing" else "Paused", p.mute, 11.sp) }
                }
                Column(Modifier.weight(1f).fillMaxWidth().card(p, 24.dp).clickable {
                    val top = y?.artistList?.firstOrNull()
                    if (top?.browseId != null) data.onOpenArtist?.invoke(top.browseId, top.name) else data.onOpenYear?.invoke()
                }.padding(13.dp)) {
                    T("Top artist", p.mute, 11.sp); T(y?.topArtist ?: "—", p.fg, 15.sp, FontWeight.Bold); T("${(y?.topArtistMinutes ?: 0)} min", p.accent, 11.sp)
                }
            }
        }
    }
    Fact(d, data)
}

@Composable
private fun ColumnScope.Zen(d: ActiveDesign, data: DesignHomeData) {
    val p = d.palette
    val s = data.current ?: data.picks.firstOrNull()
    Column(Modifier.fillMaxWidth().heightIn(min = 560.dp).padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        T(greeting().uppercase(), p.mute, 12.sp, FontWeight.SemiBold, spacing = 3.4.sp)
        Spacer(Modifier.height(18.dp))
        Box(Modifier.size(220.dp).card(p, 110.dp), contentAlignment = Alignment.Center) {
            Cover(s?.thumbnailUrl, p, 0, 220.dp, CircleShape)
            PlayButton(p.page, p.fg, 72.dp, data.isPlaying) { if (data.current != null && data.player != null) data.player.onPlayPause() else data.onPlayPicks?.invoke(0) }
        }
        T(s?.title ?: "Your mix for today", p.fg, 27.sp, serif = true, modifier = Modifier.padding(top = 18.dp, start = 24.dp, end = 24.dp), align = TextAlign.Center)
        T(s?.artist ?: "", p.mute, 14.sp)
    }
}

/** The top of Home in the design's layout. */
@Composable
fun DesignHomeTop(d: ActiveDesign, data: DesignHomeData) {
    val v = d.design.variant
    Column(Modifier.fillMaxWidth()) {
        when (d.layout) {
            0 -> { HeaderDate(d); YearCard(d, data, 1); LyricQuote(d, data); Title(d, "Picked for today"); Shelf(d, data) }
            1 -> { Head(d, data, v); NowPlayingCard(d, data, glass = true); Title(d, "Jump back in"); Shelf(d, data); Title(d, "Your artists"); Artists(d, data) }
            2 -> { HeaderBar(d, "Listen"); ArtworkCard(d, data); Title(d, "Moods"); Moods(d, data) }
            3 -> { HeaderBar(d, "Audiomix"); Artists(d, data, 70.dp, ring = true); Spacer(Modifier.height(8.dp)); Hero(d, data, serif = true); Title(d, "Quick picks"); QuickGrid(d, data) }
            4 -> { HeaderWords(d, data); Title(d, "Continue", caps = true); TopList(d, data, 3); Title(d, "Also on repeat", caps = true); TopList(d, data, 3, offset = 3) }
            5 -> { HeaderGreet(d, data, serif = true, title = "The listening room"); VinylCard(d, data); Title(d, "Your records", serif = true); Shelf(d, data, 112.dp, vinyl = true); LyricQuote(d, data) }
            6 -> { HeaderCenter(d, if (data.current != null) "Now playing" else greeting(), data.name?.substringBefore(' ') ?: "Tonight"); RingCard(d, data); Title(d, "Your artists"); Artists(d, data) }
            7 -> { YearCard(d, data, 3); Title(d, "Your day", caps = true); Timeline(d, data) }
            8 -> { Head(d, data, v); LiveLyrics(d, data); MiniContinue(d, data); Title(d, "Jump back in"); Shelf(d, data) }
            9 -> { HeaderBar(d, "For ${data.name?.substringBefore(' ') ?: "you"}", serif = true); Title(d, "Your artists"); Artists(d, data, arch = true); Fact(d, data); Title(d, "Quick picks"); Shelf(d, data, 110.dp) }
            10 -> { val deck = remember { androidx.compose.runtime.mutableIntStateOf(0) }; HeaderCenter(d, dateLine(), timeGreeting(), italic = true); androidx.compose.runtime.LaunchedEffect(deck.intValue) { data.onWarmNew?.invoke(deck.intValue) }; Fan(d, data, deck); YearCard(d, data, 2); Title(d, "Up next"); FanUpNext(d, data, deck) }
            11 -> { HeaderGreet(d, data, title = "What’s the mood?"); Moods(d, data, tiles = true); MiniContinue(d, data); Title(d, "Made for you"); Shelf(d, data) }
            12 -> { Head(d, data, v); YearCard(d, data, v); Title(d, "Quick picks"); QuickGrid(d, data); Title(d, "Your artists"); Artists(d, data) }
            13 -> { HeaderGreet(d, data, title = "Hi ${data.name?.substringBefore(' ') ?: "there"}"); Title(d, "Moods"); Moods(d, data); Title(d, "Recently played"); Shelf(d, data, 112.dp) }
            14 -> {
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 6.dp)) {
                    T(greeting() + (data.name?.let { ", ${it.substringBefore(' ')}" } ?: ""), d.palette.mute, 15.sp, serif = true, italic = true)
                    T("Stories behind\nthe songs", d.palette.fg, 36.sp, FontWeight.Medium, serif = true, lines = 2, modifier = Modifier.padding(top = 4.dp))
                }
                Fact(d, data); Title(d, "Your chart", serif = true); TopList(d, data, 4, numbered = true)
            }
            15 -> { HeaderGreet(d, data, sub = "Pick up where you left off"); NowPlayingCard(d, data); Fact(d, data); Title(d, "Jump back in"); Shelf(d, data) }
            16 -> { HeaderDate(d); Stats(d, data); Title(d, "Your day", caps = true); Timeline(d, data) }
            17 -> { Head(d, data, v); Hero(d, data, 290.dp, index = 4); Title(d, "Your artists"); Artists(d, data); Title(d, "On repeat"); TopList(d, data, 3) }
            18 -> Zen(d, data)
            else -> { HeaderBar(d, "Home"); Bento(d, data) }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** A header that changes with the design's variant, so designs sharing a layout still differ. */
@Composable
private fun Head(d: ActiveDesign, data: DesignHomeData, v: Int) {
    when (v % 6) {
        1 -> HeaderCenter(d, greeting(), data.name?.substringBefore(' ') ?: "Welcome")
        2 -> HeaderBar(d, greeting())
        3 -> HeaderDate(d)
        4 -> HeaderGreet(d, data, serif = true)
        5 -> HeaderWords(d, data)
        else -> HeaderGreet(d, data)
    }
}

/* ---------------- the player's controls in a design's style ---------------- */

private val TransportPaths = mapOf(
    "play" to "M8,5.6v12.8a0.8,0.8 0 0 0 1.2,0.7l10.2,-6.4a0.8,0.8 0 0 0 0,-1.4L9.2,4.9A0.8,0.8 0 0 0 8,5.6z",
    "pause" to "M7.8,5h2.4a1.3,1.3 0 0 1 1.3,1.3v11.4a1.3,1.3 0 0 1 -1.3,1.3H7.8a1.3,1.3 0 0 1 -1.3,-1.3V6.3A1.3,1.3 0 0 1 7.8,5zM13.8,5h2.4a1.3,1.3 0 0 1 1.3,1.3v11.4a1.3,1.3 0 0 1 -1.3,1.3h-2.4a1.3,1.3 0 0 1 -1.3,-1.3V6.3A1.3,1.3 0 0 1 13.8,5z",
    "next" to "M5,6.4v11.2a0.8,0.8 0 0 0 1.2,0.7l8.4,-5.6a0.8,0.8 0 0 0 0,-1.4L6.2,5.7A0.8,0.8 0 0 0 5,6.4zM16.6,5.6h1.2a1.1,1.1 0 0 1 1.1,1.1v10.6a1.1,1.1 0 0 1 -1.1,1.1h-1.2a1.1,1.1 0 0 1 -1.1,-1.1V6.7a1.1,1.1 0 0 1 1.1,-1.1z",
    "prev" to "M19,6.4v11.2a0.8,0.8 0 0 1 -1.2,0.7l-8.4,-5.6a0.8,0.8 0 0 1 0,-1.4l8.4,-5.6A0.8,0.8 0 0 1 19,6.4zM6.2,5.6h1.2a1.1,1.1 0 0 1 1.1,1.1v10.6a1.1,1.1 0 0 1 -1.1,1.1H6.2a1.1,1.1 0 0 1 -1.1,-1.1V6.7a1.1,1.1 0 0 1 1.1,-1.1z",
)
private val transportCache = HashMap<String, androidx.compose.ui.graphics.vector.ImageVector>()
private fun transportVector(k: String) = transportCache.getOrPut(k) {
    androidx.compose.ui.graphics.vector.ImageVector.Builder(name = k, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(androidx.compose.ui.graphics.vector.addPathNodes(TransportPaths.getValue(k)), fill = androidx.compose.ui.graphics.SolidColor(Color.Black))
        .build()
}

/** Previous, play/pause and next, drawn in the chosen design's style over the player. */
@Composable
fun DesignTransport(
    d: ActiveDesign,
    isPlaying: Boolean,
    isLoading: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val p = d.palette
    // How the middle button is dressed follows the design's icon set.
    val style = (d.icons + d.design.no) % 4
    val glyphs = d.icons % 4
    fun tv(k: String): androidx.compose.ui.graphics.vector.ImageVector = when (glyphs) {
        1 -> com.music.bitchord.ui.DesignIcons.transport(k, 1)
        2 -> com.music.bitchord.ui.DesignIcons.transport(k, 2)
        3 -> com.music.bitchord.ui.DesignIcons.transport(k, 3)
        else -> transportVector(k)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(
            tv("prev"), null, tint = Color.White.copy(alpha = if (previousEnabled) 1f else 0.4f),
            modifier = Modifier.size(52.dp).clip(CircleShape).clickable(enabled = previousEnabled, onClick = onPrevious).padding(10.dp),
        )
        val (bg, fg, shape) = when (style) {
            0 -> Triple(Color.White, Color(0xFF1E1A16), CircleShape)
            1 -> Triple(Color.White.copy(alpha = 0.18f), Color.White, CircleShape)
            2 -> Triple(p.accent, com.music.bitchord.ui.HomeDesigns.onAccent(p.accent), com.music.bitchord.ui.appCorner(26))
            else -> Triple(Color.Transparent, Color.White, CircleShape)
        }
        Box(
            Modifier.size(76.dp).clip(shape).background(bg)
                .then(if (style == 1) Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), shape) else Modifier)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(color = fg, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
            } else {
                androidx.compose.material3.Icon(tv(if (isPlaying) "pause" else "play"), null, tint = fg, modifier = Modifier.size(if (style == 3) 56.dp else 36.dp))
            }
        }
        androidx.compose.material3.Icon(
            tv("next"), null, tint = Color.White.copy(alpha = if (nextEnabled) 1f else 0.4f),
            modifier = Modifier.size(52.dp).clip(CircleShape).clickable(enabled = nextEnabled, onClick = onNext).padding(10.dp),
        )
    }
}

/**
 * Audiomix: tap plays; hold marks [song] (with "Hold anything to edit it" on), and while
 * songs are marked a tap marks or unmarks. A marked song shows a tick.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Modifier.markable(song: com.music.bitchord.data.model.Song?, onClick: () -> Unit): Modifier {
    val holdOn by com.music.bitchord.ui.Customize.holdToEdit.collectAsState()
    val marked by com.music.bitchord.ui.components.SongMarks.songs.collectAsState()
    if (song == null || holdOn != 1) return clickable(onClick = onClick)
    val on = marked.any { it.videoId == song.videoId }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    return combinedClickable(
        onClick = { if (marked.isNotEmpty()) com.music.bitchord.ui.components.SongMarks.toggle(song) else onClick() },
        onLongClick = {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            com.music.bitchord.ui.components.SongMarks.toggle(song)
        },
    ).drawWithContent {
        drawContent()
        if (on) {
            val r = 12.dp.toPx()
            val c = Offset(size.width - r - 6.dp.toPx(), r + 6.dp.toPx())
            drawCircle(Color.White, r + 2.dp.toPx(), c)
            drawCircle(Color(0xFF2E7CF6), r, c)
            val tick = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x - r * 0.45f, c.y); lineTo(c.x - r * 0.1f, c.y + r * 0.38f); lineTo(c.x + r * 0.5f, c.y - r * 0.35f)
            }
            drawPath(tick, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}


/** Audiomix: a mood or genre chip opens that artist when it is one, otherwise your year. */
private fun moodTap(data: DesignHomeData, name: String) {
    val a = data.year?.artistList?.firstOrNull { it.name == name }
    if (a?.browseId != null) data.onOpenArtist?.invoke(a.browseId, a.name) else data.onOpenYear?.invoke()
}
