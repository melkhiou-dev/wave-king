package com.example.game.render

import com.example.game.core.AmazonTrack
import com.example.game.core.GraphicsQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryLodTest {

    @Test
    fun classifyReturnsExpectedTiersAcrossDistances() {
        assertEquals(SceneryLod.LodTier.NEAR, SceneryLod.classify(0f, 0f, 60f, 0f))
        assertEquals(SceneryLod.LodTier.NEAR, SceneryLod.classify(0f, 0f, SceneryLod.NEAR_MAX_DIST, 0f))
        assertEquals(SceneryLod.LodTier.MID, SceneryLod.classify(0f, 0f, 180f, 0f))
        assertEquals(SceneryLod.LodTier.FAR, SceneryLod.classify(0f, 0f, 350f, 0f))
        assertEquals(SceneryLod.LodTier.CULLED, SceneryLod.classify(0f, 0f, 600f, 0f))
    }

    @Test
    fun isWithinHandlesDiagonalDistanceCorrectly() {
        // 90, 90 => distance ~127.28m (just inside 128m fern/shrub cutoff)
        assertTrue(SceneryLod.isWithin(0f, 0f, 90f, 90f, SceneryLod.CULL_FERN_SHRUB_DIST))
        // 100, 100 => distance ~141.42m (outside 128m cutoff, inside 175m rock cutoff)
        assertFalse(SceneryLod.isWithin(0f, 0f, 100f, 100f, SceneryLod.CULL_FERN_SHRUB_DIST))
        assertTrue(SceneryLod.isWithin(0f, 0f, 100f, 100f, SceneryLod.CULL_ROCK_GLTF_DIST))
    }

    @Test
    fun fogDensityDecreasesAsQualityIncreasesAndAmazonMistIsTrimmed() {
        assertTrue(GraphicsQuality.EXTRA.fogDensity < GraphicsQuality.HIGH.fogDensity)
        assertTrue(GraphicsQuality.HIGH.fogDensity < GraphicsQuality.MEDIUM.fogDensity)
        assertTrue(GraphicsQuality.MEDIUM.fogDensity < GraphicsQuality.LOW.fogDensity)
        assertTrue(GraphicsQuality.HIGH.fogDensity <= 0.0020f)
        assertTrue(AmazonTrack.biome.fogDensityMult <= 1.2f)
    }
}
