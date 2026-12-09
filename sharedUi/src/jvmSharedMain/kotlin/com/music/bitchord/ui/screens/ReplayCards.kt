package com.music.bitchord.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.YearInMusic
import com.music.bitchord.ui.components.PAGE_GUTTER
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** How many designs there are, numbered from 0. They are card styles 10 and up. */
internal const val REPLAY_DESIGN_COUNT = 20

/** What each design is called in Settings → Themes. */
val ReplayDesignNames = listOf(
    "Soft glass", "Artist portrait", "Wave glass", "Genre landscape", "Favourite track", "Glass dashboard", "Weekly chart",
    "Top artist", "Vinyl edition", "Listening mood", "Album spotlight", "Liquid orb", "Artist ranking", "Floating tiles",
    "Genre breakdown", "Neon ring", "Artist minutes", "Night owl", "Favourite song", "Achievement",
)

private val GLOWS = listOf(
    Color(0xFFD6A6C0), Color(0xFF6D5144), Color(0xFF4D6BF0), Color(0xFFF0728F), Color(0xFF704E45),
    Color(0xFF6679A5), Color(0xFF26223E), Color(0xFF9B65CA), Color(0xFFB24BBA), Color(0xFFD68D6E),
    Color(0xFFB8BDD8), Color(0xFF7193BD), Color(0xFF4E3281), Color(0xFFD8C3D8), Color(0xFF31234E),
    Color(0xFFA26A54), Color(0xFFC5D1E5), Color(0xFFC77E90), Color(0xFFE8A9C4), Color(0xFF7046A0),
)

private val DarkInk = Color(0xFF171522)

/** Time, size and the cover's own colours, handed to every design. [pal] is null when dynamic colour is off. */
private class Fx(
    val t: () -> Float,
    val pulse: () -> Float,
    val enter: () -> Float,
    val u: Float,
    val pal: List<Color>?,
) {
    fun sp(v: Float) = (v * u).sp
    fun dp(v: Float) = (v * u).dp

    /** The card's background: the design's own three colours, or the same shape taken from the cover. */
    fun bg(light: Boolean, a: Color, b: Color, c: Color = a, vertical: Boolean = false): Brush {
        val p = pal
        val cols = if (p == null || p.isEmpty()) {
            listOf(a, b, c)
        } else {
            val t1 = p[0]
            val t2 = p.getOrElse(1) { p[0] }
            if (light) {
                listOf(lerp(t1, Color.White, 0.80f), lerp(t2, Color.White, 0.70f), lerp(t1, Color.White, 0.86f))
            } else {
                listOf(lerp(t1, Color.Black, 0.55f), lerp(t2, Color.Black, 0.38f), lerp(t1, Color.Black, 0.70f))
            }
        }
        return if (vertical) Brush.verticalGradient(cols) else Brush.linearGradient(cols)
    }
}

private fun mood(d: YearInMusic): String {
    val g = d.genres.firstOrNull()?.first?.lowercase().orEmpty()
    return if (listOf("rock", "hip", "rap", "dance", "electro", "pop", "metal", "punk").any { g.contains(it) }) "Energetic" else "Relaxing"
}

private fun minutesText(d: YearInMusic) = "%,d".format(d.minutes)
private fun artistName(d: YearInMusic) = d.topArtist ?: "Your top artist"
private fun heroPicture(d: YearInMusic) = d.topArtistCover ?: d.topSongCover ?: d.topAlbumCover

/** Which picture a design takes its colours from. */
private fun paletteSource(design: Int, d: YearInMusic): String? = when (design) {
    4, 18 -> d.topSongCover ?: heroPicture(d)
    10 -> d.topAlbumCover ?: heroPicture(d)
    else -> heroPicture(d)
}

/**
 * One of the twenty Replay card designs, sized like the widget: [widthFrac] of the page, [height] tall.
 * Pictures come from the listener's own top artist, song and album; with dynamic colour on, the
 * colours follow the picture too.
 */
