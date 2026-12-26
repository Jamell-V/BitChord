package com.music.bitchord.ui.discover

import androidx.compose.foundation.layout.windowInsetsPadding
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ClippingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import coil3.compose.AsyncImage
import com.music.bitchord.data.Http
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.stats.ListeningStats
import com.music.bitchord.data.stats.NewToYou
import com.music.bitchord.data.stats.ReplayPeriod
import com.music.bitchord.data.stats.SmartMix
import com.music.bitchord.data.stats.TasteMemory
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.playback.ChunkedDataSource
import com.music.bitchord.ui.replay.year.BestParts
import com.music.bitchord.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.sin

/**
 * Audiomix Discover, laid out after Spotify's song feed: rounded colour cards that take
 * their colour from the cover, the cover in the middle with live sound bars either side,
 * the artist with Follow and Share, tags, and the song in a bar with its add button.
 * Swipe up for the next song, sideways for another feed. Every song is one the listener
 * has never played, never seen in Discover and not liked; each plays its best 30 seconds
 * and then the feed moves on by itself.
 *
 * The clip player follows Prism's swipe feed (github.com/Yigder/Prism, GPL-3.0-or-later).
 */
@Composable
fun DiscoverHost(
    controller: MediaController?,
    isLiked: (String) -> Boolean,
    onLike: (Song) -> Unit,
    onQueue: (Song) -> Unit,
    onPlayFull: (List<Song>, Int) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
) {
    val open by DiscoverEntry.open.collectAsState()
    val refresh by DiscoverEntry.refresh.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { DiscoverSeen.init(context.applicationContext) }
    // Ready before it is opened: found in the background as the app starts, again on each
    // refresh of Explore and after each visit, with the first cards' links and best parts.
    LaunchedEffect(refresh, open) { if (!open) DiscoverSongs.preload(context.applicationContext, fresh = refresh > 0) }
    if (!open) return
    val close = { DiscoverEntry.open.value = false; DiscoverSongs.used() }
    BackHandler(onBack = close)
    LaunchedEffect(Unit) { controller?.pause() }
    DiscoverFeed(close, isLiked, onLike, onQueue, { id, name -> close(); onOpenArtist(id, name) }) { list, i -> close(); onPlayFull(list, i) }
}

/** One feed: a tag, and its songs as they are found. */
private class Feed(val tag: String, val find: suspend () -> List<Song>) {
    val songs = mutableStateListOf<Song>()
    var index by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var tried by mutableStateOf(false)
    var advance by mutableIntStateOf(0)
}

