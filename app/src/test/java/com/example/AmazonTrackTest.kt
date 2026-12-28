package com.example

import com.example.game.core.ALL_TRACKS
import com.example.game.core.AmazonTrack
import com.example.game.core.ObstacleKind
import com.example.game.core.TrackRegistry
import com.example.game.core.VeniceTrack
import com.example.game.core.WildlifeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmazonTrackTest {

    @Test
    fun allTenTracksRegisteredWithHonestPlayability() {
        assertEquals(10, ALL_TRACKS.size)
        val keys = ALL_TRACKS.map { it.key }.toSet()
        assertEquals(
            setOf("amazon", "nile", "asia", "fjord", "canyon", "canada", "greenland", "japan", "venice", "seasons"),
            keys
        )
        ALL_TRACKS.forEach {
            assertTrue("Track ${it.key} should be playable", it.playable)
        }
    }

    @Test
    fun amazonTrackHasSplineForkRampsLogsAndWildlife() {
        assertTrue("Amazon loop length should be substantial", AmazonTrack.mainLength > 600f)
        assertTrue("Amazon fork should have samples", AmazonTrack.forkSamples.size > 10)
        assertTrue("Amazon should have wooden jump ramps", AmazonTrack.ramps.size >= 3)
        assertTrue(
            "Amazon should include fallen logs",
            AmazonTrack.obstacles.any { it.kind == ObstacleKind.FALLEN_LOG }
        )
        val kinds = AmazonTrack.wildlifeAnchors.map { it.kind }.toSet()
        assertTrue(kinds.contains(WildlifeKind.SNAKE_HANGING))
        assertTrue(kinds.contains(WildlifeKind.SNAKE_SWIMMING))
        assertTrue(kinds.contains(WildlifeKind.CAIMAN))
        assertTrue(kinds.contains(WildlifeKind.PARROT))
        assertEquals("hdri/amazon.hdr", AmazonTrack.biome.hdriAsset)
        assertTrue("Amazon should have rain intensity > 0", AmazonTrack.biome.rainIntensity > 0.5f)
    }

    @Test
    fun trackRegistrySwitchesBetweenAmazonAndVenice() {
        val amazon = TrackRegistry.setActive(1)
        assertEquals(AmazonTrack.id, amazon.id)
        val qA = amazon.queryCanal(amazon.startSample.x, amazon.startSample.z)
        assertTrue(qA.progress in 0f..1f)

        val venice = TrackRegistry.setActive(9)
        assertEquals(VeniceTrack.id, venice.id)
        assertEquals("hdri/venice.hdr", venice.biome.hdriAsset)
        assertNotNull(venice.sampleRamp(venice.ramps.first().x, venice.ramps.first().z))

        // Restore Amazon default
        TrackRegistry.setActive(1)
    }
}
