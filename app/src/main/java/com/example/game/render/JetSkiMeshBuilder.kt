package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail articulated 3D racing jet ski & realistic rider separated into skinnable sub-meshes:
 * - hullMesh: deep-V bow hull, side sponsons, contoured pearl/gold fairing, windscreen, jet nozzle
 * - handlebarMesh: steering column, brushed crossbar, anodized pad, grips
 * - riderSuitMesh / standingSuitMesh: natural athletic proportions, fabric neoprene riding suit,
 *   sculpted life vest (chest/back buoyancy pads + shoulder/waist straps + buckles), detailed
 *   gloved hands with fingers, reinforced boots with soles & shin guards
 * - riderFaceMesh / standingFaceMesh: sculpted face, nose bridge, brow & eyes behind the visor
 * - riderHelmetMesh / standingHelmetMesh: aerodynamic motorcycle-style full-face helmet,
 *   chin guard, side pods, rear aero spoiler, ultra-glossy curved visor
 * Vertex layout: pos(3), normal(3), uv(2), colorRough(4), metallic(1) = 13 floats
 */
class JetSkiMeshes {
    val hullMesh: GpuMesh
    val handlebarMesh: GpuMesh
    val riderSuitMesh: GpuMesh
    val riderFaceMesh: GpuMesh
    val riderHelmetMesh: GpuMesh
    val standingSuitMesh: GpuMesh
    val standingFaceMesh: GpuMesh
    val standingHelmetMesh: GpuMesh
    val weaponPreviewMesh: GpuMesh

    init {
        val attribs = intArrayOf(3, 3, 2, 4, 1)

        hullMesh = MeshBuilder(6144, 3072).also { buildHull(it) }.build(attribs)
        handlebarMesh = MeshBuilder(2048, 1024).also { buildHandlebars(it) }.build(attribs)

        riderSuitMesh = MeshBuilder(6144, 3072).also { buildRacingSuit(it) }.build(attribs)
        riderFaceMesh = MeshBuilder(1024, 512).also { buildDetailedFace(it, 0f, 1.66f, -0.07f) }.build(attribs)
        riderHelmetMesh = MeshBuilder(4096, 2048).also { buildMotorcycleHelmet(it, 0f, 1.67f, -0.10f) }.build(attribs)

        standingSuitMesh = MeshBuilder(8192, 4096).also { buildStandingSuit(it) }.build(attribs)
        standingFaceMesh = MeshBuilder(1024, 512).also { buildDetailedFace(it, 0f, 2.23f, -0.18f) }.build(attribs)
        standingHelmetMesh = MeshBuilder(4096, 2048).also { buildMotorcycleHelmet(it, 0f, 2.24f, -0.21f) }.build(attribs)

        // Compact sleek melee baton / blaster pod mounted beside the stern rack for weapon skin previews!
        weaponPreviewMesh = MeshBuilder(1024, 512).also { buildWeaponMount(it) }.build(attribs)
    }

    fun release() {
        hullMesh.release()
        handlebarMesh.release()
        riderSuitMesh.release()
        riderFaceMesh.release()
        riderHelmetMesh.release()
        standingSuitMesh.release()
        standingFaceMesh.release()
        standingHelmetMesh.release()
        weaponPreviewMesh.release()
    }

