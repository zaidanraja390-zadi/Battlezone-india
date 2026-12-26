package com.example.game.render3d

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Ready-to-use external 3D asset loader (Wavefront .obj) supporting `assets/models/<name>.obj`.
 * If an external sculpted character/weapon model is dropped into `app/src/main/assets/models/`,
 * it loads automatically with full vertex positions, smooth normals, and UVs.
 * Otherwise the renderer uses the built-in high-resolution sculpted procedural human/weapon meshes.
 */
object ObjMeshLoader {
    fun loadFromAssets(context: Context, assetPath: String): MeshBuffer? {
        return try {
            context.assets.open(assetPath).use { stream ->
                val reader = BufferedReader(InputStreamReader(stream))
                val positions = mutableListOf<FloatArray>()
                val normals = mutableListOf<FloatArray>()
                val uvs = mutableListOf<FloatArray>()
                val out = mutableListOf<Float>()

                reader.forEachLine { raw ->
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                    val parts = line.split(Regex("\\s+"))
                    when (parts[0]) {
                        "v" -> if (parts.size >= 4) {
                            positions.add(floatArrayOf(parts[1].toFloat(), parts[2].toFloat(), parts[3].toFloat()))
                        }
                        "vn" -> if (parts.size >= 4) {
                            normals.add(floatArrayOf(parts[1].toFloat(), parts[2].toFloat(), parts[3].toFloat()))
                        }
                        "vt" -> if (parts.size >= 3) {
                            uvs.add(floatArrayOf(parts[1].toFloat(), 1f - parts[2].toFloat()))
                        }
                        "f" -> if (parts.size >= 4) {
                            val faceVerts = parts.drop(1).map { token ->
                                val idx = token.split("/")
                                val vi = parseIndex(idx[0], positions.size)
                                val ti = if (idx.size > 1 && idx[1].isNotEmpty()) parseIndex(idx[1], uvs.size) else -1
                                val ni = if (idx.size > 2 && idx[2].isNotEmpty()) parseIndex(idx[2], normals.size) else -1
                                Triple(vi, ti, ni)
                            }
                            for (i in 1 until faceVerts.size - 1) {
                                val a = faceVerts[0]
                                val b = faceVerts[i]
                                val c = faceVerts[i + 1]
                                val pa = positions.getOrNull(a.first) ?: continue
                                val pb = positions.getOrNull(b.first) ?: continue
                                val pc = positions.getOrNull(c.first) ?: continue
                                val fn = computeFaceNormal(pa, pb, pc)
                                for (fv in listOf(a, b, c)) {
                                    val p = positions[fv.first]
                                    val n = if (fv.third in normals.indices) normals[fv.third] else fn
                                    val t = if (fv.second in uvs.indices) uvs[fv.second] else floatArrayOf(0f, 0f)
                                    out.add(p[0]); out.add(p[1]); out.add(p[2])
                                    out.add(n[0]); out.add(n[1]); out.add(n[2])
                                    out.add(t[0]); out.add(t[1])
                                }
                            }
                        }
                    }
                }
                if (out.isEmpty()) return null
                val floats = out.toFloatArray()
                val buf = ByteBuffer.allocateDirect(floats.size * 4)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer()
                    .apply { put(floats); position(0) }
                MeshBuffer(buf, floats.size / 8, strideFloats = 8)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIndex(raw: String, size: Int): Int {
        val v = raw.toIntOrNull() ?: return -1
        return if (v < 0) size + v else v - 1
    }

    private fun computeFaceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        return floatArrayOf(nx / len, ny / len, nz / len)
    }
}
