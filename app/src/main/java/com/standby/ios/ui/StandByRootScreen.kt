package com.standby.ios.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.standby.ios.R
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.StandByPage
import com.standby.ios.ui.clocks.FullScreenClocksScreen
import com.standby.ios.ui.components.ClockCustomizationBar
import com.standby.ios.ui.components.ExpandedLiveActivityOverlay
import com.standby.ios.ui.components.LiveActivityPill
import com.standby.ios.ui.components.MagSafeChargingSplash
import com.standby.ios.ui.components.NotificationPreviewBanner
import com.standby.ios.ui.components.StackEditorOverlay
import com.standby.ios.ui.photos.PhotosStandByScreen
import com.standby.ios.ui.theme.StandByColors
import com.standby.ios.ui.theme.nightModeRedFilter
import com.standby.ios.ui.theme.oledBurnInShift
import com.standby.ios.ui.widgets.DualWidgetsScreen
import com.standby.ios.viewmodel.StandByViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StandByRootScreen(
    viewModel: StandByViewModel,
    onOpenSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val epochMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val isNightMode by viewModel.isNightModeActive.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val media by viewModel.mediaState.collectAsStateWithLifecycle()
    val stocksState by viewModel.stocksState.collectAsStateWithLifecycle()
    val nextAlarmMillis by viewModel.nextAlarmMillis.collectAsStateWithLifecycle()
    val latestNotification by viewModel.latestNotification.collectAsStateWithLifecycle()
    val showChargingSplash by viewModel.showChargingSplash.collectAsStateWithLifecycle()

    val pages = StandByPage.entries
    val pagerState = rememberPagerState(
        initialPage = pages.indexOf(settings.activePage).coerceAtLeast(0),
        pageCount = { pages.size }
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { idx ->
            viewModel.setActivePage(pages[idx])
        }
    }

    var hudVisible by remember { mutableStateOf(false) }
    var editingLeftStack by remember { mutableStateOf(false) }
    var editingRightStack by remember { mutableStateOf(false) }
    var editingClockStyle by remember { mutableStateOf<ClockStyle?>(null) }
    var expandLiveActivity by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            viewModel.setPhotoUris(uris.map { it.toString() })
        }
    }

    // Auto-hide HUD after 4 seconds of inactivity
    LaunchedEffect(hudVisible) {
        if (hudVisible) {
            delay(4000L)
            hudVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .nightModeRedFilter(isNightMode)
            .oledBurnInShift(settings.burnInShiftEnabled)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIdx ->
            when (pages[pageIdx]) {
                StandByPage.WIDGETS -> DualWidgetsScreen(
                    settings = settings,
                    epochMillis = epochMillis,
                    weather = weather,
                    battery = battery,
                    calendarEvents = calendarEvents,
                    hasCalendarPermission = hasCalendarPermission,
                    timer = timer,
                    media = media,
                    stocksState = stocksState,
                    onTapScreen = { hudVisible = !hudVisible },
                    onLongPressLeft = { editingLeftStack = true },
                    onLongPressRight = { editingRightStack = true },
                    onLeftIndexChanged = viewModel::setLeftIndex,
                    onRightIndexChanged = viewModel::setRightIndex,
                    onRefreshWeather = viewModel::refreshWeather,
                    onRefreshStocks = viewModel::refreshStocks,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onToggleReminder = viewModel::toggleReminder,
                    onTimerToggle = viewModel::toggleTimer,
                    onTimerReset = viewModel::resetTimer,
                    onTimerPreset = viewModel::setTimerPreset,
                    onMediaPlayPause = viewModel::mediaPlayPause,
                    onMediaNext = viewModel::mediaNext,
                    onMediaPrev = viewModel::mediaPrevious,
                    onOpenNotificationAccess = {}
                )
                StandByPage.PHOTOS -> PhotosStandByScreen(
                    settings = settings,
                    epochMillis = epochMillis,
                    hudVisible = hudVisible,
                    onTapScreen = { hudVisible = !hudVisible },
                    onLongPressPhotos = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onThemeChanged = viewModel::setActivePhotoTheme
                )
                StandByPage.CLOCKS -> FullScreenClocksScreen(
                    settings = settings,
                    epochMillis = epochMillis,
                    weather = weather,
                    nextAlarmMillis = nextAlarmMillis,
                    onTapScreen = { hudVisible = !hudVisible },
                    onLongPressClock = { editingClockStyle = it },
                    onClockStyleChanged = viewModel::setActiveClockStyle,
                    onSelectWorldCity = viewModel::setSelectedWorldCityId
                )
                StandByPage.WEATHER_FACE -> com.standby.ios.ui.faces.FullScreenWeatherFace(
                    weather = weather,
                    useCelsius = settings.useCelsius,
                    useGps = settings.useGpsLocation,
                    onTapScreen = { hudVisible = !hudVisible },
                    onRefresh = viewModel::refreshWeather
                )
                StandByPage.CALENDAR_FACE -> com.standby.ios.ui.faces.FullScreenCalendarFace(
                    events = calendarEvents,
                    hasPermission = hasCalendarPermission,
                    use24Hour = settings.use24Hour,
                    onTapScreen = { hudVisible = !hudVisible },
                    onRequestPermission = onRequestCalendarPermission
                )
            }
        }

        // Dynamic Island / Live Activity pill at top center
        LiveActivityPill(
            timer = timer,
            media = media,
            onClick = { expandLiveActivity = true },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
        )

        // Tap-activated minimal HUD (Page indicator dots + quick toggles)
        AnimatedVisibility(
            visible = hudVisible && editingClockStyle == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xD91C1C1E))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = viewModel::toggleNightModeQuick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.night_mode),
                        tint = if (isNightMode) StandByColors.AppleRed else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 5 StandBy Face Dots (Widgets, Photos, Clocks, Weather, Calendar)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.forEachIndexed { idx, _ ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .size(if (active) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }

                // Context-aware quick customize button
                IconButton(
                    onClick = {
                        when (pages[pagerState.currentPage]) {
                            StandByPage.WIDGETS -> editingLeftStack = true
                            StandByPage.PHOTOS -> photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                            StandByPage.CLOCKS -> editingClockStyle = settings.activeClockStyle
                            StandByPage.WEATHER_FACE -> viewModel.refreshWeather()
                            StandByPage.CALENDAR_FACE -> onRequestCalendarPermission()
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (pages[pagerState.currentPage] == StandByPage.PHOTOS)
                            Icons.Rounded.PhotoLibrary else Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.customize),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (pages[pagerState.currentPage] == StandByPage.WIDGETS) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.edit_right_stack),
                        color = StandByColors.AppleOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { editingRightStack = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Clock Color/Dial Customization Bar
        AnimatedVisibility(
            visible = editingClockStyle != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val style = editingClockStyle ?: settings.activeClockStyle
            val currentAccent = when (style) {
                ClockStyle.DIGITAL -> settings.digitalAccentColor
                ClockStyle.ANALOG -> settings.analogSecondColor
                ClockStyle.WORLD -> settings.worldAccentColor
                ClockStyle.SOLAR -> settings.solarAccentColor
                ClockStyle.FLOAT -> settings.floatAccentColor
                ClockStyle.MINIMAL_MONO -> settings.minimalAccentColor
                ClockStyle.LIQUID_GLASS -> settings.liquidGlassAccentColor
                ClockStyle.NUMERALS_DUO -> settings.numeralsDuoAccentColor
                ClockStyle.METROPOLITAN -> settings.metropolitanAccentColor
                ClockStyle.FLIP -> settings.flipAccentColor
            }
            ClockCustomizationBar(
                style = style,
                currentAccent = currentAccent,
                analogDialStyle = settings.analogDialStyle,
                analogLightAppearance = settings.analogLightAppearance,
                liquidGlassVariant = settings.liquidGlassVariant,
                onSelectColor = { viewModel.setClockAccent(style, it) },
                onSelectDial = viewModel::setAnalogDialStyle,
                onSelectAnalogLight = viewModel::setAnalogLightAppearance,
                onSelectLiquidGlassVariant = viewModel::setLiquidGlassVariant,
                onDone = { editingClockStyle = null }
            )
        }

        // Stack Editors
        if (editingLeftStack) {
            StackEditorOverlay(
                title = stringResource(R.string.edit_left_stack),
                stack = settings.leftStack,
                smartRotate = settings.smartRotate,
                analogDialStyle = settings.analogDialStyle,
                analogSecondColor = settings.analogSecondColor,
                onToggleSmartRotate = viewModel::setSmartRotate,
                onUpdateStack = viewModel::updateLeftStack,
                onSelectDialStyle = viewModel::setAnalogDialStyle,
                onSelectSecondColor = viewModel::setAnalogSecondColor,
                onAddReminder = viewModel::addReminder,
                onClose = { editingLeftStack = false }
            )
        }
        if (editingRightStack) {
            StackEditorOverlay(
                title = stringResource(R.string.edit_right_stack),
                stack = settings.rightStack,
                smartRotate = settings.smartRotate,
                analogDialStyle = settings.analogDialStyle,
                analogSecondColor = settings.analogSecondColor,
                onToggleSmartRotate = viewModel::setSmartRotate,
                onUpdateStack = viewModel::updateRightStack,
                onSelectDialStyle = viewModel::setAnalogDialStyle,
                onSelectSecondColor = viewModel::setAnalogSecondColor,
                onAddReminder = viewModel::addReminder,
                onClose = { editingRightStack = false }
            )
        }

        // Expanded Live Activity Overlay
        ExpandedLiveActivityOverlay(
            visible = expandLiveActivity,
            timer = timer,
            media = media,
            onTimerToggle = viewModel::toggleTimer,
            onTimerReset = viewModel::resetTimer,
            onMediaPlayPause = viewModel::mediaPlayPause,
            onMediaNext = viewModel::mediaNext,
            onDismiss = { expandLiveActivity = false }
        )

        // Full-screen Notification Preview Banner
        if (settings.showNotifications) {
            NotificationPreviewBanner(
                notification = latestNotification,
                tapToPreviewOnly = settings.tapToPreviewOnly,
                onReveal = viewModel::revealNotification,
                onDismiss = viewModel::dismissNotification
            )
        }

        // Animated green MagSafe charging splash
        MagSafeChargingSplash(
            visible = showChargingSplash,
            battery = battery
        )
    }
}
