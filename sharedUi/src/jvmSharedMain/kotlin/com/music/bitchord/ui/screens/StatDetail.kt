package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.music.bitchord.ui.YearInMusic
import com.music.bitchord.ui.components.PAGE_GUTTER

private val PageBg = Color(0xFFF4F1EE)
private val Ink = Color(0xFF15100E)
private val InkSoft = Color(0xFF5E4F4A)
private val Accent = Color(0xFFA85632)

private fun mins(m: Long): String = if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"

private val Months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private val Days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

private fun hourName(h: Int): String = when {
    h == 0 -> "12 AM"
    h < 12 -> "$h AM"
    h == 12 -> "12 PM"
    else -> "${h - 12} PM"
}

/**
 * Facts about this phone's own listening. The order is shuffled by the day, so
 * each day starts on a different one, and they change as the listening does.
 */
internal fun didYouKnow(d: YearInMusic, online: List<String> = emptyList()): List<String> {
    val out = ArrayList<String>()
    val s1 = d.songList.getOrNull(0)
    if (s1 != null) out.add("“${s1.title}” by ${s1.artist} is your number one song of ${d.year}. You have played it ${s1.plays} times.")
    d.songList.drop(1).take(9).forEachIndexed { i, s ->
        out.add("“${s.title}” is number ${i + 2} in your top 10 songs of ${d.year}, with ${s.plays} plays and ${mins(s.minutes)} listened.")
    }
    val a1 = d.artistList.getOrNull(0)
    if (a1 != null) out.add("You have spent ${mins(a1.minutes)} with ${a1.name} this year. That makes them your top artist.")
    val a2 = d.artistList.getOrNull(1)
    if (a1 != null && a2 != null) out.add("${a2.name} is only ${mins((a1.minutes - a2.minutes).coerceAtLeast(0))} behind ${a1.name} in your top artists.")
    if (d.artists > 0) out.add("This year you have listened to ${d.artists} different artists and ${d.songs} different songs.")
    if (d.minutes >= 1440) out.add("You have listened for ${d.minutes / 1440} days and ${(d.minutes % 1440) / 60} hours of music in ${d.year}.")
    else if (d.minutes > 0) out.add("You have listened to ${mins(d.minutes)} of music so far in ${d.year}.")
    if (d.hours.size >= 24 && d.hours.any { it > 0 }) {
        val h = d.hours.indices.maxByOrNull { d.hours[it] } ?: 0
        out.add("Your favourite time to listen is around ${hourName(h)}. That hour alone adds up to ${mins(d.hours[h])}.")
    }
    if (d.nightPercent > 0) out.add("${d.nightPercent}% of your listening happens after 8 PM.")
    if (d.weekdays.any { it > 0 }) {
        val w = d.weekdays.indices.maxByOrNull { d.weekdays[it] } ?: 0
        out.add("${Days[w]} is your busiest listening day, with ${mins(d.weekdays[w])} so far this year.")
    }
    if (d.months.any { it > 0 }) out.add("${Months[(d.bestMonth - 1).coerceIn(0, 11)]} is your biggest month for music.")
    val tot7 = d.last7.sumOf { it.second }
    if (tot7 > 0) out.add("In the past 7 days you listened for ${mins(tot7)} across ${d.last7.count { it.second > 0 }} days.")
    if (!d.genresFromArtists && d.genreList.isNotEmpty()) out.add("${d.genreList[0].first} is your top genre, ${d.genreList[0].second}% of what you play.")
    d.topAlbum?.let { out.add("The album you play most is $it${d.topAlbumArtist?.let { a -> " by $a" } ?: ""}.") }
    if (out.isEmpty()) out.add("Play some music and your facts will show up here.")
    val day = java.time.LocalDate.now().toEpochDay()
    val mine = out.shuffled(java.util.Random(day))
    // Online facts and your own take turns, so the card never runs dry or repeats one kind.
    val net = online.shuffled(java.util.Random(day + 1))
    val merged = ArrayList<String>()
    var i = 0
    while (i < maxOf(mine.size, net.size)) {
        net.getOrNull(i)?.let { merged.add(it) }
        mine.getOrNull(i)?.let { merged.add(it) }
        i++
    }
    return merged
}

