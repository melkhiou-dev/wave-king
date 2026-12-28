package com.example

import com.example.game.core.ALL_TRACKS
import com.example.game.core.CombatItem
import com.example.game.core.CombatManager
import com.example.game.core.JetSkiPhysics
import com.example.game.core.RaceConfig
import com.example.game.core.RaceManager
import com.example.game.core.TrackRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class CombatManagerTest {

    @Test
    fun spawnsFiveItemBoxZonesPerLapOnAllTenTracks() {
        val combat = CombatManager()
        for (t in ALL_TRACKS) {
            combat.resetForTrack(TrackRegistry.byId(t.id))
            assertEquals("5 zones on ${t.key}", 5, combat.boxes.map { it.zoneIndex }.toSet().size)
            assertEquals("2 boxes per zone on ${t.key}", 10, combat.boxes.size)
            assertTrue(combat.boxes.all { it.active })
        }
    }

    @Test
    fun pickupGrantsItemAndRespawnsBoxAfterCooldown() {
        val combat = CombatManager()
        val track = TrackRegistry.setActive(1)
        val ski = JetSkiPhysics()
        val race = RaceManager()
        race.startNewRace(RaceConfig(trackId = 1, opponents = 2, laps = 2), ski)
        combat.resetForTrack(track)

        val firstBox = combat.boxes.first()
        ski.x = firstBox.x
        ski.z = firstBox.z
        combat.step(0.016f, ski, race, isRacing = true)

        assertNotNull("Expected item pickup", combat.heldItem)
        assertTrue("Collected box should enter respawn cooldown", firstBox.respawnTimer > 0f)

        combat.step(6.2f, ski, race, isRacing = true)
        assertTrue("Box should respawn active", firstBox.active)
    }

    @Test
    fun weightedRollYieldsAllCombatItemsWithCorrectRarityOrder() {
        val combat = CombatManager()
        val rng = Random(42)
        val counts = mutableMapOf<CombatItem, Int>()
        repeat(2000) {
            val item = combat.rollItem(rng)
            counts[item] = (counts[item] ?: 0) + 1
        }
        assertTrue("Should roll Stick Melee frequently", (counts[CombatItem.STICK_MELEE] ?: 0) > 400)
        assertTrue("Should roll Push Blast frequently", (counts[CombatItem.PUSH_BLAST] ?: 0) > 350)
        assertTrue("Should roll Shield often", (counts[CombatItem.SHIELD] ?: 0) > 250)
        assertTrue("Should roll Homing Missile (rare)", (counts[CombatItem.HOMING_MISSILE] ?: 0) in 150..450)
        assertTrue("Should roll Arena Domain (very rare)", (counts[CombatItem.ARENA_DOMAIN] ?: 0) in 30..180)
    }

    @Test
    fun stickMeleePushBlastShieldAndHomingMissileWork() {
        val combat = CombatManager()
        val track = TrackRegistry.setActive(2)
        val ski = JetSkiPhysics()
        val race = RaceManager()
        race.startNewRace(RaceConfig(trackId = 2, opponents = 2, laps = 2), ski)
        combat.resetForTrack(track)

        val fx = sin(ski.yawRad)
        val fz = cos(ski.yawRad)

        // 1. Stick Melee strikes nearby rival in front arc and animates swing timer
        race.rivals[0].x = ski.x + fx * 4.2f
        race.rivals[0].z = ski.z + fz * 4.2f
        race.rivals[0].isAirborne = false
        combat.grantItem(CombatItem.STICK_MELEE)
        assertEquals(CombatItem.STICK_MELEE, combat.useHeldItem(ski, race))
        assertTrue("Stick swing animation should activate", combat.meleeActive)
        assertTrue("Nearby rival should be launched airborne by stick melee", race.rivals[0].isAirborne)
        combat.step(0.5f, ski, race, isRacing = true)
        assertFalse("Stick swing animation should finish cleanly", combat.meleeActive)

        // 2. Push Blast launches nearby rival & creates shockwave
        race.rivals[1].x = ski.x + 3.0f
        race.rivals[1].z = ski.z
        race.rivals[1].isAirborne = false
        combat.grantItem(CombatItem.PUSH_BLAST)
        assertEquals(CombatItem.PUSH_BLAST, combat.useHeldItem(ski, race))
        assertNull(combat.heldItem)
        assertTrue(combat.shockwaves.isNotEmpty())
        assertTrue(race.rivals[1].isAirborne)

        // 3. Shield activates 6s bubble and deflects close rival
        combat.grantItem(CombatItem.SHIELD)
        assertEquals(CombatItem.SHIELD, combat.useHeldItem(ski, race))
        assertTrue(combat.shieldActive)
        assertTrue(combat.shieldTimer >= 5.9f)
        race.rivals[0].x = ski.x + 1.5f
        race.rivals[0].z = ski.z
        race.rivals[0].isAirborne = false
        combat.step(0.05f, ski, race, isRacing = true)
        assertTrue("Shield should bounce colliding rival back", race.rivals[0].isAirborne)

        // 4. Homing Water Missile locks onto nearest rival ahead and hits
        race.rivals[1].x = ski.x - fx * 60.0f
        race.rivals[1].z = ski.z - fz * 60.0f
        race.rivals[0].x = ski.x + fx * 10.0f
        race.rivals[0].z = ski.z + fz * 10.0f
        race.rivals[0].isAirborne = false
        combat.grantItem(CombatItem.HOMING_MISSILE)
        assertEquals(CombatItem.HOMING_MISSILE, combat.useHeldItem(ski, race))
        assertTrue(combat.projectiles.isNotEmpty())
        repeat(20) { combat.step(0.03f, ski, race, isRacing = true) }
        assertTrue("Homing water missile should impact and launch target", race.rivals[0].isAirborne)
    }

    @Test
    fun domainPowerWarnsThenLaunchesOnlyRivalsInsideCircle() {
        var warningSeen = false
        var erupted = false
        val combat = CombatManager(
            onDomainWarning = { warningSeen = true },
            onDomainErupt = { erupted = true }
        )
        val track = TrackRegistry.setActive(1)
        val ski = JetSkiPhysics()
        val race = RaceManager()
        race.startNewRace(RaceConfig(trackId = 1, opponents = 2, laps = 2), ski)
        combat.resetForTrack(track)

        // Place rival 0 INSIDE the limited circle (5m away) and rival 1 OUTSIDE (26m away)
        val startX = ski.x
        val startZ = ski.z
        race.rivals[0].x = startX + 5.0f
        race.rivals[0].z = startZ
        race.rivals[0].isAirborne = false
        race.rivals[0].vy = 0f

        race.rivals[1].x = startX + 26.0f
        race.rivals[1].z = startZ
        race.rivals[1].isAirborne = false
        race.rivals[1].vy = 0f

        combat.grantItem(CombatItem.ARENA_DOMAIN)
        assertEquals(CombatItem.ARENA_DOMAIN, combat.useHeldItem(ski, race))
        assertTrue("Domain warning callback must fire", warningSeen)
        assertTrue("Warning phase must start before dome erupts", combat.domainWarningActive)
        assertFalse("Dome must not erupt instantly before warning", combat.arenaDomeActive)
        assertFalse("Rival inside must NOT be tossed during warning", race.rivals[0].isAirborne)

        // Advance half way through warning -> still warning
        combat.step(0.7f, ski, race, isRacing = true)
        assertTrue(combat.domainWarningActive)
        assertFalse(race.rivals[0].isAirborne)

        // Advance past warning -> dome erupts!
        combat.step(0.8f, ski, race, isRacing = true)
        assertTrue("Domain eruption callback must fire", erupted)
        assertTrue("Dome must now be active", combat.arenaDomeActive)
        assertTrue("Rival INSIDE circle must be launched airborne", race.rivals[0].isAirborne)
        assertTrue("Rival INSIDE circle must get strong vertical toss", race.rivals[0].vy > 8.0f)
        assertFalse("Rival OUTSIDE circle must be untouched", race.rivals[1].isAirborne)
        assertEquals(startX + 26.0f, race.rivals[1].x, 0.01f)

        // Advance past short duration -> dome expires cleanly
        combat.step(CombatManager.DOMAIN_ACTIVE_SEC + 0.5f, ski, race, isRacing = true)
        assertFalse("Domain dome should expire cleanly", combat.arenaDomeActive)
        assertFalse("Warning should remain inactive", combat.domainWarningActive)
    }

    @Test
    fun seaGuardianIsRarestAndSmashesObstaclesAndCarriesPlayer() {
        // Strictly rarest drop weight across all combat items
        val minWeight = CombatItem.entries.minOf { it.rarityWeight }
        assertEquals(minWeight, CombatItem.SEA_GUARDIAN.rarityWeight)
        assertTrue(CombatItem.SEA_GUARDIAN.rarityWeight < CombatItem.ARENA_DOMAIN.rarityWeight)

        var rose = false
        var smashed = 0
        val combat = CombatManager(onSeaGuardianRise = { rose = true })
        val track = TrackRegistry.setActive(1)
        val ski = JetSkiPhysics(onObstacleSmash = { _, _, _ -> smashed++ })
        val race = RaceManager()
        race.startNewRace(RaceConfig(trackId = 1, opponents = 2, laps = 2), ski)
        combat.resetForTrack(track)

        combat.grantItem(CombatItem.SEA_GUARDIAN)
        assertEquals(CombatItem.SEA_GUARDIAN, combat.useHeldItem(ski, race))
        assertTrue("Sea Guardian rise callback must fire", rose)
        assertTrue("Sea Guardian must be active", combat.seaGuardianActive)

        // Move ski right onto a real track obstacle and verify Sea Guardian smashes right through!
        val obs = track.obstacles.first()
        ski.x = obs.x
        ski.z = obs.z
        repeat(30) {
            ski.step(
                dt = 0.03f,
                timeSec = 1.0f + it * 0.03f,
                input = com.example.game.core.ControlInput(),
                active = true,
                allowMove = true,
                nitroBoostActive = true,
                seaGuardianActive = combat.seaGuardianActive
            )
        }
        assertTrue("Sea Guardian should smash the obstacle", smashed >= 1)
        assertTrue("Smashed obstacle index must be recorded", 0 in ski.smashedObstacleIndices)
        assertTrue("Player should be lifted atop the serpent (got y=${ski.y})", ski.y > 1.0f)
        assertTrue("Player should be carried forward fast (got speed=${ski.speed})", ski.speed > 15.0f)

        // Nearby rival should be knocked airborne when Sea Guardian surges past
        race.rivals[0].x = ski.x + 2.5f
        race.rivals[0].z = ski.z
        race.rivals[0].isAirborne = false
        combat.step(0.05f, ski, race, isRacing = true)
        assertTrue("Rival inside serpent surge should be tossed airborne", race.rivals[0].isAirborne)

        // Expires cleanly after SEA_GUARDIAN_SEC
        combat.step(CombatManager.SEA_GUARDIAN_SEC + 0.5f, ski, race, isRacing = true)
        assertFalse("Sea Guardian should expire cleanly", combat.seaGuardianActive)
    }
}
