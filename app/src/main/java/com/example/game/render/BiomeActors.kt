package com.example.game.render

import com.example.game.core.TrackSample
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Builds distinct lightweight animated 3D world props & wildlife for tracks #2..#8:
 * - #2 Nile: bobbing hippos, gliding crocodiles
 * - #4 Norway: breaching humpback whales in deep fjord lanes
 * - #5 Harbour: circling coastal seagulls soaring above the blue boats & stone ramparts
 * - #7 Greenland: slowly drifting pack icebergs & breaching orcas
 * - #8 Japan: floating warm dusk paper lanterns bobbing gently along the canal
 */
object BiomeActors {

    fun buildForTrack(
        trackId: Int,
        samples: List<TrackSample>,
        rockMat: PbrMaterialTex,
        woodMat: PbrMaterialTex,
        barkMat: PbrMaterialTex
    ): List<AnimatedBiomeActor> {
        val out = mutableListOf<AnimatedBiomeActor>()
        val rng = Random(trackId * 919 + 17)
        when (trackId) {
            2 -> { // Nile hippos & crocodiles
                for (i in 12 until samples.size step 22) {
                    val s = samples[i]
                    val side = if ((i / 22) % 2 == 0) 1f else -1f
                    val dist = s.halfWidth - 3.6f
                    val ax = s.x + s.nx * side * dist
                    val az = s.z + s.nz * side * dist
                    val isHippo = (i / 22) % 2 == 0
                    val mesh = if (isHippo) buildHippoMesh() else buildCrocMesh()
                    out.add(
                        AnimatedBiomeActor(
                            mesh = mesh,
                            material = if (isHippo) rockMat else barkMat,
                            baseX = ax, baseY = if (isHippo) -0.15f else 0.04f, baseZ = az,
                            yawDeg = (atan2(s.tx, s.tz) * 180f / PI.toFloat()) + (if (isHippo) 90f * side else 0f),
                            kind = AnimatedBiomeActor.Kind.BOB_GLIDE,
                            phase = rng.nextFloat() * 6.28f,
                            driftAxisX = s.tx, driftAxisZ = s.tz,
                            amp = if (isHippo) 0.14f else 1.4f
                        )
                    )
                }
            }
            4 -> { // Norway breaching humpback whales
                for (i in 18 until samples.size step 34) {
                    val s = samples[i]
                    val side = if ((i / 34) % 2 == 0) 1f else -1f
                    val dist = s.halfWidth - 5.0f
                    out.add(
                        AnimatedBiomeActor(
                            mesh = buildWhaleMesh(orca = false),
                            material = rockMat,
                            baseX = s.x + s.nx * side * dist, baseY = -1.6f, baseZ = s.z + s.nz * side * dist,
                            yawDeg = atan2(s.tx, s.tz) * 180f / PI.toFloat(),
                            kind = AnimatedBiomeActor.Kind.BREACH_ARC,
                            phase = rng.nextFloat() * 6.28f,
                            amp = 2.8f,
                            useRoughMap = false
                        )
                    )
                }
            }
            5 -> { // Essaouira harbour: soaring white-and-slate seagulls circling above boats & ramparts
                val step = (samples.size / 16).coerceAtLeast(5)
                var count = 0
                for (i in 4 until samples.size step step) {
                    if (count >= 16) break
                    val s = samples[i]
                    val radius = 14f + rng.nextFloat() * 14f
                    val height = 14f + rng.nextFloat() * 12f
                    out.add(
                        AnimatedBiomeActor(
                            mesh = buildSeagullMesh(),
                            material = rockMat,
                            baseX = s.x, baseY = height, baseZ = s.z,
                            yawDeg = rng.nextFloat() * 360f,
                            kind = AnimatedBiomeActor.Kind.CIRCLE_GLIDE,
                            phase = rng.nextFloat() * 6.28f,
                            amp = radius,
                            useNormalMap = false,
                            useRoughMap = false
                        )
                    )
                    count++
                }
            }
            7 -> { // Greenland drifting pack icebergs & breaching orcas
                for (i in 14 until samples.size step 24) {
                    val s = samples[i]
                    val side = if ((i / 24) % 2 == 0) 1f else -1f
                    val dist = s.halfWidth - 4.2f
                    val isOrca = (i / 24) % 3 == 1
                    out.add(
                        AnimatedBiomeActor(
                            mesh = if (isOrca) buildWhaleMesh(orca = true) else buildIcebergMesh(rng),
                            material = rockMat,
                            baseX = s.x + s.nx * side * dist,
                            baseY = if (isOrca) -1.4f else -0.4f,
                            baseZ = s.z + s.nz * side * dist,
                            yawDeg = atan2(s.tx, s.tz) * 180f / PI.toFloat() + rng.nextFloat() * 45f,
                            kind = if (isOrca) AnimatedBiomeActor.Kind.BREACH_ARC else AnimatedBiomeActor.Kind.DRIFT_ICEBERG,
                            phase = rng.nextFloat() * 6.28f,
                            driftAxisX = s.nx * side, driftAxisZ = s.nz * side,
                            amp = if (isOrca) 2.4f else 1.2f,
                            useRoughMap = false
                        )
                    )
                }
            }
            8 -> { // Japan warm floating dusk lanterns along edges
                for (i in 8 until samples.size step 16) {
                    val s = samples[i]
                    val side = if ((i / 16) % 2 == 0) 1f else -1f
                    val dist = s.halfWidth - 2.6f
                    out.add(
                        AnimatedBiomeActor(
                            mesh = buildLanternMesh(),
                            material = woodMat,
                            baseX = s.x + s.nx * side * dist, baseY = 0.08f, baseZ = s.z + s.nz * side * dist,
                            yawDeg = rng.nextFloat() * 360f,
                            kind = AnimatedBiomeActor.Kind.BOB_GLIDE,
                            phase = rng.nextFloat() * 6.28f,
                            amp = 0.12f,
                            useNormalMap = false,
                            useRoughMap = false
                        )
                    )
                }
            }
        }
        return out
    }

