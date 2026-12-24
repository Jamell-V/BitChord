package com.music.bitchord.ui.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.MeshPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Audiomix: the Library card's designs. 0 is the original card; 1..20 are the new ones,
 * picked in Settings. Each is a background, an optional pattern over it, and how the
 * lettering is set on top.
 */
internal data class CardLook(
    val name: String,
    /** 0 the cover's mesh, 1 a fixed gradient, 2 the cover photo, 3 the cover frosted, 4 glows on a dark base, 5 the cover's two strongest colours. */
    val bg: Int,
    val colors: List<Color> = emptyList(),
    /** 0 none, 1 fine lines, 2 waves, 3 vinyl grooves, 4 dots, 5 retro bands, 6 carbon weave, 7 ticket perforation, 8 metal shine, 9 holographic sheen. */
    val pattern: Int = 0,
    /** The lettering's colour. Dark lettering drops the embossed shadow. */
    val ink: Color = Color.White,
    val serif: Boolean = false,
    /** The figure large and centred, the rest around it. */
    val centred: Boolean = false,
    val border: Color? = null,
    /** A soft neon halo on the figure. */
    val glow: Color? = null,
) {
    val darkInk: Boolean get() = ink.red + ink.green + ink.blue < 1.2f
}

internal val CardLooks: List<CardLook> = listOf(
    CardLook("Original", bg = 0),
    CardLook("Obsidian", bg = 1, colors = listOf(Color(0xFF0B0B0E), Color(0xFF1C1C22), Color(0xFF2A2A31)), pattern = 1, ink = Color(0xFFE9D7A6)),
    CardLook("Gold Reserve", bg = 1, colors = listOf(Color(0xFF7A5A22), Color(0xFFE3C27A), Color(0xFF9C7A35)), pattern = 8, ink = Color(0xFF2A1E0B)),
    CardLook("Platinum", bg = 1, colors = listOf(Color(0xFF9EA3AB), Color(0xFFF4F5F7), Color(0xFFB9BDC4)), pattern = 8, ink = Color(0xFF23262B)),
    CardLook("Rose Gold", bg = 1, colors = listOf(Color(0xFFB76E79), Color(0xFFF1C6B8), Color(0xFFC98A8A)), pattern = 8, ink = Color(0xFF4A2228)),
    CardLook("Aurora", bg = 4, colors = listOf(Color(0xFF070B26), Color(0xFF2EE59D), Color(0xFF8A5CFF), Color(0xFF2C7BFF))),
    CardLook("Sunset", bg = 1, colors = listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B), Color(0xFF6A3093)), pattern = 2),
    CardLook("Deep Ocean", bg = 1, colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)), pattern = 2),
    CardLook("Emerald", bg = 1, colors = listOf(Color(0xFF062A20), Color(0xFF0E4D3A), Color(0xFF1E6F50)), pattern = 1, ink = Color(0xFFF0D28A), serif = true),
    CardLook("Cover Photo", bg = 2),
    CardLook("Frosted Glass", bg = 3, border = Color.White.copy(alpha = 0.45f)),
    CardLook("Vinyl", bg = 1, colors = listOf(Color(0xFF0A0A0A), Color(0xFF161616), Color(0xFF0A0A0A)), pattern = 3),
    CardLook("Neon Night", bg = 1, colors = listOf(Color(0xFF0D0221), Color(0xFF1A0540), Color(0xFF0D0221)), border = Color(0xFFFF2BD6), glow = Color(0xFF00E5FF), centred = true),
    CardLook("Ticket", bg = 1, colors = listOf(Color(0xFFF6EEDF), Color(0xFFF1E6D2), Color(0xFFEADCC2)), pattern = 7, ink = Color(0xFF3A2A1A), serif = true),
    CardLook("Minimal White", bg = 1, colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F6F6), Color(0xFFEDEDED)), ink = Color(0xFF111111), border = Color(0x22000000), centred = true),
    CardLook("Retro 70s", bg = 1, colors = listOf(Color(0xFF3B2416), Color(0xFF3B2416), Color(0xFF3B2416)), pattern = 5, ink = Color(0xFFFFE8C2)),
    CardLook("Holographic", bg = 1, colors = listOf(Color(0xFFFBD3E9), Color(0xFFBBE7FF), Color(0xFFFFF4C2), Color(0xFFD9C8FF)), pattern = 9, ink = Color(0xFF2B2540)),
    CardLook("Carbon", bg = 1, colors = listOf(Color(0xFF141414), Color(0xFF1E1E1E), Color(0xFF141414)), pattern = 6, ink = Color(0xFFD8D8D8)),
    CardLook("Cover Duotone", bg = 5, centred = true),
    CardLook("Lavender Dream", bg = 1, colors = listOf(Color(0xFFA18CD1), Color(0xFFFBC2EB)), pattern = 4),
    CardLook("Midnight Blue", bg = 1, colors = listOf(Color(0xFF0B1A3A), Color(0xFF13285A), Color(0xFF0B1A3A)), pattern = 1, ink = Color(0xFFC9D6FF), serif = true, border = Color(0x33C9D6FF)),
    CardLook("Goal Glass", bg = 6),
)

