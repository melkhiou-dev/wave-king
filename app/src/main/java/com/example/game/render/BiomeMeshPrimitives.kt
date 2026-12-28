package com.example.game.render

import com.example.game.core.TrackSample
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight animated 3D world actor (e.g., Nile hippos & crocodiles, Norwegian breaching whales,
 * drifting Greenland icebergs & orcas, bobbing Japanese dusk lanterns, floating Canada logs).
 */
class AnimatedBiomeActor(
    val mesh: GpuMesh,
    val material: PbrMaterialTex,
    val baseX: Float,
    val baseY: Float,
    val baseZ: Float,
    val yawDeg: Float,
    val kind: Kind,
    val phase: Float,
    val driftAxisX: Float = 0f,
    val driftAxisZ: Float = 0f,
    val amp: Float = 1f,
    val metallic: Float = 0f,
    val useNormalMap: Boolean = true,
    val useRoughMap: Boolean = true
) {
    enum class Kind {
        BOB_GLIDE,     // Hippos, crocodiles, seals, floating lanterns
        BREACH_ARC,    // Whales and orcas arching smoothly out of the deep lane
        DRIFT_ICEBERG, // Slowly swaying/drifting pack icebergs
        CIRCLE_GLIDE   // Circling coastal seagulls soaring gracefully overhead
    }
}

/**
 * Shared 15-float PBR vertex layout helpers (`pos(3), normal(3), uv(2), tangent(3), colorRough(4)`)
 * used across all 8 procedural photorealistic Wave Kings tracks (#2..#8 and #10).
 *
 * Includes detailed multi-part building builders (projecting balconies, rails, eaves, doorways,
 * sky-deck crowns, porches) and full branching leafy trees / dense palms / layered conifers.
 */
object BiomeMeshPrimitives {

    val PBR_LAYOUT = intArrayOf(3, 3, 2, 3, 4)

    /**
     * 5-station cross-section defining a river bank relative to `s.halfWidth`.
     * Station 0 sits submerged below water & foam; station 1 crosses above y=0 right at the
     * visible shoreline edge (`halfWidth`); stations 2..4 form the beach/mud shelf, tree terrace,
     * and rising bluff/cliff sealing the horizon.
     */
    data class BankProfile(
        val r: Float,
        val g: Float,
        val b: Float,
        val rough: Float,
        val offsets: FloatArray,
        val heights: FloatArray,
        val jitter: Float = 0.35f
    )

    /** Exact linearly interpolated bank surface Y at `distFromHalfWidth` meters outside `s.halfWidth`. */
    fun sampleBankHeight(distFromHalfWidth: Float, profile: BankProfile): Float {
        val offs = profile.offsets
        val hs = profile.heights
        if (offs.isEmpty() || hs.isEmpty()) return 0f
        if (distFromHalfWidth <= offs.first()) return hs.first()
        for (i in 0 until offs.lastIndex) {
            val a = offs[i]
            val b = offs[i + 1]
            if (distFromHalfWidth <= b) {
                val t = if (b > a) (distFromHalfWidth - a) / (b - a) else 0f
                return hs[i] + (hs[i + 1] - hs[i]) * t
            }
        }
        return hs.last()
    }

    /** Exact shoreline water-crossing offset relative to `s.halfWidth` (where bank rises through y = 0). */
    fun waterlineOffset(profile: BankProfile): Float {
        val offs = profile.offsets
        val hs = profile.heights
        for (i in 0 until offs.lastIndex) {
            if (hs[i] <= 0f && hs[i + 1] >= 0f) {
                val span = (hs[i + 1] - hs[i]).coerceAtLeast(0.0001f)
                val t = -hs[i] / span
                return offs[i] + (offs[i + 1] - offs[i]) * t
            }
        }
        return 0f
    }

