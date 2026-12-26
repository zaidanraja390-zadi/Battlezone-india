package com.example.game.systems

import com.example.game.model.Difficulty
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class CombatantActor(
    val id: Int,
    val name: String,
    val isAlly: Boolean,
    val outfitId: String,
    val skinRgb: FloatArray,
    val hairColor: FloatArray,
    val weaponId: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float = 0f,
    var health: Float = 100f,
    var shield: Float = 20f,
    var alive: Boolean = true,
    var respawnTimer: Float = 0f,
    var animPhase: Float = 0f,
    var moveRatio: Float = 0f,
    var muzzleFlash: Float = 0f,
    var recoilKick: Float = 0f,
    var hitFlash: Float = 0f,
    var fireCooldown: Float = 0.6f,
    var waypointX: Float = 0f,
    var waypointZ: Float = 0f,
    var aiStateTimer: Float = 2f,
    var strafeDir: Float = 1f,
)

class EnemyAI(
    private val mapManager: MapManager,
    private val collisionManager: CollisionManager,
    private val safeArea: SafeAreaManager,
) {
    private val botNames = listOf(
        "Vikram_AI", "Kabir_AI", "Arjun_AI", "Rohan_AI",
        "Ananya_AI", "Diya_AI", "Neha_AI", "Meera_AI",
        "Dev_AI", "Siddharth_AI", "Ishaan_AI", "Tara_AI",
        "Riya_AI", "Karan_AI", "Veer_AI", "Zara_AI",
    )

    fun spawnBots(
        count: Int,
        teamBattle: Boolean,
    ): MutableList<CombatantActor> {
        val list = mutableListOf<CombatantActor>()
        val weaponIds = listOf("rudra_ar", "vajra_smg", "agni_shotgun", "drona_dmr")
        val allyCount = if (teamBattle) 3 else 0
        val spawnMax = (mapManager.halfSize * 0.72f).coerceAtLeast(64f)
        for (i in 0 until count) {
            val isAlly = i < allyCount
            val spawn = mapManager.getSafeSpawnPoint(18f, spawnMax)
            val character = EquipmentManager.characters[i % EquipmentManager.characters.size]
            val outfitId = if (teamBattle) {
                if (isAlly) "vanguard_orange" else "sentinel_blue"
            } else {
                EquipmentManager.outfits[(i + 1) % EquipmentManager.outfits.size].id
            }
            list.add(
                CombatantActor(
                    id = i + 1,
                    name = if (isAlly) "Ally_${character.name}" else botNames[i % botNames.size],
                    isAlly = isAlly,
                    outfitId = outfitId,
                    skinRgb = character.skinRgb,
                    hairColor = character.defaultHairColor,
                    weaponId = weaponIds[i % weaponIds.size],
                    x = spawn.first,
                    y = mapManager.groundHeightAt(spawn.first, spawn.second),
                    z = spawn.second,
                    waypointX = spawn.first,
                    waypointZ = spawn.second,
                )
            )
        }
        return list
    }

    fun updateBot(
        bot: CombatantActor,
        dt: Float,
        difficulty: Difficulty,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        playerAlive: Boolean,
        allBots: List<CombatantActor>,
        zoneEnabled: Boolean,
        onBotShootPlayer: (CombatantActor, Float) -> Unit,
        onBotShootBot: (CombatantActor, CombatantActor, Float) -> Unit,
        onTracer: (Float, Float, Float, Float, Float, Float, Boolean) -> Unit,
    ) {
        if (!bot.alive) return
        bot.fireCooldown = (bot.fireCooldown - dt).coerceAtLeast(0f)
        bot.muzzleFlash = (bot.muzzleFlash - dt).coerceAtLeast(0f)
        bot.recoilKick = (bot.recoilKick - dt * 4f).coerceAtLeast(0f)
        bot.hitFlash = (bot.hitFlash - dt * 4f).coerceAtLeast(0f)
        bot.aiStateTimer -= dt

        // Safe zone damage tick for bots
        if (zoneEnabled && safeArea.isOutside(bot.x, bot.z)) {
            bot.health -= safeArea.damagePerSecond() * dt * 0.7f
            if (bot.health <= 0f) {
                bot.health = 0f
                bot.alive = false
                return
            }
        }

        // Acquire nearest valid enemy target (player or rival bot)
        var targetX = playerX
        var targetY = playerY + 1.15f
        var targetZ = playerZ
        var targetDist = Float.MAX_VALUE
        var targetIsPlayer = false
        var targetBot: CombatantActor? = null

        if (!bot.isAlly && playerAlive) {
            val d = hypot(playerX - bot.x, playerZ - bot.z)
            if (d < 56f && !collisionManager.isBlockedLineOfSight(bot.x, bot.y + 1.4f, bot.z, playerX, playerY + 1.2f, playerZ)) {
                targetDist = d
                targetIsPlayer = true
            }
        }
        for (other in allBots) {
            if (!other.alive || other.id == bot.id || other.isAlly == bot.isAlly) continue
            val d = hypot(other.x - bot.x, other.z - bot.z)
            if (d < targetDist && d < 46f &&
                !collisionManager.isBlockedLineOfSight(bot.x, bot.y + 1.4f, bot.z, other.x, other.y + 1.2f, other.z)
            ) {
                targetDist = d
                targetX = other.x
                targetY = other.y + 1.15f
                targetZ = other.z
                targetIsPlayer = false
                targetBot = other
            }
        }

        val speed = 4.6f * difficulty.speedScale
        var moveGoalX = bot.waypointX
        var moveGoalZ = bot.waypointZ
        var shouldMove = true

        // Priority 1: move toward safe zone if outside or close to edge
        val distToZoneCenter = hypot(bot.x - safeArea.centerX, bot.z - safeArea.centerZ)
        if (zoneEnabled && distToZoneCenter > safeArea.currentRadius * 0.82f) {
            moveGoalX = safeArea.centerX + (Random.nextFloat() * 10f - 5f)
            moveGoalZ = safeArea.centerZ + (Random.nextFloat() * 10f - 5f)
        } else if (targetIsPlayer || targetBot != null) {
            // Engage target: aim, strafe, or retreat if health low
            val dx = targetX - bot.x
            val dz = targetZ - bot.z
            bot.yawDeg = (atan2(-dx, -dz) * (180.0 / PI)).toFloat()

            if (bot.aiStateTimer <= 0f) {
                bot.strafeDir = if (Random.nextBoolean()) 1f else -1f
                bot.aiStateTimer = 1.6f + Random.nextFloat() * 1.4f
            }

            if (bot.health < 28f) {
                // Retreat away from threat
                moveGoalX = bot.x - dx * 0.8f
                moveGoalZ = bot.z - dz * 0.8f
            } else if (targetDist > 16f) {
                moveGoalX = targetX + (dz / targetDist.coerceAtLeast(1f)) * 4f * bot.strafeDir
                moveGoalZ = targetZ - (dx / targetDist.coerceAtLeast(1f)) * 4f * bot.strafeDir
            } else {
                // Tactical strafe around cover distance
                moveGoalX = bot.x + (dz / targetDist.coerceAtLeast(1f)) * 5f * bot.strafeDir
                moveGoalZ = bot.z - (dx / targetDist.coerceAtLeast(1f)) * 5f * bot.strafeDir
            }

            // Fire burst toward target
            if (bot.fireCooldown <= 0f && targetDist < 52f) {
                val weapon = EquipmentManager.weaponById(bot.weaponId)
                bot.fireCooldown = (0.55f + Random.nextFloat() * 0.65f) / difficulty.speedScale
                bot.muzzleFlash = 0.08f
                bot.recoilKick = 0.28f
                val hitChance = (difficulty.accuracy * (1f - targetDist / 78f)).coerceIn(0.12f, 0.88f)
                val hits = Random.nextFloat() < hitChance
                val spreadOffset = if (hits) 0f else (Random.nextFloat() * 3.5f - 1.75f)
                onTracer(bot.x, bot.y + 1.38f, bot.z, targetX + spreadOffset, targetY, targetZ + spreadOffset, bot.isAlly)
                if (hits) {
                    val dmg = (weapon.damage * 0.34f * difficulty.damageScale).coerceAtLeast(4f)
                    if (targetIsPlayer) {
                        onBotShootPlayer(bot, dmg)
                    } else if (targetBot != null) {
                        onBotShootBot(bot, targetBot, dmg)
                    }
                }
            }
        } else {
            // Patrol between landmarks
            if (hypot(bot.waypointX - bot.x, bot.waypointZ - bot.z) < 5f || bot.aiStateTimer <= 0f) {
                val wp = mapManager.patrolWaypoints.randomOrNull() ?: (0f to 0f)
                val bound = (mapManager.halfSize * 0.78f).coerceAtLeast(68f)
                bot.waypointX = (wp.first + Random.nextFloat() * 18f - 9f).coerceIn(-bound, bound)
                bot.waypointZ = (wp.second + Random.nextFloat() * 18f - 9f).coerceIn(-bound, bound)
                bot.aiStateTimer = 5f + Random.nextFloat() * 4f
                moveGoalX = bot.waypointX
                moveGoalZ = bot.waypointZ
            }
        }

        if (shouldMove) {
            val gdx = moveGoalX - bot.x
            val gdz = moveGoalZ - bot.z
            val gd = hypot(gdx, gdz)
            if (gd > 0.8f) {
                val vx = (gdx / gd) * speed
                val vz = (gdz / gd) * speed
                val resolved = collisionManager.resolveHorizontal(bot.x + vx * dt, bot.z + vz * dt, 0.55f)
                bot.x = resolved.first
                bot.z = resolved.second
                bot.y = mapManager.groundHeightAt(bot.x, bot.z)
                bot.moveRatio = 0.82f
                bot.animPhase += dt * 8.5f
                if (!targetIsPlayer && targetBot == null) {
                    bot.yawDeg = (atan2(-gdx, -gdz) * (180.0 / PI)).toFloat()
                }
            } else {
                bot.moveRatio = 0f
                bot.animPhase += dt * 1.5f
            }
        }
    }
}
