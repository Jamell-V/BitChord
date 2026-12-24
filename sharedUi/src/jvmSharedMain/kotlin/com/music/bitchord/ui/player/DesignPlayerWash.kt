package com.music.bitchord.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.drawGrainMovingIn
import com.music.bitchord.ui.GRAIN_ON_DARK
import com.music.bitchord.ui.GRAIN_ON_LIGHT
import com.music.bitchord.ui.grainBrush
import com.music.bitchord.ui.PlayerDesign
import com.music.bitchord.ui.PlayerDesigns
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Audiomix: the player's backdrop — a soft, rich tone taken from the song cover, the album
 * cover or the artist's photo (Settings picks which), or the player design's own fade, with
 * pools of light drifting slowly behind everything.
 *
 * It also sets [PlayerInk]: dark ink on a light design so the player reads as drawn,
 * white while lyrics or the queue are open, which keep their own white text.
 */
@Composable
internal fun DesignPlayerWash(song: Song, imageUrl: String?, dim: Boolean, modifier: Modifier = Modifier) {
    // Audiomix: on the default look the player wears Prism's own background, its blurred,
    // drifting field of the cover's colours (see [PrismMeshBackdrop]), with white type.
    val look by Customize.appLook.collectAsStateWithLifecycle()
    if (look == 4) {
        SideEffect { PlayerInk.color = Color.White; LyricGlow.color = null }
        PrismMeshBackdrop(imageUrl ?: song.thumbnailUrl, modifier, speed = if (dim) 0f else 0.5f)
        return
    }
    val d = PlayerDesigns.rememberActive()
    val softBg by Customize.playerSoftBg.collectAsStateWithLifecycle()
    // A Player theme picked in Settings shows as itself: Default, Legacy or Simple.
    val themeChosen by Customize.playerThemeChosen.collectAsStateWithLifecycle()
    if ((d == null && softBg == 0) || themeChosen == 1) {
        SideEffect { PlayerInk.color = Color.White; LyricGlow.color = null }
        return
    }
    val source by Customize.playerFadeSource.collectAsStateWithLifecycle()
    val softness by Customize.playerSoftness.collectAsStateWithLifecycle()
    val moving by Customize.playerMoving.collectAsStateWithLifecycle()
    val art = rememberArtworkColors(rememberBackdropArt(song, imageUrl, source))
    val soft = (softness / 100f).coerceIn(0f, 1f)
    val colourStrength by Customize.hdStrength.collectAsStateWithLifecycle()
    val strength = colourStrength.coerceIn(0, 100) / 100f
    val light = d != null && !d.colours.dark && !dim
    val fromArt = d == null || source != 1

    // The cover's most telling colour, then the same hue at a soft, even strength.
    val seed = art.colors.take(4).maxByOrNull { hsl(it).let { v -> v[1] * (1f - abs(v[2] - 0.5f)) } } ?: Color(0xFFE8A27C)
    val (hue, rawSat, _) = hsl(seed)
    val sat = min(rawSat, if (light) 0.66f else 0.46f) * (1f - soft * 0.35f) * (0.3f + 0.7f * strength)
    val level = if (light) 0.78f + soft * 0.06f else 0.24f + soft * 0.05f
    fun tone(shift: Float, l: Float, s: Float = sat) = Color.hsl((hue + shift + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))

    // The design's own colours, quietened, for "Design colours".
    val p = d?.colours
    fun calm(c: Color): Color {
        var out = lerp(c, p?.page ?: c, soft * 0.45f)
        if (dim && p != null && !p.dark) out = lerp(out, Color(0xFF2A2420), 0.55f)
        return out
    }
    val page = p?.let { if (dim && !it.dark) lerp(it.page, Color(0xFF2A2420), 0.78f) else it.page } ?: Color.Black
    val cover = p?.covers?.get((d.coverColours) % p.covers.size)

    val spec = tween<Color>(1400)
    val base by animateColorAsState(if (fromArt) tone(0f, level) else page, spec, label = "pwBase")
    val high by animateColorAsState(if (fromArt) tone(-12f, level + 0.09f) else calm(cover?.first ?: base), spec, label = "pwHigh")
    val warm by animateColorAsState(if (fromArt) tone(22f, level + 0.03f) else calm(cover?.second ?: base), spec, label = "pwWarm")
    val deep by animateColorAsState(if (fromArt) tone(8f, level - 0.09f) else calm(p?.glow1 ?: base), spec, label = "pwDeep")
    val ac by animateColorAsState(calm(p?.accent ?: warm), spec, label = "pwAc")

    val ink = if (light) (if (fromArt) tone(0f, 0.17f, 0.35f) else p!!.fg) else Color.White
    // The sung line glows in a warm, light version of the cover's colour.
    val glowTone = tone(18f, if (light) 0.78f else 0.72f, (sat * 1.6f).coerceAtMost(0.75f))
    SideEffect { PlayerInk.color = ink; LyricGlow.color = glowTone }

    // Read inside the drawing only, so the drift redraws without recomposing.
    val drift = rememberInfiniteTransition(label = "pwMove")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart), label = "pwT")
    val screenGrain by Customize.screenGrain.collectAsStateWithLifecycle()
    val grain = remember(light) { grainBrush(if (light) GRAIN_ON_LIGHT else GRAIN_ON_DARK) }
    // Audiomix: the grain drifting like sand on the wind, unless switched off in Settings.
    val grainMotion by Customize.grainMotion.collectAsStateWithLifecycle()
    val sand = rememberInfiniteTransition(label = "pwSand")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart), label = "pwSandT")
    Canvas(modifier) {
        val t = if (moving != 0) drift.value else 0.12f
        if (fromArt) {
            drawRect(Brush.verticalGradient(0f to high, 0.52f to base, 1f to deep))
        } else {
            drawFade(d!!, base, high, warm, deep, ac, t)
        }
        // Soft light wandering slowly behind everything.
        val a = 2f * PI.toFloat() * t
        val w = size.width
        val h = size.height
        glow(high, 0.60f, w * (0.30f + 0.28f * cos(a)), h * (0.22f + 0.10f * sin(a)), w * 0.95f)
        glow(warm, 0.52f, w * (0.70f + 0.26f * cos(a + 2.2f)), h * (0.55f + 0.14f * sin(a + 2.2f)), w * 0.90f)
        glow(deep, 0.42f, w * (0.40f + 0.32f * cos(4.2f - a)), h * (0.84f + 0.08f * sin(4.2f - a)), w * 0.85f)
        // A slate patch low in one corner, as in a soft photograph, then the grain over it all.
        glow(lerp(deep, Color(0xFF6F7886), 0.5f), if (light) 0.55f else 0.35f, w * 1.02f, h * 0.98f, w * 1.1f)
        // With a grain chosen for every page, that one is the player's too.
        // The zone where a full-screen cover fades away: from a little above the cover's
        // lower part to just past its bottom edge. Only there does the grain drift.
        val bandTop = w * 0.55f
        val bandBottom = (w * 1.12f).coerceAtMost(h)
        val g = if (light) GRAIN_ON_LIGHT else GRAIN_ON_DARK
        if (screenGrain == 0) {
            if (grainMotion == 1) drawGrainMovingIn(g, 2, sand.value, bandTop, bandBottom)
            else drawRect(grain)
        } else if (grainMotion == 1) {
            // The page grain is drawn over everything already; add the drift in the band only.
            drawGrainMovingIn(g * 0.8f, 2, sand.value, bandTop, bandBottom, still = false)
        }
    }
}