@Composable
internal fun FactsCard(data: YearInMusic, onClick: () -> Unit, k: Float) {
    val accent = accentFor(data.topArtistCover ?: data.topSongCover)
    val online by com.music.bitchord.ui.OnlineFacts.facts.collectAsState()
    val facts = remember(data, online) { didYouKnow(data, online) }
    var at by remember { mutableIntStateOf(0) }
    LaunchedEffect(facts) {
        while (facts.size > 1) {
            kotlinx.coroutines.delay(8000)
            at = (at + 1) % facts.size
        }
    }
    StatShell("Did you know?", accent, onClick, k) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.clip(CircleShape).background(accent.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
            ) { Text("✨  Fact ${at % facts.size + 1} of ${facts.size}", color = accent, fontWeight = FontWeight.Black, fontSize = (13f * k).coerceAtLeast(11f).sp, maxLines = 1) }
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                AnimatedContent(
                    targetState = at % facts.size,
                    transitionSpec = {
                        // The new fact rises in, soft and slightly growing; the old one lifts away and fades.
                        (fadeIn(tween(800, delayMillis = 250)) + slideInVertically(tween(900)) { it / 3 } + scaleIn(tween(900), initialScale = 0.94f)) togetherWith
                            (fadeOut(tween(550)) + slideOutVertically(tween(700)) { -it / 4 } + scaleOut(tween(700), targetScale = 0.97f))
                    },
                    label = "fact",
                ) { i ->
                    FitText(facts[i], (22f * k).coerceAtLeast(14f).sp, Ink, FontWeight.ExtraBold, 8, Modifier.fillMaxWidth())
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                val shown = minOf(facts.size, 8)
                repeat(shown) { j ->
                    val on = j == at % shown
                    Box(Modifier.height(6.dp).width(if (on) 20.dp else 6.dp).clip(CircleShape).background(if (on) accent else Color.Black.copy(alpha = 0.15f)))
                }
            }
        }
    }
}

@Composable
internal fun StatDetail(kind: Int, data: YearInMusic, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val title = when (kind) {
            1 -> "Top songs"
            2 -> "Top artists"
            3 -> "Past 7 days"
            4 -> "Top genres"
            5 -> "Listening time"
            else -> "Did you know?"
        }
        Column(Modifier.fillMaxSize().background(PageBg).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.07f)).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Text("←", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Black) }
                Spacer(Modifier.width(14.dp))
                Text(title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Black, maxLines = 1)
            }
            when (kind) {
                1 -> SongsPage(data)
                2 -> ArtistsPage(data, onClose)
                3 -> WeekPage(data)
                4 -> GenresPage(data)
                5 -> HoursPage(data)
                else -> FactsPage(data)
            }
        }
    }
}

@Composable
private fun RowShell(onClick: (() -> Unit)? = null, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.75f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Bar(frac: Float, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        drawRoundRect(Color.Black.copy(alpha = 0.10f), size = size, cornerRadius = CornerRadius(size.height))
        drawRoundRect(color, size = Size(size.width * frac.coerceIn(0.03f, 1f), size.height), cornerRadius = CornerRadius(size.height))
    }
}

