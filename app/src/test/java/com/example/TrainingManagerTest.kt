package com.example

import com.example.game.core.AmazonTrack
import com.example.game.core.JetSkiPhysics
import com.example.game.core.TrackRegistry
import com.example.game.core.TrainingConfig
import com.example.game.core.TrainingManager
import com.example.game.core.TrainingMode
import com.example.game.core.VeniceTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingManagerTest {

    @Test
    fun generatesEightOrderedRingsOnAllTenTracks() {
        val physics = JetSkiPhysics()
        val mgr = TrainingManager()
        for (meta in com.example.game.core.ALL_TRACKS) {
            val track = TrackRegistry.setActive(meta.id)
            mgr.start(TrainingConfig(trackId = meta.id, mode = TrainingMode.TUTORIAL), track, physics)
            assertEquals("Training trackId should match selected track ${meta.key}", meta.id, mgr.trackId)
            val rings = mgr.rings
            assertEquals("Expected 8 rings on ${track.displayTitle}", 8, rings.size)
            for (i in rings.indices) {
                val r = rings[i]
                assertEquals(i, r.index)
                assertTrue("Ring radius must be generous", r.radius >= 4.0f)
                // Ring must sit strictly inside the track's navigable canal/river
                val q = track.queryCanal(r.x, r.z)
                assertTrue(
                    "Ring $i on ${track.displayTitle} drifted too far from centerline (${q.signedOffset})",
                    kotlin.math.abs(q.signedOffset) < q.halfWidth
                )
            }
        }
    }

    @Test
    fun crossingRingsInOrderCompletesTutorial() {
        TrackRegistry.setActive(AmazonTrack.id)
        val physics = JetSkiPhysics()
        var passedEvents = 0
        var completedFlag = false
        val mgr = TrainingManager(
            onRingPassed = { _, _ -> passedEvents++ },
            onTutorialComplete = { _, _ -> completedFlag = true }
        )
        mgr.start(TrainingConfig(trackId = AmazonTrack.id, mode = TrainingMode.TUTORIAL), AmazonTrack, physics)

        for (i in mgr.rings.indices) {
            val r = mgr.rings[i]
            // Approach from slightly behind and pass straight through ring center
            physics.x = r.x - r.tx * 1.5f
            physics.z = r.z - r.tz * 1.5f
            mgr.step(0.016f, physics, false)

            physics.x = r.x + r.tx * 1.2f
            physics.z = r.z + r.tz * 1.2f
            val snap = mgr.step(0.016f, physics, false)
            assertFalse("Ring $i should not trigger missed warning", snap.missedWarning)
        }

        assertTrue(completedFlag)
        assertTrue(mgr.completed)
        assertEquals(8, passedEvents)
        assertEquals(0, mgr.missedCount)
    }

    @Test
    fun missingRingRequiresGoingBackBeforeAdvancing() {
        TrackRegistry.setActive(VeniceTrack.id)
        val physics = JetSkiPhysics()
        var missedAlerts = 0
        val mgr = TrainingManager(
            onRingMissed = { _, _ -> missedAlerts++ }
        )
        mgr.start(TrainingConfig(trackId = VeniceTrack.id, mode = TrainingMode.TUTORIAL), VeniceTrack, physics)

        val r0 = mgr.rings[0]
        // Pass wide outside ring 0 radius
        physics.x = r0.x + r0.nx * (r0.radius + 4.5f) - r0.tx * 2f
        physics.z = r0.z + r0.nz * (r0.radius + 4.5f) - r0.tz * 2f
        mgr.step(0.016f, physics, false)

        physics.x = r0.x + r0.nx * (r0.radius + 4.5f) + r0.tx * 2.5f
        physics.z = r0.z + r0.nz * (r0.radius + 4.5f) + r0.tz * 2.5f
        val afterMiss = mgr.step(0.016f, physics, false)

        assertTrue("Expected missed warning banner", afterMiss.missedWarning)
        assertEquals("Ring index must stay at 0 until player goes back", 0, afterMiss.currentRingIndex)
        assertTrue(missedAlerts >= 1)

        // Skipping ahead through ring 1 out of order must NOT advance
        val r1 = mgr.rings[1]
        physics.x = r1.x - r1.tx * 1.5f
        physics.z = r1.z - r1.tz * 1.5f
        mgr.step(0.016f, physics, false)
        physics.x = r1.x + r1.tx * 1.5f
        physics.z = r1.z + r1.tz * 1.5f
        val afterSkip = mgr.step(0.016f, physics, false)
        assertEquals("Must still require ring 0 first", 0, afterSkip.currentRingIndex)

        // Now go back and pass cleanly through ring 0
        physics.x = r0.x + r0.tx * 1.5f
        physics.z = r0.z + r0.tz * 1.5f
        mgr.step(0.016f, physics, false)
        physics.x = r0.x - r0.tx * 1.0f
        physics.z = r0.z - r0.tz * 1.0f
        val afterReturn = mgr.step(0.016f, physics, false)
        assertEquals("Returning through missed ring 0 must advance to ring 1", 1, afterReturn.currentRingIndex)
        assertFalse(afterReturn.missedWarning)
    }

    @Test
    fun freeRideHasNoRingsAndNeverCompletesAutomatically() {
        TrackRegistry.setActive(AmazonTrack.id)
        val physics = JetSkiPhysics()
        val mgr = TrainingManager()
        mgr.start(TrainingConfig(trackId = AmazonTrack.id, mode = TrainingMode.FREE_RIDE), AmazonTrack, physics)
        assertTrue(mgr.rings.isEmpty())
        val snap = mgr.step(0.05f, physics, true)
        assertFalse(snap.completed)
        assertFalse(snap.missedWarning)
    }
}
