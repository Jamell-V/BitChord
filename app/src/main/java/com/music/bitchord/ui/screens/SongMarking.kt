package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song

/**
 * Audiomix: what can be done with songs marked on a playlist, album or Liked songs page.
 * Set by the screen that shows the page; a null action leaves its button off the bar.
 */
class MarkActions(
    val onPlay: (List<Song>) -> Unit,
    val onPlayNext: ((List<Song>) -> Unit)? = null,
    val onAddToPlaylist: (List<Song>) -> Unit,
    val onDownload: (List<Song>) -> Unit,
    /** Takes them off this playlist — or unlikes them on Liked songs. Null where nothing can be removed. */
    val onRemove: ((List<Song>) -> Unit)? = null,
    /** Opens the page's rearrange view. Null where the order can't be changed. */
    val onRearrange: (() -> Unit)? = null,
    /** The song's own full menu, for when just one is marked. */
    val onMore: (Song) -> Unit,
)

/** Which songs are marked, by their place on the page. */
@Stable
class SongMarks {
    var keys by mutableStateOf<Set<String>>(emptySet())
        private set
    val marking: Boolean get() = keys.isNotEmpty()
    fun has(key: String) = key in keys
    fun toggle(key: String) { keys = if (key in keys) keys - key else keys + key }
    fun all(allKeys: Collection<String>) { keys = allKeys.toSet() }
    fun clear() { keys = emptySet() }
}

/** A tick in a circle at the start of a marked (or markable) row. */
@Composable
internal fun MarkTick(on: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (on) accent else Color.Transparent)
            .border(1.6.dp, if (on) accent else ink.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (on) Icon(com.music.bitchord.ui.icons.PrismGlyphs.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/**
 * The bar that rises while songs are marked: how many, and big labelled buttons for
 * everything that can be done with them.
 */
@Composable
internal fun MarkBar(
    marks: SongMarks,
    marked: List<Song>,
    everyKey: List<String>,
    actions: MarkActions,
    accent: Color,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = { marks.clear() },
    showMarkAll: Boolean = true,
) {
    AnimatedVisibility(
        visible = marks.marking,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        val cs = MaterialTheme.colorScheme
        val shape = com.music.bitchord.ui.appCorner(24)
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(18.dp, shape)
                .clip(shape)
                .background(cs.surface)
                .padding(vertical = 10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (marked.size == 1) "1 song marked · tap more" else "${marked.size} songs marked",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                val everything = marked.size >= everyKey.size
                if (showMarkAll) Text(
                    if (everything) "Unmark all" else "Mark all",
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = accent,
                    modifier = Modifier.clip(CircleShape).clickable { if (everything) marks.clear() else marks.all(everyKey) }.padding(8.dp),
                )
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(cs.onSurface.copy(alpha = 0.07f)).clickable { onClear() },
                    contentAlignment = Alignment.Center,
                ) { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Close, "Done", tint = cs.onSurface, modifier = Modifier.size(18.dp)) }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                fun done(f: (List<Song>) -> Unit): () -> Unit = { val s = marked; onClear(); f(s) }
                MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.Play, "Play", done(actions.onPlay))
                actions.onPlayNext?.let { MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic, "Play next", done(it)) }
                MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.PlaylistAdd, "Add to\nplaylist", done(actions.onAddToPlaylist))
                MarkButton(com.music.bitchord.ui.components.ThickIcons.Download, "Download", done(actions.onDownload))
                actions.onRearrange?.let { r -> MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.SwapVertical, "Rearrange", { onClear(); r() }) }
                actions.onRemove?.let { MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.Delete, "Remove", done(it), Color(0xFFE5484D)) }
                if (marked.size == 1) MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.More, "More", { val s = marked.first(); onClear(); actions.onMore(s) })
                if (showMarkAll && marked.size < everyKey.size) MarkButton(com.music.bitchord.ui.icons.PrismGlyphs.DoneAll, "Mark all", { marks.all(everyKey) })
            }
        }
    }
}

@Composable
private fun MarkButton(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Column(
        Modifier.clip(com.music.bitchord.ui.appCorner(14)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = 0.09f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
        Text(
            label, fontSize = 11.sp, lineHeight = 13.sp, color = tint, fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
    }
}


/** The mark bar for songs marked anywhere — see [com.music.bitchord.ui.components.SongMarks]. */
@Composable
fun GlobalMarkBarContent(marked: List<Song>, actions: MarkActions, modifier: Modifier = Modifier) {
    val marks = androidx.compose.runtime.remember { SongMarks() }
    // Mirrors the shared list so the bar can be drawn with the same pieces as before.
    marks.all(marked.map { it.videoId })
    val shared = com.music.bitchord.ui.components.SongMarks
    MarkBar(
        marks = marks,
        marked = marked,
        everyKey = marked.map { it.videoId },
        actions = actions,
        accent = MaterialTheme.colorScheme.primary,
        modifier = modifier,
        onClear = { shared.clear() },
        showMarkAll = false,
    )
}
