package com.example.game.render

import android.opengl.GLES30
import android.opengl.Matrix

/**
 * Offscreen half-resolution planar reflection framebuffer for `GraphicsQuality.EXTRA`.
 *
 * Renders the real 3D scene (world, boats, ramparts, trees, stadium floodlights, jet ski,
 * rider, and sky dome) from a mirror camera reflected across the water plane `y = 0`, using
 * `uClipBelowY` to discard submerged bank geometry cleanly in OpenGL ES 3.0.
 *
 * Note on hardware ray tracing: OpenGL ES 3.0 on Android does not expose Vulkan
 * `VK_KHR_ray_tracing` hardware BVH pipelines. This class delivers genuine geometric
 * 3D reflections (plus Snell ray-marched refraction in `WATER_FS`) within ES 3.0.
 */
class PlanarReflectionPass {
    var fbo: Int = 0
        private set
    var colorTex: Int = 0
        private set
    private var depthRbo: Int = 0
    var width: Int = 0
        private set
    var height: Int = 0
        private set

    val reflViewMatrix = FloatArray(16)
    val reflViewProjMatrix = FloatArray(16)
    val reflViewRotOnly = FloatArray(16)
    val reflViewProjRot = FloatArray(16)

    fun ensureSize(screenW: Int, screenH: Int) {
        val targetW = (screenW / 2).coerceIn(320, 960)
        val targetH = (screenH / 2).coerceIn(180, 540)
        if (fbo != 0 && targetW == width && targetH == height) return
        release()
        width = targetW
        height = targetH

        val fbos = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        fbo = fbos[0]

        val texs = IntArray(1)
        GLES30.glGenTextures(1, texs, 0)
        colorTex = texs[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, colorTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8,
            width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        val rbos = IntArray(1)
        GLES30.glGenRenderbuffers(1, rbos, 0)
        depthRbo = rbos[0]
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, depthRbo)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, width, height)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D, colorTex, 0
        )
        GLES30.glFramebufferRenderbuffer(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_RENDERBUFFER, depthRbo
        )
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, 0)
    }

    fun updateMirroredCamera(
        camX: Float, camY: Float, camZ: Float,
        lookX: Float, lookY: Float, lookZ: Float,
        projMatrix: FloatArray
    ) {
        computeMirroredMatrices(
            camX, camY, camZ, lookX, lookY, lookZ,
            waterY = 0f,
            projMatrix = projMatrix,
            outView = reflViewMatrix,
            outViewProj = reflViewProjMatrix,
            outViewRot = reflViewRotOnly,
            outViewProjRot = reflViewProjRot
        )
    }

    fun beginPass(fogR: Float, fogG: Float, fogB: Float) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glViewport(0, 0, width, height)
        GLES30.glClearColor(fogR, fogG, fogB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
    }

    fun endPass(screenW: Int, screenH: Int) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, screenW, screenH)
    }

    fun release() {
        if (fbo != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
            fbo = 0
        }
        if (colorTex != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(colorTex), 0)
            colorTex = 0
        }
        if (depthRbo != 0) {
            GLES30.glDeleteRenderbuffers(1, intArrayOf(depthRbo), 0)
            depthRbo = 0
        }
        width = 0
        height = 0
    }

    companion object {
        /**
         * Pure-math mirror camera computation across horizontal water plane `y = waterY`.
         * Separated so JVM tests can verify reflected camera position & projection symmetry.
         */
        fun computeMirroredMatrices(
            camX: Float, camY: Float, camZ: Float,
            lookX: Float, lookY: Float, lookZ: Float,
            waterY: Float,
            projMatrix: FloatArray,
            outView: FloatArray,
            outViewProj: FloatArray,
            outViewRot: FloatArray,
            outViewProjRot: FloatArray
        ) {
            val mirCamY = waterY * 2f - camY
            val mirLookY = waterY * 2f - lookY
            Matrix.setLookAtM(
                outView, 0,
                camX, mirCamY, camZ,
                lookX, mirLookY, lookZ,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(outViewProj, 0, projMatrix, 0, outView, 0)
            System.arraycopy(outView, 0, outViewRot, 0, 16)
            outViewRot[12] = 0f
            outViewRot[13] = 0f
            outViewRot[14] = 0f
            Matrix.multiplyMM(outViewProjRot, 0, projMatrix, 0, outViewRot, 0)
        }
    }
}
