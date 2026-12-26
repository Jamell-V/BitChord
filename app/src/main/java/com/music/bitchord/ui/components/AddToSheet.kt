package com.music.bitchord.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.ui.home.AddTo

/** The sheet a plus opens: keep it, like it, queue it or put it on a playlist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddToSheet(
    onLike: (List<Song>) -> Unit,
    onQueue: (List<Song>) -> Unit,
    /** The full playlist picker, for a single song. */
    onPlaylist: (Song) -> Unit,
) {
    val request = AddTo.request ?: return
    var choosing by remember(request) { mutableStateOf(false) }
    val close = { AddTo.request = null }
    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(request.art, null, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(com.music.bitchord.ui.artCorner(8)))
                Spacer(Modifier.width(14.dp))
                Text(request.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            }
            if (choosing) {
                val playlists by LocalPlaylistStore.playlists.collectAsStateWithLifecycle()
                Choice(com.music.bitchord.ui.components.ThickIcons.Add, "New playlist") {
                    LocalPlaylistStore.keep(request.title, request.songs)
                    close()
                }
                playlists.forEach { playlist ->
                    Choice(com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic, playlist.title) {
                        LocalPlaylistStore.keep(playlist.title, request.songs)
                        close()
                    }
                }
            } else {
                Choice(if (request.kept) com.music.bitchord.ui.icons.PrismGlyphs.CheckCircle else com.music.bitchord.ui.components.ThickIcons.AddCircle, request.keepLabel) {
                    request.keep()
                    close()
                }
                if (request.songs.isNotEmpty()) {
                    Choice(com.music.bitchord.ui.icons.PrismGlyphs.Heart, "Add to Liked Songs") {
                        onLike(request.songs)
                        close()
                    }
                    Choice(com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic, "Add to queue") {
                        onQueue(request.songs)
                        close()
                    }
                    Choice(com.music.bitchord.ui.icons.PrismGlyphs.PlaylistAdd, "Add to playlist") {
                        val single = request.songs.singleOrNull()
                        if (single != null) {
                            close()
                            onPlaylist(single)
                        } else {
                            choosing = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(18.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
