package com.standby.ios.ui.clocks

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.R
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.model.ClockAccentColor
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.LiquidGlassVariant
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WorldCity
import com.standby.ios.data.system.ClockGeometry
import com.standby.ios.data.system.SolarCalculator
import com.standby.ios.data.weather.WeatherMapper
import com.standby.ios.ui.theme.StandByColors
import com.standby.ios.ui.widgets.AppleAnalogClockFace
import com.standby.ios.ui.widgets.AppleWeatherIcon
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenClocksScreen(
    settings: StandBySettings,
    epochMillis: Long,
    weather: WeatherData,
    nextAlarmMillis: Long?,
    onTapScreen: () -> Unit,
    onLongPressClock: (ClockStyle) -> Unit,
    onClockStyleChanged: (ClockStyle) -> Unit,
    onSelectWorldCity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val styles = ClockStyle.entries
    val pagerState = rememberPagerState(
        initialPage = styles.indexOf(settings.activeClockStyle).coerceAtLeast(0),
        pageCount = { styles.size }
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { idx ->
            onClockStyleChanged(styles[idx])
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val style = styles[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTapScreen,
                        onLongClick = { onLongPressClock(style) }
                    )
            ) {
                when (style) {
                    ClockStyle.DIGITAL -> DigitalFullClock(
                        epochMillis = epochMillis,
                        weather = weather,
                        nextAlarmMillis = nextAlarmMillis,
                        use24Hour = settings.use24Hour,
                        useCelsius = settings.useCelsius,
                        accent = settings.digitalAccentColor
                    )
                    ClockStyle.ANALOG -> AnalogFullClock(
                        epochMillis = epochMillis,
                        weather = weather,
                        nextAlarmMillis = nextAlarmMillis,
                        use24Hour = settings.use24Hour,
                        useCelsius = settings.useCelsius,
                        dialStyle = settings.analogDialStyle,
                        secondHandColor = settings.analogSecondColor.primary,
                        smoothSweep = settings.smoothSweep,
                        lightAppearance = settings.analogLightAppearance
                    )
                    ClockStyle.WORLD -> WorldFullClock(
                        epochMillis = epochMillis,
                        cities = settings.worldCities,
                        selectedCityId = settings.selectedWorldCityId,
                        use24Hour = settings.use24Hour,
                        accent = settings.worldAccentColor,
                        onSelectCity = onSelectWorldCity
                    )
                    ClockStyle.SOLAR -> SolarFullClock(
                        epochMillis = epochMillis,
                        nextAlarmMillis = nextAlarmMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.solarAccentColor
                    )
                    ClockStyle.FLOAT -> FloatFullClock(
                        epochMillis = epochMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.floatAccentColor
                    )
                    ClockStyle.MINIMAL_MONO -> MinimalMonoFullClock(
                        epochMillis = epochMillis,
                        nextAlarmMillis = nextAlarmMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.minimalAccentColor
                    )
                    ClockStyle.LIQUID_GLASS -> LiquidGlassFullClock(
                        epochMillis = epochMillis,
                        weather = weather,
                        nextAlarmMillis = nextAlarmMillis,
                        use24Hour = settings.use24Hour,
                        useCelsius = settings.useCelsius,
                        accent = settings.liquidGlassAccentColor,
                        variant = settings.liquidGlassVariant
                    )
                    ClockStyle.NUMERALS_DUO -> NumeralsDuoFullClock(
                        epochMillis = epochMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.numeralsDuoAccentColor
                    )
                    ClockStyle.METROPOLITAN -> MetropolitanFullClock(
                        epochMillis = epochMillis,
                        smoothSweep = settings.smoothSweep,
                        accent = settings.metropolitanAccentColor
                    )
                    ClockStyle.FLIP -> FlipFullClock(
                        epochMillis = epochMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.flipAccentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmBadge(nextAlarmMillis: Long?, use24Hour: Boolean, tint: Color = StandByColors.AppleOrange) {
    if (nextAlarmMillis == null) return
    val text = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
        .format(Date(nextAlarmMillis))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            imageVector = Icons.Rounded.Alarm,
            contentDescription = "Alarm",
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun DigitalFullClock(
    epochMillis: Long,
    weather: WeatherData,
    nextAlarmMillis: Long?,
    use24Hour: Boolean,
    useCelsius: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEE, d MMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        val textSp = (maxHeight.value * 0.56f).coerceIn(110f, 220f).sp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = dateStr.uppercase(locale),
                    color = StandByColors.AppleRed,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                AlarmBadge(nextAlarmMillis = nextAlarmMillis, use24Hour = use24Hour)
            }
            if (weather.hasLoaded) {
                val temp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppleWeatherIcon(condition = weather.condition, size = 22.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$temp°",
                        color = accent.primary.copy(alpha = 0.85f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        val brush = if (accent == ClockAccentColor.SOLAR_MULTI) {
            Brush.verticalGradient(listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A), Color(0xFFFF375F)))
        } else {
            Brush.verticalGradient(listOf(accent.primary, accent.primary.copy(alpha = 0.82f)))
        }

        Text(
            text = timeStr,
            style = TextStyle(
                brush = brush,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-6).sp,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun AnalogFullClock(
    epochMillis: Long,
    weather: WeatherData,
    nextAlarmMillis: Long?,
    use24Hour: Boolean,
    useCelsius: Boolean,
    dialStyle: AnalogDialStyle,
    secondHandColor: Color,
    smoothSweep: Boolean,
    lightAppearance: Boolean
) {
    val locale = Locale.getDefault()
    val weekday = SimpleDateFormat("EEE", locale).format(Date(epochMillis)).uppercase(locale)
    val day = SimpleDateFormat("d", locale).format(Date(epochMillis))
    val bg = if (lightAppearance) Color(0xFFE5E5EA) else Color.Black
    val fg = if (lightAppearance) Color(0xFF1C1C1E) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(horizontal = 32.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Text(
                text = weekday,
                color = StandByColors.AppleRed,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = day,
                color = fg,
                fontSize = 36.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(6.dp))
            AlarmBadge(nextAlarmMillis = nextAlarmMillis, use24Hour = use24Hour)
        }

        if (weather.hasLoaded) {
            val temp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppleWeatherIcon(condition = weather.condition, size = 24.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$temp°",
                    color = fg,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        AppleAnalogClockFace(
            epochMillis = epochMillis,
            dialStyle = dialStyle,
            secondHandColor = secondHandColor,
            smoothSweep = smoothSweep,
            lightAppearance = lightAppearance,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp)
                .align(Alignment.Center)
        )
    }
}

private fun isRoughLand(lat: Double, lon: Double): Boolean {
    if (lat in 25.0..68.0 && lon in -165.0..-60.0) {
        if (lat < 35.0 && lon > -78.0) return false
        if (lat < 48.0 && lon < -125.0) return false
        return true
    }
    if (lat in 10.0..25.0 && lon in -115.0..-80.0) return true
    if (lat in 60.0..81.0 && lon in -55.0..-18.0) return true
    if (lat in -54.0..12.0 && lon in -80.0..-36.0) {
        if (lat < -20.0 && lon < -74.0) return false
        if (lat < -30.0 && lon > -54.0) return false
        if (lat > 0.0 && lon > -50.0) return false
        return true
    }
    if (lat in 36.0..70.0 && lon in -10.0..40.0) return true
    if (lat in -34.0..35.0 && lon in -17.0..50.0) {
        if (lat in 0.0..5.0 && lon < -11.0) return false
        if (lat < 0.0 && lon < 12.0) return false
        if (lat < -15.0 && lon > 38.0 && lon < 44.0) return false
        return true
    }
    if (lat in 12.0..72.0 && lon in 40.0..170.0) {
        if (lat < 22.0 && lon > 105.0 && lon < 122.0) return false
        return true
    }
    if (lat in 6.0..28.0 && lon in 70.0..104.0) return true
    if (lat in -39.0..-12.0 && lon in 114.0..153.0) return true
    if (lat in 31.0..44.0 && lon in 130.0..145.0) return true
    return false
}

@Composable
private fun WorldFullClock(
    epochMillis: Long,
    cities: List<WorldCity>,
    selectedCityId: String,
    use24Hour: Boolean,
    accent: ClockAccentColor,
    onSelectCity: (String) -> Unit
) {
    val activeCity = cities.firstOrNull { it.id == selectedCityId } ?: cities.first()
    val tz = TimeZone.getTimeZone(activeCity.timeZoneId)
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault()).apply {
        timeZone = tz
    }.format(Date(epochMillis))
    val sun = remember(epochMillis / 60_000L) {
        SolarCalculator.computeSubsolarPoint(epochMillis)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 42.dp, bottom = 52.dp)
        ) {
            val cols = 64
            val rows = 30
            val cellW = size.width / cols
            val cellH = size.height / rows
            val dotR = (minOf(cellW, cellH) * 0.30f).coerceAtLeast(1.8f)

            for (r in 0 until rows) {
                val lat = 80.0 - (r.toDouble() / (rows - 1)) * 140.0
                for (c in 0 until cols) {
                    val lon = -180.0 + (c.toDouble() / (cols - 1)) * 360.0
                    val isLand = isRoughLand(lat, lon)
                    val lightFactor = SolarCalculator.solarElevationFactor(lat, lon, sun)
                    val x = (c + 0.5f) * cellW
                    val y = (r + 0.5f) * cellH

                    val color = if (isLand) {
                        accent.primary.copy(alpha = 0.22f + lightFactor * 0.72f)
                    } else {
                        Color.White.copy(alpha = 0.04f + lightFactor * 0.07f)
                    }
                    drawCircle(
                        color = color,
                        radius = if (isLand) dotR else dotR * 0.52f,
                        center = Offset(x, y)
                    )
                }
            }

            cities.forEach { city ->
                val x = ((city.longitude + 180.0) / 360.0 * size.width).toFloat()
                val y = ((80.0 - city.latitude) / 140.0 * size.height).toFloat()
                val isSelected = city.id == activeCity.id
                if (isSelected) {
                    drawCircle(
                        color = StandByColors.AppleYellow.copy(alpha = 0.28f),
                        radius = 16.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                drawCircle(
                    color = if (isSelected) StandByColors.AppleYellow else Color.White,
                    radius = if (isSelected) 6.dp.toPx() else 3.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = activeCity.name.uppercase(Locale.getDefault()),
                    color = StandByColors.AppleYellow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = activeCity.timeZoneId.replace('_', ' '),
                    color = StandByColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Text(
                text = timeStr,
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.Center
        ) {
            cities.forEach { city ->
                val selected = city.id == activeCity.id
                Box(
                    modifier = Modifier
                        .padding(horizontal = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) accent.primary.copy(alpha = 0.28f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) accent.primary else Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectCity(city.id) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = city.name,
                        color = if (selected) Color.White else StandByColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Authentic Apple Solar Flare / Sunburst clock: glowing radial corona rays behind crisp time.
 */
@Composable
private fun SolarFullClock(
    epochMillis: Long,
    nextAlarmMillis: Long?,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEEE d MMMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }

    val transition = rememberInfiniteTransition(label = "solarFlare")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "solarPhase"
    )

    val colors = if (accent == ClockAccentColor.SOLAR_MULTI) {
        listOf(Color(0xFF1A0724), Color(0xFF7B1FA2), Color(0xFFFF6D00), Color(0xFFFFD60A))
    } else {
        listOf(Color.Black, accent.primary.copy(alpha = 0.4f), accent.primary, accent.secondary)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val textSp = (maxHeight.value * 0.46f).coerceIn(96f, 185f).sp

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(colors[2].copy(alpha = 0.55f), colors[1].copy(alpha = 0.35f), Color.Black),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.width * 0.65f
                )
            )
            val rayCount = 24
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.width * 0.72f
            for (i in 0 until rayCount) {
                val angle = (i * (360.0 / rayCount)) + Math.toDegrees(phase.toDouble()) * 0.25
                val rad = Math.toRadians(angle)
                val pulse = (0.28f + 0.32f * cos(phase + i * 0.75f)).coerceIn(0.1f, 0.7f)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(colors[3].copy(alpha = pulse), colors[2].copy(alpha = pulse * 0.4f), Color.Transparent),
                        start = center,
                        end = Offset(center.x + (maxR * cos(rad)).toFloat(), center.y + (maxR * sin(rad)).toFloat())
                    ),
                    start = center,
                    end = Offset(center.x + (maxR * cos(rad)).toFloat(), center.y + (maxR * sin(rad)).toFloat()),
                    strokeWidth = size.height * 0.045f,
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeStr,
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-4).sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(
                        color = colors[3].copy(alpha = 0.65f),
                        offset = Offset(0f, 8f),
                        blurRadius = 42f
                    )
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = dateStr.uppercase(locale),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                AlarmBadge(nextAlarmMillis = nextAlarmMillis, use24Hour = use24Hour, tint = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun FloatFullClock(
    epochMillis: Long,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val pattern = if (use24Hour) "HHmm" else "hhmm"
    val digits = SimpleDateFormat(pattern, Locale.US).format(Date(epochMillis))
    val transition = rememberInfiniteTransition(label = "floatBob")
    val drift by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    val topColor = if (accent == ClockAccentColor.WHITE) Color(0xFFFFFFFF) else accent.primary
    val bottomColor = if (accent == ClockAccentColor.WHITE) Color(0xFF8E8E93) else accent.secondary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val digitSp = (maxHeight.value * 0.54f).coerceIn(110f, 220f).sp
        val brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), topColor, bottomColor))
        val offsets = listOf(
            Offset(0f, drift * 0.8f),
            Offset(0f, -drift),
            Offset(0f, drift * 0.6f),
            Offset(0f, -drift * 0.8f)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy((-14).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            digits.forEachIndexed { idx, ch ->
                if (idx == 2) Spacer(modifier = Modifier.width(24.dp))
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        brush = brush,
                        fontSize = digitSp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        shadow = Shadow(
                            color = topColor.copy(alpha = 0.5f),
                            offset = Offset(0f, 18f),
                            blurRadius = 38f
                        )
                    ),
                    modifier = Modifier.offset(y = offsets.getOrElse(idx) { Offset.Zero }.y.dp)
                )
            }
        }
    }
}

/**
 * 2026 iOS StandBy Minimal Mono clock: ultra-thin single-tone hairline numerals on pure OLED black.
 */
@Composable
private fun MinimalMonoFullClock(
    epochMillis: Long,
    nextAlarmMillis: Long?,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEEE d MMMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }
    val color = accent.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        val textSp = (maxHeight.value * 0.48f).coerceIn(100f, 195f).sp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeStr,
                color = color.copy(alpha = 0.9f),
                fontSize = textSp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-2).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = dateStr,
                    color = color.copy(alpha = 0.5f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                AlarmBadge(nextAlarmMillis = nextAlarmMillis, use24Hour = use24Hour, tint = color.copy(alpha = 0.55f))
            }
        }
    }
}

/**
 * iOS 26 / 27 Liquid Glass clock: refracting translucent glass numerals with Clear / Tinted modes.
 */
@Composable
private fun LiquidGlassFullClock(
    epochMillis: Long,
    weather: WeatherData,
    nextAlarmMillis: Long?,
    use24Hour: Boolean,
    useCelsius: Boolean,
    accent: ClockAccentColor,
    variant: LiquidGlassVariant
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEE, d MMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }
    val isClear = variant == LiquidGlassVariant.CLEAR

    val transition = rememberInfiniteTransition(label = "liquidGlass")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "glassDrift"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val textSp = (maxHeight.value * 0.52f).coerceIn(105f, 210f).sp

        // Soft ambient optical depth spheres that refract behind the Liquid Glass digits
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color(0xFF04060D))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.primary.copy(alpha = if (isClear) 0.42f else 0.65f), Color.Transparent),
                    center = Offset(size.width * (0.28f + 0.14f * drift), size.height * 0.38f),
                    radius = size.width * 0.42f
                ),
                radius = size.width * 0.42f,
                center = Offset(size.width * (0.28f + 0.14f * drift), size.height * 0.38f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.secondary.copy(alpha = if (isClear) 0.36f else 0.58f), Color.Transparent),
                    center = Offset(size.width * (0.72f - 0.12f * drift), size.height * 0.66f),
                    radius = size.width * 0.40f
                ),
                radius = size.width * 0.40f,
                center = Offset(size.width * (0.72f - 0.12f * drift), size.height * 0.66f)
            )
        }

        // Translucent frosted glass time card
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(46.dp))
                .background(
                    Brush.linearGradient(
                        if (isClear) listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
                        else listOf(accent.primary.copy(alpha = 0.32f), accent.secondary.copy(alpha = 0.18f))
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.10f), accent.primary.copy(alpha = 0.4f))
                    ),
                    shape = RoundedCornerShape(46.dp)
                )
                .padding(horizontal = 42.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = timeStr,
                style = TextStyle(
                    brush = Brush.verticalGradient(
                        if (isClear) listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.48f))
                        else listOf(Color.White, accent.primary.copy(alpha = 0.85f))
                    ),
                    fontSize = textSp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-5).sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(
                        color = Color.White.copy(alpha = 0.25f),
                        offset = Offset(0f, -2f),
                        blurRadius = 18f
                    )
                )
            )
        }

        // Floating glass pills top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(dateStr, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                AlarmBadge(nextAlarmMillis = nextAlarmMillis, use24Hour = use24Hour, tint = Color.White.copy(alpha = 0.9f))
            }
            if (weather.hasLoaded) {
                val temp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppleWeatherIcon(condition = weather.condition, size = 18.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$temp°", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Apple Watch iconic Numerals Duo face: giant contrasting two-tone stacked hour & minute.
 */
@Composable
private fun NumeralsDuoFullClock(
    epochMillis: Long,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.US
    val hour = SimpleDateFormat(if (use24Hour) "HH" else "hh", locale).format(Date(epochMillis))
    val min = SimpleDateFormat("mm", locale).format(Date(epochMillis))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val digitSp = (maxHeight.value * 0.62f).coerceIn(130f, 250f).sp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = hour,
                color = accent.primary,
                fontSize = digitSp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-8).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = min,
                color = accent.secondary.copy(alpha = 0.88f),
                fontSize = digitSp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-8).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

/**
 * Apple Watch iconic Metropolitan luxury face: radial elongated numerals on pure black.
 */
@Composable
private fun MetropolitanFullClock(
    epochMillis: Long,
    smoothSweep: Boolean,
    accent: ClockAccentColor
) {
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }
    }
    val bounds = remember { Rect() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
        ) {
            val radius = min(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = accent.primary.copy(alpha = 0.22f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.01f)
            )
            for (i in 0 until 60) {
                if (i % 5 == 0) continue
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = Color(0xFF636366),
                    start = Offset(center.x + (radius * 0.89f * cos(angle)).toFloat(), center.y + (radius * 0.89f * sin(angle)).toFloat()),
                    end = Offset(center.x + (radius * 0.94f * cos(angle)).toFloat(), center.y + (radius * 0.94f * sin(angle)).toFloat()),
                    strokeWidth = radius * 0.008f
                )
            }

            paint.textSize = radius * 0.22f
            paint.color = accent.primary.toArgb()
            drawIntoCanvas { canvas ->
                for (idx in 0 until 12) {
                    val label = if (idx == 0) "12" else idx.toString()
                    val deg = idx * 30f
                    canvas.save()
                    canvas.nativeCanvas.rotate(deg, center.x, center.y)
                    paint.getTextBounds(label, 0, label.length, bounds)
                    val y = center.y - radius * 0.74f - bounds.exactCenterY()
                    canvas.nativeCanvas.drawText(label, center.x, y, paint)
                    canvas.restore()
                }
            }

            val angles = ClockGeometry.computeAnglesFromMillis(epochMillis, TimeZone.getDefault(), smoothSweep)
            rotate(degrees = angles.hourDegrees, pivot = center) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - radius * 0.025f, center.y - radius * 0.48f),
                    size = Size(radius * 0.05f, radius * 0.48f),
                    cornerRadius = CornerRadius(radius * 0.025f)
                )
            }
            rotate(degrees = angles.minuteDegrees, pivot = center) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - radius * 0.018f, center.y - radius * 0.78f),
                    size = Size(radius * 0.036f, radius * 0.78f),
                    cornerRadius = CornerRadius(radius * 0.018f)
                )
            }
            rotate(degrees = angles.secondDegrees, pivot = center) {
                drawLine(
                    color = StandByColors.AppleRed,
                    start = Offset(center.x, center.y + radius * 0.14f),
                    end = Offset(center.x, center.y - radius * 0.88f),
                    strokeWidth = radius * 0.012f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = StandByColors.AppleRed, radius = radius * 0.03f, center = center)
            drawCircle(color = Color.Black, radius = radius * 0.014f, center = center)
        }
    }
}

@Composable
private fun FlipFullClock(
    epochMillis: Long,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val hourStr = SimpleDateFormat(if (use24Hour) "HH" else "hh", locale).format(Date(epochMillis))
    val minStr = SimpleDateFormat("mm", locale).format(Date(epochMillis))
    val amPm = if (!use24Hour) SimpleDateFormat("a", locale).format(Date(epochMillis)) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlipCard(text = hourStr, textColor = accent.primary, badge = amPm)
            FlipCard(text = minStr, textColor = accent.primary, badge = null)
        }
    }
}

@Composable
private fun FlipCard(text: String, textColor: Color, badge: String?) {
    Box(
        modifier = Modifier
            .size(width = 230.dp, height = 220.dp)
            .shadow(16.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1F1F22), Color(0xFF141416)))),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (slideInVertically { -it / 2 } + fadeIn(tween(240))) togetherWith
                    (slideOutVertically { it / 2 } + fadeOut(tween(180)))
            },
            label = "flipAnim"
        ) { value ->
            Text(
                text = value,
                color = textColor,
                fontSize = 128.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-4).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.Black)
                .align(Alignment.Center)
        )
        if (badge != null) {
            Text(
                text = badge,
                color = StandByColors.TextSecondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            )
        }
    }
}
