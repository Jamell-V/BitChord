package com.music.bitchord.ui.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.music.bitchord.ui.components.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.CustomizeStore
import com.music.bitchord.ui.components.onHold

/** Audiomix: holding the cover on the main player opens [PlayerLookMenu] where the finger was. */
@Composable
internal fun Modifier.playerLookHold(at: MutableState<Offset?>, enabled: Boolean): Modifier {
    val on by Customize.holdToEdit.collectAsState()
    // Not over lyrics or the queue, which have holds of their own.
    if (on != 1 || !enabled) return this
    val haptics = LocalHapticFeedback.current
    return onHold(Unit) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); at.value = it }
}

/** A small menu of everything about the player's look that can be changed on the spot. */
@Composable
internal fun PlayerLookMenu(at: MutableState<Offset?>) {
    val where = at.value
    val density = LocalDensity.current
    val source by Customize.playerFadeSource.collectAsState()
    val moving by Customize.playerMoving.collectAsState()
    val handle by Customize.playerHandle.collectAsState()
    val quality by Customize.showQualityBadge.collectAsState()
    val grain by Customize.screenGrain.collectAsState()
    val softness by Customize.playerSoftness.collectAsState()
    DropdownMenu(
        expanded = where != null,
        onDismissRequest = { at.value = null },
        offset = with(density) { DpOffset((where?.x ?: 0f).toDp(), 0.dp) },
    ) {
        Heading("Background colour from")
        listOf("Song cover" to 0, "Album cover" to 3, "Artist photo" to 4, "Design colours" to 1).forEach { (n, v) ->
            Choice(n, (if (source == 2) 0 else source) == v, com.music.bitchord.ui.icons.PrismGlyphs.Palette) { CustomizeStore.set("player_fade_source", v) }
        }
        HorizontalDivider()
        Heading("Softness")
        listOf("Rich" to 20, "Soft" to 55, "Softest" to 90).forEach { (n, v) ->
            val now = when { softness < 38 -> 20; softness < 73 -> 55; else -> 90 }
            Choice(n, now == v) { CustomizeStore.set("player_softness", v) }
        }
        HorizontalDivider()
        Heading("Grain on every page")
        listOf("Off" to 0, "Like the player" to 4, "Theme's own" to 7, "Fine" to 5, "Film" to 2).forEach { (n, v) ->
            Choice(n, grain == v, Icons.Rounded.Grain) { CustomizeStore.set("screen_grain", v) }
        }
        HorizontalDivider()
        Choice(if (moving == 1) "Slow moving light: on" else "Slow moving light: off", false) { CustomizeStore.set("player_moving", if (moving == 1) 0 else 1) }
        Choice(if (handle == 1) "Hide the little bar at the top" else "Show the little bar at the top", false) { CustomizeStore.set("player_handle", if (handle == 1) 0 else 1) }
        Choice(if (quality == 1) "Hide audio quality words" else "Show audio quality words", false) { CustomizeStore.set("quality_badge", if (quality == 1) 0 else 1) }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun Choice(text: String, checked: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal) },
        leadingIcon = icon?.let { i -> { Icon(i, null) } },
        trailingIcon = if (checked) ({ Text("✓", fontWeight = FontWeight.Bold) }) else null,
        onClick = onClick,
    )
}
