package com.music.bitchord.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Audiomix: the 200 Home designs. Each one is a palette, a Home layout, a
 * navigation bar, an icon set, a cover shape, a mini player, a background and
 * an amount of grain. Design No. N here is exactly picture No. N: the numbers
 * come from the same formula the pictures were drawn with.
 */
class DesignPalette(
    val name: String,
    val dark: Boolean,
    val page: Color,
    val glow1: Color,
    val glow2: Color,
    val fg: Color,
    val mute: Color,
    val accent: Color,
    val card: Color,
    val covers: List<Pair<Color, Color>>,
)

data class HomeDesign(
    val no: Int,
    val palette: Int,
    val layout: Int,
    val nav: Int,
    val icons: Int,
    val shape: Int,
    val mini: Int,
    val background: Int,
    val grain: Float,
    val variant: Int,
)

/** A design with any changes made in Settings applied. */
class ActiveDesign(
    val design: HomeDesign,
    val palette: DesignPalette,
    val nav: Int,
    val icons: Int,
    val shape: Int,
    val mini: Int,
    val background: Int,
    val grain: Float,
    val layout: Int,
)

private fun hx(s: String): Color {
    val v = s.removePrefix("#").toLong(16)
    return Color(0xFF000000 or v)
}

/** Audiomix: a colour pulled part of the way to its own grey, so no palette reads loud. */
private fun calm(c: Color, k: Float): Color {
    val l = c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f
    return lerp(c, Color(l, l, l, c.alpha), k)
}

/** Audiomix: [DesignPalette] at the colour strength chosen in Settings; mild unless turned up. */
internal fun DesignPalette.atStrength(): DesignPalette {
    val k = (1f - Customize.hdStrength.value.coerceIn(0, 100) / 100f) * 0.8f
    fun q(c: Color) = calm(c, k)
    return DesignPalette(
        name, dark, q(page), q(glow1), q(glow2), fg, mute, q(accent), q(card),
        covers.map { q(it.first) to q(it.second) },
    )
}

private fun pal(name: String, dark: Boolean, page: String, g1: String, g2: String, fg: String, mute: String, ac: String, card: String, vararg cov: String): DesignPalette {
    // Softer than first drawn: accents and covers a step quieter, glows a little paler.
    val ak = if (dark) 0.38f else 0.44f
    val ck = if (dark) 0.26f else 0.36f
    return DesignPalette(
        name, dark, calm(hx(page), 0.35f), calm(hx(g1), ck), calm(hx(g2), ck), hx(fg), hx(mute), calm(hx(ac), ak), hx(card),
        cov.toList().chunked(2).map { calm(hx(it[0]), ck) to calm(hx(it[1]), ck) },
    )
}

object HomeDesigns {
    /** The app's accent colours (Settings › Colour), softened; null is "Classic", the design's own ink. */
    private val SOFT_ACCENTS: List<Color?> = listOf(
        null, Color(0xFFE07A9A), Color(0xFFE38B72), Color(0xFF9B86D6), Color(0xFF6F9BD8),
        Color(0xFF6FB58A), Color(0xFFD4AA4F), Color(0xFFD47A74), Color(0xFF6DB596), Color(0xFFB0845A),
    )

