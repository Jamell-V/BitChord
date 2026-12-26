package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.layout.layoutId
import android.provider.Settings
import com.music.bitchord.ui.player.PlayerBackHandler
import com.music.bitchord.ui.player.additiveChrome
import com.music.bitchord.ui.utils.containSheetGestures
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.components.backdrop.drawBackdrop
import com.music.bitchord.ui.components.backdrop.effects.blur
import com.music.bitchord.ui.components.backdrop.effects.colorControls
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.backdrops.SnapshotBackdrop
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * The colours of an iOS-style menu panel: a charcoal or frost slab with its
 * own label greys, rather than the theme's surface roles — the panel floats
 * over artwork as often as over a page, and the theme's containers were tuned
 * for neither.
 */
@Immutable
data class IosMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    /** The rounded fill under the row a finger is on. */
    val pressed: Color,
)

private val DarkMenu = IosMenuColors(
    dark = true,
    fill = Color(0xFF1C1C1E),
    rim = Color.White.copy(alpha = 0.10f),
    // Below full strength for [additiveChrome], which both panels draw their
    // rows through here: solid white would stay solid white under it.
    label = Color.White.copy(alpha = 0.75f),
    secondaryLabel = Color.White.copy(alpha = 0.60f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

/** [DarkMenu] with "Disable blend effects" on: the rows laid over the frost at full strength again. */
private val PlainDarkMenu = DarkMenu.copy(
    label = Color.White,
    secondaryLabel = Color.White.copy(alpha = 0.70f),
)

private val LightMenu = IosMenuColors(
    dark = false,
    fill = Color(0xFFF6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color.Black.copy(alpha = 0.07f),
)

/**
 * Audiomix: the song menu as grouped cards (menu design 06): rows sit on rounded cards,
 * one card per group, with hairlines between rows and a small chevron at the end.
 * Provided by the sheet that wants it; null everywhere else.
 */
@Immutable
data class GroupedMenuStyle(val card: Color, val divider: Color, val chevron: Color)

val LocalGroupedMenu = androidx.compose.runtime.compositionLocalOf<GroupedMenuStyle?> { null }

private val GROUP_CORNER = 26.dp
private val GROUP_INSET = 14.dp

/**
 * One rounded card in a grouped menu: the rows inside draw no background of
 * their own, and the hairlines between them are drawn here, inset to line up
 * under the labels. There is no line under the last row.
 */
@Composable
fun GroupedMenuCard(content: @Composable () -> Unit) {
    val g = LocalGroupedMenu.current ?: return
    val dividerYs = remember { ArrayList<Float>() }
    val density = LocalDensity.current
    val insetPx = with(density) { (GROUP_INSET + 58.dp).toPx() }
    Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(RoundedCornerShape(GROUP_CORNER))
            .background(g.card)
            .drawBehind {
                dividerYs.forEach { y ->
                    // No lines between rows.
                }
            },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = constraints.maxWidth)) }
        val height = placeables.sumOf { it.height }
        layout(constraints.maxWidth, height) {
            dividerYs.clear()
            var y = 0
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(0, y)
                y += placeable.height
                if (index < placeables.lastIndex) dividerYs.add(y.toFloat())
            }
        }
    }
}

/**
 * The small-caps heading over a group's card — "THIS SONG", "LYRICS" — as the
 * player's menu has them. Drawn on the sheet itself, above the card.
 */
@Composable
fun GroupedMenuSectionLabel(text: String) {
    if (LocalGroupedMenu.current == null) return
    val colors = iosMenuColors()
    Text(
        text = text.uppercase(),
        color = colors.label.copy(alpha = 0.72f),
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.9.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = GROUP_INSET + 4.dp, end = GROUP_INSET, top = 22.dp, bottom = 10.dp),
    )
}

/**
 * The row of round shortcuts across the top of the player's menu: a tinted
 * circle with its glyph, and the name under it.
 */