/** The background, pattern and frame of one design, behind the card's lettering. */
@Composable
internal fun CardLookBackdrop(look: CardLook, palette: MeshPalette, artworkUrl: String?, trackKey: Any?) {
    when (look.bg) {
        0 -> {
            MeshGradientBackground(palette = palette, trackKey = trackKey, blurRadius = 34.dp, animated = false)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.18f), 0.55f to Color.Black.copy(alpha = 0.30f), 1f to Color.Black.copy(alpha = 0.55f))))
        }
        2 -> {
            AsyncImage(model = artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.25f), 0.5f to Color.Black.copy(alpha = 0.15f), 1f to Color.Black.copy(alpha = 0.75f))))
        }
        3 -> {
            AsyncImage(model = artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(26.dp))
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.25f)))))
        }
        4 -> Box(
            Modifier.fillMaxSize().background(look.colors.first()).drawBehind {
                val glows = look.colors.drop(1)
                val spots = listOf(Offset(size.width * 0.15f, size.height * 0.2f), Offset(size.width * 0.85f, size.height * 0.35f), Offset(size.width * 0.5f, size.height * 1.05f))
                glows.forEachIndexed { i, c ->
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.75f), Color.Transparent), center = spots[i % 3], radius = size.width * 0.55f), radius = size.width * 0.55f, center = spots[i % 3])
                }
            },
        )
        5 -> {
            val cs = palette.colors
            val a = cs.getOrElse(0) { Color(0xFF444444) }
            val b = cs.getOrElse(2) { cs.getOrElse(1) { Color(0xFF222222) } }
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(a, Color.Black, 0.25f), lerp(b, Color.Black, 0.45f)))))
        }
        else -> Box(Modifier.fillMaxSize().background(Brush.linearGradient(look.colors.ifEmpty { listOf(Color.DarkGray, Color.Black) })))
    }
    if (look.pattern != 0) {
        val accent = palette.colors.firstOrNull() ?: Color(0xFFB0845A)
        Box(Modifier.fillMaxSize().drawBehind { drawCardPattern(look, accent) })
    }
    look.border?.let { Box(Modifier.fillMaxSize().border(if (look.glow != null) 2.dp else 1.dp, it, CardLookShape)) }
}

internal val CardLookShape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)

