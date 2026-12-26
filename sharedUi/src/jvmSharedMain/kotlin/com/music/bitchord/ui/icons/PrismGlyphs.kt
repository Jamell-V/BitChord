// Audiomix: Prism's own icons (github.com/Yigder/Prism, design/icons, GPL-3.0-or-later),
// turned into Kotlin from its SVG files.
package com.music.bitchord.ui.icons

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object PrismGlyphs {
    private class P(val kind: Int, val width: Float, val d: String)

    private val cache = HashMap<String, ImageVector>()

    /** [twin]: 1 = the picked icon is tinted inside, 2 = solid. */
    private fun g(name: String, filled: Boolean, twin: Int, mirror: Boolean, parts: () -> List<P>): ImageVector =
        cache.getOrPut(if (filled) name + "Filled" else name) {
            val ink = SolidColor(Color.Black)
            ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).apply {
                for (p in parts()) {
                    val nodes = addPathNodes(p.d)
                    if (p.kind == 1) {
                        addPath(nodes, fill = ink)
                        continue
                    }
                    val fill = filled && p.kind == 2 && twin != 0
                    addPath(
                        nodes,
                        fill = if (fill) ink else null,
                        fillAlpha = if (fill && twin == 1) 0.3f else 1f,
                        stroke = ink,
                        strokeLineWidth = p.width,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()
        }
    val Add: ImageVector get() = g("Add", false, 0, false) { listOf(P(0, 1.70f, "M12 5v14M5 12h14")) }
    val Album: ImageVector get() = g("Album", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M9.75 12a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z")) }
    val AnimatedCover: ImageVector get() = g("AnimatedCover", false, 0, false) { listOf(P(0, 1.70f, "M5.5 4.5h13a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2z"), P(1, 1.70f, "M12 7.5c.35 2.3 1.9 3.85 4.2 4.2-2.3.35-3.85 1.9-4.2 4.2-.35-2.3-1.9-3.85-4.2-4.2 2.3-.35 3.85-1.9 4.2-4.2z")) }
    val ArrowBack: ImageVector get() = g("ArrowBack", false, 0, true) { listOf(P(0, 1.70f, "M19.5 12H4.75M10.75 6 4.75 12l6 6")) }
    val ArrowForward: ImageVector get() = g("ArrowForward", false, 0, true) { listOf(P(0, 1.70f, "M4.5 12h14.75M13.25 6l6 6-6 6")) }
    val AspectRatio: ImageVector get() = g("AspectRatio", false, 0, false) { listOf(P(0, 1.70f, "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M6.75 11V8.75H9M17.25 13v2.25H15")) }
    val Autoplay: ImageVector get() = g("Autoplay", false, 0, false) { listOf(P(0, 1.70f, "M12 12c-1.8-2.6-3.3-3.75-5.25-3.75a3.75 3.75 0 0 0 0 7.5c1.95 0 3.45-1.15 5.25-3.75s3.3-3.75 5.25-3.75a3.75 3.75 0 0 1 0 7.5c-1.95 0-3.45-1.15-5.25-3.75z")) }
    val Backward: ImageVector get() = g("Backward", false, 0, false) { listOf(P(1, 1.70f, "M21 7.1v9.8a.8.8 0 0 1-1.25.66l-7-4.9a.8.8 0 0 1 0-1.32l7-4.9A.8.8 0 0 1 21 7.1z"), P(1, 1.70f, "M11.5 7.1v9.8a.8.8 0 0 1-1.25.66l-7-4.9a.8.8 0 0 1 0-1.32l7-4.9a.8.8 0 0 1 1.25.66z")) }
    val Blend: ImageVector get() = g("Blend", false, 0, false) { listOf(P(0, 1.70f, "M3.5 12a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0z"), P(0, 1.70f, "M9.5 12a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0z")) }
    val Block: ImageVector get() = g("Block", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M6.35 6.35l11.3 11.3")) }
    val Bookmark: ImageVector get() = g("Bookmark", false, 2, false) { listOf(P(2, 1.70f, "M6.5 5.5A1.5 1.5 0 0 1 8 4h8a1.5 1.5 0 0 1 1.5 1.5V20L12 16.25 6.5 20z")) }
    val BookmarkFilled: ImageVector get() = g("Bookmark", true, 2, false) { listOf(P(2, 1.70f, "M6.5 5.5A1.5 1.5 0 0 1 8 4h8a1.5 1.5 0 0 1 1.5 1.5V20L12 16.25 6.5 20z")) }
    val Calendar: ImageVector get() = g("Calendar", false, 0, false) { listOf(P(0, 1.70f, "M6 5.5h12a2 2 0 0 1 2 2v10.5a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-10.5a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M4 10h16"), P(0, 1.70f, "M8.5 3.5v4"), P(0, 1.70f, "M15.5 3.5v4"), P(1, 1.70f, "M7.4 14a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"), P(1, 1.70f, "M10.9 14a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"), P(1, 1.70f, "M14.4 14a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z")) }
    val Camera: ImageVector get() = g("Camera", false, 0, false) { listOf(P(0, 1.70f, "M5.5 6.5h13a2 2 0 0 1 2 2v9a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-9a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M8.5 6.5l1.2-2h4.6l1.2 2"), P(0, 1.70f, "M8.75 13a3.25 3.25 0 1 0 6.5 0a3.25 3.25 0 1 0 -6.5 0z")) }
    val Car: ImageVector get() = g("Car", false, 0, false) { listOf(P(0, 1.70f, "M6 10.5l1.6-4a1.5 1.5 0 0 1 1.4-1h6a1.5 1.5 0 0 1 1.4 1l1.6 4"), P(0, 1.70f, "M5.5 10.5h13a2 2 0 0 1 2 2v2a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-2a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M6.5 16.5v2M17.5 16.5v2"), P(1, 1.70f, "M6 13.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"), P(1, 1.70f, "M16 13.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")) }
    val Carousel: ImageVector get() = g("Carousel", false, 0, false) { listOf(P(0, 1.70f, "M9 5h6a1.5 1.5 0 0 1 1.5 1.5v11a1.5 1.5 0 0 1 -1.5 1.5h-6a1.5 1.5 0 0 1 -1.5 -1.5v-11a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M4 7.5v9M20 7.5v9")) }
    val Cast: ImageVector get() = g("Cast", false, 0, false) { listOf(P(0, 1.70f, "M4 9V7a1.5 1.5 0 0 1 1.5-1.5h13A1.5 1.5 0 0 1 20 7v10a1.5 1.5 0 0 1-1.5 1.5H14M4 13a5.5 5.5 0 0 1 5.5 5.5M4 16.25a2.25 2.25 0 0 1 2.25 2.25")) }
    val Category: ImageVector get() = g("Category", false, 0, false) { listOf(P(0, 1.70f, "M12 3.75l4.25 6.75h-8.5z"), P(0, 1.70f, "M4.25 16.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z"), P(0, 1.70f, "M14.25 13h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z")) }
    val Check: ImageVector get() = g("Check", false, 0, false) { listOf(P(0, 1.70f, "M5.5 12.5l4 4 9-9")) }
    val CheckCircle: ImageVector get() = g("CheckCircle", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M8.5 12.25l2.4 2.4 4.6-4.9")) }
    val ChevronDown: ImageVector get() = g("ChevronDown", false, 0, false) { listOf(P(0, 1.70f, "M5.5 9.25 12 15.75l6.5-6.5")) }
    val ChevronRight: ImageVector get() = g("ChevronRight", false, 0, true) { listOf(P(0, 1.70f, "M9.25 5.5 15.75 12l-6.5 6.5")) }
    val ChevronUp: ImageVector get() = g("ChevronUp", false, 0, false) { listOf(P(0, 1.70f, "M5.5 14.75 12 8.25l6.5 6.5")) }
    val Close: ImageVector get() = g("Close", false, 0, false) { listOf(P(0, 1.70f, "M6.5 6.5l11 11M17.5 6.5l-11 11")) }
    val CloudOff: ImageVector get() = g("CloudOff", false, 0, false) { listOf(P(0, 1.70f, "M7 18.5a3.5 3.5 0 0 1-.35-6.98A5.5 5.5 0 0 1 17.1 10.6 4 4 0 0 1 16.5 18.5zM4 4l16 16")) }
    val Copy: ImageVector get() = g("Copy", false, 0, false) { listOf(P(0, 1.70f, "M10.5 8.5h7.5a2 2 0 0 1 2 2v7.5a2 2 0 0 1 -2 2h-7.5a2 2 0 0 1 -2 -2v-7.5a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M15.5 5.5A1.5 1.5 0 0 0 14 4H5.5A1.5 1.5 0 0 0 4 5.5V14a1.5 1.5 0 0 0 1.5 1.5")) }
    val Customize: ImageVector get() = g("Customize", false, 0, false) { listOf(P(0, 1.70f, "M5.5 4h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M15 4h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M5.5 13.5h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M15 13.5h3.5a1.5 1.5 0 0 1 1.5 1.5v3.5a1.5 1.5 0 0 1 -1.5 1.5h-3.5a1.5 1.5 0 0 1 -1.5 -1.5v-3.5a1.5 1.5 0 0 1 1.5 -1.5z")) }
    val Delete: ImageVector get() = g("Delete", false, 0, false) { listOf(P(0, 1.70f, "M4.5 6.5h15M9.5 6.5V5a1 1 0 0 1 1-1h3a1 1 0 0 1 1 1v1.5M6.5 6.5l.85 12.1a1.5 1.5 0 0 0 1.5 1.4h6.3a1.5 1.5 0 0 0 1.5-1.4l.85-12.1M10 10.5v5.5M14 10.5v5.5")) }
    val DoneAll: ImageVector get() = g("DoneAll", false, 0, false) { listOf(P(0, 1.70f, "M2.75 12.5 7.25 17l9-10M11.75 16.25 12.5 17l9-10")) }
    val Download: ImageVector get() = g("Download", false, 0, false) { listOf(P(0, 1.70f, "M12 4.5V15M7.75 11 12 15.25 16.25 11M5 19.5h14")) }
    val DownloadCircle: ImageVector get() = g("DownloadCircle", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M12 8v7.5M8.75 12.25 12 15.5l3.25-3.25")) }
    val DownloadDone: ImageVector get() = g("DownloadDone", false, 0, false) { listOf(P(0, 1.70f, "M5 19.5h14M7.5 11l3.25 3.25L17 7.5")) }
    val DragHandle: ImageVector get() = g("DragHandle", false, 0, false) { listOf(P(0, 1.70f, "M5 9.5h14M5 14.5h14")) }
    val Edit: ImageVector get() = g("Edit", false, 0, false) { listOf(P(0, 1.70f, "M4.5 19.5l.9-3.85L15.6 5.45a1.6 1.6 0 0 1 2.26 0l.69.69a1.6 1.6 0 0 1 0 2.26L8.35 18.6zM13.75 7.3l2.95 2.95")) }
    val Equalizer: ImageVector get() = g("Equalizer", false, 0, false) { listOf(P(0, 1.70f, "M6 4.5v8M6 17.25v2.25M12 4.5v1.75M12 10.75v8.75M18 4.5v6M18 15.25v4.25"), P(0, 1.70f, "M3.75 15a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z"), P(0, 1.70f, "M9.75 8.5a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z"), P(0, 1.70f, "M15.75 13a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z")) }
    val Explicit: ImageVector get() = g("Explicit", false, 0, false) { listOf(P(0, 1.70f, "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M14.5 8h-5v8h5M9.5 12h4")) }
    val FillIn: ImageVector get() = g("FillIn", false, 0, true) { listOf(P(0, 1.70f, "M17.5 17.5 7 7M7 14.5V7h7.5")) }
    val Flame: ImageVector get() = g("Flame", false, 2, false) { listOf(P(2, 1.70f, "M12 3c.6 3.3 2.4 5.1 4 6.8 1.6 1.7 2.75 3.4 2.75 5.7A6.75 6.75 0 0 1 12 21a6.75 6.75 0 0 1-6.75-5.5c-.3-2.3.6-4.3 2.3-5.9.2 1.8.9 2.9 2 3.4-.3-3.9.6-7.3 2.45-10z")) }
    val FlameFilled: ImageVector get() = g("Flame", true, 2, false) { listOf(P(2, 1.70f, "M12 3c.6 3.3 2.4 5.1 4 6.8 1.6 1.7 2.75 3.4 2.75 5.7A6.75 6.75 0 0 1 12 21a6.75 6.75 0 0 1-6.75-5.5c-.3-2.3.6-4.3 2.3-5.9.2 1.8.9 2.9 2 3.4-.3-3.9.6-7.3 2.45-10z")) }
    val Folder: ImageVector get() = g("Folder", false, 1, false) { listOf(P(2, 1.70f, "M3.75 7A1.5 1.5 0 0 1 5.25 5.5h4.1l2 2h7.4a1.5 1.5 0 0 1 1.5 1.5v8.5a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5z")) }
    val FolderFilled: ImageVector get() = g("Folder", true, 1, false) { listOf(P(2, 1.70f, "M3.75 7A1.5 1.5 0 0 1 5.25 5.5h4.1l2 2h7.4a1.5 1.5 0 0 1 1.5 1.5v8.5a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5z")) }
    val Forward: ImageVector get() = g("Forward", false, 0, false) { listOf(P(1, 1.70f, "M3 7.1v9.8a.8.8 0 0 0 1.25.66l7-4.9a.8.8 0 0 0 0-1.32l-7-4.9A.8.8 0 0 0 3 7.1z"), P(1, 1.70f, "M12.5 7.1v9.8a.8.8 0 0 0 1.25.66l7-4.9a.8.8 0 0 0 0-1.32l-7-4.9a.8.8 0 0 0-1.25.66z")) }
    val Fullscreen: ImageVector get() = g("Fullscreen", false, 0, false) { listOf(P(0, 1.70f, "M4 9V5.5A1.5 1.5 0 0 1 5.5 4H9M15 4h3.5A1.5 1.5 0 0 1 20 5.5V9M20 15v3.5a1.5 1.5 0 0 1-1.5 1.5H15M9 20H5.5A1.5 1.5 0 0 1 4 18.5V15")) }
    val FullscreenExit: ImageVector get() = g("FullscreenExit", false, 0, false) { listOf(P(0, 1.70f, "M9 4v3.5A1.5 1.5 0 0 1 7.5 9H4M20 9h-3.5A1.5 1.5 0 0 1 15 7.5V4M15 20v-3.5a1.5 1.5 0 0 1 1.5-1.5H20M4 15h3.5A1.5 1.5 0 0 1 9 16.5V20")) }
    val Globe: ImageVector get() = g("Globe", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M12 4c-2.2 2.2-3.3 5-3.3 8s1.1 5.8 3.3 8c2.2-2.2 3.3-5 3.3-8S14.2 6.2 12 4zM4 12h16")) }
    val Groups: ImageVector get() = g("Groups", false, 0, false) { listOf(P(0, 1.70f, "M5.75 8.5a3.25 3.25 0 1 0 6.5 0a3.25 3.25 0 1 0 -6.5 0z"), P(0, 1.70f, "M3 19.5a6 6 0 0 1 12 0M17 14a4.5 4.5 0 0 1 4.5 4.5"), P(0, 1.70f, "M14.25 9.25a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z")) }
    val Handoff: ImageVector get() = g("Handoff", false, 0, false) { listOf(P(0, 1.70f, "M5.5 3.5h4a2 2 0 0 1 2 2v13a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-13a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M6.5 17.5h2M14 12h7M18 9l3 3-3 3")) }
    val Headphones: ImageVector get() = g("Headphones", false, 0, false) { listOf(P(0, 1.70f, "M4.5 15v-2.5a7.5 7.5 0 0 1 15 0V15"), P(0, 1.70f, "M5 13.5h1.5a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-1.5a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M17.5 13.5h1.5a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-1.5a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z")) }
    val Heart: ImageVector get() = g("Heart", false, 2, false) { listOf(P(2, 1.70f, "M12 19.6s-7.25-4.3-7.25-9.65A3.95 3.95 0 0 1 12 7.6a3.95 3.95 0 0 1 7.25 2.35c0 5.35-7.25 9.65-7.25 9.65z")) }
    val HeartFilled: ImageVector get() = g("Heart", true, 2, false) { listOf(P(2, 1.70f, "M12 19.6s-7.25-4.3-7.25-9.65A3.95 3.95 0 0 1 12 7.6a3.95 3.95 0 0 1 7.25 2.35c0 5.35-7.25 9.65-7.25 9.65z")) }
    val Hidden: ImageVector get() = g("Hidden", false, 0, false) { listOf(P(0, 1.70f, "M2.75 12C5 7.75 8.25 6 12 6s7 1.75 9.25 6c-2.25 4.25-5.5 6-9.25 6s-7-1.75-9.25-6z"), P(0, 1.70f, "M9.25 12a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z"), P(0, 1.70f, "M4.5 4.5l15 15")) }
    val History: ImageVector get() = g("History", false, 0, false) { listOf(P(0, 1.70f, "M4.5 12a7.5 7.5 0 1 0 2.2-5.3M6.7 3.2v3.5h3.5M12 8v4l2.75 1.75")) }
    val Home: ImageVector get() = g("Home", false, 1, false) { listOf(P(2, 1.70f, "M4.5 10.2 12 4.5l7.5 5.7V19a1 1 0 0 1-1 1h-13a1 1 0 0 1-1-1z"), P(0, 1.70f, "M9.75 20v-5.25h4.5V20")) }
    val HomeFilled: ImageVector get() = g("Home", true, 1, false) { listOf(P(2, 1.70f, "M4.5 10.2 12 4.5l7.5 5.7V19a1 1 0 0 1-1 1h-13a1 1 0 0 1-1-1z"), P(0, 1.70f, "M9.75 20v-5.25h4.5V20")) }
    val Info: ImageVector get() = g("Info", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(0, 1.70f, "M12 11v5"), P(1, 1.70f, "M11 8.25a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")) }
    val Library: ImageVector get() = g("Library", false, 1, false) { listOf(P(2, 1.70f, "M4.75 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M10.25 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M14.75 19.5h3.75L21 5.25h-3.75z")) }
    val LibraryFilled: ImageVector get() = g("Library", true, 1, false) { listOf(P(2, 1.70f, "M4.75 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M10.25 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M14.75 19.5h3.75L21 5.25h-3.75z")) }
    val LibraryAdd: ImageVector get() = g("LibraryAdd", false, 0, false) { listOf(P(0, 1.70f, "M4.75 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(0, 1.70f, "M10.25 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(0, 1.70f, "M18.25 9.5v7M14.75 13h7")) }
    val LibraryAdded: ImageVector get() = g("LibraryAdded", false, 0, false) { listOf(P(0, 1.70f, "M4.75 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(0, 1.70f, "M10.25 4.5h1.75a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.75a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z"), P(0, 1.70f, "M15 13.25l1.9 1.9 3.6-4")) }
    val Link: ImageVector get() = g("Link", false, 0, false) { listOf(P(0, 1.70f, "M10 14l4-4M8.75 11.25 7 13a3.55 3.55 0 0 0 5 5l1.75-1.75M15.25 12.75 17 11a3.55 3.55 0 0 0-5-5l-1.75 1.75")) }
    val Lock: ImageVector get() = g("Lock", false, 0, false) { listOf(P(0, 1.70f, "M7.5 10.5h9a2 2 0 0 1 2 2v5.25a2 2 0 0 1 -2 2h-9a2 2 0 0 1 -2 -2v-5.25a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5")) }
    val Login: ImageVector get() = g("Login", false, 0, true) { listOf(P(0, 1.70f, "M14 4.5h3.5a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H14M4.5 12H14M10.5 8.5 14 12l-3.5 3.5")) }
    val Logout: ImageVector get() = g("Logout", false, 0, true) { listOf(P(0, 1.70f, "M10 4.5H6.5a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2H10M10 12h9.5M16 8.5l3.5 3.5-3.5 3.5")) }
    val Looks: ImageVector get() = g("Looks", false, 0, false) { listOf(P(0, 1.70f, "M10.5 4.5h7.5a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2h-7.5a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M4.5 7.5v10a2 2 0 0 0 2 2"), P(0, 1.70f, "M11.5 10.5a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z"), P(1, 1.70f, "M14.25 7.75a2.75 2.75 0 0 0 0 5.5z"), P(0, 1.70f, "M11.5 16h5.5")) }
    val Lyrics: ImageVector get() = g("Lyrics", false, 1, false) { listOf(P(2, 1.70f, "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v9a1.5 1.5 0 0 1-1.5 1.5H10l-4 3.25V17h-.5A1.5 1.5 0 0 1 4 15.5v-9A1.5 1.5 0 0 1 5.5 5z"), P(0, 1.70f, "M8 9.5h8M8 12.75h5")) }
    val LyricsFilled: ImageVector get() = g("Lyrics", true, 1, false) { listOf(P(2, 1.70f, "M5.5 5h13A1.5 1.5 0 0 1 20 6.5v9a1.5 1.5 0 0 1-1.5 1.5H10l-4 3.25V17h-.5A1.5 1.5 0 0 1 4 15.5v-9A1.5 1.5 0 0 1 5.5 5z"), P(0, 1.70f, "M8 9.5h8M8 12.75h5")) }
    val Mic: ImageVector get() = g("Mic", false, 2, false) { listOf(P(2, 1.70f, "M12 3.75h0a3 3 0 0 1 3 3v4.5a3 3 0 0 1 -3 3h-0a3 3 0 0 1 -3 -3v-4.5a3 3 0 0 1 3 -3z"), P(0, 1.70f, "M5.75 11.5a6.25 6.25 0 0 0 12.5 0M12 17.75v2.75")) }
    val MicFilled: ImageVector get() = g("Mic", true, 2, false) { listOf(P(2, 1.70f, "M12 3.75h0a3 3 0 0 1 3 3v4.5a3 3 0 0 1 -3 3h-0a3 3 0 0 1 -3 -3v-4.5a3 3 0 0 1 3 -3z"), P(0, 1.70f, "M5.75 11.5a6.25 6.25 0 0 0 12.5 0M12 17.75v2.75")) }
    val Mood: ImageVector get() = g("Mood", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(1, 1.70f, "M8.25 10a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"), P(1, 1.70f, "M13.75 10a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"), P(0, 1.70f, "M8.75 14a4 4 0 0 0 6.5 0")) }
    val Moon: ImageVector get() = g("Moon", false, 0, false) { listOf(P(0, 1.70f, "M19.25 14.6A7.75 7.75 0 1 1 9.4 4.75a7.2 7.2 0 0 0 9.85 9.85z")) }
    val More: ImageVector get() = g("More", false, 0, false) { listOf(P(1, 1.70f, "M4 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"), P(1, 1.70f, "M10.5 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"), P(1, 1.70f, "M17 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z")) }
    val MoreVertical: ImageVector get() = g("MoreVertical", false, 0, false) { listOf(P(1, 1.70f, "M10.5 5.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"), P(1, 1.70f, "M10.5 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"), P(1, 1.70f, "M10.5 18.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z")) }
    val Next: ImageVector get() = g("Next", false, 0, false) { listOf(P(1, 1.70f, "M5.5 6.4v11.2a.9.9 0 0 0 1.4.75l8.3-5.6a.9.9 0 0 0 0-1.5L6.9 5.65a.9.9 0 0 0-1.4.75z"), P(0, 1.70f, "M18.75 5.5v13")) }
    val OpenInNew: ImageVector get() = g("OpenInNew", false, 0, true) { listOf(P(0, 1.70f, "M13.5 4.5h6v6M19.5 4.5l-8.5 8.5M18.5 14v4a1.5 1.5 0 0 1-1.5 1.5H6A1.5 1.5 0 0 1 4.5 18V7A1.5 1.5 0 0 1 6 5.5h4")) }
    val Palette: ImageVector get() = g("Palette", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(1, 1.70f, "M12 4a8 8 0 0 0 0 16z")) }
    val Pause: ImageVector get() = g("Pause", false, 0, false) { listOf(P(1, 1.70f, "M7.7 5h1.35a1.2 1.2 0 0 1 1.2 1.2v11.6a1.2 1.2 0 0 1 -1.2 1.2h-1.35a1.2 1.2 0 0 1 -1.2 -1.2v-11.6a1.2 1.2 0 0 1 1.2 -1.2z"), P(1, 1.70f, "M14.95 5h1.35a1.2 1.2 0 0 1 1.2 1.2v11.6a1.2 1.2 0 0 1 -1.2 1.2h-1.35a1.2 1.2 0 0 1 -1.2 -1.2v-11.6a1.2 1.2 0 0 1 1.2 -1.2z")) }
    val Person: ImageVector get() = g("Person", false, 0, false) { listOf(P(0, 1.70f, "M8.25 8.5a3.75 3.75 0 1 0 7.5 0a3.75 3.75 0 1 0 -7.5 0z"), P(0, 1.70f, "M4.75 19.75a7.25 7.25 0 0 1 14.5 0")) }
    val PersonAdd: ImageVector get() = g("PersonAdd", false, 0, false) { listOf(P(0, 1.70f, "M6.5 8.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z"), P(0, 1.70f, "M3.5 19.75a6.5 6.5 0 0 1 13 0M19 7v6M16 10h6")) }
    val Phone: ImageVector get() = g("Phone", false, 0, false) { listOf(P(0, 1.70f, "M8.5 3h7a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-7a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M10.5 18h3")) }
    val Photo: ImageVector get() = g("Photo", false, 0, false) { listOf(P(0, 1.70f, "M5.5 4.5h13a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M3.75 16.5l4.75-4.75 4.5 4.5 2.5-2.5 4.75 4.75"), P(0, 1.70f, "M14 9a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z")) }
    val PictureInPicture: ImageVector get() = g("PictureInPicture", false, 0, false) { listOf(P(0, 1.70f, "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z"), P(1, 1.70f, "M13 12h4a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1z")) }
    val Pin: ImageVector get() = g("Pin", false, 2, false) { listOf(P(2, 1.70f, "M9 4.25h6l-1 5.25 3.25 3.25v1.5H6.75v-1.5L10 9.5z"), P(0, 1.70f, "M12 14.25v5.5")) }
    val PinFilled: ImageVector get() = g("Pin", true, 2, false) { listOf(P(2, 1.70f, "M9 4.25h6l-1 5.25 3.25 3.25v1.5H6.75v-1.5L10 9.5z"), P(0, 1.70f, "M12 14.25v5.5")) }
    val Play: ImageVector get() = g("Play", false, 0, false) { listOf(P(1, 1.70f, "M7 5.6v12.8a1 1 0 0 0 1.53.85l10.2-6.4a1 1 0 0 0 0-1.7L8.53 4.75A1 1 0 0 0 7 5.6z")) }
    val PlayCircle: ImageVector get() = g("PlayCircle", false, 0, false) { listOf(P(0, 1.70f, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z"), P(1, 1.70f, "M10.25 8.9v6.2a.5.5 0 0 0 .77.42l4.65-3.1a.5.5 0 0 0 0-.84l-4.65-3.1a.5.5 0 0 0-.77.42z")) }
    val PlaylistAdd: ImageVector get() = g("PlaylistAdd", false, 0, true) { listOf(P(0, 1.70f, "M4.5 6.5h13M4.5 11.5h13M4.5 16.5h6.5M17 14v6M14 17h6")) }
    val PlaylistPlay: ImageVector get() = g("PlaylistPlay", false, 0, true) { listOf(P(0, 1.70f, "M4.5 6.5h15M4.5 11.5h15M4.5 16.5h8"), P(1, 1.70f, "M15.5 14.4v4.7a.6.6 0 0 0 .9.5l3.7-2.35a.6.6 0 0 0 0-1l-3.7-2.35a.6.6 0 0 0-.9.5z")) }
    val PlaylistRemove: ImageVector get() = g("PlaylistRemove", false, 0, true) { listOf(P(0, 1.70f, "M4.5 6.5h13M4.5 11.5h13M4.5 16.5h6.5M14 17h6")) }
    val Podcasts: ImageVector get() = g("Podcasts", false, 0, false) { listOf(P(1, 1.70f, "M10 10.5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), P(0, 1.70f, "M12 14v6.5M8.5 14a4.95 4.95 0 1 1 7 0M6 16.5a8.5 8.5 0 1 1 12 0")) }
    val Previous: ImageVector get() = g("Previous", false, 0, false) { listOf(P(1, 1.70f, "M18.5 6.4v11.2a.9.9 0 0 1-1.4.75l-8.3-5.6a.9.9 0 0 1 0-1.5l8.3-5.6a.9.9 0 0 1 1.4.75z"), P(0, 1.70f, "M5.25 5.5v13")) }
    val Queue: ImageVector get() = g("Queue", false, 0, true) { listOf(P(1, 1.70f, "M3.65 6.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"), P(1, 1.70f, "M3.65 12a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"), P(1, 1.70f, "M3.65 17.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"), P(0, 1.70f, "M8.5 6.5h11M8.5 12h11M8.5 17.5h11")) }
    val QueueMusic: ImageVector get() = g("QueueMusic", false, 0, true) { listOf(P(0, 1.70f, "M4.5 6.5h12M4.5 11.5h12M4.5 16.5h6M17.25 18v-7.5l2.5 1"), P(0, 1.70f, "M13.75 18a1.75 1.75 0 1 0 3.5 0a1.75 1.75 0 1 0 -3.5 0z")) }
    val Radio: ImageVector get() = g("Radio", false, 0, false) { listOf(P(1, 1.70f, "M10.25 12a1.75 1.75 0 1 0 3.5 0a1.75 1.75 0 1 0 -3.5 0z"), P(0, 1.70f, "M8.6 15.4a4.8 4.8 0 0 1 0-6.8M15.4 8.6a4.8 4.8 0 0 1 0 6.8M5.9 18.1a8.6 8.6 0 0 1 0-12.2M18.1 5.9a8.6 8.6 0 0 1 0 12.2")) }
    val Recognize: ImageVector get() = g("Recognize", false, 0, false) { listOf(P(0, 1.70f, "M4 11v2M7.25 8.5v7M10.5 5.5v13M13.75 8.5v7M17 10v4M20 11.25v1.5")) }
    val Refresh: ImageVector get() = g("Refresh", false, 0, false) { listOf(P(0, 1.70f, "M19.5 12a7.5 7.5 0 1 1-2.2-5.3M17.3 3.2v3.5h-3.5")) }
    val Remove: ImageVector get() = g("Remove", false, 0, false) { listOf(P(0, 1.70f, "M5 12h14")) }
    val Repeat: ImageVector get() = g("Repeat", false, 0, false) { listOf(P(0, 1.70f, "M4.5 12v-2A2.5 2.5 0 0 1 7 7.5h12.5M17 5l2.5 2.5L17 10M19.5 12v2a2.5 2.5 0 0 1-2.5 2.5H4.5M7 19l-2.5-2.5L7 14")) }
    val Replay: ImageVector get() = g("Replay", false, 1, false) { listOf(P(2, 1.70f, "M5.5 12.5h1.5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M11.25 7.5h1.5a1 1 0 0 1 1 1v10a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-10a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M17 4.5h1.5a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z")) }
    val ReplayFilled: ImageVector get() = g("Replay", true, 1, false) { listOf(P(2, 1.70f, "M5.5 12.5h1.5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M11.25 7.5h1.5a1 1 0 0 1 1 1v10a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-10a1 1 0 0 1 1 -1z"), P(2, 1.70f, "M17 4.5h1.5a1 1 0 0 1 1 1v13a1 1 0 0 1 -1 1h-1.5a1 1 0 0 1 -1 -1v-13a1 1 0 0 1 1 -1z")) }
    val Romanize: ImageVector get() = g("Romanize", false, 0, false) { listOf(P(0, 1.70f, "M4.5 16.5 9 5l4.5 11.5M6.25 12.25h5.5M4 20h16M16.5 8.5 19 11l-2.5 2.5")) }
    val Rows: ImageVector get() = g("Rows", false, 0, false) { listOf(P(0, 1.70f, "M4 5h16M4 19h16"), P(0, 1.70f, "M5.5 8.5h13a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-13a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z")) }
    val Search: ImageVector get() = g("Search", false, 0, false) { listOf(P(0, 1.70f, "M4.5 10.75a6.25 6.25 0 1 0 12.5 0a6.25 6.25 0 1 0 -12.5 0z"), P(0, 1.70f, "M15.4 15.4 19.75 19.75")) }
    val SearchBold: ImageVector get() = g("SearchBold", false, 0, false) { listOf(P(0, 2.45f, "M4.5 10.75a6.25 6.25 0 1 0 12.5 0a6.25 6.25 0 1 0 -12.5 0z"), P(0, 2.45f, "M15.4 15.4 19.75 19.75")) }
    val Settings: ImageVector get() = g("Settings", false, 1, false) { listOf(P(0, 1.70f, "M4 8h8.5M16.5 8H20M4 16h3.5M11.5 16H20"), P(2, 1.70f, "M12.5 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), P(2, 1.70f, "M7.5 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z")) }
    val SettingsFilled: ImageVector get() = g("Settings", true, 1, false) { listOf(P(0, 1.70f, "M4 8h8.5M16.5 8H20M4 16h3.5M11.5 16H20"), P(2, 1.70f, "M12.5 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z"), P(2, 1.70f, "M7.5 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z")) }
    val Share: ImageVector get() = g("Share", false, 0, false) { listOf(P(0, 1.70f, "M12 15V4.5M8.25 8.25 12 4.5l3.75 3.75M7 11.5h-.5A1.5 1.5 0 0 0 5 13v5a1.5 1.5 0 0 0 1.5 1.5h11A1.5 1.5 0 0 0 19 18v-5a1.5 1.5 0 0 0-1.5-1.5H17")) }
    val Shuffle: ImageVector get() = g("Shuffle", false, 0, false) { listOf(P(0, 1.70f, "M4 7.5h2.6c1.7 0 2.7.8 3.6 2.1l3.6 4.8c.9 1.3 1.9 2.1 3.6 2.1H20M4 16.5h2.6c1.2 0 2-.4 2.7-1.1M14.7 8.6c.7-.7 1.5-1.1 2.7-1.1H20M17.5 5 20 7.5 17.5 10M17.5 14 20 16.5 17.5 19")) }
    val Signature: ImageVector get() = g("Signature", false, 0, false) { listOf(P(0, 1.70f, "M3.5 16.5c2.5-5 4.7-8.9 6.5-7.9 2 1.2-2.2 8.2.8 8.2 2 0 3-4 5.1-4 1.9 0 1.3 3.8 4.6 3.4M4 20h16")) }
    val SmartShuffle: ImageVector get() = g("SmartShuffle", false, 0, false) { listOf(P(0, 1.70f, "M4 7.5h2.6c1.7 0 2.7.8 3.6 2.1l3.6 4.8c.9 1.3 1.9 2.1 3.6 2.1H20M4 16.5h2.6c1.2 0 2-.4 2.7-1.1M14.7 8.6c.7-.7 1.5-1.1 2.7-1.1H20M17.5 5 20 7.5 17.5 10M17.5 14 20 16.5 17.5 19"), P(1, 1.70f, "M4.75 9.8c.2 1.2 1 2 2.2 2.2-1.2.2-2 1-2.2 2.2-.2-1.2-1-2-2.2-2.2 1.2-.2 2-1 2.2-2.2z")) }
    val Song: ImageVector get() = g("Song", false, 0, false) { listOf(P(0, 1.70f, "M6 17a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z"), P(0, 1.70f, "M11.5 17V4.5c2.6.4 5.1 1.9 6 4.6")) }
    val Sort: ImageVector get() = g("Sort", false, 0, true) { listOf(P(0, 1.70f, "M4.5 7h15M4.5 12h10M4.5 17h5")) }
    val Spatial: ImageVector get() = g("Spatial", false, 0, false) { listOf(P(1, 1.70f, "M10.25 12a1.75 1.75 0 1 0 3.5 0a1.75 1.75 0 1 0 -3.5 0z"), P(0, 1.70f, "M7 12a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z"), P(0, 1.70f, "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z")) }
    val Speaker: ImageVector get() = g("Speaker", false, 0, false) { listOf(P(0, 1.70f, "M8 3h8a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M9 14.25a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"), P(1, 1.70f, "M11 7.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")) }
    val Speed: ImageVector get() = g("Speed", false, 0, false) { listOf(P(0, 1.70f, "M4.75 17.5a8.25 8.25 0 1 1 14.5 0M12 14l3.75-4.5"), P(1, 1.70f, "M10.6 14a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z")) }
    val Star: ImageVector get() = g("Star", false, 2, false) { listOf(P(2, 1.70f, "M12 4.1l2.29 5.34 5.79.53-4.37 3.84 1.29 5.67L12 16.5l-5 2.98 1.29-5.67-4.37-3.84 5.79-.53z")) }
    val StarFilled: ImageVector get() = g("Star", true, 2, false) { listOf(P(2, 1.70f, "M12 4.1l2.29 5.34 5.79.53-4.37 3.84 1.29 5.67L12 16.5l-5 2.98 1.29-5.67-4.37-3.84 5.79-.53z")) }
    val Stats: ImageVector get() = g("Stats", false, 0, false) { listOf(P(0, 1.70f, "M3.5 12h3.25l2-5 3.5 10 2.5-7 1.5 2h4.25")) }
    val Sun: ImageVector get() = g("Sun", false, 0, false) { listOf(P(0, 1.70f, "M8.25 12a3.75 3.75 0 1 0 7.5 0a3.75 3.75 0 1 0 -7.5 0z"), P(0, 1.70f, "M12 3.5v1.75M12 18.75v1.75M3.5 12h1.75M18.75 12h1.75M5.99 5.99l1.24 1.24M16.77 16.77l1.24 1.24M5.99 18.01l1.24-1.24M16.77 7.23l1.24-1.24")) }
    val SwapVertical: ImageVector get() = g("SwapVertical", false, 0, false) { listOf(P(0, 1.70f, "M8 19.5V4.75M4.5 8.25 8 4.75l3.5 3.5M16 4.5v14.75M12.5 15.75l3.5 3.5 3.5-3.5")) }
    val Sync: ImageVector get() = g("Sync", false, 0, false) { listOf(P(0, 1.70f, "M4.5 12a7.5 7.5 0 0 1 13.1-5M17.6 3.5V7h-3.5M19.5 12a7.5 7.5 0 0 1-13.1 5M6.4 20.5V17h3.5")) }
    val SyncOff: ImageVector get() = g("SyncOff", false, 0, false) { listOf(P(0, 1.70f, "M4.5 12a7.5 7.5 0 0 1 13.1-5M17.6 3.5V7h-3.5M19.5 12a7.5 7.5 0 0 1-13.1 5M6.4 20.5V17h3.5M4 4l16 16")) }
    val Tag: ImageVector get() = g("Tag", false, 0, true) { listOf(P(0, 1.70f, "M3.5 11.4V5a1.5 1.5 0 0 1 1.5-1.5h6.4a1.5 1.5 0 0 1 1.06.44l8 8a1.5 1.5 0 0 1 0 2.12l-6.4 6.4a1.5 1.5 0 0 1-2.12 0l-8-8a1.5 1.5 0 0 1-.44-1.06z"), P(0, 1.70f, "M6.5 8a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z")) }
    val ThumbDown: ImageVector get() = g("ThumbDown", false, 2, false) { listOf(P(2, 1.70f, "M16.5 13.5V4.7h2a1.5 1.5 0 0 1 1.5 1.5V12a1.5 1.5 0 0 1-1.5 1.5z"), P(2, 1.70f, "M16.5 13.5l-3.6 6a1.3 1.3 0 0 1-2.4-.9l.7-3.6H6a1.75 1.75 0 0 1-1.7-2.1l1.3-6.6a2 2 0 0 1 2-1.6h8.9")) }
    val ThumbDownFilled: ImageVector get() = g("ThumbDown", true, 2, false) { listOf(P(2, 1.70f, "M16.5 13.5V4.7h2a1.5 1.5 0 0 1 1.5 1.5V12a1.5 1.5 0 0 1-1.5 1.5z"), P(2, 1.70f, "M16.5 13.5l-3.6 6a1.3 1.3 0 0 1-2.4-.9l.7-3.6H6a1.75 1.75 0 0 1-1.7-2.1l1.3-6.6a2 2 0 0 1 2-1.6h8.9")) }
    val Timer: ImageVector get() = g("Timer", false, 0, false) { listOf(P(0, 1.70f, "M4.75 13.5a7.25 7.25 0 1 0 14.5 0a7.25 7.25 0 1 0 -14.5 0z"), P(0, 1.70f, "M10 3h4M12 13.5V9.5M18 7.5l1.25-1.25")) }
    val Touch: ImageVector get() = g("Touch", false, 0, false) { listOf(P(0, 1.70f, "M8.5 15a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z"), P(0, 1.70f, "M7.5 9.5a6.5 6.5 0 0 1 9 0M4.5 6.5a10.5 10.5 0 0 1 15 0")) }
    val Translate: ImageVector get() = g("Translate", false, 0, false) { listOf(P(0, 1.70f, "M3.5 6.5H13M8.25 4v2.5M11.4 6.5c-.6 4-3.4 7.3-6.9 8.9M6.4 9.6c1.4 2.4 3.4 4 5.6 4.9M13 20.5l3.8-9.5 3.8 9.5M14.4 17.3h4.8")) }
    val TrendingDown: ImageVector get() = g("TrendingDown", false, 0, true) { listOf(P(0, 1.70f, "M3.5 7.5l5.5 5.5 4-4 7.5 7.5M15 16.5h5.5V11")) }
    val TrendingUp: ImageVector get() = g("TrendingUp", false, 0, true) { listOf(P(0, 1.70f, "M3.5 16.5l5.5-5.5 4 4 7.5-7.5M15 7.5h5.5V13")) }
    val Turntable: ImageVector get() = g("Turntable", false, 1, false) { listOf(P(2, 1.70f, "M3.5 13.5a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0z"), P(0, 1.70f, "M8 13.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"), P(1, 1.70f, "M10.1 13.5a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z"), P(0, 1.70f, "M17.5 3.5 20 6l-3.2 5.6")) }
    val TurntableFilled: ImageVector get() = g("Turntable", true, 1, false) { listOf(P(2, 1.70f, "M3.5 13.5a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0z"), P(0, 1.70f, "M8 13.5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"), P(1, 1.70f, "M10.1 13.5a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z"), P(0, 1.70f, "M17.5 3.5 20 6l-3.2 5.6")) }
    val Tv: ImageVector get() = g("Tv", false, 0, false) { listOf(P(0, 1.70f, "M4.75 4.5h14.5a2 2 0 0 1 2 2v8.5a2 2 0 0 1 -2 2h-14.5a2 2 0 0 1 -2 -2v-8.5a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M8.5 20.25h7")) }
    val Undo: ImageVector get() = g("Undo", false, 0, true) { listOf(P(0, 1.70f, "M8.5 13.5 4 9l4.5-4.5"), P(0, 1.70f, "M4 9h10a5.5 5.5 0 0 1 0 11h-3")) }
    val Update: ImageVector get() = g("Update", false, 0, false) { listOf(P(0, 1.70f, "M8.5 3h7a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-7a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z"), P(0, 1.70f, "M12 7.5V14M9.5 11.5 12 14l2.5-2.5")) }
    val Upload: ImageVector get() = g("Upload", false, 0, false) { listOf(P(0, 1.70f, "M12 15.25V4.5M7.75 8.75 12 4.5l4.25 4.25M5 19.5h14")) }
    val Usb: ImageVector get() = g("Usb", false, 0, false) { listOf(P(0, 1.70f, "M9 8.5h6a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-6a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z"), P(0, 1.70f, "M10.25 8.5v-4M13.75 8.5v-4M12 15.5v5")) }
    val Video: ImageVector get() = g("Video", false, 0, false) { listOf(P(0, 1.70f, "M5.75 6h7.5a2.25 2.25 0 0 1 2.25 2.25v7.5a2.25 2.25 0 0 1 -2.25 2.25h-7.5a2.25 2.25 0 0 1 -2.25 -2.25v-7.5a2.25 2.25 0 0 1 2.25 -2.25z"), P(0, 1.70f, "M15.5 10.25l4.2-2.45a.55.55 0 0 1 .8.48v7.44a.55.55 0 0 1-.8.48l-4.2-2.45")) }
    val Visible: ImageVector get() = g("Visible", false, 0, false) { listOf(P(0, 1.70f, "M2.75 12C5 7.75 8.25 6 12 6s7 1.75 9.25 6c-2.25 4.25-5.5 6-9.25 6s-7-1.75-9.25-6z"), P(0, 1.70f, "M9.25 12a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z")) }
    val VolumeDown: ImageVector get() = g("VolumeDown", false, 0, true) { listOf(P(0, 1.70f, "M4.5 9.5h2.75L11 6.25v11.5L7.25 14.5H4.5a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1zM14.5 9.5a3.5 3.5 0 0 1 0 5")) }
    val VolumeOff: ImageVector get() = g("VolumeOff", false, 0, true) { listOf(P(0, 1.70f, "M4.5 9.5h2.75L11 6.25v11.5L7.25 14.5H4.5a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1zM15 9.5l5 5M20 9.5l-5 5")) }
    val VolumeUp: ImageVector get() = g("VolumeUp", false, 0, true) { listOf(P(0, 1.70f, "M4.5 9.5h2.75L11 6.25v11.5L7.25 14.5H4.5a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1zM14.5 9.5a3.5 3.5 0 0 1 0 5M17 7a7 7 0 0 1 0 10")) }
}
