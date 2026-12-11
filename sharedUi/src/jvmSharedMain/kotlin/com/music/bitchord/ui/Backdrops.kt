package com.music.bitchord.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Audiomix: the 200 quiet backgrounds — twenty muted colour sets, each laid out ten ways.
 * Every one is the same family of picture: a few big soft patches of colour melting into
 * each other under a fine film grain. Picture No. N is background No. N.
 */
data class Backdrop(
    val no: Int, val tone: String, val style: Int, val page: Color,
    val a: Color, val b: Color, val c: Color, val dark: Boolean,
) {
    val name: String get() = "$tone · ${Backdrops.STYLES[style]}"
    val fg: Color get() = if (dark) Color(0xFFEDEDEF) else Color(0xFF1F1F22)
    val mute: Color get() = if (dark) Color(0xFFB4B4BA) else Color(0xFF3E3E44)
    val card: Color get() = lerp(page, Color.White, if (dark) 0.07f else 0.55f)
    val lite: Color get() = lerp(page, Color.White, if (dark) 0.10f else 0.70f)
    val shade: Color get() = lerp(page, Color.Black, if (dark) 0.45f else 0.09f)
}

object Backdrops {
    val STYLES = listOf("Dawn", "Edges", "Pools", "Sunrise", "Drift", "Halo", "Tide", "Mist", "Dusk", "Ember")

    private class Set(val name: String, val page: Long, val a: Long, val b: Long, val c: Long, val dark: Boolean = false)

    private val SETS = listOf(
        Set("Morning sky", 0xFFD3D6D8, 0xFFB4DCE9, 0xFFFADCBC, 0xFF807F94),
        Set("Silver mist", 0xFFA2A5A8, 0xFFA9B6C1, 0xFFB6B6B8, 0xFF66676A),
        Set("Sand and slate", 0xFFBDB5AC, 0xFFCDC3B7, 0xFFC6BBB1, 0xFF677B87),
        Set("Porcelain", 0xFFE9E7E4, 0xFFF6F4F0, 0xFFE9DDD2, 0xFFB9B9BE),
        Set("Fog", 0xFFD9DBDD, 0xFFEEF0F2, 0xFFCFD3D6, 0xFF9DA2A8),
        Set("Peach haze", 0xFFE3D6CE, 0xFFF6E0CC, 0xFFEBCABB, 0xFFA79CA6),
        Set("Greige", 0xFFD3CCC2, 0xFFE6E0D6, 0xFFD9CBBB, 0xFF98908A),
        Set("Linen", 0xFFE7E1D7, 0xFFF3EFE7, 0xFFE8D8C4, 0xFFACA49B),
        Set("Blush grey", 0xFFD8CDCD, 0xFFEBDFDE, 0xFFE6CBC4, 0xFF938A95),
        Set("Sage", 0xFFC9D0C8, 0xFFDDE5DA, 0xFFE3DCC8, 0xFF7E8C85),
        Set("Mist blue", 0xFFC6CFD8, 0xFFDCE7EF, 0xFFDDD6D6, 0xFF7C8A9B),
        Set("Lilac", 0xFFD1CCD8, 0xFFE3E0EE, 0xFFEBD6D3, 0xFF8A849A),
        Set("Pearl", 0xFFD7D8DA, 0xFFE8EEF0, 0xFFEDE3DA, 0xFFA1A3AC),
        Set("Steel", 0xFFAEB5BC, 0xFFC7D2DA, 0xFFC2BCB8, 0xFF6C747F),
        Set("Smoke", 0xFF333336, 0xFF55575C, 0xFF47423F, 0xFF18181A, true),
        Set("Charcoal", 0xFF262628, 0xFF46484C, 0xFF343236, 0xFF111113, true),
        Set("Warm dusk", 0xFF2D2927, 0xFF4A4A52, 0xFF5E4A40, 0xFF161413, true),
        Set("Slate night", 0xFF242A32, 0xFF3E5060, 0xFF453E44, 0xFF12151A, true),
        Set("Graphite", 0xFF1F2023, 0xFF3A3E45, 0xFF302C2C, 0xFF0E0F11, true),
        Set("Soft black", 0xFF151516, 0xFF2C3036, 0xFF2D2523, 0xFF080809, true),
    )

    val all: List<Backdrop> = SETS.flatMapIndexed { t, set ->
        STYLES.indices.map { s ->
            Backdrop(t * STYLES.size + s + 1, set.name, s, Color(set.page), Color(set.a), Color(set.b), Color(set.c), set.dark)
        }
    }

