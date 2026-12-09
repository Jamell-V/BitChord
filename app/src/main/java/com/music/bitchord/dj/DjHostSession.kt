package com.music.bitchord.dj

import android.Manifest
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import com.music.bitchord.data.innertube.InnertubeParser
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DjHostSession(
    val on: Boolean,
    val phase: Int,
    val start: () -> Unit,
    val stop: () -> Unit,
    val mic: () -> Unit,
)

@Composable
fun rememberDjHostSession(
    context: Context,
    scope: CoroutineScope,
    controller: MediaController?,
    song: Song?,
    homeState: UiState<List<HomeShelf>>,
    libraryState: UiState<com.music.bitchord.data.model.LibraryPage>,
    djPlayed: Set<String>,
    playAiQueue: (List<Song>?, Int) -> Unit,
    toggleLikeOf: (Song) -> Unit,
    stopOtherDj: () -> Unit,
): DjHostSession {
    val djHost = remember { com.music.bitchord.dj.AiDjHost(context) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { djHost.shutdown() } }
    val djHostPhase by djHost.phase.collectAsStateWithLifecycle()
    var hostOn by remember { mutableStateOf(false) }
    var hostLastSong by remember { mutableStateOf<String?>(null) }
    var hostCount by remember { mutableIntStateOf(0) }
    var hostStarting by remember { mutableStateOf(false) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val hostVoice by com.music.bitchord.ui.Customize.djVoice.collectAsStateWithLifecycle()
    val hostListens by com.music.bitchord.ui.Customize.djListen.collectAsStateWithLifecycle()
    val hasMic: () -> Boolean = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    val hostSay: (String, () -> Unit) -> Unit = { text, done ->
        if (hostVoice == 1) djHost.speak(text, done) else done()
    }
    // Mostly what you have liked and what sits near it, with a few songs you haven't heard.
    val hostQueue: suspend (Boolean, Song?) -> List<Song> = { freshOnly, seed ->
        val shelves = (homeState as? UiState.Success)?.data.orEmpty()
        val accountSongs = shelves.flatMap { shelf ->
            shelf.items.mapNotNull { item ->
                item.videoId?.let { id ->
                    Song(
                        videoId = id,
                        title = item.title,
                        artist = InnertubeParser.artistFromSubtitle(item.subtitle),
                        thumbnailUrl = item.thumbnailUrl,
                        isVideo = item.isVideo,
                    )
                }
            }
        }
        val accountHeard = shelves
            .filter { it.title.contains("listen again", true) || it.title.contains("recent", true) }
            .flatMap { sh -> sh.items.mapNotNull { it.videoId } }
            .toSet()
        val liked = (libraryState as? UiState.Success)?.data?.likedSongs.orEmpty()
        val fresh = com.music.bitchord.data.stats.SmartMix
            .buildDj(accountSongs, accountHeard + djPlayed, liked).getOrNull().orEmpty()
        when {
            freshOnly -> fresh.take(14)
            seed != null -> {
                val similar = (liked + accountSongs).filter { it.artist == seed.artist && it.videoId != seed.videoId }.distinctBy { it.videoId }
                (similar.take(5) + liked.filter { it.videoId != seed.videoId }.shuffled().take(8) + fresh.take(2)).distinctBy { it.videoId }
            }
            else -> {
                val mine = liked.shuffled().take(14)
                buildList {
                    var f = 0
                    mine.forEachIndexed { i, song ->
                        add(song)
                        if ((i + 1) % 4 == 0 && f < fresh.size) add(fresh[f++])
                    }
                    while (f < fresh.size && size < 18) add(fresh[f++])
                }
            }
        }
    }
    val hostHandle: (String) -> Unit = { raw ->
        val t = raw.lowercase()
        when {
            listOf("goodbye", "bye", "turn off", "stop dj", "stop the dj").any { t.contains(it) } -> {
                hostOn = false
                hostSay("Okay, see you next time.") { }
            }
            t.contains("skip") || t.contains("next") -> {
                hostSay("Okay, skipping.") { }
                controller?.seekToNextMediaItem()
            }
            t.contains("pause") || t.contains("stop") -> controller?.pause()
            t.contains("resume") || t.contains("play") -> controller?.play()
            t.contains("more like") || t.contains("similar") -> scope.launch {
                hostSay("You got it. More like this.") { }
                val q = hostQueue(false, song)
                if (q.isNotEmpty()) playAiQueue(q, 0)
            }
            t.contains("different") || t.contains("something new") || t.contains("change") -> scope.launch {
                hostSay("Sure, let me find something fresh.") { }
                val q = hostQueue(true, null)
                if (q.isNotEmpty()) playAiQueue(q, 0)
            }
            t.contains("like") || t.contains("love") -> {
                song?.let { toggleLikeOf(it) }
                hostSay("Done. That one is in your liked songs.") { }
            }
            else -> hostSay("Sorry, I didn\u2019t catch that. You can say skip, like, more like this, something different, or stop.") { }
        }
    }
    // Speak to the DJ: it stops talking at once, the music dips, and it listens.
    val hostMic: () -> Unit = hostMic@{
        if (!hasMic()) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return@hostMic
        }
        djHost.stopSpeaking()
        controller?.volume = 0.15f
        djHost.listen(
            onText = { controller?.volume = 1f; hostHandle(it) },
            onNothing = { controller?.volume = 1f },
        )
    }
    val startHost: () -> Unit = startHost@{
        if (hostStarting) return@startHost
        hostStarting = true
        stopOtherDj()
        scope.launch {
            val queue = hostQueue(false, null)
            hostStarting = false
            if (queue.isEmpty()) {
                Toast.makeText(context, "Like a few songs first. The DJ plays your favourites.", Toast.LENGTH_LONG).show()
                return@launch
            }
            if (hostListens == 1 && !hasMic()) micPermission.launch(Manifest.permission.RECORD_AUDIO)
            hostOn = true
            hostLastSong = queue.first().videoId
            hostCount = 1
            djHost.start()
            var started = false
            val begin = {
                if (!started) {
                    started = true
                    controller?.volume = 1f
                    playAiQueue(queue, 0)
                }
            }
            val first = queue.first()
            hostSay("Hey there, it\u2019s your AI DJ. I\u2019ve lined up your favourites with a few fresh finds. Up first, ${first.title} by ${first.artist}.") { begin() }
            scope.launch {
                delay(9000)
                begin()
            }
        }
    }
    val stopHost: () -> Unit = {
        hostOn = false
        djHost.stopSpeaking()
        controller?.volume = 1f
    }
    LaunchedEffect(hostOn, song?.videoId) {
        val s = song ?: return@LaunchedEffect
        if (!hostOn || s.videoId == hostLastSong) return@LaunchedEffect
        hostLastSong = s.videoId
        hostCount++
        val ask = hostCount % 5 == 0
        if (hostCount % 2 == 0 || ask) {
            controller?.volume = 0.25f
            val line = if (ask) {
                "That was a good run. Now playing ${s.title} by ${s.artist}. How is the music going? Say skip, more like this, or something different."
            } else {
                "Now playing ${s.title} by ${s.artist}."
            }
            hostSay(line) {
                controller?.volume = 1f
                if (ask && hostListens == 1 && hasMic()) {
                    controller?.volume = 0.15f
                    djHost.listen(
                        onText = { controller?.volume = 1f; hostHandle(it) },
                        onNothing = { controller?.volume = 1f },
                    )
                }
            }
        }
    }
    return DjHostSession(hostOn, djHostPhase, startHost, stopHost, hostMic)
}
