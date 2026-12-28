package com.example.game.render

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin 3D math for keeping a rider's hands locked onto the rotating jet ski handlebars
 * across steering angles, body turn lean, and vertical wave-absorption crouch.
 * Uses plain float math (zero Android GL calls) so it is 100% JVM unit-testable.
 */
object RiderRigMath {
    // Handlebar pivot & grip anchors in jet ski local space (matches JetSkiMeshBuilder.buildHandlebars)
    const val BAR_PIVOT_X = 0f
    const val BAR_PIVOT_Y = 0f
    const val BAR_PIVOT_Z = 0.44f
    const val MAX_STEER_DEG = 22f

    const val GRIP_OFFSET_X = 0.415f
    const val GRIP_Y = 1.095f
    const val GRIP_Z = 0.39f

    // Rider athletic adult anatomy lengths (meters, ~1.76m adult scale)
    const val SHOULDER_HALF_W = 0.225f
    const val SHOULDER_LOCAL_Y = 1.48f
    const val SHOULDER_LOCAL_Z = -0.17f

    const val UPPER_ARM_LEN = 0.31f
    const val FOREARM_LEN = 0.30f

    data class Vec3(val x: Float, val y: Float, val z: Float) {
        operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
        operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
        operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
        fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
        fun cross(o: Vec3) = Vec3(
            y * o.z - z * o.y,
            z * o.x - x * o.z,
            x * o.y - y * o.x
        )
        fun length(): Float = sqrt(x * x + y * y + z * z)
        fun normalized(): Vec3 {
            val l = length().coerceAtLeast(1e-5f)
            return Vec3(x / l, y / l, z / l)
        }
    }

    data class TwoBoneSolution(
        val shoulder: Vec3,
        val elbow: Vec3,
        val hand: Vec3
    )

    /**
     * Exact handlebar grip coordinate in jet ski local space after steering rotation around Y.
     * Matches: translate(0, 0, BAR_PIVOT_Z) * rotateY(-steerVisual * MAX_STEER_DEG) * translate(0, 0, -BAR_PIVOT_Z)
     */
    fun handlebarGripLocal(side: Float, steerVisual: Float): Vec3 {
        val localX = side * GRIP_OFFSET_X
        val localZ = GRIP_Z - BAR_PIVOT_Z
        val rad = (-steerVisual * MAX_STEER_DEG) * (PI.toFloat() / 180f)
        val c = cos(rad)
        val s = sin(rad)
        // Standard OpenGL right-handed Y rotation: x' = x*c + z*s, z' = -x*s + z*c
        val rx = localX * c + localZ * s
        val rz = -localX * s + localZ * c
        return Vec3(rx, GRIP_Y, rz + BAR_PIVOT_Z)
    }

    /**
     * Computes the shoulder anchor in jet ski local space under body roll lean, forward speed tuck,
     * and vertical knee/hip wave compression.
     */
    fun shoulderLocal(
        side: Float,
        riderLean: Float,
        speedNorm: Float,
        waveCompress: Float,
        isFemale: Boolean = false
    ): Vec3 {
        val halfW = if (isFemale) SHOULDER_HALF_W * 0.90f else SHOULDER_HALF_W
        val localX = side * halfW
        val localY = (if (isFemale) SHOULDER_LOCAL_Y - 0.04f else SHOULDER_LOCAL_Y) - waveCompress
        val localZ = SHOULDER_LOCAL_Z + speedNorm * 0.04f

        // Rotate about the saddle pivot (0, 0.78, -0.22) so hips stay planted on the seat while leaning
        val pivY = 0.78f
        val pivZ = -0.22f
        val dy = localY - pivY
        val dz = localZ - pivZ

        // Forward speed crouch (rotate around X)
        val pitchRad = (speedNorm * 10f + waveCompress * 48f) * (PI.toFloat() / 180f)
        val cp = cos(pitchRad)
        val sp = sin(pitchRad)
        val py = dy * cp - dz * sp
        val pz = dy * sp + dz * cp

        // Turn lean (rotate around Z)
        val rollRad = (riderLean * 14f) * (PI.toFloat() / 180f)
        val cr = cos(rollRad)
        val sr = sin(rollRad)
        val rx = localX * cr - py * sr
        val ry = localX * sr + py * cr

        return Vec3(rx, ry + pivY, pz + pivZ)
    }

