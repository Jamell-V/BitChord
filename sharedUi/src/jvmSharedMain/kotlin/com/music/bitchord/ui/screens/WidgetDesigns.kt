package com.music.bitchord.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.components.PAGE_GUTTER

/** The last song the widget showed, so it keeps its cover and words when nothing is playing. */
internal var lastWidgetSong: Song? = null

/** Names of the widget designs, in the order of the picture: 0 is the original cover fade. */
internal val WidgetDesignNames = listOf(
    "Cover fade", "Glassmorphism", "Minimal dark", "Aurora glow", "Tactile glass",
    "Full artwork", "Soft light", "Neon synth", "Vinyl modern", "Compact pill",
    "Luxury gold", "Frosted bevel", "Waveform glow",
)

/** Where a finger is on the bar while it is held; null when it is not. */
internal class SeekState {
    var drag by mutableStateOf<Float?>(null)
}

/** Tap or drag along a bar to jump there; [onSeek] gets the position as 0..1 when the finger lifts. */
@Composable
internal fun Modifier.seekable(state: SeekState, onSeek: (Float) -> Unit): Modifier {
    val current by rememberUpdatedState(onSeek)
    return this
        .pointerInput(Unit) {
            detectTapGestures { o -> current((o.x / size.width).coerceIn(0f, 1f)) }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { o -> state.drag = (o.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = {
                    state.drag?.let { current(it) }
                    state.drag = null
                },
                onDragCancel = { state.drag = null },
            ) { change, _ -> state.drag = (change.position.x / size.width).coerceIn(0f, 1f) }
        }
}

private class WSpec(
    val bg: Brush,
    val border: Color,
    val ink: Color,
    val sub: Color,
    val barA: Color,
    val barB: Color,
    val track: Color,
    val playBg: Color,
    val playIcon: Color,
    val playRing: Color?,
    val wave: Boolean,
    val light: Boolean,
    val natural: Int,
    val glow: Boolean = false,
    val borderBrush: Brush? = null,
)

private fun v(a: Long, b: Long) = Brush.verticalGradient(listOf(Color(a), Color(b)))

private fun widgetSpec(style: Int, tint: Color, tint2: Color): WSpec = when (style) {
    1 -> WSpec(v(0xFF8793A3, 0xFF6F7B8D), Color.White.copy(alpha = 0.40f), Color.White, Color.White.copy(alpha = 0.75f),
        Color(0xFF55D6FF), Color(0xFFB07CFF), Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.18f), Color.White, Color.White.copy(alpha = 0.5f),
        wave = false, light = false, natural = 212, glow = true)
    2 -> WSpec(v(0xFF0E0E10, 0xFF17171A), Color.White.copy(alpha = 0.16f), Color.White, Color(0xFF9A9AA2),
        Color(0xFF4ADE80), Color(0xFF4ADE80), Color(0xFF2B2B30), Color.Transparent, Color.White, Color(0xFF4ADE80),
        wave = false, light = false, natural = 212)
    3 -> WSpec(Brush.linearGradient(listOf(Color(0xFF2E3DA8), Color(0xFF6A3FC4), Color(0xFFD0508F))), Color.White.copy(alpha = 0.28f), Color.White, Color.White.copy(alpha = 0.8f),
        Color(0xFF7FE7FF), Color(0xFFFF8BD0), Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.22f), Color.White, Color.White.copy(alpha = 0.6f),
        wave = true, light = false, natural = 212)
    4 -> WSpec(v(0xFFF7F8FA, 0xFFD8DDE5), Color.White, Color(0xFF2A2E35), Color(0xFF6B717B),
        Color(0xFF7F8793), Color(0xFF5B626E), Color(0xFFC3C9D3), Color.White, Color(0xFF2A2E35), Color(0xFFB7BEC9),
        wave = false, light = true, natural = 212)
    5 -> WSpec(v(0xFF6D7684, 0xFF4F5663), Color.White.copy(alpha = 0.35f), Color.White, Color.White.copy(alpha = 0.78f),
        Color(0xFF4ADE80), Color(0xFF4ADE80), Color.White.copy(alpha = 0.3f), Color.Transparent, Color.White, null,
        wave = false, light = false, natural = 212)
    6 -> WSpec(v(0xFFFFFFFF, 0xFFF1F3F6), Color.Black.copy(alpha = 0.08f), Color(0xFF1B1D22), Color(0xFF6B7280),
        Color(0xFF3DBE74), Color(0xFF3DBE74), Color(0xFFE2E5EA), Color.Transparent, Color(0xFF1B1D22), null,
        wave = false, light = true, natural = 212)
    7 -> WSpec(v(0xFF17143F, 0xFF281C5C), Color(0xFF35E0FF), Color.White, Color(0xFFB9B2E8),
        Color(0xFF35E0FF), Color(0xFFFF4FD8), Color.White.copy(alpha = 0.16f), Color(0x3335E0FF), Color.White, Color(0xFF35E0FF),
        wave = true, light = false, natural = 212,
        borderBrush = Brush.linearGradient(listOf(Color(0xFF35E0FF), Color(0xFFFF4FD8))))
    8 -> WSpec(v(0xFF8793A3, 0xFF707C8D), Color.White.copy(alpha = 0.35f), Color.White, Color.White.copy(alpha = 0.75f),
        Color(0xFFE8B98A), Color(0xFFE8B98A), Color.White.copy(alpha = 0.28f), Color.Transparent, Color.White, null,
        wave = false, light = false, natural = 190)
    9 -> WSpec(v(0xFF8D98A8, 0xFF788496), Color.White.copy(alpha = 0.40f), Color.White, Color.White.copy(alpha = 0.78f),
        Color.White, Color.White, Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.22f), Color.White, null,
        wave = true, light = false, natural = 126)
    10 -> WSpec(v(0xFF14120F, 0xFF1F1B14), Color(0xFFC9A66B), Color(0xFFE2C48B), Color(0xFFB39968),
        Color(0xFFC9A66B), Color(0xFFE6CB92), Color(0xFF3A3326), Color.Transparent, Color(0xFFE2C48B), null,
        wave = false, light = false, natural = 212)
    11 -> WSpec(v(0xFFEEF0F4, 0xFFC6CCD6), Color.White, Color(0xFF2A2E35), Color(0xFF666C77),
        Color(0xFF7B8390), Color(0xFF5B626E), Color(0xFFB4BBC6), Color.White, Color(0xFF2A2E35), Color(0xFFFFFFFF),
        wave = false, light = true, natural = 212)
    else -> WSpec(v(0xFF8A94A4, 0xFF727D8F), Color.White.copy(alpha = 0.38f), Color.White, Color.White.copy(alpha = 0.78f),
        Color(0xFF55D6FF), Color(0xFFFFA45C), Color.White.copy(alpha = 0.26f), Color.Transparent, Color.White, null,
        wave = true, light = false, natural = 212, glow = true)
}

