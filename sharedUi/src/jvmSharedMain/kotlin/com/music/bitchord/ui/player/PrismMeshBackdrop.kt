package com.music.bitchord.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.graphics.ColorUtils
import com.music.bitchord.ui.graphics.argbPixels
import com.music.bitchord.ui.graphics.forPixelAccess
import com.music.bitchord.ui.graphics.imageBitmapOf
import com.music.bitchord.ui.graphics.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

/*
 * Audiomix: Prism's player background, ported from its own code (Prism,
 * github.com/Yigder/Prism, app/.../ui/player/Backdrop.kt, GPL-3.0-or-later):
 * the cover reduced to a 6 × 6 field of its colours (each made a little more
 * vivid, kept dark enough for white type, the rows below shifted so it never
 * reads as a mirror of the cover), smoothed into a 32 × 32 texture, drawn over
 * the whole player, blurred, drifting slowly, and deepened toward the bottom
 * under the controls. A new song's field fades in over 900 ms.
 */

/** The cover reduced to a tiny, smoothly interpolated colour field. */
@Immutable
class PrismMesh internal constructor(internal val image: ImageBitmap)

private const val GRID = 6
private const val TEX = 32
private const val VIBRANCE = 1.12f
private const val FLOOR = 0.045f

/** White over this luminance reads at about 4.5:1 or better. */
private const val CEILING = 0.18

private val PrismFallback = Color(0xFF060609)

private val meshCache = object : LinkedHashMap<String, PrismMesh>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, PrismMesh>) = size > 64
}

@Composable
fun rememberPrismMesh(url: String?): PrismMesh? {
    val context = LocalPlatformContext.current
    var mesh by remember(url) { mutableStateOf(url?.let { meshCache[it] }) }
    LaunchedEffect(url) {
        if (url == null || mesh != null) return@LaunchedEffect
        repeat(3) { attempt ->
            if (attempt > 0) kotlinx.coroutines.delay(1500)
            val request = ImageRequest.Builder(context).data(url.artworkAt(544)).size(120).forPixelAccess().build()
            val img = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toImageBitmap()
            if (img != null) {
                val built = withContext(Dispatchers.Default) { meshOf(img, url.hashCode()) }
                if (built != null) { meshCache[url] = built; mesh = built }
                return@LaunchedEffect
            }
        }
    }
    return mesh
}

private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

/** Each cell's lightness comes down until its luminance is under [CEILING], hue and saturation kept. */
private fun ceiled(hsl: FloatArray): Int {
    var c = ColorUtils.HSLToColor(hsl)
    if (ColorUtils.calculateLuminance(c) <= CEILING) return c
    var lo = 0f; var hi = hsl[2]
    repeat(12) {
        val mid = (lo + hi) / 2
        if (ColorUtils.calculateLuminance(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], mid))) > CEILING) hi = mid else lo = mid
    }
    c = ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], lo))
    return c
}

private fun meshOf(src: ImageBitmap, seed: Int): PrismMesh? {
    val w = src.width
    val h = src.height
    if (w < 1 || h < 1) return null
    val pixels = src.argbPixels()
    val cols = GRID.coerceAtMost(w)
    val rows = GRID.coerceAtMost(h)
    val n = rows * cols
    val r = LongArray(n); val g = LongArray(n); val b = LongArray(n); val cnt = IntArray(n)
    for (y in 0 until h) {
        // Flipped vertically: row 0 is the artwork's bottom edge.
        val base = ((h - 1 - y) * rows / h) * cols
        for (x in 0 until w) {
            val cell = base + x * cols / w
            val p = pixels[y * w + x]
            r[cell] += (p shr 16) and 0xFF; g[cell] += (p shr 8) and 0xFF; b[cell] += p and 0xFF
            cnt[cell]++
        }
    }
    val grid = IntArray(n) { i ->
        val c = cnt[i].coerceAtLeast(1)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb((r[i] / c).toInt(), (g[i] / c).toInt(), (b[i] / c).toInt()), hsl)
        hsl[1] = (hsl[1] * VIBRANCE).coerceAtMost(1f)
        hsl[2] = hsl[2].coerceAtLeast(FLOOR)
        ceiled(hsl)
    }
    // Shift (and maybe mirror) every row below the seam row so the backdrop never
    // reads as a reflection of the cover, while keeping each cell's neighbours.
    val rnd = Random(seed)
    val mirror = rnd.nextBoolean()
    val shift = rnd.nextInt(cols)
    val arranged = grid.copyOf()
    for (row in 1 until rows) for (x in 0 until cols) {
        val s = if (mirror) cols - 1 - x else x
        arranged[row * cols + x] = grid[row * cols + (s + shift) % cols]
    }
    val tex = IntArray(TEX * TEX)
    fun smooth(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
    fun lerp(a: Int, c: Int, t: Float): Int {
        fun ch(sh: Int) = (((a shr sh) and 0xFF) + ((((c shr sh) and 0xFF) - ((a shr sh) and 0xFF)) * t)).roundToInt().coerceIn(0, 255)
        return argb(ch(16), ch(8), ch(0))
    }
    for (ty in 0 until TEX) {
        val fy = (ty + 0.5f) / TEX * rows - 0.5f
        val y0 = floor(fy).toInt().coerceIn(0, rows - 1); val y1 = (y0 + 1).coerceAtMost(rows - 1)
        val wy = smooth(fy - y0)
        for (tx in 0 until TEX) {
            val fx = (tx + 0.5f) / TEX * cols - 0.5f
            val x0 = floor(fx).toInt().coerceIn(0, cols - 1); val x1 = (x0 + 1).coerceAtMost(cols - 1)
            val wx = smooth(fx - x0)
            tex[ty * TEX + tx] = lerp(lerp(arranged[y0 * cols + x0], arranged[y0 * cols + x1], wx), lerp(arranged[y1 * cols + x0], arranged[y1 * cols + x1], wx), wy)
        }
    }
    return PrismMesh(imageBitmapOf(tex, TEX, TEX))
}

