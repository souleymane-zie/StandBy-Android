package com.standby.ios.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.standby.ios.data.model.AnalogDialStyle
import com.standby.ios.data.model.ClockAccentColor
import com.standby.ios.data.model.ClockStyle
import com.standby.ios.data.model.HourlyForecastItem
import com.standby.ios.data.model.NightModeMode
import com.standby.ios.data.model.PhotoTheme
import com.standby.ios.data.model.ReminderItem
import com.standby.ios.data.model.StandByPage
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WidgetType
import com.standby.ios.data.model.WorldCity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.standByDataStore: DataStore<Preferences> by preferencesDataStore(name = "standby_prefs")

class StandByPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_PAGE = stringPreferencesKey("active_page")
        val LEFT_STACK = stringPreferencesKey("left_stack")
        val RIGHT_STACK = stringPreferencesKey("right_stack")
        val LEFT_INDEX = intPreferencesKey("left_index")
        val RIGHT_INDEX = intPreferencesKey("right_index")
        val SMART_ROTATE = booleanPreferencesKey("smart_rotate")
        val ACTIVE_CLOCK_STYLE = stringPreferencesKey("active_clock_style")
        val ANALOG_DIAL_STYLE = stringPreferencesKey("analog_dial_style")
        val ANALOG_SECOND_COLOR = stringPreferencesKey("analog_second_color")
        val DIGITAL_ACCENT = stringPreferencesKey("digital_accent")
        val WORLD_ACCENT = stringPreferencesKey("world_accent")
        val SOLAR_ACCENT = stringPreferencesKey("solar_accent")
        val FLOAT_ACCENT = stringPreferencesKey("float_accent")
        val FLIP_ACCENT = stringPreferencesKey("flip_accent")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SMOOTH_SWEEP = booleanPreferencesKey("smooth_sweep")
        val USE_CELSIUS = booleanPreferencesKey("use_celsius")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val NIGHT_MODE_MODE = stringPreferencesKey("night_mode_mode")
        val NIGHT_LUX = floatPreferencesKey("night_lux")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val AUTO_LAUNCH = booleanPreferencesKey("auto_launch")
        val BURN_IN_SHIFT = booleanPreferencesKey("burn_in_shift")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val SHOW_NOTIFS = booleanPreferencesKey("show_notifs")
        val TAP_TO_PREVIEW = booleanPreferencesKey("tap_to_preview")
        val PHOTO_URIS = stringPreferencesKey("photo_uris")
        val PHOTO_THEME = stringPreferencesKey("photo_theme")
        val SLIDESHOW_INTERVAL = intPreferencesKey("slideshow_interval")
        val SELECTED_WORLD_CITY = stringPreferencesKey("selected_world_city")
        val WORLD_CITIES_JSON = stringPreferencesKey("world_cities_json")
        val REMINDERS_JSON = stringPreferencesKey("reminders_json")

        val WEATHER_CACHE_CITY = stringPreferencesKey("w_city")
        val WEATHER_CACHE_TEMP = doublePreferencesKey("w_temp")
        val WEATHER_CACHE_HIGH = doublePreferencesKey("w_high")
        val WEATHER_CACHE_LOW = doublePreferencesKey("w_low")
        val WEATHER_CACHE_FEELS = doublePreferencesKey("w_feels")
        val WEATHER_CACHE_HUMIDITY = intPreferencesKey("w_humidity")
        val WEATHER_CACHE_WIND = doublePreferencesKey("w_wind")
        val WEATHER_CACHE_COND = stringPreferencesKey("w_cond")
        val WEATHER_CACHE_IS_DAY = booleanPreferencesKey("w_is_day")
        val WEATHER_CACHE_TIME = longPreferencesKey("w_time")
        val WEATHER_CACHE_HOURLY = stringPreferencesKey("w_hourly")
    }

    val settingsFlow: Flow<StandBySettings> = context.standByDataStore.data.map { prefs ->
        StandBySettings(
            activePage = prefs[Keys.ACTIVE_PAGE]?.let { safeEnum(it, StandByPage.WIDGETS) }
                ?: StandByPage.WIDGETS,
            leftStack = decodeWidgetList(prefs[Keys.LEFT_STACK], WidgetType.defaultLeftStack),
            rightStack = decodeWidgetList(prefs[Keys.RIGHT_STACK], WidgetType.defaultRightStack),
            leftIndex = prefs[Keys.LEFT_INDEX] ?: 0,
            rightIndex = prefs[Keys.RIGHT_INDEX] ?: 0,
            smartRotate = prefs[Keys.SMART_ROTATE] ?: true,
            activeClockStyle = prefs[Keys.ACTIVE_CLOCK_STYLE]?.let { safeEnum(it, ClockStyle.DIGITAL) }
                ?: ClockStyle.DIGITAL,
            analogDialStyle = prefs[Keys.ANALOG_DIAL_STYLE]?.let { safeEnum(it, AnalogDialStyle.CLASSIC_APPLE) }
                ?: AnalogDialStyle.CLASSIC_APPLE,
            analogSecondColor = prefs[Keys.ANALOG_SECOND_COLOR]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.ORANGE,
            digitalAccentColor = prefs[Keys.DIGITAL_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.WHITE,
            worldAccentColor = prefs[Keys.WORLD_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.CYAN,
            solarAccentColor = prefs[Keys.SOLAR_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.SOLAR_MULTI,
            floatAccentColor = prefs[Keys.FLOAT_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.INDIGO,
            flipAccentColor = prefs[Keys.FLIP_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.WHITE,
            use24Hour = prefs[Keys.USE_24_HOUR] ?: false,
            smoothSweep = prefs[Keys.SMOOTH_SWEEP] ?: true,
            useCelsius = prefs[Keys.USE_CELSIUS] ?: false,
            useGpsLocation = prefs[Keys.USE_GPS] ?: true,
            selectedCityName = prefs[Keys.CITY_NAME] ?: "San Diego",
            selectedCityLat = prefs[Keys.CITY_LAT] ?: 32.7157,
            selectedCityLon = prefs[Keys.CITY_LON] ?: -117.1611,
            nightModeMode = prefs[Keys.NIGHT_MODE_MODE]?.let { safeEnum(it, NightModeMode.AUTO_SENSOR) }
                ?: NightModeMode.AUTO_SENSOR,
            nightModeLuxThreshold = prefs[Keys.NIGHT_LUX] ?: 6f,
            nightScheduleStartHour = prefs[Keys.NIGHT_START_HOUR] ?: 22,
            nightScheduleEndHour = prefs[Keys.NIGHT_END_HOUR] ?: 7,
            autoLaunchOnCharge = prefs[Keys.AUTO_LAUNCH] ?: false,
            burnInShiftEnabled = prefs[Keys.BURN_IN_SHIFT] ?: true,
            standbyBrightness = prefs[Keys.BRIGHTNESS] ?: 0.85f,
            showNotifications = prefs[Keys.SHOW_NOTIFS] ?: true,
            tapToPreviewOnly = prefs[Keys.TAP_TO_PREVIEW] ?: true,
            photoUris = decodeStringList(prefs[Keys.PHOTO_URIS]),
            activePhotoTheme = prefs[Keys.PHOTO_THEME]?.let { safeEnum(it, PhotoTheme.FEATURED_NATURE) }
                ?: PhotoTheme.FEATURED_NATURE,
            slideshowIntervalSeconds = prefs[Keys.SLIDESHOW_INTERVAL] ?: 12,
            selectedWorldCityId = prefs[Keys.SELECTED_WORLD_CITY] ?: "abidjan",
            worldCities = decodeWorldCities(prefs[Keys.WORLD_CITIES_JSON]),
            reminders = decodeReminders(prefs[Keys.REMINDERS_JSON])
        )
    }

    val cachedWeatherFlow: Flow<WeatherData?> = context.standByDataStore.data.map { prefs ->
        val city = prefs[Keys.WEATHER_CACHE_CITY] ?: return@map null
        WeatherData(
            cityName = city,
            latitude = prefs[Keys.CITY_LAT] ?: 32.7157,
            longitude = prefs[Keys.CITY_LON] ?: -117.1611,
            tempCelsius = prefs[Keys.WEATHER_CACHE_TEMP] ?: 19.4,
            highCelsius = prefs[Keys.WEATHER_CACHE_HIGH] ?: 22.2,
            lowCelsius = prefs[Keys.WEATHER_CACHE_LOW] ?: 12.8,
            feelsLikeCelsius = prefs[Keys.WEATHER_CACHE_FEELS] ?: 19.4,
            humidity = prefs[Keys.WEATHER_CACHE_HUMIDITY] ?: 48,
            windSpeedKmh = prefs[Keys.WEATHER_CACHE_WIND] ?: 11.0,
            condition = prefs[Keys.WEATHER_CACHE_COND]?.let { safeEnum(it, WeatherCondition.SUNNY) }
                ?: WeatherCondition.SUNNY,
            isDay = prefs[Keys.WEATHER_CACHE_IS_DAY] ?: true,
            hourly = decodeHourly(prefs[Keys.WEATHER_CACHE_HOURLY]),
            lastUpdatedMillis = prefs[Keys.WEATHER_CACHE_TIME] ?: 0L
        )
    }

    suspend fun isAutoLaunchEnabled(): Boolean =
        context.standByDataStore.data.first()[Keys.AUTO_LAUNCH] ?: false

    suspend fun setActivePage(page: StandByPage) {
        context.standByDataStore.edit { it[Keys.ACTIVE_PAGE] = page.name }
    }

    suspend fun setLeftStack(stack: List<WidgetType>) {
        if (stack.isEmpty()) return
        context.standByDataStore.edit { it[Keys.LEFT_STACK] = encodeWidgetList(stack) }
    }

    suspend fun setRightStack(stack: List<WidgetType>) {
        if (stack.isEmpty()) return
        context.standByDataStore.edit { it[Keys.RIGHT_STACK] = encodeWidgetList(stack) }
    }

    suspend fun setLeftIndex(index: Int) {
        context.standByDataStore.edit { it[Keys.LEFT_INDEX] = index }
    }

    suspend fun setRightIndex(index: Int) {
        context.standByDataStore.edit { it[Keys.RIGHT_INDEX] = index }
    }

    suspend fun setSmartRotate(enabled: Boolean) {
        context.standByDataStore.edit { it[Keys.SMART_ROTATE] = enabled }
    }

    suspend fun setActiveClockStyle(style: ClockStyle) {
        context.standByDataStore.edit { it[Keys.ACTIVE_CLOCK_STYLE] = style.name }
    }

    suspend fun setAnalogDialStyle(style: AnalogDialStyle) {
        context.standByDataStore.edit { it[Keys.ANALOG_DIAL_STYLE] = style.name }
    }

    suspend fun setClockAccent(style: ClockStyle, color: ClockAccentColor) {
        context.standByDataStore.edit { prefs ->
            when (style) {
                ClockStyle.DIGITAL -> prefs[Keys.DIGITAL_ACCENT] = color.id
                ClockStyle.ANALOG -> prefs[Keys.ANALOG_SECOND_COLOR] = color.id
                ClockStyle.WORLD -> prefs[Keys.WORLD_ACCENT] = color.id
                ClockStyle.SOLAR -> prefs[Keys.SOLAR_ACCENT] = color.id
                ClockStyle.FLOAT -> prefs[Keys.FLOAT_ACCENT] = color.id
                ClockStyle.FLIP -> prefs[Keys.FLIP_ACCENT] = color.id
            }
        }
    }

    suspend fun setAnalogSecondColor(color: ClockAccentColor) {
        context.standByDataStore.edit { it[Keys.ANALOG_SECOND_COLOR] = color.id }
    }

    suspend fun setUse24Hour(use24: Boolean) {
        context.standByDataStore.edit { it[Keys.USE_24_HOUR] = use24 }
    }

    suspend fun setSmoothSweep(smooth: Boolean) {
        context.standByDataStore.edit { it[Keys.SMOOTH_SWEEP] = smooth }
    }

    suspend fun setUseCelsius(celsius: Boolean) {
        context.standByDataStore.edit { it[Keys.USE_CELSIUS] = celsius }
    }

    suspend fun setUseGps(useGps: Boolean) {
        context.standByDataStore.edit { it[Keys.USE_GPS] = useGps }
    }

    suspend fun setSelectedCity(name: String, lat: Double, lon: Double) {
        context.standByDataStore.edit {
            it[Keys.USE_GPS] = false
            it[Keys.CITY_NAME] = name
            it[Keys.CITY_LAT] = lat
            it[Keys.CITY_LON] = lon
        }
    }

    suspend fun setNightModeMode(mode: NightModeMode) {
        context.standByDataStore.edit { it[Keys.NIGHT_MODE_MODE] = mode.name }
    }

    suspend fun setNightLuxThreshold(lux: Float) {
        context.standByDataStore.edit { it[Keys.NIGHT_LUX] = lux }
    }

    suspend fun setNightSchedule(startHour: Int, endHour: Int) {
        context.standByDataStore.edit {
            it[Keys.NIGHT_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.NIGHT_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setAutoLaunchOnCharge(enabled: Boolean) {
        context.standByDataStore.edit { it[Keys.AUTO_LAUNCH] = enabled }
    }

    suspend fun setBurnInShiftEnabled(enabled: Boolean) {
        context.standByDataStore.edit { it[Keys.BURN_IN_SHIFT] = enabled }
    }

    suspend fun setStandbyBrightness(brightness: Float) {
        context.standByDataStore.edit { it[Keys.BRIGHTNESS] = brightness.coerceIn(0.15f, 1f) }
    }

    suspend fun setShowNotifications(show: Boolean) {
        context.standByDataStore.edit { it[Keys.SHOW_NOTIFS] = show }
    }

    suspend fun setTapToPreviewOnly(tapOnly: Boolean) {
        context.standByDataStore.edit { it[Keys.TAP_TO_PREVIEW] = tapOnly }
    }

    suspend fun setPhotoUris(uris: List<String>) {
        context.standByDataStore.edit {
            it[Keys.PHOTO_URIS] = encodeStringList(uris)
            if (uris.isNotEmpty()) {
                it[Keys.PHOTO_THEME] = PhotoTheme.USER_GALLERY.name
            }
        }
    }

    suspend fun setActivePhotoTheme(theme: PhotoTheme) {
        context.standByDataStore.edit { it[Keys.PHOTO_THEME] = theme.name }
    }

    suspend fun setSlideshowInterval(seconds: Int) {
        context.standByDataStore.edit { it[Keys.SLIDESHOW_INTERVAL] = seconds.coerceIn(5, 60) }
    }

    suspend fun setSelectedWorldCityId(cityId: String) {
        context.standByDataStore.edit { it[Keys.SELECTED_WORLD_CITY] = cityId }
    }

    suspend fun saveReminders(reminders: List<ReminderItem>) {
        val arr = JSONArray()
        reminders.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("text", r.text)
                put("done", r.isDone)
            })
        }
        context.standByDataStore.edit { it[Keys.REMINDERS_JSON] = arr.toString() }
    }

    suspend fun cacheWeather(data: WeatherData) {
        val hourlyArr = JSONArray()
        data.hourly.forEach { item ->
            hourlyArr.put(JSONObject().apply {
                put("label", item.hourLabel)
                put("temp", item.tempCelsius)
                put("cond", item.condition.name)
                put("day", item.isDay)
            })
        }
        context.standByDataStore.edit {
            it[Keys.WEATHER_CACHE_CITY] = data.cityName
            it[Keys.WEATHER_CACHE_TEMP] = data.tempCelsius
            it[Keys.WEATHER_CACHE_HIGH] = data.highCelsius
            it[Keys.WEATHER_CACHE_LOW] = data.lowCelsius
            it[Keys.WEATHER_CACHE_FEELS] = data.feelsLikeCelsius
            it[Keys.WEATHER_CACHE_HUMIDITY] = data.humidity
            it[Keys.WEATHER_CACHE_WIND] = data.windSpeedKmh
            it[Keys.WEATHER_CACHE_COND] = data.condition.name
            it[Keys.WEATHER_CACHE_IS_DAY] = data.isDay
            it[Keys.WEATHER_CACHE_TIME] = data.lastUpdatedMillis
            it[Keys.WEATHER_CACHE_HOURLY] = hourlyArr.toString()
        }
    }

    private fun encodeWidgetList(list: List<WidgetType>): String =
        list.joinToString(",") { it.name }

    private fun decodeWidgetList(raw: String?, default: List<WidgetType>): List<WidgetType> {
        if (raw.isNullOrBlank()) return default
        val parsed = raw.split(",").mapNotNull { token ->
            runCatching { WidgetType.valueOf(token.trim()) }.getOrNull()
        }
        return parsed.ifEmpty { default }
    }

    private fun encodeStringList(list: List<String>): String =
        JSONArray(list).toString()

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    private fun decodeReminders(raw: String?): List<ReminderItem> {
        if (raw.isNullOrBlank()) return ReminderItem.defaults
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                ReminderItem(
                    id = obj.getString("id"),
                    text = obj.getString("text"),
                    isDone = obj.optBoolean("done", false)
                )
            }
        }.getOrDefault(ReminderItem.defaults)
    }

    private fun decodeWorldCities(raw: String?): List<WorldCity> {
        if (raw.isNullOrBlank()) return WorldCity.defaults
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                WorldCity(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    timeZoneId = obj.getString("tz"),
                    latitude = obj.getDouble("lat"),
                    longitude = obj.getDouble("lon")
                )
            }
        }.getOrDefault(WorldCity.defaults)
    }

    private fun decodeHourly(raw: String?): List<HourlyForecastItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                HourlyForecastItem(
                    hourLabel = obj.getString("label"),
                    tempCelsius = obj.getDouble("temp"),
                    condition = safeEnum(obj.getString("cond"), WeatherCondition.SUNNY),
                    isDay = obj.optBoolean("day", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
}