    /**
     * Builds a continuous 5-station sloping shoreline ribbon along a track spline with
     * smooth wet-to-dry vertex shading and clean fork-mouth openings (no plunging cliff tears).
     */
    fun buildBankRibbon(
        mb: MeshBuilder,
        samples: List<TrackSample>,
        otherSamples: List<TrackSample>,
        closed: Boolean,
        side: Float,
        profile: BankProfile
    ) {
        if (samples.size < 2) return
        val count = if (closed) samples.size else samples.size - 1
        val base = mb.vertexCount(15)
        val segsAcross = profile.offsets.lastIndex
        val stride = segsAcross + 1
        val nearOther = BooleanArray(count + 1)

        // Detect fork openings & overlapping spline crossings at every sample
        for (i in 0..count) {
            val s = samples[i % samples.size]
            val probeX = s.x + s.nx * side * (s.halfWidth + 1.8f)
            val probeZ = s.z + s.nz * side * (s.halfWidth + 1.8f)
            var hit = if (side < 0f) s.skipLeftWall else s.skipRightWall
            if (!hit) {
                for (k in otherSamples.indices) {
                    val o = otherSamples[k]
                    if (hypot(probeX - o.x, probeZ - o.z) < o.halfWidth + 2.6f) {
                        hit = true
                        break
                    }
                }
            }
            nearOther[i] = hit
        }

        val sidePhase = if (side > 0f) 1.7f else 0f
        for (i in 0..count) {
            val s = samples[i % samples.size]
            val vUv = i * 0.44f
            // Smooth deterministic shoreline undulation (adjacent vertices share exact heights — zero tears!)
            val wave1 = sin(i * 0.34f + sidePhase)
            val wave2 = cos(i * 0.71f - sidePhase * 0.6f)
            for (j in 0..segsAcross) {
                val off = profile.offsets[j]
                // Pull outer stations gently tighter on sharp inner curves so triangles never invert
                val distOut = (s.halfWidth + off).coerceAtLeast(s.halfWidth - 1.4f)
                val noise = when (j) {
                    0 -> 0f
                    1 -> wave1 * 0.08f
                    else -> (wave1 * 0.65f + wave2 * 0.35f) * profile.jitter * (0.4f + j * 0.25f)
                }
                val h = profile.heights[j] + noise
                val wx = s.x + s.nx * side * distOut
                val wz = s.z + s.nz * side * distOut

                // Wet darker sheen near the waterline (j=0 submerged bed, j=1 wet lip, j>=2 dry natural bank)
                val shade = when (j) {
                    0 -> 0.46f
                    1 -> 0.66f
                    2 -> 0.88f + wave2 * 0.05f
                    else -> 0.96f + wave1 * 0.06f
                }
                val vertRough = when (j) {
                    0 -> 0.22f
                    1 -> minOf(profile.rough, 0.32f)
                    else -> profile.rough
                }
                val ny = if (j <= 1) 0.76f else if (j == 2) 0.88f else 0.72f
                val nx = -s.nx * side * (if (j <= 1) 0.65f else if (j == 2) 0.47f else 0.68f)
                val nz = -s.nz * side * (if (j <= 1) 0.65f else if (j == 2) 0.47f else 0.68f)
                mb.addFloats(
                    wx, h, wz,
                    nx, ny, nz,
                    (j.toFloat() / segsAcross) * 4.8f, vUv,
                    s.tx, 0f, s.tz,
                    profile.r * shade, profile.g * shade, profile.b * shade, vertRough
                )
            }
        }
        for (i in 0 until count) {
            if (nearOther[i] || nearOther[i + 1]) continue
            for (j in 0 until segsAcross) {
                val a = base + i * stride + j
                mb.addQuad(a, a + 1, a + stride + 1, a + stride)
            }
        }
    }

    /**
     * Legacy overload preserved for compatibility; routes to the continuous 5-station bank profile.
     */
    fun buildBankRibbon(
        mb: MeshBuilder,
        samples: List<TrackSample>,
        otherSamples: List<TrackSample>,
        closed: Boolean,
        side: Float,
        r: Float, g: Float, b: Float,
        rough: Float,
        bankHeights: FloatArray,
        bankOutStep: Float,
        rng: Random,
        jitter: Float = 0.5f
    ) {
        val h1 = bankHeights.getOrElse(0) { -1.8f }
        val h2 = bankHeights.getOrElse(1) { 1.2f }
        val h3 = bankHeights.getOrElse(2) { 4.2f }
        val h4 = bankHeights.getOrElse(3) { 9.0f }
        val profile = BankProfile(
            r = r, g = g, b = b, rough = rough,
            offsets = floatArrayOf(-1.1f, 0.0f, 2.6f, 9.5f, bankOutStep),
            heights = floatArrayOf(h1, 0.30f, h2, h3, h4),
            jitter = jitter
        )
        buildBankRibbon(mb, samples, otherSamples, closed, side, profile)
    }

    /** Natural half-submerged boulder/pebble cluster hugging the wet waterline (never floating). */
    fun addShoreRockCluster(
        mb: MeshBuilder,
        x: Float,
        groundY: Float,
        z: Float,
        scale: Float,
        r: Float,
        g: Float,
        b: Float,
        rng: Random
    ) {
        val baseY = groundY - 0.55f * scale
        addTaperedColumn(
            mb, x, baseY, z,
            rBottom = 1.05f * scale,
            rTop = 0.56f * scale,
            height = 1.15f * scale,
            sides = 6,
            r = r, g = g, b = b,
            rough = 0.78f,
            wobble = 0.34f,
            rng = rng
        )
        val ox = (rng.nextFloat() - 0.5f) * 1.3f * scale
        val oz = (rng.nextFloat() - 0.5f) * 1.3f * scale
        addTaperedColumn(
            mb, x + ox, baseY + 0.05f, z + oz,
            rBottom = 0.62f * scale,
            rTop = 0.32f * scale,
            height = 0.72f * scale,
            sides = 5,
            r = r * 0.90f, g = g * 0.92f, b = b * 0.94f,
            rough = 0.74f,
            wobble = 0.32f,
            rng = rng
        )
    }

    /** Oriented axis-aligned PBR box with clean UVs & tangent basis. */
    fun addBox(
        mb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        w: Float, h: Float, d: Float,
        yawRad: Float,
        r: Float, g: Float, b: Float,
        rough: Float,
        uvScale: Float = 0.25f
    ) {
        addBoxUv(mb, cx, baseY, cz, w, h, d, yawRad, r, g, b, rough, w * uvScale, d * uvScale, h * uvScale)
    }

