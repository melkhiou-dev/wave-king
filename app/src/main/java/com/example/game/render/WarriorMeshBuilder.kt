package com.example.game.render

import com.example.game.core.CharacterArchetype
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Provides completely distinct per-archetype 3D standing & riding models for all 6 hero characters:
 * - VETERAN: broad scarred veteran, swept white/silver hair & tie-back tail, split leather battle coat,
 *   asymmetric single forged steel pauldron, strapped belt pouch & twin back dagger hilts.
 * - NORTHERN: wider heavy-shouldered fighter, thick full beard & twin braids, bear-fur shoulder mantle,
 *   horned iron-studded bracers, round wooden/iron shield strapped on back while riding.
 * - DESERT: slender athletic female warrior, warm bronze face, kohl eyes, high braided ponytail with
 *   gold cuffs, draped desert scarf, asymmetric brass shoulder guard, curved flowing hip sash & scimitar sheath.
 * - NINJA, KNIGHT, STREET_RACER: delegated to [DistinctArchetypeMeshes].
 */
class WarriorMeshes {
    private val attribs = intArrayOf(3, 3, 2, 4, 1)

    val standing: Map<CharacterArchetype, ArchetypePoseMeshes> = mapOf(
        CharacterArchetype.VETERAN to buildVeteranStanding(),
        CharacterArchetype.NORTHERN to buildNorthernStanding(),
        CharacterArchetype.DESERT to buildDesertStanding(),
        CharacterArchetype.NINJA to DistinctArchetypeMeshes.buildNinjaStanding(),
        CharacterArchetype.KNIGHT to DistinctArchetypeMeshes.buildKnightStanding(),
        CharacterArchetype.STREET_RACER to DistinctArchetypeMeshes.buildStreetRacerStanding()
    )

    val riding: Map<CharacterArchetype, ArchetypePoseMeshes> = mapOf(
        CharacterArchetype.VETERAN to buildVeteranRiding(),
        CharacterArchetype.NORTHERN to buildNorthernRiding(),
        CharacterArchetype.DESERT to buildDesertRiding(),
        CharacterArchetype.NINJA to DistinctArchetypeMeshes.buildNinjaRiding(),
        CharacterArchetype.KNIGHT to DistinctArchetypeMeshes.buildKnightRiding(),
        CharacterArchetype.STREET_RACER to DistinctArchetypeMeshes.buildStreetRacerRiding()
    )

    fun release() {
        standing.values.forEach { it.release() }
        riding.values.forEach { it.release() }
    }