    private fun buildHippoMesh(): GpuMesh {
        val mb = MeshBuilder(1024, 1024)
        // Broad rounded torso + head snout + ears poking above Nile waterline
        BiomeMeshPrimitives.addBox(mb, 0f, 0f, 0f, 1.55f, 0.95f, 2.75f, 0f, 0.36f, 0.30f, 0.28f, 0.65f)
        BiomeMeshPrimitives.addBox(mb, 0f, 0.12f, 1.55f, 1.05f, 0.72f, 1.15f, 0f, 0.38f, 0.31f, 0.29f, 0.62f)
        BiomeMeshPrimitives.addBox(mb, -0.35f, 0.78f, 1.15f, 0.22f, 0.24f, 0.18f, 0f, 0.34f, 0.28f, 0.26f, 0.72f)
        BiomeMeshPrimitives.addBox(mb, 0.35f, 0.78f, 1.15f, 0.22f, 0.24f, 0.18f, 0f, 0.34f, 0.28f, 0.26f, 0.72f)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    private fun buildCrocMesh(): GpuMesh {
        val mb = MeshBuilder(1024, 1024)
        BiomeMeshPrimitives.addBox(mb, 0f, 0f, 0f, 0.68f, 0.34f, 2.4f, 0f, 0.34f, 0.38f, 0.24f, 0.68f)
        BiomeMeshPrimitives.addTaperedColumn(mb, 0f, 0.05f, 1.45f, 0.32f, 0.16f, 1.15f, 5, 0.32f, 0.36f, 0.22f, 0.68f)
        BiomeMeshPrimitives.addBox(mb, 0f, 0.05f, -1.65f, 0.36f, 0.26f, 1.8f, 0f, 0.30f, 0.34f, 0.21f, 0.70f)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    private fun buildWhaleMesh(orca: Boolean): GpuMesh {
        val mb = MeshBuilder(1024, 1024)
        val br = if (orca) 0.12f else 0.22f
        val bg = if (orca) 0.14f else 0.27f
        val bb = if (orca) 0.18f else 0.34f
        BiomeMeshPrimitives.addBox(mb, 0f, 0f, 0f, 2.1f, 1.55f, 6.4f, 0f, br, bg, bb, 0.36f)
        // White belly patch for orca or pale underside for humpback
        BiomeMeshPrimitives.addBox(mb, 0f, -0.18f, 0.4f, 1.65f, 0.42f, 4.4f, 0f, 1.45f, 1.48f, 1.52f, 0.42f)
        // Dorsal fin
        BiomeMeshPrimitives.addTaperedColumn(mb, 0f, 1.45f, -0.4f, 0.48f, 0.08f, if (orca) 1.55f else 0.75f, 4, br, bg, bb, 0.34f)
        // Tail fluke
        BiomeMeshPrimitives.addBox(mb, 0f, 0.28f, -3.5f, 3.2f, 0.22f, 1.05f, 0f, br, bg, bb, 0.36f)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    private fun buildIcebergMesh(rng: Random): GpuMesh {
        val mb = MeshBuilder(1024, 1024)
        val r = 2.2f + rng.nextFloat() * 1.4f
        val h = 3.2f + rng.nextFloat() * 2.8f
        BiomeMeshPrimitives.addTaperedColumn(mb, 0f, -0.6f, 0f, r, r * 0.45f, h, 6, 1.42f, 1.65f, 1.88f, 0.32f, wobble = 0.34f, rng = rng)
        BiomeMeshPrimitives.addTaperedColumn(mb, r * 0.55f, -0.4f, 0.6f, r * 0.62f, r * 0.2f, h * 0.65f, 5, 1.32f, 1.58f, 1.84f, 0.30f, wobble = 0.28f, rng = rng)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    private fun buildLanternMesh(): GpuMesh {
        val mb = MeshBuilder(256, 256)
        // Floating cedar base + warm glowing paper lantern cube
        BiomeMeshPrimitives.addBox(mb, 0f, 0f, 0f, 0.62f, 0.12f, 0.62f, 0f, 0.46f, 0.32f, 0.22f, 0.85f)
        BiomeMeshPrimitives.addBox(mb, 0f, 0.12f, 0f, 0.44f, 0.58f, 0.44f, 0f, 2.2f, 1.52f, 0.72f, 0.30f)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    private fun buildSeagullMesh(): GpuMesh {
        val mb = MeshBuilder(512, 512)
        // White gull torso + head/tail + swept angled wings with slate-grey wingtips
        BiomeMeshPrimitives.addBox(mb, 0f, 0f, 0f, 0.34f, 0.28f, 1.05f, 0f, 1.62f, 1.62f, 1.60f, 0.78f)
        BiomeMeshPrimitives.addBox(mb, -0.82f, 0.14f, 0.04f, 1.38f, 0.09f, 0.42f, 0.22f, 1.64f, 1.64f, 1.62f, 0.80f)
        BiomeMeshPrimitives.addBox(mb, 0.82f, 0.14f, 0.04f, 1.38f, 0.09f, 0.42f, -0.22f, 1.64f, 1.64f, 1.62f, 0.80f)
        // Dark slate wingtips & small orange beak
        BiomeMeshPrimitives.addBox(mb, -1.55f, 0.12f, -0.04f, 0.38f, 0.08f, 0.26f, 0.32f, 0.34f, 0.38f, 0.44f, 0.76f)
        BiomeMeshPrimitives.addBox(mb, 1.55f, 0.12f, -0.04f, 0.38f, 0.08f, 0.26f, -0.32f, 0.34f, 0.38f, 0.44f, 0.76f)
        BiomeMeshPrimitives.addBox(mb, 0f, 0.04f, 0.62f, 0.12f, 0.10f, 0.26f, 0f, 1.55f, 0.92f, 0.24f, 0.64f)
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }
}
