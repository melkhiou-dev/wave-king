package com.example.game.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class CharacterAnimPose(
    val bobY: Float,
    val rollDeg: Float,
    val pitchDeg: Float,
    val yawDeg: Float,
    val swingPitchDeg: Float,
    val swingYawDeg: Float
)

/**
 * Pure-Kotlin per-archetype idle and riding animation rig.
 * Each character archetype moves with its own posture, breathing tempo, lean agility,
 * and secondary cloth/scarf/cape/ponytail flutter so they never share stiff generic motion.
 */
object CharacterAnimRig {

    fun standingPose(archetype: CharacterArchetype, elapsedSec: Float): CharacterAnimPose = when (archetype) {
        CharacterArchetype.PRO_RIDER -> CharacterAnimPose(
            bobY = sin(elapsedSec * 1.9f) * 0.012f,
            rollDeg = sin(elapsedSec * 0.85f) * 1.4f,
            pitchDeg = sin(elapsedSec * 1.2f) * 0.6f,
            yawDeg = sin(elapsedSec * 0.55f) * 1.0f,
            swingPitchDeg = 0f,
            swingYawDeg = 0f
        )
        CharacterArchetype.VETERAN -> CharacterAnimPose(
            bobY = sin(elapsedSec * 1.35f) * 0.014f,
            rollDeg = sin(elapsedSec * 0.62f) * 1.1f,
            pitchDeg = 3.2f + sin(elapsedSec * 1.35f) * 0.8f,
            yawDeg = sin(elapsedSec * 0.42f) * 2.8f,
            swingPitchDeg = -2f + sin(elapsedSec * 1.6f) * 2.4f,
            swingYawDeg = sin(elapsedSec * 1.1f) * 3.5f
        )
        CharacterArchetype.NORTHERN -> CharacterAnimPose(
            bobY = sin(elapsedSec * 1.1f) * 0.020f,
            rollDeg = sin(elapsedSec * 0.95f) * 2.9f,
            pitchDeg = -1.2f + cos(elapsedSec * 1.1f) * 1.2f,
            yawDeg = sin(elapsedSec * 0.5f) * 1.9f,
            swingPitchDeg = -3f + sin(elapsedSec * 1.3f) * 3.0f,
            swingYawDeg = sin(elapsedSec * 0.9f) * 4.2f
        )
        CharacterArchetype.DESERT -> CharacterAnimPose(
            bobY = sin(elapsedSec * 2.2f) * 0.016f,
            rollDeg = sin(elapsedSec * 1.45f) * 2.4f,
            pitchDeg = 1.0f + sin(elapsedSec * 2.2f) * 1.1f,
            yawDeg = sin(elapsedSec * 0.85f) * 4.2f,
            swingPitchDeg = -5f + sin(elapsedSec * 2.4f) * 5.2f,
            swingYawDeg = cos(elapsedSec * 1.8f) * 7.8f
        )
        CharacterArchetype.NINJA -> CharacterAnimPose(
            bobY = -0.04f + sin(elapsedSec * 2.6f) * 0.015f,
            rollDeg = sin(elapsedSec * 1.15f) * 1.6f,
            pitchDeg = 7.5f + sin(elapsedSec * 2.6f) * 1.4f,
            yawDeg = -6f + sin(elapsedSec * 0.95f) * 3.5f,
            swingPitchDeg = -10f + sin(elapsedSec * 3.6f) * 7.5f,
            swingYawDeg = sin(elapsedSec * 2.9f) * 10.5f
        )
        CharacterArchetype.KNIGHT -> CharacterAnimPose(
            bobY = sin(elapsedSec * 1.05f) * 0.008f,
            rollDeg = sin(elapsedSec * 0.45f) * 0.6f,
            pitchDeg = -2.0f + sin(elapsedSec * 1.05f) * 0.4f,
            yawDeg = sin(elapsedSec * 0.35f) * 1.2f,
            swingPitchDeg = -6f + sin(elapsedSec * 1.9f) * 4.0f,
            swingYawDeg = sin(elapsedSec * 1.25f) * 5.0f
        )
        CharacterArchetype.STREET_RACER -> CharacterAnimPose(
            bobY = abs(sin(elapsedSec * 3.1f)) * 0.022f,
            rollDeg = sin(elapsedSec * 1.95f) * 3.4f,
            pitchDeg = 1.5f + sin(elapsedSec * 3.1f) * 1.8f,
            yawDeg = sin(elapsedSec * 1.2f) * 5.4f,
            swingPitchDeg = -4f + sin(elapsedSec * 3.8f) * 6.5f,
            swingYawDeg = sin(elapsedSec * 2.6f) * 8.5f
        )
    }