@Composable
internal fun ReplayDesignCard(
    design: Int,
    data: YearInMusic,
    onClick: () -> Unit,
    shape: Shape,
    widthFrac: Float,
    height: Dp,
) {
    val tr = rememberInfiniteTransition(label = "replay-card")
    val t = tr.animateFloat(0f, 1f, infiniteRepeatable<Float>(tween(6000, easing = LinearEasing)), label = "t")
    val pulse = tr.animateFloat(0f, 1f, infiniteRepeatable<Float>(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    val enter = remember { Animatable(0f) }
    LaunchedEffect(design) {
        enter.snapTo(0f)
        enter.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
    }
    val dynamic by com.music.bitchord.ui.Customize.replayDynamic.collectAsState()
    val source = paletteSource(design, data)
    val colours = com.music.bitchord.ui.player.rememberArtworkColors(source).colors
    val pal = if (dynamic == 1 && source != null && colours.isNotEmpty()) colours else null
    val glow = (pal?.firstOrNull()) ?: GLOWS[design.coerceIn(0, GLOWS.size - 1)]
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(
            Modifier
                .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
                .fillMaxWidth(widthFrac)
                .height(height)
                .shadow(18.dp, shape, ambientColor = glow.copy(alpha = 0.40f), spotColor = glow.copy(alpha = 0.55f))
                .clip(shape)
                .clickable(onClick = onClick),
        ) {
            val u = (maxWidth.value / 300f).coerceIn(0.8f, 1.7f)
            val fx = Fx({ t.value }, { pulse.value }, { enter.value }, u, pal)
            when (design) {
                0 -> SoftGlass(data, fx)
                1 -> ArtistPortrait(data, fx)
                2 -> WaveGlass(data, fx)
                3 -> GenreLandscape(data, fx)
                4 -> FavouriteTrack(data, fx)
                5 -> GlassDashboard(data, fx)
                6 -> WeeklyChart(data, fx)
                7 -> TopArtist(data, fx)
                8 -> VinylEdition(data, fx)
                9 -> ListeningMood(data, fx)
                10 -> AlbumSpotlight(data, fx)
                11 -> LiquidOrb(data, fx)
                12 -> ArtistRanking(data, fx)
                13 -> FloatingTiles(data, fx)
                14 -> GenreBreakdown(data, fx)
                15 -> NeonRing(data, fx)
                16 -> ArtistMinutes(data, fx)
                17 -> NightOwl(data, fx)
                18 -> FavouriteSong(data, fx)
                else -> Achievement(data, fx)
            }
            GlassFinish(shape)
        }
    }
}

/** The liquid-glass finish laid over every design: a bright upper-left sheen, a soft highlight, a glassy rim. */
@Composable
private fun GlassFinish(shape: Shape) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.20f), Color.Transparent, Color.Black.copy(alpha = 0.12f)),
                Offset(0f, 0f), Offset(size.width, size.height),
            ),
        )
        val c = Offset(size.width * 1.02f, -size.height * 0.05f)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.26f), Color.Transparent), c, size.width * 0.5f),
            size.width * 0.5f, c,
        )
    }
    Box(
        Modifier.fillMaxSize().border(
            1.4.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.55f))),
            shape,
        ),
    )
}

// ───────────────────────────── shared pieces ─────────────────────────────

@Composable
private fun Txt(
    text: String,
    size: Float,
    fx: Fx,
    color: Color,
    weight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    lines: Int = 1,
    spacing: Float = 0f,
) {
    Text(
        text,
        modifier = modifier,
        fontSize = fx.sp(size),
        lineHeight = fx.sp(size * 1.1f),
        letterSpacing = fx.sp(spacing),
        fontWeight = weight,
        color = color,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
    )
}

@Composable
private fun Picture(url: String?, modifier: Modifier) {
    if (url != null) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(
            modifier.background(Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x55000000)))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxWidth(0.5f).aspectRatio(1f)) }
    }
}

