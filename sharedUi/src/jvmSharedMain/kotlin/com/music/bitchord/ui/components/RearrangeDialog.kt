package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt

private val ROW_HEIGHT = 56.dp

/**
 * Audiomix: a list to put in your own order — drag a row by its handle (or anywhere on it)
 * up or down, then Done. Used for Home sections and the nav bar's tabs.
 */
@Composable
fun RearrangeDialog(
    title: String,
    items: List<String>,
    onDismiss: () -> Unit,
    onDone: (List<String>) -> Unit,
) {
    val order = remember(items) { mutableStateListOf<String>().apply { addAll(items) } }
    val dragging = remember { mutableIntStateOf(-1) }
    val offset = remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { ROW_HEIGHT.toPx() }
    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().shadow(24.dp, com.music.bitchord.ui.appCorner(28))
                .background(cs.surface, com.music.bitchord.ui.appCorner(28)).padding(vertical = 18.dp),
        ) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = cs.onSurface, modifier = Modifier.padding(horizontal = 22.dp))
            Text("Drag to move. Done saves.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 2.dp, bottom = 10.dp))
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                order.forEachIndexed { i, label ->
                    val lifted = dragging.intValue == i
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(ROW_HEIGHT)
                            .graphicsLayer {
                                if (lifted) { translationY = offset.floatValue; scaleX = 1.03f; scaleY = 1.03f; shadowElevation = 16f }
                            }
                            .background(if (lifted) cs.surfaceVariant else cs.surface)
                            .pointerInput(label) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragging.intValue = order.indexOf(label); offset.floatValue = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = { dragging.intValue = -1; offset.floatValue = 0f },
                                    onDragCancel = { dragging.intValue = -1; offset.floatValue = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        offset.floatValue += amount.y
                                        val from = dragging.intValue
                                        if (from < 0) return@detectDragGestures
                                        val steps = (offset.floatValue / rowPx).roundToInt()
                                        val to = (from + steps).coerceIn(0, order.lastIndex)
                                        if (to != from) {
                                            order.add(to, order.removeAt(from))
                                            offset.floatValue -= (to - from) * rowPx
                                            dragging.intValue = to
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}", color = cs.onSurfaceVariant, modifier = Modifier.width(28.dp))
                        Text(label, color = cs.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Icon(com.music.bitchord.ui.icons.PrismGlyphs.DragHandle, "Drag", tint = cs.onSurfaceVariant, modifier = Modifier.size(24.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = { onDone(order.toList()) }) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
