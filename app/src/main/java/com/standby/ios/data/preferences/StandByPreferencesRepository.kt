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
import com.standby.ios.data.model.DailyForecastItem
import com.standby.ios.data.model.HourlyForecastItem
import com.standby.ios.data.model.LiquidGlassVariant
import com.standby.ios.data.model.NightModeMode
import com.standby.ios.data.model.PhotoClockPosition
import com.standby.ios.data.model.PhotoTheme
import com.standby.ios.data.model.ReminderItem
import com.standby.ios.data.model.StandByPage
import com.standby.ios.data.model.StandBySettings
import com.standby.ios.data.model.StockQuote
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import com.standby.ios.data.model.WidgetType
import com.standby.ios.data.model.WorldCity
import com.standby.ios.data.model.defaultUseCelsiusForLocale
import kotlinx.coroutines.flow.Flow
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
        val ANALOG_LIGHT_APPEARANCE = booleanPreferencesKey("analog_light_appearance")
        val ANALOG_SECOND_COLOR = stringPreferencesKey("analog_second_color")
        val DIGITAL_ACCENT = stringPreferencesKey("digital_accent")
        val WORLD_ACCENT = stringPreferencesKey("world_accent")
        val SOLAR_ACCENT = stringPreferencesKey("solar_accent")
        val FLOAT_ACCENT = stringPreferencesKey("float_accent")
        val MINIMAL_ACCENT = stringPreferencesKey("minimal_accent")
        val LIQUID_GLASS_ACCENT = stringPreferencesKey("liquid_glass_accent")
        val LIQUID_GLASS_VARIANT = stringPreferencesKey("liquid_glass_variant")
        val NUMERALS_DUO_ACCENT = stringPreferencesKey("numerals_duo_accent")
        val METROPOLITAN_ACCENT = stringPreferencesKey("metropolitan_accent")
        val FLIP_ACCENT = stringPreferencesKey("flip_accent")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SMOOTH_SWEEP = booleanPreferencesKey("smooth_sweep")
        val USE_CELSIUS = booleanPreferencesKey("use_celsius")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val HAS_MANUAL_CITY = booleanPreferencesKey("has_manual_city")
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val NIGHT_MODE_MODE = stringPreferencesKey("night_mode_mode")
        val NIGHT_LUX = floatPreferencesKey("night_lux")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val BURN_IN_SHIFT = booleanPreferencesKey("burn_in_shift")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val SHOW_NOTIFS = booleanPreferencesKey("show_notifs")
        val TAP_TO_PREVIEW = booleanPreferencesKey("tap_to_preview")
        val PHOTO_URIS = stringPreferencesKey("photo_uris")
        val PHOTO_THEME = stringPreferencesKey("photo_theme")
        val PHOTO_CLOCK_POSITION = stringPreferencesKey("photo_clock_position")
        val SLIDESHOW_INTERVAL = intPreferencesKey("slideshow_interval")
        val SELECTED_WORLD_CITY = stringPreferencesKey("selected_world_city")
        val WORLD_CITIES_JSON = stringPreferencesKey("world_cities_json")
        val STOCK_SYMBOLS_JSON = stringPreferencesKey("stock_symbols_json")
        val STOCK_CACHE_JSON = stringPreferencesKey("stock_cache_json")
        val REMINDERS_JSON = stringPreferencesKey("reminders_json")

        val WEATHER_CACHE_CITY = stringPreferencesKey("w_city")
        val WEATHER_CACHE_LAT = doublePreferencesKey("w_lat")
        val WEATHER_CACHE_LON = doublePreferencesKey("w_lon")
        val WEATHER_CACHE_TEMP = doublePreferencesKey("w_temp")
        val WEATHER_CACHE_HIGH = doublePreferencesKey("w_high")
        val WEATHER_CACHE_LOW = doublePreferencesKey("w_low")
        val WEATHER_CACHE_FEELS = doublePreferencesKey("w_feels")
        val WEATHER_CACHE_HUMIDITY = intPreferencesKey("w_humidity")
        val WEATHER_CACHE_WIND = doublePreferencesKey("w_wind")
        val WEATHER_CACHE_UV = doublePreferencesKey("w_uv")
        val WEATHER_CACHE_PRECIP = intPreferencesKey("w_precip")
        val WEATHER_CACHE_SUNRISE = stringPreferencesKey("w_sunrise")
        val WEATHER_CACHE_SUNSET = stringPreferencesKey("w_sunset")
        val WEATHER_CACHE_AQI = intPreferencesKey("w_aqi")
        val WEATHER_CACHE_COND = stringPreferencesKey("w_cond")
        val WEATHER_CACHE_IS_DAY = booleanPreferencesKey("w_is_day")
        val WEATHER_CACHE_TIME = longPreferencesKey("w_time")
        val WEATHER_CACHE_HOURLY = stringPreferencesKey("w_hourly")
        val WEATHER_CACHE_DAILY = stringPreferencesKey("w_daily")
    }

    val settingsFlow: Flow<StandBySettings> = context.standByDataStore.data.map { prefs ->
        val cities = decodeWorldCities(prefs[Keys.WORLD_CITIES_JSON])
        val savedSelectedWorldId = prefs[Keys.SELECTED_WORLD_CITY]
        val validSelectedWorldId = if (savedSelectedWorldId != null && cities.any { it.id == savedSelectedWorldId }) {
            savedSelectedWorldId
        } else {
            cities.firstOrNull()?.id ?: "paris"
        }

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
            analogLightAppearance = prefs[Keys.ANALOG_LIGHT_APPEARANCE] ?: false,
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
            minimalAccentColor = prefs[Keys.MINIMAL_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.WHITE,
            liquidGlassAccentColor = prefs[Keys.LIQUID_GLASS_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.CYAN,
            liquidGlassVariant = prefs[Keys.LIQUID_GLASS_VARIANT]?.let { safeEnum(it, LiquidGlassVariant.CLEAR) }
                ?: LiquidGlassVariant.CLEAR,
            numeralsDuoAccentColor = prefs[Keys.NUMERALS_DUO_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.ORANGE,
            metropolitanAccentColor = prefs[Keys.METROPOLITAN_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.GOLD,
            flipAccentColor = prefs[Keys.FLIP_ACCENT]?.let(ClockAccentColor::fromId)
                ?: ClockAccentColor.WHITE,
            use24Hour = prefs[Keys.USE_24_HOUR] ?: true,
            smoothSweep = prefs[Keys.SMOOTH_SWEEP] ?: true,
            useCelsius = prefs[Keys.USE_CELSIUS] ?: defaultUseCelsiusForLocale(),
            useGpsLocation = prefs[Keys.USE_GPS] ?: true,
            hasManualCity = prefs[Keys.HAS_MANUAL_CITY] ?: false,
            selectedCityName = prefs[Keys.CITY_NAME] ?: "",
            selectedCityLat = prefs[Keys.CITY_LAT] ?: Double.NaN,
            selectedCityLon = prefs[Keys.CITY_LON] ?: Double.NaN,
            nightModeMode = prefs[Keys.NIGHT_MODE_MODE]?.let { safeEnum(it, NightModeMode.AUTO_SENSOR) }
                ?: NightModeMode.AUTO_SENSOR,
            nightModeLuxThreshold = prefs[Keys.NIGHT_LUX] ?: 6f,
            nightScheduleStartHour = prefs[Keys.NIGHT_START_HOUR] ?: 22,
            nightScheduleEndHour = prefs[Keys.NIGHT_END_HOUR] ?: 7,
            burnInShiftEnabled = prefs[Keys.BURN_IN_SHIFT] ?: true,
            standbyBrightness = prefs[Keys.BRIGHTNESS] ?: 0.85f,
            showNotifications = prefs[Keys.SHOW_NOTIFS] ?: true,
            tapToPreviewOnly = prefs[Keys.TAP_TO_PREVIEW] ?: true,
            photoUris = decodeStringList(prefs[Keys.PHOTO_URIS]),
            activePhotoTheme = prefs[Keys.PHOTO_THEME]?.let { safeEnum(it, PhotoTheme.FEATURED_NATURE) }
                ?: PhotoTheme.FEATURED_NATURE,
            photoClockPosition = prefs[Keys.PHOTO_CLOCK_POSITION]?.let { safeEnum(it, PhotoClockPosition.TOP_RIGHT) }
                ?: PhotoClockPosition.TOP_RIGHT,
            slideshowIntervalSeconds = prefs[Keys.SLIDESHOW_INTERVAL] ?: 12,
            selectedWorldCityId = validSelectedWorldId,
            worldCities = cities,
            stockSymbols = decodeStringList(prefs[Keys.STOCK_SYMBOLS_JSON]).ifEmpty { StockQuote.defaultSymbols },
            reminders = decodeReminders(prefs[Keys.REMINDERS_JSON])
        )
    }

    val cachedWeatherFlow: Flow<WeatherData?> = context.standByDataStore.data.map { prefs ->
        val city = prefs[Keys.WEATHER_CACHE_CITY]
        if (city.isNullOrBlank()) return@map null
        val temp = prefs[Keys.WEATHER_CACHE_TEMP] ?: return@map null
        WeatherData(
            cityName = city,
            latitude = prefs[Keys.WEATHER_CACHE_LAT] ?: Double.NaN,
            longitude = prefs[Keys.WEATHER_CACHE_LON] ?: Double.NaN,
            tempCelsius = temp,
            highCelsius = prefs[Keys.WEATHER_CACHE_HIGH] ?: temp,
            lowCelsius = prefs[Keys.WEATHER_CACHE_LOW] ?: temp,
            feelsLikeCelsius = prefs[Keys.WEATHER_CACHE_FEELS] ?: temp,
            humidity = prefs[Keys.WEATHER_CACHE_HUMIDITY] ?: 0,
            windSpeedKmh = prefs[Keys.WEATHER_CACHE_WIND] ?: 0.0,
            uvIndex = prefs[Keys.WEATHER_CACHE_UV] ?: 0.0,
            precipProbability = prefs[Keys.WEATHER_CACHE_PRECIP] ?: 0,
            sunriseLabel = prefs[Keys.WEATHER_CACHE_SUNRISE] ?: "",
            sunsetLabel = prefs[Keys.WEATHER_CACHE_SUNSET] ?: "",
            aqiEuropean = prefs[Keys.WEATHER_CACHE_AQI]?.takeIf { it >= 0 },
            condition = prefs[Keys.WEATHER_CACHE_COND]?.let { safeEnum(it, WeatherCondition.SUNNY) }
                ?: WeatherCondition.SUNNY,
            isDay = prefs[Keys.WEATHER_CACHE_IS_DAY] ?: true,
            hourly = decodeHourly(prefs[Keys.WEATHER_CACHE_HOURLY]),
            daily = decodeDaily(prefs[Keys.WEATHER_CACHE_DAILY]),
            lastUpdatedMillis = prefs[Keys.WEATHER_CACHE_TIME] ?: 0L,
            hasLoaded = true,
            isLoading = false
        )
    }

    val cachedStocksFlow: Flow<List<StockQuote>> = context.standByDataStore.data.map { prefs ->
        decodeStocks(prefs[Keys.STOCK_CACHE_JSON])
    }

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

    suspend fun setAnalogLightAppearance(light: Boolean) {
        context.standByDataStore.edit { it[Keys.ANALOG_LIGHT_APPEARANCE] = light }
    }

    suspend fun setLiquidGlassVariant(variant: LiquidGlassVariant) {
        context.standByDataStore.edit { it[Keys.LIQUID_GLASS_VARIANT] = variant.name }
    }

    suspend fun setPhotoClockPosition(pos: PhotoClockPosition) {
        context.standByDataStore.edit { it[Keys.PHOTO_CLOCK_POSITION] = pos.name }
    }

    suspend fun setClockAccent(style: ClockStyle, color: ClockAccentColor) {
        context.standByDataStore.edit { prefs ->
            when (style) {
                ClockStyle.DIGITAL -> prefs[Keys.DIGITAL_ACCENT] = color.id
                ClockStyle.ANALOG -> prefs[Keys.ANALOG_SECOND_COLOR] = color.id
                ClockStyle.WORLD -> prefs[Keys.WORLD_ACCENT] = color.id
                ClockStyle.SOLAR -> prefs[Keys.SOLAR_ACCENT] = color.id
                ClockStyle.FLOAT -> prefs[Keys.FLOAT_ACCENT] = color.id
                ClockStyle.MINIMAL_MONO -> prefs[Keys.MINIMAL_ACCENT] = color.id
                ClockStyle.LIQUID_GLASS -> prefs[Keys.LIQUID_GLASS_ACCENT] = color.id
                ClockStyle.NUMERALS_DUO -> prefs[Keys.NUMERALS_DUO_ACCENT] = color.id
                ClockStyle.METROPOLITAN -> prefs[Keys.METROPOLITAN_ACCENT] = color.id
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
        context.standByDataStore.edit {
            it[Keys.USE_GPS] = useGps
            if (useGps) {
                it[Keys.HAS_MANUAL_CITY] = false
            }
        }
    }

    suspend fun setSelectedCity(name: String, lat: Double, lon: Double) {
        context.standByDataStore.edit {
            it[Keys.USE_GPS] = false
            it[Keys.HAS_MANUAL_CITY] = true
            it[Keys.CITY_NAME] = name
            it[Keys.CITY_LAT] = lat
            it[Keys.CITY_LON] = lon
        }
    }

    suspend fun saveDetectedCity(name: String, lat: Double, lon: Double) {
        context.standByDataStore.edit {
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

    suspend fun saveWorldCities(cities: List<WorldCity>) {
        val arr = JSONArray()
        cities.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("tz", c.timeZoneId)
                put("lat", c.latitude)
                put("lon", c.longitude)
            })
        }
        context.standByDataStore.edit { it[Keys.WORLD_CITIES_JSON] = arr.toString() }
    }

    suspend fun saveStockSymbols(symbols: List<String>) {
        context.standByDataStore.edit { it[Keys.STOCK_SYMBOLS_JSON] = encodeStringList(symbols) }
    }

    suspend fun cacheStocks(quotes: List<StockQuote>) {
        val arr = JSONArray()
        quotes.forEach { q ->
            val sparkArr = JSONArray()
            q.sparkline.forEach { sparkArr.put(it.toDouble()) }
            arr.put(JSONObject().apply {
                put("sym", q.symbol)
                put("name", q.name)
                put("price", q.price)
                put("chg", q.changePercent)
                put("chgVal", q.changePercentValue)
                put("pos", q.isPositive)
                put("cur", q.currency)
                put("ts", q.lastUpdatedMillis)
                put("spark", sparkArr)
            })
        }
        context.standByDataStore.edit { it[Keys.STOCK_CACHE_JSON] = arr.toString() }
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
                put("pop", item.precipProbability)
            })
        }
        val dailyArr = JSONArray()
        data.daily.forEach { item ->
            dailyArr.put(JSONObject().apply {
                put("day", item.dayLabel)
                put("min", item.minCelsius)
                put("max", item.maxCelsius)
                put("cond", item.condition.name)
            })
        }
        context.standByDataStore.edit {
            it[Keys.WEATHER_CACHE_CITY] = data.cityName
            if (!data.latitude.isNaN()) it[Keys.WEATHER_CACHE_LAT] = data.latitude
            if (!data.longitude.isNaN()) it[Keys.WEATHER_CACHE_LON] = data.longitude
            it[Keys.WEATHER_CACHE_TEMP] = data.tempCelsius
            it[Keys.WEATHER_CACHE_HIGH] = data.highCelsius
            it[Keys.WEATHER_CACHE_LOW] = data.lowCelsius
            it[Keys.WEATHER_CACHE_FEELS] = data.feelsLikeCelsius
            it[Keys.WEATHER_CACHE_HUMIDITY] = data.humidity
            it[Keys.WEATHER_CACHE_WIND] = data.windSpeedKmh
            it[Keys.WEATHER_CACHE_UV] = data.uvIndex
            it[Keys.WEATHER_CACHE_PRECIP] = data.precipProbability
            it[Keys.WEATHER_CACHE_SUNRISE] = data.sunriseLabel
            it[Keys.WEATHER_CACHE_SUNSET] = data.sunsetLabel
            it[Keys.WEATHER_CACHE_AQI] = data.aqiEuropean ?: -1
            it[Keys.WEATHER_CACHE_COND] = data.condition.name
            it[Keys.WEATHER_CACHE_IS_DAY] = data.isDay
            it[Keys.WEATHER_CACHE_TIME] = data.lastUpdatedMillis
            it[Keys.WEATHER_CACHE_HOURLY] = hourlyArr.toString()
            it[Keys.WEATHER_CACHE_DAILY] = dailyArr.toString()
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
        if (raw.isNullOrBlank()) return emptyList()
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
        }.getOrDefault(emptyList())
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
        }.getOrDefault(WorldCity.defaults).ifEmpty { WorldCity.defaults }
    }

    private fun decodeStocks(raw: String?): List<StockQuote> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val sp = obj.optJSONArray("spark")
                val spark = if (sp != null) List(sp.length()) { i -> sp.optDouble(i, 0.5).toFloat() } else emptyList()
                StockQuote(
                    symbol = obj.getString("sym"),
                    name = obj.optString("name", obj.getString("sym")),
                    price = obj.getString("price"),
                    changePercent = obj.getString("chg"),
                    changePercentValue = obj.optDouble("chgVal", 0.0),
                    isPositive = obj.optBoolean("pos", true),
                    currency = obj.optString("cur", "USD"),
                    lastUpdatedMillis = obj.optLong("ts", 0L),
                    sparkline = spark
                )
            }
        }.getOrDefault(emptyList())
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
                    isDay = obj.optBoolean("day", true),
                    precipProbability = obj.optInt("pop", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeDaily(raw: String?): List<DailyForecastItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                DailyForecastItem(
                    dayLabel = obj.getString("day"),
                    minCelsius = obj.getDouble("min"),
                    maxCelsius = obj.getDouble("max"),
                    condition = safeEnum(obj.getString("cond"), WeatherCondition.SUNNY)
                )
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
}