    /** Oriented PBR box with explicit UV tile counts per axis (ideal for window facade grids). */
    fun addBoxUv(
        mb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        w: Float, h: Float, d: Float,
        yawRad: Float,
        r: Float, g: Float, b: Float,
        rough: Float,
        uW: Float, uD: Float, vH: Float
    ) {
        val hw = w * 0.5f
        val hd = d * 0.5f
        val cs = cos(yawRad)
        val sn = sin(yawRad)

        fun pt(lx: Float, ly: Float, lz: Float): FloatArray = floatArrayOf(
            cx + lx * cs + lz * sn,
            baseY + ly,
            cz - lx * sn + lz * cs
        )
        fun dir(lx: Float, ly: Float, lz: Float): FloatArray = floatArrayOf(
            lx * cs + lz * sn,
            ly,
            -lx * sn + lz * cs
        )
        fun face(
            p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray,
            n: FloatArray, t: FloatArray, uMax: Float, vMax: Float, shade: Float
        ) {
            val vb = mb.vertexCount(15)
            mb.addFloats(p0[0], p0[1], p0[2], n[0], n[1], n[2], 0f, vMax, t[0], t[1], t[2], r * shade, g * shade, b * shade, rough)
            mb.addFloats(p1[0], p1[1], p1[2], n[0], n[1], n[2], uMax, vMax, t[0], t[1], t[2], r * shade, g * shade, b * shade, rough)
            mb.addFloats(p2[0], p2[1], p2[2], n[0], n[1], n[2], uMax, 0f, t[0], t[1], t[2], r * shade, g * shade, b * shade, rough)
            mb.addFloats(p3[0], p3[1], p3[2], n[0], n[1], n[2], 0f, 0f, t[0], t[1], t[2], r * shade, g * shade, b * shade, rough)
            mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
        }

        val p000 = pt(-hw, 0f, -hd)
        val p100 = pt(hw, 0f, -hd)
        val p110 = pt(hw, h, -hd)
        val p010 = pt(-hw, h, -hd)
        val p001 = pt(-hw, 0f, hd)
        val p101 = pt(hw, 0f, hd)
        val p111 = pt(hw, h, hd)
        val p011 = pt(-hw, h, hd)

        val cuW = uW.coerceAtLeast(0.5f)
        val cuD = uD.coerceAtLeast(0.5f)
        val cvH = vH.coerceAtLeast(0.5f)

        face(p001, p101, p111, p011, dir(0f, 0f, 1f), dir(1f, 0f, 0f), cuW, cvH, 0.96f)
        face(p100, p000, p010, p110, dir(0f, 0f, -1f), dir(-1f, 0f, 0f), cuW, cvH, 0.90f)
        face(p101, p100, p110, p111, dir(1f, 0f, 0f), dir(0f, 0f, -1f), cuD, cvH, 0.92f)
        face(p000, p001, p011, p010, dir(-1f, 0f, 0f), dir(0f, 0f, 1f), cuD, cvH, 0.86f)
        face(p011, p111, p110, p010, floatArrayOf(0f, 1f, 0f), dir(1f, 0f, 0f), cuW, cuD, 1.0f)
    }

    /** Multi-part modern waterfront skyscraper with glass curtain wall, lobby canopy, sky-deck balconies & crown. */
    fun addDetailedSkyscraper(
        facadeMb: MeshBuilder,
        trimMb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        w: Float, h: Float, d: Float,
        yawRad: Float,
        inDirX: Float, inDirZ: Float,
        r: Float, g: Float, b: Float,
        rng: Random
    ) {
        // Glass curtain wall main shaft with crisp tiled window grid
        val uW = (w / 6.5f).coerceAtLeast(1f)
        val uD = (d / 6.5f).coerceAtLeast(1f)
        val vH = (h / 16f).coerceAtLeast(1f)
        addBoxUv(facadeMb, cx, baseY, cz, w, h, d, yawRad, r, g, b, 0.24f, uW, uD, vH)

        // Stone/concrete podium base & waterfront entrance canopy projecting toward water
        addBox(trimMb, cx, baseY, cz, w + 0.8f, 3.6f, d + 0.8f, yawRad, 0.68f, 0.70f, 0.74f, 0.74f)
        val frontDist = (if (kotlin.math.abs(inDirX * sin(yawRad) + inDirZ * cos(yawRad)) > 0.5f) d else w) * 0.5f
        addBox(trimMb, cx + inDirX * (frontDist + 1.0f), baseY + 3.4f, cz + inDirZ * (frontDist + 1.0f), w * 0.56f, 0.45f, 2.2f, yawRad, 0.44f, 0.48f, 0.54f, 0.48f)

        // Horizontal projecting terrace/balcony slabs every ~12m facing the harbor
        val levels = (h / 13f).toInt().coerceIn(1, 3)
        for (lvl in 1..levels) {
            val ly = baseY + lvl * (h / (levels + 1f))
            addBox(trimMb, cx, ly, cz, w + 0.9f, 0.55f, d + 0.9f, yawRad, 0.76f, 0.78f, 0.82f, 0.64f)
            // Projecting waterfront glass/steel balcony rail
            addBox(trimMb, cx + inDirX * (frontDist + 0.65f), ly + 0.55f, cz + inDirZ * (frontDist + 0.65f), w * 0.68f, 0.85f, 0.18f, yawRad, 0.34f, 0.40f, 0.46f, 0.38f)
        }

        // Upper setback penthouse tower + roof parapet + spire mast
        val topW = w * 0.64f
        val topD = d * 0.64f
        val topH = 6f + rng.nextFloat() * 7.5f
        addBoxUv(facadeMb, cx, baseY + h, cz, topW, topH, topD, yawRad, r * 0.94f, g * 0.96f, b * 1.02f, 0.22f, (topW / 6f).coerceAtLeast(1f), (topD / 6f).coerceAtLeast(1f), 1f)
        addBox(trimMb, cx, baseY + h, cz, w + 0.7f, 0.75f, d + 0.7f, yawRad, 0.56f, 0.60f, 0.66f, 0.68f)
        if (rng.nextFloat() < 0.65f) {
            addTaperedColumn(trimMb, cx, baseY + h + topH, cz, 0.24f, 0.06f, 6.5f + rng.nextFloat() * 6f, 5, 0.76f, 0.80f, 0.84f, 0.32f)
        }
    }

