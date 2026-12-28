package com.example

import com.example.game.core.ControlInput
import com.example.game.core.JetSkiPhysics
import com.example.game.core.VeniceTrack
import com.example.game.core.WavePhysics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Stage1PhysicsTest {

    @Test
    fun gerstnerWaves_stayBoundedAndHaveValidUnitNormals() {
        val normal = FloatArray(3)
        for (i in 0..40) {
            val x = i * 3.7f - 40f
            val z = i * 2.1f - 30f
            val t = i * 0.23f
            val h = WavePhysics.sampleHeight(x, z, t)
            WavePhysics.sampleNormal(x, z, t, normal)
            assertTrue("Wave height should be physically bounded, got $h", abs(h) < 3.0f)
            val lenSq = normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]
            assertEquals("Wave normal should be unit length", 1f, lenSq, 0.01f)
            assertTrue("Wave normal Y should point upward", normal[1] > 0.2f)
        }
    }

    @Test
    fun veniceTrack_hasClosedLoopForkAndRamps() {
        assertTrue("Main loop should have plenty of spline samples", VeniceTrack.mainSamples.size > 100)
        assertTrue("Fork shortcut should be populated", VeniceTrack.forkSamples.size > 20)
        assertTrue("Track should have launch ramps", VeniceTrack.ramps.size >= 4)
        assertTrue("Track should have gondolas, buoys, and bricole", VeniceTrack.obstacles.size > 20)

        val r = VeniceTrack.ramps.first()
        val hit = VeniceTrack.sampleRamp(r.x, r.z)
        assertNotNull("Center of launch ramp must register a hit", hit)
        assertTrue("Ramp slope must be positive", hit!!.slope > 0.1f)
    }

    @Test
    fun jetSkiPhysics_acceleratesCarvesAndStaysInsideCanal() {
        com.example.game.core.TrackRegistry.setActive(VeniceTrack.id)
        val ski = JetSkiPhysics()
        val input = ControlInput()
        val startX = ski.x
        val startZ = ski.z

        input.keyThrottle = true
        repeat(90) { step ->
            ski.step(1f / 60f, step / 60f, input, active = true)
        }
        assertTrue("Jet ski should reach crisp racing speed under throttle", ski.speedKmh > 35)
        assertTrue(
            "Jet ski should have traveled forward along canal",
            kotlin.math.hypot(ski.x - startX, ski.z - startZ) > 15f
        )

        // Hard right carve should roll naturally positive & steer right
        input.keyRight = true
        repeat(45) { step ->
            ski.step(1f / 60f, (90 + step) / 60f, input, active = true)
        }
        assertTrue("Carving right should tilt roll angle positively", ski.rollDeg > 3f)

        // Wall containment check: even pushing hard into a bank stays inside canal width!
        repeat(240) { step ->
            ski.step(1f / 60f, (135 + step) / 60f, input, active = true)
        }
        val q = VeniceTrack.queryCanal(ski.x, ski.z)
        assertTrue(
            "Jet ski must remain contained inside Venice canal walls",
            abs(q.signedOffset) <= q.halfWidth
        )
        assertFalse("NaN guard", ski.x.isNaN() || ski.y.isNaN() || ski.z.isNaN())
    }
}
