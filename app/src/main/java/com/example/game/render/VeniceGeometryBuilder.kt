package com.example.game.render

import com.example.game.core.ObstacleKind
import com.example.game.core.TrackSample
import com.example.game.core.VeniceTrack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Builds the entire spectacular Venice Grand Canal 3D scene as batched GPU meshes:
 * - Stone quay walls & fondamente walkways along both main canal and inner fork
 * - 4 distinct batches of multi-story Venetian palazzos with Gothic windows & terracotta roofs
 * - Grand Rialto-inspired arched marble bridge & historic inner fork footbridge
 * - St. Mark's Lagoon Island: Campanile bell tower & Byzantine gilded-domed Basilica
 * - Start/Finish racing gantry banner arch
 * - Floating wooden launch ramps with chevron markings
 * - Moored gondolas, striped Venetian bricole poles, and floating buoys
 */
class VeniceSceneMeshes(textures: TextureBundle) {
    data class Batch(
        val mesh: GpuMesh,
        val textureId: Int,
        val metallic: Float = 0f,
        val useTexture: Boolean = true
    )

    val batches: List<Batch>

    init {
        val stoneBuilder = MeshBuilder(16384, 8192)
        val roofBuilder = MeshBuilder(8192, 4096)
        val woodBuilder = MeshBuilder(4096, 2048)
        val bricoleBuilder = MeshBuilder(4096, 2048)
        val solidBuilder = MeshBuilder(8192, 4096)
        val goldBuilder = MeshBuilder(4096, 2048)
        val palazzoBuilders = Array(4) { MeshBuilder(8192, 4096) }

        val rng = Random(4201)

        // 1. Continuous stone quay walls & walkways lining both main loop and inner fork
        buildQuayWalls(stoneBuilder, VeniceTrack.mainSamples, closed = true)
        buildQuayWalls(stoneBuilder, VeniceTrack.forkSamples, closed = false)

        // 2. Venetian Palazzos hugging both canal banks (skipping fork openings & island overlap)
        placePalazzosAlong(palazzoBuilders, roofBuilder, solidBuilder, VeniceTrack.mainSamples, rng, step = 4, isMain = true)
        placePalazzosAlong(palazzoBuilders, roofBuilder, solidBuilder, VeniceTrack.forkSamples, rng, step = 5, isMain = false)

        // 3. St. Mark's Lagoon Island right inside the fork split!
        buildStMarksIsland(stoneBuilder, solidBuilder, roofBuilder, goldBuilder, VeniceTrack.islandCenterX, VeniceTrack.islandCenterZ)

        // 4. Grand Rialto-inspired Arch Bridge over the main Grand Canal
        buildRialtoBridge(stoneBuilder, roofBuilder, solidBuilder, VeniceTrack.mainBridgeSample)

        // 5. Historic Low Stone Footbridge across the narrow inner Fork shortcut
        buildForkFootbridge(stoneBuilder, solidBuilder, VeniceTrack.forkBridgeSample)

        // 6. Start/Finish Venetian Racing Arch Gate
        buildStartGate(solidBuilder, goldBuilder, VeniceTrack.startSample)

        // 7. Floating Wooden Launch Ramps
        for (ramp in VeniceTrack.ramps) {
            buildLaunchRamp(woodBuilder, solidBuilder, ramp.x, ramp.z, ramp.yawRad, ramp.length, ramp.width, ramp.height)
        }

        // 8. Obstacles: moored gondolas, striped bricole pilings, and apex buoys
        for (o in VeniceTrack.obstacles) {
            when (o.kind) {
                ObstacleKind.BRICOLE -> addCylinder(
                    bricoleBuilder, o.x, -0.5f, o.z, 0.34f, 0.28f, 4.4f, 8,
                    1f, 1f, 1f, 0.82f
                )
                ObstacleKind.BUOY_RED -> buildBuoy(solidBuilder, o.x, o.z, 0.88f, 0.20f, 0.16f)
                ObstacleKind.BUOY_GOLD -> buildBuoy(solidBuilder, o.x, o.z, 0.96f, 0.72f, 0.22f)
                ObstacleKind.GONDOLA -> buildGondola(solidBuilder, goldBuilder, o.x, o.z, o.yawRad)
                ObstacleKind.FALLEN_LOG -> {}
            }
        }

        val attribs = intArrayOf(3, 3, 2, 4) // pos, normal, uv, color+roughness
        val list = mutableListOf<Batch>()
        for (i in 0..3) {
            list.add(Batch(palazzoBuilders[i].build(attribs), textures.palazzoTextures[i], metallic = 0.04f))
        }
        list.add(Batch(stoneBuilder.build(attribs), textures.stoneQuayTex, metallic = 0.05f))
        list.add(Batch(roofBuilder.build(attribs), textures.roofTileTex, metallic = 0.02f))
        list.add(Batch(woodBuilder.build(attribs), textures.rampWoodTex, metallic = 0.06f))
        list.add(Batch(bricoleBuilder.build(attribs), textures.bricoleStripeTex, metallic = 0.04f))
        list.add(Batch(solidBuilder.build(attribs), 0, metallic = 0.12f, useTexture = false))
        list.add(Batch(goldBuilder.build(attribs), 0, metallic = 0.88f, useTexture = false))
        batches = list
    }

