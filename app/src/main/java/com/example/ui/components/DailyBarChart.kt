package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.util.BengaliFormat
import kotlin.math.max

data class DailyBarPoint(
    val dateIso: String,
    val label: String,
    val amount: Double,
)

@Composable
fun DailyCollectionBarChart(
    points: List<DailyBarPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return

    val maxValue = max(1.0, points.maxOf { it.amount })
    val hasAnyValue = points.any { it.amount > 0.0 }
    val scrollState = rememberScrollState()
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    val barWidthDp = 34.dp
    val spacingDp = 12.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(spacingDp),
            verticalAlignment = Alignment.Bottom,
        ) {
            points.forEach { pt ->
                val targetRatio = if (hasAnyValue) (pt.amount / maxValue).toFloat().coerceIn(0f, 1f) else 0f
                val animatedRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = tween(durationMillis = 420),
                    label = "bar_${pt.dateIso}",
                )
                val isPeak = hasAnyValue && pt.amount == maxValue

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(barWidthDp),
                ) {
                    Text(
                        text = if (pt.amount > 0.0) {
                            BengaliFormat.formatNumberBn(pt.amount)
                        } else {
                            "০"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                        color = if (isPeak) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Canvas(
                        modifier = Modifier
                            .width(24.dp)
                            .height(104.dp),
                    ) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        drawLine(
                            color = outlineColor.copy(alpha = 0.65f),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1f,
                            pathEffect = dash,
                        )
                        drawLine(
                            color = outlineColor.copy(alpha = 0.65f),
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 1f,
                            pathEffect = dash,
                        )
                        drawRoundRect(
                            color = outlineColor.copy(alpha = 0.35f),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(12f, 12f),
                        )
                        if (animatedRatio > 0.01f) {
                            val barHeight = max(12f, size.height * animatedRatio)
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isPeak) {
                                        listOf(EmeraldBright, EmeraldPrimary)
                                    } else {
                                        listOf(CobaltBright, CobaltPrimary)
                                    }
                                ),
                                topLeft = Offset(0f, size.height - barHeight),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
