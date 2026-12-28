package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3D Combat meshes matching VEHICLE_FS PBR vertex format:
 * pos(3), normal(3), uv(2), colorRough(4), metallic(1) = 13 floats per vertex.
 * Includes item crate, melee bo-staff/stick, homing water missile, protective shield bubble,
 * shockwave ring, and Arena Domain hemisphere dome.
 */
class CombatMeshBundle {
    val itemBoxMesh: GpuMesh
    val stickMesh: GpuMesh
    val missileMesh: GpuMesh
    val shieldMesh: GpuMesh
    val shockRingMesh: GpuMesh
    val domeMesh: GpuMesh

    init {
        val layout = intArrayOf(3, 3, 2, 4, 1)
        itemBoxMesh = MeshBuilder(1024, 1024).also { buildItemBox(it) }.build(layout)
        stickMesh = MeshBuilder(2048, 1024).also { buildMeleeStick(it) }.build(layout)
        missileMesh = MeshBuilder(2048, 1024).also { buildHomingWaterMissile(it) }.build(layout)
        shieldMesh = MeshBuilder(4096, 4096).also { buildSphere(it, radius = 2.65f, slices = 18, stacks = 12, rough = 0.08f, met = 0.72f) }.build(layout)
        shockRingMesh = MeshBuilder(2048, 2048).also { buildHorizontalRing(it, majorR = 1.0f, minorR = 0.085f) }.build(layout)
        domeMesh = MeshBuilder(4096, 4096).also { buildHemisphereDome(it, radius = 1.0f, slices = 28, stacks = 14) }.build(layout)
    }

    fun release() {
        itemBoxMesh.release()
        stickMesh.release()
        missileMesh.release()
        shieldMesh.release()
        shockRingMesh.release()
        domeMesh.release()
    }

    private fun buildItemBox(mb: MeshBuilder) {
        val s = 0.92f
        val r = 0.98f; val g = 0.86f; val b = 0.34f; val rough = 0.18f; val met = 0.65f
        val faces = arrayOf(
            arrayOf(floatArrayOf(-s, -s, s), floatArrayOf(s, -s, s), floatArrayOf(s, s, s), floatArrayOf(-s, s, s), floatArrayOf(0f, 0f, 1f)),
            arrayOf(floatArrayOf(s, -s, -s), floatArrayOf(-s, -s, -s), floatArrayOf(-s, s, -s), floatArrayOf(s, s, -s), floatArrayOf(0f, 0f, -1f)),
            arrayOf(floatArrayOf(s, -s, s), floatArrayOf(s, -s, -s), floatArrayOf(s, s, -s), floatArrayOf(s, s, s), floatArrayOf(1f, 0f, 0f)),
            arrayOf(floatArrayOf(-s, -s, -s), floatArrayOf(-s, -s, s), floatArrayOf(-s, s, s), floatArrayOf(-s, s, -s), floatArrayOf(-1f, 0f, 0f)),
            arrayOf(floatArrayOf(-s, s, s), floatArrayOf(s, s, s), floatArrayOf(s, s, -s), floatArrayOf(-s, s, -s), floatArrayOf(0f, 1f, 0f)),
            arrayOf(floatArrayOf(-s, -s, -s), floatArrayOf(s, -s, -s), floatArrayOf(s, -s, s), floatArrayOf(-s, -s, s), floatArrayOf(0f, -1f, 0f))
        )
        for (f in faces) {
            val vb = mb.vertexCount(13)
            val n = f[4]
            mb.addFloats(f[0][0], f[0][1], f[0][2], n[0], n[1], n[2], 0f, 1f, r, g, b, rough, met)
            mb.addFloats(f[1][0], f[1][1], f[1][2], n[0], n[1], n[2], 1f, 1f, r, g, b, rough, met)
            mb.addFloats(f[2][0], f[2][1], f[2][2], n[0], n[1], n[2], 1f, 0f, r, g, b, rough, met)
            mb.addFloats(f[3][0], f[3][1], f[3][2], n[0], n[1], n[2], 0f, 0f, r, g, b, rough, met)
            mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
        }
    }

    /** Reinforced hardwood melee bo-staff/stick with iron striking bands & glowing tip cap. */
    private fun buildMeleeStick(mb: MeshBuilder) {
        // Extended horizontally along +Z so rotating Y sweeps a wide visible strike arc!
        MeshGeo.cylinderZ(mb, 0f, 0f, 2.35f, 0.085f, 0.115f, 3.8f, 10, 0.88f, 0.60f, 0.28f, 0.52f, 0.08f)
        MeshGeo.cylinderZ(mb, 0f, 0f, 3.75f, 0.125f, 0.130f, 0.24f, 10, 0.92f, 0.94f, 0.96f, 0.22f, 0.92f)
        MeshGeo.cylinderZ(mb, 0f, 0f, 4.18f, 0.135f, 0.095f, 0.26f, 10, 1.0f, 0.84f, 0.36f, 0.18f, 0.88f)
        MeshGeo.cylinderZ(mb, 0f, 0f, 1.25f, 0.10f, 0.10f, 0.22f, 10, 0.92f, 0.94f, 0.96f, 0.22f, 0.92f)
    }

