package com.music.bitchord.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

/**
 * Audiomix: the 200 quiet backgrounds — twenty soft neutral tones, each drawn ten ways.
 * No loud colour in any of them; the ink is chosen so words always read.
 * Picture No. N in the preview sheets is background No. N.
 */
data class Backdrop(val no: Int, val tone: String, val style: Int, val page: Color, val dark: Boolean) {
    val name: String get() = "$tone · ${Backdrops.STYLES[style]}"
    val fg: Color get() = if (dark) Color(0xFFEDEDEF) else Color(0xFF232326)
    val mute: Color get() = if (dark) Color(0xFFA2A2A8) else Color(0xFF5A5A60)
    val card: Color get() = lerp(page, Color.White, if (dark) 0.07f else 0.55f)
    val lite: Color get() = lerp(page, Color.White, if (dark) 0.10f else 0.70f)
    val shade: Color get() = lerp(page, Color.Black, if (dark) 0.45f else 0.09f)
}

object Backdrops {
    val STYLES = listOf("Plain", "Faded light", "Faded shade", "Corner light", "Soft halo", "Soft clouds", "Diagonal fade", "Fine grain", "Film grain", "Grainy paper")

    private val TONES = listOf(
        "Porcelain" to 0xFFF7F6F4, "Soft white" to 0xFFFAFAFA, "Fog" to 0xFFEEEFF0, "Pearl grey" to 0xFFE9E9EB,
        "Dove" to 0xFFE2E2E4, "Stone" to 0xFFDEDBD6, "Greige" to 0xFFE6E1DA, "Linen" to 0xFFF2EEE8,
        "Oat" to 0xFFECE6DC, "Blush grey" to 0xFFECE4E3, "Sage grey" to 0xFFE3E7E2, "Mist blue" to 0xFFE3E7EC,
        "Lilac grey" to 0xFFE7E4EA, "Silver" to 0xFFD6D8DB, "Smoke" to 0xFF2C2C2F, "Charcoal" to 0xFF232325,
        "Warm dusk" to 0xFF242120, "Slate" to 0xFF20242A, "Graphite" to 0xFF1C1D20, "Soft black" to 0xFF141415,
    )

    val all: List<Backdrop> = TONES.flatMapIndexed { t, (name, argb) ->
        STYLES.indices.map { s -> Backdrop(t * STYLES.size + s + 1, name, s, Color(argb), t >= 14) }
    }

    /** The background in force, or null for none. */
    fun active(): Backdrop? = all.getOrNull(Customize.backdrop.value - 1)
}

/** Paints [b] over the whole area: the same drawing for the app and for the picker. */
fun DrawScope.drawBackdrop(b: Backdrop) {
    val w = size.width
    val h = size.height
    fun glow(c: Color, x: Float, y: Float, r: Float) {
        drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(w * x, h * y), w * r), w * r, Offset(w * x, h * y))
    }
    drawRect(b.page)
    when (b.style) {
        1 -> drawRect(Brush.verticalGradient(0f to b.lite, 0.55f to b.page, 1f to b.page))
        2 -> drawRect(Brush.verticalGradient(0f to b.page, 0.45f to b.page, 1f to b.shade))
        3 -> { glow(b.lite, 0f, 0f, 1.5f); glow(b.shade, 1f, 1f, 1.2f) }
        4, 8 -> { glow(b.lite, 0.5f, 0.3f, 0.95f); glow(b.shade, 0.5f, 1.05f, 0.95f) }
        5 -> { glow(b.lite, 0.15f, 0.2f, 0.8f); glow(b.shade, 0.92f, 0.46f, 0.7f); glow(b.lite, 0.3f, 0.82f, 0.85f) }
        6 -> drawRect(Brush.linearGradient(0f to b.lite, 0.5f to b.page, 1f to b.shade, start = Offset.Zero, end = Offset(w, h)))
        9 -> {
            var y = h / 40f
            while (y < h) {
                drawRect(b.shade.copy(alpha = 0.55f), Offset(0f, y), Size(w, 1f))
                y += h / 40f
            }
        }
    }
    when (b.style) {
        7 -> drawRect(grainBrush(0.11f))
        8 -> drawRect(grainBrush(0.15f))
        9 -> drawRect(grainBrush(0.08f))
    }
}