    /** Multi-part town / riverside building with window facade, ground door plinth, projecting balcony & roof. */
    fun addDetailedBuilding(
        facadeMb: MeshBuilder,
        roofMb: MeshBuilder,
        trimMb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        w: Float, h: Float, d: Float,
        yawRad: Float,
        inDirX: Float, inDirZ: Float,
        r: Float, g: Float, b: Float,
        roofR: Float, roofG: Float, roofB: Float
    ) {
        addBoxUv(facadeMb, cx, baseY, cz, w, h, d, yawRad, r, g, b, 0.78f, (w / 7.5f).coerceAtLeast(1f), (d / 7.5f).coerceAtLeast(1f), (h / 8.5f).coerceAtLeast(1f))
        // Stone plinth & cornice
        addBox(trimMb, cx, baseY, cz, w + 0.35f, 1.0f, d + 0.35f, yawRad, 0.72f, 0.68f, 0.62f, 0.84f)
        addBox(trimMb, cx, baseY + h - 0.35f, cz, w + 0.65f, 0.55f, d + 0.65f, yawRad, 0.84f, 0.80f, 0.74f, 0.72f)
        // Projecting 2nd-floor balcony slab + railing facing the water
        val frontDist = d * 0.5f + 0.45f
        val balcY = baseY + h * 0.44f
        addBox(trimMb, cx + inDirX * frontDist, balcY, cz + inDirZ * frontDist, w * 0.58f, 0.28f, 1.15f, yawRad, 0.82f, 0.78f, 0.72f, 0.76f)
        addBox(trimMb, cx + inDirX * (frontDist + 0.48f), balcY + 0.28f, cz + inDirZ * (frontDist + 0.48f), w * 0.58f, 0.85f, 0.16f, yawRad, 0.28f, 0.30f, 0.32f, 0.56f)
        // Ground-floor wooden entry door awning
        addBox(roofMb, cx + inDirX * (d * 0.5f + 0.38f), baseY + 2.8f, cz + inDirZ * (d * 0.5f + 0.38f), 2.8f, 0.24f, 0.95f, yawRad, roofR * 0.9f, roofG * 0.9f, roofB * 0.9f, 0.82f)
        // Overhanging pitched roof pyramid/hip cap
        addTaperedColumn(roofMb, cx, baseY + h + 0.15f, cz, maxOf(w, d) * 0.72f, 0.65f, 2.8f, 4, roofR, roofG, roofB, 0.86f)
    }

    /** Detailed lakeside timber cabin (Canada / Four Seasons) with stone base, front porch, posts & chimney. */
    fun addDetailedCabin(
        facadeMb: MeshBuilder,
        woodMb: MeshBuilder,
        roofMb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        yawRad: Float,
        inDirX: Float, inDirZ: Float
    ) {
        addBox(roofMb, cx, baseY, cz, 7.2f, 0.7f, 6.2f, yawRad, 0.56f, 0.54f, 0.52f, 0.88f)
        addBoxUv(facadeMb, cx, baseY + 0.7f, cz, 6.8f, 4.0f, 5.4f, yawRad, 0.88f, 0.72f, 0.56f, 0.80f, 1.0f, 0.85f, 0.65f)
        // Front porch deck + twin corner support posts + railing
        val px = cx + inDirX * 3.4f
        val pz = cz + inDirZ * 3.4f
        addBox(woodMb, px, baseY + 0.55f, pz, 6.8f, 0.26f, 2.0f, yawRad, 0.64f, 0.44f, 0.28f, 0.84f)
        val rx = -inDirZ * 2.8f
        val rz = inDirX * 2.8f
        addTaperedColumn(woodMb, px + rx, baseY + 0.8f, pz + rz, 0.14f, 0.12f, 3.6f, 5, 0.52f, 0.34f, 0.22f, 0.84f)
        addTaperedColumn(woodMb, px - rx, baseY + 0.8f, pz - rz, 0.14f, 0.12f, 3.6f, 5, 0.52f, 0.34f, 0.22f, 0.84f)
        // Overhanging pitched timber roof + stone chimney
        addTaperedColumn(roofMb, cx, baseY + 4.6f, cz, 5.4f, 0.5f, 2.8f, 4, 0.44f, 0.26f, 0.20f, 0.88f)
        addBox(roofMb, cx - inDirX * 1.4f + rx * 0.5f, baseY + 4.8f, cz - inDirZ * 1.4f + rz * 0.5f, 0.9f, 3.2f, 0.9f, yawRad, 0.58f, 0.52f, 0.48f, 0.88f)
    }