@Composable
fun GroupedMenuQuickCircles(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET + 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

/** One circle of [GroupedMenuQuickCircles]. */
@Composable
fun RowScope.GroupedMenuQuickCircle(
    icon: ImageVector,
    label: String,
    hue: Int = 0,
    /** Audiomix: a fixed colour instead of the theme's hue, lightened on a dark menu. */
    colour: Color? = null,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val accent = colour?.let { if (colors.dark) androidx.compose.ui.graphics.lerp(it, Color.White, 0.45f) else it } ?: menuHue(hue)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(com.music.bitchord.ui.appCorner(18))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (pressed) 0.30f else 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = colors.label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The panel colours for the theme in force. */
@Composable
fun iosMenuColors(): IosMenuColors {
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    // Audiomix: menus wear the chosen Home design's colours.
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    if (design != null) {
        val p = design.palette
        return IosMenuColors(
            dark = p.dark, fill = p.card, rim = p.fg.copy(alpha = 0.08f), label = p.fg, secondaryLabel = p.mute,
            separator = p.fg.copy(alpha = 0.09f), pressed = p.fg.copy(alpha = 0.07f),
        )
    }
    return when {
        MaterialTheme.colorScheme.background.luminance() >= 0.5f -> LightMenu
        plain -> PlainDarkMenu
        else -> DarkMenu
    }
}

/** The panel's silhouette: a large, continuously curved corner. */
val IosMenuShape: Shape get() = com.music.bitchord.ui.appCorner(30).continuous()

/** [IosMenuShape]'s plain rounded-rect twin, for a shadow drawn while it scales. */
private val IosMenuShadowShape: androidx.compose.foundation.shape.RoundedCornerShape get() = com.music.bitchord.ui.appCorner(30)

/** Wide enough for "Remove from listening history" on one line or two. */
val IosMenuWidth = 256.dp

/**
 * Shadow, slab and rim — the menu's material, without its contents.
 *
 * [translucent] lets what is behind show through the slab, as iOS menus do.
 * Something behind has to be blurred for that to read as frost rather than as
 * a page seen through tinted glass, so it is only translucent when it can blur
 * what is under it, under the slab only and for as long as the panel is up:
 * [backdrop] — the player recorded live, blurred with the page's hue drawn up —
 * or else [hazeState], the page's own haze, which every page is a source of.
 *
 * "Reduce dynamic blur" turns the frost off and the slab opaque: an unblurred
 * page seen through it is exactly what the frost was there to prevent.
 */
@Composable
fun Modifier.iosMenuPanel(
    colors: IosMenuColors = iosMenuColors(),
    translucent: Boolean = false,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    /** Paints the slab in this instead, as the held-item menu does to match its item's plate. */
    fillOverride: Color? = null,
    rimOverride: Color? = null,
    /** False where the caller casts [iosMenuShadow] itself, apart from the panel. */
    castsShadow: Boolean = true,
    shape: Shape = IosMenuShape,
): Modifier {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val blurs = translucent && !reduceDynamicBlur
    val backdropFrost = blurs && backdrop != null && isGlassSupported()
    val hazeFrost = blurs && !backdropFrost && hazeState != null
    val fill = fillOverride ?: if (backdropFrost || hazeFrost) {
        // Thinner on a dark panel while its rows are blended, which takes them
        // further into the colour behind; plain rows want the denser slab back.
        colors.fill.copy(alpha = if (!colors.dark) 0.72f else if (plain) 0.80f else 0.60f)
    } else {
        colors.fill
    }
    val shadowed = if (castsShadow) iosMenuShadow(shape) else this
    val surface = if (hazeFrost) {
        val style = remember(colors, fill) { menuFrost(colors.fill, alpha = fill.alpha) }
        shadowed.clip(shape).optimizedHazeEffect(state = hazeState, style = style)
    } else if (backdropFrost) {
        shadowed.menuBackdropFrost(backdrop, shape, fill)
    } else {
        shadowed.clip(shape).background(fill)
    }
    // Audiomix: a soft wash of the accent down from the top and a glassy rim
    // that is bright on the top edge, so the panel reads as a lit pane of glass.
    val accent = MaterialTheme.colorScheme.primary
    val lit = if (colors.dark) 0.30f else 0.95f
    return surface
        .clip(shape)
        .background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(accent.copy(alpha = if (colors.dark) 0.16f else 0.12f), Color.Transparent),
            ),
        )
        .border(
            if (rimOverride != null) 0.5.dp else 1.dp,
            rimOverride?.let { androidx.compose.ui.graphics.SolidColor(it) }
                ?: androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = lit), accent.copy(alpha = 0.28f), Color.White.copy(alpha = lit * 0.45f)),
                ),
            shape,
        )
}

/** The shadow the menu panel casts. */
fun Modifier.iosMenuShadow(shape: Shape = IosMenuShape): Modifier = shadow(
    elevation = 24.dp,
    shape = shape,
    ambientColor = Color.Black.copy(alpha = 0.30f),
    spotColor = Color.Black.copy(alpha = 0.30f),
)

/**
 * The menu panel's frost drawn from a recorded [backdrop], in [shape] under
 * [fill] — the panel's own, and the player's drawers' and popups', so the two
 * are one material (see [com.music.bitchord.ui.player.PlayerFrost]).
 */
