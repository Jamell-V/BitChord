/*
 * Audiomix: Prism's background, copied from Prism (github.com/Yigder/Prism),
 * ui/components/Frosted.kt and ui/theme/Blur.kt, GPL-3.0-or-later.
 * The host at the foot is Audiomix's own, in place of Prism's settings.
 */
package com.music.bitchord.ui.theme

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.PrismPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random

internal const val PAGE_DARK_LEVEL = 0.32f

private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

/**
 * A soft blur done in software, so it looks the same on every Android version (the system's
 * blur needs Android 12). Meant for small pictures that are then drawn large; [passes] box blurs
 * approximate a gaussian. [radius] defaults to a twelfth of the shorter side.
 */
private fun boxBlur(src: Bitmap, passes: Int, radius: Int = (minOf(src.width, src.height) / 12).coerceAtLeast(2)): Bitmap {
    val w = src.width; val h = src.height
    if (w < 2 || h < 2) return src
    val a = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    val t = IntArray(a.size)
    fun pass(s: IntArray, d: IntArray, horizontal: Boolean) {
        val major = if (horizontal) w else h
        val minor = if (horizontal) h else w
        val win = radius * 2 + 1
        for (fixed in 0 until minor) {
            fun px(at: Int): Int { val p = at.coerceIn(0, major - 1); return if (horizontal) s[fixed * w + p] else s[p * w + fixed] }
            var rr = 0; var gg = 0; var bb = 0
            for (o in -radius..radius) { val c = px(o); rr += c shr 16 and 0xFF; gg += c shr 8 and 0xFF; bb += c and 0xFF }
            for (m in 0 until major) {
                d[if (horizontal) fixed * w + m else m * w + fixed] = argb(rr / win, gg / win, bb / win)
                val out = px(m - radius); val inn = px(m + radius + 1)
                rr += (inn shr 16 and 0xFF) - (out shr 16 and 0xFF)
                gg += (inn shr 8 and 0xFF) - (out shr 8 and 0xFF)
                bb += (inn and 0xFF) - (out and 0xFF)
            }
        }
    }
    repeat(passes) { pass(a, t, true); pass(t, a, false) }
    return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Colors taken from a picture, for the pages that dress themselves in their artwork (artist,
 * album and playlist pages, like Apple Music's).
 */
@Immutable
data class ArtPalette(
    /** The liveliest color: buttons and links. */
    val vibrant: Color,
    /** What the picture is mostly made of. */
    val dominant: Color,
) {
    private fun hsl(c: Color) = FloatArray(3).also { ColorUtils.colorToHSL(c.toArgb(), it) }
    private fun Color.withLightness(l: Float, satScale: Float = 1f): Color {
        val h = hsl(this); h[1] = (h[1] * satScale).coerceIn(0f, 1f); h[2] = l
        return Color(ColorUtils.HSLToColor(h))
    }

    /**
     * The picture's accent for its page (Appearance → Color → "Picture's color"), as deep and lively as Prism's own
     * accent: its liveliest color (else its main one) at a firm saturation and the lightness Prism's accents use. Null
     * when the picture has no color to give (a black-and-white cover): the page then keeps the listener's accent,
     * rather than a grey one that read as a faded version of it.
     */
    fun accent(dark: Boolean): Color? {
        val base = when {
            hsl(vibrant)[1] >= MIN_ACCENT_SATURATION -> vibrant
            hsl(dominant)[1] >= MIN_ACCENT_SATURATION -> dominant
            else -> return null
        }
        val h = hsl(base)
        h[1] = h[1].coerceIn(0.62f, 0.95f)
        h[2] = if (dark) 0.66f else 0.42f
        return Color(ColorUtils.HSLToColor(h))
    }

    companion object {
        /** Below this a picture's colors are greys (or nearly): no accent is taken from it. */
        const val MIN_ACCENT_SATURATION = 0.25f
    }

    /** The same palette in greys (White light). */
    fun grey(): ArtPalette {
        fun g(c: Color) = Color(ColorUtils.HSLToColor(hsl(c).also { it[1] = 0f }))
        return ArtPalette(g(vibrant), g(dominant))
    }

    /** The page color far below the picture, where the frost settles. */
    fun settle(dark: Boolean): Color = dominant.withLightness(if (dark) 0.09f else 0.93f, if (dark) 0.85f else 0.6f)

    /**
     * The colors the page settles into below its picture (#47), as on Apple Music: the picture's main color, a little
     * deeper toward the bottom, rather than a near-black (or white).
     */
    fun field(dark: Boolean): List<Color> {
        // A little richer since 1.7.2 (Reddit: "black, not colorful like before"); still deep enough for white text.
        return if (dark) listOf(dominant.withLightness(0.25f, 1.1f), dominant.withLightness(0.19f, 1.05f), dominant.withLightness(0.14f, 1f))
        else listOf(dominant.withLightness(0.84f, 0.85f), dominant.withLightness(0.89f, 0.75f), dominant.withLightness(0.93f, 0.65f))
    }
}

private val paletteCache = object : LinkedHashMap<String, ArtPalette>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, ArtPalette>) = size > 48
}

