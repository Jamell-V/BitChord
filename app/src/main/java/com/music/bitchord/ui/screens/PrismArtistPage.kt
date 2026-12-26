package com.music.bitchord.ui.screens

// Audiomix: the artist page, ported from Prism Music (GPL-3.0, https://github.com/yigder/Prism),
// ui/screens/ArtistScreen.kt and ui/theme/ArtistType.kt.

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SubscriptionState
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.model.playingRowMatcher
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.detailSkeleton
import com.music.bitchord.ui.components.fittedWidth
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.theme.ArtworkPalette
import java.io.File

/* ---------- Prism's signature letterings ---------- */

private enum class Effect { NONE, OUTLINE, GLOW, GRADIENT }

private data class Lettering(
    val key: String, val label: String, val family: FontFamily, val weight: FontWeight,
    val size: Float, val tracking: Float = -0.02f, val caps: Boolean = false, val italic: Boolean = false,
    val lineHeight: Float = 1.1f, val effect: Effect = Effect.NONE,
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun face(fallback: FontFamily, weight: FontWeight, vararg files: String, axes: FontVariation.Settings? = null): FontFamily {
    val file = files.map(::File).firstOrNull { it.canRead() } ?: return fallback
    return runCatching {
        FontFamily(if (axes != null && Build.VERSION.SDK_INT >= 26) Font(file, weight, FontStyle.Normal, axes) else Font(file, weight))
    }.getOrDefault(fallback)
}

private fun system(name: String) = arrayOf("/product/fonts/$name", "/system/fonts/$name")

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val letterings: List<Lettering> by lazy {
    val flex = system("GoogleSansFlex-Regular.ttf")
    val roboto = arrayOf("/system/fonts/Roboto-Regular.ttf")
    fun wide(w: Float) = FontVariation.Settings(FontVariation.weight(1000), FontVariation.width(w))
    val sans = FontFamily.SansSerif
    val serifFace = face(FontFamily.Serif, FontWeight.SemiBold, *system("Fraunces-SemiBold.ttf"))
    val roundFace = face(sans, FontWeight.ExtraBold, *flex, axes = FontVariation.Settings(FontVariation.weight(850), FontVariation.Setting("ROND", 100f)))
    val extendedFace = face(sans, FontWeight.Black, *roboto, axes = wide(151f))
    listOf(
        Lettering("standard", "Standard", face(sans, FontWeight.Bold, *flex, axes = FontVariation.Settings(FontVariation.weight(760))), FontWeight.Bold, 38f),
        Lettering("autograph", "Autograph", FontFamily.Cursive, FontWeight.Bold, 60f, 0f, lineHeight = 1.05f),
        Lettering("serif", "Display serif", serifFace, FontWeight.SemiBold, 46f),
        Lettering("gradient", "Gradient", serifFace, FontWeight.SemiBold, 50f, effect = Effect.GRADIENT),
        Lettering("elegant", "Elegant", face(FontFamily.Serif, FontWeight.Normal, *system("Lustria-Regular.ttf")), FontWeight.Normal, 34f, 0.08f, caps = true, lineHeight = 1.05f),
        Lettering("italic", "Italic serif", FontFamily.Serif, FontWeight.Bold, 44f, italic = true),
        Lettering("rounded", "Rounded", roundFace, FontWeight.ExtraBold, 46f, -0.03f),
        Lettering("neon", "Neon", roundFace, FontWeight.ExtraBold, 46f, effect = Effect.GLOW),
        Lettering("slab", "Slab", face(FontFamily.Serif, FontWeight.SemiBold, *system("ZillaSlab-SemiBold.ttf")), FontWeight.SemiBold, 48f, -0.01f),
        Lettering("smallcaps", "Small caps", face(sans, FontWeight.Normal, "/system/fonts/CarroisGothicSC-Regular.ttf"), FontWeight.Normal, 44f, 0.04f),
        Lettering("typewriter", "Typewriter", face(FontFamily.Monospace, FontWeight.Normal, "/system/fonts/CutiveMono.ttf"), FontWeight.Normal, 40f, -0.03f),
        Lettering("condensed", "Condensed", face(sans, FontWeight.Black, *roboto, axes = wide(75f)), FontWeight.Black, 56f, 0f, caps = true, lineHeight = 0.95f),
        Lettering("poster", "Poster", face(sans, FontWeight.ExtraBold, *system("BigShouldersText-ExtraBold.ttf")), FontWeight.ExtraBold, 56f, 0.01f, caps = true, lineHeight = 0.95f),
        Lettering("extended", "Extended", extendedFace, FontWeight.Black, 34f, caps = true),
        Lettering("outline", "Outline", extendedFace, FontWeight.Black, 38f, caps = true, effect = Effect.OUTLINE),
    )
}

/** The listener's pick wins; artists past two million get one of their own, everyone else the standard headline. */
private fun letteringFor(id: String, audience: Long, chosen: String?): Lettering {
    letterings.firstOrNull { it.key == chosen }?.let { return it }
    if (audience < 2_000_000L) return letterings.first()
    val options = listOf("serif", "rounded", "condensed", "extended")
    val key = options[Math.floorMod(id.hashCode(), options.size)]
    return letterings.first { it.key == key }
}

private fun audienceOf(text: String?): Long {
    val match = Regex("([0-9]+(?:[.,][0-9]+)?)\\s*([KMB])?", RegexOption.IGNORE_CASE).find(text ?: return 0) ?: return 0
    val number = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return 0
    val unit = when (match.groupValues[2].uppercase()) { "K" -> 1e3; "M" -> 1e6; "B" -> 1e9; else -> 1.0 }
    return (number * unit).toLong()
}

@Composable
private fun Signature(name: String, type: Lettering, ink: Color, accent: Color, size: Float, modifier: Modifier, maxLines: Int = 2) {
    var scale by remember(name, type.key, size) { mutableFloatStateOf(1f) }
    var fits by remember(name, type.key, size) { mutableStateOf(false) }
    // The letters are wiped in from the left, as Prism does.
    val reveal = remember(name, type.key) { Animatable(0f) }
    LaunchedEffect(fits, type.key) { if (fits) reveal.animateTo(1f, tween(1_300, easing = FastOutSlowInEasing)) }
    var style = TextStyle(
        fontFamily = type.family, fontWeight = type.weight, fontSize = (size * scale).sp,
        fontStyle = if (type.italic) FontStyle.Italic else FontStyle.Normal,
        letterSpacing = type.tracking.em, lineHeight = (size * scale * type.lineHeight).sp,
        textAlign = TextAlign.Center, color = ink,
    )
    style = when (type.effect) {
        Effect.GLOW -> style.copy(shadow = Shadow(accent, blurRadius = 36f))
        Effect.GRADIENT -> style.copy(brush = Brush.horizontalGradient(listOf(accent, ink, accent)))
        Effect.OUTLINE -> style.copy(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
        Effect.NONE -> style
    }
    Text(
        if (type.caps) name.uppercase() else name,
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                if (!fits) return@drawWithContent
                drawContent()
                val r = reveal.value
                if (r < 1f) {
                    val edge = this.size.width * 0.16f
                    val x = -edge + (this.size.width + 2 * edge) * r
                    drawRect(Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = x - edge, endX = x), blendMode = BlendMode.DstIn)
                }
            },
        maxLines = maxLines,
        style = style,
        onTextLayout = { r ->
            if ((r.hasVisualOverflow || (r.lineCount == 2 && name.length < 12 && maxLines > 1)) && scale > 0.45f) scale *= 0.9f
            else fits = true
        },
    )
}

