package com.standby.ios.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.model.BatteryStatus
import com.standby.ios.data.model.CalendarEventItem
import com.standby.ios.data.model.CitySearchResult
import com.standby.ios.data.model.ClockAccentColor
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.NightModeMode
import com.standby.ios.data.model.PhotoTheme
import com.standby.ios.data.model.ReminderItem
import com.standby.ios.data.model.StandByNotification
import com.standby.ios.data.model.StandByPage
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.TimerState
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WidgetType
import com.standby.ios.data.preferences.StandByPreferencesRepository
import com.standby.ios.data.system.AmbientLightMonitor
import com.standby.ios.data.system.BatteryMonitor
import com.standby.ios.data.system.CalendarProviderReader
import com.standby.ios.data.system.MediaControlHelper
import com.standby.ios.data.system.NightModeEvaluator
import com.standby.ios.data.weather.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

class StandByViewModel(application: Application) : AndroidViewModel(application) {

    val preferences = StandByPreferencesRepository(application)
    private val weatherRepo = WeatherRepository(application)
    private val batteryMonitor = BatteryMonitor(application)
    private val lightMonitor = AmbientLightMonitor(application)
    private val calendarReader = CalendarProviderReader(application)
    private val mediaHelper = MediaControlHelper(application)

    private val _settings = MutableStateFlow(StandBySettings())
    val settings: StateFlow<StandBySettings> = _settings.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _weather = MutableStateFlow(WeatherData())
    val weather: StateFlow<WeatherData> = _weather.asStateFlow()

    private val _battery = MutableStateFlow(BatteryStatus())
    val battery: StateFlow<BatteryStatus> = _battery.asStateFlow()

    private val _ambientLux = MutableStateFlow<Float?>(null)
    val ambientLux: StateFlow<Float?> = _ambientLux.asStateFlow()

    private val _isNightModeActive = MutableStateFlow(false)
    val isNightModeActive: StateFlow<Boolean> = _isNightModeActive.asStateFlow()

    private val _manualNightOverride = MutableStateFlow<Boolean?>(null)
    val manualNightOverride: StateFlow<Boolean?> = _manualNightOverride.asStateFlow()

    private val _calendarEvents = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarEvents: StateFlow<List<CalendarEventItem>> = _calendarEvents.asStateFlow()

    private val _hasCalendarPermission = MutableStateFlow(calendarReader.hasPermission())
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(weatherRepo.hasLocationPermission())
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    val mediaState: StateFlow<MediaPlaybackState> = mediaHelper.mediaState
    val latestNotification: StateFlow<StandByNotification?> = mediaHelper.latestNotification

    private val _showChargingSplash = MutableStateFlow(false)
    val showChargingSplash: StateFlow<Boolean> = _showChargingSplash.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val citySearchResults: StateFlow<List<CitySearchResult>> = _citySearchResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    private var timerJob: Job? = null
    private var chargingSplashJob: Job? = null
    private var hasInitializedWeather = false

    init {
        viewModelScope.launch {
            preferences.cachedWeatherFlow.first()?.let { cached ->
                _weather.value = cached
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                _settings.value = s
                recomputeNightMode()
                if (!hasInitializedWeather) {
                    hasInitializedWeather = true
                    refreshWeather()
                }
            }
        }
        viewModelScope.launch {
            batteryMonitor.batteryFlow.collect { _battery.value = it }
        }
        viewModelScope.launch {
            batteryMonitor.powerConnectedFlow.collect {
                triggerChargingSplash()
            }
        }
        viewModelScope.launch {
            lightMonitor.luxFlow.collect { lux ->
                _ambientLux.value = lux
                recomputeNightMode()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                val smooth = _settings.value.smoothSweep
                delay(if (smooth) 33L else 250L)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                mediaHelper.refreshPlaybackState()
                delay(1000L)
            }
        }
        viewModelScope.launch {
            // Periodic weather refresh every 20 minutes
            while (isActive) {
                delay(20L * 60L * 1000L)
                refreshWeather()
            }
        }
        refreshCalendar()
    }

    private fun recomputeNightMode() {
        val s = _settings.value
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        _isNightModeActive.value = NightModeEvaluator.evaluate(
            mode = s.nightModeMode,
            manualOverride = _manualNightOverride.value,
            ambientLux = _ambientLux.value,
            luxThreshold = s.nightModeLuxThreshold,
            currentlyActive = _isNightModeActive.value,
            currentHour = currentHour,
            scheduleStartHour = s.nightScheduleStartHour,
            scheduleEndHour = s.nightScheduleEndHour
        )
    }

