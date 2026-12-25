package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.ActiveDesign

/* ---------------- Audiomix design icons ----------------
 * One hand-drawn family of glyphs, worn eight ways (the icon sets of the Home designs).
 */
private fun circ(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0 1 $r,${r}v${h - 2 * r}a$r,$r 0 0 1 ${-r},${r}h${-(w - 2 * r)}a$r,$r 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a$r,$r 0 0 1 $r,${-r}z"

private val GLYPHS: Map<String, List<String>> = mapOf(
    "home1" to listOf("M4,10.4L12,4.2l8,6.2v8.4a1.7,1.7 0 0 1 -1.7,1.7h-3.6v-4.3a2.7,2.7 0 0 0 -5.4,0v4.3H5.7A1.7,1.7 0 0 1 4,18.8z"),
    "home2" to listOf("M4.6,11.2L12,4.8l7.4,6.4v7.6a1.7,1.7 0 0 1 -1.7,1.7H6.3a1.7,1.7 0 0 1 -1.7,-1.7z", "M9.6,20.5v-4.6h4.8v4.6"),
    "home3" to listOf("M12,4.2c4.6,0 8,3.4 8,8v6.6a1.7,1.7 0 0 1 -1.7,1.7H5.7A1.7,1.7 0 0 1 4,18.8v-6.6c0,-4.6 3.4,-8 8,-8z", circ(12f, 13f, 2.4f)),
    "exp1" to listOf(circ(12f, 12f, 8.4f), "M14.9,9.1l-1.7,4.1l-4.1,1.7l1.7,-4.1z"),
    "exp2" to listOf("M12,3.6c0.75,4.7 3.3,7.3 8,8.1c-4.7,0.8 -7.25,3.4 -8,8.1c-0.75,-4.7 -3.3,-7.3 -8,-8.1c4.7,-0.8 7.25,-3.4 8,-8.1z"),
    "exp3" to listOf(circ(12f, 12f, 5.2f), "M4.2,15.6c-1.1,-2 3.2,-5.3 8.4,-7s9,-1.3 9.4,0.8c0.4,2 -3.8,4.9 -8.8,6.6"),
    "srch" to listOf(circ(10.8f, 10.8f, 6.3f), "M15.6,15.6l4.4,4.4"),
    "lib1" to listOf("M5.5,4.6v14.8M9.6,4.6v14.8", "M13.6,5.4l4,-1.1l3.2,14.3l-4,1.1z"),
    "lib2" to listOf(circ(12f, 12f, 8.4f), circ(12f, 12f, 2.4f), "M12,6.4a5.6,5.6 0 0 1 5.6,5.6"),
    "lib3" to listOf("M9,17.6V6.6l10,-2.1v11", circ(6.6f, 17.6f, 2.4f), circ(16.6f, 15.5f, 2.4f)),
    "lib4" to listOf(rr(4f, 4f, 7f, 7f, 2f), rr(13f, 4f, 7f, 7f, 3.5f), rr(4f, 13f, 7f, 7f, 3.5f), rr(13f, 13f, 7f, 7f, 2f)),
)

/** Per icon set: the glyphs for Home, Discover, Search, Library, the line weight and how the chosen tab is shown. */
private class IconSet(val glyphs: List<String>, val weight: Float, val active: Int)
// active: 0 tint, 1 duotone, 2 heavier line, 3 filled, 4 dot, 5 tile
private val SETS = listOf(
    IconSet(listOf("home1", "exp1", "srch", "lib1"), 1.7f, 0),
    IconSet(listOf("home2", "exp2", "srch", "lib3"), 1.7f, 1),
    IconSet(listOf("home1", "exp3", "srch", "lib2"), 1.25f, 2),
    IconSet(listOf("home3", "exp2", "srch", "lib4"), 1.8f, 3),
    IconSet(listOf("home2", "exp1", "srch", "lib3"), 2.2f, 3),
    IconSet(listOf("home1", "exp2", "srch", "lib2"), 1.5f, 4),
    IconSet(listOf("home2", "exp3", "srch", "lib4"), 1.7f, 5),
    IconSet(listOf("home3", "exp1", "srch", "lib1"), 1.6f, 0),
)

private val vectorCache = HashMap<String, ImageVector>()

private fun glyphVector(key: String, weight: Float, fillAlpha: Float): ImageVector =
    vectorCache.getOrPut("$key/$weight/$fillAlpha") {
        ImageVector.Builder(name = key, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            GLYPHS.getValue(key).forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = if (fillAlpha > 0f) SolidColor(Color.Black.copy(alpha = fillAlpha)) else null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = weight,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }

/** The app's tabs are Home, Explore, Library, Search; the glyphs are listed Home, Discover, Search, Library. */
private fun glyphSlot(index: Int, count: Int): Int = if (count != 4) index.coerceAtMost(3) else when (index) {
    0 -> 0
    1 -> 1
    2 -> 3
    else -> 2
}

/** One tab's glyph in a design's icon set, drawn chosen or not. */
@Composable
internal fun DesignGlyph(set: Int, slot: Int, selected: Boolean, color: Color, size: Int = 23) {
    val s = SETS[set.coerceIn(0, SETS.size - 1)]
    val key = s.glyphs[slot.coerceIn(0, 3)]
    if (!selected) {
        Icon(glyphVector(key, s.weight, if (s.active == 1) 0.12f else 0f), null, tint = color.copy(alpha = 0.62f), modifier = Modifier.size(size.dp))
        return
    }
    when (s.active) {
        3 -> Icon(glyphVector(key, s.weight, 0.85f), null, tint = color, modifier = Modifier.size(size.dp))
        1 -> Icon(glyphVector(key, s.weight, 0.22f), null, tint = color, modifier = Modifier.size(size.dp))
        2 -> Icon(glyphVector(key, s.weight + 0.4f, 0f), null, tint = color, modifier = Modifier.size(size.dp))
        4 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(glyphVector(key, s.weight, 0f), null, tint = color, modifier = Modifier.size(size.dp))
            Spacer(Modifier.height(3.dp))
            Box(Modifier.size(4.dp).clip(CircleShape).background(color))
        }
        5 -> Box(Modifier.size((size + 14).dp).clip(RoundedCornerShape(((size + 14) * 0.34f).dp)).background(color.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
            Icon(glyphVector(key, s.weight, 0f), null, tint = color, modifier = Modifier.size(size.dp))
        }
        else -> Icon(glyphVector(key, s.weight, 0.16f), null, tint = color, modifier = Modifier.size(size.dp))
    }
}

private fun Modifier.tap(onClick: () -> Unit) = this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

/** The navigation bar of the chosen Home design. */
@Composable
internal fun DesignerBottomBar(
    d: ActiveDesign,
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    onActiveTabTap: () -> Unit,
) {
    val p = d.palette
    val fg = p.fg
    val ac = p.accent
    val n = tabs.size
    val select: (Int) -> Unit = { i -> if (i == selectedIndex) onActiveTabTap(); onTabSelected(i) }
    val soft = if (p.dark) Color.Black.copy(alpha = 0.35f) else Color(0xFF5A3C23).copy(alpha = 0.14f)
    val floating = modifier
        .windowInsetsPadding(floatingBarInsets)
        .padding(horizontal = NAV_BAR_GUTTER)
        .padding(bottom = NAV_BAR_LIFT)
    val full = modifier.windowInsetsPadding(WindowInsets.navigationBars)
    val glyph: @Composable (Int, Boolean, Color, Int) -> Unit = { i, on, c, s -> DesignGlyph(d.icons, glyphSlot(i, n), on, c, s) }
    val label: @Composable (Int, Boolean, Color) -> Unit = { i, on, c ->
        Text(tabs[i].label, color = if (on) c else p.mute, fontSize = 10.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val cardShape = com.music.bitchord.ui.appCorner(30)
    when (d.nav) {
        // Floating glass
        0 -> Row(
            floating.fillMaxWidth().shadow(18.dp, cardShape, ambientColor = soft, spotColor = soft).clip(cardShape)
                .background(if (p.dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f))
                .border(1.dp, Color.White.copy(alpha = if (p.dark) 0.12f else 0.9f), cardShape).padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
        ) { repeat(n) { i -> Box(Modifier.tap { select(i) }.padding(6.dp)) { glyph(i, i == selectedIndex, if (i == selectedIndex) ac else fg, 23) } } }
        // Soft pill
        1 -> Row(full.fillMaxWidth().background(Brush.verticalGradient(listOf(p.page.copy(alpha = 0f), p.page, p.page))).padding(top = 10.dp, bottom = 10.dp, start = 10.dp, end = 10.dp), horizontalArrangement = Arrangement.SpaceAround) {
            repeat(n) { i ->
                val on = i == selectedIndex
                Column(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) ac.copy(alpha = 0.12f) else Color.Transparent).tap { select(i) }.padding(horizontal = 16.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    glyph(i, on, if (on) ac else fg, 22); Spacer(Modifier.height(3.dp)); label(i, on, ac)
                }
            }
        }
        // Expanding pill
        2 -> Row(floating.fillMaxWidth().shadow(16.dp, RoundedCornerShape(99.dp), ambientColor = soft, spotColor = soft).clip(RoundedCornerShape(99.dp)).background(p.card).padding(7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            repeat(n) { i ->
                val on = i == selectedIndex
                if (on) Row(Modifier.clip(RoundedCornerShape(99.dp)).background(fg).tap { select(i) }.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    glyph(i, true, p.page, 20); Spacer(Modifier.width(8.dp)); Text(tabs[i].label, color = p.page, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                } else Box(Modifier.tap { select(i) }.padding(horizontal = 14.dp, vertical = 10.dp)) { glyph(i, false, fg, 22) }
            }
        }
        // Dock with play orb: the orb is the chosen tab
        3, 9 -> Row(floating.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).shadow(16.dp, com.music.bitchord.ui.appCorner(28), ambientColor = soft, spotColor = soft).clip(com.music.bitchord.ui.appCorner(28)).background(p.card).padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(n) { i -> Box(Modifier.tap { select(i) }.padding(4.dp)) { glyph(i, i == selectedIndex, if (i == selectedIndex) ac else fg, 22) } }
            }
            Box(
                Modifier.size(58.dp).shadow(14.dp, CircleShape, ambientColor = soft, spotColor = soft).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(p.covers[0].first, p.covers[0].second))).tap { onActiveTabTap() },
                contentAlignment = Alignment.Center,
            ) { glyph(selectedIndex, true, Color.White, 22) }
        }
        // Underline
        4 -> Column(full.fillMaxWidth().background(p.page)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(fg.copy(alpha = 0.08f)))
            Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
                repeat(n) { i ->
                    val on = i == selectedIndex
                    Column(Modifier.tap { select(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        glyph(i, on, if (on) ac else fg, 22); Spacer(Modifier.height(7.dp))
                        Box(Modifier.width(if (on) 18.dp else 0.dp).height(2.5.dp).clip(CircleShape).background(ac))
                    }
                }
            }
        }
        // Classic labels
        5 -> Column(full.fillMaxWidth().background(p.page)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(fg.copy(alpha = 0.08f)))
            Row(Modifier.fillMaxWidth().padding(top = 11.dp, bottom = 10.dp), horizontalArrangement = Arrangement.SpaceAround) {
                repeat(n) { i -> val on = i == selectedIndex; Column(Modifier.tap { select(i) }, horizontalAlignment = Alignment.CenterHorizontally) { glyph(i, on, if (on) ac else fg, 23); Spacer(Modifier.height(4.dp)); label(i, on, ac) } }
            }
        }
        // Serif words
        6 -> Column(full.fillMaxWidth().background(p.page)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(fg.copy(alpha = 0.08f)))
            Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.Bottom) {
                repeat(n) { i ->
                    val on = i == selectedIndex
                    Text(tabs[i].label, Modifier.tap { select(i) }, color = if (on) fg else p.mute, fontFamily = FontFamily.Serif, fontStyle = if (on) FontStyle.Italic else FontStyle.Normal, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, fontSize = if (on) 17.sp else 15.sp, maxLines = 1)
                }
            }
        }
        // Dark capsule
        7 -> {
            val capsule = if (p.dark) p.card else Color(0xFF26211D)
            val pale = if (p.dark) p.page else Color(0xFFF4ECE2)
            Box(floating.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(Modifier.wrapContentWidth().shadow(18.dp, RoundedCornerShape(99.dp), ambientColor = soft, spotColor = soft).clip(RoundedCornerShape(99.dp)).background(capsule).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(n) { i -> val on = i == selectedIndex; Box(Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) pale else Color.Transparent).tap { select(i) }.padding(horizontal = 16.dp, vertical = 11.dp)) { glyph(i, on, if (on) (if (p.dark) ac else capsule) else pale, 21) } }
                }
            }
        }
        // Segmented
        8 -> Row(full.fillMaxWidth().background(p.page).padding(horizontal = 18.dp, vertical = 10.dp).clip(com.music.bitchord.ui.appCorner(20)).background(fg.copy(alpha = 0.06f)).border(1.dp, fg.copy(alpha = 0.08f), com.music.bitchord.ui.appCorner(20)).padding(5.dp)) {
            repeat(n) { i ->
                val on = i == selectedIndex
                Row(Modifier.weight(1f).clip(com.music.bitchord.ui.appCorner(15)).background(if (on) p.card else Color.Transparent).tap { select(i) }.padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (on) { glyph(i, true, ac, 16); Spacer(Modifier.width(6.dp)) }
                    Text(tabs[i].label, color = if (on) fg else p.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // Icons with a dot / plain on a fade / tabs at the top (drawn as a quiet bar here)
        11, 16, 19 -> Row(full.fillMaxWidth().background(Brush.verticalGradient(listOf(p.page.copy(alpha = 0f), p.page, p.page))).padding(top = if (d.nav == 16) 26.dp else 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
            repeat(n) { i ->
                val on = i == selectedIndex
                Column(Modifier.tap { select(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    glyph(i, on, if (on) ac else fg, if (d.nav == 16) 25 else 24)
                    if (d.nav != 16) { Spacer(Modifier.height(6.dp)); Box(Modifier.size(4.dp).clip(CircleShape).background(if (on) ac else Color.Transparent)) }
                    if (d.nav == 19) { Spacer(Modifier.height(2.dp)); label(i, on, ac) }
                }
            }
        }
        // Side stack: a small rounded column of buttons at the right
        12 -> Box(floating.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Row(Modifier.shadow(16.dp, com.music.bitchord.ui.appCorner(26), ambientColor = soft, spotColor = soft).clip(com.music.bitchord.ui.appCorner(26)).background(p.card).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(n) { i -> val on = i == selectedIndex; Box(Modifier.size(46.dp).clip(com.music.bitchord.ui.appCorner(18)).background(if (on) ac.copy(alpha = 0.13f) else Color.Transparent).tap { select(i) }, contentAlignment = Alignment.Center) { glyph(i, on, if (on) ac else fg, 21) } }
            }
        }
        // Soft pressed
        13 -> Row(full.fillMaxWidth().background(p.page).padding(top = 10.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(n) { i ->
                val on = i == selectedIndex
                val sh = com.music.bitchord.ui.appCorner(20)
                Box(
                    Modifier.size(56.dp).then(if (on) Modifier else Modifier.shadow(8.dp, sh, ambientColor = soft, spotColor = soft)).clip(sh)
                        .background(if (on) fg.copy(alpha = 0.05f) else p.card).tap { select(i) },
                    contentAlignment = Alignment.Center,
                ) { glyph(i, on, if (on) ac else fg, 22) }
            }
        }
        // Card tabs
        14 -> Row(full.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(n) { i ->
                val on = i == selectedIndex
                Column(Modifier.weight(1f).height(62.dp).shadow(10.dp, com.music.bitchord.ui.appCorner(20), ambientColor = soft, spotColor = soft).clip(com.music.bitchord.ui.appCorner(20)).background(if (on) fg else p.card).tap { select(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    glyph(i, on, if (on) p.page else fg, 20); Spacer(Modifier.height(4.dp))
                    Text(tabs[i].label, color = if (on) p.page else p.mute, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // Outlined capsule
        15 -> Row(floating.fillMaxWidth().clip(RoundedCornerShape(99.dp)).background(p.page).border(1.2.dp, fg.copy(alpha = 0.2f), RoundedCornerShape(99.dp)).padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            repeat(n) { i ->
                val on = i == selectedIndex
                Row(Modifier.tap { select(i) }, verticalAlignment = Alignment.CenterVertically) {
                    glyph(i, on, if (on) fg else fg, 21)
                    if (on) { Spacer(Modifier.width(7.dp)); Text(tabs[i].label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                }
            }
        }
        // Bubbles
        17 -> Row(floating.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            repeat(n) { i ->
                val on = i == selectedIndex
                val s = if (on) 60.dp else 48.dp
                Box(Modifier.size(s).shadow(12.dp, CircleShape, ambientColor = soft, spotColor = soft).clip(CircleShape).background(if (on) fg else p.card).tap { select(i) }, contentAlignment = Alignment.Center) {
                    glyph(i, on, if (on) p.page else fg, if (on) 24 else 20)
                }
            }
        }
        // Soft gradient
        18 -> Row(
            floating.fillMaxWidth().shadow(16.dp, com.music.bitchord.ui.appCorner(26), ambientColor = soft, spotColor = soft).clip(com.music.bitchord.ui.appCorner(26))
                .background(Brush.horizontalGradient(listOf(p.covers[0].first, p.covers[4].first))).padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) { repeat(n) { i -> Box(Modifier.tap { select(i) }.padding(4.dp)) { glyph(i, i == selectedIndex, Color.White, 22) } } }
        // Joined with player (the mini player keeps its own card above) and anything else: a soft card bar
        else -> Row(
            floating.fillMaxWidth().shadow(16.dp, cardShape, ambientColor = soft, spotColor = soft).clip(cardShape).background(p.card).padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) { repeat(n) { i -> Box(Modifier.tap { select(i) }.padding(4.dp)) { glyph(i, i == selectedIndex, if (i == selectedIndex) ac else fg, 22) } } }
    }
}
