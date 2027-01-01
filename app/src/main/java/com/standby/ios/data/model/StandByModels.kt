package com.standby.ios.data.model

import androidx.compose.ui.graphics.Color

enum class StandByPage {
    WIDGETS,
    PHOTOS,
    CLOCKS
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
    FLIP
}

enum class AnalogDialStyle {
    CLASSIC_APPLE,
    MINIMAL_TICKS,
    ROMAN_NOIR,
    CHRONO_CLEAN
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
    val isDay: Boolean
)

data class WeatherData(
    val cityName: String = "San Diego",
    val latitude: Double = 32.7157,
    val longitude: Double = -117.1611,
    val tempCelsius: Double = 19.4, // ~67°F matching reference visual
    val highCelsius: Double = 22.2, // ~72°F
    val lowCelsius: Double = 12.8,  // ~55°F
    val feelsLikeCelsius: Double = 19.4,
    val humidity: Int = 48,
    val windSpeedKmh: Double = 11.0,
    val condition: WeatherCondition = WeatherCondition.SUNNY,
    val isDay: Boolean = true,
    val hourly: List<HourlyForecastItem> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class CitySearchResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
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
) {
    companion object {
        val defaults = listOf(
            ReminderItem("1", "Charge phone in landscape"),
            ReminderItem("2", "Review morning agenda"),
            ReminderItem("3", "Set sleep alarm")
        )
    }
}

data class WorldCity(
    val id: String,
    val name: String,
    val timeZoneId: String,
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        val defaults = listOf(
            WorldCity("abidjan", "Abidjan", "Africa/Abidjan", 5.3600, -4.0083),
            WorldCity("paris", "Paris", "Europe/Paris", 48.8566, 2.3522),
            WorldCity("newyork", "New York", "America/New_York", 40.7128, -74.0060),
            WorldCity("tokyo", "Tokyo", "Asia/Tokyo", 35.6762, 139.6503),
            WorldCity("sandiego", "San Diego", "America/Los_Angeles", 32.7157, -117.1611)
        )
    }
}

data class StockQuote(
    val symbol: String,
    val name: String,
    val price: String,
    val changePercent: String,
    val isPositive: Boolean,
    val sparkline: List<Float>
) {
    companion object {
        val defaults = listOf(
            StockQuote("AAPL", "Apple", "242.80", "+1.42%", true, listOf(0.2f, 0.35f, 0.3f, 0.55f, 0.5f, 0.72f, 0.9f)),
            StockQuote("GOOGL", "Alphabet", "196.45", "+0.88%", true, listOf(0.3f, 0.42f, 0.38f, 0.6f, 0.58f, 0.65f, 0.82f)),
            StockQuote("TSLA", "Tesla", "388.12", "-0.64%", false, listOf(0.8f, 0.72f, 0.78f, 0.55f, 0.62f, 0.45f, 0.4f))
        )
    }
}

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
    val hasAccess: Boolean = false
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
    val level: Int = 82,
    val isCharging: Boolean = false,
    val isWireless: Boolean = false,
    val isFull: Boolean = false,
    val temperatureCelsius: Float = 28.5f,
    val plugLabel: String = "AC"
)

data class StandBySettings(
    val activePage: StandByPage = StandByPage.WIDGETS,
    val leftStack: List<WidgetType> = WidgetType.defaultLeftStack,
    val rightStack: List<WidgetType> = WidgetType.defaultRightStack,
    val leftIndex: Int = 0,
    val rightIndex: Int = 0,
    val smartRotate: Boolean = true,
    val activeClockStyle: ClockStyle = ClockStyle.DIGITAL,
    val analogDialStyle: AnalogDialStyle = AnalogDialStyle.CLASSIC_APPLE,
    val analogSecondColor: ClockAccentColor = ClockAccentColor.ORANGE,
    val digitalAccentColor: ClockAccentColor = ClockAccentColor.WHITE,
    val worldAccentColor: ClockAccentColor = ClockAccentColor.CYAN,
    val solarAccentColor: ClockAccentColor = ClockAccentColor.SOLAR_MULTI,
    val floatAccentColor: ClockAccentColor = ClockAccentColor.INDIGO,
    val flipAccentColor: ClockAccentColor = ClockAccentColor.WHITE,
    val use24Hour: Boolean = false,
    val smoothSweep: Boolean = true,
    val useCelsius: Boolean = false, // Defaults to °F for initial San Diego 67° photo match; user can toggle °C in Settings
    val useGpsLocation: Boolean = true,
    val selectedCityName: String = "San Diego",
    val selectedCityLat: Double = 32.7157,
    val selectedCityLon: Double = -117.1611,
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
    val slideshowIntervalSeconds: Int = 12,
    val selectedWorldCityId: String = "abidjan",
    val worldCities: List<WorldCity> = WorldCity.defaults,
    val reminders: List<ReminderItem> = ReminderItem.defaults
)
