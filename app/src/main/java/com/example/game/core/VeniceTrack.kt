package com.example.game.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class TrackSample(
    val x: Float,
    val z: Float,
    val tx: Float, // unit tangent X
    val tz: Float, // unit tangent Z
    val nx: Float, // unit right-hand normal X (pointing right of travel direction)
    val nz: Float, // unit right-hand normal Z
    val halfWidth: Float,
    val dist: Float,
    val isMain: Boolean,
    val skipLeftWall: Boolean = false,
    val skipRightWall: Boolean = false
)

data class RampDef(
    val x: Float,
    val z: Float,
    val yawRad: Float,
    val length: Float,
    val width: Float,
    val height: Float
)

data class ObstacleDef(
    val x: Float,
    val z: Float,
    val yawRad: Float,
    val radius: Float,
    val kind: ObstacleKind
)

enum class ObstacleKind {
    GONDOLA,
    BUOY_RED,
    BUOY_GOLD,
    BRICOLE,
    FALLEN_LOG
}

data class CanalQuery(
    val distSq: Float,
    val signedOffset: Float, // positive = right of centerline
    val halfWidth: Float,
    val tx: Float,
    val tz: Float,
    val nx: Float,
    val nz: Float,
    val centerX: Float,
    val centerZ: Float,
    val progress: Float, // 0..1 around main loop
    val inFork: Boolean
)

/**
 * Venice Grand Canal closed-loop circuit with a navigable fork split/merge around
 * St. Mark's lagoon island, launch ramps, arched bridges, moored gondolas, and buoys.
 */
object VeniceTrack : RaceTrack {
    override val id: Int = 9
    override val key: String = "venice"
    override val displayTitle: String = "GRAND CANAL · VENICE"
    override val forkBannerLabel: String = "INNER CANAL SHORTCUT"
    override val biome: BiomeVisualConfig = BiomeVisualConfig(
        hdriAsset = "hdri/venice.hdr",
        exposure = 0.96f,
        sunDir = floatArrayOf(0.56f, 0.34f, -0.75f),
        sunColor = floatArrayOf(2.15f, 1.72f, 1.24f),
        fogColor = floatArrayOf(0.52f, 0.44f, 0.38f),
        fogDensityMult = 1.0f,
        horizonMist = 0.55f,
        waterDeep = floatArrayOf(0.010f, 0.068f, 0.104f),
        waterMid = floatArrayOf(0.024f, 0.205f, 0.232f),
        waterShallow = floatArrayOf(0.072f, 0.385f, 0.345f),
        foamTint = floatArrayOf(0.84f, 0.87f, 0.88f),
        waveScale = 1.0f,
        rainIntensity = 0f,
        rainWetness = 0.10f,
        wetLine = 1.35f
    )

    override val mainSamples: List<TrackSample>
    override val forkSamples: List<TrackSample>
    override val mainLength: Float
    override val ramps: List<RampDef>
    override val obstacles: List<ObstacleDef>
    val mainBridgeSample: TrackSample
    val forkBridgeSample: TrackSample
    override val startSample: TrackSample
    val islandCenterX: Float
    val islandCenterZ: Float

    // Normalized mini-map coordinates (0..1) cached once for zero-allocation HUD drawing
    override val miniMapMain: List<Pair<Float, Float>>
    override val miniMapFork: List<Pair<Float, Float>>
    override val mapMinX: Float
    override val mapSpanX: Float
    override val mapMinZ: Float
    override val mapSpanZ: Float

