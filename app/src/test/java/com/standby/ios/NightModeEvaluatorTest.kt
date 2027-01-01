package com.standby.ios

import com.standby.ios.data.model.NightModeMode
import com.standby.ios.data.system.NightModeEvaluator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightModeEvaluatorTest {

    @Test
    fun autoSensor_appliesHysteresisCorrectly() {
        // Below threshold -> activates
        assertTrue(
            NightModeEvaluator.evaluate(
                mode = NightModeMode.AUTO_SENSOR,
                manualOverride = null,
                ambientLux = 3f,
                luxThreshold = 6f,
                currentlyActive = false,
                currentHour = 14,
                scheduleStartHour = 22,
                scheduleEndHour = 7
            )
        )
        // Inside hysteresis band while active (6 * 2.5 + 4 = 19) -> stays active
        assertTrue(
            NightModeEvaluator.evaluate(
                mode = NightModeMode.AUTO_SENSOR,
                manualOverride = null,
                ambientLux = 15f,
                luxThreshold = 6f,
                currentlyActive = true,
                currentHour = 14,
                scheduleStartHour = 22,
                scheduleEndHour = 7
            )
        )
        // Above hysteresis band -> exits
        assertFalse(
            NightModeEvaluator.evaluate(
                mode = NightModeMode.AUTO_SENSOR,
                manualOverride = null,
                ambientLux = 30f,
                luxThreshold = 6f,
                currentlyActive = true,
                currentHour = 14,
                scheduleStartHour = 22,
                scheduleEndHour = 7
            )
        )
    }

    @Test
    fun scheduled_handlesOvernightAndDaytimeWindows() {
        assertTrue(NightModeEvaluator.isHourInWindow(23, 22, 7))
        assertTrue(NightModeEvaluator.isHourInWindow(3, 22, 7))
        assertFalse(NightModeEvaluator.isHourInWindow(12, 22, 7))

        assertTrue(NightModeEvaluator.isHourInWindow(10, 9, 17))
        assertFalse(NightModeEvaluator.isHourInWindow(18, 9, 17))
    }

    @Test
    fun manualOverrideAndFixedModes_workAsExpected() {
        assertTrue(
            NightModeEvaluator.evaluate(
                NightModeMode.OFF, manualOverride = true, ambientLux = 500f,
                luxThreshold = 6f, currentlyActive = false, currentHour = 12,
                scheduleStartHour = 22, scheduleEndHour = 7
            )
        )
        assertTrue(
            NightModeEvaluator.evaluate(
                NightModeMode.ALWAYS_ON, manualOverride = null, ambientLux = 500f,
                luxThreshold = 6f, currentlyActive = false, currentHour = 12,
                scheduleStartHour = 22, scheduleEndHour = 7
            )
        )
        assertFalse(
            NightModeEvaluator.evaluate(
                NightModeMode.OFF, manualOverride = null, ambientLux = 0f,
                luxThreshold = 6f, currentlyActive = true, currentHour = 2,
                scheduleStartHour = 22, scheduleEndHour = 7
            )
        )
    }
}
