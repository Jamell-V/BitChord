package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.Customize
import com.music.bitchord.ui.components.MiniProgressLine

/**
 * A small mock of the Home screen, drawn in the colours, font and shapes that are in force right
 * now, so a change in Themes or Navigation shows here at once without leaving Settings.
 */
@Composable
internal fun LiveLookPreview(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val corner by Customize.widgetCorner.collectAsStateWithLifecycle()
    val merged by Customize.navMerge.collectAsStateWithLifecycle()
    val miniPad by Customize.miniHeight.collectAsStateWithLifecycle()
    val miniProgress = com.music.bitchord.ui.Customize.miniFromYear(com.music.bitchord.ui.Customize.yearProgress.collectAsStateWithLifecycle().value)
    val dynamic by Customize.navDynamic.collectAsStateWithLifecycle()
    val colours by Customize.yearColors.collectAsStateWithLifecycle()
    val accent = cs.primary
    val year = when (colours) {
        0 -> accent to accent.copy(alpha = 0.6f)
        2 -> Color(0xFF06B6D4) to Color(0xFF2563EB)
        3 -> Color(0xFF34D399) to Color(0xFF059669)
        4 -> Color(0xFFC084FC) to Color(0xFF7C3AED)
        5 -> Color(0xFFFBBF24) to Color(0xFFF97316)
        else -> Color(0xFFFF7A5C) to Color(0xFFFF2A86)
    }
    // A stand-in cover, so the dynamic colour switch has something to show.
    val cover = Color(0xFF8B5CF6)
    val tint = if (dynamic == 1) cover.copy(alpha = 0.30f) else Color.Transparent
    val dockShape = if (merged == 1) com.music.bitchord.ui.appCorner(18) else RoundedCornerShape(50)

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(com.music.bitchord.ui.appCorner(22))
            .background(cs.background)
            .border(1.dp, cs.outline, com.music.bitchord.ui.appCorner(22))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Home",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.size(22.dp).clip(CircleShape).background(cs.primary))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Chill", "Focus").forEachIndexed { i, label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (i == 0) cs.onPrimary else cs.onSurface,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (i == 0) cs.primary else cs.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape((corner / 3).coerceIn(8, 22).dp))
                .background(Brush.linearGradient(listOf(year.first, year.second))),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                "Your year in music",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(start = 14.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(com.music.bitchord.ui.appCorner(10))
                        .background(
                            Brush.linearGradient(
                                listOf(cs.surfaceVariant, accent.copy(alpha = 0.18f + 0.1f * i)),
                            ),
                        ),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        // The player and the bar, as the settings below have them.
        Column(Modifier.fillMaxWidth().clip(com.music.bitchord.ui.appCorner(18))) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(
                        if (merged == 1) RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        else RoundedCornerShape(50),
                    )
                    .background(cs.surface)
                    .background(tint),
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = (miniPad / 2).dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(24.dp).clip(com.music.bitchord.ui.appCorner(6)).background(cover))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Song title", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.onBackground)
                        Text("Artist", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    Icon(com.music.bitchord.ui.icons.PrismGlyphs.Play, null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                    Icon(com.music.bitchord.ui.icons.PrismGlyphs.Next, null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                MiniProgressLine(
                    style = miniProgress,
                    progress = { 0.4f },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = 14.dp, end = 14.dp, bottom = 1.dp),
                )
            }
            if (merged != 1) Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(if (merged == 1) RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp) else dockShape)
                    .background(cs.surface)
                    .background(tint)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf(com.music.bitchord.ui.icons.PrismGlyphs.Home, com.music.bitchord.ui.icons.PrismGlyphs.Search, com.music.bitchord.ui.icons.PrismGlyphs.Library).forEachIndexed { i, icon ->
                    Icon(icon, null, tint = if (i == 0) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
