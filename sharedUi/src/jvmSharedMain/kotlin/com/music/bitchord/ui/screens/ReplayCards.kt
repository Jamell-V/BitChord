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
import androidx.compose.foundation.layout.Spacer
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
    "Pink ring", "Artist photo", "Blue wave", "Top genre", "Top song", "Glass tiles", "Weekly trend",
    "Top artist", "Vinyl", "Top mood", "Top album", "Glass blob", "Top 3 artists", "Songs played",
    "Genre bars", "Dial", "Listened to", "Night owl", "Song light", "Top listener",
)

private val Ink = Color(0xFF1B1530)

/** Time and size handed to every design: [t] loops 0..1 every six seconds, [enter] grows 0..1 once. */
private class Fx(val t: () -> Float, val pulse: () -> Float, val enter: () -> Float, val u: Float) {
    fun sp(v: Float) = (v * u).sp
    fun dp(v: Float) = (v * u).dp
}

/**
 * One of the twenty Replay card designs, sized like the widget: [widthFrac] of the page, [height] tall.
 * Pictures come from the listener's own top artist, song and album.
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
    val u = (height.value / 260f).coerceIn(0.8f, 1.8f)
    val fx = Fx({ t.value }, { pulse.value }, { enter.value }, u)
    val glow = GLOWS[design.coerceIn(0, GLOWS.size - 1)]
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
                .fillMaxWidth(widthFrac)
                .height(height)
                .shadow(18.dp, shape, ambientColor = glow.copy(alpha = 0.40f), spotColor = glow.copy(alpha = 0.55f))
                .clip(shape)
                .clickable(onClick = onClick),
        ) {
            when (design) {
                0 -> PinkRing(data, fx)
                1 -> ArtistPhoto(data, fx)
                2 -> BlueWave(data, fx)
                3 -> GenreScene(data, fx)
                4 -> TopSong(data, fx)
                5 -> GlassTiles(data, fx)
                6 -> WeeklyTrend(data, fx)
                7 -> TopArtist(data, fx)
                8 -> Vinyl(data, fx)
                9 -> MoodScene(data, fx)
                10 -> TopAlbum(data, fx)
                11 -> GlassBlob(data, fx)
                12 -> TopThree(data, fx)
                13 -> SongsPlayed(data, fx)
                14 -> GenreBars(data, fx)
                15 -> DialRing(data, fx)
                16 -> ListenedTo(data, fx)
                17 -> NightOwl(data, fx)
                18 -> SongLight(data, fx)
                else -> TopListener(data, fx)
            }
            GlassFinish(shape)
        }
    }
}

private val GLOWS = listOf(
    Color(0xFFFF4D8D), Color(0xFF7A4A2A), Color(0xFF4D6BF0), Color(0xFFF0728F), Color(0xFF1C1418),
    Color(0xFF7A6BE0), Color(0xFF3A2D80), Color(0xFF7C4DB0), Color(0xFFFF8A3D), Color(0xFFFF9F7A),
    Color(0xFFB59BF0), Color(0xFF6B8CFF), Color(0xFF5A34A8), Color(0xFFE8A9C4), Color(0xFF2A2468),
    Color(0xFF9A5BD6), Color(0xFFB9A8F0), Color(0xFF3F3484), Color(0xFFFF7FA6), Color(0xFF9A4FD0),
)

/** The liquid-glass finish laid over every design: a bright upper-left sheen, a glassy rim and an inner edge. */
@Composable
private fun GlassFinish(shape: Shape) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.06f), Color.Transparent),
                Offset(0f, 0f), Offset(size.width * 0.65f, size.height),
            ),
        )
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.14f)),
                Offset(size.width * 0.5f, size.height * 0.2f), Offset(size.width, size.height),
            ),
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent), 0f, size.height * 0.22f),
            size = Size(size.width, size.height * 0.22f),
        )
    }
    Box(
        Modifier.fillMaxSize().border(
            1.6.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.75f))),
            shape,
        ),
    )
    Box(Modifier.fillMaxSize().padding(3.dp).border(1.dp, Color.White.copy(alpha = 0.16f), shape))
}

// ───────────────────────────── shared pieces ─────────────────────────────

private fun minutesText(d: YearInMusic) = "%,d".format(d.minutes)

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
) {
    Text(
        text,
        modifier = modifier,
        fontSize = fx.sp(size),
        lineHeight = fx.sp(size * 1.12f),
        fontWeight = weight,
        color = color,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
    )
}