    /**
     * Analytical two-bone IK solver placing the elbow naturally outward & slightly downward
     * while guaranteeing the wrist/hand hits [target] exactly within arm reach.
     */
    fun solveTwoBoneArm(
        shoulder: Vec3,
        target: Vec3,
        side: Float,
        upperLen: Float = UPPER_ARM_LEN,
        foreLen: Float = FOREARM_LEN
    ): TwoBoneSolution {
        val toTarget = target - shoulder
        val rawDist = toTarget.length()
        val maxReach = (upperLen + foreLen) * 0.996f
        val minReach = kotlin.math.abs(upperLen - foreLen) + 0.02f
        val dist = rawDist.coerceIn(minReach, maxReach)
        val dir = if (rawDist > 1e-4f) toTarget * (1f / rawDist) else Vec3(0f, -1f, 0f)

        // Law of cosines for shoulder-to-elbow projection along dir
        val a = (upperLen * upperLen - foreLen * foreLen + dist * dist) / (2f * dist)
        val hSq = (upperLen * upperLen - a * a).coerceAtLeast(0f)
        val h = sqrt(hSq)

        // Athletic motocross/jet-ski riding pole vector: elbows flare slightly outward and slightly down
        val poleHint = Vec3(side * 0.92f, -0.34f, -0.18f).normalized()
        val orthoRaw = poleHint - dir * poleHint.dot(dir)
        val ortho = if (orthoRaw.length() > 1e-4f) orthoRaw.normalized() else Vec3(side, 0f, 0f)

        val elbow = shoulder + dir * a + ortho * h
        // Keep exact target grip point so hands stay locked onto handlebar grips
        val hand = target
        return TwoBoneSolution(shoulder = shoulder, elbow = elbow, hand = hand)
    }

    /**
     * Writes a transform matrix mapping a unit Z-axis limb mesh (0,0,0 -> 0,0,1)
     * directly from [start] to [end] with natural up orientation.
     */
    fun writeSegmentMatrix(out: FloatArray, start: Vec3, end: Vec3, radiusScale: Float = 1f) {
        val delta = end - start
        val len = delta.length().coerceAtLeast(0.001f)
        val fwd = delta * (1f / len)
        val worldUp = if (kotlin.math.abs(fwd.y) < 0.92f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val right = worldUp.cross(fwd).normalized()
        val up = fwd.cross(right).normalized()

        // Column-major 4x4 matrix
        out[0] = right.x * radiusScale
        out[1] = right.y * radiusScale
        out[2] = right.z * radiusScale
        out[3] = 0f

        out[4] = up.x * radiusScale
        out[5] = up.y * radiusScale
        out[6] = up.z * radiusScale
        out[7] = 0f

        out[8] = fwd.x * len
        out[9] = fwd.y * len
        out[10] = fwd.z * len
        out[11] = 0f

        out[12] = start.x
        out[13] = start.y
        out[14] = start.z
        out[15] = 1f
    }

    /**
     * Writes a transform matrix placing a gripping glove right at the handlebar grip center,
     * rotating smoothly with the steering bar and aligned with the forearm incoming direction.
     */
    fun writeGripGloveMatrix(out: FloatArray, grip: Vec3, steerVisual: Float, side: Float) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, grip.x, grip.y, grip.z)
        Matrix.rotateM(out, 0, -steerVisual * MAX_STEER_DEG, 0f, 1f, 0f)
        // Slight wrist roll so palm faces forward-down onto grip
        Matrix.rotateM(out, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(out, 0, side, 1f, 1f)
    }

    /**
     * Critically damped spring absorber modeling legs & core absorbing waves and jump landings.
     */
    class WaveAbsorber {
        var compression = 0f
            private set
        private var velocity = 0f
        private var prevVy = 0f
        private var initialized = false

        fun reset() {
            compression = 0f
            velocity = 0f
            prevVy = 0f
            initialized = false
        }

        fun update(dt: Float, bodyVy: Float, isAirborne: Boolean): Float {
            val safeDt = dt.coerceIn(0.001f, 0.05f)
            if (!initialized) {
                prevVy = bodyVy
                initialized = true
                return 0f
            }
            val ay = ((bodyVy - prevVy) / safeDt).coerceIn(-45f, 45f)
            prevVy = bodyVy

            // Positive upward acceleration (hitting a wave crest / landing splashdown) compresses knees down
            val target = if (isAirborne) {
                0.025f
            } else {
                (ay * 0.0042f).coerceIn(-0.02f, 0.13f)
            }
            val stiffness = 68f
            val damping = 13.5f
            val force = (target - compression) * stiffness - velocity * damping
            velocity += force * safeDt
            compression = (compression + velocity * safeDt).coerceIn(-0.02f, 0.14f)
            return compression
        }
    }
}
