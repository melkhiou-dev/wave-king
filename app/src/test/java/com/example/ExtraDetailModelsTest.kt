package com.example

import com.example.game.core.GraphicsQuality
import com.example.game.render.ExtraDetailJetSkiMeshes
import com.example.game.render.MeshBuilder
import com.example.game.render.SceneryLod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class ExtraDetailModelsTest {

    @After
    fun tearDown() {
        SceneryLod.extraDetailMode = false
    }

    @Test
    fun extraHullHasDramaticallyHigherDetailAndValidUnitNormals() {
        val builder = MeshBuilder(32768, 16384)
        ExtraDetailJetSkiMeshes.buildExtraHull(builder)
        val vertCount = builder.vertexCount(ExtraDetailJetSkiMeshes.STRIDE_FLOATS)
        // Base hull has ~160 quads (~640 verts); extra sculpted hull should exceed 1800 verts!
        assertTrue("Expected high-detail hull (>1800 verts), got $vertCount", vertCount > 1800)

        // Inspect private floats buffer via reflection to confirm zero NaN/Inf, unit normals, and metallic orange/black/white livery
        val fField = MeshBuilder::class.java.getDeclaredField("floats").apply { isAccessible = true }
        val floats = fField.get(builder) as FloatArray
        val stride = ExtraDetailJetSkiMeshes.STRIDE_FLOATS

        var sawMetallicOrange = false
        var sawMetallicBlack = false
        var sawBrushedSteel = false
        var sawMetallicWhite = false
        for (v in 0 until vertCount) {
            val base = v * stride
            val x = floats[base]; val y = floats[base + 1]; val z = floats[base + 2]
            val nx = floats[base + 3]; val ny = floats[base + 4]; val nz = floats[base + 5]
            val r = floats[base + 8]; val g = floats[base + 9]; val b = floats[base + 10]
            val rough = floats[base + 11]; val met = floats[base + 12]

            assertFalse("Vertex $v position has NaN/Inf", x.isNaN() || y.isNaN() || z.isNaN() || x.isInfinite() || y.isInfinite() || z.isInfinite())
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            assertTrue("Vertex $v normal should be unit length (~1.0), got $nLen", abs(nLen - 1f) < 0.01f)
            assertTrue("Roughness out of bounds at vertex $v: $rough", rough in 0.04f..0.98f)
            assertTrue("Metalness out of bounds at vertex $v: $met", met in 0f..1f)

            if (met >= 0.88f && rough in 0.22f..0.28f && r > 0.90f && g in 0.30f..0.42f && b < 0.10f) sawMetallicOrange = true
            if (met >= 0.88f && r < 0.12f && g < 0.12f && b < 0.15f) sawMetallicBlack = true
            if (met >= 0.93f && r in 0.55f..0.75f && abs(r - b) < 0.15f) sawBrushedSteel = true
            if (met >= 0.84f && r > 0.85f && g > 0.85f && b > 0.85f) sawMetallicWhite = true
        }
        assertTrue("Extra hull must retain painted metallic orange fairing", sawMetallicOrange)
        assertTrue("Extra hull must retain painted metallic black panels", sawMetallicBlack)
        assertTrue("Extra hull must include brushed steel trim/hardware", sawBrushedSteel)
        assertTrue("Extra hull must retain metallic white stripe", sawMetallicWhite)
    }

    @Test
    fun extraHandlebarsHaveHighDetailAndValidGeometry() {
        val builder = MeshBuilder(12288, 6144)
        ExtraDetailJetSkiMeshes.buildExtraHandlebars(builder)
        val vertCount = builder.vertexCount(ExtraDetailJetSkiMeshes.STRIDE_FLOATS)
        // Base handlebars have 5 boxes (~120 verts); extra cockpit should exceed 700 verts!
        assertTrue("Expected high-detail cockpit (>700 verts), got $vertCount", vertCount > 700)
    }

    @Test
    fun sceneryLodExtendsDrawDistanceOnlyUnderExtraQuality() {
        assertEquals(GraphicsQuality.EXTRA, GraphicsQuality.entries.last())
        SceneryLod.extraDetailMode = false
        val base = SceneryLod.effectiveDist(SceneryLod.CULL_ROCK_GLTF_DIST)
        assertFalse(SceneryLod.isWithin(0f, 0f, base + 20f, 0f, SceneryLod.CULL_ROCK_GLTF_DIST))

        SceneryLod.extraDetailMode = true
        val extra = SceneryLod.effectiveDist(SceneryLod.CULL_ROCK_GLTF_DIST)
        assertTrue("Extra mode should extend glTF rock LOD distance", extra > base * 1.4f)
        assertTrue(SceneryLod.isWithin(0f, 0f, base + 20f, 0f, SceneryLod.CULL_ROCK_GLTF_DIST))
    }
}
