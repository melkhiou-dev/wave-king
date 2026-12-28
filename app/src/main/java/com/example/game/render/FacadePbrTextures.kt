package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates crisp 512x512 architectural PBR material sets (albedo + OpenGL tangent-space
 * normal map + roughness map) with recessed windows, mullions, shutters, ground-floor doors,
 * balcony rails, and cornices so buildings across all biomes read sharply up close and afar.
 */
class FacadePbrTextures {
    val skyscraperMat: PbrMaterialTex = buildSkyscraperMat()
    val townFacadeMat: PbrMaterialTex = buildTownFacadeMat()
    val japanFacadeMat: PbrMaterialTex = buildJapanFacadeMat()
    val templeStoneMat: PbrMaterialTex = buildTempleStoneMat()

    fun release() {
        skyscraperMat.release()
        townFacadeMat.release()
        japanFacadeMat.release()
        templeStoneMat.release()
    }

    private fun upload(bmp: Bitmap, repeat: Boolean = true): Int {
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

        val exts = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        if (exts.contains("GL_EXT_texture_filter_anisotropic")) {
            val maxAniso = FloatArray(1)
            GLES30.glGetFloatv(0x84FF /* GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT */, maxAniso, 0)
            if (maxAniso[0] > 1f) {
                GLES30.glTexParameterf(
                    GLES30.GL_TEXTURE_2D,
                    0x84FE /* GL_TEXTURE_MAX_ANISOTROPY_EXT */,
                    minOf(maxAniso[0], 8f)
                )
            }
        }
        bmp.recycle()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return tex
    }