    /** Multi-tiered Japanese pagoda with shoji window walls, overhanging eaves, wooden balconies & spire. */
    fun addDetailedPagoda(
        shojiMb: MeshBuilder,
        woodMb: MeshBuilder,
        roofMb: MeshBuilder,
        tx: Float, baseY: Float, tz: Float,
        yawRad: Float
    ) {
        addBox(roofMb, tx, baseY, tz, 9.2f, 1.1f, 9.2f, yawRad, 0.58f, 0.56f, 0.54f, 0.84f)
        for (tier in 0 until 3) {
            val sz = 7.4f - tier * 1.75f
            val ty = baseY + 1.1f + tier * 4.5f
            addBoxUv(shojiMb, tx, ty, tz, sz, 3.3f, sz, yawRad, 1.0f, 0.95f, 0.88f, 0.72f, 1.0f, 1.0f, 0.85f)
            // Projecting red timber balcony collar & rail
            addBox(woodMb, tx, ty + 0.05f, tz, sz + 1.4f, 0.35f, sz + 1.4f, yawRad, 1.18f, 0.28f, 0.20f, 0.62f)
            // Wide overhanging curved dark-slate roof eaves
            addTaperedColumn(roofMb, tx, ty + 3.1f, tz, sz * 0.98f, sz * 0.26f, 1.85f, 4, 0.24f, 0.24f, 0.28f, 0.74f)
        }
        // Golden finial spire
        addTaperedColumn(woodMb, tx, baseY + 15.6f, tz, 0.32f, 0.06f, 4.2f, 6, 1.42f, 1.12f, 0.44f, 0.30f)
    }

    /** Monumental Egyptian Nile temple pylon with battered walls, cornice, lotus columns & obelisk. */
    fun addDetailedTemplePylon(
        templeMb: MeshBuilder,
        bx: Float, baseY: Float, bz: Float,
        yawRad: Float,
        inDirX: Float, inDirZ: Float
    ) {
        val rx = -inDirZ * 3.6f
        val rz = inDirX * 3.6f
        // Twin massive battered sandstone pylon towers flanking dark portal
        addBoxUv(templeMb, bx + rx, baseY, bz + rz, 5.4f, 12.8f, 4.4f, yawRad, 1.12f, 0.96f, 0.74f, 0.86f, 1.0f, 0.9f, 1.0f)
        addBoxUv(templeMb, bx - rx, baseY, bz - rz, 5.4f, 12.8f, 4.4f, yawRad, 1.12f, 0.96f, 0.74f, 0.86f, 1.0f, 0.9f, 1.0f)
        // Lintel beam + carved cornice bridging portal
        addBox(templeMb, bx, baseY + 7.2f, bz, 3.2f, 2.2f, 3.8f, yawRad, 1.16f, 1.0f, 0.76f, 0.82f)
        addBox(templeMb, bx + rx, baseY + 12.6f, bz + rz, 6.2f, 0.85f, 5.2f, yawRad, 1.24f, 1.06f, 0.80f, 0.80f)
        addBox(templeMb, bx - rx, baseY + 12.6f, bz - rz, 6.2f, 0.85f, 5.2f, yawRad, 1.24f, 1.06f, 0.80f, 0.80f)
        // Flanking tapered columns + tall sunlit obelisk facing water
        addTaperedColumn(templeMb, bx + inDirX * 4.2f + rx * 0.7f, baseY, bz + inDirZ * 4.2f + rz * 0.7f, 0.82f, 0.58f, 8.5f, 8, 1.18f, 1.0f, 0.76f, 0.84f)
        addTaperedColumn(templeMb, bx + inDirX * 4.2f - rx * 0.7f, baseY, bz + inDirZ * 4.2f - rz * 0.7f, 0.82f, 0.58f, 8.5f, 8, 1.18f, 1.0f, 0.76f, 0.84f)
        addTaperedColumn(templeMb, bx + inDirX * 6.5f, baseY, bz + inDirZ * 6.5f, 0.95f, 0.34f, 16.5f, 4, 1.28f, 1.08f, 0.82f, 0.76f)
    }

