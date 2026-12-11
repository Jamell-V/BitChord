package com.music.bitchord.ui

import com.music.bitchord.data.stats.ListeningStats
import java.time.LocalDate

/** Everything the Home year cards show, worked out from this phone's own listening. */
internal suspend fun buildYearInMusic(y: Int, periodPick: Int = 0): YearInMusic {
    val data = ListeningStats.year(y)
    // Audiomix: Home's card can cover today, this week, this month or all time instead of the year.
    val period = when (periodPick) {
        1 -> com.music.bitchord.data.stats.ReplayPeriod.TODAY
        2 -> com.music.bitchord.data.stats.ReplayPeriod.THIS_WEEK
        3 -> com.music.bitchord.data.stats.ReplayPeriod.THIS_MONTH
        4 -> com.music.bitchord.data.stats.ReplayPeriod.ALL_TIME
        else -> null
    }
    val periodSummary = period?.let { ListeningStats.summary(it) }
    val periodLabel = when (periodPick) {
        1 -> "Today"
        2 -> "This week"
        3 -> LocalDate.now().month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
        4 -> "All time"
        else -> ""
    }
    val months = LongArray(12)
    val weekdays = LongArray(7)
    data.dayMs.forEach { (date, ms) ->
        val m = date.substring(5, 7).toIntOrNull() ?: return@forEach
        if (m in 1..12) months[m - 1] += ms
        runCatching { LocalDate.parse(date).dayOfWeek.value }.getOrNull()?.let { weekdays[it - 1] += ms }
    }
    val sum = periodSummary ?: data.summary
    // Ask for the genres of the top artists, so they are ready next time.
    sum.artists.take(20).forEach { com.music.bitchord.data.stats.ArtistFacts.noticed(it.title) }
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
    com.music.bitchord.ui.fetchOnlineFacts(
        sum.artists.take(10).map { it.title },
        sum.songs.take(10).map { it.song.title to it.song.artist },
    )
    return YearInMusic(
        year = y,
        periodLabel = periodLabel,
        minutes = if (periodSummary != null) periodSummary.minutes else months.sum() / 60_000L,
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
        songList = sum.songs.take(10).map { StatSong(it.song.title, it.song.artist, it.song.thumbnailUrl, it.ms / 60_000L, it.plays, it.song) },
        artistList = sum.artists.take(10).map { StatArtist(it.title, it.artworkUrl, it.ms / 60_000L, com.music.bitchord.data.stats.ArtistFacts.browseIdFor(it.title)) },
        last7 = last7,
        hours = hours.map { it / 60_000L },
        genreList = if (sum.genres.isNotEmpty()) sum.genres.take(6).map { it.title to (it.ms * 100 / gTotal).toInt() } else {
            val at = sum.artists.take(6)
            val tot = at.sumOf { it.ms }.coerceAtLeast(1L)
            at.map { it.title to (it.ms * 100 / tot).toInt() }
        },
        genresFromArtists = sum.genres.isEmpty() && sum.artists.isNotEmpty(),
        bestMonth = (months.indices.maxByOrNull { months[it] } ?: 0) + 1,
        topGenreMinutes = ((sum.genres.firstOrNull() ?: sum.artists.firstOrNull())?.ms ?: 0L) / 60_000L,
        topGenrePlays = sum.genres.firstOrNull()?.plays ?: 0,
    )
}
