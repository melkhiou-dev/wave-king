package com.example.game.render

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String, label: String) {
    val id: Int

    init {
        val vs = compile(GLES30.GL_VERTEX_SHADER, vertexSrc, "$label.vs")
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSrc, "$label.fs")
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val status = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(prog)
            Log.e("ShaderProgram", "Link error in $label: $log")
            GLES30.glDeleteProgram(prog)
            throw RuntimeException("Shader link failed: $label -> $log")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        id = prog
    }

    private fun compile(type: Int, src: String, label: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            Log.e("ShaderProgram", "Compile error in $label: $log")
            GLES30.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $label -> $log")
        }
        return shader
    }

    fun use() = GLES30.glUseProgram(id)
    fun loc(name: String): Int = GLES30.glGetUniformLocation(id, name)
    fun release() = GLES30.glDeleteProgram(id)
}

object Shaders {
    private const val HDRI_AND_ACES_GLSL = """
        const float PI = 3.14159265;
        vec3 acesToneMap(vec3 x) {
            const float a = 2.51;
            const float b = 0.03;
            const float c = 2.43;
            const float d = 0.59;
            const float e = 0.14;
            return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
        }
        vec3 toSrgb(vec3 linearColor) {
            return pow(max(linearColor, vec3(0.0001)), vec3(1.0 / 2.2));
        }
        vec3 sampleHdri(sampler2D hdriTex, vec3 dir, float lodBias, float exposure) {
            vec3 d = normalize(dir);
            float u = atan(d.z, d.x) * 0.15915494 + 0.5;
            float v = 0.5 - asin(clamp(d.y, -0.9999, 0.9999)) * 0.31830988;
            vec4 rgbm = textureLod(hdriTex, vec2(u, v), lodBias);
            return rgbm.rgb * rgbm.a * 8.0 * exposure;
        }
        vec3 sampleHdriClamped(sampler2D hdriTex, vec3 dir, float lodBias, float exposure, float maxLuma) {
            vec3 c = sampleHdri(hdriTex, dir, lodBias, exposure);
            float lum = max(max(c.r, c.g), c.b);
            return (lum > maxLuma) ? c * (maxLuma / lum) : c;
        }
    """

    private const val SHADOW_PCF_GLSL = """
        float sampleShadowPcf(sampler2D shadowMap, vec4 lightClip, float texelSize, float useShadow, float bias) {
            if (useShadow < 0.5) return 1.0;
            vec3 proj = lightClip.xyz / max(lightClip.w, 0.0001);
            proj = proj * 0.5 + 0.5;
            if (proj.x < 0.01 || proj.x > 0.99 || proj.y < 0.01 || proj.y > 0.99 || proj.z > 1.0) {
                return 1.0;
            }
            float lit = 0.0;
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    float d = texture(shadowMap, proj.xy + vec2(float(x), float(y)) * texelSize * 1.4).r;
                    lit += (proj.z - bias <= d) ? 1.0 : 0.0;
                }
            }
            return mix(0.34, 1.0, lit / 9.0);
        }
    """

    // ─── 0. DEPTH-ONLY SHADOW MAP PASS ────────────────────────────────────────────
    const val SHADOW_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        uniform mat4 uLightViewProj;
        uniform mat4 uModel;
        void main() {
            gl_Position = uLightViewProj * uModel * vec4(aPos, 1.0);
        }
    """

    const val SHADOW_FS = """#version 300 es
        precision highp float;
        void main() { }
    """

    // ─── 1. REAL HDRI EQURECTANGULAR SKY DOME ─────────────────────────────────────
    const val SKY_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        uniform mat4 uViewProjRot;
        out vec3 vDir;
        void main() {
            vDir = aPos;
            vec4 clip = uViewProjRot * vec4(aPos, 1.0);
            gl_Position = clip.xyww;
        }
    """

    const val SKY_FS = """#version 300 es
        precision highp float;
        in vec3 vDir;
        uniform sampler2D uHdriTex;
        uniform float uExposure;
        uniform vec3 uFogColor;
        uniform float uHorizonMist;
        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL

        void main() {
            vec3 dir = normalize(vDir);
            vec3 col = sampleHdri(uHdriTex, dir, 0.0, uExposure);
            // Natural misty horizon blend matching distant atmospheric fog
            float mistBand = pow(1.0 - clamp(abs(dir.y), 0.0, 1.0), 4.0) * uHorizonMist;
            col = mix(col, uFogColor, clamp(mistBand, 0.0, 0.85));
            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    // ─── 2. BIOME GERSTNER WATER WITH REAL HDRI REFLECTIONS & SOFT SHADOWS ────────
    const val WATER_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec2 aLocalPos;
        uniform mat4 uViewProj;
        uniform mat4 uLightViewProj;
        uniform vec2 uCenterXZ;
        uniform float uTime;
        uniform float uGridScale;
        uniform float uWaveScale;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out float vCrest;
        out float vDepthWave;
        out vec4 vLightPos;
        out vec4 vClipPos;

        vec3 gerstner(vec2 pos, vec2 dir, float steepness, float wavelength, float speed, inout vec3 tangent, inout vec3 binormal, inout float crest) {
            float k = 6.2831853 / wavelength;
            float a = steepness / k;
            vec2 d = normalize(dir);
            float f = k * dot(d, pos) - speed * uTime;
            float sf = sin(f);
            float cf = cos(f);
            tangent += vec3(-d.x * d.x * steepness * sf, d.x * steepness * cf, -d.x * d.y * steepness * sf);
            binormal += vec3(-d.x * d.y * steepness * sf, d.y * steepness * cf, -d.y * d.y * steepness * sf);
            crest += max(sf, 0.0) * steepness * 1.38;
            return vec3(d.x * (a * steepness * cf), a * sf, d.y * (a * steepness * cf));
        }

        void main() {
            vec2 p = aLocalPos * uGridScale;
            vec2 worldXZ = uCenterXZ + p;
            float dist = length(p);
            float damp = (smoothstep(280.0, 68.0, dist) * 0.72 + 0.28) * uWaveScale;

            vec3 tangent = vec3(1.0, 0.0, 0.0);
            vec3 binormal = vec3(0.0, 0.0, 1.0);
            float crest = 0.0;
            vec3 offset = vec3(0.0);

            offset += gerstner(worldXZ, vec2( 0.86,  0.51), 0.13 * damp, 24.0, 1.45, tangent, binormal, crest);
            offset += gerstner(worldXZ, vec2(-0.34,  0.94), 0.10 * damp, 15.5, 1.75, tangent, binormal, crest);
            offset += gerstner(worldXZ, vec2( 0.58, -0.81), 0.08 * damp,  9.8, 2.05, tangent, binormal, crest);
            offset += gerstner(worldXZ, vec2(-0.92, -0.39), 0.05 * damp,  6.2, 2.35, tangent, binormal, crest);
            offset += gerstner(worldXZ, vec2( 0.25,  0.97), 0.04 * damp,  4.1, 2.65, tangent, binormal, crest);
            offset += gerstner(worldXZ, vec2(-0.68,  0.73), 0.03 * damp,  2.7, 3.00, tangent, binormal, crest);

            vec3 worldPos = vec3(worldXZ.x + offset.x, offset.y, worldXZ.y + offset.z);
            vWorldPos = worldPos;
            vNormal = normalize(cross(binormal, tangent));
            vCrest = crest;
            vDepthWave = offset.y;
            vLightPos = uLightViewProj * vec4(worldPos, 1.0);
            vec4 clip = uViewProj * vec4(worldPos, 1.0);
            vClipPos = clip;
            gl_Position = clip;
        }
    """

