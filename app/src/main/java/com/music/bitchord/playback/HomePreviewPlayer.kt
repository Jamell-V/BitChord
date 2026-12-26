package com.music.bitchord.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.home.CardPreview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Audiomix: plays a few seconds of each of a card's songs, one after the other, while its
 * "Preview" pill is on. It takes audio focus, so what was playing pauses.
 */
@OptIn(UnstableApi::class)
object HomePreviewPlayer {
    private const val SKIP_MS = 30_000L
    private const val CLIP_MS = 12_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: ExoPlayer? = null
    private var job: Job? = null

    fun install(context: Context) {
        val app = context.applicationContext
        CardPreview.start = { card, songs -> start(app, card, songs) }
        CardPreview.stop = { stop() }
        CardPreview.warm = { songs -> warm(app, songs) }
        CardPreview.cool = { songs -> songs.firstOrNull()?.let { waiting.remove(it.videoId)?.release() } }
    }

    /** Players loaded and paused behind the cards on screen, by their first song. */
    private val waiting = LinkedHashMap<String, ExoPlayer>()
    private var playing: Pair<Context, List<Song>>? = null

    private fun make(context: Context): ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
        .setHandleAudioBecomingNoisy(true)
        // A preview is short: no need to hold the usual 50 seconds.
        .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(14_000, 16_000, 300, 1_000).build())
        .build()

    /** Loads a card's first sound ahead of the tap, so unmuting is heard at once. */
    private fun warm(context: Context, songs: List<Song>) {
        val song = songs.firstOrNull() ?: return
        if (song.videoId in waiting) return
        val p = make(context)
        waiting[song.videoId] = p
        while (waiting.size > 3) waiting.remove(waiting.keys.first())?.release()
        scope.launch {
            val wanted = { waiting[song.videoId] === p }
            if (!load(p, song, wanted) && wanted()) {
                waiting.remove(song.videoId)
                p.release()
            }
            songs.drop(1).take(1).filterNot { it.videoId.startsWith("http") }.forEach { clipFor(it) }
        }
    }

    /**
     * Puts [song] in [p] and buffers it: the publisher's own 30 second clip where there
     * is one; if that will not play, a cut from the song itself.
     */
    private suspend fun load(p: ExoPlayer, song: Song, wanted: () -> Boolean): Boolean {
        if (song.videoId.startsWith("http")) {
            if (!wanted()) return false
            p.setMediaItem(MediaItem.fromUri(Uri.parse(song.videoId)), SKIP_MS)
            return buffer(p)
        }
        val clip = clipFor(song)
        if (!wanted()) return false
        if (clip != null) {
            p.setMediaItem(MediaItem.fromUri(Uri.parse(clip)))
            if (buffer(p)) return true
        }
        val media = runCatching { source(song.videoId) }.getOrNull() ?: return false
        if (!wanted()) return false
        p.setMediaSource(media, SKIP_MS)
        return buffer(p)
    }

    /** Clip addresses already found; an empty one means the publisher has none. */
    private val clips = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun start(context: Context, card: String, songs: List<Song>) {
        stop()
        if (songs.isEmpty()) return
        val first = songs.first()
        // Already buffered behind the card: it sounds as soon as it is let go.
        val loaded = waiting.remove(first.videoId)?.let { w ->
            if (w.playbackState == Player.STATE_READY && w.playerError == null) w else { w.release(); null }
        }
        CardPreview.now.value = card to if (loaded != null) "${first.artist} - ${first.title}" else "Loading\u2026"
        val p = loaded ?: make(context)
        player = p
        playing = context to songs
        p.volume = 1f
        loaded?.playWhenReady = true
        job = scope.launch {
            var heard = false
            for ((index, song) in songs.take(5).withIndex()) {
                var ready = index == 0 && loaded != null
                if (!ready) {
                    p.playWhenReady = true
                    ready = load(p, song) { player === p }
                }
                if (!ready) continue
                heard = true
                CardPreview.now.value = card to "${song.artist} - ${song.title}"
                delay(CLIP_MS)
                // Paused from outside (another app, the main player): the preview is over.
                if (!p.playWhenReady) break
            }
            if (!heard) {
                CardPreview.now.value = card to "No preview right now"
                delay(2_000)
            }
            stop()
        }
    }

    /** Buffers what [p] was just given; false if it never became ready to be heard. */
    private suspend fun buffer(p: ExoPlayer): Boolean {
        p.prepare()
        var waited = 0
        while (p.playbackState != Player.STATE_READY && p.playerError == null && waited < 12_000) {
            delay(50); waited += 50
        }
        return p.playbackState == Player.STATE_READY && p.playerError == null
    }

    private suspend fun clipFor(song: Song): String? = withContext(Dispatchers.IO) {
        clips[song.videoId]?.let { return@withContext it.ifEmpty { null } }
        runCatching {
            fun plain(s: String) = s.lowercase().replace(Regex("""\([^)]*\)|\[[^\]]*]|[^\p{L}\p{N}]"""), "")
            val artist = song.artist.substringBefore(',').substringBefore('&').trim()
            val term = java.net.URLEncoder.encode("$artist ${song.title.substringBefore('(').trim()}", "UTF-8")
            val request = okhttp3.Request.Builder().url("https://itunes.apple.com/search?media=music&entity=song&limit=8&term=$term").build()
            com.music.bitchord.data.Http.client.newCall(request).execute().use { r ->
                val rows = org.json.JSONObject(r.body!!.string()).getJSONArray("results")
                (0 until rows.length()).map { rows.getJSONObject(it) }.firstOrNull {
                    plain(it.optString("trackName")).startsWith(plain(song.title)) && plain(it.optString("artistName")).contains(plain(artist))
                }?.optString("previewUrl").orEmpty().also { found -> if (r.isSuccessful) clips[song.videoId] = found }.ifEmpty { null }
            }
        }.getOrNull()
    }

    private suspend fun source(videoId: String): ProgressiveMediaSource? {
        AudioCache.opusShareSource(videoId)?.let { (factory, uri) ->
            return ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(uri))
        }
        val url = withContext(Dispatchers.IO) { runCatching { StreamResolver.resolve(videoId) }.getOrNull() } ?: return null
        val upstream = OkHttpDataSource.Factory(com.music.bitchord.data.Http.client)
            .setDefaultRequestProperties(StreamResolver.mediaHeadersFor(url))
        return ProgressiveMediaSource.Factory(ChunkedDataSource.Factory(upstream, 512L * 1024))
            .createMediaSource(MediaItem.fromUri(Uri.parse(url)))
    }

    private fun stop() {
        job?.cancel()
        job = null
        player?.release()
        player = null
        CardPreview.now.value = null
        // Loaded again, so the next tap on the same card is as quick.
        playing?.let { (context, songs) -> playing = null; warm(context, songs) }
    }
}
