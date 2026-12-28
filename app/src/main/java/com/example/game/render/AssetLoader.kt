package com.example.game.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.util.Log
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Loaded real CC0 PBR photo texture set from Poly Haven (albedo + OpenGL normal + roughness).
 */
class PbrMaterialTex(
    val albedo: Int,
    val normal: Int,
    val roughness: Int,
    val alphaCutout: Boolean = false
) {
    fun release() {
        val arr = intArrayOf(albedo, normal, roughness)
        GLES30.glDeleteTextures(3, arr, 0)
    }
}

/**
 * Loads real CC0 Poly Haven photo textures, Radiance 32-bit RLE .hdr HDRI environment maps
 * (RGBM-encoded for universal mobile ES 3.0 linear filtering), and glTF 2.0 3D models.
 */
object AssetLoader {
    private const val TAG = "AssetLoader"

    @Volatile
    var extraTexturesEnabled: Boolean = false

    fun maxAnisotropyCap(extra: Boolean = extraTexturesEnabled): Float = if (extra) 16f else 8f

    fun applyAnisotropy(texId: Int, extra: Boolean = extraTexturesEnabled) {
        if (texId == 0) return
        val exts = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        if (!exts.contains("GL_EXT_texture_filter_anisotropic")) return
        val maxAniso = FloatArray(1)
        GLES30.glGetFloatv(0x84FF /* GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT */, maxAniso, 0)
        if (maxAniso[0] > 1f) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glTexParameterf(
                GLES30.GL_TEXTURE_2D,
                0x84FE /* GL_TEXTURE_MAX_ANISOTROPY_EXT */,
                minOf(maxAniso[0], maxAnisotropyCap(extra))
            )
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        }
    }

    fun loadTexture2D(
        context: Context,
        assetPath: String,
        repeat: Boolean = true,
        isSrgb: Boolean = false
    ): Int {
        val bmp = context.assets.open(assetPath).use { stream ->
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inPremultiplied = false
            }
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: run {
            Log.e(TAG, "Failed to decode bitmap: $assetPath")
            return createSolidTexture(255, 255, 255, 255)
        }

        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val tex = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)

        // Anisotropic filtering (up to 16x under Extra, 8x otherwise) for sharp oblique riverbanks and wet rock
        applyAnisotropy(tex)
        bmp.recycle()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return tex
    }

    fun loadPbrSet(
        context: Context,
        albedoPath: String,
        normalPath: String,
        roughPath: String,
        repeat: Boolean = true,
        alphaCutout: Boolean = false
    ): PbrMaterialTex = PbrMaterialTex(
        albedo = loadTexture2D(context, albedoPath, repeat = repeat, isSrgb = true),
        normal = loadTexture2D(context, normalPath, repeat = repeat, isSrgb = false),
        roughness = loadTexture2D(context, roughPath, repeat = repeat, isSrgb = false),
        alphaCutout = alphaCutout
    )

    fun createSolidTexture(r: Int, g: Int, b: Int, a: Int): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val tex = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        val buf = ByteBuffer.allocateDirect(4).apply {
            put(r.toByte()); put(g.toByte()); put(b.toByte()); put(a.toByte())
            position(0)
        }
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, 1, 1, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return tex
    }

    /**
     * Loads a real Radiance RGBE (.hdr) equirectangular sky texture and encodes it into RGBM
     * (max range = 8.0) inside RGBA8 with mipmaps so bilinear filtering works smoothly on 100% of GPUs!
     */
    fun loadHdrRgbm(context: Context, assetPath: String, maxRange: Float = 8.0f): Int {
        return try {
            context.assets.open(assetPath).use { raw ->
                val inp = BufferedInputStream(raw, 16384)
                // Read header lines until blank line
                var headerLine = readAsciiLine(inp)
                while (headerLine != null && headerLine.isNotEmpty()) {
                    headerLine = readAsciiLine(inp)
                }
                val resLine = readAsciiLine(inp) ?: error("Missing HDR resolution line in $assetPath")
                val parts = resLine.trim().split(Regex("\\s+"))
                val height = parts[1].toInt()
                val width = parts[3].toInt()

                val rgbe = ByteArray(width * 4)
                val outBuf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())

                for (y in 0 until height) {
                    decodeRgbeScanline(inp, rgbe, width)
                    for (x in 0 until width) {
                        val idx = x * 4
                        val e = rgbe[idx + 3].toInt() and 0xFF
                        var rf = 0f; var gf = 0f; var bf = 0f
                        if (e != 0) {
                            val f = Math.scalb(1.0, e - (128 + 8)).toFloat()
                            rf = (rgbe[idx].toInt() and 0xFF) * f
                            gf = (rgbe[idx + 1].toInt() and 0xFF) * f
                            bf = (rgbe[idx + 2].toInt() and 0xFF) * f
                        }
                        // Encode linear HDR into RGBM with range [0..maxRange]
                        val nr = (rf / maxRange).coerceIn(0f, 1f)
                        val ng = (gf / maxRange).coerceIn(0f, 1f)
                        val nb = (bf / maxRange).coerceIn(0f, 1f)
                        var m = max(max(nr, ng), nb)
                        m = (ceil(m * 255f) / 255f).coerceIn(1f / 255f, 1f)
                        val er = ((nr / m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
                        val eg = ((ng / m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
                        val eb = ((nb / m).coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
                        val em = (m * 255f + 0.5f).toInt().coerceIn(1, 255)
                        outBuf.put(er.toByte())
                        outBuf.put(eg.toByte())
                        outBuf.put(eb.toByte())
                        outBuf.put(em.toByte())
                    }
                }
                outBuf.position(0)

                val ids = IntArray(1)
                GLES30.glGenTextures(1, ids, 0)
                val tex = ids[0]
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
                GLES30.glTexImage2D(
                    GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8,
                    width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, outBuf
                )
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
                GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
                Log.i(TAG, "Loaded HDRI $assetPath (${width}x${height})")
                tex
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load HDRI $assetPath", t)
            createSolidTexture(120, 130, 138, 64)
        }
    }

    private fun readAsciiLine(inp: BufferedInputStream): String? {
        val sb = StringBuilder()
        var c = inp.read()
        if (c == -1) return null
        while (c != -1 && c != '\n'.code) {
            if (c != '\r'.code) sb.append(c.toChar())
            c = inp.read()
        }
        return sb.toString()
    }

    private fun decodeRgbeScanline(inp: BufferedInputStream, scanline: ByteArray, width: Int) {
        val b0 = inp.read()
        val b1 = inp.read()
        val b2 = inp.read()
        val b3 = inp.read()
        if (b0 != 2 || b1 != 2 || (b2 and 0x80) != 0 || (((b2 shl 8) or b3) != width)) {
            // Uncompressed fallback
            scanline[0] = b0.toByte()
            scanline[1] = b1.toByte()
            scanline[2] = b2.toByte()
            scanline[3] = b3.toByte()
            var readTotal = 4
            while (readTotal < width * 4) {
                val n = inp.read(scanline, readTotal, width * 4 - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            return
        }
        // New-style adaptive RLE per channel
        for (ch in 0 until 4) {
            var x = 0
            while (x < width) {
                val code = inp.read()
                if (code > 128) {
                    val count = code - 128
                    val value = inp.read().toByte()
                    var k = 0
                    while (k < count && x < width) {
                        scanline[x * 4 + ch] = value
                        x++; k++
                    }
                } else {
                    val count = code
                    var k = 0
                    while (k < count && x < width) {
                        scanline[x * 4 + ch] = inp.read().toByte()
                        x++; k++
                    }
                }
            }
        }
    }

    /**
     * Pure-Kotlin glTF 2.0 mesh loader producing interleaved PBR vertices:
     * [pos(3), normal(3), uv(2), tangent(3), colorRough(4)] = 15 floats per vertex!
     */
    fun loadGltfPrimitive(
        context: Context,
        gltfAssetPath: String,
        meshIndex: Int = 0,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        baseRough: Float = 0.72f
    ): GpuMesh? {
        return try {
            val baseDir = gltfAssetPath.substringBeforeLast('/')
            val jsonText = context.assets.open(gltfAssetPath).bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)
            val buffers = root.getJSONArray("buffers")
            val binUri = buffers.getJSONObject(0).getString("uri")
            val binBytes = context.assets.open("$baseDir/$binUri").use { it.readBytes() }
            val bb = ByteBuffer.wrap(binBytes).order(ByteOrder.LITTLE_ENDIAN)

            val bufferViews = root.getJSONArray("bufferViews")
            val accessors = root.getJSONArray("accessors")
            val meshObj = root.getJSONArray("meshes").getJSONObject(meshIndex)
            val prim = meshObj.getJSONArray("primitives").getJSONObject(0)
            val attrs = prim.getJSONObject("attributes")

            val posAccIdx = attrs.getInt("POSITION")
            val normAccIdx = attrs.optInt("NORMAL", -1)
            val uvAccIdx = attrs.optInt("TEXCOORD_0", -1)
            val idxAccIdx = prim.getInt("indices")

            val posArr = readVecFloats(bb, bufferViews, accessors, posAccIdx, 3)
            val vertCount = posArr.size / 3
            val normArr = if (normAccIdx >= 0) readVecFloats(bb, bufferViews, accessors, normAccIdx, 3) else FloatArray(vertCount * 3)
            val uvArr = if (uvAccIdx >= 0) readVecFloats(bb, bufferViews, accessors, uvAccIdx, 2) else FloatArray(vertCount * 2)
            val indices = readIndices(bb, bufferViews, accessors, idxAccIdx)

            // Accumulate smooth tangent vectors per vertex for accurate normal mapping
            val tanArr = FloatArray(vertCount * 3)
            var t = 0
            while (t + 2 < indices.size) {
                val i0 = indices[t]
                val i1 = indices[t + 1]
                val i2 = indices[t + 2]
                val x1 = posArr[i1 * 3] - posArr[i0 * 3]
                val y1 = posArr[i1 * 3 + 1] - posArr[i0 * 3 + 1]
                val z1 = posArr[i1 * 3 + 2] - posArr[i0 * 3 + 2]
                val x2 = posArr[i2 * 3] - posArr[i0 * 3]
                val y2 = posArr[i2 * 3 + 1] - posArr[i0 * 3 + 1]
                val z2 = posArr[i2 * 3 + 2] - posArr[i0 * 3 + 2]
                val s1 = uvArr[i1 * 2] - uvArr[i0 * 2]
                val t1 = uvArr[i1 * 2 + 1] - uvArr[i0 * 2 + 1]
                val s2 = uvArr[i2 * 2] - uvArr[i0 * 2]
                val t2 = uvArr[i2 * 2 + 1] - uvArr[i0 * 2 + 1]
                val det = s1 * t2 - s2 * t1
                val inv = if (abs(det) > 1e-6f) 1f / det else 0f
                val tx = (t2 * x1 - t1 * x2) * inv
                val ty = (t2 * y1 - t1 * y2) * inv
                val tz = (t2 * z1 - t1 * z2) * inv
                for (vi in intArrayOf(i0, i1, i2)) {
                    tanArr[vi * 3] += tx
                    tanArr[vi * 3 + 1] += ty
                    tanArr[vi * 3 + 2] += tz
                }
                t += 3
            }

            // Build interleaved 15-float vertex buffer matching PBR_WORLD_VS
            val mb = MeshBuilder(vertCount * 15, indices.size)
            for (v in 0 until vertCount) {
                var tx = tanArr[v * 3]
                var ty = tanArr[v * 3 + 1]
                var tz = tanArr[v * 3 + 2]
                val len = sqrt(tx * tx + ty * ty + tz * tz)
                if (len > 1e-5f) {
                    tx /= len; ty /= len; tz /= len
                } else {
                    tx = 1f; ty = 0f; tz = 0f
                }
                mb.addFloats(
                    posArr[v * 3], posArr[v * 3 + 1], posArr[v * 3 + 2],
                    normArr[v * 3], normArr[v * 3 + 1], normArr[v * 3 + 2],
                    uvArr[v * 2], uvArr[v * 2 + 1],
                    tx, ty, tz,
                    tintR, tintG, tintB, baseRough
                )
            }
            var k = 0
            while (k + 2 < indices.size) {
                mb.addTriangle(indices[k], indices[k + 1], indices[k + 2])
                k += 3
            }
            mb.build(intArrayOf(3, 3, 2, 3, 4))
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load glTF $gltfAssetPath[$meshIndex]", t)
            null
        }
    }

    private fun readVecFloats(
        bb: ByteBuffer,
        bufferViews: org.json.JSONArray,
        accessors: org.json.JSONArray,
        accIndex: Int,
        components: Int
    ): FloatArray {
        val acc = accessors.getJSONObject(accIndex)
        val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
        val count = acc.getInt("count")
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val stride = bv.optInt("byteStride", components * 4).let { if (it <= 0) components * 4 else it }
        val out = FloatArray(count * components)
        for (i in 0 until count) {
            val pos = baseOffset + i * stride
            for (c in 0 until components) {
                out[i * components + c] = bb.getFloat(pos + c * 4)
            }
        }
        return out
    }

    private fun readIndices(
        bb: ByteBuffer,
        bufferViews: org.json.JSONArray,
        accessors: org.json.JSONArray,
        accIndex: Int
    ): IntArray {
        val acc = accessors.getJSONObject(accIndex)
        val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val out = IntArray(count)
        when (compType) {
            5123 -> { // UNSIGNED_SHORT
                for (i in 0 until count) {
                    out[i] = bb.getShort(baseOffset + i * 2).toInt() and 0xFFFF
                }
            }
            5125 -> { // UNSIGNED_INT
                for (i in 0 until count) {
                    out[i] = bb.getInt(baseOffset + i * 4)
                }
            }
            else -> {
                for (i in 0 until count) {
                    out[i] = bb.get(baseOffset + i).toInt() and 0xFF
                }
            }
        }
        return out
    }
}
