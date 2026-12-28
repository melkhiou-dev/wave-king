package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Photorealistic adult Pro Jet Ski Rider meshes (zero cartoon proportions, zero boxy cubes):
 * - ~1.76m natural 7.5-head athletic build, sculpted via smooth multi-ring lofted anatomy.
 * - Black matte neoprene wetsuit with visible raised flatlock seam lines & fabric UV mapping.
 * - Matte life vest with contoured chest/back buoyancy panels, padded shoulder harness,
 *   twin buckled waist straps, metallic quick-release buckles, and high-visibility
 *   retro-reflective safety strip across chest & back.
 * - Glossy full-face motorcycle-style racing helmet with aerodynamic chin guard, intake vents,
 *   rear ducktail spoiler, side visor pods, and a tightly curved mirror visor reflecting HDRI.
 * - Articulated riding arms (unit-Z upper arm & forearm + curled gripping glove) driven live
 *   by RiderRigMath.solveTwoBoneArm so hands stay physically locked onto the handlebars.
 *
 * Vertex layout: pos(3), normal(3), uv(2), colorRough(4), metallic(1) = 13 floats
 */
class ProRiderMeshes {
    // Riding pose (male & female natural athletic silhouettes)
    val rideWetsuitMale: GpuMesh
    val rideWetsuitFemale: GpuMesh
    val rideVest: GpuMesh
    val rideVestReflective: GpuMesh
    val rideGear: GpuMesh // Boots, knee/shin pads, buckles, straps

    // Articulated arm parts driven live by 2-bone IK to the handlebar grips
    val upperArmUnitMesh: GpuMesh
    val forearmUnitMesh: GpuMesh
    val gripGloveMesh: GpuMesh

    // Standing hero pose (main menu / character select / skins shop)
    val standWetsuitMale: GpuMesh
    val standWetsuitFemale: GpuMesh
    val standVest: GpuMesh
    val standVestReflective: GpuMesh
    val standGear: GpuMesh

    // Glossy full-face helmet, curved mirror visor & subtle face behind visor
    val rideHelmet: GpuMesh
    val rideVisor: GpuMesh
    val rideFace: GpuMesh
    val standHelmet: GpuMesh
    val standVisor: GpuMesh
    val standFace: GpuMesh

    init {
        val attribs = intArrayOf(3, 3, 2, 4, 1)

        rideWetsuitMale = MeshBuilder(12288, 6144).also { buildRideWetsuit(it, isFemale = false) }.build(attribs)
        rideWetsuitFemale = MeshBuilder(12288, 6144).also { buildRideWetsuit(it, isFemale = true) }.build(attribs)
        rideVest = MeshBuilder(6144, 3072).also { buildLifeVest(it, hipY = 0.90f, chestZ = -0.18f, leanForward = 0.14f) }.build(attribs)
        rideVestReflective = MeshBuilder(2048, 1024).also { buildVestReflectiveStrips(it, hipY = 0.90f, chestZ = -0.18f, leanForward = 0.14f) }.build(attribs)
        rideGear = MeshBuilder(6144, 3072).also { buildRideGear(it) }.build(attribs)

        upperArmUnitMesh = MeshBuilder(4096, 2048).also { buildUnitUpperArm(it) }.build(attribs)
        forearmUnitMesh = MeshBuilder(4096, 2048).also { buildUnitForearm(it) }.build(attribs)
        gripGloveMesh = MeshBuilder(4096, 2048).also { buildGripGlove(it) }.build(attribs)

        standWetsuitMale = MeshBuilder(14336, 7168).also { buildStandWetsuit(it, isFemale = false) }.build(attribs)
        standWetsuitFemale = MeshBuilder(14336, 7168).also { buildStandWetsuit(it, isFemale = true) }.build(attribs)
        standVest = MeshBuilder(6144, 3072).also { buildLifeVest(it, hipY = 1.43f, chestZ = -0.22f, leanForward = 0.0f) }.build(attribs)
        standVestReflective = MeshBuilder(2048, 1024).also { buildVestReflectiveStrips(it, hipY = 1.43f, chestZ = -0.22f, leanForward = 0.0f) }.build(attribs)
        standGear = MeshBuilder(6144, 3072).also { buildStandGear(it) }.build(attribs)

        // Helmet & curved visor coordinates tuned naturally to neck/shoulders in both poses
        rideHelmet = MeshBuilder(8192, 4096).also { buildFullFaceHelmet(it, 0f, 1.65f, -0.09f, pitchRad = 0.10f) }.build(attribs)
        rideVisor = MeshBuilder(4096, 2048).also { buildCurvedVisor(it, 0f, 1.65f, -0.09f, pitchRad = 0.10f) }.build(attribs)
        rideFace = MeshBuilder(3072, 1536).also { buildSubtleFace(it, 0f, 1.64f, -0.06f) }.build(attribs)

        standHelmet = MeshBuilder(8192, 4096).also { buildFullFaceHelmet(it, 0f, 2.21f, -0.21f, pitchRad = 0.0f) }.build(attribs)
        standVisor = MeshBuilder(4096, 2048).also { buildCurvedVisor(it, 0f, 2.21f, -0.21f, pitchRad = 0.0f) }.build(attribs)
        standFace = MeshBuilder(3072, 1536).also { buildSubtleFace(it, 0f, 2.20f, -0.18f) }.build(attribs)
    }

