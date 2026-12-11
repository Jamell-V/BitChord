package com.music.bitchord.ui.screens

import android.os.Build
import com.music.bitchord.ui.components.reveal as orionReveal
import com.music.bitchord.ui.components.springClick as orionSpringClick
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.Customize

/* ---------------- Audiomix: the three looks of Settings ----------------
 * 0 Liquid glass: frosted cards over a blur of the song that is playing.
 * 1 Steps: a "make it yours" walk-through, one page after another.
 * 2 Magazine: big numbers and strong lines.
 */

internal const val SETTINGS_STYLE_GLASS = 0
internal const val SETTINGS_STYLE_STEPS = 1
internal const val SETTINGS_STYLE_MAGAZINE = 2
/** Audiomix: Orion Store's look — tinted page heroes, turning shapes, round icon bubbles. */
internal const val SETTINGS_STYLE_ORION = 3

/** The shape each Settings page turns in its hero, by its place in the list. */
internal val ORION_PAGE_SHAPES = listOf(
    com.music.bitchord.ui.components.OrionShape.Flower, com.music.bitchord.ui.components.OrionShape.Cookie9,
    com.music.bitchord.ui.components.OrionShape.Clover, com.music.bitchord.ui.components.OrionShape.Sunny,
    com.music.bitchord.ui.components.OrionShape.Cookie4, com.music.bitchord.ui.components.OrionShape.Blob,
    com.music.bitchord.ui.components.OrionShape.Gem, com.music.bitchord.ui.components.OrionShape.Cookie6,
    com.music.bitchord.ui.components.OrionShape.Burst,
)

/** The accent of the Settings page open now (Orion look), which its rows and headers take on. */
internal object OrionPage { var accent by androidx.compose.runtime.mutableStateOf(Color(0xFF6366F1)) }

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
        SettingsPageInfo(SettingsCategory.LOOKS, "Player and home designs, saved looks, grain", Color(0xFFC48A92), AmxIcons.Look),
        SettingsPageInfo(SettingsCategory.THEMES, "Theme, colours, glass, font, text size", Color(0xFFCF8793), AmxIcons.Look),
        SettingsPageInfo(SettingsCategory.HOME_SCREEN, "Sections, Replay cards, Did you know", Color(0xFFD4A06A), AmxIcons.Home),
        SettingsPageInfo(SettingsCategory.WIDGET, "Design, size, progress bar", Color(0xFFC7A857), AmxIcons.Widget),
        SettingsPageInfo(SettingsCategory.NAVIGATION, "Bar style, tab names, mini player", Color(0xFF74AE8F), AmxIcons.Bar),
        SettingsPageInfo(SettingsCategory.PLAYER, "Player screen, lyrics, cover art", Color(0xFF6FA9B4), AmxIcons.Player),
        SettingsPageInfo(SettingsCategory.EXPLORE, "Mood and genre card style", Color(0xFF7D9CC9), AmxIcons.Explore),
        SettingsPageInfo(SettingsCategory.PLAYBACK, "Quality, equalizer, crossfade, queue", Color(0xFF9288C4), AmxIcons.Sound),
        SettingsPageInfo(SettingsCategory.DOWNLOADS, "Download quality, folder, cache", Color(0xFFA98BC0), AmxIcons.Download),
        SettingsPageInfo(SettingsCategory.YOUR_DATA, "Account, Spotify, local music, backup", Color(0xFFC28099), AmxIcons.Library),
        SettingsPageInfo(SettingsCategory.CONTENT_PREFERENCES, "Music only, videos, language", Color(0xFF8A8F98), AmxIcons.Content),
        SettingsPageInfo(SettingsCategory.PERFORMANCE, "Smoothness, animations, battery", Color(0xFF8FAE7C), AmxIcons.Speed),
        SettingsPageInfo(SettingsCategory.MISCELLANEOUS, "Updates, VPN, licence", Color(0xFF6B7280), AmxIcons.About),
    )
}

private fun indexOfPage(category: SettingsCategory?) = SETTINGS_PAGES.indexOfFirst { it.category == category }

/** Remembers that a page was opened, so the steps can tick it off. */
internal fun markSettingsSeen(category: SettingsCategory) {
    val i = indexOfPage(category)
    if (i < 0) return
    val seen = Customize.settingsSeen.value
    if (seen and (1 shl i) == 0) AppSettings.setCustom("settings_seen", seen or (1 shl i))
}

