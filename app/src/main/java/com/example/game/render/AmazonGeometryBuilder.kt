package com.example.game.render

import android.content.Context
import android.opengl.GLES30
import com.example.game.core.AmazonTrack
import com.example.game.core.ObstacleKind
import com.example.game.core.TrackSample
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PbrBatch(
    val mesh: GpuMesh,
    val material: PbrMaterialTex,
    val useNormalMap: Boolean = true,
    val useRoughMap: Boolean = true,
    val metallic: Float = 0f
)

data class ModelPlacement(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val scale: Float
)

/**
 * Fully photorealistic Amazon rainforest scene using real CC0 Poly Haven PBR textures
 * (mud, bark, mossy rock, mossy wood, alpha-cutout leaves) and real scanned glTF 3D models
 * (`rock_moss_set_01` and `fern_02`) — zero flat cartoon shapes or sphere trees!
 */
class AmazonSceneMeshes(context: Context) {
    val mudMat = AssetLoader.loadPbrSet(
        context, "pbr/mud_diff.jpg", "pbr/mud_nor.jpg", "pbr/mud_rough.jpg"
    )
    val barkMat = AssetLoader.loadPbrSet(
        context, "pbr/bark_diff.jpg", "pbr/bark_nor.jpg", "pbr/bark_rough.jpg"
    )
    val woodMat = AssetLoader.loadPbrSet(
        context, "pbr/wood_diff.jpg", "pbr/wood_nor.jpg", "pbr/wood_rough.jpg"
    )
    val rockMat = AssetLoader.loadPbrSet(
        context, "pbr/rock_diff.jpg", "pbr/rock_nor.jpg", "pbr/rock_rough.jpg"
    )
    val leavesMat = AssetLoader.loadPbrSet(
        context, "pbr/jungle_leaves_rgba.png", "pbr/jungle_leaves_nor.jpg", "pbr/mud_rough.jpg",
        repeat = false, alphaCutout = true
    )

    // Real Poly Haven 3D glTF assets with matching real photo PBR sets
    val rockGltfMat = AssetLoader.loadPbrSet(
        context,
        "models/rock_moss_set_01/textures/rock_moss_set_01_diff_1k.jpg",
        "models/rock_moss_set_01/textures/rock_moss_set_01_nor_gl_1k.jpg",
        "models/rock_moss_set_01/textures/rock_moss_set_01_rough_1k.jpg"
    )
    val fernGltfMat = AssetLoader.loadPbrSet(
        context,
        "models/fern_02/textures/fern_02_rgba.png",
        "models/fern_02/textures/fern_02_nor_gl_1k.jpg",
        "models/fern_02/textures/fern_02_arm_1k.jpg",
        repeat = false,
        alphaCutout = true
    )
    val shrubGltfMat = AssetLoader.loadPbrSet(
        context,
        "models/shrub_03/textures/shrub_03_rgba.png",
        "models/shrub_03/textures/shrub_03_nor_gl_1k.jpg",
        "models/shrub_03/textures/shrub_03_arm_1k.jpg",
        repeat = false,
        alphaCutout = true
    )
    val lampGltfMat = AssetLoader.loadPbrSet(
        context,
        "models/street_lamp_01/textures/street_lamp_01_diff_1k.jpg",
        "models/street_lamp_01/textures/street_lamp_01_nor_gl_1k.jpg",
        "models/street_lamp_01/textures/street_lamp_01_arm_1k.jpg"
    )