    fun ridingPose(
        archetype: CharacterArchetype,
        elapsedSec: Float,
        speedNorm: Float,
        riderLean: Float,
        waveCompress: Float
    ): CharacterAnimPose {
        val sp = speedNorm.coerceIn(0f, 1.4f)
        val trail = -6f - sp * 28f
        return when (archetype) {
            CharacterArchetype.PRO_RIDER -> CharacterAnimPose(
                bobY = -waveCompress + sin(elapsedSec * 5.2f) * (0.008f * sp),
                rollDeg = riderLean * 14f,
                pitchDeg = sp * 7.5f + waveCompress * 40f,
                yawDeg = riderLean * 5f,
                swingPitchDeg = 0f,
                swingYawDeg = 0f
            )
            CharacterArchetype.VETERAN -> CharacterAnimPose(
                bobY = -waveCompress * 0.85f + sin(elapsedSec * 4.4f) * (0.007f * sp),
                rollDeg = riderLean * 12.5f,
                pitchDeg = 3.5f + sp * 9.0f + waveCompress * 36f,
                yawDeg = riderLean * 4f,
                swingPitchDeg = trail * 0.85f + sin(elapsedSec * (5.5f + sp * 4f)) * (3f + sp * 5f),
                swingYawDeg = -riderLean * 12f + sin(elapsedSec * 4.2f) * (2.5f + sp * 3f)
            )
            CharacterArchetype.NORTHERN -> CharacterAnimPose(
                bobY = -waveCompress * 0.72f + sin(elapsedSec * 3.9f) * (0.011f * sp),
                rollDeg = riderLean * 16.5f,
                pitchDeg = 1.5f + sp * 7.0f + waveCompress * 28f,
                yawDeg = riderLean * 6.5f,
                swingPitchDeg = trail * 0.55f + sin(elapsedSec * (4.6f + sp * 3f)) * (2.5f + sp * 4f),
                swingYawDeg = -riderLean * 8f
            )
            CharacterArchetype.DESERT -> CharacterAnimPose(
                bobY = -waveCompress * 1.05f + sin(elapsedSec * 6.0f) * (0.010f * sp),
                rollDeg = riderLean * 17.0f,
                pitchDeg = 2.0f + sp * 10.5f + waveCompress * 44f,
                yawDeg = riderLean * 7.5f,
                swingPitchDeg = trail * 1.15f + sin(elapsedSec * (7.2f + sp * 5f)) * (4f + sp * 7f),
                swingYawDeg = -riderLean * 18f + cos(elapsedSec * 5.8f) * (4f + sp * 5f)
            )
            CharacterArchetype.NINJA -> CharacterAnimPose(
                bobY = -0.06f - waveCompress * 1.1f + sin(elapsedSec * 7.0f) * (0.008f * sp),
                rollDeg = riderLean * 20.5f,
                pitchDeg = 8.0f + sp * 13.0f + waveCompress * 46f,
                yawDeg = riderLean * 9.0f,
                swingPitchDeg = trail * 1.35f + sin(elapsedSec * (10.5f + sp * 7f)) * (6f + sp * 10f),
                swingYawDeg = -riderLean * 24f + sin(elapsedSec * 8.4f) * (5f + sp * 6f)
            )
            CharacterArchetype.KNIGHT -> CharacterAnimPose(
                bobY = -waveCompress * 0.65f + sin(elapsedSec * 3.5f) * (0.005f * sp),
                rollDeg = riderLean * 10.5f,
                pitchDeg = -1.5f + sp * 6.0f + waveCompress * 24f,
                yawDeg = riderLean * 3f,
                swingPitchDeg = trail * 1.1f + sin(elapsedSec * (6.2f + sp * 4f)) * (4.5f + sp * 8f),
                swingYawDeg = -riderLean * 16f + sin(elapsedSec * 4.5f) * (3.5f + sp * 4f)
            )
            CharacterArchetype.STREET_RACER -> CharacterAnimPose(
                bobY = -waveCompress * 1.0f + abs(sin(elapsedSec * 6.8f)) * (0.015f * sp),
                rollDeg = riderLean * 19.0f + sin(elapsedSec * 4.2f) * (1.2f * sp),
                pitchDeg = 4.0f + sp * 11.5f + waveCompress * 42f,
                yawDeg = riderLean * 8.5f,
                swingPitchDeg = trail * 1.05f + sin(elapsedSec * (8.5f + sp * 6f)) * (5f + sp * 8f),
                swingYawDeg = -riderLean * 20f + sin(elapsedSec * 6.4f) * (4f + sp * 5f)
            )
        }
    }
}