@Composable
private fun Picture(url: String?, modifier: Modifier, tint: List<Color> = listOf(Color(0xFF7C5CFF), Color(0xFFFF5C9A))) {
    if (url != null) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Brush.linearGradient(tint)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

@Composable
private fun PlayDot(fx: Fx, bg: Color = Color.White.copy(alpha = 0.22f), fg: Color = Color.White, size: Float = 38f) {
    Box(
        Modifier.size(fx.dp(size)).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, null, tint = fg, modifier = Modifier.size(fx.dp(size * 0.6f))) }
}

/** Bars that rise and fall to nothing in particular, forever. */
@Composable
private fun Wave(fx: Fx, color: Color, modifier: Modifier, bars: Int = 30, thin: Boolean = false, fade: Boolean = false) {
    Canvas(modifier) {
        val slot = size.width / bars
        val w = slot * (if (thin) 0.34f else 0.52f)
        val tt = fx.t() * 2f * PI.toFloat()
        for (i in 0 until bars) {
            val env = 0.3f + 0.7f * abs(sin(i * 0.55f + 1.3f))
            val v = 0.25f + 0.75f * (0.5f + 0.5f * sin(tt * 2f + i * 0.6f))
            val h = max(size.height * env * v * fx.enter(), w)
            val c = if (fade) color.copy(alpha = color.alpha * (1f - 0.8f * i / bars)) else color
            drawRoundRect(c, Offset(i * slot + (slot - w) / 2f, (size.height - h) / 2f), Size(w, h), CornerRadius(w / 2f))
        }
    }
}

/** A drawn landscape: 0 sunset with mountains, 1 sunrise over hills, 2 night with a moon and stars. */
@Composable
private fun Scene(kind: Int, fx: Fx, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sky = when (kind) {
            0 -> listOf(Color(0xFFFFB38A), Color(0xFFF0728F), Color(0xFF7C4DB0))
            1 -> listOf(Color(0xFFFFE0A8), Color(0xFFFF9F7A), Color(0xFF6A4B8F))
            else -> listOf(Color(0xFF14123F), Color(0xFF3F3484), Color(0xFFD9707F))
        }
        drawRect(Brush.verticalGradient(sky))
        if (kind == 2) {
            for (i in 0 until 36) {
                val x = ((i * 53) % 100) / 100f * w
                val y = ((i * 37) % 62) / 100f * h
                val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(fx.t() * 2f * PI.toFloat() * 2f + i))
                drawCircle(Color.White.copy(alpha = tw), 1.5f + (i % 3), Offset(x, y))
            }
            val c = Offset(w * 0.18f, h * 0.22f)
            drawCircle(Color(0xFFFFE9B5).copy(alpha = 0.18f + 0.1f * fx.pulse()), h * 0.17f, c)
            drawCircle(Color(0xFFFFE9B5), h * 0.095f, c)
            drawCircle(Color(0xFF3B3380), h * 0.08f, Offset(c.x + h * 0.045f, c.y - h * 0.02f))
        } else {
            val sun = Offset(w * 0.7f, h * (0.52f - 0.02f * fx.pulse()))
            drawCircle(Color.White.copy(alpha = 0.18f), h * 0.26f, sun)
            drawCircle(Color.White.copy(alpha = 0.6f), h * 0.15f, sun)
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
        if (kind == 1) {
            ridge(0.80f, 0.07f, 1f, Color(0xFF8B4F7E))
            ridge(0.90f, 0.05f, 3f, Color(0xFF4A2D5C))
        } else {
            ridge(0.74f, 0.13f, 0f, Color(0xFF6A3F9A))
            ridge(0.84f, 0.10f, 2f, Color(0xFF4A2A78))
            ridge(0.94f, 0.06f, 4f, Color(0xFF2E1A55))
        }
    }
}

private fun mood(d: YearInMusic): String {
    val g = d.genres.firstOrNull()?.first?.lowercase().orEmpty()
    return if (listOf("rock", "hip", "rap", "dance", "electro", "pop", "metal", "punk").any { g.contains(it) }) "Energetic" else "Relaxing"
}

private fun artistName(d: YearInMusic) = d.topArtist ?: "Your top artist"
private fun heroPicture(d: YearInMusic) = d.topArtistCover ?: d.topSongCover ?: d.topAlbumCover

// ───────────────────────────── the twenty designs ─────────────────────────────

