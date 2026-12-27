package com.trillai.trillestradio.ui.motion

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A small, dependency-free 3D vector used by the branded Canvas scenes. */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(value: Float) = Vec3(x * value, y * value, z * value)
}

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val visible: Boolean,
)

/**
 * A perspective camera with yaw/pitch rotation. The math is deliberately kept separate from
 * Compose so projection and motion behavior can be unit tested on a normal JVM.
 */
class PerspectiveCamera(
    var yaw: Float = 0f,
    var pitch: Float = 0.35f,
    var distance: Float = 6f,
    var focalLength: Float = 700f,
) {
    fun project(point: Vec3, centerX: Float, centerY: Float): ProjectedPoint {
        val cy = cos(yaw)
        val sy = sin(yaw)
        val rotatedX = point.x * cy + point.z * sy
        val rotatedZ = -point.x * sy + point.z * cy
        val cp = cos(pitch)
        val sp = sin(pitch)
        val rotatedY = point.y * cp - rotatedZ * sp
        val cameraZ = point.y * sp + rotatedZ * cp + distance
        if (cameraZ <= 0.05f) return ProjectedPoint(centerX, centerY, cameraZ, false)
        val scale = focalLength / cameraZ
        return ProjectedPoint(
            x = centerX + rotatedX * scale,
            y = centerY - rotatedY * scale,
            depth = cameraZ,
            visible = true,
        )
    }
}

/** Critically-damped-feeling spring with a bounded integration step for frame-rate independence. */
class Spring2D(
    var value: Float,
    var velocity: Float = 0f,
    private val stiffness: Float = 170f,
    private val damping: Float = 20f,
) {
    fun update(target: Float, deltaSeconds: Float): Float {
        val dt = deltaSeconds.coerceIn(0.001f, 0.05f)
        val acceleration = (target - value) * stiffness - velocity * damping
        velocity += acceleration * dt
        value += velocity * dt
        return value
    }
}

/** A tiny gravity/restitution body used for the intro's bouncing signal orb. */
class BounceBody2D(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    private val floor: Float = 1f,
    private val ceiling: Float = -1f,
    private val gravity: Float = 5.5f,
    private val restitution: Float = 0.72f,
) {
    fun update(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0.001f, 0.033f)
        vy += gravity * dt
        x += vx * dt
        y += vy * dt
        if (y >= floor) {
            y = floor
            vy = -abs(vy) * restitution
            vx *= 0.985f
            if (abs(vy) < 0.35f) vy = 0f
        } else if (y <= ceiling) {
            y = ceiling
            vy = abs(vy) * restitution
        }
        if (x < -1.4f || x > 1.4f) vx = -vx
    }
}

fun normalizeBearing(degrees: Float): Float {
    val normalized = degrees % 360f
    return if (normalized < 0f) normalized + 360f else normalized
}

fun shortestAngle(from: Float, to: Float): Float {
    val delta = normalizeBearing(to - from + 180f) - 180f
    return delta
}

fun bearingBetween(
    startLatitude: Double,
    startLongitude: Double,
    endLatitude: Double,
    endLongitude: Double,
): Float {
    val lat1 = Math.toRadians(startLatitude)
    val lat2 = Math.toRadians(endLatitude)
    val deltaLon = Math.toRadians(endLongitude - startLongitude)
    val y = sin(deltaLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
    return normalizeBearing(Math.toDegrees(atan2(y, x)).toFloat())
}

fun metersPerSecondToMph(value: Float): Float = value * 2.2369363f
fun metersPerSecondToKph(value: Float): Float = value * 3.6f

fun compassLabel(degrees: Float): String = when (normalizeBearing(degrees)) {
    in 337.5f..360f, in 0f..22.5f -> "N"
    in 22.5f..67.5f -> "NE"
    in 67.5f..112.5f -> "E"
    in 112.5f..157.5f -> "SE"
    in 157.5f..202.5f -> "S"
    in 202.5f..247.5f -> "SW"
    in 247.5f..292.5f -> "W"
    in 292.5f..337.5f -> "NW"
    else -> "N"
}

fun distanceMeters(
    latitude1: Double,
    longitude1: Double,
    latitude2: Double,
    longitude2: Double,
): Float {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(latitude2 - latitude1)
    val dLon = Math.toRadians(longitude2 - longitude1)
    val rawA = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(latitude1)) * cos(Math.toRadians(latitude2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val a = rawA.coerceIn(0.0, 1.0)
    return (2 * earthRadius * atan2(sqrt(a), sqrt(1 - a))).toFloat()
}

private fun abs(value: Float): Float = if (value < 0f) -value else value
