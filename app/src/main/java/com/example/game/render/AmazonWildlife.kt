package com.example.game.render

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.game.core.AmazonTrack
import com.example.game.core.JetSkiPhysics
import com.example.game.core.WildlifeAnchor
import com.example.game.core.WildlifeKind
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class WildlifeActor(val anchor: WildlifeAnchor) {
    var x = anchor.baseX
    var y = anchor.baseY
    var z = anchor.baseZ
    var yawRad = atan2(anchor.tx, anchor.tz)
    var warnCooldown = 0f
    var hitCooldown = 0f
}

/**
 * Animated realistic Amazon wildlife:
 * - Hanging anacondas coiled down from overhanging jungle branches
 * - Swimming anacondas undulating across the muddy river
 * - Armored caimans patrolling low along the waterline
 * - Overhead macaw parrots soaring & flapping through the misty canopy
 *
 * Strictly no blood: collisions trigger a warning beforehand and a safe slowdown bump.
 */
class AmazonWildlife(
    private val barkMat: PbrMaterialTex,
    private val rockMat: PbrMaterialTex
) {
    val actors: List<WildlifeActor> = AmazonTrack.wildlifeAnchors.map { WildlifeActor(it) }

    private val hangingSnakeMesh: GpuMesh = buildHangingSnakeMesh()
    private val swimmingSnakeMesh: GpuMesh = buildSwimmingSnakeMesh()
    private val caimanMesh: GpuMesh = buildCaimanMesh()
    private val parrotBodyMesh: GpuMesh = buildParrotBodyMesh()
    private val parrotWingLeftMesh: GpuMesh = buildParrotWingMesh(side = -1f)
    private val parrotWingRightMesh: GpuMesh = buildParrotWingMesh(side = 1f)

    private val matModel = FloatArray(16)
    private val matWing = FloatArray(16)
    private val matTmp = FloatArray(16)

    fun update(
        dt: Float,
        timeSec: Float,
        playerSki: JetSkiPhysics,
        isRacing: Boolean,
        onWarning: (String) -> Unit,
        onHit: (String) -> Unit
    ) {
        for (a in actors) {
            if (a.warnCooldown > 0f) a.warnCooldown -= dt
            if (a.hitCooldown > 0f) a.hitCooldown -= dt
            val an = a.anchor
            when (an.kind) {
                WildlifeKind.SNAKE_HANGING -> {
                    // Gentle swaying down from overhanging branch right above the river
                    a.x = an.baseX + an.nx * sin(timeSec * 0.85f + an.phase) * 0.45f
                    a.z = an.baseZ + an.nz * sin(timeSec * 0.85f + an.phase) * 0.45f
                    a.y = an.baseY
                    a.yawRad = atan2(an.nx, an.nz) + sin(timeSec * 0.55f + an.phase) * 0.3f
                }
                WildlifeKind.SNAKE_SWIMMING -> {
                    // Smooth transverse swimming across the brown river
                    val sway = sin(timeSec * 0.28f + an.phase)
                    val lat = sway * (an.halfWidth * 0.68f)
                    val dirSign = if (cos(timeSec * 0.28f + an.phase) >= 0f) 1f else -1f
                    a.x = an.baseX + an.nx * lat
                    a.z = an.baseZ + an.nz * lat
                    a.y = 0.04f + sin(timeSec * 2.1f + an.phase) * 0.03f
                    a.yawRad = atan2(an.nx * dirSign, an.nz * dirSign)
                }
                WildlifeKind.CAIMAN -> {
                    // Slow stealth patrol parallel/diagonal along the muddy waterline
                    val along = sin(timeSec * 0.14f + an.phase) * 14f
                    val across = cos(timeSec * 0.22f + an.phase) * 2.8f
                    val vx = an.tx * cos(timeSec * 0.14f + an.phase) * 14f * 0.14f -
                        an.nx * sin(timeSec * 0.22f + an.phase) * 2.8f * 0.22f
                    val vz = an.tz * cos(timeSec * 0.14f + an.phase) * 14f * 0.14f -
                        an.nz * sin(timeSec * 0.22f + an.phase) * 2.8f * 0.22f
                    a.x = an.baseX + an.tx * along + an.nx * across
                    a.z = an.baseZ + an.tz * along + an.nz * across
                    a.y = 0.02f + sin(timeSec * 1.4f + an.phase) * 0.02f
                    if (hypot(vx, vz) > 0.01f) a.yawRad = atan2(vx, vz)
                }
                WildlifeKind.PARROT -> {
                    // Wide lazy soaring loop high through the misty Amazon canopy
                    val ang = timeSec * 0.34f + an.phase
                    val rad = 20f + (an.id % 3) * 7f
                    a.x = an.baseX + cos(ang) * rad
                    a.z = an.baseZ + sin(ang) * rad
                    a.y = an.baseY + sin(timeSec * 1.1f + an.phase) * 1.3f
                    a.yawRad = atan2(-sin(ang), cos(ang))
                }
            }

            if (!isRacing || an.kind == WildlifeKind.PARROT) continue

            // Warning alert before reaching dangerous swimming snakes or caimans
            val dx = playerSki.x - a.x
            val dz = playerSki.z - a.z
            val dist = hypot(dx, dz)
            val isHanging = an.kind == WildlifeKind.SNAKE_HANGING
            val warnDist = if (isHanging) 20f else 25f
            if (dist < warnDist && dist > 4.5f && a.warnCooldown <= 0f) {
                a.warnCooldown = 5.5f
                val label = when (an.kind) {
                    WildlifeKind.CAIMAN -> "DANGER: CAIMAN AHEAD"
                    WildlifeKind.SNAKE_HANGING -> "DANGER: ANACONDA OVERHEAD"
                    else -> "DANGER: ANACONDA AHEAD"
                }
                onWarning(label)
            }

            // Safe non-lethal bump & slowdown collision (no blood!)
            val hitRadius = if (an.kind == WildlifeKind.CAIMAN) 2.4f else 1.9f
            val vertHit = if (isHanging) playerSki.y > 0.9f else playerSki.y < 1.15f
            if (dist < hitRadius && vertHit && a.hitCooldown <= 0f) {
                a.hitCooldown = 2.4f
                val inv = 1f / dist.coerceAtLeast(0.01f)
                playerSki.applyWildlifeBump(dx * inv * 6.5f, dz * inv * 6.5f, slowSec = 1.25f)
                val msg = if (an.kind == WildlifeKind.CAIMAN) "CAIMAN BUMP · SLOWED" else "ANACONDA · SLOWED"
                onHit(msg)
            }
        }
    }

    fun draw(prog: ShaderProgram, timeSec: Float) {
        val modelLoc = prog.loc("uModel")
        val useNorLoc = prog.loc("uUseNormalMap")
        val useRoughLoc = prog.loc("uUseRoughMap")
        val alphaLoc = prog.loc("uAlphaCutout")
        val metallicLoc = prog.loc("uMetallic")
        GLES30.glUniform1f(useNorLoc, 1f)
        GLES30.glUniform1f(useRoughLoc, 1f)
        GLES30.glUniform1f(alphaLoc, 0f)
        GLES30.glUniform1f(metallicLoc, 0.04f)

        // Bind wet mossy rock/bark PBR maps for natural scaly reptile texture
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, barkMat.albedo)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, barkMat.normal)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, barkMat.roughness)

        for (a in actors) {
            val an = a.anchor
            val yawDeg = a.yawRad * 180f / PI.toFloat()
            when (an.kind) {
                WildlifeKind.SNAKE_HANGING -> {
                    val swayRoll = sin(timeSec * 1.1f + an.phase) * 9f
                    Math3D.buildTransform(matModel, a.x, a.y, a.z, yawDeg, 0f, swayRoll, an.scale, an.scale, an.scale)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matModel, 0)
                    hangingSnakeMesh.draw()
                }
                WildlifeKind.SNAKE_SWIMMING -> {
                    val swimSway = sin(timeSec * 4.4f + an.phase) * 8f
                    Math3D.buildTransform(matModel, a.x, a.y, a.z, yawDeg + swimSway, 0f, 0f, an.scale, an.scale, an.scale)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matModel, 0)
                    swimmingSnakeMesh.draw()
                }
                WildlifeKind.CAIMAN -> {
                    val tailRock = sin(timeSec * 3.1f + an.phase) * 4.5f
                    Math3D.buildTransform(matModel, a.x, a.y, a.z, yawDeg + tailRock, 0f, 0f, an.scale, an.scale, an.scale)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matModel, 0)
                    caimanMesh.draw()
                }
                WildlifeKind.PARROT -> {
                    val bank = sin(timeSec * 1.1f + an.phase) * 10f
                    Math3D.buildTransform(matModel, a.x, a.y, a.z, yawDeg, 6f, bank, 1.1f, 1.1f, 1.1f)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matModel, 0)
                    parrotBodyMesh.draw()
                    val flap = sin(timeSec * 9.5f + an.phase) * 34f
                    Matrix.setIdentityM(matTmp, 0)
                    Matrix.rotateM(matTmp, 0, flap, 0f, 0f, 1f)
                    Matrix.multiplyMM(matWing, 0, matModel, 0, matTmp, 0)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matWing, 0)
                    parrotWingLeftMesh.draw()
                    Matrix.setIdentityM(matTmp, 0)
                    Matrix.rotateM(matTmp, 0, -flap, 0f, 0f, 1f)
                    Matrix.multiplyMM(matWing, 0, matModel, 0, matTmp, 0)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, matWing, 0)
                    parrotWingRightMesh.draw()
                }
            }
        }
        // Silence unused warning cleanly while keeping rockMat available if needed
        rockMat.hashCode()
    }

    fun release() {
        hangingSnakeMesh.release()
        swimmingSnakeMesh.release()
        caimanMesh.release()
        parrotBodyMesh.release()
        parrotWingLeftMesh.release()
        parrotWingRightMesh.release()
    }

    // ─── Organic multi-segment tubular mesh builders (15 floats/vert) ─────────────

    private fun buildHangingSnakeMesh(): GpuMesh {
        val mb = MeshBuilder(4096, 4096)
        val segs = 28
        val rings = 8
        val centers = Array(segs + 1) { i ->
            val t = i.toFloat() / segs
            // Coils gracefully downward 4.2m from overhead branch
            val x = sin(t * PI.toFloat() * 3.1f) * (0.48f * (1f - t * 0.35f))
            val y = -t * 4.2f
            val z = cos(t * PI.toFloat() * 2.4f) * (0.36f * (1f - t * 0.3f))
            val r = when {
                t < 0.1f -> 0.16f + t * 0.5f
                t < 0.88f -> 0.21f * (1f - t * 0.32f)
                t < 0.94f -> 0.19f // Slightly broader jaw/head silhouette at bottom
                else -> 0.08f
            }
            floatArrayOf(x, y, z, r)
        }
        addTube(mb, centers, rings, 0.36f, 0.42f, 0.22f, 0.32f)
        return mb.build(intArrayOf(3, 3, 2, 3, 4))
    }

    private fun buildSwimmingSnakeMesh(): GpuMesh {
        val mb = MeshBuilder(4096, 4096)
        val segs = 24
        val rings = 8
        val centers = Array(segs + 1) { i ->
            val t = i.toFloat() / segs
            val z = (0.5f - t) * 5.6f
            val x = sin(t * PI.toFloat() * 4.2f) * 0.44f
            val y = (if (t < 0.14f) (0.14f - t) * 2.1f else 0.02f) + cos(t * PI.toFloat() * 3.0f) * 0.06f
            val r = when {
                t < 0.07f -> 0.10f + t * 1.4f
                t < 0.14f -> 0.19f
                else -> (0.19f * (1f - (t - 0.14f) * 0.85f)).coerceAtLeast(0.03f)
            }
            floatArrayOf(x, y, z, r)
        }
        addTube(mb, centers, rings, 0.34f, 0.40f, 0.20f, 0.26f)
        return mb.build(intArrayOf(3, 3, 2, 3, 4))
    }

    private fun buildCaimanMesh(): GpuMesh {
        val mb = MeshBuilder(4096, 4096)
        // Armored low-profile body + snout + undulating tail
        val segs = 20
        val rings = 10
        val centers = Array(segs + 1) { i ->
            val t = i.toFloat() / segs
            val z = (0.5f - t) * 4.6f
            val x = if (t > 0.52f) sin((t - 0.52f) * 6.5f) * 0.22f else 0f
            val y = when {
                t < 0.14f -> 0.12f // Snout skimming water
                t < 0.24f -> 0.20f // Raised brow/eyes
                t < 0.58f -> 0.16f // Low armored back
                else -> 0.08f      // Low undulating tail
            }
            val r = when {
                t < 0.06f -> 0.12f + t * 1.8f
                t < 0.22f -> 0.24f + (t - 0.06f) * 0.5f
                t < 0.52f -> 0.39f
                else -> (0.38f * (1f - (t - 0.52f) * 1.72f)).coerceAtLeast(0.05f)
            }
            floatArrayOf(x, y, z, r)
        }
        addTube(mb, centers, rings, 0.28f, 0.31f, 0.20f, 0.28f, flattenY = 0.58f)
        // Subtle osteoderm dorsal ridge spines
        for (i in 4 until 16) {
            val c = centers[i]
            addOrientedBox(mb, c[0], c[1] + c[3] * 0.54f, c[2], 0.11f, 0.09f, 0.22f, 0.20f, 0.22f, 0.14f, 0.36f)
        }
        // Splayed fore/hind legs near waterline
        for (side in floatArrayOf(-1f, 1f)) {
            addOrientedBox(mb, side * 0.44f, 0.05f, 0.78f, 0.42f, 0.14f, 0.24f, 0.24f, 0.27f, 0.18f, 0.32f)
            addOrientedBox(mb, side * 0.46f, 0.05f, -0.52f, 0.46f, 0.14f, 0.28f, 0.24f, 0.27f, 0.18f, 0.32f)
        }
        return mb.build(intArrayOf(3, 3, 2, 3, 4))
    }

    private fun buildParrotBodyMesh(): GpuMesh {
        val mb = MeshBuilder(1024, 1024)
        val centers = arrayOf(
            floatArrayOf(0f, 0.02f, 0.45f, 0.05f),
            floatArrayOf(0f, 0.03f, 0.25f, 0.13f),
            floatArrayOf(0f, 0.0f, 0.0f, 0.16f),
            floatArrayOf(0f, -0.02f, -0.35f, 0.10f),
            floatArrayOf(0f, -0.03f, -0.82f, 0.04f)
        )
        // Muted natural scarlet macaw crimson
        addTube(mb, centers, 7, 0.62f, 0.20f, 0.16f, 0.68f)
        return mb.build(intArrayOf(3, 3, 2, 3, 4))
    }

    private fun buildParrotWingMesh(side: Float): GpuMesh {
        val mb = MeshBuilder(512, 256)
        // Natural feathered swept wing with dark blue-teal wingtips
        val base = mb.vertexCount(15)
        mb.addFloats(0f, 0.02f, 0.18f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0.58f, 0.22f, 0.16f, 0.72f)
        mb.addFloats(0f, 0.02f, -0.18f, 0f, 1f, 0f, 0f, 1f, 1f, 0f, 0f, 0.20f, 0.34f, 0.48f, 0.72f)
        mb.addFloats(side * 0.92f, 0.06f, -0.08f, 0f, 1f, 0f, 1f, 0.6f, 1f, 0f, 0f, 0.16f, 0.28f, 0.44f, 0.72f)
        mb.addFloats(side * 0.62f, 0.04f, 0.20f, 0f, 1f, 0f, 0.7f, 0f, 1f, 0f, 0f, 0.64f, 0.54f, 0.18f, 0.72f)
        mb.addTriangle(base, base + 1, base + 2)
        mb.addTriangle(base, base + 2, base + 3)
        return mb.build(intArrayOf(3, 3, 2, 3, 4))
    }

    private fun addTube(
        mb: MeshBuilder,
        centers: Array<FloatArray>,
        rings: Int,
        rCol: Float, gCol: Float, bCol: Float,
        rough: Float,
        flattenY: Float = 1f
    ) {
        val baseIdx = mb.vertexCount(15)
        val stride = rings + 1
        for (i in centers.indices) {
            val c = centers[i]
            val prev = centers[maxOf(0, i - 1)]
            val next = centers[minOf(centers.lastIndex, i + 1)]
            var tx = next[0] - prev[0]
            var ty = next[1] - prev[1]
            var tz = next[2] - prev[2]
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            tx /= tLen; ty /= tLen; tz /= tLen

            // Robust frame orthogonal to tangent
            val upX = if (kotlin.math.abs(ty) < 0.9f) 0f else 1f
            val upY = if (kotlin.math.abs(ty) < 0.9f) 1f else 0f
            val upZ = 0f
            var rx = ty * upZ - tz * upY
            var ry = tz * upX - tx * upZ
            var rz = tx * upY - ty * upX
            val rLen = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-5f)
            rx /= rLen; ry /= rLen; rz /= rLen
            val ux = ry * tz - rz * ty
            val uy = rz * tx - rx * tz
            val uz = rx * ty - ry * tx

            val vUv = i.toFloat() / centers.lastIndex.coerceAtLeast(1) * 3f
            val radius = c[3]
            for (j in 0..rings) {
                val uFrac = j.toFloat() / rings
                val ang = uFrac * 2f * PI.toFloat()
                val ca = cos(ang)
                val sa = sin(ang)
                val nx = rx * ca + ux * sa
                val ny = ry * ca + uy * sa
                val nz = rz * ca + uz * sa
                val px = c[0] + nx * radius
                val py = c[1] + ny * radius * flattenY
                val pz = c[2] + nz * radius
                // Subtle natural mottling along bands
                val band = 0.82f + 0.18f * sin(i * 1.4f + sa * 1.2f)
                mb.addFloats(
                    px, py, pz,
                    nx, ny, nz,
                    uFrac * 1.5f, vUv,
                    tx, ty, tz,
                    rCol * band, gCol * band, bCol * band, rough
                )
            }
        }
        for (i in 0 until centers.lastIndex) {
            for (j in 0 until rings) {
                val a = baseIdx + i * stride + j
                val b = a + 1
                val c = a + stride + 1
                val d = a + stride
                mb.addQuad(a, b, c, d)
            }
        }
    }

    private fun addOrientedBox(
        mb: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, rough: Float
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val base = mb.vertexCount(15)
        fun face(nx: Float, ny: Float, nz: Float, tx: Float, ty: Float, tz: Float, pts: FloatArray) {
            val vb = mb.vertexCount(15)
            for (k in 0 until 4) {
                val u = if (k == 1 || k == 2) 1f else 0f
                val v = if (k >= 2) 1f else 0f
                mb.addFloats(cx + pts[k * 3], cy + pts[k * 3 + 1], cz + pts[k * 3 + 2], nx, ny, nz, u, v, tx, ty, tz, r, g, b, rough)
            }
            mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
        }
        face(0f, 1f, 0f, 1f, 0f, 0f, floatArrayOf(-hx, hy, -hz, hx, hy, -hz, hx, hy, hz, -hx, hy, hz))
        face(1f, 0f, 0f, 0f, 0f, 1f, floatArrayOf(hx, -hy, -hz, hx, -hy, hz, hx, hy, hz, hx, hy, -hz))
        face(-1f, 0f, 0f, 0f, 0f, -1f, floatArrayOf(-hx, -hy, hz, -hx, -hy, -hz, -hx, hy, -hz, -hx, hy, hz))
        face(0f, 0f, 1f, 1f, 0f, 0f, floatArrayOf(-hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz))
        face(0f, 0f, -1f, -1f, 0f, 0f, floatArrayOf(hx, -hy, -hz, -hx, -hy, -hz, -hx, hy, -hz, hx, hy, -hz))
        base.hashCode()
    }
}