    val rockGltfMesh: GpuMesh? = AssetLoader.loadGltfPrimitive(
        context, "models/rock_moss_set_01/rock_moss_set_01.gltf", meshIndex = 2,
        tintR = 0.88f, tintG = 0.88f, tintB = 0.84f, baseRough = 0.72f
    )
    val fernGltfMesh: GpuMesh? = AssetLoader.loadGltfPrimitive(
        context, "models/fern_02/fern_02.gltf", meshIndex = 2,
        tintR = 0.76f, tintG = 0.82f, tintB = 0.68f, baseRough = 0.78f
    )
    val shrubGltfMesh: GpuMesh? = AssetLoader.loadGltfPrimitive(
        context, "models/shrub_03/shrub_03.gltf", meshIndex = 2,
        tintR = 0.82f, tintG = 0.88f, tintB = 0.72f, baseRough = 0.78f
    )
    val lampGltfMesh: GpuMesh? = AssetLoader.loadGltfPrimitive(
        context, "models/street_lamp_01/street_lamp_01.gltf", meshIndex = 0,
        tintR = 0.92f, tintG = 0.94f, tintB = 0.96f, baseRough = 0.42f
    )

    val rockPlacements: List<ModelPlacement>
    val fernPlacements: List<ModelPlacement>
    val shrubPlacements: List<ModelPlacement>
    val batches: List<PbrBatch>
    val wildlife: AmazonWildlife = AmazonWildlife(barkMat, rockMat)

    private val matInstance = FloatArray(16)
    private val identity = FloatArray(16).apply { android.opengl.Matrix.setIdentityM(this, 0) }