private fun DrawScope.drawMesh(mesh: PrismMesh, alpha: Float, filter: androidx.compose.ui.graphics.ColorFilter? = null) {
    if (alpha <= 0.001f) return
    val img = mesh.image
    drawImage(
        img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero,
        IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Low,
    )
}

/** Prism's "Aura × Spectrum": the cover's colours glow, deepening under the controls so the white type reads. */
private fun DrawScope.drawDeepening(rich: Boolean = false) {
    if (rich) {
        drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.04f), 0.6f to Color.Black.copy(alpha = 0.10f), 1f to Color.Black.copy(alpha = 0.30f), startY = 0f, endY = size.height))
        return
    }
    drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.08f), 0.55f to Color.Black.copy(alpha = 0.22f), 1f to Color.Black.copy(alpha = 0.42f), startY = 0f, endY = size.height))
}

/**
 * Prism's player background: the mesh of [url]'s colours, blurred, drifting at [speed]
 * (0 still, 1 lively; Prism's own loop of 16 s at full), deepened at the bottom.
 */
@Composable
fun PrismMeshBackdrop(url: String?, modifier: Modifier = Modifier, speed: Float = 0.5f, rich: Boolean = false) {
    // Behind the lyrics the song's colours come up fuller.
    val boost = remember(rich) {
        if (!rich) null else androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.45f) })
    }
    val mesh = rememberPrismMesh(url)
    var shown by remember { mutableStateOf(mesh) }
    var incoming by remember { mutableStateOf<PrismMesh?>(null) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(mesh) {
        val next = mesh ?: return@LaunchedEffect
        incoming?.let { shown = it }
        incoming = null
        val current = shown
        if (next === current) return@LaunchedEffect
        if (current == null) { shown = next; return@LaunchedEffect }
        incoming = next
        fade.snapTo(0f)
        fade.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        shown = next
        incoming = null
    }
    // Prism's drift: one loop in 16 s ÷ speed, reaching a few percent to the sides,
    // drawn a little larger so its edges never show.
    val v = speed.coerceIn(0.1f, 1f)
    val reachX = 0.04f + 0.05f * v
    val reachY = 0.03f + 0.04f * v
    val scale = 1f + 2f * maxOf(reachX, reachY) + 0.08f
    val loopMs = (16_000 / v).roundToInt()
    var phase by remember { mutableFloatStateOf(0f) }
    if (speed > 0.01f) LaunchedEffect(loopMs) {
        var last = -1L
        while (true) androidx.compose.animation.core.withInfiniteAnimationFrameNanos { now ->
            if (last >= 0) phase = ((phase + (now - last) / 1_000_000.0 / loopMs * 2 * Math.PI) % (2 * Math.PI)).toFloat()
            last = now
        }
    }
    Canvas(
        modifier
            .fillMaxSize()
            .background(PrismFallback)
            .graphicsLayer {
                if (speed <= 0.01f) return@graphicsLayer
                val t = phase
                val s = scale + 0.04f * kotlin.math.sin(t * 2)
                scaleX = s; scaleY = s
                translationX = size.width * reachX * kotlin.math.cos(t)
                translationY = size.height * reachY * kotlin.math.sin(t)
            }
            .blur(32.dp, BlurredEdgeTreatment.Rectangle),
    ) {
        shown?.let { drawMesh(it, 1f, boost) }
        incoming?.let { drawMesh(it, fade.value, boost) }
        drawDeepening(rich)
    }
}
