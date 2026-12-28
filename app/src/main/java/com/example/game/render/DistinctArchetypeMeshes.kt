package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Complete independently modeled 3D pose set for a single character archetype.
 * Each archetype gets its own body silhouette, face/mask/helm, hair, outfit/armour,
 * metal trim, fixed accessories, and an animated secondary mesh pivoted around (pivotX, pivotY, pivotZ).
 */
class ArchetypePoseMeshes(
    val skin: GpuMesh,
    val armour: GpuMesh,
    val cloth: GpuMesh,
    val metal: GpuMesh,
    val hair: GpuMesh,
    val swingCloth: GpuMesh?,
    val swingPivotX: Float = 0f,
    val swingPivotY: Float = 0f,
    val swingPivotZ: Float = 0f
) {
    fun release() {
        skin.release()
        armour.release()
        cloth.release()
        metal.release()
        hair.release()
        swingCloth?.release()
    }
}

/**
 * Dedicated separate 3D models for:
 * - NINJA: compact agile shinobi, cloth face mask + narrow eyes, forehead plate, wrapped limbs,
 *   crossed katana + scabbard over shoulder, fluttering twin crimson scarf tails.
 * - KNIGHT: tall broad plated knight, visored medieval great-helm + crest plume, articulated flared
 *   pauldrons, armored gauntlets/greaves, gilded cross chest trim, sweeping royal cape.
 * - STREET_RACER: sporty female street racer, expressive face, chunky racing goggles on brow,
 *   headset/ear-cuffs, asymmetric cropped tech jacket with stripes, fingerless gloves, chunky sneakers,
 *   animated cyan side-ponytail & jacket ribbon.
 */
object DistinctArchetypeMeshes {
    private val attribs = intArrayOf(3, 3, 2, 4, 1)

