package com.example.game.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class JetSkiPhysics(
    var onSplashdown: (intensity: Float, airTimeSec: Float) -> Unit = { _, _ -> },
    var onBump: (intensity: Float) -> Unit = {},
    var onLapComplete: (completedLap: Int, lapTimeMs: Long) -> Unit = { _, _ -> },
    var onForkEnter: () -> Unit = {},
    var onObstacleSmash: (x: Float, y: Float, z: Float) -> Unit = { _, _, _ -> }
) {
    // World pose (radians for yaw; degrees for visual pitch/roll convenience)
    var x = 0f
    var y = 0.08f
    var z = 2.0f
    var vx = 0f
    var vy = 0f
    var vz = 0f

    // Forward direction is (sin(yaw), cos(yaw)), starting heading -Z toward Rialto Arch Bridge
    var yawRad = PI.toFloat()
    var yawVel = 0f
    var pitchDeg = 0f
    var rollDeg = 0f
    var riderLean = 0f
    var steerVisual = 0f

    var speed = 0f
    var speedKmh = 0
    var normalizedSpeed = 0f
    var isAirborne = false
    var airTimeSec = 0f
    var lateralSlip = 0f
    var inFork = false
    private var prevInFork = false

    // Lap tracking
    var lap = 1
    var lapTimeMs = 0L
    var bestLapMs = 0L
    private var maxProgressReached = 0f
    var passedMidCheckpoint = false
        private set
    private var prevProgress = 0f

    // Landing shake impulse consumed by camera
    var cameraShake = 0f

    // Engine/throttle state exposed to audio & spray
    var currentThrottle = 0f
    var currentBrake = 0f

    private var wasOnRamp = false
    private var prevRampSlope = 0f

    private var wildlifeSlowTimer = 0f
    val smashedObstacleIndices: MutableSet<Int> = mutableSetOf()

    init {
        resetToStart()
    }

    fun applyWildlifeBump(knockX: Float, knockZ: Float, slowSec: Float = 1.1f) {
        vx = vx * 0.42f + knockX
        vz = vz * 0.42f + knockZ
        wildlifeSlowTimer = maxOf(wildlifeSlowTimer, slowSec)
        cameraShake = maxOf(cameraShake, 0.55f)
        onBump(0.85f)
    }

    fun resetToStart() {
        val s = TrackRegistry.activeTrack.startSample
        x = s.x
        z = s.z + 6f
        y = 0.1f
        vx = 0f; vy = 0f; vz = 0f
        yawRad = atan2(s.tx, s.tz)
        yawVel = 0f
        pitchDeg = 0f
        rollDeg = 0f
        riderLean = 0f
        steerVisual = 0f
        speed = 0f
        speedKmh = 0
        normalizedSpeed = 0f
        isAirborne = false
        airTimeSec = 0f
        wasOnRamp = false
        cameraShake = 0f
        wildlifeSlowTimer = 0f
        lap = 1
        lapTimeMs = 0L
        maxProgressReached = 0f
        passedMidCheckpoint = false
        prevProgress = 0f
        inFork = false
        prevInFork = false
        smashedObstacleIndices.clear()
    }

    /** Normalized progress (0..1) relative to the track's actual start line (`startSample.dist`). */
    fun relativeProgress(rawProgress: Float, track: RaceTrack = TrackRegistry.activeTrack): Float {
        val len = track.mainLength.coerceAtLeast(1f)
        val startFrac = (track.startSample.dist / len).coerceIn(0f, 1f)
        var rel = rawProgress - startFrac
        while (rel < 0f) rel += 1f
        while (rel >= 1f) rel -= 1f
        return rel
    }

    /**
     * Exact signed distance in meters along the active race: (lap - 1) * trackLen + signedLapDist.
     * Behind the start line at Lap 1 start returns negative meters (e.g. -4m) instead of wrapping to +trackLen!
     */
    fun totalRaceDistance(track: RaceTrack = TrackRegistry.activeTrack): Float {
        val len = track.mainLength.coerceAtLeast(1f)
        val q = track.queryCanal(x, z)
        val relProg = relativeProgress(q.progress, track)
        val signedLapDist = if (!passedMidCheckpoint && relProg > 0.78f) {
            (relProg - 1f) * len
        } else {
            relProg * len
        }
        return (lap - 1) * len + signedLapDist
    }

    fun resetToCanalCenter() {
        val q = TrackRegistry.activeTrack.queryCanal(x, z)
        x = q.centerX
        z = q.centerZ
        y = 0.15f
        vx = 0f; vy = 0f; vz = 0f
        yawRad = atan2(q.tx, q.tz)
        yawVel = 0f
        isAirborne = false
        airTimeSec = 0f
        wasOnRamp = false
        rollDeg = 0f
        pitchDeg = 0f
    }

    fun step(
        dt: Float,
        timeSec: Float,
        input: ControlInput,
        active: Boolean,
        allowMove: Boolean = active,
        nitroBoostActive: Boolean = false,
        seaGuardianActive: Boolean = false
    ) {
        val hDt = dt.coerceIn(0.001f, 0.04f)
        cameraShake = (cameraShake - hDt * 2.8f).coerceAtLeast(0f)

        val throttle = if (active) input.combinedThrottle() else 0f
        val brake = if (active) input.combinedBrake() else 0f
        val steerInput = if (active && allowMove) input.combinedSteer() else 0f
        currentThrottle = throttle
        currentBrake = brake
        steerVisual += (steerInput - steerVisual) * (hDt * 12f).coerceAtMost(1f)

        val fx = sin(yawRad)
        val fz = cos(yawRad)
        val rightX = -fz
        val rightZ = fx

        val fwdSpeed = vx * fx + vz * fz
        val latSpeed = vx * rightX + vz * rightZ
        lateralSlip = latSpeed

        // Steering responsiveness scales nicely with speed (still pivotable at idle!)
        val speedFactor = (0.38f + 0.62f * (abs(fwdSpeed) / 14f).coerceIn(0f, 1f))
        val targetYawRate = -steerInput * (if (isAirborne) 0.55f else 2.25f) * speedFactor *
                (if (fwdSpeed < -1.5f) -1f else 1f)
        yawVel += (targetYawRate - yawVel) * (hDt * (if (isAirborne) 3.0f else 8.5f)).coerceAtMost(1f)
        yawRad += yawVel * hDt

        val nfx = sin(yawRad)
        val nfz = cos(yawRad)
        val nrx = -nfz
        val nrz = nfx

        if (wildlifeSlowTimer > 0f) wildlifeSlowTimer = (wildlifeSlowTimer - hDt).coerceAtLeast(0f)
        val slowMult = if (wildlifeSlowTimer > 0f && !seaGuardianActive) 0.52f else 1.0f
        // Propulsion & hydrodynamic drag (Nitro = 44.5, Legendary Sea Guardian = unstoppable 46.5!)
        val maxSpeed = when {
            seaGuardianActive -> 46.5f
            nitroBoostActive -> 44.5f
            else -> 32.5f
        } * slowMult
        if (!allowMove) {
            vx *= 0.85f
            vz *= 0.85f
        } else if (!isAirborne || seaGuardianActive) {
            val nitroPush = if (seaGuardianActive) 34.0f else if (nitroBoostActive) 22.0f else 0f
            val baseThrottle = if (seaGuardianActive) maxOf(throttle, 1.0f) else throttle
            val accelForce = (baseThrottle * 23.5f + nitroPush) * slowMult - (if (seaGuardianActive) 0f else brake * 19.0f)
            var newFwd = fwdSpeed + accelForce * hDt
            val drag = if (baseThrottle > 0.05f || nitroBoostActive || seaGuardianActive) 0.36f else 1.25f
            newFwd -= newFwd * drag * hDt
            newFwd = newFwd.coerceIn(-9.5f, maxSpeed)

            val lateralGrip = if (abs(steerInput) > 0.25f) 5.2f else 7.6f
            val newLat = latSpeed * kotlin.math.exp(-lateralGrip * hDt)
            vx = nfx * newFwd + nrx * newLat
            vz = nfz * newFwd + nrz * newLat
        } else {
            vx *= (1f - 0.14f * hDt)
            vz *= (1f - 0.14f * hDt)
        }

        // Integrate XZ
        x += vx * hDt
        z += vz * hDt

        // Solid river bank containment (2 passes prevent tunneling on sharp corners & fork junctions)
        val activeTrack = TrackRegistry.activeTrack
        var query = activeTrack.queryCanal(x, z)
        repeat(2) {
            val wallLimit = (query.halfWidth - 1.45f).coerceAtLeast(1.5f)
            if (abs(query.signedOffset) > wallLimit) {
                val sign = if (query.signedOffset >= 0f) 1f else -1f
                val pushBack = abs(query.signedOffset) - wallLimit
                x -= query.nx * sign * pushBack
                z -= query.nz * sign * pushBack
                val vn = vx * query.nx * sign + vz * query.nz * sign
                if (vn > 0f) {
                    vx -= query.nx * sign * vn * 1.28f
                    vz -= query.nz * sign * vn * 1.28f
                    vx *= 0.88f
                    vz *= 0.88f
                    if (vn > 3.5f) {
                        onBump((vn / 18f).coerceIn(0.2f, 1f))
                        cameraShake = maxOf(cameraShake, (vn / 24f).coerceAtMost(0.45f))
                    }
                }
                query = activeTrack.queryCanal(x, z)
            }
        }

        // Gondola, Fallen Log & Buoy physical bounce collision (Sea Guardian smashes right through!)
        for ((obsIdx, o) in activeTrack.obstacles.withIndex()) {
            if (obsIdx in smashedObstacleIndices) continue
            val minDist = o.radius + (if (seaGuardianActive) 2.2f else 1.15f)
            val dx = x - o.x
            val dz = z - o.z
            val dSq = dx * dx + dz * dz
            if (dSq < minDist * minDist && dSq > 0.0001f && (y < 1.25f || seaGuardianActive)) {
                if (seaGuardianActive) {
                    smashedObstacleIndices.add(obsIdx)
                    cameraShake = maxOf(cameraShake, 0.35f)
                    onObstacleSmash(o.x, 0.5f, o.z)
                    continue
                }
                val d = sqrt(dSq)
                val nx = dx / d
                val nz = dz / d
                val pen = minDist - d
                x += nx * pen
                z += nz * pen
                val vn = vx * nx + vz * nz
                if (vn < 0f) {
                    val bounce = when (o.kind) {
                        ObstacleKind.GONDOLA, ObstacleKind.FALLEN_LOG -> 1.32f
                        else -> 1.45f
                    }
                    vx -= nx * vn * bounce
                    vz -= nz * vn * bounce
                    if (-vn > 2.5f) {
                        onBump((-vn / 15f).coerceIn(0.2f, 0.9f))
                        cameraShake = maxOf(cameraShake, (-vn / 22f).coerceAtMost(0.38f))
                    }
                }
            }
        }

        // 4-point Gerstner buoyancy + wooden launch ramp surface check
        val bowY = WavePhysics.sampleHeight(x + nfx * 1.45f, z + nfz * 1.45f, timeSec)
        val sternY = WavePhysics.sampleHeight(x - nfx * 1.45f, z - nfz * 1.45f, timeSec)
        val rightY = WavePhysics.sampleHeight(x + nrx * 0.72f, z + nrz * 0.72f, timeSec)
        val leftY = WavePhysics.sampleHeight(x - nrx * 0.72f, z - nrz * 0.72f, timeSec)
        val waterCenterY = (bowY + sternY + rightY + leftY) * 0.25f

        val rampHit = activeTrack.sampleRamp(x, z)
        val groundY = if (rampHit != null && y >= rampHit.surfaceY - 0.85f) {
            maxOf(waterCenterY, rampHit.surfaceY)
        } else {
            waterCenterY
        }

        // Launch smoothly off the top lip of a wooden ramp!
        if (rampHit != null && y <= rampHit.surfaceY + 0.35f) {
            wasOnRamp = true
            prevRampSlope = rampHit.slope
            val alongSpeed = vx * rampHit.dirX + vz * rampHit.dirZ
            if (alongSpeed > 4f) {
                y = rampHit.surfaceY + 0.08f
                vy = maxOf(vy, alongSpeed * rampHit.slope * 1.15f)
            }
        } else if (wasOnRamp) {
            // Just cleared the ramp lip! Give juicy crisp vertical launch boost!
            wasOnRamp = false
            val hSpd = hypot(vx, vz)
            if (hSpd > 6f) {
                vy = maxOf(vy, hSpd * prevRampSlope * 1.55f + 3.2f)
                isAirborne = true
                airTimeSec = 0f
            }
        }

        // Vertical buoyancy spring-damper when on water; elevated commanding glide on Sea Guardian back!
        val guardianLiftY = if (seaGuardianActive) waterCenterY + 1.55f + sin(timeSec * 4.5f) * 0.22f else Float.NEGATIVE_INFINITY
        val targetHullY = maxOf(groundY + 0.06f, guardianLiftY)
        val heightAbove = y - targetHullY

        if (!seaGuardianActive && (heightAbove > 0.32f || vy > 2.2f)) {
            if (!isAirborne) {
                isAirborne = true
                airTimeSec = 0f
            }
            airTimeSec += hDt
            vy -= 18.2f * hDt // slightly punchy arcade-realistic gravity
            y += vy * hDt
            if (y <= targetHullY) {
                val impact = abs(vy)
                val airDur = airTimeSec
                y = targetHullY
                vy *= -0.14f
                isAirborne = false
                if (impact > 2.8f) {
                    val normImp = ((impact - 2.2f) / 11f).coerceIn(0.2f, 1.0f)
                    onSplashdown(normImp, airDur)
                    cameraShake = maxOf(cameraShake, normImp * 0.55f)
                }
                airTimeSec = 0f
            }
        } else {
            // True Gerstner buoyancy force keeping the hull kissing the waves smoothly (punchier lift on Sea Guardian!)
            val springK = if (seaGuardianActive) 72f else 36f
            val dampC = if (seaGuardianActive) 11.0f else 9.5f
            val forceY = (targetHullY - y) * springK - vy * dampC
            vy += forceY * hDt
            y += vy * hDt
            isAirborne = false
        }

        // Visual pitch & roll (wave slope + throttle squat + dramatic carve banking!)
        val wavePitchDeg = atan2(bowY - sternY, 2.9f) * 180f / PI.toFloat()
        val waveRollDeg = atan2(leftY - rightY, 1.44f) * 180f / PI.toFloat()
        val speedNorm = (hypot(vx, vz) / maxSpeed).coerceIn(0f, 1f)
        val targetPitch = if (isAirborne) {
            (vy * 2.2f).coerceIn(-20f, 24f)
        } else {
            wavePitchDeg + throttle * 6.5f - brake * 4.5f + (if (wasOnRamp) 16f else 0f)
        }
        val targetRoll = waveRollDeg + steerInput * (14f + speedNorm * 16f)
        pitchDeg += (targetPitch - pitchDeg) * (hDt * 8f).coerceAtMost(1f)
        rollDeg += (targetRoll - rollDeg) * (hDt * 9f).coerceAtMost(1f)
        riderLean += (steerInput * (0.4f + speedNorm * 0.6f) - riderLean) * (hDt * 10f).coerceAtMost(1f)

        speed = hypot(vx, vz)
        speedKmh = (speed * 3.6f).toInt()
        normalizedSpeed = speedNorm

        // Lap timer & fork notification
        if (active) {
            lapTimeMs += (hDt * 1000f).toLong()
            inFork = query.inFork
            if (inFork && !prevInFork) {
                onForkEnter()
            }
            prevInFork = inFork

            val prog = relativeProgress(query.progress, activeTrack)
            if (prog in 0.40f..0.72f) passedMidCheckpoint = true
            maxProgressReached = maxOf(maxProgressReached, prog)
            if (passedMidCheckpoint && prevProgress > 0.80f && prog < 0.20f) {
                val finishedTime = lapTimeMs
                if (bestLapMs == 0L || finishedTime < bestLapMs) bestLapMs = finishedTime
                onLapComplete(lap, finishedTime)
                lap += 1
                lapTimeMs = 0L
                passedMidCheckpoint = false
                maxProgressReached = 0f
            }
            prevProgress = prog
        }
    }
}
