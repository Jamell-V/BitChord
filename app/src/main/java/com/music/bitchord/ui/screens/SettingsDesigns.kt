package com.music.bitchord.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.HomeDesign
import com.music.bitchord.ui.HomeDesigns
import kotlin.math.roundToInt

/* ---------------- Audiomix: choosing one of the 200 Home designs ---------------- */

private fun thumb(no: Int) = "file:///android_asset/home_designs/d%03d.webp".format(no)

private val OVERRIDES = listOf("hd_palette", "hd_nav", "hd_icons", "hd_shape", "hd_mini", "hd_background", "hd_grain", "hd_accent", "hd_layout", "hd_explore", "hd_sections", "hd_card")

/** Puts design [no] on the whole app, clearing any earlier changes to a design. */
internal fun applyHomeDesign(no: Int) {
    OVERRIDES.forEach { AppSettings.setCustom(it, -1) }
    AppSettings.setCustom("hd_strength", 100)
    if (no in 1..200) {
        val d = HomeDesigns.all[no - 1]
        AppSettings.setCustom("nav_merge", if (d.nav == 10) 1 else 0)
    }
    AppSettings.setCustom("home_design", no)
    // The player that goes with this Home design comes along with it.
    AppSettings.setCustom("player_design", -1)
}

private fun describe(d: HomeDesign): String =
    "${HomeDesigns.NAVS[d.nav]} bar · ${HomeDesigns.ICONS[d.icons]} icons · ${HomeDesigns.SHAPES[d.shape]} covers"

