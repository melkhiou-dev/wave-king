package com.example.game.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable

enum class SkinCategory(val id: String) {
    JET_SKI("jetski"),
    OUTFIT("outfit"),
    HELMET("helmet"),
    NITRO("nitro"),
    WEAPON("weapon")
}

enum class SkinRarity(val colorHex: Int) {
    COMMON(0xFF9FB8C4.toInt()),
    RARE(0xFF31D5DE.toInt()),
    EPIC(0xFFAD5CEB.toInt()),
    LEGENDARY(0xFFF5B829.toInt())
}

@Immutable
data class SkinItem(
    val id: String,
    val name: String,
    val category: SkinCategory,
    val rarity: SkinRarity,
    val price: Int,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val previewRgb: Int
)

@Immutable
data class ActiveSkinLoadout(
    val jetSkiId: String = "ski_venice_pearl",
    val outfitId: String = "out_adriatic_slate",
    val helmetId: String = "hlm_apex_white",
    val nitroId: String = "ntr_aqua_jet",
    val weaponId: String = "wpn_lagoon_chrome",
    val characterId: String = "chr_pro_alex"
) {
    fun get(cat: SkinCategory): String = when (cat) {
        SkinCategory.JET_SKI -> jetSkiId
        SkinCategory.OUTFIT -> outfitId
        SkinCategory.HELMET -> helmetId
        SkinCategory.NITRO -> nitroId
        SkinCategory.WEAPON -> weaponId
    }

    fun withEquipped(cat: SkinCategory, id: String): ActiveSkinLoadout = when (cat) {
        SkinCategory.JET_SKI -> copy(jetSkiId = id)
        SkinCategory.OUTFIT -> copy(outfitId = id)
        SkinCategory.HELMET -> copy(helmetId = id)
        SkinCategory.NITRO -> copy(nitroId = id)
        SkinCategory.WEAPON -> copy(weaponId = id)
    }
}

@Immutable
data class RaceRewardBreakdown(
    val position: Int,
    val baseCoins: Int,
    val difficultyMult: Float,
    val difficultyBonus: Int,
    val winStreakAfter: Int,
    val streakBonus: Int,
    val stuntCount: Int,
    val stuntBonus: Int,
    val knockoutCount: Int,
    val knockoutBonus: Int,
    val totalCoins: Int
)

@Immutable
data class PlayerProgression(
    val coins: Int = 500,
    val winStreak: Int = 0,
    val totalWins: Int = 0,
    val totalRaces: Int = 0,
    val tournamentsWon: Int = 0,
    val ownedIds: Set<String> = SkinCatalog.defaultOwnedIds,
    val ownedCharacterIds: Set<String> = CharacterCatalog.defaultOwnedCharacterIds,
    val hasChosenStarter: Boolean = false,
    val equipped: ActiveSkinLoadout = ActiveSkinLoadout()
)

