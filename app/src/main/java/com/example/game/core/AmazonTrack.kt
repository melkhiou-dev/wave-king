package com.example.game.core

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

enum class WildlifeKind {
    SNAKE_HANGING,
    SNAKE_SWIMMING,
    CAIMAN,
    PARROT
}

data class WildlifeAnchor(
    val id: Int,
    val kind: WildlifeKind,
    val baseX: Float,
    val baseY: Float,
    val baseZ: Float,
    val tx: Float,
    val tz: Float,
    val nx: Float,
    val nz: Float,
    val halfWidth: Float,
    val phase: Float,
    val scale: Float
)

/**
 * Track #1: Amazon Rainforest River.
 * Wide winding muddy tannin river with a shaded tributary fork shortcut, mossy fallen logs,
 * wooden launch ramps, hanging/swimming anacondas, caimans, and overhead macaw parrots.
 */
object AmazonTrack : RaceTrack {
    override val id: Int = 1
    override val key: String = "amazon"
    override val displayTitle: String = "AMAZON RIVER"
    override val forkBannerLabel: String = "TRIBUTARY SHORTCUT"

    override val biome: BiomeVisualConfig = BiomeVisualConfig(
        hdriAsset = "hdri/amazon.hdr",
        exposure = 0.95f,
        sunDir = floatArrayOf(0.42f, 0.56f, -0.71f),
        sunColor = floatArrayOf(1.88f, 1.80f, 1.56f), // Filtered rainforest sunlight with crisp contrast
        fogColor = floatArrayOf(0.32f, 0.38f, 0.33f), // Subtle misty jungle river haze
        fogDensityMult = 1.12f,
        horizonMist = 0.62f,
        waterDeep = floatArrayOf(0.038f, 0.029f, 0.014f),    // Deep muddy brown-olive river
        waterMid = floatArrayOf(0.095f, 0.068f, 0.032f),     // Silt-rich tannin brown
        waterShallow = floatArrayOf(0.165f, 0.125f, 0.058f), // Warm amber-olive shallows
        foamTint = floatArrayOf(0.68f, 0.64f, 0.54f),        // Natural creamy river foam
        waveScale = 0.72f,
        rainIntensity = 0.92f,
        rainWetness = 0.86f,
        wetLine = 2.0f
    )

    override val mainSamples: List<TrackSample>
    override val forkSamples: List<TrackSample>
    override val mainLength: Float
    override val ramps: List<RampDef>
    override val obstacles: List<ObstacleDef>
    override val startSample: TrackSample
    val wildlifeAnchors: List<WildlifeAnchor>
    val archBranchSamples: List<TrackSample>

    override val miniMapMain: List<Pair<Float, Float>>
    override val miniMapFork: List<Pair<Float, Float>>
    override val mapMinX: Float
    override val mapSpanX: Float
    override val mapMinZ: Float
    override val mapSpanZ: Float

