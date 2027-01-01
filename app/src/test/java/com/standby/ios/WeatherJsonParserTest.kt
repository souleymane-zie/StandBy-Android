package com.standby.ios

import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.model.defaultUseCelsiusForLocale
import com.standby.ios.data.weather.WeatherJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class WeatherJsonParserTest {

    @Test
    fun parseForecastJson_parsesCurrentHourlyDailyAndAqi() {
        val forecast = """
            {
              "current": {
                "temperature_2m": 28.4,
                "weather_code": 2,
                "is_day": 1,
                "apparent_temperature": 31.2,
                "relative_humidity_2m": 76,
                "wind_speed_10m": 14.5,
                "uv_index": 6.3,
                "precipitation_probability": 20
              },
              "hourly": {
                "time": ["2027-01-01T14:00", "2027-01-01T15:00", "2027-01-01T16:00"],
                "temperature_2m": [28.4, 29.0, 28.0],
                "weather_code": [2, 0, 61],
                "is_day": [1, 1, 1],
                "precipitation_probability": [20, 10, 65]
              },
              "daily": {
                "time": ["2027-01-01", "2027-01-02"],
                "weather_code": [2, 61],
                "temperature_2m_max": [30.1, 29.5],
                "temperature_2m_min": [24.2, 23.8],
                "sunrise": ["2027-01-01T06:22", "2027-01-02T06:22"],
                "sunset": ["2027-01-01T18:10", "2027-01-02T18:10"],
                "uv_index_max": [8.1, 7.5]
              }
            }
        """.trimIndent()
        val aqi = """{"current":{"european_aqi":32}}"""

        val data = WeatherJsonParser.parseForecastJson(
            cityName = "Abidjan",
            latitude = 5.36,
            longitude = -4.01,
            forecastBody = forecast,
            aqiBody = aqi,
            nowMillis = 555L,
            nowHourOverride = 14,
            locale = Locale.FRENCH
        )

        assertTrue(data.hasLoaded)
        assertEquals("Abidjan", data.cityName)
        assertEquals(28.4, data.tempCelsius, 0.01)
        assertEquals(76, data.humidity)
        assertEquals(6.3, data.uvIndex, 0.01)
        assertEquals("06:22", data.sunriseLabel)
        assertEquals("18:10", data.sunsetLabel)
        assertEquals(32, data.aqiEuropean)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, data.condition)
        assertEquals(3, data.hourly.size)
        assertEquals(2, data.daily.size)
        assertEquals("Auj.", data.daily[0].dayLabel)
    }

    @Test
    fun parseGeoJs_parsesAutoLocation() {
        val loc = WeatherJsonParser.parseGeoJs(
            """{"city":"Abidjan","country_code":"CI","latitude":"5.3600","longitude":"-4.0083","timezone":"Africa/Abidjan"}"""
        )
        assertNotNull(loc)
        assertEquals("Abidjan", loc!!.cityName)
        assertEquals("CI", loc.countryCode)
        assertEquals(5.36, loc.latitude, 0.001)
    }

    @Test
    fun defaultUnit_respectsLocaleCountry() {
        assertTrue(defaultUseCelsiusForLocale("CI"))
        assertTrue(defaultUseCelsiusForLocale("FR"))
        assertFalse(defaultUseCelsiusForLocale("US"))
    }
}
