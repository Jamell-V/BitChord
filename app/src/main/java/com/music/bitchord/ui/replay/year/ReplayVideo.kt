package com.music.bitchord.ui.replay.year

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.provider.MediaStore
import android.view.Surface
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

/** Records the Replay story to an MP4: each frame of the screen is drawn into a hardware H.264 encoder. */
class ReplayRecorder(private val context: Context, private val fps: Int = 24) {
    private var codec: MediaCodec? = null
    private var surface: Surface? = null
    private var muxer: MediaMuxer? = null
    private var track = -1
    private var muxing = false
    private val info = MediaCodec.BufferInfo()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var w = 0
    private var h = 0
    val file: File = File(context.cacheDir, "replay_${System.currentTimeMillis()}.mp4")
    val frameMs: Long get() = 1000L / fps

    /** Starts the encoder at the shape of what is being recorded, 720 wide. */
    private fun begin(srcW: Int, srcH: Int) {
        w = 720
        h = ((720f * srcH / srcW).toInt() / 2) * 2
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val c = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        c.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        surface = c.createInputSurface()
        c.start()
        codec = c
        muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    }

    /**
     * Holds one finished card on screen for about two seconds, fading in over
     * [prev] and drifting slowly closer, paced in real time because the encoder
     * stamps each frame with the moment it is posted.
     */
    suspend fun pushCard(card: Bitmap, prev: Bitmap?) {
        if (codec == null) begin(card.width, card.height)
        val s = surface ?: return
        val total = fps * 2
        val fade = if (prev == null) 0 else (fps * 0.4f).toInt()
        val fadePaint = Paint(Paint.FILTER_BITMAP_FLAG)
        for (n in 0 until total) {
            val canvas = s.lockHardwareCanvas()
            try {
                val zoom = 1f + 0.05f * n / total
                canvas.save()
                canvas.scale(zoom, zoom, w / 2f, h / 2f)
                canvas.drawBitmap(card, null, Rect(0, 0, w, h), paint)
                if (prev != null && n < fade) {
                    fadePaint.alpha = (255 * (1f - n / fade.toFloat())).toInt().coerceIn(0, 255)
                    canvas.drawBitmap(prev, null, Rect(0, 0, w, h), fadePaint)
                }
                canvas.restore()
            } finally {
                s.unlockCanvasAndPost(canvas)
            }
            drain(false)
            delay(frameMs)
        }
    }

    fun push(bitmap: Bitmap) {
        if (codec == null) begin(bitmap.width, bitmap.height)
        val s = surface ?: return
        val canvas = s.lockHardwareCanvas()
        try {
            canvas.drawBitmap(bitmap, null, Rect(0, 0, w, h), paint)
        } finally {
            s.unlockCanvasAndPost(canvas)
        }
        drain(false)
    }

    private fun drain(end: Boolean) {
        val c = codec ?: return
        var spins = 0
        while (true) {
            val i = c.dequeueOutputBuffer(info, if (end) 10_000 else 0)
            when {
                i == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!end || ++spins > 300) return
                }
                i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    track = muxer!!.addTrack(c.outputFormat)
                    muxer!!.start()
                    muxing = true
                }
                i >= 0 -> {
                    val buf = c.getOutputBuffer(i)
                    if (buf != null && info.size > 0 && muxing && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        buf.position(info.offset)
                        buf.limit(info.offset + info.size)
                        muxer!!.writeSampleData(track, buf, info)
                    }
                    c.releaseOutputBuffer(i, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                }
            }
        }
    }

    /** Ends the recording and closes the file. */
    fun finish(): File? {
        val c = codec ?: return null
        return try {
            c.signalEndOfInputStream()
            drain(true)
            if (muxing) muxer?.stop()
            file
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { c.stop() }
            runCatching { c.release() }
            runCatching { muxer?.release() }
            surface?.release()
            codec = null
        }
    }

    fun discard() {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { muxer?.release() }
        codec = null
        file.delete()
    }
}

/** Copies the finished video into the phone's Movies folder; true when it is there. */
suspend fun saveReplayVideo(context: Context, file: File): Boolean {
    val uri = withContext(Dispatchers.IO) { copyToMovies(context, file, delete = false) }
    return uri != null
}

private fun copyToMovies(context: Context, file: File, delete: Boolean): android.net.Uri? = runCatching {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@runCatching null
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "Audiomix Replay ${System.currentTimeMillis()}.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Audiomix")
    }
    val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
    context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
    if (delete) file.delete()
    uri
}.getOrNull()

/** Copies the finished video into the phone's Movies folder and opens the share sheet. */
suspend fun saveAndShareReplayVideo(context: Context, file: File) {
    withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "Audiomix Replay ${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Audiomix")
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
        file.delete()
        uri
    }.let { uri ->
        if (uri == null) {
            Toast.makeText(context, "Couldn’t save the video on this phone.", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Saved to Movies/Audiomix", Toast.LENGTH_LONG).show()
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Share your Replay").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/**
 * Draws its content as usual and also into a layer, so each frame can be read back for [recorder].
 * Returns the modifier to put on the story's outermost box.
 */
@Composable
fun rememberReplayCapture(recorder: ReplayRecorder?): Modifier {
    val layer: GraphicsLayer = rememberGraphicsLayer()
    LaunchedEffect(recorder) {
        val rec = recorder ?: return@LaunchedEffect
        while (isActive) {
            val started = System.nanoTime()
            runCatching { rec.push(layer.toImageBitmap().asAndroidBitmap()) }
            val spent = (System.nanoTime() - started) / 1_000_000
            delay((rec.frameMs - spent).coerceAtLeast(1))
        }
    }
    return Modifier.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }
}
