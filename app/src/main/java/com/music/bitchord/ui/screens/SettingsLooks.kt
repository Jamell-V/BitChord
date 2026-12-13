package com.music.bitchord.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.drawBehind
import com.music.bitchord.ui.drawBackdrop
import com.music.bitchord.ui.Backdrops
import com.music.bitchord.ui.Backdrop
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.Customize

/* ---------------- Audiomix: saved looks, the player background and grain ---------------- */

/** The design pictures, a step quieter, like the designs themselves. */
internal val SOFT_THUMB = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.45f) })

@Composable
private fun Pill(text: String, strong: Boolean = false, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.clip(RoundedCornerShape(99.dp)).background(if (strong) cs.onBackground else cs.onBackground.copy(alpha = 0.07f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(text, color = if (strong) cs.background else cs.onBackground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun NameField(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(cs.onBackground.copy(alpha = 0.06f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(hint, color = cs.onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicTextField(
            value = value, onValueChange = { onChange(it.take(30)) }, singleLine = true,
            textStyle = TextStyle(color = cs.onBackground, fontSize = 14.sp),
            cursorBrush = SolidColor(cs.primary), modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Save the look as it is now, as many times as you like, and go back to any of them. */
@Composable
internal fun SavedLooksCard() {
    val looks by AppSettings.savedLooks.collectAsStateWithLifecycle()
    val default by AppSettings.defaultLookId.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(0L) }
    var rename by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    SettingsGroup(header = "Saved looks", footer = "Saved on this phone: design, player, colours, bar, icons, grain, font and theme.") {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NameField(newName, "Name this look", Modifier.weight(1f)) { newName = it }
                Pill("Save my look", strong = true) {
                    AppSettings.saveLook(newName)
                    newName = ""
                    note = "Saved"
                }
            }
            note?.let { Text(it, fontSize = 12.5.sp, color = cs.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
            // Audiomix: about three looks show at once; the rest scroll inside this box
            // instead of making the card grow down the page.
            if (looks.size > 3) Text(
                "${looks.size} looks · scroll for more", fontSize = 12.sp, color = cs.onSurfaceVariant,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp),
            )
            Column(
                Modifier.fillMaxWidth().heightIn(max = 330.dp).clip(RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState()),
            ) {
            looks.forEach { look ->
                val player = look.values["player_design"] ?: -1
                val home = look.values["home_design"] ?: 0
                val picture = when {
                    player in 1..200 -> "file:///android_asset/player_designs/p%03d.webp".format(player)
                    home in 1..200 -> "file:///android_asset/home_designs/d%03d.webp".format(home)
                    else -> null
                }
                Column(
                    Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(cs.onBackground.copy(alpha = 0.04f)),
                ) {
                    Row(
                        Modifier.fillMaxWidth().clickable { open = if (open == look.id) 0L else look.id; rename = look.name }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(34.dp).aspectRatio(228f / 483f).clip(RoundedCornerShape(7.dp)).background(cs.outline)) {
                            if (picture != null) AsyncImage(picture, null, colorFilter = SOFT_THUMB, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(look.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (look.id == default) "Default · tap for more" else "Tap for more",
                                fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Pill("Use") { AppSettings.applyLook(look.id); note = "Now showing " + look.name }
                    }
                    if (open == look.id) {
                        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NameField(rename, "Name", Modifier.weight(1f)) { rename = it }
                            Pill("Rename") { AppSettings.renameLook(look.id, rename) }
                        }
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (look.id != default) Pill("Set as default") { AppSettings.setDefaultLook(look.id) }
                            Pill("Replace with today's look") { AppSettings.updateLook(look.id); note = "Updated " + look.name }
                            Pill("Copy look code") {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(AppSettings.lookCode(look.id)))
                                note = "Copied " + look.name
                            }
                            Pill("Delete") { AppSettings.deleteLook(look.id); open = 0L }
                        }
                    }
                }
            }
            }
            if (looks.any { it.id == default }) {
                Row(Modifier.padding(top = 12.dp)) {
                    Pill("Back to my default") { AppSettings.applyLook(default); note = "Back to your default" }
                }
            }
        }
    }
}

@Composable
private fun Choices(title: String, names: List<String>, values: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { i, name -> Pill(name, strong = values[i] == selected) { onPick(values[i]) } }
        }
    }
}

/** Where the colour behind the main player comes from, and how it behaves. */
@Composable
internal fun PlayerBackgroundSettings() {
    val source by Customize.playerFadeSource.collectAsStateWithLifecycle()
    val softness by Customize.playerSoftness.collectAsStateWithLifecycle()
    val moving by Customize.playerMoving.collectAsStateWithLifecycle()
    val classic by Customize.playerSoftBg.collectAsStateWithLifecycle()
    val handle by Customize.playerHandle.collectAsStateWithLifecycle()
    val holdEdit by Customize.holdToEdit.collectAsStateWithLifecycle()
    val quality by Customize.showQualityBadge.collectAsStateWithLifecycle()
    SettingsGroup(header = "On the player") {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Choices("Hold anything to edit it", listOf("On", "Off"), listOf(1, 0), holdEdit) { AppSettings.setCustom("hold_to_edit", it) }
            Choices("Little bar at the top", listOf("Hide", "Show"), listOf(0, 1), handle) { AppSettings.setCustom("player_handle", it) }
            Choices("Audio quality under the progress bar", listOf("Hide", "Show"), listOf(0, 1), quality) { AppSettings.setCustom("quality_badge", it) }
        }
    }
    SettingsGroup(header = "Player background", footer = "A soft, rich colour behind the main player.") {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Choices("Take the colour from", listOf("Song cover", "Album cover", "Artist photo", "Design colours"), listOf(0, 3, 4, 1), if (source == 2) 0 else source) {
                AppSettings.setCustom("player_fade_source", it)
            }
            Choices("Softness", listOf("Rich", "Soft", "Softest"), listOf(20, 55, 90), when { softness < 38 -> 20; softness < 73 -> 55; else -> 90 }) {
                AppSettings.setCustom("player_softness", it)
            }
            Choices("Slow moving light", listOf("On", "Off"), listOf(1, 0), moving) { AppSettings.setCustom("player_moving", it) }
            Choices("On the classic player too", listOf("On", "Off"), listOf(1, 0), classic) { AppSettings.setCustom("player_soft_bg", it) }
        }
    }
}

/** How much colour the home designs and players show. */
@Composable
internal fun ColourStrengthSettings() {
    val strength by Customize.hdStrength.collectAsStateWithLifecycle()
    SettingsGroup(header = "Colour", footer = "For every home design and main player. Mild is the usual.") {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Choices("Colour strength", listOf("Barely there", "Mild", "Medium", "Full"), listOf(20, 45, 70, 100), strength) {
                AppSettings.setCustom("colour_strength", it)
            }
        }
    }
}

/** Grain and grey over the whole screen. */
@Composable
internal fun ScreenGrainSettings() {
    val grain by Customize.screenGrain.collectAsStateWithLifecycle()
    val grey by Customize.screenGrey.collectAsStateWithLifecycle()
    SettingsGroup(header = "Grain and grey", footer = "The grain you pick is laid over every page: home, profiles, artists, the player and the rest.") {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Choices("Grain on every page", listOf("Off", "Like the player", "Theme's own", "Fine", "Soft", "Coarse", "Film", "Heavy"), listOf(0, 4, 7, 5, 1, 6, 2, 3), grain) { AppSettings.setCustom("screen_grain", it) }
            Choices("Grey screen", listOf("Off", "Light grey", "Deep grey"), listOf(0, 1, 2), grey) { AppSettings.setCustom("screen_grey", it) }
        }
    }
}

