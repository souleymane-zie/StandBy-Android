package com.standby.ios

import com.standby.ios.data.system.SolarCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SolarCalculatorTest {

    @Test
    fun solarNoonUtc_sunNearPrimeMeridian() {
        val noonEquinox = Instant.parse("2026-03-21T12:00:00Z").toEpochMilli()
        val sun = SolarCalculator.computeSubsolarPoint(noonEquinox)
        assertEquals(0.0, sun.longitudeDegrees, 1.0)
        assertTrue(sun.latitudeDegrees in -2.0..2.0)
        assertTrue(SolarCalculator.isDaylight(0.0, 0.0, sun))
        assertFalse(SolarCalculator.isDaylight(0.0, 180.0, sun))
    }

    @Test
    fun solarBounds_remainValidAcrossHours() {
        val samples = listOf(
            "2026-06-21T00:00:00Z",
            "2026-06-21T06:00:00Z",
            "2026-12-21T18:00:00Z"
        )
        samples.forEach { iso ->
            val sun = SolarCalculator.computeSubsolarPoint(Instant.parse(iso).toEpochMilli())
            assertTrue(sun.latitudeDegrees in -23.45..23.45)
            assertTrue(sun.longitudeDegrees in -180.0..180.0)
        }
    }

    @Test
    fun midnightUtc_sunOppositePrimeMeridian() {
        val midnight = Instant.parse("2026-09-22T00:00:00Z").toEpochMilli()
        val sun = SolarCalculator.computeSubsolarPoint(midnight)
        assertTrue(sun.longitudeDegrees > 175.0 || sun.longitudeDegrees < -175.0)
        assertFalse(SolarCalculator.isDaylight(5.36, -4.0, sun))
    }
}
