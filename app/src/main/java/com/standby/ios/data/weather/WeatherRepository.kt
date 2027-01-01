package com.standby.ios.data.weather

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.standby.ios.R
import com.standby.ios.data.model.AutoLocation
import com.standby.ios.data.model.CitySearchResult
import com.standby.ios.data.model.DailyForecastItem
import com.standby.ios.data.model.HourlyForecastItem
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

object WeatherMapper {
    fun mapWmoCode(code: Int, isDay: Boolean): WeatherCondition = when (code) {
        0, 1 -> if (isDay) WeatherCondition.SUNNY else WeatherCondition.CLEAR_NIGHT
        2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> if (isDay) WeatherCondition.SUNNY else WeatherCondition.CLEAR_NIGHT
    }

    fun formatTemperature(tempCelsius: Double, useCelsius: Boolean): Int {
        return if (useCelsius) {
            tempCelsius.roundToInt()
        } else {
            celsiusToFahrenheit(tempCelsius).roundToInt()
        }
    }

    fun celsiusToFahrenheit(c: Double): Double = (c * 9.0 / 5.0) + 32.0

    fun fahrenheitToCelsius(f: Double): Double = (f - 32.0) * 5.0 / 9.0

    fun conditionStringRes(condition: WeatherCondition): Int = when (condition) {
        WeatherCondition.SUNNY -> R.string.weather_sunny
        WeatherCondition.CLEAR_NIGHT -> R.string.weather_clear_night
        WeatherCondition.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
        WeatherCondition.CLOUDY -> R.string.weather_cloudy
        WeatherCondition.FOG -> R.string.weather_fog
        WeatherCondition.DRIZZLE -> R.string.weather_drizzle
        WeatherCondition.RAIN -> R.string.weather_rain
        WeatherCondition.SNOW -> R.string.weather_snow
        WeatherCondition.THUNDERSTORM -> R.string.weather_thunderstorm
    }
}

