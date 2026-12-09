package com.music.bitchord.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.spotify.SpotifyLibrary
import com.music.bitchord.data.spotify.SpotifyImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Audiomix: bringing music in from elsewhere — every Spotify playlist and the
 * Spotify Liked Songs, and the liked songs kept by other YouTube Music apps
 * (Metrolist, InnerTune, OuterTune, ViMusic and their kin) in their backups.
 *
 * [save] and [like] are wired by the activity to the view model, so what comes
 * in lands as ordinary playlists and likes on the signed-in account.
 */
object AudiomixSync {
    /** Saves a playlist: to YouTube Music when signed in, otherwise on the phone. */
    var save: ((title: String, songs: List<Song>) -> Unit)? = null

    /** Likes one song on the YouTube Music account. */
    var like: ((videoId: String) -> Unit)? = null

    /** Opens the Spotify page. */
    var openSpotify: (() -> Unit)? = null

    /**
     * Copies every Spotify playlist, Liked Songs first, matching each track on
     * YouTube Music. Spotify's Liked Songs are liked on YouTube Music too.
     */
    suspend fun syncSpotify(onProgress: (String) -> Unit): Int = withContext(Dispatchers.IO) {
        val playlists = SpotifyLibrary.playlists()
        var done = 0
        playlists.forEachIndexed { i, playlist ->
            onProgress("Playlist ${i + 1} of ${playlists.size}: ${playlist.name}")
            val tracks = runCatching { SpotifyLibrary.tracks(playlist.id) }.getOrDefault(emptyList())
            if (tracks.isEmpty()) return@forEachIndexed
            val songs = coroutineScope {
                tracks.chunked(6).flatMap { chunk ->
                    chunk.map { t -> async { runCatching { SpotifyImporter.matchTrack(t) }.getOrNull() } }.awaitAll()
                }
            }.filterNotNull().distinctBy { it.videoId }
            if (songs.isEmpty()) return@forEachIndexed
            val liked = playlist.id == SpotifyLibrary.LIKED_ID
            withContext(Dispatchers.Main) {
                save?.invoke(if (liked) "Liked Songs (Spotify)" else playlist.name, songs)
                if (liked) songs.forEach { like?.invoke(it.videoId) }
            }
            done++
        }
        done
    }

    /**
     * Reads the liked songs out of another YouTube Music app's backup (a zip
     * holding its song.db, or the .db itself), and likes each one here.
     * Returns the songs found.
     */
    suspend fun importLikedFromBackup(context: Context, uri: Uri): List<Song> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "audiomix-import").apply { deleteRecursively(); mkdirs() }
        val db = File(dir, "import.db")
        context.contentResolver.openInputStream(uri)?.use { raw ->
            val buffered = raw.buffered()
            buffered.mark(4)
            val head = ByteArray(2)
            buffered.read(head)
            buffered.reset()
            if (head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
                // A zip: take the largest .db inside it (song.db, or the like).
                var best: File? = null
                ZipInputStream(buffered).use { zip ->
                    var n = 0
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val name = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && (name.endsWith(".db") || name == "song.db" || !name.contains('.'))) {
                            val out = File(dir, "e${n++}.db")
                            out.outputStream().use { zip.copyTo(it) }
                            if (best == null || out.length() > best!!.length()) best = out
                        }
                    }
                }
                best?.renameTo(db)
            } else {
                db.outputStream().use { buffered.copyTo(it) }
            }
        }
        if (!db.exists()) return@withContext emptyList()
        val songs = ArrayList<Song>()
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READONLY).use { sql ->
            val tables = sql.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getString(0)) }
            }
            val table = listOf("song", "Song", "songs").firstOrNull { it in tables } ?: return@use
            val cols = sql.rawQuery("PRAGMA table_info($table)", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getString(1)) }
            }
            val likedCol = listOf("liked", "isLiked", "likedAt", "likedDate", "inLibrary").firstOrNull { it in cols }
                ?: return@use
            val thumbCol = listOf("thumbnailUrl", "thumbnail", "artworkUrl").firstOrNull { it in cols }
            val artistInline = listOf("artistsText", "artist", "artistName").firstOrNull { it in cols }
            val hasMap = "song_artist_map" in tables && "artist" in tables
            val artistExpr = when {
                artistInline != null -> "s.$artistInline"
                hasMap -> "(SELECT group_concat(a.name, ', ') FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id)"
                else -> "''"
            }
            val likedWhere = if (likedCol == "liked" || likedCol == "isLiked") "s.$likedCol = 1" else "s.$likedCol IS NOT NULL"
            val q = "SELECT s.id, s.title, $artistExpr, ${thumbCol?.let { "s.$it" } ?: "NULL"} FROM $table s WHERE $likedWhere"
            sql.rawQuery(q, null).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    if (id.length != 11) continue // only YouTube video ids
                    songs += Song(
                        videoId = id,
                        title = c.getString(1).orEmpty(),
                        artist = c.getString(2).orEmpty(),
                        thumbnailUrl = c.getString(3),
                    )
                }
            }
        }
        dir.deleteRecursively()
        val found = songs.distinctBy { it.videoId }
        if (found.isNotEmpty()) withContext(Dispatchers.Main) {
            save?.invoke("Liked from other apps", found)
            found.forEach { like?.invoke(it.videoId) }
        }
        found
    }
}
