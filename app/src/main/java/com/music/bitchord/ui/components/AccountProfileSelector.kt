package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import com.music.bitchord.ui.icons.SfIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.auth.GoogleAccountSession
import com.music.bitchord.auth.YouTubeProfile
import com.music.bitchord.data.settings.AppSettings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/** Shared compact selector for every visible YouTube account avatar. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AccountProfileSelector(
    accounts: List<GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    hazeState: HazeState,
    onSelect: (GoogleAccountSession, YouTubeProfile) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (GoogleAccountSession) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var managing by remember { mutableStateOf(false) }
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    // Audiomix: Spotify's side menu, sliding in from the left over a dimmed page.
    val slide = remember { androidx.compose.animation.core.Animatable(-1f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        slide.animateTo(0f, androidx.compose.animation.core.tween(220))
    }
    val active = accounts.firstOrNull { it.accountId == activeAccountId }
    val me = active?.profiles?.firstOrNull { it.profileId == activeProfileId }
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Box(
        modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .graphicsLayer { translationX = slide.value * size.width }
                .clickable(onClick = {}),
        ) {
            LazyColumn(Modifier.windowInsetsPadding(com.music.bitchord.ui.theme.stableStatusBarInsets()), contentPadding = PaddingValues(bottom = 24.dp)) {
                item { SelectorAction(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = onDismiss) }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(me?.avatar, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(me?.name ?: "Guest", maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 20.sp)
                            Text(active?.email?.ifBlank { null } ?: "Not signed in", maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp))
                }
                accounts.forEach { account ->
                    items(account.profiles.size) { index ->
                        val profile = account.profiles[index]
                        val selected = account.accountId == activeAccountId && profile.profileId == activeProfileId
                        // The one in the header is listed again only when it may be signed out.
                        if (!selected || managing) {
                            ProfileRow(profile, selected, managing, { onSelect(account, profile); onDismiss() }, { onRemoveAccount(account) })
                        }
                    }
                }
                item { SelectorAction(com.music.bitchord.ui.AudiomixGlyphs.glyph("plus", 1.9f), stringResource(R.string.add_account), onClick = onAddAccount) }
                if (accounts.isNotEmpty()) item {
                    SelectorAction(com.music.bitchord.ui.AudiomixGlyphs.glyph("manage", 1.9f), stringResource(R.string.manage_accounts)) { managing = !managing }
                }
                item { SelectorAction(com.music.bitchord.ui.AudiomixGlyphs.glyph("gear", 1.9f), "Settings and privacy", onClick = onOpenSettings) }
            }
        }
    }
}

@Composable private fun Avatar(url: String?, size: Dp) {
    if (url != null) AsyncImage(url, null, Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape))
    else Icon(com.music.bitchord.ui.AudiomixGlyphs.glyph("user", 1.9f), null, Modifier.size(size), tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun ProfileRow(profile: YouTubeProfile, selected: Boolean, managing: Boolean,
    onClick: () -> Unit, onRemove: () -> Unit) {
    val description = stringResource(if (selected) R.string.selected_account else R.string.switch_account)
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.RadioButton, onClick = if (managing) onRemove else onClick)
        .semantics { contentDescription = description }
        .padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (profile.avatar != null) AsyncImage(profile.avatar, null, Modifier.size(46.dp).clip(androidx.compose.foundation.shape.CircleShape))
        else Icon(com.music.bitchord.ui.AudiomixGlyphs.glyph("user", 1.9f), null, Modifier.size(46.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
            Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.5.sp)
            Text(profile.handle.ifBlank { stringResource(if (profile.isBrandAccount) R.string.brand_account else R.string.personal) },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected && !managing) Icon(com.music.bitchord.ui.AudiomixGlyphs.glyph("check", 2.2f), stringResource(R.string.selected_account), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        if (managing) Text(stringResource(R.string.sign_out), color = MaterialTheme.colorScheme.error)
    }
}

@Composable private fun SelectorAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconSize: Dp = 24.dp,
    onClick: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }.padding(horizontal = 18.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(26.dp))
        Spacer(Modifier.width(14.dp)); Text(label, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 16.5.sp)
    }
}
