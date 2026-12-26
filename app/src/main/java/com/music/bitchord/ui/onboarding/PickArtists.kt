package com.music.bitchord.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.ContentFilter
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.home.TasteArtists
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private val Ink = Color(0xFF141418)
private val Soft = Color(0xFFF0F0F2)
private val Blue = Color(0xFF3B5BA8)
private val Green = Color(0xFF7BD67B)
private const val NEEDED = 3

/** Artist pages found so far, by name; asked for a few at a time. */
private val faces = mutableStateMapOf<String, BrowseItem>()
private val askedFaces = mutableSetOf<String>()
private val turns = Semaphore(5)
private val looking = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

private fun fetchFace(name: String) {
    if (name in faces || !askedFaces.add(name)) return
    looking.launch {
        turns.withPermit {
            val rows = YtMusicRepository.search(name, SearchFilter.ARTISTS).getOrNull().orEmpty()
                .mapNotNull { (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ARTIST } }
            (rows.firstOrNull { it.title.equals(name, true) } ?: rows.firstOrNull())?.let { faces[name] = it }
        }
        if (name !in faces) askedFaces.remove(name)
    }
}

/** Artists listeners of [name] also like. */
private suspend fun alike(name: String): List<BrowseItem> {
    val id = faces[name]?.browseId ?: return emptyList()
    val page = YtMusicRepository.artistPage(id).getOrNull() ?: return emptyList()
    return page.sections.flatMap { it.items }
        .filter { it.videoId == null && it.browseId?.startsWith("UC") == true }
        .filterNot { ContentFilter.blocked(it.title, it.subtitle) || ContentFilter.foreign(it.title, it.title) }
        .map { BrowseItem(it.browseId!!, it.title, "", it.thumbnailUrl, BrowseType.ARTIST) }
}

/**
 * Audiomix: the first opening, before any sign-in: pick a kind of music, then at least three
 * artists. Each pick brings in more like them. The picks steer Home.
 */
@Composable
fun PickArtists() {
    var open by remember { mutableStateOf(TasteArtists.picked.isEmpty()) }
    var tuning by remember { mutableStateOf(false) }
    AnimatedVisibility(open, enter = fadeIn(tween(0)), exit = fadeOut(tween(450))) {
        BackHandler {}
        val chosen = remember { mutableStateListOf<String>() }
        Box(Modifier.fillMaxSize().background(Color.White).pointerInput(Unit) { detectTapGestures {} }) {
            if (tuning) {
                Tuning(chosen.toList()) {
                    open = false
                }
            } else {
                Picking(chosen) {
                    TasteArtists.pick(chosen.toList())
                    tuning = true
                }
            }
        }
    }
}

