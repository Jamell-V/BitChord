package com.music.bitchord.ui.screens

import com.music.bitchord.ui.prismPage
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.ui.Customize

/* ---------------- Audiomix: the look of Settings ----------------
 * Liquid glass only: frosted cards over a blur of the song that is playing.
 */

/** One page of Settings as the main page lists it. */
internal class SettingsPageInfo(
    val category: SettingsCategory,
    val blurb: String,
    val color: Color,
    val icon: ImageVector,
)

private fun circ(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"
private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0 1 $r,${r}v${h - 2 * r}a$r,$r 0 0 1 ${-r},${r}h${-(w - 2 * r)}a$r,$r 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a$r,$r 0 0 1 $r,${-r}z"

/** A thin, rounded outline icon on a 24 grid. */
private fun outline(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

internal object AmxIcons {
    val Look = outline(
        "look", circ(12f, 12f, 9f), circ(8.2f, 10f, 0.7f), circ(12f, 7.3f, 0.7f), circ(15.8f, 10f, 0.7f),
        "M13.5,21c-1.8,0 -2.6,-1.2 -2,-2.6c0.6,-1.3 1.7,-1.6 3,-1.6h2.5",
    )
    val Home = outline("home", "M3.5,10.5L12,4l8.5,6.5V19a1.5,1.5 0 0 1 -1.5,1.5h-4v-5.5h-6v5.5H5A1.5,1.5 0 0 1 3.5,19z")
    val Widget = outline("widget", rr(3.5f, 3.5f, 7f, 7f, 2f), rr(13.5f, 3.5f, 7f, 7f, 2f), rr(3.5f, 13.5f, 7f, 7f, 2f), rr(13.5f, 13.5f, 7f, 7f, 3.5f))
    val Bar = outline("bar", rr(5f, 2.5f, 14f, 19f, 3f), "M5,16h14", "M9,19h0.01M12,19h0.01M15,19h0.01")
    val Player = outline("player", circ(12f, 12f, 9f), circ(12f, 12f, 2.6f), "M16.5,6.5A7,7 0 0 1 19,11")
    val Explore = outline("explore", circ(12f, 12f, 9f), "M15.6,8.4l-2.1,5.1l-5.1,2.1l2.1,-5.1z")
    val Sound = outline("sound", "M5,4v4M5,12v8M12,4v10M12,18v2M19,4v2M19,10v10", circ(5f, 10f, 2f), circ(12f, 16f, 2f), circ(19f, 8f, 2f))
    val Download = outline("download", "M12,3.5v11M7.5,10l4.5,4.5l4.5,-4.5M5,20h14")
    val Library = outline("library", "M4.5,4v16M9.5,4v16", "M14,5.2l3.8,-1.2l3.6,15.6l-3.8,1.2z")
    val Content = outline("content", "M4,5h16l-6.2,7.6V18l-3.6,2v-7.4z")
    val Speed = outline("speed", "M13,2.8L5,13.6h6l-1,7.6l8,-10.8h-6z")
    val About = outline("about", circ(12f, 12f, 9f), "M12,11v5.5M12,7.6h0.01")
    val Check = outline("check", "M5,12.5l4.5,4.5L19,7.5")
    val Chevron = outline("chevron", "M9.5,6l6,6l-6,6")
}

/** Audiomix: the order you dragged the Settings pages into (their names), empty for as they come. */
internal object SettingsOrder {
    val names = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    val rearranging = kotlinx.coroutines.flow.MutableStateFlow(false)
    fun load(text: String?) { names.value = text.orEmpty().split(',').filter { it.isNotBlank() } }
    fun save(order: List<String>) {
        names.value = order
        com.music.bitchord.ui.CustomizeStore.saveText?.invoke("settings_order", order.joinToString(","))
    }
}

/** Every page, in the order the main page lists them — yours if you've rearranged them. */
internal val SETTINGS_PAGES: List<SettingsPageInfo>
    get() {
        val order = SettingsOrder.names.value
        if (order.isEmpty()) return SETTINGS_PAGES_BASE
        return SETTINGS_PAGES_BASE.sortedBy { p -> order.indexOf(p.category.name).let { if (it < 0) Int.MAX_VALUE else it } }
    }

private val SETTINGS_PAGES_BASE: List<SettingsPageInfo> by lazy {
    listOf(
        SettingsPageInfo(SettingsCategory.YOUR_DATA, "Sign in, library, backup, language", Color(0xFFC28099), AmxIcons.Library),
        SettingsPageInfo(SettingsCategory.PLAYBACK, "Quality, equalizer, crossfade, queue", Color(0xFF9288C4), AmxIcons.Sound),
        SettingsPageInfo(SettingsCategory.DOWNLOADS, "Download quality, folder, cache", Color(0xFFA98BC0), AmxIcons.Download),
        SettingsPageInfo(SettingsCategory.PLAYER, "Player screen, lyrics, cover art", Color(0xFF6FA9B4), AmxIcons.Player),
        SettingsPageInfo(SettingsCategory.THEMES, "Dark mode, corners, text size", Color(0xFFCF8793), AmxIcons.Look),
        SettingsPageInfo(SettingsCategory.HOME_SCREEN, "Lyrics card and what shows", Color(0xFFD4A06A), AmxIcons.Home),
        SettingsPageInfo(SettingsCategory.MISCELLANEOUS, "Updates, speed, VPN", Color(0xFF6B7280), AmxIcons.About),
    )
}

@Composable
private fun isDarkBg() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The frosted card the glass look puts rows in. */
@Composable
internal fun Modifier.settingsGlassCard(shape: RoundedCornerShape): Modifier {
    val dark = isDarkBg()
        // Frosted, as Prism's cards are: the page shows through, held by a fine lit edge.
    return this.clip(shape)
        .background(if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f))
        .border(0.7.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.7f), Color.White.copy(alpha = 0.02f))), shape)
}