/** The quiet backgrounds: which one is on, and all 200 to choose from. */
@Composable
internal fun BackdropSettings() {
    val pick by Customize.backdrop.collectAsStateWithLifecycle()
    var browse by remember { mutableStateOf(false) }
    val current = Backdrops.all.getOrNull(pick - 1)
    val cs = MaterialTheme.colorScheme
    SettingsGroup(header = "Backgrounds", footer = "200 soft, grainy backgrounds. Only the background changes.") {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                current?.let { "No. ${it.no} · ${it.name}" } ?: "None — the app's own background",
                fontWeight = FontWeight.Bold, fontSize = 15.sp, color = cs.onBackground,
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Browse backgrounds", strong = true) { browse = true }
                if (current != null) Pill("Turn off") { AppSettings.setCustom("backdrop", 0) }
            }
        }
    }
    if (browse) BackdropBrowser(pick, onClose = { browse = false })
}

@Composable
private fun BackdropBrowser(current: Int, onClose: () -> Unit) {
    var filter by remember { mutableStateOf(0) }
    val list = Backdrops.all.filter { b ->
        when (filter) {
            1 -> !b.dark
            2 -> b.dark
            else -> true
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val cs = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(cs.background)) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Backgrounds", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onBackground, modifier = Modifier.weight(1f))
                    Box(Modifier.size(40.dp).clip(CircleShape).background(cs.onBackground.copy(alpha = 0.07f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("✕", color = cs.onBackground, fontSize = 16.sp)
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Light", "Dark").forEachIndexed { i, n -> Pill(n, strong = filter == i) { filter = i } }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(list, key = { it.no }) { b -> BackdropTile(b, b.no == current) { AppSettings.setCustom("backdrop", b.no); onClose() } }
                }
            }
        }
    }
}