    val palettes: List<DesignPalette> = listOf(
        pal("Peach cream", false, "fbf1e8", "ffd9c2", "ffe9d6", "3b2a20", "9b8577", "e08a62", "fffaf5", "f7c6a8", "e8957a", "f2dcc5", "d9b08c", "e9c4c0", "c98b8b", "f5e2c0", "e0b673", "d9c8e0", "a98fb8", "c9dccb", "8fb39a"),
        pal("Oat milk", false, "f4efe6", "ebe1d1", "f8f3ea", "2e2922", "8f877b", "a68a64", "fbf8f2", "e6d8c3", "bfa585", "d8d3c4", "a6a08a", "ecd5c4", "c9a28a", "d5ddd2", "9fb09a", "e3d4d8", "b5979f", "d4d9e2", "9aa6b8"),
        pal("Sage mist", false, "eef1ea", "dbe5d4", "f4f6f0", "263126", "7f8c7d", "6f8f6b", "f8faf5", "cfdcc8", "8fac88", "e3e6d2", "b7bd94", "d6e2dc", "93b3a6", "ece3d2", "c6b08c", "dcd6e2", "a89cb8", "f0d9cf", "d0a08e"),
        pal("Blush", false, "fbefee", "f8d7d6", "fdf2ef", "3d2628", "a08486", "d07a83", "fffafa", "f4cfd0", "d99196", "f6dcc9", "e1a985", "e8d3e3", "b991b3", "f3e5d3", "d6b98f", "d8d6ec", "a19cc9", "d5e4dc", "97b8a6"),
        pal("Lavender haze", false, "f2eff8", "e2daf3", "f7f3fb", "2b2639", "8b84a0", "8f7bc0", "fbfaff", "dcd3f0", "a493cf", "ecd6e6", "c495b6", "d3dff0", "93a9d1", "f1e0d6", "d1a891", "d8e8e2", "98bfae", "efe7cf", "cdb980"),
        pal("Sand dune", false, "f3e9dc", "ecd5b8", "f8efe3", "3a2c1f", "977f68", "c08b5c", "fbf5ec", "ecd2b2", "c99766", "e9dcc8", "bba282", "e7c8b5", "c08a70", "d9d6c0", "a8a07c", "e2d0c9", "b6928a", "d2d9d6", "97a9a3"),
        pal("Dusty blue", false, "edf1f5", "d6e1ec", "f4f7fa", "1f2a36", "7c8a99", "6c8db0", "f9fbfd", "cddbea", "8ea8c6", "dfe3ea", "a9b2c4", "d7e6e6", "94b8b9", "ece2d8", "c8ad95", "e2d9e8", "ab9bc0", "e9dfe0", "c49da2"),
        pal("Apricot", false, "fdf0e3", "ffd7b0", "fff3e6", "3f2a17", "a5866a", "e3924c", "fffaf3", "ffd2a6", "eb9a5c", "fbe1bf", "e5b06f", "f5c9b5", "dc9175", "eadcc2", "c9ab78", "e9d2dc", "c595a9", "d6e1d0", "9fba92"),
        pal("Linen", false, "f6f2ec", "eee6da", "fbf8f3", "2b2723", "8d867d", "2b2723", "fcfaf6", "e5ddd0", "b5a993", "dedad3", "a8a196", "e8dcd6", "bfa49a", "dfe1da", "a9ae9d", "e2dde4", "aea3b4", "ece2cc", "c7b183"),
        pal("Mauve", false, "f5eef1", "ead6de", "faf4f6", "35262c", "957f88", "a96f86", "fdf9fa", "e8cfd9", "bd8ea2", "efdcd3", "cba491", "dcd3e6", "a898bf", "efe4d2", "cfb48a", "d3e0dc", "97b3aa", "e6d6e6", "b796b6"),
        pal("Butter", false, "fbf6e6", "f8e7b5", "fdf9ec", "35301c", "9a9170", "c9a43e", "fffdf4", "f6e3a8", "d8b259", "f1dcc0", "d4ac7c", "e2e5c4", "b0b77e", "f0d1c0", "d59b82", "dcdde9", "a4a8c8", "d3e3d9", "94b8a0"),
        pal("Seafoam", false, "ecf4f1", "d1e8df", "f3f8f6", "1f322c", "79938a", "5c9c88", "f8fcfa", "cbe5da", "86bba6", "d7e4ee", "93adc8", "e6e9d4", "b7bf8f", "f0dfd2", "cfa58c", "e0d9ea", "a99ac2", "e9e0cf", "c6ad85"),
        pal("Champagne", false, "f8f1e7", "f0dfc6", "fbf6ee", "33291f", "9a8a76", "b89466", "fffbf5", "efdcc1", "c9a77a", "eed9cf", "c9a191", "e3dccd", "b5a68a", "dfd8e3", "aa9eb7", "d9e1d8", "a2b39d", "f2e3c5", "d4b77c"),
        pal("Rose clay", false, "f6ebe5", "efd0c3", "faf2ee", "3c2620", "a0847b", "c17761", "fdf8f5", "efc9bb", "cc8a75", "f1dcc4", "d6ab7f", "e4cfd4", "b8909a", "dcdccb", "aba98a", "d6d6e4", "a3a3c2", "d9e3da", "a1b8a3"),
        pal("Fog", false, "eff0f0", "dfe2e3", "f6f7f7", "24282b", "848a8e", "5f6b73", "fafbfb", "d9dee1", "a2acb3", "e3dfda", "b6aca1", "dce3df", "a3b4aa", "e6dde2", "b8a3ae", "dedfe8", "a8abc4", "ebe3d3", "c4b08b"),
        pal("Matcha", false, "f1f2e6", "dfe4c5", "f7f8ef", "2a2e1c", "868a6f", "8a9a55", "fafbf3", "dbe2bd", "a2b16c", "ece2c9", "c7b07f", "d4e0d2", "97b293", "f0dccd", "d0a58a", "e0dbe6", "ab9fbd", "e8e5cf", "bdb68a"),
        pal("Honey", false, "fbf2e2", "f6dba7", "fdf6ea", "3a2a12", "a1875f", "d29a3a", "fffaf0", "f4d79c", "d7a24b", "f3d6c0", "d9a07c", "e8ddc0", "c4ad74", "dde0cb", "adb38a", "e6d3dc", "bc95a8", "d4dde3", "9eb0bd"),
        pal("Pearl", false, "f7f6f3", "ece8f1", "fbfaf7", "26242b", "8c8994", "7d7896", "ffffff", "e4e0ec", "aea7c3", "ece3dc", "c3ab9c", "dfe6e6", "a6bcbd", "efe6d6", "cbb48d", "ebdfe3", "c3a1ad", "dfe4da", "a9b79e"),
        pal("Almond", false, "f5ece1", "ead7c0", "faf4ec", "382b20", "988470", "a8794f", "fcf7f1", "e8d4bd", "bf9a73", "eaddc8", "c5ab84", "e4cbc0", "bc8f7e", "d9dac6", "a9aa88", "dfd2db", "b199ab", "d6dcd9", "a0afa9"),
        pal("Sorbet", false, "fdf1ef", "ffd6cf", "fff4f0", "3c2524", "a5807e", "e57f73", "fffaf9", "ffcfc6", "ec8f83", "ffe1c2", "f0ae74", "f3d1e3", "d38fb5", "e4e9c8", "b5c27f", "d6e4f0", "93b2d2", "e9d8f1", "b99ad2"),
        pal("Cocoa", true, "2a201b", "4a3328", "2a201b", "f3e7dc", "b39c8c", "e0b089", "362a23", "8a5f4a", "4a3125", "a07d5c", "5a4330", "7d5a5e", "43303a", "6f6a52", "3d3a2a", "5f5a72", "34304a", "8f6f52", "4e3a28"),
        pal("Espresso", true, "1c1714", "3a2a20", "1c1714", "efe4d8", "a8978a", "d4a373", "28211c", "6e4c38", "2f2018", "8a6a4a", "3e2e1e", "5c4a52", "2c2228", "5a5a48", "2a2a20", "4e4c5e", "26242e", "7a5a40", "352618"),
        pal("Plum dusk", true, "231b26", "463048", "231b26", "f1e6f0", "ad99ad", "d6a2c8", "2f2433", "6e4a6e", "352438", "8a5c6a", "3f2a32", "4e4a72", "28263e", "8a6a58", "3f2f26", "4e6466", "253234", "7a5a82", "3a2a40"),
        pal("Moonlight", true, "1a1e26", "2e3a4e", "1a1e26", "e8edf4", "9aa6b6", "a9bfdc", "232935", "4e6482", "263244", "5c5e7e", "2c2c42", "4a6a6e", "233436", "7a6a5e", "3a3028", "6e5a72", "33283a", "566a5a", "28322a"),
        pal("Olive night", true, "1f2119", "383c2a", "1f2119", "eeeedf", "a5a690", "c9c08a", "2a2c22", "5e623e", "2c2e1c", "7a6a4a", "352e20", "4e5e52", "243028", "6e5048", "322420", "55526a", "282636", "76704a", "38341e"),
        pal("Warm graphite", true, "1e1d1c", "34302c", "1e1d1c", "efebe6", "a39c94", "e3c6a4", "292725", "5c534a", "2a2622", "6e5c50", "30281f", "4e5254", "242628", "685a62", "2e282c", "56604f", "262a22", "73644f", "332b20"),
        pal("Midnight rose", true, "24191c", "4a2c34", "24191c", "f4e6e8", "b3979b", "e8a9b2", "30232a", "7e4a56", "3a2228", "8e6252", "3e2a22", "5a4a6a", "2a2236", "7a6a52", "352d22", "4e5e66", "242c30", "8a5a6a", "3e2630"),
        pal("Deep teal", true, "152224", "24403f", "152224", "e3f0ee", "93aba8", "9fd0c4", "1e2d2f", "3e6a66", "1c3230", "5a6e58", "283226", "4a5a72", "222a38", "7a6a58", "352d24", "6a5468", "30262e", "4e7270", "22383a"),
        // Audiomix: plain neutrals — white, soft grey and a soft black — for a quiet app.
        pal("Cloud white", false, "fbfbfa", "f0f0ef", "f6f6f5", "1f1f21", "8a8a8f", "5c5c63", "ffffff", "e6e6e8", "bdbdc2", "e9e7e3", "c4c0b8", "dfe2e6", "aeb4bd", "e6e3e6", "bab3ba", "e2e5e1", "b1b8ae", "ebe8e1", "c8c1b2"),
        pal("Soft grey", false, "eeeeef", "e2e2e4", "f4f4f5", "232326", "85858b", "6b6b73", "f8f8f9", "d9d9dc", "a9a9ae", "dedcd8", "b2aea6", "d6d9dd", "a0a6ae", "dbd8db", "aba4ab", "d7dad6", "a3aaa1", "e0ddd6", "b9b2a3"),
        pal("Soft black", true, "161617", "2a2a2c", "161617", "ededef", "9a9aa0", "c9c9cf", "222224", "4a4a4e", "262628", "58554f", "2c2a27", "4b5056", "25282b", "55505a", "2a272c", "4e554d", "272a26", "5d5850", "2d2a25"),
        // Audiomix: Prism's own page: warm soft grey, near-black words, calm grey notes, no tint.
        pal("Stone", false, "eeebea", "e7e4e3", "f4f2f1", "141414", "575757", "141414", "f8f7f6", "e2dfdd", "b9b4b0", "dedbd8", "aaa5a0", "e4e1df", "b3aea9", "dcd9d7", "a8a29d", "e6e3e1", "b7b1ac", "e0dddb", "aea8a3"),
    )