@Composable
private fun PinkRing(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFFFEEF3), Color(0xFFFBD3E6), Color(0xFFF7B9D6))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Ink.copy(alpha = 0.75f))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(fx.dp(118f)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = size.minDimension * 0.12f
                        val inset = sw / 2f
                        val arc = Size(size.width - sw, size.height - sw)
                        drawArc(Color(0xFFFF4D8D).copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(sw))
                        val frac = 0.2f * fx.enter()
                        drawArc(Color(0xFFFF4D8D), -90f, 360f * frac, false, Offset(inset, inset), arc, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Txt(minutesText(d), 30f, fx, Ink, FontWeight.Black)
                        Txt("min", 14f, fx, Ink.copy(alpha = 0.7f))
                    }
                }
                Spacer(Modifier.width(fx.dp(16f)))
                Column(Modifier.weight(1f)) {
                    Txt("minutes listened", 21f, fx, Ink, FontWeight.ExtraBold)
                    Txt("Most played:", 14f, fx, Ink.copy(alpha = 0.65f))
                    Txt(artistName(d), 18f, fx, Ink, FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun ArtistPhoto(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Color(0xFF2A1A12))) {
        Picture(
            heroPicture(d),
            Modifier.fillMaxSize().graphicsLayer {
                val s = 1.04f + 0.06f * fx.pulse()
                scaleX = s; scaleY = s
            },
            listOf(Color(0xFF7A4A2A), Color(0xFF2A1A12)),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.78f)))))
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White)
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Txt(artistName(d), 34f, fx, Color.White, FontWeight.Black)
                    Txt("Your most played artist", 16f, fx, Color.White.copy(alpha = 0.85f))
                }
                PlayDot(fx, Color.Black.copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun BlueWave(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF223B9A), Color(0xFF5B5BD6), Color(0xFF4DA3F5))))) {
        Canvas(Modifier.fillMaxSize()) {
            val shift = size.width * 0.06f * sin(fx.t() * 2f * PI.toFloat())
            drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.9f, Offset(size.width * 0.95f + shift, size.height * 0.2f))
            drawCircle(Color.White.copy(alpha = 0.07f), size.height * 0.6f, Offset(size.width * 0.75f - shift, size.height * 0.95f))
            for (k in 0..2) {
                val sw = Path()
                sw.moveTo(size.width * (0.55f + 0.05f * k) + shift, 0f)
                sw.cubicTo(
                    size.width * (0.95f + 0.05f * k), size.height * 0.25f,
                    size.width * (0.45f + 0.05f * k) - shift, size.height * 0.6f,
                    size.width * (0.9f + 0.04f * k), size.height,
                )
                drawPath(sw, Color.White.copy(alpha = 0.18f - 0.04f * k), style = Stroke(size.height * (0.10f - 0.02f * k)))
            }
        }
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White.copy(alpha = 0.92f))
            Row(verticalAlignment = Alignment.Bottom) {
                Txt(minutesText(d), 56f, fx, Color.White, FontWeight.Black)
                Spacer(Modifier.width(fx.dp(8f)))
                Column(Modifier.padding(bottom = fx.dp(8f))) {
                    Txt("minutes", 22f, fx, Color.White, FontWeight.Bold)
                    Txt("listened", 16f, fx, Color.White.copy(alpha = 0.8f))
                }
            }
            Wave(fx, Color.White.copy(alpha = 0.9f), Modifier.fillMaxWidth(0.72f).height(fx.dp(46f)), 30, fade = true)
        }
    }
}

@Composable
private fun GenreScene(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize()) {
        Scene(0, fx, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White)
            Column {
                Txt("Your top genre", 18f, fx, Color.White.copy(alpha = 0.92f))
                Txt(d.genres.firstOrNull()?.first ?: "Discovering", 40f, fx, Color.White, FontWeight.Black)
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun TopSong(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Color(0xFF1C1418))) {
        Picture(d.topSongCover, Modifier.fillMaxSize().blur(26.dp).graphicsLayer { scaleX = 1.4f; scaleY = 1.4f })
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Picture(d.topSongCover, Modifier.size(fx.dp(92f)).clip(RoundedCornerShape(fx.dp(12f))))
                Spacer(Modifier.width(fx.dp(14f)))
                Column(Modifier.weight(1f)) {
                    Txt("Most played song", 14f, fx, Color.White.copy(alpha = 0.78f))
                    Txt(d.topSong ?: "Your top song", 26f, fx, Color.White, FontWeight.ExtraBold, lines = 2)
                    Txt(d.topSongArtist ?: "", 16f, fx, Color.White.copy(alpha = 0.78f))
                }
            }
            Wave(fx, Color.White.copy(alpha = 0.55f), Modifier.fillMaxWidth().height(fx.dp(30f)), 48, thin = true)
        }
    }
}