fun Modifier.menuBackdropFrost(backdrop: Backdrop, shape: Shape, fill: Color): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        // iOS menus carry the page's hue through more strongly than the page
        // has it.
        colorControls(saturation = 1.8f)
        blur(MENU_BLUR.toPx() * MENU_BACKDROP_SCALE)
    },
    highlight = null,
    shadow = null,
    onDrawSurface = { drawRect(fill) },
    // Sampled small: the blur hides the upscale, and the effect then runs over
    // a fraction of the pixels.
    backdropScale = MENU_BACKDROP_SCALE,
)

private val MENU_BLUR = 24.dp
private const val MENU_BACKDROP_SCALE = 0.25f

/** The longest a menu waits for its frost's still before growing without it. */
private const val STILL_WAIT_MS = 150L

/** The break between groups: a hairline inset from the panel's edges, with air either side. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    if (LocalPrismPanes.current) {
        Spacer(Modifier.layoutId(PANE_BREAK).height(12.dp))
        return
    }
    if (LocalGroupedMenu.current != null) {
        // Grouped cards: cards sit apart on their own.
        Spacer(Modifier.height(12.dp))
        return
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(17.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.separator),
        )
    }
}

private const val PANE_BREAK = "pane-break"

private val LocalPrismPanes = androidx.compose.runtime.compositionLocalOf { false }

/** The sheet's four soft hues, one to each round shortcut. */
private fun menuHue(i: Int): Color = listOf(Color(0xFFE5737F), Color(0xFFDCA85A), Color(0xFF6FA3D6), Color(0xFFA58BD0))[i.mod(4)]

/**
 * A menu's rows on rounded panes of glass, as Prism's sheets have them: each run of rows between
 * two separators shares one pane.
 */
@Composable
fun PrismPanes(content: @Composable () -> Unit) {
    val pane = iosMenuColors().label.copy(alpha = 0.06f)
    val runs = remember { ArrayList<IntRange>() }
    androidx.compose.runtime.CompositionLocalProvider(LocalPrismPanes provides true) {
        Layout(
            content = content,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GROUP_INSET)
                .drawBehind {
                    val corner = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx())
                    runs.forEach { run ->
                        drawRoundRect(
                            pane,
                            topLeft = Offset(0f, run.first.toFloat()),
                            size = androidx.compose.ui.geometry.Size(size.width, (run.last - run.first).toFloat()),
                            cornerRadius = corner,
                        )
                    }
                },
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = constraints.maxWidth, minHeight = 0)) }
            layout(constraints.maxWidth, placeables.sumOf { it.height }) {
                runs.clear()
                var y = 0
                var start = 0
                placeables.forEachIndexed { index, placeable ->
                    if (measurables[index].layoutId == PANE_BREAK) {
                        if (y > start) runs.add(start..y)
                        start = y + placeable.height
                    }
                    placeable.placeRelative(0, y)
                    y += placeable.height
                }
                if (y > start) runs.add(start..y)
            }
        }
    }
}

/** The tiles across the top of a menu: the actions reached for most, side by side. */
@Composable
fun IosMenuQuickActions(content: @Composable RowScope.() -> Unit) {
    val grouped = LocalGroupedMenu.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (grouped != null) Modifier.padding(horizontal = GROUP_INSET).background(grouped.card) else Modifier)
            .height(94.dp)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** One tile of [IosMenuQuickActions]: the glyph over a short label. */
@Composable
fun RowScope.IosMenuQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    hue: Int = 0,
    onClick: () -> Unit,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val color = if (enabled) colors.label else colors.secondaryLabel
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(com.music.bitchord.ui.appCorner(16))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val circle = menuHue(hue)
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(circle.copy(alpha = if (pressed) 0.36f else 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint ?: circle, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * One line of an iOS-style menu: the glyph leading in a fixed column, so the
 * labels line up whether a row has one or not, then the label with an
 * optional dimmer line under it, and an optional value at the far end.
 *
 * Pressing paints a rounded fill under the row rather than a ripple, the way
 * the panel's own platform does it.
 */
@Composable
fun IosMenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    labelColor: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    val foreground = labelColor ?: colors.label
    val grouped = LocalGroupedMenu.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (grouped != null) 0.dp else 8.dp)
            .clip(com.music.bitchord.ui.appCorner(14))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 52.dp)
            .padding(
                start = if (grouped != null) 16.dp else 8.dp,
                end = if (grouped != null) 16.dp else 8.dp,
                top = 14.dp,
                bottom = 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val chip = MaterialTheme.colorScheme.primary
        // Audiomix: the icon tile takes the design's shape.
        val tileDesign = com.music.bitchord.ui.HomeDesigns.rememberActive()
        val tileShape = when (tileDesign?.icons?.rem(4)) { 1 -> androidx.compose.foundation.shape.CircleShape; 3 -> com.music.bitchord.ui.appCorner(8); 2 -> com.music.bitchord.ui.appCorner(16); else -> com.music.bitchord.ui.appCorner(11) }
        // Audiomix: a plain line icon in the label's colour — no tile behind it.
        @Suppress("UNUSED_VARIABLE") val unusedShape = tileShape
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: colors.secondaryLabel).let { it.copy(alpha = it.alpha * alpha) },
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = foreground.alpha * alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = (valueColor ?: colors.secondaryLabel).let { it.copy(alpha = it.alpha * alpha) },
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
        trailing?.invoke()
    }
}