    fun triggerChargingSplash() {
        chargingSplashJob?.cancel()
        chargingSplashJob = viewModelScope.launch {
            _showChargingSplash.value = true
            delay(3200L)
            _showChargingSplash.value = false
        }
    }

    fun refreshPermissionsState() {
        _hasCalendarPermission.value = calendarReader.hasPermission()
        _hasLocationPermission.value = weatherRepo.hasLocationPermission()
        refreshCalendar()
        refreshWeather()
    }

    fun refreshCalendar() {
        _hasCalendarPermission.value = calendarReader.hasPermission()
        if (_hasCalendarPermission.value) {
            viewModelScope.launch {
                _calendarEvents.value = calendarReader.readUpcomingEvents()
            }
        }
    }

    fun refreshWeather() {
        val s = _settings.value
        viewModelScope.launch {
            _weather.update { it.copy(isLoading = true, errorMessage = null) }
            val coords = if (s.useGpsLocation && weatherRepo.hasLocationPermission()) {
                weatherRepo.getLastKnownCoordinates()
            } else null

            val lat = coords?.first ?: s.selectedCityLat
            val lon = coords?.second ?: s.selectedCityLon
            val cityName = if (coords != null) {
                weatherRepo.resolveCityName(lat, lon, s.selectedCityName)
            } else {
                s.selectedCityName
            }

            weatherRepo.fetchWeather(cityName, lat, lon).onSuccess { data ->
                _weather.value = data
                preferences.cacheWeather(data)
            }.onFailure { err ->
                _weather.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _citySearchResults.value = emptyList()
                return@launch
            }
            _isSearchingCity.value = true
            weatherRepo.searchCities(query).onSuccess { list ->
                _citySearchResults.value = list
            }.onFailure {
                _citySearchResults.value = emptyList()
            }
            _isSearchingCity.value = false
        }
    }

