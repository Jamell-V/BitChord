package com.music.bitchord.ui.screens

import com.music.bitchord.ui.title
import com.music.bitchord.ui.inText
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.YearInMusic
import com.music.bitchord.ui.components.PAGE_GUTTER

private val Ink = Color(0xFF15100E)
private val InkSoft = Color(0xFF5E4F4A)
private val Terracotta = Color(0xFFA85632)

/** Little animals drifting slowly in the background, when the festival setting is on. */
@Composable
internal fun FestivalAnimals(modifier: Modifier = Modifier) {
    // Audiomix: the festival animals were removed from the app.
    if (Customize.festivalAnimals.value != 42) return
    val t = rememberInfiniteTransition(label = "festival")
    val ph by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "ph",
    )
    val animals = listOf("🦌", "🐘", "🦁", "🐧", "🦊", "🐻", "🦜", "🐼")
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        animals.forEachIndexed { i, a ->
            val shift = (ph + i / animals.size.toFloat()) % 1f
            val bob = kotlin.math.sin((ph * 2f * Math.PI + i * 1.7).toFloat())
            Text(
                a,
                fontSize = (16 + (i % 3) * 5).sp,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = (w.toPx() + 40.dp.toPx()) * shift - 30.dp.toPx()
                        translationY = h.toPx() * (0.12f + 0.7f * ((i * 0.37f) % 1f)) + bob * 6.dp.toPx()
                        alpha = 0.30f
                    },
            )
        }
    }
}

@Composable
internal fun accentFor(cover: String?): Color {
    val dynamic by Customize.replayDynamic.collectAsState()
    val cols = com.music.bitchord.ui.player.rememberArtworkColors(if (dynamic == 1) cover else null).colors
    val c = if (dynamic == 1 && cover != null && cols.isNotEmpty()) cols[0] else Terracotta
    return lerp(c, Color(0xFF3A1A0E), 0.35f)
}

/** The frame all five cards share: a heading with its "See all" pill over a glass panel. */
@Composable
internal fun StatShell(
    title: String?,
    accent: Color,
    onClick: (() -> Unit)?,
    k: Float,
    content: @Composable (Float) -> Unit,
) {
    val sizeH by Customize.widgetHeight.collectAsState()
    val sizeW by Customize.widgetWidth.collectAsState()
    val sizeC by Customize.widgetCorner.collectAsState()
    val glassSetting by Customize.replayGlass.collectAsState()
    val liquid by Customize.liquidAll.collectAsState()
    val glass = if (liquid == 1) 1 else glassSetting
    val opacity by Customize.glassOpacity.collectAsState()
    val panel = RoundedCornerShape(sizeC.dp)
    val a = if (glass == 1) 0.14f + 0.40f * opacity / 100f else 0.55f
    Column(
        Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth(sizeW.coerceIn(60, 100) / 100f)
            .height(sizeH.dp),
    ) {
        if (title != null) {
            Row(Modifier.fillMaxWidth().height((44f * k).dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    FitText(title, (28f * k).sp, Ink, FontWeight.Black, 1)
                }
            }
            Spacer(Modifier.height((8f * k).dp))
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(panel)
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = a), accent.copy(alpha = a * 0.35f))))
                .glassSheen(glass == 1, opacity)
                .border(if (liquid == 1) 1.5.dp else 1.dp, if (liquid == 1) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.6f))) else Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.09f), Color.Black.copy(alpha = 0.09f))), panel)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            FestivalAnimals(Modifier.matchParentSize())
            Box(Modifier.fillMaxSize().padding(maxOf((20f * k).coerceAtLeast(16f), sizeC * 0.42f).dp)) { content(k) }
        }
    }
}

private fun mins(m: Long): String = if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"

@Composable
internal fun StatCard(kind: Int, data: YearInMusic, onClick: () -> Unit) {
    val sizeH by Customize.widgetHeight.collectAsState()
    val k = (sizeH / 430f).coerceIn(0.5f, 1.5f)
    // The year card opens the Replay. The others act in place: a song plays, an artist opens.
    val d = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * 1.12f),
    ) {
        when (kind) {
            1 -> SongsCard(data, k, onClick)
            2 -> ArtistsCard(data, k, onClick)
            3 -> WeekCard(data, k, onClick)
            4 -> GenresCard(data, k, onClick)
            5 -> HoursCard(data, k, onClick)
            7 -> FactsCard(data, {}, k)
            else -> YearMainCard(data, onClick, k)
        }
    }
}

