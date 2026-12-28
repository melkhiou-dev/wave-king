package com.example.game.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

enum class RacePhase {
    COUNTDOWN,
    RACING,
    FINISHED
}

data class OpponentMiniDot(
    val x: Float,
    val z: Float,
    val colorRgb: Int
)

data class RaceStanding(
    val name: String,
    val isPlayer: Boolean,
    val position: Int,
    val lap: Int,
    val totalScore: Float,
    val finished: Boolean,
    val finishTimeMs: Long,
    val colorRgb: Int,
    val isTeammate: Boolean = false,
    val distanceMeters: Float = 0f
)

class AiRacer(
    val id: Int,
    val name: String,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val colorRgb: Int,
    val skillFactor: Float,
    val takesFork: Boolean,
    val laneOffset: Float,
    val isTeammate: Boolean = false
) {
    var x = 0f
    var y = 0.1f
    var z = 0f
    var yawRad = PI.toFloat()
    var pitchDeg = 0f
    var rollDeg = 0f
    var speed = 0f
    var vy = 0f
    var isAirborne = false

    // Spline traversal state
    var routeDist = 0f
    var lapDist = 0f // Signed meters along current lap relative to start line (negative behind grid!)
    var passedMidCheckpoint = false
    var lap = 1
    var progress = 0f
    var finished = false
    var finishTimeMs = 0L
    var nearMissCooldown = 0f

    // Normalized race progress for rubber-banding & ranking ((lap - 1) + lapDist / mainLength)
    var totalScore = 0f
    var totalDistance = 0f
}

/**
 * Orchestrates Stage 1 Race rules:
 * - Formula 1 style 5-light starting countdown -> GO!
 * - Up to 7 AI opponents racing Venice (including taking the inner Fork shortcut & jumping ramps!)
 * - Real-time position rankings
 * - Nitro charging from drifting, jump stunts, and near misses with AI rivals
 * - Finish state & final race standings table
 */
