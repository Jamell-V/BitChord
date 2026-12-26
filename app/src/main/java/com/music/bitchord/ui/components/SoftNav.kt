package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.player.rememberArtworkColors

/** The soft pill bar's icons: each goes with its tab, wherever that sits. */
private fun softIcon(count: Int, tab: ImageVector): ImageVector =
    if (count != 4) tab else when (tab) {
        com.music.bitchord.ui.icons.PrismGlyphs.Home -> com.music.bitchord.ui.icons.PrismGlyphs.Home
        com.music.bitchord.ui.icons.PrismGlyphs.Category -> com.music.bitchord.ui.icons.PrismGlyphs.Category
        com.music.bitchord.ui.icons.PrismGlyphs.Library -> com.music.bitchord.ui.icons.PrismGlyphs.Library
        com.music.bitchord.ui.icons.PrismGlyphs.Search -> com.music.bitchord.ui.icons.PrismGlyphs.Search
        else -> tab
    }

/** The soft fill behind the chosen tab: the playing song's colour, or a plain grey when that is off. */
@Composable
private fun softSelectionFill(): Color {
    val dynamic by Customize.navDynamic.collectAsStateWithLifecycle()
    val cover by DockState.cover.collectAsStateWithLifecycle()
    val colours = rememberArtworkColors(if (dynamic == 1) cover else null).colors
    val target = when {
        dynamic != 1 -> Color.Black.copy(alpha = 0.09f)
        cover != null && colours.isNotEmpty() -> colours[0].copy(alpha = 0.30f)
        else -> Color(0xFFFDE8E0)
    }
    val fill by animateColorAsState(target, tween(600), label = "softSel")
    return fill
}

@Composable
internal fun SoftNavItem(
    index: Int,
    count: Int,
    tab: BottomTab,
    selected: Boolean,
    onClick: () -> Unit,
    onActiveTabTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val labels by Customize.navLabels.collectAsStateWithLifecycle()
    val fill = softSelectionFill()
    val tint by animateColorAsState(if (selected) Color.Black else Color(0xFF3D3D40), tween(180), label = "softTint")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(com.music.bitchord.ui.appCorner(26))
            .background(if (selected) fill else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (selected) onActiveTabTap() else haptics.play(Haptic.Select)
                onClick()
            }
            .padding(vertical = 9.dp),
    ) {
        Icon(softIcon(count, tab.icon), tab.label, tint = tint, modifier = Modifier.size(28.dp))
        if (labels == 1) {
            Spacer(Modifier.height(2.dp))
            Text(
                tab.label, color = tint, fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.ExtraBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The default bar: a white pill with the chosen tab lit by a soft rounded patch. */
@Composable
internal fun SoftPillBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    onActiveTabTap: () -> Unit,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f))
            .clip(shape)
            .background(Color(0xFFFAFAFA))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tabs.forEachIndexed { i, tab ->
            SoftNavItem(i, tabs.size, tab, i == selectedIndex, { onTabSelected(i) }, onActiveTabTap, Modifier.weight(1f))
        }
    }
}
