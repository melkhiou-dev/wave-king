package com.example.game.render

import android.opengl.GLES30
import com.example.game.core.JetSkiPhysics
import com.example.game.core.RaceTrack
import com.example.game.core.TrackSample
import com.example.game.core.WavePhysics
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dynamic V-wake foam ribbon trailing every carve across the Gerstner wave heights.
 */
class WakeRibbon(private val maxPoints: Int = 72) {
    private val px = FloatArray(maxPoints)
    private val pz = FloatArray(maxPoints)
    private val nx = FloatArray(maxPoints)
    private val nz = FloatArray(maxPoints)
    private val age = FloatArray(maxPoints)
    private val width = FloatArray(maxPoints)
    private val strength = FloatArray(maxPoints)
    private var head = 0
    private var count = 0
    private var emitTimer = 0f

    // 2 vertices per segment, 6 floats each (pos3, uv2, alpha1)
    private val vertData = FloatArray(maxPoints * 2 * 6)
    private val vertBuf: FloatBuffer = ByteBuffer.allocateDirect(vertData.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val vao: Int
    private val vbo: Int

    init {
        val vaos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        vao = vaos[0]
        val vbos = IntArray(1)
        GLES30.glGenBuffers(1, vbos, 0)
        vbo = vbos[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertData.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
        val stride = 6 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, 20)
        GLES30.glBindVertexArray(0)
    }

    fun reset() {
        count = 0
        head = 0
        emitTimer = 0f
    }

    fun update(dt: Float, timeSec: Float, ski: JetSkiPhysics) {
        updatePose(
            dt = dt,
            timeSec = timeSec,
            x = ski.x,
            z = ski.z,
            yawRad = ski.yawRad,
            speed = ski.speed,
            normalizedSpeed = ski.normalizedSpeed,
            isAirborne = ski.isAirborne,
            lateralSlip = ski.lateralSlip
        )
    }

    fun updatePose(
        dt: Float,
        timeSec: Float,
        x: Float,
        z: Float,
        yawRad: Float,
        speed: Float,
        normalizedSpeed: Float,
        isAirborne: Boolean,
        lateralSlip: Float
    ) {
        // Age existing wake trail points
        for (i in 0 until count) {
            val idx = (head - 1 - i + maxPoints) % maxPoints
            age[idx] += dt
            width[idx] += dt * (2.6f + strength[idx] * 2.1f)
        }
        // Emit new stern point every ~35ms while moving on the water surface
        emitTimer += dt
        if (!isAirborne && speed > 1.8f && emitTimer >= 0.032f) {
            emitTimer = 0f
            val fx = sin(yawRad)
            val fz = cos(yawRad)
            px[head] = x - fx * 1.65f
            pz[head] = z - fz * 1.65f
            nx[head] = -fz
            nz[head] = fx
            age[head] = 0f
            width[head] = 1.05f + abs(lateralSlip) * 0.14f
            strength[head] = normalizedSpeed.coerceIn(0.2f, 1f)
            head = (head + 1) % maxPoints
            if (count < maxPoints) count++
        }
        if (count < 2) return

        var f = 0
        for (i in 0 until count) {
            val idx = (head - 1 - i + maxPoints) % maxPoints
            val tLife = (age[idx] / 3.4f).coerceIn(0f, 1f)
            val alpha = (1f - tLife) * (1f - tLife) * strength[idx]
            val hw = width[idx]
            val lx = px[idx] - nx[idx] * hw
            val lz = pz[idx] - nz[idx] * hw
            val rx = px[idx] + nx[idx] * hw
            val rz = pz[idx] + nz[idx] * hw
            val ly = WavePhysics.sampleHeight(lx, lz, timeSec) + 0.09f
            val ry = WavePhysics.sampleHeight(rx, rz, timeSec) + 0.09f
            val vScroll = i * 0.32f
            // Left
            vertData[f++] = lx; vertData[f++] = ly; vertData[f++] = lz
            vertData[f++] = 0f; vertData[f++] = vScroll; vertData[f++] = alpha
            // Right
            vertData[f++] = rx; vertData[f++] = ry; vertData[f++] = rz
            vertData[f++] = 1f; vertData[f++] = vScroll; vertData[f++] = alpha
        }

        vertBuf.position(0)
        vertBuf.put(vertData, 0, f).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, f * 4, vertBuf)
    }

