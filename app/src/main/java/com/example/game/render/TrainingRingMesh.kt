package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Photorealistic 3D floating yellow tutorial gate ring mesh:
 * - Sculpted tubular torus ring (standing upright across the water lane) with twin moored
 *   dark-rubber pontoon float pods anchoring it realistically on the river surface.
 * - Uses the standard VEHICLE_FS PBR vertex layout: pos(3), normal(3), uv(2), colorRough(4), metallic(1)
 *   so it picks up real sunlight, HDRI reflections, and ACES tone mapping with zero cartoon outlines.
 */
class TrainingRingMesh {
    val ringTorusMesh: GpuMesh
    val pontoonMesh: GpuMesh

    init {
        val attribs = intArrayOf(3, 3, 2, 4, 1)
        ringTorusMesh = MeshBuilder(6144, 3072).also { buildTorusArch(it) }.build(attribs)
        pontoonMesh = MeshBuilder(2048, 1024).also { buildPontoons(it) }.build(attribs)
    }

    fun release() {
        ringTorusMesh.release()
        pontoonMesh.release()
    }

    /** Upright circular safety-buoy ring hovering cleanly over the jet ski lane */
    private fun buildTorusArch(b: MeshBuilder) {
        val majorR = 4.0f
        val minorR = 0.25f
        val centerY = 3.05f
        val majorSegs = 28
        val minorSegs = 10

        // Bright neutral-white albedo so renderer tints active=yellow, missed=amber-red, passed=emerald
        val r = 0.98f; val g = 0.98f; val bl = 0.96f; val rough = 0.26f; val met = 0.18f

        for (i in 0 until majorSegs) {
            val u0 = i.toFloat() / majorSegs * 2f * PI.toFloat()
            val u1 = (i + 1).toFloat() / majorSegs * 2f * PI.toFloat()
            val cu0 = cos(u0); val su0 = sin(u0)
            val cu1 = cos(u1); val su1 = sin(u1)
            for (j in 0 until minorSegs) {
                val v0 = j.toFloat() / minorSegs * 2f * PI.toFloat()
                val v1 = (j + 1).toFloat() / minorSegs * 2f * PI.toFloat()

                val base = b.vertexCount(13)
                emitTorusVertex(b, majorR, minorR, centerY, cu0, su0, v0, i.toFloat() / majorSegs, j.toFloat() / minorSegs, r, g, bl, rough, met)
                emitTorusVertex(b, majorR, minorR, centerY, cu1, su1, v0, (i + 1).toFloat() / majorSegs, j.toFloat() / minorSegs, r, g, bl, rough, met)
                emitTorusVertex(b, majorR, minorR, centerY, cu1, su1, v1, (i + 1).toFloat() / majorSegs, (j + 1).toFloat() / minorSegs, r, g, bl, rough, met)
                emitTorusVertex(b, majorR, minorR, centerY, cu0, su0, v1, i.toFloat() / majorSegs, (j + 1).toFloat() / minorSegs, r, g, bl, rough, met)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }

    private fun emitTorusVertex(
        b: MeshBuilder,
        majorR: Float, minorR: Float, centerY: Float,
        cu: Float, su: Float, v: Float,
        uvU: Float, uvV: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val cv = cos(v); val sv = sin(v)
        val rad = majorR + minorR * cv
        val x = rad * cu
        val y = centerY + rad * su
        val z = minorR * sv
        val nx = cv * cu
        val ny = cv * su
        val nz = sv
        b.addFloats(x, y, z, nx, ny, nz, uvU, uvV, r, g, bl, rough, met)
    }

    /** Twin matte dark-rubber anchored float pods grounding the tutorial gate on the water */
    private fun buildPontoons(b: MeshBuilder) {
        val darkR = 0.14f; val darkG = 0.15f; val darkB = 0.17f; val rough = 0.78f; val met = 0.08f
        for (side in floatArrayOf(-1f, 1f)) {
            val px = side * 2.85f
            val rx = 0.42f; val ry = 0.28f; val rz = 1.05f
            val slices = 10; val stacks = 6
            for (st in 0 until stacks) {
                val v0 = -PI.toFloat() * 0.5f + st.toFloat() / stacks * PI.toFloat()
                val v1 = -PI.toFloat() * 0.5f + (st + 1).toFloat() / stacks * PI.toFloat()
                for (sl in 0 until slices) {
                    val u0 = sl.toFloat() / slices * 2f * PI.toFloat()
                    val u1 = (sl + 1).toFloat() / slices * 2f * PI.toFloat()
                    val p00x = cos(v0) * cos(u0); val p00y = sin(v0); val p00z = cos(v0) * sin(u0)
                    val p10x = cos(v0) * cos(u1); val p10y = sin(v0); val p10z = cos(v0) * sin(u1)
                    val p11x = cos(v1) * cos(u1); val p11y = sin(v1); val p11z = cos(v1) * sin(u1)
                    val p01x = cos(v1) * cos(u0); val p01y = sin(v1); val p01z = cos(v1) * sin(u0)
                    val base = b.vertexCount(13)
                    b.addFloats(px + p00x * rx, 0.05f + p00y * ry, p00z * rz, p00x, p00y, p00z, sl.toFloat() / slices, st.toFloat() / stacks, darkR, darkG, darkB, rough, met)
                    b.addFloats(px + p10x * rx, 0.05f + p10y * ry, p10z * rz, p10x, p10y, p10z, (sl + 1).toFloat() / slices, st.toFloat() / stacks, darkR, darkG, darkB, rough, met)
                    b.addFloats(px + p11x * rx, 0.05f + p11y * ry, p11z * rz, p11x, p11y, p11z, (sl + 1).toFloat() / slices, (st + 1).toFloat() / stacks, darkR, darkG, darkB, rough, met)
                    b.addFloats(px + p01x * rx, 0.05f + p01y * ry, p01z * rz, p01x, p01y, p01z, sl.toFloat() / slices, (st + 1).toFloat() / stacks, darkR, darkG, darkB, rough, met)
                    b.addQuad(base, base + 1, base + 2, base + 3)
                }
            }
        }
    }
}