@Composable
private fun isDarkBg() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The frosted card the glass look puts rows in. */
@Composable
internal fun Modifier.settingsGlassCard(shape: RoundedCornerShape): Modifier {
    val dark = isDarkBg()
    return this
        .clip(shape)
        .background(if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.55f))
        .border(1.dp, if (dark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.85f), shape)
}

/** Glass look: a soft blur of the song playing now, behind the whole of Settings. */
@Composable
internal fun SettingsGlassBackdrop(modifier: Modifier = Modifier) {
    val cover by Customize.nowCover.collectAsStateWithLifecycle()
    val mesh = com.music.bitchord.ui.player.rememberArtworkColors(cover).colors
    val cs = MaterialTheme.colorScheme
    val a = mesh.getOrNull(0) ?: cs.primary
    val b = mesh.getOrNull(1) ?: cs.tertiary
    Box(
        modifier.background(
            Brush.linearGradient(listOf(a.copy(alpha = 0.55f), cs.background, b.copy(alpha = 0.45f))),
        ),
    ) {
        if (cover != null && Build.VERSION.SDK_INT >= 31) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().blur(80.dp).alpha(0.55f),
            )
        }
        Box(Modifier.matchParentSize().background(cs.background.copy(alpha = if (isDarkBg()) 0.45f else 0.35f)))
    }
}

/** The page title, drawn the way the chosen look draws it. */
@Composable
internal fun SettingsTopHeader(style: Int, section: SettingsCategory?) {
    val cs = MaterialTheme.colorScheme
    val i = indexOfPage(section)
    when {
        section == null && style == SETTINGS_STYLE_STEPS -> Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            Text("Make Audiomix yours", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = cs.onBackground)
            val done = Integer.bitCount(Customize.settingsSeen.collectAsStateWithLifecycle().value and 0xFFF)
            Text(
                "Twelve short steps, in any order. $done of 12 seen.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        section == null && style == SETTINGS_STYLE_MAGAZINE -> Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            Text("AUDIOMIX", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, letterSpacing = 3.sp, color = cs.onSurfaceVariant)
            Text("Settings", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black, color = cs.onBackground)
        }
        section == null -> SettingsPageTitle("Settings")
        i < 0 -> SettingsPageTitle(section.label)
        style == SETTINGS_STYLE_ORION -> OrionPageHero(SETTINGS_PAGES[i], i)
        style == SETTINGS_STYLE_STEPS -> Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                SETTINGS_PAGES.forEachIndexed { k, _ ->
                    val fill by androidx.compose.animation.animateColorAsState(
                        if (k <= i) cs.onBackground else cs.onBackground.copy(alpha = 0.15f),
                        androidx.compose.animation.core.tween(500, delayMillis = k * 25), label = "step",
                    )
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(fill))
                }
            }
            Text(
                "STEP ${i + 1} OF ${SETTINGS_PAGES.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(section.label, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = cs.onBackground)
            Text("Swipe left for the next step, right to go back", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        style == SETTINGS_STYLE_MAGAZINE -> Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)) {
            Text(
                "%02d".format(i + 1),
                fontSize = 60.sp,
                lineHeight = 60.sp,
                fontWeight = FontWeight.Black,
                color = SETTINGS_PAGES[i].color,
            )
            Text(section.label, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = cs.onBackground)
        }
        else -> SettingsPageTitle(section.label)
    }
}

/** The easy switch between the three looks, on the main page and in Look & theme. */
@Composable
internal fun SettingsStyleSwitcher(modifier: Modifier = Modifier) {
    val style by Customize.settingsStyle.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            "SETTINGS STYLE",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Glass", "Steps", "Magazine", "Orion").forEachIndexed { k, name ->
                val on = style == k
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable { AppSettings.setCustom("settings_style", k) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StyleThumb(k, on)
                    Text(
                        name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Black else FontWeight.SemiBold,
                        color = if (on) cs.primary else cs.onBackground,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
            }
        }
    }
}

