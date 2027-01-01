package com.standby.ios.data.model

import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class StandByPage {
    WIDGETS,
    PHOTOS,
    CLOCKS,
    WEATHER_FACE,
    CALENDAR_FACE
}

enum class WidgetType {
    ANALOG_CLOCK,
    WEATHER_CURRENT,
    DIGITAL_CLOCK,
    WEATHER_HOURLY,
    CALENDAR,
    REMINDERS,
    BATTERY,
    MUSIC,
    TIMER,
    WORLD_CLOCK,
    DATE_TILE,
    STOCKS;

    companion object {
        val defaultLeftStack = listOf(
            ANALOG_CLOCK,
            DIGITAL_CLOCK,
            CALENDAR,
            BATTERY,
            TIMER,
            WORLD_CLOCK
        )
        val defaultRightStack = listOf(
            WEATHER_CURRENT,
            WEATHER_HOURLY,
            REMINDERS,
            MUSIC,
            DATE_TILE,
            STOCKS
        )
    }
}

enum class ClockStyle {
    DIGITAL,
    ANALOG,
    WORLD,
    SOLAR,
    FLOAT,
    MINIMAL_MONO,
    LIQUID_GLASS,
    NUMERALS_DUO,
    METROPOLITAN,
    FLIP
}

enum class AnalogDialStyle {
    CLASSIC_APPLE,
    CALIFORNIA,
    ROMAN_NOIR,
    MINIMAL_TICKS,
    CHRONO_CLEAN,
    ARABIC_INDIC
}

enum class PhotoClockPosition {
    TOP_RIGHT,
    TOP_LEFT,
    CENTER,
    HIDDEN
}

enum class LiquidGlassVariant {
    CLEAR,
    TINTED
}

enum class ClockAccentColor(
    val id: String,
    val primary: Color,
    val secondary: Color,
    val label: String
) {
    WHITE("white", Color(0xFFFFFFFF), Color(0xFFAEAEB2), "White"),
    ORANGE("orange", Color(0xFFFF9F0A), Color(0xFFFFD60A), "Orange"),
    RED("red", Color(0xFFFF453A), Color(0xFFFF6961), "Red"),
    GOLD("gold", Color(0xFFFFD60A), Color(0xFFFF9F0A), "Gold"),
    MINT("mint", Color(0xFF30D158), Color(0xFF63E6E2), "Mint"),
    CYAN("cyan", Color(0xFF64D2FF), Color(0xFF0A84FF), "Cyan"),
    INDIGO("indigo", Color(0xFF5E5CE6), Color(0xFFBF5AF2), "Indigo"),
    PINK("pink", Color(0xFFFF375F), Color(0xFFFF9F0A), "Pink"),
    SOLAR_MULTI("solar", Color(0xFFFF9F0A), Color(0xFFFF375F), "Solar");

    companion object {
        fun fromId(id: String): ClockAccentColor =
            entries.firstOrNull { it.id == id } ?: ORANGE
    }
}

enum class NightModeMode {
    AUTO_SENSOR,
    SCHEDULED,
    ALWAYS_ON,
    OFF
}

enum class PhotoTheme {
    USER_GALLERY,
    FEATURED_NATURE,
    SUNSET_HORIZON,
    NORTHERN_AURORA,
    MIDNIGHT_MINIMAL
}

enum class WeatherCondition {
    SUNNY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM
}

data class HourlyForecastItem(
    val hourLabel: String,
    val tempCelsius: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val precipProbability: Int = 0
)

data class DailyForecastItem(
    val dayLabel: String,
    val minCelsius: Double,
    val maxCelsius: Double,
    val condition: WeatherCondition
)

data class WeatherData(
    val cityName: String = "",
    val latitude: Double = Double.NaN,
    val longitude: Double = Double.NaN,
    val tempCelsius: Double = 0.0,
    val highCelsius: Double = 0.0,
    val lowCelsius: Double = 0.0,
    val feelsLikeCelsius: Double = 0.0,
    val humidity: Int = 0,
    val windSpeedKmh: Double = 0.0,
    val uvIndex: Double = 0.0,
    val precipProbability: Int = 0,
    val sunriseLabel: String = "",
    val sunsetLabel: String = "",
    val aqiEuropean: Int? = null,
    val condition: WeatherCondition = WeatherCondition.SUNNY,
    val isDay: Boolean = true,
    val hourly: List<HourlyForecastItem> = emptyList(),
    val daily: List<DailyForecastItem> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

data class CitySearchResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = ""
)

data class AutoLocation(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
    val timeZoneId: String
)

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val color: Int
)

data class ReminderItem(
    val id: String,
    val text: String,
    val isDone: Boolean = false
)