@Composable
private fun BackdropTile(b: Backdrop, on: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.56f).clip(RoundedCornerShape(14.dp))
                .border(if (on) 3.dp else 1.dp, if (on) cs.primary else cs.outline, RoundedCornerShape(14.dp)),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawBackdrop(b) }
            Column(Modifier.padding(10.dp)) {
                Text("Good evening", color = b.fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("Your music", color = b.mute, fontSize = 9.sp, maxLines = 1)
            }
        }
        Text("No. ${b.no} · ${b.name}", fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 2, modifier = Modifier.padding(top = 5.dp))
    }
}

/** Audiomix: Orion Store's theme picker — five tiny screens — and its palettes as split-colour coins. */
@Composable
internal fun OrionThemeSettings() {
    val mode by AppSettings.themeMode.collectAsStateWithLifecycle()
    val tone by Customize.darkTone.collectAsStateWithLifecycle()
    val pal by Customize.orionPalette.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    // System, Light, Dusk, Dark, OLED.
    val current = when {
        mode == com.music.bitchord.data.settings.ThemeMode.SYSTEM -> 0
        mode == com.music.bitchord.data.settings.ThemeMode.LIGHT -> 1
        tone == 1 -> 2
        tone == 2 -> 4
        else -> 3
    }
    SettingsGroup(header = "Theme") {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("System", "Light", "Dusk", "Dark", "OLED").forEachIndexed { i, name ->
                val on = i == current
                val page = when (i) { 0, 1 -> Color(0xFFFCF8FE); 2 -> Color(0xFF1E1E2E); 3 -> Color(0xFF0E0E12); else -> Color.Black }
                val ink = if (i <= 1) Color(0xFF4C4ECD) else Color(0xFFC0C1FF)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable {
                        when (i) {
                            0 -> AppSettings.setThemeMode(com.music.bitchord.data.settings.ThemeMode.SYSTEM)
                            1 -> AppSettings.setThemeMode(com.music.bitchord.data.settings.ThemeMode.LIGHT)
                            else -> {
                                AppSettings.setThemeMode(com.music.bitchord.data.settings.ThemeMode.DARK)
                                AppSettings.setCustom("dark_tone", when (i) { 2 -> 1; 4 -> 2; else -> 0 })
                            }
                        }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier.fillMaxWidth().aspectRatio(0.62f).clip(RoundedCornerShape(16.dp)).background(page)
                            .border(if (on) 3.dp else 1.dp, if (on) cs.primary else cs.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp)).padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(ink.copy(alpha = 0.15f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(5.dp)).background(Color(0xFF7478F8)))
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(5.dp)).background(Color(0xFFCCFE82)))
                        }
                        Box(Modifier.fillMaxWidth(0.7f).height(5.dp).clip(CircleShape).background(ink.copy(alpha = 0.3f)))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(ink))
                    }
                    Text(name, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) cs.primary else cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    SettingsGroup(header = "Palette", footer = "Colours for the whole app, from Orion Store. Home designs and backgrounds still bring their own.") {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { AppSettings.setCustom("orion_palette", -1) }) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(cs.surfaceVariant).border(if (pal < 0) 3.dp else 0.dp, cs.primary, CircleShape), contentAlignment = Alignment.Center) {
                    Text("Own", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                }
                Text("Audiomix", fontSize = 12.sp, color = if (pal < 0) cs.primary else cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            com.music.bitchord.ui.theme.ORION_PALETTES.forEachIndexed { i, p ->
                val on = pal == i
                val l = p.light
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { AppSettings.setCustom("orion_palette", i) }) {
                    Box(
                        Modifier.size(64.dp)
                            .clip(if (on) com.music.bitchord.ui.components.PolyShape(com.music.bitchord.ui.components.OrionShape.Cookie9) else CircleShape)
                            .drawBehind {
                                drawRect(l.primary, size = androidx.compose.ui.geometry.Size(size.width, size.height / 2))
                                drawRect(l.primaryContainer.copy(alpha = 0.45f), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height / 2), size = androidx.compose.ui.geometry.Size(size.width / 2, size.height / 2))
                                drawRect(l.tertiary, topLeft = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2), size = androidx.compose.ui.geometry.Size(size.width / 2, size.height / 2))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (on) Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                            Text("✓", color = l.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Text(p.label, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) cs.primary else cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