private fun DrawScope.drawCardPattern(look: CardLook, accent: Color) {
    val w = size.width
    val h = size.height
    val line = if (look.darkInk) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.06f)
    when (look.pattern) {
        1 -> { // Fine diagonal lines.
            val step = 9.dp.toPx()
            var x = -h
            while (x < w) {
                drawLine(line, Offset(x, h), Offset(x + h, 0f), strokeWidth = 1f)
                x += step
            }
        }
        2 -> { // Soft waves across the foot.
            for (k in 0 until 5) {
                val p = Path()
                val base = h * (0.55f + k * 0.1f)
                p.moveTo(0f, base)
                var x = 0f
                while (x <= w) {
                    p.lineTo(x, base + sin(x / w * 2f * PI.toFloat() * 1.5f + k) * h * 0.04f)
                    x += 6f
                }
                drawPath(p, Color.White.copy(alpha = 0.10f - k * 0.015f), style = Stroke(width = 1.5.dp.toPx()))
            }
        }
        3 -> { // Vinyl grooves, with a label in the cover's colour.
            val c = Offset(w * 0.98f, h * 0.5f)
            var r = h * 0.18f
            while (r < h * 0.95f) {
                drawCircle(Color.White.copy(alpha = 0.05f), radius = r, center = c, style = Stroke(1f))
                r += 3.dp.toPx()
            }
            drawCircle(accent, radius = h * 0.16f, center = c)
            drawCircle(Color.Black, radius = h * 0.025f, center = c)
        }
        4 -> { // Dots.
            val step = 14.dp.toPx()
            var y = step / 2
            while (y < h) {
                var x = step / 2
                while (x < w) {
                    drawCircle(Color.White.copy(alpha = 0.16f), radius = 1.4.dp.toPx(), center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        5 -> { // Retro bands.
            val bands = listOf(Color(0xFFE85D24), Color(0xFFF29E38), Color(0xFFF6C85F), Color(0xFF9C4A1A))
            // Thin bands across the middle, in the gap between the figure and the name.
            val bh = h * 0.034f
            bands.forEachIndexed { i, c ->
                val y = h * 0.615f + i * bh
                drawRect(c, topLeft = Offset(0f, y), size = Size(w, bh * 0.8f))
            }
        }
        6 -> { // Carbon weave.
            val s = 6.dp.toPx()
            var y = 0f
            var row = 0
            while (y < h) {
                var x = 0f
                var col = 0
                while (x < w) {
                    val lit = (row + col) % 2 == 0
                    drawRect(
                        Brush.verticalGradient(
                            if (lit) listOf(Color.White.copy(alpha = 0.07f), Color.Transparent) else listOf(Color.Transparent, Color.White.copy(alpha = 0.04f)),
                            startY = y, endY = y + s,
                        ),
                        topLeft = Offset(x, y), size = Size(s, s),
                    )
                    x += s; col++
                }
                y += s; row++
            }
        }
        7 -> { // A ticket's tear-off line.
            val x = w * 0.74f
            var y = 8.dp.toPx()
            while (y < h - 8.dp.toPx()) {
                drawCircle(Color.Black.copy(alpha = 0.18f), radius = 1.6.dp.toPx(), center = Offset(x, y))
                y += 7.dp.toPx()
            }
        }
        8 -> { // A sweep of light across brushed metal.
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent), start = Offset(w * 0.25f, 0f), end = Offset(w * 0.65f, h)))
            val step = 2.dp.toPx()
            var y = 0f
            while (y < h) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
        }
        9 -> { // A holographic sheen.
            drawRect(Brush.linearGradient(listOf(Color(0x55FF9AD5), Color(0x5582F7FF), Color(0x55FFF59A), Color(0x55B79AFF), Color(0x55FF9AD5)), start = Offset(0f, 0f), end = Offset(w, h)))
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent), start = Offset(w * 0.35f, 0f), end = Offset(w * 0.6f, h)))
        }
    }
}

/** The designs' names, in order, for the Settings picker. */
val ReplayCardLookNames: List<String> get() = CardLooks.map { it.name }

/** Audiomix: the Goal glass design's index in [CardLooks]; the default card. */
const val GOAL_GLASS_LOOK = 21

/**
 * Audiomix: the Goal glass card. Colour blobs from the cover behind a pane of frosted
 * glass; on the minutes card, the road to 60,000 minutes with a progress bar and how long
 * the rest would take at this pace; on the others, the card's own figure.
 */