    /** Sleek torpedo-shaped homing water missile with nose cone, body collar & 4 hydro tail fins. */
    private fun buildHomingWaterMissile(mb: MeshBuilder) {
        MeshGeo.cylinderZ(mb, 0f, 0f, 0f, 0.24f, 0.28f, 1.35f, 12, 0.92f, 0.97f, 1.0f, 0.14f, 0.52f)
        MeshGeo.cylinderZ(mb, 0f, 0f, 0.95f, 0.28f, 0.03f, 0.62f, 12, 0.34f, 0.88f, 1.0f, 0.12f, 0.62f)
        MeshGeo.cylinderZ(mb, 0f, 0f, -0.78f, 0.18f, 0.24f, 0.24f, 10, 0.96f, 0.98f, 1.0f, 0.20f, 0.85f)
        // 4 cruciform stabilizing tail fins
        MeshGeo.box(mb, 0f, 0.34f, -0.52f, 0.055f, 0.36f, 0.42f, 0.22f, 0.80f, 1.0f, 0.16f, 0.65f)
        MeshGeo.box(mb, 0f, -0.34f, -0.52f, 0.055f, 0.36f, 0.42f, 0.22f, 0.80f, 1.0f, 0.16f, 0.65f)
        MeshGeo.box(mb, 0.34f, 0f, -0.52f, 0.36f, 0.055f, 0.42f, 0.22f, 0.80f, 1.0f, 0.16f, 0.65f)
        MeshGeo.box(mb, -0.34f, 0f, -0.52f, 0.36f, 0.055f, 0.42f, 0.22f, 0.80f, 1.0f, 0.16f, 0.65f)
    }

    private fun buildSphere(mb: MeshBuilder, radius: Float, slices: Int, stacks: Int, rough: Float, met: Float) {
        for (st in 0 until stacks) {
            val v0 = -PI.toFloat() * 0.5f + st.toFloat() / stacks * PI.toFloat()
            val v1 = -PI.toFloat() * 0.5f + (st + 1).toFloat() / stacks * PI.toFloat()
            for (sl in 0 until slices) {
                val u0 = sl.toFloat() / slices * 2f * PI.toFloat()
                val u1 = (sl + 1).toFloat() / slices * 2f * PI.toFloat()
                val vb = mb.vertexCount(13)
                emitSp(mb, radius, v0, u0, rough, met)
                emitSp(mb, radius, v0, u1, rough, met)
                emitSp(mb, radius, v1, u1, rough, met)
                emitSp(mb, radius, v1, u0, rough, met)
                mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
            }
        }
    }

    private fun buildHemisphereDome(mb: MeshBuilder, radius: Float, slices: Int, stacks: Int) {
        for (st in 0 until stacks) {
            val v0 = st.toFloat() / stacks * (PI.toFloat() * 0.5f)
            val v1 = (st + 1).toFloat() / stacks * (PI.toFloat() * 0.5f)
            for (sl in 0 until slices) {
                val u0 = sl.toFloat() / slices * 2f * PI.toFloat()
                val u1 = (sl + 1).toFloat() / slices * 2f * PI.toFloat()
                val vb = mb.vertexCount(13)
                emitSp(mb, radius, v0, u0, 0.08f, 0.8f)
                emitSp(mb, radius, v0, u1, 0.08f, 0.8f)
                emitSp(mb, radius, v1, u1, 0.08f, 0.8f)
                emitSp(mb, radius, v1, u0, 0.08f, 0.8f)
                mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
            }
        }
    }

    private fun emitSp(mb: MeshBuilder, radius: Float, lat: Float, lon: Float, rough: Float, met: Float) {
        val nx = cos(lat) * cos(lon)
        val ny = sin(lat)
        val nz = cos(lat) * sin(lon)
        mb.addFloats(nx * radius, ny * radius, nz * radius, nx, ny, nz, lon / 6.28f, lat / 3.14f, 0.98f, 0.98f, 0.98f, rough, met)
    }

    private fun buildHorizontalRing(mb: MeshBuilder, majorR: Float, minorR: Float) {
        val majorSegs = 36
        val minorSegs = 8
        for (i in 0 until majorSegs) {
            val u0 = i.toFloat() / majorSegs * 2f * PI.toFloat()
            val u1 = (i + 1).toFloat() / majorSegs * 2f * PI.toFloat()
            for (j in 0 until minorSegs) {
                val v0 = j.toFloat() / minorSegs * 2f * PI.toFloat()
                val v1 = (j + 1).toFloat() / minorSegs * 2f * PI.toFloat()
                val vb = mb.vertexCount(13)
                emitRing(mb, majorR, minorR, u0, v0)
                emitRing(mb, majorR, minorR, u1, v0)
                emitRing(mb, majorR, minorR, u1, v1)
                emitRing(mb, majorR, minorR, u0, v1)
                mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
            }
        }
    }

    private fun emitRing(mb: MeshBuilder, majorR: Float, minorR: Float, u: Float, v: Float) {
        val cu = cos(u); val su = sin(u)
        val cv = cos(v); val sv = sin(v)
        val r = majorR + minorR * cv
        mb.addFloats(r * cu, minorR * sv, r * su, cv * cu, sv, cv * su, u / 6.28f, v / 6.28f, 1f, 1f, 1f, 0.14f, 0.72f)
    }
}
