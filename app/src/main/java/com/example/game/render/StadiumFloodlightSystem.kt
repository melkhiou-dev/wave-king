package com.example.game.render

import android.opengl.GLES30
import com.example.game.core.RaceTrack
import com.example.game.core.TrackSample
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure placement record for one football-stadium floodlight tower flanking the river track.
 * Kept free of GL types so placement geometry and grounding can be verified in JVM unit tests.
 */
data class FloodlightTower(
    val baseX: Float,
    val baseZ: Float,
    val groundY: Float,
    val aimX: Float,
    val aimZ: Float,
    val yawRad: Float,
    val headX: Float,
    val headY: Float,
    val headZ: Float,
    val towerHeight: Float,
    val side: Float
)

/**
 * Tall football-stadium floodlight towers, glowing multi-bulb LED/halogen lamp banks,
 * and soft volumetric light beams rendered exclusively during Night races.
 *
 * Placement & geometry live in [buildTowerPlacements] so unit tests can verify spacing,
 * zero-water-overlap, grounding, and inward aiming on all 10 tracks.
 */
class StadiumFloodlightSystem(track: RaceTrack) {

    val towers: List<FloodlightTower> = buildTowerPlacements(track)
    private val towerMesh: GpuMesh
    private val lampMesh: GpuMesh
    private val beamMesh: GpuMesh

    // Pre-allocated flat arrays uploaded to WATER_FS for the nearest 8 towers
    val activeLightPos = FloatArray(MAX_WATER_FLOODLIGHTS * 4)
    val activeLightAim = FloatArray(MAX_WATER_FLOODLIGHTS * 2)
    var activeLightCount: Int = 0
        private set

    init {
        towerMesh = buildTowerGeometry(towers)
        lampMesh = buildLampBankGeometry(towers)
        beamMesh = buildVolumetricBeamGeometry(towers)
    }

    /** Selects up to [MAX_WATER_FLOODLIGHTS] closest towers to the camera/player for water reflections. */
    fun updateNearestLights(refX: Float, refZ: Float) {
        if (towers.isEmpty()) {
            activeLightCount = 0
            return
        }
        val n = towers.size
        val picked = BooleanArray(n)
        var outIdx = 0
        val limit = minOf(MAX_WATER_FLOODLIGHTS, n)
        while (outIdx < limit) {
            var bestI = -1
            var bestD2 = Float.MAX_VALUE
            for (i in 0 until n) {
                if (picked[i]) continue
                val t = towers[i]
                val dx = t.headX - refX
                val dz = t.headZ - refZ
                val d2 = dx * dx + dz * dz
                if (d2 < bestD2) {
                    bestD2 = d2
                    bestI = i
                }
            }
            if (bestI < 0) break
            picked[bestI] = true
            val t = towers[bestI]
            val p4 = outIdx * 4
            activeLightPos[p4] = t.headX
            activeLightPos[p4 + 1] = t.headY
            activeLightPos[p4 + 2] = t.headZ
            activeLightPos[p4 + 3] = 1.0f
            val a2 = outIdx * 2
            activeLightAim[a2] = t.aimX
            activeLightAim[a2 + 1] = t.aimZ
            outIdx++
        }
        activeLightCount = outIdx
    }

    fun drawTowerBodies() {
        if (towers.isNotEmpty()) towerMesh.draw()
    }

    fun drawLampBanks() {
        if (towers.isNotEmpty()) lampMesh.draw()
    }

    fun drawBeams() {
        if (towers.isNotEmpty()) beamMesh.draw()
    }

    fun release() {
        towerMesh.release()
        lampMesh.release()
        beamMesh.release()
    }

