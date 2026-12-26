package com.music.bitchord.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** How many pictures are being fetched or decoded right now. */
object ImagesInFlight : coil3.EventListener() {
    private val count = AtomicInteger()
    val busy: Boolean get() = count.get() > 0

    override fun onStart(request: ImageRequest) {
        count.incrementAndGet()
    }

    override fun onSuccess(request: ImageRequest, result: SuccessResult) = done()

    override fun onError(request: ImageRequest, result: ErrorResult) = done()

    override fun onCancel(request: ImageRequest) = done()

    private fun done() {
        count.updateAndGet { (it - 1).coerceAtLeast(0) }
    }
}

/** Pages already seen this run; going back to one is instant. */
private val seen = HashSet<String>()

/**
 * Holds a page out of sight, for a moment at most, while its pictures arrive, then fades the whole
 * of it in, so nothing is seen popping in or shifting.
 */
@Composable
fun AllAtOnce(key: String, skip: Boolean = false, content: @Composable () -> Unit) {
    var shown by remember(key) { mutableStateOf(skip || key in seen) }
    LaunchedEffect(key) {
        if (shown) return@LaunchedEffect
        // Long enough for the page to have asked for what it needs.
        delay(150)
        withTimeoutOrNull(1_100) {
            var quiet = 0
            while (quiet < 3) {
                delay(60)
                quiet = if (ImagesInFlight.busy) 0 else quiet + 1
            }
        }
        seen.add(key)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(180), label = "allAtOnce")
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }) { content() }
}
