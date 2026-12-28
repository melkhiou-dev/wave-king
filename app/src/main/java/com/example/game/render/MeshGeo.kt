package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared 13-float VEHICLE_FS primitive geometry helpers used by character and combat mesh builders.
 * Vertex layout: pos(3), normal(3), uv(2), colorRough(4), metallic(1) = 13 floats.
 */
object MeshGeo {
    fun quad(
        b: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x3 - x0; val vy = y3 - y0; val vz = z3 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        val base = b.vertexCount(13)
        b.addFloats(x0, y0, z0, nx, ny, nz, 0f, 0f, r, g, bl, rough, met)
        b.addFloats(x1, y1, z1, nx, ny, nz, 1f, 0f, r, g, bl, rough, met)
        b.addFloats(x2, y2, z2, nx, ny, nz, 1f, 1f, r, g, bl, rough, met)
        b.addFloats(x3, y3, z3, nx, ny, nz, 0f, 1f, r, g, bl, rough, met)
        b.addQuad(base, base + 1, base + 2, base + 3)
    }

    fun box(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val hx = w * 0.5f; val hy = h * 0.5f; val hz = d * 0.5f
        quad(b, cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, r, g, bl, rough, met)
        quad(b, cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz, cx + hx, cy - hy, cz + hz, cx - hx, cy - hy, cz + hz, r, g, bl, rough, met)
    }

    fun rotatedBoxX(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        angleRad: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val hx = w * 0.5f; val hy = h * 0.5f; val hz = d * 0.5f
        val c = cos(angleRad); val s = sin(angleRad)
        fun pt(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> =
            Triple(cx + lx, cy + ly * c - lz * s, cz + ly * s + lz * c)
        val p0 = pt(-hx, -hy, hz); val p1 = pt(hx, -hy, hz); val p2 = pt(hx, hy, hz); val p3 = pt(-hx, hy, hz)
        val p4 = pt(-hx, -hy, -hz); val p5 = pt(hx, -hy, -hz); val p6 = pt(hx, hy, -hz); val p7 = pt(-hx, hy, -hz)
        quad(b, p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, p2.first, p2.second, p2.third, p3.first, p3.second, p3.third, r, g, bl, rough, met)
        quad(b, p5.first, p5.second, p5.third, p4.first, p4.second, p4.third, p7.first, p7.second, p7.third, p6.first, p6.second, p6.third, r, g, bl, rough, met)
        quad(b, p1.first, p1.second, p1.third, p5.first, p5.second, p5.third, p6.first, p6.second, p6.third, p2.first, p2.second, p2.third, r, g, bl, rough, met)
        quad(b, p4.first, p4.second, p4.third, p0.first, p0.second, p0.third, p3.first, p3.second, p3.third, p7.first, p7.second, p7.third, r, g, bl, rough, met)
        quad(b, p3.first, p3.second, p3.third, p2.first, p2.second, p2.third, p6.first, p6.second, p6.third, p7.first, p7.second, p7.third, r, g, bl, rough, met)
        quad(b, p4.first, p4.second, p4.third, p5.first, p5.second, p5.third, p1.first, p1.second, p1.third, p0.first, p0.second, p0.third, r, g, bl, rough, met)
    }

    fun rotatedBoxZ(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        angleRad: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val hx = w * 0.5f; val hy = h * 0.5f; val hz = d * 0.5f
        val c = cos(angleRad); val s = sin(angleRad)
        fun pt(lx: Float, ly: Float, lz: Float): Triple<Float, Float, Float> =
            Triple(cx + lx * c - ly * s, cy + lx * s + ly * c, cz + lz)
        val p0 = pt(-hx, -hy, hz); val p1 = pt(hx, -hy, hz); val p2 = pt(hx, hy, hz); val p3 = pt(-hx, hy, hz)
        val p4 = pt(-hx, -hy, -hz); val p5 = pt(hx, -hy, -hz); val p6 = pt(hx, hy, -hz); val p7 = pt(-hx, hy, -hz)
        quad(b, p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, p2.first, p2.second, p2.third, p3.first, p3.second, p3.third, r, g, bl, rough, met)
        quad(b, p5.first, p5.second, p5.third, p4.first, p4.second, p4.third, p7.first, p7.second, p7.third, p6.first, p6.second, p6.third, r, g, bl, rough, met)
        quad(b, p1.first, p1.second, p1.third, p5.first, p5.second, p5.third, p6.first, p6.second, p6.third, p2.first, p2.second, p2.third, r, g, bl, rough, met)
        quad(b, p4.first, p4.second, p4.third, p0.first, p0.second, p0.third, p3.first, p3.second, p3.third, p7.first, p7.second, p7.third, r, g, bl, rough, met)
        quad(b, p3.first, p3.second, p3.third, p2.first, p2.second, p2.third, p6.first, p6.second, p6.third, p7.first, p7.second, p7.third, r, g, bl, rough, met)
        quad(b, p4.first, p4.second, p4.third, p5.first, p5.second, p5.third, p1.first, p1.second, p1.third, p0.first, p0.second, p0.third, r, g, bl, rough, met)
    }

    fun cylinderY(
        b: MeshBuilder,
        cx: Float, yBot: Float, cz: Float,
        rBot: Float, rTop: Float, height: Float, segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until segs) {
            val a0 = i.toFloat() / segs * 2f * PI.toFloat()
            val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
            quad(
                b,
                cx + cos(a0) * rBot, yBot, cz + sin(a0) * rBot,
                cx + cos(a1) * rBot, yBot, cz + sin(a1) * rBot,
                cx + cos(a1) * rTop, yTop, cz + sin(a1) * rTop,
                cx + cos(a0) * rTop, yTop, cz + sin(a0) * rTop,
                r, g, bl, rough, met
            )
        }
    }

    fun cylinderZ(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        rBack: Float, rFront: Float, len: Float, segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val z0 = cz - len * 0.5f
        val z1 = cz + len * 0.5f
        for (i in 0 until segs) {
            val a0 = i.toFloat() / segs * 2f * PI.toFloat()
            val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
            quad(
                b,
                cx + cos(a0) * rBack, cy + sin(a0) * rBack, z0,
                cx + cos(a1) * rBack, cy + sin(a1) * rBack, z0,
                cx + cos(a1) * rFront, cy + sin(a1) * rFront, z1,
                cx + cos(a0) * rFront, cy + sin(a0) * rFront, z1,
                r, g, bl, rough, met
            )
        }
    }

    fun sphere(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        slices: Int, stacks: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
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
                b.addFloats(cx + p00x * rx, cy + p00y * ry, cz + p00z * rz, p00x, p00y, p00z, sl.toFloat() / slices, st.toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p10x * rx, cy + p10y * ry, cz + p10z * rz, p10x, p10y, p10z, (sl + 1).toFloat() / slices, st.toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p11x * rx, cy + p11y * ry, cz + p11z * rz, p11x, p11y, p11z, (sl + 1).toFloat() / slices, (st + 1).toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p01x * rx, cy + p01y * ry, cz + p01z * rz, p01x, p01y, p01z, sl.toFloat() / slices, (st + 1).toFloat() / stacks, r, g, bl, rough, met)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }
}
