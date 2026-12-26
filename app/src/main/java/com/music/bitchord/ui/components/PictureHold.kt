package com.music.bitchord.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.DpOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Audiomix: pictures you've swapped for your own — your profile photo, a playlist or album
 * cover, an artist's photo. Kept on this phone only; the originals online are untouched.
 */
object PictureOverrides {
    private const val PREFS = "audiomix_pictures"
    val map = MutableStateFlow<Map<String, String>>(emptyMap())
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        map.value = prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
    }

    suspend fun set(context: Context, key: String, source: Uri) {
        val path = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "pictures").apply { mkdirs() }
            // A new name each time, so the picture loader never shows the old one from its cache.
            val file = File(dir, "${key.hashCode().toUInt()}-${System.currentTimeMillis()}.img")
            context.contentResolver.openInputStream(source)?.use { input -> file.outputStream().use { input.copyTo(it) } }
                ?: return@withContext null
            map.value[key]?.let { old -> runCatching { File(Uri.parse(old).path!!).delete() } }
            Uri.fromFile(file).toString()
        } ?: return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, path).apply()
        map.value = map.value + (key to path)
    }

    fun clear(context: Context, key: String) {
        map.value[key]?.let { old -> runCatching { File(Uri.parse(old).path!!).delete() } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(key).apply()
        map.value = map.value - key
    }
}

/** The picture to show for [key]: yours if you've changed it, else [original]. */
@Composable
fun rememberPicture(key: String?, original: String?): String? {
    val context = LocalContext.current
    remember { PictureOverrides.init(context) }
    val map by PictureOverrides.map.collectAsState()
    return key?.let { map[it] } ?: original
}

/**
 * Wraps a picture so that holding it (with "Hold anything to edit it" on) opens a small
 * menu by your finger: change it for one from the phone, or go back to the original.
 * The hold takes the touch, so whatever a plain tap does there doesn't also fire.
 */
@Composable
fun PictureHold(
    key: String?,
    modifier: Modifier = Modifier,
    what: String = "picture",
    content: @Composable () -> Unit,
) {
    val holdToEdit by com.music.bitchord.ui.Customize.holdToEdit.collectAsState()
    if (key == null || holdToEdit != 1) {
        Box(modifier) { content() }
        return
    }
    val context = LocalContext.current
    remember { PictureOverrides.init(context) }
    val map by PictureOverrides.map.collectAsState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val longPress = LocalViewConfiguration.current.longPressTimeoutMillis
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { PictureOverrides.set(context, key, uri) }
    }
    Box(
        modifier.pointerInput(key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                // Let go, or moved away (a scroll), before the hold time: an ordinary touch.
                val released: Boolean? = withTimeoutOrNull(longPress) {
                    var ended = false
                    while (!ended) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val c = e.changes.firstOrNull { it.id == down.id }
                        ended = c == null || !c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop
                    }
                    true
                }
                if (released != null) return@awaitEachGesture
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuAt = down.position
                // Swallow the rest of this touch so the tap underneath doesn't fire too.
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    e.changes.forEach { it.consume() }
                    if (e.changes.none { it.pressed }) break
                }
            }
        },
    ) {
        content()
        val at = menuAt
        DropdownMenu(
            expanded = at != null,
            onDismissRequest = { menuAt = null },
            offset = with(density) { DpOffset((at?.x ?: 0f).toDp(), 0.toDp()) },
        ) {
            DropdownMenuItem(
                text = { Text("Change $what") },
                leadingIcon = { Icon(com.music.bitchord.ui.icons.PrismGlyphs.Photo, null) },
                onClick = {
                    menuAt = null
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
            if (map.containsKey(key)) {
                DropdownMenuItem(
                    text = { Text("Back to the original") },
                    leadingIcon = { Icon(Icons.Rounded.Restore, null) },
                    onClick = { menuAt = null; PictureOverrides.clear(context, key) },
                )
            }
        }
    }
}
