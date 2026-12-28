package com.example

import com.example.game.core.TimeOfDay
import com.example.game.core.TrackRegistry
import com.example.game.render.GiBounceParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalIlluminationTest {

    @Test
    fun giDisabledBelowExtraQuality() {
        val biome = TrackRegistry.byId(1).biome
        val gi = GiBounceParams.fromBiome(biome, isExtra = false)
        assertEquals(0f, gi.strength, 1e-6f)
        assertEquals(0f, gi.waterBounce[0], 1e-6f)
        assertEquals(0f, gi.groundBounce[0], 1e-6f)
    }

    @Test
    fun giEnabledInExtraProducesBoundedBiomeTintedBounce() {
        for (trackId in 1..10) {
            val base = TrackRegistry.byId(trackId).biome
            for (tod in TimeOfDay.entries) {
                val biome = tod.applyTo(base)
                val gi = GiBounceParams.fromBiome(biome, isExtra = true)
                assertEquals(1f, gi.strength, 1e-6f)
                for (c in 0..2) {
                    assertTrue("track $trackId $tod waterBounce[$c] out of range", gi.waterBounce[c] in 0f..0.95f)
                    assertTrue("track $trackId $tod groundBounce[$c] out of range", gi.groundBounce[c] in 0f..0.85f)
                }
            }
            val dayGi = GiBounceParams.fromBiome(TimeOfDay.DAY.applyTo(base), isExtra = true)
            val nightGi = GiBounceParams.fromBiome(TimeOfDay.NIGHT.applyTo(base), isExtra = true)
            assertTrue("track $trackId night bounce should be dimmer than day", nightGi.groundBounce[0] < dayGi.groundBounce[0])
        }
    }
}