/** A small, heavily blurred copy of a picture (blurred in software, so it works on every Android version). */
@Immutable
class FrostImage(val image: ImageBitmap)

private val frostCache = object : LinkedHashMap<String, FrostImage>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, FrostImage>) = size > 12
}

private suspend fun decodeSmall(context: android.content.Context, url: String, px: Int): Bitmap? {
    val req = ImageRequest.Builder(context).data(url.artworkAt(544)).size(px).allowHardware(false).build()
    return (SingletonImageLoader.get(context).execute(req) as? SuccessResult)?.image?.toBitmap()
}

@Composable
fun rememberArtPalette(url: String?): ArtPalette? {
    val context = LocalContext.current
    // The state outlives a change of [url] (produceState isn't reset by its keys), so each picture is looked up
    // afresh: checking `value != null` here kept the previous song's colors on Home (issue #3). The old colors
    // stay up until the new ones are ready, so nothing flashes.
    val palette by produceState(url?.let { synchronized(paletteCache) { paletteCache[it] } }, url) {
        val u = url ?: run { value = null; return@produceState }
        synchronized(paletteCache) { paletteCache[u] }?.let { value = it; return@produceState }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bmp = decodeSmall(context, u, 160) ?: return@runCatching null
                val p = Palette.from(bmp).maximumColorCount(16).generate()
                val dominant = (p.dominantSwatch ?: p.mutedSwatch ?: p.vibrantSwatch)?.rgb?.let { Color(it) } ?: return@runCatching null
                val vibrant = (p.vibrantSwatch ?: p.lightVibrantSwatch ?: p.darkVibrantSwatch)?.rgb?.let { Color(it) } ?: dominant
                ArtPalette(vibrant, dominant).also { synchronized(paletteCache) { paletteCache[u] = it } }
            }.getOrNull()
        }
    }
    return palette
}

@Composable
fun rememberFrost(url: String?): FrostImage? {
    val context = LocalContext.current
    // As [rememberArtPalette]: looked up for every new picture, the old frost held until the new one is ready.
    val frost by produceState(url?.let { synchronized(frostCache) { frostCache[it] } }, url) {
        val u = url ?: return@produceState
        synchronized(frostCache) { frostCache[u] }?.let { value = it; return@produceState }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bmp = decodeSmall(context, u, 96) ?: return@runCatching null
                FrostImage(boxBlur(bmp, 3, (minOf(bmp.width, bmp.height) / 7).coerceAtLeast(3)).asImageBitmap())
                    .also { synchronized(frostCache) { frostCache[u] = it } }
            }.getOrNull()
        }
    }
    return frost
}

/** A fine grain over the frost, so large blurred areas read as frosted glass rather than flat color. */
private val grain: ImageBitmap by lazy {
    val n = 96
    val rnd = Random(7)
    val px = IntArray(n * n) { if (rnd.nextBoolean()) 0x22FFFFFF else 0x22000000 }
    Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private val saturate = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.35f) })
/** White light: the frost in greys, so color stays in the pictures themselves. */
private val greyscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * The Ambient frost's tone: the cover's colors kept, its brightness held to a deep tint on dark pages and a pale one on
 * light pages, so the page's text (and its secondary text, on panes too) reads at 4.5:1 or better whatever the cover:
 * a white or yellow cover no longer lights a dark page up behind white text, nor a black one a light page behind dark
 * text (AmbientContrastTest). [saturation] 0 is White light's greys.
 */
private fun ambientTone(dark: Boolean, saturation: Float, darkLevel: Float = 0.22f): ColorFilter {
    val k = if (dark) darkLevel else 0.17f
    val off = if (dark) 0f else (1f - k) * 255f
    val tone = ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, off, 0f, k, 0f, 0f, off, 0f, 0f, k, 0f, off, 0f, 0f, 0f, 1f, 0f))
    // Applied after the saturation (the tone's matrix times it).
    tone.timesAssign(ColorMatrix().apply { setToSaturation(saturation) })
    return ColorFilter.colorMatrix(tone)
}
private val ambientDark = ambientTone(dark = true, saturation = 1.35f)
private val ambientLight = ambientTone(dark = false, saturation = 1.35f)
private val ambientDarkGrey = ambientTone(dark = true, saturation = 0f)
private val ambientLightGrey = ambientTone(dark = false, saturation = 0f)
/**
 * Below an album, playlist or artist picture on a dark page: more of the picture's color than the app's own pages keep
 * (Reddit 1.7: "the playlist and album pages are black, not colorful like before"). Their text sits on the color
 * itself, with the wash below on top, and stays readable (AmbientContrastTest).
 */
