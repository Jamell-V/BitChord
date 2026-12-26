package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.windowInsetsPadding
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.AppUpdateChecker
import kotlinx.coroutines.launch

/** A new version, told by a card at the top of Home rather than a pop-up. */
@Composable
fun UpdateHomeCard() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppUpdateChecker.loadDismissed(context) }
    val update by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val state by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val dismissed by AppUpdateChecker.dismissed.collectAsStateWithLifecycle()
    val info = update ?: return
    if (info.version == dismissed) return
    val cs = MaterialTheme.colorScheme
    val busy = state is AppUpdateChecker.DownloadState.Downloading
    val (title, detail) = when (val s = state) {
        is AppUpdateChecker.DownloadState.Downloading -> "Downloading Audiomix ${info.version}" to "${(s.fraction * 100).toInt()}%"
        is AppUpdateChecker.DownloadState.Ready -> "Audiomix ${info.version} is ready" to "Tap to install"
        is AppUpdateChecker.DownloadState.Failed -> "The update didn't finish" to "Tap to try again. ${s.message}"
        else -> "Audiomix ${info.version} is available" to "Tap to update"
    }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(start = 28.dp, end = 28.dp, top = 6.dp, bottom = 10.dp).fillMaxWidth()
            .clip(shape).background(cs.surface.copy(alpha = 0.7f)).border(1.dp, cs.primary.copy(alpha = 0.55f), shape)
            .clickable(enabled = !busy) {
                if (info.apkUrl != null) AppUpdateChecker.update(context)
                else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl)))
            },
    ) {
        Row(Modifier.padding(start = 16.dp, top = 0.dp, bottom = 0.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Upgrade, null, tint = cs.onSurface)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurface.copy(alpha = 0.75f))
            }
            if (!busy) IconButton(onClick = { AppUpdateChecker.dismiss(context, info.version) }) {
                Icon(Icons.Rounded.Close, "Dismiss", tint = cs.onSurface)
            }
        }
        (state as? AppUpdateChecker.DownloadState.Downloading)?.let { s ->
            LinearProgressIndicator(progress = { s.fraction }, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp).fillMaxWidth().height(3.dp))
        }
    }
}

/** One line of the release's changes: its kind (New, Better, Fixed), a title and a sentence. */
internal data class ChangeItem(val tag: String, val title: String, val detail: String, val picture: String? = null)

/**
 * The release notes as changes. A line like "- New: Title — what it does" gives all three
 * parts; a plain line is a change with no detail; with no lines at all, the subject is
 * split on commas into short changes.
 */
internal fun parseChanges(notes: String?): List<ChangeItem> {
    if (notes.isNullOrBlank()) return emptyList()
    val lines = notes.lines().map { it.trim() }
    val bullets = lines.filter { it.startsWith("- ") || it.startsWith("* ") }.map { it.drop(2).trim() }
    val raw = bullets.ifEmpty {
        lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
            .split(", ", "; ").map { it.trim() }.filter { it.length > 3 }
    }
    return raw.map { marked ->
        val picture = Regex("\\[pic (\\S+)]").find(marked)?.groupValues?.get(1)
        val line = marked.replace(Regex("\\s*\\[(pic|shot) [^]]*]"), "")
        val tagged = Regex("^(New|Changed|Better|Fixed|Fix|Improved)\\s*:\\s*(.*)$", RegexOption.IGNORE_CASE).find(line)
        val tag = tagged?.groupValues?.get(1)?.replaceFirstChar { it.uppercase() }?.let { if (it == "Fix") "Fixed" else if (it == "Improved") "Better" else it } ?: "New"
        val rest = tagged?.groupValues?.get(2) ?: line
        val parts = rest.split(" — ", " - ", ": ", limit = 2)
        val title = parts[0].trim().replaceFirstChar { it.uppercase() }
        val detail = parts.getOrNull(1)?.trim().orEmpty()
        ChangeItem(tag, title, detail, picture)
    }
}

/** After an update: its changes, a page each, to swipe through or skip. */
@Composable
fun WhatsNewTour() {
    val context = LocalContext.current
    var changes by remember { mutableStateOf<List<ChangeItem>>(emptyList()) }
    val store = remember { context.getSharedPreferences("audiomix_update", Context.MODE_PRIVATE) }
    fun done() {
        store.edit().putString("toured", BuildConfig.VERSION_NAME).apply()
        changes = emptyList()
    }
    LaunchedEffect(Unit) {
        val seen = store.getString("toured", null)
        if (seen == BuildConfig.VERSION_NAME) return@LaunchedEffect
        val pkg = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        // A first install has nothing new to tell.
        if (seen == null && pkg != null && pkg.firstInstallTime == pkg.lastUpdateTime) {
            done()
            return@LaunchedEffect
        }
        // Unreachable GitHub: asked again next time.
        val notes = AppUpdateChecker.changesSince(seen) ?: return@LaunchedEffect
        // The pictures join a release a little after it: wait for them once.
        if ("[shot " in notes && store.getString("waited", null) != BuildConfig.VERSION_NAME) {
            store.edit().putString("waited", BuildConfig.VERSION_NAME).apply()
            return@LaunchedEffect
        }
        changes = parseChanges(notes)
        if (changes.isEmpty()) done()
    }
    if (changes.isEmpty()) return
    val pages = changes
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    androidx.activity.compose.BackHandler { done() }
    Box(Modifier.fillMaxSize()) {
    SoftBackdrop(cs.background)
    Column(
        Modifier.fillMaxSize()
            .clickable(interactionSource = null, indication = null) {}
            .windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("What's new", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = cs.onBackground, modifier = Modifier.weight(1f))
            TextButton(onClick = { done() }) { Text("Skip") }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { i ->
            val c = pages[i]
            // The page being swiped to grows and brightens as it arrives; its words rise after its picture.
            val away = ((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f).let { kotlin.math.abs(it) }
            val rise = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(pager.currentPage == i) {
                if (pager.currentPage == i) rise.animateTo(1f, androidx.compose.animation.core.tween(650, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                else rise.snapTo(0f)
            }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp).graphicsLayer {
                    alpha = 1f - 0.7f * away
                    scaleX = 1f - 0.12f * away
                    scaleY = 1f - 0.12f * away
                },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                // A real picture of the app with this change in it.
                c.picture?.let {
                    coil3.compose.AsyncImage(
                        it, null, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.weight(1f, fill = false).clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)),
                    )
                }
                Column(
                    Modifier.graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 36.dp.toPx() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(28.dp))
                    Text(c.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = cs.onBackground, textAlign = TextAlign.Center)
                    if (c.detail.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(c.detail, style = MaterialTheme.typography.bodyLarge, color = cs.onBackground.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pages.size <= 20) repeat(pages.size) { i ->
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (i == pager.currentPage) cs.primary else cs.onBackground.copy(alpha = 0.2f)))
            } else Text("${pager.currentPage + 1} of ${pages.size}", color = cs.onBackground.copy(alpha = 0.6f))
        }
        Button(
            onClick = { if (pager.currentPage == pages.lastIndex) done() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.padding(vertical = 12.dp).width(180.dp).height(48.dp),
        ) { Text(if (pager.currentPage == pages.lastIndex) "Done" else "Next") }
    }
    }
}