    fun draw() {
        if (count < 2) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, count * 2)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}

/**
 * Static once-per-track shoreline foam ribbons hugging both river banks, fork banks,
 * and churning circular foam rings around every rock/buoy/log/gondola obstacle.
 * Uses GL_TRIANGLES so discontinuous banks and rock rings never link across the water.
 */
class ShoreAndRockFoam(track: RaceTrack) {
    private val vao: Int
    private val vbo: Int
    private val vertCount: Int

    init {
        val data = ArrayList<Float>(16384)
        fun pushVert(x: Float, z: Float, u: Float, v: Float, alpha: Float) {
            data.add(x); data.add(0.08f); data.add(z)
            data.add(u); data.add(v); data.add(alpha)
        }

        fun pushQuad(
            ax: Float, az: Float, au: Float, av: Float, aa: Float,
            bx: Float, bz: Float, bu: Float, bv: Float, ba: Float,
            cx: Float, cz: Float, cu: Float, cv: Float, ca: Float,
            dx: Float, dz: Float, du: Float, dv: Float, da: Float
        ) {
            pushVert(ax, az, au, av, aa)
            pushVert(bx, bz, bu, bv, ba)
            pushVert(cx, cz, cu, cv, ca)
            pushVert(ax, az, au, av, aa)
            pushVert(cx, cz, cu, cv, ca)
            pushVert(dx, dz, du, dv, da)
        }

        fun addBankRibbon(samples: List<TrackSample>, closed: Boolean, rightSide: Boolean) {
            if (samples.size < 2) return
            val segCount = if (closed) samples.size else samples.size - 1
            val sign = if (rightSide) 1f else -1f
            var vAccum = 0f
            for (i in 0 until segCount) {
                val s0 = samples[i]
                val s1 = samples[(i + 1) % samples.size]
                val skip0 = if (rightSide) s0.skipRightWall else s0.skipLeftWall
                val skip1 = if (rightSide) s1.skipRightWall else s1.skipLeftWall
                if (skip0 || skip1) {
                    vAccum += 1.0f
                    continue
                }
                val segLen = kotlin.math.hypot(s1.x - s0.x, s1.z - s0.z).coerceAtLeast(0.1f)
                val v0 = vAccum
                val v1 = vAccum + segLen * 0.25f
                vAccum = v1

                // Organic undulating lapping width hugging the wet shoreline right at s.halfWidth
                val wave0 = 2.85f + sin(i * 0.72f + if (rightSide) 1.3f else 0f) * 0.90f
                val wave1 = 2.85f + sin((i + 1) * 0.72f + if (rightSide) 1.3f else 0f) * 0.90f

                val outer0 = (s0.halfWidth + 0.45f) * sign
                val inner0 = (s0.halfWidth - wave0) * sign
                val outer1 = (s1.halfWidth + 0.45f) * sign
                val inner1 = (s1.halfWidth - wave1) * sign

                val ix0 = s0.x + s0.nx * inner0; val iz0 = s0.z + s0.nz * inner0
                val ox0 = s0.x + s0.nx * outer0; val oz0 = s0.z + s0.nz * outer0
                val ox1 = s1.x + s1.nx * outer1; val oz1 = s1.z + s1.nz * outer1
                val ix1 = s1.x + s1.nx * inner1; val iz1 = s1.z + s1.nz * inner1

                // u = 0 fades into river water, u = 1 laps tightly against bank edge
                pushQuad(
                    ix0, iz0, 0f, v0, 0.90f,
                    ox0, oz0, 1f, v0, 0.90f,
                    ox1, oz1, 1f, v1, 0.90f,
                    ix1, iz1, 0f, v1, 0.90f
                )
            }
        }

        addBankRibbon(track.mainSamples, closed = true, rightSide = false)
        addBankRibbon(track.mainSamples, closed = true, rightSide = true)
        addBankRibbon(track.forkSamples, closed = false, rightSide = false)
        addBankRibbon(track.forkSamples, closed = false, rightSide = true)

        // Churning white foam rings around every rock, buoy, log, bricole & gondola obstacle
        val ringSegs = 14
        val twoPi = (2.0 * Math.PI).toFloat()
        for ((idx, obs) in track.obstacles.withIndex()) {
            val innerR = (obs.radius * 0.65f).coerceAtLeast(0.45f)
            val outerR = obs.radius + 1.85f
            val vPhase = idx * 3.7f
            for (s in 0 until ringSegs) {
                val a0 = s.toFloat() / ringSegs * twoPi
                val a1 = (s + 1).toFloat() / ringSegs * twoPi
                val c0 = cos(a0); val sn0 = sin(a0)
                val c1 = cos(a1); val sn1 = sin(a1)
                val v0 = vPhase + s * 0.45f
                val v1 = vPhase + (s + 1) * 0.45f
                pushQuad(
                    obs.x + c0 * outerR, obs.z + sn0 * outerR, 0f, v0, 0.95f,
                    obs.x + c0 * innerR, obs.z + sn0 * innerR, 1f, v0, 0.95f,
                    obs.x + c1 * innerR, obs.z + sn1 * innerR, 1f, v1, 0.95f,
                    obs.x + c1 * outerR, obs.z + sn1 * outerR, 0f, v1, 0.95f
                )
            }
        }

        val floatArr = FloatArray(data.size) { data[it] }
        vertCount = floatArr.size / 6
        val buf = ByteBuffer.allocateDirect(floatArr.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(floatArr).position(0)

        val vaos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        vao = vaos[0]
        val vbos = IntArray(1)
        GLES30.glGenBuffers(1, vbos, 0)
        vbo = vbos[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floatArr.size * 4, buf, GLES30.GL_STATIC_DRAW)
        val stride = 6 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, 20)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        if (vertCount <= 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertCount)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}

/**
 * Billboarded water spray, droplets, billowing mist, rooster tail, carving spray,
 * wave-hit bow fans, and landing splash curtains!
 */
class SprayParticleSystem(private val maxParticles: Int = 340) {
    private val px = FloatArray(maxParticles)
    private val py = FloatArray(maxParticles)
    private val pz = FloatArray(maxParticles)
    private val vx = FloatArray(maxParticles)
    private val vy = FloatArray(maxParticles)
    private val vz = FloatArray(maxParticles)
    private val size = FloatArray(maxParticles)
    private val life = FloatArray(maxParticles)
    private val maxLife = FloatArray(maxParticles)
    private val alphaBase = FloatArray(maxParticles)
    private val gravity = FloatArray(maxParticles) { 10.5f }
    private val pR = FloatArray(maxParticles) { 0.88f }
    private val pG = FloatArray(maxParticles) { 0.93f }
    private val pB = FloatArray(maxParticles) { 0.97f }
    private var cursor = 0
    private val rng = Random(7171)