    // ─── NINJA (STANDING & RIDING) ──────────────────────────────────────────────
    fun buildNinjaStanding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            // Narrow exposed forehead/eye strip + neck + compact agile forearms/hands
            MeshGeo.sphere(b, 0f, 2.18f, -0.20f, 0.118f, 0.132f, 0.125f, 12, 8, 0.94f, 0.94f, 0.94f, 0.58f, 0f)
            // Narrow intense eyes peering over mask
            MeshGeo.box(b, 0.044f, 2.195f, -0.082f, 0.036f, 0.015f, 0.014f, 0.10f, 0.12f, 0.15f, 0.18f, 0.1f)
            MeshGeo.box(b, -0.044f, 2.195f, -0.082f, 0.036f, 0.015f, 0.014f, 0.10f, 0.12f, 0.15f, 0.18f, 0.1f)
            MeshGeo.box(b, 0.044f, 2.195f, -0.075f, 0.012f, 0.008f, 0.008f, 0.92f, 0.96f, 0.98f, 0.1f, 0f)
            MeshGeo.box(b, -0.044f, 2.195f, -0.075f, 0.012f, 0.008f, 0.008f, 0.92f, 0.96f, 0.98f, 0.1f, 0f)
            MeshGeo.cylinderY(b, 0f, 1.88f, -0.21f, 0.068f, 0.062f, 0.17f, 10, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
            // Ready martial fists
            MeshGeo.box(b, -0.24f, 1.46f, -0.02f, 0.09f, 0.08f, 0.09f, 0.90f, 0.90f, 0.90f, 0.62f, 0f)
            MeshGeo.box(b, 0.28f, 1.62f, -0.06f, 0.09f, 0.08f, 0.09f, 0.90f, 0.90f, 0.90f, 0.62f, 0f)
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            // Agile coiled legs with wrapped shin bindings & tabi boots
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.26f
                MeshGeo.box(b, fx, 0.50f, -0.15f, 0.115f, 0.045f, 0.25f, 0.12f, 0.12f, 0.14f, 0.85f, 0f)
                MeshGeo.box(b, fx, 0.68f, -0.21f, 0.118f, 0.34f, 0.135f, 0.84f, 0.84f, 0.84f, 0.78f, 0f)
                MeshGeo.cylinderY(b, side * 0.21f, 0.84f, -0.21f, 0.072f, 0.092f, 0.44f, 10, 0.86f, 0.86f, 0.86f, 0.80f, 0f)
                // Fitted shin guards
                MeshGeo.box(b, fx, 0.72f, -0.13f, 0.085f, 0.24f, 0.032f, 0.56f, 0.56f, 0.58f, 0.48f, 0.2f)
            }
            // Lean shinobi sleeveless vest & wrapped shoulder sleeves
            MeshGeo.box(b, 0f, 1.38f, -0.22f, 0.34f, 0.24f, 0.21f, 0.82f, 0.82f, 0.82f, 0.82f, 0f)
            MeshGeo.box(b, 0f, 1.66f, -0.21f, 0.40f, 0.38f, 0.22f, 0.88f, 0.88f, 0.88f, 0.76f, 0f)
            // Angled martial arms
            MeshGeo.rotatedBoxX(b, -0.24f, 1.63f, -0.14f, 0.095f, 0.34f, 0.095f, 0.52f, 0.84f, 0.84f, 0.84f, 0.78f, 0f)
            MeshGeo.rotatedBoxX(b, 0.26f, 1.72f, -0.15f, 0.095f, 0.30f, 0.095f, 0.82f, 0.84f, 0.84f, 0.84f, 0.78f, 0f)
            // Wrapped forearm bracers & cowl hood
            MeshGeo.box(b, -0.24f, 1.50f, -0.06f, 0.10f, 0.14f, 0.11f, 0.74f, 0.74f, 0.74f, 0.72f, 0.08f)
            MeshGeo.box(b, 0.27f, 1.64f, -0.09f, 0.10f, 0.14f, 0.11f, 0.74f, 0.74f, 0.74f, 0.72f, 0.08f)
            // Fitted ninja mask covering nose, cheeks & chin
            MeshGeo.box(b, 0f, 2.09f, -0.135f, 0.215f, 0.155f, 0.175f, 0.78f, 0.78f, 0.78f, 0.84f, 0f)
            MeshGeo.sphere(b, 0f, 2.18f, -0.24f, 0.128f, 0.140f, 0.110f, 10, 8, 0.76f, 0.76f, 0.76f, 0.84f, 0f)
        }.build(attribs)

        val cloth = MeshBuilder(4096, 2048).also { b ->
            // Tight crimson collar scarf + waist sash + diagonal knot
            MeshGeo.cylinderY(b, 0f, 1.88f, -0.21f, 0.145f, 0.135f, 0.13f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            MeshGeo.box(b, 0f, 1.41f, -0.22f, 0.37f, 0.10f, 0.23f, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            // Shinobi leg wrap strips & hanging sash panel
            MeshGeo.box(b, -0.08f, 1.18f, -0.10f, 0.10f, 0.34f, 0.025f, 0.92f, 0.92f, 0.92f, 0.84f, 0f)
            MeshGeo.box(b, 0.08f, 1.24f, -0.34f, 0.11f, 0.26f, 0.025f, 0.92f, 0.92f, 0.92f, 0.84f, 0f)
            // Headband cloth ribbon around forehead
            MeshGeo.cylinderY(b, 0f, 2.23f, -0.205f, 0.132f, 0.132f, 0.048f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(4096, 2048).also { b ->
            // Forehead shinobi steel plate
            MeshGeo.box(b, 0f, 2.255f, -0.078f, 0.135f, 0.046f, 0.020f, 0.98f, 0.98f, 0.98f, 0.18f, 0.94f)
            // Diagonal katana scabbard + hilt peeking over right shoulder!
            MeshGeo.rotatedBoxZ(b, 0.02f, 1.72f, -0.37f, 0.048f, 0.92f, 0.036f, -0.52f, 0.22f, 0.22f, 0.26f, 0.32f, 0.65f)
            MeshGeo.rotatedBoxZ(b, 0.28f, 2.13f, -0.37f, 0.12f, 0.024f, 0.068f, -0.52f, 0.98f, 0.98f, 0.98f, 0.18f, 0.95f)
            MeshGeo.rotatedBoxZ(b, 0.36f, 2.26f, -0.37f, 0.036f, 0.26f, 0.036f, -0.52f, 0.92f, 0.24f, 0.24f, 0.65f, 0.1f)
            // Kunai pouches / throwing blades on chest strap
            for (i in 0..2) {
                MeshGeo.box(b, -0.10f + i * 0.06f, 1.66f - i * 0.05f, -0.095f, 0.028f, 0.11f, 0.024f, 0.98f, 0.98f, 0.98f, 0.20f, 0.92f)
            }
        }.build(attribs)

        val hair = MeshBuilder(2048, 1024).also { b ->
            // Spiky swept dark ninja hair tuft above headband
            for (i in -2..2) {
                MeshGeo.rotatedBoxX(b, i * 0.046f, 2.34f, -0.23f, 0.052f, 0.11f, 0.09f, -0.42f - (i % 2) * 0.15f, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
            }
            MeshGeo.sphere(b, 0f, 2.27f, -0.22f, 0.13f, 0.08f, 0.13f, 10, 6, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
        }.build(attribs)

        // Fluttering twin scarf tails pivoted at upper back collar (0, 1.92, -0.32)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, -0.07f, -0.26f, -0.14f, 0.09f, 0.56f, 0.024f, 0.42f, 0.98f, 0.98f, 0.98f, 0.80f, 0f)
            MeshGeo.rotatedBoxX(b, 0.07f, -0.31f, -0.18f, 0.08f, 0.66f, 0.022f, 0.52f, 0.92f, 0.92f, 0.92f, 0.82f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.92f, -0.32f)
    }

    fun buildNinjaRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            MeshGeo.sphere(b, 0f, 1.60f, -0.06f, 0.116f, 0.130f, 0.122f, 12, 8, 0.94f, 0.94f, 0.94f, 0.58f, 0f)
            MeshGeo.box(b, 0.042f, 1.615f, 0.056f, 0.034f, 0.015f, 0.014f, 0.10f, 0.12f, 0.15f, 0.18f, 0.1f)
            MeshGeo.box(b, -0.042f, 1.615f, 0.056f, 0.034f, 0.015f, 0.014f, 0.10f, 0.12f, 0.15f, 0.18f, 0.1f)
            MeshGeo.cylinderY(b, 0f, 1.38f, -0.14f, 0.068f, 0.062f, 0.16f, 10, 0.92f, 0.92f, 0.92f, 0.62f, 0f)
            // Gripping hands locked on handlebar
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.40f, 1.10f, 0.37f, 0.088f, 0.075f, 0.10f, 0.90f, 0.90f, 0.90f, 0.62f, 0f)
            }
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.34f, 0.60f, -0.34f, 0.11f, 0.28f, 0.13f, 0.84f, 0.84f, 0.84f, 0.78f, 0f)
                MeshGeo.box(b, side * 0.24f, 0.78f, -0.16f, 0.155f, 0.16f, 0.44f, 0.86f, 0.86f, 0.86f, 0.80f, 0f)
                MeshGeo.box(b, side * 0.35f, 0.47f, -0.42f, 0.118f, 0.085f, 0.24f, 0.12f, 0.12f, 0.14f, 0.86f, 0f)
                // Low aggressive arms reaching forward
                MeshGeo.box(b, side * 0.31f, 1.24f, -0.02f, 0.095f, 0.095f, 0.32f, 0.84f, 0.84f, 0.84f, 0.78f, 0f)
                MeshGeo.box(b, side * 0.37f, 1.14f, 0.22f, 0.088f, 0.088f, 0.28f, 0.78f, 0.78f, 0.78f, 0.74f, 0.06f)
            }
            // Low tucked aerodynamic shinobi torso
            MeshGeo.box(b, 0f, 0.86f, -0.32f, 0.36f, 0.16f, 0.24f, 0.84f, 0.84f, 0.84f, 0.82f, 0f)
            MeshGeo.rotatedBoxX(b, 0f, 1.16f, -0.22f, 0.40f, 0.48f, 0.23f, 0.24f, 0.88f, 0.88f, 0.88f, 0.76f, 0f)
            MeshGeo.box(b, 0f, 1.52f, -0.01f, 0.21f, 0.14f, 0.16f, 0.78f, 0.78f, 0.78f, 0.84f, 0f)
            MeshGeo.sphere(b, 0f, 1.60f, -0.10f, 0.125f, 0.135f, 0.105f, 10, 8, 0.76f, 0.76f, 0.76f, 0.84f, 0f)
        }.build(attribs)

        val cloth = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.cylinderY(b, 0f, 1.38f, -0.14f, 0.145f, 0.135f, 0.12f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            MeshGeo.box(b, 0f, 0.92f, -0.32f, 0.39f, 0.09f, 0.26f, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
            MeshGeo.cylinderY(b, 0f, 1.65f, -0.06f, 0.128f, 0.128f, 0.044f, 12, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.box(b, 0f, 1.67f, 0.065f, 0.13f, 0.042f, 0.018f, 0.98f, 0.98f, 0.98f, 0.18f, 0.94f)
            // Katana across crouched back clearly visible in chase camera!
            MeshGeo.rotatedBoxZ(b, 0.02f, 1.24f, -0.38f, 0.048f, 0.88f, 0.036f, -0.68f, 0.22f, 0.22f, 0.26f, 0.32f, 0.65f)
            MeshGeo.rotatedBoxZ(b, 0.34f, 1.54f, -0.38f, 0.12f, 0.024f, 0.068f, -0.68f, 0.98f, 0.98f, 0.98f, 0.18f, 0.95f)
            MeshGeo.rotatedBoxZ(b, 0.44f, 1.64f, -0.38f, 0.036f, 0.24f, 0.036f, -0.68f, 0.92f, 0.24f, 0.24f, 0.65f, 0.1f)
        }.build(attribs)

        val hair = MeshBuilder(1024, 512).also { b ->
            for (i in -2..2) {
                MeshGeo.rotatedBoxX(b, i * 0.045f, 1.74f, -0.10f, 0.052f, 0.11f, 0.085f, -0.62f, 0.94f, 0.94f, 0.94f, 0.62f, 0f)
            }
        }.build(attribs)

        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, -0.07f, -0.06f, -0.34f, 0.095f, 0.024f, 0.68f, -0.12f, 0.98f, 0.98f, 0.98f, 0.80f, 0f)
            MeshGeo.rotatedBoxX(b, 0.08f, -0.04f, -0.40f, 0.082f, 0.022f, 0.80f, -0.08f, 0.92f, 0.92f, 0.92f, 0.82f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.42f, -0.26f)
    }

    // ─── KNIGHT (STANDING & RIDING) ─────────────────────────────────────────────
    fun buildKnightStanding(): ArchetypePoseMeshes {
        // Knight is fully armoured — only subtle neck gorget shadow under visor
        val skin = MeshBuilder(1024, 512).also { b ->
            MeshGeo.cylinderY(b, 0f, 1.94f, -0.22f, 0.088f, 0.082f, 0.12f, 10, 0.24f, 0.22f, 0.22f, 0.86f, 0f)
        }.build(attribs)

        val armour = MeshBuilder(8192, 4096).also { b ->
            // Heavy armored sabatons, greaves, knee cops & cuisses
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.26f
                MeshGeo.box(b, fx, 0.52f, -0.14f, 0.16f, 0.08f, 0.30f, 0.88f, 0.88f, 0.88f, 0.24f, 0.88f)
                MeshGeo.box(b, fx, 0.78f, -0.21f, 0.165f, 0.44f, 0.18f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
                MeshGeo.sphere(b, fx, 1.02f, -0.18f, 0.10f, 0.09f, 0.11f, 10, 6, 0.95f, 0.95f, 0.95f, 0.18f, 0.92f)
                MeshGeo.cylinderY(b, side * 0.21f, 1.02f, -0.22f, 0.105f, 0.122f, 0.38f, 10, 0.90f, 0.90f, 0.90f, 0.24f, 0.88f)
            }
            // Broad forged breastplate & layered faulds
            MeshGeo.box(b, 0f, 1.44f, -0.22f, 0.44f, 0.20f, 0.27f, 0.90f, 0.90f, 0.90f, 0.26f, 0.88f)
            MeshGeo.box(b, 0f, 1.76f, -0.22f, 0.54f, 0.44f, 0.31f, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            // Towering articulated shoulder pauldrons & armored vambraces/gauntlets
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.35f, 1.94f, -0.22f, 0.17f, 0.14f, 0.18f, 12, 8, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
                MeshGeo.box(b, side * 0.40f, 1.80f, -0.22f, 0.11f, 0.14f, 0.23f, 0.90f, 0.90f, 0.90f, 0.22f, 0.90f)
                MeshGeo.cylinderY(b, side * 0.37f, 1.38f, -0.20f, 0.088f, 0.102f, 0.36f, 10, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
                MeshGeo.box(b, side * 0.37f, 1.34f, -0.18f, 0.115f, 0.12f, 0.12f, 0.95f, 0.95f, 0.95f, 0.20f, 0.92f)
            }
            // Iconic visored medieval great-helm / sallet!
            MeshGeo.cylinderY(b, 0f, 2.04f, -0.21f, 0.148f, 0.142f, 0.32f, 14, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
            MeshGeo.sphere(b, 0f, 2.34f, -0.21f, 0.146f, 0.095f, 0.150f, 14, 8, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
            // Pointed snout visor & dark eye slit
            MeshGeo.box(b, 0f, 2.15f, -0.058f, 0.20f, 0.11f, 0.08f, 0.94f, 0.94f, 0.94f, 0.18f, 0.94f)
            MeshGeo.box(b, 0f, 2.21f, -0.025f, 0.175f, 0.026f, 0.028f, 0.08f, 0.09f, 0.11f, 0.45f, 0.2f)
        }.build(attribs)

        val cloth = MeshBuilder(2048, 1024).also { b ->
            // Royal heraldic surcoat tabard front & back
            MeshGeo.box(b, 0f, 1.30f, -0.07f, 0.26f, 0.44f, 0.030f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
            MeshGeo.box(b, 0f, 1.72f, -0.058f, 0.30f, 0.34f, 0.026f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
            MeshGeo.box(b, 0f, 1.24f, -0.37f, 0.34f, 0.48f, 0.030f, 0.92f, 0.92f, 0.92f, 0.82f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(4096, 2048).also { b ->
            // Gilded brass cross emblem on chest & visor rim
            MeshGeo.box(b, 0f, 1.72f, -0.042f, 0.055f, 0.28f, 0.020f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.box(b, 0f, 1.76f, -0.042f, 0.20f, 0.055f, 0.020f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.box(b, 0f, 2.24f, -0.052f, 0.21f, 0.020f, 0.045f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            // Gilded belt & pauldron ridges
            MeshGeo.box(b, 0f, 1.47f, -0.22f, 0.47f, 0.065f, 0.29f, 0.96f, 0.96f, 0.96f, 0.18f, 0.95f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.35f, 2.02f, -0.22f, 0.038f, 0.14f, 0.24f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            }
        }.build(attribs)

        // Sweeping crimson crest plume on top of helmet (tinted by hairR/G/B)
        val hair = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.box(b, 0f, 2.46f, -0.20f, 0.055f, 0.16f, 0.24f, 0.96f, 0.96f, 0.96f, 0.72f, 0f)
            MeshGeo.rotatedBoxX(b, 0f, 2.40f, -0.34f, 0.048f, 0.20f, 0.14f, 0.55f, 0.92f, 0.92f, 0.92f, 0.74f, 0f)
            MeshGeo.rotatedBoxX(b, 0f, 2.26f, -0.41f, 0.042f, 0.18f, 0.09f, 0.28f, 0.88f, 0.88f, 0.88f, 0.76f, 0f)
        }.build(attribs)

        // Flowing royal knight cape pivoted at upper shoulders (0, 1.94, -0.38)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, -0.54f, -0.05f, 0.54f, 1.12f, 0.036f, 0.96f, 0.96f, 0.96f, 0.82f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.94f, -0.38f)
    }

    fun buildKnightRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(512, 256).also { b ->
            MeshGeo.cylinderY(b, 0f, 1.44f, -0.17f, 0.088f, 0.082f, 0.12f, 10, 0.24f, 0.22f, 0.22f, 0.86f, 0f)
        }.build(attribs)

        val armour = MeshBuilder(8192, 4096).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.35f, 0.64f, -0.34f, 0.15f, 0.30f, 0.17f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
                MeshGeo.box(b, side * 0.25f, 0.80f, -0.16f, 0.19f, 0.19f, 0.46f, 0.90f, 0.90f, 0.90f, 0.24f, 0.88f)
                MeshGeo.box(b, side * 0.35f, 0.48f, -0.42f, 0.15f, 0.10f, 0.28f, 0.88f, 0.88f, 0.88f, 0.24f, 0.88f)
                MeshGeo.sphere(b, side * 0.33f, 1.45f, -0.22f, 0.165f, 0.135f, 0.175f, 12, 8, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
                MeshGeo.box(b, side * 0.34f, 1.28f, -0.02f, 0.125f, 0.125f, 0.35f, 0.92f, 0.92f, 0.92f, 0.22f, 0.90f)
                MeshGeo.box(b, side * 0.39f, 1.15f, 0.24f, 0.115f, 0.115f, 0.28f, 0.94f, 0.94f, 0.94f, 0.20f, 0.92f)
                MeshGeo.box(b, side * 0.40f, 1.10f, 0.37f, 0.105f, 0.09f, 0.12f, 0.95f, 0.95f, 0.95f, 0.20f, 0.92f)
            }
            MeshGeo.box(b, 0f, 0.91f, -0.32f, 0.44f, 0.18f, 0.27f, 0.90f, 0.90f, 0.90f, 0.26f, 0.88f)
            MeshGeo.box(b, 0f, 1.23f, -0.26f, 0.52f, 0.52f, 0.30f, 0.96f, 0.96f, 0.96f, 0.20f, 0.92f)
            MeshGeo.cylinderY(b, 0f, 1.54f, -0.10f, 0.145f, 0.140f, 0.30f, 14, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
            MeshGeo.sphere(b, 0f, 1.82f, -0.10f, 0.142f, 0.092f, 0.148f, 14, 8, 0.96f, 0.96f, 0.96f, 0.18f, 0.92f)
            MeshGeo.box(b, 0f, 1.66f, 0.052f, 0.19f, 0.10f, 0.075f, 0.94f, 0.94f, 0.94f, 0.18f, 0.94f)
            MeshGeo.box(b, 0f, 1.71f, 0.085f, 0.168f, 0.024f, 0.025f, 0.08f, 0.09f, 0.11f, 0.45f, 0.2f)
        }.build(attribs)

        val cloth = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, 0.90f, -0.45f, 0.34f, 0.22f, 0.10f, 0.94f, 0.94f, 0.94f, 0.80f, 0f)
        }.build(attribs)

        val metal = MeshBuilder(2048, 1024).also { b ->
            // Golden crest & back cross visible in chase view!
            MeshGeo.box(b, 0f, 1.24f, -0.42f, 0.06f, 0.36f, 0.022f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.box(b, 0f, 1.30f, -0.42f, 0.24f, 0.06f, 0.022f, 0.98f, 0.98f, 0.98f, 0.16f, 0.95f)
            MeshGeo.box(b, 0f, 0.96f, -0.32f, 0.48f, 0.065f, 0.30f, 0.96f, 0.96f, 0.96f, 0.18f, 0.95f)
        }.build(attribs)

        val hair = MeshBuilder(1024, 512).also { b ->
            MeshGeo.box(b, 0f, 1.94f, -0.10f, 0.055f, 0.15f, 0.24f, 0.96f, 0.96f, 0.96f, 0.72f, 0f)
            MeshGeo.rotatedBoxX(b, 0f, 1.88f, -0.25f, 0.048f, 0.18f, 0.14f, 0.65f, 0.92f, 0.92f, 0.92f, 0.74f, 0f)
        }.build(attribs)

        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, 0f, -0.16f, -0.48f, 0.50f, 0.036f, 0.98f, -0.24f, 0.96f, 0.96f, 0.96f, 0.80f, 0f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0f, 1.46f, -0.40f)
    }

    // ─── STREET RACER GIRL (STANDING & RIDING) ─────────────────────────────────
    fun buildStreetRacerStanding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(6144, 3072).also { b ->
            // Athletic compact female legs, bare midriff strip, expressive face & hands
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.cylinderY(b, side * 0.18f, 0.74f, -0.22f, 0.058f, 0.072f, 0.26f, 10, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
                MeshGeo.cylinderY(b, side * 0.17f, 1.00f, -0.22f, 0.072f, 0.095f, 0.28f, 10, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
            }
            MeshGeo.box(b, 0f, 1.49f, -0.22f, 0.27f, 0.12f, 0.19f, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
            MeshGeo.cylinderY(b, 0f, 1.88f, -0.21f, 0.064f, 0.058f, 0.16f, 10, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
            // Youthful expressive face
            MeshGeo.sphere(b, 0f, 2.17f, -0.20f, 0.118f, 0.136f, 0.124f, 14, 10, 0.96f, 0.96f, 0.96f, 0.54f, 0f)
            MeshGeo.box(b, 0f, 2.17f, -0.078f, 0.024f, 0.045f, 0.026f, 0.95f, 0.95f, 0.95f, 0.54f, 0f)
            MeshGeo.box(b, 0f, 2.115f, -0.088f, 0.054f, 0.015f, 0.016f, 0.78f, 0.34f, 0.38f, 0.42f, 0f)
            MeshGeo.sphere(b, 0.042f, 2.195f, -0.084f, 0.018f, 0.016f, 0.012f, 8, 6, 0.12f, 0.18f, 0.24f, 0.12f, 0.1f)
            MeshGeo.sphere(b, -0.042f, 2.195f, -0.084f, 0.018f, 0.016f, 0.012f, 8, 6, 0.12f, 0.18f, 0.24f, 0.12f, 0.1f)
            // Bare forearms & sporty hands on hips!
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.25f, 1.46f, -0.17f, 0.072f, 0.072f, 0.09f, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
            }
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            // Chunky street hi-top sneakers + dark athletic shorts
            for (side in floatArrayOf(-1f, 1f)) {
                val fx = side * 0.20f
                MeshGeo.box(b, fx, 0.51f, -0.15f, 0.13f, 0.065f, 0.26f, 0.96f, 0.96f, 0.96f, 0.42f, 0f) // White chunky sole
                MeshGeo.box(b, fx, 0.62f, -0.18f, 0.122f, 0.18f, 0.22f, 0.80f, 0.80f, 0.80f, 0.62f, 0f)
            }
            MeshGeo.box(b, 0f, 1.34f, -0.22f, 0.34f, 0.20f, 0.22f, 0.82f, 0.82f, 0.82f, 0.72f, 0f)
            // Cropped asymmetric tech-jacket with puffed racing sleeves
            MeshGeo.box(b, 0f, 1.72f, -0.22f, 0.38f, 0.34f, 0.24f, 0.86f, 0.86f, 0.86f, 0.48f, 0.12f)
            MeshGeo.cylinderY(b, 0f, 1.86f, -0.22f, 0.145f, 0.155f, 0.09f, 12, 0.82f, 0.82f, 0.82f, 0.52f, 0.08f) // High tech collar
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.24f, 1.82f, -0.22f, 0.095f, 0.09f, 0.10f, 10, 8, 0.88f, 0.88f, 0.88f, 0.46f, 0.12f)
                MeshGeo.rotatedBoxZ(b, side * 0.29f, 1.65f, -0.21f, 0.095f, 0.28f, 0.095f, side * -0.28f, 0.86f, 0.86f, 0.86f, 0.52f, 0.1f)
            }
        }.build(attribs)

        val cloth = MeshBuilder(2048, 1024).also { b ->
            // Vibrant racing jacket chevron stripes, collar trim & sneaker accents
            MeshGeo.box(b, 0f, 1.72f, -0.092f, 0.385f, 0.055f, 0.018f, 0.98f, 0.98f, 0.98f, 0.42f, 0.08f)
            MeshGeo.box(b, 0f, 1.62f, -0.092f, 0.385f, 0.036f, 0.018f, 0.96f, 0.96f, 0.96f, 0.42f, 0.08f)
            MeshGeo.box(b, 0f, 1.72f, -0.348f, 0.36f, 0.065f, 0.018f, 0.98f, 0.98f, 0.98f, 0.42f, 0.08f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.20f, 0.60f, -0.09f, 0.125f, 0.045f, 0.06f, 0.98f, 0.98f, 0.98f, 0.40f, 0.08f)
            }
        }.build(attribs)

        val metal = MeshBuilder(3072, 1536).also { b ->
            // Chunky street racing goggles perched on brow + glowing ear-cuff headset
            MeshGeo.box(b, 0f, 2.275f, -0.088f, 0.21f, 0.072f, 0.055f, 0.98f, 0.98f, 0.98f, 0.10f, 0.92f)
            MeshGeo.box(b, 0.052f, 2.275f, -0.056f, 0.075f, 0.050f, 0.016f, 0.16f, 0.92f, 0.98f, 0.08f, 0.85f)
            MeshGeo.box(b, -0.052f, 2.275f, -0.056f, 0.075f, 0.050f, 0.016f, 0.16f, 0.92f, 0.98f, 0.08f, 0.85f)
            // Street headset band & glowing ear-cuffs
            MeshGeo.cylinderY(b, 0f, 2.22f, -0.205f, 0.138f, 0.138f, 0.025f, 12, 0.96f, 0.96f, 0.96f, 0.16f, 0.90f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.136f, 2.17f, -0.20f, 0.036f, 0.052f, 0.052f, 10, 6, 0.98f, 0.98f, 0.98f, 0.12f, 0.92f)
            }
            // Front jacket zipper
            MeshGeo.box(b, 0f, 1.72f, -0.084f, 0.024f, 0.32f, 0.018f, 0.96f, 0.96f, 0.96f, 0.16f, 0.95f)
        }.build(attribs)

        // Sleek bob cut hair (tinted electric cyan / hairR/G/B)
        val hair = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.sphere(b, 0f, 2.23f, -0.22f, 0.132f, 0.118f, 0.140f, 12, 8, 0.96f, 0.96f, 0.96f, 0.42f, 0.12f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.105f, 2.14f, -0.14f, 0.045f, 0.18f, 0.10f, 0.94f, 0.94f, 0.94f, 0.44f, 0.12f)
            }
        }.build(attribs)

        // Bouncing dynamic side-ponytail pivoted at upper right back of head (0.11, 2.24, -0.29)
        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, 0.03f, -0.12f, -0.09f, 0.085f, 0.28f, 0.082f, 0.42f, 0.98f, 0.98f, 0.98f, 0.40f, 0.14f)
            MeshGeo.rotatedBoxX(b, 0.04f, -0.32f, -0.16f, 0.062f, 0.20f, 0.062f, 0.25f, 0.94f, 0.94f, 0.94f, 0.42f, 0.12f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0.10f, 2.24f, -0.29f)
    }

    fun buildStreetRacerRiding(): ArchetypePoseMeshes {
        val skin = MeshBuilder(4096, 2048).also { b ->
            MeshGeo.box(b, 0f, 1.02f, -0.28f, 0.28f, 0.12f, 0.20f, 0.95f, 0.95f, 0.95f, 0.56f, 0f)
            MeshGeo.cylinderY(b, 0f, 1.41f, -0.16f, 0.064f, 0.058f, 0.16f, 10, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
            MeshGeo.sphere(b, 0f, 1.64f, -0.09f, 0.116f, 0.132f, 0.122f, 12, 8, 0.96f, 0.96f, 0.96f, 0.54f, 0f)
            MeshGeo.sphere(b, 0.04f, 1.66f, 0.025f, 0.017f, 0.015f, 0.012f, 8, 6, 0.12f, 0.18f, 0.24f, 0.12f, 0.1f)
            MeshGeo.sphere(b, -0.04f, 1.66f, 0.025f, 0.017f, 0.015f, 0.012f, 8, 6, 0.12f, 0.18f, 0.24f, 0.12f, 0.1f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.40f, 1.10f, 0.37f, 0.088f, 0.075f, 0.10f, 0.94f, 0.94f, 0.94f, 0.56f, 0f)
            }
        }.build(attribs)

        val armour = MeshBuilder(6144, 3072).also { b ->
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.box(b, side * 0.33f, 0.62f, -0.34f, 0.11f, 0.28f, 0.13f, 0.82f, 0.82f, 0.82f, 0.62f, 0f)
                MeshGeo.box(b, side * 0.24f, 0.79f, -0.16f, 0.155f, 0.16f, 0.44f, 0.84f, 0.84f, 0.84f, 0.72f, 0f)
                MeshGeo.box(b, side * 0.34f, 0.47f, -0.42f, 0.125f, 0.088f, 0.26f, 0.96f, 0.96f, 0.96f, 0.42f, 0f)
                MeshGeo.box(b, side * 0.31f, 1.26f, -0.02f, 0.098f, 0.098f, 0.32f, 0.86f, 0.86f, 0.86f, 0.50f, 0.12f)
                MeshGeo.box(b, side * 0.37f, 1.14f, 0.22f, 0.088f, 0.088f, 0.28f, 0.84f, 0.84f, 0.84f, 0.54f, 0.1f)
            }
            MeshGeo.box(b, 0f, 0.89f, -0.32f, 0.36f, 0.17f, 0.24f, 0.82f, 0.82f, 0.82f, 0.72f, 0f)
            MeshGeo.box(b, 0f, 1.23f, -0.25f, 0.38f, 0.36f, 0.24f, 0.86f, 0.86f, 0.86f, 0.48f, 0.12f)
        }.build(attribs)

        val cloth = MeshBuilder(1024, 512).also { b ->
            // Bold neon racing stripes across jacket back visible to player!
            MeshGeo.box(b, 0f, 1.26f, -0.378f, 0.36f, 0.068f, 0.02f, 0.98f, 0.98f, 0.98f, 0.40f, 0.08f)
            MeshGeo.box(b, 0f, 1.16f, -0.378f, 0.32f, 0.042f, 0.02f, 0.96f, 0.96f, 0.96f, 0.40f, 0.08f)
        }.build(attribs)

        val metal = MeshBuilder(2048, 1024).also { b ->
            MeshGeo.box(b, 0f, 1.74f, 0.02f, 0.205f, 0.068f, 0.052f, 0.98f, 0.98f, 0.98f, 0.10f, 0.92f)
            for (side in floatArrayOf(-1f, 1f)) {
                MeshGeo.sphere(b, side * 0.132f, 1.64f, -0.09f, 0.036f, 0.050f, 0.050f, 10, 6, 0.98f, 0.98f, 0.98f, 0.12f, 0.92f)
            }
        }.build(attribs)

        val hair = MeshBuilder(1024, 512).also { b ->
            MeshGeo.sphere(b, 0f, 1.70f, -0.10f, 0.130f, 0.115f, 0.135f, 12, 8, 0.96f, 0.96f, 0.96f, 0.42f, 0.12f)
        }.build(attribs)

        val swing = MeshBuilder(1024, 512).also { b ->
            MeshGeo.rotatedBoxX(b, 0.03f, -0.02f, -0.22f, 0.082f, 0.082f, 0.42f, -0.18f, 0.98f, 0.98f, 0.98f, 0.40f, 0.14f)
            MeshGeo.rotatedBoxX(b, 0.04f, -0.06f, -0.46f, 0.062f, 0.062f, 0.24f, -0.22f, 0.94f, 0.94f, 0.94f, 0.42f, 0.12f)
        }.build(attribs)

        return ArchetypePoseMeshes(skin, armour, cloth, metal, hair, swing, 0.09f, 1.71f, -0.18f)
    }
}
