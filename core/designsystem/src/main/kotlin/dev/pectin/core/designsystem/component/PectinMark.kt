package dev.pectin.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val PECTIN_MARK_PATH =
    "M 78.00,54.00 Q 91.59,67.68 72.39,69.43 Q 74.00,88.64 58.17,77.64 " +
        "Q 47.05,93.39 42.00,74.78 Q 23.36,79.71 31.45,62.21 Q 14.00,54.00 " +
        "31.45,45.79 Q 23.36,28.29 42.00,33.22 Q 47.05,14.61 58.17,30.36 " +
        "Q 74.00,19.36 72.39,38.57 Q 91.59,40.32 78.00,54.00 Z"

/**
 * Static in-app brand mark. It uses the exact launcher path as a mask and
 * fills it with pectinOrbBrush(), so the mark follows Material You colors
 * while remaining identical in silhouette to the launcher icon.
 *
 * Launcher and system-splash icons stay drawable resources; Android adaptive
 * icons cannot consume runtime Compose color schemes.
 */
@Composable
fun PectinMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    contentDescriptionText: String? = "Pectin",
) {
    val basePath = remember {
        PathParser().parsePathString(PECTIN_MARK_PATH).toPath()
    }
    val brush = pectinOrbBrush()
    Canvas(
        modifier = modifier
            .then(Modifier.size(size))
            .then(
                if (contentDescriptionText == null) {
                    Modifier
                } else {
                    Modifier.semantics { contentDescription = contentDescriptionText }
                },
            ),
    ) {
        val path = Path().apply { addPath(basePath, Offset.Zero) }
        val bounds = path.getBounds()
        if (bounds.width <= 0f || bounds.height <= 0f) return@Canvas
        val scale = minOf(this.size.width / bounds.width, this.size.height / bounds.height)
        path.transform(
            Matrix().apply {
                translate(
                    (this@Canvas.size.width - bounds.width * scale) / 2f - bounds.left * scale,
                    (this@Canvas.size.height - bounds.height * scale) / 2f - bounds.top * scale,
                )
                scale(scale, scale)
            },
        )
        drawPath(path = path, brush = brush)
    }
}