/** The Home design group: the design in force, the button to browse all 200, and its fine-tuning. */
@Composable
internal fun HomeDesignSettings(showAdjust: Boolean = true) {
    val no by Customize.homeDesign.collectAsStateWithLifecycle()
    var browse by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    SettingsGroup(header = "Home design") {
        Row(
            Modifier.fillMaxWidth().clickable { browse = true }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(74.dp).aspectRatio(228f / 483f).clip(RoundedCornerShape(12.dp)).background(cs.outline)) {
                if (no in 1..200) AsyncImage(thumb(no), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(cs.background), contentAlignment = Alignment.Center) { Text("Aa", color = cs.onBackground, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (no in 1..200) "No. $no" else "Classic Audiomix", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Text(
                    if (no in 1..200) HomeDesigns.name(HomeDesigns.all[no - 1]) else "The look you have now",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onBackground, maxLines = 2,
                )
                Text(
                    "Browse all 200 designs. Each one changes the whole app: colours, background, bar, icons and covers.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                )
                Box(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(99.dp)).background(cs.primary).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Browse designs", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
    if (showAdjust && no in 1..200) DesignAdjustments(no)
    if (browse) DesignBrowser(onClose = { browse = false })
}

/** Fine-tuning the chosen design without changing to another one. */
@Composable
private fun DesignAdjustments(no: Int) {
    val d = HomeDesigns.all[no - 1]
    val cs = MaterialTheme.colorScheme
    val pal by Customize.hdPalette.collectAsStateWithLifecycle()
    val acc by Customize.hdAccent.collectAsStateWithLifecycle()
    val strength by Customize.hdStrength.collectAsStateWithLifecycle()
    val bg by Customize.hdBackground.collectAsStateWithLifecycle()
    val grain by Customize.hdGrain.collectAsStateWithLifecycle()
    val nav by Customize.hdNav.collectAsStateWithLifecycle()
    val icons by Customize.hdIcons.collectAsStateWithLifecycle()
    val shape by Customize.hdShape.collectAsStateWithLifecycle()
    val palIndex = if (pal >= 0) pal else d.palette
    val p = HomeDesigns.palettes[palIndex]
    SettingsGroup(header = "Adjust this design", footer = "These change only the colours or one part. The rest of design No. $no stays the same.") {
        Label("Colours")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeDesigns.palettes.forEachIndexed { i, pp ->
                val on = i == palIndex
                Column(Modifier.width(62.dp).clickable { AppSettings.setCustom("hd_palette", if (i == d.palette) -1 else i); AppSettings.setCustom("hd_accent", -1) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(pp.page, pp.covers[0].first, pp.accent)))
                            .border(if (on) 2.5.dp else 1.dp, if (on) cs.primary else cs.outline, CircleShape),
                    )
                    Text(pp.name, fontSize = 10.5.sp, color = if (on) cs.onBackground else cs.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp), lineHeight = 12.sp)
                }
            }
        }
        Label("Accent")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            (listOf(-1 to p.accent) + p.covers.mapIndexed { i, c -> i to c.second }).forEach { (k, c) ->
                val on = acc == k
                Box(Modifier.size(36.dp).clip(CircleShape).background(c).border(if (on) 3.dp else 0.dp, cs.onBackground, CircleShape).clickable { AppSettings.setCustom("hd_accent", k) })
            }
        }
        Label("Colour strength · $strength%")
        Slider(
            value = strength.toFloat(), onValueChange = { AppSettings.setCustom("hd_strength", it.roundToInt()) }, valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        val card by Customize.hdCard.collectAsStateWithLifecycle()
        val layout by Customize.hdLayout.collectAsStateWithLifecycle()
        Label("Top of Home")
        Chips(listOf("The design's", "Design's + my card", "Only my card", "Nothing"), when (card) { 1 -> 1; 2 -> 2; 3 -> 3; else -> 0 }) {
            AppSettings.setCustom("hd_card", when (it) { 1 -> 1; 2 -> 2; 3 -> 3; else -> -1 })
        }
        Text(
            "\"My card\" is your Replay card or widget, set up under Home cards and Widget.",
            fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
        )
        Label("Home layout")
        Chips(HomeDesigns.LAYOUTS, if (layout >= 0) layout else d.layout) { AppSettings.setCustom("hd_layout", if (it == d.layout) -1 else it) }
        Label("Background")
        Chips(HomeDesigns.BACKGROUNDS, if (bg >= 0) bg else d.background) { AppSettings.setCustom("hd_background", if (it == d.background) -1 else it) }
        Label("Grain")
        Chips(listOf("As designed", "Off", "On"), when (grain) { 0 -> 1; 1 -> 2; else -> 0 }) { AppSettings.setCustom("hd_grain", when (it) { 1 -> 0; 2 -> 1; else -> -1 }) }
        Label("Navigation bar")
        Chips(HomeDesigns.NAVS, if (nav >= 0) nav else d.nav) {
            AppSettings.setCustom("hd_nav", if (it == d.nav) -1 else it)
            AppSettings.setCustom("nav_merge", if (it == 10) 1 else 0)
        }
        Label("Icons")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeDesigns.ICONS.forEachIndexed { i, name ->
                val on = i == (if (icons >= 0) icons else d.icons)
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) cs.primary.copy(alpha = 0.14f) else cs.onBackground.copy(alpha = 0.05f))
                        .clickable { AppSettings.setCustom("hd_icons", if (i == d.icons) -1 else i) }.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..3).forEach { slot -> com.music.bitchord.ui.components.DesignGlyph(i, slot, slot == 0, if (slot == 0) cs.primary else cs.onBackground, 18) }
                    }
                    Text(name, fontSize = 11.sp, color = cs.onBackground, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Label("Album covers")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeDesigns.SHAPES.forEachIndexed { i, name ->
                val on = i == (if (shape >= 0) shape else d.shape)
                val sh = when (i) {
                    1 -> CircleShape
                    2 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 12, bottomStartPercent = 12)
                    3 -> RoundedCornerShape(6.dp)
                    4 -> RoundedCornerShape(topStartPercent = 42, topEndPercent = 50, bottomEndPercent = 45, bottomStartPercent = 38)
                    5 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 8)
                    else -> RoundedCornerShape(12.dp)
                }
                Column(Modifier.clickable { AppSettings.setCustom("hd_shape", if (i == d.shape) -1 else i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(52.dp).clip(sh).background(Brush.linearGradient(listOf(p.covers[i % 6].first, p.covers[i % 6].second))).border(if (on) 2.5.dp else 0.dp, cs.primary, sh))
                    Text(name, fontSize = 11.sp, color = if (on) cs.onBackground else cs.onSurfaceVariant, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Undo my changes") { applyHomeDesign(no) }
            Pill("Back to classic") { applyHomeDesign(0) }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun Label(t: String) {
    Text(t, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
}

@Composable
private fun Pill(t: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.clip(RoundedCornerShape(99.dp)).background(cs.onBackground.copy(alpha = 0.07f)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(t, color = cs.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun Chips(names: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == selected
            Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) cs.onBackground else cs.onBackground.copy(alpha = 0.06f)).clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text(n, color = if (on) cs.background else cs.onBackground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** All 200 designs as pictures, with filters, and a swipeable full preview before choosing. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesignBrowser(onClose: () -> Unit) {
    val current by Customize.homeDesign.collectAsStateWithLifecycle()
    var filter by remember { mutableIntStateOf(0) }
    var paletteFilter by remember { mutableIntStateOf(-1) }
    var preview by remember { mutableIntStateOf(-1) }
    val filters = listOf("All", "Light", "Dark", "Grain", "With cards", "Minimal")
    val minimal = setOf(4, 7, 18)
    val list = HomeDesigns.all.filter { d ->
        val p = HomeDesigns.palettes[d.palette]
        (paletteFilter < 0 || d.palette == paletteFilter) && when (filter) {
            1 -> !p.dark
            2 -> p.dark
            3 -> d.grain > 0f
            4 -> d.layout !in minimal
            5 -> d.layout in minimal
            else -> true
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val cs = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(cs.background)) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Home designs", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
                        Text("${list.size} to choose from · tap one to see it big", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).background(cs.onBackground.copy(alpha = 0.07f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("✕", color = cs.onBackground, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Chips(filters, filter) { filter = it }
                Spacer(Modifier.height(10.dp))
                // Colour filter: every palette as a soft dot.
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (paletteFilter < 0) cs.onBackground else cs.onBackground.copy(alpha = 0.06f)).clickable { paletteFilter = -1 }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("Every colour", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (paletteFilter < 0) cs.background else cs.onBackground)
                    }
                    HomeDesigns.palettes.forEachIndexed { i, pp ->
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(Brush.linearGradient(listOf(pp.page, pp.covers[0].first, pp.accent)))
                                .border(if (paletteFilter == i) 2.5.dp else 1.dp, if (paletteFilter == i) cs.primary else cs.outline, CircleShape)
                                .clickable { paletteFilter = if (paletteFilter == i) -1 else i },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(list, key = { it.no }) { d ->
                        val on = d.no == current
                        Column(Modifier.clickable { preview = list.indexOf(d) }) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(228f / 483f).clip(RoundedCornerShape(18.dp))
                                    .border(if (on) 3.dp else 0.dp, cs.primary, RoundedCornerShape(18.dp)),
                            ) { AsyncImage(thumb(d.no), "Design ${d.no}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            Text("No. ${d.no}${if (on) " · in use" else ""}", fontSize = 11.5.sp, color = if (on) cs.primary else cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp))
                            Text(HomeDesigns.name(d), fontSize = 14.sp, color = cs.onBackground, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (preview in list.indices) {
                val pager = rememberPagerState(initialPage = preview) { list.size }
                Box(Modifier.fillMaxSize().background(cs.background)) {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Swipe to see the others", fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.onBackground.copy(alpha = 0.07f)).clickable { preview = -1 }, contentAlignment = Alignment.Center) {
                                Text("✕", color = cs.onBackground, fontSize = 16.sp)
                            }
                        }
                        HorizontalPager(state = pager, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 46.dp), pageSpacing = 16.dp) { page ->
                            val d = list[page]
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.weight(1f).aspectRatio(228f / 483f).clip(RoundedCornerShape(26.dp))) {
                                    AsyncImage(thumb(d.no), "Design ${d.no}", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                }
                                Text("No. ${d.no}", fontSize = 12.sp, color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                                Text(HomeDesigns.name(d), fontSize = 19.sp, color = cs.onBackground, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(describe(d), fontSize = 12.5.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
                                Text("Comes with Player No. ${com.music.bitchord.ui.PlayerDesigns.forHome(d.no)}", fontSize = 12.sp, color = cs.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                        val d = list[pager.currentPage.coerceIn(0, list.size - 1)]
                        Box(
                            Modifier.padding(20.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.primary)
                                .clickable { applyHomeDesign(d.no); preview = -1; onClose() }.padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (d.no == current) "In use · No. ${d.no}" else "Use design No. ${d.no}", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                    }
                }
            }
        }
    }
}


/**
 * Audiomix "My default": save the whole look as it is now (design, player, theme, cards,
 * bars, font, light or dark) in one tap, and come back to it in one tap after trying things.
 */
@Composable
internal fun MyDefaultCard() {
    val savedAt by AppSettings.myDefaultSavedAt.collectAsStateWithLifecycle()
    var note by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    SettingsGroup(header = "My default") {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                if (savedAt > 0L) {
                    "Saved " + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(savedAt)) +
                        ". Change anything you like and come back to it any time."
                } else {
                    "Happy with how the app looks? Save it as your default, and come back to it any time with one tap."
                },
                fontSize = 13.sp, color = cs.onSurfaceVariant,
            )
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(cs.primary)
                        .clickable { AppSettings.saveMyDefault(); note = "Saved as your default" }.padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Save as my default", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1) }
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(cs.onBackground.copy(alpha = 0.07f))
                        .clickable(enabled = savedAt > 0L) { if (AppSettings.restoreMyDefault()) note = "Back to your default" }.padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Back to my default", color = cs.onBackground.copy(alpha = if (savedAt > 0L) 1f else 0.4f),
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1,
                    )
                }
            }
            note?.let { Text(it, fontSize = 12.5.sp, color = cs.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
}
