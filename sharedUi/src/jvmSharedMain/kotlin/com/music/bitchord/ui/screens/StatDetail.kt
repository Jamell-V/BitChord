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

/** Things worth knowing about artists in the library, each tied to the artist it is about. */
private val CuratedFacts: List<Pair<String, String>> = listOf(
    "george strait" to "George Strait is the only artist in music history with a Top 10 hit every year for 30 years in a row.",
    "george strait" to "George Strait has racked up a record 60 No. 1 hits on the country charts.",
    "alan jackson" to "At the 1999 CMA Awards, Alan Jackson cut his own performance short to sing George Jones's \u201CChoices\u201D, after organisers had trimmed Jones's slot to just 90 seconds.",
    "alan jackson" to "Alan Jackson grew up in a converted tool shed on his grandparents' land, with no running water.",
    "alan jackson" to "Alan Jackson was given his first guitar at 16, late for a country star. He says he never saw himself as musical as a kid.",
    "alan jackson" to "Alan Jackson wears his cowboy hat partly to hide a forehead scar from running through a glass door as a teenager.",
    "george jones" to "George Jones got the nickname \u201CPossum\u201D after two Nashville DJs joked that his album photo looked like one. He later named a song and a nightclub after it.",
    "george jones" to "George Jones once drove a lawn mower to a bar roughly 10 miles away to get a drink, after his wife hid the car keys.",
    "george jones" to "George Jones thought \u201CHe Stopped Loving Her Today\u201D was far too morbid and predicted it would never sell. It became his signature song.",
    "george jones" to "When his label pushed George Jones to try rockabilly, he agreed only if the records were credited to \u201CThumper\u201D Jones.",
    "brooks" to "Kix Brooks was born Leon Eric Brooks III. He got the nickname Kix for kicking so much before he was born.",
    "brooks" to "Ronnie Dunn planned to become a Baptist minister, until he was expelled from Abilene Christian University for playing music in bars.",
    "brooks" to "Before Nashville, Kix Brooks worked on the Alaska pipeline and played ski resorts in Maine.",
    "brooks" to "Brooks & Dunn's \u201CBoot Scootin' Boogie\u201D, a cover of an Asleep at the Wheel song, kicked off a line-dancing craze across America in the 1990s.",
    "brooks" to "Brooks & Dunn wrote their album notes as two fictional cowboys, Slim and Howdy.",
    "zach top" to "Zach Top is left-handed, and played the guitar he got at age 3 backwards without knowing any better.",
    "zach top" to "Zach Top started a family bluegrass band called Top String when he was just 7 years old.",
    "zach top" to "Zach Top grew up on a ranch in Sunnyside, Washington, a long way from the South, yet his country drawl sounds completely natural.",
    "zach top" to "Before his music took off, Zach Top thought he was going to be a mechanical engineer.",
    "tammy wynette" to "Tammy Wynette said she wrote \u201CStand By Your Man\u201D in about 15 minutes, then spent years defending it.",
    "tammy wynette" to "When Tammy Wynette first played \u201CStand By Your Man\u201D for George Jones, who she married the next year, he told her he didn't care for it.",
    "tammy wynette" to "\u201CStand By Your Man\u201D needed five UK releases before it finally reached No. 1 there in 1975.",
    "tammy wynette" to "A cabaret singer murders \u201CStand By Your Man\u201D in the 1995 James Bond film GoldenEye.",
)

/**
 * Interesting things to know, only: curated facts about the artists you play
 * (so they follow your taste), plus whatever was fetched online (the Billboard
 * chart leader). The order changes each day, and nothing here is a statistic
 * about you.
 */
internal fun didYouKnow(d: YearInMusic, online: List<String> = emptyList()): List<String> {
    val mine = (d.artistList.map { it.name } + d.songList.map { it.artist }).map { it.lowercase() }
    val tailored = CuratedFacts.filter { (k, _) -> mine.any { k in it } }
    val pool = (if (tailored.size >= 4) tailored else CuratedFacts).map { it.second }
    val day = java.time.LocalDate.now().toEpochDay()
    val a = pool.shuffled(java.util.Random(day))
    val b = online.shuffled(java.util.Random(day + 1))
    val merged = ArrayList<String>()
    var i = 0
    while (i < maxOf(a.size, b.size)) {
        b.getOrNull(i)?.let { merged.add(it) }
        a.getOrNull(i)?.let { merged.add(it) }
        i++
    }
    return merged
}

@Composable
internal fun FactsCard(data: YearInMusic, onClick: () -> Unit, k: Float) {
    val accent = accentFor(data.topArtistCover ?: data.topSongCover)
    val online by com.music.bitchord.ui.OnlineFacts.facts.collectAsState()
    val facts = remember(data, online) { didYouKnow(data, online) }
    // Audiomix: each time the card comes up it starts on a fact not shown yet,
    // and a tap moves to the next one.
    var at by remember { mutableIntStateOf(FactCursor.take()) }
    LaunchedEffect(facts) {
        while (facts.size > 1) {
            kotlinx.coroutines.delay(8000)
            at = FactCursor.take()
        }
    }
    StatShell(null, accent, { at = FactCursor.take() }, k) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.clip(CircleShape).background(accent.copy(alpha = 0.18f)).padding(horizontal = 18.dp, vertical = 9.dp),
            ) { Text("Did you know", color = accent, fontWeight = FontWeight.Black, fontSize = (15f * k).coerceAtLeast(13f).sp, maxLines = 1) }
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
        }
    }
}



/** Audiomix: where the Did you know facts are up to, shared by every card that shows them. */
internal object FactCursor {
    private var next = kotlin.random.Random.nextInt(0, 10_000)
    fun take(): Int = next++
}
