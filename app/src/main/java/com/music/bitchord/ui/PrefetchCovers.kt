package com.music.bitchord.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.music.bitchord.data.model.HomeShelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Warms the image cache for the first rows of Home so covers are already there when they scroll into view. */
@Composable
fun PrefetchHomeCovers(shelves: List<HomeShelf>) {
    val context = LocalContext.current
    LaunchedEffect(shelves) {
        withContext(Dispatchers.IO) {
            val loader = SingletonImageLoader.get(context)
            shelves.take(6).flatMap { it.items.take(10) }
                .mapNotNull { it.thumbnailUrl }
                .distinct()
                .take(60)
                .forEach { url -> loader.enqueue(ImageRequest.Builder(context).data(url).build()) }
        }
    }
}
