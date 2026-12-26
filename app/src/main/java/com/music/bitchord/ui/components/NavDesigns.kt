package com.music.bitchord.ui.components

import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics

/** Names of the twelve template bar designs; the setting stores 3 + the index. */
val NavDesignNames = listOf(
    "Glassmorphism 2.0", "Neumorphic glass", "Minimal OLED dark", "Aurora glow",
    "Floating dock", "Luxury champagne gold", "Pastel acrylic", "Cyber neon glow",
    "Soft light", "Frostedorphic glass", "Modular dynamic", "Audio accent",
)

private val Green = Color(0xFF3DDC97)

private class NavLook(
    val bg: Brush,
    val border: Brush,
    val borderW: Float = 1f,
    val radius: Int = 26,
    val selBg: Brush? = null,
    val selBorder: Color? = null,
    val selRadius: Int = 18,
    val selShadow: Boolean = false,
    val accent: Color = Green,
    val idle: Color = Color.White.copy(alpha = 0.7f),
    val selIcon: Color = Green,
    val topLine: Color? = null,
    val dot: Boolean = false,
    val wave: Boolean = false,
    val shadow: Boolean = false,
    val split: Boolean = false,
)

private fun solid(c: Color) = Brush.verticalGradient(listOf(c, c))
private fun vert(a: Color, b: Color) = Brush.verticalGradient(listOf(a, b))

private fun look(i: Int): NavLook = when (i) {
    0 -> NavLook(
        bg = vert(Color(0xFF7D8896).copy(alpha = 0.82f), Color(0xFF626D7B).copy(alpha = 0.82f)),
        border = Brush.linearGradient(listOf(Green.copy(alpha = 0.8f), Color.White.copy(alpha = 0.35f), Color(0xFFFFA45C).copy(alpha = 0.6f))),
        borderW = 1.5f,
        selBg = solid(Green.copy(alpha = 0.22f)), selBorder = Green.copy(alpha = 0.9f),
        idle = Color.White.copy(alpha = 0.8f),
    )
    1 -> NavLook(
        bg = vert(Color(0xFFF1F5FA), Color(0xFFDDE5EE)),
        border = solid(Color.White), borderW = 1.5f,
        selBg = vert(Color(0xFFE2E9F1), Color(0xFFF7FAFD)), selBorder = Color.White,
        idle = Color(0xFF6E7B8A), shadow = true, selShadow = true,
    )
    2 -> NavLook(
        bg = solid(Color(0xFF050506)), border = solid(Color.White.copy(alpha = 0.14f)),
        idle = Color(0xFF8E8E94), dot = true, radius = 24,
    )
    3 -> NavLook(
        bg = vert(Color(0xFF5E6672).copy(alpha = 0.85f), Color(0xFF454C57).copy(alpha = 0.85f)),
        border = solid(Color.White.copy(alpha = 0.28f)),
        selBg = Brush.linearGradient(listOf(Color(0xFF7BE0B0), Color(0xFF6E8BFF), Color(0xFFE56FB4), Color(0xFFFFA45C))),
        selIcon = Color.White, idle = Color.White.copy(alpha = 0.72f),
    )
    4 -> NavLook(
        bg = solid(Color(0xFF3A404A).copy(alpha = 0.92f)), border = solid(Color.White.copy(alpha = 0.22f)),
        radius = 40, selRadius = 40,
        selBg = solid(Color(0xFF5A626E).copy(alpha = 0.9f)), selBorder = Green.copy(alpha = 0.55f),
        idle = Color.White.copy(alpha = 0.7f),
    )
    5 -> NavLook(
        bg = vert(Color(0xFF16130E), Color(0xFF0E0C09)),
        border = Brush.linearGradient(listOf(Color(0xFFD8B676), Color(0xFF9C7B41), Color(0xFFE6CB92))), borderW = 1.8f,
        accent = Color(0xFFD8B676), selIcon = Color(0xFFE2C48B), idle = Color(0xFF9C8A68),
        topLine = Color(0xFFD8B676), radius = 22,
    )
    6 -> NavLook(
        bg = vert(Color(0xFFF7F8FB), Color(0xFFEDEFF5)), border = solid(Color.White), borderW = 1.5f,
        selBg = solid(Color(0xFFCFE6D8)), idle = Color(0xFF7E8590),
        selIcon = Color(0xFF3F7B5C), accent = Color(0xFF3F7B5C), shadow = true, radius = 24,
    )
    7 -> NavLook(
        bg = vert(Color(0xFF0B1A22), Color(0xFF08131A)),
        border = Brush.linearGradient(listOf(Color(0xFF35E0FF), Color(0xFF3DDC97))), borderW = 1.6f,
        selBg = solid(Color(0xFF35E0FF).copy(alpha = 0.10f)), selBorder = Color(0xFF35E0FF),
        accent = Color(0xFF35E0FF), selIcon = Color(0xFF35E0FF), idle = Color(0xFF86A3AF),
        topLine = Color(0xFF3DDC97), radius = 24,
    )
    8 -> NavLook(
        bg = vert(Color(0xFFFFFFFF), Color(0xFFF1F1EE)), border = solid(Color.White), borderW = 1.2f,
        selBg = solid(Color(0xFFD8EBDD)), idle = Color(0xFF7D8590),
        selIcon = Color(0xFF3F7B5C), accent = Color(0xFF3F7B5C), shadow = true, radius = 22,
    )
    9 -> NavLook(
        bg = vert(Color(0xFF59616D).copy(alpha = 0.78f), Color(0xFF444B56).copy(alpha = 0.78f)),
        border = solid(Color.White.copy(alpha = 0.30f)), borderW = 1.4f,
        selBg = vert(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.10f)), selBorder = Color.White.copy(alpha = 0.5f),
        idle = Color.White.copy(alpha = 0.72f), radius = 28, selRadius = 20,
    )
    10 -> NavLook(
        bg = vert(Color(0xFF59616D).copy(alpha = 0.78f), Color(0xFF444B56).copy(alpha = 0.78f)),
        border = solid(Color.White.copy(alpha = 0.30f)), borderW = 1.4f,
        selBg = solid(Green.copy(alpha = 0.16f)), selBorder = Green,
        idle = Color.White.copy(alpha = 0.72f), radius = 40, split = true,
    )
    else -> NavLook(
        bg = vert(Color(0xFF59616D).copy(alpha = 0.80f), Color(0xFF444B56).copy(alpha = 0.80f)),
        border = solid(Color.White.copy(alpha = 0.28f)), wave = true,
        idle = Color.White.copy(alpha = 0.72f), radius = 26,
    )
}

