package com.example.game.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Extra-tier high-detail sculpted racing jet ski hull & cockpit meshes.
 * Only selected when GraphicsQuality.EXTRA is active so Low–High stay ultra-light.
 *
 * Keeps the exact orange, black, and white painted-metal livery (metalness ~0.90,
 * roughness ~0.25) with brushed steel hardware (metalness ~0.94, roughness ~0.22)
 * and continuous longitudinal UVs for crisp panel lines, rivets, and scratches.
 *
 * Vertex layout: pos(3), normal(3), uv(2), colorRough(4), metallic(1) = 13 floats
 */
class ExtraDetailJetSkiMeshes {
    val hullExtraMesh: GpuMesh
    val handlebarExtraMesh: GpuMesh
    val hullIndexCount: Int
    val handlebarIndexCount: Int

    init {
        val attribs = intArrayOf(3, 3, 2, 4, 1)
        val hb = MeshBuilder(32768, 16384)
        buildExtraHull(hb)
        hullExtraMesh = hb.build(attribs)
        hullIndexCount = hullExtraMesh.indexCount

        val bb = MeshBuilder(12288, 6144)
        buildExtraHandlebars(bb)
        handlebarExtraMesh = bb.build(attribs)
        handlebarIndexCount = handlebarExtraMesh.indexCount
    }

    fun release() {
        hullExtraMesh.release()
        handlebarExtraMesh.release()
    }

