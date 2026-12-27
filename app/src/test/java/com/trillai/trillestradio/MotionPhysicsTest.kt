package com.trillai.trillestradio

import com.trillai.trillestradio.ui.motion.BounceBody2D
import com.trillai.trillestradio.ui.motion.PerspectiveCamera
import com.trillai.trillestradio.ui.motion.Spring2D
import com.trillai.trillestradio.ui.motion.Vec3
import com.trillai.trillestradio.ui.motion.bearingBetween
import com.trillai.trillestradio.ui.motion.compassLabel
import com.trillai.trillestradio.ui.motion.distanceMeters
import com.trillai.trillestradio.ui.motion.normalizeBearing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MotionPhysicsTest {
    @Test
    fun `perspective projection preserves center and rejects points behind camera`() {
        val camera = PerspectiveCamera(yaw = 0f, pitch = 0f, distance = 5f, focalLength = 100f)
        val center = camera.project(Vec3(0f, 0f, 0f), 200f, 100f)
        assertEquals(200f, center.x, 0.001f)
        assertEquals(100f, center.y, 0.001f)
        assertEquals(5f, center.depth, 0.001f)
        val right = camera.project(Vec3(1f, 0f, 0f), 200f, 100f)
        assertEquals(220f, right.x, 0.001f)
        assertFalse(camera.project(Vec3(0f, 0f, -6f), 200f, 100f).visible)
    }

    @Test
    fun `spring converges without frame-rate dependent explosion`() {
        val spring = Spring2D(value = 0f)
        repeat(300) { spring.update(1f, 1f / 60f) }
        assertTrue(abs(spring.value - 1f) < 0.05f)
        assertTrue(spring.velocity.isFinite())
    }

    @Test
    fun `bounce body remains bounded and finite`() {
        val body = BounceBody2D(x = 0f, y = 0f, vx = 1f, vy = 2f)
        repeat(500) { body.update(1f / 60f) }
        assertTrue(body.y <= 1f && body.y >= -1f)
        assertTrue(body.x.isFinite() && body.y.isFinite() && body.vy.isFinite())
    }

    @Test
    fun `geodesic helpers handle cardinal directions and normalization`() {
        assertEquals(90f, bearingBetween(0.0, 0.0, 0.0, 1.0), 0.01f)
        assertEquals(350f, normalizeBearing(-10f), 0.001f)
        assertEquals("E", compassLabel(90f))
        assertEquals(111_195f, distanceMeters(0.0, 0.0, 0.0, 1.0), 100f)
    }
}
