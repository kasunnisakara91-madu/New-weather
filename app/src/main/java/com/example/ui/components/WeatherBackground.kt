package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.example.domain.model.WeatherConditionCategory
import com.example.domain.model.WeatherMappers
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun WeatherAtmosphericBackground(
    weatherCode: Int?,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val category = weatherCode?.let { WeatherMappers.classifyWmoCode(it) }

    val transition = rememberInfiniteTransition(label = "weather_bg")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bg_phase",
    )

    val gradientColors = if (isDark) {
        when (category) {
            WeatherConditionCategory.CLEAR -> if (isDay) {
                listOf(Color(0xFF0A1D44), Color(0xFF060D1F))
            } else {
                listOf(Color(0xFF07112B), Color(0xFF030712))
            }
            WeatherConditionCategory.RAIN,
            WeatherConditionCategory.SHOWERS,
            WeatherConditionCategory.DRIZZLE -> listOf(Color(0xFF0D213F), Color(0xFF060D1F))
            WeatherConditionCategory.THUNDERSTORM -> listOf(Color(0xFF171C3B), Color(0xFF050914))
            else -> listOf(Color(0xFF0B1938), Color(0xFF060D1F))
        }
    } else {
        when (category) {
            WeatherConditionCategory.CLEAR -> listOf(Color(0xFFDBEAFE), Color(0xFFEFF6FF))
            WeatherConditionCategory.RAIN,
            WeatherConditionCategory.SHOWERS,
            WeatherConditionCategory.THUNDERSTORM -> listOf(Color(0xFFCBD5E1), Color(0xFFEFF6FF))
            else -> listOf(Color(0xFFE0ECFF), Color(0xFFF8FAFC))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft radial glow
            val glowColor = when (category) {
                WeatherConditionCategory.CLEAR -> if (isDay) Color(0xFFFBBF24) else Color(0xFF38BDF8)
                WeatherConditionCategory.THUNDERSTORM -> Color(0xFF818CF8)
                else -> Color(0xFF38BDF8)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = if (isDark) 0.14f else 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.82f, h * 0.12f),
                    radius = w * 0.65f,
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.82f, h * 0.12f),
            )

            // Subtle rain streaks if rainy
            if (category == WeatherConditionCategory.RAIN ||
                category == WeatherConditionCategory.SHOWERS ||
                category == WeatherConditionCategory.DRIZZLE ||
                category == WeatherConditionCategory.THUNDERSTORM
            ) {
                val streakColor = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.18f) else Color(0xFF0284C7).copy(alpha = 0.15f)
                for (i in 0 until 18) {
                    val x = w * ((i * 0.063f + 0.03f) % 1f)
                    val yOffset = ((phase + i * 0.17f) % 1f) * h * 0.55f
                    drawLine(
                        color = streakColor,
                        start = Offset(x, yOffset),
                        end = Offset(x - 10f, yOffset + 34f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }
            } else if (!isDay && isDark) {
                // Subtle night stars
                val starPositions = listOf(
                    0.12f to 0.08f, 0.28f to 0.14f, 0.45f to 0.06f,
                    0.67f to 0.11f, 0.88f to 0.18f, 0.18f to 0.24f,
                )
                starPositions.forEachIndexed { idx, (px, py) ->
                    val twinkle = 0.25f + 0.35f * kotlin.math.abs(kotlin.math.sin((phase * 6.28f) + idx))
                    drawCircle(
                        color = Color.White.copy(alpha = twinkle),
                        radius = 2.5f,
                        center = Offset(w * px, h * py),
                    )
                }
            }
        }
        content()
    }
}
