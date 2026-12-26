package com.music.bitchord.ui.components

import coil3.toBitmap
import coil3.request.allowHardware
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.drawBehind
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.icons.SfIcons
import androidx.compose.ui.graphics.vector.ImageVector

/** One round button in the sheet's header: the heart, and Share. */
@Composable
private fun MenuCircleButton(
    icon: ImageVector,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) cs.primary else Color(0xFF1A1A1A),
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Audiomix: the player's song menu as a sheet that slides up from the bottom — a
 * cover, the title and a heart on top, the actions below — instead of a panel
 * hung off the ⋯ button. Not full height: it stops where its content does,
 * or at about three quarters of the screen, and a drag down or a tap outside
 * closes it.
 */
@Composable
fun PlayerMenuSheet(
    song: Song?,
    liked: Boolean,
    onToggleLike: (Song) -> Unit,
    onDismiss: () -> Unit,
    /** Sends the song's link out; null hides the share button. */
    onShare: ((Song) -> Unit)? = null,
    content: @Composable (Song) -> Unit,
) {
    // Kept after it closes, so the sheet can slide away still showing the song.
    var shown by remember { mutableStateOf<Song?>(null) }
    if (song != null) shown = song
    val open = song != null
    BackHandler(enabled = open, onBack = onDismiss)

    // Audiomix: with a Home design on, the menu wears the design's colours rather than the player's.
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    androidx.compose.material3.MaterialTheme(
        colorScheme = design?.let { com.music.bitchord.ui.theme.designColorScheme(it.palette) } ?: androidx.compose.material3.MaterialTheme.colorScheme,
        typography = androidx.compose.material3.MaterialTheme.typography,
    ) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = open, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible = open,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(320)) { it },
            exit = slideOutVertically(tween(260)) { it },
        ) {
            val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.74f
            val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            val s = shown
            if (s != null) {
                // Audiomix: the menu wears the playing album's own colour, softly.
                val albumColors = design?.palette?.let { dp -> listOf(dp.glow1, dp.covers[0].first, dp.covers[4].first) }
                    ?: com.music.bitchord.ui.player.rememberArtworkColors(s.thumbnailUrl).colors
                var drag by remember { mutableStateOf(0f) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .clip(shape)
                        .background(androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onBackground, 0.035f))
                        // Prism's menu: the cover as frosted glass behind everything.
                        .softMovingLight(albumColors)
                        .frost(s.thumbnailUrl, MaterialTheme.colorScheme.background)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { drag = 0f },
                                onDragEnd = { if (drag > 140f) onDismiss(); drag = 0f },
                                onDragCancel = { drag = 0f },
                            ) { _, delta -> drag += delta }
                        }
                        .navigationBarsPadding(),
                ) {
                    // The tinted top, as the artwork gives it.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        (albumColors.firstOrNull() ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.30f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 10.dp)
                                .width(44.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = s.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(58.dp).clip(com.music.bitchord.ui.appCorner(12)),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    s.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            MenuCircleButton(
                                icon = if (liked) SfIcons.HeartFill else SfIcons.Heart,
                                active = liked,
                            ) { onToggleLike(s) }
                            if (onShare != null) {
                                Spacer(Modifier.width(8.dp))
                                MenuCircleButton(icon = SfIcons.Share) { onShare(s) }
                            }
                        }
                    }
                    // Audiomix: the actions as grouped cards (menu design 06).
                    val cs = MaterialTheme.colorScheme
                    val lightPage = cs.background.luminance() >= 0.5f
                    // Glass cards, as Prism's.
                    val cardColor = if (lightPage) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.1f)
                    val groupStyle = GroupedMenuStyle(
                        card = cardColor,
                        divider = cs.onBackground.copy(alpha = 0.07f),
                        chevron = cs.onBackground.copy(alpha = 0.3f),
                    )
                    androidx.compose.runtime.CompositionLocalProvider(LocalGroupedMenu provides groupStyle) {
                        // The cards, their caps and their headings are the
                        // content's own — see SongActionsMenu.
                        Column(Modifier.weight(1f, fill = false).padding(bottom = 14.dp)) {
                            Box(Modifier.weight(1f, fill = false)) { content(s) }
                        }
                    }
                }
            }
        }
    }
    }
}

/** The playing cover, far out of focus, under a veil of the page's colour. */
@Composable
private fun Modifier.frost(url: String?, page: Color): Modifier {
    val context = androidx.compose.ui.platform.LocalContext.current
    var picture by remember(url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(url) {
        if (url == null) return@LaunchedEffect
        // A few pixels stretched over the sheet: soft on every Android, with no blur pass.
        val result = coil3.SingletonImageLoader.get(context).execute(
            coil3.request.ImageRequest.Builder(context).data(url).size(12, 12).allowHardware(false).build(),
        )
        val bitmap = (result as? coil3.request.SuccessResult)?.image?.toBitmap() ?: return@LaunchedEffect
        picture = android.graphics.Bitmap.createScaledBitmap(bitmap, 12, 12, true).asImageBitmap()
    }
    return drawBehind {
        val image = picture ?: return@drawBehind
        drawImage(
            image,
            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
        )
        drawRect(page.copy(alpha = 0.72f))
    }
}
