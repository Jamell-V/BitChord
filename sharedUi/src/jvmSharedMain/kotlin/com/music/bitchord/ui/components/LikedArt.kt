package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Audiomix: YouTube's Liked Music playlist ids. */
fun isLikedMusicId(id: String?): Boolean = id == "LM" || id == "VLLM"

/** Audiomix: the Liked Music cover — a pink-to-purple gradient with a white heart. */
@Composable
fun LikedMusicArt(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFFFF4F79), Color(0xFF8B5CF6))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(maxWidth * 0.58f)
                .background(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                ),
        )
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(maxWidth * 0.42f),
        )
    }
}
