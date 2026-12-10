package com.music.bitchord.ui

import com.music.bitchord.data.stats.ListeningStats
import java.time.LocalDate

/** Everything the Home year cards show, worked out from this phone's own listening. */
internal suspend fun buildYearInMusic(y: Int): YearInMusic {
    val data = ListeningStats.year(y)
    val months = LongArray(12)
    val weekdays = LongArray(7)
    data.dayMs.forEach { (date, ms) ->
        val m = date.substring(5, 7).toIntOrNull() ?: return@forEach
        if (m in 1..12) months[m - 1] += ms
        runCatching { LocalDate.parse(date).dayOfWeek.value }.getOrNull()?.let { weekdays[it - 1] += ms }
    }
    val sum = data.summary
    val artist = sum.artists.firstOrNull()
    val song = sum.songs.firstOrNull()?.song
    val album = sum.albums.firstOrNull()
    val genreTotal = sum.genres.take(4).sumOf { it.ms }.coerceAtLeast(1L)
    val hours = sum.hourOfDay
    val hourTotal = hours.sum().coerceAtLeast(1L)
    val night = if (hours.size >= 24) hours.subList(20, 24).sum() else 0L
    val gTotal = sum.genres.take(6).sumOf { it.ms }.coerceAtLeast(1L)
    val today = LocalDate.now()
    val last7 = (6 downTo 0).map { back ->
        val d = today.minusDays(back.toLong())
        val ms = data.dayMs[d.toString()] ?: 0L
        d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()) to ms / 60_000L
    }
    return YearInMusic(
        year = y,
        minutes = months.sum() / 60_000L,
        topArtist = artist?.title,
        months = months.map { it / 60_000L },
        songs = sum.distinctSongs,
        artists = sum.distinctArtists,
        topArtistCover = artist?.artworkUrl,
        topArtistMinutes = (artist?.ms ?: 0L) / 60_000L,
        topSong = song?.title,
        topSongArtist = song?.artist,
        topSongCover = song?.thumbnailUrl,
        topAlbum = album?.title,
        topAlbumArtist = album?.subtitle,
        topAlbumCover = album?.artworkUrl,
        topArtists = sum.artists.take(3).map { YearArtist(it.title, it.artworkUrl) },
        genres = sum.genres.take(4).map { it.title to (it.ms * 100 / genreTotal).toInt() },
        weekdays = weekdays.map { it / 60_000L },
        nightPercent = (night * 100 / hourTotal).toInt(),
        songList = sum.songs.take(8).map { StatSong(it.song.title, it.song.artist, it.song.thumbnailUrl, it.ms / 60_000L, it.plays) },
        artistList = sum.artists.take(5).map { StatArtist(it.title, it.artworkUrl, it.ms / 60_000L) },
        last7 = last7,
        hours = hours.map { it / 60_000L },
        genreList = sum.genres.take(6).map { it.title to (it.ms * 100 / gTotal).toInt() },
        topGenreMinutes = (sum.genres.firstOrNull()?.ms ?: 0L) / 60_000L,
        topGenrePlays = sum.genres.firstOrNull()?.plays ?: 0,
    )
}
