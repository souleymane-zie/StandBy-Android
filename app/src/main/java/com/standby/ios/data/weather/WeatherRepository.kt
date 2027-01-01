package com.standby.ios.data.weather

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.standby.ios.R
import com.standby.ios.data.model.CitySearchResult
import com.standby.ios.data.model.HourlyForecastItem
import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.util.Locale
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

class WeatherRepository(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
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

    suspend fun fetchWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            val urlString = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,weather_code,is_day,apparent_temperature,relative_humidity_2m,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=1"

            val body = httpGet(urlString)
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val hourlyObj = json.getJSONObject("hourly")

            val temp = current.getDouble("temperature_2m")
            val wmo = current.getInt("weather_code")
            val isDay = current.optInt("is_day", 1) == 1
            val feels = current.optDouble("apparent_temperature", temp)
            val humidity = current.optInt("relative_humidity_2m", 50)
            val wind = current.optDouble("wind_speed_10m", 0.0)

            val high = daily.getJSONArray("temperature_2m_max").optDouble(0, temp)
            val low = daily.getJSONArray("temperature_2m_min").optDouble(0, temp)

            val times = hourlyObj.getJSONArray("time")
            val temps = hourlyObj.getJSONArray("temperature_2m")
            val codes = hourlyObj.getJSONArray("weather_code")
            val days = hourlyObj.getJSONArray("is_day")

            val nowHour = LocalDateTime.now().hour
            val hourlyList = mutableListOf<HourlyForecastItem>()
            for (i in 0 until times.length()) {
                val timeStr = times.getString(i)
                val hour = timeStr.substringAfter("T").substringBefore(":").toIntOrNull() ?: continue
                if (hour >= nowHour && hourlyList.size < 6) {
                    val hIsDay = days.optInt(i, 1) == 1
                    hourlyList.add(
                        HourlyForecastItem(
                            hourLabel = String.format(Locale.US, "%02d:00", hour),
                            tempCelsius = temps.optDouble(i, temp),
                            condition = WeatherMapper.mapWmoCode(codes.optInt(i, wmo), hIsDay),
                            isDay = hIsDay
                        )
                    )
                }
            }

            WeatherData(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude,
                tempCelsius = temp,
                highCelsius = high,
                lowCelsius = low,
                feelsLikeCelsius = feels,
                humidity = humidity,
                windSpeedKmh = wind,
                condition = WeatherMapper.mapWmoCode(wmo, isDay),
                isDay = isDay,
                hourly = hourlyList,
                lastUpdatedMillis = System.currentTimeMillis(),
                isLoading = false,
                errorMessage = null
            )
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
                        longitude = obj.getDouble("longitude")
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