    val LAYOUTS = listOf("Morning paper", "Soft hello", "Gallery", "Story first", "Quiet words", "Turntable", "Circle", "Numbers", "Live lyrics", "Portraits", "Fan of three", "Mood board", "Classic soft", "Search home", "Editorial", "Widget home", "Day planner", "Hero mix", "Zen", "Bento soft")
    val NAVS = listOf("Floating glass", "Soft pill", "Expanding pill", "Dock with play", "Underline", "Classic labels", "Serif words", "Dark capsule", "Segmented", "Raised play", "Joined with player", "Icons with dot", "Side stack", "Soft pressed", "Card tabs", "Outlined capsule", "Plain on a fade", "Bubbles", "Soft gradient", "Tabs at the top")
    val ICONS = listOf("Soft line", "Rounded duotone", "Hairline", "Filled soft", "Bold rounded", "Fine with dot", "Outline tile", "Calm line")
    val SHAPES = listOf("Rounded", "Circle", "Arch", "Square", "Soft blob", "Leaf")
    val MINIS = listOf("Card", "Glass", "Pill", "Line", "Floating circle", "None")
    val BACKGROUNDS = listOf("Plain", "Corner glow", "Top fade", "Colour glow", "Bottom fade", "Halo")

    // The same formula the pictures were drawn with, so No. N matches picture No. N.
    private val shapeSeq = listOf(0, 1, 2, 3, 4, 5, 0, 1)
    private val miniSeq = listOf(0, 1, 2, 3, 4, 0, 1, 5)
    val all: List<HomeDesign> = (0 until 200).map { i ->
        val p = (i * 9 + i / 28) % 28
        val nav = (i * 3 + i / 20) % 20
        var mini = miniSeq[(i * 5 + 1) % 8]
        if (nav == 10) mini = 5
        if (nav == 12 && mini == 4) mini = 0
        val g = when ((i * 7) % 5) { 0 -> if (palettes[p].dark) 0.5f else 0.55f; 1 -> 0.3f; else -> 0f }
        HomeDesign(
            no = i + 1, palette = p, layout = (i * 11 + 3) % 20, nav = nav,
            icons = (i * 5 + i / 8) % 8, shape = shapeSeq[(i * 3 + i / 40) % 8], mini = mini,
            background = (i * 13) % 6, grain = g, variant = i / 20 + i % 3,
        )
    }

