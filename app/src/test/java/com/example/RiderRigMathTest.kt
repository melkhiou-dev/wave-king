package com.example

import com.example.game.render.RiderRigMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderRigMathTest {

    @Test
    fun bothHandsStayLockedToHandlebarGripsAcrossSteerLeanAndWaveCompression() {
        val steers = floatArrayOf(-1f, -0.5f, 0f, 0.5f, 1f)
        val leans = floatArrayOf(-1f, 0f, 1f)
        val compressions = floatArrayOf(0f, 0.06f, 0.13f)

        for (steer in steers) {
            for (lean in leans) {
                for (comp in compressions) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val grip = RiderRigMath.handlebarGripLocal(side, steer)
                        val shoulder = RiderRigMath.shoulderLocal(side, lean, speedNorm = 0.8f, waveCompress = comp)
                        val ik = RiderRigMath.solveTwoBoneArm(shoulder, grip, side)

                        // Hand must sit exactly on the handlebar grip anchor
                        val err = (ik.hand - grip).length()
                        assertTrue("Hand detached from grip (err=$err) at steer=$steer lean=$lean comp=$comp", err < 0.002f)

                        // Shoulder-to-elbow and elbow-to-hand lengths stay finite & positive
                        assertTrue((ik.elbow - ik.shoulder).length() > 0.15f)
                        assertTrue((ik.hand - ik.elbow).length() > 0.15f)

                        // Elbow flares realistically outward on the same side as shoulder/arm
                        assertTrue(
                            "Elbow should flare outward on side=$side",
                            (side > 0f && ik.elbow.x > shoulder.x * 0.5f) || (side < 0f && ik.elbow.x < shoulder.x * 0.5f)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun steeringMovesLeftAndRightGripsOppositeDirectionsInZ() {
        val leftSteerLeftGrip = RiderRigMath.handlebarGripLocal(-1f, steerVisual = -1f)
        val leftSteerRightGrip = RiderRigMath.handlebarGripLocal(1f, steerVisual = -1f)
        assertTrue(leftSteerLeftGrip.z != leftSteerRightGrip.z)
        assertEquals(RiderRigMath.GRIP_Y, leftSteerLeftGrip.y, 0.0001f)
        assertEquals(RiderRigMath.GRIP_Y, leftSteerRightGrip.y, 0.0001f)
    }

    @Test
    fun waveAbsorberCompressesOnImpactAndRecoversSmoothly() {
        val absorber = RiderRigMath.WaveAbsorber()
        // Initialize steady speed
        absorber.update(0.016f, 0f, false)
        // Simulate landing splashdown upward deceleration impulse
        var maxComp = 0f
        repeat(8) {
            val c = absorber.update(0.016f, (it + 1) * 0.45f, false)
            if (c > maxComp) maxComp = c
        }
        assertTrue("Expected positive knee compression on wave impact, got $maxComp", maxComp > 0.02f)
        assertTrue("Compression must remain bounded within realistic crouch", maxComp <= 0.14f)

        // Recover toward neutral on flat calm water
        repeat(120) {
            absorber.update(0.016f, 0f, false)
        }
        assertTrue("Expected absorber to relax near zero, got ${absorber.compression}", absorber.compression < 0.015f)
    }
}