/** Hue (0..360), saturation and lightness (0..1). */
private fun hsl(c: Color): FloatArray {
    val mx = maxOf(c.red, c.green, c.blue)
    val mn = minOf(c.red, c.green, c.blue)
    val l = (mx + mn) / 2f
    val delta = mx - mn
    if (delta < 0.0001f) return floatArrayOf(0f, 0f, l)
    val s = delta / (1f - abs(2f * l - 1f))
    val h = when (mx) {
        c.red -> 60f * (((c.green - c.blue) / delta) % 6f)
        c.green -> 60f * ((c.blue - c.red) / delta + 2f)
        else -> 60f * ((c.red - c.green) / delta + 4f)
    }
    return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l)
}

private operator fun FloatArray.component1() = this[0]
private operator fun FloatArray.component2() = this[1]
private operator fun FloatArray.component3() = this[2]

private val albumArtCache = HashMap<String, String>()
private val artistArtCache = HashMap<String, String>()

/** The picture the background takes its colours from: 3 the album cover, 4 the artist, otherwise the song's cover. */
@Composable
private fun rememberBackdropArt(song: Song, songArt: String?, source: Int): String? {
    val id = when (source) {
        3 -> song.albumId
        4 -> song.artistId ?: song.artists.firstOrNull()?.browseId
        else -> null
    }
    val cache = if (source == 4) artistArtCache else albumArtCache
    var found by remember(id, source) { mutableStateOf(id?.let { cache[it] }) }
    LaunchedEffect(id, source) {
        if (id == null || found != null) return@LaunchedEffect
        val url = if (source == 4) {
            YtMusicRepository.artistLanding(id).getOrNull()?.thumbnailUrl
        } else {
            YtMusicRepository.browseSongs(id).getOrNull()?.header?.thumbnailUrl
        }
        if (url != null) {
            cache[id] = url
            found = url
        }
    }
    // Until it is found, or when the song names no album or artist, the song's own cover.
    return found ?: songArt
}

