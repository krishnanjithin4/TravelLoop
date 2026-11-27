package com.example.travelloop.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.travelloop.ui.theme.TLBlue

@Composable
fun JourneyProgressBar(
    totalStops: Int,
    currentStopIndex: Int,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(24.dp)) {
        val width = size.width
        val centerY = size.height / 2
        val stopSpacing = width / (totalStops - 1).coerceAtLeast(1)

        // Draw background line
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Draw progress line
        val progressWidth = if (isCompleted) width else stopSpacing * currentStopIndex
        drawLine(
            color = TLBlue,
            start = Offset(0f, centerY),
            end = Offset(progressWidth, centerY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Draw stop circles
        for (i in 0 until totalStops) {
            val centerX = i * stopSpacing
            val color = if (i <= currentStopIndex || isCompleted) TLBlue else Color.LightGray
            drawCircle(
                color = color,
                radius = 6.dp.toPx(),
                center = Offset(centerX, centerY)
            )
            // Inner white dot for the current stop
            if (i == currentStopIndex && !isCompleted) {
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(centerX, centerY)
                )
            }
        }
    }
}