    init {
        // Sweeping organic Amazon basin S-bends heading -Z from start line
        val mainCtrl = listOf(
            Triple(0f, 38f, 22.0f),
            Triple(4f, -28f, 21.5f),
            Triple(-26f, -96f, 20.5f),
            Triple(-82f, -148f, 22.0f),
            Triple(-142f, -172f, 23.0f),
            Triple(-216f, -138f, 21.5f),
            Triple(-242f, -66f, 20.5f),
            Triple(-208f, 12f, 22.0f),
            Triple(-148f, 62f, 20.5f),
            Triple(-92f, 118f, 21.0f),
            Triple(-22f, 134f, 21.5f),
            Triple(22f, 94f, 21.5f)
        )
        val builtMain = sampleClosedCatmullRom(mainCtrl, 16)
        val closingSeg = if (builtMain.size > 1) {
            hypot(builtMain.first().x - builtMain.last().x, builtMain.first().z - builtMain.last().z)
        } else 0f
        mainLength = builtMain.last().dist + closingSeg

        // Shaded tributary shortcut weaving through overhanging jungle canopy
        val forkCtrl = listOf(
            Triple(-62f, -130f, 13.5f),
            Triple(-88f, -138f, 12.8f),
            Triple(-118f, -96f, 12.2f),
            Triple(-148f, -48f, 12.2f),
            Triple(-168f, -2f, 12.5f),
            Triple(-166f, 44f, 13.2f),
            Triple(-146f, 64f, 14.0f),
            Triple(-122f, 88f, 14.5f)
        )
        val rawFork = sampleOpenCatmullRom(forkCtrl, 12)
        forkSamples = rawFork.subList(7, rawFork.size - 7).mapIndexed { idx, s ->
            val skipEnds = idx < 4 || idx > rawFork.size - 19
            s.copy(skipLeftWall = skipEnds, skipRightWall = skipEnds)
        }

        mainSamples = builtMain.map { s ->
            val inMouth = distToForkEndpoints(s.x, s.z) < 25f
            s.copy(skipLeftWall = inMouth)
        }

        startSample = mainSamples[findClosestIndex(mainSamples, 0f, 0f)]

        // 4 weathered mossy timber ramps nestled organically across the river
        ramps = listOf(
            makeRamp(mainSamples, -4f, -34f, 0f, 9.8f, 5.6f, 2.2f),
            makeRamp(mainSamples, -182f, -160f, 4.5f, 10.6f, 5.8f, 2.5f),
            makeRamp(mainSamples, -90f, 118f, -3.5f, 9.6f, 5.4f, 2.1f),
            makeRamp(forkSamples, -148f, -48f, 0f, 8.6f, 4.8f, 1.9f)
        )

        // Fallen mossy logs drifting near edges & shallow sandbars
        val obs = mutableListOf<ObstacleDef>()
        val logSpecs = listOf(
            Triple(0.08f, 11.8f, 0.45f),
            Triple(0.19f, -12.0f, -0.35f),
            Triple(0.31f, 12.6f, 0.55f),
            Triple(0.45f, -11.5f, 0.25f),
            Triple(0.58f, 11.2f, -0.48f),
            Triple(0.71f, -12.4f, 0.35f),
            Triple(0.84f, 12.0f, -0.25f),
            Triple(0.93f, -11.0f, 0.40f)
        )
        for ((t, off, yawAdd) in logSpecs) {
            val s = mainSamples[(t * mainSamples.size).toInt().coerceIn(0, mainSamples.lastIndex)]
            obs.add(
                ObstacleDef(
                    x = s.x + s.nx * off,
                    z = s.z + s.nz * off,
                    yawRad = atan2(s.tx, s.tz) + yawAdd,
                    radius = 1.65f,
                    kind = ObstacleKind.FALLEN_LOG
                )
            )
        }
        // Subtle red/gold floating race marker buoys on outer bends so sightlines remain readable
        for (i in mainSamples.indices step 14) {
            val s = mainSamples[i]
            val side = if ((i / 14) % 2 == 0) 1f else -1f
            if (side < 0f && s.skipLeftWall) continue
            obs.add(
                ObstacleDef(
                    x = s.x + s.nx * (s.halfWidth - 3.5f) * side,
                    z = s.z + s.nz * (s.halfWidth - 3.5f) * side,
                    yawRad = 0f,
                    radius = 0.85f,
                    kind = if (side > 0f) ObstacleKind.BUOY_RED else ObstacleKind.BUOY_GOLD
                )
            )
        }
        obstacles = obs

        // Overhanging branches holding hanging anacondas & liana vines
        val branchIndices = listOf(14, 48, 86, 128, 162)
        archBranchSamples = branchIndices.map { mainSamples[it % mainSamples.size] }

        // Animated realistic Amazon wildlife (NO blood; warning indicator before close approach!)
        val wList = mutableListOf<WildlifeAnchor>()
        var wid = 0
        // 5 large hanging anacondas coiled down from overhanging branches across bends
        for ((i, s) in archBranchSamples.withIndex()) {
            val side = if (i % 2 == 0) 1f else -1f
            val hangX = s.x + s.nx * (s.halfWidth * 0.28f * side)
            val hangZ = s.z + s.nz * (s.halfWidth * 0.28f * side)
            wList.add(
                WildlifeAnchor(
                    id = wid++, kind = WildlifeKind.SNAKE_HANGING,
                    baseX = hangX, baseY = 5.4f, baseZ = hangZ,
                    tx = s.tx, tz = s.tz, nx = s.nx, nz = s.nz,
                    halfWidth = s.halfWidth, phase = i * 1.37f, scale = 1.05f + (i % 2) * 0.22f
                )
            )
        }
        // 4 swimming giant anacondas crossing the muddy river sinusoidally
        for ((i, frac) in listOf(0.14f, 0.37f, 0.62f, 0.86f).withIndex()) {
            val s = mainSamples[(frac * mainSamples.size).toInt().coerceIn(0, mainSamples.lastIndex)]
            wList.add(
                WildlifeAnchor(
                    id = wid++, kind = WildlifeKind.SNAKE_SWIMMING,
                    baseX = s.x, baseY = 0.08f, baseZ = s.z,
                    tx = s.tx, tz = s.tz, nx = s.nx, nz = s.nz,
                    halfWidth = s.halfWidth - 4.0f, phase = i * 1.9f, scale = 1.15f
                )
            )
        }
        // 6 armored caimans patrolling low along the muddy river edges & tributary
        for ((i, frac) in listOf(0.06f, 0.24f, 0.42f, 0.54f, 0.76f, 0.91f).withIndex()) {
            val s = mainSamples[(frac * mainSamples.size).toInt().coerceIn(0, mainSamples.lastIndex)]
            val side = if (i % 2 == 0) 1f else -1f
            wList.add(
                WildlifeAnchor(
                    id = wid++, kind = WildlifeKind.CAIMAN,
                    baseX = s.x + s.nx * (s.halfWidth * 0.48f * side),
                    baseY = 0.05f,
                    baseZ = s.z + s.nz * (s.halfWidth * 0.48f * side),
                    tx = s.tx, tz = s.tz, nx = s.nx, nz = s.nz,
                    halfWidth = s.halfWidth - 4.5f, phase = i * 2.1f, scale = 1.0f + (i % 3) * 0.14f
                )
            )
        }
        val forkMid = forkSamples[forkSamples.size / 2]
        wList.add(
            WildlifeAnchor(
                id = wid++, kind = WildlifeKind.CAIMAN,
                baseX = forkMid.x, baseY = 0.05f, baseZ = forkMid.z,
                tx = forkMid.tx, tz = forkMid.tz, nx = forkMid.nx, nz = forkMid.nz,
                halfWidth = forkMid.halfWidth - 3.0f, phase = 0.8f, scale = 1.12f
            )
        )
        // 10 macaw parrots soaring in small flocks above the misty canopy
        for (i in 0 until 10) {
            val s = mainSamples[((i * 0.10f) * mainSamples.size).toInt() % mainSamples.size]
            wList.add(
                WildlifeAnchor(
                    id = wid++, kind = WildlifeKind.PARROT,
                    baseX = s.x, baseY = 12.5f + (i % 3) * 2.4f, baseZ = s.z,
                    tx = s.tx, tz = s.tz, nx = s.nx, nz = s.nz,
                    halfWidth = s.halfWidth * 1.4f, phase = i * 0.9f, scale = 1.0f
                )
            )
        }
        wildlifeAnchors = wList

        val allPts = mainSamples + forkSamples
        val minX = allPts.minOf { it.x } - 28f
        val maxX = allPts.maxOf { it.x } + 28f
        val minZ = allPts.minOf { it.z } - 28f
        val maxZ = allPts.maxOf { it.z } + 28f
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
            val fx = kotlin.math.sin(r.yawRad)
            val fz = kotlin.math.cos(r.yawRad)
            val rx = kotlin.math.cos(r.yawRad)
            val rz = -kotlin.math.sin(r.yawRad)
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
