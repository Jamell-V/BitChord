package com.music.bitchord.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp

/** Audiomix: plus and download drawn with a heavy line, as Spotify draws them. */
object ThickIcons {
    val Add: ImageVector by lazy { drawn("ThickAdd", 3.4f) { moveTo(12f, 4.5f); verticalLineTo(19.5f); moveTo(4.5f, 12f); horizontalLineTo(19.5f) } }

    val AddCircle: ImageVector by lazy {
        drawn("ThickAddCircle", 2.7f) {
            ring()
            moveTo(12f, 7.4f); verticalLineTo(16.6f); moveTo(7.4f, 12f); horizontalLineTo(16.6f)
        }
    }

    val Download: ImageVector by lazy {
        drawn("ThickDownload", 3.2f) { moveTo(12f, 4f); verticalLineTo(19f); moveTo(5.5f, 12.8f); lineTo(12f, 19.3f); lineTo(18.5f, 12.8f) }
    }

    val DownloadCircle: ImageVector by lazy {
        drawn("ThickDownloadCircle", 2.7f) {
            ring()
            moveTo(12f, 7f); verticalLineTo(16.4f); moveTo(8f, 12.6f); lineTo(12f, 16.6f); lineTo(16f, 12.6f)
        }
    }

    private fun PathBuilder.ring() {
        moveTo(12f, 2.4f)
        arcTo(9.6f, 9.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 11.99f, y1 = 2.4f)
        close()
    }

    private fun drawn(name: String, width: Float, path: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = androidx.compose.ui.graphics.vector.PathData(path),
                stroke = SolidColor(Color.Black), strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
}
