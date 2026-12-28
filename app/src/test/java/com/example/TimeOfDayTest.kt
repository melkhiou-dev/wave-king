package com.example

import com.example.game.core.AppLanguage
import com.example.game.core.RaceConfig
import com.example.game.core.TimeOfDay
import com.example.game.core.TrackRegistry
import com.example.game.core.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeOfDayTest {

    @Test
    fun raceConfigDefaultsToDayAndPreservesLaps() {
        val cfg = RaceConfig(trackId = 3, laps = 5)
        assertEquals(TimeOfDay.DAY, cfg.timeOfDay)
        assertEquals(5, cfg.laps)

        val sunsetCfg = cfg.copy(timeOfDay = TimeOfDay.SUNSET)
        assertEquals(TimeOfDay.SUNSET, sunsetCfg.timeOfDay)
        assertEquals(5, sunsetCfg.laps)
    }

    @Test
    fun allTimesOfDayProduceDistinctNonMutatingLightingAcrossAllTracks() {
        for (trackId in 1..10) {
            val base = TrackRegistry.byId(trackId).biome
            val baseSun0 = base.sunColor[0]
            val baseFog0 = base.fogColor[0]

            val day = TimeOfDay.DAY.applyTo(base)
            val sunset = TimeOfDay.SUNSET.applyTo(base)
            val night = TimeOfDay.NIGHT.applyTo(base)

            // Non-mutating guarantees
            assertNotSame(base.sunDir, day.sunDir)
            assertNotSame(base.sunColor, sunset.sunColor)
            assertNotSame(base.fogColor, night.fogColor)
            assertEquals("track $trackId sunColor mutated", baseSun0, base.sunColor[0], 1e-6f)
            assertEquals("track $trackId fogColor mutated", baseFog0, base.fogColor[0], 1e-6f)

            // Sunset: lower sun elevation & warm golden-orange R > B sunlight
            assertTrue("track $trackId sunset sun should be lower than day", sunset.sunDir[1] < day.sunDir[1])
            assertTrue("track $trackId sunset sun should be warm", sunset.sunColor[0] > sunset.sunColor[2] * 2.0f)

            // Night: darker exposure & fog, cool moonlight (B > R), still readable (not pitch black)
            assertTrue("track $trackId night exposure < sunset", night.exposure < sunset.exposure)
            assertTrue("track $trackId night exposure stays readable", night.exposure >= 0.24f)
            assertTrue("track $trackId night moonlight should be cool", night.sunColor[2] > night.sunColor[0])
            assertTrue("track $trackId night moonlight stays bright enough", night.sunColor[2] >= 0.7f)
            assertTrue("track $trackId night fog darker than day", night.fogColor[0] < day.fogColor[0])
        }
    }

    @Test
    fun localizedLabelsPresentForAllLanguages() {
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            assertTrue(s.timeOfDayLabel.isNotBlank())
            for (tod in TimeOfDay.entries) {
                assertTrue("missing label for $lang $tod", s.timeOfDayName(tod).isNotBlank())
            }
        }
    }
}