/**
 * A menu hung off a button rather than lifted out of a list — every ⋮ and ⋯ in
 * the app opens its menu this way. The iOS panel lines its trailing edge up
 * with [anchor]'s and grows out of the corner nearest the button: for one in
 * the lower half of the screen, as the player's ⋯ is, it settles at the bottom
 * and grows from its bottom corner; for one higher up, a row's ⋮ near the top
 * of a list, it hangs down from the button's top and grows from its top
 * corner. With no anchor it takes the bottom end.
 *
 * Drawn in place, over whatever it is composed on top of — the player puts it
 * inside its own sheet, so [backdrop], the player recorded live, can be
 * blurred under the panel; over a page, [hazeState] is the page's haze and
 * does the same (see [iosMenuPanel]). Both of the app's accessibility
 * switches hold: "Reduce animation" (or the system's animator scale at zero)
 * makes the growth a short fade, and "Reduce dynamic blur" an opaque slab.
 *
 * [item] is non-null while the menu is wanted. The last one is kept so the
 * panel can play its way out after the caller has already let go of it, the
 * same arrangement [HeldContextMenu] uses.
 */
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    content: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf<Pair<T, Rect?>?>(null) }
    val requested = item?.let { it to anchor }
    if (requested != null && requested.first != last?.first) {
        SideEffect { last = requested }
    }
    val shown = requested ?: last ?: return
    val (menuItem, menuAnchor) = shown
    val open = item != null

    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            // The opening frame is the heaviest the menu has: every row
            // composed and measured, the player pausing its canvas, and the
            // still the frost blurs taken and read back. Grown from that frame,
            // the spring — which runs on the clock — jumps across it. So the
            // panel waits, unseen, for that frame and the still to be done;
            // not when it is coming back from part-way out. Only a still
            // the panel will frost with is waited for: with no glass, or the
            // blur reduced, none is taken.
            if (progress.value == 0f) {
                withFrameNanos { }
                withFrameNanos { }
                (backdrop as? SnapshotBackdrop)?.takeIf {
                    isGlassSupported() && !AppSettings.reduceDynamicBlur.value
                }?.let { still ->
                    withTimeoutOrNull(STILL_WAIT_MS) { snapshotFlow { still.hasStill }.first { it } }
                }
            }
            progress.animateTo(
                1f,
                if (reduceMotion) {
                    tween(durationMillis = 120, easing = LinearEasing)
                } else {
                    // Critically damped: it settles without overshooting.
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)
                },
            )
        } else {
            progress.animateTo(0f, tween(durationMillis = if (reduceMotion) 100 else 170, easing = FastOutSlowInEasing))
            last = null
        }
    }

    // Not a plain BackHandler: inside the player's sheet that loses to the
    // sheet's own dismiss, and back would take the player down under the menu.
    PlayerBackHandler(enabled = open, onBack = onDismiss)

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val plain by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val scrim = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val insets = WindowInsets.safeDrawing
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    // Audiomix: every menu is Prism's sheet, up from the bottom, with a grip that pulls it away.
    val sheetShape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    var pulled by remember { mutableStateOf(0f) }
    LaunchedEffect(open) { if (open) pulled = 0f }
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxSize().containSheetGestures(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = open,
                    onClick = onDismiss,
                ),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight * 0.86f)
                .graphicsLayer {
                    translationY = (1f - progress.value) * size.height + pulled
                    alpha = if (reduceMotion) progress.value.coerceIn(0f, 1f) else 1f
                }
                // Taps between rows land on the sheet, not the scrim under it.
                .pointerInput(Unit) {}
                .iosMenuPanel(translucent = false, castsShadow = false, shape = sheetShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(open) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (pulled > 90.dp.toPx()) onDismiss() else pulled = 0f },
                            onDragCancel = { pulled = 0f },
                        ) { _, by -> pulled = (pulled + by).coerceAtLeast(0f) }
                    }
                    .padding(top = 10.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)))
            }
            Column(
                Modifier
                    .windowInsetsPadding(insets.only(androidx.compose.foundation.layout.WindowInsetsSides.Bottom))
                    .padding(bottom = 16.dp),
            ) {
                content(menuItem)
            }
        }
    }
}
