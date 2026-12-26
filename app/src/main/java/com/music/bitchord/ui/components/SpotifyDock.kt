package com.music.bitchord.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.player.PlayerDock

/** The phone's own "play on" panel: speakers, headphones and Bluetooth. */
private fun openOutputs(context: Context) {
    runCatching {
        context.startActivity(
            Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.recoverCatching {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Audiomix: Spotify's mini player, a card of its own in the cover's colour with the line along its foot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotifyMiniCard(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    liked: Boolean,
    onLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    dock: PlayerDock?,
    pull: MiniPlayerPull?,
    progress: () -> Float,
) {
    val context = LocalContext.current
    val tint = com.music.bitchord.ui.player.rememberArtworkColors(song.thumbnailUrl).colors.firstOrNull() ?: Color(0xFF3A3F4F)
    val card = lerp(tint, Color.Black, 0.5f)
    DisposableEffect(Unit) {
        DockState.miniShown.value = true
        onDispose { DockState.miniShown.value = false }
    }
    LaunchedEffect(song.thumbnailUrl) { DockState.cover.value = song.thumbnailUrl }
    Row(
        Modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .miniPlayerGestures(pull = pull, onNext = onNext, onPrevious = onPrevious, locked = controlsLocked, onBlocked = onBlockedControl)
            .clip(RoundedCornerShape(10.dp))
            .background(card)
            .drawBehind {
                // The progress line, held in from the card's sides.
                val inset = 8.dp.toPx()
                val thick = 2.dp.toPx()
                val long = size.width - inset * 2
                val at = Offset(inset, size.height - thick)
                drawRoundRect(Color.White.copy(alpha = 0.25f), at, Size(long, thick), CornerRadius(thick))
                drawRoundRect(Color.White, at, Size(long * progress().coerceIn(0f, 1f), thick), CornerRadius(thick))
            }
            .clickable(onClick = onExpand)
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.thumbnailUrl.artworkAt(226), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).playerDockArt(dock, 6.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.1f)),
        )
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(song.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            Text(song.artist, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
        }
        DockButton({ openOutputs(context) }) { Icon(Icons.Rounded.Devices, "Play on another device", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp)) }
        DockButton(onLike) { Icon(if (liked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline, if (liked) "Liked" else "Like", tint = Color.White, modifier = Modifier.size(24.dp)) }
        DockButton(onPlayPause) {
            if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun DockButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** The tabs on a see-through fade: the page stays faintly visible behind them. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SpotifyTabs(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    onActiveTabTap: () -> Unit,
    onLongPressBar: () -> Unit,
) {
    val page = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to page.copy(alpha = 0.35f), 0.45f to page.copy(alpha = 0.82f), 1f to page.copy(alpha = 0.96f)))
            .windowInsetsPadding(floatingBarInsets)
            .padding(top = 6.dp),
    ) {
        tabs.forEachIndexed { index, tab ->
            val on = index == selectedIndex
            val color = if (on) ink else ink.copy(alpha = 0.55f)
            Column(
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onLongClick = onLongPressBar,
                    ) {
                        com.music.bitchord.ui.podcasts.PodcastNav.close()
                        if (on) onActiveTabTap() else onTabSelected(index)
                    }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(templateIcon(tab.icon, tabs.size) ?: tab.icon, tab.label, tint = color, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    if (tab.label == "Explore") "Browse" else tab.label,
                    color = color, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
                )
            }
        }
    }
}