    // ─── 1. WHITE-HAIRED VETERAN ───────────────────────────────────────────────
    private fun buildVeteranStanding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(6144, 3072).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.cylinderY(b, side * 0.23f, 0.85f, -0.22f, 0.072f, 0.088f, 0.20f, 10, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
                MeshGeo.cylinderY(b, side * 0.19f, 1.05f, -0.22f, 0.088f, 0.110f, 0.35f, 10, 0.95f, 0.95f, 0.95f, 0.62f, 0f)
                MeshGeo.sphere(b, side * 0.305f, 1.88f, -0.22f, 0.112f, 0.105f, 0.112f, 10, 8, 0.95f, 0.95f, 0.95f, 0.58f, 0f)
                MeshGeo.cylinderY(b, side * 0.32f, 1.58f, -0.15f, 0.068f, 0.082f, 0.29f, 10, 0.94f, 0.94f, 0.94f, 0.60f, 0f)
            }
            MeshGeo.box(b, 0f, 1.56f, -0.23f, 0.37f, 0.22f, 0.22f, 0.95f, 0.95f, 0.95f, 0.62f, 0f)
            MeshGeo.box(b, 0f, 1.79f, -0.23f, 0.48f, 0.30f, 0.25f, 0.96f, 0.96f, 0.96f, 0.60f, 0f)
            MeshGeo.box(b, 0.06f, 1.77f, -0.098f, 0.12f, 0.015f, 0.012f, 0.26f, 0.14f, 0.13f, 0.72f, 0f)
            // Arms crossed stoically
            MeshGeo.box(b, 0.02f, 1.63f, 0.025f, 0.52f, 0.105f, 0.105f, 0.95f, 0.95f, 0.95f, 0.60f, 0f)
            MeshGeo.box(b, -0.02f, 1.54f, 0.065f, 0.52f, 0.105f, 0.105f, 0.93f, 0.93f, 0.93f, 0.62f, 0f)
            buildFingeredHand(b, -0.26f, 1.63f, 0.03f, -1f)
            buildFingeredHand(b, 0.26f, 1.54f, 0.07f, 1f)
            MeshGeo.cylinderY(b, 0f, 1.94f, -0.22f, 0.084f, 0.074f, 0.17f, 10, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
            buildWarriorFace(b, 0f, 2.24f, -0.21f, scarred = true, female = false)
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            // Rugged boots + asymmetric heavy leather battle coat shoulders + belt pouch
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.25f
                MeshGeo.box(b, fx, 0.51f, -0.15f, 0.14f, 0.045f, 0.28f, 0.10f, 0.09f, 0.08f, 0.86f, 0f)
                MeshGeo.box(b, fx, 0.68f, -0.19f, 0.14f, 0.34f, 0.22f, 0.86f, 0.86f, 0.86f, 0.72f, 0f)
            }
            // Open front split leather coat vest
            MeshGeo.box(b, -0.14f, 1.66f, -0.22f, 0.19f, 0.48f, 0.26f, 0.84f, 0.84f, 0.84f, 0.74f, 0.04f)
            MeshGeo.box(b, 0.14f, 1.66f, -0.22f, 0.19f, 0.48f, 0.26f, 0.84f, 0.84f, 0.84f, 0.74f, 0.04f)
            MeshGeo.box(b, 0f, 1.66f, -0.35f, 0.44f, 0.50f, 0.07f, 0.82f, 0.82f, 0.82f, 0.76f, 0.04f)
            // Belt & side leather satchel pouch
            MeshGeo.box(b, 0f, 1.46f, -0.23f, 0.43f, 0.095f, 0.26f, 0.86f, 0.86f, 0.86f, 0.74f, 0.04f)
            MeshGeo.box(b, -0.24f, 1.38f, -0.18f, 0.095f, 0.15f, 0.12f, 0.78f, 0.78f, 0.78f, 0.78f, 0f)
            // Diagonal leather cross-strap
            for (i in 0..4) {
                val t = i / 4f
                MeshGeo.box(b, -0.16f + t * 0.32f, 1.56f + t * 0.36f, -0.078f, 0.08f, 0.08f, 0.036f, 0.82f, 0.82f, 0.82f, 0.76f, 0.04f)
            }
            // Forearm leather guards
            MeshGeo.box(b, 0.14f, 1.63f, 0.025f, 0.20f, 0.118f, 0.118f, 0.86f, 0.86f, 0.86f, 0.72f, 0.06f)
            MeshGeo.box(b, -0.14f, 1.54f, 0.065f, 0.20f, 0.118f, 0.118f, 0.82f, 0.82f, 0.82f, 0.72f, 0.06f)
        }.build(attribs)

        val cloth = MeshBuilder(2048, 1024).also { b ->
            // High weathered collar & front coat flaps
            MeshGeo.cylinderY(b, 0f, 1.90f, -0.22f, 0.155f, 0.145f, 0.10f, 12, 0.92f, 0.92f, 0.92f, 0.84f, 0f)
            MeshGeo.box(b, -0.14f, 1.18f, -0.14f, 0.18f, 0.48f, 0.08f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
            MeshGeo.box(b, 0.14f, 1.18f, -0.14f, 0.18f, 0.48f, 0.08f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(4096, 2048).also { b ->
            // Single oversized forged steel shoulder pauldron on LEFT shoulder (iconic veteran silhouette!)
            MeshGeo.sphere(b, -0.32f, 1.94f, -0.22f, 0.165f, 0.125f, 0.175f, 12, 8, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            MeshGeo.box(b, -0.37f, 1.82f, -0.22f, 0.09f, 0.12f, 0.21f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
            // Heavy forged belt buckle & medallion clasp
            MeshGeo.box(b, 0f, 1.46f, -0.075f, 0.12f, 0.11f, 0.042f, 0.98f, 0.98f, 0.98f, 0.18f, 0.95f)
            MeshGeo.cylinderZ(b, 0f, 1.76f, -0.058f, 0.055f, 0.048f, 0.032f, 10, 0.96f, 0.96f, 0.96f, 0.18f, 0.95f)
            // Twin veteran sword/dagger hilts peeking from back
            MeshGeo.rotatedBoxZ(b, 0.16f, 2.04f, -0.39f, 0.038f, 0.28f, 0.036f, -0.35f, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            MeshGeo.rotatedBoxZ(b, -0.10f, 2.00f, -0.39f, 0.036f, 0.24f, 0.034f, 0.35f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
        }.build(attribs)

        val hair = MeshBuilder(2048, 1024).also { b ->
            buildVeteranHair(b, 0f, 2.24f, -0.21f)
        }.build(attribs)

        // Swinging split long coat tail pivoted at waist back (0, 1.44, -0.36)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, -0.11f, -0.30f, -0.02f, 0.20f, 0.62f, 0.036f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
            MeshGeo.box(b, 0.11f, -0.30f, -0.02f, 0.20f, 0.62f, 0.036f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.44f, -0.36f)
    }

    private fun buildVeteranRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingBody(b, chestW = 0.46f, waistW = 0.37f, armScale = 1.02f, scarred = true, female = false)
        }.build(attribs)
        val armour = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingGear(b, widthScale = 1.0f)
            MeshGeo.box(b, -0.24f, 0.92f, -0.34f, 0.10f, 0.14f, 0.13f, 0.78f, 0.78f, 0.78f, 0.78f, 0f)
        }.build(attribs)
        val cloth = MeshBuilder(1024, 512).also { b ->
            MeshGeo.cylinderY(b, 0f, 1.42f, -0.17f, 0.15f, 0.14f, 0.09f, 12, 0.92f, 0.92f, 0.92f, 0.84f, 0f)
        }.build(attribs)
        val metal = MeshBuilder(2048, 1024).also { b ->
            // Single steel shoulder pauldron & twin crossed sword hilts visible from chase cam!
            MeshGeo.sphere(b, -0.31f, 1.44f, -0.22f, 0.16f, 0.12f, 0.17f, 12, 8, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            MeshGeo.rotatedBoxZ(b, 0.16f, 1.46f, -0.40f, 0.038f, 0.34f, 0.036f, -0.42f, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            MeshGeo.rotatedBoxZ(b, -0.14f, 1.44f, -0.40f, 0.036f, 0.30f, 0.034f, 0.42f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
        }.build(attribs)
        val hair = MeshBuilder(2048, 1024).also { b -> buildVeteranHair(b, 0f, 1.67f, -0.10f) }.build(attribs)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, -0.11f, -0.08f, -0.28f, 0.18f, 0.034f, 0.56f, -0.18f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
            MeshGeo.rotatedBoxX(b, 0.11f, -0.08f, -0.28f, 0.18f, 0.034f, 0.56f, -0.18f, 0.90f, 0.90f, 0.90f, 0.86f, 0f)
        }.build(attribs)
        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 0.96f, -0.44f)
    }

    // ─── 2. BEARDED NORTHERN FIGHTER ───────────────────────────────────────────
    private fun buildNorthernStanding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(6144, 3072).also { b ->
            // Extra-wide muscular heavy frame!
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.cylinderY(b, side * 0.26f, 0.85f, -0.22f, 0.084f, 0.104f, 0.20f, 10, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
                MeshGeo.cylinderY(b, side * 0.22f, 1.05f, -0.22f, 0.104f, 0.128f, 0.36f, 10, 0.95f, 0.95f, 0.95f, 0.62f, 0f)
                MeshGeo.sphere(b, side * 0.36f, 1.88f, -0.22f, 0.135f, 0.125f, 0.135f, 10, 8, 0.95f, 0.95f, 0.95f, 0.58f, 0f)
                MeshGeo.cylinderY(b, side * 0.39f, 1.54f, -0.18f, 0.088f, 0.102f, 0.34f, 10, 0.94f, 0.94f, 0.94f, 0.60f, 0f)
                MeshGeo.box(b, side * 0.39f, 1.46f, -0.16f, 0.115f, 0.11f, 0.12f, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
            }
            MeshGeo.box(b, 0f, 1.54f, -0.23f, 0.45f, 0.24f, 0.26f, 0.95f, 0.95f, 0.95f, 0.62f, 0f)
            MeshGeo.box(b, 0f, 1.80f, -0.23f, 0.58f, 0.36f, 0.30f, 0.96f, 0.96f, 0.96f, 0.60f, 0f)
            MeshGeo.cylinderY(b, 0f, 1.96f, -0.22f, 0.098f, 0.088f, 0.16f, 10, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
            buildWarriorFace(b, 0f, 2.25f, -0.21f, scarred = true, female = false)
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.27f
                MeshGeo.box(b, fx, 0.52f, -0.15f, 0.16f, 0.055f, 0.30f, 0.12f, 0.09f, 0.07f, 0.88f, 0f)
                MeshGeo.box(b, fx, 0.70f, -0.19f, 0.16f, 0.35f, 0.23f, 0.86f, 0.86f, 0.86f, 0.76f, 0f)
                // Iron-studded heavy bracers
                MeshGeo.box(b, side * 0.39f, 1.58f, -0.17f, 0.135f, 0.18f, 0.135f, 0.82f, 0.82f, 0.82f, 0.72f, 0.08f)
            }
            // Thick studded leather harness & massive waist belt
            MeshGeo.box(b, 0f, 1.72f, -0.23f, 0.59f, 0.38f, 0.31f, 0.84f, 0.84f, 0.84f, 0.74f, 0.06f)
            MeshGeo.box(b, 0f, 1.46f, -0.23f, 0.52f, 0.12f, 0.30f, 0.82f, 0.82f, 0.82f, 0.76f, 0.05f)
        }.build(attribs)

        val cloth = MeshBuilder(2048, 1024).also { b ->
            // Heavy woollen bear-fur shoulder mantle collar & kilt!
            MeshGeo.box(b, 0f, 1.94f, -0.23f, 0.68f, 0.14f, 0.36f, 0.88f, 0.82f, 0.76f, 0.96f, 0f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.34f, 1.93f, -0.23f, 0.16f, 0.11f, 0.18f, 10, 6, 0.86f, 0.80f, 0.72f, 0.96f, 0f)
            }
            MeshGeo.box(b, 0f, 1.24f, -0.23f, 0.48f, 0.38f, 0.28f, 0.92f, 0.92f, 0.92f, 0.90f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(4096, 2048).also { b ->
            // Iron Viking round shield strapped across back!
            MeshGeo.cylinderZ(b, 0f, 1.72f, -0.43f, 0.32f, 0.32f, 0.048f, 16, 0.46f, 0.28f, 0.16f, 0.72f, 0.08f)
            MeshGeo.cylinderZ(b, 0f, 1.72f, -0.46f, 0.09f, 0.07f, 0.045f, 10, 0.98f, 0.98f, 0.98f, 0.22f, 0.92f)
            // Forged studs on belt
            MeshGeo.box(b, 0f, 1.46f, -0.068f, 0.14f, 0.12f, 0.042f, 0.98f, 0.98f, 0.98f, 0.22f, 0.92f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.39f, 1.62f, -0.10f, 0.025f, 0.025f, 0.025f, 6, 4, 0.98f, 0.98f, 0.98f, 0.2f, 0.92f)
            }
        }.build(attribs)

        val hair = MeshBuilder(3072, 1536).also { b -> buildNorthernHairAndBeard(b, 0f, 2.25f, -0.21f) }.build(attribs)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, -0.34f, -0.04f, 0.54f, 0.68f, 0.048f, 0.88f, 0.82f, 0.74f, 0.96f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.88f, -0.38f)
    }

    private fun buildNorthernRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingBody(b, chestW = 0.54f, waistW = 0.44f, armScale = 1.16f, scarred = true, female = false)
        }.build(attribs)
        val armour = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingGear(b, widthScale = 1.14f)
        }.build(attribs)
        val cloth = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, 1.44f, -0.25f, 0.66f, 0.14f, 0.34f, 0.88f, 0.82f, 0.76f, 0.96f, 0f)
        }.build(attribs)
        val metal = MeshBuilder(2048, 1024).also { b ->
            // Iconic round Viking shield strapped on back facing chase camera!
            MeshGeo.cylinderZ(b, 0f, 1.24f, -0.44f, 0.31f, 0.31f, 0.048f, 16, 0.46f, 0.28f, 0.16f, 0.72f, 0.08f)
            MeshGeo.cylinderZ(b, 0f, 1.24f, -0.47f, 0.09f, 0.07f, 0.045f, 10, 0.98f, 0.98f, 0.98f, 0.22f, 0.92f)
        }.build(attribs)
        val hair = MeshBuilder(3072, 1536).also { b -> buildNorthernHairAndBeard(b, 0f, 1.67f, -0.10f) }.build(attribs)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, 0f, -0.06f, -0.24f, 0.50f, 0.044f, 0.48f, -0.20f, 0.88f, 0.82f, 0.74f, 0.96f, 0f)
        }.build(attribs)
        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.38f, -0.38f)
    }

    // ─── 3. FEMALE DESERT WARRIOR ──────────────────────────────────────────────
    private fun buildDesertStanding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(6144, 3072).also { b ->
            // Slender athletic hourglass silhouette
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.cylinderY(b, side * 0.19f, 0.84f, -0.22f, 0.062f, 0.078f, 0.22f, 10, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
                MeshGeo.cylinderY(b, side * 0.18f, 1.06f, -0.22f, 0.078f, 0.102f, 0.34f, 10, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
                MeshGeo.sphere(b, side * 0.25f, 1.86f, -0.22f, 0.092f, 0.088f, 0.095f, 10, 8, 0.96f, 0.96f, 0.96f, 0.54f, 0f)
                MeshGeo.cylinderY(b, side * 0.27f, 1.56f, -0.18f, 0.056f, 0.068f, 0.30f, 10, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
            }
            MeshGeo.box(b, 0f, 1.42f, -0.23f, 0.32f, 0.16f, 0.22f, 0.94f, 0.94f, 0.94f, 0.58f, 0f)
            MeshGeo.box(b, 0f, 1.58f, -0.23f, 0.26f, 0.20f, 0.20f, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
            MeshGeo.box(b, 0f, 1.80f, -0.23f, 0.38f, 0.26f, 0.24f, 0.96f, 0.96f, 0.96f, 0.56f, 0f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.095f, 1.80f, -0.105f, 0.098f, 0.092f, 0.085f, 10, 8, 0.96f, 0.96f, 0.96f, 0.54f, 0f)
            }
            MeshGeo.cylinderY(b, 0f, 1.94f, -0.22f, 0.068f, 0.062f, 0.17f, 10, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
            buildWarriorFace(b, 0f, 2.22f, -0.21f, scarred = false, female = true)
        }.build(attribs)

        val armour = MeshBuilder(4096, 2048).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.20f
                MeshGeo.box(b, fx, 0.51f, -0.15f, 0.125f, 0.045f, 0.26f, 0.14f, 0.10f, 0.08f, 0.84f, 0f)
                MeshGeo.box(b, fx, 0.68f, -0.20f, 0.128f, 0.34f, 0.18f, 0.88f, 0.88f, 0.88f, 0.68f, 0f)
            }
            // Fitted desert leather bodice & thigh wrap
            MeshGeo.box(b, 0f, 1.79f, -0.23f, 0.40f, 0.24f, 0.26f, 0.88f, 0.88f, 0.88f, 0.66f, 0.05f)
            MeshGeo.box(b, 0f, 1.44f, -0.23f, 0.36f, 0.085f, 0.24f, 0.86f, 0.86f, 0.86f, 0.68f, 0.05f)
        }.build(attribs)

        val cloth = MeshBuilder(4096, 2048).also { b ->
            // Draped turquoise/gold desert headscarf, hip wrap & flowing side skirt panels
            MeshGeo.cylinderY(b, 0f, 2.24f, -0.20f, 0.136f, 0.134f, 0.06f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            MeshGeo.box(b, 0f, 1.38f, -0.23f, 0.38f, 0.14f, 0.26f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.19f, 1.18f, -0.22f, 0.048f, 0.42f, 0.22f, 0.94f, 0.94f, 0.94f, 0.82f, 0f)
            }
            MeshGeo.box(b, 0f, 1.16f, -0.10f, 0.17f, 0.44f, 0.028f, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(3072, 1536).also { b ->
            // Asymmetric ornate gold/brass shoulder guard on RIGHT shoulder + cuffs + curved scimitar sheath!
            MeshGeo.sphere(b, 0.27f, 1.90f, -0.22f, 0.125f, 0.095f, 0.135f, 12, 8, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.box(b, 0f, 1.44f, -0.098f, 0.095f, 0.082f, 0.036f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            // Gold arm cuffs & ponytail ring
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.cylinderY(b, side * 0.27f, 1.62f, -0.18f, 0.068f, 0.068f, 0.04f, 10, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            }
            MeshGeo.cylinderY(b, 0f, 2.24f, -0.37f, 0.048f, 0.048f, 0.042f, 10, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            // Curved scimitar scabbard at left hip
            MeshGeo.rotatedBoxX(b, -0.23f, 1.24f, -0.32f, 0.042f, 0.12f, 0.68f, -0.32f, 0.98f, 0.98f, 0.98f, 0.20f, 0.92f)
        }.build(attribs)

        val hair = MeshBuilder(2048, 1024).also { b -> buildDesertHair(b, 0f, 2.22f, -0.21f) }.build(attribs)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, -0.32f, -0.04f, 0.26f, 0.66f, 0.030f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.46f, -0.36f)
    }

    private fun buildDesertRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingBody(b, chestW = 0.38f, waistW = 0.28f, armScale = 0.86f, scarred = false, female = true)
        }.build(attribs)
        val armour = MeshBuilder(4096, 2048).also { b ->
            buildCommonRidingGear(b, widthScale = 0.88f)
        }.build(attribs)
        val cloth = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.cylinderY(b, 0f, 1.70f, -0.10f, 0.132f, 0.130f, 0.055f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            MeshGeo.box(b, 0f, 0.92f, -0.33f, 0.38f, 0.12f, 0.26f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
        }.build(attribs)
        val metal = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.sphere(b, 0.28f, 1.43f, -0.22f, 0.125f, 0.095f, 0.135f, 12, 8, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.rotatedBoxX(b, -0.25f, 1.06f, -0.44f, 0.042f, 0.09f, 0.62f, -0.22f, 0.98f, 0.98f, 0.98f, 0.20f, 0.92f)
        }.build(attribs)
        val hair = MeshBuilder(2048, 1024).also { b -> buildDesertHair(b, 0f, 1.67f, -0.10f) }.build(attribs)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, 0f, -0.05f, -0.30f, 0.24f, 0.028f, 0.62f, -0.16f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
        }.build(attribs)
        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 0.96f, -0.44f)
    }

    // ─── Shared Anatomical Helpers ─────────────────────────────────────────────
    private fun buildCommonRidingBody(
        b: MeshBuilder, chestW: Float, waistW: Float, armScale: Float, scarred: Boolean, female: Boolean
    ) {
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, side * 0.34f, 0.65f, -0.34f, 0.125f, 0.30f, 0.14f, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
            MeshGeo.sphere(b, side * 0.30f, 0.78f, -0.14f, 0.085f, 0.085f, 0.09f, 8, 6, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
            MeshGeo.box(b, side * 0.24f, 0.80f, -0.16f, 0.17f, 0.18f, 0.44f, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
        }
        MeshGeo.box(b, 0f, 0.89f, -0.32f, waistW * 1.15f, 0.17f, 0.25f, 0.92f, 0.92f, 0.92f, 0.64f, 0f)
        MeshGeo.box(b, 0f, 1.19f, -0.26f, chestW, 0.50f, 0.27f, 0.96f, 0.96f, 0.96f, 0.60f, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.sphere(b, side * 0.28f, 1.38f, -0.20f, 0.105f * armScale, 0.10f * armScale, 0.11f * armScale, 10, 8, 0.96f, 0.96f, 0.96f, 0.58f, 0f)
            MeshGeo.box(b, side * 0.33f, 1.28f, -0.02f, 0.11f * armScale, 0.11f * armScale, 0.34f, 0.95f, 0.95f, 0.95f, 0.60f, 0f)
            MeshGeo.box(b, side * 0.38f, 1.15f, 0.22f, 0.095f * armScale, 0.095f * armScale, 0.28f, 0.95f, 0.95f, 0.95f, 0.60f, 0f)
            MeshGeo.box(b, side * 0.40f, 1.10f, 0.37f, 0.095f, 0.080f, 0.11f, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
        }
        MeshGeo.cylinderY(b, 0f, 1.44f, -0.17f, 0.082f, 0.072f, 0.16f, 10, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
        buildWarriorFace(b, 0f, 1.67f, -0.10f, scarred = scarred, female = female)
    }

    private fun buildCommonRidingGear(b: MeshBuilder, widthScale: Float) {
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, side * 0.35f, 0.48f, -0.42f, 0.135f * widthScale, 0.10f, 0.26f, 0.86f, 0.86f, 0.86f, 0.72f, 0f)
            MeshGeo.box(b, side * 0.39f, 1.13f, 0.26f, 0.105f, 0.105f, 0.18f, 0.88f, 0.88f, 0.88f, 0.70f, 0.06f)
        }
        MeshGeo.box(b, 0f, 0.96f, -0.32f, 0.44f * widthScale, 0.09f, 0.28f, 0.86f, 0.86f, 0.86f, 0.74f, 0.04f)
        MeshGeo.box(b, 0f, 1.20f, -0.26f, 0.46f * widthScale, 0.46f, 0.28f, 0.84f, 0.84f, 0.84f, 0.74f, 0.04f)
    }

    private fun buildWarriorFace(b: MeshBuilder, cx: Float, cy: Float, cz: Float, scarred: Boolean, female: Boolean) {
        val w = if (female) 0.118f else 0.128f
        MeshGeo.sphere(b, cx, cy, cz, w, 0.148f, 0.134f, 14, 10, 0.95f, 0.95f, 0.95f, 0.58f, 0f)
        MeshGeo.box(b, cx, cy - 0.074f, cz + 0.045f, if (female) 0.125f else 0.15f, 0.108f, 0.135f, 0.92f, 0.92f, 0.92f, 0.60f, 0f)
        MeshGeo.box(b, cx, cy + 0.005f, cz + 0.130f, 0.030f, 0.060f, 0.034f, 0.94f, 0.94f, 0.94f, 0.58f, 0f)
        MeshGeo.box(b, cx, cy - 0.058f, cz + 0.115f, 0.058f, 0.015f, 0.018f, if (female) 0.68f else 0.36f, 0.24f, 0.24f, 0.56f, 0f)
        MeshGeo.sphere(b, cx + 0.044f, cy + 0.028f, cz + 0.120f, 0.016f, 0.014f, 0.012f, 8, 6, 0.12f, 0.14f, 0.16f, 0.12f, 0.1f)
        MeshGeo.sphere(b, cx - 0.044f, cy + 0.028f, cz + 0.120f, 0.016f, 0.014f, 0.012f, 8, 6, 0.12f, 0.14f, 0.16f, 0.12f, 0.1f)
        if (scarred) {
            MeshGeo.box(b, cx + 0.046f, cy + 0.016f, cz + 0.126f, 0.011f, 0.082f, 0.012f, 0.28f, 0.14f, 0.14f, 0.72f, 0f)
        }
    }

    private fun buildFingeredHand(b: MeshBuilder, hx: Float, hy: Float, hz: Float, dir: Float) {
        MeshGeo.box(b, hx, hy, hz, 0.105f, 0.085f, 0.095f, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
        for (fi in 0..3) {
            MeshGeo.box(b, hx + dir * 0.042f, hy - 0.028f + fi * 0.020f, hz - 0.032f, 0.048f, 0.016f, 0.036f, 0.90f, 0.90f, 0.90f, 0.64f, 0f)
        }
    }

    private fun buildVeteranHair(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        MeshGeo.sphere(b, cx, cy + 0.082f, cz - 0.025f, 0.138f, 0.108f, 0.155f, 12, 8, 0.96f, 0.96f, 0.96f, 0.66f, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, cx + side * 0.115f, cy + 0.03f, cz - 0.03f, 0.055f, 0.13f, 0.16f, 0.92f, 0.92f, 0.92f, 0.68f, 0f)
            MeshGeo.box(b, cx + side * 0.046f, cy + 0.052f, cz + 0.118f, 0.048f, 0.016f, 0.022f, 0.88f, 0.88f, 0.88f, 0.72f, 0f)
        }
        MeshGeo.box(b, cx, cy - 0.03f, cz - 0.175f, 0.11f, 0.18f, 0.075f, 0.90f, 0.90f, 0.90f, 0.68f, 0f)
    }

    private fun buildNorthernHairAndBeard(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        MeshGeo.sphere(b, cx, cy + 0.088f, cz - 0.02f, 0.145f, 0.112f, 0.158f, 12, 8, 0.95f, 0.95f, 0.95f, 0.72f, 0f)
        MeshGeo.box(b, cx, cy - 0.04f, cz - 0.16f, 0.19f, 0.22f, 0.09f, 0.92f, 0.92f, 0.92f, 0.74f, 0f)
        MeshGeo.box(b, cx, cy - 0.105f, cz + 0.078f, 0.165f, 0.155f, 0.115f, 0.96f, 0.96f, 0.96f, 0.76f, 0f)
        MeshGeo.box(b, cx, cy - 0.042f, cz + 0.128f, 0.105f, 0.030f, 0.032f, 0.94f, 0.94f, 0.94f, 0.76f, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, cx + side * 0.055f, cy - 0.205f, cz + 0.095f, 0.044f, 0.09f, 0.042f, 0.90f, 0.90f, 0.90f, 0.74f, 0f)
            MeshGeo.box(b, cx + side * 0.046f, cy + 0.054f, cz + 0.118f, 0.052f, 0.020f, 0.022f, 0.90f, 0.90f, 0.90f, 0.76f, 0f)
            MeshGeo.box(b, cx + side * 0.122f, cy + 0.00f, cz - 0.01f, 0.052f, 0.18f, 0.15f, 0.92f, 0.92f, 0.92f, 0.74f, 0f)
        }
    }

    private fun buildDesertHair(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        MeshGeo.sphere(b, cx, cy + 0.076f, cz - 0.015f, 0.136f, 0.108f, 0.148f, 12, 8, 0.96f, 0.96f, 0.96f, 0.56f, 0.05f)
        for (side in floatArrayOf(-1f, 1f)) {
            MeshGeo.box(b, cx + side * 0.116f, cy - 0.01f, cz + 0.045f, 0.040f, 0.18f, 0.075f, 0.92f, 0.92f, 0.92f, 0.58f, 0.04f)
            MeshGeo.box(b, cx + side * 0.045f, cy + 0.052f, cz + 0.120f, 0.042f, 0.011f, 0.018f, 0.86f, 0.86f, 0.86f, 0.64f, 0f)
        }
        MeshGeo.box(b, cx, cy + 0.06f, cz - 0.165f, 0.088f, 0.088f, 0.095f, 0.94f, 0.94f, 0.94f, 0.58f, 0.05f)
        MeshGeo.box(b, cx, cy - 0.08f, cz - 0.215f, 0.078f, 0.24f, 0.072f, 0.92f, 0.92f, 0.92f, 0.60f, 0.04f)
        MeshGeo.box(b, cx, cy - 0.24f, cz - 0.245f, 0.056f, 0.14f, 0.052f, 0.90f, 0.90f, 0.90f, 0.62f, 0.04f)
    }
}
