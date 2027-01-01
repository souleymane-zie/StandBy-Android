package com.standby.ios.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.standby.ios.data.model.BatteryStatus
import com.standby.ios.data.model.CalendarEventItem
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.TimerState
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WidgetType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DualWidgetsScreen(
    settings: StandBySettings,
    epochMillis: Long,
    weather: WeatherData,
    battery: BatteryStatus,
    calendarEvents: List<CalendarEventItem>,
    hasCalendarPermission: Boolean,
    timer: TimerState,
    media: MediaPlaybackState,
    stocksState: com.standby.ios.data.model.StocksState,
    onTapScreen: () -> Unit,
    onLongPressLeft: () -> Unit,
    onLongPressRight: () -> Unit,
    onLeftIndexChanged: (Int) -> Unit,
    onRightIndexChanged: (Int) -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshStocks: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onToggleReminder: (String) -> Unit,
    onTimerToggle: () -> Unit,
    onTimerReset: () -> Unit,
    onTimerPreset: (Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftStack = settings.leftStack.ifEmpty { WidgetType.defaultLeftStack }
    val rightStack = settings.rightStack.ifEmpty { WidgetType.defaultRightStack }

    val leftPagerState = rememberPagerState(
        initialPage = settings.leftIndex.coerceIn(0, leftStack.lastIndex),
        pageCount = { leftStack.size }
    )
    val rightPagerState = rememberPagerState(
        initialPage = settings.rightIndex.coerceIn(0, rightStack.lastIndex),
        pageCount = { rightStack.size }
    )

    LaunchedEffect(leftPagerState) {
        snapshotFlow { leftPagerState.currentPage }.distinctUntilChanged().collect { idx ->
            onLeftIndexChanged(idx)
        }
    }
    LaunchedEffect(rightPagerState) {
        snapshotFlow { rightPagerState.currentPage }.distinctUntilChanged().collect { idx ->
            onRightIndexChanged(idx)
        }
    }

    // Smart Rotate: surfaces Timer on left stack when active, Music on right stack when playing
    LaunchedEffect(settings.smartRotate, timer.isRunning) {
        if (settings.smartRotate && timer.isRunning) {
            val timerIdx = leftStack.indexOf(WidgetType.TIMER)
            if (timerIdx >= 0 && leftPagerState.currentPage != timerIdx) {
                leftPagerState.animateScrollToPage(timerIdx)
            }
        }
    }
    LaunchedEffect(settings.smartRotate, media.isPlaying) {
        if (settings.smartRotate && media.isPlaying) {
            val musicIdx = rightStack.indexOf(WidgetType.MUSIC)
            if (musicIdx >= 0 && rightPagerState.currentPage != musicIdx) {
                rightPagerState.animateScrollToPage(musicIdx)
            }
        }
    }

    var showLeftIndicator by remember { mutableStateOf(false) }
    var showRightIndicator by remember { mutableStateOf(false) }

    LaunchedEffect(leftPagerState.isScrollInProgress, leftPagerState.currentPage) {
        if (leftPagerState.isScrollInProgress) {
            showLeftIndicator = true
        } else {
            delay(1600L)
            showLeftIndicator = false
        }
    }
    LaunchedEffect(rightPagerState.isScrollInProgress, rightPagerState.currentPage) {
        if (rightPagerState.isScrollInProgress) {
            showRightIndicator = true
        } else {
            delay(1600L)
            showRightIndicator = false
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Smart Stack (default index 0: Apple Analog Clock matching photo)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapScreen,
                    onLongClick = onLongPressLeft
                )
        ) {
            VerticalPager(
                state = leftPagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                WidgetSlot(
                    type = leftStack[page],
                    settings = settings,
                    epochMillis = epochMillis,
                    weather = weather,
                    battery = battery,
                    calendarEvents = calendarEvents,
                    hasCalendarPermission = hasCalendarPermission,
                    timer = timer,
                    media = media,
                    stocksState = stocksState,
                    onRefreshWeather = onRefreshWeather,
                    onRefreshStocks = onRefreshStocks,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onToggleReminder = onToggleReminder,
                    onTimerToggle = onTimerToggle,
                    onTimerReset = onTimerReset,
                    onTimerPreset = onTimerPreset,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrev = onMediaPrev,
                    onOpenNotificationAccess = onOpenNotificationAccess
                )
            }
            VerticalStackDots(
                count = leftStack.size,
                activeIndex = leftPagerState.currentPage,
                visible = showLeftIndicator,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp)
            )
        }

        // Right Smart Stack (default index 0: Apple Weather matching photo)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapScreen,
                    onLongClick = onLongPressRight
                )
        ) {
            VerticalPager(
                state = rightPagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                WidgetSlot(
                    type = rightStack[page],
                    settings = settings,
                    epochMillis = epochMillis,
                    weather = weather,
                    battery = battery,
                    calendarEvents = calendarEvents,
                    hasCalendarPermission = hasCalendarPermission,
                    timer = timer,
                    media = media,
                    stocksState = stocksState,
                    onRefreshWeather = onRefreshWeather,
                    onRefreshStocks = onRefreshStocks,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onToggleReminder = onToggleReminder,
                    onTimerToggle = onTimerToggle,
                    onTimerReset = onTimerReset,
                    onTimerPreset = onTimerPreset,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrev = onMediaPrev,
                    onOpenNotificationAccess = onOpenNotificationAccess
                )
            }
            VerticalStackDots(
                count = rightStack.size,
                activeIndex = rightPagerState.currentPage,
                visible = showRightIndicator,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp)
            )
        }
    }
}