    fun release() {
        for (b in batches) b.mesh.release()
    }

    private fun buildQuayWalls(b: MeshBuilder, samples: List<TrackSample>, closed: Boolean) {
        val count = if (closed) samples.size else samples.size - 1
        for (i in 0 until count) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % samples.size]
            val segLen = hypot(s1.x - s0.x, s1.z - s0.z)
            val prev = if (i > 0 || closed) samples[(i - 1 + samples.size) % samples.size] else null
            val next = if (i + 2 < samples.size || closed) samples[(i + 2) % samples.size] else null

            val drawR = !s0.skipRightWall && !s1.skipRightWall
            val drawL = !s0.skipLeftWall && !s1.skipLeftWall
            if (drawR) {
                emitQuaySegment(b, s0, s1, side = 1f, segLen)
                if (prev != null && prev.skipRightWall) emitQuayEndCap(b, s0, side = 1f, faceForward = false)
                if (next != null && next.skipRightWall) emitQuayEndCap(b, s1, side = 1f, faceForward = true)
            }
            if (drawL) {
                emitQuaySegment(b, s0, s1, side = -1f, segLen)
                if (prev != null && prev.skipLeftWall) emitQuayEndCap(b, s0, side = -1f, faceForward = false)
                if (next != null && next.skipLeftWall) emitQuayEndCap(b, s1, side = -1f, faceForward = true)
            }
        }
    }

    private fun emitQuayEndCap(b: MeshBuilder, s: TrackSample, side: Float, faceForward: Boolean) {
        val w = s.halfWidth + 0.5f
        val quayDepth = 12.0f
        val topY = 1.45f
        val botY = -2.4f
        val xi = s.x + s.nx * w * side
        val zi = s.z + s.nz * w * side
        val xo = s.x + s.nx * (w + quayDepth) * side
        val zo = s.z + s.nz * (w + quayDepth) * side
        val sign = if (faceForward) 1f else -1f
        addQuad(
            b,
            xi, botY, zi, 0f, 1f,
            xo, botY, zo, 2.2f, 1f,
            xo, topY, zo, 2.2f, 0f,
            xi, topY, zi, 0f, 0f,
            s.tx * sign, 0f, s.tz * sign,
            0.88f, 0.85f, 0.78f, 0.84f
        )
    }

    private fun emitQuaySegment(b: MeshBuilder, s0: TrackSample, s1: TrackSample, side: Float, segLen: Float) {
        val w0 = s0.halfWidth + 0.5f
        val w1 = s1.halfWidth + 0.5f
        val quayDepth = 12.0f
        val topY = 1.45f
        val wetY = 0.42f
        val botY = -2.4f
        val x0i = s0.x + s0.nx * w0 * side
        val z0i = s0.z + s0.nz * w0 * side
        val x1i = s1.x + s1.nx * w1 * side
        val z1i = s1.z + s1.nz * w1 * side

        val x0o = s0.x + s0.nx * (w0 + quayDepth) * side
        val z0o = s0.z + s0.nz * (w0 + quayDepth) * side
        val x1o = s1.x + s1.nx * (w1 + quayDepth) * side
        val z1o = s1.z + s1.nz * (w1 + quayDepth) * side

        val nInX = -s0.nx * side
        val nInZ = -s0.nz * side
        val uLen = segLen * 0.25f

        // Lower wet algae-stained stone seawall dipping deep below waves
        addQuad(
            b,
            x0i, botY, z0i, 0f, 1f,
            x1i, botY, z1i, uLen, 1f,
            x1i, wetY, z1i, uLen, 0.35f,
            x0i, wetY, z0i, 0f, 0.35f,
            nInX, 0f, nInZ,
            0.54f, 0.58f, 0.50f, 0.28f
        )
        // Upper dry Istrian limestone seawall facing canal
        addQuad(
            b,
            x0i, wetY, z0i, 0f, 0.35f,
            x1i, wetY, z1i, uLen, 0.35f,
            x1i, topY, z1i, uLen, 0f,
            x0i, topY, z0i, 0f, 0f,
            nInX, 0f, nInZ,
            0.95f, 0.92f, 0.86f, 0.82f
        )
        // Wide paved fondamenta walkway
        addQuad(
            b,
            x0i, topY, z0i, 0f, 0f,
            x1i, topY, z1i, uLen, 0f,
            x1o, topY, z1o, uLen, 2.8f,
            x0o, topY, z0o, 0f, 2.8f,
            0f, 1f, 0f,
            0.96f, 0.93f, 0.88f, 0.78f
        )
    }

    private fun placePalazzosAlong(
        palazzos: Array<MeshBuilder>,
        roofs: MeshBuilder,
        solids: MeshBuilder,
        samples: List<TrackSample>,
        rng: Random,
        step: Int,
        isMain: Boolean
    ) {
        val count = samples.size
        for (i in 0 until count step step) {
            val s = samples[i]
            val angle = kotlin.math.atan2(s.tx, s.tz)
            for (side in intArrayOf(-1, 1)) {
                if (side == -1 && s.skipLeftWall) continue
                if (side == 1 && s.skipRightWall) continue
                // Leave visual space around main start/Rialto bridge piers & island center
                if (isMain && kotlin.math.hypot(s.x - VeniceTrack.mainBridgeSample.x, s.z - VeniceTrack.mainBridgeSample.z) < 11f) continue

                val setback = s.halfWidth + 5.8f + rng.nextFloat() * 1.4f
                val bx = s.x + s.nx * setback * side
                val bz = s.z + s.nz * setback * side
                // Keep fork opening & island Basilica plaza unobstructed
                if (hypot(bx - VeniceTrack.islandCenterX, bz - VeniceTrack.islandCenterZ) < 28f) continue

                // Skip if building would accidentally sit inside the opposite branch's water!
                val check = VeniceTrack.queryCanal(bx, bz)
                if (kotlin.math.sqrt(check.distSq) < check.halfWidth + 2.5f) continue

                val w = (if (isMain) 12.5f else 9.8f) + rng.nextFloat() * 5.0f
                val d = 9.5f + rng.nextFloat() * 4.5f
                val h = 11.5f + rng.nextFloat() * 9.5f
                val pIdx = rng.nextInt(4)
                val shade = 0.88f + rng.nextFloat() * 0.16f
                val rotY = angle + (if (side == 1) -PI.toFloat() / 2f else PI.toFloat() / 2f)

                addOrientedBox(
                    palazzos[pIdx], bx, 1.3f + h * 0.5f, bz, w, h, d, rotY,
                    shade, shade * 0.98f, shade * 0.94f, 0.78f,
                    uvScaleX = w / 11f, uvScaleY = h / 12f
                )
                // Terracotta pitched/stepped roof cap
                addOrientedBox(
                    roofs, bx, 1.3f + h + 0.85f, bz, w + 0.9f, 1.7f, d + 0.9f, rotY,
                    0.96f, 0.88f, 0.84f, 0.88f,
                    uvScaleX = w / 4f, uvScaleY = d / 4f
                )
                // Subtle Istrian marble parapet cornice band
                addOrientedBox(
                    solids, bx, 1.3f + h + 0.05f, bz, w + 0.6f, 0.55f, d + 0.6f, rotY,
                    0.88f, 0.84f, 0.76f, 0.62f
                )
                // Projecting canal-facing 3D stone balcony & balustrade on piano nobile
                val inX = -s.nx * side
                val inZ = -s.nz * side
                val balcDist = d * 0.5f + 0.52f
                val balcY = 1.3f + h * 0.44f
                addOrientedBox(
                    solids, bx + inX * balcDist, balcY, bz + inZ * balcDist,
                    w * 0.46f, 0.28f, 1.15f, rotY,
                    0.90f, 0.86f, 0.78f, 0.64f
                )
                addOrientedBox(
                    solids, bx + inX * (balcDist + 0.45f), balcY + 0.56f, bz + inZ * (balcDist + 0.45f),
                    w * 0.46f, 0.88f, 0.18f, rotY,
                    0.84f, 0.80f, 0.72f, 0.60f
                )
            }
        }
    }

    private fun buildStMarksIsland(
        stone: MeshBuilder,
        solid: MeshBuilder,
        roof: MeshBuilder,
        gold: MeshBuilder,
        cx: Float,
        cz: Float
    ) {
        // Grand stone piazza plinth rising gracefully from the lagoon
        addCylinder(stone, cx, -1.6f, cz, 28f, 26f, 3.2f, 20, 0.95f, 0.92f, 0.86f, 0.75f)
        // Campanile Bell Tower (iconic towering Venetian terracotta spire visible from EVERY turn!)
        val tx = cx + 10f
        val tz = cz + 6f
        addOrientedBox(solid, tx, 18.5f, tz, 7.6f, 34f, 7.6f, 0.25f, 0.70f, 0.34f, 0.24f, 0.82f)
        // White Istrian marble belfry gallery near top
        addOrientedBox(solid, tx, 38.5f, tz, 8.2f, 6.2f, 8.2f, 0.25f, 0.92f, 0.89f, 0.82f, 0.52f)
        // Attic plinth
        addOrientedBox(solid, tx, 43.2f, tz, 7.8f, 3.4f, 7.8f, 0.25f, 0.76f, 0.64f, 0.48f, 0.68f)
        // Soaring golden-terracotta pyramidal spire
        addPyramid(gold, tx, 44.9f, tz, 4.1f, 12.5f, 4, 0.94f, 0.76f, 0.32f, 0.26f)

        // Byzantine Basilica dome cluster next to the Campanile
        val bx = cx - 6f
        val bz = cz - 5f
        addOrientedBox(solid, bx, 6.8f, bz, 22f, 10.6f, 16f, 0.25f, 0.88f, 0.82f, 0.72f, 0.62f)
        addOrientedBox(roof, bx, 12.5f, bz, 22.8f, 1.2f, 16.8f, 0.25f, 0.82f, 0.70f, 0.64f, 0.80f)
        // Central grand Byzantine dome + 2 flanking domes
        addDome(gold, bx, 13.0f, bz, 5.6f, 6.8f, 14, 0.86f, 0.74f, 0.42f, 0.28f)
        addDome(solid, bx - 7.0f, 13.0f, bz, 3.6f, 4.5f, 12, 0.36f, 0.56f, 0.52f, 0.42f)
        addDome(solid, bx + 7.0f, 13.0f, bz, 3.6f, 4.5f, 12, 0.36f, 0.56f, 0.52f, 0.42f)
    }

    private fun buildRialtoBridge(stone: MeshBuilder, roof: MeshBuilder, solid: MeshBuilder, s: TrackSample) {
        val yaw = kotlin.math.atan2(s.tx, s.tz)
        val span = s.halfWidth * 2.25f
        val archSteps = 12
        val halfW = 5.4f

        // Graceful stepped stone arch curving high over the Grand Canal
        for (i in 0 until archSteps) {
            val t0 = -0.5f + i.toFloat() / archSteps
            val t1 = -0.5f + (i + 1).toFloat() / archSteps
            val tm = (t0 + t1) * 0.5f
            val h = 1.4f + cos(tm * PI.toFloat()) * 6.8f
            val localX = tm * span
            val segW = span / archSteps + 0.35f
            val wx = s.x + s.nx * localX
            val wz = s.z + s.nz * localX
            // Bridge deck slab
            addOrientedBox(stone, wx, h, wz, segW, 1.55f, halfW * 2f, yaw, 0.96f, 0.93f, 0.86f, 0.65f)
            // Twin side balustrades
            addOrientedBox(solid, wx + s.tx * (halfW - 0.3f), h + 1.25f, wz + s.tz * (halfW - 0.3f), segW, 1.15f, 0.55f, yaw, 0.92f, 0.88f, 0.80f, 0.58f)
            addOrientedBox(solid, wx - s.tx * (halfW - 0.3f), h + 1.25f, wz - s.tz * (halfW - 0.3f), segW, 1.15f, 0.55f, yaw, 0.92f, 0.88f, 0.80f, 0.58f)
        }
        // Iconic central Rialto portico arcade + terracotta gable roof!
        addOrientedBox(solid, s.x, 10.6f, s.z, 11.2f, 4.4f, halfW * 1.9f, yaw, 0.94f, 0.90f, 0.82f, 0.58f)
        addOrientedBox(roof, s.x, 13.6f, s.z, 12.2f, 1.7f, halfW * 2.08f, yaw, 0.95f, 0.85f, 0.80f, 0.82f)
        // Massive marble abutments on both banks
        for (side in intArrayOf(-1, 1)) {
            val ax = s.x + s.nx * (s.halfWidth + 2.2f) * side
            val az = s.z + s.nz * (s.halfWidth + 2.2f) * side
            addOrientedBox(stone, ax, 2.8f, az, 6.2f, 6.2f, halfW * 2.2f, yaw, 0.94f, 0.90f, 0.82f, 0.72f)
        }
    }

    private fun buildForkFootbridge(stone: MeshBuilder, solid: MeshBuilder, s: TrackSample) {
        val yaw = kotlin.math.atan2(s.tx, s.tz)
        val span = s.halfWidth * 2.25f
        val archSteps = 10
        for (i in 0 until archSteps) {
            val tm = -0.5f + (i + 0.5f) / archSteps
            val h = 1.4f + cos(tm * PI.toFloat()) * 4.5f
            val wx = s.x + s.nx * (tm * span)
            val wz = s.z + s.nz * (tm * span)
            addOrientedBox(stone, wx, h, wz, span / archSteps + 0.25f, 0.95f, 4.2f, yaw, 0.92f, 0.88f, 0.80f, 0.72f)
            addOrientedBox(solid, wx + s.tx * 1.9f, h + 0.85f, wz + s.tz * 1.9f, span / archSteps + 0.25f, 0.85f, 0.35f, yaw, 0.88f, 0.82f, 0.74f, 0.62f)
            addOrientedBox(solid, wx - s.tx * 1.9f, h + 0.85f, wz - s.tz * 1.9f, span / archSteps + 0.25f, 0.85f, 0.35f, yaw, 0.88f, 0.82f, 0.74f, 0.62f)
        }
    }

    private fun buildStartGate(solid: MeshBuilder, gold: MeshBuilder, s: TrackSample) {
        val yaw = kotlin.math.atan2(s.tx, s.tz)
        val span = s.halfWidth * 2f - 1.2f
        for (side in intArrayOf(-1, 1)) {
            val px = s.x + s.nx * (span * 0.5f) * side
            val pz = s.z + s.nz * (span * 0.5f) * side
            addOrientedBox(solid, px, 5.2f, pz, 1.5f, 11.2f, 1.5f, yaw, 0.10f, 0.16f, 0.22f, 0.35f)
            addOrientedBox(gold, px, 10.6f, pz, 1.75f, 0.8f, 1.75f, yaw, 0.95f, 0.76f, 0.30f, 0.22f)
        }
        // Overhead Venetian crimson & gold banner beam
        addOrientedBox(solid, s.x, 9.8f, s.z, span + 1.8f, 1.6f, 1.2f, yaw, 0.78f, 0.16f, 0.16f, 0.42f)
        addOrientedBox(gold, s.x, 10.7f, s.z, span + 2.0f, 0.35f, 1.4f, yaw, 0.96f, 0.78f, 0.32f, 0.20f)
        addOrientedBox(gold, s.x, 8.9f, s.z, span + 2.0f, 0.32f, 1.4f, yaw, 0.96f, 0.78f, 0.32f, 0.20f)
    }

    private fun buildLaunchRamp(
        wood: MeshBuilder,
        solid: MeshBuilder,
        x: Float, z: Float, yawRad: Float,
        length: Float, width: Float, height: Float
    ) {
        val fx = sin(yawRad)
        val fz = cos(yawRad)
        val rx = cos(yawRad)
        val rz = -sin(yawRad)
        val hl = length * 0.5f
        val hw = width * 0.5f
        val bot = -0.35f

        val pBLx = x - fx * hl - rx * hw; val pBLz = z - fz * hl - rz * hw
        val pBRx = x - fx * hl + rx * hw; val pBRz = z - fz * hl + rz * hw
        val pTLx = x + fx * hl - rx * hw; val pTLz = z + fz * hl - rz * hw
        val pTRx = x + fx * hl + rx * hw; val pTRz = z + fz * hl + rz * hw

        // Sloped deck normal
        val lenN = hypot(height + 0.25f, length)
        val upY = length / lenN
        val upF = -(height + 0.25f) / lenN
        addQuad(
            wood,
            pBLx, -0.25f, pBLz, 0f, 1f,
            pBRx, -0.25f, pBRz, 1f, 1f,
            pTRx, height, pTRz, 1f, 0f,
            pTLx, height, pTLz, 0f, 0f,
            fx * upF, upY, fz * upF,
            1f, 1f, 1f, 0.72f
        )
        // Side wedges
        addTri(solid, pBLx, bot, pBLz, pTLx, bot, pTLz, pTLx, height, pTLz, -rx, 0f, -rz, 0.42f, 0.28f, 0.16f, 0.85f)
        addTri(solid, pBRx, bot, pBRz, pTRx, height, pTRz, pTRx, bot, pTRz, rx, 0f, rz, 0.42f, 0.28f, 0.16f, 0.85f)
        // Back vertical wall
        addQuad(
            solid,
            pTLx, bot, pTLz, 0f, 0f,
            pTRx, bot, pTRz, 1f, 0f,
            pTRx, height, pTRz, 1f, 1f,
            pTLx, height, pTLz, 0f, 1f,
            fx, 0f, fz,
            0.36f, 0.24f, 0.15f, 0.82f
        )
    }

    private fun buildBuoy(b: MeshBuilder, x: Float, z: Float, r: Float, g: Float, bl: Float) {
        addCylinder(b, x, -0.35f, z, 0.78f, 0.62f, 1.35f, 10, r, g, bl, 0.32f)
        addDome(b, x, 1.0f, z, 0.62f, 0.55f, 10, 0.96f, 0.96f, 0.94f, 0.22f)
    }

    private fun buildGondola(solid: MeshBuilder, gold: MeshBuilder, x: Float, z: Float, yawRad: Float) {
        // Traditional sleek curved Venetian black lacquered gondola hull
        addOrientedBox(solid, x, 0.16f, z, 1.55f, 0.78f, 7.2f, yawRad, 0.05f, 0.05f, 0.07f, 0.18f)
        // Crimson velvet seat cushion inside
        addOrientedBox(solid, x, 0.62f, z, 1.12f, 0.28f, 2.4f, yawRad, 0.68f, 0.12f, 0.14f, 0.85f)
        // Raised prow & stern tips with brass/silver ferro ornament
        val fx = sin(yawRad)
        val fz = cos(yawRad)
        addOrientedBox(gold, x + fx * 3.7f, 0.82f, z + fz * 3.7f, 0.24f, 1.25f, 0.52f, yawRad, 0.84f, 0.86f, 0.88f, 0.18f)
        addOrientedBox(solid, x - fx * 3.6f, 0.68f, z - fz * 3.6f, 0.32f, 0.95f, 0.48f, yawRad, 0.06f, 0.06f, 0.08f, 0.22f)
    }

    // ─── Primitive Geometry Helpers ──────────────────────────────────────────────
    private fun addQuad(
        b: MeshBuilder,
        x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, bl: Float, rough: Float
    ) {
        val base = b.vertexCount(12)
        b.addFloats(x0, y0, z0, nx, ny, nz, u0, v0, r, g, bl, rough)
        b.addFloats(x1, y1, z1, nx, ny, nz, u1, v1, r, g, bl, rough)
        b.addFloats(x2, y2, z2, nx, ny, nz, u2, v2, r, g, bl, rough)
        b.addFloats(x3, y3, z3, nx, ny, nz, u3, v3, r, g, bl, rough)
        b.addQuad(base, base + 1, base + 2, base + 3)
    }

    private fun addTri(
        b: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, bl: Float, rough: Float
    ) {
        val base = b.vertexCount(12)
        b.addFloats(x0, y0, z0, nx, ny, nz, 0f, 0f, r, g, bl, rough)
        b.addFloats(x1, y1, z1, nx, ny, nz, 1f, 0f, r, g, bl, rough)
        b.addFloats(x2, y2, z2, nx, ny, nz, 0.5f, 1f, r, g, bl, rough)
        b.addTriangle(base, base + 1, base + 2)
    }

    private fun addOrientedBox(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        yawRad: Float,
        r: Float, g: Float, bl: Float, rough: Float,
        uvScaleX: Float = 1f, uvScaleY: Float = 1f
    ) {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val cs = cos(yawRad); val sn = sin(yawRad)
        fun pt(lx: Float, ly: Float, lz: Float) = Triple(cx + lx * cs + lz * sn, cy + ly, cz - lx * sn + lz * cs)
        fun nrm(lx: Float, ly: Float, lz: Float) = Triple(lx * cs + lz * sn, ly, -lx * sn + lz * cs)

        val faces = listOf(
            // front +z
            Triple(pt(-hw, -hh, hd), pt(hw, -hh, hd), pt(hw, hh, hd)) to (pt(-hw, hh, hd) to nrm(0f, 0f, 1f)),
            // back -z
            Triple(pt(hw, -hh, -hd), pt(-hw, -hh, -hd), pt(-hw, hh, -hd)) to (pt(hw, hh, -hd) to nrm(0f, 0f, -1f)),
            // right +x
            Triple(pt(hw, -hh, hd), pt(hw, -hh, -hd), pt(hw, hh, -hd)) to (pt(hw, hh, hd) to nrm(1f, 0f, 0f)),
            // left -x
            Triple(pt(-hw, -hh, -hd), pt(-hw, -hh, hd), pt(-hw, hh, hd)) to (pt(-hw, hh, -hd) to nrm(-1f, 0f, 0f)),
            // top +y
            Triple(pt(-hw, hh, hd), pt(hw, hh, hd), pt(hw, hh, -hd)) to (pt(-hw, hh, -hd) to nrm(0f, 1f, 0f))
        )
        for ((tri, pair) in faces) {
            val (p0, p1, p2) = tri
            val (p3, n) = pair
            addQuad(
                b,
                p0.first, p0.second, p0.third, 0f, uvScaleY,
                p1.first, p1.second, p1.third, uvScaleX, uvScaleY,
                p2.first, p2.second, p2.third, uvScaleX, 0f,
                p3.first, p3.second, p3.third, 0f, 0f,
                n.first, n.second, n.third,
                r, g, bl, rough
            )
        }
    }

    private fun addCylinder(
        b: MeshBuilder,
        cx: Float, yBot: Float, cz: Float,
        rBot: Float, rTop: Float, height: Float,
        segs: Int,
        r: Float, g: Float, bl: Float, rough: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nmX = (c0 + c1) * 0.5f; val nmZ = (s0 + s1) * 0.5f
            addQuad(
                b,
                cx + c0 * rBot, yBot, cz + s0 * rBot, i.toFloat() / segs, 1f,
                cx + c1 * rBot, yBot, cz + s1 * rBot, (i + 1).toFloat() / segs, 1f,
                cx + c1 * rTop, yTop, cz + s1 * rTop, (i + 1).toFloat() / segs, 0f,
                cx + c0 * rTop, yTop, cz + s0 * rTop, i.toFloat() / segs, 0f,
                nmX, 0f, nmZ, r, g, bl, rough
            )
            // Top cap
            addTri(
                b,
                cx, yTop, cz,
                cx + c1 * rTop, yTop, cz + s1 * rTop,
                cx + c0 * rTop, yTop, cz + s0 * rTop,
                0f, 1f, 0f, r, g, bl, rough
            )
        }
    }

    private fun addPyramid(
        b: MeshBuilder,
        cx: Float, yBot: Float, cz: Float,
        radius: Float, height: Float, sides: Int,
        r: Float, g: Float, bl: Float, rough: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides + 0.125f) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / sides + 0.125f) * 2f * PI.toFloat()
            val am = (a0 + a1) * 0.5f
            addTri(
                b,
                cx + cos(a0) * radius, yBot, cz + sin(a0) * radius,
                cx + cos(a1) * radius, yBot, cz + sin(a1) * radius,
                cx, yTop, cz,
                cos(am) * 0.9f, 0.42f, sin(am) * 0.9f, r, g, bl, rough
            )
        }
    }

    private fun addDome(
        b: MeshBuilder,
        cx: Float, yBase: Float, cz: Float,
        radius: Float, height: Float, segs: Int,
        r: Float, g: Float, bl: Float, rough: Float
    ) {
        val rings = 6
        for (ri in 0 until rings) {
            val t0 = ri.toFloat() / rings * (PI.toFloat() * 0.5f)
            val t1 = (ri + 1).toFloat() / rings * (PI.toFloat() * 0.5f)
            val r0 = cos(t0) * radius; val y0 = yBase + sin(t0) * height
            val r1 = cos(t1) * radius; val y1 = yBase + sin(t1) * height
            for (si in 0 until segs) {
                val a0 = si.toFloat() / segs * 2f * PI.toFloat()
                val a1 = (si + 1).toFloat() / segs * 2f * PI.toFloat()
                val am = (a0 + a1) * 0.5f
                val tm = (t0 + t1) * 0.5f
                addQuad(
                    b,
                    cx + cos(a0) * r0, y0, cz + sin(a0) * r0, 0f, 0f,
                    cx + cos(a1) * r0, y0, cz + sin(a1) * r0, 1f, 0f,
                    cx + cos(a1) * r1, y1, cz + sin(a1) * r1, 1f, 1f,
                    cx + cos(a0) * r1, y1, cz + sin(a0) * r1, 0f, 1f,
                    cos(am) * cos(tm), sin(tm), sin(am) * cos(tm),
                    r, g, bl, rough
                )
            }
        }
    }
}
