package com.example.game.render3d

import com.example.game.systems.DeccanIslandBuilder
import com.example.game.systems.MapManager
import com.example.game.model.BattleMapId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Standard mesh buffer: x,y,z, nx,ny,nz, u,v (8 floats = 32 bytes per vertex). */
class MeshBuffer(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
    val strideFloats: Int = 8,
)

/** Terrain mesh buffer: x,y,z, nx,ny,nz, r,g,b, u,v (11 floats = 44 bytes per vertex). */
class ColoredMeshBuffer(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
    val strideFloats: Int = 11,
)

object MeshBuilder {

    private const val TWO_PI = (PI * 2.0).toFloat()

    // -------------------------------------------------------------------------
    // Core Helpers
    // -------------------------------------------------------------------------
    private fun pushVert(
        out: MutableList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
    ) {
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        out.add(x); out.add(y); out.add(z)
        out.add(nx / len); out.add(ny / len); out.add(nz / len)
        out.add(u); out.add(v)
    }

    private fun pushTri(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        pushVert(out, ax, ay, az, nx, ny, nz, au, av)
        pushVert(out, bx, by, bz, nx, ny, nz, bu, bv)
        pushVert(out, cx, cy, cz, nx, ny, nz, cu, cv)
    }

    private fun buildLatheRings(
        rings: List<FloatArray>, // each: [y, rx, rz, offsetZ, v]
        radialSegs: Int,
        capBottom: Boolean = true,
        capTop: Boolean = true,
        deform: ((angle: Float, ringIdx: Int, y: Float, x: Float, z: Float) -> FloatArray)? = null,
    ): MeshBuffer {
        val ringCount = rings.size
        val verts = Array(ringCount) { Array(radialSegs + 1) { FloatArray(5) } }
        val normals = Array(ringCount) { Array(radialSegs + 1) { FloatArray(3) } }

        for (r in 0 until ringCount) {
            val rg = rings[r]
            val y = rg[0]; val rx = rg[1]; val rz = rg[2]; val oz = rg[3]; val v = rg[4]
            for (s in 0..radialSegs) {
                val u = s.toFloat() / radialSegs
                val a = u * TWO_PI
                var px = cos(a) * rx
                var py = y
                var pz = sin(a) * rz + oz
                if (deform != null) {
                    val d = deform(a, r, py, px, pz)
                    px = d[0]; py = d[1]; pz = d[2]
                }
                verts[r][s][0] = px
                verts[r][s][1] = py
                verts[r][s][2] = pz
                verts[r][s][3] = u
                verts[r][s][4] = v
            }
        }

        // Smooth averaged vertex normals across rings & segments
        for (r in 0 until ringCount) {
            val rPrev = (r - 1).coerceAtLeast(0)
            val rNext = (r + 1).coerceAtMost(ringCount - 1)
            for (s in 0..radialSegs) {
                val sPrev = if (s == 0) radialSegs - 1 else s - 1
                val sNext = if (s == radialSegs) 1 else s + 1
                val pU = verts[rNext][s]; val pD = verts[rPrev][s]
                val pR = verts[r][sNext]; val pL = verts[r][sPrev]
                val tx = pR[0] - pL[0]; val ty = pR[1] - pL[1]; val tz = pR[2] - pL[2]
                val bx = pU[0] - pD[0]; val by = pU[1] - pD[1]; val bz = pU[2] - pD[2]
                var nx = ty * bz - tz * by
                var ny = tz * bx - tx * bz
                var nz = tx * by - ty * bx
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                if (len < 0.0001f) {
                    nx = verts[r][s][0]; ny = if (r == 0) -1f else if (r == ringCount - 1) 1f else 0f; nz = verts[r][s][2]
                    val l2 = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
                    nx /= l2; ny /= l2; nz /= l2
                } else {
                    nx /= len; ny /= len; nz /= len
                }
                normals[r][s][0] = nx; normals[r][s][1] = ny; normals[r][s][2] = nz
            }
        }

        val out = mutableListOf<Float>()
        for (r in 0 until ringCount - 1) {
            for (s in 0 until radialSegs) {
                val a = verts[r][s]; val na = normals[r][s]
                val b = verts[r][s + 1]; val nb = normals[r][s + 1]
                val c = verts[r + 1][s + 1]; val nc = normals[r + 1][s + 1]
                val d = verts[r + 1][s]; val nd = normals[r + 1][s]
                // Ensure outward-facing winding (flip if needed relative to ring center)
                pushVert(out, a[0], a[1], a[2], -na[0], -na[1], -na[2], a[3], a[4])
                pushVert(out, c[0], c[1], c[2], -nc[0], -nc[1], -nc[2], c[3], c[4])
                pushVert(out, b[0], b[1], b[2], -nb[0], -nb[1], -nb[2], b[3], b[4])

                pushVert(out, a[0], a[1], a[2], -na[0], -na[1], -na[2], a[3], a[4])
                pushVert(out, d[0], d[1], d[2], -nd[0], -nd[1], -nd[2], d[3], d[4])
                pushVert(out, c[0], c[1], c[2], -nc[0], -nc[1], -nc[2], c[3], c[4])
            }
        }
        // Re-check winding: tangent T goes +theta = (-sin, 0, cos), B goes +y = (0,1,0) -> T x B = (cos, 0, sin) outward.
        // So normals computed above actually point OUTWARD; let's correct sign directly!
        var i = 0
        while (i < out.size) {
            out[i + 3] = -out[i + 3]
            out[i + 4] = -out[i + 4]
            out[i + 5] = -out[i + 5]
            i += 8
        }

        if (capBottom) {
            val rg = rings.first()
            val cy = rg[0]; val cz = rg[3]
            for (s in 0 until radialSegs) {
                val a = verts[0][s]; val b = verts[0][s + 1]
                pushVert(out, 0f, cy, cz, 0f, -1f, 0f, 0.5f, 0.5f)
                pushVert(out, a[0], a[1], a[2], 0f, -1f, 0f, 0.5f + cos(a[3] * TWO_PI) * 0.45f, 0.5f + sin(a[3] * TWO_PI) * 0.45f)
                pushVert(out, b[0], b[1], b[2], 0f, -1f, 0f, 0.5f + cos(b[3] * TWO_PI) * 0.45f, 0.5f + sin(b[3] * TWO_PI) * 0.45f)
            }
        }
        if (capTop) {
            val rg = rings.last()
            val cy = rg[0]; val cz = rg[3]
            val rLast = ringCount - 1
            for (s in 0 until radialSegs) {
                val a = verts[rLast][s]; val b = verts[rLast][s + 1]
                pushVert(out, 0f, cy, cz, 0f, 1f, 0f, 0.5f, 0.5f)
                pushVert(out, b[0], b[1], b[2], 0f, 1f, 0f, 0.5f + cos(b[3] * TWO_PI) * 0.45f, 0.5f + sin(b[3] * TWO_PI) * 0.45f)
                pushVert(out, a[0], a[1], a[2], 0f, 1f, 0f, 0.5f + cos(a[3] * TWO_PI) * 0.45f, 0.5f + sin(a[3] * TWO_PI) * 0.45f)
            }
        }

        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    // -------------------------------------------------------------------------
    // Standard Architectural Primitives (with UVs)
    // -------------------------------------------------------------------------
    fun buildUnitCube(): MeshBuffer {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f,-0.5f, 0.5f,  0f, 0f, 1f, 0f,1f,   0.5f,-0.5f, 0.5f,  0f, 0f, 1f, 1f,1f,   0.5f, 0.5f, 0.5f,  0f, 0f, 1f, 1f,0f,
            -0.5f,-0.5f, 0.5f,  0f, 0f, 1f, 0f,1f,   0.5f, 0.5f, 0.5f,  0f, 0f, 1f, 1f,0f,  -0.5f, 0.5f, 0.5f,  0f, 0f, 1f, 0f,0f,
            // Back (-Z)
             0.5f,-0.5f,-0.5f,  0f, 0f,-1f, 0f,1f,  -0.5f,-0.5f,-0.5f,  0f, 0f,-1f, 1f,1f,  -0.5f, 0.5f,-0.5f,  0f, 0f,-1f, 1f,0f,
             0.5f,-0.5f,-0.5f,  0f, 0f,-1f, 0f,1f,  -0.5f, 0.5f,-0.5f,  0f, 0f,-1f, 1f,0f,   0.5f, 0.5f,-0.5f,  0f, 0f,-1f, 0f,0f,
            // Left (-X)
            -0.5f,-0.5f,-0.5f, -1f, 0f, 0f, 0f,1f,  -0.5f,-0.5f, 0.5f, -1f, 0f, 0f, 1f,1f,  -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f,0f,
            -0.5f,-0.5f,-0.5f, -1f, 0f, 0f, 0f,1f,  -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f,0f,  -0.5f, 0.5f,-0.5f, -1f, 0f, 0f, 0f,0f,
            // Right (+X)
             0.5f,-0.5f, 0.5f,  1f, 0f, 0f, 0f,1f,   0.5f,-0.5f,-0.5f,  1f, 0f, 0f, 1f,1f,   0.5f, 0.5f,-0.5f,  1f, 0f, 0f, 1f,0f,
             0.5f,-0.5f, 0.5f,  1f, 0f, 0f, 0f,1f,   0.5f, 0.5f,-0.5f,  1f, 0f, 0f, 1f,0f,   0.5f, 0.5f, 0.5f,  1f, 0f, 0f, 0f,0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f,  0f, 1f, 0f, 0f,1f,   0.5f, 0.5f, 0.5f,  0f, 1f, 0f, 1f,1f,   0.5f, 0.5f,-0.5f,  0f, 1f, 0f, 1f,0f,
            -0.5f, 0.5f, 0.5f,  0f, 1f, 0f, 0f,1f,   0.5f, 0.5f,-0.5f,  0f, 1f, 0f, 1f,0f,  -0.5f, 0.5f,-0.5f,  0f, 1f, 0f, 0f,0f,
            // Bottom (-Y)
            -0.5f,-0.5f,-0.5f,  0f,-1f, 0f, 0f,1f,   0.5f,-0.5f,-0.5f,  0f,-1f, 0f, 1f,1f,   0.5f,-0.5f, 0.5f,  0f,-1f, 0f, 1f,0f,
            -0.5f,-0.5f,-0.5f,  0f,-1f, 0f, 0f,1f,   0.5f,-0.5f, 0.5f,  0f,-1f, 0f, 1f,0f,  -0.5f,-0.5f, 0.5f,  0f,-1f, 0f, 0f,0f,
        )
        return MeshBuffer(toBuffer(v), 36, strideFloats = 8)
    }

