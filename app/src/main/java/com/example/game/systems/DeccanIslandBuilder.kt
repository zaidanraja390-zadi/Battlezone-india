package com.example.game.systems

import com.example.game.model.EquipmentType
import com.example.game.model.GameMode
import com.example.game.model.LootItemState
import com.example.game.model.MapPoi
import com.example.game.model.WorldObstacle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates the massive 460m x 460m tropical island map: **Deccan Island**
 * with 12 original named POIs, coastal beaches, central winding river, 3 steel
 * bridges, main ring road, clocktower plaza, fort citadel, industrial steel works,
 * military airstrip hangar, colorful shipping container dockyard, grain mill silos,
 * and northern radar observatory dome.
 */
object DeccanIslandBuilder {

    const val ISLAND_RADIUS = 196f
    const val BEACH_START = 166f
    const val RING_ROAD_RADIUS = 112f

    fun riverCenterX(z: Float): Float = sin(z * 0.015f) * 26f

    val bridgeZPositions = floatArrayOf(-82f, 2f, 84f)

    val pois: List<MapPoi> = listOf(
        MapPoi("CITADEL", 4f, -18f, radius = 32f, highLoot = true),
        MapPoi("CLOCK SQUARE", 76f, 22f, radius = 34f, highLoot = true),
        MapPoi("STEEL WORKS", -96f, -12f, radius = 34f, highLoot = true),
        MapPoi("AIRSTRIP", 118f, -92f, radius = 38f, highLoot = true),
        MapPoi("SHIPYARD", -116f, 88f, radius = 38f, highLoot = true),
        MapPoi("OBSERVATORY", -6f, -138f, radius = 30f, highLoot = true),
        MapPoi("GRAIN MILL", 122f, 108f, radius = 32f, highLoot = false),
        MapPoi("LOTUS VILLAGE", -42f, 64f, radius = 28f, highLoot = false),
        MapPoi("RIVER BEND", 0f, 2f, radius = 24f, highLoot = false),
        MapPoi("OUTPOST EAST", 136f, -6f, radius = 26f, highLoot = false),
        MapPoi("PALM BEACH", -12f, 148f, radius = 26f, highLoot = false),
        MapPoi("QUARRY", -98f, -104f, radius = 30f, highLoot = false),
    )

    fun terrainHeight(x: Float, z: Float): Float {
        val dist = hypot(x, z)
        // Organic island coastline modulation
        val coastMod = sin(x * 0.025f) * cos(z * 0.022f) * 14f + sin((x + z) * 0.018f) * 9f
        val effDist = dist + coastMod

        var h = sin(x * 0.024f) * cos(z * 0.022f) * 4.2f +
            sin((x - z) * 0.016f) * 2.8f +
            cos(x * 0.05f + z * 0.04f) * 1.1f + 2.2f

        // Elevated Citadel peak plateau in center-north
        val citDist = hypot(x - 4f, z + 18f)
        if (citDist < 36f) {
            val t = (1f - citDist / 36f).coerceIn(0f, 1f)
            val plateau = t * t * (3f - 2f * t)
            h = h * (1f - plateau) + 7.2f * plateau
        }

        // High Observatory ridge at north end
        val obsDist = hypot(x + 6f, z + 138f)
        if (obsDist < 34f) {
            val t = (1f - obsDist / 34f).coerceIn(0f, 1f)
            val plateau = t * t * (3f - 2f * t)
            h = h * (1f - plateau) + 11.5f * plateau
        }

        // Grain Mill ridge in SE
        val millDist = hypot(x - 122f, z - 108f)
        if (millDist < 32f) {
            val t = (1f - millDist / 32f).coerceIn(0f, 1f)
            val plateau = t * t * (3f - 2f * t)
            h = h * (1f - plateau) + 6.4f * plateau
        }

        // Flatten Airstrip, Shipyard, Clock Square & Steel Works pads for crisp compounds
        h = flattenPad(h, x, z, 118f, -92f, 38f, 1.4f)
        h = flattenPad(h, x, z, -116f, 88f, 38f, 1.0f)
        h = flattenPad(h, x, z, 76f, 22f, 30f, 2.0f)
        h = flattenPad(h, x, z, -96f, -12f, 32f, 1.8f)

        // Carve central winding river channel (splits West/East halves!)
        val riverDist = abs(x - riverCenterX(z))
        if (riverDist < 12.5f && dist < ISLAND_RADIUS - 6f) {
            val t = (riverDist / 12.5f).coerceIn(0f, 1f)
            h = h * t + (-2.0f) * (1f - t)
        }

        // Taper down smoothly to golden sandy beach & ocean floor
        if (effDist > BEACH_START) {
            val shoreT = ((effDist - BEACH_START) / (ISLAND_RADIUS - BEACH_START)).coerceIn(0f, 1.35f)
            h = h * (1f - shoreT.coerceAtMost(1f)) + (-2.6f) * shoreT
        }
        return h
    }