    private fun buildTowerGeometry(list: List<FloodlightTower>): GpuMesh {
        val mb = MeshBuilder(maxOf(64, list.size * 1800), maxOf(64, list.size * 2600))
        val concreteR = 0.56f; val concreteG = 0.58f; val concreteB = 0.60f
        val steelR = 0.30f; val steelG = 0.34f; val steelB = 0.38f
        val hoodR = 0.14f; val hoodG = 0.16f; val hoodB = 0.20f

        for (t in list) {
            val fx = sin(t.yawRad)
            val fz = cos(t.yawRad)
            val rx = cos(t.yawRad)
            val rz = -sin(t.yawRad)

            // 1. Concrete foundation footing sunk firmly below water level (-2.2m) so nothing floats
            val plinthTop = t.groundY + 1.85f
            val plinthBot = -2.2f
            BiomeMeshPrimitives.addBox(
                mb, t.baseX, plinthBot, t.baseZ,
                3.3f, plinthTop - plinthBot, 3.3f,
                t.yawRad, concreteR, concreteG, concreteB, 0.88f
            )
            // Chamfered steel collar base plate
            BiomeMeshPrimitives.addBox(
                mb, t.baseX, plinthTop, t.baseZ,
                2.55f, 0.48f, 2.55f,
                t.yawRad, steelR, steelG, steelB, 0.45f
            )

            // 2. Tall tapered 4-leg galvanized steel lattice mast (like a football stadium tower)
            val mastBot = plinthTop + 0.40f
            val mastTop = t.groundY + t.towerHeight - 2.6f
            val mastH = (mastTop - mastBot).coerceAtLeast(10f)
            val levels = 6
            val baseHalf = 1.05f
            val topHalf = 0.46f

            for (lvl in 0 until levels) {
                val f0 = lvl.toFloat() / levels
                val f1 = (lvl + 1).toFloat() / levels
                val y0 = mastBot + mastH * f0
                val y1 = mastBot + mastH * f1
                val h0 = baseHalf + (topHalf - baseHalf) * f0
                val h1 = baseHalf + (topHalf - baseHalf) * f1

                // Four tapered corner leg struts
                val corners = arrayOf(
                    floatArrayOf(-1f, -1f),
                    floatArrayOf(1f, -1f),
                    floatArrayOf(1f, 1f),
                    floatArrayOf(-1f, 1f)
                )
                for (c in 0..3) {
                    val sx = corners[c][0]
                    val sz = corners[c][1]
                    val p0x = t.baseX + rx * (sx * h0) + fx * (sz * h0)
                    val p0z = t.baseZ + rz * (sx * h0) + fz * (sz * h0)
                    val p1x = t.baseX + rx * (sx * h1) + fx * (sz * h1)
                    val p1z = t.baseZ + rz * (sx * h1) + fz * (sz * h1)
                    addStrut(mb, p0x, y0, p0z, p1x, y1, p1z, 0.14f, steelR, steelG, steelB, 0.42f)
                }

                // Horizontal perimeter ring braces
                val ringY = y1
                for (c in 0..3) {
                    val a = corners[c]
                    val b = corners[(c + 1) % 4]
                    val ax = t.baseX + rx * (a[0] * h1) + fx * (a[1] * h1)
                    val az = t.baseZ + rz * (a[0] * h1) + fz * (a[1] * h1)
                    val bx = t.baseX + rx * (b[0] * h1) + fx * (b[1] * h1)
                    val bz = t.baseZ + rz * (b[0] * h1) + fz * (b[1] * h1)
                    addStrut(mb, ax, ringY, az, bx, ringY, bz, 0.085f, steelR, steelG, steelB, 0.44f)

                    // Diagonal X-cross lattice bars on each face
                    val p0ax = t.baseX + rx * (a[0] * h0) + fx * (a[1] * h0)
                    val p0az = t.baseZ + rz * (a[0] * h0) + fz * (a[1] * h0)
                    val p0bx = t.baseX + rx * (b[0] * h0) + fx * (b[1] * h0)
                    val p0bz = t.baseZ + rz * (b[0] * h0) + fz * (b[1] * h0)
                    addStrut(mb, p0ax, y0, p0az, bx, y1, bz, 0.055f, steelR * 0.9f, steelG * 0.9f, steelB * 0.9f, 0.46f)
                    addStrut(mb, p0bx, y0, p0bz, ax, y1, az, 0.055f, steelR * 0.9f, steelG * 0.9f, steelB * 0.9f, 0.46f)
                }
            }

            // 3. Maintenance service platform catwalk right below the lamp bank
            BiomeMeshPrimitives.addBox(
                mb,
                t.baseX + fx * 0.45f, mastTop - 0.15f, t.baseZ + fz * 0.45f,
                5.4f, 0.24f, 2.2f,
                t.yawRad, hoodR + 0.06f, hoodG + 0.06f, hoodB + 0.07f, 0.50f
            )

            // 4. Cantilever support arms reaching forward to hold the wide stadium light bank
            val armStartY = mastTop
            val armEndY = t.headY + 0.15f
            for (sSide in floatArrayOf(-1.8f, 0f, 1.8f)) {
                val ax = t.baseX + rx * sSide
                val az = t.baseZ + rz * sSide
                val bx = t.headX + rx * sSide - fx * 0.35f
                val bz = t.headZ + rz * sSide - fz * 0.35f
                addStrut(mb, ax, armStartY, az, bx, armEndY, bz, 0.11f, steelR, steelG, steelB, 0.38f)
            }

            // 5. Tilted stadium floodlight head housing & rear visor hood
            val headW = 6.2f
            val headH = 3.2f
            val headCx = t.headX - fx * 0.38f
            val headCz = t.headZ - fz * 0.38f
            BiomeMeshPrimitives.addBox(
                mb, headCx, t.headY - headH * 0.5f, headCz,
                headW, headH, 0.72f,
                t.yawRad, hoodR, hoodG, hoodB, 0.40f
            )
            // Top glare hood visor overhanging the front lamps
            BiomeMeshPrimitives.addBox(
                mb, t.headX + fx * 0.44f, t.headY + headH * 0.5f - 0.14f, t.headZ + fz * 0.44f,
                headW + 0.18f, 0.16f, 0.96f,
                t.yawRad, hoodR * 0.85f, hoodG * 0.85f, hoodB * 0.85f, 0.42f
            )
            // Side hood cheeks
            for (sideSign in floatArrayOf(-1f, 1f)) {
                BiomeMeshPrimitives.addBox(
                    mb,
                    t.headX + rx * (sideSign * headW * 0.5f) + fx * 0.22f,
                    t.headY - headH * 0.5f,
                    t.headZ + rz * (sideSign * headW * 0.5f) + fz * 0.22f,
                    0.16f, headH, 0.72f,
                    t.yawRad, hoodR * 0.9f, hoodG * 0.9f, hoodB * 0.9f, 0.44f
                )
            }
        }
        return mb.build(BiomeMeshPrimitives.PBR_LAYOUT)
    }