@Composable
private fun WidgetSlot(
    type: WidgetType,
    settings: StandBySettings,
    epochMillis: Long,
    weather: WeatherData,
    battery: BatteryStatus,
    calendarEvents: List<CalendarEventItem>,
    hasCalendarPermission: Boolean,
    timer: TimerState,
    media: MediaPlaybackState,
    stocksState: com.standby.ios.data.model.StocksState,
    onRefreshWeather: () -> Unit,
    onRefreshStocks: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onToggleReminder: (String) -> Unit,
    onTimerToggle: () -> Unit,
    onTimerReset: () -> Unit,
    onTimerPreset: (Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onOpenNotificationAccess: () -> Unit
) {
    when (type) {
        WidgetType.ANALOG_CLOCK -> AppleAnalogClockWidget(
            epochMillis = epochMillis,
            dialStyle = settings.analogDialStyle,
            secondHandColor = settings.analogSecondColor.primary,
            smoothSweep = settings.smoothSweep,
            lightAppearance = settings.analogLightAppearance
        )
        WidgetType.WEATHER_CURRENT -> AppleWeatherWidget(
            weather = weather,
            useCelsius = settings.useCelsius,
            useGps = settings.useGpsLocation,
            onRefresh = onRefreshWeather
        )
        WidgetType.DIGITAL_CLOCK -> DigitalClockWidget(
            epochMillis = epochMillis,
            use24Hour = settings.use24Hour,
            accentColor = settings.digitalAccentColor.primary
        )
        WidgetType.WEATHER_HOURLY -> WeatherHourlyWidget(
            weather = weather,
            useCelsius = settings.useCelsius,
            useGps = settings.useGpsLocation,
            onRefresh = onRefreshWeather
        )
        WidgetType.CALENDAR -> CalendarWidget(
            epochMillis = epochMillis,
            events = calendarEvents,
            hasPermission = hasCalendarPermission,
            use24Hour = settings.use24Hour,
            onRequestPermission = onRequestCalendarPermission
        )
        WidgetType.DATE_TILE -> MonthDateTileWidget()
        WidgetType.REMINDERS -> RemindersWidget(
            reminders = settings.reminders,
            onToggle = onToggleReminder
        )
        WidgetType.BATTERY -> BatteryWidget(battery = battery)
        WidgetType.MUSIC -> MusicWidget(
            media = media,
            onPlayPause = onMediaPlayPause,
            onPrevious = onMediaPrev,
            onNext = onMediaNext,
            onOpenAccess = onOpenNotificationAccess
        )
        WidgetType.TIMER -> TimerWidget(
            timer = timer,
            onToggle = onTimerToggle,
            onReset = onTimerReset,
            onPreset = onTimerPreset
        )
        WidgetType.WORLD_CLOCK -> WorldClockWidget(
            epochMillis = epochMillis,
            cities = settings.worldCities,
            use24Hour = settings.use24Hour,
            accentColor = settings.analogSecondColor.primary
        )
        WidgetType.STOCKS -> StocksWidget(
            stocksState = stocksState,
            onRefresh = onRefreshStocks
        )
    }
}

@Composable
private fun VerticalStackDots(
    count: Int,
    activeIndex: Int,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && count > 1,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 3.dp, vertical = 6.dp)
        ) {
            repeat(count) { idx ->
                val isActive = idx == activeIndex
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(if (isActive) 10.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color.White else Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}