/** A picture in a glass-edged frame, as the sheet's cover and portrait blocks. */
@Composable
private fun Framed(url: String?, fx: Fx, w: Float, h: Float, shape: Shape) {
    Box(
        Modifier
            .size(fx.dp(w), fx.dp(h))
            .shadow(fx.dp(8f), shape)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape),
    ) { Picture(url, Modifier.fillMaxSize()) }
}

private fun portraitShape(fx: Fx) = RoundedCornerShape(
    topStart = fx.dp(60f), topEnd = fx.dp(60f), bottomEnd = fx.dp(24f), bottomStart = fx.dp(24f),
)

/** Every design: the background, the "REPLAY" line, then the card's own content. */
@Composable
private fun Frame(
    d: YearInMusic,
    fx: Fx,
    bg: Brush,
    ink: Color,
    back: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(bg)) {
        back()
        Column(Modifier.fillMaxSize().padding(fx.dp(21f))) {
            Txt("REPLAY ${d.year}", 12f, fx, ink.copy(alpha = 0.9f), FontWeight.ExtraBold, spacing = 0.6f)
            content()
        }
    }
}

private fun sub(ink: Color, dark: Boolean) = if (dark) Color.White.copy(alpha = 0.78f) else ink.copy(alpha = 0.7f)

/** Bars that rise and fall, forever: the sheet's thin wave rows. */
@Composable
private fun Wave(fx: Fx, color: Color, modifier: Modifier, heights: List<Float>) {
    Canvas(modifier) {
        val n = heights.size
        val slot = size.width / n
        val w = slot * 0.57f
        val tt = fx.t() * 2f * PI.toFloat()
        for (i in 0 until n) {
            val v = 0.7f + 0.3f * sin(tt * 2f + i * 0.9f)
            val h = max(size.height * heights[i] * v * fx.enter(), w)
            drawRoundRect(color, Offset(i * slot + (slot - w) / 2f, (size.height - h) / 2f), Size(w, h), CornerRadius(w / 2f))
        }
    }
}

private val WaveA = listOf(0.5f, 0.82f, 0.59f, 1f, 0.7f, 0.41f, 0.88f, 0.56f, 0.8f, 0.38f, 0.68f, 0.94f, 0.53f, 0.76f)
private val WaveB = listOf(0.32f, 0.57f, 0.86f, 0.43f, 0.71f, 1f, 0.46f, 0.79f, 0.57f, 0.93f, 0.39f, 0.68f)
private val WaveC = listOf(0.3f, 0.55f, 0.8f, 0.44f, 1f, 0.63f, 0.89f, 0.4f, 0.74f, 0.52f)

/** Mountains and a sun, moon or stars drawn over [sky]: the sheet's landscape cards. */
@Composable
private fun Scene(kind: Int, fx: Fx, sky: Brush, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(sky)
        if (kind == 2) {
            for (i in 0 until 36) {
                val x = ((i * 53) % 100) / 100f * w
                val y = ((i * 37) % 62) / 100f * h
                val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(fx.t() * 2f * PI.toFloat() * 2f + i))
                drawCircle(Color.White.copy(alpha = tw), 1.5f + (i % 3), Offset(x, y))
            }
        } else {
            val sun = Offset(w * 0.7f, h * (0.52f - 0.02f * fx.pulse()))
            drawCircle(Color.White.copy(alpha = 0.18f), h * 0.26f, sun)
            drawCircle(Color.White.copy(alpha = 0.55f), h * 0.15f, sun)
        }
        fun ridge(base: Float, amp: Float, phase: Float, color: Color) {
            val p = Path()
            p.moveTo(0f, h)
            val n = 28
            for (i in 0..n) {
                val x = w * i / n
                val y = h * base - amp * h * (0.5f + 0.5f * sin(i * 0.62f + phase)) - amp * h * 0.4f * sin(i * 1.7f + phase * 2f).coerceAtLeast(0f)
                p.lineTo(x, y)
            }
            p.lineTo(w, h)
            p.close()
            drawPath(p, color)
        }
        ridge(0.74f, 0.13f, 0f, Color(0xFF34314E).copy(alpha = 0.85f))
        ridge(0.84f, 0.10f, 2f, Color(0xFF272B45).copy(alpha = 0.92f))
        ridge(0.94f, 0.06f, 4f, Color(0xFF1B1D36))
    }
}

