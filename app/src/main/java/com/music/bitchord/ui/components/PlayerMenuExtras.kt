package com.music.bitchord.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import kotlinx.coroutines.delay

/** The listener's own tags on songs, kept on this phone. */
object SongTags {
    private fun store(context: Context) = context.getSharedPreferences("song_tags", Context.MODE_PRIVATE)

    fun of(context: Context, videoId: String): Set<String> = store(context).getStringSet("t:$videoId", null).orEmpty()

    fun all(context: Context): List<String> = store(context).all.filterKeys { it.startsWith("t:") }.values
        .flatMap { (it as? Set<*>).orEmpty().filterIsInstance<String>() }.distinct().sortedBy { it.lowercase() }

    fun set(context: Context, song: Song, tags: Set<String>) {
        store(context).edit().apply {
            if (tags.isEmpty()) {
                remove("t:${song.videoId}")
                remove("s:${song.videoId}")
            } else {
                putStringSet("t:${song.videoId}", tags)
                putString("s:${song.videoId}", listOf(song.title, song.artist, song.thumbnailUrl.orEmpty()).joinToString("\u0001"))
            }
        }.apply()
    }

    fun songs(context: Context, tag: String): List<Song> = store(context).all.keys.filter { it.startsWith("t:") }
        .map { it.removePrefix("t:") }
        .filter { tag in of(context, it) }
        .mapNotNull { id ->
            val parts = store(context).getString("s:$id", null)?.split("\u0001") ?: return@mapNotNull null
            Song(id, parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" }.ifEmpty { null })
        }
}

@Composable
fun TagDialog(song: Song, onPlay: (List<Song>) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var mine by remember(song.videoId) { mutableStateOf(SongTags.of(context, song.videoId)) }
    var typed by remember { mutableStateOf("") }
    val known = remember(mine) { (SongTags.all(context) + mine).distinct() }
    fun save(tags: Set<String>) {
        mine = tags
        SongTags.set(context, song, tags)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tags") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(typed, { typed = it.take(30) }, singleLine = true, label = { Text("New tag") }, modifier = Modifier.fillMaxWidth())
                known.forEach { tag ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(tag in mine, { on -> save(if (on) mine + tag else mine - tag) })
                        Text(tag, Modifier.weight(1f))
                        TextButton({ onDismiss(); onPlay(SongTags.songs(context, tag)) }, enabled = SongTags.songs(context, tag).isNotEmpty()) { Text("Play") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                typed.trim().takeIf { it.isNotEmpty() }?.let { save(mine + it) }
                onDismiss()
            }) { Text("Done") }
        },
    )
}

/** Which rows of the player's menu are folded under "More". */
object MenuFolds {
    private val defaults = setOf("details", "next", "queue")
    private fun store(context: Context) = context.getSharedPreferences("player_menu", Context.MODE_PRIVATE)
    fun hidden(context: Context): Set<String> = store(context).getStringSet("hidden", null) ?: defaults
    fun set(context: Context, hidden: Set<String>) = store(context).edit().putStringSet("hidden", hidden).apply()
}

@Composable
fun EditMenuDialog(rows: List<Pair<String, String>>, hidden: Set<String>, onChange: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit this menu") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text("Switched-off rows move under More.", fontSize = 13.sp)
                rows.forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f))
                        Switch(key !in hidden, { on -> onChange(if (on) hidden - key else hidden + key) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Done") } },
    )
}

/**
 * Immersive mode: the cover over the whole screen, the words large on it in time with the
 * song, no system bars and the screen kept on. A tap or Back returns to the player.
 */
@Composable
fun ImmersivePlayer(song: Song, lyrics: List<LyricLine>?, position: () -> Long, onExit: () -> Unit) {
    BackHandler(onBack = onExit)
    val view = LocalView.current
    DisposableEffect(view) {
        val window = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            bars?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    var current by remember(song.videoId) { mutableIntStateOf(0) }
    LaunchedEffect(song.videoId, lyrics) {
        while (true) {
            val now = position()
            current = lyrics?.indexOfLast { it.timeMs <= now }?.coerceAtLeast(0) ?: 0
            delay(200)
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null, onClick = onExit)) {
        AsyncImage(song.thumbnailUrl.artworkAt(1080), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.5f to Color.Black.copy(alpha = 0.55f), 1f to Color.Black.copy(alpha = 0.9f))))
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 36.dp)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (!lyrics.isNullOrEmpty()) {
                    val list = rememberLazyListState()
                    LaunchedEffect(current) { list.animateScrollToItem(current) }
                    LazyColumn(
                        state = list,
                        userScrollEnabled = false,
                        contentPadding = PaddingValues(top = maxHeight * 0.4f, bottom = maxHeight * 0.6f),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        itemsIndexed(lyrics) { index, line ->
                            Text(
                                line.text.ifBlank { "\u266a" },
                                color = Color.White.copy(alpha = if (index == current) 1f else 0.38f),
                                fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
            Text(song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, textAlign = TextAlign.Start)
            Text(song.artist, color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, maxLines = 1)
        }
    }
}
