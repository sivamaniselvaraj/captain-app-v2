package com.octanovus.ui

import androidx.compose.foundation.Canvas as DrawCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small line icons drawn with Canvas on a 24-unit grid (no icon library, no emoji).
 * Each takes its size and colour; they are decoration, so the button around them carries the
 * content description.
 */

/** Draws [block] on a 24 x 24 grid scaled to [size], with a round 2-unit stroke. */
@Composable
private fun LineIcon(size: Dp, color: Color, modifier: Modifier, block: DrawScope.(s: Float, stroke: Stroke) -> Unit) {
    DrawCanvas(modifier.size(size)) {
        val s = this.size.width / 24f
        block(s, Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun path(s: Float, vararg points: Pair<Float, Float>): Path = Path().apply {
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s) }
}

@Composable
internal fun BackIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 20.dp) =
    LineIcon(size, color, modifier) { s, st -> drawPath(path(s, 15f to 5f, 8f to 12f, 15f to 19f), color, style = st) }

@Composable
internal fun MenuIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 20.dp) =
    LineIcon(size, color, modifier) { s, st ->
        listOf(7f, 12f, 17f).forEach { y ->
            drawLine(color, Offset(4f * s, y * s), Offset(20f * s, y * s), strokeWidth = st.width, cap = StrokeCap.Round)
        }
    }

@Composable
internal fun PersonIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 20.dp) =
    LineIcon(size, color, modifier) { s, st ->
        drawCircle(color, radius = 4f * s, center = Offset(12f * s, 8f * s), style = st)
        val body = Path().apply {
            moveTo(4f * s, 21f * s)
            cubicTo(5f * s, 17f * s, 8f * s, 15f * s, 12f * s, 15f * s)
            cubicTo(16f * s, 15f * s, 19f * s, 17f * s, 20f * s, 21f * s)
        }
        drawPath(body, color, style = st)
    }

@Composable
internal fun BellIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 20.dp) =
    LineIcon(size, color, modifier) { s, st ->
        val bell = Path().apply {
            moveTo(6f * s, 16f * s)
            lineTo(6f * s, 11f * s)
            cubicTo(6f * s, 7.7f * s, 8.7f * s, 5f * s, 12f * s, 5f * s)
            cubicTo(15.3f * s, 5f * s, 18f * s, 7.7f * s, 18f * s, 11f * s)
            lineTo(18f * s, 16f * s)
            lineTo(20f * s, 18f * s)
            lineTo(4f * s, 18f * s)
            close()
        }
        drawPath(bell, color, style = st)
        val clapper = Path().apply {
            moveTo(10f * s, 20.5f * s)
            cubicTo(10.5f * s, 21.5f * s, 13.5f * s, 21.5f * s, 14f * s, 20.5f * s)
        }
        drawPath(clapper, color, style = st)
    }

/** Fork and knife: the dine-in symbol on a My orders card. */
@Composable
internal fun ForkKnifeIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 18.dp) =
    LineIcon(size, color, modifier) { s, st ->
        drawPath(path(s, 5f to 3f, 5f to 8f), color, style = st)
        drawPath(path(s, 9f to 3f, 9f to 8f), color, style = st)
        val prongs = Path().apply {
            moveTo(5f * s, 8f * s)
            cubicTo(5f * s, 10.5f * s, 9f * s, 10.5f * s, 9f * s, 8f * s)
        }
        drawPath(prongs, color, style = st)
        drawPath(path(s, 7f to 3f, 7f to 21f), color, style = st)
        val knife = Path().apply {
            moveTo(17f * s, 21f * s)
            lineTo(17f * s, 3f * s)
            cubicTo(15f * s, 4f * s, 14f * s, 7f * s, 14f * s, 13f * s)
            lineTo(17f * s, 13f * s)
        }
        drawPath(knife, color, style = st)
    }

/** Chevron down (collapsed card, dropdown) or up (expanded card). */
@Composable
internal fun ChevronIcon(up: Boolean = false, modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 16.dp) =
    LineIcon(size, color, modifier) { s, st ->
        drawPath(if (up) path(s, 6f to 15f, 12f to 9f, 18f to 15f) else path(s, 6f to 9f, 12f to 15f, 18f to 9f), color, style = st)
    }

@Composable
internal fun CheckIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 36.dp) =
    LineIcon(size, color, modifier) { s, st -> drawPath(path(s, 5f to 12f, 10f to 17f, 19f to 7f), color, style = st) }

@Composable
internal fun CloseIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 16.dp) =
    LineIcon(size, color, modifier) { s, st ->
        drawPath(path(s, 6f to 6f, 18f to 18f), color, style = st)
        drawPath(path(s, 18f to 6f, 6f to 18f), color, style = st)
    }

/** The keypad's delete key. */
@Composable
internal fun BackspaceIcon(modifier: Modifier = Modifier, color: Color = Ink, size: Dp = 26.dp) =
    LineIcon(size, color, modifier) { s, st ->
        drawPath(path(s, 21f to 5f, 9f to 5f, 3f to 12f, 9f to 19f, 21f to 19f).apply { close() }, color, style = st)
        drawPath(path(s, 13f to 9f, 17f to 15f), color, style = st)
        drawPath(path(s, 17f to 9f, 13f to 15f), color, style = st)
    }

/** Round white button holding a Canvas icon. Same size and look as the glyph [RoundIconButton]. */
@Composable
internal fun RoundIconButton(description: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { icon() }
}

/** A small shopping-bag outline, the takeaway symbol. */
@Composable
internal fun BagIcon(modifier: Modifier = Modifier, color: Color = Ink) {
    DrawCanvas(modifier.size(22.dp)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(5f * s, 8f * s)
            lineTo(19f * s, 8f * s)
            lineTo(18f * s, 20f * s)
            lineTo(6f * s, 20f * s)
            close()
        }
        drawPath(body, color, style = stroke)
        val handle = Path().apply {
            moveTo(9f * s, 8f * s)
            lineTo(9f * s, 6f * s)
            arcTo(Rect(9f * s, 3f * s, 15f * s, 9f * s), 180f, 180f, false)
            lineTo(15f * s, 8f * s)
        }
        drawPath(handle, color, style = stroke)
    }
}