    const val WATER_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in float vCrest;
        in float vDepthWave;
        in vec4 vLightPos;
        in vec4 vClipPos;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uTime;
        uniform float uQuality;
        uniform float uFogDensity;
        uniform vec3 uFogColor;
        uniform vec3 uWaterDeep;
        uniform vec3 uWaterMid;
        uniform vec3 uWaterShallow;
        uniform vec3 uFoamTint;
        uniform float uRainRipples;
        uniform float uExposure;
        uniform float uUseShadow;
        uniform float uShadowTexel;
        uniform sampler2D uFoamTex;
        uniform sampler2D uNormalTex;
        uniform sampler2D uHdriTex;
        uniform sampler2D uShadowTex;
        uniform vec4 uPlayerPosYaw;
        uniform float uNightAmount;
        uniform int uFloodlightCount;
        uniform vec4 uFloodlights[8];
        uniform vec2 uFloodlightAims[8];
        uniform float uExtraWaterRt;
        uniform sampler2D uPlanarReflTex;

        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL
        $SHADOW_PCF_GLSL

        float causticLayer(vec2 uv, float t) {
            vec2 p1 = uv * 0.40 + vec2(t * 0.16, -t * 0.12);
            vec2 p2 = uv * 0.56 * mat2(0.78, 0.62, -0.62, 0.78) + vec2(-t * 0.14, t * 0.19);
            float a = sin(p1.x * 3.1 + sin(p1.y * 2.8 + t * 0.85));
            float b = sin(p2.y * 3.4 + cos(p2.x * 2.9 - t * 1.05));
            float c = 1.0 - abs(a * b);
            return pow(clamp(c, 0.0, 1.0), 4.6);
        }

        // Crisp concentric raindrop impact ripples on river surface during tropical downpour
        float hash21(vec2 p) {
            p = fract(p * vec2(127.1, 311.7));
            p += dot(p, p + 34.5);
            return fract(p.x * p.y);
        }
        vec2 rainRippleNormal(vec2 worldXZ, float t) {
            vec2 acc = vec2(0.0);
            for (int l = 0; l < 2; l++) {
                float sc = (l == 0) ? 0.55 : 0.92;
                vec2 p = worldXZ * sc + vec2(float(l) * 17.3, float(l) * 31.7);
                vec2 cell = floor(p);
                vec2 f = fract(p) - 0.5;
                float rnd = hash21(cell);
                float phase = fract(t * (0.9 + rnd * 0.35) + rnd * 6.0);
                vec2 center = (vec2(hash21(cell + 1.3), hash21(cell + 4.7)) - 0.5) * 0.55;
                vec2 d = f - center;
                float dist = length(d);
                float ring = sin((dist - phase * 0.48) * 52.0) * exp(-abs(dist - phase * 0.48) * 18.0) * (1.0 - phase);
                acc += normalize(d + vec2(0.0001)) * ring * 0.22;
            }
            return acc;
        }

        void main() {
            vec3 sunDir = normalize(uSunDir);
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.001);

            vec2 uv1 = vWorldPos.xz * 0.08 + vec2(uTime * 0.030, -uTime * 0.022);
            vec2 uv2 = vWorldPos.xz * 0.165 * mat2(0.76, -0.65, 0.65, 0.76) + vec2(-uTime * 0.042, uTime * 0.035);
            vec3 n1 = texture(uNormalTex, uv1).xyz * 2.0 - 1.0;
            vec3 n2 = texture(uNormalTex, uv2).xyz * 2.0 - 1.0;
            vec2 nSum = n1.xy + n2.xy;
            if (uQuality > 0.65) {
                vec2 uv3 = vWorldPos.xz * 0.33 * mat2(0.45, 0.89, -0.89, 0.45) + vec2(uTime * 0.058, uTime * 0.044);
                vec3 n3 = texture(uNormalTex, uv3).xyz * 2.0 - 1.0;
                nSum += n3.xy * 0.58 * smoothstep(75.0, 8.0, dist);
            }
            float detailFade = smoothstep(155.0, 10.0, dist);
            float normalStrength = mix(0.20, 0.42, clamp(uQuality, 0.0, 1.0));
            vec2 ripple = (uRainRipples > 0.05 && dist < 48.0) ? rainRippleNormal(vWorldPos.xz, uTime) * uRainRipples * smoothstep(48.0, 8.0, dist) : vec2(0.0);
            vec3 micro = normalize(vec3(nSum.x * normalStrength * detailFade + ripple.x, 1.0, nSum.y * normalStrength * detailFade + ripple.y));
            vec3 N = normalize(vec3(vNormal.x + micro.x * 0.58, vNormal.y, vNormal.z + micro.z * 0.58));

            float shadow = sampleShadowPcf(uShadowTex, vLightPos, uShadowTexel, uUseShadow, 0.0025);

            // Real Fresnel (IOR 1.333 => F0 = 0.02) sampling actual HDRI sky map!
            float NdotV = max(dot(N, V), 0.0);
            float fresnel = 0.02 + 0.98 * pow(1.0 - NdotV, 4.6);
            vec3 R = reflect(-V, N);
            R.y = max(R.y, 0.015);
            vec3 skyRefl = sampleHdri(uHdriTex, R, 1.2, uExposure * (0.55 + 0.45 * shadow));

            // Extra: sample real mirrored 3D planar reflection FBO perturbed by wave normals!
            if (uExtraWaterRt > 0.5) {
                vec2 ndc = vClipPos.xy / max(vClipPos.w, 0.0001);
                vec2 reflUv = vec2(ndc.x * 0.5 + 0.5, 0.5 - ndc.y * 0.5);
                vec2 waveDistort = (N.xz * 0.055 + micro.xz * 0.022) * smoothstep(220.0, 12.0, dist);
                vec2 safeUv = clamp(reflUv + waveDistort, vec2(0.004), vec2(0.996));
                vec3 planarSrgb = texture(uPlanarReflTex, safeUv).rgb;
                // Convert tone-mapped sRGB FBO sample back to approximate linear light before mixing
                vec3 planarLin = pow(max(planarSrgb, vec3(0.0001)), vec3(2.2)) * 1.15;
                float edgeFade = smoothstep(0.0, 0.05, safeUv.x) * smoothstep(1.0, 0.95, safeUv.x)
                    * smoothstep(0.0, 0.05, safeUv.y) * smoothstep(1.0, 0.95, safeUv.y);
                skyRefl = mix(skyRefl, planarLin, clamp(edgeFade * 0.88 * uExtraWaterRt, 0.0, 0.88));
            }

            // Beer-Lambert depth absorption — ray-marched along refracted Snell ray under Extra!
            float thickness = clamp(1.30 + vDepthWave * 1.40, 0.25, 3.2);
            if (uExtraWaterRt > 0.5) {
                vec3 refrDir = refract(-V, N, 1.0 / 1.333);
                float bedY = -2.2 - vDepthWave * 0.85;
                float rayT = 0.0;
                for (int s = 0; s < 4; s++) {
                    float stepLen = 0.65;
                    rayT += stepLen;
                    float py = vWorldPos.y + refrDir.y * rayT;
                    if (py <= bedY) {
                        rayT -= (bedY - py) / max(abs(refrDir.y), 0.15) * 0.5;
                        break;
                    }
                }
                thickness = clamp(rayT * 0.85, 0.35, 3.8);
            }
            vec3 absorb = exp(-vec3(1.18, 0.36, 0.28) * thickness);
            vec3 refracted = mix(uWaterDeep, uWaterMid, clamp(absorb.g * 0.85, 0.0, 1.0));