    companion object {
        const val STRIDE_FLOATS = 13

        // Control stations interpolated smoothly via Catmull-Rom to 21 stations
        private data class Station(
            val z: Float,
            val halfW: Float,
            val keelY: Float,
            val chineY: Float,
            val deckY: Float,
            val crownH: Float
        )

        private val CONTROL_STATIONS = listOf(
            Station(-1.72f, 0.56f, -0.09f, 0.14f, 0.44f, 0.09f),
            Station(-1.14f, 0.67f, -0.16f, 0.11f, 0.48f, 0.10f),
            Station(-0.36f, 0.73f, -0.18f, 0.11f, 0.52f, 0.11f),
            Station( 0.38f, 0.69f, -0.16f, 0.14f, 0.58f, 0.12f),
            Station( 1.05f, 0.50f, -0.08f, 0.21f, 0.60f, 0.11f),
            Station( 1.56f, 0.25f,  0.04f, 0.28f, 0.52f, 0.08f),
            Station( 1.90f, 0.04f,  0.22f, 0.36f, 0.42f, 0.04f)
        )

        private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
            val t2 = t * t
            val t3 = t2 * t
            return 0.5f * (
                (2f * p1) +
                    (-p0 + p2) * t +
                    (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                    (-p0 + 3f * p1 - 3f * p2 + p3) * t3
                )
        }

        private fun sampleStations(subdivisionsPerSeg: Int = 3): List<Station> {
            val out = ArrayList<Station>((CONTROL_STATIONS.size - 1) * subdivisionsPerSeg + 1)
            val n = CONTROL_STATIONS.size
            for (i in 0 until n - 1) {
                val p0 = CONTROL_STATIONS[(i - 1).coerceAtLeast(0)]
                val p1 = CONTROL_STATIONS[i]
                val p2 = CONTROL_STATIONS[i + 1]
                val p3 = CONTROL_STATIONS[(i + 2).coerceAtMost(n - 1)]
                for (s in 0 until subdivisionsPerSeg) {
                    val t = s.toFloat() / subdivisionsPerSeg
                    out.add(
                        Station(
                            z = catmullRom(p0.z, p1.z, p2.z, p3.z, t),
                            halfW = catmullRom(p0.halfW, p1.halfW, p2.halfW, p3.halfW, t).coerceAtLeast(0.03f),
                            keelY = catmullRom(p0.keelY, p1.keelY, p2.keelY, p3.keelY, t),
                            chineY = catmullRom(p0.chineY, p1.chineY, p2.chineY, p3.chineY, t),
                            deckY = catmullRom(p0.deckY, p1.deckY, p2.deckY, p3.deckY, t),
                            crownH = catmullRom(p0.crownH, p1.crownH, p2.crownH, p3.crownH, t).coerceAtLeast(0.02f)
                        )
                    )
                }
            }
            out.add(CONTROL_STATIONS.last())
            return out
        }

        /** Pure-Kotlin builder entry point for both GPU creation and JVM unit tests. */
        fun buildExtraHull(b: MeshBuilder) {
            val stations = sampleStations(subdivisionsPerSeg = 3)
            for (i in 0 until stations.size - 1) {
                val s0 = stations[i]
                val s1 = stations[i + 1]
                val v0 = i * 0.17f
                val v1 = (i + 1) * 0.17f
                val segT = i.toFloat() / (stations.size - 1).coerceAtLeast(1)

                // Multi-panel deep-V lower hull with hydrodynamic lifting strakes
                val str0x = s0.halfW * 0.50f; val str0y = s0.keelY + (s0.chineY - s0.keelY) * 0.42f - 0.022f
                val str1x = s1.halfW * 0.50f; val str1y = s1.keelY + (s1.chineY - s1.keelY) * 0.42f - 0.022f
                val strStep0y = str0y + 0.026f; val strStep1y = str1y + 0.026f
                val hullDarkR = 0.06f; val hullDarkG = 0.07f; val hullDarkB = 0.09f

                // Keel -> lifting strake -> chine (both sides)
                quadMirrored(b, 0f, s0.keelY, s0.z, str0x, str0y, s0.z, str1x, str1y, s1.z, 0f, s1.keelY, s1.z, 0f, v0, 0.5f, v1, hullDarkR, hullDarkG, hullDarkB, 0.27f, 0.88f)
                quadMirrored(b, str0x, str0y, s0.z, str0x * 1.04f, strStep0y, s0.z, str1x * 1.04f, strStep1y, s1.z, str1x, str1y, s1.z, 0.5f, v0, 0.6f, v1, 0.09f, 0.10f, 0.12f, 0.24f, 0.90f)
                quadMirrored(b, str0x * 1.04f, strStep0y, s0.z, s0.halfW, s0.chineY, s0.z, s1.halfW, s1.chineY, s1.z, str1x * 1.04f, strStep1y, s1.z, 0.6f, v0, 1f, v1, hullDarkR, hullDarkG, hullDarkB, 0.27f, 0.88f)

                // Rounded tumblehome side topside (2 vertical curved bands + beveled gunwale)
                val sideMid0x = s0.halfW * 0.97f; val sideMid0y = (s0.chineY + s0.deckY) * 0.52f
                val sideMid1x = s1.halfW * 0.97f; val sideMid1y = (s1.chineY + s1.deckY) * 0.52f
                val gun0x = s0.halfW * 0.87f; val gun0y = s0.deckY
                val gun1x = s1.halfW * 0.87f; val gun1y = s1.deckY

                val r: Float; val g: Float; val bl: Float; val met: Float; val rough: Float
                when {
                    segT < 0.18f -> { r = 0.08f; g = 0.09f; bl = 0.11f; met = 0.90f; rough = 0.25f } // Metallic black stern
                    segT in 0.34f..0.48f -> { r = 0.90f; g = 0.92f; bl = 0.94f; met = 0.86f; rough = 0.24f } // Crisp white stripe
                    else -> { r = 0.96f; g = 0.36f; bl = 0.05f; met = 0.90f; rough = 0.25f } // Racing orange painted metal
                }
                quadMirrored(b, s0.halfW, s0.chineY, s0.z, sideMid0x, sideMid0y, s0.z, sideMid1x, sideMid1y, s1.z, s1.halfW, s1.chineY, s1.z, 0f, v0, 0.28f, v1, r, g, bl, rough, met)
                quadMirrored(b, sideMid0x, sideMid0y, s0.z, gun0x, gun0y, s0.z, gun1x, gun1y, s1.z, sideMid1x, sideMid1y, s1.z, 0.28f, v0, 0.54f, v1, r, g, bl, rough, met)

                // Raised brushed-steel curved rub rail hugging every hull station along chine/mid-side!
                val rr0x = s0.halfW * 1.015f; val rr1x = s1.halfW * 1.015f
                val rr0yB = s0.chineY + 0.02f; val rr0yT = s0.chineY + 0.06f
                val rr1yB = s1.chineY + 0.02f; val rr1yT = s1.chineY + 0.06f
                quadMirrored(b, rr0x, rr0yB, s0.z, rr0x, rr0yT, s0.z, rr1x, rr1yT, s1.z, rr1x, rr1yB, s1.z, 0f, v0, 0.15f, v1, 0.62f, 0.66f, 0.71f, 0.22f, 0.94f)

                // Crowned 2-band curved top deck
                val dMid0x = gun0x * 0.50f; val dMid0y = s0.deckY + s0.crownH * 0.72f
                val dMid1x = gun1x * 0.50f; val dMid1y = s1.deckY + s1.crownH * 0.72f
                val dTop0y = s0.deckY + s0.crownH; val dTop1y = s1.deckY + s1.crownH
                val deckCol = when {
                    segT >= 0.64f -> Triple(0.96f, 0.36f, 0.05f)
                    segT in 0.48f..0.64f -> Triple(0.90f, 0.92f, 0.94f)
                    else -> Triple(0.08f, 0.09f, 0.11f)
                }
                val deckMet = if (segT in 0.48f..0.64f) 0.86f else 0.90f
                quadMirrored(b, gun0x, gun0y, s0.z, dMid0x, dMid0y, s0.z, dMid1x, dMid1y, s1.z, gun1x, gun1y, s1.z, 0.54f, v0, 0.78f, v1, deckCol.first, deckCol.second, deckCol.third, 0.25f, deckMet)
                quadMirrored(b, dMid0x, dMid0y, s0.z, 0f, dTop0y, s0.z, 0f, dTop1y, s1.z, dMid1x, dMid1y, s1.z, 0.78f, v0, 1.0f, v1, deckCol.first, deckCol.second, deckCol.third, 0.24f, deckMet)
            }

            val st = stations.first()
            // Sculpted rear transom plate + rubber bumper + brushed-steel exhaust ports & tie-down U-bolts
            box(b, 0f, 0.22f, st.z - 0.04f, st.halfW * 1.88f, 0.48f, 0.14f, 0.07f, 0.08f, 0.10f, 0.46f, 0.18f)
            box(b, 0f, 0.45f, st.z - 0.08f, st.halfW * 1.62f, 0.05f, 0.07f, 0.64f, 0.68f, 0.73f, 0.22f, 0.94f)
            for (side in floatArrayOf(-1f, 1f)) {
                // Rear trim-tab stabilizer fins
                box(b, side * 0.36f, -0.02f, st.z - 0.10f, 0.18f, 0.024f, 0.22f, 0.58f, 0.62f, 0.67f, 0.22f, 0.94f)
                // Exhaust port ring
                cylinderZ(b, side * 0.34f, 0.28f, st.z - 0.11f, 0.048f, 0.042f, 0.08f, 12, 0.58f, 0.62f, 0.67f, 0.22f, 0.95f)
                // Brushed-steel tie-down U-bolt loop
                box(b, side * 0.46f, 0.49f, st.z - 0.06f, 0.04f, 0.06f, 0.025f, 0.66f, 0.70f, 0.75f, 0.20f, 0.95f)
                // Non-slip ribbed footwell tread strips
                for (t in 0..3) {
                    box(b, side * 0.39f, 0.46f, -1.28f + t * 0.20f, 0.20f, 0.02f, 0.055f, 0.05f, 0.06f, 0.07f, 0.90f, 0.02f)
                }
            }

            // Detailed multi-ring brushed-steel jet propulsion nozzle with inner bore & cross-vanes
            cylinderZ(b, 0f, 0.08f, -1.86f, 0.18f, 0.16f, 0.20f, 18, 0.62f, 0.66f, 0.72f, 0.22f, 0.95f)
            cylinderZ(b, 0f, 0.08f, -1.97f, 0.155f, 0.125f, 0.18f, 18, 0.56f, 0.60f, 0.66f, 0.24f, 0.94f)
            // Internal steering deflector vanes
            box(b, 0f, 0.08f, -2.01f, 0.21f, 0.020f, 0.10f, 0.44f, 0.48f, 0.54f, 0.26f, 0.92f)
            box(b, 0f, 0.08f, -2.01f, 0.020f, 0.21f, 0.10f, 0.44f, 0.48f, 0.54f, 0.26f, 0.92f)
            // Outer dark shroud interior ring
            cylinderZ(b, 0f, 0.08f, -2.05f, 0.09f, 0.09f, 0.04f, 14, 0.04f, 0.05f, 0.06f, 0.70f, 0.20f)

            // Swept hydrodynamic side sponsons with beveled leading edges, keel fins & bolts
            for (side in floatArrayOf(-1f, 1f)) {
                box(b, side * 0.59f, 0.24f, -1.25f, 0.14f, 0.19f, 0.78f, 0.07f, 0.08f, 0.10f, 0.25f, 0.90f)
                box(b, side * 0.66f, 0.26f, -1.25f, 0.03f, 0.068f, 0.68f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
                // Beveled leading edge wedge
                box(b, side * 0.59f, 0.23f, -0.80f, 0.12f, 0.13f, 0.16f, 0.08f, 0.09f, 0.11f, 0.25f, 0.90f)
                // Lower hydrodynamic blade fin
                box(b, side * 0.62f, 0.12f, -1.28f, 0.026f, 0.08f, 0.64f, 0.60f, 0.64f, 0.69f, 0.22f, 0.94f)
                // Steel mounting bolts
                for (bz in floatArrayOf(-1.52f, -1.25f, -0.98f)) {
                    cylinderX(b, side * 0.675f, 0.26f, bz, 0.016f, 0.016f, 0.02f, 8, 0.70f, 0.73f, 0.78f, 0.18f, 0.96f)
                }
            }

            // Contoured multi-tier racing saddle seat with bolster ribs, knee pads & twin tail humps
            box(b, 0f, 0.66f, -0.34f, 0.46f, 0.22f, 1.20f, 0.07f, 0.07f, 0.09f, 0.86f, 0.02f)
            box(b, 0f, 0.77f, -0.34f, 0.40f, 0.06f, 1.06f, 0.08f, 0.08f, 0.10f, 0.84f, 0.02f)
            // Ribbed stitched seat grip bands
            for (rib in 0..5) {
                box(b, 0f, 0.805f, -0.72f + rib * 0.15f, 0.34f, 0.018f, 0.045f, 0.14f, 0.15f, 0.18f, 0.78f, 0.04f)
            }
            // Sculpted painted metallic orange tail bolster & twin sport humps
            box(b, 0f, 0.82f, -0.93f, 0.42f, 0.17f, 0.20f, 0.94f, 0.34f, 0.05f, 0.25f, 0.90f)
            box(b, 0.15f, 0.91f, -0.95f, 0.10f, 0.06f, 0.16f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
            box(b, -0.15f, 0.91f, -0.95f, 0.10f, 0.06f, 0.16f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
            // Side knee grip pads
            box(b, 0.24f, 0.72f, 0.02f, 0.03f, 0.12f, 0.34f, 0.05f, 0.06f, 0.07f, 0.90f, 0.02f)
            box(b, -0.24f, 0.72f, 0.02f, 0.03f, 0.12f, 0.34f, 0.05f, 0.06f, 0.07f, 0.90f, 0.02f)

            // Front sculpted cowl + white racing stripe + twin louver cooling scoops + aero mirrors
            box(b, 0f, 0.71f, 0.74f, 0.64f, 0.30f, 0.84f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
            box(b, 0f, 0.73f, 1.17f, 0.36f, 0.15f, 0.06f, 0.90f, 0.92f, 0.94f, 0.23f, 0.86f)
            box(b, 0f, 0.87f, 0.94f, 0.22f, 0.03f, 0.44f, 0.90f, 0.92f, 0.94f, 0.23f, 0.86f)
            for (side in floatArrayOf(-1f, 1f)) {
                // Cooling intake housing & 3 angled brushed-steel louver slats
                box(b, side * 0.23f, 0.87f, 0.96f, 0.14f, 0.035f, 0.32f, 0.06f, 0.07f, 0.09f, 0.30f, 0.85f)
                for (sl in 0..2) {
                    box(b, side * 0.23f, 0.892f, 0.86f + sl * 0.095f, 0.125f, 0.016f, 0.032f, 0.62f, 0.66f, 0.71f, 0.22f, 0.94f)
                }
                // Aero wing mirror stalk + streamlined housing + chrome mirror face
                box(b, side * 0.34f, 0.86f, 0.78f, 0.09f, 0.035f, 0.07f, 0.08f, 0.09f, 0.11f, 0.28f, 0.85f)
                box(b, side * 0.42f, 0.91f, 0.76f, 0.14f, 0.075f, 0.10f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
                box(b, side * 0.42f, 0.91f, 0.708f, 0.11f, 0.055f, 0.015f, 0.74f, 0.78f, 0.84f, 0.08f, 0.96f)
            }

            // Curved wrap-around dark-smoke windscreen (multi-segment arc!) + brushed-steel lower bezel
            val wsSegs = 10
            for (s in 0 until wsSegs) {
                val a0 = -1.05f + (s.toFloat() / wsSegs) * 2.10f
                val a1 = -1.05f + ((s + 1).toFloat() / wsSegs) * 2.10f
                val rW = 0.27f; val rD = 0.21f; val baseZ = 0.64f; val baseY = 0.86f
                val x0b = sin(a0) * rW; val z0b = baseZ + cos(a0) * rD
                val x1b = sin(a1) * rW; val z1b = baseZ + cos(a1) * rD
                val x0t = x0b * 0.78f; val z0t = z0b - 0.16f; val y0t = baseY + 0.16f
                val x1t = x1b * 0.78f; val z1t = z1b - 0.16f; val y1t = baseY + 0.16f
                quadUv(b, x0b, baseY, z0b, x1b, baseY, z1b, x1t, y1t, z1t, x0t, y0t, z0t, s.toFloat() / wsSegs, 0f, (s + 1).toFloat() / wsSegs, 1f, 0.04f, 0.05f, 0.07f, 0.06f, 0.85f)
                // Brushed-steel lower bezel trim strip
                quadUv(b, x0b * 1.03f, baseY - 0.015f, z0b + 0.01f, x1b * 1.03f, baseY - 0.015f, z1b + 0.01f, x1b * 1.01f, baseY + 0.02f, z1b + 0.004f, x0b * 1.01f, baseY + 0.02f, z0b + 0.004f, s.toFloat() / wsSegs, 0f, (s + 1).toFloat() / wsSegs, 0.1f, 0.64f, 0.68f, 0.73f, 0.20f, 0.95f)
            }

            // Brushed-steel bow grab rail & tow ring
            box(b, 0f, 0.56f, 1.62f, 0.18f, 0.032f, 0.06f, 0.66f, 0.70f, 0.75f, 0.20f, 0.95f)
            cylinderZ(b, 0f, 0.44f, 1.84f, 0.042f, 0.042f, 0.05f, 10, 0.66f, 0.70f, 0.75f, 0.20f, 0.95f)
        }

        /** Pure-Kotlin race cockpit builder entry point for both GPU creation and JVM unit tests. */
        fun buildExtraHandlebars(b: MeshBuilder) {
            // Tapered steering column + gusseted riser clamp + hex bolt heads
            cylinderY(b, 0f, 0.83f, 0.46f, 0.085f, 0.065f, 0.24f, 14, 0.08f, 0.09f, 0.11f, 0.28f, 0.86f)
            box(b, 0f, 1.08f, 0.45f, 0.19f, 0.08f, 0.11f, 0.58f, 0.62f, 0.68f, 0.22f, 0.94f)
            for (sx in floatArrayOf(-0.065f, 0.065f)) {
                for (sz in floatArrayOf(0.42f, 0.48f)) {
                    cylinderY(b, sx, 1.12f, sz, 0.015f, 0.015f, 0.018f, 6, 0.72f, 0.75f, 0.80f, 0.18f, 0.96f)
                }
            }

            // Swept brushed-steel handlebar tube (multi-segment bent geometry!)
            for (side in floatArrayOf(-1f, 1f)) {
                val segPts = listOf(
                    Triple(0.06f * side, 1.09f, 0.45f),
                    Triple(0.20f * side, 1.11f, 0.44f),
                    Triple(0.32f * side, 1.10f, 0.41f),
                    Triple(0.46f * side, 1.085f, 0.37f)
                )
                for (k in 0 until segPts.size - 1) {
                    val p0 = segPts[k]; val p1 = segPts[k + 1]
                    tubeSegment(b, p0.first, p0.second, p0.third, p1.first, p1.second, p1.third, 0.024f, 10, 0.62f, 0.66f, 0.71f, 0.22f, 0.94f)
                }
                // Ribbed rubber grip + flanged collar + anodized orange bar-end cap
                tubeSegment(b, 0.33f * side, 1.095f, 0.405f, 0.48f * side, 1.082f, 0.365f, 0.032f, 12, 0.06f, 0.07f, 0.09f, 0.88f, 0.0f)
                for (rib in 0..3) {
                    val rt = rib / 3f
                    val rx = (0.35f + rt * 0.11f) * side
                    val ry = 1.093f - rt * 0.009f
                    val rz = 0.40f - rt * 0.032f
                    tubeSegment(b, rx, ry, rz, rx + 0.012f * side, ry - 0.001f, rz - 0.003f, 0.036f, 10, 0.10f, 0.11f, 0.13f, 0.85f, 0.02f)
                }
                box(b, 0.325f * side, 1.096f, 0.406f, 0.022f, 0.088f, 0.088f, 0.08f, 0.09f, 0.11f, 0.72f, 0.05f)
                box(b, 0.49f * side, 1.082f, 0.362f, 0.025f, 0.066f, 0.066f, 0.96f, 0.36f, 0.05f, 0.24f, 0.90f)
            }

            // Right thumb throttle lever & left brake/trim lever
            box(b, 0.34f, 1.06f, 0.44f, 0.03f, 0.022f, 0.085f, 0.58f, 0.62f, 0.68f, 0.22f, 0.94f)
            box(b, -0.37f, 1.065f, 0.435f, 0.11f, 0.018f, 0.025f, 0.58f, 0.62f, 0.68f, 0.22f, 0.94f)
            // Orange handlebar center pad + kill-switch lanyard clip
            box(b, 0f, 1.125f, 0.445f, 0.20f, 0.065f, 0.085f, 0.96f, 0.36f, 0.05f, 0.25f, 0.88f)
            box(b, -0.22f, 1.115f, 0.415f, 0.045f, 0.045f, 0.05f, 0.92f, 0.18f, 0.12f, 0.45f, 0.10f)
            // Angled digital race dash display pod
            box(b, 0f, 1.055f, 0.55f, 0.16f, 0.075f, 0.04f, 0.05f, 0.06f, 0.08f, 0.10f, 0.80f)
            box(b, 0f, 1.055f, 0.526f, 0.135f, 0.052f, 0.01f, 0.14f, 0.56f, 0.66f, 0.08f, 0.30f)
        }

        private fun quadMirrored(
            b: MeshBuilder,
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            u0: Float, v0: Float, u1: Float, v1: Float,
            r: Float, g: Float, bl: Float, rough: Float, met: Float
        ) {
            quadUv(b, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, u0, v0, u1, v1, r, g, bl, rough, met)
            quadUv(b, -x1, y1, z1, -x0, y0, z0, -x3, y3, z3, -x2, y2, z2, u0, v0, u1, v1, r, g, bl, rough, met)
        }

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
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            nx /= len; ny /= len; nz /= len
            val base = b.vertexCount(STRIDE_FLOATS)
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
            quadUv(b, cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
            quadUv(b, cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
            quadUv(b, cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
            quadUv(b, cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
            quadUv(b, cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
            quadUv(b, cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz, cx + hx, cy - hy, cz + hz, cx - hx, cy - hy, cz + hz, 0f, 0f, 1f, 1f, r, g, bl, rough, met)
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
                quadUv(
                    b,
                    cx + cos(a0) * rBot, yBot, cz + sin(a0) * rBot,
                    cx + cos(a1) * rBot, yBot, cz + sin(a1) * rBot,
                    cx + cos(a1) * rTop, yTop, cz + sin(a1) * rTop,
                    cx + cos(a0) * rTop, yTop, cz + sin(a0) * rTop,
                    i.toFloat() / segs, 0f, (i + 1).toFloat() / segs, 1f,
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
            val z0 = cz - len * 0.5f; val z1 = cz + len * 0.5f
            for (i in 0 until segs) {
                val a0 = i.toFloat() / segs * 2f * PI.toFloat()
                val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
                quadUv(
                    b,
                    cx + cos(a0) * rBack, cy + sin(a0) * rBack, z0,
                    cx + cos(a1) * rBack, cy + sin(a1) * rBack, z0,
                    cx + cos(a1) * rFront, cy + sin(a1) * rFront, z1,
                    cx + cos(a0) * rFront, cy + sin(a0) * rFront, z1,
                    i.toFloat() / segs, 0f, (i + 1).toFloat() / segs, 1f,
                    r, g, bl, rough, met
                )
            }
        }

        private fun cylinderX(
            b: MeshBuilder,
            cx: Float, cy: Float, cz: Float,
            rL: Float, rR: Float, len: Float, segs: Int,
            r: Float, g: Float, bl: Float, rough: Float, met: Float
        ) {
            val x0 = cx - len * 0.5f; val x1 = cx + len * 0.5f
            for (i in 0 until segs) {
                val a0 = i.toFloat() / segs * 2f * PI.toFloat()
                val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
                quadUv(
                    b,
                    x0, cy + sin(a0) * rL, cz + cos(a0) * rL,
                    x0, cy + sin(a1) * rL, cz + cos(a1) * rL,
                    x1, cy + sin(a1) * rR, cz + cos(a1) * rR,
                    x1, cy + sin(a0) * rR, cz + cos(a0) * rR,
                    i.toFloat() / segs, 0f, (i + 1).toFloat() / segs, 1f,
                    r, g, bl, rough, met
                )
            }
        }

        private fun tubeSegment(
            b: MeshBuilder,
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            radius: Float, segs: Int,
            r: Float, g: Float, bl: Float, rough: Float, met: Float
        ) {
            var dx = x1 - x0; var dy = y1 - y0; var dz = z1 - z0
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.0001f)
            dx /= len; dy /= len; dz /= len
            val upX = if (kotlin.math.abs(dy) < 0.9f) 0f else 1f
            val upY = if (kotlin.math.abs(dy) < 0.9f) 1f else 0f
            val upZ = 0f
            var ux = dy * upZ - dz * upY; var uy = dz * upX - dx * upZ; var uz = dx * upY - dy * upX
            val uLen = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(0.0001f)
            ux /= uLen; uy /= uLen; uz /= uLen
            val vx = dy * uz - dz * uy; val vy = dz * ux - dx * uz; val vz = dx * uy - dy * ux

            for (i in 0 until segs) {
                val a0 = i.toFloat() / segs * 2f * PI.toFloat()
                val a1 = (i + 1).toFloat() / segs * 2f * PI.toFloat()
                val c0 = cos(a0) * radius; val s0 = sin(a0) * radius
                val c1 = cos(a1) * radius; val s1 = sin(a1) * radius
                quadUv(
                    b,
                    x0 + ux * c0 + vx * s0, y0 + uy * c0 + vy * s0, z0 + uz * c0 + vz * s0,
                    x0 + ux * c1 + vx * s1, y0 + uy * c1 + vy * s1, z0 + uz * c1 + vz * s1,
                    x1 + ux * c1 + vx * s1, y1 + uy * c1 + vy * s1, z1 + uz * c1 + vz * s1,
                    x1 + ux * c0 + vx * s0, y1 + uy * c0 + vy * s0, z1 + uz * c0 + vz * s0,
                    i.toFloat() / segs, 0f, (i + 1).toFloat() / segs, 1f,
                    r, g, bl, rough, met
                )
            }
        }
    }
}