    fun release() {
        rideWetsuitMale.release()
        rideWetsuitFemale.release()
        rideVest.release()
        rideVestReflective.release()
        rideGear.release()
        upperArmUnitMesh.release()
        forearmUnitMesh.release()
        gripGloveMesh.release()
        standWetsuitMale.release()
        standWetsuitFemale.release()
        standVest.release()
        standVestReflective.release()
        standGear.release()
        rideHelmet.release()
        rideVisor.release()
        rideFace.release()
        standHelmet.release()
        standVisor.release()
        standFace.release()
    }

    // ─── RIDING POSE (Natural athletic crouch, arms solved separately via 2-bone IK) ───
    private fun buildRideWetsuit(b: MeshBuilder, isFemale: Boolean) {
        val neoR = 0.07f; val neoG = 0.08f; val neoB = 0.10f; val neoRough = 0.88f
        val stitchR = 0.22f; val stitchG = 0.25f; val stitchB = 0.29f; val stitchRough = 0.78f
        val shoulderW = if (isFemale) 0.21f else 0.245f
        val waistW = if (isFemale) 0.145f else 0.175f
        val hipW = if (isFemale) 0.185f else 0.182f

        // Smooth contoured torso (pelvis -> waist -> ribcage -> broad athletic shoulders -> neck gasket)
        val torsoRings = listOf(
            Ring(0f, 0.85f, -0.26f, hipW, 0.12f),
            Ring(0f, 0.99f, -0.24f, waistW, 0.115f),
            Ring(0f, 1.15f, -0.21f, waistW + 0.025f, 0.125f),
            Ring(0f, 1.32f, -0.18f, shoulderW * 0.90f, 0.132f),
            Ring(0f, 1.44f, -0.16f, shoulderW, 0.118f),
            Ring(0f, 1.50f, -0.14f, 0.105f, 0.088f),
            Ring(0f, 1.56f, -0.12f, 0.072f, 0.072f) // Snug neoprene collar gasket
        )
        loftRings(b, torsoRings, 14, neoR, neoG, neoB, neoRough, 0.0f, uvScale = 2.6f)

        // Visible raised flatlock wetsuit seam piping down torso flanks & collarbone yoke
        for (side in floatArrayOf(-1f, 1f)) {
            val seamPts = listOf(
                Triple(side * (hipW * 0.98f), 0.87f, -0.24f),
                Triple(side * (waistW * 0.98f), 1.00f, -0.22f),
                Triple(side * (waistW + 0.02f), 1.16f, -0.19f),
                Triple(side * (shoulderW * 0.88f), 1.33f, -0.16f),
                Triple(side * (shoulderW * 0.94f), 1.45f, -0.15f)
            )
            loftPolylineTube(b, seamPts, 0.0085f, 6, stitchR, stitchG, stitchB, stitchRough, 0.05f)
            // Front thigh panel flatlock stitching
            val legSeam = listOf(
                Triple(side * 0.25f, 0.92f, -0.18f),
                Triple(side * 0.30f, 0.88f, 0.03f),
                Triple(side * 0.34f, 0.78f, 0.19f),
                Triple(side * 0.35f, 0.56f, 0.01f)
            )
            loftPolylineTube(b, legSeam, 0.007f, 6, stitchR, stitchG, stitchB, stitchRough, 0.05f)
        }

        // Athletic shoulder deltoid caps framing the IK arm sockets
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(b, side * RiderRigMath.SHOULDER_HALF_W, RiderRigMath.SHOULDER_LOCAL_Y, RiderRigMath.SHOULDER_LOCAL_Z, 0.072f, 0.068f, 0.072f, 10, 8, neoR, neoG, neoB, neoRough, 0f)
        }

