package com.music.bitchord.ui.replay

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.stats.ListeningStats
import com.music.bitchord.data.stats.ReplayPeriod
import com.music.bitchord.data.stats.ReplaySummary
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// Audiomix: a small Replay for the Library, listening streaks under it, and a plain Replay page.

private const val COUNTED_MS = 60_000L

private fun minutesText(ms: Long) = "%,d".format(ms / 60_000)

@Composable
private fun cardFace() = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.055f)

@Composable
fun LibraryReplayAndStreaks(onOpenReplay: () -> Unit) {
    var month by remember { mutableStateOf<ReplaySummary?>(null) }
    var days by remember { mutableStateOf<Map<LocalDate, Long>>(emptyMap()) }
    var hours by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(Unit) {
        month = ListeningStats.summary(ReplayPeriod.THIS_MONTH)
        days = ListeningStats.dayTotals()
        hours = ListeningStats.summary(ReplayPeriod.ALL_TIME).hourOfDay
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReplayEntryCard(month, onOpenReplay)
        StreakCard(days, hours)
    }
}

@Composable
private fun ReplayEntryCard(month: ReplaySummary?, onOpen: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cardFace()).clickable(onClick = onOpen).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(ink), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Replay, null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("Replay", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                if (month == null || month.totalMs < COUNTED_MS) "Your listening, any time span" else "${minutesText(month.totalMs)} minutes this month",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = ink)
    }
}

/** Days in a row with at least a minute of listening. Today not yet played does not break it. */
private fun streakNow(days: Map<LocalDate, Long>, today: LocalDate): Int {
    fun on(d: LocalDate) = (days[d] ?: 0L) >= COUNTED_MS
    var day = if (on(today)) today else today.minusDays(1)
    var n = 0
    while (on(day)) {
        n++
        day = day.minusDays(1)
    }
    return n
}

private fun streakBest(days: Map<LocalDate, Long>): Int {
    var best = 0
    var run = 0
    var last: LocalDate? = null
    days.filterValues { it >= COUNTED_MS }.keys.sorted().forEach { d ->
        run = if (last?.plusDays(1) == d) run + 1 else 1
        if (run > best) best = run
        last = d
    }
    return best
}

private fun hourName(h: Int) = when (h) {
    0 -> "midnight"
    12 -> "midday"
    else -> if (h < 12) "$h am" else "${h - 12} pm"
}