@Composable
private fun Picking(chosen: MutableList<String>, onDone: () -> Unit) {
    var kind by remember { mutableStateOf<String?>(null) }
    var typed by remember { mutableStateOf("") }
    val found = remember { mutableStateListOf<String>() }
    /** What each pick brought in, shown right under the row it was tapped in. */
    val brought = remember { mutableStateMapOf<String, List<String>>() }
    val scope = rememberCoroutineScope()
    var stuck by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(12_000)
        stuck = faces.isEmpty()
    }
    LaunchedEffect(typed) {
        found.clear()
        if (typed.isBlank()) return@LaunchedEffect
        delay(350)
        YtMusicRepository.search(typed, SearchFilter.ARTISTS).getOrNull().orEmpty()
            .mapNotNull { (it as? SearchResult.Browse)?.item?.takeIf { b -> b.type == BrowseType.ARTIST } }
            .take(18).forEach { faces[it.title] = it; if (it.title !in found) found.add(it.title) }
    }
    val base = remember(kind) {
        val rows = TasteArtists.kinds.filter { kind == null || it.first == kind }.map { it.second }
        // "All" takes turns between the kinds.
        (0 until (rows.maxOfOrNull { it.size } ?: 0)).flatMap { i -> rows.mapNotNull { it.getOrNull(i) } }.distinct()
    }
    val shown = if (typed.isNotBlank()) {
        found.toList()
    } else {
        val out = base.toMutableList()
        brought.forEach { (from, more) ->
            val at = out.indexOf(from)
            if (at >= 0) out.addAll(minOf(out.size, (at / 3 + 1) * 3), more.filter { it !in out })
        }
        out.distinct()
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Text(
            "Start by choosing at least $NEEDED artists",
            color = Ink, fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
        )
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(CircleShape).background(Soft).padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(com.music.bitchord.ui.icons.PrismGlyphs.Search, null, tint = Ink.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
            Box(Modifier.padding(start = 10.dp).weight(1f)) {
                if (typed.isEmpty()) Text("Find an artist", color = Ink.copy(alpha = 0.55f), fontSize = 16.sp)
                BasicTextField(typed, { typed = it }, singleLine = true, textStyle = TextStyle(color = Ink, fontSize = 16.sp), cursorBrush = SolidColor(Blue), modifier = Modifier.fillMaxWidth())
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf<String?>(null) + TasteArtists.kinds.map { it.first }) { name ->
                val on = kind == name
                val fill by animateColorAsState(if (on) Blue else Soft, label = "kind")
                Text(
                    name ?: "All", color = if (on) Color.White else Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).background(fill).clickable { kind = name; typed = "" }.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            LazyVerticalGrid(
                GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(shown, key = { it }) { name ->
                    Face(
                        name, name in chosen,
                        Modifier.animateItem(fadeInSpec = tween(450), placementSpec = spring(stiffness = Spring.StiffnessLow)),
                    ) {
                        if (name in chosen) {
                            chosen.remove(name)
                        } else {
                            chosen.add(name)
                            scope.launch {
                                val near = alike(name).filter { it.title !in base && brought.values.none { more -> it.title in more } }.take(6)
                                near.forEach { faces[it.title] = it }
                                if (near.isNotEmpty()) brought[name] = near.map { it.title }
                            }
                        }
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                chosen.size >= NEEDED,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White))).padding(16.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth().clip(CircleShape).background(Blue).clickable(onClick = onDone).padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Continue", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                }
            }
            // With no internet the pictures never come; don't hold the listener here.
            if (stuck && faces.isEmpty()) {
                Text(
                    "Skip for now", color = Blue, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomCenter).clickable {
                        chosen.clear()
                        chosen.addAll(base.take(NEEDED))
                        onDone()
                    }.padding(24.dp),
                )
            }
        }
    }
}

@Composable
private fun Face(name: String, on: Boolean, modifier: Modifier, tap: () -> Unit) {
    LaunchedEffect(name) { fetchFace(name) }
    val pop by animateFloatAsState(if (on) 0.92f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "pop")
    Column(
        modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = tap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).scale(pop)) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Soft)) {
                AsyncImage(faces[name]?.thumbnailUrl.artworkAt(360), name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            androidx.compose.animation.AnimatedVisibility(on, enter = fadeIn() + androidx.compose.animation.scaleIn(), exit = fadeOut() + androidx.compose.animation.scaleOut(), modifier = Modifier.align(Alignment.TopEnd)) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) {
                    Icon(com.music.bitchord.ui.icons.PrismGlyphs.Check, "Chosen", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            name, color = Ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** A short pause on the picked faces while Home is made ready. */
@Composable
private fun Tuning(chosen: List<String>, done: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3_000)
        done()
    }
    val drift = rememberInfiniteTransition(label = "tune")
    val glow by drift.animateFloat(0f, 1f, infiniteRepeatable(tween(1_600), RepeatMode.Reverse), label = "glow")
    val slide by drift.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "slide")
    val top = androidx.compose.ui.graphics.lerp(Color(0xFFFFE1D6), Color(0xFFFFD3E4), glow)
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, Color.White))),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val round = List(6) { chosen }.flatten()
        val each = 108.dp
        Box(Modifier.fillMaxWidth().height(96.dp)) {
            Row(
                Modifier.requiredWidth(each * round.size).offset(x = each * chosen.size * (1f - slide) - each * chosen.size),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                round.forEach { name ->
                    AsyncImage(faces[name]?.thumbnailUrl.artworkAt(240), null, Modifier.size(96.dp).clip(CircleShape).background(Soft), contentScale = ContentScale.Crop)
                }
            }
        }
        Spacer(Modifier.height(36.dp))
        Text(
            "Just a moment while we tune your Home to your taste\u2026", color = Ink, fontSize = 18.sp, lineHeight = 24.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 40.dp),
        )
    }
}
