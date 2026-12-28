package com.example

import com.example.game.core.ALL_TRACKS
import com.example.game.core.JetSkiPhysics
import com.example.game.core.RaceConfig
import com.example.game.core.RaceDifficulty
import com.example.game.core.RaceManager
import com.example.game.core.RacePhase
import com.example.game.core.TrackRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class RaceManagerRankingTest {

    private fun trackIdForKey(key: String): Int =
        ALL_TRACKS.first { it.key == key }.id

    @Test
    fun startGrid_placesAllFourRacersOnOneGridBehindLineWithoutHardcodedLastPlace() {
        val keysToCheck = listOf("venice", "amazon", "nile")
        for (key in keysToCheck) {
            val trackId = trackIdForKey(key)
            val manager = RaceManager()
            val ski = JetSkiPhysics()
            manager.startNewRace(
                RaceConfig(trackId = trackId, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 3),
                ski
            )
            val track = TrackRegistry.activeTrack
            val start = track.startSample
            val standings = manager.buildStandings(ski)

            assertEquals("Expected 4 racers on $key", 4, standings.size)
            assertTrue("All racers must start on Lap 1 on $key", standings.all { it.lap == 1 })
            assertTrue(
                "All racers must start behind start line (negative distance) on $key, got ${standings.map { it.distanceMeters }}",
                standings.all { it.distanceMeters < 0f }
            )
            assertTrue(
                "Player must NOT be forced to 4/4 on a fair unified grid on $key (got pos=${manager.playerPosition})",
                manager.playerPosition in 1..3
            )

            // Every racer must sit cleanly inside the canal walls at start
            val playerQ = track.queryCanal(ski.x, ski.z)
            assertTrue(
                "Player outside canal halfWidth on $key: offset=${playerQ.signedOffset} vs halfWidth=${playerQ.halfWidth}",
                abs(playerQ.signedOffset) < playerQ.halfWidth - 1.0f
            )
            for (r in manager.rivals) {
                assertEquals("AI must start on Lap 1 on $key", 1, r.lap)
                assertTrue("AI lapDist must start negative on $key", r.lapDist < 0f)
                assertFalse("AI must not start with mid-checkpoint cleared on $key", r.passedMidCheckpoint)
                val q = track.queryCanal(r.x, r.z)
                assertTrue(
                    "AI ${r.name} outside canal halfWidth on $key: offset=${q.signedOffset} vs halfWidth=${q.halfWidth}",
                    abs(q.signedOffset) < q.halfWidth - 1.0f
                )
            }
            // Start grid must stay reasonably close to startSample (single row or compact 2-col grid)
            val distFromStart = hypot(ski.x - start.x, ski.z - start.z)
            assertTrue(
                "Player spawned too far from startSample on $key: $distFromStart m",
                distFromStart < 20f
            )
        }
    }

    @Test
    fun earlyRace_noAiGetsFreeLapJumpAcrossVeniceAmazonOrNile() {
        val keysToCheck = listOf("venice", "amazon", "nile")
        for (key in keysToCheck) {
            val trackId = trackIdForKey(key)
            val manager = RaceManager()
            val ski = JetSkiPhysics()
            manager.startNewRace(
                RaceConfig(trackId = trackId, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 3),
                ski
            )

            // Run through countdown + 3 seconds of active racing (180 frames at 60Hz)
            var t = 0f
            repeat(260) {
                manager.step(1f / 60f, t, ski, nitroPressed = false)
                t += 1f / 60f
            }
            assertEquals(RacePhase.RACING, manager.phase)

            repeat(180) {
                manager.step(1f / 60f, t, ski, nitroPressed = false)
                t += 1f / 60f
            }

            for (r in manager.rivals) {
                assertEquals(
                    "AI ${r.name} jumped to Lap ${r.lap} immediately on $key (lapDist=${r.lapDist})",
                    1,
                    r.lap
                )
                assertFalse("AI ${r.name} finished immediately on $key", r.finished)
                assertTrue(
                    "AI ${r.name} should have moved forward past start line on $key (totalDistance=${r.totalDistance})",
                    r.totalDistance > 10f
                )
                assertTrue(
                    "AI ${r.name} distance shouldn't wrap to full track length on $key (totalDistance=${r.totalDistance})",
                    r.totalDistance < TrackRegistry.activeTrack.mainLength * 0.5f
                )
            }
        }
    }

    @Test
    fun ranking_sortsFinishedByTimeThenUnfinishedByLapPlusDistance() {
        val veniceId = trackIdForKey("venice")
        val manager = RaceManager()
        val ski = JetSkiPhysics()
        manager.startNewRace(
            RaceConfig(trackId = veniceId, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 2),
            ski
        )
        val track = TrackRegistry.activeTrack
        val len = track.mainLength

        // Advance past countdown
        var t = 0f
        repeat(260) {
            manager.step(1f / 60f, t, ski, false)
            t += 1f / 60f
        }

        // Place rival 0 finished first, rival 1 on lap 2 (+20m), rival 2 on lap 1 (+60m)
        val r0 = manager.rivals[0]
        val r1 = manager.rivals[1]
        val r2 = manager.rivals[2]
        r0.finished = true
        r0.finishTimeMs = 42_000L
        r0.lap = 2
        r0.totalDistance = 2 * len + 12f

        r1.finished = false
        r1.lap = 2
        r1.lapDist = 20f
        r1.totalDistance = len + 20f

        r2.finished = false
        r2.lap = 1
        r2.lapDist = 60f
        r2.totalDistance = 60f

        // Place player on lap 2 further along than rival 1 (~35% into lap 2)
        ski.lap = 2
        val targetDist = (track.startSample.dist + len * 0.35f) % len
        val sample = track.mainSamples.minByOrNull { abs(it.dist - targetDist) }!!
        ski.x = sample.x
        ski.z = sample.z

        val standings = manager.buildStandings(ski)
        assertEquals(r0.name, standings[0].name)
        assertEquals(1, standings[0].position)
        assertTrue(standings[0].finished)

        assertTrue("Player on Lap 2 ahead of rival 1 must rank 2nd", standings[1].isPlayer)
        assertEquals(2, standings[1].position)
        assertEquals(2, standings[1].lap)
        assertTrue(standings[1].distanceMeters > standings[2].distanceMeters)

        assertEquals(r1.name, standings[2].name)
        assertEquals(3, standings[2].position)

        assertEquals(r2.name, standings[3].name)
        assertEquals(4, standings[3].position)
    }

    @Test
    fun playerOvertake_updatesPlayerPositionFromLastToFirst() {
        val veniceId = trackIdForKey("venice")
        val manager = RaceManager()
        val ski = JetSkiPhysics()
        manager.startNewRace(
            RaceConfig(trackId = veniceId, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 2),
            ski
        )
        val track = TrackRegistry.activeTrack
        val len = track.mainLength

        // Advance past countdown and let AI roll forward slightly
        var t = 0f
        repeat(260) {
            manager.step(1f / 60f, t, ski, false)
            t += 1f / 60f
        }
        repeat(90) {
            manager.step(1f / 60f, t, ski, false)
            t += 1f / 60f
        }
        // Stationary player behind moving rivals should now be 4th
        assertEquals(4, manager.playerPosition)

        // Overtake everyone cleanly on Lap 1
        val aheadDist = (track.startSample.dist + len * 0.30f) % len
        val sample = track.mainSamples.minByOrNull { abs(it.dist - aheadDist) }!!
        ski.x = sample.x
        ski.z = sample.z
        manager.step(1f / 60f, t, ski, false)
        assertEquals("Overtaking all rivals must update playerPosition to 1st", 1, manager.playerPosition)
    }

    @Test
    fun lapTwoReverseBehindLine_doesNotGrantFakeFullLapDistance() {
        val veniceId = trackIdForKey("venice")
        val manager = RaceManager()
        val ski = JetSkiPhysics()
        manager.startNewRace(
            RaceConfig(trackId = veniceId, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 3),
            ski
        )
        val track = TrackRegistry.activeTrack
        val len = track.mainLength

        // Player just started Lap 2 without hitting mid-checkpoint yet, slightly behind start line
        ski.lap = 2
        var behindDist = track.startSample.dist - 3.5f
        if (behindDist < 0f) behindDist += len
        val sample = track.mainSamples.minByOrNull { abs(it.dist - behindDist) }!!
        ski.x = sample.x
        ski.z = sample.z

        val total = ski.totalRaceDistance(track)
        assertTrue(
            "Reversing 3.5m behind line on Lap 2 should be ~1 lap minus 3.5m (got $total vs len=$len)",
            total < len + 1f && total > len - 10f
        )
    }

    @Test
    fun allTenTracks_unifiedGridKeepsAllRacersBehindLineOnLapOne() {
        for (option in ALL_TRACKS) {
            val manager = RaceManager()
            val ski = JetSkiPhysics()
            manager.startNewRace(
                RaceConfig(trackId = option.id, difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 2),
                ski
            )
            val standings = manager.buildStandings(ski)
            assertEquals("Expected 4 standings on ${option.key}", 4, standings.size)
            assertTrue("Expected all Lap 1 on ${option.key}", standings.all { it.lap == 1 })
            assertTrue(
                "Expected negative starting distance on ${option.key}, got ${standings.map { it.distanceMeters }}",
                standings.all { it.distanceMeters < 0f }
            )
        }
    }

    @Test
    fun rivals_doNotFinishOneLapEarlyOnTwoLapRace() {
        val veniceId = trackIdForKey("venice")
        val manager = RaceManager()
        val ski = JetSkiPhysics()
        manager.startNewRace(
            RaceConfig(trackId = veniceId, difficulty = RaceDifficulty.PRO, opponents = 3, laps = 2),
            ski
        )
        val mainLen = TrackRegistry.activeTrack.mainLength
        var t = 0f
        // Advance past countdown
        repeat(260) {
            manager.step(1f / 60f, t, ski, false)
            t += 1f / 60f
        }
        assertEquals(RacePhase.RACING, manager.phase)

        var sawAnyOnLap2 = false
        var sawAnyFinished = false
        var steps = 0
        while (steps < 60 * 90 && !sawAnyFinished) {
            manager.step(1f / 60f, t, ski, false)
            t += 1f / 60f
            steps++
            for (r in manager.rivals) {
                if (r.lap == 2 && !r.finished) {
                    sawAnyOnLap2 = true
                    assertTrue(
                        "Rival ${r.name} entered Lap 2 before traveling ~1 full lap (totalDistance=${r.totalDistance} vs mainLen=$mainLen)",
                        r.totalDistance >= mainLen * 0.98f
                    )
                }
                if (r.finished) {
                    sawAnyFinished = true
                    assertTrue(
                        "Rival ${r.name} finished early before traveling ~2 full laps (totalDistance=${r.totalDistance} vs 2*mainLen=${2 * mainLen})",
                        r.totalDistance >= mainLen * 1.98f
                    )
                    assertEquals("Rival ${r.name} must be on lap 3 (past 2-lap race) when finished", 3, r.lap)
                }
            }
        }
        assertTrue("Expected at least one rival to complete Lap 1 and enter Lap 2", sawAnyOnLap2)
        assertTrue("Expected at least one rival to finish 2 full laps within 90s", sawAnyFinished)
        val finishStandings = manager.buildStandings(ski)
        assertTrue("First finisher must top the standings", finishStandings.first().finished)
        assertFalse("Stationary player must not be marked finished", finishStandings.first { it.isPlayer }.finished)
        assertEquals("Stationary player must be last behind moving rivals", 4, finishStandings.first { it.isPlayer }.position)
    }
}
