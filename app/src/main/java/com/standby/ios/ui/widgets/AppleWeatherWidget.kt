package com.standby.ios.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.R
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.weather.WeatherMapper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact visual match to the right side of the attached reference photo:
 * - City name + tilted white Apple location arrow
 * - Giant light/clean temperature with tabular numerals & degree symbol
 * - Custom Canvas-drawn Apple Weather glyph (glowing sun with 8 crisp rays by default)
 * - Condition name & H:xx° L:xx° range directly below
 */
@Composable
fun AppleWeatherWidget(
    weather: WeatherData,
    useCelsius: Boolean,
    useGps: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTemp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
    val highTemp = WeatherMapper.formatTemperature(weather.highCelsius, useCelsius)
    val lowTemp = WeatherMapper.formatTemperature(weather.lowCelsius, useCelsius)
    val conditionText = stringResource(WeatherMapper.conditionStringRes(weather.condition))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onRefresh
            )
            .padding(start = 18.dp, end = 24.dp, top = 18.dp, bottom = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val h = maxHeight
        val citySp = (h.value * 0.085f).coerceIn(18f, 30f).sp
        val tempSp = (h.value * 0.36f).coerceIn(72f, 134f).sp
        val detailSp = (h.value * 0.072f).coerceIn(15f, 25f).sp
        val iconSize = (h.value * 0.125f).coerceIn(28f, 46f).dp

        if (!weather.hasLoaded) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = if (weather.isLoading) stringResource(R.string.weather_locating)
                    else stringResource(R.string.weather_unavailable),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = (citySp.value * 0.9f).sp,
                    fontWeight = FontWeight.Medium
                )
            }
            return@BoxWithConstraints
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weather.cityName,
                    color = Color.White,
                    fontSize = citySp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (useGps) {
                    Spacer(modifier = Modifier.width(6.dp))
                    AppleLocationArrow(size = (citySp.value * 0.72f).dp)
                }
            }

            Text(
                text = "$currentTemp°",
                color = Color.White,
                fontSize = tempSp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-3.5).sp,
                lineHeight = tempSp * 0.98f,
                style = TextStyle(fontFeatureSettings = "tnum")
            )

            Spacer(modifier = Modifier.height((h.value * 0.04f).dp))

            AppleWeatherIcon(
                condition = weather.condition,
                size = iconSize
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = conditionText,
                color = Color.White,
                fontSize = detailSp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.weather_high_low, highTemp, lowTemp),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = detailSp,
                fontWeight = FontWeight.Normal,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
