package com.example.game.render

import com.example.game.core.BiomeVisualConfig

/**
 * Physically grounded indirect bounce lighting palette computed per frame from the active
 * biome and time-of-day lighting for `GraphicsQuality.EXTRA` Global Illumination.
 *
 * Supplies animated water-caustic upward bounce (tinted by shallow river color), warm
 * bank/ground diffuse color bleed, and subtle sun-opposite sky bounce so shadowed walls,
 * bridge undersides, boats, and the jet ski hull pick up natural multi-bounce color.
 */
data class GiBounceParams(
    val waterBounce: FloatArray,
    val groundBounce: FloatArray,
    val strength: Float
) {
    companion object {
        fun fromBiome(biome: BiomeVisualConfig, isExtra: Boolean): GiBounceParams {
            if (!isExtra) {
                return GiBounceParams(
                    waterBounce = floatArrayOf(0f, 0f, 0f),
                    groundBounce = floatArrayOf(0f, 0f, 0f),
                    strength = 0f
                )
            }
            val expScale = biome.exposure.coerceIn(0.22f, 1.15f)
            // Water bounce picks up shallow river hue modulated by sunlight energy
            val wR = (biome.waterShallow[0] * 1.15f + biome.sunColor[0] * 0.08f) * expScale
            val wG = (biome.waterShallow[1] * 1.35f + biome.sunColor[1] * 0.09f) * expScale
            val wB = (biome.waterShallow[2] * 1.40f + biome.sunColor[2] * 0.10f) * expScale

            // Ground/bank bounce simulates diffuse sunlight bouncing off sand, rock, foliage, or stone
            val gR = (biome.fogColor[0] * 0.42f + biome.sunColor[0] * 0.14f) * expScale
            val gG = (biome.fogColor[1] * 0.42f + biome.sunColor[1] * 0.13f) * expScale
            val gB = (biome.fogColor[2] * 0.40f + biome.sunColor[2] * 0.11f) * expScale

            return GiBounceParams(
                waterBounce = floatArrayOf(wR.coerceIn(0f, 0.95f), wG.coerceIn(0f, 0.95f), wB.coerceIn(0f, 0.95f)),
                groundBounce = floatArrayOf(gR.coerceIn(0f, 0.85f), gG.coerceIn(0f, 0.85f), gB.coerceIn(0f, 0.85f)),
                strength = 1.0f
            )
        }
    }
}
