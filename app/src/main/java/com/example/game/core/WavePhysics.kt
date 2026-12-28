package com.example.game.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared 6-layer Gerstner wave model matching the GLSL vertex shader exactly so jet ski
 * buoyancy, hull pitch/roll, and splashdown timing align with the visible 3D water surface.
 */
object WavePhysics {
    data class Wave(
        val dirX: Float,
        val dirZ: Float,
        val steepness: Float,
        val wavelength: Float,
        val speed: Float
    ) {
        val k: Float = (2.0 * Math.PI / wavelength).toFloat()
        val amplitude: Float = steepness / k
    }

    // 3 larger swell waves + 3 shorter choppy capillary cross-waves
    val waves = arrayOf(
        Wave(dirX = 0.86f, dirZ = 0.51f, steepness = 0.14f, wavelength = 24.0f, speed = 1.45f),
        Wave(dirX = -0.34f, dirZ = 0.94f, steepness = 0.11f, wavelength = 15.5f, speed = 1.75f),
        Wave(dirX = 0.58f, dirZ = -0.81f, steepness = 0.08f, wavelength = 9.8f, speed = 2.05f),
        Wave(dirX = -0.92f, dirZ = -0.39f, steepness = 0.06f, wavelength = 6.2f, speed = 2.35f),
        Wave(dirX = 0.25f, dirZ = 0.97f, steepness = 0.04f, wavelength = 4.1f, speed = 2.65f),
        Wave(dirX = -0.68f, dirZ = 0.73f, steepness = 0.03f, wavelength = 2.7f, speed = 3.0f)
    )

    /**
     * Evaluates approximate water surface height at world (x, z) and time t (seconds).
     * Uses one fixed-point horizontal correction step for accurate Gerstner crest matching.
     */
    fun sampleHeight(x: Float, z: Float, timeSec: Float, dampFactor: Float = 1f): Float {
        var dispX = 0f
        var dispZ = 0f
        for (i in waves.indices) {
            val w = waves[i]
            val phase = w.k * (w.dirX * x + w.dirZ * z) - w.speed * timeSec
            val c = cos(phase)
            val qa = w.steepness * w.amplitude
            dispX += w.dirX * qa * c
            dispZ += w.dirZ * qa * c
        }
        val sx = x - dispX * 0.55f
        val sz = z - dispZ * 0.55f
        var h = 0f
        for (i in waves.indices) {
            val w = waves[i]
            val phase = w.k * (w.dirX * sx + w.dirZ * sz) - w.speed * timeSec
            h += w.amplitude * sin(phase)
        }
        return h * dampFactor
    }

    /**
     * Evaluates analytical surface normal at world (x, z) and time t.
     */
    fun sampleNormal(x: Float, z: Float, timeSec: Float, out: FloatArray, dampFactor: Float = 1f) {
        var nx = 0f
        var ny = 1f
        var nz = 0f
        for (i in waves.indices) {
            val w = waves[i]
            val phase = w.k * (w.dirX * x + w.dirZ * z) - w.speed * timeSec
            val s = sin(phase)
            val c = cos(phase)
            val wa = w.k * w.amplitude * dampFactor
            nx -= w.dirX * wa * c
            nz -= w.dirZ * wa * c
            ny -= w.steepness * s * dampFactor
        }
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        out[0] = nx / len
        out[1] = ny / len
        out[2] = nz / len
    }
}
