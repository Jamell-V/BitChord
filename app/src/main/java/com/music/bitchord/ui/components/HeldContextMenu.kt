package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import dev.chrisbanes.haze.HazeState

/** The long-press menu. Audiomix: it is the app's bottom sheet, as every other menu is. */
@Composable
fun <T : Any> HeldContextMenu(
    item: T?,
    held: HeldItem?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    /** Tapping the lifted item — open what it stands for. Null leaves it inert. */
    onPreviewClick: ((T) -> Unit)?,
    inPlayerSheet: Boolean = false,
    /** Optional controls-free rendering; all other origins keep their captured picture. */
    preview: (@Composable (T) -> Unit)? = null,
    actions: @Composable (T) -> Unit,
) {
    // Audiomix: a long press opens the same bottom sheet as the three dots.
    IosMenuPopover(
        item = item?.takeIf { held != null },
        anchor = null,
        onDismiss = onDismiss,
        hazeState = hazeState,
        content = actions,
    )
}