@Composable
private fun DiscoverFeed(
    onClose: () -> Unit,
    isLiked: (String) -> Boolean,
    onLike: (Song) -> Unit,
    onQueue: (Song) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onPlayFull: (List<Song>, Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snippet = remember { SnippetPlayer(context.applicationContext, scope) }
    DisposableEffect(Unit) { onDispose { snippet.release() } }
    val shown = remember { HashSet<String>() }

    // Only songs never played, never shown in Discover, not liked, and not in another feed.
    suspend fun fresh(found: List<Song>): List<Song> {
        val idx = runCatching { NewToYou.index() }.getOrNull()
        return found.distinctBy { it.videoId }.filter { s ->
            s.videoId !in shown && !DiscoverSeen.has(s.videoId) && !isLiked(s.videoId) &&
                (idx == null || !NewToYou.isHeard(s, idx)) && TasteMemory.skips(s.videoId) == 0
        }.also { list -> shown += list.map { it.videoId } }
    }

    // The feeds found ahead of time ([DiscoverSongs.preload]), so cards are on screen at
    // once; if they are still being found, Discover waits for them rather than starting
    // over. Each feed still finds more as it runs low.
    val feeds = remember {
        mutableStateListOf(Feed("#made for you") { fresh(withTimeoutOrNull(30_000) { SmartMix.build(80).getOrNull() }.orEmpty()) })
    }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val ready = DiscoverSongs.awaitReady(context.applicationContext)
        fun usable(list: List<Song>) = list.filter { !isLiked(it.videoId) && it.videoId !in shown }.also { l -> shown += l.map { it.videoId } }
        ready.firstOrNull { it.seed == null }?.songs?.let { feeds[0].songs.addAll(usable(it)) }
        val others = ready.filter { it.seed != null }.ifEmpty { DiscoverSongs.artistFeeds() }
        others.forEach { r ->
            val f = Feed(r.tag) {
                val from = feeds.firstOrNull { it.tag == r.tag }?.songs?.lastOrNull()?.videoId ?: r.seed!!
                fresh(withTimeoutOrNull(20_000) { YtMusicRepository.radio(from).getOrNull() }.orEmpty())
            }
            f.songs.addAll(usable(r.songs))
            feeds += f
        }
        settled = true
    }

    val hPager = rememberPagerState { feeds.size }
    // Each load runs on its own, so moving between feeds never cuts one off halfway
    // (which left a feed loading for ever).
    fun load(f: Feed) {
        if (f.loading) return
        f.loading = true
        scope.launch {
            try {
                val got = withContext(Dispatchers.IO) { runCatching { f.find() }.getOrDefault(emptyList()) }
                f.songs.addAll(got.filter { s -> f.songs.none { it.videoId == s.videoId } })
            } finally {
                f.loading = false
                f.tried = true
            }
        }
    }
    LaunchedEffect(hPager.currentPage, feeds.size, settled) {
        if (!settled) return@LaunchedEffect
        feeds.getOrNull(hPager.currentPage)?.let { if (it.songs.isEmpty()) load(it) }
        feeds.getOrNull(hPager.currentPage + 1)?.let { if (it.songs.isEmpty()) load(it) }
    }

    val feed = feeds.getOrNull(hPager.settledPage)
    val active = feed?.songs?.getOrNull(feed.index)
    // What happens on each card teaches the recommender: away in under five seconds is
    // a skip, listened through is a like. Every card shown is never shown again.
    var since by remember { mutableStateOf(System.currentTimeMillis()) }
    var last by remember { mutableStateOf<Song?>(null) }
    LaunchedEffect(active?.videoId) {
        val song = active ?: return@LaunchedEffect
        val f = feed ?: return@LaunchedEffect
        last?.takeIf { it.videoId != song.videoId }?.let { prev ->
            val heard = System.currentTimeMillis() - since
            if (heard < 5_000) TasteMemory.skipped(prev) else if (heard >= 25_000) TasteMemory.finished(prev)
        }
        last = song
        since = System.currentTimeMillis()
        DiscoverSeen.add(song.videoId)
        // The next song down and the next feed's song are loaded now, ready to play the
        // moment they are swiped to; the one after that has its link and best part ready.
        val nextFeed = feeds.getOrNull(hPager.settledPage + 1)?.let { nf -> nf.songs.getOrNull(nf.index) }
        snippet.show(song, listOfNotNull(f.songs.getOrNull(f.index + 1), nextFeed))
        f.songs.getOrNull(f.index + 2)?.let(snippet::prefetch)
        f.songs.getOrNull(f.index + 3)?.let(snippet::prefetch)
        if (f.index >= f.songs.size - 5) load(f)
    }
    // When the snippet ends, on to the next song (or the next feed).
    LaunchedEffect(Unit) {
        snippet.ended.collect {
            val f = feeds.getOrNull(hPager.currentPage) ?: return@collect
            if (f.index < f.songs.lastIndex) f.advance++
            else if (hPager.currentPage < feeds.lastIndex) hPager.animateScrollToPage(hPager.currentPage + 1)
        }
    }

    val playing by snippet.playing.collectAsState()
    val buffering by snippet.buffering.collectAsState()
    var muted by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(2_000); toast = null } }
    var hint by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(4_500); hint = false }

    val share: (Song) -> Unit = { s ->
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${s.title} · ${s.artist}\nhttps://music.youtube.com/watch?v=${s.videoId}")
                },
                s.title,
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
        HorizontalPager(
            state = hPager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1,
            flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(state = hPager, snapAnimationSpec = SoftSnap),
        ) { page ->
            val f = feeds[page]
            FeedColumn(
                feed = f,
                current = page == hPager.settledPage,
                playing = playing,
                loading = buffering,
                progress = { snippet.progress },
                hint = hint && page == 0 && feeds.size > 1,
                isLiked = isLiked,
                onToggle = snippet::toggle,
                onAdd = { s ->
                    if (!isLiked(s.videoId)) { onLike(s); toast = "Added to Liked Songs." } else { onLike(s); toast = "Removed from Liked Songs." }
                },
                onQueue = { s -> onQueue(s); toast = "Added to queue." },
                onShare = share,
                onOpenArtist = onOpenArtist,
                onPlayFull = { i ->
                    snippet.release()
                    onPlayFull(f.songs.drop(i).take(40), 0)
                },
            )
        }

        // Top bar: back, the feeds as dots over the feed's tag, and the sound.
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopIcon(com.music.bitchord.ui.icons.PrismGlyphs.ArrowBack, "Back", onClose)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    feeds.indices.forEach { i ->
                        val on = i == hPager.currentPage
                        Box(
                            Modifier.height(5.dp).width(if (on) 22.dp else 5.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = if (on) 1f else 0.45f)),
                        )
                    }
                }
                Text(
                    feed?.tag.orEmpty(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp),
                )
            }
            TopIcon(if (muted) com.music.bitchord.ui.icons.PrismGlyphs.VolumeOff else com.music.bitchord.ui.icons.PrismGlyphs.VolumeUp, "Sound") {
                muted = !muted
                snippet.setMuted(muted)
            }
        }

        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        ) {
            Text(
                toast.orEmpty(), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clip(com.music.bitchord.ui.appCorner(6)).background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun TopIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Icon(icon, label, tint = Color.White, modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick).padding(12.dp))
}

