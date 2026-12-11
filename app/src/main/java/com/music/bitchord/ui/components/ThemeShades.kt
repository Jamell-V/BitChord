package com.music.bitchord.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import com.music.bitchord.ui.Backdrops
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.HomeDesigns

/** Audiomix: the colours of the theme in force — chosen background, Home design, or the app theme. */
class ThemeShades(val page: Color, val a: Color, val b: Color, val c: Color) {
    /** The one colour glass takes on. */
    val tint: Color get() = lerp(lerp(a, b, 0.5f), c, 0.35f)
}

@Composable
fun themeShades(): ThemeShades {
    val pick by Customize.backdrop.collectAsState()
    val design = HomeDesigns.rememberActive()
    val backdrop = Backdrops.all.getOrNull(pick - 1)
    if (backdrop != null) return ThemeShades(backdrop.page, backdrop.a, backdrop.b, backdrop.c).quietly()
    if (design != null) {
        val p = design.palette
        return ThemeShades(p.page, p.glow1, p.glow2, p.accent).quietly()
    }
    val cs = MaterialTheme.colorScheme
    return ThemeShades(cs.background, lerp(cs.primary, cs.background, 0.55f), lerp(cs.secondary, cs.background, 0.55f), cs.primary).quietly()
}

/** Audiomix: the glass and its swatches take only a little colour from the theme — mostly grey. */
private fun ThemeShades.quietly(): ThemeShades {
    fun grey(c: Color) = lerp(c, Color(c.luminance(), c.luminance(), c.luminance(), c.alpha), 0.72f)
    return ThemeShades(page, grey(a), grey(b), grey(c))
}