    /** Tapered rock spire, trunk, pyramid, obelisk, or iceberg facet prism. */
    fun addTaperedColumn(
        mb: MeshBuilder,
        cx: Float, baseY: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        sides: Int,
        r: Float, g: Float, b: Float,
        rough: Float,
        leanX: Float = 0f, leanZ: Float = 0f,
        wobble: Float = 0f,
        rng: Random? = null,
        uvScale: Float = 1f
    ) {
        val segs = if (height > 10f && wobble > 0f) 4 else 2
        val stride = sides + 1
        val vb = mb.vertexCount(15)
        for (s in 0..segs) {
            val t = s.toFloat() / segs
            val rad = rBottom + (rTop - rBottom) * t
            val ox = leanX * t * t
            val oz = leanZ * t * t
            for (k in 0..sides) {
                val u = k.toFloat() / sides
                val ang = u * 2f * PI.toFloat()
                val wob = if (wobble > 0f && rng != null && k < sides) 1f + (rng.nextFloat() - 0.5f) * wobble else 1f
                val nx = cos(ang)
                val nz = sin(ang)
                val shade = 0.78f + t * 0.24f
                mb.addFloats(
                    cx + ox + nx * rad * wob, baseY + height * t, cz + oz + nz * rad * wob,
                    nx, (rBottom - rTop) / height.coerceAtLeast(1f), nz,
                    u * 2f * uvScale, t * 2.6f * uvScale,
                    -nz, 0f, nx,
                    r * shade, g * shade, b * shade, rough
                )
            }
        }
        for (s in 0 until segs) {
            for (k in 0 until sides) {
                val a = vb + s * stride + k
                mb.addQuad(a, a + 1, a + stride + 1, a + stride)
            }
        }
    }

    /** Multi-plane photographic alpha-cutout foliage cluster tinted for any biome or season. */
    fun addFoliageCluster(
        mb: MeshBuilder,
        cx: Float, cy: Float, cz: Float,
        size: Float,
        yaw: Float,
        r: Float, g: Float, b: Float
    ) {
        val hs = size * 0.5f
        for (k in 0 until 3) {
            val ang = yaw + k * (PI.toFloat() / 3f)
            val ux = cos(ang) * hs
            val uz = sin(ang) * hs
            val tiltY = if (k == 2) hs * 0.36f else hs * 0.88f
            val flat = if (k == 2) 1.24f else 0.96f
            val vb = mb.vertexCount(15)
            mb.addFloats(cx - ux * flat, cy - tiltY, cz - uz * flat, 0f, 1f, 0f, 0f, 1f, cos(ang), 0f, sin(ang), r, g, b, 0.84f)
            mb.addFloats(cx + ux * flat, cy - tiltY, cz + uz * flat, 0f, 1f, 0f, 1f, 1f, cos(ang), 0f, sin(ang), r, g, b, 0.84f)
            mb.addFloats(cx + ux * flat, cy + tiltY, cz + uz * flat, 0f, 1f, 0f, 1f, 0f, cos(ang), 0f, sin(ang), r, g, b, 0.84f)
            mb.addFloats(cx - ux * flat, cy + tiltY, cz - uz * flat, 0f, 1f, 0f, 0f, 0f, cos(ang), 0f, sin(ang), r, g, b, 0.84f)
            mb.addQuad(vb, vb + 1, vb + 2, vb + 3)
        }
    }

    /** Full branching broadleaf tree with curved trunk, 4 angled primary limbs & lush layered leafy crown. */
    fun addBranchingBroadleafTree(
        barkMb: MeshBuilder,
        leafMb: MeshBuilder,
        x: Float, y: Float, z: Float,
        height: Float,
        inDirX: Float, inDirZ: Float,
        leafR: Float, leafG: Float, leafB: Float,
        rng: Random,
        extraLeafMbs: List<MeshBuilder> = emptyList(),
        seasonColors: Array<FloatArray>? = null
    ) {
        val leanX = inDirX * (1.2f + rng.nextFloat() * 0.8f)
        val leanZ = inDirZ * (1.2f + rng.nextFloat() * 0.8f)
        addTaperedColumn(barkMb, x, y, z, 0.56f, 0.28f, height * 0.72f, 6, 0.54f, 0.42f, 0.34f, 0.90f, leanX, leanZ)

        val forkY = y + height * 0.54f
        val forkX = x + leanX * 0.58f
        val forkZ = z + leanZ * 0.58f
        val branchCount = 4
        for (b in 0 until branchCount) {
            val ang = (b * 2f * PI.toFloat() / branchCount) + rng.nextFloat() * 0.55f
            val reach = 2.4f + rng.nextFloat() * 1.4f
            val bx = cos(ang) * reach
            val bz = sin(ang) * reach
            val bH = height * (0.28f + rng.nextFloat() * 0.14f)
            addTaperedColumn(barkMb, forkX, forkY, forkZ, 0.26f, 0.11f, bH, 4, 0.50f, 0.38f, 0.30f, 0.90f, bx, bz)

            val tipX = forkX + bx
            val tipY = forkY + bH
            val tipZ = forkZ + bz
            val size = 5.4f + rng.nextFloat() * 2.0f
            if (extraLeafMbs.isNotEmpty() && seasonColors != null) {
                for (sec in extraLeafMbs.indices) {
                    val sc = seasonColors[sec]
                    addFoliageCluster(extraLeafMbs[sec], tipX, tipY, tipZ, size, ang, sc[0], sc[1], sc[2])
                }
            } else {
                addFoliageCluster(leafMb, tipX, tipY, tipZ, size, ang, leafR, leafG, leafB)
            }
        }
        // Central dense upper crown cluster
        val crownX = x + leanX
        val crownY = y + height * 0.90f
        val crownZ = z + leanZ
        val yawTop = rng.nextFloat() * 6f
        if (extraLeafMbs.isNotEmpty() && seasonColors != null) {
            for (sec in extraLeafMbs.indices) {
                val sc = seasonColors[sec]
                addFoliageCluster(extraLeafMbs[sec], crownX, crownY, crownZ, 6.8f, yawTop, sc[0] * 1.05f, sc[1] * 1.05f, sc[2] * 1.05f)
            }
        } else {
            addFoliageCluster(leafMb, crownX, crownY, crownZ, 6.8f, yawTop, leafR * 1.06f, leafG * 1.06f, leafB * 1.06f)
        }
    }