@Composable
private fun FeedColumn(
    feed: Feed,
    current: Boolean,
    playing: Boolean,
    loading: Boolean,
    progress: () -> Float,
    hint: Boolean,
    isLiked: (String) -> Boolean,
    onToggle: () -> Unit,
    onAdd: (Song) -> Unit,
    onQueue: (Song) -> Unit,
    onShare: (Song) -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onPlayFull: (Int) -> Unit,
) {
    if (feed.songs.isEmpty()) {
        SkeletonCard(empty = feed.tried && !feed.loading)
        return
    }
    val vPager = rememberPagerState(initialPage = feed.index.coerceIn(0, feed.songs.lastIndex)) { feed.songs.size }
    // The song changes once the swipe has settled, so nothing loads mid-swipe.
    LaunchedEffect(vPager) { snapshotFlow { vPager.settledPage }.collect { feed.index = it } }
    LaunchedEffect(feed.advance) {
        if (feed.advance > 0 && vPager.currentPage < feed.songs.lastIndex) {
            vPager.animateScrollToPage(vPager.currentPage + 1, animationSpec = tween(650, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    VerticalPager(
        state = vPager,
        flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(state = vPager, snapAnimationSpec = SoftSnap),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 34.dp),
        pageSpacing = 10.dp,
        beyondViewportPageCount = 1,
    ) { i ->
        val song = feed.songs[i]
        val here = current && i == vPager.settledPage
        SongCard(
            song = song,
            tag = feed.tag,
            here = here,
            playing = here && playing,
            loading = here && loading,
            progress = if (here) progress else { { 0f } },
            hint = hint && i == 0,
            liked = isLiked(song.videoId),
            onToggle = onToggle,
            onAdd = { onAdd(song) },
            onQueue = { onQueue(song) },
            onShare = { onShare(song) },
            onOpenArtist = { id -> onOpenArtist(id, song.artist) },
            onPlayFull = { onPlayFull(i) },
        )
    }
}

/** Spotify's waiting card: the card's shape in grey, with a spinning circle. */
@Composable
private fun SkeletonCard(empty: Boolean) {
    Box(
        Modifier.fillMaxSize().padding(bottom = 34.dp).clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(Color(0xFF242424)),
        contentAlignment = Alignment.Center,
    ) {
        if (empty) {
            Text("No new songs here right now.\nSwipe for another feed.", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        } else {
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            Box(Modifier.width(180.dp).height(18.dp).clip(com.music.bitchord.ui.appCorner(4)).background(Color.White.copy(alpha = 0.08f)))
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(64.dp).clip(com.music.bitchord.ui.appCorner(12)).background(Color.White.copy(alpha = 0.06f)))
        }
    }
}

/** The artist on a card: picture, followers, and their channel for Follow. */
private class ArtistInfo(val picture: String?, val followers: String?, val channelId: String?, val following: Boolean)

private val artistInfo = ConcurrentHashMap<String, ArtistInfo>()

/** The pages' snap: a soft, settled spring, so swipes glide in rather than snap. */
private val SoftSnap = spring<Float>(dampingRatio = 0.92f, stiffness = 260f)

@Composable
private fun SongCard(
    song: Song,
    tag: String,
    here: Boolean,
    playing: Boolean,
    loading: Boolean,
    progress: () -> Float,
    hint: Boolean,
    liked: Boolean,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    onQueue: () -> Unit,
    onShare: () -> Unit,
    onOpenArtist: (String?) -> Unit,
    onPlayFull: () -> Unit,
) {
    com.music.bitchord.ui.components.WarmOnScreen(song.videoId)
    val cover = song.thumbnailUrl.artworkAt(800) ?: song.thumbnailUrl
    val palette = rememberArtworkPalette(cover, dark = true)
    // The card's colour: the cover's own, muted to a calm mid tone as Spotify does.
    val target = lerp(lerp(palette.background, palette.accent, 0.45f), Color(0xFF3A3A3A), 0.18f)
    val color by animateColorAsState(target, tween(450), label = "card")
    val scale by animateFloatAsState(if (here) 1f else 0.94f, spring(dampingRatio = 0.8f, stiffness = 300f), label = "cover")
    var added by remember(song.videoId, liked) { mutableStateOf(liked) }
    var menu by remember { mutableStateOf(false) }

    val artistId = song.artistId ?: song.artists.firstOrNull()?.browseId
    var artist by remember(artistId) { mutableStateOf(artistId?.let { artistInfo[it] }) }
    LaunchedEffect(artistId) {
        if (artistId == null || artist != null) return@LaunchedEffect
        val page = withContext(Dispatchers.IO) { YtMusicRepository.artistLanding(artistId).getOrNull() } ?: return@LaunchedEffect
        val info = ArtistInfo(page.thumbnailUrl, page.subscriberCountText?.replace("subscribers", "followers"), page.subscription?.channelId, page.subscription?.subscribed == true)
        artistInfo[artistId] = info
        artist = info
    }
    val scope = rememberCoroutineScope()
    var following by remember(artist) { mutableStateOf(artist?.following == true) }

    Box(
        Modifier.fillMaxSize()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp, topStart = 0.dp, topEnd = 0.dp))
            .background(color),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()).navigationBarsPadding()) {
            val coverSize = maxWidth * 0.64f
            // The cover in the middle, with the sound bars running out to both edges.
            Box(Modifier.fillMaxWidth().align(Alignment.Center).offset(y = (-48).dp), contentAlignment = Alignment.Center) {
                SoundBars(playing = playing, coverWidth = coverSize, modifier = Modifier.fillMaxWidth().height(coverSize * 0.42f))
                Box(
                    Modifier.size(coverSize).graphicsLayer { scaleX = scale; scaleY = scale }
                        .shadow(18.dp, com.music.bitchord.ui.appCorner(4))
                        .clip(com.music.bitchord.ui.appCorner(4))
                        .background(Color.Black.copy(alpha = 0.2f))
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(cover, song.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (loading) CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                    else if (here && !playing) {
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, "Play", tint = Color.White, modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp))
                    }
                }
                if (hint) {
                    Row(
                        Modifier.align(Alignment.CenterEnd).padding(end = 34.dp).offset(y = (-coverSize * 0.22f))
                            .clip(com.music.bitchord.ui.appCorner(6)).background(Color.White).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.ArrowBack, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Text("Swipe for more feeds", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
                // The artist: picture, name and followers, Follow, Share.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The picture and the name both open the artist's page.
                    val openArtist = { onOpenArtist(artist?.channelId ?: song.artistId) }
                    AsyncImage(
                        artist?.picture ?: cover, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f)).clickable(onClick = openArtist),
                    )
                    Column(Modifier.padding(start = 10.dp).weight(1f, fill = false).clickable(onClick = openArtist)) {
                        Text(song.artist, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        artist?.followers?.let { Text(it, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1) }
                    }
                    if (artist?.channelId != null) {
                        Text(
                            if (following) "Following" else "Follow", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            modifier = Modifier.padding(start = 10.dp).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .clickable {
                                    val channel = artist?.channelId ?: return@clickable
                                    val target2 = !following
                                    following = target2
                                    scope.launch {
                                        if (YtMusicRepository.setSubscribed(channel, target2).isFailure) following = !target2
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(com.music.bitchord.ui.icons.PrismGlyphs.Share, "Share", tint = Color.White, modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onShare).padding(9.dp))
                }
                Spacer(Modifier.height(10.dp))
                // Tags, and the menu.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tags = listOfNotNull(tag.removePrefix("#like "), song.albumName?.lowercase()?.take(18))
                        .map { "#" + it.removePrefix("#") }.distinct()
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        tags.forEach { Text(it, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1) }
                    }
                    Box {
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.MoreVertical, "More", tint = Color.White, modifier = Modifier.size(36.dp).clip(CircleShape).clickable { menu = true }.padding(7.dp))
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Add to queue") }, leadingIcon = { Icon(com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic, null) }, onClick = { menu = false; onQueue() })
                            DropdownMenuItem(text = { Text("Play full song") }, leadingIcon = { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, null) }, onClick = { menu = false; onPlayFull() })
                            DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Share, null) }, onClick = { menu = false; onShare() })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // The song, in its own bar: tap it for the whole song, ⊕ to save it.
                // A soft white fill grows across the bar as the snippet plays, showing where it is.
                val fill = rememberProgress(progress)
                Row(
                    Modifier.fillMaxWidth().clip(com.music.bitchord.ui.appCorner(10)).background(Color.White.copy(alpha = 0.12f))
                        .drawBehind {
                            drawRect(Color.White.copy(alpha = 0.22f), size = Size(size.width * fill(), size.height))
                        }
                        .clickable(onClick = onPlayFull).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(com.music.bitchord.ui.appCorner(4)))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(song.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(
                        if (added) com.music.bitchord.ui.icons.PrismGlyphs.CheckCircle else com.music.bitchord.ui.components.ThickIcons.AddCircle,
                        if (added) "Saved" else "Save",
                        tint = if (added) Color(0xFF7C5CFF) else Color.White,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { added = !added; onAdd() }.padding(6.dp),
                    )
                }
            }
        }
    }
}

