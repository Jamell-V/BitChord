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
import com.music.bitchord.ui.HomeDesigns
import com.music.bitchord.ui.PlayerDesigns

/* ---------------- Audiomix: choosing one of the 200 main player designs ---------------- */

private fun playerThumb(no: Int) = "file:///android_asset/player_designs/p%03d.webp".format(no)
private fun homeThumb(no: Int) = "file:///android_asset/home_designs/d%03d.webp".format(no)

/** The main player group: which player is in force, follow the Home design or not, and the browser. */
@Composable
internal fun PlayerDesignSettings() {
    val pick by Customize.playerDesign.collectAsStateWithLifecycle()
    val home by Customize.homeDesign.collectAsStateWithLifecycle()
    var browse by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val active = PlayerDesigns.active()
    SettingsGroup(
        header = "Main player",
        footer = "Each Home design comes with the player that looks most like it. You can keep that or pick any of the 200.",
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { browse = true }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(74.dp).aspectRatio(228f / 483f).clip(com.music.bitchord.ui.appCorner(12)).background(cs.outline)) {
                if (active != null) {
                    AsyncImage(playerThumb(active.no), null, colorFilter = SOFT_THUMB, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(cs.background), contentAlignment = Alignment.Center) {
                        Text("▶", color = cs.onBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        active == null -> "Classic player"
                        pick == -1 -> "Player No. ${active.no} · matches your Home"
                        else -> "Player No. ${active.no}"
                    },
                    style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                )
                Text(
                    if (active != null) PlayerDesigns.name(active) else "The player you have now",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onBackground, maxLines = 2,
                )
                if (active != null) {
                    Text(PlayerDesigns.describe(active), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                Box(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(99.dp)).background(cs.primary).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Browse players", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        PlayerChips(
            listOf("Match my Home", "Classic") + if (pick > 0) listOf("My pick") else emptyList(),
            when { pick == -1 -> 0; pick == 0 -> 1; else -> 2 },
        ) { i ->
            when (i) {
                0 -> AppSettings.setCustom("player_design", -1)
                1 -> AppSettings.setCustom("player_design", 0)
            }
        }
        if (pick == -1 && home !in 1..200) {
            Text(
                "Pick a Home design to get its matching player, or browse and choose one yourself.",
                fontSize = 12.5.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
    if (browse) PlayerBrowser(onClose = { browse = false })
}

@Composable
private fun PlayerChips(names: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == selected
            Box(
                Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) cs.onBackground else cs.onBackground.copy(alpha = 0.06f))
                    .clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(n, color = if (on) cs.background else cs.onBackground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** All 200 players as pictures, with filters, and a swipeable big preview before choosing. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerBrowser(onClose: () -> Unit) {
    val home by Customize.homeDesign.collectAsStateWithLifecycle()
    val current = PlayerDesigns.active()?.no ?: 0
    var filter by remember { mutableIntStateOf(0) }
    var paletteFilter by remember { mutableIntStateOf(-1) }
    var preview by remember { mutableIntStateOf(-1) }
    val homePalette = HomeDesigns.all.getOrNull(home - 1)?.palette
    val filters = listOf("All", "Like my Home", "Light", "Dark", "Minimal", "Full cover", "Vinyl & circle")
    val list = PlayerDesigns.all.filter { d ->
        (paletteFilter < 0 || d.palette == paletteFilter) && when (filter) {
            1 -> homePalette == null || d.palette == homePalette
            2 -> !d.colours.dark
            3 -> d.colours.dark
            4 -> d.minimal
            5 -> d.cover == 0 || d.cover == 10
            6 -> d.cover == 2 || d.cover == 8
            else -> true
        }
    }.let { l -> if (filter == 1 && home in 1..200) l.sortedBy { if (it.home == home) 0 else 1 } else l }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val cs = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(cs.background)) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Main players", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
                        Text("${list.size} to choose from · tap one to see it big", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).background(cs.onBackground.copy(alpha = 0.07f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("✕", color = cs.onBackground, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                PlayerChips(filters, filter) { filter = it }
                Spacer(Modifier.height(10.dp))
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
                                Modifier.fillMaxWidth().aspectRatio(228f / 483f).clip(com.music.bitchord.ui.appCorner(18))
                                    .border(if (on) 3.dp else 0.dp, cs.primary, com.music.bitchord.ui.appCorner(18)),
                            ) { AsyncImage(playerThumb(d.no), "Player ${d.no}", colorFilter = SOFT_THUMB, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            Text(
                                "No. ${d.no}${if (on) " · in use" else if (d.home == home) " · matches Home" else ""}",
                                fontSize = 11.5.sp, color = if (on || d.home == home) cs.primary else cs.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(PlayerDesigns.name(d), fontSize = 14.sp, color = cs.onBackground, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                Box(Modifier.weight(1f).aspectRatio(228f / 483f).clip(com.music.bitchord.ui.appCorner(26))) {
                                    AsyncImage(playerThumb(d.no), "Player ${d.no}", colorFilter = SOFT_THUMB, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                }
                                Text("Player No. ${d.no}", fontSize = 12.sp, color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                                Text(PlayerDesigns.name(d), fontSize = 19.sp, color = cs.onBackground, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(PlayerDesigns.describe(d), fontSize = 12.5.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
                                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(26.dp).aspectRatio(228f / 483f).clip(com.music.bitchord.ui.appCorner(5))) {
                                        AsyncImage(homeThumb(d.home), null, colorFilter = SOFT_THUMB, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Text("  Goes with Home No. ${d.home}", fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                        val d = list[pager.currentPage.coerceIn(0, list.size - 1)]
                        Box(
                            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18)).background(cs.primary)
                                .clickable { AppSettings.setCustom("player_design", d.no); preview = -1; onClose() }.padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (d.no == current) "In use · Player No. ${d.no}" else "Use player No. ${d.no}", color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                        Box(
                            Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp).fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18))
                                .background(cs.onBackground.copy(alpha = 0.07f))
                                .clickable { applyHomeDesign(d.home); preview = -1; onClose() }.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("Use it with its Home design (No. ${d.home})", color = cs.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
                    }
                }
            }
        }
    }
}