    fun clearCitySearch() {
        _citySearchResults.value = emptyList()
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            preferences.setSelectedCity(city.name, city.latitude, city.longitude)
            _citySearchResults.value = emptyList()
            _settings.update {
                it.copy(
                    useGpsLocation = false,
                    selectedCityName = city.name,
                    selectedCityLat = city.latitude,
                    selectedCityLon = city.longitude
                )
            }
            refreshWeather()
        }
    }

    fun toggleNightModeQuick() {
        val next = !_isNightModeActive.value
        _manualNightOverride.value = next
        _isNightModeActive.value = next
    }

    fun clearManualNightOverride() {
        _manualNightOverride.value = null
        recomputeNightMode()
    }

    fun setActivePage(page: StandByPage) {
        viewModelScope.launch { preferences.setActivePage(page) }
    }

    fun setLeftIndex(index: Int) {
        viewModelScope.launch { preferences.setLeftIndex(index) }
    }

    fun setRightIndex(index: Int) {
        viewModelScope.launch { preferences.setRightIndex(index) }
    }

    fun updateLeftStack(stack: List<WidgetType>) {
        viewModelScope.launch { preferences.setLeftStack(stack) }
    }

    fun updateRightStack(stack: List<WidgetType>) {
        viewModelScope.launch { preferences.setRightStack(stack) }
    }

    fun setSmartRotate(enabled: Boolean) {
        viewModelScope.launch { preferences.setSmartRotate(enabled) }
    }

    fun setActiveClockStyle(style: ClockStyle) {
        viewModelScope.launch { preferences.setActiveClockStyle(style) }
    }

    fun setAnalogDialStyle(style: AnalogDialStyle) {
        viewModelScope.launch { preferences.setAnalogDialStyle(style) }
    }

    fun setClockAccent(style: ClockStyle, color: ClockAccentColor) {
        viewModelScope.launch { preferences.setClockAccent(style, color) }
    }

    fun setAnalogSecondColor(color: ClockAccentColor) {
        viewModelScope.launch { preferences.setAnalogSecondColor(color) }
    }

    fun setUse24Hour(use24: Boolean) {
        viewModelScope.launch { preferences.setUse24Hour(use24) }
    }

    fun setSmoothSweep(smooth: Boolean) {
        viewModelScope.launch { preferences.setSmoothSweep(smooth) }
    }

    fun setUseCelsius(celsius: Boolean) {
        viewModelScope.launch { preferences.setUseCelsius(celsius) }
    }

    fun setUseGps(useGps: Boolean) {
        viewModelScope.launch {
            preferences.setUseGps(useGps)
            refreshWeather()
        }
    }

    fun setNightModeMode(mode: NightModeMode) {
        _manualNightOverride.value = null
        viewModelScope.launch {
            preferences.setNightModeMode(mode)
            recomputeNightMode()
        }
    }

    fun setNightLuxThreshold(lux: Float) {
        viewModelScope.launch {
            preferences.setNightLuxThreshold(lux)
            recomputeNightMode()
        }
    }

    fun setNightSchedule(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            preferences.setNightSchedule(startHour, endHour)
            recomputeNightMode()
        }
    }

    fun setAutoLaunchOnCharge(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoLaunchOnCharge(enabled) }
    }

    fun setBurnInShiftEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBurnInShiftEnabled(enabled) }
    }

    fun setStandbyBrightness(brightness: Float) {
        viewModelScope.launch { preferences.setStandbyBrightness(brightness) }
    }

    fun setShowNotifications(show: Boolean) {
        viewModelScope.launch { preferences.setShowNotifications(show) }
    }

    fun setTapToPreviewOnly(tapOnly: Boolean) {
        viewModelScope.launch { preferences.setTapToPreviewOnly(tapOnly) }
    }

    fun setPhotoUris(uris: List<String>) {
        viewModelScope.launch { preferences.setPhotoUris(uris) }
    }

    fun setActivePhotoTheme(theme: PhotoTheme) {
        viewModelScope.launch { preferences.setActivePhotoTheme(theme) }
    }

    fun setSlideshowInterval(seconds: Int) {
        viewModelScope.launch { preferences.setSlideshowInterval(seconds) }
    }

    fun setSelectedWorldCityId(cityId: String) {
        viewModelScope.launch { preferences.setSelectedWorldCityId(cityId) }
    }

    fun toggleReminder(id: String) {
        val updated = _settings.value.reminders.map {
            if (it.id == id) it.copy(isDone = !it.isDone) else it
        }
        viewModelScope.launch { preferences.saveReminders(updated) }
    }

    fun addReminder(text: String) {
        if (text.isBlank()) return
        val updated = listOf(ReminderItem(UUID.randomUUID().toString(), text.trim())) +
            _settings.value.reminders
        viewModelScope.launch { preferences.saveReminders(updated.take(12)) }
    }

    fun deleteReminder(id: String) {
        val updated = _settings.value.reminders.filterNot { it.id == id }
        viewModelScope.launch { preferences.saveReminders(updated) }
    }

    // Timer controls
    fun setTimerPreset(seconds: Int) {
        timerJob?.cancel()
        _timer.value = TimerState(
            totalSeconds = seconds,
            remainingSeconds = seconds,
            isRunning = false,
            isFinished = false
        )
    }

    fun toggleTimer() {
        val current = _timer.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timer.value = current.copy(isRunning = false)
        } else {
            val startRemaining = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
            _timer.value = current.copy(
                remainingSeconds = startRemaining,
                isRunning = true,
                isFinished = false
            )
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (isActive && _timer.value.remainingSeconds > 0) {
                    delay(1000L)
                    _timer.update { st ->
                        val next = (st.remainingSeconds - 1).coerceAtLeast(0)
                        st.copy(
                            remainingSeconds = next,
                            isRunning = next > 0,
                            isFinished = next == 0
                        )
                    }
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val total = _timer.value.totalSeconds
        _timer.value = TimerState(totalSeconds = total, remainingSeconds = total)
    }

    fun triggerSampleNotification(title: String, body: String) {
        mediaHelper.postNotification(
            StandByNotification(
                id = "sample-${System.currentTimeMillis()}",
                appName = "Messages",
                title = title,
                text = body,
                timestampMillis = System.currentTimeMillis(),
                revealed = false
            )
        )
    }

    fun revealNotification() = mediaHelper.revealNotification()
    fun dismissNotification() = mediaHelper.dismissNotification()
    fun mediaPlayPause() = mediaHelper.playPause()
    fun mediaNext() = mediaHelper.nextTrack()
    fun mediaPrevious() = mediaHelper.previousTrack()
}