object WeatherJsonParser {
    fun parseForecastJson(
        cityName: String,
        latitude: Double,
        longitude: Double,
        forecastBody: String,
        aqiBody: String?,
        nowMillis: Long,
        nowHourOverride: Int? = null,
        locale: Locale = Locale.getDefault()
    ): WeatherData {
        val json = JSONObject(forecastBody)
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val hourlyObj = json.getJSONObject("hourly")

        val temp = current.getDouble("temperature_2m")
        val wmo = current.getInt("weather_code")
        val isDay = current.optInt("is_day", 1) == 1
        val feels = current.optDouble("apparent_temperature", temp)
        val humidity = current.optInt("relative_humidity_2m", 0)
        val wind = current.optDouble("wind_speed_10m", 0.0)
        val uv = current.optDouble("uv_index", 0.0)
        val precipNow = current.optInt("precipitation_probability", 0)

        val dTimes = daily.optJSONArray("time")
        val dMax = daily.optJSONArray("temperature_2m_max")
        val dMin = daily.optJSONArray("temperature_2m_min")
        val dCodes = daily.optJSONArray("weather_code")
        val dSunrise = daily.optJSONArray("sunrise")
        val dSunset = daily.optJSONArray("sunset")
        val dUvMax = daily.optJSONArray("uv_index_max")

        val high = dMax?.optDouble(0, temp) ?: temp
        val low = dMin?.optDouble(0, temp) ?: temp
        val effectiveUv = if (uv > 0.0) uv else (dUvMax?.optDouble(0, 0.0) ?: 0.0)
        val sunriseLabel = dSunrise?.optString(0, "")?.substringAfter("T", "")?.take(5).orEmpty()
        val sunsetLabel = dSunset?.optString(0, "")?.substringAfter("T", "")?.take(5).orEmpty()

        val dailyList = mutableListOf<DailyForecastItem>()
        if (dTimes != null && dMax != null && dMin != null && dCodes != null) {
            for (i in 0 until minOf(dTimes.length(), 5)) {
                val dateStr = dTimes.optString(i, "")
                val dayLabel = if (i == 0) {
                    if (locale.language == "fr") "Auj." else "Today"
                } else {
                    runCatching {
                        LocalDate.parse(dateStr).dayOfWeek
                            .getDisplayName(TextStyle.SHORT, locale)
                            .replaceFirstChar { it.titlecase(locale) }
                    }.getOrDefault(dateStr.takeLast(2))
                }
                dailyList.add(
                    DailyForecastItem(
                        dayLabel = dayLabel,
                        minCelsius = dMin.optDouble(i, low),
                        maxCelsius = dMax.optDouble(i, high),
                        condition = WeatherMapper.mapWmoCode(dCodes.optInt(i, wmo), true)
                    )
                )
            }
        }

        val times = hourlyObj.getJSONArray("time")
        val temps = hourlyObj.getJSONArray("temperature_2m")
        val codes = hourlyObj.getJSONArray("weather_code")
        val days = hourlyObj.getJSONArray("is_day")
        val pops = hourlyObj.optJSONArray("precipitation_probability")

        val nowHour = nowHourOverride ?: LocalDateTime.now().hour
        val hourlyList = mutableListOf<HourlyForecastItem>()
        val todayPrefix = if (dTimes != null && dTimes.length() > 0) dTimes.optString(0, "") else ""
        for (i in 0 until times.length()) {
            val timeStr = times.getString(i)
            val datePart = timeStr.substringBefore("T")
            val hour = timeStr.substringAfter("T").substringBefore(":").toIntOrNull() ?: continue
            val isFutureOrNow = (todayPrefix.isNotEmpty() && datePart > todayPrefix) || hour >= nowHour
            if (isFutureOrNow && hourlyList.size < 8) {
                val hIsDay = days.optInt(i, 1) == 1
                hourlyList.add(
                    HourlyForecastItem(
                        hourLabel = String.format(Locale.US, "%02d:00", hour),
                        tempCelsius = temps.optDouble(i, temp),
                        condition = WeatherMapper.mapWmoCode(codes.optInt(i, wmo), hIsDay),
                        isDay = hIsDay,
                        precipProbability = pops?.optInt(i, 0) ?: 0
                    )
                )
            }
        }

        val aqi = aqiBody?.let { body ->
            runCatching {
                val aqiJson = JSONObject(body)
                val cur = aqiJson.optJSONObject("current")
                if (cur != null && cur.has("european_aqi") && !cur.isNull("european_aqi")) {
                    cur.getInt("european_aqi")
                } else null
            }.getOrNull()
        }

        return WeatherData(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            tempCelsius = temp,
            highCelsius = high,
            lowCelsius = low,
            feelsLikeCelsius = feels,
            humidity = humidity,
            windSpeedKmh = wind,
            uvIndex = effectiveUv,
            precipProbability = precipNow,
            sunriseLabel = sunriseLabel,
            sunsetLabel = sunsetLabel,
            aqiEuropean = aqi,
            condition = WeatherMapper.mapWmoCode(wmo, isDay),
            isDay = isDay,
            hourly = hourlyList,
            daily = dailyList,
            lastUpdatedMillis = nowMillis,
            hasLoaded = true,
            isLoading = false,
            errorMessage = null
        )
    }

    fun parseGeoJs(body: String): AutoLocation? = runCatching {
        val obj = JSONObject(body)
        val lat = obj.optString("latitude").toDoubleOrNull() ?: obj.optDouble("latitude")
        val lon = obj.optString("longitude").toDoubleOrNull() ?: obj.optDouble("longitude")
        if (lat.isNaN() || lon.isNaN()) return@runCatching null
        val city = obj.optString("city").ifBlank { obj.optString("region").ifBlank { obj.optString("country") } }
        if (city.isBlank()) return@runCatching null
        AutoLocation(
            cityName = city,
            latitude = lat,
            longitude = lon,
            countryCode = obj.optString("country_code", ""),
            timeZoneId = obj.optString("timezone", "")
        )
    }.getOrNull()