@Composable
private fun GlassTiles(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF6A4DB8), Color(0xFF8F7BE0), Color(0xFF4F7FD8))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(fx.dp(10f)), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple(Icons.Rounded.MusicNote, minutesText(d), "min"),
                    Triple(Icons.Rounded.PlayArrow, "%,d".format(d.songs), "songs"),
                    Triple(Icons.Rounded.Person, "%,d".format(d.artists), "artists"),
                ).forEachIndexed { i, (icon, n, label) ->
                    val lift = sin(fx.t() * 2f * PI.toFloat() + i * 1.2f)
                    Column(
                        Modifier
                            .weight(1f)
                            .graphicsLayer { translationY = -lift * 5f }
                            .clip(RoundedCornerShape(fx.dp(18f)))
                            .background(Color.White.copy(alpha = 0.20f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(fx.dp(18f)))
                            .padding(vertical = fx.dp(14f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(icon, null, tint = Color.White, modifier = Modifier.size(fx.dp(26f)))
                        Txt(n, 24f, fx, Color.White, FontWeight.Black)
                        Txt(label, 13f, fx, Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun WeeklyTrend(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1A1633), Color(0xFF2B2160))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Txt("Replay ${d.year}", 18f, fx, Color.White.copy(alpha = 0.8f))
                Txt("Your listening trend", 24f, fx, Color.White, FontWeight.ExtraBold)
            }
            val top = (d.weekdays.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
            Row(Modifier.fillMaxWidth().weight(1f).padding(top = fx.dp(8f)), horizontalArrangement = Arrangement.spacedBy(fx.dp(8f)), verticalAlignment = Alignment.Bottom) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEachIndexed { i, day ->
                    val v = (d.weekdays.getOrElse(i) { 0L } / top).coerceIn(0.1f, 1f)
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.7f)
                                .fillMaxHeight(v * 0.85f * fx.enter())
                                .clip(RoundedCornerShape(fx.dp(8f)))
                                .background(Brush.verticalGradient(listOf(Color(0xFFB69BFF), Color(0xFF7C5CFF)))),
                        )
                        Txt(day, 12f, fx, Color.White.copy(alpha = 0.8f), FontWeight.Medium, Modifier.padding(top = fx.dp(4f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopArtist(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF3A2480), Color(0xFF6B3FB5), Color(0xFF9A5BD6))))) {
        Row(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Replay ${d.year}", 18f, fx, Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(fx.dp(12f)))
                Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFD166), modifier = Modifier.size(fx.dp(26f)))
                Txt("Top Artist", 18f, fx, Color.White.copy(alpha = 0.9f))
                Txt(artistName(d), 32f, fx, Color.White, FontWeight.Black, lines = 2)
            }
            Box(Modifier.size(fx.dp(130f)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    rotate(fx.t() * 360f) {
                        drawCircle(
                            Brush.sweepGradient(listOf(Color.Transparent, Color(0xFFFFD166), Color.Transparent)),
                            size.minDimension / 2f,
                            style = Stroke(size.minDimension * 0.04f),
                        )
                    }
                }
                Picture(heroPicture(d), Modifier.fillMaxSize(0.9f).clip(CircleShape))
            }
        }
    }
}

@Composable
private fun Vinyl(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF4A2A9A), Color(0xFF8A3FB0), Color(0xFFFF8A3D))))) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * 0.62f
            val c = Offset(size.width * 0.86f, size.height * 0.5f)
            rotate(fx.t() * 360f, c) {
                drawCircle(Color(0xFF0E0A14), r, c)
                for (k in 1..7) drawCircle(Color.White.copy(alpha = 0.06f), r * (0.38f + k * 0.08f), c, style = Stroke(1.5f))
                drawCircle(Color(0xFFFF8A3D), r * 0.3f, c)
                drawCircle(Color(0xFF0E0A14), r * 0.05f, c)
                drawArc(Color.White.copy(alpha = 0.14f), -30f, 40f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
            }
        }
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White.copy(alpha = 0.9f))
            Column {
                Txt(minutesText(d), 54f, fx, Color.White, FontWeight.Black)
                Txt("minutes listened", 20f, fx, Color.White.copy(alpha = 0.92f))
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun MoodScene(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize()) {
        Scene(1, fx, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color(0xFF3B2347))
            Column {
                Txt("Your top mood", 18f, fx, Color(0xFF3B2347).copy(alpha = 0.85f))
                Txt(mood(d), 40f, fx, Color(0xFF2A1636), FontWeight.Black)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { PlayDot(fx, Color.White.copy(alpha = 0.35f)) }
        }
    }
}