    fun name(d: HomeDesign) = "${palettes[d.palette].name} · ${LAYOUTS[d.layout]}"

    /** The design in force with Settings' own changes, or null for the classic look. */
    fun active(): ActiveDesign? {
        val c = Customize
        val no = c.homeDesign.value
        if (no !in 1..200) return null
        val d = all[no - 1]
        fun o(v: Int, def: Int) = if (v >= 0) v else def
        val base = palettes[o(c.hdPalette.value, d.palette).coerceIn(0, palettes.size - 1)]
        val accentPick = c.hdAccent.value
        val accent = when {
            accentPick < 0 -> base.accent
            // Settings › Colour › Accent colour, put onto the design (soft versions of the same colours).
            accentPick >= 100 -> SOFT_ACCENTS.getOrNull(accentPick - 100) ?.let { calm(it, 0.25f) } ?: base.fg
            accentPick < 6 -> base.covers[accentPick].second
            else -> base.accent
        }
        // Colour strength: 100 keeps the palette, lower quietens every colour in it.
        val tinted = DesignPalette(
            base.name, base.dark, base.page, base.glow1, base.glow2,
            base.fg, base.mute, accent, base.card, base.covers,
        )
        val palette = tinted.atStrength()
        val grainPick = c.hdGrain.value
        // A quiet background, when one is chosen, replaces the page and ink of the design.
        val back = Backdrops.active()
        val shown = if (back == null) palette else DesignPalette(
            palette.name, back.dark, back.page, back.lite, back.shade,
            back.fg, back.mute, palette.accent, back.card, palette.covers,
        )
        return ActiveDesign(
            design = d, palette = shown,
            nav = o(c.hdNav.value, d.nav).coerceIn(0, NAVS.size - 1),
            icons = o(c.hdIcons.value, d.icons).coerceIn(0, ICONS.size - 1),
            shape = o(c.hdShape.value, d.shape).coerceIn(0, SHAPES.size - 1),
            mini = o(c.hdMini.value, d.mini).coerceIn(0, MINIS.size - 1),
            background = o(c.hdBackground.value, d.background).coerceIn(0, BACKGROUNDS.size - 1),
            grain = when (grainPick) { 0 -> 0f; 1 -> if (d.grain > 0f) d.grain else 0.4f; else -> maxOf(d.grain, 0.8f) },
            layout = o(c.hdLayout.value, d.layout).coerceIn(0, LAYOUTS.size - 1),
        )
    }

