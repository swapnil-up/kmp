package com.soundsentinel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SignalMeter(level: Float, rawLevel: Float = 0f, triggerThreshold: Float, releaseThreshold: Float) {
    val meterScale = { v: Float -> (v * 25f).coerceIn(0f, 1f) }

    val displayLevel = meterScale(level)
    val displayRaw = meterScale(rawLevel)

    val fillColor = when {
        displayLevel < 0.25f -> Color(0xFF4CAF50)
        displayLevel < 0.50f -> Color(0xFFFFC107)
        else -> Color(0xFFF44336)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Signal Level",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(level * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val barH = h * 0.6f
                val rawBarH = h * 0.25f
                val rawFillW = w * displayRaw
                val fillW = w * displayLevel
                drawRect(
                    color = fillColor.copy(alpha = 0.4f),
                    topLeft = Offset(0f, 0f),
                    size = Size(rawFillW, rawBarH),
                )
                drawRect(
                    color = fillColor,
                    topLeft = Offset(0f, h - barH),
                    size = Size(fillW, barH),
                )
                val displayTrigger = meterScale(triggerThreshold)
                val displayRelease = meterScale(releaseThreshold)
                val triggerX = w * displayTrigger
                drawLine(
                    color = Color.White,
                    start = Offset(triggerX, 0f),
                    end = Offset(triggerX, h),
                    strokeWidth = 2.dp.toPx(),
                )
                val releaseX = w * displayRelease
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(releaseX, 0f),
                    end = Offset(releaseX, h),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "T: ${(triggerThreshold * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text(
                text = "R: ${(releaseThreshold * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}
