package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TextureBundle(val highRes: Boolean = false) {
    val palazzoTextures = IntArray(4)
    val stoneQuayTex: Int
    val roofTileTex: Int
    val rampWoodTex: Int
    val bricoleStripeTex: Int
    val waterNormalTex: Int
    val foamTex: Int
    val detailFabricTex: Int
    val spraySpriteTex: Int

    init {
        palazzoTextures[0] = uploadBitmap(makePalazzoBitmap(0xFFD9B277.toInt(), 0xFFC79A5E.toInt(), 0xFF3E634D.toInt(), 101))
        palazzoTextures[1] = uploadBitmap(makePalazzoBitmap(0xFFC8745B.toInt(), 0xFFAD5A44.toInt(), 0xFF42595D.toInt(), 202))
        palazzoTextures[2] = uploadBitmap(makePalazzoBitmap(0xFFDDA19B.toInt(), 0xFFC88782.toInt(), 0xFF564A41.toInt(), 303))
        palazzoTextures[3] = uploadBitmap(makePalazzoBitmap(0xFFE9DFCE.toInt(), 0xFFD5C9B2.toInt(), 0xFF385349.toInt(), 404))
        stoneQuayTex = uploadBitmap(makeStoneQuayBitmap())
        roofTileTex = uploadBitmap(makeRoofTileBitmap())
        rampWoodTex = uploadBitmap(makeRampWoodBitmap())
        bricoleStripeTex = uploadBitmap(makeBricoleBitmap())
        waterNormalTex = uploadBitmap(makeWaterNormalBitmap())
        foamTex = uploadBitmap(makeFoamBitmap())
        detailFabricTex = uploadBitmap(makeFabricDropletBitmap())
        spraySpriteTex = uploadBitmap(makeSpraySpriteBitmap(), clamp = true)
    }

    fun release() {
        val all = intArrayOf(
            *palazzoTextures, stoneQuayTex, roofTileTex, rampWoodTex,
            bricoleStripeTex, waterNormalTex, foamTex, detailFabricTex, spraySpriteTex
        )
        GLES30.glDeleteTextures(all.size, all, 0)
    }

    private fun uploadBitmap(bmp: Bitmap, clamp: Boolean = false): Int {
        val arr = IntArray(1)
        GLES30.glGenTextures(1, arr, 0)
        val id = arr[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        val wrap = if (clamp) GLES30.GL_CLAMP_TO_EDGE else GLES30.GL_REPEAT
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        val exts = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        if (exts.contains("GL_EXT_texture_filter_anisotropic")) {
            val maxAniso = FloatArray(1)
            GLES30.glGetFloatv(0x84FF, maxAniso, 0)
            if (maxAniso[0] > 1f) {
                GLES30.glTexParameterf(GLES30.GL_TEXTURE_2D, 0x84FE, minOf(maxAniso[0], if (highRes) 16f else 8f))
            }
        }
        bmp.recycle()
        return id
    }

    private fun makePalazzoBitmap(baseCol: Int, shadeCol: Int, shutterCol: Int, seed: Int): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(2f, 2f)
        val lw = 256f
        val lh = 256f
        val rng = Random(seed)

        // Weathered stucco wall gradient
        val wallPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, lh, baseCol, shadeCol, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, lw, lh, wallPaint)

        // Subtle plaster patina speckles
        val speckle = Paint()
        repeat(900) {
            val sx = rng.nextFloat() * lw
            val sy = rng.nextFloat() * lh
            val r = 1.0f + rng.nextFloat() * 5.5f
            speckle.color = if (rng.nextBoolean()) Color.argb(14, 255, 248, 232) else Color.argb(16, 48, 34, 24)
            c.drawCircle(sx, sy, r, speckle)
        }

        // Istrian marble horizontal cornices between stories
        val stonePaint = Paint().apply { color = Color.rgb(228, 218, 202) }
        val stoneShadow = Paint().apply { color = Color.argb(105, 52, 38, 28) }
        val floorYs = floatArrayOf(12f, 84f, 160f, 224f)
        for (fy in floorYs) {
            c.drawRect(0f, fy, lw, fy + 7f, stonePaint)
            c.drawRect(0f, fy + 7f, lw, fy + 11f, stoneShadow)
        }

        // Arched Venetian Gothic windows across 3 stories
        val glassPaint = Paint()
        val framePaint = Paint().apply { color = Color.rgb(236, 229, 214); style = Paint.Style.FILL }
        val shutterPaint = Paint().apply { color = shutterCol }
        val sillPaint = Paint().apply { color = Color.rgb(218, 208, 192) }
        val mullion = Paint().apply { color = Color.argb(165, 232, 222, 206); strokeWidth = 1.8f }

        val rows = listOf(28f to 48f, 102f to 48f, 178f to 42f)
        val cols = listOf(24f, 88f, 148f, 208f)
        for ((rowIdx, pair) in rows.withIndex()) {
            val wy = pair.first
            val wh = pair.second
            for (cx in cols) {
                if (rowIdx == 2 && (cx == 88f || cx == 148f)) {
                    // Ground-floor arched canal wooden dock door
                    val dw = 34f
                    c.drawOval(RectF(cx - 3f, wy - 4f, cx + dw + 3f, wy + dw + 2f), framePaint)
                    c.drawRect(cx - 3f, wy + dw / 2f, cx + dw + 3f, wy + 52f, framePaint)
                    val doorPaint = Paint().apply { color = Color.rgb(88, 52, 32) }
                    c.drawOval(RectF(cx, wy, cx + dw, wy + dw), doorPaint)
                    c.drawRect(cx, wy + dw / 2f, cx + dw, wy + 52f, doorPaint)
                    c.drawLine(cx + dw / 2f, wy + 4f, cx + dw / 2f, wy + 52f, Paint().apply { color = Color.rgb(52, 30, 18); strokeWidth = 1.5f })
                    continue
                }
                val ww = if (rowIdx == 1 && (cx == 88f || cx == 148f)) 36f else 28f
                val left = cx
                val right = cx + ww
                val archR = ww / 2f

                c.drawRect(left - 8f, wy + 8f, left - 1f, wy + wh, shutterPaint)
                c.drawRect(right + 1f, wy + 8f, right + 8f, wy + wh, shutterPaint)

                c.drawOval(RectF(left - 3f, wy - 3f, right + 3f, wy + ww + 3f), framePaint)
                c.drawRect(left - 3f, wy + archR, right + 3f, wy + wh + 2f, framePaint)

                glassPaint.shader = LinearGradient(
                    left, wy, right, wy + wh,
                    Color.rgb(34, 52, 68), Color.rgb(12, 18, 26), Shader.TileMode.CLAMP
                )
                c.drawOval(RectF(left, wy, right, wy + ww), glassPaint)
                c.drawRect(left, wy + archR, right, wy + wh, glassPaint)

                c.drawLine(left + ww / 2f, wy, left + ww / 2f, wy + wh, mullion)
                c.drawLine(left, wy + wh * 0.55f, right, wy + wh * 0.55f, mullion)

                c.drawRect(left - 6f, wy + wh, right + 6f, wy + wh + 6f, sillPaint)
                if (rowIdx == 1) {
                    c.drawRect(left - 5f, wy + wh - 10f, right + 5f, wy + wh - 7f, sillPaint)
                    var bx = left - 3f
                    while (bx <= right + 3f) {
                        c.drawRect(bx, wy + wh - 8f, bx + 2.5f, wy + wh, sillPaint)
                        bx += 6f
                    }
                }
            }
        }

        // Ground waterline dark masonry + mossy damp tint
        val tidePaint = Paint().apply {
            shader = LinearGradient(
                0f, 222f, 0f, lh,
                Color.argb(0, 40, 62, 48), Color.argb(170, 34, 54, 40), Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 222f, lw, lh, tidePaint)
        return bmp
    }

    private fun makeStoneQuayBitmap(): Bitmap {
        val size = if (highRes) 512 else 256
        val sc = size / 256f
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(sc, sc)
        c.drawColor(Color.rgb(142, 134, 120))
        val rng = Random(555)
        val p = Paint()
        val bevel = Paint().apply { color = Color.argb(46, 255, 250, 236) }
        val rowH = 32
        for (row in 0 until 256 / rowH) {
            val offset = if (row % 2 == 0) 0 else 32
            var x = -offset
            while (x < 256) {
                val w = 48 + rng.nextInt(32)
                val shade = 148 + rng.nextInt(44)
                p.color = Color.rgb(shade + 8, shade + 2, shade - 8)
                c.drawRect(x + 2f, row * rowH + 2f, x + w - 2f, (row + 1) * rowH - 2f, p)
                if (highRes) {
                    c.drawRect(x + 2f, row * rowH + 2f, x + w - 2f, row * rowH + 4.2f, bevel)
                }
                x += w
            }
        }
        if (highRes) {
            val grain = Paint()
            repeat(1800) {
                val gx = rng.nextFloat() * 256f
                val gy = rng.nextFloat() * 256f
                val gr = 0.6f + rng.nextFloat() * 1.8f
                grain.color = if (rng.nextBoolean()) Color.argb(20, 250, 244, 230) else Color.argb(24, 54, 48, 40)
                c.drawCircle(gx, gy, gr, grain)
            }
        }
        // Subtle moss damp gradient at bottom
        p.shader = LinearGradient(
            0f, 128f, 0f, 256f,
            Color.argb(0, 45, 72, 52), Color.argb(128, 45, 72, 52), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 128f, 256f, 256f, p)
        return bmp
    }

    private fun makeRoofTileBitmap(): Bitmap {
        val size = if (highRes) 512 else 128
        val sc = size / 128f
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(sc, sc)
        c.drawColor(Color.rgb(120, 52, 34))
        val rng = Random(777)
        val p = Paint()
        val hi = Paint().apply { color = Color.argb(44, 255, 206, 174) }
        for (row in 0 until 8) {
            val y = row * 16f
            for (col in 0 until 8) {
                val x = col * 16f
                val v = rng.nextInt(32)
                p.color = Color.rgb(148 + v, 66 + v / 2, 40 + v / 3)
                c.drawRoundRect(RectF(x + 1f, y + 1f, x + 15f, y + 16.5f), 5f, 5f, p)
                if (highRes) {
                    c.drawRoundRect(RectF(x + 3.5f, y + 2f, x + 8.5f, y + 14.5f), 3f, 3f, hi)
                }
            }
        }
        return bmp
    }

    private fun makeRampWoodBitmap(): Bitmap {
        val size = if (highRes) 512 else 256
        val sc = size / 256f
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(sc, sc)
        c.drawColor(Color.rgb(138, 96, 58))
        val p = Paint()
        val grain = Paint().apply { strokeWidth = 0.8f }
        val bolt = Paint().apply { color = Color.rgb(72, 66, 58) }
        val rng = Random(888)
        // Horizontal wooden deck planks with grain fibers and bolts in Extra mode
        for (i in 0 until 16) {
            val y = i * 16f
            val tone = 112 + rng.nextInt(44)
            p.color = Color.rgb(tone + 26, tone, tone - 34)
            c.drawRect(0f, y, 256f, y + 14.5f, p)
            if (highRes) {
                repeat(10) {
                    val gy = y + 1.5f + rng.nextFloat() * 12f
                    grain.color = if (rng.nextBoolean()) Color.argb(30, 62, 38, 18) else Color.argb(24, 218, 184, 132)
                    c.drawLine(0f, gy, 256f, gy + (rng.nextFloat() - 0.5f) * 2.5f, grain)
                }
                c.drawCircle(16f, y + 7.5f, 1.8f, bolt)
                c.drawCircle(240f, y + 7.5f, 1.8f, bolt)
            }
            p.color = Color.argb(95, 42, 26, 12)
            c.drawRect(0f, y + 14.5f, 256f, y + 16f, p)
        }
        // Bold golden-cyan launch chevrons guiding riders onto the ramp!
        val chev = Paint().apply {
            color = Color.argb(235, 245, 200, 82)
            style = Paint.Style.STROKE
            strokeWidth = 18f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        for (cy in listOf(76f, 154f, 232f)) {
            path.reset()
            path.moveTo(46f, cy)
            path.lineTo(128f, cy - 52f)
            path.lineTo(210f, cy)
            c.drawPath(path, chev)
        }
        return bmp
    }

    private fun makeBricoleBitmap(): Bitmap {
        val w = 64
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        // Iconic Venetian crimson-and-ivory barber-pole mooring stripes!
        val stripeH = 32
        for (y in 0 until h step stripeH) {
            val isRed = (y / stripeH) % 2 == 0
            p.color = if (isRed) Color.rgb(176, 46, 42) else Color.rgb(236, 228, 212)
            c.drawRect(0f, y.toFloat(), w.toFloat(), (y + stripeH).toFloat(), p)
        }
        // Gold top ring band
        p.color = Color.rgb(220, 178, 86)
        c.drawRect(0f, 0f, w.toFloat(), 14f, p)
        // Weathered wood shading bottom
        p.shader = LinearGradient(
            0f, 165f, 0f, h.toFloat(),
            Color.argb(0, 72, 56, 38), Color.argb(215, 62, 48, 32), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 165f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun makeWaterNormalBitmap(): Bitmap {
        val size = if (highRes) 512 else 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val twoPi = (Math.PI * 2.0).toFloat()
        fun h(x: Float, y: Float): Float {
            val u = x * twoPi
            val v = y * twoPi
            // Intersecting capillary ripple octaves (strictly tileable on [0, 1))
            val w1 = sin(u * 2f + v * 1f + sin(v * 2f) * 0.45f) * 0.28f
            val w2 = cos(u * 3f - v * 2f + cos(u * 1f + v * 3f) * 0.35f) * 0.22f
            val w3 = sin(u * 5f + v * 4f - cos(u * 2f - v * 3f) * 0.30f) * 0.14f
            val w4 = cos(u * 7f - v * 6f) * 0.095f
            val w5 = sin(u * 11f + v * 9f) * 0.055f
            val w6 = cos(u * 13f - v * 15f) * 0.038f
            var sum = w1 + w2 + w3 + w4 + w5 + w6
            if (highRes) {
                sum += sin(u * 21f + v * 17f) * 0.024f + cos(u * 29f - v * 23f) * 0.016f
            }
            return sum
        }
        val eps = 1f / size
        val gain = if (highRes) 34f else 26f
        for (iy in 0 until size) {
            for (ix in 0 until size) {
                val u = ix.toFloat() / size
                val v = iy.toFloat() / size
                val dx = (h(u + eps, v) - h(u - eps, v)) * gain
                val dy = (h(u, v + eps) - h(u, v - eps)) * gain
                val len = kotlin.math.sqrt(dx * dx + dy * dy + 1f)
                val r = (((-dx / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = (((-dy / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val b = (((1f / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[iy * size + ix] = Color.rgb(r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun makeFoamBitmap(): Bitmap {
        val size = if (highRes) 512 else 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val rng = Random(999)
        // Generate tileable Voronoi cell centers for lacy sea-foam bubble web!
        val cellCount = if (highRes) 48 else 26
        val cx = FloatArray(cellCount) { rng.nextFloat() }
        val cy = FloatArray(cellCount) { rng.nextFloat() }
        val edgeSharp = if (highRes) 19f else 14f
        for (iy in 0 until size) {
            val v = iy.toFloat() / size
            for (ix in 0 until size) {
                val u = ix.toFloat() / size
                var d1 = 9f
                var d2 = 9f
                for (i in 0 until cellCount) {
                    var dx = kotlin.math.abs(u - cx[i])
                    var dy = kotlin.math.abs(v - cy[i])
                    if (dx > 0.5f) dx = 1f - dx
                    if (dy > 0.5f) dy = 1f - dy
                    val d = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (d < d1) {
                        d2 = d1
                        d1 = d
                    } else if (d < d2) {
                        d2 = d
                    }
                }
                // Thin organic bubble ridges along Voronoi cell edges + micro speckle
                val edge = (1f - ((d2 - d1) * edgeSharp).coerceIn(0f, 1f))
                val fine = (0.5f + 0.5f * sin(u * Math.PI.toFloat() * 16f + cos(v * Math.PI.toFloat() * 12f))) * 0.24f
                val lacy = (edge * edge * 0.88f + fine + (rng.nextFloat() - 0.5f) * 0.14f).coerceIn(0f, 1f)
                val c = (lacy * 255f).toInt()
                pixels[iy * size + ix] = Color.rgb(c, c, c)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun makeFabricDropletBitmap(): Bitmap {
        val size = if (highRes) 256 else 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val rng = Random(1234)
        for (iy in 0 until size) {
            for (ix in 0 until size) {
                // R = neoprene woven diamond pattern, G = water droplet micro specks
                val weave = if (((ix / 2) + (iy / 2)) % 2 == 0) 190 else 110
                val drop = if (rng.nextFloat() > 0.965f) 245 else 40
                pixels[iy * size + ix] = Color.rgb(weave, drop, weave)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun makeSpraySpriteBitmap(): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint().apply {
            shader = RadialGradient(
                size / 2f, size / 2f, size / 2f,
                intArrayOf(
                    Color.argb(255, 255, 255, 255),
                    Color.argb(185, 236, 248, 255),
                    Color.argb(48, 195, 234, 244),
                    Color.argb(0, 195, 234, 244)
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        return bmp
    }
}