/**
 * The snippet's progress, read every frame and eased between readings so the fill glides
 * rather than steps. Read only in drawing, so nothing else recomposes as it moves.
 */
@Composable
private fun rememberProgress(progress: () -> Float): () -> Float {
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    // The latest reading: a card set up before it came on screen was handed "nothing
    // playing" and kept it, so its bar never filled.
    val read by androidx.compose.runtime.rememberUpdatedState(progress)
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { }
            val target = read().coerceIn(0f, 1f)
            // Back to the start at once (a new song); forward smoothly.
            if (target < shown.value - 0.05f) shown.snapTo(target)
            else shown.snapTo(shown.value + (target - shown.value) * 0.18f)
        }
    }
    return { shown.value }
}

/**
 * The sound bars either side of the cover: white rounded bars from the screen's edge to
 * the cover, each rising and falling at its own pace while the snippet plays, and
 * settling low when it is paused.
 */
@Composable
private fun SoundBars(playing: Boolean, coverWidth: androidx.compose.ui.unit.Dp, modifier: Modifier) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            time += (now - lastNanos) / 1_000_000_000f
            lastNanos = now
        }
    }
    val level by animateFloatAsState(if (playing) 1f else 0.25f, tween(400), label = "level")
    Canvas(modifier) {
        val barW = 4.dp.toPx()
        val gap = 11.dp.toPx()
        val coverHalf = coverWidth.toPx() / 2f
        val cx = size.width / 2f
        val maxH = size.height
        fun side(fromX: Float, toX: Float, dir: Int) {
            var x = fromX
            var k = 0
            while ((dir > 0 && x < toX) || (dir < 0 && x > toX)) {
                val phase = k * 1.7f + if (dir > 0) 0f else 3.1f
                val wave = 0.25f + 0.75f * abs(sin(time * (2.2f + (k % 4) * 0.55f) + phase))
                val h = (maxH * (0.18f + 0.82f * wave * level)).coerceAtLeast(barW * 2)
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(x - barW / 2, (maxH - h) / 2),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2),
                )
                x += dir * (barW + gap)
                k++
            }
        }
        side(cx - coverHalf - gap, 8.dp.toPx(), -1)
        side(cx + coverHalf + gap, size.width - 8.dp.toPx(), 1)
    }
}

