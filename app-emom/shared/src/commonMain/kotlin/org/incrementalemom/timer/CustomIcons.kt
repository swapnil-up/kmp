package org.incrementalemom.timer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val IconSize = Modifier.size(24.dp)
private val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
fun PlayArrowIcon(tint: Color) {
    Canvas(modifier = IconSize) {
        val h = size.height
        val w = size.width
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.15f)
            lineTo(w * 0.85f, h * 0.5f)
            lineTo(w * 0.25f, h * 0.85f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun ListIcon(tint: Color) {
    Canvas(modifier = IconSize) {
        val spacing = size.height / 6
        val y1 = size.height * 0.25f
        val y2 = size.height * 0.5f
        val y3 = size.height * 0.75f
        val start = size.width * 0.25f
        val end = size.width * 0.75f
        drawLine(tint, Offset(start, y1), Offset(end, y1), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(tint, Offset(start, y2), Offset(end, y2), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(tint, Offset(start, y3), Offset(end, y3), strokeWidth = 2f, cap = StrokeCap.Round)
    }
}

@Composable
fun ArrowBackIcon(tint: Color) {
    Canvas(modifier = IconSize) {
        val h = size.height
        val w = size.width
        val arrow = Path().apply {
            moveTo(w * 0.75f, h * 0.15f)
            lineTo(w * 0.25f, h * 0.5f)
            lineTo(w * 0.75f, h * 0.85f)
        }
        drawPath(arrow, color = tint, style = stroke)
    }
}

@Composable
fun SettingsIcon(tint: Color) {
    Canvas(modifier = IconSize) {
        val cx = size.width / 2
        val cy = size.height / 2
        val r = size.width * 0.28f
        drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
        drawCircle(tint, radius = r * 0.4f, center = Offset(cx, cy))
    }
}

@Composable
fun HelpIcon(tint: Color) {
    Canvas(modifier = IconSize) {
        val cx = size.width / 2
        val cy = size.height / 2
        val r = size.width * 0.4f
        drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
        val path = Path().apply {
            moveTo(size.width * 0.42f, size.height * 0.35f)
            cubicTo(
                size.width * 0.42f, size.height * 0.18f,
                size.width * 0.65f, size.height * 0.2f,
                size.width * 0.6f, size.height * 0.4f
            )
            cubicTo(
                size.width * 0.58f, size.height * 0.48f,
                size.width * 0.5f, size.height * 0.5f,
                size.width * 0.5f, size.height * 0.58f
            )
        }
        drawPath(path, color = tint, style = stroke)
        drawCircle(tint, radius = 1.5f, center = Offset(size.width * 0.5f, size.height * 0.75f))
    }
}