object SkinCatalog {
    val items: List<SkinItem> = listOf(
        // ─── JET SKI ─────────────────────────────────────────────────────────────
        SkinItem("ski_venice_pearl", "Apex Orange", SkinCategory.JET_SKI, SkinRarity.COMMON, 0, 1.00f, 1.00f, 1.00f, 0xFFF55C0D.toInt()),
        SkinItem("ski_adriatic_cyan", "Adriatic Wave", SkinCategory.JET_SKI, SkinRarity.COMMON, 600, 0.28f, 0.88f, 0.94f, 0xFF31D5DE.toInt()),
        SkinItem("ski_rosso_corsa", "Rosso Corsa", SkinCategory.JET_SKI, SkinRarity.RARE, 1500, 0.94f, 0.22f, 0.20f, 0xFFEB3833.toInt()),
        SkinItem("ski_emerald_viper", "Lagoon Viper", SkinCategory.JET_SKI, SkinRarity.EPIC, 3200, 0.18f, 0.88f, 0.50f, 0xFF2EE080.toInt()),
        SkinItem("ski_imperial_gold", "Imperial Gold", SkinCategory.JET_SKI, SkinRarity.LEGENDARY, 6500, 1.00f, 0.80f, 0.24f, 0xFFF5C438.toInt()),

        // ─── RIDER OUTFIT ────────────────────────────────────────────────────────
        SkinItem("out_adriatic_slate", "Apex Vest", SkinCategory.OUTFIT, SkinRarity.COMMON, 0, 1.00f, 1.00f, 1.00f, 0xFFEB580E.toInt()),
        SkinItem("out_marine_teal", "Marine Teal", SkinCategory.OUTFIT, SkinRarity.COMMON, 500, 0.35f, 0.92f, 0.96f, 0xFF2AA8B8.toInt()),
        SkinItem("out_sunset_flare", "Sunset Flare", SkinCategory.OUTFIT, SkinRarity.RARE, 1400, 1.00f, 0.52f, 0.24f, 0xFFF58238.toInt()),
        SkinItem("out_royal_violet", "Royal Carbon", SkinCategory.OUTFIT, SkinRarity.EPIC, 3000, 0.78f, 0.42f, 1.00f, 0xFFAD5CEB.toInt()),
        SkinItem("out_apex_champion", "Apex Champion", SkinCategory.OUTFIT, SkinRarity.LEGENDARY, 6000, 1.00f, 0.86f, 0.34f, 0xFFE6B65A.toInt()),

        // ─── HELMET ──────────────────────────────────────────────────────────────
        SkinItem("hlm_apex_white", "Apex Orange", SkinCategory.HELMET, SkinRarity.COMMON, 0, 1.00f, 1.00f, 1.00f, 0xFFF55C0D.toInt()),
        SkinItem("hlm_cobalt_aero", "Cobalt Aero", SkinCategory.HELMET, SkinRarity.COMMON, 450, 0.30f, 0.62f, 1.00f, 0xFF3D8FF5.toInt()),
        SkinItem("hlm_crimson_visor", "Crimson GT", SkinCategory.HELMET, SkinRarity.RARE, 1300, 0.96f, 0.20f, 0.24f, 0xFFE0353D.toInt()),
        SkinItem("hlm_jade_prism", "Jade Prism", SkinCategory.HELMET, SkinRarity.EPIC, 2800, 0.24f, 0.94f, 0.66f, 0xFF35E5A0.toInt()),
        SkinItem("hlm_gilded_crown", "Gilded Crown", SkinCategory.HELMET, SkinRarity.LEGENDARY, 5800, 1.00f, 0.82f, 0.22f, 0xFFF5C938.toInt()),

        // ─── NITRO COLOUR & EFFECTS ──────────────────────────────────────────────
        SkinItem("ntr_aqua_jet", "Aqua Surge", SkinCategory.NITRO, SkinRarity.COMMON, 0, 0.76f, 0.95f, 1.00f, 0xFF31D5DE.toInt()),
        SkinItem("ntr_solar_amber", "Solar Amber", SkinCategory.NITRO, SkinRarity.RARE, 1200, 1.00f, 0.62f, 0.18f, 0xFFFF9A3D.toInt()),
        SkinItem("ntr_neon_magenta", "Plasma Violet", SkinCategory.NITRO, SkinRarity.EPIC, 2600, 0.90f, 0.38f, 1.00f, 0xFFC455FF.toInt()),
        SkinItem("ntr_golden_nova", "Golden Nova", SkinCategory.NITRO, SkinRarity.LEGENDARY, 5200, 1.00f, 0.88f, 0.32f, 0xFFFFD84A.toInt()),

        // ─── WEAPONS (preview ready for Combat stage!) ───────────────────────────
        SkinItem("wpn_lagoon_chrome", "Lagoon Chrome", SkinCategory.WEAPON, SkinRarity.COMMON, 0, 0.86f, 0.90f, 0.94f, 0xFFDCE4EC.toInt()),
        SkinItem("wpn_crimson_pulse", "Crimson Pulse", SkinCategory.WEAPON, SkinRarity.RARE, 1600, 0.96f, 0.28f, 0.24f, 0xFFEB453D.toInt()),
        SkinItem("wpn_volt_domain", "Volt Domain", SkinCategory.WEAPON, SkinRarity.EPIC, 3400, 0.28f, 0.82f, 1.00f, 0xFF38C9FF.toInt()),
        SkinItem("wpn_relic_gold", "Relic Gold", SkinCategory.WEAPON, SkinRarity.LEGENDARY, 7000, 1.00f, 0.78f, 0.24f, 0xFFF5B829.toInt())
    )

    val defaultOwnedIds: Set<String> = items.filter { it.price == 0 }.map { it.id }.toSet()

    fun byId(id: String): SkinItem = items.firstOrNull { it.id == id } ?: items.first()
    fun byCategory(cat: SkinCategory): List<SkinItem> = items.filter { it.category == cat }

