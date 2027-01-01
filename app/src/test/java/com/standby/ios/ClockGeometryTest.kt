package com.standby.ios

import com.standby.ios.data.system.ClockGeometry
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockGeometryTest {

    @Test
    fun noon_allHandsAtZero() {
        val angles = ClockGeometry.computeAngles(
            hour24 = 12, minute = 0, second = 0, millis = 0, smoothSweep = true
        )
        assertEquals(0f, angles.hourDegrees, 0.01f)
        assertEquals(0f, angles.minuteDegrees, 0.01f)
        assertEquals(0f, angles.secondDegrees, 0.01f)
    }

    @Test
    fun quarterPastThree_accurateAngles() {
        val angles = ClockGeometry.computeAngles(
            hour24 = 15, minute = 15, second = 0, millis = 0, smoothSweep = false
        )
        assertEquals(97.5f, angles.hourDegrees, 0.01f)
        assertEquals(90f, angles.minuteDegrees, 0.01f)
        assertEquals(0f, angles.secondDegrees, 0.01f)
    }

    @Test
    fun referencePhotoTime_105725_smoothVsTick() {
        val tick = ClockGeometry.computeAngles(
            hour24 = 10, minute = 57, second = 25, millis = 500, smoothSweep = false
        )
        val smooth = ClockGeometry.computeAngles(
            hour24 = 10, minute = 57, second = 25, millis = 500, smoothSweep = true
        )
        assertEquals(150f, tick.secondDegrees, 0.01f)
        assertEquals(153f, smooth.secondDegrees, 0.01f)
        assertEquals(344.5f, tick.minuteDegrees, 0.1f)
        assertEquals(328.7f, tick.hourDegrees, 0.15f)
    }
}
