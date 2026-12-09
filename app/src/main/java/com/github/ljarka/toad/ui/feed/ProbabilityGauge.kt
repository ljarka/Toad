package com.github.ljarka.toad.ui.feed

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.ljarka.toad.ui.theme.ToadColors

@Composable
fun ProbabilityGauge(
    score: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val animatedScore by animateFloatAsState(targetValue = score.toFloat(), label = "gauge-score")

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 4.dp.toPx()
            val radius = (this.size.minDimension - strokeWidth) / 2f
            val topLeft = Offset((this.size.width - radius * 2) / 2f, (this.size.height - radius * 2) / 2f)
            val arcSize = Size(radius * 2, radius * 2)

            drawArc(
                color = ToadColors.SoftWhite.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * (animatedScore / 100f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$score%",
            style = MaterialTheme.typography.labelMedium,
            color = ToadColors.SoftWhite,
            textAlign = TextAlign.Center,
        )
    }
}