class RaceManager(
    private val onStartBeep: (isGo: Boolean) -> Unit = {},
    private val onNitroEvent: (label: String) -> Unit = {},
    private val onRaceFinished: (playerPosition: Int) -> Unit = {}
) {
    var phase: RacePhase = RacePhase.COUNTDOWN
        private set
    var redLightsLit: Int = 0 // 0..5
        private set
    var goFlashTimer: Float = 0f
        private set
    var totalRaceTimeMs: Long = 0L
        private set

    var playerPosition: Int = 1
        private set
    var totalRacers: Int = 1
        private set
    var configuredLaps: Int = 3
        private set
    var playerFinished: Boolean = false
        private set
    var playerFinishTimeMs: Long = 0L
        private set
    var stuntCount: Int = 0
        private set
    var knockoutCount: Int = 0
        private set

    // Nitro system (0..1)
    var nitroLevel: Float = 0.35f
        private set
    var nitroActive: Boolean = false
        private set
    var motionBlurIntensity: Float = 0f
        private set
    private var driftChargeAccum = 0f
    private var wasAirborne = false
    private var peakAirTime = 0f
    private var driftNotifyCooldown = 0f

    val rivals: MutableList<AiRacer> = mutableListOf()
    private var countdownTimer = 0f
    private var lastBeepStep = 0
    private var currentDifficulty = RaceDifficulty.NORMAL
    private var playerStartBack = 4.0f

    private val aiNames = listOf("Marco", "Elena", "Dario", "Sora", "Nabil", "Chloe", "Luka")
    private val aiPalettes = listOf(
        Triple(0.92f, 0.24f, 0.22f) to 0xFFEB3D38.toInt(), // Crimson
        Triple(0.96f, 0.72f, 0.16f) to 0xFFF5B829.toInt(), // Gold
        Triple(0.18f, 0.80f, 0.44f) to 0xFF2ECC70.toInt(), // Emerald
        Triple(0.24f, 0.56f, 0.96f) to 0xFF3D8FF5.toInt(), // Cobalt
        Triple(0.96f, 0.48f, 0.16f) to 0xFFF57A29.toInt(), // Solar Orange
        Triple(0.68f, 0.36f, 0.92f) to 0xFFAD5CEB.toInt(), // Amethyst
        Triple(0.22f, 0.84f, 0.88f) to 0xFF38D6E0.toInt()  // Aqua
    )

    fun startNewRace(config: RaceConfig, playerSki: JetSkiPhysics) {
        configuredLaps = config.laps.coerceIn(1, 5)
        currentDifficulty = config.difficulty
        val numOpponents = config.opponents.coerceIn(0, 7)
        totalRacers = numOpponents + 1

        phase = RacePhase.COUNTDOWN
        redLightsLit = 0
        lastBeepStep = 0
        countdownTimer = 0f
        goFlashTimer = 0f
        totalRaceTimeMs = 0L
        playerFinished = false
        playerFinishTimeMs = 0L
        stuntCount = 0
        knockoutCount = 0
        playerPosition = numOpponents + 1

        nitroLevel = 0.35f
        nitroActive = false
        motionBlurIntensity = 0f
        driftChargeAccum = 0f
        wasAirborne = false
        peakAirTime = 0f
        driftNotifyCooldown = 0f

        val track = TrackRegistry.setActive(config.trackId)
        val mainLen = track.mainLength.coerceAtLeast(1f)
        val startSample = track.startSample
        val startDistOffset = startSample.dist
        val usableHalfW = (startSample.halfWidth - 2.6f).coerceAtLeast(3.0f)

        // One unified fair start grid for ALL racers (player + all AI)
        val slotOrder = buildGridSlotOrder(totalRacers)
        val playerSlotIdx = if (totalRacers <= 1) 0 else minOf(totalRacers - 1, totalRacers / 2)
        val fitsSingleRow = totalRacers <= 4 && (totalRacers - 1) * 4.2f <= usableHalfW * 2f

        fun gridPose(slot: Int): Triple<Float, Float, Float> {
            // Returns (backMetersBehindLine, lateralOffsetMeters, laneWidth)
            return if (fitsSingleRow) {
                val span = (totalRacers - 1) * 4.2f
                val lat = -span * 0.5f + slot * 4.2f
                Triple(4.0f, lat.coerceIn(-usableHalfW, usableHalfW), lat.coerceIn(-usableHalfW, usableHalfW))
            } else {
                val row = slot / 2
                val side = if (slot % 2 == 0) -1f else 1f
                val desiredLat = side * minOf(usableHalfW, 3.6f + (row % 2) * 0.6f)
                val back = 4.0f + row * 4.8f
                Triple(back, desiredLat, desiredLat)
            }
        }

        val (playerBack, playerLat, _) = gridPose(slotOrder[playerSlotIdx])
        playerStartBack = playerBack
        playerSki.resetToStart()
        playerSki.x = startSample.x - startSample.tx * playerBack + startSample.nx * playerLat
        playerSki.z = startSample.z - startSample.tz * playerBack + startSample.nz * playerLat
        playerSki.yawRad = atan2(startSample.tx, startSample.tz)

        // Fill remaining grid slots with AI rivals (same grid, zero free-lap wrap!)
        rivals.clear()
        val rng = Random(1337 + numOpponents * 31)
        val baseDiffSpeed = when (config.difficulty) {
            RaceDifficulty.EASY -> 0.68f
            RaceDifficulty.NORMAL -> 0.82f
            RaceDifficulty.HARD -> 0.94f
            RaceDifficulty.PRO -> 1.04f
        }
        val aiSlots = slotOrder.filterIndexed { idx, _ -> idx != playerSlotIdx }
        for (i in 0 until numOpponents) {
            val isMate = config.tournamentTeammateName != null && i == 0
            val pal = if (isMate) {
                Triple(0.18f, 0.85f, 0.90f) to 0xFF31D5DE.toInt()
            } else {
                aiPalettes[i % aiPalettes.size]
            }
            val (back, lat, lane) = gridPose(aiSlots[i])
            val skill = (baseDiffSpeed + (rng.nextFloat() - 0.45f) * 0.14f + (if (isMate) 0.05f else 0f)).coerceIn(0.60f, 1.12f)
            val racer = AiRacer(
                id = i,
                name = if (isMate) (config.tournamentTeammateName ?: "Maya") else aiNames[i % aiNames.size],
                colorR = pal.first.first,
                colorG = pal.first.second,
                colorB = pal.first.third,
                colorRgb = pal.second,
                skillFactor = skill,
                takesFork = (i % 3 == 1),
                laneOffset = lane,
                isTeammate = isMate
            )
            racer.x = startSample.x - startSample.tx * back + startSample.nx * lat
            racer.z = startSample.z - startSample.tz * back + startSample.nz * lat
            racer.yawRad = atan2(startSample.tx, startSample.tz)
            racer.routeDist = wrapDist(startDistOffset - back, mainLen)
            racer.lapDist = -back
            racer.passedMidCheckpoint = false
            racer.progress = (racer.routeDist / mainLen).coerceIn(0f, 1f)
            racer.totalDistance = -back
            racer.totalScore = racer.totalDistance / mainLen
            racer.y = WavePhysics.sampleHeight(racer.x, racer.z, 0f) + 0.08f
            rivals.add(racer)
        }

        // Compute fair starting position from the actual unified grid (never hardcoded last!)
        computeStandings(playerSki)
    }

    private fun buildGridSlotOrder(count: Int): List<Int> = List(count) { it }

    private fun wrapDist(dist: Float, mainLen: Float): Float {
        var d = dist % mainLen
        if (d < 0f) d += mainLen
        return d
    }

    fun canMove(): Boolean = phase == RacePhase.RACING

    fun step(dt: Float, timeSec: Float, playerSki: JetSkiPhysics, nitroPressed: Boolean) {
        if (goFlashTimer > 0f) goFlashTimer = (goFlashTimer - dt).coerceAtLeast(0f)
        if (driftNotifyCooldown > 0f) driftNotifyCooldown -= dt

        // 1. Formula 1 Start Lights countdown (0.65s per red light, then all out = GO!)
        if (phase == RacePhase.COUNTDOWN) {
            countdownTimer += dt
            val step = (countdownTimer / 0.65f).toInt().coerceIn(0, 6)
            if (step in 1..5 && step != lastBeepStep) {
                lastBeepStep = step
                redLightsLit = step
                onStartBeep(false)
            } else if (step >= 6) {
                redLightsLit = 0
                goFlashTimer = 1.1f
                phase = RacePhase.RACING
                onStartBeep(true)
            }
            // Gently bob AI skis on the wave crests while revving on the grid
            for (r in rivals) {
                val wh = WavePhysics.sampleHeight(r.x, r.z, timeSec)
                r.y = wh + 0.08f
                r.pitchDeg = sin(timeSec * 3.5f + r.id) * 2.2f
            }
            return
        }

        if (!playerFinished) {
            totalRaceTimeMs += (dt * 1000f).toLong()
        }

        // 2. Nitro boost & charging (drift, jump stunts, near misses!)
        val wantNitro = nitroPressed && phase == RacePhase.RACING && !playerFinished && nitroLevel > 0.04f
        nitroActive = wantNitro
        if (nitroActive) {
            nitroLevel = (nitroLevel - dt * 0.28f).coerceAtLeast(0f)
            if (nitroLevel <= 0.01f) nitroActive = false
        }
        val targetBlur = if (nitroActive) (0.55f + playerSki.normalizedSpeed * 0.45f) else 0f
        motionBlurIntensity += (targetBlur - motionBlurIntensity) * (dt * 8f).coerceAtMost(1f)

        if (phase == RacePhase.RACING && !playerFinished) {
            // Drift charge while carving hard at speed on the water
            val slip = abs(playerSki.lateralSlip)
            if (!playerSki.isAirborne && slip > 2.2f && playerSki.speed > 10f) {
                val gain = (slip / 16f) * dt * 0.22f
                nitroLevel = (nitroLevel + gain).coerceAtMost(1f)
                driftChargeAccum += gain
                if (driftChargeAccum > 0.10f && driftNotifyCooldown <= 0f) {
                    driftChargeAccum = 0f
                    driftNotifyCooldown = 1.8f
                    onNitroEvent("DRIFT")
                }
            }
            // Jump stunt charge on clean airtime landing
            if (playerSki.isAirborne) {
                wasAirborne = true
                peakAirTime = maxOf(peakAirTime, playerSki.airTimeSec)
            } else if (wasAirborne) {
                wasAirborne = false
                if (peakAirTime >= 0.40f) {
                    stuntCount++
                    val stuntBonus = (peakAirTime * 0.22f).coerceIn(0.10f, 0.34f)
                    nitroLevel = (nitroLevel + stuntBonus).coerceAtMost(1f)
                    onNitroEvent("STUNT")
                }
                peakAirTime = 0f
            }
        }

        val track = TrackRegistry.activeTrack
        val mainLen = track.mainLength.coerceAtLeast(1f)
        val playerScore = playerSki.totalRaceDistance(track) / mainLen
        for (r in rivals) {
            if (r.nearMissCooldown > 0f) r.nearMissCooldown -= dt
            updateAiRacer(r, dt, timeSec, playerScore)

            // Player ↔ AI soft bump collision + exhilarating NEAR MISS nitro bonus!
            val dx = playerSki.x - r.x
            val dz = playerSki.z - r.z
            val d = hypot(dx, dz)
            if (d in 0.01f..2.25f && abs(playerSki.y - r.y) < 1.3f) {
                val nx = dx / d
                val nz = dz / d
                val push = (2.25f - d) * 0.55f
                playerSki.x += nx * push
                playerSki.z += nz * push
                r.x -= nx * push
                r.z -= nz * push
                playerSki.vx += nx * 3.5f
                playerSki.vz += nz * 3.5f
            } else if (phase == RacePhase.RACING && !playerFinished && d in 2.3f..5.0f &&
                playerSki.speed > 12f && r.nearMissCooldown <= 0f
            ) {
                r.nearMissCooldown = 3.5f
                nitroLevel = (nitroLevel + 0.14f).coerceAtMost(1f)
                onNitroEvent("NEAR MISS")
            }
        }

        // 4. Player lap finish check
        if (!playerFinished && playerSki.lap > configuredLaps) {
            playerFinished = true
            playerFinishTimeMs = totalRaceTimeMs
            phase = RacePhase.FINISHED
            computeStandings(playerSki)
            onRaceFinished(playerPosition)
        } else {
            computeStandings(playerSki)
        }
    }

    private fun updateAiRacer(r: AiRacer, dt: Float, timeSec: Float, playerScore: Float) {
        val track = TrackRegistry.activeTrack
        val mainLen = track.mainLength.coerceAtLeast(1f)
        // Gentle competitive rubber-banding keeps races thrilling without feeling unfair
        val gap = playerScore - r.totalScore
        val rubber = (gap * 0.18f).coerceIn(-0.08f, 0.14f)
        val baseCruise = 27.5f * (r.skillFactor + rubber)
        val targetSpd = if (r.finished) baseCruise * 0.55f else baseCruise
        r.speed += (targetSpd - r.speed) * (dt * 2.4f).coerceAtMost(1f)

        val stepDist = r.speed * dt
        r.routeDist = wrapDist(r.routeDist + stepDist, mainLen)
        r.lapDist += stepDist
        if (r.lapDist in (mainLen * 0.40f)..(mainLen * 0.78f)) {
            r.passedMidCheckpoint = true
        }
        if (r.lapDist >= mainLen) {
            r.lapDist -= mainLen
            if (r.passedMidCheckpoint && !r.finished) {
                r.passedMidCheckpoint = false
                r.lap += 1
                if (r.lap > configuredLaps) {
                    r.finished = true
                    r.finishTimeMs = totalRaceTimeMs
                }
            }
        }

        r.progress = (r.routeDist / mainLen).coerceIn(0f, 1f)
        r.totalDistance = (r.lap - 1) * mainLen + r.lapDist
        r.totalScore = r.totalDistance / mainLen

        // Sample position on inner Fork shortcut OR main loop (relative to track progress)
        val useForkNow = r.takesFork && track.forkSamples.isNotEmpty() && r.progress in 0.25f..0.64f
        val sample = if (useForkNow) {
            val f = ((r.progress - 0.25f) / 0.39f).coerceIn(0f, 1f)
            val idx = (f * track.forkSamples.lastIndex).toInt().coerceIn(0, track.forkSamples.lastIndex)
            track.forkSamples[idx]
        } else {
            val idx = (r.progress * track.mainSamples.lastIndex).toInt().coerceIn(0, track.mainSamples.lastIndex)
            track.mainSamples[idx]
        }

        val laneScale = if (useForkNow) 0.45f else 1f
        val weave = sin(timeSec * 0.75f + r.id * 1.9f) * 1.8f
        val tx = sample.x + sample.nx * (r.laneOffset * laneScale + weave).coerceIn(-sample.halfWidth + 3.2f, sample.halfWidth - 3.2f)
        val tz = sample.z + sample.nz * (r.laneOffset * laneScale + weave).coerceIn(-sample.halfWidth + 3.2f, sample.halfWidth - 3.2f)

        val dx = tx - r.x
        val dz = tz - r.z
        r.x += dx * (dt * 4.5f).coerceAtMost(1f)
        r.z += dz * (dt * 4.5f).coerceAtMost(1f)

        val desiredYaw = atan2(sample.tx, sample.tz)
        var yawDiff = desiredYaw - r.yawRad
        while (yawDiff > PI.toFloat()) yawDiff -= 2f * PI.toFloat()
        while (yawDiff < -PI.toFloat()) yawDiff += 2f * PI.toFloat()
        r.yawRad += yawDiff * (dt * 6.5f).coerceAtMost(1f)

        // Smooth bank roll & Gerstner wave height + ramp jump airtime!
        val waterY = WavePhysics.sampleHeight(r.x, r.z, timeSec)
        val ramp = track.sampleRamp(r.x, r.z)
        val surfaceY = if (ramp != null) maxOf(waterY, ramp.surfaceY) else waterY
        if (surfaceY + 0.08f > r.y && ramp != null) {
            r.y = surfaceY + 0.08f
            r.vy = r.speed * ramp.slope * 1.1f
            r.isAirborne = false
        } else if (r.y > surfaceY + 0.25f || r.vy > 1.5f) {
            r.isAirborne = true
            r.vy -= 18f * dt
            r.y += r.vy * dt
            if (r.y <= surfaceY + 0.08f) {
                r.y = surfaceY + 0.08f
                r.vy = 0f
                r.isAirborne = false
            }
        } else {
            r.y += (surfaceY + 0.08f - r.y) * (dt * 10f).coerceAtMost(1f)
            r.vy = 0f
            r.isAirborne = false
        }
        val targetRoll = (-yawDiff * 38f).coerceIn(-24f, 24f)
        r.rollDeg += (targetRoll - r.rollDeg) * (dt * 7f).coerceAtMost(1f)
        val targetPitch = if (r.isAirborne) (r.vy * 2f).coerceIn(-16f, 20f) else (4.5f + sin(timeSec * 4f + r.id) * 2.5f)
        r.pitchDeg += (targetPitch - r.pitchDeg) * (dt * 6f).coerceAtMost(1f)
    }

    private fun computeStandings(playerSki: JetSkiPhysics): List<RaceStanding> {
        val list = buildStandings(playerSki)
        val mine = list.firstOrNull { it.isPlayer }
        if (mine != null) playerPosition = mine.position
        return list
    }

    fun buildStandings(playerSki: JetSkiPhysics): List<RaceStanding> {
        val track = TrackRegistry.activeTrack
        val mainLen = track.mainLength.coerceAtLeast(1f)
        val pDist = if (phase == RacePhase.COUNTDOWN) -playerStartBack else playerSki.totalRaceDistance(track)
        val pScore = if (playerFinished) configuredLaps + 10f else (pDist / mainLen)
        val raw = mutableListOf(
            RaceStanding(
                name = "YOU",
                isPlayer = true,
                position = 1,
                lap = playerSki.lap.coerceAtMost(configuredLaps),
                totalScore = pScore,
                finished = playerFinished,
                finishTimeMs = playerFinishTimeMs,
                colorRgb = 0xFF31D5DE.toInt(),
                distanceMeters = pDist
            )
        )
        for (r in rivals) {
            val rDist = r.totalDistance
            raw.add(
                RaceStanding(
                    name = r.name,
                    isPlayer = false,
                    position = 1,
                    lap = r.lap.coerceAtMost(configuredLaps),
                    totalScore = if (r.finished) configuredLaps + 10f else (rDist / mainLen),
                    finished = r.finished,
                    finishTimeMs = r.finishTimeMs,
                    colorRgb = r.colorRgb,
                    isTeammate = r.isTeammate,
                    distanceMeters = rDist
                )
            )
        }
        val sorted = raw.sortedWith(
            compareByDescending<RaceStanding> { it.finished }
                .thenBy { if (it.finished) it.finishTimeMs else Long.MAX_VALUE }
                .thenByDescending { (it.distanceMeters * 10f).roundToLong() }
                .thenBy { if (it.isPlayer) 0 else 1 }
        )
        return sorted.mapIndexed { idx, s -> s.copy(position = idx + 1) }
    }

    fun opponentDots(): List<OpponentMiniDot> = rivals.map {
        OpponentMiniDot(it.x, it.z, it.colorRgb)
    }

    fun hasKickTarget(playerSki: JetSkiPhysics, range: Float = 5.6f): Boolean {
        if (phase != RacePhase.RACING || playerFinished) return false
        return rivals.any { r ->
            hypot(r.x - playerSki.x, r.z - playerSki.z) <= range && abs(r.y - playerSki.y) < 1.8f
        }
    }

    /**
     * Close-range kick button action: knocks the nearest rival sideways with splash & momentum.
     * Returns true if a rival was struck.
     */
    fun attemptKick(playerSki: JetSkiPhysics, range: Float = 5.6f): AiRacer? {
        if (phase != RacePhase.RACING || playerFinished) return null
        var best: AiRacer? = null
        var bestD = range
        for (r in rivals) {
            val d = hypot(r.x - playerSki.x, r.z - playerSki.z)
            if (d < bestD && abs(r.y - playerSki.y) < 1.8f) {
                bestD = d
                best = r
            }
        }
        val target = best ?: return null
        val dx = target.x - playerSki.x
        val dz = target.z - playerSki.z
        val d = hypot(dx, dz).coerceAtLeast(0.01f)
        val nx = dx / d
        val nz = dz / d
        target.x += nx * 3.8f
        target.z += nz * 3.8f
        target.speed *= 0.42f
        target.vy = 4.6f
        target.isAirborne = true
        target.rollDeg = if (nx >= 0f) 28f else -28f
        knockoutCount++
        nitroLevel = (nitroLevel + 0.16f).coerceAtMost(1f)
        onNitroEvent("KICK")
        return target
    }

    /** Records a weapon knockout hit from Push Blast, Homing Shot, or Arena Domain. */
    fun recordCombatKnockout() {
        knockoutCount++
        nitroLevel = (nitroLevel + 0.14f).coerceAtMost(1f)
    }
}
