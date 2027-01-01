package com.standby.ios.ui.faces

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.R
import com.standby.ios.data.model.CalendarEventItem
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.weather.WeatherMapper
import com.standby.ios.ui.theme.StandByColors
import com.standby.ios.ui.widgets.AppleLocationArrow
import com.standby.ios.ui.widgets.AppleWeatherIcon
import com.standby.ios.ui.widgets.MonthDateTileWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * iOS 27.3 dedicated Full-Screen Weather StandBy Face powered by real Open-Meteo Forecast + Air Quality APIs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenWeatherFace(
    weather: WeatherData,
    useCelsius: Boolean,
    useGps: Boolean,
    onTapScreen: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColors = when {
        !weather.isDay -> listOf(Color(0xFF060B1A), Color(0xFF101935), Color(0xFF05070E))
        weather.condition == WeatherCondition.RAIN || weather.condition == WeatherCondition.THUNDERSTORM ->
            listOf(Color(0xFF1A2636), Color(0xFF0F1722), Color(0xFF05070A))
        weather.condition == WeatherCondition.CLOUDY || weather.condition == WeatherCondition.FOG ->
            listOf(Color(0xFF283445), Color(0xFF141B26), Color(0xFF06080D))
        else -> listOf(Color(0xFF144B8A), Color(0xFF0E2C57), Color(0xFF060B17))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapScreen,
                onLongClick = onRefresh
            )
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        if (!weather.hasLoaded) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable(onClick = onRefresh),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (weather.isLoading) stringResource(R.string.weather_locating)
                    else stringResource(R.string.weather_unavailable),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            return@Box
        }

        val currentTemp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
        val high = WeatherMapper.formatTemperature(weather.highCelsius, useCelsius)
        val low = WeatherMapper.formatTemperature(weather.lowCelsius, useCelsius)
        val feels = WeatherMapper.formatTemperature(weather.feelsLikeCelsius, useCelsius)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Current Hero + Live Metrics (UV, Humidity, Wind, AQI, Sunrise/Sunset)
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = weather.cityName,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (useGps) {
                            Spacer(modifier = Modifier.width(6.dp))
                            AppleLocationArrow(size = 16.dp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$currentTemp°",
                            color = Color.White,
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Thin,
                            letterSpacing = (-4).sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            AppleWeatherIcon(condition = weather.condition, size = 40.dp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(WeatherMapper.conditionStringRes(weather.condition)),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.weather_high_low, high, low) +
                                    "  •  " + stringResource(R.string.weather_feels_like, feels),
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                // Live metrics glass strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricChip(stringResource(R.string.weather_humidity), "${weather.humidity}%")
                    MetricChip(stringResource(R.string.weather_wind), "${weather.windSpeedKmh.toInt()} km/h")
                    MetricChip(stringResource(R.string.weather_uv), String.format(Locale.US, "%.1f", weather.uvIndex))
                    if (weather.aqiEuropean != null) {
                        MetricChip(stringResource(R.string.weather_aqi), weather.aqiEuropean.toString())
                    }
                    if (weather.sunriseLabel.isNotBlank()) {
                        MetricChip(stringResource(R.string.weather_sunrise), weather.sunriseLabel)
                    }
                }
            }

            // Right: Hourly strip + Real 5-Day Forecast
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hourly glass box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weather.hourly.take(6).forEach { h ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = h.hourLabel.substringBefore(":"),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp
                            )
                            AppleWeatherIcon(condition = h.condition, size = 20.dp)
                            Text(
                                text = "${WeatherMapper.formatTemperature(h.tempCelsius, useCelsius)}°",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                // 5-Day Daily forecast glass box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        text = stringResource(R.string.weather_5day).uppercase(Locale.getDefault()),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    weather.daily.take(5).forEach { d ->
                        val minT = WeatherMapper.formatTemperature(d.minCelsius, useCelsius)
                        val maxT = WeatherMapper.formatTemperature(d.maxCelsius, useCelsius)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = d.dayLabel,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(64.dp)
                            )
                            AppleWeatherIcon(condition = d.condition, size = 20.dp)
                            Text(
                                text = "$minT°",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 14.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(StandByColors.AppleCyan, StandByColors.AppleYellow, StandByColors.AppleOrange)
                                        )
                                    )
                            )
                            Text(
                                text = "$maxT°",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            color = Color.White.copy(alpha = 0.58f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

/**
 * iOS 27.3 dedicated Full-Screen Calendar StandBy Face powered by real Android CalendarContract.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenCalendarFace(
    events: List<CalendarEventItem>,
    hasPermission: Boolean,
    use24Hour: Boolean,
    onTapScreen: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val dateFmt = SimpleDateFormat("EEE d MMM", locale)
    val timeFmt = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", locale)

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapScreen
            )
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Left: Full month grid
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
                .background(StandByColors.SurfaceCard)
        ) {
            MonthDateTileWidget()
        }

        // Right: Real 7-day upcoming schedule
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
                .background(StandByColors.SurfaceCard)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.calendar_upcoming_week).uppercase(locale),
                color = StandByColors.AppleRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            if (!hasPermission) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.calendar_grant_permission),
                        color = StandByColors.TextSecondary,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = StandByColors.AppleRed)
                    ) {
                        Text(stringResource(R.string.grant), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (events.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.calendar_no_events),
                        color = StandByColors.TextSecondary,
                        fontSize = 16.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    events.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(ev.color).copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(ev.color))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dateFmt.format(Date(ev.startMillis))} • " +
                                        if (ev.isAllDay) stringResource(R.string.today_label)
                                        else timeFmt.format(Date(ev.startMillis)),
                                    color = StandByColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
