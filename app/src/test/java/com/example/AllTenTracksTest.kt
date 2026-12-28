package com.example

import com.example.game.core.ALL_TRACKS
import com.example.game.core.AppLanguage
import com.example.game.core.TrackRegistry
import com.example.game.core.TrainingManager
import com.example.game.core.WorldTracks
import com.example.game.core.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllTenTracksTest {

    @Test
    fun allTenTracksAreUnlockedAndUnique() {
        assertEquals(10, ALL_TRACKS.size)
        assertTrue("Every track must be marked playable", ALL_TRACKS.all { it.playable })
        assertEquals(10, ALL_TRACKS.map { it.id }.toSet().size)
        assertEquals(10, ALL_TRACKS.map { it.key }.toSet().size)

        assertEquals(10, TrackRegistry.allTracks.size)
        assertEquals((1..10).toSet(), TrackRegistry.allTracks.map { it.id }.toSet())
        assertEquals(10, TrackRegistry.allTracks.map { it.key }.toSet().size)
    }

    @Test
    fun everyTrackHasValidGeometryRampsObstaclesAndMiniMap() {
        for (option in ALL_TRACKS) {
            val track = TrackRegistry.byId(option.id)
            assertEquals("ID mismatch for ${option.key}", option.id, track.id)
            assertEquals("Key mismatch for track ${option.id}", option.key, track.key)
            assertTrue("${track.displayTitle} mainLength too short", track.mainLength > 400f)
            assertTrue("${track.displayTitle} mainSamples empty", track.mainSamples.size >= 40)
            assertTrue("${track.displayTitle} forkSamples empty", track.forkSamples.size >= 10)
            assertTrue("${track.displayTitle} ramps empty", track.ramps.isNotEmpty())
            assertTrue("${track.displayTitle} obstacles empty", track.obstacles.isNotEmpty())
            assertTrue("${track.displayTitle} miniMapMain empty", track.miniMapMain.size >= 10)
            assertTrue("${track.displayTitle} miniMapFork empty", track.miniMapFork.size >= 4)

            // Verify canal query resolves cleanly right at the start line
            val q = track.queryCanal(track.startSample.x, track.startSample.z)
            assertTrue("${track.displayTitle} start off-canal", q.distSq < 4.0f)

            // Verify ramp hit detection matches first ramp center
            val r = track.ramps.first()
            assertNotNull("${track.displayTitle} ramp miss", track.sampleRamp(r.x, r.z))

            // Verify tutorial ring placement succeeds for every single track
            val rings = TrainingManager.buildTutorialRings(track)
            assertEquals("${track.displayTitle} tutorial rings", 8, rings.size)
        }
    }

    @Test
    fun fourSeasonsCyclesFourDistinctBiomesPerLap() {
        val biomes = (1..4).map { WorldTracks.seasonBiomeForLap(it) }
        assertEquals(4, biomes.map { it.waterDeep.toList() }.toSet().size)
        assertEquals(4, biomes.map { it.fogColor.toList() }.toSet().size)
        assertEquals(WorldTracks.seasonIndexForLap(1), WorldTracks.seasonIndexForLap(5))
    }

    @Test
    fun usaHarborCityLocalizedAcrossAllLanguages() {
        assertTrue(stringsFor(AppLanguage.ENGLISH).trackNames["canyon"]!!.contains("USA"))
        assertTrue(stringsFor(AppLanguage.FRENCH).trackNames["canyon"]!!.contains("USA"))
        assertTrue(stringsFor(AppLanguage.ARABIC).trackNames["canyon"]!!.contains("الميناء"))
    }
}