    /** Thin axis-aligned/angled strut rendered with 4 crisp sides using the 15-float PBR vertex format. */
    private fun addStrut(
        mb: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        radius: Float,
        r: Float, g: Float, b: Float, rough: Float
    ) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-4f)
        val ux = dx / len; val uy = dy / len; val uz = dz / len
        // Orthogonal frame (v1, v2)
        val refX = if (kotlin.math.abs(uy) < 0.9f) 0f else 1f
        val refY = if (kotlin.math.abs(uy) < 0.9f) 1f else 0f
        val refZ = 0f
        var v1x = uy * refZ - uz * refY
        var v1y = uz * refX - ux * refZ
        var v1z = ux * refY - uy * refX
        val v1Len = sqrt(v1x * v1x + v1y * v1y + v1z * v1z).coerceAtLeast(1e-4f)
        v1x /= v1Len; v1y /= v1Len; v1z /= v1Len
        val v2x = uy * v1z - uz * v1y
        val v2y = uz * v1x - ux * v1z
        val v2z = ux * v1y - uy * v1x

        val dirs = arrayOf(
            floatArrayOf(v1x, v1y, v1z),
            floatArrayOf(v2x, v2y, v2z),
            floatArrayOf(-v1x, -v1y, -v1z),
            floatArrayOf(-v2x, -v2y, -v2z)
        )
        for (i in 0..3) {
            val dA = dirs[i]
            val dB = dirs[(i + 1) % 4]
            val nx = (dA[0] + dB[0]) * 0.7071f
            val ny = (dA[1] + dB[1]) * 0.7071f
            val nz = (dA[2] + dB[2]) * 0.7071f
            val base = mb.vertexCount(15)
            mb.addFloats(x0 + dA[0] * radius, y0 + dA[1] * radius, z0 + dA[2] * radius, nx, ny, nz, 0f, 0f, ux, uy, uz, r, g, b, rough)
            mb.addFloats(x0 + dB[0] * radius, y0 + dB[1] * radius, z0 + dB[2] * radius, nx, ny, nz, 1f, 0f, ux, uy, uz, r, g, b, rough)
            mb.addFloats(x1 + dB[0] * radius, y1 + dB[1] * radius, z1 + dB[2] * radius, nx, ny, nz, 1f, 1f, ux, uy, uz, r, g, b, rough)
            mb.addFloats(x1 + dA[0] * radius, y1 + dA[1] * radius, z1 + dA[2] * radius, nx, ny, nz, 0f, 1f, ux, uy, uz, r, g, b, rough)
            mb.addQuad(base, base + 1, base + 2, base + 3)
        }
    }

    /** Builds the glowing 4×3 LED/halogen stadium lamp panel faces (pos(3), uv(2)). */
    private fun buildLampBankGeometry(list: List<FloodlightTower>): GpuMesh {
        val mb = MeshBuilder(maxOf(16, list.size * 24), maxOf(16, list.size * 24))
        val halfW = 2.88f
        val halfH = 1.40f
        for (t in list) {
            val fx = sin(t.yawRad)
            val fz = cos(t.yawRad)
            val rx = cos(t.yawRad)
            val rz = -sin(t.yawRad)
            // Tilt top forward over the water so lamps visibly aim downward at the track
            val topOff = 0.36f
            val botOff = 0.06f
            val cx = t.headX + fx * 0.04f
            val cz = t.headZ + fz * 0.04f
            val base = mb.vertexCount(5)
            // Bottom-left, Bottom-right, Top-right, Top-left
            mb.addFloats(cx - rx * halfW + fx * botOff, t.headY - halfH, cz - rz * halfW + fz * botOff, 0f, 0f)
            mb.addFloats(cx + rx * halfW + fx * botOff, t.headY - halfH, cz + rz * halfW + fz * botOff, 1f, 0f)
            mb.addFloats(cx + rx * halfW + fx * topOff, t.headY + halfH, cz + rz * halfW + fz * topOff, 1f, 1f)
            mb.addFloats(cx - rx * halfW + fx * topOff, t.headY + halfH, cz - rz * halfW + fz * topOff, 0f, 1f)
            mb.addQuad(base, base + 1, base + 2, base + 3)
        }
        return mb.build(intArrayOf(3, 2))
    }

    /**
     * Builds soft wide volumetric light shafts extending from each elevated stadium lamp head
     * diagonally downward toward the river surface (`pos(3), normal(3), tHeight(1)` = 7 floats).
     */
    private fun buildVolumetricBeamGeometry(list: List<FloodlightTower>): GpuMesh {
        val segs = 12
        val mb = MeshBuilder(maxOf(32, list.size * (segs + 1) * 14), maxOf(32, list.size * segs * 6))
        for (t in list) {
            // Aim vector from lamp head to water target
            val dirX = t.aimX - t.headX
            val dirY = 0.15f - t.headY
            val dirZ = t.aimZ - t.headZ
            val dLen = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ).coerceAtLeast(1f)
            val ux = dirX / dLen; val uy = dirY / dLen; val uz = dirZ / dLen

            // Orthogonal basis around beam direction
            val rx = cos(t.yawRad)
            val rz = -sin(t.yawRad)
            var bx = uy * rz - uz * 0f
            var by = uz * rx - ux * rz
            var bz = ux * 0f - uy * rx
            val bLen = sqrt(bx * bx + by * by + bz * bz).coerceAtLeast(1e-4f)
            bx /= bLen; by /= bLen; bz /= bLen

            // Cone starts slightly inside the lamp bank and fans generously across the river
            val topRx = 2.75f; val topRz = 1.25f
            val botRx = 11.5f; val botRz = 8.4f
            val base = mb.vertexCount(7)
            for (k in 0..segs) {
                val a = (k.toFloat() / segs) * (kotlin.math.PI.toFloat() * 2f)
                val ca = cos(a); val sa = sin(a)

                val tx = t.headX + rx * (ca * topRx) + bx * (sa * topRz)
                val ty = t.headY + by * (sa * topRz)
                val tz = t.headZ + rz * (ca * topRx) + bz * (sa * topRz)

                val ex = t.aimX + rx * (ca * botRx) + bx * (sa * botRz)
                val ey = 0.08f
                val ez = t.aimZ + rz * (ca * botRx) + bz * (sa * botRz)

                var nx = rx * ca + bx * sa
                var ny = by * sa
                var nz = rz * ca + bz * sa
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
                nx /= nLen; ny /= nLen; nz /= nLen

                // Top vertex (vT = 0 near lamp)
                mb.addFloats(tx, ty, tz, nx, ny, nz, 0f)
                // Bottom vertex (vT = 1 on water)
                mb.addFloats(ex, ey, ez, nx, ny, nz, 1f)
            }
            for (k in 0 until segs) {
                val i0 = base + k * 2
                val i1 = i0 + 1
                val i2 = i0 + 3
                val i3 = i0 + 2
                mb.addQuad(i0, i1, i2, i3)
            }
        }
        return mb.build(intArrayOf(3, 3, 1))
    }

    companion object {
        const val MAX_WATER_FLOODLIGHTS = 8

        /**
         * Pure placement function generating alternating left/right stadium floodlight towers
         * along the main track loop, skipping fork mouths and keeping bases cleanly on dry banks.
         */
        fun buildTowerPlacements(track: RaceTrack): List<FloodlightTower> {
            val main = track.mainSamples
            if (main.size < 8) return emptyList()
            val fork = track.forkSamples
            // Aim for ~12–16 well-spaced towering floodlights per circuit for smooth mobile performance
            val targetCount = 14
            val step = (main.size / targetCount).coerceAtLeast(4)
            val result = ArrayList<FloodlightTower>(targetCount + 2)
            var sideToggle = 1f

            var idx = 2
            while (idx < main.size) {
                val s = main[idx]
                // Check preferred side first, fallback to opposite side if fork opening is there
                var placed: FloodlightTower? = null
                for (attempt in 0..1) {
                    val side = if (attempt == 0) sideToggle else -sideToggle
                    val skip = if (side < 0f) s.skipLeftWall else s.skipRightWall
                    if (skip) continue
                    val bankOff = when (track.id) {
                        9 -> 5.6f // Venice quay sits tight beside the canals
                        5 -> 7.2f // Harbor quay promenade
                        else -> 6.8f
                    }
                    val bx = s.x + s.nx * side * (s.halfWidth + bankOff)
                    val bz = s.z + s.nz * side * (s.halfWidth + bankOff)
                    if (isTooCloseToWater(bx, bz, main, fork, excludeSample = s)) continue

                    // Aim slightly inward toward the racing centerline so beams crisscross dramatically
                    val aimX = s.x - s.nx * side * (s.halfWidth * 0.12f)
                    val aimZ = s.z - s.nz * side * (s.halfWidth * 0.12f)
                    val yawRad = atan2(aimX - bx, aimZ - bz)
                    val groundY = estimatedBankGroundY(track.id, bankOff)
                    val towerHeight = 23.5f + ((idx * 7) % 3) * 1.4f
                    val headForward = 1.85f
                    val headX = bx + sin(yawRad) * headForward
                    val headZ = bz + cos(yawRad) * headForward
                    val headY = groundY + towerHeight

                    placed = FloodlightTower(
                        baseX = bx,
                        baseZ = bz,
                        groundY = groundY,
                        aimX = aimX,
                        aimZ = aimZ,
                        yawRad = yawRad,
                        headX = headX,
                        headY = headY,
                        headZ = headZ,
                        towerHeight = towerHeight,
                        side = side
                    )
                    break
                }
                if (placed != null) {
                    result.add(placed)
                    sideToggle = -sideToggle
                }
                idx += step
            }
            return result
        }

        private fun isTooCloseToWater(
            px: Float, pz: Float,
            main: List<TrackSample>,
            fork: List<TrackSample>,
            excludeSample: TrackSample
        ): Boolean {
            for (o in main) {
                if (o === excludeSample) continue
                if (hypot(px - o.x, pz - o.z) < o.halfWidth + 2.6f) return true
            }
            for (o in fork) {
                if (hypot(px - o.x, pz - o.z) < o.halfWidth + 2.6f) return true
            }
            return false
        }

        private fun estimatedBankGroundY(trackId: Int, bankOff: Float): Float = when (trackId) {
            1 -> 1.85f
            2 -> 2.10f
            3 -> 2.55f
            4 -> 3.40f
            5 -> 1.95f
            6 -> 2.15f
            7 -> 2.60f
            8 -> 2.05f
            9 -> 1.25f
            else -> 2.00f + (bankOff - 6.0f).coerceAtLeast(0f) * 0.15f
        }

        /** Binds night stadium floodlight reflection uniforms cleanly on WATER_FS. */
        fun bindWaterUniforms(
            program: ShaderProgram,
            nightAmount: Float,
            system: StadiumFloodlightSystem?
        ) {
            val amount = if (system != null && system.activeLightCount > 0) nightAmount else 0f
            GLES30.glUniform1f(program.loc("uNightAmount"), amount)
            GLES30.glUniform1i(program.loc("uFloodlightCount"), if (amount > 0.01f) system!!.activeLightCount else 0)
            if (amount > 0.01f && system != null) {
                GLES30.glUniform4fv(program.loc("uFloodlights"), MAX_WATER_FLOODLIGHTS, system.activeLightPos, 0)
                GLES30.glUniform2fv(program.loc("uFloodlightAims"), MAX_WATER_FLOODLIGHTS, system.activeLightAim, 0)
            }
        }
    }
}
