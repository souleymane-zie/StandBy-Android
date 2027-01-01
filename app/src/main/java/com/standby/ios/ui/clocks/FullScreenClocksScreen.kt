package com.standby.ios.ui.clocks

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.standby.ios.data.model.ClockAccentColor
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WorldCity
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
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenClocksScreen(
    settings: StandBySettings,
    epochMillis: Long,
    weather: WeatherData,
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
                        use24Hour = settings.use24Hour,
                        useCelsius = settings.useCelsius,
                        accent = settings.digitalAccentColor
                    )
                    ClockStyle.ANALOG -> AnalogFullClock(
                        epochMillis = epochMillis,
                        weather = weather,
                        useCelsius = settings.useCelsius,
                        dialStyle = settings.analogDialStyle,
                        secondHandColor = settings.analogSecondColor.primary,
                        smoothSweep = settings.smoothSweep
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
                        use24Hour = settings.use24Hour,
                        accent = settings.solarAccentColor
                    )
                    ClockStyle.FLOAT -> FloatFullClock(
                        epochMillis = epochMillis,
                        use24Hour = settings.use24Hour,
                        accent = settings.floatAccentColor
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
private fun DigitalFullClock(
    epochMillis: Long,
    weather: WeatherData,
    use24Hour: Boolean,
    useCelsius: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEE, d MMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }
    val temp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)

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
            Text(
                text = dateStr.uppercase(locale),
                color = StandByColors.AppleRed,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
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
    useCelsius: Boolean,
    dialStyle: com.standby.ios.data.model.AnalogDialStyle,
    secondHandColor: Color,
    smoothSweep: Boolean
) {
    val locale = Locale.getDefault()
    val weekday = SimpleDateFormat("EEE", locale).format(Date(epochMillis)).uppercase(locale)
    val day = SimpleDateFormat("d", locale).format(Date(epochMillis))
    val temp = WeatherMapper.formatTemperature(weather.tempCelsius, useCelsius)

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppleWeatherIcon(condition = weather.condition, size = 24.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$temp°",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        AppleAnalogClockFace(
            epochMillis = epochMillis,
            dialStyle = dialStyle,
            secondHandColor = secondHandColor,
            smoothSweep = smoothSweep,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp)
                .align(Alignment.Center)
        )
    }
}

/**
 * Simplified stylized continent blobs represented in (lat, lon) bounding ellipses
 * so the dot-matrix world map looks authentic without large bitmap assets.
 */
private fun isRoughLand(lat: Double, lon: Double): Boolean {
    // North America
    if (lat in 25.0..68.0 && lon in -165.0..-60.0) {
        if (lat < 35.0 && lon > -78.0) return false
        if (lat < 48.0 && lon < -125.0) return false
        return true
    }
    if (lat in 10.0..25.0 && lon in -115.0..-80.0) return true
    // Greenland
    if (lat in 60.0..81.0 && lon in -55.0..-18.0) return true
    // South America
    if (lat in -54.0..12.0 && lon in -80.0..-36.0) {
        if (lat < -20.0 && lon < -74.0) return false
        if (lat < -30.0 && lon > -54.0) return false
        if (lat > 0.0 && lon > -50.0) return false
        return true
    }
    // Europe
    if (lat in 36.0..70.0 && lon in -10.0..40.0) {
        if (lat < 42.0 && lon in 12.0..16.0) return true
        return true
    }
    // Africa
    if (lat in -34.0..35.0 && lon in -17.0..50.0) {
        if (lat in 0.0..5.0 && lon < -11.0) return false
        if (lat < 0.0 && lon < 12.0) return false
        if (lat < -15.0 && lon > 38.0 && lon < 44.0) return false // Madagascar channel
        return true
    }
    // Asia
    if (lat in 12.0..72.0 && lon in 40.0..170.0) {
        if (lat > 52.0 && lon > 140.0) return true
        if (lat < 22.0 && lon > 105.0 && lon < 122.0) return false
        return true
    }
    // India/SE Asia
    if (lat in 6.0..28.0 && lon in 70.0..104.0) return true
    // Australia
    if (lat in -39.0..-12.0 && lon in 114.0..153.0) return true
    // Japan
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
        // Real-time Solar Terminator Dot-Matrix World Map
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
                        val alpha = 0.22f + lightFactor * 0.72f
                        accent.primary.copy(alpha = alpha)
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

            // City pins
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

        // Top active city & time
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

        // Bottom city chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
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

@Composable
private fun SolarFullClock(
    epochMillis: Long,
    use24Hour: Boolean,
    accent: ClockAccentColor
) {
    val locale = Locale.getDefault()
    val timeStr = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", locale).format(Date(epochMillis))
    val dateStr = SimpleDateFormat("EEEE d MMMM", locale).format(Date(epochMillis))
        .replaceFirstChar { it.titlecase(locale) }

    val transition = rememberInfiniteTransition(label = "solarBeam")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "solarPhase"
    )

    val colors = if (accent == ClockAccentColor.SOLAR_MULTI) {
        listOf(Color(0xFF1A0724), Color(0xFF7B1FA2), Color(0xFFFF6D00), Color(0xFFFFD60A))
    } else {
        listOf(Color.Black, accent.primary.copy(alpha = 0.45f), accent.primary, accent.secondary)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val textSp = (maxHeight.value * 0.44f).coerceIn(96f, 180f).sp

        // Luminous vertical Apple solar beams
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, colors[1].copy(alpha = 0.55f), Color.Black)
                )
            )
            val beams = 7
            val beamW = size.width / beams
            for (i in 0 until beams) {
                val shift = sin(phase + i * 0.9f) * 0.16f
                val alpha = (0.35f + 0.35f * cos(phase * 0.7f + i * 1.1f)).coerceIn(0.15f, 0.8f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors[2].copy(alpha = alpha * 0.65f),
                            colors[3].copy(alpha = alpha),
                            colors[2].copy(alpha = alpha * 0.5f),
                            Color.Transparent
                        ),
                        startY = size.height * (0.05f + shift),
                        endY = size.height * (0.95f + shift)
                    ),
                    topLeft = Offset(i * beamW, 0f),
                    size = androidx.compose.ui.geometry.Size(beamW * 0.88f, size.height)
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
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = textSp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-4).sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(
                        color = colors[3].copy(alpha = 0.55f),
                        offset = Offset(0f, 8f),
                        blurRadius = 38f
                    )
                )
            )
            Text(
                text = dateStr.uppercase(locale),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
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
        val digitSp = (maxHeight.value * 0.52f).coerceIn(110f, 210f).sp
        val brush = Brush.verticalGradient(listOf(topColor, bottomColor))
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
                if (idx == 2) {
                    Spacer(modifier = Modifier.width(24.dp))
                }
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        brush = brush,
                        fontSize = digitSp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        shadow = Shadow(
                            color = topColor.copy(alpha = 0.45f),
                            offset = Offset(0f, 18f),
                            blurRadius = 36f
                        )
                    ),
                    modifier = Modifier.offset(y = offsets.getOrElse(idx) { Offset.Zero }.y.dp)
                )
            }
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
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F1F22), Color(0xFF141416))
                )
            ),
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
        // Signature mechanical horizontal split crease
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
