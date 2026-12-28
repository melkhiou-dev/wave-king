package com.example

import android.opengl.Matrix
import com.example.game.render.PlanarReflectionPass
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlanarReflectionTest {

    @Test
    fun mirroredCameraMapsWaterPointToVerticallyMirroredNdc() {
        val proj = FloatArray(16)
        Matrix.perspectiveM(proj, 0, 62f, 16f / 9f, 0.25f, 1000f)

        val mainView = FloatArray(16)
        val mainVp = FloatArray(16)
        Matrix.setLookAtM(mainView, 0, 4f, 3f, 12f, 0f, 1f, -20f, 0f, 1f, 0f)
        Matrix.multiplyMM(mainVp, 0, proj, 0, mainView, 0)

        val reflView = FloatArray(16)
        val reflVp = FloatArray(16)
        val reflRot = FloatArray(16)
        val reflVpRot = FloatArray(16)
        PlanarReflectionPass.computeMirroredMatrices(
            camX = 4f, camY = 3f, camZ = 12f,
            lookX = 0f, lookY = 1f, lookZ = -20f,
            waterY = 0f,
            projMatrix = proj,
            outView = reflView,
            outViewProj = reflVp,
            outViewRot = reflRot,
            outViewProjRot = reflVpRot
        )

        // A point sitting above the water plane (y=+5) reflected under mainVp must match
        // the exact mirrored screen pixel (ndcX, -ndcY) seen directly by the reflection camera!
        val above = floatArrayOf(2f, 5f, -15f, 1f)
        val below = floatArrayOf(2f, -5f, -15f, 1f)
        val cBelowMain = FloatArray(4)
        val cAboveRefl = FloatArray(4)
        Matrix.multiplyMV(cBelowMain, 0, mainVp, 0, below, 0)
        Matrix.multiplyMV(cAboveRefl, 0, reflVp, 0, above, 0)

        val mainNdcX = cBelowMain[0] / cBelowMain[3]
        val mainNdcY = cBelowMain[1] / cBelowMain[3]
        val reflNdcX = cAboveRefl[0] / cAboveRefl[3]
        val reflNdcY = cAboveRefl[1] / cAboveRefl[3]

        assertEquals(mainNdcX, reflNdcX, 1e-4f)
        assertEquals(mainNdcY, -reflNdcY, 1e-4f)
    }
}