fun AppleLocationArrow(size: Dp, tint: Color = Color.White) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.92f, h * 0.08f)
            lineTo(w * 0.08f, h * 0.45f)
            lineTo(w * 0.46f, h * 0.54f)
            lineTo(w * 0.55f, h * 0.92f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun AppleWeatherIcon(
    condition: WeatherCondition,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (condition) {
            WeatherCondition.SUNNY -> drawAppleSun(Offset(w / 2f, h / 2f), w * 0.46f)
            WeatherCondition.CLEAR_NIGHT -> drawAppleMoon(Offset(w / 2f, h / 2f), w * 0.36f)
            WeatherCondition.PARTLY_CLOUDY -> {
                drawAppleSun(Offset(w * 0.38f, h * 0.36f), w * 0.28f)
                drawAppleCloud(Offset(w * 0.56f, h * 0.62f), w * 0.38f, Color(0xFFF2F2F7))
            }
            WeatherCondition.CLOUDY -> {
                drawAppleCloud(Offset(w * 0.42f, h * 0.44f), w * 0.32f, Color(0xFFAEAEB2))
                drawAppleCloud(Offset(w * 0.55f, h * 0.60f), w * 0.40f, Color(0xFFF2F2F7))
            }
            WeatherCondition.FOG -> {
                drawAppleCloud(Offset(w * 0.50f, h * 0.40f), w * 0.36f, Color(0xFFD1D1D6))
                val lineColor = Color(0xFFAEAEB2)
                for (i in 0..1) {
                    val y = h * (0.72f + i * 0.14f)
                    drawLine(
                        color = lineColor,
                        start = Offset(w * 0.18f, y),
                        end = Offset(w * 0.82f, y),
                        strokeWidth = h * 0.065f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> {
                drawAppleCloud(Offset(w * 0.50f, h * 0.38f), w * 0.38f, Color(0xFFE5E5EA))
                val dropColor = Color(0xFF64D2FF)
                val xs = listOf(0.32f, 0.50f, 0.68f)
                xs.forEachIndexed { idx, xFrac ->
                    val yTop = h * if (idx == 1) 0.66f else 0.62f
                    drawLine(
                        color = dropColor,
                        start = Offset(w * xFrac, yTop),
                        end = Offset(w * (xFrac - 0.06f), yTop + h * 0.20f),
                        strokeWidth = w * 0.065f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherCondition.SNOW -> {
                drawAppleCloud(Offset(w * 0.50f, h * 0.38f), w * 0.38f, Color(0xFFE5E5EA))
                val xs = listOf(0.32f, 0.50f, 0.68f)
                xs.forEachIndexed { idx, xFrac ->
                    drawCircle(
                        color = Color(0xFFD9F3FF),
                        radius = w * 0.055f,
                        center = Offset(w * xFrac, h * if (idx == 1) 0.78f else 0.70f)
                    )
                }
            }
            WeatherCondition.THUNDERSTORM -> {
                drawAppleCloud(Offset(w * 0.50f, h * 0.36f), w * 0.38f, Color(0xFFD1D1D6))
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.52f)
                    lineTo(w * 0.38f, h * 0.74f)
                    lineTo(w * 0.50f, h * 0.74f)
                    lineTo(w * 0.44f, h * 0.96f)
                    lineTo(w * 0.64f, h * 0.68f)
                    lineTo(w * 0.52f, h * 0.68f)
                    close()
                }
                drawPath(bolt, color = Color(0xFFFFD60A))
            }
        }
    }
}

private fun DrawScope.drawAppleSun(center: Offset, radius: Float) {
    // Soft subtle halo glow matching iOS Weather icon on OLED black
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x55FFD60A),
                Color(0x00FFD60A)
            ),
            center = center,
            radius = radius * 1.35f
        ),
        radius = radius * 1.35f,
        center = center
    )
    // 8 crisp rounded rays
    val rayInner = radius * 0.70f
    val rayOuter = radius * 1.02f
    for (i in 0 until 8) {
        val rad = i * 45.0 * PI / 180.0
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        drawLine(
            color = Color(0xFFFFD60A),
            start = Offset(center.x + rayInner * c, center.y + rayInner * s),
            end = Offset(center.x + rayOuter * c, center.y + rayOuter * s),
            strokeWidth = radius * 0.17f,
            cap = StrokeCap.Round
        )
    }
    // Core warm yellow disc
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFE566), Color(0xFFFFCC00)),
            startY = center.y - radius * 0.5f,
            endY = center.y + radius * 0.5f
        ),
        radius = radius * 0.48f,
        center = center
    )
}

private fun DrawScope.drawAppleMoon(center: Offset, radius: Float) {
    val path = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius, center.y - radius,
                center.x + radius, center.y + radius
            )
        )
    }
    val cut = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x - radius * 0.42f, center.y - radius * 1.1f,
                center.x + radius * 1.2f, center.y + radius * 0.52f
            )
        )
    }
    val crescent = Path().apply {
        op(path, cut, androidx.compose.ui.graphics.PathOperation.Difference)
    }
    drawPath(crescent, color = Color(0xFFE5E5FF))
    drawCircle(
        color = Color(0xFFFFF7C2),
        radius = radius * 0.11f,
        center = Offset(center.x + radius * 0.65f, center.y - radius * 0.45f)
    )
    drawCircle(
        color = Color(0xFFFFF7C2),
        radius = radius * 0.08f,
        center = Offset(center.x + radius * 0.25f, center.y - radius * 0.85f)
    )
}

private fun DrawScope.drawAppleCloud(center: Offset, widthRadius: Float, color: Color) {
    val baseW = widthRadius * 1.7f
    val baseH = widthRadius * 0.58f
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - baseW / 2f, center.y - baseH * 0.1f),
        size = Size(baseW, baseH),
        cornerRadius = CornerRadius(baseH / 2f, baseH / 2f)
    )
    drawCircle(
        color = color,
        radius = widthRadius * 0.48f,
        center = Offset(center.x - widthRadius * 0.22f, center.y - widthRadius * 0.12f)
    )
    drawCircle(
        color = color,
        radius = widthRadius * 0.36f,
        center = Offset(center.x + widthRadius * 0.30f, center.y - widthRadius * 0.04f)
    )
}