@Composable
private fun TopAlbum(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFF6F2FF), Color(0xFFE6DDFB), Color(0xFFD9E4FF))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Txt("Replay ${d.year}", 18f, fx, Ink.copy(alpha = 0.7f))
                Txt("Most played album", 22f, fx, Ink, FontWeight.ExtraBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Picture(d.topAlbumCover ?: d.topSongCover, Modifier.size(fx.dp(96f)).clip(RoundedCornerShape(fx.dp(12f))))
                Spacer(Modifier.width(fx.dp(14f)))
                Column(Modifier.weight(1f)) {
                    Txt(d.topAlbumArtist ?: artistName(d), 22f, fx, Ink, FontWeight.ExtraBold, lines = 2)
                    Txt(d.topAlbum ?: "Your top album", 17f, fx, Ink.copy(alpha = 0.7f), FontWeight.Medium)
                }
                PlayDot(fx, Ink, Color.White)
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun GlassBlob(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15183A), Color(0xFF24205C))))) {
        Canvas(Modifier.fillMaxSize()) {
            val a = fx.t() * 2f * PI.toFloat()
            drawCircle(Color(0xFF5B8CFF).copy(alpha = 0.45f), size.height * 0.5f, Offset(size.width * (0.25f + 0.1f * sin(a)), size.height * 0.55f))
            drawCircle(Color(0xFFB65CFF).copy(alpha = 0.40f), size.height * 0.5f, Offset(size.width * (0.8f - 0.1f * cos(a)), size.height * 0.45f))
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.43f
            val ry = size.height * 0.34f
            val pts = List(8) { k ->
                val ang = k * 2f * PI.toFloat() / 8f
                val f = 1f + 0.10f * sin(a + k * 1.3f)
                Offset(cx + cos(ang) * rx * f, cy + sin(ang) * ry * f)
            }
            val blob = Path()
            fun mid(p: Offset, q: Offset) = Offset((p.x + q.x) / 2f, (p.y + q.y) / 2f)
            val m0 = mid(pts[7], pts[0])
            blob.moveTo(m0.x, m0.y)
            for (k in 0 until 8) {
                val c = pts[k]
                val e = mid(pts[k], pts[(k + 1) % 8])
                blob.cubicTo(c.x, c.y, c.x, c.y, e.x, e.y)
            }
            blob.close()
            drawPath(blob, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))))
            drawPath(blob, Brush.linearGradient(listOf(Color(0xFF8FE3FF), Color(0xFFD59BFF), Color(0xFFFF9BD0))), style = Stroke(5f))
        }
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White.copy(alpha = 0.9f))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = fx.dp(16f))) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(minutesText(d), 48f, fx, Color.White, FontWeight.Black)
                    Txt("minutes", 22f, fx, Color.White.copy(alpha = 0.9f))
                }
                Icon(Icons.Rounded.GraphicEq, null, tint = Color.White.copy(alpha = 0.6f + 0.4f * fx.pulse()), modifier = Modifier.size(fx.dp(44f)))
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun TopThree(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF2B1B66), Color(0xFF5B34A8), Color(0xFF7B4FC9))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Txt("Replay ${d.year}", 18f, fx, Color.White.copy(alpha = 0.85f))
                Txt("Your top 3 artists", 24f, fx, Color.White, FontWeight.ExtraBold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val list = d.topArtists.ifEmpty { listOf(com.music.bitchord.ui.YearArtist(artistName(d), heroPicture(d))) }
                list.forEachIndexed { i, a ->
                    val bob = sin(fx.t() * 2f * PI.toFloat() + i * 1.4f)
                    Column(Modifier.weight(1f).graphicsLayer { translationY = -bob * 6f }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(fx.dp(78f))) {
                            Picture(a.cover, Modifier.fillMaxSize().clip(CircleShape).border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape))
                            Box(
                                Modifier.align(Alignment.BottomEnd).size(fx.dp(24f)).clip(CircleShape).background(Color(0xFFFFD166)),
                                contentAlignment = Alignment.Center,
                            ) { Txt("${i + 1}", 13f, fx, Ink, FontWeight.Black) }
                        }
                        Txt(a.name, 13f, fx, Color.White, FontWeight.SemiBold, Modifier.padding(top = fx.dp(6f)), TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun SongsPlayed(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFFFF1E6), Color(0xFFFBD9CF), Color(0xFFE4D2F4))))) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.height * 0.48f
            val sway = 4f * sin(fx.t() * 2f * PI.toFloat())
            for (k in 0..2) {
                val off = k * s * 0.14f
                rotate(-8f + k * 5f + sway, Offset(size.width * 0.82f, size.height * 0.52f)) {
                    drawRoundRect(
                        Color(0xFF9B7BE0).copy(alpha = 0.25f + k * 0.2f),
                        Offset(size.width * 0.82f - s / 2f + off, size.height * 0.52f - s / 2f - off),
                        Size(s, s),
                        CornerRadius(s * 0.2f),
                    )
                }
            }
        }
        Icon(
            Icons.Rounded.MusicNote, null, tint = Color.White,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = fx.dp(34f)).size(fx.dp(58f)),
        )
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Ink.copy(alpha = 0.75f))
            Column {
                Txt("%,d".format(d.songs), 60f, fx, Ink, FontWeight.Black)
                Txt("songs played", 20f, fx, Ink.copy(alpha = 0.8f))
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun GenreBars(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF191540), Color(0xFF2A2468))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Txt("Replay ${d.year}", 18f, fx, Color.White.copy(alpha = 0.8f))
                    Txt("Top genres", 24f, fx, Color.White, FontWeight.ExtraBold)
                }
                Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFFB69BFF), modifier = Modifier.size(fx.dp(26f)))
            }
            Column(verticalArrangement = Arrangement.spacedBy(fx.dp(9f))) {
                val rows = d.genres.ifEmpty { listOf("Your music" to 100) }
                rows.forEach { (name, pct) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(name, 15f, fx, Color.White, FontWeight.Medium, Modifier.width(fx.dp(92f)))
                        Box(Modifier.weight(1f).height(fx.dp(9f)).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                            Box(
                                Modifier.fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f) * fx.enter()).fillMaxHeight()
                                    .clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF8F6BFF), Color(0xFFD59BFF)))),
                            )
                        }
                        Txt("$pct%", 14f, fx, Color.White.copy(alpha = 0.9f), FontWeight.SemiBold, Modifier.width(fx.dp(44f)), TextAlign.End)
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun DialRing(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF2E2250), Color(0xFF120E26))))) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 9) {
                val x = ((i * 37) % 100) / 100f * size.width
                val y = ((i * 61) % 100) / 100f * size.height
                drawCircle(Color(0xFFFF9BD0).copy(alpha = 0.10f + 0.08f * sin(fx.t() * 2f * PI.toFloat() + i)), size.height * 0.12f, Offset(x, y))
            }
            val c = Offset(size.width / 2f, size.height / 2f + size.height * 0.04f)
            val r = size.height * 0.36f
            val ticks = 60
            val spin = fx.t() * 360f
            rotate(spin, c) {
                for (i in 0 until ticks) {
                    val a = i * 2f * PI.toFloat() / ticks
                    val frac = i / ticks.toFloat()
                    val col = Color.hsv(frac * 300f, 0.55f, 1f)
                    val len = r * 0.12f * (if (i % 5 == 0) 1.5f else 1f)
                    drawLine(
                        col, Offset(c.x + cos(a) * (r - len), c.y + sin(a) * (r - len)), Offset(c.x + cos(a) * r, c.y + sin(a) * r),
                        strokeWidth = 5f, cap = StrokeCap.Round,
                    )
                }
            }
        }
        Column(Modifier.align(Alignment.Center).padding(top = fx.dp(10f)), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Headphones, null, tint = Color.White, modifier = Modifier.size(fx.dp(30f)))
            Txt(minutesText(d), 36f, fx, Color.White, FontWeight.Black)
            Txt("min", 16f, fx, Color.White.copy(alpha = 0.85f))
        }
        Txt("Replay ${d.year}", 18f, fx, Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(fx.dp(18f)))
    }
}

