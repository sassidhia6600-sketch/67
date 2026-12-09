package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DayChip
import com.example.ui.theme.LocalNutritionAccents
import kotlin.math.abs

@Composable
fun CalorieRingGauge(
    consumedCalories: Long,
    targetCalories: Long,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetCalories.coerceAtLeast(1L)
    val rawProgress = consumedCalories.toFloat() / safeTarget.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1.15f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "calorie_ring_progress"
    )
    val remaining = targetCalories - consumedCalories
    val isOver = remaining < 0
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val ringColor = if (isOver) secondaryColor else primaryColor

    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Soft full track
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            val sweep = (animatedProgress.coerceIn(0f, 1f)) * 260f
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ringColor.copy(alpha = 0.78f), ringColor)
                    ),
                    startAngle = 140f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = abs(remaining).toString(),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isOver) {
                    stringResource(R.string.today_calories_over)
                } else {
                    stringResource(R.string.today_calories_remaining)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isOver) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MacroProgressRow(
    label: String,
    gramsLogged: Long,
    gramsTarget: Long,
    accentColor: Color,
    trackContainerColor: Color,
    modifier: Modifier = Modifier
) {
    val safeTarget = gramsTarget.coerceAtLeast(1L)
    val animatedFraction by animateFloatAsState(
        targetValue = (gramsLogged.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "macro_bar_$label"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${gramsLogged}g / ${gramsTarget}g",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(trackContainerColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun WeeklyCalorieBarChart(
    days: List<DayChip>,
    caloriesByDay: Map<String, Long>,
    targetCalories: Long,
    modifier: Modifier = Modifier
) {
    val maxDayCal = caloriesByDay.values.maxOrNull() ?: 0L
    val chartMax = maxOf(targetCalories, maxDayCal, 1200L).toFloat() * 1.12f
    val barColor = MaterialTheme.colorScheme.primary
    val overColor = MaterialTheme.colorScheme.secondary
    val emptyBarColor = MaterialTheme.colorScheme.outlineVariant
    val targetLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 8.dp)
        ) {
            val targetY = size.height * (1f - (targetCalories / chartMax))
            drawLine(
                color = targetLineColor,
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            val slotWidth = size.width / days.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())

            days.forEachIndexed { index, chip ->
                val cals = caloriesByDay[chip.dateKey] ?: 0L
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                if (cals <= 0L) {
                    val stubHeight = 8.dp.toPx()
                    drawRoundRect(
                        color = emptyBarColor,
                        topLeft = Offset(x, size.height - stubHeight),
                        size = Size(barWidth, stubHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                } else {
                    val barHeight = ((cals / chartMax) * size.height).coerceAtLeast(12.dp.toPx())
                    val color = if (cals > targetCalories * 1.12f) overColor else barColor
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            days.forEach { chip ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = chip.dayLabel.take(2),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (chip.isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (chip.isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        val accents = LocalNutritionAccents.current
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = barColor, label = "Within rhythm")
            LegendDot(color = accents.protein, label = "Above target")
            LegendDot(color = targetLineColor, label = "Goal ${targetCalories} kcal")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