    private fun buildHull(b: MeshBuilder) {
        data class Station(val z: Float, val halfW: Float, val keelY: Float, val chineY: Float, val deckY: Float)
        val stations = listOf(
            Station(-1.68f, 0.56f, -0.10f, 0.14f, 0.44f),
            Station(-1.10f, 0.66f, -0.16f, 0.12f, 0.48f),
            Station(-0.35f, 0.72f, -0.18f, 0.12f, 0.52f),
            Station( 0.38f, 0.68f, -0.16f, 0.15f, 0.58f),
            Station( 1.05f, 0.50f, -0.08f, 0.22f, 0.60f),
            Station( 1.56f, 0.24f,  0.04f, 0.28f, 0.52f),
            Station( 1.88f, 0.04f,  0.22f, 0.36f, 0.42f)
        )
        for (i in 0 until stations.size - 1) {
            val s0 = stations[i]
            val s1 = stations[i + 1]
            val v0 = i * 0.5f
            val v1 = (i + 1) * 0.5f
            // Deep-V lower hull (dark metallic carbon-steel paint, metalness ~0.88, roughness ~0.28)
            quadUv(b, 0f, s0.keelY, s0.z, s0.halfW, s0.chineY, s0.z, s1.halfW, s1.chineY, s1.z, 0f, s1.keelY, s1.z, 0f, v0, 1f, v1, 0.06f, 0.07f, 0.09f, 0.28f, 0.88f)
            quadUv(b, -s0.halfW, s0.chineY, s0.z, 0f, s0.keelY, s0.z, 0f, s1.keelY, s1.z, -s1.halfW, s1.chineY, s1.z, 0f, v0, 1f, v1, 0.06f, 0.07f, 0.09f, 0.28f, 0.88f)
            // Side topsides (painted metal: orange main fairing, white racing stripe, black stern panel)
            val r: Float; val g: Float; val bl: Float; val met: Float; val rough: Float
            when (i) {
                0 -> { r = 0.08f; g = 0.09f; bl = 0.11f; met = 0.90f; rough = 0.25f } // Metallic black stern panel
                2 -> { r = 0.90f; g = 0.92f; bl = 0.94f; met = 0.86f; rough = 0.24f } // Crisp white metallic stripe
                else -> { r = 0.96f; g = 0.36f; bl = 0.05f; met = 0.90f; rough = 0.25f } // Painted metallic racing orange
            }
            quadUv(b, s0.halfW, s0.chineY, s0.z, s0.halfW * 0.86f, s0.deckY, s0.z, s1.halfW * 0.86f, s1.deckY, s1.z, s1.halfW, s1.chineY, s1.z, 0f, v0, 0.5f, v1, r, g, bl, rough, met)
            quadUv(b, -s0.halfW * 0.86f, s0.deckY, s0.z, -s0.halfW, s0.chineY, s0.z, -s1.halfW, s1.chineY, s1.z, -s1.halfW * 0.86f, s1.deckY, s1.z, 0f, v0, 0.5f, v1, r, g, bl, rough, met)
            // Top deck crowning toward centerline (metallic orange bow, white accent deck, metallic black rear footwell)
            val deckColor = when {
                i >= 4 -> Triple(0.96f, 0.36f, 0.05f)
                i == 3 -> Triple(0.90f, 0.92f, 0.94f)
                else -> Triple(0.08f, 0.09f, 0.11f)
            }
            val deckMet = if (i == 3) 0.86f else 0.90f
            quadUv(b, s0.halfW * 0.86f, s0.deckY, s0.z, 0f, s0.deckY + 0.10f, s0.z, 0f, s1.deckY + 0.10f, s1.z, s1.halfW * 0.86f, s1.deckY, s1.z, 0.5f, v0, 1f, v1, deckColor.first, deckColor.second, deckColor.third, 0.25f, deckMet)
            quadUv(b, 0f, s0.deckY + 0.10f, s0.z, -s0.halfW * 0.86f, s0.deckY, s0.z, -s1.halfW * 0.86f, s1.deckY, s1.z, 0f, s1.deckY + 0.10f, s1.z, 0.5f, v0, 1f, v1, deckColor.first, deckColor.second, deckColor.third, 0.25f, deckMet)
        }
        val st = stations.first()
        // Rear transom bumper (matte rubber for realism)
        box(b, 0f, 0.22f, st.z - 0.04f, st.halfW * 1.85f, 0.50f, 0.14f, 0.07f, 0.08f, 0.10f, 0.48f, 0.18f)
        // Brushed steel rear rub-rail trim & exhaust plate
        box(b, 0f, 0.44f, st.z - 0.09f, st.halfW * 1.56f, 0.05f, 0.06f, 0.62f, 0.65f, 0.70f, 0.22f, 0.94f)
        // Jet propulsion nozzle (bright brushed steel)
        cylinderZ(b, 0f, 0.08f, -1.88f, 0.16f, 0.12f, 0.30f, 12, 0.62f, 0.66f, 0.71f, 0.24f, 0.95f)
        // Side sponsons (metallic black with orange painted-metal trim bar & steel rub rails)
        box(b, 0.58f, 0.24f, -1.25f, 0.14f, 0.20f, 0.75f, 0.07f, 0.08f, 0.10f, 0.26f, 0.90f)
        box(b, -0.58f, 0.24f, -1.25f, 0.14f, 0.20f, 0.75f, 0.07f, 0.08f, 0.10f, 0.26f, 0.90f)
        box(b, 0.65f, 0.26f, -1.25f, 0.03f, 0.07f, 0.62f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
        box(b, -0.65f, 0.26f, -1.25f, 0.03f, 0.07f, 0.62f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
        // Brushed steel side rivet rails along mid-hull flanks
        box(b, 0.70f, 0.17f, -0.10f, 0.035f, 0.045f, 1.85f, 0.60f, 0.64f, 0.69f, 0.22f, 0.94f)
        box(b, -0.70f, 0.17f, -0.10f, 0.035f, 0.045f, 1.85f, 0.60f, 0.64f, 0.69f, 0.22f, 0.94f)
        // Matte black gripper saddle seat + painted metallic orange bolster accent
        box(b, 0f, 0.70f, -0.35f, 0.44f, 0.26f, 1.16f, 0.07f, 0.07f, 0.09f, 0.86f, 0.02f)
        box(b, 0f, 0.82f, -0.92f, 0.42f, 0.18f, 0.18f, 0.94f, 0.34f, 0.05f, 0.28f, 0.88f)
        // Front painted-metal orange cowl + white nose accent + twin brushed-steel vents + glossy smoke windscreen
        box(b, 0f, 0.72f, 0.72f, 0.64f, 0.32f, 0.82f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
        box(b, 0f, 0.73f, 1.14f, 0.34f, 0.14f, 0.06f, 0.90f, 0.92f, 0.94f, 0.24f, 0.86f)
        box(b, 0.22f, 0.89f, 0.96f, 0.12f, 0.025f, 0.26f, 0.58f, 0.62f, 0.67f, 0.22f, 0.94f)
        box(b, -0.22f, 0.89f, 0.96f, 0.12f, 0.025f, 0.26f, 0.58f, 0.62f, 0.67f, 0.22f, 0.94f)
        // Brushed steel bow grab handle / tow loop
        box(b, 0f, 0.58f, 1.62f, 0.16f, 0.032f, 0.06f, 0.64f, 0.68f, 0.73f, 0.21f, 0.95f)
        box(b, 0f, 0.94f, 0.76f, 0.46f, 0.16f, 0.42f, 0.04f, 0.05f, 0.07f, 0.08f, 0.82f)
    }

    private fun buildHandlebars(b: MeshBuilder) {
        box(b, 0f, 0.96f, 0.46f, 0.18f, 0.26f, 0.18f, 0.08f, 0.09f, 0.11f, 0.30f, 0.82f)
        box(b, 0f, 1.09f, 0.44f, 0.88f, 0.065f, 0.065f, 0.56f, 0.60f, 0.65f, 0.22f, 0.94f)
        box(b, 0f, 1.11f, 0.44f, 0.22f, 0.09f, 0.10f, 0.96f, 0.36f, 0.05f, 0.26f, 0.88f)
        box(b, 0.42f, 1.09f, 0.39f, 0.18f, 0.08f, 0.08f, 0.06f, 0.07f, 0.09f, 0.88f, 0f)
        box(b, -0.42f, 1.09f, 0.39f, 0.18f, 0.08f, 0.08f, 0.06f, 0.07f, 0.09f, 0.88f, 0f)
    }

    private fun buildWeaponMount(b: MeshBuilder) {
        // Side-mounted tactical combat rail + glowing energy cell preview
        box(b, 0.62f, 0.56f, -0.78f, 0.10f, 0.12f, 0.92f, 0.92f, 0.94f, 0.96f, 0.26f, 0.82f)
        cylinderZ(b, 0.62f, 0.64f, -0.58f, 0.055f, 0.045f, 0.54f, 8, 0.95f, 0.95f, 0.98f, 0.18f, 0.88f)
        box(b, 0.62f, 0.64f, -0.92f, 0.11f, 0.09f, 0.20f, 0.86f, 0.92f, 0.96f, 0.22f, 0.45f)
    }

    private fun buildRacingSuit(b: MeshBuilder) {
        // Boots braced securely inside footwells
        for (side in floatArrayOf(-1f, 1f)) {
            box(b, side * 0.35f, 0.48f, -0.42f, 0.13f, 0.09f, 0.26f, 0.09f, 0.10f, 0.12f, 0.58f, 0.1f)
            // Tapered shin & calf (black wetsuit)
            box(b, side * 0.34f, 0.64f, -0.34f, 0.13f, 0.34f, 0.15f, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
            // Knee pad guard
            box(b, side * 0.30f, 0.78f, -0.14f, 0.13f, 0.13f, 0.12f, 0.11f, 0.12f, 0.14f, 0.52f, 0.1f)
            // Thigh hugging seat (black wetsuit)
            box(b, side * 0.24f, 0.80f, -0.16f, 0.18f, 0.19f, 0.46f, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
        }
        // Pelvis & athletic riding suit torso (black wetsuit)
        box(b, 0f, 0.88f, -0.32f, 0.44f, 0.18f, 0.26f, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
        box(b, 0f, 1.18f, -0.26f, 0.44f, 0.52f, 0.28f, 0.07f, 0.08f, 0.10f, 0.86f, 0.02f)

        // Sculpted life vest (matte orange buoyancy panels + black straps + buckles)
        box(b, 0f, 1.21f, -0.41f, 0.38f, 0.40f, 0.06f, 0.92f, 0.34f, 0.05f, 0.88f, 0.02f)
        box(b, 0f, 1.21f, -0.10f, 0.36f, 0.36f, 0.05f, 0.92f, 0.34f, 0.05f, 0.88f, 0.02f)
        box(b, 0.12f, 1.44f, -0.26f, 0.08f, 0.06f, 0.32f, 0.07f, 0.08f, 0.10f, 0.90f, 0f)
        box(b, -0.12f, 1.44f, -0.26f, 0.08f, 0.06f, 0.32f, 0.07f, 0.08f, 0.10f, 0.90f, 0f)
        // Waist buckle strap
        box(b, 0f, 1.06f, -0.26f, 0.47f, 0.05f, 0.33f, 0.07f, 0.08f, 0.10f, 0.86f, 0.1f)

        // Rounded shoulders, articulated arms & detailed gloved hands gripping handlebars!
        for (side in floatArrayOf(-1f, 1f)) {
            sphere(b, side * 0.28f, 1.38f, -0.20f, 0.10f, 0.10f, 0.11f, 10, 6, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
            box(b, side * 0.33f, 1.28f, -0.02f, 0.11f, 0.11f, 0.34f, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
            box(b, side * 0.38f, 1.15f, 0.22f, 0.095f, 0.095f, 0.28f, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
            // Glove cuff & palm (black with orange knuckle accent)
            box(b, side * 0.40f, 1.10f, 0.37f, 0.10f, 0.085f, 0.12f, 0.08f, 0.09f, 0.11f, 0.78f, 0.04f)
            box(b, side * 0.40f, 1.145f, 0.38f, 0.085f, 0.022f, 0.065f, 0.94f, 0.35f, 0.05f, 0.48f, 0.08f)
            // Individual wrapped fingers gripping bar
            for (fi in 0..3) {
                val fx = side * (0.36f + fi * 0.026f)
                box(b, fx, 1.07f, 0.42f, 0.020f, 0.055f, 0.042f, 0.08f, 0.09f, 0.11f, 0.78f, 0f)
            }
        }
        // Neck collar
        cylinderY(b, 0f, 1.44f, -0.17f, 0.085f, 0.075f, 0.14f, 10, 0.07f, 0.08f, 0.10f, 0.86f, 0f)
    }

    /**
     * Natural athletic standing rider for the live 3D Main Menu & Skins Shop preview:
     * planted boots, tapered calves/thighs, contoured fabric suit, sculpted armored life vest
     * with shoulder straps & waist buckles, arms crossed naturally over chest, detailed gloved
     * hands with articulated fingers!
     */
    private fun buildStandingSuit(b: MeshBuilder) {
        // Tall reinforced riding boots planted firmly in footwells
        for (side in floatArrayOf(-1f, 1f)) {
            val fx = side * 0.25f
            // Rubber sole
            box(b, fx, 0.51f, -0.15f, 0.14f, 0.04f, 0.28f, 0.05f, 0.06f, 0.07f, 0.85f, 0f)
            // Boot toe & upper ankle guard
            box(b, fx, 0.58f, -0.16f, 0.13f, 0.11f, 0.25f, 0.08f, 0.09f, 0.12f, 0.56f, 0.1f)
            box(b, fx, 0.71f, -0.21f, 0.135f, 0.18f, 0.15f, 0.10f, 0.12f, 0.15f, 0.54f, 0.12f)
            // Shin guard stripe
            box(b, fx, 0.74f, -0.13f, 0.06f, 0.18f, 0.025f, 0.16f, 0.82f, 0.88f, 0.35f, 0.25f)

            // Tapered athletic calf (fabric neoprene suit)
            cylinderY(b, fx, 0.76f, -0.22f, 0.074f, 0.086f, 0.26f, 10, 0.64f, 0.68f, 0.74f, 0.84f, 0f)
            // Contoured knee & armor pad
            sphere(b, fx, 1.02f, -0.21f, 0.085f, 0.080f, 0.092f, 10, 6, 0.18f, 0.22f, 0.28f, 0.52f, 0.1f)
            // Athletic tapered thigh
            cylinderY(b, side * 0.20f, 1.02f, -0.22f, 0.092f, 0.112f, 0.34f, 10, 0.66f, 0.70f, 0.76f, 0.82f, 0f)
        }

        // Natural rounded hips & waist (tapered V-taper athletic silhouette!)
        box(b, 0f, 1.38f, -0.23f, 0.44f, 0.16f, 0.24f, 0.60f, 0.64f, 0.70f, 0.82f, 0f)
        box(b, 0f, 1.54f, -0.23f, 0.39f, 0.22f, 0.23f, 0.68f, 0.72f, 0.78f, 0.82f, 0f)
        // Broad athletic chest & upper back
        box(b, 0f, 1.78f, -0.23f, 0.47f, 0.32f, 0.27f, 0.72f, 0.76f, 0.82f, 0.82f, 0.02f)

        // Detailed Sculpted Life Vest (dual front buoyancy pads, back spine pad, shoulder straps, waist buckles!)
        box(b, 0.11f, 1.74f, -0.07f, 0.17f, 0.34f, 0.06f, 0.16f, 0.20f, 0.25f, 0.72f, 0.06f)
        box(b, -0.11f, 1.74f, -0.07f, 0.17f, 0.34f, 0.06f, 0.16f, 0.20f, 0.25f, 0.72f, 0.06f)
        box(b, 0f, 1.74f, -0.39f, 0.36f, 0.38f, 0.06f, 0.16f, 0.20f, 0.25f, 0.72f, 0.06f)
        // High-visibility gold & cyan accent ribs on vest
        box(b, 0f, 1.78f, -0.425f, 0.10f, 0.28f, 0.02f, 0.90f, 0.72f, 0.26f, 0.42f, 0.28f)
        box(b, 0.12f, 1.94f, -0.23f, 0.07f, 0.04f, 0.32f, 0.12f, 0.14f, 0.18f, 0.75f, 0f)
        box(b, -0.12f, 1.94f, -0.23f, 0.07f, 0.04f, 0.32f, 0.12f, 0.14f, 0.18f, 0.75f, 0f)
        // Twin buckled waist straps across life vest
        box(b, 0f, 1.60f, -0.23f, 0.46f, 0.04f, 0.32f, 0.09f, 0.11f, 0.13f, 0.55f, 0.22f)
        box(b, 0f, 1.60f, -0.065f, 0.09f, 0.055f, 0.03f, 0.76f, 0.78f, 0.82f, 0.26f, 0.82f)
        box(b, 0f, 1.70f, -0.23f, 0.47f, 0.038f, 0.33f, 0.09f, 0.11f, 0.13f, 0.55f, 0.22f)

        // Neck collar & realistic shoulders
        cylinderY(b, 0f, 1.93f, -0.22f, 0.082f, 0.072f, 0.14f, 12, 0.12f, 0.14f, 0.17f, 0.78f, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            sphere(b, side * 0.29f, 1.88f, -0.22f, 0.105f, 0.10f, 0.11f, 10, 8, 0.70f, 0.74f, 0.78f, 0.80f, 0f)
            // Tapered upper arms angled slightly forward
            cylinderY(b, side * 0.31f, 1.59f, -0.15f, 0.068f, 0.078f, 0.28f, 10, 0.68f, 0.72f, 0.76f, 0.82f, 0f)
            // Elbow cap
            sphere(b, side * 0.30f, 1.59f, -0.10f, 0.068f, 0.065f, 0.068f, 8, 6, 0.60f, 0.64f, 0.70f, 0.84f, 0f)
        }

        // Arms crossed cleanly across the front chest (+Z) with layered depth!
        box(b, 0.02f, 1.62f, 0.02f, 0.54f, 0.11f, 0.11f, 0.68f, 0.72f, 0.76f, 0.82f, 0f)
        box(b, -0.02f, 1.54f, 0.06f, 0.54f, 0.11f, 0.11f, 0.64f, 0.68f, 0.72f, 0.84f, 0f)

        // Detailed gloved hands with individual articulated fingers tucked on opposite biceps!
        // Right hand resting over left arm
        box(b, -0.24f, 1.63f, 0.03f, 0.12f, 0.095f, 0.11f, 0.86f, 0.22f, 0.18f, 0.68f, 0.05f)
        for (fi in 0..3) {
            box(b, -0.28f, 1.60f + fi * 0.022f, -0.01f, 0.055f, 0.018f, 0.045f, 0.12f, 0.14f, 0.17f, 0.72f, 0f)
        }
        // Left hand resting over right arm
        box(b, 0.24f, 1.54f, 0.07f, 0.12f, 0.095f, 0.11f, 0.86f, 0.22f, 0.18f, 0.68f, 0.05f)
        for (fi in 0..3) {
            box(b, 0.28f, 1.51f + fi * 0.022f, 0.03f, 0.055f, 0.018f, 0.045f, 0.12f, 0.14f, 0.17f, 0.72f, 0f)
        }
    }

    /**
     * Sculpted human face subtly visible behind the curved glossy visor.
     */
    private fun buildDetailedFace(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        // Warm natural skin head/jaw core
        sphere(b, cx, cy, cz, 0.125f, 0.145f, 0.130f, 12, 10, 0.86f, 0.68f, 0.56f, 0.62f, 0f)
        // Sculpted nose bridge
        box(b, cx, cy + 0.005f, cz + 0.125f, 0.032f, 0.055f, 0.032f, 0.84f, 0.65f, 0.53f, 0.60f, 0f)
        // Brow ridge
        box(b, cx, cy + 0.042f, cz + 0.115f, 0.13f, 0.020f, 0.026f, 0.22f, 0.16f, 0.13f, 0.82f, 0f)
        // Subtle eyes behind visor opening
        sphere(b, cx + 0.042f, cy + 0.022f, cz + 0.118f, 0.016f, 0.012f, 0.012f, 8, 6, 0.12f, 0.14f, 0.16f, 0.15f, 0.1f)
        sphere(b, cx - 0.042f, cy + 0.022f, cz + 0.118f, 0.016f, 0.012f, 0.012f, 8, 6, 0.12f, 0.14f, 0.16f, 0.15f, 0.1f)
    }

    /**
     * Aerodynamic motorcycle-style full-face helmet with chin guard, side pods,
     * rear aero spoiler fin, and ultra-glossy curved reflective visor!
     */
    private fun buildMotorcycleHelmet(b: MeshBuilder, cx: Float, cy: Float, cz: Float) {
        // Outer sculpted glossy orange shell
        sphere(b, cx, cy + 0.01f, cz - 0.01f, 0.195f, 0.205f, 0.225f, 18, 12, 0.96f, 0.36f, 0.05f, 0.09f, 0.18f)
        // Lower glossy black chin guard bar
        box(b, cx, cy - 0.10f, cz + 0.11f, 0.24f, 0.10f, 0.14f, 0.06f, 0.07f, 0.09f, 0.12f, 0.18f)
        // Front chin intake vent
        box(b, cx, cy - 0.105f, cz + 0.185f, 0.09f, 0.032f, 0.022f, 0.05f, 0.06f, 0.08f, 0.48f, 0.25f)
        // Top black racing center stripe & rear aero spoiler fin
        box(b, cx, cy + 0.205f, cz - 0.05f, 0.065f, 0.045f, 0.28f, 0.06f, 0.07f, 0.09f, 0.12f, 0.22f)
        box(b, cx, cy + 0.135f, cz - 0.22f, 0.18f, 0.036f, 0.11f, 0.06f, 0.07f, 0.09f, 0.16f, 0.25f)
        // Side visor pivot pods
        box(b, cx + 0.188f, cy + 0.00f, cz + 0.02f, 0.028f, 0.075f, 0.085f, 0.07f, 0.08f, 0.10f, 0.26f, 0.45f)
        box(b, cx - 0.188f, cy + 0.00f, cz + 0.02f, 0.028f, 0.075f, 0.085f, 0.07f, 0.08f, 0.10f, 0.26f, 0.45f)
        // Curved ultra-glossy dark-smoke mirror visor
        box(b, cx, cy + 0.015f, cz + 0.175f, 0.275f, 0.115f, 0.065f, 0.04f, 0.05f, 0.07f, 0.045f, 0.80f)
    }

    private fun quad(
        b: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) = quadUv(b, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, 0f, 0f, 1f, 1f, r, g, bl, rough, met)

    private fun quadUv(
        b: MeshBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x3 - x0; val vy = y3 - y0; val vz = z3 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        val base = b.vertexCount(13)
        b.addFloats(x0, y0, z0, nx, ny, nz, u0, v0, r, g, bl, rough, met)
        b.addFloats(x1, y1, z1, nx, ny, nz, u1, v0, r, g, bl, rough, met)
        b.addFloats(x2, y2, z2, nx, ny, nz, u1, v1, r, g, bl, rough, met)
        b.addFloats(x3, y3, z3, nx, ny, nz, u0, v1, r, g, bl, rough, met)
        b.addQuad(base, base + 1, base + 2, base + 3)
    }

    private fun box(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val hx = w * 0.5f; val hy = h * 0.5f; val hz = d * 0.5f
        quad(b, cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, r, g, bl, rough, met)
        quad(b, cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz, r, g, bl, rough, met)
        quad(b, cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz, cx + hx, cy - hy, cz + hz, cx - hx, cy - hy, cz + hz, r, g, bl, rough, met)
    }

    private fun cylinderY(
        b: MeshBuilder,
        cx: Float, yBot: Float, cz: Float,
        rBot: Float, rTop: Float, height: Float, segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until segs) {
            val a0 = i.toFloat() / segs * 2f * PI.toFloat()
            val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
            quad(
                b,
                cx + cos(a0) * rBot, yBot, cz + sin(a0) * rBot,
                cx + cos(a1) * rBot, yBot, cz + sin(a1) * rBot,
                cx + cos(a1) * rTop, yTop, cz + sin(a1) * rTop,
                cx + cos(a0) * rTop, yTop, cz + sin(a0) * rTop,
                r, g, bl, rough, met
            )
        }
    }

    private fun cylinderZ(
        b: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        rBack: Float, rFront: Float, len: Float, segs: Int,
        r: Float, g: Float, bl: Float, rough: Float, met: Float
    ) {
        val z0 = cz - len * 0.5f
        val z1 = cz + len * 0.5f
        for (i in 0 until segs) {
            val a0 = i.toFloat() / segs * 2f * PI.toFloat()
            val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
            quad(
                b,
                cx + cos(a0) * rBack, cy + sin(a0) * rBack, z0,
                cx + cos(a1) * rBack, cy + sin(a1) * rBack, z0,
                cx + cos(a1) * rFront, cy + sin(a1) * rFront, z1,
                cx + cos(a0) * rFront, cy + sin(a0) * rFront, z1,
                r, g, bl, rough, met
            )
        }
    }

    private fun sphere(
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