/**
 * The feed's players: one small ExoPlayer for the card on screen and one for each card
 * next to it (the next song down, and the next feed's), each already loaded and paused at
 * its best part. A swipe only presses play on a player that is ready, so the next snippet
 * starts at once. Cards that leave the window have their players released, so there are
 * never more than three. The best part is YouTube's "Most replayed" peak or the chorus in
 * synced lyrics ([BestParts]). After Prism's swipe feed (github.com/Yigder/Prism, GPL-3.0).
 */
@OptIn(UnstableApi::class)
private class SnippetPlayer(private val context: Context, private val scope: CoroutineScope) {
    private val warmed = ConcurrentHashMap<String, Job>()
    val playing = MutableStateFlow(false)
    val buffering = MutableStateFlow(true)
    val ended = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    var progress = 0f
        private set
    private var ticker: Job? = null
    private var released = false
    private var muted = false
    private var currentId: String? = null
    @Volatile private var endSent = false

    private inner class Slot(val song: Song) {
        var failed = false
        val player: ExoPlayer = ExoPlayer.Builder(context)
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(CLIP_MS.toInt(), CLIP_MS.toInt(), 400, 1_000).build())
            // Only the one on screen takes audio focus, when it plays.
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
                volume = if (muted) 0f else 1f
                playWhenReady = false
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) { if (isCurrent()) playing.value = isPlaying }
                    override fun onPlaybackStateChanged(state: Int) {
                        if (!isCurrent()) return
                        buffering.value = state == Player.STATE_BUFFERING || (state == Player.STATE_IDLE && !failed)
                        if (state == Player.STATE_ENDED && !endSent) { progress = 1f; endSent = true; ended.tryEmit(Unit) }
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        failed = true
                        if (isCurrent() && !endSent) { endSent = true; ended.tryEmit(Unit) }
                    }
                })
            }
        val loading: Job = scope.launch {
            val start = withContext(Dispatchers.IO) { DiscoverSongs.startOf(context, song) }
            val source = withContext(Dispatchers.IO) { sourceFor(song.videoId) }
            if (released) return@launch
            if (source == null) {
                failed = true
                if (isCurrent() && !endSent) { endSent = true; ended.tryEmit(Unit) }
                return@launch
            }
            player.setMediaSource(ClippingMediaSource(source, start * 1_000, (start + CLIP_MS) * 1_000))
            player.prepare()
        }

        fun isCurrent() = currentId == song.videoId
        fun release() { loading.cancel(); player.release() }
    }

    private val slots = LinkedHashMap<String, Slot>()

    /** Gets [song]'s link and best part ready, without a player, for a card further away. */
    fun prefetch(song: Song) {
        if (released || warmed.containsKey(song.videoId)) return
        warmed[song.videoId] = scope.launch(Dispatchers.IO) {
            coroutineScope {
                async { runCatching { StreamResolver.resolve(song.videoId) } }
                async { DiscoverSongs.startOf(context, song) }
            }
        }
    }

    /**
     * [song] is on screen now and [upcoming] are the cards next to it: their players are made
     * and loaded now, paused, and every other player is let go.
     */
    fun show(song: Song, upcoming: List<Song>) {
        if (released) return
        val keep = (listOf(song) + upcoming).map { it.videoId }.toSet()
        slots.keys.filter { it !in keep }.forEach { id -> slots.remove(id)?.release() }
        // The card swiped away (and still held) starts from its best part again next time.
        slots[currentId]?.takeIf { currentId != song.videoId }?.player?.let { it.playWhenReady = false; it.seekTo(0) }
        currentId = song.videoId
        endSent = false
        progress = 0f
        (listOf(song) + upcoming).distinctBy { it.videoId }.forEach { s -> if (!slots.containsKey(s.videoId)) slots[s.videoId] = Slot(s) }
        val now = slots.getValue(song.videoId)
        slots.values.forEach { it.player.playWhenReady = it === now }
        playing.value = now.player.isPlaying
        buffering.value = now.player.playbackState != Player.STATE_READY
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                val p = now.player
                if (p.playbackState == Player.STATE_READY) {
                    progress = (p.currentPosition.toFloat() / CLIP_MS).coerceIn(0f, 1f)
                    // The clip is done even if the player has not said so yet: on to the next.
                    if (p.currentPosition >= CLIP_MS - 150 && !endSent) { endSent = true; ended.tryEmit(Unit) }
                }
                delay(100)
            }
        }
    }

    /** The song's YouTube audio, through the app's own cache and resolver when it is up. */
    private suspend fun sourceFor(videoId: String): ProgressiveMediaSource? {
        AudioCache.opusShareSource(videoId)?.let { (factory, uri) ->
            return ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(uri))
        }
        val url = runCatching { StreamResolver.resolve(videoId) }.getOrNull() ?: return null
        val upstream = OkHttpDataSource.Factory(Http.client).setDefaultRequestProperties(StreamResolver.mediaHeadersFor(url))
        return ProgressiveMediaSource.Factory(ChunkedDataSource.Factory(upstream, 512L * 1024))
            .createMediaSource(MediaItem.fromUri(Uri.parse(url)))
    }

    fun toggle() {
        val p = slots[currentId]?.player ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun setMuted(value: Boolean) {
        muted = value
        slots.values.forEach { it.player.volume = if (value) 0f else 1f }
    }

    fun release() {
        if (released) return
        released = true
        ticker?.cancel()
        warmed.values.forEach { it.cancel() }
        slots.values.forEach { it.release() }
        slots.clear()
        playing.value = false
    }

    companion object {
        const val CLIP_MS = 30_000L
    }
}

