package com.music.bitchord.ui.discover

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.stats.SmartMix
import com.music.bitchord.data.stats.TasteMemory
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.playback.ChunkedDataSource
import com.music.bitchord.ui.replay.year.BestParts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Audiomix Discover: a swipe feed of songs the listener has never heard, picked from their
 * taste ([SmartMix]), each playing its best 30 seconds on a loop. Swipe up for the next.
 *
 * The idea and the clip player follow Prism's swipe feed (github.com/Yigder/Prism,
 * GPL-3.0-or-later): one small player of its own, nothing in history, the main player
 * paused while the feed is open. What happens on each card teaches the recommender:
 * swiped away in under five seconds counts as a skip, listened through counts as liked.
 */
@Composable
fun DiscoverHost(
    controller: MediaController?,
    isLiked: (String) -> Boolean,
    onLike: (Song) -> Unit,
    onQueue: (Song) -> Unit,
    onPlayFull: (List<Song>, Int) -> Unit,
) {
    val open by DiscoverEntry.open.collectAsState()
    val refresh by DiscoverEntry.refresh.collectAsState()
    val context = LocalContext.current
    // Ready before it is opened: the songs are found in the background as the app starts,
    // again on each refresh of Explore and after each visit, and the first cards' links and
    // best parts are fetched too, so Discover opens and plays at once.
    LaunchedEffect(refresh, open) { if (!open) DiscoverSongs.preload(context.applicationContext, fresh = refresh > 0) }
    if (!open) return
    val close = { DiscoverEntry.open.value = false; DiscoverSongs.used() }
    BackHandler(onBack = close)
    LaunchedEffect(Unit) { controller?.pause() }
    DiscoverFeed(close, isLiked, onLike, onQueue) { list, i -> close(); onPlayFull(list, i) }
}

@Composable
private fun DiscoverFeed(
    onClose: () -> Unit,
    isLiked: (String) -> Boolean,
    onLike: (Song) -> Unit,
    onQueue: (Song) -> Unit,
    onPlayFull: (List<Song>, Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val songs = remember { mutableStateListOf<Song>() }
    var note by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    val snippet = remember { SnippetPlayer(context.applicationContext, scope) }
    DisposableEffect(Unit) { onDispose { snippet.release() } }

    suspend fun loadMore() {
        if (loadingMore) return
        loadingMore = true
        SmartMix.build(40)
            .onSuccess { found ->
                val have = songs.map { it.videoId }.toHashSet()
                songs.addAll(found.filter { it.videoId !in have })
                if (songs.isEmpty()) note = "No new songs right now. Play some music first, then come back."
            }
            .onFailure {
                if (songs.isEmpty()) note = if (it is SmartMix.NoHistory) {
                    "Play a few songs first, so Discover can learn what you like."
                } else "Couldn't load new songs. Check your connection."
            }
        loadingMore = false
    }
    LaunchedEffect(Unit) {
        val ready = DiscoverSongs.take()
        if (ready.isNotEmpty()) songs.addAll(ready) else loadMore()
    }

    val pager = rememberPagerState { songs.size }
    val playing by snippet.playing.collectAsState()
    val buffering by snippet.buffering.collectAsState()
    // What the listener did with each card is what teaches the recommender.
    var cardSince by remember { mutableStateOf(System.currentTimeMillis()) }
    var lastCard by remember { mutableStateOf<Song?>(null) }
    LaunchedEffect(pager.currentPage, songs.size) {
        val song = songs.getOrNull(pager.currentPage) ?: return@LaunchedEffect
        lastCard?.takeIf { it.videoId != song.videoId }?.let { prev ->
            val heard = System.currentTimeMillis() - cardSince
            when {
                heard < 5_000 -> TasteMemory.skipped(prev)
                heard >= 25_000 -> TasteMemory.finished(prev)
            }
        }
        lastCard = song
        cardSince = System.currentTimeMillis()
        snippet.play(song)
        songs.getOrNull(pager.currentPage + 1)?.let(snippet::prefetch)
        songs.getOrNull(pager.currentPage + 2)?.let(snippet::prefetch)
        if (pager.currentPage >= songs.size - 6) loadMore()
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0F))) {
        if (songs.isEmpty()) {
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (note == null) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(16.dp))
                    Text("Finding songs you've never heard…", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                } else {
                    Text(note!!, color = Color.White, fontSize = 16.sp)
                }
            }
        } else {
            VerticalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { i ->
                val song = songs[i]
                val here = i == pager.currentPage
                DiscoverCardPage(
                    song = song,
                    active = here,
                    playing = here && playing,
                    loading = here && buffering,
                    progress = if (here) snippet.progress else 0f,
                    liked = isLiked(song.videoId),
                    onToggle = snippet::toggle,
                    onLike = { onLike(song) },
                    onQueue = { onQueue(song) },
                    onPlayFull = {
                        snippet.release()
                        onPlayFull(songs.drop(i).take(40), 0)
                    },
                )
            }
        }
        // Top bar.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Discover", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Icon(
                Icons.Rounded.Close, "Close", tint = Color.White,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose).padding(10.dp),
            )
        }
    }
}

