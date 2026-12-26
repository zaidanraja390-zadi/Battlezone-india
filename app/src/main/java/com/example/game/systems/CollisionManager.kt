package com.example.game.systems

import com.example.game.model.WorldObstacle
import kotlin.math.abs

class CollisionManager(private val mapManager: MapManager) {

    fun resolveHorizontal(x: Float, z: Float, radius: Float): Pair<Float, Float> {
        var rx = x.coerceIn(-mapManager.halfSize + 10f, mapManager.halfSize - 10f)
        var rz = z.coerceIn(-mapManager.halfSize + 10f, mapManager.halfSize - 10f)

        for (ob in mapManager.obstacles) {
            if (ob.walkableTop) continue
            if (ob.kind == "target" && ob.destructibleHp <= 0f) continue
            val minX = ob.x - ob.halfW - radius
            val maxX = ob.x + ob.halfW + radius
            val minZ = ob.z - ob.halfD - radius
            val maxZ = ob.z + ob.halfD + radius
            if (rx > minX && rx < maxX && rz > minZ && rz < maxZ) {
                val pushLeft = abs(rx - minX)
                val pushRight = abs(maxX - rx)
                val pushBack = abs(rz - minZ)
                val pushFront = abs(maxZ - rz)
                when (minOf(pushLeft, pushRight, pushBack, pushFront)) {
                    pushLeft -> rx = minX
                    pushRight -> rx = maxX
                    pushBack -> rz = minZ
                    else -> rz = maxZ
                }
            }
        }
        return rx to rz
    }

    fun isBlockedLineOfSight(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
    ): Boolean {
        val steps = 10
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val sx = x1 + (x2 - x1) * t
            val sy = y1 + (y2 - y1) * t
            val sz = z1 + (z2 - z1) * t
            for (ob in mapManager.obstacles) {
                if (ob.walkableTop || ob.kind == "target") continue
                if (sx >= ob.x - ob.halfW && sx <= ob.x + ob.halfW &&
                    sz >= ob.z - ob.halfD && sz <= ob.z + ob.halfD &&
                    sy >= ob.y && sy <= ob.y + ob.height
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun rayHitObstacle(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
    ): Pair<WorldObstacle, Float>? {
        var bestOb: WorldObstacle? = null
        var bestT = maxDist
        for (ob in mapManager.obstacles) {
            if (ob.walkableTop) continue
            if (ob.kind == "target" && ob.destructibleHp <= 0f) continue
            val t = intersectRayAabb(
                ox, oy, oz, dx, dy, dz,
                ob.x - ob.halfW, ob.y, ob.z - ob.halfD,
                ob.x + ob.halfW, ob.y + ob.height, ob.z + ob.halfD,
            )
            if (t != null && t > 0f && t < bestT) {
                bestT = t
                bestOb = ob
            }
        }
        return bestOb?.let { it to bestT }
    }

    fun rayHitSphere(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        radius: Float,
        maxDist: Float,
    ): Float? {
        val lx = ox - cx
        val ly = oy - cy
        val lz = oz - cz
        val b = lx * dx + ly * dy + lz * dz
        val c = lx * lx + ly * ly + lz * lz - radius * radius
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - kotlin.math.sqrt(disc)
        return if (t in 0f..maxDist) t else null
    }

    private fun intersectRayAabb(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
    ): Float? {
        var tMin = 0f
        var tMax = 1000f

        fun axis(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) return o in mn..mx
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = maxOf(tMin, t1)
            tMax = minOf(tMax, t2)
            return tMin <= tMax
        }

        if (!axis(ox, dx, minX, maxX)) return null
        if (!axis(oy, dy, minY, maxY)) return null
        if (!axis(oz, dz, minZ, maxZ)) return null
        return tMin
    }
}