/** A tiny drawing of each look, so the choice is a picture and not only a word. */
@Composable
private fun StyleThumb(kind: Int, on: Boolean) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.fillMaxWidth().height(64.dp).clip(shape)
            .then(if (on) Modifier.border(2.5.dp, cs.primary, shape) else Modifier.border(1.dp, cs.outline, shape))
            .background(
                when (kind) {
                    0 -> Brush.linearGradient(listOf(Color(0xFF6A3FA0), Color(0xFF1C3D6B), Color(0xFF7A2450)))
                    3 -> Brush.verticalGradient(listOf(Color(0xFFE7DDF7), Color(0xFFFBF8FE)))
                    1 -> SolidColor(Color(0xFFFAF8F4))
                    else -> SolidColor(Color(0xFFF2EFE8))
                },
            )
            .padding(8.dp),
    ) {
        when (kind) {
            0 -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = 0.22f)).border(0.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(5.dp)),
                    )
                }
            }
            1 -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { k ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (k == 0) Color(0xFF74AE8F) else Color(0xFFDDDDDD)))
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Color(0xFF222222).copy(alpha = 0.7f)))
                    }
                }
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(Color(0xFFCF8793), Color(0xFFD4A06A), Color(0xFF74AE8F)).forEach { c ->
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF111111)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(width = 9.dp, height = 7.dp).background(c))
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.weight(1f).height(5.dp).background(Color(0xFF111111)))
                    }
                }
            }
        }
    }
}

