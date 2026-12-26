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
        CardPreview.warm = { songs -> scope.launch { songs.take(2).filterNot { it.videoId.startsWith("http") }.forEach { clipFor(it) } } }
    }

    /** Clip addresses already found; an empty one means the publisher has none. */
    private val clips = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun start(context: Context, card: String, songs: List<Song>) {
        stop()
        if (songs.isEmpty()) return
        CardPreview.now.value = card to "Loading\u2026"
        val p = ExoPlayer.Builder(context)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = p
        p.volume = 1f
        job = scope.launch {
            var heard = false
            for (song in songs.take(5)) {
                // The publisher's own 30 second clip where there is one; if that will not
                // play, a cut from the song itself.
                var ready = false
                val own = song.videoId.startsWith("http")
                if (own) {
                    p.setMediaItem(MediaItem.fromUri(Uri.parse(song.videoId)), SKIP_MS)
                    ready = begin(p)
                }
                val clip = if (own) null else clipFor(song)
                if (clip != null) {
                    ready = runCatching { p.setMediaItem(MediaItem.fromUri(Uri.parse(clip))) }.isSuccess && begin(p)
                }
                if (!ready && !own) {
                    val media = runCatching { source(song.videoId) }.getOrNull() ?: continue
                    p.setMediaSource(media, SKIP_MS)
                    ready = begin(p)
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

    /** Starts what [p] was just given; false if it never became ready to be heard. */
    private suspend fun begin(p: ExoPlayer): Boolean {
        p.prepare()
        p.playWhenReady = true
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
    }
}
