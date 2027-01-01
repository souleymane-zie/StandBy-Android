package com.standby.ios.data.system

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.standby.ios.data.model.BatteryStatus
import com.standby.ios.data.model.CalendarEventItem
import com.standby.ios.data.model.NightModeMode
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import java.time.ZoneOffset
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

object ClockGeometry {
    data class HandAngles(
        val hourDegrees: Float,
        val minuteDegrees: Float,
        val secondDegrees: Float
    )

    fun computeAngles(
        hour24: Int,
        minute: Int,
        second: Int,
        millis: Int,
        smoothSweep: Boolean
    ): HandAngles {
        val fractionalSecond = if (smoothSweep) second + (millis / 1000f) else second.toFloat()
        val fractionalMinute = minute + (fractionalSecond / 60f)
        val fractionalHour = (hour24 % 12) + (fractionalMinute / 60f)

        return HandAngles(
            hourDegrees = (fractionalHour * 30f) % 360f,
            minuteDegrees = (fractionalMinute * 6f) % 360f,
            secondDegrees = (fractionalSecond * 6f) % 360f
        )
    }

    fun computeAnglesFromMillis(epochMillis: Long, timeZone: TimeZone, smoothSweep: Boolean): HandAngles {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        return computeAngles(
            hour24 = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND),
            millis = cal.get(Calendar.MILLISECOND),
            smoothSweep = smoothSweep
        )
    }
}

object SolarCalculator {
    data class SubsolarPoint(
        val latitudeDegrees: Double,
        val longitudeDegrees: Double
    )

    fun computeSubsolarPoint(epochMillis: Long): SubsolarPoint {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC)
        val dayOfYear = zdt.dayOfYear
        val utcHours = zdt.hour + zdt.minute / 60.0 + zdt.second / 3600.0

        // Approximate solar declination in degrees (-23.44° to +23.44°)
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1 + (utcHours - 12.0) / 24.0)
        val declinationRad = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)
        val declinationDeg = Math.toDegrees(declinationRad)

        // Subsolar longitude: sun is at 0° at 12:00 UTC, moving west 15°/hour
        var lon = (12.0 - utcHours) * 15.0
        while (lon > 180.0) lon -= 360.0
        while (lon < -180.0) lon += 360.0

        return SubsolarPoint(
            latitudeDegrees = declinationDeg.coerceIn(-23.44, 23.44),
            longitudeDegrees = lon
        )
    }

    /**
     * Returns true if the given lat/lon is in daylight for the given subsolar point.
     */
    fun isDaylight(latDeg: Double, lonDeg: Double, sun: SubsolarPoint): Boolean {
        val lat1 = Math.toRadians(latDeg)
        val lat2 = Math.toRadians(sun.latitudeDegrees)
        val dLon = Math.toRadians(lonDeg - sun.longitudeDegrees)
        val cosZenith = sin(lat1) * sin(lat2) + cos(lat1) * cos(lat2) * cos(dLon)
        return cosZenith > -0.02
    }

    /**
     * Returns solar elevation in range [-1f, 1f] for smooth twilight terminator shading.
     */
    fun solarElevationFactor(latDeg: Double, lonDeg: Double, sun: SubsolarPoint): Float {
        val lat1 = Math.toRadians(latDeg)
        val lat2 = Math.toRadians(sun.latitudeDegrees)
        val dLon = Math.toRadians(lonDeg - sun.longitudeDegrees)
        val sinAlt = sin(lat1) * sin(lat2) + cos(lat1) * cos(lat2) * cos(dLon)
        val altDeg = Math.toDegrees(asin(sinAlt.coerceIn(-1.0, 1.0)))
        // Smooth transition across twilight zone [-12°, +6°]
        return ((altDeg + 12.0) / 18.0).coerceIn(0.0, 1.0).toFloat()
    }
}

object NightModeEvaluator {
    fun evaluate(
        mode: NightModeMode,
        manualOverride: Boolean?,
        ambientLux: Float?,
        luxThreshold: Float,
        currentlyActive: Boolean,
        currentHour: Int,
        scheduleStartHour: Int,
        scheduleEndHour: Int
    ): Boolean {
        if (manualOverride != null) return manualOverride
        return when (mode) {
            NightModeMode.ALWAYS_ON -> true
            NightModeMode.OFF -> false
            NightModeMode.AUTO_SENSOR -> {
                if (ambientLux == null) {
                    currentlyActive
                } else if (currentlyActive) {
                    // Hysteresis exit threshold avoids rapid toggling near threshold
                    ambientLux <= (luxThreshold * 2.5f + 4f)
                } else {
                    ambientLux < luxThreshold
                }
            }
            NightModeMode.SCHEDULED -> {
                isHourInWindow(currentHour, scheduleStartHour, scheduleEndHour)
            }
        }
    }

    fun isHourInWindow(hour: Int, startHour: Int, endHour: Int): Boolean {
        val h = ((hour % 24) + 24) % 24
        val start = ((startHour % 24) + 24) % 24
        val end = ((endHour % 24) + 24) % 24
        return if (start == end) {
            true
        } else if (start < end) {
            h in start until end
        } else {
            h >= start || h < end
        }
    }
}

class BatteryMonitor(private val context: Context) {
    val batteryFlow: Flow<BatteryStatus> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent?.let { trySend(parseIntent(it)) }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = context.registerReceiver(receiver, filter)
        sticky?.let { trySend(parseIntent(it)) }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val powerConnectedFlow: Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_POWER_CONNECTED) {
                    trySend(Unit)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
        context.registerReceiver(receiver, filter)
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun parseIntent(intent: Intent): BatteryStatus {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else 80
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val isWireless = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 285)
        val plugLabel = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            else -> ""
        }
        return BatteryStatus(
            level = pct,
            isCharging = isCharging,
            isWireless = isWireless,
            isFull = isFull,
            temperatureCelsius = tempTenths / 10f,
            plugLabel = plugLabel
        )
    }
}

class AmbientLightMonitor(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    val luxFlow: Flow<Float?> = callbackFlow {
        val sensor = lightSensor
        if (sensorManager == null || sensor == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val lux = event?.values?.firstOrNull()
                if (lux != null) trySend(lux)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}

class CalendarProviderReader(private val context: Context) {
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    fun readUpcomingEvents(limit: Int = 4): List<CalendarEventItem> {
        if (!hasPermission()) return emptyList()
        val now = System.currentTimeMillis()
        val end = now + 48L * 60L * 60L * 1000L
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR
        )
        val result = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && result.size < limit) {
                    result.add(
                        CalendarEventItem(
                            id = cursor.getLong(0),
                            title = cursor.getString(1) ?: "",
                            startMillis = cursor.getLong(2),
                            endMillis = cursor.getLong(3),
                            isAllDay = cursor.getInt(4) == 1,
                            color = cursor.getInt(5)
                        )
                    )
                }
            }
        }
        return result
    }
}