            // Subtle caustics (reduced naturally in muddy Amazon silt water)
            float causticFade = smoothstep(95.0, 6.0, dist) * (1.0 - uRainRipples * 0.72) * shadow;
            if (uQuality > 0.35 && causticFade > 0.02) {
                vec2 cUv = vWorldPos.xz + N.xz * 1.5;
                float cG = causticLayer(cUv, uTime);
                refracted = mix(refracted, uWaterShallow, cG * 0.28 * causticFade);
            }

            // Soft crest translucency muted realistically in overcast/turbid water
            float sssView = pow(max(dot(-V, sunDir), 0.0), 2.5) * 0.65 + 0.25;
            float crestThin = smoothstep(0.16, 0.70, vCrest) * smoothstep(-0.15, 0.42, vDepthWave);
            refracted += uWaterShallow * crestThin * sssView * 0.26 * (0.45 + 0.55 * shadow);

            vec3 col = mix(refracted * (0.62 + 0.38 * shadow), skyRefl, clamp(fresnel * 1.08, 0.04, 0.94));

            // Natural dual-lobe sun specular gated by real shadow map
            vec3 H = normalize(sunDir + V);
            float NdotH = max(dot(N, H), 0.0);
            float specBroad = pow(NdotH, 80.0) * 0.78;
            float specSharp = pow(NdotH, 680.0) * 6.5 * smoothstep(0.25, 0.85, uQuality);
            col += uSunColor * (specBroad + specSharp) * shadow * (1.0 - uRainRipples * 0.45);

            // Night stadium floodlight reflections: shimmering columns & lit water pools
            if (uNightAmount > 0.01 && uFloodlightCount > 0) {
                vec3 floodCol = vec3(1.0, 0.96, 0.88);
                for (int i = 0; i < 8; i++) {
                    if (i >= uFloodlightCount) break;
                    vec3 lPos = uFloodlights[i].xyz;
                    vec3 toLight = lPos - vWorldPos;
                    float lDist = length(toLight);
                    vec3 L = toLight / max(lDist, 0.001);
                    vec3 Hf = normalize(L + V);
                    float fNdotH = max(dot(N, Hf), 0.0);
                    float atten = 1.0 / (1.0 + lDist * lDist * 0.00055);
                    float fStreak = pow(fNdotH, 32.0) * 0.52 + pow(fNdotH, 240.0) * 3.4;
                    col += floodCol * fStreak * atten * (0.45 + 0.85 * fresnel) * uNightAmount;

                    // Soft illuminated pool on the river directly beneath each beam
                    vec2 toAim = vWorldPos.xz - uFloodlightAims[i];
                    float aimD2 = dot(toAim, toAim);
                    float pool = exp(-aimD2 / (18.0 * 18.0));
                    col += mix(uWaterMid, floodCol, 0.24) * pool * 0.28 * uNightAmount;
                }
            }

            // Organic cellular river foam/whitecaps appearing and fading naturally on wave crests
            float f1 = texture(uFoamTex, vWorldPos.xz * 0.22 + vec2(uTime * 0.022, -uTime * 0.016)).r;
            float f2 = texture(uFoamTex, vWorldPos.xz * 0.48 + vec2(-uTime * 0.028, uTime * 0.021)).r;
            float foamTexVal = mix(f1, f2, 0.48);
            float crestBreath = 0.62 + 0.38 * sin(uTime * 1.45 + vWorldPos.x * 0.13 + vWorldPos.z * 0.11);
            float crestMask = smoothstep(0.36, 0.72, vCrest + (foamTexVal - 0.45) * 0.34) * crestBreath;
            float crestLace = smoothstep(0.24, 0.78, f1 * 0.58 + f2 * 0.52);
            float whitecap = crestMask * (0.45 + 0.55 * crestLace);
            vec3 crestFoamCol = min(uFoamTint * 1.05, vec3(0.90));
            col = mix(col, crestFoamCol, whitecap * 0.68 * smoothstep(185.0, 12.0, dist));

            // Bow-wake contact foam & soft hull occlusion shadow
            vec2 toHull = vWorldPos.xz - uPlayerPosYaw.xz;
            float hullDistSq = dot(toHull, toHull);
            float hullHeight = max(uPlayerPosYaw.y, 0.0);
            float contactRing = exp(-abs(sqrt(hullDistSq) - (1.05 + uPlayerPosYaw.w * 0.42)) * 2.9) * exp(-hullHeight * 1.6);
            col = mix(col, uFoamTint, contactRing * foamTexVal * (0.36 + uPlayerPosYaw.w * 0.32));
            float shadowRadius = 1.45 + hullHeight * 0.35;
            float hullShadow = exp(-hullDistSq / (shadowRadius * shadowRadius)) * 0.48 * exp(-hullHeight * 0.45);
            col *= (1.0 - hullShadow);

            float fog = 1.0 - exp(-dist * uFogDensity);
            col = mix(col, uFogColor, clamp(fog, 0.0, 0.88));

            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    // ─── 3. FULL PBR WORLD & GLTF MODELS (NORMAL + ROUGHNESS + HDRI IBL + SHADOWS) ─
    const val PBR_WORLD_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        layout(location = 3) in vec3 aTangent;
        layout(location = 4) in vec4 aColorRough; // rgb = tint, a = roughness fallback/mult

