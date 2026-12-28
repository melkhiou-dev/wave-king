package com.example.game.core

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Reusable pure-Kotlin closed Catmull-Rom track implementation backing tracks #2..#8 and #10.
 * Provides consistent spline queries, shortcut fork routing, launch ramps, obstacles,
 * and normalized mini-map coordinates matching AmazonTrack and VeniceTrack.
 */
class ProceduralRaceTrack(
    override val id: Int,
    override val key: String,
    override val displayTitle: String,
    override val forkBannerLabel: String,
    override val biome: BiomeVisualConfig,
    mainCtrl: List<Triple<Float, Float, Float>>,
    forkCtrl: List<Triple<Float, Float, Float>>,
    rampSpecs: List<Triple<Float, Float, Float>> = listOf(
        Triple(0.18f, 0f, 1.85f),
        Triple(0.46f, 0.22f, 2.05f),
        Triple(0.76f, -0.18f, 1.90f)
    ),
    obstacleSpecs: List<Pair<Float, Float>> = listOf(
        0.12f to -0.35f,
        0.29f to 0.36f,
        0.41f to -0.30f,
        0.58f to 0.32f,
        0.68f to -0.38f,
        0.86f to 0.28f
    ),
    obstacleKind: ObstacleKind = ObstacleKind.BUOY_GOLD,
    subdiv: Int = 14
) : RaceTrack {

    override val mainSamples: List<TrackSample>
    override val forkSamples: List<TrackSample>
    override val mainLength: Float
    override val ramps: List<RampDef>
    override val obstacles: List<ObstacleDef>
    override val startSample: TrackSample

    override val miniMapMain: List<Pair<Float, Float>>
    override val miniMapFork: List<Pair<Float, Float>>
    override val mapMinX: Float
    override val mapSpanX: Float
    override val mapMinZ: Float
    override val mapSpanZ: Float

    init {
        mainSamples = sampleClosedCatmullRom(mainCtrl, subdiv)
        val closingSeg = if (mainSamples.size > 1) {
            hypot(mainSamples.first().x - mainSamples.last().x, mainSamples.first().z - mainSamples.last().z)
        } else 0f
        mainLength = (mainSamples.last().dist + closingSeg).coerceAtLeast(100f)
        forkSamples = sampleOpenCatmullRom(forkCtrl, subdiv)
        startSample = mainSamples.first()

        // Launch ramps positioned cleanly along main loop progress fractions
        ramps = rampSpecs.map { (frac, laneFrac, height) ->
            val targetDist = frac.coerceIn(0.05f, 0.95f) * mainLength
            val s = mainSamples.minByOrNull { kotlin.math.abs(it.dist - targetDist) } ?: startSample
            val offset = (s.halfWidth - 5.5f).coerceAtLeast(0f) * laneFrac
            RampDef(
                x = s.x + s.nx * offset,
                z = s.z + s.nz * offset,
                yawRad = atan2(s.tx, s.tz),
                length = 11.5f,
                width = 6.0f,
                height = height
            )
        }

        // Obstacles positioned off-centerline so clean racing lanes stay wide open
        obstacles = obstacleSpecs.mapIndexed { idx, (frac, laneFrac) ->
            val targetDist = frac.coerceIn(0.06f, 0.94f) * mainLength
            val s = mainSamples.minByOrNull { kotlin.math.abs(it.dist - targetDist) } ?: startSample
            val offset = (s.halfWidth - 4.0f).coerceAtLeast(2f) * laneFrac
            ObstacleDef(
                x = s.x + s.nx * offset,
                z = s.z + s.nz * offset,
                yawRad = atan2(s.tx, s.tz) + (if (idx % 2 == 0) 0.15f else -0.15f),
                radius = if (obstacleKind == ObstacleKind.BUOY_GOLD || obstacleKind == ObstacleKind.BUOY_RED) 1.0f else 1.85f,
                kind = if (idx % 2 == 0) obstacleKind else ObstacleKind.BUOY_RED
            )
        }

        // Mini-map bounding box spanning both main loop and fork
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (s in mainSamples + forkSamples) {
            if (s.x < minX) minX = s.x
            if (s.x > maxX) maxX = s.x
            if (s.z < minZ) minZ = s.z
            if (s.z > maxZ) maxZ = s.z
        }
        val pad = 20f
        mapMinX = minX - pad
        mapMinZ = minZ - pad
        mapSpanX = (maxX - minX + pad * 2f).coerceAtLeast(10f)
        mapSpanZ = (maxZ - minZ + pad * 2f).coerceAtLeast(10f)

        miniMapMain = mainSamples.filterIndexed { i, _ -> i % 2 == 0 }
            .map { ((it.x - mapMinX) / mapSpanX) to ((it.z - mapMinZ) / mapSpanZ) }
        miniMapFork = forkSamples.filterIndexed { i, _ -> i % 2 == 0 }
            .map { ((it.x - mapMinX) / mapSpanX) to ((it.z - mapMinZ) / mapSpanZ) }
    }

    override fun queryCanal(x: Float, z: Float): CanalQuery {
        var bestMain = 0
        var bestMainD = Float.POSITIVE_INFINITY
        for (i in mainSamples.indices) {
            val s = mainSamples[i]
            val dx = x - s.x
            val dz = z - s.z
            val d = dx * dx + dz * dz
            if (d < bestMainD) {
                bestMainD = d
                bestMain = i
            }
        }
        var bestFork = 0
        var bestForkD = Float.POSITIVE_INFINITY
        for (i in forkSamples.indices) {
            val s = forkSamples[i]
            val dx = x - s.x
            val dz = z - s.z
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
        val useFork = forkSamples.isNotEmpty() && forkRatio < mainRatio && sqrt(bestForkD) < forkS.halfWidth + 8f
        val s = if (useFork) forkS else mainS
        val dSq = if (useFork) bestForkD else bestMainD
        val signedOffset = (x - s.x) * s.nx + (z - s.z) * s.nz
        val progress = if (useFork) {
            val frac = bestFork.toFloat() / forkSamples.lastIndex.coerceAtLeast(1)
            0.22f + frac * 0.42f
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

    override fun sampleRamp(x: Float, z: Float): VeniceTrack.RampHit? {
        for (r in ramps) {
            val dx = x - r.x
            val dz = z - r.z
            val fx = sin(r.yawRad)
            val fz = kotlin.math.cos(r.yawRad)
            val rx = kotlin.math.cos(r.yawRad)
            val rz = -sin(r.yawRad)
            val along = dx * fx + dz * fz
            val across = dx * rx + dz * rz
            val halfL = r.length * 0.5f
            val halfW = r.width * 0.5f
            if (along >= -halfL && along <= halfL && across >= -halfW && across <= halfW) {
                val u = (along + halfL) / r.length
                val h = -0.25f + u * (r.height + 0.25f)
                return VeniceTrack.RampHit(h, fx, fz, (r.height + 0.25f) / r.length, u)
            }
        }
        return null
    }

    companion object {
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
                    pts.add(catmull(p0, p1, p2, p3, j.toFloat() / subdiv))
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
                out.add(TrackSample(cur.first, cur.second, tx, tz, -tz, tx, cur.third, dist, isMain = true))
            }
            return out
        }

        private fun sampleOpenCatmullRom(
            ctrl: List<Triple<Float, Float, Float>>,
            subdiv: Int
        ): List<TrackSample> {
            if (ctrl.size < 4) return emptyList()
            val pts = ArrayList<Triple<Float, Float, Float>>((ctrl.size - 3) * subdiv)
            for (i in 1 until ctrl.size - 2) {
                val p0 = ctrl[i - 1]
                val p1 = ctrl[i]
                val p2 = ctrl[i + 1]
                val p3 = ctrl[i + 2]
                for (j in 0 until subdiv) {
                    pts.add(catmull(p0, p1, p2, p3, j.toFloat() / subdiv))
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
    }
}
