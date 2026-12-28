package com.example.game.render

import android.opengl.GLES30
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

class GpuMesh(
    val vao: Int,
    val vbo: Int,
    val ibo: Int,
    val indexCount: Int,
    val drawMode: Int = GLES30.GL_TRIANGLES
) {
    fun draw() {
        if (indexCount <= 0) return
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(drawMode, indexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        val bufs = intArrayOf(vbo, ibo)
        GLES30.glDeleteBuffers(2, bufs, 0)
        val vaos = intArrayOf(vao)
        GLES30.glDeleteVertexArrays(1, vaos, 0)
    }
}

/**
 * Dynamic float/int builder for clean zero-allocation mesh generation.
 */
class MeshBuilder(initialFloats: Int = 4096, initialIndices: Int = 2048) {
    private var floats = FloatArray(initialFloats)
    private var floatCount = 0
    private var indices = IntArray(initialIndices)
    private var indexCount = 0

    fun vertexCount(strideFloats: Int): Int = floatCount / strideFloats

    fun addFloats(vararg vals: Float) {
        ensureFloatCap(floatCount + vals.size)
        for (v in vals) floats[floatCount++] = v
    }

    fun addFloat(v: Float) {
        ensureFloatCap(floatCount + 1)
        floats[floatCount++] = v
    }

    fun addTriangle(a: Int, b: Int, c: Int) {
        ensureIndexCap(indexCount + 3)
        indices[indexCount++] = a
        indices[indexCount++] = b
        indices[indexCount++] = c
    }

    fun addQuad(a: Int, b: Int, c: Int, d: Int) {
        addTriangle(a, b, c)
        addTriangle(a, c, d)
    }

    private fun ensureFloatCap(needed: Int) {
        if (needed > floats.size) {
            var cap = floats.size * 2
            while (cap < needed) cap *= 2
            floats = floats.copyOf(cap)
        }
    }

    private fun ensureIndexCap(needed: Int) {
        if (needed > indices.size) {
            var cap = indices.size * 2
            while (cap < needed) cap *= 2
            indices = indices.copyOf(cap)
        }
    }

    fun build(attribs: IntArray, drawMode: Int = GLES30.GL_TRIANGLES): GpuMesh {
        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        val vao = vaoArr[0]
        GLES30.glBindVertexArray(vao)

        val bufArr = IntArray(2)
        GLES30.glGenBuffers(2, bufArr, 0)
        val vbo = bufArr[0]
        val ibo = bufArr[1]

        val fb: FloatBuffer = ByteBuffer.allocateDirect(floatCount * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(floats, 0, floatCount).position(0)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floatCount * 4, fb, GLES30.GL_STATIC_DRAW)

        val ib: IntBuffer = ByteBuffer.allocateDirect(indexCount * 4)
            .order(ByteOrder.nativeOrder()).asIntBuffer()
        ib.put(indices, 0, indexCount).position(0)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indexCount * 4, ib, GLES30.GL_STATIC_DRAW)

        val strideBytes = attribs.sum() * 4
        var offsetBytes = 0
        for (i in attribs.indices) {
            GLES30.glEnableVertexAttribArray(i)
            GLES30.glVertexAttribPointer(
                i, attribs[i], GLES30.GL_FLOAT, false, strideBytes, offsetBytes
            )
            offsetBytes += attribs[i] * 4
        }

        GLES30.glBindVertexArray(0)
        return GpuMesh(vao, vbo, ibo, indexCount, drawMode)
    }
}

object Math3D {
    fun buildTransform(
        out: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, x, y, z)
        Matrix.rotateM(out, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(out, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(out, 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(out, 0, sx, sy, sz)
    }
}
