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
    }

    private fun start(context: Context, card: String, songs: List<Song>) {
        stop()
        if (songs.isEmpty()) return
        CardPreview.now.value = card to "Loading\u2026"
        val p = ExoPlayer.Builder(context)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = p
        job = scope.launch {
            for (song in songs.take(5)) {
                // The publisher's own 30 second clip where there is one; else a cut from the song.
                val clip = clipFor(song)
                if (clip != null) p.setMediaItem(MediaItem.fromUri(Uri.parse(clip)))
                else p.setMediaSource(source(song.videoId) ?: continue, SKIP_MS)
                p.prepare()
                p.playWhenReady = true
                var waited = 0
                while (p.playbackState != Player.STATE_READY && p.playerError == null && waited < 15_000) {
                    delay(100); waited += 100
                }
                if (p.playbackState != Player.STATE_READY) continue
                CardPreview.now.value = card to "${song.artist} - ${song.title}"
                delay(CLIP_MS)
                // Paused from outside (another app, the main player): the preview is over.
                if (!p.playWhenReady) break
            }
            stop()
        }
    }

    private suspend fun clipFor(song: Song): String? = withContext(Dispatchers.IO) {
        runCatching {
            fun plain(s: String) = s.lowercase().replace(Regex("""\([^)]*\)|\[[^\]]*]|[^\p{L}\p{N}]"""), "")
            val artist = song.artist.substringBefore(',').substringBefore('&').trim()
            val term = java.net.URLEncoder.encode("$artist ${song.title.substringBefore('(').trim()}", "UTF-8")
            val request = okhttp3.Request.Builder().url("https://itunes.apple.com/search?media=music&entity=song&limit=8&term=$term").build()
            com.music.bitchord.data.Http.client.newCall(request).execute().use { r ->
                val rows = org.json.JSONObject(r.body!!.string()).getJSONArray("results")
                (0 until rows.length()).map { rows.getJSONObject(it) }.firstOrNull {
                    plain(it.optString("trackName")) == plain(song.title) && plain(it.optString("artistName")).contains(plain(artist))
                }?.optString("previewUrl")?.ifEmpty { null }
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
