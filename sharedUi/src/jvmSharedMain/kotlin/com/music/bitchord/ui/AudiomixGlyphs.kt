package com.music.bitchord.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Audiomix's own line icons, drawn for the app rather than taken from an icon font:
 * the Liked songs, Downloads and folder marks (no hearts, no thumbs), the mood and
 * genre marks on Explore, and the account menu. Each is a stroked path on a 24
 * grid; [glyph] builds and caches it at a given line weight.
 */
object AudiomixGlyphs {
    private const val NOTE = "M9 17.5V6.5l8-2v9M9 17.5a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0zM17 13.5a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0z"

    private val PATHS = mapOf(
        // Liked songs, eight ways, none of them a heart or a hand.
        "liked0" to "$NOTE M20 3v3.4M18.3 4.7h3.4",
        "liked1" to "M6.5 3.5h11v17l-5.5-4-5.5 4zM11.5 13V7.6l3-.8M11.5 13a1.4 1.4 0 1 1-2.8 0a1.4 1.4 0 1 1 2.8 0z",
        "liked2" to "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM14 12a2 2 0 1 1-4 0a2 2 0 1 1 4 0zM18.5 1.8l.7 1.6 1.6.7-1.6.7-.7 1.6-.7-1.6-1.6-.7 1.6-.7z",
        "liked3" to "M12 3.8l2.5 5.1 5.6.8-4 3.9.9 5.6-5-2.6-5 2.6.9-5.6-4-3.9 5.6-.8z",
        "liked4" to "M10 4l1.6 4.4L16 10l-4.4 1.6L10 16l-1.6-4.4L4 10l4.4-1.6zM17.5 14l.8 2.2 2.2.8-2.2.8-.8 2.2-.8-2.2-2.2-.8 2.2-.8z",
        "liked5" to "M8 3.5l2.5 5M16 3.5l-2.5 5M17.5 14.5a5.5 5.5 0 1 1-11 0a5.5 5.5 0 1 1 11 0zM11.6 16.6v-4l2.3-.6",
        "liked6" to "M8 18V7l10-2.5v11M8 10.5l10-2.5M8 18a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0zM18 15.5a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0z",
        "liked7" to "M6 9h12a1.5 1.5 0 0 1 1.5 1.5v8a1.5 1.5 0 0 1-1.5 1.5H6a1.5 1.5 0 0 1-1.5-1.5v-8A1.5 1.5 0 0 1 6 9zM12 2.6l.9 1.9 2.1.3-1.5 1.4.4 2.1-1.9-1-1.9 1 .4-2.1L9 4.8l2.1-.3zM10.6 17v-3.6l2.8-.7",
        // Downloads.
        "down0" to "M12 4v10M8 10l4 4 4-4M4.5 15.5v2a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-2",
        "down1" to "M7 18.5a4.5 4.5 0 0 1-.6-9 6 6 0 0 1 11.4 1.6 3.8 3.8 0 0 1-.3 7.4M12 11v8M9 16l3 3 3-3",
        "down2" to "M8 3.5h8a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1-1.5 1.5H8A1.5 1.5 0 0 1 6.5 19V5A1.5 1.5 0 0 1 8 3.5zM12 7.5v7M9.5 12l2.5 2.5 2.5-2.5",
        "down3" to "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM8.5 11l3.5 3.5 3.5-3.5M12 7v7.5",
        // All songs on the phone.
        "folder0" to "M4 8l8-4 8 4-8 4zM4 12l8 4 8-4M4 16l8 4 8-4",
        "folder1" to "M4 9h16v10H4zM7 9V6h10v3M9 13h6",
        "folder2" to "M3.5 7A1.5 1.5 0 0 1 5 5.5h4l2 2h8A1.5 1.5 0 0 1 20.5 9v8.5A1.5 1.5 0 0 1 19 19H5a1.5 1.5 0 0 1-1.5-1.5zM11.5 16v-4l3-.7",
        "folder3" to "M5 4.5h5v5H5zM14 4.5h5v5h-5zM5 14.5h5v5H5zM14 14.5h5v5h-5z",
        // Cached songs.
        "cache0" to "M13 3.5L6.5 13H12l-1 7.5L17.5 11H12z",
        "cache1" to "M7 3.5h10M7 20.5h10M8 3.5c0 4 8 5 8 8.5s-8 4.5-8 8.5M16 3.5c0 4-8 5-8 8.5s8 4.5 8 8.5",
        "cache2" to "M4 12a8 8 0 1 0 2.4-5.7M4 4.5V9h4.5M12 8v4.5l3 2",
        "cache3" to "M4 9l8-4.5L20 9l-8 4.5zM4 14.5l8 4.5 8-4.5",
        "cloud" to "M7 18.5a4.5 4.5 0 0 1-.6-9 6 6 0 0 1 11.4 1.6 3.8 3.8 0 0 1-.3 7.4z",
        "network" to "M9.5 3.5h5v4h-5zM12 7.5v4M5 15v-3.5h14V15M3 15h4v4.5H3zM10 15h4v4.5h-4zM17 15h4v4.5h-4z",
        // Account menu.
        "plus" to "M12 5v14M5 12h14",
        "manage" to "M12.3 8.5a3.3 3.3 0 1 1-6.6 0a3.3 3.3 0 1 1 6.6 0zM3 19c.7-3.3 3.1-5 6-5s5.3 1.7 6 5M16 6.5h5M18.5 4v5",
        "gear" to "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0zM12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7",
        "check" to "M5 12.5l4.5 4.5L19 7.5",
        "user" to "M15.8 8.5a3.8 3.8 0 1 1-7.6 0a3.8 3.8 0 1 1 7.6 0zM4.5 20c.8-4 3.8-6 7.5-6s6.7 2 7.5 6",
        "out" to "M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M10 16l-4-4 4-4M6 12h10",
        "chevron" to "M9.5 6l6 6-6 6",
        // Explore: moods and genres.
        "chill" to "M5 9h11v5a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4zM16 10.5h1.5a2.2 2.2 0 0 1 0 4.4H16M8 3.5c0 1.5 1.5 1.5 1.5 3M12 3.5c0 1.5 1.5 1.5 1.5 3",
        "sleep" to "M19 14.5A7.5 7.5 0 0 1 9.5 5a7.5 7.5 0 1 0 9.5 9.5zM16 4h3l-3 3h3",
        "focus" to "M20 12a8 8 0 1 1-16 0a8 8 0 1 1 16 0zM16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0zM12.6 12a.6.6 0 1 1-1.2 0a.6.6 0 1 1 1.2 0z",
        "workout" to "M3.5 9.5v5M6.5 7.5v9M17.5 7.5v9M20.5 9.5v5M6.5 12h11",
        "party" to "M4 20l4-11 7 7zM14 4.5l.5 2M18 7l2-.5M17.5 3.5l-1 1.5M12 8.5c1-1 1-2.5 0-3.5",
        "romance" to "M14 12a5 5 0 1 1-10 0a5 5 0 1 1 10 0zM20 12a5 5 0 1 1-10 0a5 5 0 1 1 10 0z",
        "sad" to "M7 15.5a4 4 0 0 1-.4-8 5.5 5.5 0 0 1 10.6 1.4 3.3 3.3 0 0 1 .3 6.6zM8 18.5l-1 2M12 18.5l-1 2M16 18.5l-1 2",
        "energy" to "M13 3L5.5 13.5H12L11 21l7.5-10.5H12z",
        "sun" to "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0zM12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8",
        "commute" to "M8 20L10 4M16 20L14 4M12 6v2M12 11v2M12 16v2",
        "gaming" to "M7 9h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.4 1.8L14.5 14h-5l-1.1 1.8A3 3 0 0 1 3 14v-1a4 4 0 0 1 4-4zM8 11.5v3M6.5 13h3",
        "tree" to "M12 3l5 7h-3l4 6H6l4-6H7zM12 16v4",
        "world" to "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0zM3.5 12h17M12 3.5c2.5 2.5 2.5 14.5 0 17M12 3.5c-2.5 2.5-2.5 14.5 0 17",
        "candle" to "M9 10h6v10H9zM12 10V7M12 3.5c1 1 1 2.2 0 3c-1-.8-1-2 0-3z",
        "mic" to "M9 5.5a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0zM6 10.5a6 6 0 0 0 12 0M12 16.5v4",
        "guitar" to "M14 4l6 6M17 7l-5.5 5.5M11 12a4 4 0 1 0-1.5 6.6 3 3 0 0 0 4-3.6 2 2 0 0 0-2.5-3z",
        "note" to NOTE,
    )