/** The bar in one of the template designs, with the same four tabs and labels. */
@Composable
internal fun DesignBottomBar(
    design: Int,
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    onActiveTabTap: () -> Unit,
    /** Drawn small inside Settings: no screen-edge insets. */
    preview: Boolean = false,
) {
    val l = look(design)
    val shape = RoundedCornerShape(l.radius.dp)
    val frame = if (preview) {
        Modifier.padding(horizontal = 12.dp, vertical = 12.dp).fillMaxWidth()
    } else {
        Modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth()
    }
    if (l.split) {
        // Two pills side by side; the one holding the chosen tab takes the colour.
        val half = (tabs.size + 1) / 2
        Row(modifier.then(frame), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 until half, half until tabs.size).forEach { range ->
                val holds = selectedIndex in range
                Row(
                    Modifier
                        .weight(range.count().toFloat())
                        .clip(RoundedCornerShape(l.radius.dp))
                        .background(l.bg)
                        .border(if (holds) 1.6.dp else 1.dp, if (holds) SolidColor(Green) else l.border, RoundedCornerShape(l.radius.dp))
                        .background(if (holds) Green.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(4.dp),
                ) {
                    range.forEach { i ->
                        DesignItem(i, tabs.size, tabs[i], i == selectedIndex, l, { onTabSelected(i) }, onActiveTabTap, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }
    Box(
        modifier
            .then(frame)
            .then(if (l.shadow) Modifier.shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.16f), spotColor = Color.Black.copy(alpha = 0.16f)) else Modifier)
            .clip(shape)
            .background(l.bg)
            .border(l.borderW.dp, l.border, shape),
    ) {
        if (l.topLine != null) {
            Box(
                Modifier
                    .padding(start = 18.dp, top = 5.dp)
                    .width(34.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(l.topLine),
            )
        }
        if (l.wave) {
            Canvas(Modifier.fillMaxWidth().height(22.dp).padding(horizontal = 10.dp)) {
                val n = 64
                val slot = size.width / n
                for (i in 0 until n) {
                    val x = slot * i + slot / 2f
                    val edge = kotlin.math.min(i, n - i) / 10f
                    val amp = (0.2f + 0.8f * kotlin.math.abs(kotlin.math.sin(i * 0.55f) * kotlin.math.cos(i * 0.23f))) * edge.coerceIn(0f, 1f)
                    val h = size.height * amp
                    drawLine(Green.copy(alpha = 0.7f), Offset(x, size.height / 2f - h / 2f), Offset(x, size.height / 2f + h / 2f), strokeWidth = slot * 0.5f, cap = StrokeCap.Round)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = if (l.wave) 14.dp else 6.dp)) {
            tabs.forEachIndexed { i, tab ->
                DesignItem(i, tabs.size, tab, i == selectedIndex, l, { onTabSelected(i) }, onActiveTabTap, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DesignItem(
    index: Int,
    count: Int,
    tab: BottomTab,
    selected: Boolean,
    l: NavLook,
    onClick: () -> Unit,
    onActiveTabTap: () -> Unit,
    modifier: Modifier,
) {
    val haptics = rememberHaptics()
    val tint by animateColorAsState(if (selected) l.selIcon else l.idle, tween(180), label = "navDesignTint")
    val selShape = RoundedCornerShape(l.selRadius.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(if (selected && l.selShadow) Modifier.shadow(8.dp, selShape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f)) else Modifier)
            .clip(selShape)
            .then(if (selected && l.selBg != null) Modifier.background(l.selBg) else Modifier)
            .then(if (selected && l.selBorder != null) Modifier.border(1.4.dp, l.selBorder, selShape) else Modifier)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (selected) onActiveTabTap() else haptics.play(Haptic.Select)
                onClick()
            }
            .padding(vertical = 7.dp),
    ) {
        Icon(templateIcon(tab.icon, count) ?: tab.icon, tab.label, tint = tint, modifier = Modifier.size(26.dp))
        val labels by com.music.bitchord.ui.Customize.navLabels.collectAsStateWithLifecycle()
        if (labels == 1) {
            Spacer(Modifier.height(2.dp))
            Text(tab.label, style = tabLabelStyle(), color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (l.dot) {
            Spacer(Modifier.height(3.dp))
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (selected) l.accent else Color.Transparent))
        }
    }
}

/** The icons a template bar is drawn with, so the bar looks exactly like its preview. Each goes with its tab, wherever that sits. */
internal fun templateIcon(tab: androidx.compose.ui.graphics.vector.ImageVector, count: Int): androidx.compose.ui.graphics.vector.ImageVector? {
    return if (count != 4) null else when (tab) {
        com.music.bitchord.ui.icons.PrismGlyphs.Home -> com.music.bitchord.ui.icons.PrismGlyphs.Home
        com.music.bitchord.ui.icons.PrismGlyphs.Category -> com.music.bitchord.ui.icons.PrismGlyphs.Category
        com.music.bitchord.ui.icons.PrismGlyphs.Library -> com.music.bitchord.ui.icons.PrismGlyphs.Library
        com.music.bitchord.ui.icons.PrismGlyphs.Search -> com.music.bitchord.ui.icons.PrismGlyphs.Search
        else -> null
    }
}

/** A small, live picture of a template bar for Settings: the tabs light up one after another. */
@Composable
fun NavDesignPreview(design: Int) {
    val tabs = remember {
        listOf(
            BottomTab("Home", com.music.bitchord.ui.icons.PrismGlyphs.Home),
            BottomTab("Search", com.music.bitchord.ui.icons.PrismGlyphs.Search),
            BottomTab("Explore", Icons.Rounded.Explore),
            BottomTab("Library", com.music.bitchord.ui.icons.BitChordIcons.NavLibrary),
        )
    }
    var sel by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1400)
            sel = (sel + 1) % tabs.size
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(com.music.bitchord.ui.appCorner(22))
            .background(Brush.linearGradient(listOf(Color(0xFFFFD9C2), Color(0xFFCBD9FF), Color(0xFFE6C9F5)))),
    ) {
        DesignBottomBar(design, tabs, sel, { sel = it }, Modifier, {}, preview = true)
    }
}

/** Spotify's bottom bar: full width on a dark fade, an icon over a small label, white when chosen. */
@Composable
internal fun SpotifyBottomBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    onActiveTabTap: () -> Unit,
    /** Tidal: a flat black bar with a cyan chosen tab. */
    tidal: Boolean = false,
    /** Audiomix: Spotify's bar on Prism's light page: the page's own colour, its ink, labels always. */
    onPage: Boolean = false,
    /** The mini player sits on top: no fade or gap between them. */
    joined: Boolean = false,
) {
    val page = androidx.compose.material3.MaterialTheme.colorScheme.background
    val ink = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
    // Audiomix: the tapped tab lights up at once; the page it opens is drawn a frame later.
    var pending by remember { androidx.compose.runtime.mutableStateOf(-1) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onPage) Modifier.barFloor(if (joined) 0.dp else 14.dp) else Modifier)
            .background(
                when {
                    onPage -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    tidal -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    else -> Brush.verticalGradient(listOf(Color(0x00000000), Color(0xE6000000), Color(0xFF000000)))
                },
            )
            .windowInsetsPadding(floatingBarInsets)
            .padding(top = if (joined) 0.dp else 8.dp),
    ) {
        tabs.forEachIndexed { i, tab ->
            val on = i == (if (pending >= 0) pending else selectedIndex)
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val size by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.86f else 1f, label = "tabPress")
            val color = when {
                onPage -> if (on) ink else ink.copy(alpha = 0.55f)
                on -> if (tidal) Color(0xFF00FFFF) else Color.White
                else -> Color(0xFFB3B3B3)
            }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(interactionSource = source, indication = null) {
                        val again = i == selectedIndex
                        pending = i
                        scope.launch {
                            androidx.compose.runtime.withFrameNanos { }
                            androidx.compose.runtime.withFrameNanos { }
                            if (again) onActiveTabTap() else onTabSelected(i)
                            pending = -1
                        }
                    }
                    // The whole of this is the button, not just the picture and its name.
                    .padding(top = if (joined) 6.dp else 8.dp, bottom = 6.dp)
                    .graphicsLayer {
                        scaleX = size
                        scaleY = size
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The chosen tab sits in a pale blue pill, which fades in as softly as it leaves.
                val light = page.luminance() > 0.5f
                val pill by androidx.compose.animation.animateColorAsState(
                    if (on) { if (light) Color(0xFFD0DAFE) else Color(0xFF2F3B66) } else Color.Transparent,
                    androidx.compose.animation.core.spring(stiffness = 500f), label = "tabPill",
                )
                Box(Modifier.clip(RoundedCornerShape(50)).background(pill).padding(horizontal = 18.dp, vertical = 3.dp)) {
                    // Picked by the tab, not its place: Search and Library have swapped.
                    Icon(
                        templateIcon(tab.icon, tabs.size) ?: tab.icon, contentDescription = tab.label,
                        tint = if (onPage && on) { if (light) Color(0xFF001A4D) else Color(0xFFDBE1FF) } else color,
                        modifier = Modifier.size(26.dp),
                    )
                }
                val labels by com.music.bitchord.ui.Customize.navLabels.collectAsStateWithLifecycle()
                if (labels == 1 || onPage) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        // Spotify's names for the tabs.
                        if (onPage) when (tab.label) { "Explore" -> "Browse"; else -> tab.label } else tab.label,
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}


/** What the mini player borrows from the navigation bar's look. */
internal class MiniNavLook(
    val bg: Brush,
    val border: Brush,
    val borderW: Float,
    val radius: Int,
    val shadow: Boolean,
    /** True when the bar is light, so the mini player keeps its own dark-on-light colours. */
    val light: Boolean,
)

/** Null for the looks the mini player already has of its own (tray and glass). */
internal fun miniNavLook(style: Int, surface: Color = Color.White): MiniNavLook? = when (style) {
    // Tiles: the lifted surface tile, white edge and soft shadow.
    2 -> MiniNavLook(
        bg = solid(surface),
        border = solid(Color.White.copy(alpha = 0.9f)),
        borderW = 1f,
        radius = 22,
        shadow = true,
        light = false,
    )
    // Soft pill: the white pill.
    17 -> MiniNavLook(
        bg = solid(Color(0xFFFAFAFA)),
        border = solid(Color.Black.copy(alpha = 0.05f)),
        borderW = 1f,
        radius = 26,
        shadow = true,
        light = false,
    )
    // Spotify: flat near-black, small corners.
    15 -> MiniNavLook(
        bg = solid(Color(0xFF121212)),
        border = solid(Color.White.copy(alpha = 0.06f)),
        borderW = 0.5f,
        radius = 8,
        shadow = false,
        light = false,
    )
    // Tidal: pure black, with a cyan hairline.
    16 -> MiniNavLook(
        bg = solid(Color.Black),
        border = solid(Color(0xFF00FFFF).copy(alpha = 0.35f)),
        borderW = 1f,
        radius = 8,
        shadow = false,
        light = false,
    )
    in 3..14 -> look(style - 3).let {
        MiniNavLook(it.bg, it.border, it.borderW, it.radius.coerceAtMost(30), it.shadow, it.idle.luminance() < 0.5f)
    }
    else -> null
}
