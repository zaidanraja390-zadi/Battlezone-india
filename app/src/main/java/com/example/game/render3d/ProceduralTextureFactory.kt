package com.example.game.render3d

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates seamless, mipmapped procedural material textures directly into OpenGL ES.
 * Replaces flat untextured colors with realistic micro-surface detail (fabric weave,
 * brushed gunmetal, carbon fiber, bark, foliage, asphalt, concrete, brick, terrain, water).
 */
class ProceduralTextureLibrary {
    var noneTex: Int = 0; private set
    var fabricTex: Int = 0; private set
    var carbonTex: Int = 0; private set
    var metalTex: Int = 0; private set
    var skinTex: Int = 0; private set
    var asphaltTex: Int = 0; private set
    var concreteTex: Int = 0; private set
    var brickTex: Int = 0; private set
    var corrugatedTex: Int = 0; private set
    var woodTex: Int = 0; private set
    var barkTex: Int = 0; private set
    var foliageTex: Int = 0; private set
    var rockTex: Int = 0; private set
    var sandTex: Int = 0; private set
    var grassTex: Int = 0; private set
    var waterNormalHintTex: Int = 0; private set

    private val allIds = mutableListOf<Int>()

    fun init(highRes: Boolean) {
        release()
        val s = if (highRes) 128 else 64
        noneTex = upload(buildSolidWhite(4))
        fabricTex = upload(buildFabricWeave(s))
        carbonTex = upload(buildCarbonFiber(s))
        metalTex = upload(buildBrushedMetal(s))
        skinTex = upload(buildSkinMicro(s))
        asphaltTex = upload(buildAsphalt(s))
        concreteTex = upload(buildConcrete(s))
        brickTex = upload(buildBrickWall(s))
        corrugatedTex = upload(buildCorrugatedMetal(s))
        woodTex = upload(buildWoodPlanks(s))
        barkTex = upload(buildTreeBark(s))
        foliageTex = upload(buildFoliage(s))
        rockTex = upload(buildRock(s))
        sandTex = upload(buildSandDunes(s))
        grassTex = upload(buildGrassGround(s))
        waterNormalHintTex = upload(buildWaterRipples(s))
    }

    fun release() {
        if (allIds.isNotEmpty()) {
            val arr = allIds.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
            allIds.clear()
        }
    }

    private fun upload(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        allIds.add(id)
        return id
    }

