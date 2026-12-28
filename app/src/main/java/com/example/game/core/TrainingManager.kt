package com.example.game.core

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class TrainingMode {
    FREE_RIDE,
    TUTORIAL
}

enum class TutorialLessonKey {
    STEER,
    BRAKE,
    DRIFT,
    NITRO,
    JUMP,
    CHICANE,
    FINISH
}

@Immutable
data class TrainingConfig(
    val trackId: Int = 1, // Default Amazon; player chooses Amazon (1) or Venice (9)
    val mode: TrainingMode = TrainingMode.TUTORIAL
)

@Immutable
data class TutorialRing(
    val index: Int,
    val x: Float,
    val z: Float,
    val tx: Float,
    val tz: Float,
    val nx: Float,
    val nz: Float,
    val yawRad: Float,
    val radius: Float,
    val lesson: TutorialLessonKey
)

@Immutable
data class TrainingSnapshot(
    val isActive: Boolean = false,
    val mode: TrainingMode = TrainingMode.FREE_RIDE,
    val trackId: Int = 1,
    val currentRingIndex: Int = 0,
    val totalRings: Int = 0,
    val activeRingX: Float = 0f,
    val activeRingZ: Float = 0f,
    val distanceToRingMeters: Int = 0,
    val activeLesson: TutorialLessonKey = TutorialLessonKey.STEER,
    val missedWarning: Boolean = false,
    val wrongOrderWarning: Boolean = false,
    val missedCount: Int = 0,
    val completed: Boolean = false,
    val elapsedMs: Long = 0L
)

/**
 * Manages Training mode (Free Ride & Step-by-step Tutorial with ordered yellow rings):
 * - Works on all 10 tracks.
 * - Places 8 yellow rings smoothly along the track's navigable spline centerline.
 * - Strictly enforces ring order: passing past the active ring outside its radius, or crossing
 *   a later ring out of order, triggers a clear warning telling the player to go back.
 * Pure Kotlin (no Android GL calls) so it is fully JVM unit-testable.
 */