    /** Natural layered conifer / spruce / pine with 5 irregular evergreen whorls (Norway, Canada, Greenland). */
    fun addConiferTree(
        barkMb: MeshBuilder,
        leafMb: MeshBuilder,
        x: Float, y: Float, z: Float,
        height: Float,
        r: Float, g: Float, b: Float,
        rng: Random
    ) {
        addTaperedColumn(barkMb, x, y, z, 0.44f, 0.12f, height * 0.78f, 6, 0.56f, 0.44f, 0.34f, 0.92f)
        for (tier in 0 until 5) {
            val t = tier / 4f
            val rad = (3.8f - t * 2.15f) * (height / 14f)
            val ty = y + height * (0.20f + t * 0.16f)
            val shade = 0.78f + t * 0.28f
            addTaperedColumn(leafMb, x, ty, z, rad, rad * 0.22f, height * 0.26f, 7, r * shade, g * shade, b * shade, 0.86f, wobble = 0.28f, rng = rng)
        }
    }

    /** Curved Nile palm tree with 10 arching pinnate fronds radiating naturally around the crown. */
    fun addPalmTree(
        barkMb: MeshBuilder,
        leafMb: MeshBuilder,
        x: Float, y: Float, z: Float,
        height: Float,
        inDirX: Float, inDirZ: Float,
        rng: Random
    ) {
        val leanX = inDirX * (1.8f + rng.nextFloat() * 1.5f)
        val leanZ = inDirZ * (1.8f + rng.nextFloat() * 1.5f)
        addTaperedColumn(barkMb, x, y, z, 0.48f, 0.22f, height, 6, 0.78f, 0.62f, 0.44f, 0.90f, leanX, leanZ)
        val tx = x + leanX
        val ty = y + height
        val tz = z + leanZ
        for (k in 0 until 10) {
            val ang = k * (2f * PI.toFloat() / 10f) + rng.nextFloat() * 0.25f
            val fx = cos(ang)
            val fz = sin(ang)
            val isUpper = k % 2 == 0
            val len = if (isUpper) 4.0f + rng.nextFloat() * 0.9f else 4.7f + rng.nextFloat() * 1.0f
            val archUp = if (isUpper) 1.15f else 0.45f
            val droop = if (isUpper) -0.65f else -1.85f
            val hw = 0.92f
            val rx = -fz * hw
            val rz = fx * hw
            // Two-segment curved frond for natural silhouette
            val midX = tx + fx * (len * 0.52f)
            val midY = ty + archUp
            val midZ = tz + fz * (len * 0.52f)
            val vb = leafMb.vertexCount(15)
            leafMb.addFloats(tx - rx * 0.7f, ty, tz - rz * 0.7f, 0f, 1f, 0f, 0f, 1f, fx, 0f, fz, 0.62f, 0.78f, 0.42f, 0.82f)
            leafMb.addFloats(tx + rx * 0.7f, ty, tz + rz * 0.7f, 0f, 1f, 0f, 1f, 1f, fx, 0f, fz, 0.62f, 0.78f, 0.42f, 0.82f)
            leafMb.addFloats(midX + rx, midY, midZ + rz, 0f, 0.9f, 0f, 1f, 0.5f, fx, 0f, fz, 0.72f, 0.86f, 0.46f, 0.82f)
            leafMb.addFloats(midX - rx, midY, midZ - rz, 0f, 0.9f, 0f, 0f, 0.5f, fx, 0f, fz, 0.72f, 0.86f, 0.46f, 0.82f)
            leafMb.addFloats(tx + fx * len + rx * 0.35f, ty + droop, tz + fz * len + rz * 0.35f, 0f, 0.75f, 0f, 1f, 0f, fx, 0f, fz, 0.66f, 0.80f, 0.40f, 0.82f)
            leafMb.addFloats(tx + fx * len - rx * 0.35f, ty + droop, tz + fz * len - rz * 0.35f, 0f, 0.75f, 0f, 0f, 0f, fx, 0f, fz, 0.66f, 0.80f, 0.40f, 0.82f)
            leafMb.addQuad(vb, vb + 1, vb + 2, vb + 3)
            leafMb.addQuad(vb + 3, vb + 2, vb + 4, vb + 5)
        }
    }

