package com.example.game.render

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.random.Random

/**
 * Dynamic tropical rain streaks & drifting low river mist billboards for the Amazon track.
 * Scales smoothly with GraphicsQuality to maintain 60 FPS on phones.
 */
class RainMistSystem(private val maxDrops: Int = 240, private val maxMist: Int = 34) {
    private val rng = Random(777)

    private val dropX = FloatArray(maxDrops) { (rng.nextFloat() - 0.5f) * 38f }
    private val dropY = FloatArray(maxDrops) { rng.nextFloat() * 19f }
    private val dropZ = FloatArray(maxDrops) { (rng.nextFloat() - 0.5f) * 38f }
    private val dropSpd = FloatArray(maxDrops) { 17f + rng.nextFloat() * 9f }

    private val mistX = FloatArray(maxMist) { (rng.nextFloat() - 0.5f) * 78f }
    private val mistY = FloatArray(maxMist) { 1.1f + rng.nextFloat() * 2.8f }
    private val mistZ = FloatArray(maxMist) { (rng.nextFloat() - 0.5f) * 78f }
    private val mistSize = FloatArray(maxMist) { 7.5f + rng.nextFloat() * 9.5f }

    private val totalQuads = maxDrops + maxMist
    private val vertsPerQuad = 4
    private val strideFloats = 9 // pos(3) + uv(2) + rgba(4)
    private val data = FloatArray(totalQuads * vertsPerQuad * strideFloats)
    private val fb: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val vao: Int
    private val vbo: Int
    private val ibo: Int
    private var activeIndices = 0

    init {
        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        vao = vaoArr[0]
        GLES30.glBindVertexArray(vao)

        val bufArr = IntArray(2)
        GLES30.glGenBuffers(2, bufArr, 0)
        vbo = bufArr[0]
        ibo = bufArr[1]

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, null, GLES30.GL_DYNAMIC_DRAW)

        val idxArr = IntArray(totalQuads * 6)
        for (i in 0 until totalQuads) {
            val v = i * 4
            val k = i * 6
            idxArr[k] = v; idxArr[k + 1] = v + 1; idxArr[k + 2] = v + 2
            idxArr[k + 3] = v; idxArr[k + 4] = v + 2; idxArr[k + 5] = v + 3
        }
        val ib = ByteBuffer.allocateDirect(idxArr.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
        ib.put(idxArr).position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idxArr.size * 4, ib, GLES30.GL_STATIC_DRAW)

        val sb = strideFloats * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, sb, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, sb, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, sb, 20)
        GLES30.glBindVertexArray(0)
    }

    fun update(
        dt: Float,
        centerX: Float, centerZ: Float,
        camRightX: Float, camRightY: Float, camRightZ: Float,
        intensity: Float,
        qualityScale: Float
    ) {
        if (intensity <= 0.05f || qualityScale <= 0.3f) {
            activeIndices = 0
            return
        }
        val dropCount = (maxDrops * intensity * qualityScale.coerceAtMost(1f)).toInt().coerceIn(0, maxDrops)
        val mistCount = (maxMist * intensity * qualityScale.coerceAtMost(1f)).toInt().coerceIn(0, maxMist)
        var ptr = 0

        // Diagonal tropical rain streaks wrapping seamlessly around the rider
        val slantX = 0.22f
        for (i in 0 until dropCount) {
            dropY[i] -= dropSpd[i] * dt
            dropX[i] += 2.4f * dt
            if (dropY[i] < -0.5f) {
                dropY[i] = 17f + rng.nextFloat() * 4f
                dropX[i] = (rng.nextFloat() - 0.5f) * 38f
                dropZ[i] = (rng.nextFloat() - 0.5f) * 38f
            }
            if (dropX[i] > 19f) dropX[i] -= 38f
            val wx = centerX + dropX[i]
            val wy = dropY[i]
            val wz = centerZ + dropZ[i]
            val halfW = 0.022f
            val len = 1.25f
            val alpha = 0.28f * intensity
            ptr = writeQuad(
                ptr,
                wx, wy, wz,
                camRightX * halfW, camRightY * halfW, camRightZ * halfW,
                slantX * len, len * 0.5f, 0f,
                0.76f, 0.80f, 0.78f, alpha
            )
        }

        // Low drifting mist clouds hovering above the brown Amazon water
        for (i in 0 until mistCount) {
            mistX[i] += (0.9f + (i % 3) * 0.3f) * dt
            if (mistX[i] > 42f) mistX[i] -= 84f
            val wx = centerX + mistX[i]
            val wy = mistY[i]
            val wz = centerZ + mistZ[i]
            val s = mistSize[i]
            ptr = writeQuad(
                ptr,
                wx, wy, wz,
                camRightX * s, camRightY * s, camRightZ * s,
                0f, s * 0.32f, 0f,
                0.56f, 0.62f, 0.56f, 0.14f * intensity
            )
        }

        activeIndices = (dropCount + mistCount) * 6
        if (activeIndices > 0) {
            fb.position(0)
            fb.put(data, 0, ptr)
            fb.position(0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, ptr * 4, fb)
        }
    }

    private fun writeQuad(
        startPtr: Int,
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        ux: Float, uy: Float, uz: Float,
        r: Float, g: Float, b: Float, a: Float
    ): Int {
        var p = startPtr
        data[p++] = cx - rx - ux; data[p++] = cy - ry - uy; data[p++] = cz - rz - uz
        data[p++] = 0f; data[p++] = 0f; data[p++] = r; data[p++] = g; data[p++] = b; data[p++] = a

        data[p++] = cx + rx - ux; data[p++] = cy + ry - uy; data[p++] = cz + rz - uz
        data[p++] = 1f; data[p++] = 0f; data[p++] = r; data[p++] = g; data[p++] = b; data[p++] = a

        data[p++] = cx + rx + ux; data[p++] = cy + ry + uy; data[p++] = cz + rz + uz
        data[p++] = 1f; data[p++] = 1f; data[p++] = r; data[p++] = g; data[p++] = b; data[p++] = a

        data[p++] = cx - rx + ux; data[p++] = cy - ry + uy; data[p++] = cz - rz + uz
        data[p++] = 0f; data[p++] = 1f; data[p++] = r; data[p++] = g; data[p++] = b; data[p++] = a
        return p
    }

    fun draw() {
        if (activeIndices <= 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, activeIndices, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ibo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}
