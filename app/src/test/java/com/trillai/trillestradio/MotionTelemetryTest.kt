package com.trillai.trillestradio

import com.trillai.trillestradio.data.model.LocationFix
import com.trillai.trillestradio.data.model.MotionTelemetryReducer
import com.trillai.trillestradio.data.model.formatSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTelemetryTest {
    @Test
    fun `reported speed is smoothed and units are converted`() {
        val reducer = MotionTelemetryReducer()
        val first = reducer.update(LocationFix(35.0, -84.0, speedMps = 10f, bearingDegrees = -10f, timestampEpochMs = 1_000L))
        assertTrue(first.hasSpeed)
        assertEquals(10f, first.speedMps, 0.001f)
        assertEquals(350f, first.headingDegrees, 0.001f)
        val second = reducer.update(LocationFix(35.0, -84.0, speedMps = 12f, timestampEpochMs = 2_000L))
        assertTrue(second.speedMps in 10f..12f)
        assertEquals("22", formatSpeed(10f, kilometersPerHour = false))
        assertEquals("36", formatSpeed(10f, kilometersPerHour = true))
    }

    @Test
    fun `heading is derived only when the device does not report it`() {
        val reducer = MotionTelemetryReducer()
        reducer.update(LocationFix(35.0, -84.0, timestampEpochMs = 1_000L))
        val moving = reducer.update(LocationFix(35.0, -83.999, timestampEpochMs = 2_000L))
        assertTrue(moving.hasHeading)
        assertEquals(90f, moving.headingDegrees, 1f)
        assertFalse(reducer.update(LocationFix(35.0, -83.999, timestampEpochMs = 3_000L)).hasHeading)
    }

    @Test
    fun `non finite location values are ignored`() {
        val reducer = MotionTelemetryReducer()
        val reading = reducer.update(
            LocationFix(35.0, -84.0, speedMps = Float.NaN, bearingDegrees = Float.NaN),
        )
        assertFalse(reading.hasSpeed)
        assertFalse(reading.hasHeading)
    }

    @Test
    fun `stationary fix produces a real zero rather than a stale speed`() {
        val reducer = MotionTelemetryReducer()
        reducer.update(LocationFix(35.0, -84.0, speedMps = 8f, timestampEpochMs = 1_000L))
        val stopped = reducer.update(LocationFix(35.0, -84.0, timestampEpochMs = 2_000L))
        assertTrue(stopped.hasSpeed)
        assertEquals(0f, stopped.speedMps, 0.001f)
        assertTrue(stopped.isStationary)
    }
}