    init {
        // Counter-clockwise Grand Canal loop starting heading -Z toward Rialto Arch Bridge
        val mainCtrl = listOf(
            Triple(0f, 36f, 18.5f),
            Triple(0f, -24f, 18.5f),
            Triple(0f, -96f, 18.0f),
            Triple(-26f, -158f, 19.0f),
            Triple(-92f, -198f, 20.5f),
            Triple(-168f, -184f, 20.5f),
            Triple(-208f, -118f, 19.5f),
            Triple(-200f, -38f, 19.0f),
            Triple(-164f, 32f, 19.0f),
            Triple(-112f, 102f, 18.0f),
            Triple(-44f, 128f, 18.0f),
            Triple(12f, 100f, 18.0f)
        )
        val builtMain = sampleClosedCatmullRom(mainCtrl, 16)
        val closingSeg = if (builtMain.size > 1) {
            hypot(builtMain.first().x - builtMain.last().x, builtMain.first().z - builtMain.last().z)
        } else 0f
        mainLength = builtMain.last().dist + closingSeg

        // Inner historic shortcut branch (cuts left-side inside the loop past Campanile & Basilica)
        // Starts seamlessly out of main loop near (-24, -154), rejoins near (-164, 30)
        val forkCtrl = listOf(
            Triple(-12f, -128f, 12.5f),
            Triple(-32f, -150f, 12.0f),
            Triple(-62f, -126f, 11.5f),
            Triple(-88f, -84f, 11.2f),
            Triple(-118f, -40f, 11.2f),
            Triple(-148f, 10f, 12.0f),
            Triple(-162f, 38f, 13.5f),
            Triple(-146f, 68f, 14.0f)
        )
        val rawFork = sampleOpenCatmullRom(forkCtrl, 12)
        // Trim first/last few handles so fork smoothly kisses the main canal walls
        forkSamples = rawFork.subList(8, rawFork.size - 8).mapIndexed { idx, s ->
            val skipEnds = idx < 4 || idx > rawFork.size - 21
            s.copy(skipLeftWall = skipEnds, skipRightWall = skipEnds)
        }

        // Mark main loop segments where the fork opens/merges so quay walls leave wide clean openings
        mainSamples = builtMain.map { s ->
            val inSplitMouth = distToForkEndpoints(s.x, s.z) < 22f
            // Fork branches off the LEFT side of main loop (counter-clockwise => inside is left!)
            s.copy(skipLeftWall = inSplitMouth)
        }

        startSample = mainSamples[findClosestIndex(mainSamples, 0f, 0f)]
        mainBridgeSample = mainSamples[findClosestIndex(mainSamples, 0f, -66f)]
        forkBridgeSample = forkSamples[forkSamples.size / 2]

        // St. Mark's Lagoon Island sits right inside the oval between the fork and outer sweep
        islandCenterX = -142f
        islandCenterZ = -108f

        // 4 juicy floating wooden launch ramps placed cleanly along straights & fork!
        ramps = listOf(
            makeRamp(mainSamples, 0f, -18f, 0f, 9.5f, 5.4f, 2.3f),     // Immediate exciting launch near start!
            makeRamp(mainSamples, -135f, -196f, 4.5f, 10.5f, 5.8f, 2.6f), // Outer lagoon sweep big air!
            makeRamp(mainSamples, -108f, 104f, -3.5f, 9.5f, 5.4f, 2.2f),  // South canal approach ramp!
            makeRamp(forkSamples, -88f, -84f, 0f, 8.2f, 4.6f, 1.9f)       // Inner shortcut jump past Campanile!
        )

        // Obstacles: moored gondolas off-line + red/gold racing apex buoys + Venetian bricole poles
        val obs = mutableListOf<ObstacleDef>()
        // Apex buoys marking main turns & fork split
        for (i in mainSamples.indices step 7) {
            val s = mainSamples[i]
            val side = if ((i / 7) % 2 == 0) 1f else -1f
            if (side < 0f && s.skipLeftWall) continue
            val bx = s.x + s.nx * (s.halfWidth - 3.6f) * side
            val bz = s.z + s.nz * (s.halfWidth - 3.6f) * side
            val kind = if (side > 0f) ObstacleKind.BUOY_RED else ObstacleKind.BUOY_GOLD
            obs.add(ObstacleDef(bx, bz, 0f, 0.9f, kind))
        }
        // Venetian striped bricole poles hugging outer canal quay banks (pure spectacle + edge guide)
        for (i in mainSamples.indices step 11) {
            val s = mainSamples[i]
            if (!s.skipRightWall) {
                obs.add(
                    ObstacleDef(
                        s.x + s.nx * (s.halfWidth - 1.65f),
                        s.z + s.nz * (s.halfWidth - 1.65f),
                        atan2(s.tx, s.tz), 0.7f, ObstacleKind.BRICOLE
                    )
                )
            }
            if (!s.skipLeftWall) {
                obs.add(
                    ObstacleDef(
                        s.x - s.nx * (s.halfWidth - 1.65f),
                        s.z - s.nz * (s.halfWidth - 1.65f),
                        atan2(s.tx, s.tz), 0.7f, ObstacleKind.BRICOLE
                    )
                )
            }
        }
        // Moored gondolas gently placed off the main racing line for authentic Venice atmosphere & dodge fun
        val gondolaSpecs = listOf(
            Triple(0.11f, 9.5f, 0f),
            Triple(0.26f, -10.5f, 0.15f),
            Triple(0.42f, 11.2f, -0.1f),
            Triple(0.58f, -10.0f, 0.12f),
            Triple(0.75f, 9.8f, -0.18f),
            Triple(0.89f, -9.8f, 0.08f)
        )
        for ((t, offset, yawJitter) in gondolaSpecs) {
            val idx = ((t * mainSamples.size).toInt()).coerceIn(0, mainSamples.lastIndex)
            val s = mainSamples[idx]
            obs.add(
                ObstacleDef(
                    s.x + s.nx * offset,
                    s.z + s.nz * offset,
                    atan2(s.tx, s.tz) + yawJitter,
                    1.55f,
                    ObstacleKind.GONDOLA
                )
            )
        }
        obstacles = obs

        // Compute normalized mini-map bounds
        val allPts = mainSamples + forkSamples
        val minX = allPts.minOf { it.x } - 22f
        val maxX = allPts.maxOf { it.x } + 22f
        val minZ = allPts.minOf { it.z } - 22f
        val maxZ = allPts.maxOf { it.z } + 22f
        mapMinX = minX
        mapSpanX = (maxX - minX).coerceAtLeast(1f)
        mapMinZ = minZ
        mapSpanZ = (maxZ - minZ).coerceAtLeast(1f)
        miniMapMain = mainSamples.filterIndexed { i, _ -> i % 2 == 0 }.map {
            ((it.x - mapMinX) / mapSpanX) to ((it.z - mapMinZ) / mapSpanZ)
        }
        miniMapFork = forkSamples.filterIndexed { i, _ -> i % 2 == 0 }.map {
            ((it.x - mapMinX) / mapSpanX) to ((it.z - mapMinZ) / mapSpanZ)
        }
    }