@Composable
private fun SongsCard(data: YearInMusic, k: Float, onOpen: () -> Unit) {
    val accent = accentFor(data.songList.firstOrNull()?.cover)
    StatShell("Top songs", accent, onOpen, k) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // As many rows as fit at a comfortable height: a taller card shows more
            // songs, a shorter one fewer, and the words grow with the row.
            val gap = 8.dp
            val n = ((maxHeight + gap) / (84.dp + gap)).toInt().coerceIn(1, data.songList.size.coerceAtLeast(1))
            val rowH = (maxHeight - gap * (n - 1)) / n
            val titleSp = (rowH.value * 0.25f).coerceIn(14f, 26f)
            val subSp = (rowH.value * 0.18f).coerceIn(11f, 18f)
            val top = data.songList.take(n).maxOfOrNull { it.minutes }?.coerceAtLeast(1L) ?: 1L
            val songs = data.songList.mapNotNull { it.song }
            val playIt = com.music.bitchord.ui.StatActions.play
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                data.songList.take(n).forEachIndexed { i, s ->
                    Row(
                        Modifier
                            .height(rowH)
                            .fillMaxWidth()
                            .clip(com.music.bitchord.ui.appCorner(20))
                            .background(Color.White.copy(alpha = 0.26f))
                            .then(
                                if (playIt != null && s.song != null) Modifier.clickable { playIt(songs, songs.indexOf(s.song).coerceAtLeast(0)) } else Modifier,
                            )
                            .padding(start = 14.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${i + 1}", color = if (i == 0) accent else InkSoft.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Black, fontSize = (titleSp * 1.05f).sp,
                            modifier = Modifier.width((titleSp * 1.4f).dp),
                        )
                        AsyncImage(
                            model = s.cover, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f).clip(com.music.bitchord.ui.appCorner(14)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            FitText(s.title, titleSp.sp, Ink, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
                            FitText("${s.artist} \u00B7 ${mins(s.minutes)}", subSp.sp, InkSoft, FontWeight.SemiBold, 1, Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Canvas(Modifier.fillMaxWidth().height(5.dp)) {
                                drawRoundRect(Color.Black.copy(alpha = 0.12f), size = size, cornerRadius = CornerRadius(size.height))
                                drawRoundRect(
                                    Brush.horizontalGradient(listOf(accent, lerp(accent, Color.White, 0.35f))),
                                    size = Size(size.width * (s.minutes / top.toFloat()).coerceIn(0.05f, 1f), size.height),
                                    cornerRadius = CornerRadius(size.height),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.clip(CircleShape)
                                .background(if (i == 0) accent.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("${s.plays}\u00D7", color = if (i == 0) accent else InkSoft, fontWeight = FontWeight.Black, fontSize = (subSp * 1.15f).sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsCard(data: YearInMusic, k: Float, onOpen: () -> Unit) {
    val accent = accentFor(data.artistList.firstOrNull()?.cover)
    StatShell("Top artists", accent, onOpen, k) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            data.artistList.take(3).forEachIndexed { i, a ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(com.music.bitchord.ui.appCorner(22))
                        .background(Color.White.copy(alpha = 0.22f))
                        .then(
                            com.music.bitchord.ui.StatActions.openArtist.let { open ->
                                if (open != null && a.browseId != null) Modifier.clickable { open(a.browseId, a.name) } else Modifier
                            },
                        )
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val d = minOf(maxWidth, maxHeight)
                        Box(Modifier.size(d)) {
                            AsyncImage(
                                model = a.cover, contentDescription = null, contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                            Box(
                                Modifier.align(Alignment.BottomEnd).clip(CircleShape)
                                    .background(Color.White)
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Text("#${i + 1}", color = Ink, fontWeight = FontWeight.Black, fontSize = (11f * k).sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FitText(a.name, (14f * k).sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
                    FitText(mins(a.minutes), (12f * k).sp, InkSoft, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun WeekCard(data: YearInMusic, k: Float, onOpen: () -> Unit) {
    val accent = accentFor(data.topArtistCover)
    StatShell(null, accent, onOpen, k) {
        val days = data.last7
        val total = days.sumOf { it.second }
        val active = days.count { it.second > 0 }
        val peakIdx = days.indices.maxByOrNull { days[it].second } ?: 0
        val peak = days.getOrNull(peakIdx)?.second ?: 0L
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    FitText("Past 7 days", (26f * k).sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
                    FitText("${mins(total)} across $active active days", (14f * k).sp, InkSoft, FontWeight.SemiBold, 2, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    Modifier.clip(com.music.bitchord.ui.appCorner(16)).background(accent.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(mins(peak), color = accent, fontWeight = FontWeight.Black, fontSize = (20f * k).sp)
                    Text(days.getOrNull(peakIdx)?.first ?: "", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = (13f * k).sp)
                }
            }
            Canvas(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                val n = days.size.coerceAtLeast(1)
                val maxV = days.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
                val slot = size.width / n
                val bw = slot * 0.46f
                val base = size.height
                val pts = ArrayList<Offset>()
                days.forEachIndexed { i, d ->
                    val x = slot * i + slot / 2f
                    val hgt = if (d.second == 0L) 8.dp.toPx() else (size.height * 0.92f * d.second / maxV).coerceAtLeast(14.dp.toPx())
                    val c = if (i == peakIdx && d.second > 0) accent else Color.Black.copy(alpha = if (d.second == 0L) 0.10f else 0.22f)
                    drawRoundRect(c, Offset(x - bw / 2, base - hgt), Size(bw, hgt), CornerRadius(bw / 2))
                    pts.add(Offset(x, base - hgt))
                }
                if (pts.size > 1) {
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) {
                            val p0 = pts[i - 1]; val p1 = pts[i]
                            val mx = (p0.x + p1.x) / 2f
                            cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                        }
                    }
                    drawPath(path, accent.copy(alpha = 0.55f), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
                if (pts.isNotEmpty()) drawCircle(Color.White, 5.dp.toPx(), pts[peakIdx.coerceIn(0, pts.size - 1)] - Offset(0f, 8.dp.toPx()))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                days.forEachIndexed { i, d ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            d.first,
                            color = when {
                                i == peakIdx && d.second > 0 -> accent
                                i == days.size - 1 -> Ink
                                else -> InkSoft
                            },
                            fontWeight = FontWeight.ExtraBold, fontSize = (14f * k).sp, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private val GenreColours = listOf(
    Color(0xFFC026D3), Color(0xFFD97706), Color(0xFFDB2777), Color(0xFFDC2626), Color(0xFF65A30D), Color(0xFF0891B2),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenresCard(data: YearInMusic, k: Float, onOpen: () -> Unit) {
    val accent = accentFor(data.topArtistCover)
    // Audiomix: until real genres are known these are artists, so the card says so.
    StatShell(if (data.genresFromArtists) "Top artists" else "Top genres", accent, onOpen, k) {
        val g = data.genreList
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Canvas(Modifier.fillMaxWidth().height((20f * k).dp)) {
                val total = g.sumOf { it.second }.coerceAtLeast(1)
                var x = 0f
                val gap = 6.dp.toPx()
                g.forEachIndexed { i, e ->
                    val wRaw = size.width * e.second / total
                    val w = if (i == 0) wRaw else wRaw.coerceAtLeast(size.height)
                    val c = GenreColours[i % GenreColours.size].copy(alpha = if (i == 0) 1f else 0.45f)
                    drawRoundRect(c, Offset(x, 0f), Size((w - gap).coerceAtLeast(size.height), size.height), CornerRadius(size.height))
                    x += w
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                g.forEachIndexed { i, e ->
                    Row(
                        Modifier.clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.08f))
                            .then(
                                data.artistList.firstOrNull { it.name == e.first }?.let { ar ->
                                    com.music.bitchord.ui.StatActions.openArtist?.let { open ->
                                        if (data.genresFromArtists && ar.browseId != null) Modifier.clickable { open(ar.browseId, ar.name) } else null
                                    }
                                } ?: Modifier,
                            )
                            .then(if (i == 0) Modifier.border(1.5.dp, GenreColours[0].copy(alpha = 0.7f), CircleShape) else Modifier)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(GenreColours[i % GenreColours.size]))
                        Spacer(Modifier.width(7.dp))
                        Text(e.first, color = Ink, fontWeight = FontWeight.Black, fontSize = (15f * k).sp, maxLines = 1)
                        Spacer(Modifier.width(5.dp))
                        Text("${e.second}%", color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = (15f * k).sp)
                    }
                }
            }
            FitText(
                if (data.genresFromArtists) "Genres show here once they\u2019re found"
                else "${g.firstOrNull()?.first ?: ""} \u00B7 ${mins(data.topGenreMinutes)} \u00B7 ${data.topGenrePlays} Plays",
                (16f * k).sp, InkSoft, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun hourLabel(h: Int): String = when {
    h == 0 -> "12 AM"
    h < 12 -> "$h AM"
    h == 12 -> "12 PM"
    else -> "${h - 12} PM"
}

@Composable
private fun HoursCard(data: YearInMusic, k: Float, onOpen: () -> Unit) {
    val accent = accentFor(data.topArtistCover)
    val hrs = if (data.hours.size >= 24) data.hours else List(24) { 0L }
    val peakH = hrs.indices.maxByOrNull { hrs[it] } ?: 0
    val vibe = when (peakH) {
        in 0..4 -> "Night owl"
        in 5..11 -> "Morning glow"
        in 12..16 -> "Afternoon groove"
        in 17..20 -> "Evening vibes"
        else -> "Late night"
    }
    StatShell("Listening time", accent, onOpen, k) {
        Column(Modifier.fillMaxSize()) {
            FitText("Peak hour · ${hourLabel(peakH)}", (15f * k).sp, InkSoft, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(CircleShape).background(accent.copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text("☀  $vibe", color = accent, fontWeight = FontWeight.Black, fontSize = (16f * k).sp, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Text("${hourLabel(peakH)} · ${mins(hrs[peakH])}", color = Ink, fontWeight = FontWeight.Black, fontSize = (16f * k).sp, maxLines = 1)
            }
            Canvas(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
                val maxV = hrs.max().coerceAtLeast(1L)
                val slot = size.width / 24f
                val bw = slot * 0.62f
                hrs.forEachIndexed { i, v ->
                    val hgt = if (v == 0L) 5.dp.toPx() else (size.height * 0.9f * v / maxV).coerceAtLeast(9.dp.toPx())
                    val x = slot * i + slot / 2f
                    val c = if (i == peakH && v > 0) accent else Color.Black.copy(alpha = if (v == 0L) 0.08f else 0.24f)
                    if (i == peakH && v > 0) drawCircle(accent.copy(alpha = 0.25f), 14.dp.toPx(), Offset(x, size.height - hgt))
                    drawRoundRect(c, Offset(x - bw / 2, size.height - hgt), Size(bw, hgt), CornerRadius(bw / 2))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (l in listOf("midnight", "6 AM", "midday", "6 PM")) {
                    Text(l, color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = (13f * k).sp, maxLines = 1)
                }
            }
        }
    }
}

/** The one "Your year in music" card. */
@Composable
private fun YearMainCard(data: YearInMusic, onClick: () -> Unit, k: Float) {
    val accent = accentFor(data.topArtistCover ?: data.topSongCover)
    StatShell("Your year in music", accent, onClick, k) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The big number, with room round it.
            Column {
                FitText("%,d".format(data.minutes), (46f * k).sp, accent, FontWeight.Black, 1, Modifier.fillMaxWidth())
                FitText("minutes of music ${data.inText}", (15f * k).sp, InkSoft, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
            }
            // The twelve months, in the card's own colour with a soft glow on the best one.
            Column(Modifier.weight(1f).fillMaxWidth()) {
                Canvas(Modifier.weight(1f).fillMaxWidth()) {
                    val mx = data.months.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                    val slot = size.width / 12f
                    val bw = slot * 0.58f
                    data.months.forEachIndexed { i, m ->
                        val hgt = (size.height * 0.94f * m / mx).coerceAtLeast(8.dp.toPx())
                        val x = slot * i + slot / 2f
                        val best = m == mx && m > 0
                        if (best) drawCircle(accent.copy(alpha = 0.22f), bw * 1.3f, Offset(x, size.height - hgt))
                        drawRoundRect(
                            if (m > 0) Brush.verticalGradient(
                                listOf(if (best) accent else accent.copy(alpha = 0.55f), accent.copy(alpha = if (best) 0.75f else 0.30f)),
                                startY = size.height - hgt, endY = size.height,
                            ) else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.10f))),
                            Offset(x - bw / 2, size.height - hgt), Size(bw, hgt), CornerRadius(bw / 2),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    for (l in listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(l, color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = (11f * k).coerceAtLeast(9f).sp, maxLines = 1)
                        }
                    }
                }
            }
            // Top artist and top song, each in a pill that shrinks its words to fit.
            Row(Modifier.fillMaxWidth().height((52f * k).coerceAtLeast(40f).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, value, cover) in listOf(
                    Triple("Top artist", data.topArtist, data.topArtistCover),
                    Triple("Top song", data.topSong, data.topSongCover),
                )) {
                    if (value == null) continue
                    Row(
                        Modifier.weight(1f).fillMaxHeight().clip(com.music.bitchord.ui.appCorner(18))
                            .background(Color.White.copy(alpha = 0.28f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = cover, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxHeight().aspectRatio(1f).clip(CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            FitText(label, (11f * k).sp, InkSoft, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
                            FitText(value, (14f * k).sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