    /** Weathered wooden / stone launch ramp matching track RampDef dimensions. */
    fun addLaunchRamp(
        mb: MeshBuilder,
        cx: Float, cz: Float,
        yawRad: Float,
        length: Float, width: Float, height: Float,
        r: Float, g: Float, b: Float
    ) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)
        val hl = length * 0.5f; val hw = width * 0.5f
        val y0 = -0.25f
        val vb = mb.vertexCount(15)
        mb.addFloats(cx - fx * hl - rx * hw, y0, cz - fz * hl - rz * hw, 0f, 0.94f, -0.3f, 0f, 0f, rx, 0f, rz, r, g, b, 0.82f)
        mb.addFloats(cx - fx * hl + rx * hw, y0, cz - fz * hl + rz * hw, 0f, 0.94f, -0.3f, 2f, 0f, rx, 0f, rz, r, g, b, 0.82f)
        mb.addFloats(cx + fx * hl + rx * hw, height, cz + fz * hl + rz * hw, 0f, 0.94f, -0.3f, 2f, 3f, rx, 0f, rz, r * 1.08f, g * 1.06f, b * 1.04f, 0.80f)
        mb.addFloats(cx + fx * hl - rx * hw, height, cz + fz * hl - rz * hw, 0f, 0.94f, -0.3f, 0f, 3f, rx, 0f, rz, r * 1.08f, g * 1.06f, b * 1.04f, 0.80f)
        mb.addQuad(vb, vb + 1, vb + 2, vb + 3)

        val sb = mb.vertexCount(15)
        mb.addFloats(cx - fx * hl + rx * hw, y0, cz - fz * hl + rz * hw, rx, 0f, rz, 0f, 0f, fx, 0f, fz, r * 0.72f, g * 0.72f, b * 0.72f, 0.88f)
        mb.addFloats(cx + fx * hl + rx * hw, y0, cz + fz * hl + rz * hw, rx, 0f, rz, 3f, 0f, fx, 0f, fz, r * 0.72f, g * 0.72f, b * 0.72f, 0.88f)
        mb.addFloats(cx + fx * hl + rx * hw, height, cz + fz * hl + rz * hw, rx, 0f, rz, 3f, 1f, fx, 0f, fz, r * 0.72f, g * 0.72f, b * 0.72f, 0.88f)
        mb.addQuad(sb, sb + 1, sb + 2, sb)
    }

    /** Floating log obstacle (Canada / river channels). */
    fun addLog(mb: MeshBuilder, cx: Float, cy: Float, cz: Float, yawRad: Float, length: Float, radius: Float) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)
        val segs = 4; val rings = 8; val stride = rings + 1
        val vb = mb.vertexCount(15)
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val along = (t - 0.5f) * length
            val lx = cx + fx * along; val lz = cz + fz * along
            for (j in 0..rings) {
                val u = j.toFloat() / rings
                val ang = u * 2f * PI.toFloat()
                val cr = cos(ang); val sr = sin(ang)
                mb.addFloats(
                    lx + rx * cr * radius, cy + sr * radius, lz + rz * cr * radius,
                    rx * cr, sr, rz * cr, u * 2f, t * 3f, fx, 0f, fz,
                    0.74f, 0.62f, 0.48f, 0.88f
                )
            }
        }
        for (i in 0 until segs) for (j in 0 until rings) {
            val a = vb + i * stride + j
            mb.addQuad(a, a + 1, a + stride + 1, a + stride)
        }
    }

    /** Tapered channel buoy. */
    fun addBuoy(mb: MeshBuilder, cx: Float, cz: Float, r: Float, g: Float, b: Float) {
        addTaperedColumn(mb, cx, -0.1f, cz, 0.58f, 0.36f, 1.05f, 8, r, g, b, 0.52f)
    }

    /** Spanning overhead bridge or cave arch across a river channel. */
    fun addArchSpan(
        mb: MeshBuilder,
        cx: Float, cz: Float,
        nx: Float, nz: Float,
        halfSpan: Float,
        clearHeight: Float,
        thick: Float,
        depth: Float,
        r: Float, g: Float, b: Float,
        rough: Float
    ) {
        val segs = 10
        val tx = -nz; val tz = nx
        val vb = mb.vertexCount(15)
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val s = (t - 0.5f) * 2f
            val archY = clearHeight * (1f - s * s * 0.68f) + 0.6f
            val px = cx + nx * s * halfSpan
            val pz = cz + nz * s * halfSpan
            mb.addFloats(px - tx * depth * 0.5f, archY - thick, pz - tz * depth * 0.5f, 0f, -1f, 0f, t * 4f, 0f, nx, 0f, nz, r * 0.78f, g * 0.78f, b * 0.78f, rough)
            mb.addFloats(px + tx * depth * 0.5f, archY - thick, pz + tz * depth * 0.5f, 0f, -1f, 0f, t * 4f, 1f, nx, 0f, nz, r * 0.78f, g * 0.78f, b * 0.78f, rough)
            mb.addFloats(px + tx * depth * 0.5f, archY + thick, pz + tz * depth * 0.5f, 0f, 1f, 0f, t * 4f, 2f, nx, 0f, nz, r, g, b, rough)
            mb.addFloats(px - tx * depth * 0.5f, archY + thick, pz - tz * depth * 0.5f, 0f, 1f, 0f, t * 4f, 3f, nx, 0f, nz, r, g, b, rough)
        }
        for (i in 0 until segs) {
            val a = vb + i * 4
            val bIdx = a + 4
            mb.addQuad(a, a + 1, bIdx + 1, bIdx)
            mb.addQuad(a + 1, a + 2, bIdx + 2, bIdx + 1)
            mb.addQuad(a + 2, a + 3, bIdx + 3, bIdx + 2)
            mb.addQuad(a + 3, a, bIdx, bIdx + 3)
        }
    }
}