/** Behind the whole of Settings: the same background as every other page. */
@Composable
internal fun SettingsGlassBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.prismPage(MaterialTheme.colorScheme.background))
}

/** The main page's list of pages, in glass cards. */
@Composable
internal fun SettingsMainList(onOpen: (SettingsCategory) -> Unit) {
    // Read so a new order redraws the list.
    @Suppress("UNUSED_VARIABLE") val order = SettingsOrder.names.collectAsStateWithLifecycle().value
    val rearranging by SettingsOrder.rearranging.collectAsStateWithLifecycle()
    com.music.bitchord.ui.components.HoldMenu(
        title = "Settings",
        actions = {
            listOf(com.music.bitchord.ui.components.HoldAction("Rearrange settings…", icon = androidx.compose.material.icons.Icons.Rounded.SwapVert) { SettingsOrder.rearranging.value = true })
        },
    ) {
        Column {
            GlassList(onOpen)
        }
    }
    if (rearranging) {
        val pages = SETTINGS_PAGES
        com.music.bitchord.ui.components.RearrangeDialog(
            title = "Rearrange Settings",
            items = pages.map { it.category.label },
            onDismiss = { SettingsOrder.rearranging.value = false },
            onDone = { labels ->
                SettingsOrder.save(labels.mapNotNull { l -> pages.firstOrNull { it.category.label == l }?.category?.name })
                SettingsOrder.rearranging.value = false
            },
        )
    }
}

/** The root's groups, each with one stop of Prism's light for its tiles. */
private val ROOT_GROUPS = listOf(
    Triple("You", Color(0xFFFF4D5E), listOf(SettingsCategory.YOUR_DATA)),
    Triple("Listening", Color(0xFFFF9F43), listOf(SettingsCategory.PLAYBACK, SettingsCategory.DOWNLOADS)),
    Triple("Look", Color(0xFF36B8FF), listOf(SettingsCategory.PLAYER, SettingsCategory.THEMES, SettingsCategory.HOME_SCREEN)),
    Triple("App", Color(0xFF7C5CFF), listOf(SettingsCategory.MISCELLANEOUS)),
)

@Composable
private fun GlassList(onOpen: (SettingsCategory) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pages = SETTINGS_PAGES
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        ROOT_GROUPS.forEach { (title, tile, members) ->
            val rows = pages.filter { it.category in members }
            if (rows.isEmpty()) return@forEach
            Text(title, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 7.dp))
            Column(Modifier.fillMaxWidth().settingsGlassCard(com.music.bitchord.ui.appCorner(20))) {
                rows.forEachIndexed { i, page ->
                    if (i > 0) androidx.compose.material3.HorizontalDivider(
                        Modifier.padding(start = 66.dp), thickness = 1.dp, color = cs.onBackground.copy(alpha = 0.08f),
                    )
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(page.category) }.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tile), contentAlignment = Alignment.Center) {
                            Icon(page.icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(page.category.label, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 2)
                            Text(page.blurb, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface.copy(alpha = 0.7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(AmxIcons.Chevron, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** A live picture at the top of a page, for the pages whose changes show on screen. */
@Composable
internal fun SettingsPagePreview(section: SettingsCategory) {
    // Audiomix: no preview pictures.
    if (section != SettingsCategory.WIDGET) return
    Box(Modifier.padding(horizontal = 12.dp).settingsGlassCard(com.music.bitchord.ui.appCorner(26)).padding(vertical = 4.dp)) {
        LiveLookPreview()
    }
}