    private val cache = HashMap<String, ImageVector>()

    /** The glyph [name] at line weight [weight] (in the 24 grid). Unknown names fall back to a note. */
    fun glyph(name: String, weight: Float = 1.8f): ImageVector = cache.getOrPut("$name@$weight") {
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                addPathNodes(PATHS[name] ?: NOTE),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = weight,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
    }

    /** The mark for an Explore mood or genre, by its name. */
    fun moodName(title: String): String {
        val t = title.lowercase()
        return when {
            "chill" in t || "relax" in t -> "chill"
            "sleep" in t -> "sleep"
            "focus" in t || "study" in t -> "focus"
            "workout" in t || "gym" in t -> "workout"
            "party" in t || "dance" in t -> "party"
            "romance" in t || "love" in t -> "romance"
            "sad" in t -> "sad"
            "energ" in t -> "energy"
            "feel" in t || "happy" in t || "summer" in t -> "sun"
            "commute" in t || "drive" in t -> "commute"
            "gaming" in t -> "gaming"
            "christmas" in t || "holiday" in t -> "tree"
            "hanukkah" in t -> "candle"
            "african" in t || "world" in t || "latin" in t || "k-pop" in t -> "world"
            "hip" in t || "rap" in t || "pop" in t -> "mic"
            "rock" in t || "country" in t || "folk" in t || "blues" in t || "metal" in t -> "guitar"
            else -> "note"
        }
    }

    /** Line weight for a Home design's icon set, so each set draws its marks a little differently. */
    fun weightFor(set: Int): Float = listOf(1.8f, 1.5f, 1.2f, 2.1f, 2.4f, 1.4f, 1.7f, 1.6f)[set.mod(8)]
}
