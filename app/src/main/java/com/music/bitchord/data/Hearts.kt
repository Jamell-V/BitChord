package com.music.bitchord.data

import android.content.Context
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song

/**
 * One answer to "is this song liked?" for the player, the notification and the
 * widgets. A downloaded copy and the streamed song are the same song, so a
 * heart set on either shows on both.
 */
object Hearts {
    private const val PREFS = "audiomix_hearts"
    private const val LIKED = "liked"
    private const val DISLIKED = "disliked"
    private val YOUTUBE_ID = Regex("[A-Za-z0-9_-]{11}")

    /** Restores saved ratings and keeps them saved from here on. */
    fun install(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(LIKED, null).orEmpty().associateWith { LikeStatus.LIKE } +
            prefs.getStringSet(DISLIKED, null).orEmpty().associateWith { LikeStatus.DISLIKE }
        LikeState.attach(saved) { ratings ->
            prefs.edit()
                .putStringSet(LIKED, ratings.filterValues { it == LikeStatus.LIKE }.keys.toSet())
                .putStringSet(DISLIKED, ratings.filterValues { it == LikeStatus.DISLIKE }.keys.toSet())
                .apply()
        }
    }

    /** Whether [song] exists on YouTube, so it can be rated there. */
    fun isOnYouTube(song: Song): Boolean = YOUTUBE_ID.matches(song.videoId)

    /** The entries of the device's own Liked playlist that are this song. */
    private fun deviceEntries(song: Song): List<Song> =
        OfflinePlaylists.playlists.value.firstOrNull { it.isLiked }?.songs.orEmpty().filter {
            (song.localUri != null && it.localUri == song.localUri) ||
                (isOnYouTube(song) && it.videoId == song.videoId)
        }

    fun isLiked(song: Song): Boolean =
        deviceEntries(song).isNotEmpty() ||
            (isOnYouTube(song) && LikeState.overrides.value[song.videoId] == LikeStatus.LIKE)

    /**
     * Brings the device's Liked playlist in line with [liked]. The YouTube
     * rating is the caller's to send, since it goes over the network.
     */
    fun setOnDevice(song: Song, liked: Boolean) {
        if (!liked) {
            deviceEntries(song).forEach { OfflinePlaylists.toggleLike(it) }
        } else if (song.localUri != null && !OfflinePlaylists.isLiked(song)) {
            OfflinePlaylists.toggleLike(song)
        }
    }
}
