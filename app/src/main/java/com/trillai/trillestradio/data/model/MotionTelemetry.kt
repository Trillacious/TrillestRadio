package com.trillai.trillestradio.data.model

import com.trillai.trillestradio.ui.motion.bearingBetween
import com.trillai.trillestradio.ui.motion.distanceMeters
import com.trillai.trillestradio.ui.motion.normalizeBearing
import java.util.Locale

data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float? = null,
    val bearingDegrees: Float? = null,
    val accuracyMeters: Float? = null,
    val timestampEpochMs: Long = System.currentTimeMillis(),
)

data class MotionTelemetry(
    val speedMps: Float = 0f,
    val headingDegrees: Float = 0f,
    val hasSpeed: Boolean = false,
    val hasHeading: Boolean = false,
    val accuracyMeters: Float? = null,
    val latitude: Double = 35.1595,
    val longitude: Double = -84.8765,
    val updatedAtEpochMs: Long = 0L,
) {
    val isStationary: Boolean get() = !hasSpeed || speedMps < 0.25f
}

/** Reduces raw Android/browser location fixes into stable values for the speedometer and map arrow. */
class MotionTelemetryReducer {
    private var previousFix: LocationFix? = null
    private var smoothedSpeed = 0f
    private var hasSpeedEstimate = false

    fun update(fix: LocationFix): MotionTelemetry {
        val previous = previousFix
        val elapsedSeconds = if (previous != null) {
            ((fix.timestampEpochMs - previous.timestampEpochMs) / 1000.0).coerceIn(0.1, 10.0)
        } else {
            null
        }
        val distance = previous?.let {
            distanceMeters(it.latitude, it.longitude, fix.latitude, fix.longitude)
        } ?: 0f
        val calculatedSpeed = previous?.let { old ->
            if (elapsedSeconds != null && distance > 1.5f) distance / elapsedSeconds.toFloat() else null
        }
        val rawSpeed = fix.speedMps?.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: calculatedSpeed
        val alpha = if (elapsedSeconds == null) 1f else (0.18f + elapsedSeconds.toFloat() * 0.12f).coerceAtMost(0.65f)
        if (rawSpeed != null) {
            smoothedSpeed = if (hasSpeedEstimate) {
                smoothedSpeed + (rawSpeed - smoothedSpeed) * alpha
            } else {
                rawSpeed
            }
            hasSpeedEstimate = true
        } else if (previous != null && distance < 0.5f) {
            smoothedSpeed = 0f
            hasSpeedEstimate = true
        }

        val calculatedBearing = previous?.let { old ->
            if (distance > 2f) bearingBetween(old.latitude, old.longitude, fix.latitude, fix.longitude) else null
        }
        val heading = fix.bearingDegrees?.takeIf { it.isFinite() }?.let(::normalizeBearing) ?: calculatedBearing
        val telemetry = MotionTelemetry(
            speedMps = if (hasSpeedEstimate) smoothedSpeed.coerceAtLeast(0f) else 0f,
            headingDegrees = heading ?: 0f,
            hasSpeed = hasSpeedEstimate && (rawSpeed != null || distance < 0.5f),
            hasHeading = heading != null,
            accuracyMeters = fix.accuracyMeters,
            latitude = fix.latitude,
            longitude = fix.longitude,
            updatedAtEpochMs = fix.timestampEpochMs,
        )
        previousFix = fix
        return telemetry
    }

    fun reset() {
        previousFix = null
        smoothedSpeed = 0f
        hasSpeedEstimate = false
    }
}

fun formatSpeed(speedMps: Float, kilometersPerHour: Boolean): String {
    val value = if (kilometersPerHour) speedMps * 3.6f else speedMps * 2.2369363f
    return if (value < 10f) String.format(Locale.US, "%.1f", value) else String.format(Locale.US, "%.0f", value)
}
