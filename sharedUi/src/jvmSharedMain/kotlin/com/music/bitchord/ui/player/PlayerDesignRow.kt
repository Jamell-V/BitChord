package com.music.bitchord.ui.player

import com.music.bitchord.ui.components.onHold
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.PlayerDesign
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons

/**
 * Audiomix: the bottom row drawn the way the chosen player design's preview shows it —
 * chips, tabs, bare icons, circles, a two-button row, text tabs or nothing at all.
 * Wherever lyrics, video or the queue appear they are always the same three glyphs
 * (speech bubble, camera, queue list); only what sits around them changes.
 *
 * Returns false for the glass capsule, which [PlayerActionRow] already draws as its own.
 */
@Composable
internal fun DesignActionRow(
    d: PlayerDesign,
    lyricsOpen: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    videoAvailable: Boolean,
    videoActive: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenOutput: () -> Unit,
    onOpenVideo: () -> Unit,
): Boolean {
    val ink = PlayerInk.color
    val accent = d.colours.accent
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF1E1E22) else Color.White
    // Lit while the video is showing.
    val videoInk = if (videoActive) accent else if (videoAvailable) ink else ink.copy(alpha = 0.3f)
    when (d.capsule) {
        // Soft chips: icon and word in each chip, the first one filled with the design's colour.
        1 -> Row(Modifier.playerRowHold(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            playerRowOrder().forEachIndexed { i, k ->
                val on = if (k == 1) videoActive else i == 0
                val fill = if (on) accent else ink.copy(alpha = 0.08f)
                val tint = if (on) onAccent else ink
                when (k) {
                    0 -> Chip(BitChordIcons.ChatQuote, "Lyrics", tint, fill, onToggleLyrics)
                    1 -> Chip(BitChordIcons.VideoCamera, "Video", tint, fill, onOpenVideo)
                    else -> Chip(BitChordIcons.QueuePlay, "Up next", tint, fill, onToggleQueue, Haptic.Expand)
                }
            }
        }
        // Labelled tabs: four icons with their names under them, the first in the design's colour.
        2 -> Row(Modifier.fillMaxWidth().playerRowHold(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tab(BitChordIcons.ChatQuote, "Lyrics", accent, onToggleLyrics)
            Tab(BitChordIcons.VideoCamera, "Video", if (videoActive) accent else ink.copy(alpha = 0.7f), onOpenVideo)
            Tab(BitChordIcons.QueuePlay, "Queue", ink.copy(alpha = 0.7f), onToggleQueue, Haptic.Expand)
            Tab(com.music.bitchord.ui.icons.PrismGlyphs.Cast, "Output", ink.copy(alpha = 0.7f), onOpenOutput)
        }
        // Bare icons: five plain glyphs across the bottom.
        3 -> Row(Modifier.fillMaxWidth().playerRowHold(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Bare(BitChordIcons.ChatQuote, "Lyrics", ink.copy(alpha = if (lyricsOpen) 1f else 0.7f), onToggleLyrics)
            Bare(com.music.bitchord.ui.icons.PrismGlyphs.Shuffle, "Shuffle", if (shuffleEnabled) accent else ink.copy(alpha = 0.7f), onToggleShuffle)
            Bare(com.music.bitchord.ui.icons.PrismGlyphs.Cast, "Output", ink.copy(alpha = 0.7f), onOpenOutput)
            Bare(com.music.bitchord.ui.icons.PrismGlyphs.Repeat, "Repeat", if (repeatMode != RepeatModes.OFF) accent else ink.copy(alpha = 0.7f), onCycleRepeat)
            Bare(BitChordIcons.QueuePlay, "Up next", ink.copy(alpha = 0.7f), onToggleQueue, Haptic.Expand)
        }
        // Floating circles: each glyph in its own soft round button.
        4 -> Row(Modifier.playerRowHold(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            playerRowOrder().forEach { k ->
                when (k) {
                    0 -> Circle(BitChordIcons.ChatQuote, "Lyrics", ink, onToggleLyrics)
                    1 -> Circle(BitChordIcons.VideoCamera, "Video", videoInk, onOpenVideo)
                    else -> Circle(BitChordIcons.QueuePlay, "Up next", ink, onToggleQueue, Haptic.Expand)
                }
            }
        }
        // Two-button row: one wide pill split in two, lyrics and up next.
        5 -> Row(
            Modifier.fillMaxWidth(0.9f).height(48.dp).clip(CircleShape).background(ink.copy(alpha = 0.07f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Half(BitChordIcons.ChatQuote, "Lyrics", ink, onToggleLyrics, Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(22.dp).background(ink.copy(alpha = 0.15f)))
            Half(BitChordIcons.QueuePlay, "Up next", ink, onToggleQueue, Modifier.weight(1f), Haptic.Expand)
        }
        // Nothing: the design keeps the bottom clear. Lyrics open from the line under the
        // title, the queue from a swipe up.
        6 -> Spacer(Modifier.height(40.dp))
        // Underline tabs: three words, the first underlined in the design's colour.
        7 -> Row(Modifier.playerRowHold(), horizontalArrangement = Arrangement.spacedBy(30.dp)) {
            playerRowOrder().forEachIndexed { i, k ->
                val on = if (k == 1) videoActive else i == 0
                val c = if (on) ink else ink.copy(alpha = 0.5f)
                val line = if (on) accent else null
                when (k) {
                    0 -> Word("Lyrics", c, line, onToggleLyrics)
                    1 -> Word("Video", c, line, onOpenVideo)
                    else -> Word("Up next", c, line, onToggleQueue, Haptic.Expand)
                }
            }
        }
        else -> return false
    }
    return true
}

@Composable
private fun Modifier.tap(haptic: Haptic, onClick: () -> Unit): Modifier {
    val haptics = rememberHaptics()
    return clickable(remember { MutableInteractionSource() }, null) { haptics.play(haptic); onClick() }
}

@Composable
private fun Chip(icon: ImageVector, label: String, ink: Color, fill: Color, onClick: () -> Unit, haptic: Haptic = Haptic.Tap) {
    Row(
        Modifier.clip(CircleShape).background(fill).tap(haptic, onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Tab(icon: ImageVector, label: String, ink: Color, onClick: () -> Unit, haptic: Haptic = Haptic.Tap) {
    Column(Modifier.tap(haptic, onClick).padding(horizontal = 8.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(24.dp))
        Text(label, color = ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun Bare(icon: ImageVector, label: String, ink: Color, onClick: () -> Unit, haptic: Haptic = Haptic.Tap) {
    Box(Modifier.size(48.dp).tap(haptic, onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Circle(icon: ImageVector, label: String, ink: Color, onClick: () -> Unit, haptic: Haptic = Haptic.Tap) {
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(PlayerInk.color.copy(alpha = 0.09f))
            .border(1.dp, PlayerInk.color.copy(alpha = 0.10f), CircleShape).tap(haptic, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Half(icon: ImageVector, label: String, ink: Color, onClick: () -> Unit, modifier: Modifier, haptic: Haptic = Haptic.Tap) {
    Row(modifier.height(48.dp).tap(haptic, onClick), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Word(label: String, ink: Color, underline: Color?, onClick: () -> Unit, haptic: Haptic = Haptic.Tap) {
    Column(Modifier.tap(haptic, onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = ink, fontSize = 15.sp, fontWeight = if (underline != null) FontWeight.SemiBold else FontWeight.Medium)
        Box(Modifier.padding(top = 4.dp).width(28.dp).height(2.dp).background(underline ?: Color.Transparent, CircleShape))
    }
}

private val ROW_PERMS = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0))
private val ROW_NAMES = listOf("Lyrics", "Video", "Up next")

/** Audiomix: lyrics (0), video (1) and up next (2) in the order you dragged them into. */
@Composable
internal fun playerRowOrder(): List<Int> {
    val v by com.music.bitchord.ui.Customize.playerRowOrder.collectAsState()
    return ROW_PERMS.getOrElse(v) { ROW_PERMS[0] }
}

/** Holding the player's bottom row opens "Rearrange buttons". */
@Composable
internal fun Modifier.playerRowHold(): Modifier {
    val on by com.music.bitchord.ui.Customize.holdToEdit.collectAsState()
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (open) {
        val now = playerRowOrder()
        com.music.bitchord.ui.components.RearrangeDialog(
            title = "Rearrange buttons",
            items = now.map { ROW_NAMES[it] },
            onDismiss = { open = false },
            onDone = { picked ->
                val code = ROW_PERMS.indexOf(picked.map { ROW_NAMES.indexOf(it) })
                if (code >= 0) com.music.bitchord.ui.CustomizeStore.set("player_row_order", code)
                open = false
            },
        )
    }
    if (on != 1) return this
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    return onHold(Unit) { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); open = true }
}