    init {
        val rng = Random(4201)
        val mudMb = MeshBuilder(16384, 16384)
        val rockMb = MeshBuilder(12288, 12288)
        val barkMb = MeshBuilder(32768, 32768)
        val woodMb = MeshBuilder(8192, 8192)
        val leafMb = MeshBuilder(32768, 32768)
        val rockPlacementsMut = mutableListOf<ModelPlacement>()
        val fernPlacementsMut = mutableListOf<ModelPlacement>()
        val shrubPlacementsMut = mutableListOf<ModelPlacement>()

        val amazonBankProfile = BiomeMeshPrimitives.BankProfile(
            r = 0.82f, g = 0.76f, b = 0.66f, rough = 0.88f,
            offsets = floatArrayOf(-1.1f, 0.0f, 2.5f, 9.5f, 34f),
            heights = floatArrayOf(-1.9f, 0.30f, 1.18f, 3.8f, 7.2f),
            jitter = 0.36f
        )

        // 1. Continuous sloping muddy rainforest riverbanks (main loop + tributary fork, zero gaps or cliff tears!)
        BiomeMeshPrimitives.buildBankRibbon(mudMb, AmazonTrack.mainSamples, AmazonTrack.forkSamples, closed = true, side = 1f, profile = amazonBankProfile)
        BiomeMeshPrimitives.buildBankRibbon(mudMb, AmazonTrack.mainSamples, AmazonTrack.forkSamples, closed = true, side = -1f, profile = amazonBankProfile)
        BiomeMeshPrimitives.buildBankRibbon(mudMb, AmazonTrack.forkSamples, AmazonTrack.mainSamples, closed = false, side = 1f, profile = amazonBankProfile)
        BiomeMeshPrimitives.buildBankRibbon(mudMb, AmazonTrack.forkSamples, AmazonTrack.mainSamples, closed = false, side = -1f, profile = amazonBankProfile)

        fun isInsideOtherWater(x: Float, z: Float, other: List<TrackSample>, pad: Float = 2.8f): Boolean {
            for (k in other.indices) {
                val o = other[k]
                val dx = x - o.x
                val dz = z - o.z
                if (dx * dx + dz * dz < (o.halfWidth + pad) * (o.halfWidth + pad)) return true
            }
            return false
        }

        // 2. Giant buttress-rooted Amazon trees + shoreline rocks + ferns/shrubs grounded on exact bank height
        fun populateTrees(samples: List<TrackSample>, otherSamples: List<TrackSample>, step: Int) {
            for (i in samples.indices step step) {
                val s = samples[i]
                for (side in floatArrayOf(-1f, 1f)) {
                    if (side < 0f && s.skipLeftWall) continue
                    if (side > 0f && s.skipRightWall) continue
                    val backOff = 2.8f + rng.nextFloat() * 5.0f
                    val tx = s.x + s.nx * side * (s.halfWidth + backOff)
                    val tz = s.z + s.nz * side * (s.halfWidth + backOff)
                    if (isInsideOtherWater(tx, tz, otherSamples, 3.0f)) continue

                    val treeH = 14f + rng.nextFloat() * 9.5f
                    val trunkR = 0.72f + rng.nextFloat() * 0.55f
                    val treeGroundY = BiomeMeshPrimitives.sampleBankHeight(backOff, amazonBankProfile)
                    addRainforestTree(barkMb, leafMb, tx, treeGroundY - 0.50f, tz, treeH, trunkR, -s.nx * side, -s.nz * side, rng)

                    // Dense background jungle wall tree for deep photographic immersion
                    val farOff = 11.5f + rng.nextFloat() * 12f
                    val fx = s.x + s.nx * side * (s.halfWidth + farOff)
                    val fz = s.z + s.nz * side * (s.halfWidth + farOff)
                    if (!isInsideOtherWater(fx, fz, otherSamples, 3.5f)) {
                        val farY = BiomeMeshPrimitives.sampleBankHeight(farOff, amazonBankProfile)
                        addRainforestTree(barkMb, leafMb, fx, farY - 0.65f, fz, treeH + 4.5f, trunkR * 1.15f, -s.nx * side, -s.nz * side, rng, hasCanopyOverhang = false)
                    }

                    // Natural half-submerged riverbank boulder clusters hugging wet mud waterline
                    val rOff = 0.45f + rng.nextFloat() * 1.55f
                    val rx = s.x + s.nx * side * (s.halfWidth + rOff)
                    val rz = s.z + s.nz * side * (s.halfWidth + rOff)
                    if (!isInsideOtherWater(rx, rz, otherSamples, 2.2f)) {
                        val rGroundY = BiomeMeshPrimitives.sampleBankHeight(rOff, amazonBankProfile)
                        if (rng.nextFloat() < 0.72f) {
                            BiomeMeshPrimitives.addShoreRockCluster(rockMb, rx, rGroundY, rz, 0.90f + rng.nextFloat() * 0.65f, 0.66f, 0.68f, 0.60f, rng)
                        }
                        if (rng.nextFloat() < 0.80f) {
                            rockPlacementsMut.add(
                                ModelPlacement(rx, rGroundY - 0.34f, rz, rng.nextFloat() * 360f, 1.35f + rng.nextFloat() * 1.35f)
                            )
                        }
                    }

                    // Scatter real Poly Haven scanned fern_02 clumps grounded right on the muddy bank
                    for (f in 0 until 2) {
                        val fOff = 1.6f + rng.nextFloat() * 4.8f
                        val fx2 = s.x + s.nx * side * (s.halfWidth + fOff)
                        val fz2 = s.z + s.nz * side * (s.halfWidth + fOff)
                        if (!isInsideOtherWater(fx2, fz2, otherSamples, 2.4f)) {
                            val fy = BiomeMeshPrimitives.sampleBankHeight(fOff, amazonBankProfile)
                            fernPlacementsMut.add(
                                ModelPlacement(fx2, fy - 0.14f, fz2, rng.nextFloat() * 360f, 3.2f + rng.nextFloat() * 2.2f)
                            )
                        }
                    }
                    // Scatter real Poly Haven scanned shrub_03 bushes right behind shoreline rocks
                    if (rng.nextFloat() < 0.85f) {
                        val sOff = 2.2f + rng.nextFloat() * 4.2f
                        val sx = s.x + s.nx * side * (s.halfWidth + sOff)
                        val sz = s.z + s.nz * side * (s.halfWidth + sOff)
                        if (!isInsideOtherWater(sx, sz, otherSamples, 2.4f)) {
                            val sy = BiomeMeshPrimitives.sampleBankHeight(sOff, amazonBankProfile)
                            shrubPlacementsMut.add(
                                ModelPlacement(sx, sy - 0.18f, sz, rng.nextFloat() * 360f, 8.5f + rng.nextFloat() * 4.5f)
                            )
                        }
                    }
                }
            }
        }
        populateTrees(AmazonTrack.mainSamples, AmazonTrack.forkSamples, step = 4)
        populateTrees(AmazonTrack.forkSamples, AmazonTrack.mainSamples, step = 4)

        // 3. Signature arching overhanging limbs + draping liana vines holding hanging anacondas!
        for ((idx, s) in AmazonTrack.archBranchSamples.withIndex()) {
            val side = if (idx % 2 == 0) 1f else -1f
            val baseX = s.x + s.nx * side * (s.halfWidth + 2.5f)
            val baseZ = s.z + s.nz * side * (s.halfWidth + 2.5f)
            val tipX = s.x - s.nx * side * (s.halfWidth * 0.35f)
            val tipZ = s.z - s.nz * side * (s.halfWidth * 0.35f)
            addArchingBough(barkMb, leafMb, baseX, 6.2f, baseZ, tipX, 5.5f, tipZ, rng)
            // Draping catenary liana vines hanging beside the anaconda
            for (v in 0 until 4) {
                val frac = 0.25f + v * 0.18f
                val vx = baseX + (tipX - baseX) * frac
                val vz = baseZ + (tipZ - baseZ) * frac
                addHangingVine(barkMb, vx, 5.7f + sin(frac * PI.toFloat()) * 1.1f, vz, 2.4f + rng.nextFloat() * 2.3f, rng)
            }
        }

        // 4. Mossy weathered wooden launch ramps
        for (r in AmazonTrack.ramps) {
            addMossyRamp(woodMb, r.x, r.z, r.yawRad, r.length, r.width, r.height)
        }

        // 5. Fallen mossy logs & subtle natural buoys
        for (o in AmazonTrack.obstacles) {
            when (o.kind) {
                ObstacleKind.FALLEN_LOG -> {
                    addFallenLog(woodMb, o.x, 0.08f, o.z, o.yawRad, length = 5.4f, radius = 0.48f)
                }
                ObstacleKind.BUOY_RED -> {
                    addNaturalBuoy(woodMb, o.x, o.z, 0.54f, 0.18f, 0.14f)
                }
                ObstacleKind.BUOY_GOLD -> {
                    addNaturalBuoy(woodMb, o.x, o.z, 0.58f, 0.48f, 0.18f)
                }
                else -> {}
            }
        }

        rockPlacements = rockPlacementsMut
        fernPlacements = fernPlacementsMut
        shrubPlacements = shrubPlacementsMut

        batches = listOf(
            PbrBatch(mudMb.build(intArrayOf(3, 3, 2, 3, 4)), mudMat, true, true, 0f),
            PbrBatch(rockMb.build(intArrayOf(3, 3, 2, 3, 4)), rockMat, true, true, 0f),
            PbrBatch(barkMb.build(intArrayOf(3, 3, 2, 3, 4)), barkMat, true, true, 0f),
            PbrBatch(woodMb.build(intArrayOf(3, 3, 2, 3, 4)), woodMat, true, true, 0f),
            PbrBatch(leafMb.build(intArrayOf(3, 3, 2, 3, 4)), leavesMat, true, false, 0f)
        )
    }