    private fun hash(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun valueNoise(x: Float, y: Float, period: Int, seed: Int): Float {
        val xi = kotlin.math.floor(x).toInt()
        val yi = kotlin.math.floor(y).toInt()
        val fx = x - xi
        val fy = y - yi
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val x0 = ((xi % period) + period) % period
        val x1 = (x0 + 1) % period
        val y0 = ((yi % period) + period) % period
        val y1 = (y0 + 1) % period
        val a = hash(x0, y0, seed)
        val b = hash(x1, y0, seed)
        val c = hash(x0, y1, seed)
        val d = hash(x1, y1, seed)
        val top = a + (b - a) * ux
        val bot = c + (d - c) * ux
        return top + (bot - top) * uy
    }

    private fun fbm(u: Float, v: Float, baseFreq: Int, octaves: Int, seed: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var norm = 0f
        var freq = baseFreq
        for (o in 0 until octaves) {
            sum += valueNoise(u * freq, v * freq, freq, seed + o * 31) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2
        }
        return (sum / norm).coerceIn(0f, 1f)
    }

    private fun pack(r: Float, g: Float, b: Float, a: Float = 1f): Int {
        val ri = (r.coerceIn(0f, 1f) * 255f).toInt()
        val gi = (g.coerceIn(0f, 1f) * 255f).toInt()
        val bi = (b.coerceIn(0f, 1f) * 255f).toInt()
        val ai = (a.coerceIn(0f, 1f) * 255f).toInt()
        return (ai shl 24) or (ri shl 16) or (gi shl 8) or bi
    }

    private fun buildBitmap(size: Int, pixel: (u: Float, v: Float, x: Int, y: Int) -> Int): Bitmap {
        val pixels = IntArray(size * size)
        val inv = 1f / size
        var i = 0
        for (y in 0 until size) {
            val v = y * inv
            for (x in 0 until size) {
                pixels[i++] = pixel(x * inv, v, x, y)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun buildSolidWhite(size: Int): Bitmap =
        buildBitmap(size) { _, _, _, _ -> pack(1f, 1f, 1f) }

    /** Cordura ripstop ballistic fabric weave with subtle seam grain. */
    private fun buildFabricWeave(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val warp = ((x and 3) < 2)
            val weft = ((y and 3) < 2)
            val rip = if ((x and 15) == 0 || (y and 15) == 0) -0.10f else 0f
            val weave = when {
                warp && !weft -> 0.06f
                !warp && weft -> -0.05f
                else -> 0.01f
            }
            val n = (fbm(u, v, 8, 3, 11) - 0.5f) * 0.14f
            val lum = 0.90f + weave + rip + n
            pack(lum, lum * 0.99f, lum * 0.97f)
        }

    /** Diagonal woven carbon fiber sheen for helmets, plate carriers, rifle parts. */
    private fun buildCarbonFiber(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val cell = ((x + y) / 4) and 1
            val fiber = if (cell == 0) sin(x * 1.1f) * 0.07f else cos(y * 1.1f) * 0.07f
            val base = if (cell == 0) 0.84f else 0.98f
            val n = (hash(x, y, 23) - 0.5f) * 0.05f
            val lum = base + fiber + n
            pack(lum * 0.97f, lum * 0.98f, lum)
        }

    /** Anisotropic brushed gunmetal steel texture for weapons & rails. */
    private fun buildBrushedMetal(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, _ ->
            val streak = valueNoise(u * 4f, v * 48f, 48, 37)
            val micro = (fbm(u, v, 16, 2, 41) - 0.5f) * 0.10f
            val wear = smooth(0.75f, 0.98f, fbm(u, v, 6, 3, 53)) * 0.12f
            val lum = 0.86f + (streak - 0.5f) * 0.16f + micro + wear
            pack(lum * 0.98f, lum * 0.99f, lum)
        }

    /** Subtle realistic skin micro-tone variation (pores + warm subsurface variation). */
    private fun buildSkinMicro(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val macro = (fbm(u, v, 4, 3, 61) - 0.5f) * 0.07f
            val pores = (hash(x, y, 67) - 0.5f) * 0.035f
            val r = 0.98f + macro + pores
            val g = 0.95f + macro * 0.85f + pores
            val b = 0.93f + macro * 0.72f + pores
            pack(r, g, b)
        }

    /** Weathered tarmac asphalt with aggregate grit. */
    private fun buildAsphalt(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val coarse = fbm(u, v, 6, 4, 71)
            val grit = (hash(x, y, 73) - 0.5f) * 0.18f
            val crack = if (abs(fbm(u, v, 4, 3, 79) - 0.5f) < 0.012f) -0.18f else 0f
            val lum = 0.76f + (coarse - 0.5f) * 0.24f + grit + crack
            pack(lum * 0.98f, lum * 0.98f, lum)
        }

    /** Stained poured concrete with subtle formwork panel lines. */
    private fun buildConcrete(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val stain = (fbm(u, v, 6, 4, 83) - 0.5f) * 0.26f
            val grit = (hash(x, y, 89) - 0.5f) * 0.08f
            val seam = if (x == 0 || y == 0 || y == size / 2) -0.16f else 0f
            val lum = 0.88f + stain + grit + seam
            pack(lum, lum * 0.99f, lum * 0.96f)
        }

    /** Running-bond masonry brick/plaster texture for houses & village walls. */
    private fun buildBrickWall(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, _ ->
            val rows = 8f
            val cols = 4f
            val rowIdx = (v * rows).toInt()
            val rowF = (v * rows) - rowIdx
            val uOff = u + if ((rowIdx and 1) == 1) 0.5f / cols else 0f
            val colF = (uOff * cols) - kotlin.math.floor(uOff * cols)
            val mortar = rowF < 0.09f || colF < 0.055f
            val n = (fbm(u, v, 10, 3, 97) - 0.5f) * 0.22f
            if (mortar) {
                val m = 0.62f + n * 0.5f
                pack(m, m * 0.98f, m * 0.94f)
            } else {
                val bVar = (hash((uOff * cols).toInt(), rowIdx, 101) - 0.5f) * 0.14f
                val lum = 0.92f + n + bVar
                pack(lum, lum * 0.96f, lum * 0.91f)
            }
        }

    /** Corrugated steel sheet ridges for hangars, warehouses & shipping containers. */
    private fun buildCorrugatedMetal(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, _ ->
            val rib = sin(u * 2f * Math.PI.toFloat() * 14f)
            val shade = 0.86f + rib * 0.15f
            val grime = (fbm(u, v, 8, 3, 107) - 0.5f) * 0.18f
            val rust = if (v < 0.18f) (0.18f - v) * 0.7f * fbm(u, v, 12, 2, 109) else 0f
            pack(shade + grime + rust * 0.25f, shade + grime - rust * 0.2f, shade + grime - rust * 0.35f)
        }

    /** Natural weathered wood planks for doors, crates, docks. */
    private fun buildWoodPlanks(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, y ->
            val grain = sin((u * 38f + fbm(u, v, 4, 3, 113) * 6f)) * 0.09f
            val plankGap = if ((y % (size / 4)) < 2) -0.26f else 0f
            val lum = 0.84f + grain + plankGap + (fbm(u, v, 8, 2, 127) - 0.5f) * 0.14f
            pack(lum * 1.03f, lum * 0.96f, lum * 0.85f)
        }

    /** Deep fissured vertical tree bark. */
    private fun buildTreeBark(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, _ ->
            val ridge = fbm(u * 2.5f, v * 0.6f, 8, 4, 131)
            val groove = smooth(0.28f, 0.72f, ridge)
            val lum = 0.62f + groove * 0.48f
            pack(lum * 1.04f, lum * 0.94f, lum * 0.82f)
        }

    /** High-frequency organic leaf / pine needle cluster variation. */
    private fun buildFoliage(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val clump = fbm(u, v, 10, 4, 137)
            val dapple = (hash(x, y, 139) - 0.5f) * 0.16f
            val lum = 0.70f + clump * 0.42f + dapple
            pack(lum * 0.94f, lum * 1.04f, lum * 0.88f)
        }

    /** Stratified natural granite/cliff rock. */
    private fun buildRock(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val strata = sin(v * 2f * Math.PI.toFloat() * 5f + fbm(u, v, 4, 3, 149) * 3.8f) * 0.10f
            val coarse = (fbm(u, v, 8, 4, 151) - 0.5f) * 0.30f
            val grit = (hash(x, y, 157) - 0.5f) * 0.08f
            val lum = 0.84f + strata + coarse + grit
            pack(lum * 1.01f, lum * 0.99f, lum * 0.96f)
        }

    /** Wind-rippled desert sand texture. */
    private fun buildSandDunes(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val ripple = sin(v * 2f * Math.PI.toFloat() * 9f + fbm(u, v, 4, 2, 163) * 2.4f) * 0.07f
            val grain = (hash(x, y, 167) - 0.5f) * 0.08f
            val lum = 0.92f + ripple + grain
            pack(lum * 1.02f, lum * 0.98f, lum * 0.90f)
        }

    /** Ground grass/soil organic detail map multiplied over terrain vertex color. */
    private fun buildGrassGround(size: Int): Bitmap =
        buildBitmap(size) { u, v, x, y ->
            val patch = fbm(u, v, 8, 4, 173)
            val blade = (hash(x, y, 179) - 0.5f) * 0.18f
            val lum = 0.78f + (patch - 0.5f) * 0.36f + blade
            pack(lum * 0.98f, lum * 1.03f, lum * 0.93f)
        }

    /** Subtle caustic/ripple shimmer for water surfaces. */
    private fun buildWaterRipples(size: Int): Bitmap =
        buildBitmap(size) { u, v, _, _ ->
            val w1 = fbm(u, v, 6, 3, 181)
            val w2 = fbm(u + 0.37f, v + 0.53f, 10, 3, 191)
            val peak = smooth(0.42f, 0.86f, (w1 + w2) * 0.5f)
            val lum = 0.80f + peak * 0.32f
            pack(lum * 0.92f, lum * 0.99f, lum * 1.05f)
        }

    private fun smooth(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    companion object {
        fun dist(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)
    }
}