@Composable
private fun StreakCard(days: Map<LocalDate, Long>, hours: List<Long>) {
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val today = LocalDate.now()
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    var picked by remember { mutableStateOf(6) }
    var more by rememberSaveable { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(days) { if (days.isNotEmpty()) shown = true }
    val streak by animateIntAsState(if (shown) streakNow(days, today) else 0, tween(900, easing = FastOutSlowInEasing), label = "streak")
    val pulse = rememberInfiniteTransition(label = "flame")
    val beat by pulse.animateFloat(0.92f, 1.1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")
    val lit = (days[today] ?: 0L) >= COUNTED_MS
    val top = week.maxOf { days[it] ?: 0L }.coerceAtLeast(COUNTED_MS)

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cardFace())
            .clickable { more = !more }
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.LocalFireDepartment, null, tint = if (streak > 0) accent else grey,
                modifier = Modifier.size(34.dp).graphicsLayer {
                    if (streak > 0) {
                        scaleX = beat
                        scaleY = beat
                        rotationZ = (beat - 1f) * 30f
                    }
                },
            )
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("$streak day streak", color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        lit -> "Today counts. Best: ${streakBest(days)}"
                        streak > 0 -> "Play a song today to keep it"
                        else -> "Play a song to start one"
                    },
                    color = grey, fontSize = 13.sp,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.forEachIndexed { i, day ->
                val ms = days[day] ?: 0L
                val tall by animateFloatAsState(
                    if (shown) ms.toFloat() / top else 0f,
                    spring(dampingRatio = 0.65f, stiffness = 120f - i * 8f), label = "bar",
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { picked = i }.padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(48.dp).width(18.dp).clip(CircleShape).background(ink.copy(alpha = 0.07f)), contentAlignment = Alignment.BottomCenter) {
                        if (ms > 0) Box(
                            Modifier.width(18.dp).height((6 + 42 * tall.coerceIn(0f, 1f)).dp).clip(CircleShape)
                                .background(if (i == picked) accent else accent.copy(alpha = 0.45f)),
                        )
                    }
                    Text(
                        day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        color = if (i == picked) ink else grey, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        val chosen = week[picked]
        Text(
            (if (chosen == today) "Today" else chosen.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())) +
                " \u2022 ${minutesText(days[chosen] ?: 0L)} minutes",
            color = ink, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
        )
        if (more) {
            val played = week.mapNotNull { days[it] }.filter { it >= COUNTED_MS }
            val peak = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Days played this week: ${played.size} of 7", color = grey, fontSize = 13.sp)
                if (played.isNotEmpty()) Text("Average on those days: ${minutesText(played.sum() / played.size)} minutes", color = grey, fontSize = 13.sp)
                if (peak != null) Text("You listen most around ${hourName(peak)}", color = grey, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiniReplayScreen(
    contentPadding: PaddingValues,
    listState: LazyListState,
    onPlaySong: (Song) -> Unit,
    onOpenHistory: () -> Unit,
    onPlayStory: (ReplayPeriod) -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    var period by rememberSaveable { mutableStateOf(ReplayPeriod.THIS_MONTH) }
    var summary by remember { mutableStateOf<ReplaySummary?>(null) }
    LaunchedEffect(period) { summary = ListeningStats.summary(period) }
    val s = summary?.takeIf { it.period == period }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        // Wrapped onto a second line where needed, so no period is ever cut at the edge.
        item {
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReplayPeriod.entries.forEach { p ->
                    Text(
                        p.chip, color = if (p == period) MaterialTheme.colorScheme.background else ink, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(CircleShape).background(if (p == period) ink else ink.copy(alpha = 0.07f))
                            .clickable { period = p }.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
        item { StoryCard(period, s) { onPlayStory(period) } }
        val songs = s?.songs.orEmpty().take(5)
        if (songs.isNotEmpty()) item { Heading("Top songs") }
        items(songs.size) { i ->
            val song = songs[i].song
            Ranked(i, song.title, song.artist, song.thumbnailUrl, round = false, share = songs[i].ms.toFloat() / songs.maxOf { it.ms }.coerceAtLeast(1)) { onPlaySong(song) }
        }
        val artists = s?.artists.orEmpty().take(5)
        if (artists.isNotEmpty()) item { Heading("Top artists") }
        items(artists.size) { i ->
            val a = artists[i]
            Ranked(i, a.title, "${a.ms / 60_000} minutes", a.artworkUrl, round = true, share = a.ms.toFloat() / artists.maxOf { it.ms }.coerceAtLeast(1), onClick = null)
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp).clickable(onClick = onOpenHistory).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Listening history", color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, null, tint = ink)
            }
        }
    }
}

/** The way into the slides: the period's covers fanned out, breathing, with a button to start. */
@Composable
private fun StoryCard(period: ReplayPeriod, s: ReplaySummary?, onPlay: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val ready = s != null && !s.isEmpty
    val covers = s?.songs.orEmpty().take(3).map { it.song.thumbnailUrl }
    var shown by remember(period) { mutableStateOf(false) }
    LaunchedEffect(period, ready) { if (ready) shown = true }
    val spread by animateFloatAsState(if (shown) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "spread")
    val pulse = rememberInfiniteTransition(label = "story")
    val float by pulse.animateFloat(-1f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    val minutes by animateIntAsState(if (shown) (s?.minutes ?: 0L).toInt() else 0, tween(900, easing = FastOutSlowInEasing), label = "minutes")

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp).clip(RoundedCornerShape(20.dp)).background(cardFace())
            .clickable(enabled = ready, onClick = onPlay).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            // Back covers first, so the top song lies over the others.
            listOf(1 to -1f, 2 to 1f, 0 to 0f).forEach { (at, side) ->
                val art = covers.getOrNull(at) ?: return@forEach
                AsyncImage(
                    art.artworkAt(544), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.graphicsLayer {
                        translationX = side * 78.dp.toPx() * spread
                        translationY = (if (side == 0f) float * 5f else -float * 3f).dp.toPx()
                        rotationZ = side * 10f * spread + float * 1.2f
                    }.size(if (side == 0f) 160.dp else 122.dp).clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = 0.08f)),
                )
            }
            if (covers.isEmpty()) Icon(Icons.Rounded.Replay, null, tint = grey, modifier = Modifier.size(72.dp))
        }
        Text(
            "Your Replay \u2022 ${period.chip}", color = ink, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            when {
                s == null -> "Getting it ready\u2026"
                s.isEmpty -> "Nothing played in this time yet."
                else -> "%,d".format(minutes) + " minutes \u2022 ${s.distinctSongs} songs \u2022 ${s.distinctArtists} artists"
            },
            color = grey, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
        if (ready) Row(
            Modifier.padding(top = 14.dp).graphicsLayer { scaleX = 1f + float * 0.02f; scaleY = scaleX }
                .clip(CircleShape).background(ink).clickable(onClick = onPlay).padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(20.dp))
            Text("Swipe through it", color = MaterialTheme.colorScheme.background, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** Artists by time listened, most first. */
@Composable
fun rememberTopArtists(): List<String> {
    val top by produceState(emptyList<String>()) { value = ListeningStats.summary(ReplayPeriod.ALL_TIME).artists.map { it.title } }
    return top
}

@Composable
private fun Heading(text: String) = Text(
    text, color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
)

@Composable
private fun Ranked(index: Int, title: String, line: String, art: String?, round: Boolean, share: Float, onClick: (() -> Unit)?) {
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fill by animateFloatAsState(if (shown) share.coerceIn(0.04f, 1f) else 0f, tween(700, delayMillis = index * 80, easing = FastOutSlowInEasing), label = "fill")
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${index + 1}", color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
        AsyncImage(
            art.artworkAt(226), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).clip(if (round) CircleShape else RoundedCornerShape(8.dp)).background(ink.copy(alpha = 0.08f)),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // How much of the listening this one had, beside the first.
            Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(ink.copy(alpha = 0.07f))) {
                Box(Modifier.fillMaxWidth(fill).height(4.dp).clip(CircleShape).background(accent.copy(alpha = 0.6f)))
            }
        }
    }
}