class TrainingManager(
    private val onRingPassed: (index: Int, total: Int) -> Unit = { _, _ -> },
    private val onRingMissed: (ringNumber: Int, wrongOrder: Boolean) -> Unit = { _, _ -> },
    private val onTutorialComplete: (elapsedMs: Long, missedCount: Int) -> Unit = { _, _ -> }
) {
    var mode: TrainingMode = TrainingMode.TUTORIAL
        private set
    var trackId: Int = 1
        private set
    var rings: List<TutorialRing> = emptyList()
        private set
    var currentRingIndex: Int = 0
        private set
    var missedWarning: Boolean = false
        private set
    var wrongOrderWarning: Boolean = false
        private set
    var missedCount: Int = 0
        private set
    var completed: Boolean = false
        private set
    var elapsedMs: Long = 0L
        private set

    private var prevAlongActive: Float = Float.NEGATIVE_INFINITY
    private var prevAlongFuture = FloatArray(0)
    private var warningCooldown = 0f
    private var activeWarningSticky = false

    fun start(config: TrainingConfig, track: RaceTrack, physics: JetSkiPhysics) {
        mode = config.mode
        trackId = config.trackId.coerceIn(1, 10)
        currentRingIndex = 0
        missedWarning = false
        wrongOrderWarning = false
        missedCount = 0
        completed = false
        elapsedMs = 0L
        warningCooldown = 0f
        activeWarningSticky = false

        rings = if (mode == TrainingMode.TUTORIAL) {
            buildTutorialRings(track)
        } else {
            emptyList()
        }
        prevAlongFuture = FloatArray(rings.size) { Float.NEGATIVE_INFINITY }

        // Place player cleanly at start line facing the first yellow ring
        physics.resetToStart()
        prevAlongActive = if (rings.isNotEmpty()) {
            signedAlong(rings[0], physics.x, physics.z)
        } else {
            Float.NEGATIVE_INFINITY
        }
        for (i in rings.indices) {
            prevAlongFuture[i] = signedAlong(rings[i], physics.x, physics.z)
        }
    }

    fun step(dt: Float, physics: JetSkiPhysics, nitroPressed: Boolean): TrainingSnapshot {
        val safeDt = dt.coerceIn(0f, 0.05f)
        if (!completed) {
            elapsedMs += (safeDt * 1000f).toLong()
        }
        if (warningCooldown > 0f) {
            warningCooldown = (warningCooldown - safeDt).coerceAtLeast(0f)
        }

        if (mode == TrainingMode.TUTORIAL && !completed && rings.isNotEmpty()) {
            val active = rings[currentRingIndex]
            val dx = physics.x - active.x
            val dz = physics.z - active.z
            val along = dx * active.tx + dz * active.tz
            val lateral = abs(dx * active.nx + dz * active.nz)
            val passRadius = active.radius + 1.15f // generous hull-width clearance

            // Did player cross the active ring plane? (works both forward AND returning back through it!)
            val crossedForward = prevAlongActive <= 0f && along > 0f
            val crossedBackward = prevAlongActive >= 0f && along < 0f
            val insideAtCenter = abs(along) <= 2.2f && lateral <= passRadius

            if ((crossedForward && lateral <= passRadius) ||
                (activeWarningSticky && (crossedBackward || insideAtCenter) && lateral <= passRadius) ||
                (insideAtCenter && !activeWarningSticky)
            ) {
                passedCurrentRing()
            } else if (crossedForward && lateral > passRadius) {
                // Player bypassed the active yellow ring sideways -> must turn back!
                triggerMissed(wrongOrder = false)
            } else if (along > 9.5f && !activeWarningSticky) {
                // Player sailed well past active ring without going inside it
                triggerMissed(wrongOrder = false)
            } else if (along < -2.5f && activeWarningSticky && warningCooldown <= 0f) {
                // Still behind it while approaching back — keep alert gently cleared once lined up
                wrongOrderWarning = false
            }

            // Detect skipping ahead out of order to any later ring (j > currentRingIndex)
            for (j in (currentRingIndex + 1) until rings.size) {
                val r = rings[j]
                val fAlong = signedAlong(r, physics.x, physics.z)
                val fLat = abs((physics.x - r.x) * r.nx + (physics.z - r.z) * r.nz)
                val crossedFuture = prevAlongFuture[j] <= 0f && fAlong > 0f
                if (crossedFuture && fLat <= r.radius + 1.2f && warningCooldown <= 0f) {
                    triggerMissed(wrongOrder = true)
                }
                prevAlongFuture[j] = fAlong
            }

            prevAlongActive = if (currentRingIndex < rings.size) {
                signedAlong(rings[currentRingIndex], physics.x, physics.z)
            } else {
                0f
            }
        }

        // Prevent unused parameter warnings while keeping signature ready for nitro lesson checks
        if (nitroPressed && mode == TrainingMode.FREE_RIDE) {
            // Handled naturally by nitro boost in renderer
        }

        return snapshot(physics)
    }

    private fun passedCurrentRing() {
        val passedIdx = currentRingIndex
        currentRingIndex++
        missedWarning = false
        wrongOrderWarning = false
        activeWarningSticky = false
        onRingPassed(passedIdx + 1, rings.size)
        if (currentRingIndex >= rings.size) {
            completed = true
            onTutorialComplete(elapsedMs, missedCount)
        }
    }

    private fun triggerMissed(wrongOrder: Boolean) {
        if (!activeWarningSticky || wrongOrder != wrongOrderWarning) {
            missedCount++
        }
        activeWarningSticky = true
        missedWarning = true
        wrongOrderWarning = wrongOrder
        warningCooldown = 1.8f
        onRingMissed(currentRingIndex + 1, wrongOrder)
    }

    fun snapshot(physics: JetSkiPhysics): TrainingSnapshot {
        val activeRing = rings.getOrNull(currentRingIndex)
        val distM = if (activeRing != null) {
            hypot(activeRing.x - physics.x, activeRing.z - physics.z).toInt()
        } else {
            0
        }
        return TrainingSnapshot(
            isActive = true,
            mode = mode,
            trackId = trackId,
            currentRingIndex = currentRingIndex,
            totalRings = rings.size,
            activeRingX = activeRing?.x ?: 0f,
            activeRingZ = activeRing?.z ?: 0f,
            distanceToRingMeters = distM,
            activeLesson = activeRing?.lesson ?: TutorialLessonKey.FINISH,
            missedWarning = missedWarning,
            wrongOrderWarning = wrongOrderWarning,
            missedCount = missedCount,
            completed = completed,
            elapsedMs = elapsedMs
        )
    }

    private fun signedAlong(ring: TutorialRing, px: Float, pz: Float): Float =
        (px - ring.x) * ring.tx + (pz - ring.z) * ring.tz

    companion object {
        const val DEFAULT_RING_RADIUS = 4.6f

        /**
         * Generates 8 yellow tutorial rings strictly along the active track's main navigable spline.
         * Works cleanly on both Amazon (wide winding river) and Venice (Grand Canal).
         */
        fun buildTutorialRings(track: RaceTrack): List<TutorialRing> {
            val samples = track.mainSamples
            if (samples.size < 8) return emptyList()
            val totalLen = track.mainLength.coerceAtLeast(100f)

            // Find distance of the starting line along mainSamples
            val startDist = samples.minByOrNull {
                hypot(it.x - track.startSample.x, it.z - track.startSample.z)
            }?.dist ?: 0f

            // 8 ordered training gates covering steering, braking, drifting, nitro, jumping, chicane & finish
            data class GateSpec(val aheadMeters: Float, val laneFrac: Float, val lesson: TutorialLessonKey)
            val specs = listOf(
                GateSpec(24f,  0.00f, TutorialLessonKey.STEER),
                GateSpec(52f,  0.24f, TutorialLessonKey.STEER),
                GateSpec(82f, -0.22f, TutorialLessonKey.BRAKE),
                GateSpec(114f, 0.20f, TutorialLessonKey.DRIFT),
                GateSpec(148f, 0.00f, TutorialLessonKey.NITRO),
                GateSpec(182f,-0.16f, TutorialLessonKey.JUMP),
                GateSpec(216f, 0.22f, TutorialLessonKey.CHICANE),
                GateSpec(252f, 0.00f, TutorialLessonKey.FINISH)
            )

            return specs.mapIndexed { idx, spec ->
                val targetDist = ((startDist + spec.aheadMeters) % totalLen + totalLen) % totalLen
                val s = samples.minByOrNull { abs(it.dist - targetDist) } ?: samples[idx % samples.size]
                val safeOffset = (s.halfWidth - DEFAULT_RING_RADIUS - 2.0f).coerceAtLeast(0f) * spec.laneFrac
                val rx = s.x + s.nx * safeOffset
                val rz = s.z + s.nz * safeOffset
                val yaw = atan2(s.tx, s.tz)
                TutorialRing(
                    index = idx,
                    x = rx,
                    z = rz,
                    tx = s.tx,
                    tz = s.tz,
                    nx = s.nx,
                    nz = s.nz,
                    yawRad = yaw,
                    radius = DEFAULT_RING_RADIUS,
                    lesson = spec.lesson
                )
            }
        }
    }
}