    // 6 vertices per billboard quad (pos3, uv2, color4) = 9 floats
    private val vertData = FloatArray(maxParticles * 6 * 9)
    private val vertBuf: FloatBuffer = ByteBuffer.allocateDirect(vertData.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val vao: Int
    private val vbo: Int
    private var activeVerts = 0

    init {
        val vaos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        vao = vaos[0]
        val vbos = IntArray(1)
        GLES30.glGenBuffers(1, vbos, 0)
        vbo = vbos[0]
        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertData.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
        val stride = 9 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 20)
        GLES30.glBindVertexArray(0)
    }

    fun emitNitroJet(x: Float, y: Float, z: Float, yawRad: Float, r: Float = 0.76f, g: Float = 0.95f, bl: Float = 1f) {
        val fx = sin(yawRad)
        val fz = cos(yawRad)
        repeat(2) {
            spawn(
                x - fx * 2.25f + (rng.nextFloat() - 0.5f) * 0.20f,
                y + 0.06f + (rng.nextFloat() - 0.5f) * 0.10f,
                z - fz * 2.25f + (rng.nextFloat() - 0.5f) * 0.20f,
                -fx * (15f + rng.nextFloat() * 6f) + (rng.nextFloat() - 0.5f) * 1.6f,
                0.5f + rng.nextFloat() * 1.2f,
                -fz * (15f + rng.nextFloat() * 6f) + (rng.nextFloat() - 0.5f) * 1.6f,
                0.38f + rng.nextFloat() * 0.28f,
                0.22f + rng.nextFloat() * 0.14f,
                0.56f,
                r, g, bl
            )
        }
    }