/** The pale ring with a coloured arc, and a number in its middle. */
@Composable
private fun NumberRing(fx: Fx, size: Float, fill: Color, arc: Brush, frac: Float, number: String, label: String, numberColor: Color, labelColor: Color) {
    Box(Modifier.size(fx.dp(size)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = this.size.minDimension * 0.085f
            val a = Size(this.size.width - sw, this.size.height - sw)
            drawCircle(fill)
            drawArc(Color.White.copy(alpha = 0.28f), 0f, 360f, false, Offset(sw / 2f, sw / 2f), a, style = Stroke(sw))
            drawArc(arc, -90f, 360f * frac * fx.enter(), false, Offset(sw / 2f, sw / 2f), a, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(number, 27f, fx, numberColor, FontWeight.Black)
            Txt(label, 10f, fx, labelColor, FontWeight.Bold, spacing = 0.4f)
        }
    }
}

// ───────────────────────────── the twenty designs ─────────────────────────────

@Composable
private fun SoftGlass(d: YearInMusic, fx: Fx) {
    val ink = DarkInk
    Frame(d, fx, fx.bg(true, Color(0xFFF4DCE4), Color(0xFFD6E5F1), Color(0xFFF6C7D7)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberRing(
                fx, 108f, (fx.pal?.firstOrNull()?.let { lerp(it, Color.White, 0.9f) } ?: Color(0xFFF8E9EF)),
                Brush.linearGradient(listOf(fx.pal?.firstOrNull() ?: Color(0xFFFF739D), fx.pal?.getOrNull(1) ?: Color(0xFFFF739D))),
                0.27f, minutesText(d), "MIN", ink, Color(0xFF555365),
            )
            Spacer(Modifier.width(fx.dp(14f)))
            Column {
                Txt("Minutes listened", 21f, fx, ink, FontWeight.Black, lines = 2)
                Txt("Most played: ${artistName(d)}", 13f, fx, Color(0xFF555365), FontWeight.SemiBold, lines = 2)
            }
        }
        Spacer(Modifier.weight(1f))
        Txt("YOUR YEAR IN MUSIC", 10f, fx, ink.copy(alpha = 0.5f), FontWeight.ExtraBold, spacing = 1.2f)
    }
}

@Composable
private fun ArtistPortrait(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(
        d, fx, fx.bg(false, Color(0xFF17171D), Color(0xFF6D5144), Color(0xFF141925)), ink,
        back = {
            Box(Modifier.align(Alignment.TopEnd).padding(top = fx.dp(48f), end = fx.dp(18f))) {
                Framed(heroPicture(d), fx, 118f, 145f, portraitShape(fx))
            }
        },
    ) {
        Spacer(Modifier.weight(1f))
        Txt(artistName(d), 25f, fx, ink, FontWeight.Black, lines = 2, modifier = Modifier.fillMaxWidth(0.62f))
        Txt("Your most played artist", 13f, fx, sub(ink, true), FontWeight.SemiBold)
    }
}

@Composable
private fun WaveGlass(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF203E72), Color(0xFF799BD0), Color(0xFF372B68)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Txt(minutesText(d), 54f, fx, ink, FontWeight.Black)
            Spacer(Modifier.width(fx.dp(6f)))
            Txt("minutes", 19f, fx, ink, FontWeight.Bold, modifier = Modifier.padding(bottom = fx.dp(8f)))
        }
        Txt("of music, memories and moments", 13f, fx, sub(ink, true), FontWeight.SemiBold)
        Spacer(Modifier.height(fx.dp(24f)))
        Wave(fx, Color(0xFFD8D0FF).copy(alpha = 0.9f), Modifier.fillMaxWidth().height(fx.dp(34f)), WaveA)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun GenreLandscape(d: YearInMusic, fx: Fx) {
    val ink = Color(0xFF21162C)
    val sky = fx.bg(false, Color(0xFFF5B5C5), Color(0xFFF4C8B6), Color(0xFF79568C), vertical = true)
    Frame(d, fx, fx.bg(false, Color(0xFFF5B5C5), Color(0xFFF4C8B6), Color(0xFF79568C)), ink, back = { Scene(0, fx, sky, Modifier.fillMaxSize()) }) {
        Spacer(Modifier.weight(0.7f))
        Txt("Your top genre", 13f, fx, Color.White.copy(alpha = 0.9f), FontWeight.SemiBold)
        Txt(d.genres.firstOrNull()?.first ?: "Discovering", 38f, fx, Color.White, FontWeight.Black)
        Txt("The soundtrack to your year", 13f, fx, Color.White.copy(alpha = 0.85f), FontWeight.SemiBold)
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun FavouriteTrack(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF171C2C), Color(0xFF704E45), Color(0xFF151A2A)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Framed(d.topSongCover, fx, 88f, 88f, RoundedCornerShape(fx.dp(19f)))
            Spacer(Modifier.width(fx.dp(14f)))
            Column {
                Txt("MOST PLAYED SONG", 12f, fx, sub(ink, true), FontWeight.SemiBold, spacing = 0.5f)
                Txt(d.topSong ?: "Your top song", 21f, fx, ink, FontWeight.Black, lines = 2)
                Txt(d.topSongArtist ?: "", 13f, fx, sub(ink, true), FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        Wave(fx, Color(0xFFD8D0FF).copy(alpha = 0.9f), Modifier.fillMaxWidth(0.6f).height(fx.dp(30f)), WaveB)
    }
}

@Composable
private fun GlassDashboard(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFFB6C8E6), Color(0xFF6679A5), Color(0xFFE0C3D7)), ink) {
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(fx.dp(8f)), modifier = Modifier.fillMaxWidth()) {
            listOf(minutesText(d) to "MINUTES", "%,d".format(d.songs) to "SONGS", "%,d".format(d.artists) to "ARTISTS").forEachIndexed { i, (n, label) ->
                val lift = sin(fx.t() * 2f * PI.toFloat() + i * 1.2f)
                val sh = RoundedCornerShape(fx.dp(19f))
                Column(
                    Modifier
                        .weight(1f)
                        .graphicsLayer { translationY = -lift * 4f }
                        .clip(sh)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), sh)
                        .padding(vertical = fx.dp(14f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Txt(n, 24f, fx, ink, FontWeight.Black)
                    Txt(label, 10f, fx, Color.White.copy(alpha = 0.72f), FontWeight.SemiBold, spacing = 0.4f)
                }
            }
        }
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun WeeklyChart(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF111325), Color(0xFF26223E)), ink) {
        Spacer(Modifier.height(fx.dp(23f)))
        Txt("Your listening trend", 21f, fx, ink, FontWeight.Black)
        val top = (d.weekdays.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        Row(Modifier.fillMaxWidth().weight(1f).padding(vertical = fx.dp(10f)), horizontalArrangement = Arrangement.spacedBy(fx.dp(5f)), verticalAlignment = Alignment.Bottom) {
            d.weekdays.forEach { m ->
                val v = (m / top).coerceIn(0.12f, 1f)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(v * fx.enter())
                        .clip(RoundedCornerShape(topStart = fx.dp(7f), topEnd = fx.dp(7f), bottomStart = fx.dp(2f), bottomEnd = fx.dp(2f)))
                        .background(Brush.verticalGradient(listOf(Color(0xFFF6D5FF), Color(0xFF9D75FF)))),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { Txt(it, 11f, fx, sub(ink, true), FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun TopArtist(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF452B83), Color(0xFF9B65CA), Color(0xFF30214D)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Icon(Icons.Rounded.Star, null, tint = Color(0xFFF4D38B), modifier = Modifier.size(fx.dp(26f)))
                Txt("TOP ARTIST", 12f, fx, sub(ink, true), FontWeight.SemiBold, spacing = 0.5f)
                Txt(artistName(d), 25f, fx, ink, FontWeight.Black, lines = 2)
            }
            Spacer(Modifier.width(fx.dp(10f)))
            Framed(heroPicture(d), fx, 112f, 125f, portraitShape(fx))
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun VinylEdition(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(
        d, fx, fx.bg(false, Color(0xFF381A71), Color(0xFFB24BBA), Color(0xFFFFB16D)), ink,
        back = {
            Canvas(Modifier.align(Alignment.BottomEnd).padding(end = fx.dp(14f), bottom = fx.dp(18f)).size(fx.dp(125f))) {
                val r = size.minDimension / 2f
                val c = center
                rotate(fx.t() * 360f, c) {
                    drawCircle(Color(0xFF171717), r, c)
                    var k = 6f
                    while (k < r) {
                        drawCircle(Color(0xFF292929), k, c, style = Stroke(3f))
                        k += 7f
                    }
                    drawCircle(Color(0xFF222222), r * 0.32f, c)
                    drawCircle(Brush.linearGradient(listOf(Color(0xFFFFBD5B), Color(0xFFA64C27))), r * 0.26f, c)
                    drawArc(Color.White.copy(alpha = 0.14f), -30f, 40f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
                }
            }
        },
    ) {
        Spacer(Modifier.weight(1f))
        Txt(minutesText(d), 58f, fx, ink, FontWeight.Black)
        Txt("minutes listened", 21f, fx, ink, FontWeight.Black)
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun ListeningMood(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    val sky = fx.bg(false, Color(0xFFE6A99B), Color(0xFFD68D6E), Color(0xFF344254), vertical = true)
    Frame(d, fx, fx.bg(false, Color(0xFFE6A99B), Color(0xFFD68D6E), Color(0xFF344254), vertical = true), ink, back = { Scene(1, fx, sky, Modifier.fillMaxSize()) }) {
        Spacer(Modifier.weight(0.8f))
        Txt("YOUR TOP MOOD", 12f, fx, Color.White.copy(alpha = 0.9f), FontWeight.SemiBold, spacing = 0.5f)
        Txt(mood(d), 39f, fx, ink, FontWeight.Black)
        Txt("Easygoing songs for slow moments", 13f, fx, Color.White.copy(alpha = 0.88f), FontWeight.SemiBold)
        Spacer(Modifier.weight(1.4f))
    }
}

@Composable
private fun AlbumSpotlight(d: YearInMusic, fx: Fx) {
    val ink = Color(0xFF171827)
    Frame(d, fx, fx.bg(true, Color(0xFFF3F0F8), Color(0xFFD4D7E8)), ink) {
        Spacer(Modifier.weight(1f))
        Txt("Most played album", 21f, fx, ink, FontWeight.Black)
        Spacer(Modifier.height(fx.dp(14f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Framed(d.topAlbumCover ?: d.topSongCover, fx, 88f, 88f, RoundedCornerShape(fx.dp(19f)))
            Spacer(Modifier.width(fx.dp(14f)))
            Column {
                Txt(d.topAlbum ?: "Your top album", 21f, fx, ink, FontWeight.Black, lines = 2)
                Txt(d.topAlbumArtist ?: artistName(d), 13f, fx, Color(0xFF55586A), FontWeight.SemiBold)
                Txt("Your repeat album", 13f, fx, Color(0xFF55586A), FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun LiquidOrb(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF7193BD), Color(0xFFD2BDE9), Color(0xFF232C55)), ink) {
        Spacer(Modifier.weight(0.6f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(fx.dp(150f))
                    .graphicsLayer { translationY = -6f * sin(fx.t() * 2f * PI.toFloat()) },
            ) {
                val r = size.minDimension / 2f
                drawCircle(Color(0xFFA38AFF).copy(alpha = 0.30f), r * 1.25f, center)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White, Color.White.copy(alpha = 0.28f), Color(0xFF9383FF).copy(alpha = 0.35f), Color.White.copy(alpha = 0.04f)),
                        Offset(size.width * 0.3f, size.height * 0.25f), size.width * 0.95f,
                    ),
                    r, center,
                )
                drawCircle(Color.White.copy(alpha = 0.40f), r, center, style = Stroke(2.5f))
            }
        }
        Spacer(Modifier.weight(0.5f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(minutesText(d), 54f, fx, ink, FontWeight.Black)
            Txt("minutes of music", 13f, fx, sub(ink, true), FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ArtistRanking(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF26164C), Color(0xFF4E3281), Color(0xFF17192E)), ink) {
        Spacer(Modifier.height(fx.dp(22f)))
        Txt("Your top 3 artists", 21f, fx, ink, FontWeight.Black)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val list = d.topArtists.ifEmpty { listOf(com.music.bitchord.ui.YearArtist(artistName(d), heroPicture(d))) }
            list.forEachIndexed { i, a ->
                val bob = sin(fx.t() * 2f * PI.toFloat() + i * 1.4f)
                Column(Modifier.weight(1f).graphicsLayer { translationY = -bob * 5f }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Framed(a.cover, fx, 64f, 64f, CircleShape)
                    Txt("#${i + 1}", 12f, fx, ink, FontWeight.ExtraBold, Modifier.padding(top = fx.dp(4f)))
                    Txt(a.name.substringBefore(' '), 12f, fx, sub(ink, true), FontWeight.SemiBold, align = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.weight(1.2f))
    }
}

@Composable
private fun FloatingTiles(d: YearInMusic, fx: Fx) {
    val ink = Color(0xFF272239)
    Frame(d, fx, fx.bg(true, Color(0xFFF7DED4), Color(0xFFD8C3D8), Color(0xFFF7E9DC)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("%,d".format(d.songs), 54f, fx, ink, FontWeight.Black)
                Txt("songs played", 21f, fx, ink, FontWeight.Black)
            }
            Icon(
                Icons.Rounded.MusicNote, null, tint = (fx.pal?.firstOrNull() ?: Color(0xFF7664A9)).copy(alpha = 0.55f),
                modifier = Modifier.size(fx.dp(70f)).graphicsLayer { translationY = -5f * sin(fx.t() * 2f * PI.toFloat()) },
            )
        }
        Spacer(Modifier.weight(1f))
        Txt("A year full of discoveries", 13f, fx, Color(0xFF665B72), FontWeight.SemiBold)
    }
}

@Composable
private fun GenreBreakdown(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF121629), Color(0xFF31234E)), ink) {
        Spacer(Modifier.height(fx.dp(22f)))
        Txt("Top genres", 21f, fx, ink, FontWeight.Black)
        Spacer(Modifier.weight(1f))
        val rows = d.genres.ifEmpty { listOf("Your music" to 100) }
        rows.forEach { (name, pct) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt(name, 13f, fx, ink, FontWeight.Medium)
                Txt("$pct%", 13f, fx, ink, FontWeight.Bold)
            }
            Box(Modifier.fillMaxWidth().padding(top = fx.dp(5f), bottom = fx.dp(10f)).height(fx.dp(6f)).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f) * fx.enter()).fillMaxHeight().clip(CircleShape).background(Color(0xFFE9C5FF)))
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun NeonRing(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF252139), Color(0xFFA26A54), Color(0xFF171B2C)), ink) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(fx.dp(150f)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = size.minDimension * 0.085f
                    rotate(fx.t() * 360f) {
                        drawCircle(
                            Brush.sweepGradient(listOf(Color(0xFF6BD5FF), Color(0xFFC28AFF), Color(0xFFFF8DC5), Color(0xFF6BD5FF))),
                            size.minDimension / 2f - sw / 2f, style = Stroke(sw),
                        )
                    }
                    drawCircle(Color(0xE0121422), size.minDimension / 2f - sw)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(minutesText(d), 27f, fx, ink, FontWeight.Black)
                    Txt("MINUTES", 10f, fx, Color(0xFFC6C4D2), FontWeight.Bold, spacing = 0.4f)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Txt("Your sound, measured in moments", 13f, fx, sub(ink, true), FontWeight.SemiBold, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ArtistMinutes(d: YearInMusic, fx: Fx) {
    val ink = Color(0xFF1B1B2B)
    Frame(d, fx, fx.bg(true, Color(0xFFF0E9F2), Color(0xFFC5D1E5)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Framed(heroPicture(d), fx, 100f, 120f, RoundedCornerShape(fx.dp(19f)))
            Spacer(Modifier.width(fx.dp(14f)))
            Column {
                Txt("YOU LISTENED TO", 12f, fx, Color(0xFF55566A), FontWeight.SemiBold, spacing = 0.5f)
                Txt(artistName(d), 21f, fx, ink, FontWeight.Black, lines = 2)
                Txt("for", 13f, fx, Color(0xFF55566A), FontWeight.SemiBold)
                Txt("%,d min".format(if (d.topArtistMinutes > 0) d.topArtistMinutes else d.minutes), 27f, fx, ink, FontWeight.Black)
            }
        }
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun NightOwl(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    val sky = fx.bg(false, Color(0xFF12172E), Color(0xFF29264C), Color(0xFFC77E90), vertical = true)
    Frame(d, fx, fx.bg(false, Color(0xFF12172E), Color(0xFF29264C), Color(0xFFC77E90), vertical = true), ink, back = { Scene(2, fx, sky, Modifier.fillMaxSize()) }) {
        Spacer(Modifier.weight(0.8f))
        Canvas(Modifier.size(fx.dp(34f))) {
            val r = size.minDimension / 2f
            drawCircle(Color(0xFFF4D38B), r, center)
            drawCircle(Color(0xFF29264C), r * 0.85f, Offset(center.x + r * 0.45f, center.y - r * 0.2f))
        }
        Txt("Most listened at night", 22f, fx, ink, FontWeight.Black, Modifier.padding(top = fx.dp(8f)))
        Txt("${d.nightPercent}%", 54f, fx, ink, FontWeight.Black, Modifier.padding(top = fx.dp(10f)))
        Txt("of your listening happened after 8 PM", 13f, fx, sub(ink, true), FontWeight.SemiBold)
        Spacer(Modifier.weight(1.3f))
    }
}

@Composable
private fun FavouriteSong(d: YearInMusic, fx: Fx) {
    val ink = Color(0xFF272033)
    Frame(d, fx, fx.bg(true, Color(0xFFFFF1F4), Color(0xFFE8D9ED), Color(0xFFFFD4DD)), ink) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Framed(d.topSongCover, fx, 88f, 88f, RoundedCornerShape(fx.dp(19f)))
            Spacer(Modifier.width(fx.dp(14f)))
            Column {
                Txt("YOUR TOP SONG", 12f, fx, Color(0xFF61576D), FontWeight.SemiBold, spacing = 0.5f)
                Txt(d.topSong ?: "Your top song", 21f, fx, ink, FontWeight.Black, lines = 2)
                Txt(d.topSongArtist ?: "", 13f, fx, Color(0xFF61576D), FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        Wave(fx, Color(0xFFF18BA8), Modifier.fillMaxWidth(0.45f).height(fx.dp(30f)), WaveC)
    }
}

@Composable
private fun Achievement(d: YearInMusic, fx: Fx) {
    val ink = Color.White
    Frame(d, fx, fx.bg(false, Color(0xFF27164C), Color(0xFF7046A0), Color(0xFF17172D)), ink) {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Rounded.EmojiEvents, null, tint = Color(0xFFF4D38B),
                modifier = Modifier.size(fx.dp(50f)).graphicsLayer { val s = 1f + 0.08f * fx.pulse(); scaleX = s; scaleY = s },
            )
            Txt("Top Listener", 25f, fx, ink, FontWeight.Black, Modifier.padding(top = fx.dp(6f)))
            Txt("You listened for", 13f, fx, sub(ink, true), FontWeight.SemiBold, Modifier.padding(top = fx.dp(9f)))
            Txt(minutesText(d), 54f, fx, ink, FontWeight.Black, Modifier.padding(top = fx.dp(4f)))
            Txt("minutes this year", 13f, fx, sub(ink, true), FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
    }
}