    private fun distToForkEndpoints(x: Float, z: Float): Float {
        val a = forkSamples.first()
        val b = forkSamples.last()
        return minOf(hypot(x - a.x, z - a.z), hypot(x - b.x, z - b.z))
    }

    private fun makeRamp(
        samples: List<TrackSample>,
        targetX: Float, targetZ: Float,
        lateralOffset: Float,
        length: Float, width: Float, height: Float
    ): RampDef {
        val s = samples[findClosestIndex(samples, targetX, targetZ)]
        return RampDef(
            x = s.x + s.nx * lateralOffset,
            z = s.z + s.nz * lateralOffset,
            yawRad = atan2(s.tx, s.tz),
            length = length,
            width = width,
            height = height
        )
    }

    private fun findClosestIndex(list: List<TrackSample>, x: Float, z: Float): Int {
        var best = 0
        var bestD = Float.MAX_VALUE
        for (i in list.indices) {
            val dx = list[i].x - x
            val dz = list[i].z - z
            val d = dx * dx + dz * dz
            if (d < bestD) {
                bestD = d
                best = i
            }
        }
        return best
    }

    /**
     * Evaluates closest canal centerline (checking both Main Loop and Inner Fork shortcut)
     * so wall containment works seamlessly across the split and merge!
     */
    override fun queryCanal(x: Float, z: Float): CanalQuery {
        var bestMain = 0
        var bestMainD = Float.MAX_VALUE
        for (i in mainSamples.indices) {
            val dx = x - mainSamples[i].x
            val dz = z - mainSamples[i].z
            val d = dx * dx + dz * dz
            if (d < bestMainD) {
                bestMainD = d
                bestMain = i
            }
        }
        var bestFork = 0
        var bestForkD = Float.MAX_VALUE
        for (i in forkSamples.indices) {
            val dx = x - forkSamples[i].x
            val dz = z - forkSamples[i].z
            val d = dx * dx + dz * dz
            if (d < bestForkD) {
                bestForkD = d
                bestFork = i
            }
        }
        val mainS = mainSamples[bestMain]
        val forkS = forkSamples[bestFork]
        val mainRatio = sqrt(bestMainD) / mainS.halfWidth
        val forkRatio = sqrt(bestForkD) / forkS.halfWidth
        val useFork = forkRatio < mainRatio && sqrt(bestForkD) < forkS.halfWidth + 8f
        val s = if (useFork) forkS else mainS
        val dSq = if (useFork) bestForkD else bestMainD
        val signedOffset = (x - s.x) * s.nx + (z - s.z) * s.nz
        val progress = if (useFork) {
            // Map fork progress proportionally across the split-to-merge span on main loop
            val frac = bestFork.toFloat() / forkSamples.lastIndex.coerceAtLeast(1)
            0.25f + frac * 0.40f
        } else {
            val along = (x - mainS.x) * mainS.tx + (z - mainS.z) * mainS.tz
            var projDist = mainS.dist + along
            while (projDist < 0f) projDist += mainLength
            while (projDist >= mainLength) projDist -= mainLength
            projDist / mainLength
        }
        return CanalQuery(
            distSq = dSq,
            signedOffset = signedOffset,
            halfWidth = s.halfWidth,
            tx = s.tx,
            tz = s.tz,
            nx = s.nx,
            nz = s.nz,
            centerX = s.x,
            centerZ = s.z,
            progress = progress.coerceIn(0f, 1f),
            inFork = useFork
        )
    }