    /**
     * Fires outward V-angled bow droplets + translucent mist when a wave slams the hull.
     * Kept laterally outside the rider silhouette so it never hides or whitens the rider.
     */
    fun emitWaveHitSpray(x: Float, y: Float, z: Float, yawRad: Float, speedNorm: Float, intensity: Float) {
        val fx = sin(yawRad)
        val fz = cos(yawRad)
        val rx = -fz
        val rz = fx
        val power = intensity.coerceIn(0.35f, 1.8f) * (0.45f + speedNorm * 0.95f)
        val dropletsPerSide = (4 + (power * 4f).toInt()).coerceAtMost(10)
        for (side in floatArrayOf(-1f, 1f)) {
            val baseX = x + fx * 1.15f + rx * side * 0.82f
            val baseZ = z + fz * 1.15f + rz * side * 0.82f
            // Crisp airborne water droplets arcing away from the bow
            for (d in 0 until dropletsPerSide) {
                val outSpeed = 2.8f + rng.nextFloat() * 4.8f * power
                val fwdKick = (rng.nextFloat() - 0.15f) * 3.2f * speedNorm
                spawn(
                    baseX + rx * side * rng.nextFloat() * 0.25f,
                    y + 0.16f + rng.nextFloat() * 0.12f,
                    baseZ + rz * side * rng.nextFloat() * 0.25f,
                    rx * side * outSpeed + fx * fwdKick,
                    2.6f + rng.nextFloat() * 4.2f * power,
                    rz * side * outSpeed + fz * fwdKick,
                    0.16f + rng.nextFloat() * 0.16f,
                    0.34f + rng.nextFloat() * 0.22f,
                    0.46f,
                    grav = 13.0f
                )
            }
            // Soft semi-transparent mist clouds
            repeat(2) {
                val outSpeed = 2.2f + rng.nextFloat() * 2.8f * power
                spawn(
                    baseX + rx * side * 0.30f,
                    y + 0.22f,
                    baseZ + rz * side * 0.30f,
                    rx * side * outSpeed - fx * 0.8f,
                    1.2f + rng.nextFloat() * 1.8f * power,
                    rz * side * outSpeed - fz * 0.8f,
                    0.52f + rng.nextFloat() * 0.42f * power,
                    0.44f + rng.nextFloat() * 0.26f,
                    0.26f,
                    grav = 4.5f
                )
            }
        }
    }

