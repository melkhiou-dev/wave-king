package com.example

import com.example.game.core.CharacterCatalog
import com.example.game.core.SkinCatalog
import com.example.game.render.Shaders
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class RiderVisualRegressionTest {

    @Test
    fun vehicleShaderFixesLinearColorClampedSpecularAndTangentNormals() {
        val fs = Shaders.VEHICLE_FS
        assertTrue("VEHICLE_FS must decode sRGB vertex colors to linear safely", fs.contains("pow(max(albedoSrgb, vec3(0.0001)), vec3(2.2))"))
        assertTrue("VEHICLE_FS must clamp GGX specular peak conservatively", fs.contains("vec3(1.15)"))
        assertTrue("VEHICLE_FS must clamp HDRI irradiance/reflection", fs.contains("sampleHdriClamped("))
        assertTrue("VEHICLE_FS must transform fabric normals in tangent space", fs.contains("T * fabNor.x + B * fabNor.y"))
        assertTrue("VEHICLE_FS must guard zero-length normals", fs.contains("dot(vNormal, vNormal) > 0.000001"))
        assertTrue("VEHICLE_FS must guard Fresnel pow() from 0.0", fs.contains("max(1.0 - NdotV, 0.0001)"))
        assertTrue("VEHICLE_FS must clamp final linear color", fs.contains("clamp(col, vec3(0.0), vec3(8.0))"))
    }

    @Test
    fun energyShieldShaderUsesTranslucentFresnelAlpha() {
        val fs = Shaders.ENERGY_SHIELD_FS
        assertTrue("ENERGY_SHIELD_FS must compute Fresnel rim safely", fs.contains("pow(clamp(1.0 - ndv, 0.0001, 1.0), uRimPower)"))
        assertTrue("ENERGY_SHIELD_FS must cap max alpha below opaque", fs.contains("clamp((0.02 + rim * 0.80) * uOpacity * scan, 0.0, 0.52)"))
        assertFalse("ENERGY_SHIELD_FS must never output solid opaque alpha=1.0", fs.contains("vec4(col, 1.0)"))
    }

    @Test
    fun wakeAndParticlesAreSoftlyCapped() {
        assertTrue("WAKE_FS must cap foam luminance below pure white", Shaders.WAKE_FS.contains("vec3(0.86)"))
        assertTrue("PARTICLE_FS must cap particle luminance", Shaders.PARTICLE_FS.contains("vec3(0.88)"))
        assertTrue("PARTICLE_FS must cap particle alpha", Shaders.PARTICLE_FS.contains("0.72"))
    }

    @Test
    fun defaultProRiderUsesReferenceOrangeAndBlackPalette() {
        val alex = CharacterCatalog.byId("chr_pro_alex")
        assertTrue("Default vest must be orange", alex.armourR > 0.85f && alex.armourG in 0.25f..0.48f && alex.armourB < 0.15f)
        assertTrue("Default helmet must be orange", alex.metalR > 0.85f && alex.metalG in 0.25f..0.48f && alex.metalB < 0.15f)
        assertTrue("Default wetsuit must be black", alex.clothR < 0.15f && alex.clothG < 0.15f && alex.clothB < 0.15f)
        for (id in listOf("ski_venice_pearl", "out_adriatic_slate", "hlm_apex_white")) {
            val s = SkinCatalog.byId(id)
            assertTrue("Default skin $id keeps exact mesh livery", s.colorR == 1f && s.colorG == 1f && s.colorB == 1f)
        }
    }

    @Test
    fun vehicleLightingMath_keepsOrangeBlackAndWhiteDistinctInPeakSunlight() {
        fun aces(x: Float): Float = ((x * (2.51f * x + 0.03f)) / (x * (2.43f * x + 0.59f) + 0.14f)).coerceIn(0f, 1f)
        fun shade(sr: Float, sg: Float, sb: Float, rough: Float, specBoost: Float): Triple<Float, Float, Float> {
            val lr = sr.coerceAtLeast(0.0001f).pow(2.2f)
            val lg = sg.coerceAtLeast(0.0001f).pow(2.2f)
            val lb = sb.coerceAtLeast(0.0001f).pow(2.2f)
            val sunR = 1.55f; val sunG = 1.48f; val sunB = 1.24f
            val amb = 0.45f
            val kS = 0.04f * (1f - rough * 0.88f)
            val kD = 1f - kS
            val colR = lr * kD * (sunR * 0.72f + amb) + specBoost * sunR * 0.42f + 0.65f * kS
            val colG = lg * kD * (sunG * 0.72f + amb) + specBoost * sunG * 0.42f + 0.65f * kS
            val colB = lb * kD * (sunB * 0.72f + amb) + specBoost * sunB * 0.42f + 0.65f * kS
            return Triple(aces(colR).pow(1f / 2.2f), aces(colG).pow(1f / 2.2f), aces(colB).pow(1f / 2.2f))
        }

        val vestOrange = shade(0.92f, 0.34f, 0.05f, rough = 0.88f, specBoost = 0f)
        assertTrue("Matte orange vest must stay clearly orange (r>0.75, r-b>0.6), got $vestOrange", vestOrange.first > 0.75f && (vestOrange.first - vestOrange.third) > 0.6f)

        val wetsuitBlack = shade(0.07f, 0.08f, 0.10f, rough = 0.88f, specBoost = 0f)
        assertTrue("Black wetsuit must stay dark (<0.20), got $wetsuitBlack", wetsuitBlack.first < 0.20f && wetsuitBlack.second < 0.20f && wetsuitBlack.third < 0.22f)

        val whiteStripe = shade(0.90f, 0.92f, 0.94f, rough = 0.15f, specBoost = 0f)
        assertTrue("White hull stripe must retain headroom below 0.93, got $whiteStripe", whiteStripe.first < 0.93f && whiteStripe.second < 0.93f && whiteStripe.third < 0.93f)

        val helmetBody = shade(0.96f, 0.36f, 0.05f, rough = 0.085f, specBoost = 0f)
        assertTrue("Glossy orange helmet body must stay vividly orange (r>0.8, r-b>0.6), got $helmetBody", helmetBody.first > 0.80f && (helmetBody.first - helmetBody.third) > 0.60f)

        val helmetPeakGlint = shade(0.96f, 0.36f, 0.05f, rough = 0.085f, specBoost = 1.15f)
        assertTrue(
            "Glossy orange helmet peak glint must stay warm and unclipped (r>g>b, r-b>0.10), got $helmetPeakGlint",
            helmetPeakGlint.first > helmetPeakGlint.second && helmetPeakGlint.second > helmetPeakGlint.third && (helmetPeakGlint.first - helmetPeakGlint.third) > 0.10f
        )
    }
}