private fun DrawScope.glow(c: Color, alpha: Float, cx: Float, cy: Float, r: Float) {
    val center = Offset(cx, cy)
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)), center, r), r, center)
}

private fun DrawScope.drawFade(d: PlayerDesign, page: Color, c1: Color, c2: Color, g1: Color, ac: Color, t: Float) {
    val w = size.width
    val h = size.height
    val a = 2f * PI.toFloat() * t
    // A small drift for the moving setting.
    fun dx(k: Int) = w * 0.06f * cos(a + k * 1.7f)
    fun dy(k: Int) = h * 0.04f * sin(a * (if (k % 2 == 0) 1f else -1f) + k)
    drawRect(page)
    when (d.fade) {
        0 -> drawRect(Brush.verticalGradient(0f to lerp(c2, page, 0.35f), 0.6f to lerp(c2, page, 0.55f), 1f to lerp(c1, page, 0.5f)))
        1 -> {
            drawRect(lerp(c1, page, 0.4f))
            glow(c1, 0.9f, w * 0.25f + dx(0), h * 0.25f + dy(0), w * 0.9f)
            glow(c2, 0.85f, w * 0.8f + dx(1), h * 0.6f + dy(1), w * 0.95f)
            glow(g1, 0.6f, w * 0.3f + dx(2), h * 0.9f + dy(2), w * 0.8f)
        }
        2 -> {
            glow(c1, 0.55f, w * 0.15f + dx(0), h * 0.2f + dy(0), w * 0.75f)
            glow(g1, 0.9f, w * 0.9f + dx(1), h * 0.35f + dy(1), w * 0.7f)
            glow(c2, 0.45f, w * 0.3f + dx(2), h * 0.85f + dy(2), w * 0.85f)
            glow(ac, 0.35f, w * 0.85f + dx(3), h * 0.9f + dy(3), w * 0.6f)
        }
        3 -> drawRect(Brush.verticalGradient(0f to lerp(c1, page, 0.25f), 0.45f to lerp(c1, page, 0.55f), 1f to page))
        4 -> glow(c1, 0.75f, w * 0.5f + dx(0), h * 0.3f + dy(0), w * 0.95f)
        5 -> drawRect(Brush.verticalGradient(0f to g1, 0.5f to page, 1f to lerp(g1, c2, 0.3f)))
        6 -> {
            glow(c1, 0.6f, w * 0.2f + dx(0), h * 0.3f + dy(0), w * 0.8f)
            glow(ac, 0.35f, w * 0.75f + dx(1), h * 0.55f + dy(1), w * 0.7f)
            glow(c2, 0.45f, w * 0.35f + dx(2), h * 0.85f + dy(2), w * 0.8f)
        }
        7 -> {
            var y = 0f
            val line = Color.Black.copy(alpha = 0.025f)
            while (y < h) { drawRect(line, Offset(0f, y), Size(w, 1f)); y += 4f * density }
        }
        8 -> drawRect(Brush.verticalGradient(0f to g1, 0.48f to page, 1f to lerp(ac, page, 0.72f)))
        9 -> {
            glow(c1, 0.7f, w * 0.5f + dx(0), h * 0.92f + dy(0), w * 0.9f)
            glow(g1, 0.8f, w * 0.15f + dx(1), h * 0.1f + dy(1), w * 0.7f)
        }
        10 -> Unit
        11 -> drawRoundRect(
            Brush.verticalGradient(listOf(lerp(c1, page, 0.15f), lerp(c1, page, 0.45f)), 0f, h * 0.58f),
            Offset(0f, -60f), Size(w, h * 0.58f + 60f), CornerRadius(36f * density),
        )
        12 -> {
            glow(c1, 0.8f, w * 0.95f + dx(0), h * 0.12f + dy(0), w * 0.8f)
            glow(ac, 0.35f, w * 0.05f + dx(1), h * 0.92f + dy(1), w * 0.7f)
        }
    }
}