    /** The background in force, or null for none. */
    fun active(): Backdrop? = all.getOrNull(Customize.backdrop.value - 1)
}

/** One patch: which of the three colours (0, 1, 2), where its middle sits, how far it reaches, how strong. */
private class Patch(val colour: Int, val x: Float, val y: Float, val r: Float, val alpha: Float = 1f)

private val ARRANGEMENTS: List<List<Patch>> = listOf(
    listOf(Patch(0, 1f, 0.12f, 0.62f), Patch(2, 1.02f, 0.98f, 0.56f), Patch(1, 0f, 0.9f, 0.52f)),
    listOf(Patch(0, 0.72f, 0.3f, 0.42f, 0.8f), Patch(0, 0.05f, 0.64f, 0.4f, 0.8f), Patch(2, -0.05f, 0.34f, 0.34f, 0.9f), Patch(2, 1.08f, 0f, 0.4f, 0.85f), Patch(2, 1.08f, 0.96f, 0.52f, 0.95f)),
    listOf(Patch(1, 0.98f, 0.45f, 0.5f, 0.8f), Patch(2, 0.4f, 0.17f, 0.36f, 0.85f), Patch(2, 0.2f, 0.7f, 0.4f, 0.95f)),
    listOf(Patch(0, 0.2f, 0.04f, 0.62f), Patch(2, 1.05f, 0.45f, 0.38f, 0.65f), Patch(1, 0.5f, 1.02f, 0.62f)),
    listOf(Patch(0, 0.05f, 0.28f, 0.52f), Patch(1, 0.95f, 0.6f, 0.52f), Patch(2, 0.25f, 1.02f, 0.45f, 0.7f)),
    listOf(Patch(2, 0f, 0f, 0.45f, 0.7f), Patch(2, 1f, 1f, 0.55f, 0.85f), Patch(0, 0.5f, 0.36f, 0.52f)),
    listOf(Patch(2, 0.5f, -0.04f, 0.48f, 0.8f), Patch(0, 0.45f, 0.54f, 0.48f), Patch(1, 0.55f, 1.05f, 0.48f)),
    listOf(Patch(2, 0f, 0.05f, 0.42f, 0.6f), Patch(0, 0.85f, 0.2f, 0.5f, 0.85f), Patch(1, 0.2f, 0.82f, 0.5f, 0.8f)),
    listOf(Patch(0, 0.65f, 0.02f, 0.48f), Patch(1, 0.02f, 0.5f, 0.46f, 0.85f), Patch(2, 0.95f, 0.9f, 0.66f)),
    listOf(Patch(1, 0.92f, 0.14f, 0.48f), Patch(0, 0.1f, 0.48f, 0.48f), Patch(2, 0.55f, 1.06f, 0.55f)),
)

/**
 * Big soft patches of [a], [b] and [c] laid out as arrangement [layout]. [drift] 0..1 moves
 * them gently round; leave it at 0 for a still picture.
 */
fun DrawScope.drawSoftPatches(a: Color, b: Color, c: Color, layout: Int, strength: Float = 1f, drift: Float = 0f) {
    val w = size.width
    val h = size.height
    val long = maxOf(w, h)
    val turn = drift * 2f * PI.toFloat()
    ARRANGEMENTS[layout.mod(ARRANGEMENTS.size)].forEachIndexed { i, p ->
        val colour = when (p.colour) { 0 -> a; 1 -> b; else -> c }
        val alpha = (p.alpha * strength).coerceIn(0f, 1f)
        val dx = if (drift != 0f) 0.07f * cos(turn + i * 2f) else 0f
        val dy = if (drift != 0f) 0.04f * sin(turn + i * 2f) else 0f
        val centre = Offset(w * (p.x + dx), h * (p.y + dy))
        val radius = long * p.r
        drawCircle(
            Brush.radialGradient(
                0f to colour.copy(alpha = alpha), 0.35f to colour.copy(alpha = alpha * 0.8f),
                0.7f to colour.copy(alpha = alpha * 0.3f), 1f to colour.copy(alpha = 0f),
                center = centre, radius = radius,
            ),
            radius, centre,
        )
    }
}

/** Paints [b] over the whole area: the same drawing for the app and for the picker. */
fun DrawScope.drawBackdrop(b: Backdrop) {
    drawRect(b.page)
    drawSoftPatches(b.a, b.b, b.c, b.style)
    drawRect(grainBrush(if (b.dark) GRAIN_ON_DARK else GRAIN_ON_LIGHT))
}