private val pageDark = ambientTone(dark = true, saturation = 1.35f, darkLevel = PAGE_DARK_LEVEL)
private val pageDarkGrey = ambientTone(dark = true, saturation = 0f, darkLevel = PAGE_DARK_LEVEL)

/** [block] drawn into a new picture of [size] (software, so it can be made off the main thread). */
internal fun bakeFrost(size: IntSize, density: androidx.compose.ui.unit.Density, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit): ImageBitmap {
    val bmp = ImageBitmap(size.width, size.height)
    androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
        density, androidx.compose.ui.unit.LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp),
        androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat()), block,
    )
    return bmp
}

/**
 * [FrostedBackdrop]'s drawing (without its grain), apart so it can be drawn in tests. The hero's blurred picture, its
 * foot running on down the page, and the picture's colors ([ArtPalette.field]) settling in below that.
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFrostedBackdrop(
    img: ImageBitmap?, shown: Float, palette: ArtPalette?, bg: Color, heroPx: Float, heroScroll: Float, parallax: Float, dark: Boolean, pureBlack: Boolean,
    bleed: Boolean,
    mono: Boolean = false,
    /** The Ambient background behind the app's own pages (no hero photo above it). */
    ambient: Boolean = false,
    /** The Ambient frost in the page tint's color (a page tint); then it settles into the (tinted) page color. */
    tintTone: ColorFilter? = null,
) {
    if (dark && pureBlack) { drawRect(Color.Black); return }
        // Below the picture, where a page's text sits, the frost is always held to the theme's tone (as the whole Ambient
        // background is); under the picture itself (which dissolves into it) it keeps the picture's full color.
        val toned = tintTone ?: if (dark) {
            if (ambient) (if (mono) ambientDarkGrey else ambientDark) else (if (mono) pageDarkGrey else pageDark)
        } else (if (mono) ambientLightGrey else ambientLight)
        val filter = if (ambient) toned else if (mono) greyscale else saturate
        @Suppress("NAME_SHADOWING") val palette = if (mono) palette?.grey() else palette
        val w = size.width
        val scroll = heroScroll.coerceIn(0f, heroPx)
        val heroBottom = heroPx - scroll
        val imgTop = -scroll * (1f - parallax)
        // Pure black keeps its deep settle; otherwise the picture's own colors carry the page (#47).
        val field = if (palette == null || pureBlack || !bleed) null else palette.field(dark)
        val settle = field?.last() ?: palette?.settle(dark) ?: bg
        drawRect(settle)
        if (img != null && shown > 0f) {
            // Centre-cropped to the hero's shape, as the photo above it is.
            val boxAspect = w / heroPx
            val imgAspect = img.width.toFloat() / img.height
            val (sw, sh) = if (imgAspect > boxAspect) (img.height * boxAspect) to img.height.toFloat() else img.width.toFloat() to (img.width / boxAspect)
            val sx = ((img.width - sw) / 2).roundToInt()
            val sy = ((img.height - sh) / 2).roundToInt()
            val srcSize = IntSize(sw.roundToInt().coerceAtLeast(1), sh.roundToInt().coerceAtLeast(1))
            if (heroBottom > 0f) clipRect(bottom = heroBottom) {
                drawImage(img, IntOffset(sx, sy), srcSize, IntOffset(0, imgTop.roundToInt()), IntSize(w.roundToInt(), heroPx.roundToInt()), alpha = shown, colorFilter = filter, filterQuality = FilterQuality.Low)
                // The toned frost below the picture comes in gradually over the picture's lower part (where the picture
                // itself fades out), so there's no line where it ends: drawn into its own layer, faded in by a gradient.
                if (!ambient) {
                    val band = heroPx * 0.45f
                    // On whole pixels, so the layer's edge doesn't show as a line.
                    val bandTop = kotlin.math.floor(heroBottom - band).coerceAtLeast(0f)
                    val area = androidx.compose.ui.geometry.Rect(0f, bandTop, kotlin.math.ceil(w), kotlin.math.ceil(heroBottom))
                    drawContext.canvas.saveLayer(area, androidx.compose.ui.graphics.Paint())
                    drawImage(
                        img, IntOffset(sx, sy), srcSize, IntOffset(0, imgTop.roundToInt()), IntSize(w.roundToInt(), heroPx.roundToInt()),
                        alpha = shown, colorFilter = toned, filterQuality = FilterQuality.Low,
                    )
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = bandTop, endY = area.bottom),
                        topLeft = Offset(0f, area.top), size = androidx.compose.ui.geometry.Size(w, area.height), blendMode = BlendMode.DstIn,
                    )
                    drawContext.canvas.restore()
                }
            }
            val from = heroBottom.coerceAtLeast(0f)
            val below = (size.height - from).roundToInt()
            if (field != null) {
                // The picture carries on below itself, mirrored (#47): its foot meets its own reflection, so its colors
                // flow on down the page where they are in the picture, rather than as streaks or a flat color…
                if (below > 0) clipRect(top = from) {
                    scale(1f, -1f, pivot = Offset(0f, from)) {
                        drawImage(img, IntOffset(sx, sy), srcSize, IntOffset(0, imgTop.roundToInt()), IntSize(w.roundToInt(), heroPx.roundToInt()), alpha = shown, colorFilter = toned, filterQuality = FilterQuality.Low)
                    }
                }
                // …then settle into the picture's main color by the reflection's end, a little deeper toward the bottom.
                val mirrorEnd = (2 * from - imgTop).coerceAtLeast(from + 1f)
                drawRect(
                    Brush.verticalGradient(
                        0f to field[0].copy(alpha = 0f), 0.5f to field[0].copy(alpha = 0.55f), 1f to field[1],
                        startY = from, endY = mirrorEnd,
                    ),
                    topLeft = Offset(0f, from), size = androidx.compose.ui.geometry.Size(w, mirrorEnd - from),
                )
                if (mirrorEnd < size.height) drawRect(
                    Brush.verticalGradient(0f to field[1], 1f to field[2], startY = mirrorEnd, endY = size.height),
                    topLeft = Offset(0f, mirrorEnd),
                )
            } else {
                // The row of the picture at the hero's foot, drawn tall: its colors run on down the page.
                val frac = ((heroBottom - imgTop) / heroPx).coerceIn(0f, 1f)
                val row = (sy + frac * srcSize.height).roundToInt().coerceIn(sy, sy + srcSize.height - 1)
                if (below > 0) drawImage(
                    img, IntOffset(sx, (row - 1).coerceAtLeast(0)), IntSize(srcSize.width, 1),
                    IntOffset(0, from.roundToInt()), IntSize(w.roundToInt(), below),
                    alpha = shown, colorFilter = toned, filterQuality = FilterQuality.Low,
                )
                // …and settle into the page's tint further down.
                drawRect(
                    Brush.verticalGradient(0f to settle.copy(alpha = 0f), 1f to settle, startY = from, endY = from + size.height * 0.9f),
                    topLeft = Offset(0f, from),
                )
            }
        }
        // Keeps text readable: darker (or lighter) toward the bottom of the screen. Lighter-handed over the picture's
        // colors, which are kept dark (or light) enough to read on already.
        val wash = if (dark) Color.Black else Color.White
        val k = if (dark && pureBlack) 1.25f else 1f
        val (a0, a1, a2) = when {
            field == null -> if (dark) Triple(0.12f, 0.30f, 0.55f) else Triple(0.30f, 0.52f, 0.70f)
            dark -> Triple(0.10f, 0.22f, 0.32f)
            else -> Triple(0.24f, 0.40f, 0.52f)
        }
        drawRect(Brush.verticalGradient(0f to wash.copy(alpha = a0 * k), 0.45f to wash.copy(alpha = (a1 * k).coerceAtMost(0.9f)), 1f to wash.copy(alpha = (a2 * k).coerceAtMost(0.92f))))
}

/**
 * The frost behind every page, made from the cover of what is playing (or played last): drawn
 * once into a picture the size of the screen, which each page then shows as its floor.
 */
@Composable
fun PrismFrostHost(url: String?, width: Int, height: Int, dark: Boolean, bg: Color) {
    val frost = rememberFrost(url)
    val palette = rememberArtPalette(url)
    val density = LocalDensity.current
    LaunchedEffect(frost, palette, width, height, dark, bg) {
        if (width <= 0 || height <= 0) return@LaunchedEffect
        PrismPage.picture = withContext(Dispatchers.Default) {
            runCatching {
                bakeFrost(IntSize(width, height), density) {
                    drawFrostedBackdrop(
                        frost?.image, if (frost != null) 1f else 0f, palette, bg, 360.dp.toPx(), 0f, 0f, dark,
                        pureBlack = false, bleed = false, mono = false, ambient = true,
                    )
                    drawRect(ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated)), alpha = if (dark) 0.5f else 0.35f)
                }
            }.getOrNull()
        }
    }
}
