package com.example.game.render

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.game.core.ObstacleKind
import com.example.game.core.RaceTrack
import com.example.game.core.TrackSample
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Photorealistic PBR scenery builder for tracks #2..#8 and #10 (`Nile`, `Asia`, `Norway`,
 * `USA Harbor City`, `Canada`, `Greenland`, `Japan`, `Four Seasons`).
 *
 * Uses crisp 512x512 architectural facade PBR textures (glass skyscrapers, windows/doors/balconies,
 * Japanese shoji lattice, Egyptian sandstone temples), full branching leafy trees placed right
 * beside the water, shared CC0 Poly Haven glTF models (`rock_moss_set_01`, `fern_02`, `shrub_03`,
 * `street_lamp_01`), and camera-distance LOD culling via `SceneryLod`.
 */
class BiomeSceneMeshes(
    val trackId: Int,
    track: RaceTrack,
    private val mudMat: PbrMaterialTex,
    private val barkMat: PbrMaterialTex,
    private val woodMat: PbrMaterialTex,
    private val rockMat: PbrMaterialTex,
    private val leavesMat: PbrMaterialTex,
    private val facadeTex: FacadePbrTextures,
    private val rockGltfMesh: GpuMesh?,
    private val rockGltfMat: PbrMaterialTex,
    private val fernGltfMesh: GpuMesh?,
    private val fernGltfMat: PbrMaterialTex,
    private val shrubGltfMesh: GpuMesh?,
    private val shrubGltfMat: PbrMaterialTex,
    private val lampGltfMesh: GpuMesh?,
    private val lampGltfMat: PbrMaterialTex
) {
    val batches: List<PbrBatch>
    private val seasonLeafMeshes: List<GpuMesh>
    private val actors: List<AnimatedBiomeActor>
    private val rockPlacements: List<ModelPlacement>
    private val fernPlacements: List<ModelPlacement>
    private val shrubPlacements: List<ModelPlacement>
    private val lampPlacements: List<ModelPlacement>

    private val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val actorMatrix = FloatArray(16)
    private val instMatrix = FloatArray(16)

    init {
        val rng = Random(trackId * 1337 + 41)
        val mudMb = MeshBuilder(16384, 16384)
        val barkMb = MeshBuilder(24576, 24576)
        val woodMb = MeshBuilder(16384, 16384)
        val rockMb = MeshBuilder(24576, 24576)
        val leafMb = MeshBuilder(24576, 24576)
        val skyscraperMb = MeshBuilder(16384, 16384)
        val townFacadeMb = MeshBuilder(16384, 16384)
        val shojiMb = MeshBuilder(16384, 16384)
        val templeMb = MeshBuilder(16384, 16384)

        val seasonMbs = if (trackId == 10) List(4) { MeshBuilder(16384, 16384) } else emptyList()
        val rocksMut = mutableListOf<ModelPlacement>()
        val fernsMut = mutableListOf<ModelPlacement>()
        val shrubsMut = mutableListOf<ModelPlacement>()
        val lampsMut = mutableListOf<ModelPlacement>()

        val bankProfile = when (trackId) {
            2 -> BiomeMeshPrimitives.BankProfile(1.36f, 1.12f, 0.74f, 0.90f, floatArrayOf(-1.1f, 0.0f, 2.8f, 10.5f, 42f), floatArrayOf(-1.9f, 0.28f, 1.20f, 4.2f, 9.6f), 0.34f)
            3 -> BiomeMeshPrimitives.BankProfile(0.86f, 0.88f, 0.80f, 0.86f, floatArrayOf(-1.1f, 0.0f, 2.6f, 9.8f, 36f), floatArrayOf(-2.0f, 0.30f, 1.45f, 5.8f, 14.5f), 0.42f)
            4 -> BiomeMeshPrimitives.BankProfile(0.58f, 0.62f, 0.68f, 0.82f, floatArrayOf(-1.1f, 0.0f, 2.8f, 10.0f, 34f), floatArrayOf(-2.2f, 0.36f, 2.15f, 10.8f, 26.0f), 0.50f)
            5 -> BiomeMeshPrimitives.BankProfile(1.16f, 0.98f, 0.72f, 0.84f, floatArrayOf(-1.0f, 0.0f, 2.4f, 11.0f, 42f), floatArrayOf(-2.0f, 0.35f, 1.85f, 2.05f, 2.25f), 0.04f)
            6 -> BiomeMeshPrimitives.BankProfile(0.76f, 0.68f, 0.56f, 0.88f, floatArrayOf(-1.1f, 0.0f, 2.6f, 9.6f, 38f), floatArrayOf(-1.9f, 0.28f, 1.15f, 3.6f, 8.2f), 0.36f)
            7 -> BiomeMeshPrimitives.BankProfile(1.56f, 1.68f, 1.82f, 0.58f, floatArrayOf(-1.1f, 0.0f, 2.8f, 10.0f, 40f), floatArrayOf(-2.2f, 0.34f, 1.50f, 6.2f, 15.0f), 0.46f)
            8 -> BiomeMeshPrimitives.BankProfile(0.86f, 0.84f, 0.82f, 0.80f, floatArrayOf(-1.0f, 0.0f, 2.5f, 9.8f, 36f), floatArrayOf(-1.9f, 0.32f, 1.40f, 2.75f, 5.2f), 0.14f)
            else -> BiomeMeshPrimitives.BankProfile(0.76f, 0.84f, 0.64f, 0.88f, floatArrayOf(-1.1f, 0.0f, 2.6f, 9.6f, 38f), floatArrayOf(-1.9f, 0.28f, 1.20f, 3.9f, 9.0f), 0.34f)
        }
        val bankTarget = if (trackId == 4 || trackId == 5 || trackId == 7 || trackId == 8) rockMb else mudMb
        BiomeMeshPrimitives.buildBankRibbon(bankTarget, track.mainSamples, track.forkSamples, true, 1f, bankProfile)
        BiomeMeshPrimitives.buildBankRibbon(bankTarget, track.mainSamples, track.forkSamples, true, -1f, bankProfile)
        BiomeMeshPrimitives.buildBankRibbon(bankTarget, track.forkSamples, track.mainSamples, false, 1f, bankProfile)
        BiomeMeshPrimitives.buildBankRibbon(bankTarget, track.forkSamples, track.mainSamples, false, -1f, bankProfile)

        if (trackId == 5) {
            EssaouiraHarbourBuilder.populateHarbourPass(
                track.mainSamples, track.forkSamples, bankProfile,
                rockMb, woodMb, townFacadeMb, lampsMut, rng, isFork = false
            )
            EssaouiraHarbourBuilder.populateHarbourPass(
                track.forkSamples, track.mainSamples, bankProfile,
                rockMb, woodMb, townFacadeMb, lampsMut, rng, isFork = true
            )
        } else {
            populateScenery(
                track.mainSamples, track.forkSamples, step = 4, bankProfile,
                rockMb, barkMb, woodMb, leafMb, skyscraperMb, townFacadeMb, shojiMb, templeMb,
                seasonMbs, rocksMut, fernsMut, shrubsMut, lampsMut, rng
            )
            populateScenery(
                track.forkSamples, track.mainSamples, step = 5, bankProfile,
                rockMb, barkMb, woodMb, leafMb, skyscraperMb, townFacadeMb, shojiMb, templeMb,
                seasonMbs, rocksMut, fernsMut, shrubsMut, lampsMut, rng
            )
        }

        addOverheadLandmarks(track.mainSamples, rockMb, woodMb)

        val (rr, rg, rb) = when (trackId) {
            7 -> Triple(1.38f, 1.56f, 1.76f)
            5 -> Triple(0.95f, 0.72f, 0.34f)
            else -> Triple(0.84f, 0.74f, 0.58f)
        }
        for (r in track.ramps) {
            BiomeMeshPrimitives.addLaunchRamp(woodMb, r.x, r.z, r.yawRad, r.length, r.width, r.height, rr, rg, rb)
        }
        for (o in track.obstacles) {
            when (o.kind) {
                ObstacleKind.FALLEN_LOG -> BiomeMeshPrimitives.addLog(barkMb, o.x, 0.08f, o.z, o.yawRad, 5.2f, 0.46f)
                ObstacleKind.BUOY_RED -> BiomeMeshPrimitives.addBuoy(woodMb, o.x, o.z, 1.25f, 0.24f, 0.16f)
                ObstacleKind.BUOY_GOLD -> BiomeMeshPrimitives.addBuoy(woodMb, o.x, o.z, 1.22f, 0.88f, 0.24f)
                else -> {}
            }
        }

        actors = BiomeActors.buildForTrack(trackId, track.mainSamples, rockMat, woodMat, barkMat)
        rockPlacements = rocksMut
        fernPlacements = fernsMut
        shrubPlacements = shrubsMut
        lampPlacements = lampsMut

        val builtBatches = mutableListOf<PbrBatch>()
        if (mudMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(mudMb.build(BiomeMeshPrimitives.PBR_LAYOUT), mudMat, true, true, 0f))
        if (barkMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(barkMb.build(BiomeMeshPrimitives.PBR_LAYOUT), barkMat, true, true, 0f))
        if (woodMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(woodMb.build(BiomeMeshPrimitives.PBR_LAYOUT), woodMat, true, true, 0f))
        if (rockMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(rockMb.build(BiomeMeshPrimitives.PBR_LAYOUT), rockMat, true, true, 0f))
        if (skyscraperMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(skyscraperMb.build(BiomeMeshPrimitives.PBR_LAYOUT), facadeTex.skyscraperMat, true, true, 0.35f))
        if (townFacadeMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(townFacadeMb.build(BiomeMeshPrimitives.PBR_LAYOUT), facadeTex.townFacadeMat, true, true, 0.05f))
        if (shojiMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(shojiMb.build(BiomeMeshPrimitives.PBR_LAYOUT), facadeTex.japanFacadeMat, true, true, 0.02f))
        if (templeMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(templeMb.build(BiomeMeshPrimitives.PBR_LAYOUT), facadeTex.templeStoneMat, true, true, 0f))
        if (leafMb.vertexCount(15) > 0) builtBatches.add(PbrBatch(leafMb.build(BiomeMeshPrimitives.PBR_LAYOUT), leavesMat, true, false, 0f))
        batches = builtBatches

        seasonLeafMeshes = seasonMbs.map { it.build(BiomeMeshPrimitives.PBR_LAYOUT) }
    }

    private fun isInsideWater(x: Float, z: Float, otherSamples: List<TrackSample>, pad: Float = 3.2f): Boolean {
        for (k in otherSamples.indices) {
            val o = otherSamples[k]
            if (hypot(x - o.x, z - o.z) < o.halfWidth + pad) return true
        }
        return false
    }

    private fun populateScenery(
        samples: List<TrackSample>,
        otherSamples: List<TrackSample>,
        step: Int,
        bankProfile: BiomeMeshPrimitives.BankProfile,
        rockMb: MeshBuilder,
        barkMb: MeshBuilder,
        woodMb: MeshBuilder,
        leafMb: MeshBuilder,
        skyscraperMb: MeshBuilder,
        townFacadeMb: MeshBuilder,
        shojiMb: MeshBuilder,
        templeMb: MeshBuilder,
        seasonMbs: List<MeshBuilder>,
        rocksMut: MutableList<ModelPlacement>,
        fernsMut: MutableList<ModelPlacement>,
        shrubsMut: MutableList<ModelPlacement>,
        lampsMut: MutableList<ModelPlacement>,
        rng: Random
    ) {
        val seasonColors = arrayOf(
            floatArrayOf(1.68f, 1.16f, 1.34f), // Spring: sakura blossom pink
            floatArrayOf(0.56f, 0.90f, 0.50f), // Summer: lush emerald
            floatArrayOf(1.52f, 0.72f, 0.28f), // Autumn: burnt orange & crimson
            floatArrayOf(1.70f, 1.78f, 1.90f)  // Winter: snow-dusted frost
        )

        for (i in samples.indices step step) {
            val s = samples[i]
            val yaw = atan2(s.tx, s.tz)
            val faceYaw = yaw + PI.toFloat() * 0.5f

            for (side in floatArrayOf(-1f, 1f)) {
                if (side < 0f && s.skipLeftWall) continue
                if (side > 0f && s.skipRightWall) continue
                val inX = -s.nx * side
                val inZ = -s.nz * side
                val treeOff = 2.6f + rng.nextFloat() * 3.4f
                val treeBack = s.halfWidth + treeOff
                val px = s.x + s.nx * side * treeBack
                val pz = s.z + s.nz * side * treeBack
                if (isInsideWater(px, pz, otherSamples, 3.0f)) continue

                val treeGroundY = BiomeMeshPrimitives.sampleBankHeight(treeOff, bankProfile)
                val shoreOff = 0.55f + rng.nextFloat() * 1.15f
                val shoreGroundY = BiomeMeshPrimitives.sampleBankHeight(shoreOff, bankProfile)
                val shoreX = s.x + s.nx * side * (s.halfWidth + shoreOff)
                val shoreZ = s.z + s.nz * side * (s.halfWidth + shoreOff)

                // Natural shoreline rock/pebble riprap along every non-harbor bank so edges never look bare
                if (trackId != 5 && !isInsideWater(shoreX, shoreZ, otherSamples, 2.4f) && rng.nextFloat() < 0.72f) {
                    val rr = if (trackId == 2) 1.05f else if (trackId == 7) 1.40f else 0.78f
                    val rg = if (trackId == 2) 0.90f else if (trackId == 7) 1.56f else 0.78f
                    val rb = if (trackId == 2) 0.66f else if (trackId == 7) 1.76f else 0.74f
                    BiomeMeshPrimitives.addShoreRockCluster(rockMb, shoreX, shoreGroundY, shoreZ, 0.95f + rng.nextFloat() * 0.75f, rr, rg, rb, rng)
                }

                when (trackId) {
                    2 -> { // NILE: Dense 10-frond palms, carved temple pylons, shuttered village houses, rocks & shore plants
                        BiomeMeshPrimitives.addPalmTree(barkMb, leafMb, px, treeGroundY - 0.45f, pz, 11.5f + rng.nextFloat() * 4.5f, inX, inZ, rng)
                        if (rng.nextFloat() < 0.65f) {
                            rocksMut.add(ModelPlacement(shoreX, shoreGroundY - 0.30f, shoreZ, rng.nextFloat() * 360f, 1.3f + rng.nextFloat() * 1.1f))
                        }
                        if (rng.nextFloat() < 0.45f) {
                            val fOff = 1.9f + rng.nextFloat() * 1.4f
                            fernsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + fOff), BiomeMeshPrimitives.sampleBankHeight(fOff, bankProfile) - 0.12f, s.z + s.nz * side * (s.halfWidth + fOff), rng.nextFloat() * 360f, 2.6f + rng.nextFloat() * 1.4f))
                        }
                        if (i % 12 == 0) {
                            val bOff = 8.5f
                            val bx = s.x + s.nx * side * (s.halfWidth + bOff)
                            val bz = s.z + s.nz * side * (s.halfWidth + bOff)
                            if (!isInsideWater(bx, bz, otherSamples, 3.8f)) {
                                val by = BiomeMeshPrimitives.sampleBankHeight(bOff, bankProfile) - 0.55f
                                if (i % 24 == 0) {
                                    BiomeMeshPrimitives.addDetailedTemplePylon(templeMb, bx, by, bz, faceYaw, inX, inZ)
                                } else {
                                    BiomeMeshPrimitives.addDetailedBuilding(
                                        townFacadeMb, rockMb, templeMb, bx, by, bz,
                                        7.2f, 5.4f, 6.2f, faceYaw, inX, inZ,
                                        1.18f, 0.96f, 0.72f, 0.86f, 0.72f, 0.52f
                                    )
                                }
                            }
                        }
                        if (i % 20 == 0 && side > 0f) {
                            val fx = s.x + s.nx * side * (s.halfWidth - 2.6f)
                            val fz = s.z + s.nz * side * (s.halfWidth - 2.6f)
                            BiomeMeshPrimitives.addBox(woodMb, fx, 0.04f, fz, 1.8f, 0.7f, 5.4f, yaw, 0.64f, 0.42f, 0.24f, 0.82f)
                            BiomeMeshPrimitives.addTaperedColumn(woodMb, fx, 0.64f, fz, 0.14f, 0.08f, 7.2f, 4, 0.56f, 0.36f, 0.20f, 0.85f)
                            BiomeMeshPrimitives.addFoliageCluster(rockMb, fx, 4.14f, fz, 4.2f, yaw, 1.65f, 1.56f, 1.38f)
                        }
                    }
                    3 -> { // ASIA: Limestone karst spires, lush CC0 ferns/shrubs, wooden sampan boats
                        val h = 18f + rng.nextFloat() * 24f
                        val rad = 5.0f + rng.nextFloat() * 4.2f
                        BiomeMeshPrimitives.addTaperedColumn(rockMb, px + inX * (-3.8f), -1.0f, pz + inZ * (-3.8f), rad, rad * 0.52f, h, 7, 0.78f, 0.80f, 0.76f, 0.86f, wobble = 0.28f, rng = rng)
                        BiomeMeshPrimitives.addBranchingBroadleafTree(barkMb, leafMb, px, treeGroundY - 0.45f, pz, 8.5f + rng.nextFloat() * 3.5f, inX, inZ, 0.48f, 0.78f, 0.48f, rng)
                        if (rng.nextFloat() < 0.75f) {
                            val sOff = 1.9f + rng.nextFloat() * 1.4f
                            shrubsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + sOff), BiomeMeshPrimitives.sampleBankHeight(sOff, bankProfile) - 0.18f, s.z + s.nz * side * (s.halfWidth + sOff), rng.nextFloat() * 360f, 8.5f + rng.nextFloat() * 3.5f))
                        }
                        if (rng.nextFloat() < 0.80f) {
                            val fOff = 1.2f + rng.nextFloat() * 1.4f
                            fernsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + fOff), BiomeMeshPrimitives.sampleBankHeight(fOff, bankProfile) - 0.12f, s.z + s.nz * side * (s.halfWidth + fOff), rng.nextFloat() * 360f, 3.0f + rng.nextFloat() * 1.8f))
                        }
                        if (i % 16 == 0) {
                            val bx = s.x + s.nx * side * (s.halfWidth - 2.6f)
                            val bz = s.z + s.nz * side * (s.halfWidth - 2.6f)
                            BiomeMeshPrimitives.addBox(woodMb, bx, 0.04f, bz, 1.6f, 0.6f, 4.8f, yaw, 0.58f, 0.38f, 0.24f, 0.82f)
                            BiomeMeshPrimitives.addBox(woodMb, bx, 0.64f, bz, 1.4f, 1.2f, 2.1f, yaw, 0.92f, 0.82f, 0.62f, 0.86f)
                        }
                    }
                    4 -> { // NORWAY: Sheer dark-granite fjord walls, 5-whorl spruces, waterfalls, coastal boathouses
                        val h = 28f + rng.nextFloat() * 24f
                        val cx = s.x + s.nx * side * (s.halfWidth + 13.5f)
                        val cz = s.z + s.nz * side * (s.halfWidth + 13.5f)
                        BiomeMeshPrimitives.addTaperedColumn(rockMb, cx, -1.0f, cz, 9.5f, 6.2f, h, 6, 0.48f, 0.52f, 0.58f, 0.84f, wobble = 0.24f, rng = rng)
                        BiomeMeshPrimitives.addConiferTree(barkMb, leafMb, px, treeGroundY - 0.50f, pz, 12.0f + rng.nextFloat() * 4.5f, 0.30f, 0.50f, 0.38f, rng)
                        if (rng.nextFloat() < 0.72f) {
                            rocksMut.add(ModelPlacement(shoreX, shoreGroundY - 0.35f, shoreZ, rng.nextFloat() * 360f, 1.6f + rng.nextFloat() * 1.4f))
                        }
                        if (i % 24 == 0) {
                            val wx = s.x + s.nx * side * (s.halfWidth + 6.8f)
                            val wz = s.z + s.nz * side * (s.halfWidth + 6.8f)
                            BiomeMeshPrimitives.addBox(rockMb, wx, -0.8f, wz, 2.8f, 27f, 0.6f, faceYaw, 1.65f, 1.78f, 1.95f, 0.18f)
                        } else if (i % 20 == 0) {
                            val bOff = 7.2f
                            val bx = s.x + s.nx * side * (s.halfWidth + bOff)
                            val bz = s.z + s.nz * side * (s.halfWidth + bOff)
                            if (!isInsideWater(bx, bz, otherSamples, 3.5f)) {
                                val by = BiomeMeshPrimitives.sampleBankHeight(bOff, bankProfile) - 0.85f
                                BiomeMeshPrimitives.addDetailedBuilding(
                                    townFacadeMb, rockMb, woodMb, bx, by, bz,
                                    6.6f, 5.2f, 5.8f, faceYaw, inX, inZ,
                                    1.02f, 0.42f, 0.34f, 0.28f, 0.30f, 0.34f
                                )
                            }
                        }
                    }
                    5 -> { // USA HARBOR CITY: Detailed glass curtain-wall skyscrapers close to the pier + grounded harbor lamps!
                        val pierOff = 2.0f
                        val pierX = s.x + s.nx * side * (s.halfWidth + pierOff)
                        val pierZ = s.z + s.nz * side * (s.halfWidth + pierOff)
                        val pierY = BiomeMeshPrimitives.sampleBankHeight(pierOff, bankProfile)
                        if (i % 12 == 0) {
                            lampsMut.add(ModelPlacement(pierX, pierY - 0.08f, pierZ, faceYaw * 180f / PI.toFloat(), 1.38f))
                            BiomeMeshPrimitives.addBox(woodMb, pierX, pierY + 5.02f, pierZ, 0.42f, 0.42f, 0.42f, yaw, 2.2f, 1.85f, 1.15f, 0.2f)
                        }
                        val frontOff = 8.0f + rng.nextFloat() * 3.0f
                        val bx = s.x + s.nx * side * (s.halfWidth + frontOff)
                        val bz = s.z + s.nz * side * (s.halfWidth + frontOff)
                        if (!isInsideWater(bx, bz, otherSamples, 4.0f)) {
                            val by = BiomeMeshPrimitives.sampleBankHeight(frontOff, bankProfile) - 0.35f
                            val bw = 8.8f + rng.nextFloat() * 5.2f
                            val bd = 8.4f + rng.nextFloat() * 4.5f
                            val bh = 18f + rng.nextFloat() * 30f
                            val tint = 0.85f + rng.nextFloat() * 0.26f
                            BiomeMeshPrimitives.addDetailedSkyscraper(
                                skyscraperMb, rockMb, bx, by, bz, bw, bh, bd, faceYaw, inX, inZ,
                                tint * 0.94f, tint * 0.98f, tint * 1.08f, rng
                            )
                        }
                        if (i % 8 == 0) {
                            val backOff = 21f + rng.nextFloat() * 9f
                            val tx = s.x + s.nx * side * (s.halfWidth + backOff)
                            val tz = s.z + s.nz * side * (s.halfWidth + backOff)
                            if (!isInsideWater(tx, tz, otherSamples, 5.0f)) {
                                val ty = BiomeMeshPrimitives.sampleBankHeight(backOff, bankProfile) - 0.35f
                                BiomeMeshPrimitives.addDetailedSkyscraper(
                                    skyscraperMb, rockMb, tx, ty, tz,
                                    11f + rng.nextFloat() * 6f, 34f + rng.nextFloat() * 34f, 10f + rng.nextFloat() * 6f,
                                    faceYaw, inX, inZ, 0.86f, 0.92f, 1.04f, rng
                                )
                            }
                        }
                    }
                    6 -> { // CANADA: Full branching autumn maples, 5-whorl conifers, detailed lakeside cabins w/ porches, CC0 rocks/shrubs
                        if (i % 8 == 0) {
                            val rA = if (rng.nextBoolean()) 1.56f else 1.62f
                            val gA = if (rng.nextBoolean()) 0.62f else 1.05f
                            BiomeMeshPrimitives.addBranchingBroadleafTree(barkMb, leafMb, px, treeGroundY - 0.45f, pz, 11.5f + rng.nextFloat() * 3.5f, inX, inZ, rA, gA, 0.26f, rng)
                        } else {
                            BiomeMeshPrimitives.addConiferTree(barkMb, leafMb, px, treeGroundY - 0.45f, pz, 13.5f + rng.nextFloat() * 5f, 0.32f, 0.54f, 0.34f, rng)
                        }
                        if (rng.nextFloat() < 0.78f) {
                            rocksMut.add(ModelPlacement(shoreX, shoreGroundY - 0.30f, shoreZ, rng.nextFloat() * 360f, 1.3f + rng.nextFloat() * 1.1f))
                        }
                        if (rng.nextFloat() < 0.70f) {
                            val sOff = 1.9f + rng.nextFloat() * 1.2f
                            shrubsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + sOff), BiomeMeshPrimitives.sampleBankHeight(sOff, bankProfile) - 0.16f, s.z + s.nz * side * (s.halfWidth + sOff), rng.nextFloat() * 360f, 8.0f + rng.nextFloat() * 3.5f))
                        }
                        if (i % 16 == 0) {
                            val cOff = 8.5f
                            val cx = s.x + s.nx * side * (s.halfWidth + cOff)
                            val cz = s.z + s.nz * side * (s.halfWidth + cOff)
                            if (!isInsideWater(cx, cz, otherSamples, 3.8f)) {
                                val cy = BiomeMeshPrimitives.sampleBankHeight(cOff, bankProfile) - 0.55f
                                BiomeMeshPrimitives.addDetailedCabin(townFacadeMb, woodMb, rockMb, cx, cy, cz, faceYaw, inX, inZ)
                            }
                        }
                        if (i % 28 == 0 && side < 0f) {
                            val bOff = 3.0f
                            val bx = s.x + s.nx * side * (s.halfWidth + bOff)
                            val bz = s.z + s.nz * side * (s.halfWidth + bOff)
                            BiomeMeshPrimitives.addBox(barkMb, bx, BiomeMeshPrimitives.sampleBankHeight(bOff, bankProfile) - 0.18f, bz, 1.15f, 1.25f, 2.1f, yaw + 1.5f, 0.38f, 0.26f, 0.18f, 0.86f)
                        }
                    }
                    7 -> { // GREENLAND: Jagged blue-white glacier cliffs, ice spires, grounded shore seals
                        val h = 14f + rng.nextFloat() * 22f
                        BiomeMeshPrimitives.addTaperedColumn(rockMb, px + inX * (-2.5f), -0.8f, pz + inZ * (-2.5f), 5.6f + rng.nextFloat() * 3f, 1.8f, h, 6, 1.45f, 1.66f, 1.92f, 0.34f, wobble = 0.36f, rng = rng)
                        if (i % 20 == 0) {
                            val sOff = 2.6f
                            val sx = s.x + s.nx * side * (s.halfWidth + sOff)
                            val sz = s.z + s.nz * side * (s.halfWidth + sOff)
                            BiomeMeshPrimitives.addBox(barkMb, sx, BiomeMeshPrimitives.sampleBankHeight(sOff, bankProfile) - 0.10f, sz, 0.85f, 0.52f, 1.9f, yaw, 0.42f, 0.44f, 0.48f, 0.52f)
                        }
                    }
                    8 -> { // JAPAN: Full branching sakura blossoms, detailed shoji houses & multi-tiered pagodas, grounded stone lanterns
                        BiomeMeshPrimitives.addBranchingBroadleafTree(barkMb, leafMb, px, treeGroundY - 0.40f, pz, 9.5f + rng.nextFloat() * 2.5f, inX, inZ, 1.82f, 1.18f, 1.38f, rng)
                        if (i % 12 == 0) {
                            val lOff = 1.45f
                            val lx = s.x + s.nx * side * (s.halfWidth + lOff)
                            val lz = s.z + s.nz * side * (s.halfWidth + lOff)
                            val ly = BiomeMeshPrimitives.sampleBankHeight(lOff, bankProfile) - 0.15f
                            BiomeMeshPrimitives.addBox(rockMb, lx, ly, lz, 0.68f, 2.2f, 0.68f, yaw, 0.72f, 0.70f, 0.66f, 0.86f)
                            BiomeMeshPrimitives.addBox(woodMb, lx, ly + 2.2f, lz, 0.82f, 0.72f, 0.82f, yaw, 2.15f, 1.45f, 0.62f, 0.24f)
                        }
                        if (i % 16 == 0) {
                            val tOff = 8.6f
                            val tx = s.x + s.nx * side * (s.halfWidth + tOff)
                            val tz = s.z + s.nz * side * (s.halfWidth + tOff)
                            if (!isInsideWater(tx, tz, otherSamples, 3.8f)) {
                                val ty = BiomeMeshPrimitives.sampleBankHeight(tOff, bankProfile) - 0.45f
                                if (i % 32 == 0) {
                                    BiomeMeshPrimitives.addDetailedPagoda(shojiMb, woodMb, rockMb, tx, ty, tz, faceYaw)
                                } else {
                                    BiomeMeshPrimitives.addBoxUv(shojiMb, tx, ty, tz, 8.2f, 6.2f, 6.2f, faceYaw, 1.0f, 0.96f, 0.90f, 0.72f, 1.2f, 0.9f, 1.0f)
                                    BiomeMeshPrimitives.addTaperedColumn(rockMb, tx, ty + 6.1f, tz, 6.4f, 0.8f, 2.4f, 4, 0.26f, 0.26f, 0.30f, 0.76f)
                                }
                            }
                        }
                    }
                    else -> { // FOUR SEASONS (#10): Full branching trees swapping 4 seasonal canopies + detailed riverside cottages!
                        BiomeMeshPrimitives.addBranchingBroadleafTree(
                            barkMb, leafMb, px, treeGroundY - 0.45f, pz, 11.2f + rng.nextFloat() * 3.0f, inX, inZ,
                            1f, 1f, 1f, rng, extraLeafMbs = seasonMbs, seasonColors = seasonColors
                        )
                        if (rng.nextFloat() < 0.74f) {
                            val sOff = 1.8f + rng.nextFloat() * 1.2f
                            shrubsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + sOff), BiomeMeshPrimitives.sampleBankHeight(sOff, bankProfile) - 0.16f, s.z + s.nz * side * (s.halfWidth + sOff), rng.nextFloat() * 360f, 8.2f + rng.nextFloat() * 3.2f))
                        }
                        if (rng.nextFloat() < 0.55f) {
                            val fOff = 1.1f + rng.nextFloat() * 1.1f
                            fernsMut.add(ModelPlacement(s.x + s.nx * side * (s.halfWidth + fOff), BiomeMeshPrimitives.sampleBankHeight(fOff, bankProfile) - 0.12f, s.z + s.nz * side * (s.halfWidth + fOff), rng.nextFloat() * 360f, 2.8f + rng.nextFloat() * 1.5f))
                        }
                        if (i % 16 == 0) {
                            val cOff = 8.4f
                            val cx = s.x + s.nx * side * (s.halfWidth + cOff)
                            val cz = s.z + s.nz * side * (s.halfWidth + cOff)
                            if (!isInsideWater(cx, cz, otherSamples, 3.8f)) {
                                val cy = BiomeMeshPrimitives.sampleBankHeight(cOff, bankProfile) - 0.55f
                                BiomeMeshPrimitives.addDetailedBuilding(
                                    townFacadeMb, rockMb, woodMb, cx, cy, cz,
                                    7.6f, 6.8f, 6.4f, faceYaw, inX, inZ,
                                    1.04f, 0.98f, 0.90f, 0.56f, 0.34f, 0.26f
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun addOverheadLandmarks(samples: List<TrackSample>, rockMb: MeshBuilder, woodMb: MeshBuilder) {
        when (trackId) {
            3 -> {
                for (idx in listOf(samples.size / 4, (samples.size * 3) / 4)) {
                    val s = samples[idx]
                    BiomeMeshPrimitives.addArchSpan(rockMb, s.x, s.z, s.nx, s.nz, s.halfWidth + 6f, 15.5f, 3.6f, 14f, 0.72f, 0.76f, 0.72f, 0.88f)
                }
            }
            5 -> EssaouiraHarbourBuilder.addHarbourSeaGate(samples, rockMb, woodMb)
            8 -> {
                for (i in 10 until samples.size step 32) {
                    val s = samples[i]
                    val yaw = atan2(s.tx, s.tz)
                    val span = s.halfWidth + 2.8f
                    for (side in floatArrayOf(-1f, 1f)) {
                        val px = s.x + s.nx * side * span
                        val pz = s.z + s.nz * side * span
                        BiomeMeshPrimitives.addTaperedColumn(woodMb, px, 0f, pz, 0.72f, 0.58f, 12.2f, 8, 1.72f, 0.34f, 0.22f, 0.48f)
                    }
                    val spanLen = span * 2f + 7.2f
                    BiomeMeshPrimitives.addBox(woodMb, s.x, 9.6f, s.z, spanLen * 0.92f, 0.95f, 0.95f, yaw, 1.68f, 0.32f, 0.20f, 0.48f)
                    BiomeMeshPrimitives.addBox(woodMb, s.x, 12.0f, s.z, spanLen, 1.15f, 1.65f, yaw, 1.76f, 0.36f, 0.24f, 0.44f)
                    BiomeMeshPrimitives.addBox(rockMb, s.x, 13.0f, s.z, spanLen * 1.04f, 0.45f, 1.85f, yaw, 0.22f, 0.22f, 0.24f, 0.56f)
                }
            }
            10 -> {
                for (idx in listOf(samples.size / 3, (samples.size * 5) / 6)) {
                    val s = samples[idx]
                    BiomeMeshPrimitives.addArchSpan(rockMb, s.x, s.z, s.nx, s.nz, s.halfWidth + 5f, 12.5f, 1.5f, 6.2f, 0.92f, 0.88f, 0.80f, 0.86f)
                }
            }
        }
    }

    fun draw(prog: ShaderProgram, timeSec: Float, seasonIndex: Int = 0, camX: Float = 0f, camZ: Float = 0f) {
        val modelLoc = prog.loc("uModel")
        val useNorLoc = prog.loc("uUseNormalMap")
        val useRoughLoc = prog.loc("uUseRoughMap")
        val alphaLoc = prog.loc("uAlphaCutout")
        val metallicLoc = prog.loc("uMetallic")

        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, identity, 0)
        GLES30.glUniform1i(prog.loc("uAlbedoTex"), 0)
        GLES30.glUniform1i(prog.loc("uNormalTex"), 1)
        GLES30.glUniform1i(prog.loc("uRoughTex"), 2)

        for (b in batches) {
            GLES30.glUniform1f(useNorLoc, if (b.useNormalMap) 1f else 0f)
            GLES30.glUniform1f(useRoughLoc, if (b.useRoughMap) 1f else 0f)
            GLES30.glUniform1f(alphaLoc, if (b.material.alphaCutout) 1f else 0f)
            GLES30.glUniform1f(metallicLoc, b.metallic)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, b.material.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, b.material.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, b.material.roughness)
            b.mesh.draw()
        }

        if (seasonLeafMeshes.isNotEmpty()) {
            val mesh = seasonLeafMeshes[seasonIndex.coerceIn(0, seasonLeafMeshes.lastIndex)]
            GLES30.glUniform1f(useNorLoc, 1f)
            GLES30.glUniform1f(useRoughLoc, 0f)
            GLES30.glUniform1f(alphaLoc, 1f)
            GLES30.glUniform1f(metallicLoc, 0f)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, leavesMat.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, leavesMat.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, leavesMat.roughness)
            mesh.draw()
        }

        // Instanced real CC0 Poly Haven glTF assets with squared-distance LOD culling
        drawGltfList(prog, modelLoc, useNorLoc, useRoughLoc, alphaLoc, metallicLoc, rockGltfMesh, rockGltfMat, rockPlacements, camX, camZ, SceneryLod.CULL_ROCK_GLTF_DIST, useRough = true, alpha = false, metallic = 0f)
        drawGltfList(prog, modelLoc, useNorLoc, useRoughLoc, alphaLoc, metallicLoc, fernGltfMesh, fernGltfMat, fernPlacements, camX, camZ, SceneryLod.CULL_FERN_SHRUB_DIST, useRough = false, alpha = true, metallic = 0f)
        drawGltfList(prog, modelLoc, useNorLoc, useRoughLoc, alphaLoc, metallicLoc, shrubGltfMesh, shrubGltfMat, shrubPlacements, camX, camZ, SceneryLod.CULL_FERN_SHRUB_DIST, useRough = false, alpha = true, metallic = 0f)
        drawGltfList(prog, modelLoc, useNorLoc, useRoughLoc, alphaLoc, metallicLoc, lampGltfMesh, lampGltfMat, lampPlacements, camX, camZ, SceneryLod.CULL_STREET_LAMP_DIST, useRough = true, alpha = false, metallic = 0.65f)

        // Draw animated wildlife, drifting icebergs & floating lanterns within LOD distance
        for (a in actors) {
            if (!SceneryLod.isWithin(camX, camZ, a.baseX, a.baseZ, SceneryLod.CULL_ACTOR_DIST)) continue
            var x = a.baseX
            var y = a.baseY
            var z = a.baseZ
            var yaw = a.yawDeg
            var pitch = 0f
            var roll = 0f
            val t = timeSec + a.phase
            when (a.kind) {
                AnimatedBiomeActor.Kind.BOB_GLIDE -> {
                    y += kotlin.math.sin(t * 1.4f) * a.amp * 0.4f
                    val glide = kotlin.math.sin(t * 0.35f) * a.amp
                    x += a.driftAxisX * glide
                    z += a.driftAxisZ * glide
                    roll = kotlin.math.sin(t * 1.1f) * 3.0f
                }
                AnimatedBiomeActor.Kind.BREACH_ARC -> {
                    val wave = kotlin.math.sin(t * 0.55f)
                    val breach = maxOf(0f, wave - 0.15f) / 0.85f
                    y = a.baseY + breach * a.amp * 1.45f
                    pitch = kotlin.math.cos(t * 0.55f) * (if (breach > 0f) 28f else 0f)
                }
                AnimatedBiomeActor.Kind.DRIFT_ICEBERG -> {
                    val drift = kotlin.math.sin(t * 0.18f) * a.amp
                    x += a.driftAxisX * drift
                    z += a.driftAxisZ * drift
                    y += kotlin.math.sin(t * 0.8f) * 0.16f
                    roll = kotlin.math.sin(t * 0.65f) * 2.2f
                }
                AnimatedBiomeActor.Kind.CIRCLE_GLIDE -> {
                    val omega = 0.42f
                    val angle = t * omega
                    x = a.baseX + kotlin.math.cos(angle) * a.amp
                    z = a.baseZ + kotlin.math.sin(angle) * (a.amp * 0.78f)
                    y = a.baseY + kotlin.math.sin(t * 1.25f) * 1.6f
                    val vx = -kotlin.math.sin(angle) * a.amp
                    val vz = kotlin.math.cos(angle) * (a.amp * 0.78f)
                    yaw = kotlin.math.atan2(vx, vz) * 180f / PI.toFloat()
                    roll = 18f + kotlin.math.sin(t * 3.6f) * 9.0f
                }
            }
            Math3D.buildTransform(actorMatrix, x, y, z, yaw, pitch, roll)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, actorMatrix, 0)
            GLES30.glUniform1f(useNorLoc, if (a.useNormalMap) 1f else 0f)
            GLES30.glUniform1f(useRoughLoc, if (a.useRoughMap) 1f else 0f)
            GLES30.glUniform1f(alphaLoc, 0f)
            GLES30.glUniform1f(metallicLoc, a.metallic)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, a.material.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, a.material.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, a.material.roughness)
            a.mesh.draw()
        }
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawGltfList(
        prog: ShaderProgram,
        modelLoc: Int,
        useNorLoc: Int,
        useRoughLoc: Int,
        alphaLoc: Int,
        metallicLoc: Int,
        mesh: GpuMesh?,
        mat: PbrMaterialTex,
        list: List<ModelPlacement>,
        camX: Float,
        camZ: Float,
        cullDist: Float,
        useRough: Boolean,
        alpha: Boolean,
        metallic: Float
    ) {
        if (mesh == null || list.isEmpty()) return
        GLES30.glUniform1f(useNorLoc, 1f)
        GLES30.glUniform1f(useRoughLoc, if (useRough) 1f else 0f)
        GLES30.glUniform1f(alphaLoc, if (alpha) 1f else 0f)
        GLES30.glUniform1f(metallicLoc, metallic)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.albedo)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.normal)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.roughness)
        for (p in list) {
            if (!SceneryLod.isWithin(camX, camZ, p.x, p.z, cullDist)) continue
            Math3D.buildTransform(instMatrix, p.x, p.y, p.z, p.yawDeg, 0f, 0f, p.scale, p.scale, p.scale)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, instMatrix, 0)
            mesh.draw()
        }
    }

    fun release() {
        for (b in batches) b.mesh.release()
        for (m in seasonLeafMeshes) m.release()
        for (a in actors) a.mesh.release()
    }
}
