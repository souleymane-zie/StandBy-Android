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
import com.standby.ios.data.model.LiquidGlassVariant
import com.standby.ios.data.model.MediaPlaybackState
import com.standby.ios.data.model.NightModeMode
import com.standby.ios.data.model.PhotoClockPosition
import com.standby.ios.data.model.PhotoTheme
import com.standby.ios.data.model.ReminderItem
import com.standby.ios.data.model.StandByNotification
import com.standby.ios.data.model.StandByPage
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.StocksState
import com.standby.ios.data.model.TimerState
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WidgetType
import com.standby.ios.data.model.WorldCity
import com.standby.ios.data.preferences.StandByPreferencesRepository
import com.standby.ios.data.stocks.StocksRepository
import com.standby.ios.data.system.AmbientLightMonitor
import com.standby.ios.data.system.BatteryMonitor
import com.standby.ios.data.system.CalendarProviderReader
import com.standby.ios.data.system.MediaControlHelper
import com.standby.ios.data.system.NextAlarmMonitor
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
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class StandByViewModel(application: Application) : AndroidViewModel(application) {

    val preferences = StandByPreferencesRepository(application)
    private val weatherRepo = WeatherRepository(application)
    private val stocksRepo = StocksRepository()
    private val batteryMonitor = BatteryMonitor(application)
    private val lightMonitor = AmbientLightMonitor(application)
    private val calendarReader = CalendarProviderReader(application)
    private val nextAlarmMonitor = NextAlarmMonitor(application)
    private val mediaHelper = MediaControlHelper(application)

    private val _settings = MutableStateFlow(StandBySettings())
    val settings: StateFlow<StandBySettings> = _settings.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _weather = MutableStateFlow(WeatherData())
    val weather: StateFlow<WeatherData> = _weather.asStateFlow()

    private val _stocksState = MutableStateFlow(StocksState(isLoading = true))
    val stocksState: StateFlow<StocksState> = _stocksState.asStateFlow()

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

    private val _nextAlarmMillis = MutableStateFlow<Long?>(nextAlarmMonitor.readNextAlarmMillis())
    val nextAlarmMillis: StateFlow<Long?> = _nextAlarmMillis.asStateFlow()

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

    private val _worldCitySearchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val worldCitySearchResults: StateFlow<List<CitySearchResult>> = _worldCitySearchResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    private var timerJob: Job? = null
    private var chargingSplashJob: Job? = null
    private var hasInitializedData = false

    init {
        viewModelScope.launch {
            preferences.cachedWeatherFlow.first()?.let { cached ->
                _weather.value = cached
            }
            val cachedStocks = preferences.cachedStocksFlow.first()
            if (cachedStocks.isNotEmpty()) {
                _stocksState.value = StocksState(
                    quotes = cachedStocks,
                    isLoading = false,
                    lastUpdatedMillis = cachedStocks.firstOrNull()?.lastUpdatedMillis ?: 0L
                )
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                _settings.value = s
                recomputeNightMode()
                if (!hasInitializedData) {
                    hasInitializedData = true
                    refreshWeather()
                    refreshStocks()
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
            while (isActive) {
                _nextAlarmMillis.value = nextAlarmMonitor.readNextAlarmMillis()
                delay(60_000L)
            }
        }
        viewModelScope.launch {
            // Periodic live weather refresh every 20 minutes
            while (isActive) {
                delay(20L * 60L * 1000L)
                refreshWeather()
            }
        }
        viewModelScope.launch {
            // Periodic live stocks refresh every 5 minutes
            while (isActive) {
                delay(5L * 60L * 1000L)
                refreshStocks()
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
        _nextAlarmMillis.value = nextAlarmMonitor.readNextAlarmMillis()
        refreshCalendar()
        refreshWeather()
    }

    fun refreshCalendar() {
        _hasCalendarPermission.value = calendarReader.hasPermission()
        if (_hasCalendarPermission.value) {
            viewModelScope.launch {
                _calendarEvents.value = calendarReader.readUpcomingEvents(limit = 12)
            }
        }
    }

    fun refreshWeather() {
        val s = _settings.value
        viewModelScope.launch {
            _weather.update { it.copy(isLoading = true, errorMessage = null) }

            var lat = s.selectedCityLat
            var lon = s.selectedCityLon
            var cityName = s.selectedCityName
            var tzId = TimeZone.getDefault().id

            if (s.useGpsLocation && !s.hasManualCity) {
                val gpsCoords = if (weatherRepo.hasLocationPermission()) {
                    weatherRepo.getCurrentCoordinates()
                } else null

                if (gpsCoords != null) {
                    lat = gpsCoords.first
                    lon = gpsCoords.second
                    cityName = weatherRepo.resolveCityName(lat, lon, cityName.ifBlank { "Local" })
                } else {
                    val ipLoc = weatherRepo.resolveAutoLocationByIp().getOrNull()
                    if (ipLoc != null) {
                        lat = ipLoc.latitude
                        lon = ipLoc.longitude
                        cityName = ipLoc.cityName
                        if (ipLoc.timeZoneId.isNotBlank()) tzId = ipLoc.timeZoneId
                    }
                }
            }

            if (lat.isNaN() || lon.isNaN() || cityName.isBlank()) {
                _weather.update { it.copy(isLoading = false, errorMessage = "No location") }
                return@launch
            }

            preferences.saveDetectedCity(cityName, lat, lon)
            ensureLocalCityInWorldClocks(cityName, tzId, lat, lon)

            weatherRepo.fetchWeather(cityName, lat, lon).onSuccess { data ->
                _weather.value = data
                preferences.cacheWeather(data)
            }.onFailure { err ->
                _weather.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    private suspend fun ensureLocalCityInWorldClocks(name: String, timeZoneId: String, lat: Double, lon: Double) {
        val current = _settings.value.worldCities
        val id = "local_${name.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "_")}"
        val alreadyPresent = current.any {
            it.id == id || it.name.equals(name, ignoreCase = true)
        }
        if (!alreadyPresent) {
            val localCity = WorldCity(id = id, name = name, timeZoneId = timeZoneId, latitude = lat, longitude = lon)
            val updated = (listOf(localCity) + current).take(6)
            preferences.saveWorldCities(updated)
            preferences.setSelectedWorldCityId(localCity.id)
        }
    }

    fun refreshStocks() {
        val symbols = _settings.value.stockSymbols
        viewModelScope.launch {
            _stocksState.update { it.copy(isLoading = true, errorMessage = null) }
            stocksRepo.fetchQuotes(symbols).onSuccess { quotes ->
                val ts = quotes.firstOrNull()?.lastUpdatedMillis ?: System.currentTimeMillis()
                _stocksState.value = StocksState(
                    quotes = quotes,
                    isLoading = false,
                    errorMessage = null,
                    lastUpdatedMillis = ts
                )
                preferences.cacheStocks(quotes)
            }.onFailure { err ->
                _stocksState.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun addStockSymbol(rawSymbol: String) {
        val sym = rawSymbol.trim().uppercase(Locale.US)
        if (sym.isBlank()) return
        val current = _settings.value.stockSymbols
        if (sym in current) return
        val updated = (current + sym).take(8)
        viewModelScope.launch {
            preferences.saveStockSymbols(updated)
            _settings.update { it.copy(stockSymbols = updated) }
            refreshStocks()
        }
    }

    fun removeStockSymbol(symbol: String) {
        val updated = _settings.value.stockSymbols.filterNot { it.equals(symbol, ignoreCase = true) }
            .ifEmpty { return }
        viewModelScope.launch {
            preferences.saveStockSymbols(updated)
            _settings.update { it.copy(stockSymbols = updated) }
            _stocksState.update { st -> st.copy(quotes = st.quotes.filterNot { it.symbol.equals(symbol, ignoreCase = true) }) }
            refreshStocks()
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

    fun searchWorldCities(query: String) {
        viewModelScope.launch {
            if (query.trim().length < 2) {
                _worldCitySearchResults.value = emptyList()
                return@launch
            }
            weatherRepo.searchCities(query).onSuccess { list ->
                _worldCitySearchResults.value = list
            }.onFailure {
                _worldCitySearchResults.value = emptyList()
            }
        }
    }

    fun addWorldCity(city: CitySearchResult) {
        val tz = city.timeZoneId.ifBlank { TimeZone.getDefault().id }
        val id = city.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "_") + "_" + city.latitude.toInt()
        val current = _settings.value.worldCities
        if (current.any { it.name.equals(city.name, ignoreCase = true) }) {
            _worldCitySearchResults.value = emptyList()
            return
        }
        val updated = (current + WorldCity(id, city.name, tz, city.latitude, city.longitude)).take(6)
        viewModelScope.launch {
            preferences.saveWorldCities(updated)
            _worldCitySearchResults.value = emptyList()
        }
    }

    fun removeWorldCity(cityId: String) {
        val current = _settings.value.worldCities
        if (current.size <= 1) return
        val updated = current.filterNot { it.id == cityId }
        viewModelScope.launch {
            preferences.saveWorldCities(updated)
            if (_settings.value.selectedWorldCityId == cityId) {
                preferences.setSelectedWorldCityId(updated.first().id)
            }
        }
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            preferences.setSelectedCity(city.name, city.latitude, city.longitude)
            _citySearchResults.value = emptyList()
            _settings.update {
                it.copy(
                    useGpsLocation = false,
                    hasManualCity = true,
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

    fun setAnalogLightAppearance(light: Boolean) {
        viewModelScope.launch { preferences.setAnalogLightAppearance(light) }
    }

    fun setLiquidGlassVariant(variant: LiquidGlassVariant) {
        viewModelScope.launch { preferences.setLiquidGlassVariant(variant) }
    }

    fun setPhotoClockPosition(position: PhotoClockPosition) {
        viewModelScope.launch { preferences.setPhotoClockPosition(position) }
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
            _settings.update { it.copy(useGpsLocation = useGps, hasManualCity = if (useGps) false else it.hasManualCity) }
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