    fun draw(prog: ShaderProgram, timeSec: Float, camX: Float = 0f, camZ: Float = 0f) {
        val modelLoc = prog.loc("uModel")
        val useNorLoc = prog.loc("uUseNormalMap")
        val useRoughLoc = prog.loc("uUseRoughMap")
        val alphaLoc = prog.loc("uAlphaCutout")
        val metallicLoc = prog.loc("uMetallic")

        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, identity, 0)
        GLES30.glUniform1i(prog.loc("uAlbedoTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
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

        // Draw real Poly Haven scanned mossy rocks (`rock_moss_set_01.gltf`) with LOD culling
        rockGltfMesh?.let { mesh ->
            GLES30.glUniform1f(useNorLoc, 1f)
            GLES30.glUniform1f(useRoughLoc, 1f)
            GLES30.glUniform1f(alphaLoc, 0f)
            GLES30.glUniform1f(metallicLoc, 0f)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, rockGltfMat.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, rockGltfMat.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, rockGltfMat.roughness)
            for (p in rockPlacements) {
                if (!SceneryLod.isWithin(camX, camZ, p.x, p.z, SceneryLod.CULL_ROCK_GLTF_DIST)) continue
                Math3D.buildTransform(matInstance, p.x, p.y, p.z, p.yawDeg, 0f, 0f, p.scale, p.scale * 0.85f, p.scale)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, matInstance, 0)
                mesh.draw()
            }
        }

