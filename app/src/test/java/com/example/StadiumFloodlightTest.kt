package com.example

import com.example.game.core.TrackRegistry
import com.example.game.render.StadiumFloodlightSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class StadiumFloodlightTest {

    @Test
    fun allTracksGenerateTallDryBankFloodlightsAimedOverWater() {
        for (trackId in 1..10) {
            val track = TrackRegistry.byId(trackId)
            val towers = StadiumFloodlightSystem.buildTowerPlacements(track)
            assertTrue("track $trackId should have stadium floodlight towers", towers.size >= 8)
            assertTrue("track $trackId tower count should stay mobile-friendly", towers.size <= 20)

            var hasLeft = false
            var hasRight = false
            for (t in towers) {
                if (t.side < 0f) hasLeft = true else hasRight = true
                // Tall football-stadium mast height
                assertTrue("track $trackId tower too short: ${t.towerHeight}", t.towerHeight >= 22f)
                assertTrue("track $trackId headY should soar above water: ${t.headY}", t.headY >= 24f)

                // Base must sit cleanly outside every main & fork water lane
                for (s in track.mainSamples) {
                    val d = hypot(t.baseX - s.x, t.baseZ - s.z)
                    assertTrue(
                        "track $trackId floodlight base inside water at (${t.baseX}, ${t.baseZ})",
                        d >= s.halfWidth + 2.0f
                    )
                }
                for (s in track.forkSamples) {
                    val d = hypot(t.baseX - s.x, t.baseZ - s.z)
                    assertTrue(
                        "track $trackId floodlight base inside fork water at (${t.baseX}, ${t.baseZ})",
                        d >= s.halfWidth + 2.0f
                    )
                }

                // Lamp head must cantilever inward toward its water target
                val baseToAim = hypot(t.aimX - t.baseX, t.aimZ - t.baseZ)
                val headToAim = hypot(t.aimX - t.headX, t.aimZ - t.headZ)
                assertTrue("track $trackId lamp head should aim inward toward track", headToAim < baseToAim)
            }
            assertTrue("track $trackId should place towers on both banks", hasLeft && hasRight)
        }
        assertEquals(8, StadiumFloodlightSystem.MAX_WATER_FLOODLIGHTS)
    }
}
