package com.music.bitchord.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

private val Rose = Color(0xFFE59AB0)
private val Peach = Color(0xFFF2B99A)
private val Lilac = Color(0xFFB9ACE0)
private val Sage = Color(0xFF9CC3B0)
private val Sky = Color(0xFF9DBBE3)

/** Which picture tells a change best, by the words in it. */
internal enum class UpdateScene { TOGETHER, MINI, MENU, PODCAST, DOWNLOAD, VIDEO, BUTTON, LIBRARY, MUSIC }

internal fun sceneFor(text: String): UpdateScene {
    val t = text.lowercase()
    fun has(vararg words: String) = words.any { it in t }
    return when {
        has("together") -> UpdateScene.TOGETHER
        has("mini player", "progress") -> UpdateScene.MINI
        has("menu", "tag", "immersive") -> UpdateScene.MENU
        has("podcast", "categor", "audiobook") -> UpdateScene.PODCAST
        has("video") -> UpdateScene.VIDEO
        has("button", "ring", "shuffle") -> UpdateScene.BUTTON
        has("download", "update", "faster") -> UpdateScene.DOWNLOAD
        has("library", "liked", "recent", "filter", "artist") -> UpdateScene.LIBRARY
        else -> UpdateScene.MUSIC
    }
}

/** A soft, slowly drifting wash of colour behind the whole tour. */
@Composable
internal fun SoftBackdrop(base: Color, modifier: Modifier = Modifier) {
    val drift by rememberInfiniteTransition(label = "drift").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    Canvas(modifier.fillMaxSize()) {
        drawRect(base)
        fun glow(colour: Color, x: Float, y: Float, r: Float) {
            val c = Offset(size.width * x, size.height * y)
            val radius = size.width * r
            drawCircle(Brush.radialGradient(listOf(colour.copy(alpha = 0.38f), Color.Transparent), c, radius), radius, c)
        }
        glow(Rose, 0.1f + 0.25f * drift, 0.12f, 0.85f)
        glow(Lilac, 0.95f - 0.2f * drift, 0.38f + 0.08f * drift, 0.9f)
        glow(Peach, 0.2f + 0.15f * drift, 0.85f - 0.06f * drift, 0.85f)
        glow(Sky, 0.85f, 0.95f - 0.12f * drift, 0.7f)
    }
}