@Composable
private fun Empty(text: String) {
    Box(Modifier.fillMaxSize().padding(PAGE_GUTTER), contentAlignment = Alignment.Center) {
        Text(text, color = InkSoft, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun SongsPage(d: YearInMusic) {
    if (d.songList.isEmpty()) return Empty("No songs yet. Play some music.")
    val top = d.songList.maxOf { it.minutes }.coerceAtLeast(1L)
    val songs = d.songList.mapNotNull { it.song }
    val play = com.music.bitchord.ui.StatActions.play
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = PAGE_GUTTER, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (play != null && songs.isNotEmpty()) item {
            Box(
                Modifier.clip(CircleShape).background(Ink).clickable { play(songs, 0) }.padding(horizontal = 22.dp, vertical = 11.dp),
            ) { Text("\u25B6  Play all", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp) }
        }
        itemsIndexed(d.songList) { i, s ->
            RowShell(onClick = if (play != null && s.song != null) ({ play(songs, songs.indexOf(s.song).coerceAtLeast(0)) }) else null) {
                Text("${i + 1}", color = if (i == 0) Accent else InkSoft, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.width(34.dp))
                AsyncImage(model = s.cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FitText(s.title, 17.sp, Ink, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
                    FitText("${s.artist} · ${mins(s.minutes)}", 13.sp, InkSoft, FontWeight.SemiBold, 1, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Bar(s.minutes / top.toFloat(), Accent)
                }
                Spacer(Modifier.width(10.dp))
                Text("${s.plays}×", color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ArtistsPage(d: YearInMusic, onClose: () -> Unit) {
    if (d.artistList.isEmpty()) return Empty("No artists yet. Play some music.")
    val top = d.artistList.maxOf { it.minutes }.coerceAtLeast(1L)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = PAGE_GUTTER, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(d.artistList) { i, a ->
            val open = com.music.bitchord.ui.StatActions.openArtist
            RowShell(onClick = if (open != null && a.browseId != null) ({ onClose(); open(a.browseId, a.name) }) else null) {
                Text("${i + 1}", color = if (i == 0) Accent else InkSoft, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.width(34.dp))
                AsyncImage(model = a.cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(58.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    FitText(a.name, 17.sp, Ink, FontWeight.ExtraBold, 1, Modifier.fillMaxWidth())
                    FitText(mins(a.minutes), 13.sp, InkSoft, FontWeight.SemiBold, 1, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Bar(a.minutes / top.toFloat(), Accent)
                }
            }
        }
    }
}

@Composable
private fun WeekPage(d: YearInMusic) {
    if (d.last7.isEmpty()) return Empty("Nothing in the past 7 days yet.")
    val top = d.last7.maxOf { it.second }.coerceAtLeast(1L)
    Column(Modifier.fillMaxSize().padding(horizontal = PAGE_GUTTER), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${mins(d.last7.sumOf { it.second })} across ${d.last7.count { it.second > 0 }} active days", color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        d.last7.reversed().forEach { (day, m) ->
            RowShell {
                Text(day, color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.width(56.dp))
                Column(Modifier.weight(1f)) { Bar(m / top.toFloat(), if (m == top && m > 0) Accent else InkSoft.copy(alpha = 0.6f)) }
                Spacer(Modifier.width(12.dp))
                Text(mins(m), color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GenresPage(d: YearInMusic) {
    if (d.genreList.isEmpty()) return Empty("No genres yet. Play some music.")
    val colours = listOf(Color(0xFFC026D3), Color(0xFFD97706), Color(0xFFDB2777), Color(0xFFDC2626), Color(0xFF65A30D), Color(0xFF0891B2))
    Column(Modifier.fillMaxSize().padding(horizontal = PAGE_GUTTER), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (d.genresFromArtists) Text("Genres are still being looked up, so this shows your top artists.", color = InkSoft, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        else Text("${d.genreList[0].first} · ${mins(d.topGenreMinutes)} · ${d.topGenrePlays} plays", color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        d.genreList.forEachIndexed { i, g ->
            RowShell {
                Box(Modifier.size(14.dp).clip(CircleShape).background(colours[i % colours.size]))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    FitText(g.first, 17.sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Bar(g.second / 100f, colours[i % colours.size])
                }
                Spacer(Modifier.width(12.dp))
                Text("${g.second}%", color = Ink, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun HoursPage(d: YearInMusic) {
    val hrs = if (d.hours.size >= 24) d.hours else return Empty("No listening times yet.")
    val peak = hrs.indices.maxByOrNull { hrs[it] } ?: 0
    val parts = listOf("Morning (5 AM–12 PM)" to (5..11), "Afternoon (12–5 PM)" to (12..16), "Evening (5–9 PM)" to (17..20), "Night (9 PM–5 AM)" to (listOf(21, 22, 23, 0, 1, 2, 3, 4)))
    val totals = parts.map { (n, r) -> n to r.sumOf { hrs[it] } }
    val big = totals.maxOf { it.second }.coerceAtLeast(1L)
    Column(Modifier.fillMaxSize().padding(horizontal = PAGE_GUTTER), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Peak hour · ${hourName(peak)} · ${mins(hrs[peak])}", color = InkSoft, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.75f)).padding(16.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val mx = hrs.max().coerceAtLeast(1L)
                val slot = size.width / 24f
                val bw = slot * 0.62f
                hrs.forEachIndexed { i, v ->
                    val h = if (v == 0L) 5.dp.toPx() else (size.height * v / mx).coerceAtLeast(9.dp.toPx())
                    val x = slot * i + slot / 2f
                    drawRoundRect(if (i == peak && v > 0) Accent else Color.Black.copy(alpha = if (v == 0L) 0.08f else 0.24f), Offset(x - bw / 2, size.height - h), Size(bw, h), CornerRadius(bw / 2))
                }
            }
        }
        totals.forEach { (n, m) ->
            RowShell {
                Column(Modifier.weight(1f)) {
                    FitText(n, 16.sp, Ink, FontWeight.Black, 1, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Bar(m / big.toFloat(), if (m == big) Accent else InkSoft.copy(alpha = 0.6f))
                }
                Spacer(Modifier.width(12.dp))
                Text(mins(m), color = Ink, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun FactsPage(d: YearInMusic) {
    val online by com.music.bitchord.ui.OnlineFacts.facts.collectAsState()
    val facts = remember(d, online) { didYouKnow(d, online) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = PAGE_GUTTER, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(facts) { _, f ->
            RowShell { Text(f, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
        }
    }
}
