package com.example

import com.example.game.render.AssetLoader
import com.example.game.render.Shaders
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RealisticTexturesExtraTest {

    @After
    fun tearDown() {
        AssetLoader.extraTexturesEnabled = false
    }

    @Test
    fun anisotropyScalesUpTo16xOnlyUnderExtraMode() {
        assertEquals(8f, AssetLoader.maxAnisotropyCap(extra = false), 0.001f)
        assertEquals(16f, AssetLoader.maxAnisotropyCap(extra = true), 0.001f)
    }

    @Test
    fun pbrWorldShaderSupportsDualOctaveMicroDetailUnderExtra() {
        val fs = Shaders.PBR_WORLD_FS
        assertTrue("PBR_WORLD_FS must expose uExtraTextures uniform", fs.contains("uniform float uExtraTextures;"))
        assertTrue("PBR_WORLD_FS must add close-range micro-detail albedo variation", fs.contains("detAlbedo"))
        assertTrue("PBR_WORLD_FS must add close-range micro-detail normal relief", fs.contains("nmDet"))
        assertTrue("PBR_WORLD_FS must add close-range micro-detail roughness variation", fs.contains("detR"))
    }

    @Test
    fun worldShaderSupportsExtraMicroGrain() {
        val fs = Shaders.WORLD_FS
        assertTrue("WORLD_FS must expose uExtraTextures uniform", fs.contains("uniform float uExtraTextures;"))
        assertTrue("WORLD_FS must blend subtle high-frequency grain under Extra", fs.contains("extraFade"))
    }
}
