package dev.pectin.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph

/**
 * The Pectin mark. Tapping morphs a 9-sided cookie into a circle using
 * [Morph] and the theme's expressive spatial spring. The path is drawn directly
 * in a [Canvas] so the mark's silhouette is independent of layout clipping.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphingMark(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
) {
    val motion = MaterialTheme.motionScheme
    val morph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Circle) }

    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = motion.slowSpatialSpec(),
        label = "pectin-mark-morph",
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 12f else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "pectin-mark-rotation",
    )

    val orbBrush = pectinOrbBrush()

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation }
            .shadow(3.dp, CircleShape)
            .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
            .padding(size * 0.11f)
            .clickable(
                role = Role.Button,
                onClickLabel = if (expanded) "Collapse Pectin mark" else "Expand Pectin mark",
                onClick = onToggle,
            )
            .semantics { contentDescription = "Pectin" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = morph.toPath(progress = progress, path = Path())
            val bounds = path.getBounds()
            if (bounds.width <= 0f || bounds.height <= 0f) return@Canvas
            val scale = minOf(this.size.width / bounds.width, this.size.height / bounds.height)
            val dx = (this.size.width - bounds.width * scale) / 2f - bounds.left * scale
            val dy = (this.size.height - bounds.height * scale) / 2f - bounds.top * scale
            path.transform(
                Matrix().apply {
                    translate(dx, dy)
                    scale(scale, scale)
                },
            )
            drawPath(path = path, brush = orbBrush)
        }
    }
}

/**
 * The Pectin orb: a light-centre radial gradient on the theme's primary tonal
 * pair, regardless of light/dark. This is the same visual language as the
 * launcher icon. Returns the paired content colour for initials.
 */
@Composable
fun pectinOrbBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val container = scheme.primaryContainer
    val centerIsContainer = primary.luminance() < container.luminance()
    return Brush.radialGradient(
        colors = if (centerIsContainer) listOf(container, primary) else listOf(primary, container),
    )
}

@Composable
fun pectinOrbContentColor(): androidx.compose.ui.graphics.Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.primary.luminance() < scheme.primaryContainer.luminance()) {
        scheme.onPrimaryContainer
    } else {
        scheme.onPrimary
    }
}

/** Small brand lockup used in app bars and the new-tab masthead. */
@Composable
fun PectinWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Pectin",
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
