package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.appCorner

/** One card of the grid. */
class GridEntry(
    val art: String?,
    val title: String,
    val subtitle: String,
    val round: Boolean = false,
    val current: Boolean = false,
    val marked: Boolean = false,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
)

/** Two cards across, each with its whole title under the cover. */
@Composable
fun GridPair(
    entries: List<GridEntry>,
    modifier: Modifier = Modifier,
    ink: Color = MaterialTheme.colorScheme.onBackground,
    soft: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accent: Color = Color(0xFF7C5CFF),
) {
    Row(modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        entries.forEach { e ->
            Column(Modifier.weight(1f).longPressMenuClickable(onClick = e.onClick, onLongClick = e.onLongClick)) {
                val shape = if (e.round) CircleShape else appCorner(8)
                Box(Modifier.fillMaxWidth().aspectRatio(1f).shadow(3.dp, shape).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Cover(cardArt(e.art, e.title, e.subtitle), null, Modifier.fillMaxSize())
                    if (e.marked) Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.4f)))
                }
                Spacer(Modifier.height(8.dp))
                Text(e.title, color = if (e.current) accent else ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
                if (e.subtitle.isNotBlank()) Text(e.subtitle, color = soft, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        if (entries.size == 1) Spacer(Modifier.weight(1f))
    }
}

/** The grid / list switch, at the right. */
@Composable
fun ViewSwitch(list: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, ink: Color = MaterialTheme.colorScheme.onBackground, leading: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER, vertical = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) {
            leading()
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        }
        listOf(false to Icons.Rounded.GridView, true to Icons.AutoMirrored.Rounded.ViewList).forEach { (asList, icon) ->
            Box(
                Modifier.padding(start = 6.dp).size(36.dp).clip(CircleShape)
                    .background(if (list == asList) ink.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { onChange(asList) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, if (asList) "Show as a list" else "Show as a grid", tint = ink.copy(alpha = if (list == asList) 1f else 0.5f), modifier = Modifier.size(20.dp))
            }
        }
    }
}