        // Bent legs straddling the saddle cleanly with natural thigh & calf muscular taper
        for (side in floatArrayOf(-1f, 1f)) {
            val thighPts = listOf(
                Triple(side * 0.145f, 0.88f, -0.23f),
                Triple(side * 0.245f, 0.85f, -0.02f),
                Triple(side * 0.305f, 0.78f, 0.17f)
            )
            loftTaperedLimb(b, thighPts, floatArrayOf(0.092f, 0.082f, 0.066f), 12, neoR, neoG, neoB, neoRough, 0f)

            val calfPts = listOf(
                Triple(side * 0.305f, 0.78f, 0.17f),
                Triple(side * 0.330f, 0.67f, 0.06f),
                Triple(side * 0.345f, 0.54f, -0.10f)
            )
            loftTaperedLimb(b, calfPts, floatArrayOf(0.064f, 0.060f, 0.048f), 12, neoR, neoG, neoB, neoRough, 0f)

            // Contoured matte rubber knee pad reinforcing the wetsuit
            ellipsoid(b, side * 0.312f, 0.775f, 0.185f, 0.056f, 0.066f, 0.042f, 10, 8, 0.15f, 0.16f, 0.18f, 0.62f, 0.05f)
        }
    }

    private fun buildRideGear(b: MeshBuilder) {
        val bootR = 0.06f; val bootG = 0.07f; val bootB = 0.08f
        val soleR = 0.14f; val soleG = 0.15f; val soleB = 0.17f
        val metalR = 0.26f; val metalG = 0.28f; val metalB = 0.32f
        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 0.35f
            // Molded ankle boot cuff & heel
            val cuff = listOf(
                Ring(fx, 0.44f, -0.22f, 0.060f, 0.068f),
                Ring(fx, 0.53f, -0.16f, 0.056f, 0.062f),
                Ring(fx, 0.60f, -0.10f, 0.058f, 0.062f)
            )
            loftRings(b, cuff, 12, bootR, bootG, bootB, 0.64f, 0.05f)
            // Contoured forefoot & toe box planted in footwell
            ellipsoid(b, fx, 0.445f, -0.34f, 0.066f, 0.048f, 0.155f, 10, 8, bootR, bootG, bootB, 0.60f, 0.06f)
            // Molded textured rubber sole
            ellipsoid(b, fx, 0.415f, -0.33f, 0.070f, 0.020f, 0.160f, 10, 6, soleR, soleG, soleB, 0.88f, 0f)
            // Ankle strap & brushed buckle
            ellipsoid(b, fx + side * 0.052f, 0.515f, -0.16f, 0.015f, 0.018f, 0.028f, 6, 6, metalR, metalG, metalB, 0.28f, 0.88f)
        }
        // Waist harness quick-release buckles (front)
        for (yb in floatArrayOf(1.06f, 1.18f)) {
            ellipsoid(b, -0.05f, yb, -0.052f, 0.028f, 0.020f, 0.016f, 6, 6, metalR, metalG, metalB, 0.28f, 0.85f)
            ellipsoid(b,  0.05f, yb, -0.052f, 0.028f, 0.020f, 0.016f, 6, 6, metalR, metalG, metalB, 0.28f, 0.85f)
        }
    }

    // ─── STANDING HERO POSE (Menu, Character Select, Shop — Arms Crossed Confidently) ───
    private fun buildStandWetsuit(b: MeshBuilder, isFemale: Boolean) {
        val neoR = 0.07f; val neoG = 0.08f; val neoB = 0.10f; val neoRough = 0.88f
        val stitchR = 0.22f; val stitchG = 0.25f; val stitchB = 0.29f; val stitchRough = 0.78f
        val shoulderW = if (isFemale) 0.21f else 0.25f
        val waistW = if (isFemale) 0.145f else 0.175f
        val hipW = if (isFemale) 0.19f else 0.185f

        val torsoRings = listOf(
            Ring(0f, 1.38f, -0.22f, hipW, 0.125f),
            Ring(0f, 1.54f, -0.22f, waistW, 0.115f),
            Ring(0f, 1.71f, -0.22f, waistW + 0.03f, 0.125f),
            Ring(0f, 1.88f, -0.22f, shoulderW * 0.90f, 0.132f),
            Ring(0f, 1.98f, -0.22f, shoulderW, 0.115f),
            Ring(0f, 2.04f, -0.21f, 0.10f, 0.085f),
            Ring(0f, 2.11f, -0.21f, 0.072f, 0.072f)
        )
        loftRings(b, torsoRings, 14, neoR, neoG, neoB, neoRough, 0f, uvScale = 2.6f)

        // Athletic straight legs planted securely on the deck footwells
        for (side in floatArrayOf(-1f, 1f)) {
            val legPts = listOf(
                Triple(side * 0.12f, 1.40f, -0.22f),
                Triple(side * 0.16f, 1.15f, -0.22f),
                Triple(side * 0.20f, 0.92f, -0.21f),
                Triple(side * 0.23f, 0.70f, -0.22f),
                Triple(side * 0.26f, 0.49f, -0.22f)
            )
            loftTaperedLimb(b, legPts, floatArrayOf(0.095f, 0.084f, 0.068f, 0.062f, 0.048f), 12, neoR, neoG, neoB, neoRough, 0f)
            ellipsoid(b, side * 0.20f, 0.92f, -0.155f, 0.056f, 0.066f, 0.042f, 10, 8, 0.15f, 0.16f, 0.18f, 0.62f, 0.05f)

            // Visible flatlock neoprene stitching down flanks & thighs
            val seamTorso = listOf(
                Triple(side * hipW * 0.98f, 1.40f, -0.20f),
                Triple(side * waistW * 0.98f, 1.54f, -0.20f),
                Triple(side * shoulderW * 0.92f, 1.88f, -0.20f)
            )
            loftPolylineTube(b, seamTorso, 0.0085f, 6, stitchR, stitchG, stitchB, stitchRough, 0.05f)
            val seamLeg = listOf(
                Triple(side * 0.20f, 1.38f, -0.22f),
                Triple(side * 0.24f, 1.14f, -0.22f),
                Triple(side * 0.26f, 0.92f, -0.21f),
                Triple(side * 0.31f, 0.62f, -0.22f)
            )
            loftPolylineTube(b, seamLeg, 0.007f, 6, stitchR, stitchG, stitchB, stitchRough, 0.05f)
        }

        // Confident arms-crossed hero pose sculpted smoothly in neoprene
        for (side in floatArrayOf(-1f, 1f)) {
            val zOff = if (side > 0) 0.025f else -0.005f
            val upper = listOf(
                Triple(side * (shoulderW + 0.02f), 1.93f, -0.22f),
                Triple(side * (shoulderW + 0.045f), 1.78f, -0.18f),
                Triple(side * (shoulderW + 0.015f), 1.66f, -0.09f)
            )
            loftTaperedLimb(b, upper, floatArrayOf(0.068f, 0.058f, 0.052f), 12, neoR, neoG, neoB, neoRough, 0f)
            val fore = listOf(
                Triple(side * (shoulderW + 0.015f), 1.66f, -0.09f),
                Triple(side * 0.06f, 1.665f, -0.015f + zOff),
                Triple(-side * 0.145f, 1.68f, -0.055f + zOff)
            )
            loftTaperedLimb(b, fore, floatArrayOf(0.052f, 0.047f, 0.040f), 12, neoR, neoG, neoB, neoRough, 0f)
            // Gloved hand gripping opposite bicep
            ellipsoid(b, -side * 0.175f, 1.69f, -0.085f + zOff, 0.048f, 0.036f, 0.055f, 10, 8, 0.13f, 0.14f, 0.16f, 0.68f, 0.05f)
        }
    }

    private fun buildStandGear(b: MeshBuilder) {
        val bootR = 0.06f; val bootG = 0.07f; val bootB = 0.08f
        val soleR = 0.14f; val soleG = 0.15f; val soleB = 0.17f
        val metalR = 0.26f; val metalG = 0.28f; val metalB = 0.32f
        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 0.26f
            val cuff = listOf(
                Ring(fx, 0.44f, -0.22f, 0.062f, 0.070f),
                Ring(fx, 0.56f, -0.22f, 0.056f, 0.062f),
                Ring(fx, 0.64f, -0.22f, 0.058f, 0.062f)
            )
            loftRings(b, cuff, 12, bootR, bootG, bootB, 0.64f, 0.05f)
            ellipsoid(b, fx, 0.445f, -0.10f, 0.068f, 0.048f, 0.155f, 10, 8, bootR, bootG, bootB, 0.60f, 0.06f)
            ellipsoid(b, fx, 0.415f, -0.11f, 0.072f, 0.020f, 0.160f, 10, 6, soleR, soleG, soleB, 0.88f, 0f)
            ellipsoid(b, fx + side * 0.054f, 0.52f, -0.20f, 0.015f, 0.018f, 0.028f, 6, 6, metalR, metalG, metalB, 0.28f, 0.88f)
        }
        // Life vest buckles (front)
        for (yb in floatArrayOf(1.56f, 1.69f)) {
            ellipsoid(b, -0.055f, yb, -0.045f, 0.028f, 0.020f, 0.016f, 6, 6, metalR, metalG, metalB, 0.28f, 0.85f)
            ellipsoid(b,  0.055f, yb, -0.045f, 0.028f, 0.020f, 0.016f, 6, 6, metalR, metalG, metalB, 0.28f, 0.85f)
        }
    }

    // ─── MATTE IMPACT LIFE VEST (With Buoyancy Pads, Harness Straps & Reflective Safety Strip) ───
    private fun buildLifeVest(b: MeshBuilder, hipY: Float, chestZ: Float, leanForward: Float) {
        // Matte racing orange impact vest panels with thick matte black harness straps
        val vestR = 0.92f; val vestG = 0.34f; val vestB = 0.05f; val vestRough = 0.88f
        val strapR = 0.07f; val strapG = 0.08f; val strapB = 0.10f; val strapRough = 0.92f
        val zFront = chestZ + 0.12f + leanForward * 0.2f
        val zBack = chestZ - 0.12f - leanForward * 0.1f

        // Twin sculpted contoured chest buoyancy pads
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(b, side * 0.095f, hipY + 0.34f, zFront, 0.095f, 0.165f, 0.052f, 12, 10, vestR, vestG, vestB, vestRough, 0.02f)
            // Lower rib impact pad
            ellipsoid(b, side * 0.105f, hipY + 0.18f, zFront - 0.01f, 0.082f, 0.078f, 0.044f, 10, 8, vestR, vestG, vestB, vestRough, 0.02f)
            // Padded shoulder harness strap over collar
            val shoulderStrap = listOf(
                Triple(side * 0.105f, hipY + 0.45f, zFront - 0.01f),
                Triple(side * 0.112f, hipY + 0.56f, chestZ + 0.01f),
                Triple(side * 0.105f, hipY + 0.45f, zBack + 0.02f)
            )
            loftPolylineTube(b, shoulderStrap, 0.028f, 8, strapR, strapG, strapB, strapRough, 0f)
        }

        // Sculpted full back buoyancy plate (ergonomic spine channel)
        ellipsoid(b, 0f, hipY + 0.33f, zBack, 0.185f, 0.195f, 0.052f, 14, 10, vestR, vestG, vestB, vestRough, 0.02f)

        // Twin wrap-around matte nylon webbing waist straps
        for (dy in floatArrayOf(0.16f, 0.28f)) {
            val waistRing = Ring(0f, hipY + dy, chestZ + leanForward * 0.05f, 0.198f, 0.155f)
            loftRings(
                b,
                listOf(waistRing.copy(y = waistRing.y - 0.018f), waistRing.copy(y = waistRing.y + 0.018f)),
                18,
                strapR, strapG, strapB, strapRough, 0f
            )
        }
    }

    /** High-visibility retro-reflective safety strips across upper back & chest (low roughness glint) */
    private fun buildVestReflectiveStrips(b: MeshBuilder, hipY: Float, chestZ: Float, leanForward: Float) {
        val refR = 0.52f; val refG = 0.55f; val refB = 0.58f
        val zFront = chestZ + 0.165f + leanForward * 0.2f
        val zBack = chestZ - 0.165f - leanForward * 0.1f

        // Subtle satin charcoal-silver safety accents (never blows out to blinding white!)
        ellipsoid(b, 0f, hipY + 0.40f, zBack, 0.145f, 0.022f, 0.018f, 12, 6, refR, refG, refB, 0.34f, 0.55f)
        ellipsoid(b, 0f, hipY + 0.24f, zBack + 0.005f, 0.125f, 0.016f, 0.015f, 10, 6, refR, refG, refB, 0.34f, 0.55f)

        // Front chest accent tabs
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(b, side * 0.098f, hipY + 0.415f, zFront, 0.058f, 0.018f, 0.014f, 8, 6, refR, refG, refB, 0.34f, 0.55f)
        }
    }

    // ─── ARTICULATED UNIT-Z ARM PARTS FOR 2-BONE HANDLEBAR IK ─────────────────────────
    /** Sculpted upper arm neoprene sleeve spanning (0,0,0) shoulder -> (0,0,1) elbow */
    private fun buildUnitUpperArm(b: MeshBuilder) {
        val neoR = 0.07f; val neoG = 0.08f; val neoB = 0.10f; val neoRough = 0.88f
        val pts = listOf(
            Triple(0f, 0f, 0f),
            Triple(0f, 0f, 0.35f),
            Triple(0f, 0f, 0.72f),
            Triple(0f, 0f, 1.0f)
        )
        loftTaperedLimb(b, pts, floatArrayOf(0.068f, 0.060f, 0.054f, 0.050f), 12, neoR, neoG, neoB, neoRough, 0f)
        // Raised flatlock seam stripe running outer edge of sleeve
        loftPolylineTube(
            b,
            listOf(Triple(0.058f, 0f, 0.06f), Triple(0.052f, 0f, 0.55f), Triple(0.048f, 0f, 0.96f)),
            0.006f, 5, 0.22f, 0.25f, 0.29f, 0.78f, 0.05f
        )
    }

    /** Sculpted forearm neoprene sleeve + elbow guard spanning (0,0,0) elbow -> (0,0,1) wrist */
    private fun buildUnitForearm(b: MeshBuilder) {
        val neoR = 0.07f; val neoG = 0.08f; val neoB = 0.10f; val neoRough = 0.88f
        val pts = listOf(
            Triple(0f, 0f, 0f),
            Triple(0f, 0f, 0.38f),
            Triple(0f, 0f, 0.78f),
            Triple(0f, 0f, 1.0f)
        )
        loftTaperedLimb(b, pts, floatArrayOf(0.052f, 0.049f, 0.042f, 0.036f), 12, neoR, neoG, neoB, neoRough, 0f)
        // Elbow impact guard
        ellipsoid(b, 0f, -0.01f, 0.02f, 0.050f, 0.050f, 0.062f, 10, 8, 0.11f, 0.12f, 0.14f, 0.65f, 0.06f)
        // Neoprene wrist gasket cuff
        ellipsoid(b, 0f, 0f, 0.96f, 0.041f, 0.041f, 0.040f, 10, 6, 0.12f, 0.13f, 0.15f, 0.78f, 0.04f)
    }

    /** Articulated gripping glove wrapped tightly around a handlebar grip at local origin (0,0,0) */
    private fun buildGripGlove(b: MeshBuilder) {
        val glR = 0.08f; val glG = 0.09f; val glB = 0.11f; val glRough = 0.78f
        val guardR = 0.94f; val guardG = 0.35f; val guardB = 0.05f
        // Palm & dorsal back of hand resting across the grip bar
        ellipsoid(b, 0f, 0.035f, -0.015f, 0.052f, 0.024f, 0.046f, 10, 8, glR, glG, glB, glRough, 0.04f)
        // Orange knuckle armor ridge
        ellipsoid(b, 0f, 0.046f, 0.018f, 0.048f, 0.016f, 0.018f, 8, 6, guardR, guardG, guardB, 0.44f, 0.08f)
        // 4 curved fingers wrapped securely around the grip cylinder
        for (i in 0 until 4) {
            val fx = -0.034f + i * 0.0225f
            val fPts = listOf(
                Triple(fx, 0.032f, 0.025f),
                Triple(fx, 0.010f, 0.050f),
                Triple(fx, -0.028f, 0.042f),
                Triple(fx, -0.038f, 0.008f)
            )
            loftTaperedLimb(b, fPts, floatArrayOf(0.0115f, 0.0105f, 0.0095f, 0.0085f), 7, glR, glG, glB, glRough, 0.04f)
        }
        // Opposable thumb wrapped underneath inside grip edge
        val tPts = listOf(
            Triple(-0.042f, 0.022f, -0.010f),
            Triple(-0.052f, -0.012f, -0.002f),
            Triple(-0.036f, -0.032f, 0.014f)
        )
        loftTaperedLimb(b, tPts, floatArrayOf(0.012f, 0.011f, 0.0095f), 7, glR, glG, glB, glRough, 0.04f)
    }

    // ─── GLOSSY FULL-FACE HELMET & CURVED MIRROR VISOR ────────────────────────────────
    private fun buildFullFaceHelmet(b: MeshBuilder, cx: Float, cy: Float, cz: Float, pitchRad: Float) {
        // Glossy vibrant orange clearcoat shell paired with glossy carbon-black aero trim & chin bar
        val shR = 0.96f; val shG = 0.36f; val shB = 0.05f; val shRough = 0.085f; val shMet = 0.18f
        val darkR = 0.06f; val darkG = 0.07f; val darkB = 0.09f

        // Smooth aerodynamic oval cranium shell (glossy orange)
        ellipsoid(b, cx, cy + 0.02f, cz - 0.015f, 0.156f, 0.158f, 0.188f, 20, 14, shR, shG, shB, shRough, shMet)
        // Glossy black center racing stripe running crown to rear
        ellipsoid(b, cx, cy + 0.132f, cz - 0.048f, 0.042f, 0.054f, 0.155f, 10, 8, darkR, darkG, darkB, 0.10f, 0.20f)
        // Extended chin guard wrapping lower jaw forward (glossy black)
        val cp = cos(pitchRad); val sp = sin(pitchRad)
        val chinY = cy - 0.068f * cp + 0.105f * sp
        val chinZ = cz + 0.105f * cp + 0.068f * sp
        ellipsoid(b, cx, chinY, chinZ, 0.126f, 0.056f, 0.096f, 16, 10, darkR, darkG, darkB, 0.12f, 0.18f)
        // Chin intake air vent mesh
        ellipsoid(b, cx, chinY + 0.005f, chinZ + 0.082f, 0.058f, 0.020f, 0.022f, 10, 6, 0.04f, 0.05f, 0.06f, 0.72f, 0.15f)
        // Forehead dual intake vents & side temple black panels
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(b, cx + side * 0.056f, cy + 0.132f, cz + 0.088f, 0.028f, 0.014f, 0.042f, 8, 6, darkR, darkG, darkB, 0.40f, 0.25f)
            // Circular visor pivot pods on both temples
            ellipsoid(b, cx + side * 0.150f, cy + 0.010f, cz + 0.012f, 0.016f, 0.032f, 0.038f, 10, 8, darkR, darkG, darkB, 0.32f, 0.35f)
            // Sleek black side aero accents
            ellipsoid(b, cx + side * 0.136f, cy - 0.035f, cz - 0.055f, 0.028f, 0.052f, 0.115f, 8, 6, darkR, darkG, darkB, 0.14f, 0.20f)
        }
        // Rear aerodynamic racing ducktail spoiler (glossy black)
        ellipsoid(b, cx, cy + 0.088f, cz - 0.185f, 0.112f, 0.024f, 0.065f, 12, 8, darkR, darkG, darkB, 0.12f, 0.25f)
        // Padded rubber neck roll base gasket
        ellipsoid(b, cx, cy - 0.112f, cz - 0.035f, 0.122f, 0.028f, 0.136f, 14, 8, darkR, darkG, darkB, 0.88f, 0f)
    }

    /** Truly curved wrap-around dark-smoke mirror racing visor (glossy reflection, never blown white!) */
    private fun buildCurvedVisor(b: MeshBuilder, cx: Float, cy: Float, cz: Float, pitchRad: Float) {
        val vR = 0.04f; val vG = 0.05f; val vB = 0.07f; val vRough = 0.045f; val vMet = 0.78f
        val segsU = 18
        val segsV = 8
        val radiusX = 0.152f
        val radiusZ = 0.186f
        val topY = cy + 0.082f
        val botY = cy - 0.028f
        val cp = cos(pitchRad)
        val sp = sin(pitchRad)

        for (iv in 0 until segsV) {
            val tv0 = iv.toFloat() / segsV
            val tv1 = (iv + 1).toFloat() / segsV
            val y0 = topY + (botY - topY) * tv0
            val y1 = topY + (botY - topY) * tv1
            // Slight spherical curvature tapering slightly at upper/lower rim
            val bulge0 = 1.0f + sin(tv0 * PI.toFloat()) * 0.045f
            val bulge1 = 1.0f + sin(tv1 * PI.toFloat()) * 0.045f
            for (iu in 0 until segsU) {
                val tu0 = iu.toFloat() / segsU
                val tu1 = (iu + 1).toFloat() / segsU
                val ang0 = (-1.12f + tu0 * 2.24f)
                val ang1 = (-1.12f + tu1 * 2.24f)
                val p00 = visorPt(cx, cy, cz, ang0, y0, radiusX * bulge0, radiusZ * bulge0, cp, sp)
                val p10 = visorPt(cx, cy, cz, ang1, y0, radiusX * bulge0, radiusZ * bulge0, cp, sp)
                val p11 = visorPt(cx, cy, cz, ang1, y1, radiusX * bulge1, radiusZ * bulge1, cp, sp)
                val p01 = visorPt(cx, cy, cz, ang0, y1, radiusX * bulge1, radiusZ * bulge1, cp, sp)
                val n00 = visorNorm(ang0, (tv0 - 0.5f) * 0.55f)
                val n10 = visorNorm(ang1, (tv0 - 0.5f) * 0.55f)
                val n11 = visorNorm(ang1, (tv1 - 0.5f) * 0.55f)
                val n01 = visorNorm(ang0, (tv1 - 0.5f) * 0.55f)
                val base = b.vertexCount(13)
                b.addFloats(p00.first, p00.second, p00.third, n00.first, n00.second, n00.third, tu0, tv0, vR, vG, vB, vRough, vMet)
                b.addFloats(p10.first, p10.second, p10.third, n10.first, n10.second, n10.third, tu1, tv0, vR, vG, vB, vRough, vMet)
                b.addFloats(p11.first, p11.second, p11.third, n11.first, n11.second, n11.third, tu1, tv1, vR, vG, vB, vRough, vMet)
                b.addFloats(p01.first, p01.second, p01.third, n01.first, n01.second, n01.third, tu0, tv1, vR, vG, vB, vRough, vMet)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }

    private fun visorPt(
        cx: Float, cy: Float, cz: Float,
        ang: Float, y: Float, rx: Float, rz: Float, cp: Float, sp: Float
    ): Triple<Float, Float, Float> {
        val lx = sin(ang) * rx
        val ly = y - cy
        val lz = cos(ang) * rz
        val ry = ly * cp - lz * sp
        val rzRot = ly * sp + lz * cp
        return Triple(cx + lx, cy + ry, cz + rzRot)
    }

    private fun visorNorm(ang: Float, pitchBias: Float): Triple<Float, Float, Float> {
        val nx = sin(ang)
        val ny = -pitchBias
        val nz = cos(ang)
        val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        return Triple(nx / l, ny / l, nz / l)
    }

    /** Subtle realistic face visible behind the semi-tinted visor */
    private fun buildSubtleFace(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        val skinR = 0.80f; val skinG = 0.62f; val skinB = 0.50f
        ellipsoid(b, cx, cy, cz + 0.03f, 0.095f, 0.115f, 0.105f, 12, 10, skinR, skinG, skinB, 0.54f, 0f)
        ellipsoid(b, cx, cy + 0.005f, cz + 0.132f, 0.016f, 0.028f, 0.024f, 8, 6, skinR * 0.96f, skinG * 0.95f, skinB * 0.94f, 0.52f, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(b, cx + side * 0.038f, cy + 0.025f, cz + 0.118f, 0.016f, 0.010f, 0.010f, 8, 6, 0.16f, 0.22f, 0.26f, 0.16f, 0.15f)
            ellipsoid(b, cx + side * 0.038f, cy + 0.044f, cz + 0.119f, 0.024f, 0.006f, 0.010f, 6, 4, 0.18f, 0.14f, 0.12f, 0.72f, 0f)
        }
    }

    // ─── Smooth Organic Lofting Helpers (Zero Boxy Cubes) ──────────────────────────────
    private data class Ring(val x: Float, val y: Float, val z: Float, val rx: Float, val rz: Float)

    private fun loftRings(
        b: MeshBuilder,
        rings: List<Ring>,
        segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float,
        uvScale: Float = 1.6f
    ) {
        if (rings.size < 2) return
        for (ir in 0 until rings.size - 1) {
            val a = rings[ir]
            val c = rings[ir + 1]
            val v0 = ir.toFloat() / (rings.size - 1) * uvScale
            val v1 = (ir + 1).toFloat() / (rings.size - 1) * uvScale
            for (i in 0 until segs) {
                val u0 = i.toFloat() / segs
                val u1 = (i + 1).toFloat() / segs
                val ang0 = u0 * 2f * PI.toFloat()
                val ang1 = u1 * 2f * PI.toFloat()
                val ca0 = cos(ang0); val sa0 = sin(ang0)
                val ca1 = cos(ang1); val sa1 = sin(ang1)
                val base = b.vertexCount(13)
                b.addFloats(a.x + ca0 * a.rx, a.y, a.z + sa0 * a.rz, ca0, 0.12f, sa0, u0 * uvScale, v0, r, g, bl, rough, met)
                b.addFloats(a.x + ca1 * a.rx, a.y, a.z + sa1 * a.rz, ca1, 0.12f, sa1, u1 * uvScale, v0, r, g, bl, rough, met)
                b.addFloats(c.x + ca1 * c.rx, c.y, c.z + sa1 * c.rz, ca1, 0.12f, sa1, u1 * uvScale, v1, r, g, bl, rough, met)
                b.addFloats(c.x + ca0 * c.rx, c.y, c.z + sa0 * c.rz, ca0, 0.12f, sa0, u0 * uvScale, v1, r, g, bl, rough, met)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }

    private fun loftTaperedLimb(
        b: MeshBuilder,
        pts: List<Triple<Float, Float, Float>>,
        radii: FloatArray,
        segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        if (pts.size < 2 || radii.size != pts.size) return
        val ringsPts = ArrayList<Array<FloatArray>>(pts.size)
        val ringsNor = ArrayList<Array<FloatArray>>(pts.size)

        for (i in pts.indices) {
            val prev = pts[(i - 1).coerceAtLeast(0)]
            val next = pts[(i + 1).coerceAtMost(pts.lastIndex)]
            var tx = next.first - prev.first
            var ty = next.second - prev.second
            var tz = next.third - prev.third
            val tl = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            tx /= tl; ty /= tl; tz /= tl

            // Stable orthonormal frame along arbitrary 3D limb tangent
            val refX = if (kotlin.math.abs(ty) < 0.88f) 0f else 1f
            val refY = if (kotlin.math.abs(ty) < 0.88f) 1f else 0f
            val refZ = 0f
            var ux = refY * tz - refZ * ty
            var uy = refZ * tx - refX * tz
            var uz = refX * ty - refY * tx
            val ul = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-5f)
            ux /= ul; uy /= ul; uz /= ul
            val vx = ty * uz - tz * uy
            val vy = tz * ux - tx * uz
            val vz = tx * uy - ty * ux

            val rad = radii[i]
            val pArr = Array(segs) { FloatArray(3) }
            val nArr = Array(segs) { FloatArray(3) }
            for (s in 0 until segs) {
                val ang = s.toFloat() / segs * 2f * PI.toFloat()
                val ca = cos(ang); val sa = sin(ang)
                val nx = ux * ca + vx * sa
                val ny = uy * ca + vy * sa
                val nz = uz * ca + vz * sa
                nArr[s][0] = nx; nArr[s][1] = ny; nArr[s][2] = nz
                pArr[s][0] = pts[i].first + nx * rad
                pArr[s][1] = pts[i].second + ny * rad
                pArr[s][2] = pts[i].third + nz * rad
            }
            ringsPts.add(pArr)
            ringsNor.add(nArr)
        }

        for (i in 0 until pts.size - 1) {
            val v0 = i.toFloat() / (pts.size - 1) * 1.4f
            val v1 = (i + 1).toFloat() / (pts.size - 1) * 1.4f
            for (s in 0 until segs) {
                val sn = (s + 1) % segs
                val u0 = s.toFloat() / segs
                val u1 = (s + 1).toFloat() / segs
                val p00 = ringsPts[i][s]; val n00 = ringsNor[i][s]
                val p10 = ringsPts[i][sn]; val n10 = ringsNor[i][sn]
                val p11 = ringsPts[i + 1][sn]; val n11 = ringsNor[i + 1][sn]
                val p01 = ringsPts[i + 1][s]; val n01 = ringsNor[i + 1][s]
                val base = b.vertexCount(13)
                b.addFloats(p00[0], p00[1], p00[2], n00[0], n00[1], n00[2], u0, v0, r, g, bl, rough, met)
                b.addFloats(p10[0], p10[1], p10[2], n10[0], n10[1], n10[2], u1, v0, r, g, bl, rough, met)
                b.addFloats(p11[0], p11[1], p11[2], n11[0], n11[1], n11[2], u1, v1, r, g, bl, rough, met)
                b.addFloats(p01[0], p01[1], p01[2], n01[0], n01[1], n01[2], u0, v1, r, g, bl, rough, met)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }

    private fun loftPolylineTube(
        b: MeshBuilder,
        pts: List<Triple<Float, Float, Float>>,
        radius: Float,
        segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        loftTaperedLimb(b, pts, FloatArray(pts.size) { radius }, segs, r, g, bl, rough, met)
    }

    private fun ellipsoid(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        slices: Int, stacks: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        for (st in 0 until stacks) {
            val v0 = -PI.toFloat() * 0.5f + st.toFloat() / stacks * PI.toFloat()
            val v1 = -PI.toFloat() * 0.5f + (st + 1).toFloat() / stacks * PI.toFloat()
            for (sl in 0 until slices) {
                val u0 = sl.toFloat() / slices * 2f * PI.toFloat()
                val u1 = (sl + 1).toFloat() / slices * 2f * PI.toFloat()
                val p00x = cos(v0) * cos(u0); val p00y = sin(v0); val p00z = cos(v0) * sin(u0)
                val p10x = cos(v0) * cos(u1); val p10y = sin(v0); val p10z = cos(v0) * sin(u1)
                val p11x = cos(v1) * cos(u1); val p11y = sin(v1); val p11z = cos(v1) * sin(u1)
                val p01x = cos(v1) * cos(u0); val p01y = sin(v1); val p01z = cos(v1) * sin(u0)
                val base = b.vertexCount(13)
                b.addFloats(cx + p00x * rx, cy + p00y * ry, cz + p00z * rz, p00x, p00y, p00z, sl.toFloat() / slices, st.toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p10x * rx, cy + p10y * ry, cz + p10z * rz, p10x, p10y, p10z, (sl + 1).toFloat() / slices, st.toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p11x * rx, cy + p11y * ry, cz + p11z * rz, p11x, p11y, p11z, (sl + 1).toFloat() / slices, (st + 1).toFloat() / stacks, r, g, bl, rough, met)
                b.addFloats(cx + p01x * rx, cy + p01y * ry, cz + p01z * rz, p01x, p01y, p01z, sl.toFloat() / slices, (st + 1).toFloat() / stacks, r, g, bl, rough, met)
                b.addQuad(base, base + 1, base + 2, base + 3)
            }
        }
    }
}