        // Draw real Poly Haven scanned jungle ferns (`fern_02.gltf` alpha cutout!) with LOD culling
        fernGltfMesh?.let { mesh ->
            GLES30.glUniform1f(useNorLoc, 1f)
            GLES30.glUniform1f(useRoughLoc, 0f)
            GLES30.glUniform1f(alphaLoc, 1f)
            GLES30.glUniform1f(metallicLoc, 0f)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fernGltfMat.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fernGltfMat.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fernGltfMat.roughness)
            for (p in fernPlacements) {
                if (!SceneryLod.isWithin(camX, camZ, p.x, p.z, SceneryLod.CULL_FERN_SHRUB_DIST)) continue
                Math3D.buildTransform(matInstance, p.x, p.y, p.z, p.yawDeg, 0f, 0f, p.scale, p.scale, p.scale)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, matInstance, 0)
                mesh.draw()
            }
        }

        // Draw real Poly Haven scanned riverside shrubs (`shrub_03.gltf` alpha cutout!) with LOD culling
        shrubGltfMesh?.let { mesh ->
            GLES30.glUniform1f(useNorLoc, 1f)
            GLES30.glUniform1f(useRoughLoc, 0f)
            GLES30.glUniform1f(alphaLoc, 1f)
            GLES30.glUniform1f(metallicLoc, 0f)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shrubGltfMat.albedo)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shrubGltfMat.normal)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shrubGltfMat.roughness)
            for (p in shrubPlacements) {
                if (!SceneryLod.isWithin(camX, camZ, p.x, p.z, SceneryLod.CULL_FERN_SHRUB_DIST)) continue
                Math3D.buildTransform(matInstance, p.x, p.y, p.z, p.yawDeg, 0f, 0f, p.scale, p.scale, p.scale)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, matInstance, 0)
                mesh.draw()
            }
        }

        // Draw animated Amazon wildlife (hanging/swimming snakes, caimans, macaws)
        wildlife.draw(prog, timeSec)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    fun release() {
        for (b in batches) b.mesh.release()
        mudMat.release()
        barkMat.release()
        woodMat.release()
        rockMat.release()
        leavesMat.release()
        rockGltfMat.release()
        fernGltfMat.release()
        shrubGltfMat.release()
        lampGltfMat.release()
        rockGltfMesh?.release()
        fernGltfMesh?.release()
        shrubGltfMesh?.release()
        lampGltfMesh?.release()
        wildlife.release()
    }

    // ─── Organic PBR Geometry Builders ────────────────────────────────────────────

    // Bank ribbon geometry now uses shared continuous BiomeMeshPrimitives.buildBankRibbon()

    private fun addRainforestTree(
        barkMb: MeshBuilder,
        leafMb: MeshBuilder,
        x: Float, y: Float, z: Float,
        height: Float,
        baseRadius: Float,
        inDirX: Float, inDirZ: Float,
        rng: Random,
        hasCanopyOverhang: Boolean = true
    ) {
        // Tapered slightly curved trunk
        val rings = 6
        val segs = 5
        val leanX = inDirX * (if (hasCanopyOverhang) 1.6f + rng.nextFloat() * 1.4f else 0.4f)
        val leanZ = inDirZ * (if (hasCanopyOverhang) 1.6f + rng.nextFloat() * 1.4f else 0.4f)
        val vb = barkMb.vertexCount(15)
        val stride = rings + 1
        for (s in 0..segs) {
            val t = s.toFloat() / segs
            val cx = x + leanX * t * t
            val cy = y + height * t
            val cz = z + leanZ * t * t
            val rad = baseRadius * when {
                t < 0.16f -> 1.65f - t * 3.8f // Buttress root flare!
                else -> (1f - t * 0.56f)
            }
            for (r in 0..rings) {
                val u = r.toFloat() / rings
                val ang = u * 2f * PI.toFloat()
                val flute = if (t < 0.25f) 1f + sin(ang * 4f) * 0.28f * (1f - t * 4f) else 1f
                val nx = cos(ang)
                val nz = sin(ang)
                barkMb.addFloats(
                    cx + nx * rad * flute, cy, cz + nz * rad * flute,
                    nx, 0.12f, nz,
                    u * 2.2f, t * 4.5f,
                    -nz, 0f, nx,
                    0.76f, 0.72f, 0.64f, 0.90f
                )
            }
        }
        for (s in 0 until segs) {
            for (r in 0 until rings) {
                val a = vb + s * stride + r
                val b = a + 1
                val c = a + stride + 1
                val d = a + stride
                barkMb.addQuad(a, b, c, d)
            }
        }

        // Angled primary limbs + layered real photographic leaf cluster cards radiating organically
        val topX = x + leanX
        val topY = y + height * 0.90f
        val topZ = z + leanZ
        if (hasCanopyOverhang) {
            val forkY = y + height * 0.56f
            val forkX = x + leanX * 0.6f
            val forkZ = z + leanZ * 0.6f
            for (limb in 0 until 4) {
                val la = limb * (PI.toFloat() * 0.5f) + rng.nextFloat() * 0.5f
                val reach = 2.6f + rng.nextFloat() * 1.8f
                val ldx = cos(la) * reach
                val ldz = sin(la) * reach
                BiomeMeshPrimitives.addTaperedColumn(barkMb, forkX, forkY, forkZ, 0.30f, 0.13f, height * 0.30f, 4, 0.68f, 0.62f, 0.54f, 0.90f, ldx, ldz)
                addLeafClusterCross(leafMb, forkX + ldx, forkY + height * 0.30f, forkZ + ldz, 5.2f + rng.nextFloat() * 2.0f, la, 0.78f + rng.nextFloat() * 0.22f)
            }
        }
        val clusterCount = if (hasCanopyOverhang) 10 else 7
        for (c in 0 until clusterCount) {
            val ang = (c.toFloat() / clusterCount) * 2f * PI.toFloat() + rng.nextFloat() * 0.6f
            val dist = 1.6f + rng.nextFloat() * 3.8f
            val cx = topX + cos(ang) * dist
            val cy = topY - 1.4f + rng.nextFloat() * 3.8f
            val cz = topZ + sin(ang) * dist
            val cardSize = 5.0f + rng.nextFloat() * 2.8f
            val shade = 0.68f + rng.nextFloat() * 0.32f
            addLeafClusterCross(leafMb, cx, cy, cz, cardSize, ang, shade)
        }
    }

    private fun addArchingBough(
        barkMb: MeshBuilder,
        leafMb: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        rng: Random
    ) {
        val segs = 7
        val rings = 5
        val stride = rings + 1
        val vb = barkMb.vertexCount(15)
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val cx = x0 + (x1 - x0) * t
            val cy = y0 + (y1 - y0) * t + sin(t * PI.toFloat()) * 1.35f
            val cz = z0 + (z1 - z0) * t
            val rad = 0.56f * (1f - t * 0.58f)
            for (r in 0..rings) {
                val u = r.toFloat() / rings
                val ang = u * 2f * PI.toFloat()
                val ny = cos(ang)
                val ns = sin(ang)
                barkMb.addFloats(
                    cx + ns * rad, cy + ny * rad, cz,
                    ns, ny, 0.1f,
                    u * 1.5f, t * 4f,
                    0f, 0f, 1f,
                    0.68f, 0.64f, 0.56f, 0.90f
                )
            }
            if (i % 2 == 1) {
                addLeafClusterCross(leafMb, cx, cy + 1.2f, cz, 4.2f, rng.nextFloat() * 6f, 0.72f)
            }
        }
        for (i in 0 until segs) {
            for (r in 0 until rings) {
                val a = vb + i * stride + r
                val b = a + 1
                val c = a + stride + 1
                val d = a + stride
                barkMb.addQuad(a, b, c, d)
            }
        }
    }

    private fun addHangingVine(mb: MeshBuilder, x: Float, topY: Float, z: Float, length: Float, rng: Random) {
        val vb = mb.vertexCount(15)
        val segs = 6
        val swayBias = (rng.nextFloat() - 0.5f) * 0.8f
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val vx = x + sin(t * 3.2f) * 0.25f + swayBias * t
            val vy = topY - t * length
            val vz = z + cos(t * 2.8f) * 0.22f
            val w = 0.08f
            mb.addFloats(vx - w, vy, vz, 0f, 0f, 1f, 0f, t * 3f, 1f, 0f, 0f, 0.42f, 0.50f, 0.30f, 0.86f)
            mb.addFloats(vx + w, vy, vz, 0f, 0f, 1f, 1f, t * 3f, 1f, 0f, 0f, 0.42f, 0.50f, 0.30f, 0.86f)
        }
        for (i in 0 until segs) {
            val a = vb + i * 2
            mb.addQuad(a, a + 1, a + 3, a + 2)
        }
    }

    private fun addLeafClusterCross(mb: MeshBuilder, cx: Float, cy: Float, cz: Float, size: Float, yaw: Float, shade: Float) {
        val hs = size * 0.5f
        val r = 0.72f * shade
        val g = 0.82f * shade
        val b = 0.62f * shade
        // Two crossed angled planes + 1 tilted horizontal umbrella card for natural volumetric foliage!
        for (k in 0 until 3) {
            val ang = yaw + k * (PI.toFloat() / 3f)
            val ux = cos(ang) * hs
            val uz = sin(ang) * hs
            val vb = mb.vertexCount(15)
            val tiltY = if (k == 2) hs * 0.35f else hs * 0.88f
            val flatOut = if (k == 2) 1.25f else 0.92f
            mb.addFloats(cx - ux * flatOut, cy - tiltY, cz - uz * flatOut, 0f, 1f, 0f, 0f, 1f, cos(ang), 0f, sin(ang), r, g, b, 0.82f)
            mb.addFloats(cx + ux * flatOut, cy - tiltY, cz + uz * flatOut, 0f, 1f, 0f, 1f, 1f, cos(ang), 0f, sin(ang), r, g, b, 0.82f)
            mb.addFloats(cx + ux * flatOut, cy + tiltY, cz + uz * flatOut, 0f, 1f, 0f, 1f, 0f, cos(ang), 0f, sin(ang), r, g, b, 0.82f)
            mb.addFloats(cx - ux * flatOut, cy + tiltY, cz - uz * flatOut, 0f, 1f, 0f, 0f, 0f, cos(ang), 0f, sin(ang), r, g, b, 0.82f)
            mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
        }
    }

    private fun addFallenLog(mb: MeshBuilder, cx: Float, cy: Float, cz: Float, yawRad: Float, length: Float, radius: Float) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)
        val segs = 4
        val rings = 8
        val stride = rings + 1
        val vb = mb.vertexCount(15)
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val along = (t - 0.5f) * length
            val lx = cx + fx * along
            val lz = cz + fz * along
            for (j in 0..rings) {
                val u = j.toFloat() / rings
                val ang = u * 2f * PI.toFloat()
                val cr = cos(ang); val sr = sin(ang)
                val nx = rx * cr
                val ny = sr
                val nz = rz * cr
                mb.addFloats(
                    lx + nx * radius, cy + ny * radius, lz + nz * radius,
                    nx, ny, nz,
                    u * 2f, t * 3f,
                    fx, 0f, fz,
                    0.78f, 0.78f, 0.68f, 0.88f
                )
            }
        }
        for (i in 0 until segs) {
            for (j in 0 until rings) {
                val a = vb + i * stride + j
                mb.addQuad(a, a + 1, a + stride + 1, a + stride)
            }
        }
    }

    private fun addMossyRamp(mb: MeshBuilder, cx: Float, cz: Float, yawRad: Float, length: Float, width: Float, height: Float) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)
        val hl = length * 0.5f; val hw = width * 0.5f
        val y0 = -0.25f
        val vb = mb.vertexCount(15)
        mb.addFloats(cx - fx * hl - rx * hw, y0, cz - fz * hl - rz * hw, 0f, 0.94f, -0.3f, 0f, 0f, rx, 0f, rz, 0.78f, 0.74f, 0.64f, 0.84f)
        mb.addFloats(cx - fx * hl + rx * hw, y0, cz - fz * hl + rz * hw, 0f, 0.94f, -0.3f, 2f, 0f, rx, 0f, rz, 0.78f, 0.74f, 0.64f, 0.84f)
        mb.addFloats(cx + fx * hl + rx * hw, height, cz + fz * hl + rz * hw, 0f, 0.94f, -0.3f, 2f, 3f, rx, 0f, rz, 0.84f, 0.76f, 0.62f, 0.82f)
        mb.addFloats(cx + fx * hl - rx * hw, height, cz + fz * hl - rz * hw, 0f, 0.94f, -0.3f, 0f, 3f, rx, 0f, rz, 0.84f, 0.76f, 0.62f, 0.82f)
        mb.addQuad(vb, vb + 1, vb + 2, vb + 3)

        // Side timber skirts
        val sb = mb.vertexCount(15)
        mb.addFloats(cx - fx * hl + rx * hw, y0, cz - fz * hl + rz * hw, rx, 0f, rz, 0f, 0f, fx, 0f, fz, 0.54f, 0.52f, 0.44f, 0.9f)
        mb.addFloats(cx + fx * hl + rx * hw, y0, cz + fz * hl + rz * hw, rx, 0f, rz, 3f, 0f, fx, 0f, fz, 0.54f, 0.52f, 0.44f, 0.9f)
        mb.addFloats(cx + fx * hl + rx * hw, height, cz + fz * hl + rz * hw, rx, 0f, rz, 3f, 1f, fx, 0f, fz, 0.54f, 0.52f, 0.44f, 0.9f)
        mb.addQuad(sb, sb + 1, sb + 2, sb)
    }

    private fun addNaturalBuoy(mb: MeshBuilder, cx: Float, cz: Float, r: Float, g: Float, b: Float) {
        val vb = mb.vertexCount(15)
        val rings = 8
        val rad = 0.58f
        val h = 0.95f
        for (i in 0..rings) {
            val u = i.toFloat() / rings
            val ang = u * 2f * PI.toFloat()
            val nx = cos(ang); val nz = sin(ang)
            mb.addFloats(cx + nx * rad, -0.1f, cz + nz * rad, nx, 0.1f, nz, u, 0f, -nz, 0f, nx, r, g, b, 0.58f)
            mb.addFloats(cx + nx * rad * 0.72f, h, cz + nz * rad * 0.72f, nx, 0.25f, nz, u, 1f, -nz, 0f, nx, r, g, b, 0.58f)
        }
        for (i in 0 until rings) {
            val a = vb + i * 2
            mb.addQuad(a, a + 2, a + 3, a + 1)
        }
    }
}