/** An animated picture of one change, on a soft card. */
@Composable
internal fun UpdatePicture(scene: UpdateScene, card: Color, ink: Color, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "picture").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "t",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val wave = sin(t * 2 * PI).toFloat()
        drawRoundRect(card.copy(alpha = 0.72f), cornerRadius = CornerRadius(w * 0.08f))
        fun box(x: Float, y: Float, bw: Float, bh: Float, colour: Color, r: Float = 0.03f) =
            drawRoundRect(colour, Offset(w * x, h * y), Size(w * bw, h * bh), CornerRadius(w * r))
        fun dot(x: Float, y: Float, r: Float, colour: Color) = drawCircle(colour, w * r, Offset(w * x, h * y))
        fun triangle(x: Float, y: Float, s: Float, colour: Color) = drawPath(
            Path().apply {
                moveTo(w * x - w * s * 0.6f, h * y - w * s)
                lineTo(w * x + w * s, h * y)
                lineTo(w * x - w * s * 0.6f, h * y + w * s)
                close()
            },
            colour,
        )
        val faint = ink.copy(alpha = 0.12f)
        when (scene) {
            UpdateScene.MENU -> {
                listOf(Sage, Sky, Lilac, Peach).forEachIndexed { i, c ->
                    val lift = sin((t * 2 - i * 0.18f) * PI).toFloat()
                    dot(0.2f + i * 0.2f, 0.24f - 0.025f * lift, 0.075f, c)
                }
                repeat(4) { i ->
                    val y = 0.44f + i * 0.12f
                    box(0.12f, y, 0.76f, 0.085f, faint)
                    dot(0.19f, y + 0.042f, 0.022f, ink.copy(alpha = 0.4f))
                    box(0.25f, y + 0.028f, 0.3f + 0.08f * (i % 2), 0.028f, ink.copy(alpha = 0.3f))
                }
            }
            UpdateScene.MINI -> {
                box(0.1f, 0.14f, 0.8f, 0.32f, faint, 0.05f)
                val top = 0.62f
                box(0.1f, top, 0.8f, 0.2f, ink.copy(alpha = 0.08f), 0.06f)
                box(0.14f, top + 0.04f, 0.12f, 0.12f, Rose)
                box(0.3f, top + 0.06f, 0.32f, 0.028f, ink.copy(alpha = 0.55f))
                box(0.3f, top + 0.12f, 0.22f, 0.024f, ink.copy(alpha = 0.3f))
                triangle(0.76f, top + 0.1f, 0.035f, ink.copy(alpha = 0.7f))
                val y = h * top
                drawLine(faint, Offset(w * 0.16f, y), Offset(w * 0.84f, y), w * 0.012f, StrokeCap.Round)
                drawLine(Rose, Offset(w * 0.16f, y), Offset(w * (0.16f + 0.68f * t), y), w * 0.012f, StrokeCap.Round)
                drawCircle(Rose, w * 0.016f, Offset(w * (0.16f + 0.68f * t), y))
            }
            UpdateScene.PODCAST -> listOf(Lilac, Rose, Sky, Sage).forEachIndexed { i, c ->
                val lift = 0.02f * sin((t * 2 + i * 0.5f) * PI).toFloat()
                val x = 0.12f + (i % 2) * 0.4f
                val y = 0.14f + (i / 2) * 0.38f + lift
                box(x, y, 0.36f, 0.32f, c, 0.05f)
                dot(x + 0.23f, y + 0.2f, 0.07f, Color.White.copy(alpha = 0.55f))
                box(x + 0.05f, y + 0.05f, 0.18f, 0.03f, Color.White.copy(alpha = 0.85f))
            }
            UpdateScene.DOWNLOAD -> {
                val drop = 0.12f * t
                val stroke = w * 0.045f
                drawLine(Sky, Offset(w * 0.5f, h * (0.18f + drop)), Offset(w * 0.5f, h * (0.46f + drop)), stroke, StrokeCap.Round)
                drawLine(Sky, Offset(w * 0.38f, h * (0.35f + drop)), Offset(w * 0.5f, h * (0.47f + drop)), stroke, StrokeCap.Round)
                drawLine(Sky, Offset(w * 0.62f, h * (0.35f + drop)), Offset(w * 0.5f, h * (0.47f + drop)), stroke, StrokeCap.Round)
                box(0.18f, 0.74f, 0.64f, 0.05f, faint)
                box(0.18f, 0.74f, 0.64f * t.coerceAtLeast(0.05f), 0.05f, Sage)
            }
            UpdateScene.VIDEO -> {
                box(0.1f, 0.2f, 0.8f, 0.5f, Lilac, 0.05f)
                dot(0.5f, 0.45f, 0.11f + 0.008f * wave, Color.White.copy(alpha = 0.85f))
                triangle(0.5f, 0.45f, 0.045f, Lilac)
                box(0.1f, 0.78f, 0.8f, 0.022f, faint)
                box(0.1f, 0.78f, 0.8f * t.coerceAtLeast(0.03f), 0.022f, Rose)
            }
            UpdateScene.BUTTON -> {
                drawCircle(Rose.copy(alpha = 0.5f * (1f - t)), w * (0.2f + 0.16f * t), center, style = Stroke(w * 0.012f))
                drawCircle(ink.copy(alpha = 0.6f), w * 0.2f, center, style = Stroke(w * 0.022f))
                triangle(0.5f, 0.5f, 0.075f, ink.copy(alpha = 0.85f))
            }
            UpdateScene.LIBRARY -> {
                listOf(0.1f, 0.39f, 0.68f).forEachIndexed { i, x ->
                    box(x, 0.14f, 0.23f, 0.1f, if (i == (t * 3).toInt().coerceAtMost(2)) Sky else faint, 0.07f)
                }
                repeat(3) { i ->
                    val y = 0.34f + i * 0.19f
                    box(0.12f, y, 0.15f, 0.15f, listOf(Rose, Peach, Sage)[i])
                    box(0.32f, y + 0.035f, 0.45f, 0.03f, ink.copy(alpha = 0.4f))
                    box(0.32f, y + 0.09f, 0.3f, 0.025f, ink.copy(alpha = 0.22f))
                }
            }
            UpdateScene.TOGETHER -> {
                repeat(3) { i ->
                    val p = (t + i / 3f) % 1f
                    drawCircle(Lilac.copy(alpha = 0.6f * (1f - p)), w * (0.16f + 0.3f * p), center, style = Stroke(w * 0.01f))
                }
                dot(0.38f, 0.5f + 0.015f * wave, 0.13f, Rose)
                dot(0.62f, 0.5f - 0.015f * wave, 0.13f, Sky)
                dot(0.38f, 0.47f + 0.015f * wave, 0.042f, Color.White)
                dot(0.62f, 0.47f - 0.015f * wave, 0.042f, Color.White)
            }
            UpdateScene.MUSIC -> {
                val colours = listOf(Rose, Peach, Lilac, Sky, Sage, Lilac, Rose)
                colours.forEachIndexed { i, c -> bar(i, t, c) }
            }
        }
    }
}

/** One bar of a gently moving equaliser. */
private fun DrawScope.bar(i: Int, t: Float, colour: Color) {
    val tall = size.height * (0.22f + 0.3f * kotlin.math.abs(sin((t + i * 0.17f) * PI).toFloat()))
    val width = size.width * 0.07f
    val x = size.width * (0.14f + i * 0.11f)
    drawRoundRect(colour, Offset(x, size.height / 2f - tall / 2f), Size(width, tall), CornerRadius(width / 2f))
}