/** Every song Discover has shown, kept on the phone, so it never shows one twice. */
object DiscoverSeen {
    private const val LIMIT = 6_000
    private var prefs: android.content.SharedPreferences? = null
    private val ids = LinkedHashSet<String>()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.getSharedPreferences("audiomix_discover_seen", Context.MODE_PRIVATE)
        prefs = p
        p.getString("ids", null)?.split(',')?.filter { it.isNotBlank() }?.let(ids::addAll)
    }

    @Synchronized
    fun has(id: String) = id in ids

    @Synchronized
    fun add(id: String) {
        if (!ids.add(id)) return
        while (ids.size > LIMIT) ids.remove(ids.first())
        prefs?.edit()?.putString("ids", ids.joinToString(","))?.apply()
    }
}

private val linkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Audiomix: looks up these songs' stream links ahead of time, as Prism does for what is
 * likely to be tapped next, so a tap starts the song at once instead of waiting for it.
 */
fun warmLinks(songs: List<Song>) {
    songs.distinctBy { it.videoId }.forEach { s ->
        linkScope.launch { runCatching { StreamResolver.resolve(s.videoId) } }
    }
}

/**
 * Discover's next set of songs, found ahead of time ([preload]) so the feed opens with
 * songs on screen and the first one playing at once. Songs already shown are left out.
 */
