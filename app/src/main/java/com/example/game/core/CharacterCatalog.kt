package com.example.game.core

import androidx.compose.runtime.Immutable

enum class CharacterArchetype {
    PRO_RIDER,    // Realistic adult jet ski racer: full-face helmet, visor droplets, matte vest, stitched wetsuit
    VETERAN,      // White-haired scarred veteran in split battle coat with single steel pauldron
    NORTHERN,     // Bearded northern fighter with fur-lined mantle, braided beard & round shield
    DESERT,       // Female desert warrior with braided ponytail, brass guard & flowing sash
    NINJA,        // Masked ninja with forehead plate, shinobi vest, katana & fluttering scarf
    KNIGHT,       // Armoured knight with visored great-helm, crest plume, full plate & cape
    STREET_RACER  // Street racer girl with cropped tech jacket, brow goggles, headset & side-ponytail
}

@Immutable
data class CharacterDef(
    val id: String,
    val name: String,
    val archetype: CharacterArchetype,
    val rarity: SkinRarity,
    val price: Int,
    val isStarter: Boolean = false,
    val isLockedPlaceholder: Boolean = false,
    // Realistic PBR tint palettes
    val skinR: Float = 0.86f,
    val skinG: Float = 0.68f,
    val skinB: Float = 0.56f,
    val hairR: Float = 0.88f,
    val hairG: Float = 0.88f,
    val hairB: Float = 0.90f,
    val armourR: Float = 0.34f,
    val armourG: Float = 0.28f,
    val armourB: Float = 0.23f,
    val metalR: Float = 0.72f,
    val metalG: Float = 0.74f,
    val metalB: Float = 0.78f,
    val clothR: Float = 0.24f,
    val clothG: Float = 0.26f,
    val clothB: Float = 0.30f,
    val previewRgb: Int = 0xFFD2B48C.toInt()
)

/**
 * Original realistic adult Pro Jet Ski Riders + fantasy warrior roster:
 * - 2 realistic adult Pro Riders (default free starters with glossy helmet/visor, life vest & wetsuit)
 * - 3 original free starter fantasy warriors kept as extra choices
 * - 5 unlockable warriors sold for coins (Rare, Epic, Legendary)
 * - 4 locked silhouette slots marked "Coming soon"
 */