    private fun flattenPad(h: Float, x: Float, z: Float, cx: Float, cz: Float, r: Float, targetY: Float): Float {
        val d = hypot(x - cx, z - cz)
        if (d >= r) return h
        val t = (1f - d / r).coerceIn(0f, 1f)
        val smooth = t * t
        return h * (1f - smooth) + targetY * smooth
    }

    fun isOnBridge(x: Float, z: Float): Boolean {
        for (bz in bridgeZPositions) {
            val bx = riverCenterX(bz)
            if (abs(z - bz) < 4.4f && abs(x - bx) < 16f) return true
        }
        return false
    }

    fun isOnRoad(x: Float, z: Float): Boolean {
        val r = hypot(x, z)
        if (abs(r - RING_ROAD_RADIUS) < 3.6f && r < ISLAND_RADIUS - 20f) return true
        // Cross-island avenues connecting the bridges to Clock Square & Steel Works
        for (bz in bridgeZPositions) {
            if (abs(z - bz) < 3.1f && abs(x) < 118f) return true
        }
        // Airstrip runway
        if (abs(z - (-92f)) < 5.5f && x in 86f..150f) return true
        return false
    }

    fun populate(
        mapManager: MapManager,
        mode: GameMode,
        obstacles: MutableList<WorldObstacle>,
        lootSpawns: MutableList<LootItemState>,
        waypoints: MutableList<Pair<Float, Float>>,
    ) {
        var nextId = 1
        val wallCream = floatArrayOf(0.84f, 0.78f, 0.66f)
        val roofTerra = floatArrayOf(0.68f, 0.28f, 0.16f)
        val factoryGrey = floatArrayOf(0.36f, 0.40f, 0.45f)
        val stoneWall = floatArrayOf(0.56f, 0.49f, 0.39f)
        val palmGreen = floatArrayOf(0.18f, 0.48f, 0.20f)
        val pineGreen = floatArrayOf(0.14f, 0.36f, 0.18f)
        val trunkBrown = floatArrayOf(0.34f, 0.22f, 0.12f)
        val containerColors = listOf(
            floatArrayOf(0.86f, 0.22f, 0.18f),
            floatArrayOf(0.12f, 0.44f, 0.78f),
            floatArrayOf(0.92f, 0.56f, 0.12f),
            floatArrayOf(0.18f, 0.64f, 0.34f),
        )

        fun addHouse(hx: Float, hz: Float, w: Float = 4.2f, h: Float = 4.6f, d: Float = 3.8f) {
            val y = mapManager.terrainHeight(hx, hz)
            obstacles.add(WorldObstacle(nextId++, "house", hx, y, hz, w, h, d, 0f, wallCream, roofTerra))
        }

        fun addWarehouse(wx: Float, wz: Float, w: Float = 6.8f, h: Float = 5.4f, d: Float = 4.8f) {
            val y = mapManager.terrainHeight(wx, wz)
            obstacles.add(WorldObstacle(nextId++, "warehouse", wx, y, wz, w, h, d, 0f, factoryGrey, floatArrayOf(0.76f, 0.34f, 0.14f)))
        }

        fun addTower(tx: Float, tz: Float, h: Float = 10.2f) {
            val y = mapManager.terrainHeight(tx, tz)
            obstacles.add(WorldObstacle(nextId++, "tower", tx, y, tz, 2.0f, h, 2.0f, 0f, floatArrayOf(0.30f, 0.34f, 0.40f), floatArrayOf(0.95f, 0.38f, 0.12f)))
        }

        fun addContainer(cx: Float, cz: Float, colorIdx: Int, rotated: Boolean = false) {
            val y = mapManager.terrainHeight(cx, cz)
            val hw = if (rotated) 1.5f else 3.6f
            val hd = if (rotated) 3.6f else 1.5f
            obstacles.add(WorldObstacle(nextId++, "container", cx, y, cz, hw, 2.9f, hd, 0f, containerColors[colorIdx % containerColors.size], floatArrayOf(0.18f, 0.20f, 0.24f)))
        }

        // 1. Three wide steel river bridges spanning West ↔ East halves
        for (bz in bridgeZPositions) {
            val bx = riverCenterX(bz)
            obstacles.add(
                WorldObstacle(
                    nextId++, "bridge", bx, 0.25f, bz, 16f, 0.45f, 4.4f, 0f,
                    floatArrayOf(0.38f, 0.42f, 0.46f), floatArrayOf(0.90f, 0.46f, 0.16f), walkableTop = true,
                )
            )
        }

        // 2. CITADEL (Central hilltop fort with bastion walls & towers)
        val citY = mapManager.terrainHeight(4f, -18f)
        obstacles.add(WorldObstacle(nextId++, "wall", 4f, citY, -34f, 14f, 4.4f, 1.4f, 0f, stoneWall))
        obstacles.add(WorldObstacle(nextId++, "wall", 4f, citY, -2f, 14f, 4.4f, 1.4f, 0f, stoneWall))
        obstacles.add(WorldObstacle(nextId++, "wall", -12f, citY, -18f, 1.4f, 4.4f, 14f, 0f, stoneWall))
        obstacles.add(WorldObstacle(nextId++, "wall", 20f, citY, -18f, 1.4f, 4.4f, 14f, 0f, stoneWall))
        addTower(-11f, -33f, 9.6f); addTower(19f, -33f, 9.6f)
        addTower(-11f, -3f, 9.6f); addTower(19f, -3f, 9.6f)
        addHouse(4f, -18f, 5.2f, 5.4f, 4.6f)

        // 3. CLOCK SQUARE (Bustling village plaza with iconic tall clocktower)
        val ctY = mapManager.terrainHeight(76f, 22f)
        obstacles.add(WorldObstacle(nextId++, "clocktower", 76f, ctY, 22f, 2.8f, 15.5f, 2.8f, 0f, stoneWall, floatArrayOf(0.18f, 0.24f, 0.34f)))
        addHouse(62f, 12f); addHouse(90f, 12f); addHouse(62f, 34f); addHouse(90f, 34f)
        addHouse(76f, 42f); addHouse(76f, 2f); addHouse(98f, 24f)

        // 4. STEEL WORKS (Industrial factory compound)
        addWarehouse(-96f, -12f, 8.2f, 6.4f, 5.8f)
        addWarehouse(-114f, -26f, 6.6f, 5.2f, 4.4f)
        addWarehouse(-78f, -24f, 6.2f, 5.0f, 4.2f)
        addTower(-112f, 8f, 10.6f)
        addContainer(-86f, 6f, 0); addContainer(-98f, 10f, 1); addContainer(-108f, -2f, 2, true)

        // 5. AIRSTRIP (Military runway + wide arched hangars)
        val h1y = mapManager.terrainHeight(112f, -108f)
        obstacles.add(WorldObstacle(nextId++, "hangar", 112f, h1y, -108f, 9.5f, 6.2f, 6.2f, 0f, floatArrayOf(0.42f, 0.45f, 0.48f), floatArrayOf(0.88f, 0.42f, 0.14f)))
        val h2y = mapManager.terrainHeight(134f, -108f)
        obstacles.add(WorldObstacle(nextId++, "hangar", 134f, h2y, -108f, 9.5f, 6.2f, 6.2f, 0f, floatArrayOf(0.42f, 0.45f, 0.48f), floatArrayOf(0.18f, 0.56f, 0.88f)))
        addTower(96f, -76f, 11.4f)
        addContainer(102f, -80f, 2); addContainer(122f, -80f, 3); addContainer(142f, -80f, 0)

        // 6. SHIPYARD (Colorful coastal shipping container yard + warehouse cranes)
        for (row in 0 until 3) {
            for (col in 0 until 4) {
                addContainer(-134f + col * 10.5f, 76f + row * 8.5f, row + col)
            }
        }
        addWarehouse(-104f, 104f, 7.6f, 5.6f, 4.8f)
        addTower(-136f, 104f, 11.0f)

        // 7. OBSERVATORY (High hilltop radar dome)
        val obsY = mapManager.terrainHeight(-6f, -138f)
        obstacles.add(WorldObstacle(nextId++, "radar_dome", -6f, obsY, -138f, 6.8f, 8.2f, 6.8f, 0f, floatArrayOf(0.82f, 0.86f, 0.90f), floatArrayOf(0.16f, 0.58f, 0.88f)))
        addTower(-22f, -136f, 10.0f)
        addHouse(14f, -134f, 4.6f, 4.2f, 4.0f)

        // 8. GRAIN MILL (Silos + ridge warehouse)
        val siloY = mapManager.terrainHeight(112f, 102f)
        obstacles.add(WorldObstacle(nextId++, "silo", 112f, siloY, 102f, 3.2f, 10.8f, 3.2f, 0f, floatArrayOf(0.76f, 0.74f, 0.68f), roofTerra))
        obstacles.add(WorldObstacle(nextId++, "silo", 122f, siloY, 102f, 3.2f, 10.8f, 3.2f, 0f, floatArrayOf(0.76f, 0.74f, 0.68f), roofTerra))
        addWarehouse(130f, 116f, 6.4f, 5.0f, 4.2f)
        addHouse(108f, 118f)

        // 9. LOTUS VILLAGE, OUTPOST EAST, PALM BEACH, QUARRY
        addHouse(-46f, 58f); addHouse(-32f, 70f); addHouse(-54f, 72f); addHouse(-38f, 50f)
        addWarehouse(136f, -6f, 5.8f, 4.8f, 4.2f); addHouse(146f, 10f); addTower(128f, -20f, 9.2f)
        addHouse(-12f, 146f); addHouse(14f, 142f); addContainer(2f, 154f, 1)
        addWarehouse(-96f, -104f, 6.4f, 4.6f, 4.2f); addTower(-114f, -102f, 9.8f)

        // 10. Rich randomized forest (pines inland, tropical palms near coast), boulders & cover crates
        val rng = Random(202612)
        for (i in 0 until 135) {
            val ang = rng.nextFloat() * 6.28318f
            val r = 24f + rng.nextFloat() * 148f
            val tx = cos(ang) * r
            val tz = sin(ang) * r
            if (isOnRoad(tx, tz) || isOnBridge(tx, tz) || mapManager.isWater(tx, tz)) continue
            if (obstacles.any { hypot(it.x - tx, it.z - tz) < 8.5f }) continue
            val ty = terrainHeight(tx, tz)
            when {
                i % 6 == 0 -> obstacles.add(WorldObstacle(nextId++, "rock", tx, ty, tz, 2.2f, 2.5f, 2.0f, 0f, floatArrayOf(0.46f, 0.44f, 0.42f)))
                i % 9 == 0 -> obstacles.add(WorldObstacle(nextId++, "crate", tx, ty, tz, 1.3f, 1.4f, 1.3f, 0f, floatArrayOf(0.58f, 0.38f, 0.22f)))
                r > 136f -> obstacles.add(WorldObstacle(nextId++, "palm", tx, ty, tz, 0.7f, 5.4f, 0.7f, 0f, palmGreen, trunkBrown))
                else -> obstacles.add(WorldObstacle(nextId++, "tree", tx, ty, tz, 0.8f, 5.8f, 0.8f, 0f, pineGreen, trunkBrown))
            }
        }

        // Waypoints for AI patrols across every named POI
        pois.forEach { waypoints.add(it.x to it.z) }

        // Training targets if Training Mode is chosen on Deccan Island
        if (mode == GameMode.TRAINING) {
            for (dz in listOf(-14f, -24f, -34f, -44f)) {
                for (dx in listOf(-10f, 0f, 10f)) {
                    val ty = terrainHeight(dx, dz)
                    obstacles.add(
                        WorldObstacle(nextId++, "target", dx, ty, dz, 0.85f, 2.1f, 0.3f, 0f, floatArrayOf(1f, 0.32f, 0.14f), floatArrayOf(0.96f, 0.96f, 0.98f), destructibleHp = 60f)
                    )
                }
            }
        }

        // 11. Abundant Loot scattered across all 12 POIs (hot-drop clusters + island scatter)
        val lootWeapons = listOf("rudra_ar", "vajra_smg", "agni_shotgun", "drona_dmr")
        var lid = 1
        // Guaranteed POI loot packs
        for (poi in pois) {
            val count = if (poi.highLoot) 5 else 3
            for (k in 0 until count) {
                val a = rng.nextFloat() * 6.28318f
                val d = 4f + rng.nextFloat() * (poi.radius * 0.55f)
                val lx = poi.x + cos(a) * d
                val lz = poi.z + sin(a) * d
                if (mapManager.isWater(lx, lz)) continue
                val ly = mapManager.groundHeightAt(lx, lz)
                val item = when ((lid) % 8) {
                    0, 1 -> {
                        val wid = lootWeapons[lid % lootWeapons.size]
                        LootItemState(lid, EquipmentType.WEAPON, EquipmentManager.weaponById(wid).name, weaponId = wid, x = lx, y = ly + 0.65f, z = lz)
                    }
                    2 -> LootItemState(lid, EquipmentType.MEDKIT, "Health Kit", x = lx, y = ly + 0.6f, z = lz)
                    3 -> LootItemState(lid, EquipmentType.SHIELD, "Shield Cell", x = lx, y = ly + 0.6f, z = lz)
                    4 -> LootItemState(lid, EquipmentType.ENERGY, "Energy Pack", x = lx, y = ly + 0.6f, z = lz)
                    5 -> LootItemState(lid, EquipmentType.AMMO, "Ammo Crate", x = lx, y = ly + 0.55f, z = lz)
                    6 -> {
                        val tier = if (poi.highLoot) 3 else (lid % 2) + 1
                        LootItemState(lid, EquipmentType.VEST, "Armor Vest Lv.$tier", tier = tier, x = lx, y = ly + 0.6f, z = lz)
                    }
                    else -> {
                        val tier = if (poi.highLoot) 3 else (lid % 2) + 1
                        LootItemState(lid, EquipmentType.HELMET, "Helmet Lv.$tier", tier = tier, x = lx, y = ly + 0.6f, z = lz)
                    }
                }
                lootSpawns.add(item)
                lid++
            }
        }
    }

    fun poiNameAt(x: Float, z: Float): String? {
        var best: MapPoi? = null
        var bestD = Float.MAX_VALUE
        for (p in pois) {
            val d = hypot(x - p.x, z - p.z)
            if (d <= p.radius + 14f && d < bestD) {
                bestD = d
                best = p
            }
        }
        return best?.name
    }
}
