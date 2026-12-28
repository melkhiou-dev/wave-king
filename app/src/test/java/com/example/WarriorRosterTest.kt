package com.example

import com.example.game.core.ActiveSkinLoadout
import com.example.game.core.CharacterAnimRig
import com.example.game.core.CharacterArchetype
import com.example.game.core.CharacterCatalog
import com.example.game.core.SkinRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarriorRosterTest {

    @Test
    fun hasProRidersAndSixDistinctHeroCharacters() {
        val starters = CharacterCatalog.starters
        assertEquals(8, starters.size)
        assertTrue(starters.all { it.price == 0 })

        val proRiders = starters.filter { it.archetype == CharacterArchetype.PRO_RIDER }
        assertEquals(2, proRiders.size)

        val defaultChar = CharacterCatalog.byId(ActiveSkinLoadout().characterId)
        assertEquals(CharacterArchetype.PRO_RIDER, defaultChar.archetype)

        val archetypes = starters.map { it.archetype }.toSet()
        assertTrue(CharacterArchetype.PRO_RIDER in archetypes)
        assertTrue(CharacterArchetype.VETERAN in archetypes)
        assertTrue(CharacterArchetype.NORTHERN in archetypes)
        assertTrue(CharacterArchetype.DESERT in archetypes)
        assertTrue(CharacterArchetype.NINJA in archetypes)
        assertTrue(CharacterArchetype.KNIGHT in archetypes)
        assertTrue(CharacterArchetype.STREET_RACER in archetypes)
    }

    @Test
    fun eachCharacterArchetypeHasDistinctAnimationPose() {
        val sixHeroes = listOf(
            CharacterArchetype.VETERAN,
            CharacterArchetype.NORTHERN,
            CharacterArchetype.DESERT,
            CharacterArchetype.NINJA,
            CharacterArchetype.KNIGHT,
            CharacterArchetype.STREET_RACER
        )
        val standingPoses = sixHeroes.map { CharacterAnimRig.standingPose(it, 1.25f) }.toSet()
        assertEquals(6, standingPoses.size)

        val ridingPoses = sixHeroes.map {
            CharacterAnimRig.ridingPose(it, elapsedSec = 1.25f, speedNorm = 0.9f, riderLean = 0.6f, waveCompress = 0.04f)
        }.toSet()
        assertEquals(6, ridingPoses.size)
    }

    @Test
    fun hasRareEpicAndLegendaryShopWarriorsAndFourLockedSlots() {
        val shop = CharacterCatalog.allPlayable.filter { !it.isStarter }
        assertTrue(shop.all { it.price > 0 })
        val rarities = shop.map { it.rarity }.toSet()
        assertTrue(SkinRarity.RARE in rarities)
        assertTrue(SkinRarity.EPIC in rarities)
        assertTrue(SkinRarity.LEGENDARY in rarities)

        assertEquals(4, CharacterCatalog.lockedSlots.size)
        assertTrue(CharacterCatalog.lockedSlots.all { it.isLockedPlaceholder })
    }

    @Test
    fun defaultOwnedCharactersMatchStarters() {
        val expected = CharacterCatalog.starters.map { it.id }.toSet()
        assertEquals(expected, CharacterCatalog.defaultOwnedCharacterIds)
    }
}
