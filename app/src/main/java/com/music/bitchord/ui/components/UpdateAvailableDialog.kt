package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.halilibo.richtext.markdown.Markdown
import com.halilibo.richtext.ui.RichTextStyle
import com.halilibo.richtext.ui.material3.RichText
import com.music.bitchord.R
import com.music.bitchord.data.AppUpdateChecker
import com.music.bitchord.data.settings.AppSettings
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/** UIAlertController's own metrics: fixed narrow width, 14pt corner, 44pt rows. */
internal val ALERT_WIDTH = 270.dp
internal val ALERT_CORNER = 14.dp
internal val ACTION_HEIGHT = 44.dp

/**
 * The dim behind the alert. Flat on purpose — the glass is the card, and
 * blurring the wallpaper *behind* it too leaves nothing for the card to be
 * frosted against, which is what made this read as a grey box before.
 */
internal val SCRIM_COLOR = Color.Black.copy(alpha = 0.28f)

private val DOWNLOAD_ROW_HEIGHT = 4.dp

/** How much of the card's height the release notes are allowed to fill before scrolling. */
private val NOTES_MAX_HEIGHT = 220.dp

/**
 * Once-per-launch nudge that a newer build is on GitHub Releases — the top
 * bar's [Icons.Rounded.Upgrade][androidx.compose.material.icons.rounded.Upgrade]
 * icon is the quiet, always-there version of this; this is the one-time,
 * hard-to-miss version shown the moment the check comes back.
 *
 * Shaped like an iOS system alert, which is the same lineage as the rest of the
 * app's Apple Music styling: frosted card, hairline rules, full-width actions
 * stacked under the message rather than a Material button pair in the corner.
 *
 * The update round trip happens here rather than in a browser: Download pulls
 * the release's APK into the app cache (progress fills the hairline under the
 * message), then Install hands it to the system installer. Where the release
 * carries no APK at all, the actions fall back to opening the releases page.
 *
 * Sits over the whole app as an overlay rather than an Android [Dialog][androidx.compose.ui.window.Dialog]
 * so its glass can sample the same [HazeState] the rest of the app's frosted
 * surfaces use, the way [FrostedTopBar] and [MiniPlayer] already do.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun UpdateAvailableDialog(
    version: String,
    notes: String?,
    pictures: List<String> = emptyList(),
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleasePage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val state by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val shape = com.music.bitchord.ui.appCorner(26)
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        UpdateCard05(version, notes, pictures, state, primary, onDismiss, onDownload, onCancelDownload, onInstall)
    }
}

/** One line of the release's changes: its kind (New, Better, Fixed), a title and a sentence. */
private data class ChangeItem(val tag: String, val title: String, val detail: String)

/**
 * The release notes as changes. A line like "- New: Title — what it does" gives all three
 * parts; a plain line is a change with no detail; with no lines at all, the subject is
 * split on commas into short changes.
 */
private fun parseChanges(notes: String?): List<ChangeItem> {
    if (notes.isNullOrBlank()) return emptyList()
    val lines = notes.lines().map { it.trim() }
    val bullets = lines.filter { it.startsWith("- ") || it.startsWith("* ") }.map { it.drop(2).trim() }
    val raw = bullets.ifEmpty {
        lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
            .split(", ", "; ").map { it.trim() }.filter { it.length > 3 }
    }
    return raw.map { line ->
        val tagged = Regex("^(New|Changed|Better|Fixed|Fix|Improved)\\s*:\\s*(.*)$", RegexOption.IGNORE_CASE).find(line)
        val tag = tagged?.groupValues?.get(1)?.replaceFirstChar { it.uppercase() }?.let { if (it == "Fix") "Fixed" else if (it == "Improved") "Better" else it } ?: "New"
        val rest = tagged?.groupValues?.get(2) ?: line
        val parts = rest.split(" — ", " - ", ": ", limit = 2)
        val title = parts[0].trim().replaceFirstChar { it.uppercase() }
        val detail = parts.getOrNull(1)?.trim().orEmpty()
        ChangeItem(tag, title, detail)
    }
}

