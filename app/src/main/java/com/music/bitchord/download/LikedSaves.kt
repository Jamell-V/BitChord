package com.music.bitchord.download

import android.content.Context
import android.net.Uri
import com.music.bitchord.data.TrackLog
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.playback.AudioCache
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Audiomix: every liked song is kept for offline, in the smallest sound there
 * is, inside the app. Nothing shows: no badge, no row in Downloaded, no file in
 * the phone's music folder. It is only played when there is no connection.
 */
object LikedSaves {
    private const val TAG = "LikedSaves"

    /** Under the lowest rung, so the lowest is what gets picked. */
    const val SMALLEST_KBPS = 40

    private val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")

    @Volatile private var dir: File? = null

    fun install(context: Context) {
        dir = File(context.noBackupFilesDir, "liked").apply { mkdirs() }
    }

    /** The kept copy of [videoId], if there is a whole one. */
    fun uriOf(videoId: String): Uri? =
        dir?.let { File(it, videoId) }?.takeIf { it.isFile && it.length() > 0 }?.let(Uri::fromFile)

    /** Saves what is liked and not yet kept, and drops what has been un-liked. */
    suspend fun sync(ratings: Map<String, LikeStatus>) = withContext(Dispatchers.IO) {
        val folder = dir ?: return@withContext
        ratings.filterValues { it != LikeStatus.LIKE }.keys.filter(YOUTUBE_ID::matches).forEach { File(folder, it).delete() }
        val wanted = ratings.filterValues { it == LikeStatus.LIKE }.keys.filter(YOUTUBE_ID::matches)
        // The heart also starts a download you can see; give it a moment so nothing is fetched twice.
        kotlinx.coroutines.delay(2_000)
        for (id in wanted) {
            if (AudioCache.isOffline()) return@withContext
            val file = File(folder, id)
            if (file.length() > 0 || id in Downloads.saved.value || id in Downloads.active.value) continue
            val part = File(folder, "$id.part")
            try {
                val stream = StreamResolver.resolveForDownload(id, SMALLEST_KBPS, false)
                part.outputStream().use { Downloader.fetch(id, stream, SMALLEST_KBPS, false, it) { _, _ -> } }
                part.renameTo(file)
            } catch (e: CancellationException) {
                part.delete()
                throw e
            } catch (e: Exception) {
                // Tried again the next time the likes are looked at.
                part.delete()
                TrackLog.d(TAG, "could not keep $id: ${e.message}", about = id)
            }
        }
    }
}
