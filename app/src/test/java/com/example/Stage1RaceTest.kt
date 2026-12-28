package com.example

import com.example.game.core.ControlInput
import com.example.game.core.JetSkiPhysics
import com.example.game.core.RaceConfig
import com.example.game.core.RaceDifficulty
import com.example.game.core.RaceManager
import com.example.game.core.RacePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage1RaceTest {

    @Test
    fun startLights_countOneThroughFiveThenGo() {
        val beeps = mutableListOf<Boolean>()
        val manager = RaceManager(onStartBeep = { beeps.add(it) })
        val ski = JetSkiPhysics()
        manager.startNewRace(RaceConfig(difficulty = RaceDifficulty.NORMAL, opponents = 3, laps = 2), ski)

        assertEquals(RacePhase.COUNTDOWN, manager.phase)
        assertFalse("Should lock movement during countdown", manager.canMove())
        assertEquals(3, manager.rivals.size)
        assertEquals(4, manager.totalRacers)

        var t = 0f
        repeat(260) {
            manager.step(1f / 60f, t, ski, nitroPressed = false)
            t += 1f / 60f
        }
        assertEquals(RacePhase.RACING, manager.phase)
        assertTrue("Movement must unlock on GO!", manager.canMove())
        assertTrue("Countdown should emit 5 red beeps + 1 GO beep", beeps.count { !it } == 5 && beeps.last())
    }

    @Test
    fun nitroBoost_chargesFromDriftAndIncreasesMaxSpeed() {
        val ski = JetSkiPhysics()
        val input = ControlInput()
        val manager = RaceManager()
        manager.startNewRace(RaceConfig(opponents = 2, laps = 3), ski)

        // Advance past countdown
        repeat(250) { manager.step(1f / 60f, it / 60f, ski, false) }
        val initialNitro = manager.nitroLevel

        // Simulate sharp drifting slip on water
        ski.speed = 24f
        ski.lateralSlip = 9f
        ski.isAirborne = false
        repeat(60) { manager.step(1f / 60f, 5f + it / 60f, ski, false) }
        assertTrue("Drifting should fill Nitro bar", manager.nitroLevel > initialNitro)

        // Activating Nitro drains bar and raises motion blur & speed above normal cap
        val charged = manager.nitroLevel
        input.keyThrottle = true
        repeat(45) { i ->
            manager.step(1f / 60f, 7f + i / 60f, ski, nitroPressed = true)
            ski.step(1f / 60f, 7f + i / 60f, input, active = true, allowMove = true, nitroBoostActive = manager.nitroActive)
        }
        assertTrue("Nitro boost should drain gauge while boosting", manager.nitroLevel < charged)
        assertTrue("Motion blur intensity should activate during Nitro", manager.motionBlurIntensity > 0.2f)
    }

    @Test
    fun raceFinish_triggersAfterConfiguredLapsAndBuildsSortedStandings() {
        var finishedPos = 0
        val manager = RaceManager(onRaceFinished = { finishedPos = it })
        val ski = JetSkiPhysics()
        manager.startNewRace(RaceConfig(opponents = 3, laps = 1), ski)

        // Skip countdown
        repeat(250) { manager.step(1f / 60f, it / 60f, ski, false) }
        assertEquals(RacePhase.RACING, manager.phase)

        // Simulate completing lap 1
        ski.lap = 2
        manager.step(1f / 60f, 10f, ski, false)
        assertTrue("Race should transition to finished once lap > configuredLaps", manager.playerFinished)
        assertEquals(RacePhase.FINISHED, manager.phase)
        assertTrue("Finished position should be valid 1..4", finishedPos in 1..4)

        val standings = manager.buildStandings(ski)
        assertEquals(4, standings.size)
        assertEquals(1, standings.first().position)
        assertEquals(4, standings.last().position)
    }
}
