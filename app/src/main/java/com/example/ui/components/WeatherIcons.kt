package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.domain.model.WeatherConditionCategory
import com.example.domain.model.WeatherMappers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherConditionIcon(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier.size(48.dp),
) {
    val category = WeatherMappers.classifyWmoCode(weatherCode)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (category) {
            WeatherConditionCategory.CLEAR -> {
                if (isDay) drawSun(Offset(w * 0.5f, h * 0.5f), w * 0.24f)
                else drawMoon(Offset(w * 0.5f, h * 0.5f), w * 0.28f)
            }
            WeatherConditionCategory.PARTLY_CLOUDY -> {
                if (isDay) drawSun(Offset(w * 0.36f, h * 0.34f), w * 0.17f)
                else drawMoon(Offset(w * 0.36f, h * 0.34f), w * 0.19f)
                drawCloud(Offset(w * 0.54f, h * 0.58f), w * 0.64f, Color(0xFFE0F2FE), Color(0xFF93C5FD))
            }
            WeatherConditionCategory.CLOUDY -> {
                drawCloud(Offset(w * 0.44f, h * 0.42f), w * 0.52f, Color(0xFF94A3B8), Color(0xFF64748B))
                drawCloud(Offset(w * 0.54f, h * 0.56f), w * 0.66f, Color(0xFFE2E8F0), Color(0xFF94A3B8))
            }
            WeatherConditionCategory.FOG -> {
                drawCloud(Offset(w * 0.5f, h * 0.40f), w * 0.62f, Color(0xFFCBD5E1), Color(0xFF94A3B8))
                val fogColor = Color(0xFF94A3B8)
                for (i in 0..2) {
                    val y = h * (0.68f + i * 0.11f)
                    drawLine(
                        color = fogColor,
                        start = Offset(w * 0.22f, y),
                        end = Offset(w * 0.78f, y),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            WeatherConditionCategory.DRIZZLE,
            WeatherConditionCategory.RAIN,
            WeatherConditionCategory.FREEZING_RAIN,
            WeatherConditionCategory.SHOWERS -> {
                drawCloud(Offset(w * 0.5f, h * 0.42f), w * 0.68f, Color(0xFFCBD5E1), Color(0xFF64748B))
                val dropColor = if (category == WeatherConditionCategory.FREEZING_RAIN) Color(0xFF67E8F9) else Color(0xFF38BDF8)
                val dropCount = if (category == WeatherConditionCategory.DRIZZLE) 2 else 3
                val startX = if (dropCount == 2) 0.38f else 0.30f
                for (i in 0 until dropCount) {
                    val x = w * (startX + i * 0.19f)
                    drawRainDrop(Offset(x, h * 0.72f), w * 0.07f, dropColor)
                }
            }
            WeatherConditionCategory.SNOW -> {
                drawCloud(Offset(w * 0.5f, h * 0.42f), w * 0.68f, Color(0xFFE2E8F0), Color(0xFF94A3B8))
                for (i in 0..2) {
                    val x = w * (0.30f + i * 0.20f)
                    drawCircle(
                        color = Color(0xFFE0F2FE),
                        radius = w * 0.055f,
                        center = Offset(x, h * (0.76f + (i % 2) * 0.07f)),
                    )
                }
            }
            WeatherConditionCategory.THUNDERSTORM -> {
                drawCloud(Offset(w * 0.5f, h * 0.39f), w * 0.70f, Color(0xFF94A3B8), Color(0xFF475569))
                val bolt = Path().apply {
                    moveTo(w * 0.52f, h * 0.55f)
                    lineTo(w * 0.40f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.72f)
                    lineTo(w * 0.43f, h * 0.90f)
                    lineTo(w * 0.62f, h * 0.67f)
                    lineTo(w * 0.51f, h * 0.67f)
                    close()
                }
                drawPath(bolt, color = Color(0xFFFBBF24))
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B)),
            center = center,
            radius = radius * 1.15f,
        ),
        radius = radius,
        center = center,
    )
    val rayStart = radius * 1.25f
    val rayEnd = radius * 1.58f
    for (i in 0 until 8) {
        val angle = (i * 45.0) * PI / 180.0
        val sx = center.x + (cos(angle) * rayStart).toFloat()
        val sy = center.y + (sin(angle) * rayStart).toFloat()
        val ex = center.x + (cos(angle) * rayEnd).toFloat()
        val ey = center.y + (sin(angle) * rayEnd).toFloat()
        drawLine(
            color = Color(0xFFFBBF24),
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = radius * 0.16f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawMoon(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15)),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = Color(0xFF0D1833).copy(alpha = 0.85f),
        radius = radius * 0.78f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.28f),
    )
}

private fun DrawScope.drawCloud(
    center: Offset,
    width: Float,
    topColor: Color,
    bottomColor: Color,
) {
    val h = width * 0.56f
    val left = center.x - width / 2f
    val bottom = center.y + h / 2f

    val brush = Brush.verticalGradient(
        colors = listOf(topColor, bottomColor),
        startY = center.y - h * 0.6f,
        endY = bottom,
    )

    drawRoundRect(
        brush = brush,
        topLeft = Offset(left, center.y - h * 0.15f),
        size = Size(width, h * 0.65f),
        cornerRadius = CornerRadius(h * 0.32f, h * 0.32f),
    )
    drawCircle(
        brush = brush,
        radius = width * 0.25f,
        center = Offset(left + width * 0.34f, center.y - h * 0.18f),
    )
    drawCircle(
        brush = brush,
        radius = width * 0.29f,
        center = Offset(left + width * 0.60f, center.y - h * 0.26f),
    )
}

private fun DrawScope.drawRainDrop(top: Offset, width: Float, color: Color) {
    val path = Path().apply {
        moveTo(top.x, top.y)
        lineTo(top.x - width * 0.65f, top.y + width * 1.4f)
        lineTo(top.x + width * 0.65f, top.y + width * 1.4f)
        close()
    }
    drawPath(path, color = color)
    drawCircle(
        color = color,
        radius = width * 0.65f,
        center = Offset(top.x, top.y + width * 1.4f),
    )
}