    /** [active], recomposing whenever any of its settings change. */
    @Composable
    fun rememberActive(): ActiveDesign? {
        val c = Customize
        // Read every input so a change to any of them redraws.
        val k = listOf(c.homeDesign, c.hdPalette, c.hdNav, c.hdIcons, c.hdShape, c.hdMini, c.hdBackground, c.hdGrain, c.hdAccent, c.hdStrength, c.hdLayout, c.hdExplore, c.exploreStyle, c.hdSections, c.backdrop)
            .map { it.collectAsState().value }
        @Suppress("UNUSED_VARIABLE") val unused = k
        return active()
    }

    /** How Home's sections are laid out with a design on: 0 as they come, 1 lists, 2 cards you swipe, 3 tiles. */
    fun sectionsFor(d: HomeDesign): Int {
        val o = Customize.hdSections.value
        return if (o in 0..3) o else listOf(2, 1, 3, 0)[d.layout % 4]
    }

    /** The Explore card style a design comes with: glowing styles for the darks, soft ones for the lights. */
    // Audiomix: designs use the drawn card styles made for them (7..12), one per design in turn.
    fun exploreStyleFor(d: HomeDesign): Int = 7 + (d.no * 5 + d.layout) % 6

    /** The Explore card style in force: the design's (or its change) when one is on, otherwise the chosen one. */
    fun exploreStyle(): Int {
        val no = Customize.homeDesign.value
        if (no !in 1..200) return Customize.exploreStyle.value
        val o = Customize.hdExplore.value
        return if (o >= 0) o else exploreStyleFor(all[no - 1])
    }

    fun onAccent(accent: Color): Color = if (accent.luminance() > 0.55f) Color(0xFF1E1A16) else Color.White
}