    fun parseIpWhoIs(body: String): AutoLocation? = runCatching {
        val obj = JSONObject(body)
        if (!obj.optBoolean("success", true)) return@runCatching null
        val lat = obj.optDouble("latitude")
        val lon = obj.optDouble("longitude")
        if (lat.isNaN() || lon.isNaN()) return@runCatching null
        val city = obj.optString("city").ifBlank { obj.optString("region").ifBlank { obj.optString("country") } }
        if (city.isBlank()) return@runCatching null
        val tzObj = obj.optJSONObject("timezone")
        AutoLocation(
            cityName = city,
            latitude = lat,
            longitude = lon,
            countryCode = obj.optString("country_code", ""),
            timeZoneId = tzObj?.optString("id", "") ?: ""
        )
    }.getOrNull()
}

class WeatherRepository(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fresh = withTimeoutOrNull(4000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(
                            LocationManager.NETWORK_PROVIDER,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh.latitude to fresh.longitude
        }
        return getLastKnownCoordinates()
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    suspend fun resolveCityName(lat: Double, lon: Double, fallback: String): String =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(lat, lon, 1)
                list?.firstOrNull()?.let { addr ->
                    addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: fallback
                } ?: fallback
            }.getOrDefault(fallback)
        }

    suspend fun resolveAutoLocationByIp(): Result<AutoLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val geoJs = runCatching { httpGet("https://get.geojs.io/v1/ip/geo.json") }.getOrNull()
            val parsedGeoJs = geoJs?.let { WeatherJsonParser.parseGeoJs(it) }
            if (parsedGeoJs != null) return@runCatching parsedGeoJs

            val ipWho = httpGet("https://ipwho.is/")
            WeatherJsonParser.parseIpWhoIs(ipWho) ?: error("Unable to resolve IP location")
        }
    }

    suspend fun fetchWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$latitude&longitude=$longitude" +
                    "&current=temperature_2m,weather_code,is_day,apparent_temperature,relative_humidity_2m,wind_speed_10m,uv_index,precipitation_probability" +
                    "&hourly=temperature_2m,weather_code,is_day,precipitation_probability" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
                    "&timezone=auto&forecast_days=5"

                val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality" +
                    "?latitude=$latitude&longitude=$longitude&current=european_aqi"

                val forecastDeferred = async { httpGet(forecastUrl) }
                val aqiDeferred = async { runCatching { httpGet(aqiUrl) }.getOrNull() }

                val forecastBody = forecastDeferred.await()
                val aqiBody = aqiDeferred.await()

                WeatherJsonParser.parseForecastJson(
                    cityName = cityName,
                    latitude = latitude,
                    longitude = longitude,
                    forecastBody = forecastBody,
                    aqiBody = aqiBody,
                    nowMillis = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (query.trim().length < 2) return@runCatching emptyList()
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val lang = if (Build.VERSION.SDK_INT >= 24) {
                    context.resources.configuration.locales[0].language
                } else {
                    Locale.getDefault().language
                }
                val urlString =
                    "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=$lang"
                val json = JSONObject(httpGet(urlString))
                val results = json.optJSONArray("results") ?: return@runCatching emptyList()
                List(results.length()) { idx ->
                    val obj = results.getJSONObject(idx)
                    CitySearchResult(
                        name = obj.getString("name"),
                        region = obj.optString("admin1", ""),
                        country = obj.optString("country", ""),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        timeZoneId = obj.optString("timezone", "")
                    )
                }
            }
        }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "StandBy-Android/1.1")
        }
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            stream.bufferedReader().use { it.readText() }.also {
                if (conn.responseCode !in 200..299) {
                    error("HTTP ${conn.responseCode}")
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
