package com.standby.ios.ui.widgets

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.R
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.model.BatteryStatus
import com.standby.ios.data.model.CalendarEventItem
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.ReminderItem
import com.standby.ios.data.model.StockQuote
import com.standby.ios.data.model.TimerState
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WorldCity
import com.standby.ios.data.weather.WeatherMapper
import com.standby.ios.ui.theme.StandByColors
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@Composable
fun DigitalClockWidget(
    epochMillis: Long,
    use24Hour: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val timeStr = SimpleDateFormat(timePattern, locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEEE, d MMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }
    val amPmStr = if (!use24Hour) SimpleDateFormat("a", locale).format(Date(epochMillis)) else ""

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val timeSp = (maxHeight.value * 0.34f).coerceIn(54f, 110f).sp
        val dateSp = (maxHeight.value * 0.08f).coerceIn(14f, 24f).sp
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = dateStr.uppercase(locale),
                color = StandByColors.AppleRed,
                fontSize = (dateSp.value * 0.78f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeStr,
                    color = accentColor,
                    fontSize = timeSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-3).sp,
                    lineHeight = timeSp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                if (amPmStr.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = amPmStr,
                        color = accentColor.copy(alpha = 0.65f),
                        fontSize = (timeSp.value * 0.28f).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherHourlyWidget(
    weather: WeatherData,
    useCelsius: Boolean,
    useGps: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTemp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
    val high = WeatherMapper.formatTemperature(weather.highCelsius, useCelsius)
    val low = WeatherMapper.formatTemperature(weather.lowCelsius, useCelsius)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onRefresh)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = weather.cityName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (useGps) {
                        Spacer(modifier = Modifier.width(5.dp))
                        AppleLocationArrow(size = 13.dp)
                    }
                }
                Text(
                    text = "$currentTemp°",
                    color = Color.White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                AppleWeatherIcon(condition = weather.condition, size = 34.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(WeatherMapper.conditionStringRes(weather.condition)),
                    color = StandByColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.weather_high_low, high, low),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Hourly strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(StandByColors.SurfaceCard)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val items = weather.hourly.ifEmpty {
                List(5) { idx ->
                    com.standby.ios.data.model.HourlyForecastItem(
                        hourLabel = "+${idx}h",
                        tempCelsius = weather.tempCelsius + (idx % 3 - 1) * 0.8,
                        condition = weather.condition,
                        isDay = weather.isDay
                    )
                }
            }.take(5)
            items.forEach { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.hourLabel.substringBefore(":"),
                        color = StandByColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    AppleWeatherIcon(condition = item.condition, size = 22.dp)
                    Text(
                        text = "${WeatherMapper.formatTemperature(item.tempCelsius, useCelsius)}°",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarWidget(
    epochMillis: Long,
    events: List<CalendarEventItem>,
    hasPermission: Boolean,
    use24Hour: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val weekday = SimpleDateFormat("EEEE", locale).format(Date(epochMillis)).uppercase(locale)
    val dayNumber = SimpleDateFormat("d", locale).format(Date(epochMillis))
    val timeFmt = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", locale)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(enabled = !hasPermission, onClick = onRequestPermission)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = weekday,
                color = StandByColors.AppleRed,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = dayNumber,
                color = Color.White,
                fontSize = 62.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 62.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!hasPermission) {
                Text(
                    text = stringResource(R.string.calendar_grant_permission),
                    color = StandByColors.TextSecondary,
                    fontSize = 15.sp
                )
            } else if (events.isEmpty()) {
                Text(
                    text = stringResource(R.string.calendar_no_events),
                    color = StandByColors.TextSecondary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                events.take(3).forEach { event ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(event.color).copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(event.color))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (event.isAllDay) stringResource(R.string.today_label)
                                else timeFmt.format(Date(event.startMillis)),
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

@Composable
fun MonthDateTileWidget(modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val locale = Locale.getDefault()
    val monthTitle = today.month.getDisplayName(java.time.format.TextStyle.FULL, locale)
        .replaceFirstChar { it.titlecase(locale) }
    val firstDayOfWeek = ym.atDay(1).dayOfWeek.value // 1=Mon..7=Sun
    val daysInMonth = ym.lengthOfMonth()
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${monthTitle.uppercase(locale)} ${today.year}",
            color = StandByColors.AppleRed,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    color = StandByColors.TextTertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val leadingEmpty = firstDayOfWeek - 1
        val totalCells = leadingEmpty + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0 until 7) {
                    val cellIdx = r * 7 + c
                    val day = cellIdx - leadingEmpty + 1
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (day in 1..daysInMonth) {
                            val isToday = day == today.dayOfMonth
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) StandByColors.AppleRed else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.toString(),
                                    color = if (isToday) Color.White else Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RemindersWidget(
    reminders: List<ReminderItem>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = reminders.count { !it.isDone }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.reminders_title),
                color = StandByColors.AppleBlue,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = activeCount.toString(),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (reminders.isEmpty()) {
                Text(
                    text = stringResource(R.string.reminders_empty),
                    color = StandByColors.TextSecondary,
                    fontSize = 16.sp
                )
            } else {
                reminders.take(4).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item.id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (item.isDone) StandByColors.AppleBlue else Color.Transparent)
                                .border(
                                    width = 2.dp,
                                    color = if (item.isDone) StandByColors.AppleBlue else StandByColors.TextTertiary,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.text,
                            color = if (item.isDone) StandByColors.TextTertiary else Color.White,
                            fontSize = 16.sp,
                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
fun BatteryWidget(
    battery: BatteryStatus,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        battery.isCharging -> StandByColors.AppleGreen
        battery.level <= 20 -> StandByColors.AppleRed
        battery.level <= 40 -> StandByColors.AppleYellow
        else -> StandByColors.AppleGreen
    }
    val statusText = when {
        battery.isFull -> stringResource(R.string.battery_full)
        battery.isWireless -> stringResource(R.string.battery_wireless)
        battery.isCharging -> stringResource(R.string.battery_charging)
        else -> stringResource(R.string.battery_on_battery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(156.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                val inset = stroke / 2f
                drawArc(
                    color = ringColor.copy(alpha = 0.18f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (battery.level / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (battery.isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = ringColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "${battery.level}%",
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = statusText,
            color = ringColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        val extraInfo = buildList {
            if (battery.temperatureCelsius > 0f) add("${battery.temperatureCelsius}°C")
            if (battery.plugLabel.isNotEmpty() && battery.isCharging) add(battery.plugLabel)
            battery.chargeTimeRemainingMinutes?.let { mins ->
                add(stringResource(R.string.battery_time_left, mins))
            }
        }.joinToString(" • ")
        Text(
            text = extraInfo,
            color = StandByColors.TextSecondary,
            fontSize = 13.sp
        )
    }
}

@Composable
fun MusicWidget(
    media: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "musicEq")
    val barAnim by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(enabled = !media.hasAccess, onClick = onOpenAccess)
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFF375F), Color(0xFF5E5CE6))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title.ifBlank { stringResource(R.string.music_not_playing) },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = media.artist.ifBlank { "Spotify • YouTube Music • Apple Music" },
                    color = StandByColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Animated audio bars
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(22.dp)
            ) {
                listOf(0.6f, 1f, 0.45f, 0.8f).forEachIndexed { idx, base ->
                    val frac = if (media.isPlaying) {
                        val shift = if (idx % 2 == 0) barAnim else (1.25f - barAnim)
                        (base * shift).coerceIn(0.2f, 1f)
                    } else 0.2f
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(2.dp))
                            .background(StandByColors.ApplePink)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(StandByColors.SurfaceCard)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.Black,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
fun TimerWidget(
    timer: TimerState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onPreset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (timer.totalSeconds > 0) {
        timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()
    } else 0f
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 9.dp.toPx()
                val inset = stroke / 2f
                drawArc(
                    color = StandByColors.AppleOrange.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (timer.isFinished) StandByColors.AppleRed else StandByColors.AppleOrange,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (timer.isFinished) stringResource(R.string.timer_done) else formatted,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = stringResource(R.string.timer_label),
                    color = StandByColors.AppleOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(5, 15, 25).forEach { m ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (timer.totalSeconds == m * 60) StandByColors.AppleOrange.copy(alpha = 0.25f)
                            else StandByColors.SurfaceCard
                        )
                        .clickable { onPreset(m * 60) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${m}m",
                        color = if (timer.totalSeconds == m * 60) StandByColors.AppleOrange else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(onClick = onReset, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.timer_reset),
                    tint = StandByColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun WorldClockWidget(
    epochMillis: Long,
    cities: List<WorldCity>,
    use24Hour: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val localOffsetMs = TimeZone.getDefault().getOffset(epochMillis)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        cities.take(3).forEach { city ->
            val tz = TimeZone.getTimeZone(city.timeZoneId)
            val fmt = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault()).apply {
                timeZone = tz
            }
            val diffHours = (tz.getOffset(epochMillis) - localOffsetMs) / 3_600_000
            val diffLabel = when {
                diffHours == 0 -> stringResource(R.string.today_label)
                diffHours > 0 -> "+${diffHours}h"
                else -> "${diffHours}h"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppleAnalogClockFace(
                        epochMillis = epochMillis,
                        timeZone = tz,
                        dialStyle = AnalogDialStyle.MINIMAL_TICKS,
                        secondHandColor = accentColor,
                        smoothSweep = false,
                        showSubtleRim = true,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = city.name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = diffLabel,
                            color = StandByColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Text(
                    text = fmt.format(Date(epochMillis)),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
fun StocksWidget(
    stocksState: com.standby.ios.data.model.StocksState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onRefresh)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        if (stocksState.quotes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (stocksState.isLoading) stringResource(R.string.stocks_loading)
                    else stringResource(R.string.stocks_unavailable),
                    color = StandByColors.TextSecondary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        stocksState.quotes.take(4).forEach { q ->
            val color = if (q.isPositive) StandByColors.AppleGreen else StandByColors.AppleRed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StandByColors.SurfaceCard)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = q.symbol,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = q.name,
                        color = StandByColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Canvas(
                    modifier = Modifier
                        .width(52.dp)
                        .height(24.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    if (q.sparkline.size > 1) {
                        val stepX = size.width / (q.sparkline.size - 1)
                        val path = Path()
                        q.sparkline.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val y = size.height * (1f - v.coerceIn(0f, 1f))
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = q.price,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(color.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = q.changePercent,
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}
