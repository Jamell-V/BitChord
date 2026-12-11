package com.music.bitchord.ui.player

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSupported
import androidx.compose.ui.graphics.layer.drawLayer

/**
 * Whether the player's glyphs and secondary text are blended into the backdrop
 * rather than laid over it. Off wherever it isn't provided, and while a music
 * video fills the landscape player: the video is free to go bright under the controls.
 */
internal val LocalPlayerChrome = compositionLocalOf { false }

/**
 * Whether the boosted chrome (the bottom row, the bars, the timestamps) is
 * dodged a touch less: over the mesh backdrops, which are already lit with
 * the cover's own colours, the full boost read as too bright. The blurred
 * cover and a Spotify Canvas, darker under the controls, keep it whole.
 */
internal val LocalChromeSoftened = compositionLocalOf { false }

/**
 * How strong a control's "full" white is while the blend is on. Solid white comes
 * out of [additiveChrome] as solid white, with none of the backdrop in it.
 */
internal const val CHROME_FULL_ALPHA = 0.73f

/** How far below its plain strength blended content is drawn, so more of the backdrop comes through. */
private const val CHROME_ALPHA_DROP = 0.15f

/** White at [alpha], or that less [CHROME_ALPHA_DROP] while the blend is on. */
@Composable
@ReadOnlyComposable
internal fun chromeWhite(alpha: Float): Color =
    PlayerInk.color.copy(alpha = if (LocalPlayerChrome.current) alpha - CHROME_ALPHA_DROP else alpha)

/**
 * What [vibrantChrome] content is drawn in: a neutral ink, so the hue is all the backdrop's.
 * Its grey sets the dodge's gain, 1 / (1 - grey): 0x99 is about 2.5x. At 0xB4 (3.4x) an
 * already bright or saturated patch of artwork clipped to a flat, loud colour.
 */
internal val VibrantChromeInk = Color(0xFF999999).copy(alpha = 1f - CHROME_ALPHA_DROP)

/**
 * Dodge multiplies, and nothing times black is still black. Laid under the dodge
 * so a glyph on a pure black backdrop is lifted with it rather than vanishing.
 */
private const val VIBRANT_CHROME_FLOOR = 0.12f

/**
 * Adds the content onto the backdrop, so the artwork's colour comes through the
 * glyph as a tinted white instead of the glyph covering it.
 *
 * The blend only reaches what is drawn in the same layer, so this goes outside
 * anything that fades or masks its content in a layer of its own. Solid white
 * stays solid white under it: the effect is in content drawn below full strength.
 */
fun Modifier.additiveChrome(enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        drawWithCache {
            val layer = obtainGraphicsLayer().apply { blendMode = BlendMode.Plus }
            onDrawWithContent {
                layer.record { this@onDrawWithContent.drawContent() }
                drawLayer(layer)
            }
        }
    }

/**
 * Colour-dodges content drawn in [VibrantChromeInk], about 2.5x the backdrop, so
 * the artwork's colour comes back brighter and more saturated rather than paler.
 * Where the platform has no dodge the ink is added instead, as [additiveChrome].
 */
internal fun Modifier.vibrantChrome(enabled: Boolean): Modifier =
    if (!enabled || !BlendMode.ColorDodge.isSupported()) {
        additiveChrome(enabled)
    } else {
        drawWithCache {
            val floor = obtainGraphicsLayer().apply {
                blendMode = BlendMode.Plus
                alpha = VIBRANT_CHROME_FLOOR
            }
            val dodge = obtainGraphicsLayer().apply { blendMode = BlendMode.ColorDodge }
            onDrawWithContent {
                floor.record { this@onDrawWithContent.drawContent() }
                dodge.record { this@onDrawWithContent.drawContent() }
                drawLayer(floor)
                drawLayer(dodge)
            }
        }
    }

/**
 * Audiomix: the colour the player's text and glyphs are drawn in. White over the usual
 * artwork backdrops; a player design on a light palette sets its own dark ink, so the
 * soft cream and peach players read the way they were drawn. Set by [DesignPlayerWash].
 */
object PlayerInk {
    var color by mutableStateOf(Color.White)
    /** True with a dark ink on a light player, where the glow blends are turned off. */
    val dark: Boolean get() = color.luminance() < 0.5f
}

/** Audiomix: hides the little bar at the top of the player unless Settings asks for it; dragging still works. */
@Composable
internal fun Modifier.playerHandleShown(): Modifier {
    val shown by com.music.bitchord.ui.Customize.playerHandle.collectAsState()
    return if (shown == 1) this else graphicsLayer { alpha = 0f }
}

/** Audiomix: the glow behind the line being sung, in the song's own colour (null: the ink's). Set by [DesignPlayerWash]. */
object LyricGlow {
    var color by mutableStateOf<Color?>(null)
}