/* ---------- the page ---------- */

private fun Modifier.dissolveBottom(start: Float = 0.5f): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(0f to Color.Black, start to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
    }

/** See-through fill with a light top edge: Prism's frosted pane. */
@Composable
private fun Modifier.frost(dark: Boolean, shape: androidx.compose.ui.graphics.Shape, strength: Float = 1f): Modifier =
    clip(shape).background(Color.White.copy(alpha = (if (dark) 0.10f else 0.55f) * strength))
        .border(0.7.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.7f), Color.White.copy(alpha = 0.02f))), shape)

private fun releaseYear(item: ShelfItem): Int? = Regex("\\b(19|20)\\d{2}\\b").find(item.subtitle)?.value?.toIntOrNull()

/** Prism's shelf order: albums, singles, live, appears on, playlists, anything else, similar artists. Videos are left out. */
private fun shelfPlace(title: String): Int {
    val t = title.lowercase()
    return when {
        t.startsWith("album") -> 0
        "single" in t || t == "eps" -> 1
        "live" in t -> 2
        "featured" in t || "appears" in t -> 3
        t.startsWith("playlist") -> 4
        "like" in t || "similar" in t || "related" in t -> 9
        else -> 5
    }
}

private fun lettersPrefs(context: Context) = context.getSharedPreferences("artist_lettering", Context.MODE_PRIVATE)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun PrismArtistPage(
    page: DetailPage,
    palette: ArtworkPalette,
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onPlay: (List<Song>) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShowAll: (HomeShelf) -> Unit,
    subscription: SubscriptionState?,
    onToggleSubscription: (() -> Unit)?,
) {
    val context = LocalContext.current
    val ink = palette.onBackground
    val soft = palette.onBackgroundVariant
    val dark = palette.background.luminance() < 0.5f
    val audienceText = page.monthlyListenerCount ?: page.subscriberCountText
    var chosen by remember(page.browseId) { mutableStateOf(lettersPrefs(context).getString(page.browseId, null)) }
    val type = letteringFor(page.browseId, audienceOf(audienceText), chosen)
    var info by remember(page.browseId) { mutableStateOf(false) }
    var picking by remember(page.browseId) { mutableStateOf(false) }

    val shelves = remember(page.sections) {
        page.sections.filterNot { it.title.contains("video", ignoreCase = true) }.sortedBy { shelfPlace(it.title) }
    }
    val latest = remember(page.sections) {
        page.sections.flatMap { it.items }.filter { it.browseId?.startsWith("MPRE") == true }.maxByOrNull { releaseYear(it) ?: 0 }
    }
    // The latest release's own songs, for its track count, running time and play button.
    var release by remember(latest?.browseId) { mutableStateOf<List<Song>?>(null) }
    LaunchedEffect(latest?.browseId) {
        latest?.browseId?.let { release = YtMusicRepository.browseSongs(it).getOrNull()?.songs }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val heroHeight = minOf(maxWidth * 1.1f, maxHeight * 0.6f)
        val pageWidth = maxWidth
        // The photo's colours carry on down the page.
        AsyncImage(
            model = page.thumbnailUrl.artworkAt(120), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(heroHeight * 2).dissolveBottom(0.35f).alpha(0.45f).blur(60.dp),
        )
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding + 32.dp)) {
            item(key = "header") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    com.music.bitchord.ui.components.PictureHold("cover:${page.browseId}", what = "artist photo") {
                        Box(Modifier.fillMaxWidth().height(heroHeight)) {
                            fun scrolled() = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 0f
                            Box(Modifier.matchParentSize().dissolveBottom(0.5f)) {
                                AsyncImage(
                                    model = page.thumbnailUrl.artworkAt(HEADER_ART_PX * 2), contentDescription = page.title, contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().graphicsLayer { translationY = scrolled() * 0.5f },
                                )
                            }
                            Box(Modifier.fillMaxWidth().height(130.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent))))
                            Column(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 2.dp).graphicsLayer {
                                    val s = scrolled()
                                    translationY = s * 0.5f
                                    alpha = (1f - s / (heroHeight.toPx() * 0.8f)).coerceIn(0f, 1f)
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Signature(
                                    page.title, type, ink, palette.accent, type.size,
                                    Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 4.dp)
                                        .combinedClickable(onClick = {}, onLongClick = { picking = true }),
                                )
                                audienceText?.let {
                                    Text(it, color = soft, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeroButton(Icons.Rounded.Info, "About ${page.title}", ink, dark) { info = true }
                        val playFill = if (dark) Color.White else ink
                        val playInk = if (dark) Color.Black else palette.background
                        Row(
                            Modifier.height(50.dp).width(146.dp).clip(RoundedCornerShape(25.dp)).background(playFill)
                                .clickable { if (songs.isNotEmpty()) onPlay(songs) },
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = playInk, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play", color = playInk, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        }
                        HeroButton(BitChordIcons.Shuffle, "Shuffle", ink, dark) { if (songs.isNotEmpty()) onShuffle(songs) }
                        if (subscription != null) HeroButton(
                            if (subscription.subscribed) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            if (subscription.subscribed) "Unfollow" else "Follow",
                            if (subscription.subscribed) palette.accent else ink, dark,
                        ) { onToggleSubscription?.invoke() }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            if (latest != null) item(key = "latest") {
                Spotlight(latest, release, palette, dark, onOpen = { onItemClick(latest) }, onPlay = { release?.let { if (it.isNotEmpty()) onPlay(it) else onItemClick(latest) } ?: onItemClick(latest) })
            }

            when (val state = page.songs) {
                is UiState.Loading -> detailSkeleton(true)
                is UiState.Error -> item(key = "error") { MessageState(state.message) }
                is UiState.Success -> if (state.data.isNotEmpty()) item(key = "top-songs") {
                    val top = state.data.take(20)
                    val current = playingRowMatcher(top, currentSong)
                    Header("Top songs", ink, soft, null)
                    val columns = rememberLazyListState()
                    val column = pageWidth - 40.dp
                    LazyRow(
                        state = columns, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp),
                        flingBehavior = rememberSnapFlingBehavior(snapPosition = androidx.compose.foundation.gestures.snapping.SnapPosition.Start, lazyListState = columns),
                    ) {
                        items(top.chunked(4)) { four ->
                            Column(Modifier.width(column)) {
                                four.forEachIndexed { index, song ->
                                    com.music.bitchord.ui.podcasts.WarmWhileShown(song.videoId)
                                    Row(
                                        Modifier.fillMaxWidth().combinedClickable(onClick = { onSongClick(top, top.indexOf(song)) }, onLongClick = { onSongLongPress(song) }).padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Art(song.thumbnailUrl, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(song.title, color = if (current(song) && isPlaying) palette.accent else ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(song.albumName ?: song.artist, color = soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(
                                            Icons.Rounded.MoreHoriz, "More", tint = soft,
                                            modifier = Modifier.size(36.dp).clip(CircleShape).clickable { onSongLongPress(song) }.padding(7.dp),
                                        )
                                    }
                                    if (index < four.lastIndex) HorizontalDivider(Modifier.padding(start = 60.dp), color = ink.copy(alpha = 0.08f))
                                }
                            }
                        }
                    }
                }
            }

            shelves.forEach { shelf ->
                item(key = "shelf-${shelf.title}") {
                    val place = shelfPlace(shelf.title)
                    val round = place == 9
                    val more = shelf.items.size > 5
                    val title = when (place) { 3 -> "Appears on"; 9 -> "Similar artists"; else -> shelf.title }
                    Header(title, ink, soft, if (more) ({ onShowAll(shelf) }) else null)
                    ShelfRow(state = rememberLazyListState(), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(if (more) shelf.items.take(10) else shelf.items) { item ->
                            // Whole cards only: the width is fitted to the screen.
                            val width = fittedWidth(when (place) { 0 -> 168.dp; 1 -> 140.dp; 9 -> 128.dp; else -> 150.dp })
                            Column(
                                Modifier.width(width).combinedClickable(onClick = { onItemClick(item) }, onLongClick = { onItemLongPress?.invoke(item) }),
                                horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
                            ) {
                                Art(item.thumbnailUrl, Modifier.size(width).clip(if (round) CircleShape else RoundedCornerShape(12.dp)))
                                Spacer(Modifier.height(6.dp))
                                Text(item.title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = if (round) TextAlign.Center else TextAlign.Start)
                                val line = if (round) item.subtitle else releaseYear(item)?.toString() ?: item.subtitle
                                if (line.isNotBlank()) Text(line, color = soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            item(key = "about") {
                AboutCard(page, shelves, palette, dark) { info = true }
            }
        }
    }

    if (info) ModalBottomSheet(onDismissRequest = { info = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            val scheme = MaterialTheme.colorScheme
            Text(page.title, color = scheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            facts(page, shelves).forEach { (label, value) ->
                Spacer(Modifier.height(14.dp))
                Text(label, color = scheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(value, color = scheme.onSurface, fontSize = 15.sp)
            }
            page.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(18.dp))
                Text(it, color = scheme.onSurface, fontSize = 14.sp, lineHeight = 20.sp)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Change name lettering", color = scheme.primary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { info = false; picking = true }.padding(vertical = 10.dp),
            )
            if (page.browseId.startsWith("UC")) Text(
                "Share artist", color = scheme.primary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        this.type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/channel/${page.browseId}")
                    }
                    context.startActivity(Intent.createChooser(send, page.title))
                }.padding(vertical = 10.dp),
            )
        }
    }

    if (picking) ModalBottomSheet(onDismissRequest = { picking = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            val scheme = MaterialTheme.colorScheme
            fun pick(key: String?) {
                chosen = key
                lettersPrefs(context).edit().apply { if (key == null) remove(page.browseId) else putString(page.browseId, key) }.apply()
                picking = false
            }
            Text("Automatic", color = scheme.primary, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable { pick(null) }.padding(vertical = 14.dp))
            letterings.forEach { option ->
                Column(Modifier.fillMaxWidth().clickable { pick(option.key) }.padding(vertical = 10.dp)) {
                    Text(option.label, color = scheme.onSurfaceVariant, fontSize = 12.sp)
                    Signature(page.title, option, scheme.onSurface, scheme.primary, minOf(option.size * 0.6f, 32f), Modifier.fillMaxWidth(), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Art(url: String?, modifier: Modifier) {
    AsyncImage(model = url.artworkAt(544), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.background(Color.Gray.copy(alpha = 0.2f)))
}

@Composable
private fun HeroButton(icon: ImageVector, label: String, tint: Color, dark: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(50.dp).frost(dark, CircleShape, 1.5f).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Header(title: String, ink: Color, soft: Color, onMore: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onMore != null) Modifier.clickable(onClick = onMore) else Modifier)
            .padding(start = 20.dp, end = 12.dp, top = 26.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = ink, fontSize = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (onMore != null) Icon(Icons.Rounded.ChevronRight, "See all", tint = soft, modifier = Modifier.size(26.dp))
    }
}

/** The latest release in a frosted card of its own. */
@Composable
private fun Spotlight(item: ShelfItem, songs: List<Song>?, palette: ArtworkPalette, dark: Boolean, onOpen: () -> Unit, onPlay: () -> Unit) {
    val year = releaseYear(item)
    val kind = item.subtitle.split(" • ", " · ").firstOrNull { it in setOf("Single", "EP", "Album") } ?: "Album"
    val minutes = songs.orEmpty().sumOf { it.durationMillis() } / 60_000
    val details = listOfNotNull(
        year?.toString(), kind,
        songs?.takeIf { it.isNotEmpty() }?.let { if (it.size == 1) "1 song" else "${it.size} songs" },
        minutes.takeIf { it > 0 }?.let { "$it min" },
    ).joinToString(" · ")
    val thisYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp).fillMaxWidth().frost(dark, RoundedCornerShape(22.dp)).clickable(onClick = onOpen).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(item.thumbnailUrl, Modifier.size(112.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(if (year == thisYear) "NEW RELEASE" else "LATEST RELEASE", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(item.title, color = palette.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(details, color = palette.onBackgroundVariant, fontSize = 13.sp, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(8.dp))
        val ring = Brush.sweepGradient(listOf(Color(0xFFE4575C), Color(0xFFE8B84B), Color(0xFF5CC58A), Color(0xFF4F8FE8), Color(0xFFA56BE0), Color(0xFFE4575C)))
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(palette.onBackground).border(1.5.dp, ring, CircleShape).clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.PlayArrow, "Play ${item.title}", tint = palette.background) }
    }
}

private fun facts(page: DetailPage, shelves: List<HomeShelf>): List<Pair<String, String>> {
    val releases = shelves.filter { shelfPlace(it.title) <= 1 }.joinToString(" · ") { "${it.items.size} ${it.title.lowercase()}" }
    return listOfNotNull(
        page.monthlyListenerCount?.let { "LISTENERS" to it },
        page.subscriberCountText?.let { "SUBSCRIBERS" to it },
        releases.takeIf { it.isNotEmpty() }?.let { "RELEASES" to it },
    )
}

@Composable
private fun AboutCard(page: DetailPage, shelves: List<HomeShelf>, palette: ArtworkPalette, dark: Boolean, onMore: () -> Unit) {
    val facts = facts(page, shelves)
    val bio = page.description?.takeIf { it.isNotBlank() }
    if (facts.isEmpty() && bio == null) return
    Column(Modifier.fillMaxWidth()) {
        Text("About ${page.title}", color = palette.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp))
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().frost(dark, RoundedCornerShape(22.dp)).clickable(onClick = onMore).padding(16.dp)) {
            if (bio != null) {
                Text(bio, color = palette.onBackground, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text("MORE", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
            }
            facts.forEachIndexed { index, (label, value) ->
                if (index > 0 || bio != null) HorizontalDivider(color = palette.onBackground.copy(alpha = 0.12f))
                Text(label, color = palette.onBackgroundVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp))
                Text(value, color = palette.onBackground, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
            }
        }
    }
}