        uniform mat4 uViewProj;
        uniform mat4 uLightViewProj;
        uniform mat4 uModel;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec3 vTangent;
        out vec2 vUv;
        out vec4 vColorRough;
        out vec4 vLightPos;

        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            mat3 nMat = mat3(uModel);
            vNormal = normalize(nMat * aNormal);
            vTangent = normalize(nMat * aTangent);
            vUv = aUv;
            vColorRough = aColorRough;
            vLightPos = uLightViewProj * wp;
            gl_Position = uViewProj * wp;
        }
    """

    const val PBR_WORLD_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec3 vTangent;
        in vec2 vUv;
        in vec4 vColorRough;
        in vec4 vLightPos;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uFogDensity;
        uniform vec3 uFogColor;
        uniform float uExposure;
        uniform float uMetallic;
        uniform float uUseNormalMap;
        uniform float uUseRoughMap;
        uniform float uAlphaCutout;
        uniform float uWetLine;
        uniform float uRainWetness;
        uniform float uUseShadow;
        uniform float uShadowTexel;
        uniform float uExtraTextures;
        uniform float uExtraGi;
        uniform float uGiTime;
        uniform vec3 uGiWaterBounce;
        uniform vec3 uGiGroundBounce;
        uniform float uClipBelowY;
        uniform sampler2D uAlbedoTex;
        uniform sampler2D uNormalTex;
        uniform sampler2D uRoughTex;
        uniform sampler2D uHdriTex;
        uniform sampler2D uShadowTex;

        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL
        $SHADOW_PCF_GLSL

        vec3 computeExtraGi(vec3 worldPos, vec3 N, vec3 sunDir, float shadow, float t, vec3 waterCol, vec3 groundCol, float cap) {
            // Upward water-to-underside caustic bounce near the river surface
            float underMask = smoothstep(0.28, -0.78, N.y) * exp(-max(worldPos.y, 0.0) * 0.24);
            float c1 = sin(worldPos.x * 0.85 + t * 1.65) * cos(worldPos.z * 0.78 - t * 1.42);
            float c2 = sin((worldPos.x - worldPos.z) * 0.62 - t * 1.92);
            float caustic = pow(clamp(0.5 + 0.5 * (c1 * 0.6 + c2 * 0.4), 0.0, 1.0), 3.0);
            vec3 waterBounce = waterCol * underMask * (0.48 + 1.15 * caustic) * (0.55 + 0.45 * shadow);

            // Multi-bounce opposite-hemisphere diffuse color bleed from sunlit banks & horizon
            float sideMask = smoothstep(0.75, -0.35, N.y) * (0.40 + 0.60 * max(dot(N, -normalize(vec3(sunDir.x, 0.0, sunDir.z))), 0.0));
            vec3 groundBounce = groundCol * sideMask * 0.72;

            // Soft sky-dome fill preserving cool zenith contrast inside shaded overhangs
            float skyVis = clamp(0.5 + 0.5 * N.y, 0.0, 1.0);
            vec3 skyFill = vec3(0.04, 0.06, 0.09) * skyVis * (1.0 - shadow * 0.55);
            return min(waterBounce + groundBounce + skyFill, vec3(cap));
        }

        void main() {
            if (vWorldPos.y < uClipBelowY) discard;
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.001);

            vec4 albedoSample = texture(uAlbedoTex, vUv);
            if (uAlphaCutout > 0.5 && albedoSample.a < 0.36) {
                discard;
            }

            float extraDetailFade = uExtraTextures * smoothstep(72.0, 6.0, dist);
            vec3 baseColor = pow(albedoSample.rgb, vec3(2.2)) * vColorRough.rgb;
            if (extraDetailFade > 0.01 && uAlphaCutout < 0.5) {
                vec3 detAlbedo = pow(texture(uAlbedoTex, vUv * 4.35).rgb, vec3(2.2));
                float detLuma = dot(detAlbedo, vec3(0.299, 0.587, 0.114));
                // Overlay subtle high-frequency grain without shifting overall biome color
                baseColor *= mix(1.0, clamp(0.72 + detLuma * 0.58, 0.68, 1.32), extraDetailFade * 0.62);
            }
            float roughness = clamp(vColorRough.a, 0.08, 0.98);
            if (uUseRoughMap > 0.5) {
                float mapR = texture(uRoughTex, vUv).r;
                if (extraDetailFade > 0.01) {
                    float detR = texture(uRoughTex, vUv * 4.35).r;
                    mapR = clamp(mapR + (detR - 0.5) * 0.24 * extraDetailFade, 0.08, 0.98);
                }
                roughness = clamp(mix(roughness, mapR, 0.85), 0.10, 0.98);
            }

            // Build orthonormal TBN basis for real tangent-space normal mapping
            vec3 Ngeom = normalize(gl_FrontFacing ? vNormal : -vNormal);
            vec3 T = normalize(vTangent - Ngeom * dot(Ngeom, vTangent));
            vec3 B = cross(Ngeom, T);
            vec3 N = Ngeom;
            if (uUseNormalMap > 0.5) {
                vec3 nm = texture(uNormalTex, vUv).xyz * 2.0 - 1.0;
                if (extraDetailFade > 0.01) {
                    vec3 nmDet = texture(uNormalTex, vUv * 4.15).xyz * 2.0 - 1.0;
                    nm = normalize(vec3(nm.xy + nmDet.xy * (0.48 * extraDetailFade), nm.z));
                }
                N = normalize(T * nm.x + B * nm.y + Ngeom * nm.z);
            }

            // Damp waterline darkening & rain slickness for grounded realism
            float wetBand = smoothstep(uWetLine, 0.0, vWorldPos.y);
            float wetAmt = clamp(max(wetBand * 0.85, uRainWetness * smoothstep(-0.2, 0.6, N.y)), 0.0, 0.9);
            baseColor *= mix(1.0, 0.62, wetAmt * 0.65);
            roughness = mix(roughness, 0.22, wetAmt * 0.72);

            vec3 sunDir = normalize(uSunDir);
            vec3 H = normalize(sunDir + V);

            float NdotL = max(dot(N, sunDir), 0.0);
            float NdotH = max(dot(N, H), 0.0);
            float NdotV = max(dot(N, V), 0.001);

            float shadow = sampleShadowPcf(uShadowTex, vLightPos, uShadowTexel, uUseShadow, 0.003);

            // Cook-Torrance GGX microfacet specular
            float a = max(roughness * roughness, 0.02);
            float a2 = a * a;
            float denom = NdotH * NdotH * (a2 - 1.0) + 1.0;
            float D = a2 / (PI * denom * denom + 0.0001);
            vec3 F0 = mix(vec3(0.04), baseColor, uMetallic);
            vec3 F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);
            float k = (roughness + 1.0) * (roughness + 1.0) * 0.125;
            float G = (NdotL / (NdotL * (1.0 - k) + k)) * (NdotV / (NdotV * (1.0 - k) + k));
            vec3 spec = (D * G * F) / (4.0 * NdotL * NdotV + 0.001);

            // Real HDRI IBL diffuse irradiance + rough specular environment bounce
            vec3 irrAmb = sampleHdri(uHdriTex, N, 6.5, uExposure * 0.96);
            vec3 R = reflect(-V, N);
            float specLod = clamp(roughness * 6.5, 0.5, 6.5);
            vec3 envSpec = sampleHdri(uHdriTex, R, specLod, uExposure * 0.86) * F0 * (1.0 - roughness * 0.80);

            // Grounded ambient occlusion near waterline + Extra multi-bounce Global Illumination
            float ao = mix(0.62, 1.0, smoothstep(-0.2, 3.8, vWorldPos.y));
            vec3 giBounce = (uExtraGi > 0.01)
                ? computeExtraGi(vWorldPos, N, sunDir, shadow, uGiTime, uGiWaterBounce, uGiGroundBounce, 0.85) * uExtraGi
                : vec3(0.0);
            vec3 sunLight = uSunColor * NdotL * shadow;
            vec3 col = baseColor * (sunLight * (1.0 - uMetallic * 0.7) + irrAmb * ao + giBounce) + spec * sunLight + envSpec * ao;

            // Natural rainforest/lagoon aerial mist
            float fog = 1.0 - exp(-dist * uFogDensity);
            col = mix(col, uFogColor, clamp(fog, 0.0, 0.88));

            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    // ─── 4. LEGACY VENICE WORLD SHADER (NOW USING HDRI IBL + SHADOWS, NO CARTOON) ─
    const val WORLD_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        layout(location = 3) in vec4 aColorRough;

        uniform mat4 uViewProj;
        uniform mat4 uLightViewProj;
        uniform mat4 uModel;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vUv;
        out vec4 vColorRough;
        out vec4 vLightPos;

        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aUv;
            vColorRough = aColorRough;
            vLightPos = uLightViewProj * wp;
            gl_Position = uViewProj * wp;
        }
    """

    const val WORLD_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vUv;
        in vec4 vColorRough;
        in vec4 vLightPos;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uFogDensity;
        uniform vec3 uFogColor;
        uniform float uExposure;
        uniform sampler2D uAlbedoTex;
        uniform sampler2D uHdriTex;
        uniform sampler2D uShadowTex;
        uniform float uUseShadow;
        uniform float uShadowTexel;
        uniform float uUseTexture;
        uniform float uMetallic;
        uniform float uExtraTextures;
        uniform float uExtraGi;
        uniform float uGiTime;
        uniform vec3 uGiWaterBounce;
        uniform vec3 uGiGroundBounce;
        uniform float uClipBelowY;

        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL
        $SHADOW_PCF_GLSL

        void main() {
            if (vWorldPos.y < uClipBelowY) discard;
            vec3 sunDir = normalize(uSunDir);
            vec3 N = normalize(vNormal);
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.001);

            vec3 texCol = (uUseTexture > 0.5) ? texture(uAlbedoTex, vUv).rgb : vec3(1.0);
            float extraFade = uExtraTextures * smoothstep(70.0, 8.0, dist);
            if (uUseTexture > 0.5 && extraFade > 0.01) {
                vec3 micro = texture(uAlbedoTex, vUv * 4.0).rgb;
                float mLuma = dot(micro, vec3(0.299, 0.587, 0.114));
                texCol *= mix(1.0, clamp(0.78 + mLuma * 0.44, 0.74, 1.24), extraFade * 0.55);
            }
            vec3 baseColor = pow(texCol, vec3(2.2)) * vColorRough.rgb;
            // Slightly desaturate toward natural muted filmic color
            float gray = dot(baseColor, vec3(0.299, 0.587, 0.114));
            baseColor = mix(vec3(gray), baseColor, 0.78);
            float roughness = clamp(vColorRough.a, 0.12, 0.98);

            float wetBand = smoothstep(1.35, 0.0, vWorldPos.y);
            baseColor = mix(baseColor, baseColor * vec3(0.46, 0.50, 0.44), wetBand * 0.52);
            roughness = mix(roughness, 0.24, wetBand * 0.72);

            float NdotL = max(dot(N, sunDir), 0.0);
            vec3 H = normalize(sunDir + V);
            float NdotH = max(dot(N, H), 0.0);
            float shadow = sampleShadowPcf(uShadowTex, vLightPos, uShadowTexel, uUseShadow, 0.003);

            float a2 = pow(roughness, 4.0);
            float denom = NdotH * NdotH * (a2 - 1.0) + 1.0;
            float D = a2 / (PI * denom * denom + 0.0001);
            vec3 F0 = mix(vec3(0.04), baseColor, uMetallic);
            vec3 F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);
            float spec = clamp(D * 0.22, 0.0, 4.0);

            vec3 sunLight = uSunColor * NdotL * shadow;
            vec3 irrAmb = sampleHdri(uHdriTex, N, 6.5, uExposure * 0.72);
            float ao = mix(0.66, 1.0, smoothstep(-0.3, 4.5, vWorldPos.y));
            vec3 giBounce = vec3(0.0);
            if (uExtraGi > 0.01) {
                float underMask = smoothstep(0.28, -0.78, N.y) * exp(-max(vWorldPos.y, 0.0) * 0.24);
                float caustic = pow(clamp(0.5 + 0.5 * sin(vWorldPos.x * 0.85 + uGiTime * 1.65) * cos(vWorldPos.z * 0.78 - uGiTime * 1.42), 0.0, 1.0), 3.0);
                float sideMask = smoothstep(0.75, -0.35, N.y) * (0.40 + 0.60 * max(dot(N, -normalize(vec3(sunDir.x, 0.0, sunDir.z))), 0.0));
                giBounce = min(
                    uGiWaterBounce * underMask * (0.48 + 1.15 * caustic) * (0.55 + 0.45 * shadow)
                        + uGiGroundBounce * sideMask * 0.72,
                    vec3(0.85)
                ) * uExtraGi;
            }
            vec3 col = baseColor * (sunLight * (1.0 - uMetallic * 0.6) + irrAmb * ao + giBounce) + F * spec * sunLight;

            float fog = 1.0 - exp(-dist * uFogDensity);
            col = mix(col, uFogColor, clamp(fog, 0.0, 0.86));

            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    // ─── 5. PHOTOREALISTIC JET SKI & WARRIOR (NO CARTOON RIM, REAL PBR + HDRI) ────
    const val VEHICLE_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        layout(location = 3) in vec4 aColorRough;
        layout(location = 4) in float aMetallic;

        uniform mat4 uViewProj;
        uniform mat4 uLightViewProj;
        uniform mat4 uModel;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vUv;
        out vec3 vAlbedo;
        out float vRoughness;
        out float vMetallic;
        out vec4 vLightPos;

        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aUv;
            vAlbedo = aColorRough.rgb;
            vRoughness = aColorRough.a;
            vMetallic = aMetallic;
            vLightPos = uLightViewProj * wp;
            gl_Position = uViewProj * wp;
        }
    """

    const val VEHICLE_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vUv;
        in vec3 vAlbedo;
        in float vRoughness;
        in float vMetallic;
        in vec4 vLightPos;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uTime;
        uniform float uExposure;
        uniform float uFogDensity;
        uniform vec3 uFogColor;
        uniform vec3 uTintColor;
        uniform float uUseShadow;
        uniform float uShadowTexel;
        uniform float uExtraGi;
        uniform vec3 uGiWaterBounce;
        uniform vec3 uGiGroundBounce;
        uniform float uClipBelowY;
        uniform sampler2D uDetailTex;
        uniform sampler2D uFabricNorTex;
        uniform sampler2D uFabricRoughTex;
        uniform sampler2D uHdriTex;
        uniform sampler2D uShadowTex;

        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL
        $SHADOW_PCF_GLSL

        float hash21v(vec2 p) {
            p = fract(p * vec2(127.1, 311.7));
            p += dot(p, p + 34.5);
            return fract(p.x * p.y);
        }

        // Raised hemispherical water droplet beads resting on ultra-glossy visor & helmet shell
        vec3 visorDropletNormal(vec2 uv, float t, out float dropMask) {
            vec2 grad = vec2(0.0);
            float maskAcc = 0.0;
            for (int layer = 0; layer < 2; layer++) {
                float sc = (layer == 0) ? 14.0 : 25.0;
                float drift = (layer == 0) ? t * 0.025 : t * 0.012;
                vec2 p = vec2(uv.x * sc, uv.y * sc + drift);
                vec2 cell = floor(p);
                vec2 f = fract(p) - 0.5;
                float rnd = hash21v(cell + float(layer) * 19.7);
                if (rnd > 0.42) {
                    vec2 ctr = (vec2(hash21v(cell + 3.1), hash21v(cell + 7.9)) - 0.5) * 0.46;
                    vec2 d = f - ctr;
                    float r = mix(0.11, 0.21, hash21v(cell + 11.3));
                    float dist = length(d);
                    if (dist < r) {
                        float h = sqrt(max(r * r - dist * dist, 0.0)) / r;
                        grad += (d / r) * (1.25 - h * 0.35);
                        maskAcc = max(maskAcc, smoothstep(r, r * 0.65, dist));
                    }
                }
            }
            dropMask = maskAcc;
            return vec3(grad.x, grad.y, 0.0);
        }

        void main() {
            if (vWorldPos.y < uClipBelowY) discard;
            vec3 sunDir = normalize(uSunDir);
            vec3 Ngeom = (dot(vNormal, vNormal) > 0.000001) ? normalize(vNormal) : vec3(0.0, 1.0, 0.0);
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.001);

            // Real CC0 Poly Haven fabric/leather photo texture & roughness on matte gear
            vec3 detail = texture(uDetailTex, vUv * 4.5).rgb;
            float fabRough = texture(uFabricRoughTex, vUv * 4.5).r;
            vec3 fabNor = texture(uFabricNorTex, vUv * 4.5).xyz * 2.0 - 1.0;

            float isFabric = smoothstep(0.45, 0.72, vRoughness);
            float luma = dot(vAlbedo, vec3(0.299, 0.587, 0.114));
            float isWhitePanel = smoothstep(0.60, 0.88, luma);
            float isPaintedAccent = smoothstep(0.22, 0.45, vAlbedo.r - vAlbedo.b) * smoothstep(0.20, 0.42, luma);
            float isPaintable = max(isWhitePanel, isPaintedAccent);
            float isDefaultTint = step(0.97, uTintColor.r) * step(0.97, uTintColor.g) * step(0.97, uTintColor.b);

            // Preserve exact painted sRGB vertex colors when default livery (1,1,1) is active;
            // when a custom skin or rival tint is set, re-tint painted panels while keeping black gear black.
            vec3 albedoSrgb = (isDefaultTint > 0.5)
                ? vAlbedo
                : mix(vAlbedo, vec3(mix(luma, 0.92, isPaintedAccent * 0.65)) * uTintColor, isPaintable);

            // Convert sRGB vertex colors to linear light space (guarded against pow(0) NaN on mobile GPUs).
            vec3 baseColor = pow(max(albedoSrgb, vec3(0.0001)), vec3(2.2));
            // Subtle natural saturation balance without washing orange out to peach
            float tGray = dot(baseColor, vec3(0.299, 0.587, 0.114));
            baseColor = mix(vec3(tGray), baseColor, 0.94);

            // Black neoprene wetsuit micro-weave + crisp visible flatlock seam bands
            float isNeoprene = isFabric * smoothstep(0.26, 0.09, luma);
            float knit = 0.88 + 0.12 * sin(vUv.x * 160.0) * sin(vUv.y * 160.0);
            float seamU = min(abs(fract(vUv.x * 2.0) - 0.5), 1.0);
            float seamV = min(abs(fract(vUv.y * 1.5) - 0.5), 1.0);
            float stitchDash = step(0.32, fract((vUv.x + vUv.y) * 48.0));
            float flatlock = isNeoprene * max(
                smoothstep(0.018, 0.005, seamU) * stitchDash,
                smoothstep(0.016, 0.004, seamV) * stitchDash
            );

            baseColor *= mix(1.0, (0.80 + detail.r * 0.34) * mix(1.0, knit, isNeoprene), isFabric);
            baseColor = mix(baseColor, vec3(0.045, 0.050, 0.058), flatlock * 0.55);
            float roughness = clamp(mix(vRoughness, max(fabRough, 0.72), isFabric * 0.45), 0.045, 0.96);

            // Proper tangent-space normal frame (never add raw fabNor.z into world space!)
            vec3 refUp = (abs(Ngeom.y) < 0.92) ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
            vec3 T = normalize(cross(refUp, Ngeom));
            vec3 B = cross(Ngeom, T);
            vec3 N = normalize(Ngeom + (T * fabNor.x + B * fabNor.y) * isFabric * 0.28);

            // Painted metal & brushed steel detail (jet ski hull & steel trim only; rider stays untouched)
            float isPaintedMetal = smoothstep(0.62, 0.82, vMetallic) * (1.0 - isFabric);
            float maxC = max(albedoSrgb.r, max(albedoSrgb.g, albedoSrgb.b));
            float minC = min(albedoSrgb.r, min(albedoSrgb.g, albedoSrgb.b));
            float isBrushedSteel = isPaintedMetal * smoothstep(0.24, 0.06, maxC - minC) * smoothstep(0.22, 0.42, luma);
            float metalScratchGlint = 0.0;

            if (isPaintedMetal > 0.02) {
                vec2 mUv = vUv * 2.0;
                vec2 mCell = floor(mUv);
                vec2 mLocal = fract(mUv);
                // Crisp recessed panel lines along hull seams
                float edgeU = min(mLocal.x, 1.0 - mLocal.x);
                float edgeV = min(mLocal.y, 1.0 - mLocal.y);
                float seamDist = min(edgeU, edgeV);
                float panelSeam = smoothstep(0.026, 0.008, seamDist) * isPaintedMetal;
                float panelBevelU = (smoothstep(0.045, 0.008, edgeU) * (mLocal.x < 0.5 ? -1.0 : 1.0)) * isPaintedMetal;
                float panelBevelV = (smoothstep(0.045, 0.008, edgeV) * (mLocal.y < 0.5 ? -1.0 : 1.0)) * isPaintedMetal;

                // Row of subtle stamped metal rivets hugging panel borders
                float rLineX = min(abs(mLocal.x - 0.075), abs(mLocal.x - 0.925));
                float rLineY = min(abs(mLocal.y - 0.075), abs(mLocal.y - 0.925));
                vec2 rCellX = vec2(rLineX, fract(mLocal.y * 6.0) - 0.5);
                vec2 rCellY = vec2(fract(mLocal.x * 6.0) - 0.5, rLineY);
                float rivetD = min(length(rCellX * vec2(6.0, 1.0)), length(rCellY * vec2(1.0, 6.0)));
                float rivetDot = smoothstep(0.19, 0.08, rivetD) * isPaintedMetal;
                float rivetRing = smoothstep(0.27, 0.17, rivetD) * (1.0 - smoothstep(0.16, 0.07, rivetD)) * isPaintedMetal;

                // Fine directional brushed steel streaks
                float brush = sin(vUv.x * 240.0 + hash21v(vec2(floor(vUv.y * 95.0), 3.7)) * 6.283) * 0.5 + 0.5;
                float brush2 = hash21v(vec2(floor(vUv.x * 36.0), floor(vUv.y * 140.0)));
                float brushAmt = mix(brush, brush2, 0.35);

                // Sparse fine diagonal surface scratches
                vec2 sUv = vec2(vUv.x * 6.0 + vUv.y * 2.4, vUv.y * 6.0 - vUv.x * 1.9);
                vec2 sCell = floor(sUv);
                vec2 sF = fract(sUv) - 0.5;
                float sRnd = hash21v(sCell + mCell * 13.7);
                float scratchLine = 0.0;
                if (sRnd > 0.62) {
                    float sAng = sRnd * 3.14;
                    float sd = abs(sF.x * cos(sAng) + sF.y * sin(sAng));
                    float sLen = abs(-sF.x * sin(sAng) + sF.y * cos(sAng));
                    scratchLine = smoothstep(0.018, 0.004, sd) * smoothstep(0.36, 0.18, sLen) * isPaintedMetal;
                }

                // Apply micro-details to normal, albedo, and roughness
                N = normalize(N + (T * (panelBevelU * 0.28 + rivetDot * 0.08) + B * (panelBevelV * 0.28 - rivetDot * 0.08)));
                baseColor *= (1.0 - panelSeam * 0.52) * (1.0 - rivetRing * 0.24);
                baseColor = mix(baseColor, vec3(0.54, 0.58, 0.62), rivetDot * 0.28 + scratchLine * 0.24);
                baseColor *= mix(1.0, 0.88 + brushAmt * 0.24, isBrushedSteel * 0.85 + isPaintedMetal * 0.16);
                roughness = clamp(
                    roughness
                        + (brushAmt - 0.5) * (0.09 * isBrushedSteel + 0.04 * isPaintedMetal)
                        + panelSeam * 0.30
                        + scratchLine * 0.16
                        - rivetDot * 0.06,
                    0.12, 0.90
                );
                metalScratchGlint = scratchLine * 0.10 + rivetDot * 0.06;
            }

            // Crisp beaded water droplets resting on ultra-glossy helmet & curved mirror visor
            float isHelmetOrVisor = smoothstep(0.14, 0.04, vRoughness) * smoothstep(14.0, 2.5, dist);
            float dropMask = 0.0;
            if (isHelmetOrVisor > 0.02) {
                vec3 dropOffset = visorDropletNormal(vUv, uTime, dropMask);
                N = normalize(N + (T * dropOffset.x + B * dropOffset.y) * 0.46 * isHelmetOrVisor);
                roughness = mix(roughness, 0.035, dropMask * isHelmetOrVisor);
            }

            float shadow = sampleShadowPcf(uShadowTex, vLightPos, uShadowTexel, uUseShadow, 0.0025);

            vec3 H = normalize(sunDir + V);
            float NdotL = max(dot(N, sunDir), 0.0);
            float NdotH = max(dot(N, H), 0.0);
            float NdotV = max(dot(N, V), 0.001);

            float a = max(roughness * roughness, 0.028);
            float a2 = a * a;
            float denom = NdotH * NdotH * (a2 - 1.0) + 1.0;
            float D = a2 / (PI * denom * denom + 0.0001);
            vec3 F0 = mix(vec3(0.04), baseColor, vMetallic);
            vec3 F = F0 + (1.0 - F0) * pow(max(1.0 - max(dot(H, V), 0.0), 0.0001), 5.0);
            float k = (roughness + 1.0) * (roughness + 1.0) * 0.125;
            float G = (NdotL / (NdotL * (1.0 - k) + k)) * (NdotV / (NdotV * (1.0 - k) + k));
            vec3 spec = min((D * G * F) / (4.0 * NdotL * NdotV + 0.001), vec3(1.15));

            // Energy-conserving clamped HDRI IBL diffuse + sky/water reflection (never blows out to white!)
            vec3 R = reflect(-V, N);
            float reflLod = clamp(roughness * (isPaintedMetal > 0.02 ? 4.2 : 6.5), 0.4, 6.5);
            vec3 skyRefl = sampleHdriClamped(uHdriTex, vec3(R.x, max(R.y, 0.04), R.z), reflLod, uExposure * mix(0.34, 0.56, isPaintedMetal), mix(0.95, 1.12, isPaintedMetal));
            // Lower-hemisphere water reflection on curved metal flanks so hull mirrors both sky and water
            float waterBand = 1.0 - smoothstep(-0.34, 0.14, R.y);
            float rippleSheen = 0.85 + 0.15 * sin(vWorldPos.x * 3.8 + uTime * 3.2) * cos(vWorldPos.z * 3.4 - uTime * 2.6);
            vec3 waterBounce = mix(vec3(0.06, 0.24, 0.30), vec3(0.18, 0.44, 0.50), clamp(0.5 + R.y * 1.4, 0.0, 1.0)) * rippleSheen;
            vec3 envRefl = mix(skyRefl, mix(skyRefl, waterBounce, waterBand * 0.65), isPaintedMetal);
            vec3 irrAmb = sampleHdriClamped(uHdriTex, N, 6.5, uExposure * 0.28, 0.62);
            float fresnelSchlick = pow(max(1.0 - NdotV, 0.0001), 5.0);
            vec3 kS = mix(F0, vec3(mix(0.38, 0.64, isPaintedMetal)), fresnelSchlick) * (1.0 - roughness * mix(0.88, 0.62, isPaintedMetal));
            // Keep painted metallic basecoat vivid (orange & black remain rich while still reflecting sky/water)
            float baseDiffFloor = isPaintedMetal * (1.0 - isBrushedSteel * 0.65) * 0.42;
            vec3 kD = (vec3(1.0) - kS) * max(1.0 - vMetallic * 0.88, baseDiffFloor);
            float dropGlint = dropMask * isHelmetOrVisor * 0.08 + metalScratchGlint;

            vec3 sunLight = min(uSunColor, vec3(1.55)) * NdotL * shadow;
            // Subtle energy-conserving Extra GI bounce on hull & rider underside (strictly capped to prevent white-out!)
            vec3 giBounce = vec3(0.0);
            if (uExtraGi > 0.01) {
                float underMask = smoothstep(0.25, -0.75, N.y) * exp(-max(vWorldPos.y, 0.0) * 0.55);
                float caustic = pow(clamp(0.5 + 0.5 * sin(vWorldPos.x * 1.1 + uTime * 2.1) * cos(vWorldPos.z * 1.0 - uTime * 1.8), 0.0, 1.0), 2.5);
                float backMask = smoothstep(0.65, -0.30, N.y) * max(dot(N, -normalize(vec3(sunDir.x, 0.0, sunDir.z))), 0.0);
                giBounce = min(uGiWaterBounce * underMask * (0.4 + 0.7 * caustic) + uGiGroundBounce * backMask * 0.36, vec3(0.28)) * uExtraGi;
            }
            vec3 diffuse = baseColor * kD * (sunLight * 0.72 + irrAmb + giBounce);
            vec3 col = diffuse + spec * sunLight * mix(0.42, 0.62, isPaintedMetal) + envRefl * (kS + vec3(dropGlint));

            float fog = 1.0 - exp(-dist * uFogDensity * 0.85);
            col = mix(col, uFogColor, clamp(fog, 0.0, 0.72));
            col = clamp(col, vec3(0.0), vec3(8.0));

            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    // ─── 6. WAKE FOAM RIBBON ──────────────────────────────────────────────────────
    const val WAKE_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 2) in float aAlpha;
        uniform mat4 uViewProj;
        out vec2 vUv;
        out float vAlpha;
        void main() {
            vUv = aUv;
            vAlpha = aAlpha;
            gl_Position = uViewProj * vec4(aPos, 1.0);
        }
    """

    const val WAKE_FS = """#version 300 es
        precision highp float;
        in vec2 vUv;
        in float vAlpha;
        uniform sampler2D uFoamTex;
        uniform vec3 uFoamTint;
        uniform float uTime;
        out vec4 fragColor;
        void main() {
            float edge = sin(clamp(vUv.x, 0.0, 1.0) * 3.14159);
            float arms = smoothstep(0.05, 0.22, vUv.x) * smoothstep(0.42, 0.22, vUv.x)
                       + smoothstep(0.58, 0.78, vUv.x) * smoothstep(0.95, 0.78, vUv.x);
            float centerWash = exp(-pow((vUv.x - 0.5) * 3.0, 2.0)) * 0.56;
            float n1 = texture(uFoamTex, vec2(vUv.x * 2.4, vUv.y * 0.36 - uTime * 0.16)).r;
            float n2 = texture(uFoamTex, vec2(vUv.x * 5.0 + 0.3, vUv.y * 0.72 - uTime * 0.24)).r;
            float foam = (arms * 1.18 + centerWash) * (0.42 + n1 * 0.62 + n2 * 0.36) * edge;
            float a = clamp(foam * vAlpha * 0.72, 0.0, 0.66);
            vec3 col = mix(uFoamTint * 0.70, min(uFoamTint * 0.94, vec3(0.86)), smoothstep(0.24, 0.82, foam));
            fragColor = vec4(col, a);
        }
    """

    // ─── 6B. ANIMATED RIVER-BANK & ROCK SHORELINE FOAM ────────────────────────────
    const val SHORE_FOAM_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 2) in float aAlpha;
        uniform mat4 uViewProj;
        uniform float uTime;
        uniform float uWaveScale;
        out vec2 vUv;
        out float vAlpha;
        out vec3 vWorldPos;
        void main() {
            float damp = uWaveScale;
            float h = sin(0.2618 * (0.86 * aPos.x + 0.51 * aPos.z) - 1.45 * uTime) * 0.32 * damp
                    + sin(0.4054 * (-0.34 * aPos.x + 0.94 * aPos.z) - 1.75 * uTime) * 0.19 * damp;
            vec3 wp = vec3(aPos.x, max(h, -0.02) + 0.085, aPos.z);
            vUv = aUv;
            vAlpha = aAlpha;
            vWorldPos = wp;
            gl_Position = uViewProj * vec4(wp, 1.0);
        }
    """

    const val SHORE_FOAM_FS = """#version 300 es
        precision highp float;
        in vec2 vUv;
        in float vAlpha;
        in vec3 vWorldPos;
        uniform sampler2D uFoamTex;
        uniform vec3 uFoamTint;
        uniform float uTime;
        uniform vec3 uCamPos;
        out vec4 fragColor;
        void main() {
            float dist = length(uCamPos - vWorldPos);
            float distFade = smoothstep(200.0, 14.0, dist);
            if (distFade < 0.02) discard;

            float lap = 0.52 + 0.48 * sin(uTime * 1.85 + vUv.y * 0.38 + sin(vUv.y * 0.11));
            float outerFade = smoothstep(0.0, 0.52, vUv.x);
            float shorePeak = smoothstep(0.30, 0.86, vUv.x) * (1.0 - smoothstep(0.90, 1.0, vUv.x) * 0.55);
            float n1 = texture(uFoamTex, vec2(vUv.x * 1.6 - uTime * 0.09, vUv.y * 0.22 + uTime * 0.02)).r;
            float n2 = texture(uFoamTex, vec2(vUv.x * 3.1 + uTime * 0.06, vUv.y * 0.48 - uTime * 0.035)).r;
            float lace = smoothstep(0.24, 0.80, n1 * 0.62 + n2 * 0.52);
            float surgeBand = exp(-pow((vUv.x - (0.54 + lap * 0.24)) * 3.8, 2.0)) * 0.72;
            float foam = (shorePeak * 0.88 + surgeBand) * outerFade * (0.38 + lace * 0.78);
            float a = clamp(foam * vAlpha * (0.64 + 0.36 * lap) * distFade, 0.0, 0.62);
            if (a < 0.02) discard;
            vec3 col = mix(uFoamTint * 0.74, min(uFoamTint * 0.96, vec3(0.86)), smoothstep(0.25, 0.80, foam));
            fragColor = vec4(col, a);
        }
    """

    // ─── 7. SPRAY, RAIN & MIST PARTICLES ──────────────────────────────────────────
    const val PARTICLE_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 2) in vec4 aColor;
        uniform mat4 uViewProj;
        out vec2 vUv;
        out vec4 vColor;
        void main() {
            vUv = aUv;
            vColor = aColor;
            gl_Position = uViewProj * vec4(aPos, 1.0);
        }
    """

    const val PARTICLE_FS = """#version 300 es
        precision highp float;
        in vec2 vUv;
        in vec4 vColor;
        uniform sampler2D uSpriteTex;
        out vec4 fragColor;
        void main() {
            float mask = texture(uSpriteTex, vUv).a;
            float a = clamp(mask * vColor.a, 0.0, 0.72);
            if (a < 0.02) discard;
            fragColor = vec4(min(vColor.rgb, vec3(0.88)), a);
        }
    """

    // ─── 8. TRANSLUCENT FRESNEL ENERGY SHIELD / DOMAIN DOME (NEVER HIDES RIDER) ──
    const val ENERGY_SHIELD_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        uniform mat4 uViewProj;
        uniform mat4 uModel;
        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vUv;
        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aUv;
            gl_Position = uViewProj * wp;
        }
    """

    const val ENERGY_SHIELD_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vUv;
        uniform vec3 uCamPos;
        uniform vec3 uColor;
        uniform float uOpacity;
        uniform float uTime;
        uniform float uRimPower;
        out vec4 fragColor;
        void main() {
            vec3 N = (dot(vNormal, vNormal) > 0.000001) ? normalize(vNormal) : vec3(0.0, 1.0, 0.0);
            vec3 toCam = uCamPos - vWorldPos;
            vec3 V = toCam / max(length(toCam), 0.001);
            float ndv = abs(dot(N, V));
            float rim = pow(clamp(1.0 - ndv, 0.0001, 1.0), uRimPower);
            float scan = 0.78 + 0.22 * sin(vWorldPos.y * 9.0 - uTime * 5.2);
            float alpha = clamp((0.02 + rim * 0.80) * uOpacity * scan, 0.0, 0.52);
            if (alpha < 0.015) discard;
            vec3 col = clamp(uColor * (0.68 + rim * 0.36), vec3(0.0), vec3(0.95));
            fragColor = vec4(col, alpha);
        }
    """

    // ─── 9. NIGHT STADIUM FLOODLIGHT LAMP BANKS & VOLUMETRIC BEAMS ───────────────
    const val FLOODLIGHT_LAMP_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        uniform mat4 uViewProj;
        out vec2 vUv;
        out vec3 vWorldPos;
        void main() {
            vUv = aUv;
            vWorldPos = aPos;
            gl_Position = uViewProj * vec4(aPos, 1.0);
        }
    """

    const val FLOODLIGHT_LAMP_FS = """#version 300 es
        precision highp float;
        in vec2 vUv;
        in vec3 vWorldPos;
        uniform vec3 uCamPos;
        uniform float uFogDensity;
        uniform vec3 uFogColor;
        out vec4 fragColor;
        $HDRI_AND_ACES_GLSL
        void main() {
            // Crisp 4x3 stadium halogen/LED bulb grid with dark steel bezel framing
            vec2 grid = vUv * vec2(4.0, 3.0);
            vec2 cell = fract(grid) - 0.5;
            float bulb = smoothstep(0.46, 0.24, length(cell * vec2(1.0, 1.08)));
            float bezel = step(0.04, vUv.x) * step(vUv.x, 0.96) * step(0.05, vUv.y) * step(vUv.y, 0.95);
            vec3 lampCol = vec3(3.2, 3.0, 2.55);
            vec3 housing = vec3(0.04, 0.05, 0.06);
            vec3 col = mix(housing, lampCol, bulb * bezel);
            float dist = length(uCamPos - vWorldPos);
            float fog = 1.0 - exp(-dist * uFogDensity * 0.55);
            col = mix(col, uFogColor, clamp(fog, 0.0, 0.65));
            fragColor = vec4(toSrgb(acesToneMap(col)), 1.0);
        }
    """

    const val FLOODLIGHT_BEAM_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in float aHeightT;
        uniform mat4 uViewProj;
        out vec3 vWorldPos;
        out vec3 vNormal;
        out float vHeightT;
        void main() {
            vWorldPos = aPos;
            vNormal = normalize(aNormal);
            vHeightT = aHeightT;
            gl_Position = uViewProj * vec4(aPos, 1.0);
        }
    """

    const val FLOODLIGHT_BEAM_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vNormal;
        in float vHeightT;
        uniform vec3 uCamPos;
        uniform float uFogDensity;
        uniform float uTime;
        out vec4 fragColor;
        void main() {
            vec3 toCam = uCamPos - vWorldPos;
            float dist = length(toCam);
            vec3 V = toCam / max(dist, 0.001);
            vec3 N = (dot(vNormal, vNormal) > 0.0001) ? normalize(vNormal) : vec3(0.0, 1.0, 0.0);
            // Soft edge dissolution so cone silhouettes never show hard polygon edges
            float edge = pow(abs(dot(N, V)), 1.65);
            // Brighter near lamp head, smoothly fading down toward the river surface
            float heightFade = pow(clamp(1.0 - vHeightT, 0.0, 1.0), 1.35) * smoothstep(0.0, 0.06, vHeightT);
            // Subtle drifting night air mist shimmer inside the beam
            float mist = 0.88 + 0.12 * sin(vWorldPos.y * 0.45 + vWorldPos.x * 0.18 - uTime * 1.1);
            float distFade = exp(-dist * uFogDensity * 0.9);
            float alpha = clamp(edge * heightFade * mist * distFade * 0.24, 0.0, 0.16);
            if (alpha < 0.005) discard;
            vec3 beamCol = vec3(0.95, 0.92, 0.82);
            fragColor = vec4(beamCol * alpha, alpha);
        }
    """
}
