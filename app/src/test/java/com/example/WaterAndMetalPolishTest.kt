package com.example

import com.example.game.core.TrackRegistry
import com.example.game.render.Shaders
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaterAndMetalPolishTest {

    @Test
    fun waterShaderHasNaturalCrestFoamAppearingAndFading() {
        val fs = Shaders.WATER_FS
        assertTrue("WATER_FS must animate crest breath fade", fs.contains("crestBreath"))
        assertTrue("WATER_FS must break whitecaps into lacy texture", fs.contains("crestLace"))
        assertTrue("WATER_FS must cap crest foam below pure white", fs.contains("min(uFoamTint * 1.05, vec3(0.90))"))
    }

    @Test
    fun shoreFoamShaderAnimatesLappingBanksAndRocksWithSoftAlpha() {
        val vs = Shaders.SHORE_FOAM_VS
        val fs = Shaders.SHORE_FOAM_FS
        assertTrue("SHORE_FOAM_VS must ride wave height smoothly", vs.contains("uWaveScale") && vs.contains("uTime"))
        assertTrue("SHORE_FOAM_FS must pulse shoreline lap naturally", fs.contains("lap ="))
        assertTrue("SHORE_FOAM_FS must cap alpha softly below opaque", fs.contains("clamp(foam * vAlpha * (0.64 + 0.36 * lap) * distFade, 0.0, 0.62)"))
        assertTrue("SHORE_FOAM_FS must cap luminance below pure white", fs.contains("vec3(0.86)"))
        assertFalse("SHORE_FOAM_FS must never emit opaque alpha=1.0", fs.contains("vec4(col, 1.0)"))
    }

    @Test
    fun allTracksHaveValidBanksAndObstaclesForShoreFoam() {
        for (track in TrackRegistry.allTracks) {
            assertTrue("Track ${track.displayTitle} needs mainSamples for bank foam", track.mainSamples.size >= 8)
            assertTrue("Track ${track.displayTitle} needs obstacles for rock/buoy foam rings", track.obstacles.isNotEmpty())
        }
    }

    @Test
    fun vehicleShaderIncludesPaintedMetalDetailsAndSkyWaterReflections() {
        val fs = Shaders.VEHICLE_FS
        assertTrue("VEHICLE_FS must gate metallic surface detail to painted metal", fs.contains("isPaintedMetal = smoothstep(0.62, 0.82, vMetallic)"))
        assertTrue("VEHICLE_FS must draw panel lines", fs.contains("panelSeam"))
        assertTrue("VEHICLE_FS must draw rivets", fs.contains("rivetDot"))
        assertTrue("VEHICLE_FS must draw brushed steel streaks", fs.contains("isBrushedSteel"))
        assertTrue("VEHICLE_FS must draw fine scratches", fs.contains("scratchLine"))
        assertTrue("VEHICLE_FS must reflect lower-hemisphere water bounce", fs.contains("waterBounce"))
        assertTrue("VEHICLE_FS must preserve painted metal diffuse basecoat", fs.contains("baseDiffFloor"))
    }

    @Test
    fun jetSkiMeshUsesHighMetalnessAndLowRoughnessPaintedMetal() {
        val file = File("src/main/java/com/example/game/render/JetSkiMeshBuilder.kt")
        assertTrue("Expected JetSkiMeshBuilder.kt at ${file.absolutePath}", file.exists())
        val src = file.readText()
        assertTrue("Orange fairing should have metalness ~0.90 and roughness ~0.25", src.contains("met = 0.90f; rough = 0.25f"))
        assertTrue("Brushed steel nozzle should have high metalness", src.contains("0.24f, 0.95f"))
        assertTrue("Orange, black, and white livery colors must be preserved", src.contains("0.96f, 0.36f, 0.05f") && src.contains("0.08f; g = 0.09f; bl = 0.11f") && src.contains("0.90f, 0.92f, 0.94f"))
        assertTrue("Hull stations should assign continuous longitudinal UVs", src.contains("quadUv("))
    }
}