data class WorldCity(
    val id: String,
    val name: String,
    val timeZoneId: String,
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        val defaults = listOf(
            WorldCity("paris", "Paris", "Europe/Paris", 48.8566, 2.3522),
            WorldCity("london", "London", "Europe/London", 51.5072, -0.1276),
            WorldCity("newyork", "New York", "America/New_York", 40.7128, -74.0060),
            WorldCity("tokyo", "Tokyo", "Asia/Tokyo", 35.6762, 139.6503)
        )
    }
}

data class StockQuote(
    val symbol: String,
    val name: String,
    val price: String,
    val changePercent: String,
    val isPositive: Boolean,
    val sparkline: List<Float>,
    val currency: String = "USD",
    val changePercentValue: Double = 0.0,
    val lastUpdatedMillis: Long = 0L
) {
    companion object {
        val defaultSymbols = listOf("AAPL", "NVDA", "BTC-USD", "EURUSD=X")
    }
}

data class StocksState(
    val quotes: List<StockQuote> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedMillis: Long = 0L
)

data class TimerState(
    val totalSeconds: Int = 15 * 60,
    val remainingSeconds: Int = 15 * 60,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
)

data class MediaPlaybackState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val packageName: String = "",
    val hasAccess: Boolean = true
)

data class StandByNotification(
    val id: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
    val revealed: Boolean = false
)

data class BatteryStatus(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val isWireless: Boolean = false,
    val isFull: Boolean = false,
    val temperatureCelsius: Float = 0f,
    val voltageMv: Int = 0,
    val chargeTimeRemainingMinutes: Int? = null,
    val plugLabel: String = ""
)

data class NextAlarmInfo(
    val triggerMillis: Long,
    val label: String = ""
)

fun defaultUseCelsiusForLocale(countryCode: String = Locale.getDefault().country): Boolean {
    return countryCode.uppercase(Locale.US) !in setOf("US", "BS", "KY", "LR", "PW", "FM", "MH")
}

data class StandBySettings(
    val activePage: StandByPage = StandByPage.WIDGETS,
    val leftStack: List<WidgetType> = WidgetType.defaultLeftStack,
    val rightStack: List<WidgetType> = WidgetType.defaultRightStack,
    val leftIndex: Int = 0,
    val rightIndex: Int = 0,
    val smartRotate: Boolean = true,
    val activeClockStyle: ClockStyle = ClockStyle.DIGITAL,
    val analogDialStyle: AnalogDialStyle = AnalogDialStyle.CLASSIC_APPLE,
    val analogLightAppearance: Boolean = false,
    val analogSecondColor: ClockAccentColor = ClockAccentColor.ORANGE,
    val digitalAccentColor: ClockAccentColor = ClockAccentColor.WHITE,
    val worldAccentColor: ClockAccentColor = ClockAccentColor.CYAN,
    val solarAccentColor: ClockAccentColor = ClockAccentColor.SOLAR_MULTI,
    val floatAccentColor: ClockAccentColor = ClockAccentColor.INDIGO,
    val minimalAccentColor: ClockAccentColor = ClockAccentColor.WHITE,
    val liquidGlassAccentColor: ClockAccentColor = ClockAccentColor.CYAN,
    val liquidGlassVariant: LiquidGlassVariant = LiquidGlassVariant.CLEAR,
    val numeralsDuoAccentColor: ClockAccentColor = ClockAccentColor.ORANGE,
    val metropolitanAccentColor: ClockAccentColor = ClockAccentColor.GOLD,
    val flipAccentColor: ClockAccentColor = ClockAccentColor.WHITE,
    val use24Hour: Boolean = true,
    val smoothSweep: Boolean = true,
    val useCelsius: Boolean = defaultUseCelsiusForLocale(),
    val useGpsLocation: Boolean = true,
    val hasManualCity: Boolean = false,
    val selectedCityName: String = "",
    val selectedCityLat: Double = Double.NaN,
    val selectedCityLon: Double = Double.NaN,
    val nightModeMode: NightModeMode = NightModeMode.AUTO_SENSOR,
    val nightModeManualOverride: Boolean? = null,
    val nightModeLuxThreshold: Float = 6f,
    val nightScheduleStartHour: Int = 22,
    val nightScheduleEndHour: Int = 7,
    val autoLaunchOnCharge: Boolean = false,
    val burnInShiftEnabled: Boolean = true,
    val standbyBrightness: Float = 0.85f,
    val showNotifications: Boolean = true,
    val tapToPreviewOnly: Boolean = true,
    val photoUris: List<String> = emptyList(),
    val activePhotoTheme: PhotoTheme = PhotoTheme.FEATURED_NATURE,
    val photoClockPosition: PhotoClockPosition = PhotoClockPosition.TOP_RIGHT,
    val slideshowIntervalSeconds: Int = 12,
    val selectedWorldCityId: String = "paris",
    val worldCities: List<WorldCity> = WorldCity.defaults,
    val stockSymbols: List<String> = StockQuote.defaultSymbols,
    val reminders: List<ReminderItem> = emptyList()
)
