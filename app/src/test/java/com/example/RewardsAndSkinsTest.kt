package com.example

import com.example.game.core.ActiveSkinLoadout
import com.example.game.core.RaceDifficulty
import com.example.game.core.SkinCatalog
import com.example.game.core.SkinCategory
import com.example.game.core.SkinRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsAndSkinsTest {

    @Test
    fun positionBaseCoinsMatchSpec() {
        val first = SkinCatalog.calculateRaceReward(1, RaceDifficulty.EASY, 0, 0, 0)
        val second = SkinCatalog.calculateRaceReward(2, RaceDifficulty.EASY, 0, 0, 0)
        val third = SkinCatalog.calculateRaceReward(3, RaceDifficulty.EASY, 0, 0, 0)
        val fourth = SkinCatalog.calculateRaceReward(4, RaceDifficulty.EASY, 0, 0, 0)
        val seventh = SkinCatalog.calculateRaceReward(7, RaceDifficulty.EASY, 0, 0, 0)

        assertEquals(1000, first.totalCoins)
        assertEquals(600, second.totalCoins)
        assertEquals(350, third.totalCoins)
        assertEquals(100, fourth.totalCoins)
        assertEquals(100, seventh.totalCoins)
    }

    @Test
    fun difficultyMultipliersApplyCorrectly() {
        val easy = SkinCatalog.calculateRaceReward(1, RaceDifficulty.EASY, 0, 0, 0)
        val normal = SkinCatalog.calculateRaceReward(1, RaceDifficulty.NORMAL, 0, 0, 0)
        val hard = SkinCatalog.calculateRaceReward(1, RaceDifficulty.HARD, 0, 0, 0)
        val pro = SkinCatalog.calculateRaceReward(1, RaceDifficulty.PRO, 0, 0, 0)

        assertEquals(1000, easy.totalCoins)
        assertEquals(1500, normal.totalCoins)
        assertEquals(500, normal.difficultyBonus)
        assertEquals(2000, hard.totalCoins)
        assertEquals(1000, hard.difficultyBonus)
        assertEquals(2500, pro.totalCoins)
    }

    @Test
    fun streakStuntAndKnockoutBonusesStackAndReset() {
        // 2nd consecutive win gives +150 streak bonus + 2 stunts (120) + 1 KO (120)
        val winStreak = SkinCatalog.calculateRaceReward(1, RaceDifficulty.NORMAL, prevWinStreak = 1, stuntCount = 2, knockoutCount = 1)
        assertEquals(2, winStreak.winStreakAfter)
        assertEquals(150, winStreak.streakBonus)
        assertEquals(120, winStreak.stuntBonus)
        assertEquals(120, winStreak.knockoutBonus)
        assertEquals(1500 + 150 + 120 + 120, winStreak.totalCoins)

        // Finishing 2nd resets win streak to 0 and awards no streak bonus
        val broken = SkinCatalog.calculateRaceReward(2, RaceDifficulty.HARD, prevWinStreak = 4, stuntCount = 1, knockoutCount = 0)
        assertEquals(0, broken.winStreakAfter)
        assertEquals(0, broken.streakBonus)
        assertEquals(1200 + 60, broken.totalCoins)
    }

    @Test
    fun skinCatalogCoversAllCategoriesRaritiesAndRisingPrices() {
        SkinCategory.entries.forEach { cat ->
            val items = SkinCatalog.byCategory(cat)
            assertTrue("Category $cat should have items", items.isNotEmpty())
            assertTrue("Category $cat should have a free starter skin", items.any { it.price == 0 })
            val paid = items.filter { it.price > 0 }
            assertEquals(paid.sortedBy { it.rarity.ordinal }.map { it.price }, paid.sortedBy { it.price }.map { it.price })
        }

        SkinRarity.entries.forEach { r ->
            assertTrue("Rarity $r should exist in catalog", SkinCatalog.items.any { it.rarity == r })
        }

        val defaults = ActiveSkinLoadout()
        SkinCategory.entries.forEach { cat ->
            assertTrue(defaults.get(cat) in SkinCatalog.defaultOwnedIds)
        }
    }
}