    /**
     * Exact reward formula requested by user:
     * - Base: 1st = 1000, 2nd = 600, 3rd = 350, others = 100
     * - Difficulty multiplier: Easy x1.0, Normal/Medium x1.5, Hard x2.0 (Pro x2.5)
     * - Bonus for consecutive wins, jump stunts, and knockouts!
     */
    fun calculateRaceReward(
        position: Int,
        difficulty: RaceDifficulty,
        prevWinStreak: Int,
        stuntCount: Int,
        knockoutCount: Int
    ): RaceRewardBreakdown {
        val base = when (position) {
            1 -> 1000
            2 -> 600
            3 -> 350
            else -> 100
        }
        val mult = when (difficulty) {
            RaceDifficulty.EASY -> 1.0f
            RaceDifficulty.NORMAL -> 1.5f
            RaceDifficulty.HARD -> 2.0f
            RaceDifficulty.PRO -> 2.5f
        }
        val scaledBase = (base * mult).toInt()
        val diffBonus = scaledBase - base
        val newStreak = if (position == 1) prevWinStreak + 1 else 0
        val streakBonus = if (newStreak >= 2) minOf(newStreak - 1, 5) * 150 else 0
        val stuntBonus = stuntCount.coerceAtLeast(0) * 60
        val koBonus = knockoutCount.coerceAtLeast(0) * 120
        val total = scaledBase + streakBonus + stuntBonus + koBonus
        return RaceRewardBreakdown(
            position = position,
            baseCoins = base,
            difficultyMult = mult,
            difficultyBonus = diffBonus,
            winStreakAfter = newStreak,
            streakBonus = streakBonus,
            stuntCount = stuntCount,
            stuntBonus = stuntBonus,
            knockoutCount = knockoutCount,
            knockoutBonus = koBonus,
            totalCoins = total
        )
    }
}

class ProgressionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lagoon_apex_progression", Context.MODE_PRIVATE)

    fun load(): PlayerProgression {
        val ownedRaw = prefs.getStringSet("owned_skins", null)
        val owned = (ownedRaw?.toSet() ?: emptySet()) + SkinCatalog.defaultOwnedIds
        val ownedCharsRaw = prefs.getStringSet("owned_characters", null)
        val ownedChars = (ownedCharsRaw?.toSet() ?: emptySet()) + CharacterCatalog.defaultOwnedCharacterIds
        val equipped = ActiveSkinLoadout(
            jetSkiId = prefs.getString("eq_jetski", "ski_venice_pearl") ?: "ski_venice_pearl",
            outfitId = prefs.getString("eq_outfit", "out_adriatic_slate") ?: "out_adriatic_slate",
            helmetId = prefs.getString("eq_helmet", "hlm_apex_white") ?: "hlm_apex_white",
            nitroId = prefs.getString("eq_nitro", "ntr_aqua_jet") ?: "ntr_aqua_jet",
            weaponId = prefs.getString("eq_weapon", "wpn_lagoon_chrome") ?: "wpn_lagoon_chrome",
            characterId = prefs.getString("eq_character", "chr_pro_alex") ?: "chr_pro_alex"
        )
        return PlayerProgression(
            coins = prefs.getInt("coins", 500).coerceAtLeast(0),
            winStreak = prefs.getInt("win_streak", 0).coerceAtLeast(0),
            totalWins = prefs.getInt("total_wins", 0).coerceAtLeast(0),
            totalRaces = prefs.getInt("total_races", 0).coerceAtLeast(0),
            tournamentsWon = prefs.getInt("tournaments_won", 0).coerceAtLeast(0),
            ownedIds = owned,
            ownedCharacterIds = ownedChars,
            hasChosenStarter = prefs.getBoolean("has_chosen_starter", false),
            equipped = equipped
        )
    }

    fun save(p: PlayerProgression) {
        prefs.edit()
            .putInt("coins", p.coins)
            .putInt("win_streak", p.winStreak)
            .putInt("total_wins", p.totalWins)
            .putInt("total_races", p.totalRaces)
            .putInt("tournaments_won", p.tournamentsWon)
            .putStringSet("owned_skins", p.ownedIds)
            .putStringSet("owned_characters", p.ownedCharacterIds)
            .putBoolean("has_chosen_starter", p.hasChosenStarter)
            .putString("eq_jetski", p.equipped.jetSkiId)
            .putString("eq_outfit", p.equipped.outfitId)
            .putString("eq_helmet", p.equipped.helmetId)
            .putString("eq_nitro", p.equipped.nitroId)
            .putString("eq_weapon", p.equipped.weaponId)
            .putString("eq_character", p.equipped.characterId)
            .apply()
    }
}
