package com.example

import com.example.game.core.ALL_TRACKS
import com.example.game.core.ControlInput
import com.example.game.core.JetSkiPhysics
import com.example.game.core.TrackRegistry
import com.example.game.render.BiomeMeshPrimitives
import com.example.game.render.MeshBuilder
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RiverBanksIntegrityTest {

    @Test
    fun bankProfileCrossesWaterlineFlushAtHalfWidthAndIsMonotonic() {
        val profile = BiomeMeshPrimitives.BankProfile(
            r = 0.86f, g = 0.82f, b = 0.72f, rough = 0.86f,
            offsets = floatArrayOf(-1.1f, 0.0f, 2.6f, 9.5f, 38f),
            heights = floatArrayOf(-1.9f, 0.30f, 1.20f, 3.9f, 9.0f),
            jitter = 0.34f
        )
        val crossOffset = BiomeMeshPrimitives.waterlineOffset(profile)
        assertTrue(
            "Expected bank waterline crossing right at halfWidth (offset $crossOffset)",
            crossOffset in -0.35f..0.05f
        )
        val hSubmerged = BiomeMeshPrimitives.sampleBankHeight(-1.1f, profile)
        val hEdge = BiomeMeshPrimitives.sampleBankHeight(0.0f, profile)
        val hTerrace = BiomeMeshPrimitives.sampleBankHeight(2.6f, profile)
        val hSlope = BiomeMeshPrimitives.sampleBankHeight(9.5f, profile)
        val hBluff = BiomeMeshPrimitives.sampleBankHeight(38f, profile)
        assertTrue(hSubmerged < 0f)
        assertTrue(hEdge > 0f && hTerrace > hEdge && hSlope > hTerrace && hBluff > hSlope)
    }

    @Test
    fun allTracksBuildContinuousBankRibbonsWithoutEmptySide() {
        val profile = BiomeMeshPrimitives.BankProfile(
            r = 0.82f, g = 0.76f, b = 0.66f, rough = 0.88f,
            offsets = floatArrayOf(-1.1f, 0.0f, 2.5f, 9.5f, 36f),
            heights = floatArrayOf(-1.9f, 0.30f, 1.18f, 3.8f, 7.2f),
            jitter = 0.34f
        )
        for (opt in ALL_TRACKS) {
            val track = TrackRegistry.byId(opt.id)
            val mb = MeshBuilder(16384, 16384)
            BiomeMeshPrimitives.buildBankRibbon(mb, track.mainSamples, track.forkSamples, true, 1f, profile)
            BiomeMeshPrimitives.buildBankRibbon(mb, track.mainSamples, track.forkSamples, true, -1f, profile)
            BiomeMeshPrimitives.buildBankRibbon(mb, track.forkSamples, track.mainSamples, false, 1f, profile)
            BiomeMeshPrimitives.buildBankRibbon(mb, track.forkSamples, track.mainSamples, false, -1f, profile)
            val verts = mb.vertexCount(15)
            assertTrue("Track ${opt.key} generated too few bank vertices ($verts)", verts > 500)
        }
    }

    @Test
    fun solidBankCollisionContainsFastSidewaysImpactOnAllTenTracks() {
        val input = ControlInput()
        for (opt in ALL_TRACKS) {
            TrackRegistry.setActive(opt.id)
            val track = TrackRegistry.activeTrack
            val ski = JetSkiPhysics()
            ski.resetToStart()
            val s = track.mainSamples[track.mainSamples.size / 6]
            for (side in floatArrayOf(-1f, 1f)) {
                // Place jet ski just outside the solid bank boundary moving hard outward
                ski.x = s.x + s.nx * side * (s.halfWidth + 1.2f)
                ski.z = s.z + s.nz * side * (s.halfWidth + 1.2f)
                ski.vx = s.nx * side * 38f
                ski.vz = s.nz * side * 38f
                ski.step(dt = 0.02f, timeSec = 1.0f, input = input, active = true)
                val q = track.queryCanal(ski.x, ski.z)
                assertTrue(
                    "Track ${opt.key} failed solid collision containment: |${q.signedOffset}| > ${q.halfWidth}",
                    abs(q.signedOffset) <= q.halfWidth - 1.35f
                )
            }
        }
        TrackRegistry.setActive(1)
    }
}
