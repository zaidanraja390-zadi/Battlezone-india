package com.example.game.render3d

import com.example.game.model.BattleMapId
import com.example.game.systems.MapManager
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class MeshBuffer(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
    val strideFloats: Int = 6, // x,y,z,nx,ny,nz
)

class ColoredMeshBuffer(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
    val strideFloats: Int = 9, // x,y,z,nx,ny,nz,r,g,b
)

object MeshBuilder {
    fun buildUnitCube(): MeshBuffer {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f,-0.5f, 0.5f,  0f, 0f, 1f,   0.5f,-0.5f, 0.5f,  0f, 0f, 1f,   0.5f, 0.5f, 0.5f,  0f, 0f, 1f,
            -0.5f,-0.5f, 0.5f,  0f, 0f, 1f,   0.5f, 0.5f, 0.5f,  0f, 0f, 1f,  -0.5f, 0.5f, 0.5f,  0f, 0f, 1f,
            // Back (-Z)
             0.5f,-0.5f,-0.5f,  0f, 0f,-1f,  -0.5f,-0.5f,-0.5f,  0f, 0f,-1f,  -0.5f, 0.5f,-0.5f,  0f, 0f,-1f,
             0.5f,-0.5f,-0.5f,  0f, 0f,-1f,  -0.5f, 0.5f,-0.5f,  0f, 0f,-1f,   0.5f, 0.5f,-0.5f,  0f, 0f,-1f,
            // Left (-X)
            -0.5f,-0.5f,-0.5f, -1f, 0f, 0f,  -0.5f,-0.5f, 0.5f, -1f, 0f, 0f,  -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f,-0.5f,-0.5f, -1f, 0f, 0f,  -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,  -0.5f, 0.5f,-0.5f, -1f, 0f, 0f,
            // Right (+X)
             0.5f,-0.5f, 0.5f,  1f, 0f, 0f,   0.5f,-0.5f,-0.5f,  1f, 0f, 0f,   0.5f, 0.5f,-0.5f,  1f, 0f, 0f,
             0.5f,-0.5f, 0.5f,  1f, 0f, 0f,   0.5f, 0.5f,-0.5f,  1f, 0f, 0f,   0.5f, 0.5f, 0.5f,  1f, 0f, 0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f,  0f, 1f, 0f,   0.5f, 0.5f, 0.5f,  0f, 1f, 0f,   0.5f, 0.5f,-0.5f,  0f, 1f, 0f,
            -0.5f, 0.5f, 0.5f,  0f, 1f, 0f,   0.5f, 0.5f,-0.5f,  0f, 1f, 0f,  -0.5f, 0.5f,-0.5f,  0f, 1f, 0f,
            // Bottom (-Y)
            -0.5f,-0.5f,-0.5f,  0f,-1f, 0f,   0.5f,-0.5f,-0.5f,  0f,-1f, 0f,   0.5f,-0.5f, 0.5f,  0f,-1f, 0f,
            -0.5f,-0.5f,-0.5f,  0f,-1f, 0f,   0.5f,-0.5f, 0.5f,  0f,-1f, 0f,  -0.5f,-0.5f, 0.5f,  0f,-1f, 0f,
        )
        return MeshBuffer(toBuffer(v), 36)
    }

    fun buildPyramid(): MeshBuffer {
        val v = floatArrayOf(
            // Front
            -0.5f, 0f, 0.5f,   0f, 0.45f, 0.89f,   0.5f, 0f, 0.5f,   0f, 0.45f, 0.89f,   0f, 1f, 0f,   0f, 0.45f, 0.89f,
            // Right
             0.5f, 0f, 0.5f,   0.89f, 0.45f, 0f,   0.5f, 0f,-0.5f,   0.89f, 0.45f, 0f,   0f, 1f, 0f,   0.89f, 0.45f, 0f,
            // Back
             0.5f, 0f,-0.5f,   0f, 0.45f,-0.89f,  -0.5f, 0f,-0.5f,   0f, 0.45f,-0.89f,   0f, 1f, 0f,   0f, 0.45f,-0.89f,
            // Left
            -0.5f, 0f,-0.5f,  -0.89f, 0.45f, 0f,  -0.5f, 0f, 0.5f,  -0.89f, 0.45f, 0f,   0f, 1f, 0f,  -0.89f, 0.45f, 0f,
        )
        return MeshBuffer(toBuffer(v), 12)
    }

    fun buildCone(segments: Int = 14): MeshBuffer {
        val list = FloatArray(segments * 3 * 6)
        var idx = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val am = (a0 + a1) * 0.5f
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)
            val nxm = cos(am); val nzm = sin(am)
            // v0
            list[idx++] = cos(a0) * 0.5f; list[idx++] = 0f; list[idx++] = sin(a0) * 0.5f
            list[idx++] = nx0; list[idx++] = 0.45f; list[idx++] = nz0
            // v1
            list[idx++] = cos(a1) * 0.5f; list[idx++] = 0f; list[idx++] = sin(a1) * 0.5f
            list[idx++] = nx1; list[idx++] = 0.45f; list[idx++] = nz1
            // apex
            list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = nxm; list[idx++] = 0.65f; list[idx++] = nzm
        }
        return MeshBuffer(toBuffer(list), segments * 3)
    }

    fun buildOpenCylinder(segments: Int = 36): MeshBuffer {
        val list = FloatArray(segments * 6 * 6)
        var idx = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            list[idx++] = x0; list[idx++] = 0f; list[idx++] = z0; list[idx++] = x0; list[idx++] = 0f; list[idx++] = z0
            list[idx++] = x1; list[idx++] = 0f; list[idx++] = z1; list[idx++] = x1; list[idx++] = 0f; list[idx++] = z1
            list[idx++] = x1; list[idx++] = 1f; list[idx++] = z1; list[idx++] = x1; list[idx++] = 0f; list[idx++] = z1
            list[idx++] = x0; list[idx++] = 0f; list[idx++] = z0; list[idx++] = x0; list[idx++] = 0f; list[idx++] = z0
            list[idx++] = x1; list[idx++] = 1f; list[idx++] = z1; list[idx++] = x1; list[idx++] = 0f; list[idx++] = z1
            list[idx++] = x0; list[idx++] = 1f; list[idx++] = z0; list[idx++] = x0; list[idx++] = 0f; list[idx++] = z0
        }
        return MeshBuffer(toBuffer(list), segments * 6)
    }

    fun buildDisc(segments: Int = 28): MeshBuffer {
        val list = FloatArray(segments * 3 * 6)
        var idx = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            list[idx++] = 0f; list[idx++] = 0f; list[idx++] = 0f; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = cos(a0); list[idx++] = 0f; list[idx++] = sin(a0); list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = cos(a1); list[idx++] = 0f; list[idx++] = sin(a1); list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
        }
        return MeshBuffer(toBuffer(list), segments * 3)
    }

    /** Flat hollow ring mesh on XZ plane for glowing holographic lobby pedestals. */
    fun buildRing(innerR: Float, outerR: Float, segments: Int = 40): MeshBuffer {
        val list = FloatArray(segments * 6 * 6)
        var idx = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // tri 1
            list[idx++] = c0 * innerR; list[idx++] = 0f; list[idx++] = s0 * innerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = c0 * outerR; list[idx++] = 0f; list[idx++] = s0 * outerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = c1 * outerR; list[idx++] = 0f; list[idx++] = s1 * outerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            // tri 2
            list[idx++] = c0 * innerR; list[idx++] = 0f; list[idx++] = s0 * innerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = c1 * outerR; list[idx++] = 0f; list[idx++] = s1 * outerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
            list[idx++] = c1 * innerR; list[idx++] = 0f; list[idx++] = s1 * innerR; list[idx++] = 0f; list[idx++] = 1f; list[idx++] = 0f
        }
        return MeshBuffer(toBuffer(list), segments * 6)
    }

    /** Tapered spotlight cone shaft for atmospheric volumetric beams. */
    fun buildBeamCone(topR: Float = 0.14f, bottomR: Float = 1.0f, segments: Int = 20): MeshBuffer {
        val list = FloatArray(segments * 6 * 6)
        var idx = 0
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            list[idx++] = c0 * bottomR; list[idx++] = 0f; list[idx++] = s0 * bottomR; list[idx++] = c0; list[idx++] = 0.3f; list[idx++] = s0
            list[idx++] = c1 * bottomR; list[idx++] = 0f; list[idx++] = s1 * bottomR; list[idx++] = c1; list[idx++] = 0.3f; list[idx++] = s1
            list[idx++] = c1 * topR; list[idx++] = 1f; list[idx++] = s1 * topR; list[idx++] = c1; list[idx++] = 0.3f; list[idx++] = s1
            list[idx++] = c0 * bottomR; list[idx++] = 0f; list[idx++] = s0 * bottomR; list[idx++] = c0; list[idx++] = 0.3f; list[idx++] = s0
            list[idx++] = c1 * topR; list[idx++] = 1f; list[idx++] = s1 * topR; list[idx++] = c1; list[idx++] = 0.3f; list[idx++] = s1
            list[idx++] = c0 * topR; list[idx++] = 1f; list[idx++] = s0 * topR; list[idx++] = c0; list[idx++] = 0.3f; list[idx++] = s0
        }
        return MeshBuffer(toBuffer(list), segments * 6)
    }

    /** Full sky sphere (rendered inside-out around camera with depth write disabled). */
    fun buildSkySphere(latSegs: Int = 14, lonSegs: Int = 24): MeshBuffer {
        val list = FloatArray(latSegs * lonSegs * 6 * 3)
        var idx = 0
        fun spherePoint(latIdx: Int, lonIdx: Int): FloatArray {
            val phi = (latIdx.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val theta = (lonIdx.toFloat() / lonSegs) * 2f * PI.toFloat()
            val cp = cos(phi)
            return floatArrayOf(cp * cos(theta), sin(phi), cp * sin(theta))
        }
        for (la in 0 until latSegs) {
            for (lo in 0 until lonSegs) {
                val p00 = spherePoint(la, lo)
                val p10 = spherePoint(la + 1, lo)
                val p01 = spherePoint(la, lo + 1)
                val p11 = spherePoint(la + 1, lo + 1)
                list[idx++] = p00[0]; list[idx++] = p00[1]; list[idx++] = p00[2]
                list[idx++] = p11[0]; list[idx++] = p11[1]; list[idx++] = p11[2]
                list[idx++] = p10[0]; list[idx++] = p10[1]; list[idx++] = p10[2]
                list[idx++] = p00[0]; list[idx++] = p00[1]; list[idx++] = p00[2]
                list[idx++] = p01[0]; list[idx++] = p01[1]; list[idx++] = p01[2]
                list[idx++] = p11[0]; list[idx++] = p11[1]; list[idx++] = p11[2]
            }
        }
        return MeshBuffer(toBuffer(list), latSegs * lonSegs * 6, strideFloats = 3)
    }

    fun buildTerrainMesh(mapManager: MapManager, gridRes: Int = 46): ColoredMeshBuffer {
        val map = mapManager.activeMap
        val size = map.terrainSize
        val half = size * 0.5f
        val step = size / gridRes
        val floats = FloatArray(gridRes * gridRes * 6 * 9)
        var idx = 0

        fun normalAt(x: Float, z: Float): FloatArray {
            val eps = step * 0.5f
            val hL = mapManager.terrainHeight(x - eps, z)
            val hR = mapManager.terrainHeight(x + eps, z)
            val hD = mapManager.terrainHeight(x, z - eps)
            val hU = mapManager.terrainHeight(x, z + eps)
            val nx = hL - hR
            val ny = 2f * eps
            val nz = hD - hU
            val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            return floatArrayOf(nx / len, ny / len, nz / len)
        }

        fun colorAt(x: Float, z: Float, h: Float, n: FloatArray): FloatArray {
            val dist = hypot(x, z)
            // Subtle winding roads along cardinal axes
            val onRoad = (abs(z - sin(x * 0.04f) * 8f) < 2.2f && dist < 76f) ||
                (abs(x - cos(z * 0.03f) * 9f) < 2.0f && dist < 64f && abs(x) > 10f)
            if (onRoad && h > mapManager.waterLevelY + 0.1f) {
                val edge = (sin(x * 0.6f) * cos(z * 0.6f)) * 0.025f
                return when (map) {
                    BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.46f + edge, 0.39f + edge, 0.30f + edge)
                    BattleMapId.THAR_OUTPOST -> floatArrayOf(0.40f + edge, 0.34f + edge, 0.28f + edge)
                    BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.32f + edge, 0.36f + edge, 0.42f + edge)
                }
            }
            if (h < mapManager.waterLevelY - 0.15f && map != BattleMapId.HIMALAYAN_NIGHT) {
                return floatArrayOf(0.34f, 0.31f, 0.24f) // riverbed sand
            }
            // Expose rocky cliffs where slope is steep
            val slope = 1f - n[1]
            if (slope > 0.24f && map != BattleMapId.THAR_OUTPOST) {
                return map.mountainRgb
            }
            if (dist > 82f || h > 5.5f) {
                // Snow cap on highest peaks of Himalayan Ridge
                if (map == BattleMapId.HIMALAYAN_NIGHT && h > 8.5f) {
                    return floatArrayOf(0.84f, 0.90f, 0.96f)
                }
                return map.mountainRgb
            }
            val blend = ((h + 1.5f) / 6.0f).coerceIn(0f, 1f)
            val shade = ((sin(x * 0.18f) * cos(z * 0.18f)) * 0.045f) + (cos(x * 0.07f + z * 0.09f) * 0.025f)
            return floatArrayOf(
                (map.groundRgb[0] * (1f - blend) + map.hillRgb[0] * blend + shade).coerceIn(0f, 1f),
                (map.groundRgb[1] * (1f - blend) + map.hillRgb[1] * blend + shade).coerceIn(0f, 1f),
                (map.groundRgb[2] * (1f - blend) + map.hillRgb[2] * blend + shade).coerceIn(0f, 1f),
            )
        }

        fun push(x: Float, y: Float, z: Float, n: FloatArray, c: FloatArray) {
            floats[idx++] = x; floats[idx++] = y; floats[idx++] = z
            floats[idx++] = n[0]; floats[idx++] = n[1]; floats[idx++] = n[2]
            floats[idx++] = c[0]; floats[idx++] = c[1]; floats[idx++] = c[2]
        }

        for (gz in 0 until gridRes) {
            for (gx in 0 until gridRes) {
                val x0 = -half + gx * step
                val z0 = -half + gz * step
                val x1 = x0 + step
                val z1 = z0 + step

                val y00 = mapManager.terrainHeight(x0, z0)
                val y10 = mapManager.terrainHeight(x1, z0)
                val y01 = mapManager.terrainHeight(x0, z1)
                val y11 = mapManager.terrainHeight(x1, z1)

                val n00 = normalAt(x0, z0); val c00 = colorAt(x0, z0, y00, n00)
                val n10 = normalAt(x1, z0); val c10 = colorAt(x1, z0, y10, n10)
                val n01 = normalAt(x0, z1); val c01 = colorAt(x0, z1, y01, n01)
                val n11 = normalAt(x1, z1); val c11 = colorAt(x1, z1, y11, n11)

                push(x0, y00, z0, n00, c00)
                push(x0, y01, z1, n01, c01)
                push(x1, y11, z1, n11, c11)
                push(x0, y00, z0, n00, c00)
                push(x1, y11, z1, n11, c11)
                push(x1, y10, z0, n10, c10)
            }
        }
        return ColoredMeshBuffer(toBuffer(floats), gridRes * gridRes * 6)
    }

    private fun toBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}