    /** Smoothly beveled rounded box using superellipsoid projection (great for gear, receivers, helmets, crates). */
    fun buildRoundedBox(power: Float = 0.34f, latSegs: Int = 10, lonSegs: Int = 14): MeshBuffer {
        fun spow(v: Float, p: Float): Float = if (v < 0f) -abs(v).pow(p) else v.pow(p)
        val out = mutableListOf<Float>()
        fun point(la: Int, lo: Int): FloatArray {
            val phi = (la.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val th = (lo.toFloat() / lonSegs) * TWO_PI
            val cp = cos(phi)
            val x = spow(cp, power) * spow(cos(th), power) * 0.5f
            val y = spow(sin(phi), power) * 0.5f
            val z = spow(cp, power) * spow(sin(th), power) * 0.5f
            val nx = cp * cos(th)
            val ny = sin(phi)
            val nz = cp * sin(th)
            return floatArrayOf(x, y, z, nx, ny, nz, lo.toFloat() / lonSegs, 1f - la.toFloat() / latSegs)
        }
        for (la in 0 until latSegs) {
            for (lo in 0 until lonSegs) {
                val p00 = point(la, lo); val p10 = point(la + 1, lo)
                val p01 = point(la, lo + 1); val p11 = point(la + 1, lo + 1)
                pushVert(out, p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], p00[6], p00[7])
                pushVert(out, p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], p10[6], p10[7])
                pushVert(out, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], p11[6], p11[7])
                pushVert(out, p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], p00[6], p00[7])
                pushVert(out, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], p11[6], p11[7])
                pushVert(out, p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], p01[6], p01[7])
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Smooth UV sphere (radius 0.5). */
    fun buildSphere(latSegs: Int = 12, lonSegs: Int = 18): MeshBuffer {
        val out = mutableListOf<Float>()
        fun pt(la: Int, lo: Int): FloatArray {
            val phi = (la.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val th = (lo.toFloat() / lonSegs) * TWO_PI
            val cp = cos(phi)
            val nx = cp * cos(th); val ny = sin(phi); val nz = cp * sin(th)
            return floatArrayOf(nx * 0.5f, ny * 0.5f, nz * 0.5f, nx, ny, nz, lo.toFloat() / lonSegs, 1f - la.toFloat() / latSegs)
        }
        for (la in 0 until latSegs) {
            for (lo in 0 until lonSegs) {
                val a = pt(la, lo); val b = pt(la + 1, lo); val c = pt(la + 1, lo + 1); val d = pt(la, lo + 1)
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7])
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Smoothly tapered closed cylinder (y in [0, 1], base radius 0.5, top radius topRatio*0.5). */
    fun buildTaperedCylinder(topRatio: Float = 1f, segments: Int = 18): MeshBuffer =
        buildLatheRings(
            rings = listOf(
                floatArrayOf(0f, 0.5f, 0.5f, 0f, 0f),
                floatArrayOf(0.5f, 0.5f * (0.5f + 0.5f * topRatio), 0.5f * (0.5f + 0.5f * topRatio), 0f, 0.5f),
                floatArrayOf(1f, 0.5f * topRatio, 0.5f * topRatio, 0f, 1f),
            ),
            radialSegs = segments,
            capBottom = true,
            capTop = true,
        )

    /** Smooth organic limb muscle capsule/loft (y in [-0.5, 0.5]). */
    fun buildLimbSegment(bottomR: Float = 0.36f, midR: Float = 0.50f, topR: Float = 0.44f, segments: Int = 14): MeshBuffer =
        buildLatheRings(
            rings = listOf(
                floatArrayOf(-0.50f, bottomR * 0.65f, bottomR * 0.65f, 0f, 0f),
                floatArrayOf(-0.40f, bottomR, bottomR * 1.04f, 0.02f, 0.12f),
                floatArrayOf(-0.12f, midR * 0.92f, midR * 0.96f, 0.01f, 0.38f),
                floatArrayOf(0.18f, midR, midR * 1.06f, -0.01f, 0.66f),
                floatArrayOf(0.42f, topR, topR * 1.02f, 0f, 0.88f),
                floatArrayOf(0.50f, topR * 0.62f, topR * 0.62f, 0f, 1f),
            ),
            radialSegs = segments,
            capBottom = true,
            capTop = true,
        )

    // -------------------------------------------------------------------------
    // Sculpted Realistic Human Anatomy Meshes
    // -------------------------------------------------------------------------

    /**
     * Realistic sculpted human head oriented facing -Z (matching CharacterMeshDrawer forward axis).
     * Features contoured cranium, brow ridge, cheekbones, tapering jaw/chin, subtle eye sockets.
     */
    fun buildSculptedHead(segments: Int = 20): MeshBuffer {
        val rings = listOf(
            floatArrayOf(-0.50f, 0.14f, 0.16f, -0.03f, 0.00f), // chin tip
            floatArrayOf(-0.40f, 0.25f, 0.28f, -0.02f, 0.10f), // lower jaw
            floatArrayOf(-0.24f, 0.34f, 0.38f,  0.00f, 0.25f), // mouth / jaw angle
            floatArrayOf(-0.06f, 0.39f, 0.42f,  0.01f, 0.42f), // cheekbones
            floatArrayOf( 0.12f, 0.40f, 0.43f,  0.01f, 0.58f), // eyes / temple
            floatArrayOf( 0.28f, 0.38f, 0.42f,  0.02f, 0.74f), // brow / forehead
            floatArrayOf( 0.42f, 0.28f, 0.32f,  0.02f, 0.88f), // upper cranium
            floatArrayOf( 0.50f, 0.08f, 0.10f,  0.01f, 1.00f), // crown
        )
        return buildLatheRings(rings, radialSegs = segments) { angle, r, y, x, z ->
            var nx = x
            var nz = z
            val frontFactor = (-sin(angle)).coerceAtLeast(0f) // facing -Z
            // Subtle eye-socket recess around ring 4
            if (r == 4) {
                val eyeSpread = abs(cos(angle))
                if (frontFactor > 0.55f && eyeSpread in 0.20f..0.68f) {
                    nz += 0.032f * frontFactor
                }
                // Slight brow ridge
                if (frontFactor > 0.75f && eyeSpread < 0.22f) {
                    nz -= 0.025f
                }
            }
            // Sculpted jaw taper toward chin on front side
            if (r in 0..2 && frontFactor > 0.25f) {
                nx *= 0.90f
                nz -= 0.035f * frontFactor
            }
            // Rounded occipital back of skull
            if (r in 3..5 && sin(angle) > 0.35f) {
                nz += 0.045f * sin(angle)
            }
            floatArrayOf(nx, y, nz)
        }
    }

    /**
     * Realistic anatomical human upper torso (y in [0, 0.54]), distinct male vs female silhouette.
     */
    fun buildTorsoMesh(isFemale: Boolean, segments: Int = 20): MeshBuffer {
        val waistX = if (isFemale) 0.175f else 0.205f
        val chestX = if (isFemale) 0.235f else 0.268f
        val chestZ = if (isFemale) 0.155f else 0.158f
        val shoulderX = if (isFemale) 0.255f else 0.295f
        val hipX = if (isFemale) 0.220f else 0.222f
        val rings = listOf(
            floatArrayOf(-0.04f, hipX, hipX * 0.62f, 0.00f, 0.00f),      // pelvis base
            floatArrayOf( 0.08f, waistX, waistX * 0.68f, 0.00f, 0.20f),  // tapered waist
            floatArrayOf( 0.22f, chestX * 0.92f, chestZ * 0.92f, -0.005f, 0.44f), // ribcage
            floatArrayOf( 0.36f, chestX, chestZ, -0.014f, 0.68f),        // pectorals / upper chest
            floatArrayOf( 0.47f, shoulderX, 0.140f, 0.00f, 0.88f),       // clavicle / shoulders
            floatArrayOf( 0.54f, 0.135f, 0.115f, 0.00f, 1.00f),          // neck base
        )
        return buildLatheRings(rings, radialSegs = segments) { angle, r, y, x, z ->
            var nz = z
            val front = (-sin(angle)).coerceAtLeast(0f)
            if (r == 3 && front > 0.35f) {
                nz -= (if (isFemale) 0.048f else 0.022f) * front
            }
            if (r == 2 && sin(angle) > 0.4f) {
                // Slight natural lumbar curve at back
                nz -= 0.015f * sin(angle)
            }
            floatArrayOf(x, y, nz)
        }
    }

    /** Contoured high-cut FAST ballistic helmet shell (fits over sculpted head). */
    fun buildHelmetMesh(segments: Int = 20): MeshBuffer {
        val rings = listOf(
            floatArrayOf(0.02f, 0.44f, 0.47f, 0.03f, 0.00f),
            floatArrayOf(0.16f, 0.47f, 0.49f, 0.02f, 0.28f),
            floatArrayOf(0.32f, 0.44f, 0.46f, 0.02f, 0.60f),
            floatArrayOf(0.46f, 0.32f, 0.34f, 0.01f, 0.86f),
            floatArrayOf(0.54f, 0.09f, 0.10f, 0.00f, 1.00f),
        )
        return buildLatheRings(rings, radialSegs = segments, capBottom = true, capTop = true)
    }

    /** Contoured tactical plate carrier vest wrapping the upper chest & back smoothly. */
    fun buildPlateCarrierMesh(segments: Int = 18): MeshBuffer {
        val rings = listOf(
            floatArrayOf(0.00f, 0.47f, 0.33f, 0.00f, 0.00f),
            floatArrayOf(0.18f, 0.51f, 0.36f, -0.01f, 0.48f),
            floatArrayOf(0.34f, 0.49f, 0.35f, -0.01f, 0.85f),
            floatArrayOf(0.42f, 0.39f, 0.29f, 0.00f, 1.00f),
        )
        return buildLatheRings(rings, radialSegs = segments)
    }

    /** Sculpted tactical combat boot facing -Z. */
    fun buildCombatBoot(segments: Int = 16): MeshBuffer {
        val rings = listOf(
            floatArrayOf(-0.50f, 0.42f, 0.52f, -0.04f, 0.00f), // sole base
            floatArrayOf(-0.30f, 0.44f, 0.54f, -0.06f, 0.25f), // toe bumper
            floatArrayOf(-0.02f, 0.38f, 0.42f, -0.01f, 0.56f), // instep
            floatArrayOf( 0.28f, 0.34f, 0.35f,  0.04f, 0.82f), // ankle collar
            floatArrayOf( 0.50f, 0.33f, 0.34f,  0.04f, 1.00f), // boot cuff
        )
        return buildLatheRings(rings, radialSegs = segments) { angle, r, y, x, z ->
            var nz = z
            val front = (-sin(angle)).coerceAtLeast(0f)
            if (r <= 1 && front > 0.2f) {
                nz -= 0.16f * front // elongated rounded toe box
            }
            floatArrayOf(x, y, nz)
        }
    }

    // -------------------------------------------------------------------------
    // Organic Environment, Foliage & Structure Meshes
    // -------------------------------------------------------------------------

    /** Organically displaced stratified rock/boulder (zero cube rocks). */
    fun buildBoulderMesh(latSegs: Int = 9, lonSegs: Int = 14): MeshBuffer {
        val out = mutableListOf<Float>()
        fun noise(x: Float, y: Float, z: Float): Float {
            return (sin(x * 3.1f + y * 2.4f) * cos(z * 2.9f - y * 1.7f) * 0.18f) +
                (cos(x * 5.7f - z * 4.3f) * 0.09f) +
                (sin(y * 6.2f + x * 3.3f) * 0.06f)
        }
        fun pt(la: Int, lo: Int): FloatArray {
            val phi = (la.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val th = (lo.toFloat() / lonSegs) * TWO_PI
            val cp = cos(phi)
            val dx = cp * cos(th); val dy = sin(phi); val dz = cp * sin(th)
            val disp = 0.50f * (1f + noise(dx, dy, dz))
            val squashY = if (dy < 0f) 0.55f else 0.88f
            return floatArrayOf(dx * disp, dy * disp * squashY + 0.25f, dz * disp, lo.toFloat() / lonSegs, 1f - la.toFloat() / latSegs)
        }
        for (la in 0 until latSegs) {
            for (lo in 0 until lonSegs) {
                val a = pt(la, lo); val b = pt(la + 1, lo); val c = pt(la + 1, lo + 1); val d = pt(la, lo + 1)
                pushTri(out, a[0], a[1], a[2], a[3], a[4], b[0], b[1], b[2], b[3], b[4], c[0], c[1], c[2], c[3], c[4])
                pushTri(out, a[0], a[1], a[2], a[3], a[4], c[0], c[1], c[2], c[3], c[4], d[0], d[1], d[2], d[3], d[4])
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Multi-lobed organic broadleaf foliage canopy cluster (zero blocks!). */
    fun buildBroadleafCanopy(latSegs: Int = 8, lonSegs: Int = 14): MeshBuffer {
        val out = mutableListOf<Float>()
        fun pt(la: Int, lo: Int): FloatArray {
            val phi = (la.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val th = (lo.toFloat() / lonSegs) * TWO_PI
            val cp = cos(phi)
            val dx = cp * cos(th); val dy = sin(phi); val dz = cp * sin(th)
            val lobe = 1f + 0.16f * sin(th * 5f + phi * 2.5f) + 0.11f * cos(th * 3f - phi * 4f)
            val r = 0.5f * lobe
            val py = dy * r * (if (dy < 0f) 0.58f else 0.78f)
            return floatArrayOf(dx * r, py, dz * r, dx, dy * 0.85f + 0.25f, dz, lo.toFloat() / lonSegs * 2f, (1f - la.toFloat() / latSegs) * 2f)
        }
        for (la in 0 until latSegs) {
            for (lo in 0 until lonSegs) {
                val a = pt(la, lo); val b = pt(la + 1, lo); val c = pt(la + 1, lo + 1); val d = pt(la, lo + 1)
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7])
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Scalloped organic pine bough whorl (replaces sharp geometric cones!). */
    fun buildPineBough(segments: Int = 18): MeshBuffer {
        val out = mutableListOf<Float>()
        val layers = 3
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * TWO_PI
            val a1 = ((i + 1).toFloat() / segments) * TWO_PI
            for (l in 0 until layers) {
                val t0 = l.toFloat() / layers
                val t1 = (l + 1).toFloat() / layers
                val r0 = 0.54f * (1f - t0 * 0.72f)
                val r1 = 0.54f * (1f - t1 * 0.88f)
                val droop0 = if (i % 2 == 0) 0.10f else 0.0f
                val droop1 = if ((i + 1) % 2 == 0) 0.10f else 0.0f
                val sc0 = if (i % 2 == 0) 1.12f else 0.82f
                val sc1 = if ((i + 1) % 2 == 0) 1.12f else 0.82f
                val x00 = cos(a0) * r0 * sc0; val z00 = sin(a0) * r0 * sc0; val y00 = t0 - droop0 * (1f - t0)
                val x10 = cos(a1) * r0 * sc1; val z10 = sin(a1) * r0 * sc1; val y10 = t0 - droop1 * (1f - t0)
                val x01 = cos(a0) * r1; val z01 = sin(a0) * r1; val y01 = t1
                val x11 = cos(a1) * r1; val z11 = sin(a1) * r1; val y11 = t1
                val nx = cos((a0 + a1) * 0.5f); val nz = sin((a0 + a1) * 0.5f)
                pushVert(out, x00, y00, z00, nx, 0.45f, nz, i.toFloat() / segments * 2f, t0)
                pushVert(out, x10, y10, z10, nx, 0.45f, nz, (i + 1).toFloat() / segments * 2f, t0)
                pushVert(out, x11, y11, z11, nx, 0.55f, nz, (i + 1).toFloat() / segments * 2f, t1)
                pushVert(out, x00, y00, z00, nx, 0.45f, nz, i.toFloat() / segments * 2f, t0)
                pushVert(out, x11, y11, z11, nx, 0.55f, nz, (i + 1).toFloat() / segments * 2f, t1)
                pushVert(out, x01, y01, z01, nx, 0.55f, nz, i.toFloat() / segments * 2f, t1)
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Gracefully arching curved palm frond blade (extends along +Z from origin). */
    fun buildCurvedFrond(segs: Int = 6): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val z0 = t0 * 1.0f; val z1 = t1 * 1.0f
            val y0 = sin(t0 * 2.2f) * 0.24f - t0 * t0 * 0.28f
            val y1 = sin(t1 * 2.2f) * 0.24f - t1 * t1 * 0.28f
            val w0 = sin(t0 * PI.toFloat()).coerceAtLeast(0.08f) * 0.24f
            val w1 = sin(t1 * PI.toFloat()).coerceAtLeast(0.02f) * 0.24f
            // Left drooping leaflet
            pushTri(out, 0f, y0 + 0.04f, z0, 0.5f, t0, -w0, y0 - 0.06f, z0, 0f, t0, -w1, y1 - 0.06f, z1, 0f, t1)
            pushTri(out, 0f, y0 + 0.04f, z0, 0.5f, t0, -w1, y1 - 0.06f, z1, 0f, t1, 0f, y1 + 0.04f, z1, 0.5f, t1)
            // Right drooping leaflet
            pushTri(out, 0f, y0 + 0.04f, z0, 0.5f, t0, 0f, y1 + 0.04f, z1, 0.5f, t1, w1, y1 - 0.06f, z1, 1f, t1)
            pushTri(out, 0f, y0 + 0.04f, z0, 0.5f, t0, w1, y1 - 0.06f, z1, 1f, t1, w0, y0 - 0.06f, z0, 1f, t0)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Curved corrugated steel aircraft hangar arch roof (y in [0, 0.5], width [-0.5, 0.5], depth [-0.5, 0.5]). */
    fun buildArchedRoof(segs: Int = 18): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segs) {
            val a0 = PI.toFloat() * (i.toFloat() / segs)
            val a1 = PI.toFloat() * ((i + 1).toFloat() / segs)
            val x0 = -cos(a0) * 0.5f; val y0 = sin(a0) * 0.5f
            val x1 = -cos(a1) * 0.5f; val y1 = sin(a1) * 0.5f
            val nx0 = -cos(a0); val ny0 = sin(a0)
            val nx1 = -cos(a1); val ny1 = sin(a1)
            val u0 = i.toFloat() / segs * 2f; val u1 = (i + 1).toFloat() / segs * 2f
            pushVert(out, x0, y0, -0.5f, nx0, ny0, 0f, u0, 0f)
            pushVert(out, x0, y0,  0.5f, nx0, ny0, 0f, u0, 2f)
            pushVert(out, x1, y1,  0.5f, nx1, ny1, 0f, u1, 2f)
            pushVert(out, x0, y0, -0.5f, nx0, ny0, 0f, u0, 0f)
            pushVert(out, x1, y1,  0.5f, nx1, ny1, 0f, u1, 2f)
            pushVert(out, x1, y1, -0.5f, nx1, ny1, 0f, u1, 0f)
            // Front & back gable caps
            pushVert(out, 0f, 0f,  0.5f, 0f, 0f, 1f, 0.5f, 1f)
            pushVert(out, x1, y1,  0.5f, 0f, 0f, 1f, 0.5f + x1, 1f - y1)
            pushVert(out, x0, y0,  0.5f, 0f, 0f, 1f, 0.5f + x0, 1f - y0)

            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 1f)
            pushVert(out, x0, y0, -0.5f, 0f, 0f, -1f, 0.5f + x0, 1f - y0)
            pushVert(out, x1, y1, -0.5f, 0f, 0f, -1f, 0.5f + x1, 1f - y1)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Realistic natural ridged mountain mass (replaces flat 4-sided pyramids!). */
    fun buildMountainMesh(rings: Int = 6, segs: Int = 18): MeshBuffer {
        val out = mutableListOf<Float>()
        fun pt(r: Int, s: Int): FloatArray {
            val t = r.toFloat() / rings
            val rad = (1f - t * 0.90f) * 0.52f
            val a = (s.toFloat() / segs) * TWO_PI
            val ridge = 1f + 0.22f * sin(a * 4f + t * 2.2f) + 0.14f * cos(a * 7f - t * 1.6f)
            val px = cos(a) * rad * ridge
            val pz = sin(a) * rad * ridge
            val py = (t.pow(0.88f)) + (if (r in 1 until rings) 0.04f * sin(a * 5f + t * 3f) else 0f)
            return floatArrayOf(px, py, pz, s.toFloat() / segs * 3f, t * 2f)
        }
        for (r in 0 until rings) {
            for (s in 0 until segs) {
                val a = pt(r, s); val b = pt(r, s + 1); val c = pt(r + 1, s + 1); val d = pt(r + 1, s)
                pushTri(out, a[0], a[1], a[2], a[3], a[4], b[0], b[1], b[2], b[3], b[4], c[0], c[1], c[2], c[3], c[4])
                pushTri(out, a[0], a[1], a[2], a[3], a[4], c[0], c[1], c[2], c[3], c[4], d[0], d[1], d[2], d[3], d[4])
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Crossed curved grass blade tuft for lush natural ground cover. */
    fun buildGrassTuft(): MeshBuffer {
        val out = mutableListOf<Float>()
        for (k in 0 until 4) {
            val a = k * (PI.toFloat() * 0.25f)
            val c = cos(a); val s = sin(a)
            val nx = -s; val nz = c
            val w = 0.26f
            pushVert(out, -c * w, 0f, -s * w, nx, 0.5f, nz, 0f, 1f)
            pushVert(out,  c * w, 0f,  s * w, nx, 0.5f, nz, 1f, 1f)
            pushVert(out,  c * 0.08f, 0.85f, s * 0.08f, nx, 0.7f, nz, 0.5f, 0f)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    /** Tapered organic tree trunk with flared roots (y in [0, 1]). */
    fun buildTreeTrunk(segments: Int = 12): MeshBuffer =
        buildLatheRings(
            rings = listOf(
                floatArrayOf(0.00f, 0.68f, 0.68f, 0f, 0.00f),
                floatArrayOf(0.14f, 0.44f, 0.44f, 0.01f, 0.16f),
                floatArrayOf(0.48f, 0.36f, 0.36f, 0.03f, 0.52f),
                floatArrayOf(0.82f, 0.26f, 0.26f, 0.02f, 0.84f),
                floatArrayOf(1.00f, 0.16f, 0.16f, 0.00f, 1.00f),
            ),
            radialSegs = segments,
        ) { a, r, y, x, z ->
            val rootBump = if (r == 0) 1f + 0.20f * abs(sin(a * 5f)) else 1f
            floatArrayOf(x * rootBump, y, z * rootBump)
        }

    // -------------------------------------------------------------------------
    // Legacy Helpers Upgraded to 8-float stride (pos + normal + uv)
    // -------------------------------------------------------------------------
    fun buildPyramid(): MeshBuffer {
        val out = mutableListOf<Float>()
        pushTri(out, -0.5f, 0f, 0.5f, 0f, 1f,  0.5f, 0f, 0.5f, 1f, 1f,  0f, 1f, 0f, 0.5f, 0f)
        pushTri(out,  0.5f, 0f, 0.5f, 0f, 1f,  0.5f, 0f,-0.5f, 1f, 1f,  0f, 1f, 0f, 0.5f, 0f)
        pushTri(out,  0.5f, 0f,-0.5f, 0f, 1f, -0.5f, 0f,-0.5f, 1f, 1f,  0f, 1f, 0f, 0.5f, 0f)
        pushTri(out, -0.5f, 0f,-0.5f, 0f, 1f, -0.5f, 0f, 0.5f, 1f, 1f,  0f, 1f, 0f, 0.5f, 0f)
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    fun buildCone(segments: Int = 18): MeshBuffer = buildPineBough(segments)

    fun buildOpenCylinder(segments: Int = 36): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * TWO_PI
            val a1 = u1 * TWO_PI
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            pushVert(out, x0, 0f, z0, x0, 0f, z0, u0 * 2f, 1f)
            pushVert(out, x1, 0f, z1, x1, 0f, z1, u1 * 2f, 1f)
            pushVert(out, x1, 1f, z1, x1, 0f, z1, u1 * 2f, 0f)
            pushVert(out, x0, 0f, z0, x0, 0f, z0, u0 * 2f, 1f)
            pushVert(out, x1, 1f, z1, x1, 0f, z1, u1 * 2f, 0f)
            pushVert(out, x0, 1f, z0, x0, 0f, z0, u0 * 2f, 0f)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    fun buildDisc(segments: Int = 32): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * TWO_PI
            val a1 = ((i + 1).toFloat() / segments) * TWO_PI
            pushVert(out, 0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            pushVert(out, cos(a0), 0f, sin(a0), 0f, 1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
            pushVert(out, cos(a1), 0f, sin(a1), 0f, 1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    fun buildRing(innerR: Float, outerR: Float, segments: Int = 44): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * TWO_PI; val a1 = u1 * TWO_PI
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            pushVert(out, c0 * innerR, 0f, s0 * innerR, 0f, 1f, 0f, u0, 0f)
            pushVert(out, c0 * outerR, 0f, s0 * outerR, 0f, 1f, 0f, u0, 1f)
            pushVert(out, c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f, u1, 1f)
            pushVert(out, c0 * innerR, 0f, s0 * innerR, 0f, 1f, 0f, u0, 0f)
            pushVert(out, c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f, u1, 1f)
            pushVert(out, c1 * innerR, 0f, s1 * innerR, 0f, 1f, 0f, u1, 0f)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    fun buildBeamCone(topR: Float = 0.14f, bottomR: Float = 1.0f, segments: Int = 22): MeshBuffer {
        val out = mutableListOf<Float>()
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments; val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * TWO_PI; val a1 = u1 * TWO_PI
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            pushVert(out, c0 * bottomR, 0f, s0 * bottomR, c0, 0.3f, s0, u0, 1f)
            pushVert(out, c1 * bottomR, 0f, s1 * bottomR, c1, 0.3f, s1, u1, 1f)
            pushVert(out, c1 * topR, 1f, s1 * topR, c1, 0.3f, s1, u1, 0f)
            pushVert(out, c0 * bottomR, 0f, s0 * bottomR, c0, 0.3f, s0, u0, 1f)
            pushVert(out, c1 * topR, 1f, s1 * topR, c1, 0.3f, s1, u1, 0f)
            pushVert(out, c0 * topR, 1f, s0 * topR, c0, 0.3f, s0, u0, 0f)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toBuffer(arr), arr.size / 8, strideFloats = 8)
    }

    fun buildSkySphere(latSegs: Int = 18, lonSegs: Int = 32): MeshBuffer {
        val list = FloatArray(latSegs * lonSegs * 6 * 3)
        var idx = 0
        fun spherePoint(latIdx: Int, lonIdx: Int): FloatArray {
            val phi = (latIdx.toFloat() / latSegs - 0.5f) * PI.toFloat()
            val theta = (lonIdx.toFloat() / lonSegs) * TWO_PI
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

    fun buildTerrainMesh(mapManager: MapManager, gridRes: Int = 56): ColoredMeshBuffer {
        val map = mapManager.activeMap
        val size = map.terrainSize
        val half = size * 0.5f
        val step = size / gridRes
        val floats = FloatArray(gridRes * gridRes * 6 * 11)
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
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            return floatArrayOf(nx / len, ny / len, nz / len)
        }

        fun colorAt(x: Float, z: Float, h: Float, n: FloatArray): FloatArray {
            val dist = hypot(x, z)
            if (map == BattleMapId.DECCAN_ISLAND) {
                if (DeccanIslandBuilder.isOnRoad(x, z) && h > mapManager.waterLevelY + 0.1f) {
                    val onRunway = abs(z - (-92f)) < 0.7f && x in 90f..146f && (x.toInt() % 6 < 3)
                    return if (onRunway) floatArrayOf(0.86f, 0.86f, 0.84f) else floatArrayOf(0.24f, 0.25f, 0.27f)
                }
                if (h < mapManager.waterLevelY - 0.1f) return floatArrayOf(0.16f, 0.42f, 0.48f)
                if (h < mapManager.waterLevelY + 0.9f && dist > 135f) return floatArrayOf(0.76f, 0.67f, 0.48f)
                val slope = 1f - n[1]
                if (slope > 0.19f) return map.mountainRgb
                val blend = ((h - 0.6f) / 8.5f).coerceIn(0f, 1f)
                val shade = (sin(x * 0.08f) * cos(z * 0.08f)) * 0.05f
                return floatArrayOf(
                    (map.groundRgb[0] * (1f - blend) + map.hillRgb[0] * blend + shade).coerceIn(0f, 1f),
                    (map.groundRgb[1] * (1f - blend) + map.hillRgb[1] * blend + shade).coerceIn(0f, 1f),
                    (map.groundRgb[2] * (1f - blend) + map.hillRgb[2] * blend + shade).coerceIn(0f, 1f),
                )
            }
            val onRoad = (abs(z - sin(x * 0.04f) * 8f) < 2.3f && dist < 78f) ||
                (abs(x - cos(z * 0.03f) * 9f) < 2.1f && dist < 66f && abs(x) > 10f)
            if (onRoad && h > mapManager.waterLevelY + 0.1f) {
                val edge = (sin(x * 0.5f) * cos(z * 0.5f)) * 0.025f
                return when (map) {
                    BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.24f + edge, 0.25f + edge, 0.27f + edge)
                    BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.36f + edge, 0.32f + edge, 0.26f + edge)
                    BattleMapId.THAR_OUTPOST -> floatArrayOf(0.34f + edge, 0.30f + edge, 0.25f + edge)
                    BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.29f + edge, 0.32f + edge, 0.37f + edge)
                }
            }
            if (h < mapManager.waterLevelY - 0.15f && map != BattleMapId.HIMALAYAN_NIGHT) {
                return floatArrayOf(0.32f, 0.29f, 0.23f)
            }
            val slope = 1f - n[1]
            if (slope > 0.22f && map != BattleMapId.THAR_OUTPOST) return map.mountainRgb
            if (dist > 82f || h > 5.5f) {
                if (map == BattleMapId.HIMALAYAN_NIGHT && h > 8.2f) return floatArrayOf(0.80f, 0.84f, 0.88f)
                return map.mountainRgb
            }
            val blend = ((h + 1.5f) / 6.0f).coerceIn(0f, 1f)
            val shade = ((sin(x * 0.16f) * cos(z * 0.16f)) * 0.05f) + (cos(x * 0.06f + z * 0.08f) * 0.03f)
            return floatArrayOf(
                (map.groundRgb[0] * (1f - blend) + map.hillRgb[0] * blend + shade).coerceIn(0f, 1f),
                (map.groundRgb[1] * (1f - blend) + map.hillRgb[1] * blend + shade).coerceIn(0f, 1f),
                (map.groundRgb[2] * (1f - blend) + map.hillRgb[2] * blend + shade).coerceIn(0f, 1f),
            )
        }

        val uvScale = 0.095f
        fun push(x: Float, y: Float, z: Float, n: FloatArray, c: FloatArray) {
            floats[idx++] = x; floats[idx++] = y; floats[idx++] = z
            floats[idx++] = n[0]; floats[idx++] = n[1]; floats[idx++] = n[2]
            floats[idx++] = c[0]; floats[idx++] = c[1]; floats[idx++] = c[2]
            floats[idx++] = x * uvScale; floats[idx++] = z * uvScale
        }

        for (gz in 0 until gridRes) {
            for (gx in 0 until gridRes) {
                val x0 = -half + gx * step; val z0 = -half + gz * step
                val x1 = x0 + step; val z1 = z0 + step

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
        return ColoredMeshBuffer(toBuffer(floats), gridRes * gridRes * 6, strideFloats = 11)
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