object CharacterCatalog {
    val allPlayable: List<CharacterDef> = listOf(
        // ─── 2 REALISTIC ADULT PRO RIDERS (DEFAULT FREE STARTERS) ────────────────
        CharacterDef(
            id = "chr_pro_alex",
            name = "Alex Mercer",
            archetype = CharacterArchetype.PRO_RIDER,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.80f, skinG = 0.62f, skinB = 0.50f,
            hairR = 0.22f, hairG = 0.18f, hairB = 0.14f,
            armourR = 0.92f, armourG = 0.34f, armourB = 0.05f, // Matte orange life vest
            metalR = 0.96f, metalG = 0.36f, metalB = 0.05f,   // Glossy orange & black helmet
            clothR = 0.07f, clothG = 0.08f, clothB = 0.10f,   // Black neoprene wetsuit
            previewRgb = 0xFFF25E12.toInt()
        ),
        CharacterDef(
            id = "chr_pro_maya",
            name = "Maya Vance",
            archetype = CharacterArchetype.PRO_RIDER,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.74f, skinG = 0.55f, skinB = 0.44f,
            hairR = 0.14f, hairG = 0.12f, hairB = 0.12f,
            armourR = 0.20f, armourG = 0.42f, armourB = 0.46f, // Matte deep-teal life vest
            metalR = 0.92f, metalG = 0.94f, metalB = 0.96f,   // Glossy pearl-white helmet
            clothR = 0.09f, clothG = 0.10f, clothB = 0.12f,   // Black neoprene wetsuit
            previewRgb = 0xFF56A8B8.toInt()
        ),

        // ─── 3 ORIGINAL FANTASY WARRIOR STARTERS (EXTRA CHOICES) ─────────────────
        CharacterDef(
            id = "chr_vaelen",
            name = "Vaelen",
            archetype = CharacterArchetype.VETERAN,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.85f, skinG = 0.68f, skinB = 0.58f,
            hairR = 0.92f, hairG = 0.93f, hairB = 0.95f, // White-haired veteran
            armourR = 0.28f, armourG = 0.23f, armourB = 0.19f,
            metalR = 0.76f, metalG = 0.79f, metalB = 0.84f,
            clothR = 0.20f, clothG = 0.25f, clothB = 0.30f,
            previewRgb = 0xFFC8D2DC.toInt()
        ),
        CharacterDef(
            id = "chr_torvald",
            name = "Torvald",
            archetype = CharacterArchetype.NORTHERN,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.88f, skinG = 0.67f, skinB = 0.54f,
            hairR = 0.44f, hairG = 0.24f, hairB = 0.14f, // Bearded northern fighter
            armourR = 0.40f, armourG = 0.26f, armourB = 0.18f,
            metalR = 0.62f, metalG = 0.64f, metalB = 0.68f,
            clothR = 0.46f, clothG = 0.18f, clothB = 0.16f,
            previewRgb = 0xFFB06D46.toInt()
        ),
        CharacterDef(
            id = "chr_nadia",
            name = "Nadia",
            archetype = CharacterArchetype.DESERT,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.74f, skinG = 0.53f, skinB = 0.39f, // Female desert warrior
            hairR = 0.16f, hairG = 0.12f, hairB = 0.10f,
            armourR = 0.62f, armourG = 0.44f, armourB = 0.26f,
            metalR = 0.88f, metalG = 0.72f, metalB = 0.34f,
            clothR = 0.16f, clothG = 0.48f, clothB = 0.52f,
            previewRgb = 0xFFD2A366.toInt()
        ),
        CharacterDef(
            id = "chr_kage",
            name = "Kage",
            archetype = CharacterArchetype.NINJA,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.82f, skinG = 0.65f, skinB = 0.52f,
            hairR = 0.08f, hairG = 0.09f, hairB = 0.12f,   // Spiky raven hair above mask
            armourR = 0.12f, armourG = 0.14f, armourB = 0.20f, // Dark indigo shinobi vest
            metalR = 0.74f, metalG = 0.78f, metalB = 0.84f,    // Forehead plate & katana guard
            clothR = 0.82f, clothG = 0.14f, clothB = 0.20f,    // Crimson ninja scarf & sash
            previewRgb = 0xFFD63648.toInt()
        ),
        CharacterDef(
            id = "chr_galahad",
            name = "Galahad",
            archetype = CharacterArchetype.KNIGHT,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.84f, skinG = 0.66f, skinB = 0.55f,
            hairR = 0.78f, hairG = 0.14f, hairB = 0.18f,   // Crimson helmet crest plume
            armourR = 0.68f, armourG = 0.72f, armourB = 0.78f, // Forged steel plate armour
            metalR = 0.90f, metalG = 0.74f, metalB = 0.34f,    // Gilded brass cross & trim
            clothR = 0.16f, clothG = 0.28f, clothB = 0.56f,    // Royal sapphire surcoat & cape
            previewRgb = 0xFF8CA8C8.toInt()
        ),
        CharacterDef(
            id = "chr_vex",
            name = "Vex",
            archetype = CharacterArchetype.STREET_RACER,
            rarity = SkinRarity.COMMON,
            price = 0,
            isStarter = true,
            skinR = 0.86f, skinG = 0.67f, skinB = 0.56f,
            hairR = 0.18f, hairG = 0.76f, hairB = 0.86f,   // Electric cyan side-ponytail
            armourR = 0.18f, armourG = 0.16f, armourB = 0.24f, // Cropped carbon-black racing jacket
            metalR = 0.96f, metalG = 0.32f, metalB = 0.64f,    // Neon magenta goggles & headset accent
            clothR = 0.94f, clothG = 0.28f, clothB = 0.58f,    // Bright street stripes & jacket ribbon
            previewRgb = 0xFFFF4D9E.toInt()
        ),

        // ─── SHOP WARRIORS (RARE / EPIC / LEGENDARY) ─────────────────────────────
        CharacterDef(
            id = "chr_darius",
            name = "Darius",
            archetype = CharacterArchetype.VETERAN,
            rarity = SkinRarity.RARE,
            price = 1600,
            skinR = 0.78f, skinG = 0.58f, skinB = 0.46f,
            hairR = 0.18f, hairG = 0.20f, hairB = 0.24f,
            armourR = 0.18f, armourG = 0.28f, armourB = 0.42f,
            metalR = 0.80f, metalG = 0.84f, metalB = 0.90f,
            clothR = 0.14f, clothG = 0.34f, clothB = 0.48f,
            previewRgb = 0xFF3A7CB8.toInt()
        ),
        CharacterDef(
            id = "chr_soraia",
            name = "Soraia",
            archetype = CharacterArchetype.DESERT,
            rarity = SkinRarity.RARE,
            price = 1900,
            skinR = 0.68f, skinG = 0.46f, skinB = 0.34f,
            hairR = 0.12f, hairG = 0.10f, hairB = 0.12f,
            armourR = 0.18f, armourG = 0.42f, armourB = 0.32f,
            metalR = 0.86f, metalG = 0.70f, metalB = 0.32f,
            clothR = 0.18f, clothG = 0.56f, clothB = 0.42f,
            previewRgb = 0xFF2EA87A.toInt()
        ),
        CharacterDef(
            id = "chr_kaelen",
            name = "Kaelen",
            archetype = CharacterArchetype.NORTHERN,
            rarity = SkinRarity.EPIC,
            price = 3400,
            skinR = 0.80f, skinG = 0.64f, skinB = 0.55f,
            hairR = 0.64f, hairG = 0.62f, hairB = 0.68f,
            armourR = 0.24f, armourG = 0.16f, armourB = 0.34f,
            metalR = 0.82f, metalG = 0.64f, metalB = 0.36f,
            clothR = 0.36f, clothG = 0.18f, clothB = 0.50f,
            previewRgb = 0xFF9C54DB.toInt()
        ),
        CharacterDef(
            id = "chr_aurelia",
            name = "Aurelia",
            archetype = CharacterArchetype.DESERT,
            rarity = SkinRarity.LEGENDARY,
            price = 6800,
            skinR = 0.82f, skinG = 0.62f, skinB = 0.48f,
            hairR = 0.90f, hairG = 0.68f, hairB = 0.28f,
            armourR = 0.78f, armourG = 0.62f, armourB = 0.32f,
            metalR = 0.98f, metalG = 0.84f, metalB = 0.42f,
            clothR = 0.88f, clothG = 0.84f, clothB = 0.76f,
            previewRgb = 0xFFF5C438.toInt()
        ),
        CharacterDef(
            id = "chr_fenrir",
            name = "Fenrir",
            archetype = CharacterArchetype.NORTHERN,
            rarity = SkinRarity.LEGENDARY,
            price = 7200,
            skinR = 0.86f, skinG = 0.72f, skinB = 0.64f,
            hairR = 0.86f, hairG = 0.92f, hairB = 0.98f,
            armourR = 0.68f, armourG = 0.76f, armourB = 0.84f,
            metalR = 0.94f, metalG = 0.80f, metalB = 0.38f,
            clothR = 0.16f, clothG = 0.36f, clothB = 0.58f,
            previewRgb = 0xFF60C8F5.toInt()
        )
    )

    val lockedSlots: List<CharacterDef> = List(4) { idx ->
        CharacterDef(
            id = "chr_locked_${idx + 1}",
            name = "???",
            archetype = when (idx % 3) {
                0 -> CharacterArchetype.VETERAN
                1 -> CharacterArchetype.NORTHERN
                else -> CharacterArchetype.DESERT
            },
            rarity = SkinRarity.LEGENDARY,
            price = 0,
            isLockedPlaceholder = true,
            previewRgb = 0xFF14222C.toInt()
        )
    }

    val starters: List<CharacterDef> = allPlayable.filter { it.isStarter }
    val allRosterWithLocked: List<CharacterDef> = allPlayable + lockedSlots
    val defaultOwnedCharacterIds: Set<String> = starters.map { it.id }.toSet()

    fun byId(id: String): CharacterDef = allPlayable.firstOrNull { it.id == id } ?: allPlayable.first()
}