@Composable
internal fun GoalGlassCard(
    label: String,
    value: String,
    detail: String?,
    palette: MeshPalette,
    holder: String,
    memberSince: String?,
    goalMinutes: Long?,
    logo: androidx.compose.ui.graphics.painter.Painter?,
) {
    val cs = palette.colors
    val c1 = cs.getOrElse(0) { Color(0xFF60A5FA) }
    val c2 = cs.getOrElse(1) { Color(0xFFF472B6) }
    val c3 = cs.getOrElse(2) { Color(0xFFA5F3FC) }
    // Audiomix: alive: the blobs drift and breathe behind the glass, and a sheen sweeps across it.
    val live = androidx.compose.animation.core.rememberInfiniteTransition(label = "goalGlass")
    val drift by live.animateFloat(
        0f, (2 * PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(14_000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "drift",
    )
    val sheen by live.animateFloat(
        -0.6f, 1.6f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(4_200, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        label = "sheen",
    )
    // Clean and see-through: a frosted white card with soft pools of the cover's colours
    // drifting slowly across it, drawn as gradients so their edges melt away.
    val pageLight = androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue > 1.5f }
    val ink = if (pageLight) Color(0xFF17171C) else Color.White
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(if (pageLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f))
            .drawBehind {
                val cw = size.width
                val ch = size.height
                fun pool(c: Color, r: Float, x: Float, y: Float, k: Int) {
                    val center = Offset(
                        cw * (x + 0.10f * kotlin.math.cos(drift + k * 2.1f)),
                        ch * (y + 0.16f * kotlin.math.sin(drift * (1f + k * 0.25f) + k)),
                    )
                    drawCircle(
                        Brush.radialGradient(listOf(soften(c).copy(alpha = 0.55f), soften(c).copy(alpha = 0f)), center, cw * r),
                        radius = cw * r, center = center,
                    )
                }
                pool(c1, 0.55f, 0.15f, 0.20f, 0)
                pool(c2, 0.50f, 0.85f, 0.70f, 1)
                pool(c3, 0.40f, 0.50f, 1.00f, 2)
                // Light sweeping across the glass.
                val x = cw * sheen
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent), start = Offset(x - cw * 0.2f, 0f), end = Offset(x + cw * 0.2f, ch)))
            }
            .border(1.dp, Color.White.copy(alpha = 0.7f), androidx.compose.foundation.shape.RoundedCornerShape(20.dp)),
    ) {
        val mono = androidx.compose.ui.text.TextStyle(
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontWeight = androidx.compose.ui.text.font.FontWeight.W700,
            fontSize = 11.sp, letterSpacing = 1.6.sp, color = ink,
        )
        val cap = androidx.compose.ui.text.TextStyle(
            fontWeight = androidx.compose.ui.text.font.FontWeight.W800,
            fontSize = 8.5.sp, letterSpacing = 1.8.sp, color = ink.copy(alpha = 0.7f),
        )
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp)) {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.material3.Text(
                    (if (goalMinutes != null) "ROAD TO ${"%,d".format(GOAL)} MINUTES" else label.uppercase()),
                    style = cap, modifier = Modifier.weight(1f),
                )
                if (logo != null) {
                    // The Audiomix mark on a small glass chip of its own.
                    Box(
                        Modifier
                            .size(30.dp)
                            .background(Color.White.copy(alpha = 0.18f), androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                            .padding(4.dp),
                    ) {
                        androidx.compose.foundation.Image(logo, contentDescription = "Audiomix", modifier = Modifier.fillMaxSize())
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(0.6f))
            if (goalMinutes != null) {
                val pct = (goalMinutes * 100f / GOAL).coerceIn(0f, 100f)
                val pctText = if (pct < 10f) "%.1f%%".format(pct).replace(".0%", "%") else "${pct.toInt()}%"
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Text(pctText, color = ink, fontSize = 40.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.W900, letterSpacing = (-1).sp)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
                    androidx.compose.material3.Text(
                        "${"%,d".format(goalMinutes)} done\n${"%,d".format((GOAL - goalMinutes).coerceAtLeast(0))} to go",
                        color = ink.copy(alpha = 0.75f), fontSize = 11.sp, lineHeight = 14.sp,
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(10.dp).background(ink.copy(alpha = 0.10f), androidx.compose.foundation.shape.CircleShape)) {
                    Box(
                        Modifier
                            .fillMaxWidth((pct / 100f).coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(saturate(c1), saturate(c2))), androidx.compose.foundation.shape.CircleShape),
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(paceLine(goalMinutes, memberSince).uppercase(), style = cap)
            } else {
                androidx.compose.material3.Text(value, color = ink, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.W900, maxLines = 2)
                if (detail != null) androidx.compose.material3.Text(detail, color = ink.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            androidx.compose.foundation.layout.Row {
                androidx.compose.material3.Text(holder.uppercase(), style = mono, maxLines = 1, modifier = Modifier.weight(1f))
                if (memberSince != null) androidx.compose.material3.Text(memberSince, style = mono)
            }
        }
    }
}

private const val GOAL = 60_000L

/** A cover colour, made light and airy for the glass. */
private fun soften(c: Color): Color = lerp(saturate(c), Color.White, 0.15f)

private fun saturate(c: Color): Color {
    val max = maxOf(c.red, c.green, c.blue)
    if (max <= 0.01f) return Color(0xFF6D7DFF)
    // Lifted to full brightness so the blobs glow, whatever the cover.
    return Color(c.red / max, c.green / max, c.blue / max)
}

/** "About 4 years at your pace", from the minutes so far and the month listening began. */
private fun paceLine(minutes: Long, memberSince: String?): String {
    val parts = memberSince?.split("/")
    val start = runCatching { java.time.LocalDate.of(2000 + parts!![1].toInt(), parts[0].toInt(), 1) }.getOrNull()
    val days = start?.let { java.time.temporal.ChronoUnit.DAYS.between(it, java.time.LocalDate.now()).coerceAtLeast(1) } ?: 30L
    val perDay = minutes.toFloat() / days
    if (perDay <= 0f) return "Press play to start the road"
    val left = (GOAL - minutes).coerceAtLeast(0) / perDay
    return when {
        left <= 0f -> "Goal reached"
        left < 60f -> "About ${left.toInt().coerceAtLeast(1)} days at your pace"
        left < 700f -> "About ${(left / 30f).toInt().coerceAtLeast(1)} months at your pace"
        else -> "About ${(left / 365f).toInt()} years at your pace"
    }
}