/** The main page's list of pages, drawn in the chosen look. */
@Composable
internal fun SettingsMainList(style: Int, onOpen: (SettingsCategory) -> Unit) {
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
            when (style) {
                SETTINGS_STYLE_STEPS -> StepsList(onOpen)
                SETTINGS_STYLE_MAGAZINE -> MagazineList(onOpen)
                SETTINGS_STYLE_ORION -> OrionList(onOpen)
                else -> GlassList(onOpen)
            }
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

@Composable
private fun GlassList(onOpen: (SettingsCategory) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = isDarkBg()
    SETTINGS_PAGES.chunked(4).forEach { chunk ->
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).settingsGlassCard(RoundedCornerShape(24.dp))) {
            chunk.forEachIndexed { k, page ->
                if (k > 0) Box(Modifier.fillMaxWidth().padding(start = 64.dp).height(0.5.dp).background(if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)))
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(page.category) }.heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (dark) Color.White.copy(alpha = 0.16f) else page.color.copy(alpha = 0.16f))
                            .border(1.dp, if (dark) Color.White.copy(alpha = 0.3f) else page.color.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(page.icon, null, tint = if (dark) Color.White else page.color, modifier = Modifier.size(21.dp)) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(page.category.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = cs.onBackground, maxLines = 2)
                        Text(page.blurb, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(AmxIcons.Chevron, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StepsList(onOpen: (SettingsCategory) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val seen by Customize.settingsSeen.collectAsStateWithLifecycle()
    Spacer(Modifier.height(12.dp))
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(cs.surfaceVariant)) {
        SETTINGS_PAGES.forEachIndexed { k, page ->
            val done = seen and (1 shl k) != 0
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(page.category) }.heightIn(min = 62.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape)
                        .then(if (done) Modifier.background(Color(0xFF74AE8F)) else Modifier.border(2.dp, cs.outline, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) Icon(AmxIcons.Check, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    else Text("${k + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(page.category.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = cs.onBackground, maxLines = 2)
                    Text(page.blurb, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Icon(page.icon, null, tint = page.color, modifier = Modifier.size(20.dp))
            }
        }
    }
    val next = SETTINGS_PAGES.indices.firstOrNull { seen and (1 shl it) == 0 }
    Box(
        Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(cs.onBackground)
            .clickable { onOpen(SETTINGS_PAGES[next ?: 0].category) }
            .padding(vertical = 16.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (next == null) "All done. Start again from Look & theme" else "Continue with ${SETTINGS_PAGES[next].category.label}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = cs.background,
            maxLines = 2,
        )
    }
}

@Composable
private fun MagazineList(onOpen: (SettingsCategory) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val line = cs.onBackground
    Spacer(Modifier.height(12.dp))
    SETTINGS_PAGES.forEachIndexed { k, page ->
        Row(
            Modifier.fillMaxWidth()
                .clickable { onOpen(page.category) }
                .drawBehind { drawLine(line, Offset(20.dp.toPx(), 0f), Offset(size.width - 20.dp.toPx(), 0f), 1.5.dp.toPx()) }
                .padding(horizontal = 20.dp, vertical = 13.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                "%02d".format(k + 1),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = page.color,
                modifier = Modifier.width(42.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(page.category.label, fontSize = 19.sp, fontWeight = FontWeight.Black, color = cs.onBackground, maxLines = 2)
                Text(page.blurb, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(1.5.dp).background(line))
}

/** A live picture at the top of a page, for the pages whose changes show on screen. */
@Composable
internal fun SettingsPagePreview(style: Int, section: SettingsCategory) {
    val live = section == SettingsCategory.THEMES || section == SettingsCategory.HOME_SCREEN ||
        section == SettingsCategory.NAVIGATION || section == SettingsCategory.WIDGET
    if (!live) return
    val cs = MaterialTheme.colorScheme
    when (style) {
        SETTINGS_STYLE_MAGAZINE -> Column(Modifier.padding(horizontal = 12.dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF111111)).padding(vertical = 4.dp)) { LiveLookPreview() }
            Text(
                "FIG. 1 — YOUR APP, LIVE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp),
            )
        }
        SETTINGS_STYLE_STEPS -> Column {
            LiveLookPreview()
            Text(
                "This picture changes as you pick",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        else -> Box(Modifier.padding(horizontal = 12.dp).settingsGlassCard(RoundedCornerShape(26.dp)).padding(vertical = 4.dp)) {
            LiveLookPreview()
        }
    }
}

/** Steps look: the button to the next page at the bottom of each page. */
@Composable
internal fun SettingsStepsFooter(section: SettingsCategory, onOpen: (SettingsCategory) -> Unit) {
    val i = indexOfPage(section)
    if (i < 0) return
    val cs = MaterialTheme.colorScheme
    val next = SETTINGS_PAGES.getOrNull(i + 1)
    Box(
        Modifier.padding(horizontal = 16.dp, vertical = 20.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (next != null) cs.onBackground else Color(0xFF74AE8F))
            .then(if (next != null) Modifier.clickable { onOpen(next.category) } else Modifier)
            .padding(vertical = 16.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (next != null) "Next: ${next.category.label}" else "All 12 steps done",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (next != null) cs.background else Color.White,
            maxLines = 2,
        )
    }
}


/** Orion look: the page opens on a tinted hero, a shape turning slowly behind a big round-lobed icon. */
@Composable
private fun OrionPageHero(page: SettingsPageInfo, index: Int) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.runtime.SideEffect { OrionPage.accent = page.color }
    val (bg, fg) = com.music.bitchord.ui.components.tonal(page.color)
    val shape = ORION_PAGE_SHAPES[index % ORION_PAGE_SHAPES.size]
    Box(Modifier.fillMaxWidth().clipToBounds().background(Brush.verticalGradient(listOf(bg, cs.background)))) {
        com.music.bitchord.ui.components.Spinner(shape, fg.copy(alpha = 0.08f), 260.dp, Modifier.align(Alignment.TopEnd).offset(70.dp, (-30).dp), periodMs = 40_000)
        Column(Modifier.padding(bottom = 12.dp)) {
            Box(Modifier.padding(start = 24.dp, top = 16.dp).size(72.dp), contentAlignment = Alignment.Center) {
                com.music.bitchord.ui.components.Spinner(shape, fg.copy(alpha = 0.16f), 72.dp, periodMs = 18_000)
                Icon(page.icon, null, Modifier.size(34.dp), tint = fg)
            }
            Text(page.category.label, Modifier.padding(start = 24.dp, top = 16.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(page.blurb, Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp), style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        }
    }
}

/** Orion look: the Settings home as tinted tiles, two across, each with its own turning shape. */
@Composable
private fun OrionList(onOpen: (SettingsCategory) -> Unit) {
    androidx.compose.runtime.SideEffect { OrionPage.accent = Color(0xFF6366F1) }
    Spacer(Modifier.height(12.dp))
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SETTINGS_PAGES.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { k, page ->
                    val i = row * 2 + k
                    val (bg, fg) = com.music.bitchord.ui.components.tonal(page.color)
                    Column(
                        Modifier.weight(1f).height(150.dp).orionReveal(i).clip(RoundedCornerShape(28.dp)).background(bg)
                            .orionSpringClick { onOpen(page.category) }
                            .padding(16.dp),
                    ) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            com.music.bitchord.ui.components.Spinner(ORION_PAGE_SHAPES[i % ORION_PAGE_SHAPES.size], fg.copy(alpha = 0.18f), 48.dp, periodMs = 20_000)
                            Icon(page.icon, null, Modifier.size(24.dp), tint = fg)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(page.category.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(page.blurb, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