object DiscoverSongs {
    /** One feed found ahead of time: its tag, the song it grew from (none for the main one), and its songs. */
    class Ready(val tag: String, val seed: String?, val songs: List<Song>)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var ready: List<Ready> = emptyList()
    private var job: Job? = null
    /** Where each song's snippet starts, worked out once. */
    val starts = ConcurrentHashMap<String, Long>()

    suspend fun startOf(context: Context, song: Song): Long = starts[song.videoId] ?: run {
        val ms = withTimeoutOrNull(2_500) { runCatching { BestParts.startFor(context, song).startMs }.getOrNull() } ?: 45_000L
        ms.coerceAtLeast(0L).also { starts[song.videoId] = it }
    }

    /** Up to four feeds of songs around the listener's favourite artists, each with its seed song, unfilled. */
    suspend fun artistFeeds(): List<Ready> = withContext(Dispatchers.IO) {
        val top = runCatching { ListeningStats.summary(ReplayPeriod.ALL_TIME) }.getOrNull() ?: return@withContext emptyList()
        top.artists.take(10).shuffled().mapNotNull { a ->
            top.songs.firstOrNull { it.song.artist.contains(a.title, ignoreCase = true) }?.song
                ?.let { Ready("#like ${a.title.lowercase()}", it.videoId, emptyList()) }
        }.take(4)
    }

