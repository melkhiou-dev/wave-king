package com.example.game.render

import android.opengl.GLES30
import android.opengl.Matrix

/**
 * Directional sun depth shadow map with automatic quality scaling and orthographic
 * frustum centered around the player jet ski for crisp, soft PCF shadows at 60 FPS.
 */
class ShadowMap(private var size: Int = 1024) {
    var fbo: Int = 0
        private set
    var depthTex: Int = 0
        private set
    val lightViewProj = FloatArray(16)
    private val lightView = FloatArray(16)
    private val lightProj = FloatArray(16)
    var enabled: Boolean = size > 0
        private set

    init {
        if (size > 0) createFbo(size)
    }

    fun resizeIfNeeded(targetSize: Int) {
        if (targetSize == size && (targetSize == 0 || fbo != 0)) return
        release()
        size = targetSize
        enabled = targetSize > 0
        if (targetSize > 0) createFbo(targetSize)
    }

    private fun createFbo(dim: Int) {
        val fbos = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        fbo = fbos[0]

        val texs = IntArray(1)
        GLES30.glGenTextures(1, texs, 0)
        depthTex = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, depthTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            dim, dim, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, depthTex, 0
        )
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    fun updateLightMatrix(centerX: Float, centerZ: Float, sunDir: FloatArray, radius: Float = 44f) {
        // Snap center to shadow-texel increments to prevent shimmering shadow edges while racing!
        val texelWorld = (radius * 2f) / size.coerceAtLeast(1)
        val sx = kotlin.math.floor(centerX / texelWorld) * texelWorld
        val sz = kotlin.math.floor(centerZ / texelWorld) * texelWorld
        val dist = 90f
        Matrix.setLookAtM(
            lightView, 0,
            sx + sunDir[0] * dist, sunDir[1] * dist, sz + sunDir[2] * dist,
            sx, 0f, sz,
            0f, 1f, 0f
        )
        Matrix.orthoM(lightProj, 0, -radius, radius, -radius, radius, 10f, 210f)
        Matrix.multiplyMM(lightViewProj, 0, lightProj, 0, lightView, 0)
    }

    fun beginPass() {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glViewport(0, 0, size, size)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL)
        GLES30.glPolygonOffset(2.0f, 4.0f)
    }

    fun endPass(screenWidth: Int, screenHeight: Int) {
        GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, screenWidth, screenHeight)
    }

    fun texelSize(): Float = 1f / size.coerceAtLeast(1)

    fun release() {
        if (fbo != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
            fbo = 0
        }
        if (depthTex != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(depthTex), 0)
            depthTex = 0
        }
    }
}
