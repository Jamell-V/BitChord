package com.music.bitchord.ui.screens

import com.music.bitchord.R
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.artworkAt

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import com.music.bitchord.ui.components.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.playingRowMatcher
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.ROW_DIVIDER_INSET
import com.music.bitchord.ui.components.SongRow
import com.music.bitchord.ui.components.songListSkeleton

/**
 * What the account has been listening to, most recent first.
 *
 * A plain list rather than a page with a header: no single cover stands for a
 * history, and borrowing one — the newest track's, say — would claim the page
 * belonged to it.
 *
 * Tapping a row plays it with the rest of the history behind it, so the list
 * doubles as a queue that has already been approved once. That is the useful
 * reading of a history: not a receipt, but everything worth playing again.
 */
@Composable
fun HistoryScreen(
    state: UiState<List<Song>>,
    listState: LazyListState,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // What this phone played comes first, the song playing now on top; the account's
    // older history follows. Where both know a song, the account's row is used, as it
    // can be taken out of the history again.
    val account = (state as? UiState.Success)?.data.orEmpty()
    val played = com.music.bitchord.ui.home.RecentPlays.songs
    val latest = remember(account, played) {
        val known = account.associateBy { it.videoId }
        (played.map { known[it.videoId] ?: it } + account).distinctBy { it.videoId }
    }
    val sort by com.music.bitchord.ui.Customize.recentsSort.collectAsStateWithLifecycle()
    val grid by com.music.bitchord.ui.Customize.recentsGrid.collectAsStateWithLifecycle()
    val songs = remember(latest, sort) {
        when (sort) {
            1 -> latest.sortedBy { it.title.lowercase() }
            2 -> latest.sortedBy { it.artist.lowercase() }
            else -> latest
        }
    }
    val isCurrentRow = playingRowMatcher(songs, currentSong)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "history:heading") {
            RecentsHeading(sort, grid == 1)
        }
        if (songs.isEmpty()) {
            if (state is UiState.Loading) songListSkeleton(count = 10, keyPrefix = "skeleton:history")
            else if (state is UiState.Error) item(key = "history:message") {
                MessageState(
                    message = state.message,
                    actionLabel = stringResource(R.string.try_again),
                    onAction = onRetry,
                )
            }
        } else if (grid == 1) {
            val rows = songs.chunked(3)
            items(count = rows.size, key = { "grid:${rows[it].first().videoId}:$it" }) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rows[row].forEach { song ->
                        Column(
                            Modifier.weight(1f).combinedClickable(
                                onClick = { onSongClick(songs, songs.indexOf(song)) },
                                onLongClick = { onSongLongPress(song) },
                            ),
                        ) {
                            AsyncImage(
                                model = song.thumbnailUrl.artworkAt(360),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(com.music.bitchord.ui.artCorner(10))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                            Text(
                                song.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCurrentRow(song)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            Text(
                                song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    repeat(3 - rows[row].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            // The videoId alone is not a key here: a list keyed on something that
            // could repeat is one bad response away from a crash.
            itemsIndexed(songs) { index, song ->
                SongRow(
                    song = song,
                    onClick = { onSongClick(songs, index) },
                    onLongPress = { onSongLongPress(song) },
                    onSwipeToQueue = { onSongSwipe(song) },
                    isCurrent = isCurrentRow(song),
                    isPlaying = isCurrentRow(song) && isPlaying,
                    searchPlayingStyle = true,
                )
                if (index < songs.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

/** "Recents", with the order and the list or grid choice beside it. */
@Composable
private fun RecentsHeading(sort: Int, grid: Boolean) {
    val names = listOf("Latest played", "Title", "Artist")
    var choosing by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Recents", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = ink, modifier = Modifier.weight(1f))
        Box {
            IconButton(onClick = { choosing = true }) {
                Icon(com.music.bitchord.ui.icons.BitChordIcons.SpotifySort, "Sort", tint = ink)
            }
            DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                names.forEachIndexed { i, name ->
                    DropdownMenuItem(
                        text = { Text(name, fontWeight = if (i == sort) FontWeight.Bold else FontWeight.Normal) },
                        onClick = {
                            choosing = false
                            com.music.bitchord.data.settings.AppSettings.setCustom("recents_sort", i)
                        },
                    )
                }
            }
        }
        IconButton(onClick = { com.music.bitchord.data.settings.AppSettings.setCustom("recents_grid", if (grid) 0 else 1) }) {
            Icon(if (grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView, if (grid) "Show as list" else "Show as grid", tint = ink)
        }
    }
}

/** Keyed on both, for the reason given at the call site. */
private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexed(
    songs: List<Song>,
    row: @Composable (Int, Song) -> Unit,
) = items(
    count = songs.size,
    key = { "${songs[it].videoId}:$it" },
) { index -> row(index, songs[index]) }