/** Update pop-up design 05: dark banner, the version with a ring, a strip of pictures, then the changes. */
@Composable
private fun UpdateCard05(
    version: String,
    notes: String?,
    pictures: List<String>,
    state: AppUpdateChecker.DownloadState?,
    accent: Color,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val fg = cs.onSurface
    val changes = remember(notes) { parseChanges(notes) }
    var enlarged by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    enlarged?.let { url ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { enlarged = null }) {
            coil3.compose.AsyncImage(
                model = url,
                contentDescription = "Screenshot, tap to close",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18)).clickable { enlarged = null },
            )
        }
    }
    val fraction = when (state) {
        is AppUpdateChecker.DownloadState.Downloading -> state.fraction
        is AppUpdateChecker.DownloadState.Ready -> 1f
        else -> 0f
    }
    val shape = com.music.bitchord.ui.appCorner(28)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 40.dp)
            .heightIn(max = 760.dp)
            .clip(shape)
            .background(cs.surface)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}),
    ) {
        // The app's own mark on a dark band, as it has always been.
        Box(
            modifier = Modifier.fillMaxWidth().height(76.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1B1118), Color(0xFF09070B)))),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_audiomix_logo),
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                )
                Text("AUDIOMIX", modifier = Modifier.padding(start = 12.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 14.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Audiomix $version", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
                    Text(
                        text = when (state) {
                            is AppUpdateChecker.DownloadState.Downloading -> "Downloading… ${(state.fraction * 100).toInt()}%"
                            is AppUpdateChecker.DownloadState.Ready -> "Ready to install"
                            is AppUpdateChecker.DownloadState.Failed -> "Download failed"
                            else -> "A new version is ready for you"
                        },
                        style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.6f), maxLines = 1,
                    )
                }
                ProgressRing(fraction, state is AppUpdateChecker.DownloadState.Ready, accent, fg)
            }
            if (state is AppUpdateChecker.DownloadState.Failed) {
                Text(state.message, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            if (changes.isNotEmpty() || pictures.isNotEmpty()) {
                // Pictures and changes scroll together; the buttons below stay put.
                val scroll = rememberScrollState()
                Column(Modifier.weight(1f, fill = false).padding(top = 12.dp).verticalScroll(scroll)) {
                    if (pictures.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18)).background(fg.copy(alpha = 0.04f))
                                .horizontalScroll(rememberScrollState()).padding(10.dp),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            pictures.forEach { url ->
                                coil3.compose.AsyncImage(
                                    model = url,
                                    contentDescription = "Screenshot of this update, tap to enlarge",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.size(width = 104.dp, height = 231.dp)
                                        .clip(com.music.bitchord.ui.appCorner(12)).background(fg.copy(alpha = 0.06f))
                                        .border(1.dp, fg.copy(alpha = 0.10f), com.music.bitchord.ui.appCorner(12))
                                        .clickable { enlarged = url },
                                )
                            }
                        }
                    }
                    Text("Changes", modifier = Modifier.padding(top = 14.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = fg)
                    changes.forEach { c ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val fixed = c.tag == "Fixed"
                                Box(
                                    Modifier.clip(com.music.bitchord.ui.appCorner(10))
                                        .background(if (fixed) fg.copy(alpha = 0.08f) else accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) { Text(c.tag.uppercase(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = if (fixed) fg else accent) }
                                Text(c.title, modifier = Modifier.padding(start = 8.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = fg)
                            }
                            if (c.detail.isNotEmpty()) {
                                Text(c.detail, modifier = Modifier.padding(top = 3.dp), fontSize = 13.sp, lineHeight = 17.sp, color = fg.copy(alpha = 0.62f))
                            }
                        }
                    }
                }
                if (scroll.canScrollForward) {
                    Text(
                        "Scroll up for more ↑", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
            val mainLabel = when (state) {
                is AppUpdateChecker.DownloadState.Ready -> "Install now"
                is AppUpdateChecker.DownloadState.Failed -> "Try again"
                is AppUpdateChecker.DownloadState.Downloading -> null
                else -> "Download"
            }
            if (mainLabel != null) {
                UpdateButton(
                    label = mainLabel, filled = true,
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                    onClick = if (state is AppUpdateChecker.DownloadState.Ready) onInstall else onDownload,
                )
            }
            Row(
                modifier = Modifier.padding(top = if (mainLabel != null) 8.dp else 14.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.weight(1f).height(44.dp).clip(com.music.bitchord.ui.appCorner(16))
                        .border(1.5.dp, fg.copy(alpha = 0.15f), com.music.bitchord.ui.appCorner(16))
                        .clickable {
                            if (state is AppUpdateChecker.DownloadState.Downloading) onCancelDownload()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) { Text("Cancel", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = fg) }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(com.music.bitchord.ui.appCorner(16)).background(accent.copy(alpha = 0.85f)).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Minimize", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White) }
            }
        }
    }
}

@Composable
private fun ProgressRing(fraction: Float, done: Boolean, accent: Color, fg: Color) {
    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(fg.copy(alpha = 0.12f), 0f, 360f, false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawArc(accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, tl, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        Text(if (done) "✓" else "${(fraction * 100).toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = fg)
    }
}

/** A small drawn screen showing one kind of change: a player, a menu, themes, a card, the period, grain or icons. */
@Composable
private fun ChangePicture(kind: Int, accent: Color, fg: Color, page: Color) {
    val c1 = androidx.compose.ui.graphics.lerp(accent, Color.White, 0.55f)
    val c2 = androidx.compose.ui.graphics.lerp(accent, Color.Black, 0.15f)
    androidx.compose.foundation.Canvas(
        Modifier.size(width = 72.dp, height = 118.dp)
            .clip(com.music.bitchord.ui.appCorner(12))
            .background(page)
            .border(1.dp, fg.copy(alpha = 0.08f), com.music.bitchord.ui.appCorner(12)),
    ) {
        val w = size.width
        val h = size.height
        val k = w / 100f
        fun bar(x: Float, y: Float, bw: Float, bh: Float, c: Color) =
            drawRoundRect(c, androidx.compose.ui.geometry.Offset(x * k, y * k), androidx.compose.ui.geometry.Size(bw * k, bh * k), androidx.compose.ui.geometry.CornerRadius(bh * k / 2))
        when (kind) {
            0 -> {
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c1, page)))
                drawCircle(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c1, c2)), 32 * k, androidx.compose.ui.geometry.Offset(50 * k, 44 * k))
                bar(12f, 86f, 44f, 5f, fg.copy(alpha = 0.75f)); bar(12f, 96f, 30f, 4f, fg.copy(alpha = 0.3f))
                for (i in 0 until 12) drawCircle(if (i < 4) accent else fg.copy(alpha = 0.2f), 1.6f * k, androidx.compose.ui.geometry.Offset((14 + i * 6.5f) * k, 110 * k))
                drawCircle(accent, 13 * k, androidx.compose.ui.geometry.Offset(50 * k, 134 * k))
            }
            1 -> {
                drawRect(androidx.compose.ui.graphics.lerp(page, fg, 0.04f))
                for (g in 0..2) {
                    drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(8 * k, (10 + g * 48) * k), androidx.compose.ui.geometry.Size(84 * k, 40 * k), androidx.compose.ui.geometry.CornerRadius(8 * k))
                    for (r in 0..1) {
                        drawCircle(accent.copy(alpha = 0.3f), 5 * k, androidx.compose.ui.geometry.Offset(18 * k, (20 + g * 48 + r * 18) * k))
                        bar(28f, (18 + g * 48 + r * 18).toFloat(), (36 + r * 10).toFloat(), 4f, fg.copy(alpha = 0.5f))
                    }
                }
            }
            2 -> {
                val tiles = listOf(Color(0xFFFBFBFA), Color(0xFFEEEEEF), c1, Color(0xFF161617))
                tiles.forEachIndexed { i, c ->
                    val x = if (i % 2 == 0) 6f else 52f
                    val y = if (i < 2) 6f else 80f
                    drawRoundRect(c, androidx.compose.ui.geometry.Offset(x * k, y * k), androidx.compose.ui.geometry.Size(42 * k, 68 * k), androidx.compose.ui.geometry.CornerRadius(7 * k))
                    bar(x + 8, y + 10, 20f, 4f, if (i == 3) Color(0xFFEDEDEF) else Color(0xFF232326))
                }
            }
            3 -> {
                drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c1, c2)), androidx.compose.ui.geometry.Offset(8 * k, 10 * k), androidx.compose.ui.geometry.Size(84 * k, 70 * k), androidx.compose.ui.geometry.CornerRadius(10 * k))
                listOf(5, 9, 6, 12, 8, 14, 10).forEachIndexed { i, v -> bar((16 + i * 10).toFloat(), (72 - v * 1.6f), 7f, v * 1.6f, Color.White.copy(alpha = 0.6f)) }
                drawRoundRect(c1, androidx.compose.ui.geometry.Offset(8 * k, 88 * k), androidx.compose.ui.geometry.Size(40 * k, 44 * k), androidx.compose.ui.geometry.CornerRadius(8 * k))
                drawRoundRect(c2, androidx.compose.ui.geometry.Offset(52 * k, 88 * k), androidx.compose.ui.geometry.Size(40 * k, 44 * k), androidx.compose.ui.geometry.CornerRadius(8 * k))
            }
            4 -> {
                drawRoundRect(fg.copy(alpha = 0.07f), androidx.compose.ui.geometry.Offset(6 * k, 12 * k), androidx.compose.ui.geometry.Size(88 * k, 16 * k), androidx.compose.ui.geometry.CornerRadius(8 * k))
                drawRoundRect(fg, androidx.compose.ui.geometry.Offset(24 * k, 14 * k), androidx.compose.ui.geometry.Size(18 * k, 12 * k), androidx.compose.ui.geometry.CornerRadius(6 * k))
                bar(10f, 44f, 30f, 10f, fg)
                listOf(30, 50, 20, 70, 45, 90, 60).forEachIndexed { i, v -> bar((10 + i * 12).toFloat(), (150 - v * 0.6f), 8f, v * 0.6f, accent) }
            }
            5 -> {
                drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(c1, page), androidx.compose.ui.geometry.Offset(20 * k, 20 * k), 90 * k))
                val r = java.util.Random(3)
                repeat(500) { drawCircle(fg.copy(alpha = 0.12f), 0.6f * k, androidx.compose.ui.geometry.Offset(r.nextFloat() * w, r.nextFloat() * h)) }
            }
            6 -> {
                listOf("liked2", "down1", "folder0", "chill").forEachIndexed { i, n ->
                    val x = if (i % 2 == 0) 12f else 54f
                    val y = if (i < 2) 30f else 84f
                    drawRoundRect(accent.copy(alpha = 0.16f), androidx.compose.ui.geometry.Offset(x * k, y * k), androidx.compose.ui.geometry.Size(34 * k, 34 * k), androidx.compose.ui.geometry.CornerRadius(10 * k))
                }
            }
            else -> {
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c1, page)))
                bar(12f, 20f, 50f, 6f, fg.copy(alpha = 0.7f)); bar(12f, 34f, 70f, 4f, fg.copy(alpha = 0.3f)); bar(12f, 44f, 60f, 4f, fg.copy(alpha = 0.3f))
                drawRoundRect(accent, androidx.compose.ui.geometry.Offset(12 * k, 120 * k), androidx.compose.ui.geometry.Size(76 * k, 16 * k), androidx.compose.ui.geometry.CornerRadius(8 * k))
            }
        }
    }
}

@Composable
private fun UpdateButton(
    label: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(com.music.bitchord.ui.appCorner(21))
            .background(
                if (filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Full-bleed action row. Tinted rather than filled, so the two read as equals
 * in weight and only the font differentiates the default action — the alert's
 * whole point is that neither choice is a trap.
 *
 * [destructive] is the one exception to that: an action that deletes something
 * is red in this lineage, because the point there *is* to break the symmetry.
 * It stays a plain row rather than a filled button, so it reads as a warning
 * and not as the thing to press.
 */
@Composable
internal fun AlertAction(
    label: String,
    emphasised: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_HEIGHT)
            // iOS washes the whole row instead of drawing a ripple inside it.
            .background(
                if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f) else Color.Transparent,
            )
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interactionSource,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = if (emphasised) FontWeight.W600 else FontWeight.W400,
            ),
            color = (if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                .copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

/** Hairline separator — [HorizontalDivider][androidx.compose.material3.HorizontalDivider]'s 1dp reads as a bar at this scale. */
@Composable
internal fun AlertRule(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
    )
}
