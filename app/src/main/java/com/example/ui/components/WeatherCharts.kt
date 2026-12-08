package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TemperatureUnit
import com.example.domain.model.HourlyForecastPoint
import com.example.domain.model.WeatherMappers
import com.example.ui.theme.LocalAppStrings
import kotlin.math.roundToInt

@Composable
fun HourlyTemperatureChartCard(
    hours: List<HourlyForecastPoint>,
    tempUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    if (hours.isEmpty()) return
    val strings = LocalAppStrings.current
    var selectedIdx by remember(hours) { mutableIntStateOf(0) }
    val selected = hours.getOrNull(selectedIdx) ?: hours.first()

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.hourlyTempGraph,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${selected.timeIso.substringAfter('T', "").take(5)}  •  ${WeatherMappers.formatTemp(selected.temperatureC, tempUnit)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = primary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .pointerInput(hours) {
                        detectTapGestures { offset ->
                            val step = size.width.toFloat() / (hours.size - 1).coerceAtLeast(1)
                            val idx = (offset.x / step).roundToInt().coerceIn(0, hours.lastIndex)
                            selectedIdx = idx
                        }
                    },
            ) {
                val temps = hours.map { WeatherMappers.convertTemp(it.temperatureC, tempUnit).toFloat() }
                val minT = (temps.minOrNull() ?: 0f) - 1.5f
                val maxT = (temps.maxOrNull() ?: 1f) + 1.5f
                val range = (maxT - minT).coerceAtLeast(2f)

                val topPad = 18f
                val bottomPad = 18f
                val plotH = size.height - topPad - bottomPad
                val stepX = size.width / (hours.size - 1).coerceAtLeast(1)

                val points = temps.mapIndexed { idx, t ->
                    val x = idx * stepX
                    val y = topPad + plotH * (1f - (t - minT) / range)
                    Offset(x, y)
                }

                // Subtle grid lines
                for (g in 0..2) {
                    val y = topPad + (plotH / 2f) * g
                    drawLine(
                        color = outline.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f,
                    )
                }

                // Area fill path
                val fillPath = Path().apply {
                    moveTo(points.first().x, size.height - bottomPad)
                    lineTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                    lineTo(points.last().x, size.height - bottomPad)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.35f), Color.Transparent),
                        startY = topPad,
                        endY = size.height - bottomPad,
                    ),
                )

                // Curve stroke
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = primary,
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )

                // Selected marker
                val selPt = points.getOrNull(selectedIdx)
                if (selPt != null) {
                    drawLine(
                        color = tertiary.copy(alpha = 0.55f),
                        start = Offset(selPt.x, topPad),
                        end = Offset(selPt.x, size.height - bottomPad),
                        strokeWidth = 2.5f,
                    )
                    drawCircle(color = tertiary, radius = 9f, center = selPt)
                    drawCircle(color = Color.White, radius = 4f, center = selPt)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val indices = listOf(0, hours.size / 4, hours.size / 2, (hours.size * 3) / 4, hours.lastIndex).distinct()
                indices.forEach { idx ->
                    val pt = hours[idx]
                    Text(
                        text = pt.timeIso.substringAfter('T', "").take(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun RainProbabilityChartCard(
    hours: List<HourlyForecastPoint>,
    modifier: Modifier = Modifier,
) {
    if (hours.isEmpty()) return
    val strings = LocalAppStrings.current
    var selectedIdx by remember(hours) { mutableIntStateOf(0) }
    val selected = hours.getOrNull(selectedIdx) ?: hours.first()

    val barColor = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.rainProbGraph,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${selected.timeIso.substringAfter('T', "").take(5)} • ${selected.precipitationProbability}% (${String.format("%.1f", selected.precipitationMm)} mm)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = secondary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(125.dp)
                    .pointerInput(hours) {
                        detectTapGestures { offset ->
                            val barSlot = size.width.toFloat() / hours.size.coerceAtLeast(1)
                            val idx = (offset.x / barSlot).toInt().coerceIn(0, hours.lastIndex)
                            selectedIdx = idx
                        }
                    },
            ) {
                val slotW = size.width / hours.size.coerceAtLeast(1)
                val barW = (slotW * 0.56f).coerceAtLeast(4f)
                val maxH = size.height - 12f

                // Baseline
                drawLine(
                    color = outline.copy(alpha = 0.4f),
                    start = Offset(0f, size.height - 2f),
                    end = Offset(size.width, size.height - 2f),
                    strokeWidth = 2f,
                )

                hours.forEachIndexed { idx, pt ->
                    val frac = (pt.precipitationProbability / 100f).coerceIn(0.03f, 1f)
                    val barH = maxH * frac
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = size.height - 2f - barH
                    val isSelected = idx == selectedIdx
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isSelected) {
                                listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                            } else {
                                listOf(barColor.copy(alpha = 0.75f), secondary.copy(alpha = 0.35f))
                            },
                            startY = y,
                            endY = size.height,
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val indices = listOf(0, hours.size / 4, hours.size / 2, (hours.size * 3) / 4, hours.lastIndex).distinct()
                indices.forEach { idx ->
                    Text(
                        text = hours[idx].timeIso.substringAfter('T', "").take(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