@Composable
private fun DiscoverCardPage(
    song: Song,
    active: Boolean,
    playing: Boolean,
    loading: Boolean,
    progress: Float,
    liked: Boolean,
    onToggle: () -> Unit,
    onLike: () -> Unit,
    onQueue: () -> Unit,
    onPlayFull: () -> Unit,
) {
    val grow by animateFloatAsState(if (active) 1f else 0.9f, spring(dampingRatio = 0.7f, stiffness = 220f), label = "grow")
    var likedNow by remember(song.videoId, liked) { mutableStateOf(liked) }
    Box(Modifier.fillMaxSize()) {
        // The cover, blurred and soft, filling the card behind everything.
        AsyncImage(
            song.thumbnailUrl, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.75f }.blur(60.dp),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.85f)))))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp).padding(top = 76.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.6f))
            AsyncImage(
                song.thumbnailUrl.artworkAt(800) ?: song.thumbnailUrl, song.title, contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .graphicsLayer { scaleX = grow; scaleY = grow }
                    .shadow(24.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF222228))
                    .clickable(onClick = onToggle),
            )
            if (loading) {
                Spacer(Modifier.height(14.dp))
                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("NEW TO YOU", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text(song.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 30.sp)
                    Text(song.artist, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Action(if (likedNow) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (likedNow) Color(0xFFFF5D8F) else Color.White, "Like") {
                        likedNow = !likedNow
                        onLike()
                    }
                    Action(Icons.Rounded.Add, Color.White, "Queue", onQueue)
                }
            }
            Spacer(Modifier.height(16.dp))
            // The snippet's progress, and the play/pause and play-the-whole-song buttons.
            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White).clickable(onClick = onToggle).padding(12.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier.weight(1f).height(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable(onClick = onPlayFull),
                    contentAlignment = Alignment.Center,
                ) { Text("Play full song", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
            Spacer(Modifier.height(10.dp))
            Text("Swipe up for the next song", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun Action(icon: ImageVector, tint: Color, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            icon, label, tint = tint,
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable(onClick = onClick).padding(12.dp),
        )
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

/**
 * One small player for the feed: plays a song as a 30-second clip from its best part, looped.
 * The best part is YouTube's "Most replayed" peak or the chorus in synced lyrics
 * ([BestParts]); the next cards' links and best parts are fetched while this one plays, so
 * a swipe starts the next song at once.
 */
@OptIn(UnstableApi::class)
private class SnippetPlayer(private val context: Context, private val scope: CoroutineScope) {
    private val starts = DiscoverSongs.starts
    private val warmed = ConcurrentHashMap<String, Job>()
    val playing = MutableStateFlow(false)
    /** True while the clip is still loading: the card shows a spinning circle. */
    val buffering = MutableStateFlow(true)
    var progress by mutableFloatStateOf(0f)
        private set
    private var job: Job? = null
    private var ticker: Job? = null
    private var released = false

    private val exo: ExoPlayer = ExoPlayer.Builder(context)
        .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(CLIP_MS.toInt(), CLIP_MS.toInt(), 400, 1_000).build())
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
        .setHandleAudioBecomingNoisy(true)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { playing.value = isPlaying }
                override fun onPlaybackStateChanged(state: Int) { buffering.value = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE }
            })
        }

    private suspend fun startOf(song: Song): Long = DiscoverSongs.startOf(context, song)

    /** Gets [song]'s link and best part ready while another card plays. */
    fun prefetch(song: Song) {
        if (warmed.containsKey(song.videoId)) return
        warmed[song.videoId] = scope.launch(Dispatchers.IO) {
            coroutineScope {
                async { runCatching { StreamResolver.resolve(song.videoId) } }
                async { startOf(song) }
            }
        }
    }

    fun play(song: Song) {
        if (released) return
        job?.cancel()
        exo.stop()
        buffering.value = true
        progress = 0f
        job = scope.launch {
            val start = withContext(Dispatchers.IO) { startOf(song) }
            val source = withContext(Dispatchers.IO) { sourceFor(song.videoId) } ?: return@launch
            if (released) return@launch
            val clip = ClippingMediaSource(source, start * 1_000, (start + CLIP_MS) * 1_000)
            exo.setMediaSource(clip)
            exo.prepare()
            exo.play()
        }
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                progress = (exo.currentPosition.toFloat() / CLIP_MS).coerceIn(0f, 1f)
                delay(200)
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
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun release() {
        if (released) return
        released = true
        job?.cancel()
        ticker?.cancel()
        warmed.values.forEach { it.cancel() }
        exo.release()
        playing.value = false
    }

    companion object {
        const val CLIP_MS = 30_000L
    }
}

private val linkScope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

/**
 * Audiomix: looks up these songs' stream links ahead of time, as Prism does for what is
 * likely to be tapped next, so a tap starts the song at once instead of waiting for it.
 * The resolver keeps each link for a while and never looks one up twice at once.
 */
fun warmLinks(songs: List<Song>) {
    songs.distinctBy { it.videoId }.forEach { s ->
        linkScope.launch { runCatching { StreamResolver.resolve(s.videoId) } }
    }
}

/**
 * Discover's next set of songs, found ahead of time ([preload]) so the feed opens with
 * songs on screen and the first one playing at once.
 */
object DiscoverSongs {
    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    @Volatile private var ready: List<Song> = emptyList()
    private var job: Job? = null
    /** Where each song's snippet starts, worked out once. */
    val starts = ConcurrentHashMap<String, Long>()

    suspend fun startOf(context: Context, song: Song): Long = starts[song.videoId] ?: run {
        val ms = withTimeoutOrNull(2_500) { runCatching { BestParts.startFor(context, song).startMs }.getOrNull() } ?: 45_000L
        ms.coerceAtLeast(0L).also { starts[song.videoId] = it }
    }

    fun preload(context: Context, fresh: Boolean = false) {
        if (job?.isActive == true) return
        if (ready.isNotEmpty() && !fresh) return
        DiscoverEntry.ready.value = false
        job = scope.launch {
            SmartMix.build(40).onSuccess { found ->
                ready = found
                DiscoverEntry.covers.value = found.mapNotNull { it.thumbnailUrl.artworkAt(800) }.take(12)
                found.take(2).forEach { s ->
                    launch { runCatching { StreamResolver.resolve(s.videoId) } }
                    launch { startOf(context, s) }
                }
            }
            DiscoverEntry.ready.value = true
        }
    }

    /** The songs found, handed to the feed once. */
    fun take(): List<Song> = ready.also { ready = emptyList() }

    /** After a visit: the next set is found, so it is new songs next time. */
    fun used() {
        ready = emptyList()
        DiscoverEntry.ready.value = false
    }
}