private fun DrawScope.drawWave(f: Float, a: Color, b: Color, track: Color) {
    val bars = 46
    val slot = size.width / bars
    val cy = size.height / 2f
    for (i in 0 until bars) {
        val x = slot * i + slot / 2f
        val amp = 0.25f + 0.75f * kotlin.math.abs(kotlin.math.sin(i * 0.7f) * kotlin.math.cos(i * 0.31f + 1f))
        val h = size.height * 0.92f * amp
        val c = if (x / size.width <= f) lerp(a, b, i / bars.toFloat()) else track
        drawLine(c, Offset(x, cy - h / 2f), Offset(x, cy + h / 2f), strokeWidth = slot * 0.52f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawPlain(f: Float, a: Color, b: Color, track: Color, thumb: Color) {
    val t = 4.dp.toPx()
    val cy = size.height / 2f
    val head = (size.width * f).coerceIn(t, size.width)
    drawLine(track, Offset(t / 2f, cy), Offset(size.width - t / 2f, cy), strokeWidth = t, cap = StrokeCap.Round)
    drawLine(
        Brush.horizontalGradient(listOf(a, b), startX = 0f, endX = size.width.coerceAtLeast(1f)),
        Offset(t / 2f, cy), Offset(head, cy), strokeWidth = t, cap = StrokeCap.Round,
    )
    drawCircle(thumb, 6.dp.toPx(), Offset(head, cy))
}

/** Loads the player's cover while the widget shows it, so opening the player is instant. */
@Composable
internal fun PrefetchPlayerCover(url: String?) {
    val ctx = coil3.compose.LocalPlatformContext.current
    LaunchedEffect(url) { com.music.bitchord.ui.player.prefetchPlayerCover(ctx, url) }
}

@Composable
private fun WidgetCover(url: String?, size: Dp, corner: Dp, a: Color, b: Color) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(corner)).background(Brush.linearGradient(listOf(a, b))),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun WidgetBar(spec: WSpec, player: com.music.bitchord.ui.YearPlayerControls?, height: Dp = 30.dp) {
    val seek = remember { SeekState() }
    val chosen by com.music.bitchord.ui.Customize.yearProgress.collectAsState()
    if (chosen != 12 && chosen != 4) {
        // A bar picked in Settings → Widget → Progress bar replaces the design's own.
        YearProgressBar(
            chosen,
            { seek.drag ?: player?.progress?.invoke() ?: 0f },
            spec.barA,
            Modifier.seekable(seek) { player?.onSeek?.invoke(it) },
            spec.track,
        )
        return
    }
    if (chosen == 4) return
    Canvas(
        Modifier.fillMaxWidth().height(height).seekable(seek) { player?.onSeek?.invoke(it) },
    ) {
        val f = (seek.drag ?: player?.progress?.invoke() ?: 0f).coerceIn(0f, 1f)
        if (spec.wave) drawWave(f, spec.barA, spec.barB, spec.track)
        else drawPlain(f, spec.barA, spec.barB, spec.track, if (spec.light) Color.White else spec.ink)
    }
}

@Composable
private fun WidgetTimes(spec: WSpec, player: com.music.bitchord.ui.YearPlayerControls?) {
    if (player == null) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(player.elapsedLabel(), style = MaterialTheme.typography.labelMedium, color = spec.sub)
        Text(player.endLabel(), style = MaterialTheme.typography.labelMedium, color = spec.sub)
    }
}

/**
 * The buttons: play in the middle with back and next beside it, the heart at the
 * far end, and one mode button at the other that is shuffle, repeat or infinity —
 * a tap switches that mode on or off, a hold changes which of the three it is.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WidgetControls(
    ink: Color,
    accent: Color,
    playBg: Color,
    playIcon: Color,
    playRing: Color?,
    song: Song?,
    playing: Boolean,
    player: com.music.bitchord.ui.YearPlayerControls?,
    compact: Boolean = false,
) {
    val kind by com.music.bitchord.ui.Customize.widgetModeKind.collectAsState()
    val modeOn = player?.modeActive?.invoke(kind) ?: false
    val hh by com.music.bitchord.ui.Customize.widgetHeight.collectAsState()
    val sc = if (compact) 1f else (hh / 400f).coerceIn(1.1f, 1.7f)
    val side = if (compact) 36.dp else (46f * sc).dp
    val playSize = if (compact) 46.dp else (58f * sc).dp
    Box(Modifier.fillMaxWidth().height(playSize)) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(side)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = { player?.onMode?.invoke(kind) },
                    onLongClick = { com.music.bitchord.ui.Customize.widgetModeKind.value = (kind + 1) % 3 },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when (kind) {
                    0 -> com.music.bitchord.ui.icons.BitChordIcons.Shuffle
                    1 -> com.music.bitchord.ui.icons.PrismGlyphs.Repeat
                    else -> Icons.Rounded.AllInclusive
                },
                null,
                tint = if (modeOn) accent else ink.copy(alpha = 0.72f),
                modifier = Modifier.size(if (compact) 20.dp else (26f * sc).dp),
            )
        }
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else (14f * sc).dp),
        ) {
            Box(Modifier.size(side).clip(CircleShape).clickable { player?.onPrevious?.invoke() }, contentAlignment = Alignment.Center) {
                Icon(com.music.bitchord.ui.icons.PrismGlyphs.Previous, null, tint = ink, modifier = Modifier.size(if (compact) 26.dp else (34f * sc).dp))
            }
            Box(
                Modifier
                    .size(playSize)
                    .clip(CircleShape)
                    .background(playBg)
                    .then(if (playRing != null) Modifier.border(2.dp, playRing, CircleShape) else Modifier)
                    .clickable { player?.onPlayPause?.invoke() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (playing) com.music.bitchord.ui.icons.PrismGlyphs.Pause else com.music.bitchord.ui.icons.PrismGlyphs.Play,
                    null, tint = playIcon, modifier = Modifier.size(if (compact) 28.dp else (36f * sc).dp),
                )
            }
            Box(Modifier.size(side).clip(CircleShape).clickable { player?.onNext?.invoke() }, contentAlignment = Alignment.Center) {
                Icon(com.music.bitchord.ui.icons.PrismGlyphs.Next, null, tint = ink, modifier = Modifier.size(if (compact) 26.dp else (34f * sc).dp))
            }
        }
        if (song != null && player != null) {
            val liked = player.liked()
            Box(
                Modifier.align(Alignment.CenterEnd).size(side).clip(CircleShape).clickable { player.onLike() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (liked) com.music.bitchord.ui.icons.PrismGlyphs.HeartFilled else com.music.bitchord.ui.icons.PrismGlyphs.Heart,
                    null,
                    tint = if (liked) Color(0xFFE5365A) else ink,
                    modifier = Modifier.size(if (compact) 22.dp else (28f * sc).dp),
                )
            }
        }
    }
}

/**
 * The widget as one of the twelve template designs. Every design has the same
 * parts — cover, words, a bar you can drag, and the buttons — and follows the
 * size sliders in Settings → Widget.
 */
@Composable
internal fun StyledWidgetCard(
    style: Int,
    data: com.music.bitchord.ui.YearInMusic,
    onReplay: () -> Unit,
    onOpenPlayer: () -> Unit,
    song: Song?,
    playing: Boolean,
    player: com.music.bitchord.ui.YearPlayerControls?,
) {
    val custom = com.music.bitchord.ui.Customize
    val wHeight by custom.widgetHeight.collectAsState()
    val wWidth by custom.widgetWidth.collectAsState()
    val wCorner by custom.widgetCorner.collectAsState()
    if (song != null) lastWidgetSong = song
    val shown = song ?: lastWidgetSong
    val cover = shown?.thumbnailUrl
    val accent = MaterialTheme.colorScheme.primary
    val mesh = com.music.bitchord.ui.player.rememberArtworkColors(cover).colors
    val tint = mesh.firstOrNull() ?: accent
    val tint2 = mesh.getOrNull(1) ?: tint
    val spec = widgetSpec(style, tint, tint2)
    PrefetchPlayerCover(cover)
    val scale = (wHeight / 430f).coerceIn(1f, 1.6f)
    val shape = RoundedCornerShape(if (style == 9) maxOf(wCorner, 60).dp else wCorner.dp)
    val title = shown?.title ?: "Nothing playing"
    val artist = shown?.artist ?: (data.topArtist?.let { "Most played: $it" } ?: "Tap to see your year")

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
                .fillMaxWidth(wWidth.coerceIn(60, 100) / 100f)
                .height((spec.natural * scale).dp)
                .then(
                    if (spec.light) Modifier.shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.14f))
                    else Modifier,
                )
                .clip(shape)
                .background(spec.bg)
                .border(1.5.dp, spec.borderBrush ?: SolidColor(spec.border), shape)
                .clickable { if (song != null) onOpenPlayer() else onReplay() },
        ) {
            // Audiomix: every widget design wears the song's cover, faded softly
            // from the top into the card's own colour.
            if (style != 5 && cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = if (spec.light) 0.34f else 0.42f
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color.Black, Color.Black.copy(alpha = 0.35f), Color.Transparent),
                                ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        },
                )
            }
            if (style == 5 && cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize().blur(18.dp).graphicsLayer { scaleX = 1.3f; scaleY = 1.3f },
                )
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.32f)))
            }
            if (spec.glow) {
                Box(
                    Modifier.matchParentSize().drawBehind {
                        val r = size.width * 0.55f
                        val c1 = Offset(size.width * 0.12f, size.height * 0.2f)
                        val c2 = Offset(size.width * 0.9f, size.height * 0.75f)
                        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.55f), Color.Transparent), center = c1, radius = r), r, c1)
                        drawCircle(Brush.radialGradient(listOf(tint2.copy(alpha = 0.50f), Color.Transparent), center = c2, radius = r), r, c2)
                    },
                )
            }
            when (style) {
                8 -> VinylBody(spec, title, artist, cover, shown, playing, player, tint, tint2)
                9 -> PillBody(spec, title, artist, cover, shown, playing, player, tint, tint2)
                else -> Column(
                    Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WidgetCover(cover, 62.dp, 14.dp, tint, tint2)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = spec.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(artist, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = spec.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    WidgetBar(spec, player)
                    WidgetTimes(spec, player)
                    Spacer(Modifier.height(4.dp))
                    if (com.music.bitchord.ui.Customize.widgetControls.collectAsState().value == 1) WidgetControls(spec.ink, spec.barA, spec.playBg, spec.playIcon, spec.playRing, shown, playing, player)
                }
            }
        }
    }
}

