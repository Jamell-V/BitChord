package com.music.bitchord.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.music.bitchord.ui.components.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.Customize

/** One line in a hold menu. A [heading] line is a label, not a button. */
class HoldAction(
    val label: String,
    val icon: ImageVector? = null,
    val checked: Boolean = false,
    val heading: Boolean = false,
    val onClick: () -> Unit = {},
)

/**
 * Audiomix: notices a hold — a finger kept still for the long-press time — anywhere on
 * this, even over buttons, and hands where it was to [onHold]. The rest of that touch is
 * swallowed, so the tap underneath doesn't fire as well. Scrolls and taps pass through.
 */
fun Modifier.onHold(key: Any?, topBandPx: Float = Float.MAX_VALUE, onHold: (Offset) -> Unit): Modifier = pointerInput(key, topBandPx) {
    val wait = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // Only a hold near the top (a section's title) when asked, so the cards keep their own hold.
        if (down.position.y > topBandPx) return@awaitEachGesture
        val ended: Boolean? = withTimeoutOrNull(wait) {
            var over = false
            while (!over) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id }
                over = c == null || !c.pressed || c.isConsumed ||
                    (c.position - down.position).getDistance() > viewConfiguration.touchSlop
            }
            true
        }
        if (ended != null) return@awaitEachGesture
        onHold(down.position)
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            e.changes.forEach { it.consume() }
            if (e.changes.none { it.pressed }) break
        }
    }
}

/**
 * Wraps [content] so that holding it (with "Hold anything to edit it" on) opens a small
 * menu by your finger listing [actions]. Off, it is just [content].
 */
@Composable
fun HoldMenu(
    actions: () -> List<HoldAction>,
    modifier: Modifier = Modifier,
    title: String? = null,
    /** Only holds this close to the top count, e.g. a section's title row. */
    topBand: androidx.compose.ui.unit.Dp? = null,
    content: @Composable () -> Unit,
) {
    val on by Customize.holdToEdit.collectAsState()
    if (on != 1) {
        Box(modifier) { content() }
        return
    }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var at by remember { mutableStateOf<Offset?>(null) }
    val bandPx = topBand?.let { with(density) { it.toPx() } } ?: Float.MAX_VALUE
    Box(modifier.onHold(Unit, bandPx) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); at = it }) {
        content()
        val where = at
        DropdownMenu(
            expanded = where != null,
            onDismissRequest = { at = null },
            offset = with(density) { DpOffset((where?.x ?: 0f).toDp(), 0.dp) },
        ) {
            if (title != null) {
                Text(
                    title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding16(),
                )
                HorizontalDivider()
            }
            if (where != null) actions().forEach { a ->
                if (a.heading) {
                    Text(
                        a.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding16(),
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(a.label, fontWeight = if (a.checked) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = a.icon?.let { i -> { Icon(i, null) } },
                        trailingIcon = if (a.checked) ({ Text("✓", fontWeight = FontWeight.Bold) }) else null,
                        onClick = { at = null; a.onClick() },
                    )
                }
            }
        }
    }
}

private fun Modifier.padding16() = padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