@Composable
private fun ListenedTo(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFFBF8FF), Color(0xFFE8E0FA), Color(0xFFD9E6FF))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Ink.copy(alpha = 0.75f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Picture(heroPicture(d), Modifier.size(fx.dp(120f)).clip(RoundedCornerShape(fx.dp(18f))))
                Spacer(Modifier.width(fx.dp(14f)))
                Column(Modifier.weight(1f)) {
                    Txt("You listened to", 15f, fx, Ink.copy(alpha = 0.7f))
                    Txt(artistName(d), 28f, fx, Ink, FontWeight.Black, lines = 2)
                    Txt("for", 15f, fx, Ink.copy(alpha = 0.7f))
                    Txt("%,d minutes".format(if (d.topArtistMinutes > 0) d.topArtistMinutes else d.minutes), 22f, fx, Ink, FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun NightOwl(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize()) {
        Scene(2, fx, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Txt("Replay ${d.year}", 20f, fx, Color.White)
            Column(Modifier.padding(start = fx.dp(60f))) {
                Txt("Most listened", 20f, fx, Color.White, FontWeight.ExtraBold)
                Txt("at night", 20f, fx, Color.White, FontWeight.ExtraBold)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Txt("${d.nightPercent}%", 44f, fx, Color.White, FontWeight.Black)
                Spacer(Modifier.width(fx.dp(8f)))
                Column(Modifier.padding(bottom = fx.dp(6f))) {
                    Txt("of your listening", 15f, fx, Color.White.copy(alpha = 0.9f))
                    Txt("was after 8 PM", 15f, fx, Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
private fun SongLight(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFFFF4F7), Color(0xFFFFE0EA), Color(0xFFF1E4FB))))) {
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Txt("Replay ${d.year}", 20f, fx, Ink.copy(alpha = 0.75f))
                Icon(
                    Icons.Rounded.Favorite, null, tint = Color(0xFFFF4D7D),
                    modifier = Modifier.size(fx.dp(26f)).graphicsLayer { val s = 1f + 0.18f * fx.pulse(); scaleX = s; scaleY = s },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Picture(d.topSongCover, Modifier.size(fx.dp(88f)).clip(RoundedCornerShape(fx.dp(10f))))
                Spacer(Modifier.width(fx.dp(14f)))
                Column(Modifier.weight(1f)) {
                    Txt("Your top song", 15f, fx, Ink.copy(alpha = 0.7f))
                    Txt(d.topSong ?: "Your top song", 26f, fx, Ink, FontWeight.Black, lines = 2)
                    Txt(d.topSongArtist ?: "", 16f, fx, Ink.copy(alpha = 0.7f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Wave(fx, Color(0xFFFF7FA6), Modifier.weight(1f).height(fx.dp(34f)), 36, thin = true)
                Spacer(Modifier.width(fx.dp(10f)))
                PlayDot(fx, Color(0xFFFF4D7D), Color.White, 40f)
            }
        }
    }
}

@Composable
private fun TopListener(d: YearInMusic, fx: Fx) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF2A1B66), Color(0xFF5A32A6), Color(0xFF9A4FD0))))) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.4f)
            val r = size.height * (0.26f + 0.02f * fx.pulse())
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD166).copy(alpha = 0.45f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
            drawArc(Color(0xFFFFD166).copy(alpha = 0.8f), 120f, 120f, false, Offset(c.x - r * 1.15f, c.y - r * 1.15f), Size(r * 2.3f, r * 2.3f), style = Stroke(5f, cap = StrokeCap.Round))
            drawArc(Color(0xFFFFD166).copy(alpha = 0.8f), 300f, 120f, false, Offset(c.x - r * 1.15f, c.y - r * 1.15f), Size(r * 2.3f, r * 2.3f), style = Stroke(5f, cap = StrokeCap.Round))
        }
        Column(Modifier.fillMaxSize().padding(fx.dp(18f)), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
            Txt("Replay ${d.year}", 20f, fx, Color.White.copy(alpha = 0.9f), modifier = Modifier.align(Alignment.Start))
            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFFD166), modifier = Modifier.size(fx.dp(58f)))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt("Top Listener", 30f, fx, Color.White, FontWeight.Black)
                Txt("You listened for ${minutesText(d)} minutes this year", 15f, fx, Color.White.copy(alpha = 0.9f), align = TextAlign.Center, lines = 2)
            }
        }
    }
}