    fun emitSplashBurst(x: Float, y: Float, z: Float, intensity: Float, speedNorm: Float = 0.6f) {
        val power = intensity.coerceIn(0.4f, 2.2f) * (0.72f + speedNorm * 0.58f)
        val dropCount = (18 + (power * 22).toInt()).coerceAtMost(46)
        for (i in 0 until dropCount) {
            val angle = rng.nextFloat() * 2f * Math.PI.toFloat()
            val spread = 3.4f + rng.nextFloat() * 6.8f * power
            spawn(
                x + cos(angle) * 1.25f, y + 0.18f, z + sin(angle) * 1.25f,
                cos(angle) * spread, 3.2f + rng.nextFloat() * 6.4f * power, sin(angle) * spread,
                0.20f + rng.nextFloat() * 0.24f * power,
                0.42f + rng.nextFloat() * 0.34f,
                0.48f,
                grav = 12.8f
            )
        }
        // Soft wide mist ring expanding outward (translucent so rider remains vivid)
        val mistCount = (8 + (power * 10).toInt()).coerceAtMost(20)
        for (i in 0 until mistCount) {
            val angle = (i.toFloat() / mistCount) * 2f * Math.PI.toFloat() + rng.nextFloat() * 0.25f
            val spread = 2.6f + rng.nextFloat() * 4.4f * power
            spawn(
                x + cos(angle) * 1.45f, y + 0.24f, z + sin(angle) * 1.45f,
                cos(angle) * spread, 1.5f + rng.nextFloat() * 2.8f * power, sin(angle) * spread,
                0.68f + rng.nextFloat() * 0.58f * power,
                0.48f + rng.nextFloat() * 0.36f,
                0.28f,
                grav = 4.8f
            )
        }
    }

    private fun spawn(
        x: Float, y: Float, z: Float,
        vx0: Float, vy0: Float, vz0: Float,
        sz: Float, ml: Float, al: Float,
        cr: Float = 0.88f, cg: Float = 0.93f, cb: Float = 0.97f,
        grav: Float = 10.5f
    ) {
        val i = cursor
        cursor = (cursor + 1) % maxParticles
        px[i] = x; py[i] = y; pz[i] = z
        vx[i] = vx0; vy[i] = vy0; vz[i] = vz0
        size[i] = sz; life[i] = ml; maxLife[i] = ml; alphaBase[i] = al
        pR[i] = cr; pG[i] = cg; pB[i] = cb; gravity[i] = grav
    }