    /**
     * Checks if world (x, z) is on top of any wooden launch ramp, returning (height, slopeDirX, slopeDirZ, slopeRatio).
     */
    override fun sampleRamp(x: Float, z: Float): RampHit? {
        for (r in ramps) {
            val dx = x - r.x
            val dz = z - r.z
            val fx = sin(r.yawRad)
            val fz = cos(r.yawRad)
            val rx = cos(r.yawRad)
            val rz = -sin(r.yawRad)
            val along = dx * fx + dz * fz
            val across = dx * rx + dz * rz
            val halfL = r.length * 0.5f
            val halfW = r.width * 0.5f
            if (along >= -halfL && along <= halfL && across >= -halfW && across <= halfW) {
                val u = (along + halfL) / r.length
                val h = -0.25f + u * (r.height + 0.25f)
                return RampHit(h, fx, fz, (r.height + 0.25f) / r.length, u)
            }
        }
        return null
    }

    data class RampHit(
        val surfaceY: Float,
        val dirX: Float,
        val dirZ: Float,
        val slope: Float,
        val u: Float
    )

    private fun sampleClosedCatmullRom(
        ctrl: List<Triple<Float, Float, Float>>,
        subdiv: Int
    ): List<TrackSample> {
        val n = ctrl.size
        val pts = ArrayList<Triple<Float, Float, Float>>(n * subdiv)
        for (i in 0 until n) {
            val p0 = ctrl[(i - 1 + n) % n]
            val p1 = ctrl[i]
            val p2 = ctrl[(i + 1) % n]
            val p3 = ctrl[(i + 2) % n]
            for (j in 0 until subdiv) {
                val t = j.toFloat() / subdiv
                pts.add(catmull(p0, p1, p2, p3, t))
            }
        }
        var dist = 0f
        val out = ArrayList<TrackSample>(pts.size)
        for (i in pts.indices) {
            val prev = pts[(i - 1 + pts.size) % pts.size]
            val cur = pts[i]
            val next = pts[(i + 1) % pts.size]
            if (i > 0) dist += hypot(cur.first - prev.first, cur.second - prev.second)
            val dx = next.first - prev.first
            val dz = next.second - prev.second
            val len = hypot(dx, dz).coerceAtLeast(0.0001f)
            val tx = dx / len
            val tz = dz / len
            // Right-hand normal in XZ plane (Y up): forward (tx, tz) => right is (-tz, tx)
            out.add(TrackSample(cur.first, cur.second, tx, tz, -tz, tx, cur.third, dist, isMain = true))
        }
        return out
    }

    private fun sampleOpenCatmullRom(
        ctrl: List<Triple<Float, Float, Float>>,
        subdiv: Int
    ): List<TrackSample> {
        val pts = ArrayList<Triple<Float, Float, Float>>((ctrl.size - 3) * subdiv)
        for (i in 1 until ctrl.size - 2) {
            val p0 = ctrl[i - 1]
            val p1 = ctrl[i]
            val p2 = ctrl[i + 1]
            val p3 = ctrl[i + 2]
            for (j in 0 until subdiv) {
                val t = j.toFloat() / subdiv
                pts.add(catmull(p0, p1, p2, p3, t))
            }
        }
        var dist = 0f
        val out = ArrayList<TrackSample>(pts.size)
        for (i in pts.indices) {
            val prev = pts[maxOf(0, i - 1)]
            val cur = pts[i]
            val next = pts[minOf(pts.lastIndex, i + 1)]
            if (i > 0) dist += hypot(cur.first - prev.first, cur.second - prev.second)
            val dx = next.first - prev.first
            val dz = next.second - prev.second
            val len = hypot(dx, dz).coerceAtLeast(0.0001f)
            val tx = dx / len
            val tz = dz / len
            out.add(TrackSample(cur.first, cur.second, tx, tz, -tz, tx, cur.third, dist, isMain = false))
        }
        return out
    }

    private fun catmull(
        p0: Triple<Float, Float, Float>,
        p1: Triple<Float, Float, Float>,
        p2: Triple<Float, Float, Float>,
        p3: Triple<Float, Float, Float>,
        t: Float
    ): Triple<Float, Float, Float> {
        val t2 = t * t
        val t3 = t2 * t
        fun interp(a: Float, b: Float, c: Float, d: Float): Float =
            0.5f * ((2f * b) + (-a + c) * t + (2f * a - 5f * b + 4f * c - d) * t2 + (-a + 3f * b - 3f * c + d) * t3)
        return Triple(
            interp(p0.first, p1.first, p2.first, p3.first),
            interp(p0.second, p1.second, p2.second, p3.second),
            interp(p0.third, p1.third, p2.third, p3.third)
        )
    }

    fun normalizeYawDeg(yawRad: Float): Float = (yawRad * 180.0 / PI).toFloat()
}