@Composable
private fun VinylBody(
    spec: WSpec, title: String, artist: String, cover: String?, shown: Song?, playing: Boolean,
    player: com.music.bitchord.ui.YearPlayerControls?, tint: Color, tint2: Color,
) {
    var rot by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                rot = (rot + (now - last) / 1_000_000_000f * 25f) % 360f
                last = now
            }
        }
    }
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(100.dp).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier.requiredSize(138.dp).offset(x = (-44).dp).graphicsLayer { rotationZ = rot },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF0B0B0C), r)
                    var k = 0.52f
                    while (k < 0.97f) {
                        drawCircle(Color.White.copy(alpha = 0.06f), r * k, style = Stroke(1.dp.toPx()))
                        k += 0.07f
                    }
                    drawCircle(Color(0xFFCFA173), r * 0.36f)
                }
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(CircleShape),
                    )
                }
            }
        }
        Column(Modifier.weight(1f).padding(end = 14.dp), verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = spec.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = spec.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            WidgetBar(spec, player, 26.dp)
            WidgetTimes(spec, player)
            Spacer(Modifier.height(2.dp))
            WidgetControls(spec.ink, spec.barA, spec.playBg, spec.playIcon, spec.playRing, shown, playing, player, compact = true)
        }
    }
}

@Composable
private fun PillBody(
    spec: WSpec, title: String, artist: String, cover: String?, shown: Song?, playing: Boolean,
    player: com.music.bitchord.ui.YearPlayerControls?, tint: Color, tint2: Color,
) {
    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        WidgetCover(cover, 92.dp, 28.dp, tint, tint2)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = spec.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = spec.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            WidgetBar(spec, player, 24.dp)
            WidgetTimes(spec, player)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(spec.playBg).clickable { player?.onPlayPause?.invoke() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (playing) com.music.bitchord.ui.icons.PrismGlyphs.Pause else com.music.bitchord.ui.icons.PrismGlyphs.Play, null, tint = spec.playIcon, modifier = Modifier.size(30.dp))
        }
    }
}
