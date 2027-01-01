package com.standby.ios

import com.standby.ios.data.model.WeatherCondition
import com.standby.ios.data.weather.WeatherMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherMapperTest {

    @Test
    fun wmoClearSky_respectsDayAndNight() {
        assertEquals(WeatherCondition.SUNNY, WeatherMapper.mapWmoCode(0, isDay = true))
        assertEquals(WeatherCondition.CLEAR_NIGHT, WeatherMapper.mapWmoCode(0, isDay = false))
    }

    @Test
    fun wmoWeatherCodes_mapExpectedConditions() {
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherMapper.mapWmoCode(2, true))
        assertEquals(WeatherCondition.CLOUDY, WeatherMapper.mapWmoCode(3, true))
        assertEquals(WeatherCondition.FOG, WeatherMapper.mapWmoCode(45, true))
        assertEquals(WeatherCondition.DRIZZLE, WeatherMapper.mapWmoCode(53, true))
        assertEquals(WeatherCondition.RAIN, WeatherMapper.mapWmoCode(63, true))
        assertEquals(WeatherCondition.SNOW, WeatherMapper.mapWmoCode(73, true))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherMapper.mapWmoCode(95, true))
    }

    @Test
    fun temperatureConversions_matchSanDiego67F() {
        assertEquals(67, WeatherMapper.formatTemperature(19.4, useCelsius = false))
        assertEquals(19, WeatherMapper.formatTemperature(19.4, useCelsius = true))
        assertEquals(32.0, WeatherMapper.celsiusToFahrenheit(0.0), 0.001)
        assertEquals(100.0, WeatherMapper.fahrenheitToCelsius(212.0), 0.001)
    }
}