    private fun heightToNormalBitmap(height: FloatArray, size: Int, strength: Float): Bitmap {
        val pixels = IntArray(size * size)
        fun sample(x: Int, y: Int): Float {
            val wx = ((x % size) + size) % size
            val wy = ((y % size) + size) % size
            return height[wy * size + wx]
        }
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = (sample(x + 1, y) - sample(x - 1, y)) * strength
                val dy = (sample(x, y + 1) - sample(x, y - 1)) * strength
                val len = sqrt(dx * dx + dy * dy + 1f)
                val r = (((-dx / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = (((dy / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val b = (((1f / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    private fun fillRectHeight(h: FloatArray, size: Int, l: Int, t: Int, r: Int, b: Int, v: Float) {
        val cl = l.coerceIn(0, size)
        val cr = r.coerceIn(0, size)
        val ct = t.coerceIn(0, size)
        val cb = b.coerceIn(0, size)
        for (y in ct until cb) {
            val row = y * size
            for (x in cl until cr) h[row + x] = v
        }
    }

    private fun fillRectRough(rough: IntArray, size: Int, l: Int, t: Int, r: Int, b: Int, gray: Int) {
        val col = Color.rgb(gray, gray, gray)
        val cl = l.coerceIn(0, size)
        val cr = r.coerceIn(0, size)
        val ct = t.coerceIn(0, size)
        val cb = b.coerceIn(0, size)
        for (y in ct until cb) {
            val row = y * size
            for (x in cl until cr) rough[row + x] = col
        }
    }

    /** Modern glass curtain-wall skyscraper with steel mullions, floor slabs, & lit office windows. */
    private fun buildSkyscraperMat(): PbrMaterialTex {
        val sz = 512
        val albedo = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(albedo)
        val height = FloatArray(sz * sz) { 0.85f }
        val rough = IntArray(sz * sz) { Color.rgb(168, 168, 168) }
        val rng = Random(5051)
        val paint = Paint()

        // Brushed concrete / aluminum spandrel base
        c.drawColor(Color.rgb(66, 74, 86))

        val rows = 8
        val cols = 6
        val cellH = sz / rows
        val cellW = sz / cols
        for (r in 0 until rows) {
            val y0 = r * cellH
            val isMech = (r == 4)
            // Horizontal spandrel beam shadow
            paint.color = if (isMech) Color.rgb(54, 60, 70) else Color.rgb(82, 92, 106)
            c.drawRect(0f, y0.toFloat(), sz.toFloat(), (y0 + 14).toFloat(), paint)
            fillRectHeight(height, sz, 0, y0, sz, y0 + 14, 0.96f)
            fillRectRough(rough, sz, 0, y0, sz, y0 + 14, 152)

            for (col in 0 until cols) {
                val x0 = col * cellW
                val wl = x0 + 7
                val wr = x0 + cellW - 7
                val wt = y0 + 15
                val wb = y0 + cellH - 6
                if (isMech) {
                    // Louvered mechanical ventilation floor
                    paint.color = Color.rgb(42, 48, 56)
                    c.drawRect(wl.toFloat(), wt.toFloat(), wr.toFloat(), wb.toFloat(), paint)
                    paint.color = Color.rgb(72, 80, 92)
                    var ly = wt + 4
                    while (ly < wb - 2) {
                        c.drawRect(wl.toFloat(), ly.toFloat(), wr.toFloat(), (ly + 2).toFloat(), paint)
                        fillRectHeight(height, sz, wl, ly, wr, ly + 2, 0.72f)
                        ly += 7
                    }
                } else {
                    // Reflective office window pane with realistic sky/interior gradient + occasional warm lights
                    val lit = rng.nextFloat() < 0.28f
                    paint.shader = if (lit) {
                        LinearGradient(
                            wl.toFloat(), wt.toFloat(), wr.toFloat(), wb.toFloat(),
                            Color.rgb(225, 198, 138), Color.rgb(122, 106, 78), Shader.TileMode.CLAMP
                        )
                    } else {
                        val tint = rng.nextInt(26)
                        LinearGradient(
                            wl.toFloat(), wt.toFloat(), wr.toFloat(), wb.toFloat(),
                            Color.rgb(64 + tint, 96 + tint, 128 + tint),
                            Color.rgb(24 + tint / 2, 38 + tint / 2, 54 + tint / 2),
                            Shader.TileMode.CLAMP
                        )
                    }
                    c.drawRect(wl.toFloat(), wt.toFloat(), wr.toFloat(), wb.toFloat(), paint)
                    paint.shader = null
                    // Subtle office blind strip
                    if (!lit && rng.nextFloat() < 0.45f) {
                        val blindH = wt + rng.nextInt((wb - wt) / 2)
                        paint.color = Color.argb(68, 200, 212, 224)
                        c.drawRect(wl.toFloat(), wt.toFloat(), wr.toFloat(), blindH.toFloat(), paint)
                    }
                    // Thin center vertical mullion
                    val midX = (wl + wr) / 2
                    paint.color = Color.rgb(44, 52, 62)
                    c.drawRect((midX - 1).toFloat(), wt.toFloat(), (midX + 2).toFloat(), wb.toFloat(), paint)

                    fillRectHeight(height, sz, wl, wt, wr, wb, 0.22f)
                    fillRectHeight(height, sz, midX - 1, wt, midX + 2, wb, 0.68f)
                    fillRectRough(rough, sz, wl, wt, wr, wb, 36) // glossy glass!
                    fillRectRough(rough, sz, midX - 1, wt, midX + 2, wb, 132)
                }
            }
        }
        val normal = heightToNormalBitmap(height, sz, 6.2f)
        val roughBmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888).apply {
            setPixels(rough, 0, sz, 0, 0, sz, sz)
        }
        return PbrMaterialTex(upload(albedo), upload(normal), upload(roughBmp))
    }

    /** Multi-story masonry/plaster town facade with shuttered windows, doors, sills & balcony rails. */
    private fun buildTownFacadeMat(): PbrMaterialTex {
        val sz = 512
        val albedo = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(albedo)
        val height = FloatArray(sz * sz) { 0.68f }
        val rough = IntArray(sz * sz) { Color.rgb(214, 214, 214) }
        val rng = Random(6123)
        val paint = Paint()

        // Warm weathered plaster gradient
        paint.shader = LinearGradient(0f, 0f, 0f, sz.toFloat(), Color.rgb(220, 206, 184), Color.rgb(186, 170, 148), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), paint)
        paint.shader = null
        // Subtle plaster grit & stone block joints
        repeat(1600) {
            paint.color = if (rng.nextBoolean()) Color.argb(14, 255, 250, 240) else Color.argb(18, 72, 56, 40)
            c.drawCircle(rng.nextFloat() * sz, rng.nextFloat() * sz, 1f + rng.nextFloat() * 4.5f, paint)
        }

        // Stone horizontal cornices separating 3 stories
        val cornices = intArrayOf(18, 172, 330, 494)
        for (fy in cornices) {
            paint.color = Color.rgb(228, 220, 204)
            c.drawRect(0f, fy.toFloat(), sz.toFloat(), (fy + 12).toFloat(), paint)
            paint.color = Color.argb(95, 58, 44, 30)
            c.drawRect(0f, (fy + 12).toFloat(), sz.toFloat(), (fy + 18).toFloat(), paint)
            fillRectHeight(height, sz, 0, fy, sz, fy + 12, 0.96f)
            fillRectRough(rough, sz, 0, fy, sz, fy + 12, 198)
        }

        val cols = intArrayOf(46, 168, 290, 412)
        // Upper 2 stories: framed windows with shutters, mullions, & balcony railings on middle story
        for ((rowIdx, wy) in listOf(46, 202).withIndex()) {
            val wh = 96
            val ww = 54
            for (cx in cols) {
                // Dark timber shutters flanking window
                paint.color = Color.rgb(72, 88, 76)
                c.drawRect((cx - 16).toFloat(), (wy + 2).toFloat(), (cx - 2).toFloat(), (wy + wh).toFloat(), paint)
                c.drawRect((cx + ww + 2).toFloat(), (wy + 2).toFloat(), (cx + ww + 16).toFloat(), (wy + wh).toFloat(), paint)
                fillRectHeight(height, sz, cx - 16, wy + 2, cx - 2, wy + wh, 0.86f)
                fillRectHeight(height, sz, cx + ww + 2, wy + 2, cx + ww + 16, wy + wh, 0.86f)

                // Stone window casing
                paint.color = Color.rgb(232, 226, 214)
                c.drawRect((cx - 4).toFloat(), (wy - 4).toFloat(), (cx + ww + 4).toFloat(), (wy + wh + 6).toFloat(), paint)
                fillRectHeight(height, sz, cx - 4, wy - 4, cx + ww + 4, wy + wh + 6, 0.92f)

                // Recessed reflective glass pane
                val lit = rng.nextFloat() < 0.22f
                paint.shader = if (lit) {
                    LinearGradient(cx.toFloat(), wy.toFloat(), (cx + ww).toFloat(), (wy + wh).toFloat(), Color.rgb(232, 194, 128), Color.rgb(120, 88, 48), Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(cx.toFloat(), wy.toFloat(), (cx + ww).toFloat(), (wy + wh).toFloat(), Color.rgb(42, 62, 82), Color.rgb(18, 26, 36), Shader.TileMode.CLAMP)
                }
                c.drawRect(cx.toFloat(), wy.toFloat(), (cx + ww).toFloat(), (wy + wh).toFloat(), paint)
                paint.shader = null
                fillRectHeight(height, sz, cx, wy, cx + ww, wy + wh, 0.16f)
                fillRectRough(rough, sz, cx, wy, cx + ww, wy + wh, 42)

                // White window mullions
                paint.color = Color.rgb(226, 218, 204)
                c.drawRect((cx + ww / 2 - 2).toFloat(), wy.toFloat(), (cx + ww / 2 + 2).toFloat(), (wy + wh).toFloat(), paint)
                c.drawRect(cx.toFloat(), (wy + wh / 2 - 2).toFloat(), (cx + ww).toFloat(), (wy + wh / 2 + 2).toFloat(), paint)
                fillRectHeight(height, sz, cx + ww / 2 - 2, wy, cx + ww / 2 + 2, wy + wh, 0.56f)

                // Projecting stone sill + wrought-iron balcony railing on row 1
                paint.color = Color.rgb(218, 210, 196)
                c.drawRect((cx - 10).toFloat(), (wy + wh + 2).toFloat(), (cx + ww + 10).toFloat(), (wy + wh + 14).toFloat(), paint)
                fillRectHeight(height, sz, cx - 10, wy + wh + 2, cx + ww + 10, wy + wh + 14, 1.0f)
                if (rowIdx == 1) {
                    paint.color = Color.rgb(42, 46, 52)
                    c.drawRect((cx - 12).toFloat(), (wy + wh - 24).toFloat(), (cx + ww + 12).toFloat(), (wy + wh - 20).toFloat(), paint)
                    var bx = cx - 10
                    while (bx <= cx + ww + 10) {
                        c.drawRect(bx.toFloat(), (wy + wh - 22).toFloat(), (bx + 3).toFloat(), (wy + wh + 2).toFloat(), paint)
                        bx += 9
                    }
                }
            }
        }

        // Ground story: alternating arched wooden doors & recessed shopfront windows
        for ((idx, cx) in cols.withIndex()) {
            val isDoor = idx == 1 || idx == 3
            val dw = if (isDoor) 58 else 56
            val dt = 372
            val db = 492
            paint.color = Color.rgb(212, 204, 188)
            c.drawRect((cx - 6).toFloat(), (dt - 6).toFloat(), (cx + dw + 6).toFloat(), db.toFloat(), paint)
            fillRectHeight(height, sz, cx - 6, dt - 6, cx + dw + 6, db, 0.90f)
            if (isDoor) {
                paint.color = Color.rgb(92, 58, 36)
                c.drawRect(cx.toFloat(), dt.toFloat(), (cx + dw).toFloat(), db.toFloat(), paint)
                paint.color = Color.rgb(64, 38, 22)
                c.drawRect((cx + 8).toFloat(), (dt + 10).toFloat(), (cx + dw / 2 - 3).toFloat(), (dt + 52).toFloat(), paint)
                c.drawRect((cx + dw / 2 + 3).toFloat(), (dt + 10).toFloat(), (cx + dw - 8).toFloat(), (dt + 52).toFloat(), paint)
                c.drawRect((cx + 8).toFloat(), (dt + 62).toFloat(), (cx + dw / 2 - 3).toFloat(), (db - 10).toFloat(), paint)
                c.drawRect((cx + dw / 2 + 3).toFloat(), (dt + 62).toFloat(), (cx + dw - 8).toFloat(), (db - 10).toFloat(), paint)
                fillRectHeight(height, sz, cx, dt, cx + dw, db, 0.30f)
                fillRectRough(rough, sz, cx, dt, cx + dw, db, 165)
            } else {
                paint.shader = LinearGradient(cx.toFloat(), dt.toFloat(), (cx + dw).toFloat(), (db - 18).toFloat(), Color.rgb(210, 174, 118), Color.rgb(62, 50, 38), Shader.TileMode.CLAMP)
                c.drawRect(cx.toFloat(), dt.toFloat(), (cx + dw).toFloat(), (db - 18).toFloat(), paint)
                paint.shader = null
                fillRectHeight(height, sz, cx, dt, cx + dw, db - 18, 0.18f)
                fillRectRough(rough, sz, cx, dt, cx + dw, db - 18, 48)
            }
        }

        val normal = heightToNormalBitmap(height, sz, 6.0f)
        val roughBmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888).apply {
            setPixels(rough, 0, sz, 0, 0, sz, sz)
        }
        return PbrMaterialTex(upload(albedo), upload(normal), upload(roughBmp))
    }

    /** Traditional Japanese cedar & warm glowing shoji lattice facade for pagodas and riverside inns. */
    private fun buildJapanFacadeMat(): PbrMaterialTex {
        val sz = 512
        val albedo = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(albedo)
        val height = FloatArray(sz * sz) { 0.80f }
        val rough = IntArray(sz * sz) { Color.rgb(198, 198, 198) }
        val paint = Paint()

        // Warm off-white plaster upper wall
        c.drawColor(Color.rgb(228, 218, 198))
        // Dark cedar horizontal beams & vertical posts
        val darkWood = Color.rgb(72, 44, 30)
        val vermilion = Color.rgb(148, 44, 34)
        for (y in listOf(0, 232, 470)) {
            paint.color = if (y == 232) vermilion else darkWood
            c.drawRect(0f, y.toFloat(), sz.toFloat(), (y + 24).toFloat(), paint)
            fillRectHeight(height, sz, 0, y, sz, y + 24, 0.96f)
        }
        for (x in listOf(0, 164, 336, 492)) {
            paint.color = darkWood
            c.drawRect(x.toFloat(), 0f, (x + 20).toFloat(), sz.toFloat(), paint)
            fillRectHeight(height, sz, x, 0, x + 20, sz, 0.95f)
        }

        // Glowing warm shoji sliding doors & latticed wooden windows
        for (yTop in listOf(52, 276)) {
            val yBot = yTop + 158
            for (xLeft in listOf(30, 196, 368)) {
                val xRight = xLeft + 118
                paint.shader = LinearGradient(
                    xLeft.toFloat(), yTop.toFloat(), xLeft.toFloat(), yBot.toFloat(),
                    Color.rgb(242, 214, 152), Color.rgb(196, 158, 96), Shader.TileMode.CLAMP
                )
                c.drawRect(xLeft.toFloat(), yTop.toFloat(), xRight.toFloat(), yBot.toFloat(), paint)
                paint.shader = null
                fillRectHeight(height, sz, xLeft, yTop, xRight, yBot, 0.34f)
                fillRectRough(rough, sz, xLeft, yTop, xRight, yBot, 128)
                // Crisp kumiko shoji grid
                paint.color = Color.rgb(86, 52, 34)
                var gx = xLeft
                while (gx <= xRight) {
                    c.drawRect(gx.toFloat(), yTop.toFloat(), (gx + 4).toFloat(), yBot.toFloat(), paint)
                    fillRectHeight(height, sz, gx, yTop, gx + 4, yBot, 0.72f)
                    gx += 28
                }
                var gy = yTop
                while (gy <= yBot) {
                    c.drawRect(xLeft.toFloat(), gy.toFloat(), xRight.toFloat(), (gy + 4).toFloat(), paint)
                    fillRectHeight(height, sz, xLeft, gy, xRight, gy + 4, 0.72f)
                    gy += 32
                }
            }
        }
        val normal = heightToNormalBitmap(height, sz, 5.5f)
        val roughBmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888).apply {
            setPixels(rough, 0, sz, 0, 0, sz, sz)
        }
        return PbrMaterialTex(upload(albedo), upload(normal), upload(roughBmp))
    }

    /** Egyptian carved sandstone masonry with recessed shadow portals and relief friezes. */
    private fun buildTempleStoneMat(): PbrMaterialTex {
        val sz = 512
        val albedo = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(albedo)
        val height = FloatArray(sz * sz) { 0.80f }
        val rough = IntArray(sz * sz) { Color.rgb(228, 228, 228) }
        val rng = Random(7211)
        val paint = Paint()

        c.drawColor(Color.rgb(198, 162, 114))
        val rowH = 48
        for (row in 0 until sz / rowH) {
            val y = row * rowH
            val off = if (row % 2 == 0) 0 else 44
            var x = -off
            while (x < sz) {
                val w = 78 + rng.nextInt(32)
                val v = rng.nextInt(24) - 12
                paint.color = Color.rgb(198 + v, 160 + v, 110 + v / 2)
                c.drawRect((x + 2).toFloat(), (y + 2).toFloat(), (x + w - 2).toFloat(), (y + rowH - 2).toFloat(), paint)
                fillRectHeight(height, sz, x + 2, y + 2, x + w - 2, y + rowH - 2, 0.86f + rng.nextFloat() * 0.1f)
                x += w
            }
            // Mortar line recess
            paint.color = Color.argb(120, 96, 72, 42)
            c.drawRect(0f, y.toFloat(), sz.toFloat(), (y + 3).toFloat(), paint)
            fillRectHeight(height, sz, 0, y, sz, y + 3, 0.25f)
        }
        // Subtle carved relief frieze band near top & recessed temple doorway niches below
        paint.color = Color.rgb(138, 106, 68)
        c.drawRect(0f, 52f, sz.toFloat(), 66f, paint)
        c.drawRect(0f, 108f, sz.toFloat(), 118f, paint)
        for (nx in listOf(64, 224, 384)) {
            paint.color = Color.rgb(66, 48, 30)
            c.drawRect(nx.toFloat(), 240f, (nx + 64).toFloat(), 348f, paint)
            fillRectHeight(height, sz, nx, 240, nx + 64, 348, 0.12f)
        }
        val normal = heightToNormalBitmap(height, sz, 5.2f)
        val roughBmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888).apply {
            setPixels(rough, 0, sz, 0, 0, sz, sz)
        }
        return PbrMaterialTex(upload(albedo), upload(normal), upload(roughBmp))
    }
}
