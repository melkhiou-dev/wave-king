package com.example.game.render

/**
 * Pure-Kotlin distance-based LOD and culling helper for 3D scenery props,
 * scanned CC0 glTF assets, and animated wildlife actors.
 *
 * Uses squared-distance checks on the XZ plane so per-frame culling adds
 * negligible CPU overhead even with hundreds of shoreline instances.
 */
object SceneryLod {
    enum class LodTier {
        /** Full detail: glTF foliage, scanned rocks, harbor lamps, animated wildlife. */
        NEAR,
        /** Mid-range: buildings, trees, bridges, distant coastline actors. */
        MID,
        /** Horizon silhouette: skyline towers, peaks, and arches. */
        FAR,
        /** Beyond draw cutoff. */
        CULLED
    }

    const val NEAR_MAX_DIST = 115f
    const val MID_MAX_DIST = 260f
    const val FAR_MAX_DIST = 460f

    const val CULL_FERN_SHRUB_DIST = 128f
    const val CULL_ROCK_GLTF_DIST = 175f
    const val CULL_STREET_LAMP_DIST = 140f
    const val CULL_ACTOR_DIST = 210f

    /** Squared horizontal distance between two world points. */
    fun distSqXZ(x0: Float, z0: Float, x1: Float, z1: Float): Float {
        val dx = x1 - x0
        val dz = z1 - z0
        return dx * dx + dz * dz
    }

    /** Classifies an object into a discrete LOD tier based on camera XZ distance. */
    fun classify(camX: Float, camZ: Float, objX: Float, objZ: Float): LodTier {
        val d2 = distSqXZ(camX, camZ, objX, objZ)
        return when {
            d2 <= NEAR_MAX_DIST * NEAR_MAX_DIST -> LodTier.NEAR
            d2 <= MID_MAX_DIST * MID_MAX_DIST -> LodTier.MID
            d2 <= FAR_MAX_DIST * FAR_MAX_DIST -> LodTier.FAR
            else -> LodTier.CULLED
        }
    }

    /** Enabled when GraphicsQuality.EXTRA is active to render high-detail glTF props farther downriver. */
    @Volatile
    var extraDetailMode: Boolean = false

    fun effectiveDist(baseDist: Float): Float = if (extraDetailMode) baseDist * 1.45f else baseDist

    /** Fast squared-distance visibility test for instanced glTF props & actors. */
    fun isWithin(camX: Float, camZ: Float, objX: Float, objZ: Float, maxDist: Float): Boolean {
        val eff = effectiveDist(maxDist)
        return distSqXZ(camX, camZ, objX, objZ) <= eff * eff
    }
}