    /**
     * Finds every feed in the background: the main one from [SmartMix] and one for each of
     * a few favourite artists, all songs never played and never shown in Discover. The first
     * songs' links and best parts are fetched too.
     */
    fun preload(context: Context, fresh: Boolean = false) {
        if (job?.isActive == true) return
        if (ready.isNotEmpty() && !fresh) return
        DiscoverEntry.ready.value = false
        job = scope.launch {
            try {
                DiscoverSeen.init(context)
                val idx = runCatching { NewToYou.index() }.getOrNull()
                val taken = HashSet<String>()
                fun keep(list: List<Song>) = list.distinctBy { it.videoId }.filter { s ->
                    !DiscoverSeen.has(s.videoId) && s.videoId !in taken && (idx == null || !NewToYou.isHeard(s, idx))
                }.also { l -> taken += l.map { it.videoId } }
                val artistJob = async {
                    artistFeeds().map { r ->
                        async { r to withTimeoutOrNull(20_000) { YtMusicRepository.radio(r.seed!!).getOrNull() }.orEmpty() }
                    }.map { it.await() }
                }
                val main = keep(withTimeoutOrNull(30_000) { SmartMix.build(80).getOrNull() }.orEmpty())
                if (main.isNotEmpty()) {
                    DiscoverEntry.covers.value = main.mapNotNull { it.thumbnailUrl.artworkAt(800) }.take(12)
                    main.take(2).forEach { s ->
                        launch { runCatching { StreamResolver.resolve(s.videoId) } }
                        launch { startOf(context, s) }
                    }
                }
                val others = artistJob.await().map { (r, songs) -> Ready(r.tag, r.seed, keep(songs.drop(1))) }
                ready = listOf(Ready("#made for you", null, main)) + others
            } finally {
                DiscoverEntry.ready.value = true
            }
        }
    }

    /** The feeds found, handed to Discover once; waits for them if they are still being found. */
    suspend fun awaitReady(context: Context): List<Ready> {
        if (ready.isEmpty() && job?.isActive != true) preload(context)
        job?.join()
        return ready.also { ready = emptyList() }
    }

    /** After a visit: the next set is found, so it is new songs next time. */
    fun used() {
        ready = emptyList()
        DiscoverEntry.ready.value = false
    }
}