    fun update(dt: Float, ski: JetSkiPhysics, camRightX: Float, camRightY: Float, camRightZ: Float, camUpX: Float, camUpY: Float, camUpZ: Float) {
        // Continuous rooster tail + crisp droplets + soft side carving spray!
        if (!ski.isAirborne && ski.speed > 2.2f) {
            val fx = sin(ski.yawRad)
            val fz = cos(ski.yawRad)
            val rx = -fz
            val rz = fx
            val emitN = (1 + (ski.normalizedSpeed * 3f).toInt())
            repeat(emitN) {
                val isMist = it == 0 && rng.nextFloat() < 0.55f
                spawn(
                    ski.x - fx * 2.24f + (rng.nextFloat() - 0.5f) * 0.30f,
                    ski.y + 0.08f,
                    ski.z - fz * 2.24f + (rng.nextFloat() - 0.5f) * 0.30f,
                    -fx * (4.4f + ski.normalizedSpeed * 8.0f) + (rng.nextFloat() - 0.5f) * 1.8f,
                    1.1f + ski.normalizedSpeed * (if (isMist) 2.2f else 3.6f) + rng.nextFloat() * 1.2f,
                    -fz * (4.4f + ski.normalizedSpeed * 8.0f) + (rng.nextFloat() - 0.5f) * 1.8f,
                    if (isMist) (0.50f + ski.normalizedSpeed * 0.48f) else (0.20f + ski.normalizedSpeed * 0.24f),
                    if (isMist) (0.36f + rng.nextFloat() * 0.22f) else (0.28f + rng.nextFloat() * 0.18f),
                    if (isMist) 0.26f else 0.44f,
                    grav = if (isMist) 5.0f else 12.6f
                )
            }
            // Extra side spray curtain (droplets + mist) scaling strongly with speed in sharp turns!
            val turnAbs = abs(ski.steerVisual)
            if (turnAbs > 0.20f && ski.speed > 6.5f) {
                val side = if (ski.steerVisual > 0f) -1f else 1f
                val turnPow = ((turnAbs - 0.18f) / 0.82f).coerceIn(0.25f, 1.0f) * ski.normalizedSpeed
                val nDrops = (2 + (turnPow * 4f).toInt()).coerceAtMost(5)
                repeat(nDrops) {
                    val out = (4.0f + turnPow * 5.8f) * (0.8f + rng.nextFloat() * 0.4f)
                    spawn(
                        ski.x + rx * side * 1.05f - fx * (0.15f + rng.nextFloat() * 0.55f),
                        ski.y + 0.10f,
                        ski.z + rz * side * 1.05f - fz * (0.15f + rng.nextFloat() * 0.55f),
                        rx * side * out + (rng.nextFloat() - 0.5f) * 1.1f,
                        1.4f + rng.nextFloat() * 2.8f * (0.4f + turnPow),
                        rz * side * out + (rng.nextFloat() - 0.5f) * 1.1f,
                        0.18f + turnPow * 0.20f,
                        0.32f + rng.nextFloat() * 0.20f,
                        0.45f,
                        grav = 12.8f
                    )
                }
                // Semi-transparent side mist veil outward from the leaning gunwale
                spawn(
                    ski.x + rx * side * 1.25f - fx * 0.45f,
                    ski.y + 0.16f,
                    ski.z + rz * side * 1.25f - fz * 0.45f,
                    rx * side * (2.6f + turnPow * 3.4f),
                    0.9f + rng.nextFloat() * 1.6f * turnPow,
                    rz * side * (2.6f + turnPow * 3.4f),
                    0.54f + turnPow * 0.46f,
                    0.38f + rng.nextFloat() * 0.22f,
                    0.24f,
                    grav = 4.6f
                )
            }
        }

        var f = 0
        var countVerts = 0
        for (i in 0 until maxParticles) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            if (life[i] <= 0f) continue

            vy[i] -= gravity[i] * dt
            px[i] += vx[i] * dt
            py[i] += vy[i] * dt
            pz[i] += vz[i] * dt

            val normL = (life[i] / maxLife[i]).coerceIn(0f, 1f)
            val s = size[i] * (0.65f + (1f - normL) * 1.4f)
            val a = alphaBase[i] * normL * normL
            val r = pR[i]
            val g = pG[i]
            val bl = pB[i]

            val rX = camRightX * s; val rY = camRightY * s; val rZ = camRightZ * s
            val uX = camUpX * s; val uY = camUpY * s; val uZ = camUpZ * s

            val x0 = px[i] - rX - uX; val y0 = py[i] - rY - uY; val z0 = pz[i] - rZ - uZ
            val x1 = px[i] + rX - uX; val y1 = py[i] + rY - uY; val z1 = pz[i] + rZ - uZ
            val x2 = px[i] + rX + uX; val y2 = py[i] + rY + uY; val z2 = pz[i] + rZ + uZ
            val x3 = px[i] - rX + uX; val y3 = py[i] - rY + uY; val z3 = pz[i] - rZ + uZ

            // Triangle 1
            vertData[f++] = x0; vertData[f++] = y0; vertData[f++] = z0; vertData[f++] = 0f; vertData[f++] = 1f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            vertData[f++] = x1; vertData[f++] = y1; vertData[f++] = z1; vertData[f++] = 1f; vertData[f++] = 1f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            vertData[f++] = x2; vertData[f++] = y2; vertData[f++] = z2; vertData[f++] = 1f; vertData[f++] = 0f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            // Triangle 2
            vertData[f++] = x0; vertData[f++] = y0; vertData[f++] = z0; vertData[f++] = 0f; vertData[f++] = 1f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            vertData[f++] = x2; vertData[f++] = y2; vertData[f++] = z2; vertData[f++] = 1f; vertData[f++] = 0f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            vertData[f++] = x3; vertData[f++] = y3; vertData[f++] = z3; vertData[f++] = 0f; vertData[f++] = 0f; vertData[f++] = r; vertData[f++] = g; vertData[f++] = bl; vertData[f++] = a
            countVerts += 6
        }
        activeVerts = countVerts
        if (activeVerts > 0) {
            vertBuf.position(0)
            vertBuf.put(vertData, 0, f).position(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, f * 4, vertBuf)
        }
    }

    fun draw() {
        if (activeVerts <= 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, activeVerts)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}
