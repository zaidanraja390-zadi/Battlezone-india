package com.example.game.systems

import com.example.game.model.BattleMapId
import com.example.game.model.EquipmentType
import com.example.game.model.GameMode
import com.example.game.model.LootItemState
import com.example.game.model.MapPoi
import com.example.game.model.WorldObstacle
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class MapManager {
    var activeMap: BattleMapId = BattleMapId.DECCAN_ISLAND
        private set
    val halfSize: Float get() = activeMap.terrainSize * 0.5f

    val obstacles: MutableList<WorldObstacle> = mutableListOf()
    val lootSpawns: MutableList<LootItemState> = mutableListOf()
    val patrolWaypoints: MutableList<Pair<Float, Float>> = mutableListOf()
    val activePois: MutableList<MapPoi> = mutableListOf()
    var waterLevelY: Float = -0.35f
        private set

    fun terrainHeight(x: Float, z: Float): Float {
        if (activeMap == BattleMapId.DECCAN_ISLAND) return DeccanIslandBuilder.terrainHeight(x, z)
        // Gentle tactical hills + carved river valley + outer mountain ring
        val distFromCenter = hypot(x, z)
        val riverX = sin(z * 0.032f) * 14f
        val riverDist = kotlin.math.abs(x - riverX)
        var h = when (activeMap) {
            BattleMapId.DECCAN_ISLAND -> return DeccanIslandBuilder.terrainHeight(x, z)
            BattleMapId.KAVERI_VALLEY -> {
                sin(x * 0.045f) * cos(z * 0.042f) * 2.6f +
                    sin((x + z) * 0.025f) * 1.4f
            }
            BattleMapId.THAR_OUTPOST -> {
                sin(x * 0.038f) * 2.1f + cos(z * 0.05f) * 1.8f +
                    sin((x - z) * 0.02f) * 1.2f
            }
            BattleMapId.HIMALAYAN_NIGHT -> {
                sin(x * 0.04f) * cos(z * 0.04f) * 3.4f +
                    cos(x * 0.08f) * sin(z * 0.07f) * 1.1f
            }
        }

        // Flatten village/central depot pad slightly so houses sit cleanly
        if (distFromCenter < 26f) {
            val blend = (distFromCenter / 26f).coerceIn(0f, 1f)
            h *= blend * blend
        }

        // Carve shallow river channel across valley on Kaveri/Thar maps
        if (riverDist < 9.5f && activeMap != BattleMapId.HIMALAYAN_NIGHT) {
            val t = (riverDist / 9.5f).coerceIn(0f, 1f)
            h = h * t + (-1.5f) * (1f - t)
        }

        // Outer mountain ridge wall framing the map naturally
        if (distFromCenter > 84f) {
            val rim = ((distFromCenter - 84f) / 28f).coerceIn(0f, 1.4f)
            h += rim * rim * 18f
        }
        return h
    }

    fun isWater(x: Float, z: Float): Boolean {
        if (activeMap == BattleMapId.HIMALAYAN_NIGHT) return false
        return terrainHeight(x, z) < waterLevelY - 0.1f && !isOnBridge(x, z)
    }

    fun isOnBridge(x: Float, z: Float): Boolean {
        if (activeMap == BattleMapId.DECCAN_ISLAND) return DeccanIslandBuilder.isOnBridge(x, z)
        if (activeMap == BattleMapId.HIMALAYAN_NIGHT) return false
        val bridgeCenterZ1 = 0f
        val bridgeCenterZ2 = -42f
        val on1 = kotlin.math.abs(z - bridgeCenterZ1) < 3.6f && kotlin.math.abs(x) < 13f
        val on2 = kotlin.math.abs(z - bridgeCenterZ2) < 3.6f && kotlin.math.abs(x - sin(bridgeCenterZ2 * 0.032f) * 14f) < 13f
        return on1 || on2
    }

    fun poiNameAt(x: Float, z: Float): String? =
        if (activeMap == BattleMapId.DECCAN_ISLAND) DeccanIslandBuilder.poiNameAt(x, z) else null

    fun groundHeightAt(x: Float, z: Float): Float {
        if (isOnBridge(x, z)) return 0.7f
        return maxOf(terrainHeight(x, z), waterLevelY)
    }

    fun loadMap(mapId: BattleMapId, mode: GameMode) {
        activeMap = mapId
        obstacles.clear()
        lootSpawns.clear()
        patrolWaypoints.clear()
        activePois.clear()
        if (mapId == BattleMapId.DECCAN_ISLAND) {
            activePois.addAll(DeccanIslandBuilder.pois)
            DeccanIslandBuilder.populate(this, mode, obstacles, lootSpawns, patrolWaypoints)
            return
        }
        var nextId = 1

        val wallColor = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.84f, 0.78f, 0.66f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.76f, 0.71f, 0.62f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.76f, 0.56f, 0.36f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.50f, 0.56f, 0.64f)
        }
        val roofColor = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.68f, 0.28f, 0.16f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.62f, 0.27f, 0.16f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.50f, 0.33f, 0.20f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.22f, 0.30f, 0.42f)
        }
        val depotColor = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.36f, 0.40f, 0.45f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.36f, 0.40f, 0.44f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.52f, 0.42f, 0.32f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.30f, 0.36f, 0.45f)
        }

        // Bridges over river
        if (mapId != BattleMapId.HIMALAYAN_NIGHT) {
            obstacles.add(
                WorldObstacle(nextId++, "bridge", 0f, 0.25f, 0f, 13f, 0.45f, 3.6f, 0f, floatArrayOf(0.38f, 0.40f, 0.44f), floatArrayOf(0.85f, 0.42f, 0.16f), walkableTop = true)
            )
            val b2x = sin(-42f * 0.032f) * 14f
            obstacles.add(
                WorldObstacle(nextId++, "bridge", b2x, 0.25f, -42f, 13f, 0.45f, 3.6f, 0f, floatArrayOf(0.38f, 0.40f, 0.44f), floatArrayOf(0.85f, 0.42f, 0.16f), walkableTop = true)
            )
        }

        // Village houses (West bank)
        val houseCoords = listOf(
            -28f to -14f, -38f to -2f, -26f to 16f, -44f to 22f, -22f to -34f,
            34f to -18f, 44f to 6f, 28f to 26f, -14f to 48f, 18f to 52f,
        )
        houseCoords.forEach { (hx, hz) ->
            val hy = terrainHeight(hx, hz)
            obstacles.add(
                WorldObstacle(nextId++, "house", hx, hy, hz, 3.8f, 4.2f, 3.4f, 0f, wallColor, roofColor)
            )
        }

        // Military warehouses & abandoned bunkers (East depot)
        val depotCoords = listOf(
            26f to -4f, 48f to -36f, -46f to -34f, 16f to -54f, 42f to 38f
        )
        depotCoords.forEach { (wx, wz) ->
            val wy = terrainHeight(wx, wz)
            obstacles.add(
                WorldObstacle(nextId++, "warehouse", wx, wy, wz, 6.2f, 5.2f, 4.2f, 0f, depotColor, floatArrayOf(0.75f, 0.34f, 0.14f))
            )
        }

        // Watchtowers for iconic landmarks
        val towerCoords = listOf(16f to 18f, -18f to -16f, 0f to -64f, -54f to 4f)
        towerCoords.forEach { (tx, tz) ->
            val ty = terrainHeight(tx, tz)
            obstacles.add(
                WorldObstacle(nextId++, "tower", tx, ty, tz, 1.9f, 9.6f, 1.9f, 0f, floatArrayOf(0.32f, 0.36f, 0.42f), floatArrayOf(0.95f, 0.38f, 0.12f))
            )
        }

        // Tactical cover crates & low compound walls
        val coverRng = Random(mapId.ordinal * 777 + 42)
        for (i in 0 until 28) {
            val cx = coverRng.nextFloat() * 116f - 58f
            val cz = coverRng.nextFloat() * 116f - 58f
            if (hypot(cx, cz) < 8f || isWater(cx, cz) || isOnBridge(cx, cz)) continue
            val cy = terrainHeight(cx, cz)
            if (i % 3 == 0) {
                obstacles.add(
                    WorldObstacle(nextId++, "wall", cx, cy, cz, 3.2f, 1.5f, 0.55f, 0f, depotColor)
                )
            } else {
                obstacles.add(
                    WorldObstacle(nextId++, "crate", cx, cy, cz, 1.15f, 1.35f, 1.15f, 0f, floatArrayOf(0.56f, 0.38f, 0.22f))
                )
            }
        }

        // Forests (pine trees) & boulders
        val treeColor = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.14f, 0.38f, 0.18f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.14f, 0.36f, 0.18f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.32f, 0.38f, 0.20f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.16f, 0.28f, 0.36f)
        }
        for (i in 0 until 46) {
            val tx = coverRng.nextFloat() * 165f - 82.5f
            val tz = coverRng.nextFloat() * 165f - 82.5f
            if (hypot(tx, tz) < 16f || isWater(tx, tz) || isOnBridge(tx, tz)) continue
            if (obstacles.any { hypot(it.x - tx, it.z - tz) < 6.5f }) continue
            val ty = terrainHeight(tx, tz)
            if (i % 4 == 0) {
                obstacles.add(
                    WorldObstacle(nextId++, "rock", tx, ty, tz, 1.8f, 2.0f, 1.6f, 0f, floatArrayOf(0.42f, 0.43f, 0.46f))
                )
            } else {
                obstacles.add(
                    WorldObstacle(nextId++, "tree", tx, ty, tz, 0.75f, 5.4f, 0.75f, 0f, treeColor, floatArrayOf(0.30f, 0.20f, 0.12f))
                )
            }
        }

        // Training range targets when in TRAINING mode
        if (mode == GameMode.TRAINING) {
            val targetDistances = listOf(-14f, -24f, -34f, -44f)
            val offsets = listOf(-10f, 0f, 10f)
            targetDistances.forEach { tz ->
                offsets.forEach { tx ->
                    val ty = terrainHeight(tx, tz)
                    obstacles.add(
                        WorldObstacle(
                            id = nextId++,
                            kind = "target",
                            x = tx,
                            y = ty,
                            z = tz,
                            halfW = 0.85f,
                            height = 2.1f,
                            halfD = 0.3f,
                            colorRgb = floatArrayOf(1.0f, 0.32f, 0.14f),
                            roofRgb = floatArrayOf(0.96f, 0.96f, 0.98f),
                            destructibleHp = 60f,
                        )
                    )
                }
            }
        }

        // Spawn patrol waypoints around roads & landmarks
        patrolWaypoints.addAll(
            listOf(
                0f to 0f, -22f to -8f, -32f to 10f, 22f to -8f, 34f to 12f,
                -18f to -30f, 18f to -34f, 0f to -42f, -24f to 36f, 24f to 36f,
                -42f to -18f, 44f to -18f, 0f to 42f, 0f to -20f,
            )
        )

        // Populate rich randomized battlefield loot
        val lootWeapons = listOf("rudra_ar", "vajra_smg", "agni_shotgun", "drona_dmr")
        val lootCount = if (mode == GameMode.TRAINING) 14 else 32
        for (i in 0 until lootCount) {
            val lx = Random.nextFloat() * 118f - 59f
            val lz = Random.nextFloat() * 118f - 59f
            if (isWater(lx, lz)) continue
            val ly = groundHeightAt(lx, lz)
            val roll = i % 8
            val item = when (roll) {
                0, 1 -> {
                    val wid = lootWeapons[i % lootWeapons.size]
                    val w = EquipmentManager.weaponById(wid)
                    LootItemState(i + 1, EquipmentType.WEAPON, w.name, weaponId = wid, x = lx, y = ly + 0.65f, z = lz)
                }
                2 -> LootItemState(i + 1, EquipmentType.MEDKIT, "Health Kit", amount = 1, x = lx, y = ly + 0.6f, z = lz)
                3 -> LootItemState(i + 1, EquipmentType.SHIELD, "Shield Cell", amount = 1, x = lx, y = ly + 0.6f, z = lz)
                4 -> LootItemState(i + 1, EquipmentType.ENERGY, "Energy Pack", amount = 1, x = lx, y = ly + 0.6f, z = lz)
                5 -> LootItemState(i + 1, EquipmentType.AMMO, "Ammo Crate", amount = 1, x = lx, y = ly + 0.55f, z = lz)
                6 -> {
                    val tier = (i % 3) + 1
                    LootItemState(i + 1, EquipmentType.VEST, "Armor Vest Lv.$tier", tier = tier, x = lx, y = ly + 0.6f, z = lz)
                }
                else -> {
                    val tier = (i % 3) + 1
                    LootItemState(i + 1, EquipmentType.HELMET, "Helmet Lv.$tier", tier = tier, x = lx, y = ly + 0.6f, z = lz)
                }
            }
            lootSpawns.add(item)
        }
    }

    fun getSafeSpawnPoint(radiusMin: Float = 8f, radiusMax: Float = 54f): Pair<Float, Float> {
        repeat(30) {
            val angle = Random.nextFloat() * 6.28318f
            val r = radiusMin + Random.nextFloat() * (radiusMax - radiusMin)
            val x = cos(angle) * r
            val z = sin(angle) * r
            if (!isWater(x, z) && obstacles.none { it.kind != "bridge" && hypot(it.x - x, it.z - z) < it.halfW + 2.2f }) {
                return x to z
            }
        }
        return -8f to 10f
    }
}
