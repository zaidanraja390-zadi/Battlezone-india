package com.example.game.systems

import com.example.game.model.Difficulty
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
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
    var lastAttackerId: Int? = null, // -1 = player, >0 = rival bot id
    var lastAttackerTimer: Float = 0f,
    var targetBotId: Int? = null,
    var targetPlayer: Boolean = false,
    var recentFireTimer: Float = 0f, // keeps red gunshot radar ping visible ~1.2s
    var reactionTimer: Float = 0f,   // realistic delay before shooting a newly spotted target
    var kills: Int = 0,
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
        "Aryan_AI", "Nikhil_AI", "Sana_AI", "Aditi_AI",
        "Kunal_AI", "Pranav_AI", "Nisha_AI", "Yash_AI",
        "Shreya_AI", "Tanvi_AI", "Raghav_AI", "Vansh_AI",
        "Aarohi_AI", "Harsh_AI", "Kriti_AI", "Mayank_AI",
        "Sonia_AI", "Dhruv_AI", "Mahi_AI", "Omkar_AI",
        "Sia_AI", "Reyansh_AI", "Komal_AI", "Samar_AI",
    )

    fun spawnBots(
        count: Int,
        teamBattle: Boolean,
    ): MutableList<CombatantActor> {
        val list = mutableListOf<CombatantActor>()
        val weaponIds = listOf("rudra_ar", "vajra_smg", "agni_shotgun", "drona_dmr")
        val allyCount = if (teamBattle) 3 else 0
        val spawnMax = (mapManager.halfSize * 0.80f).coerceAtLeast(68f)
        val pois = mapManager.activePois

        for (i in 0 until count) {
            val isAlly = i < allyCount
            // Cluster some bots near POIs so organic Free Fire-style bot-vs-bot fights break out across the map
            val spawn = if (!teamBattle && pois.isNotEmpty() && i % 3 != 0) {
                val poi = pois[i % pois.size]
                val rx = (poi.x + Random.nextFloat() * 34f - 17f).coerceIn(-spawnMax, spawnMax)
                val rz = (poi.z + Random.nextFloat() * 34f - 17f).coerceIn(-spawnMax, spawnMax)
                val resolved = collisionManager.resolveHorizontal(rx, rz, 0.8f)
                resolved.first to resolved.second
            } else {
                mapManager.getSafeSpawnPoint(18f, spawnMax)
            }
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
                    fireCooldown = 0.5f + Random.nextFloat() * 0.8f,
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
        teamBattle: Boolean,
        onBotShootPlayer: (CombatantActor, Float) -> Unit,
        onBotShootBot: (CombatantActor, CombatantActor, Float) -> Unit,
        onTracer: (Float, Float, Float, Float, Float, Float, Boolean) -> Unit,
    ) {
        if (!bot.alive) return
        bot.fireCooldown = (bot.fireCooldown - dt).coerceAtLeast(0f)
        bot.muzzleFlash = (bot.muzzleFlash - dt).coerceAtLeast(0f)
        bot.recoilKick = (bot.recoilKick - dt * 4f).coerceAtLeast(0f)
        bot.hitFlash = (bot.hitFlash - dt * 4f).coerceAtLeast(0f)
        bot.recentFireTimer = (bot.recentFireTimer - dt).coerceAtLeast(0f)
        bot.reactionTimer = (bot.reactionTimer - dt).coerceAtLeast(0f)
        if (bot.lastAttackerTimer > 0f) {
            bot.lastAttackerTimer -= dt
            if (bot.lastAttackerTimer <= 0f) bot.lastAttackerId = null
        }
        bot.aiStateTimer -= dt

        // Safe zone damage tick for bots
        if (zoneEnabled && safeArea.isOutside(bot.x, bot.z)) {
            bot.health -= safeArea.damagePerSecond() * dt * 0.72f
            if (bot.health <= 0f) {
                bot.health = 0f
                bot.alive = false
                return
            }
        }

        val prevTargetBotId = bot.targetBotId
        val prevTargetPlayer = bot.targetPlayer

        // Free-for-all balanced detection: rival bots are detected at wider range than the player
        // so bots genuinely hunt, duel, and eliminate EACH OTHER across the entire map!
        val botDetectRange = if (mapManager.activeMap.isBigMap) 88f else 72f
        val playerDetectRange = 52f

        var targetX = 0f
        var targetY = 0f
        var targetZ = 0f
        var targetScore = Float.MAX_VALUE
        var targetDist = Float.MAX_VALUE
        var targetIsPlayer = false
        var targetBot: CombatantActor? = null

        // In free-for-all (SURVIVAL/OFFLINE), every other bot is an enemy!
        // In TEAM_BATTLE, bots only shoot opposing team members.
        for (other in allBots) {
            if (!other.alive || other.id == bot.id) continue
            if (teamBattle && other.isAlly == bot.isAlly) continue
            val d = hypot(other.x - bot.x, other.z - bot.z)
            if (d > botDetectRange) continue
            if (collisionManager.isBlockedLineOfSight(bot.x, bot.y + 1.4f, bot.z, other.x, other.y + 1.2f, other.z)) continue

            // Score favors closer bots, retaliation against whoever shot this bot, and sticking to an active duel
            var score = d * 0.85f
            if (other.id == bot.lastAttackerId) score -= 24f
            if (other.id == prevTargetBotId) score -= 14f
            if (score < targetScore) {
                targetScore = score
                targetDist = d
                targetX = other.x
                targetY = other.y + 1.15f
                targetZ = other.z
                targetIsPlayer = false
                targetBot = other
            }
        }

        // Evaluate player as one possible target (NOT always priority #1!)
        if (!bot.isAlly && playerAlive) {
            val d = hypot(playerX - bot.x, playerZ - bot.z)
            val playerThreatened = bot.lastAttackerId == -1
            if ((d < playerDetectRange || playerThreatened) &&
                !collisionManager.isBlockedLineOfSight(bot.x, bot.y + 1.4f, bot.z, playerX, playerY + 1.2f, playerZ)
            ) {
                var pScore = d * 1.12f // slight preference to fight nearby bots unless player is close or attacked first
                if (playerThreatened) pScore -= 28f
                if (d < 18f) pScore -= 16f
                if (prevTargetPlayer && targetBot == null) pScore -= 8f
                if (pScore < targetScore) {
                    targetScore = pScore
                    targetDist = d
                    targetX = playerX
                    targetY = playerY + 1.15f
                    targetZ = playerZ
                    targetIsPlayer = true
                    targetBot = null
                }
            }
        }

        // Track target switch to apply brief realistic reaction time before opening fire
        val switchedToPlayer = targetIsPlayer && !prevTargetPlayer
        val switchedToNewBot = targetBot != null && targetBot.id != prevTargetBotId
        if (switchedToPlayer || switchedToNewBot) {
            bot.reactionTimer = if (targetIsPlayer) 0.42f + Random.nextFloat() * 0.35f else 0.18f + Random.nextFloat() * 0.25f
        }
        bot.targetPlayer = targetIsPlayer
        bot.targetBotId = targetBot?.id

        val speed = (if (targetBot != null || targetIsPlayer) 5.0f else 4.8f) * difficulty.speedScale
        var moveGoalX = bot.waypointX
        var moveGoalZ = bot.waypointZ

        // Priority 1: rotate inward if outside or near edge of shrinking safe zone
        val distToZoneCenter = hypot(bot.x - safeArea.centerX, bot.z - safeArea.centerZ)
        if (zoneEnabled && distToZoneCenter > safeArea.currentRadius * 0.80f) {
            moveGoalX = safeArea.centerX + (Random.nextFloat() * 14f - 7f)
            moveGoalZ = safeArea.centerZ + (Random.nextFloat() * 14f - 7f)
        } else if (targetIsPlayer || targetBot != null) {
            // Engage target: aim directly, strafe tactically, or retreat at low HP
            val dx = targetX - bot.x
            val dz = targetZ - bot.z
            bot.yawDeg = (atan2(-dx, -dz) * (180.0 / PI)).toFloat()

            if (bot.aiStateTimer <= 0f) {
                bot.strafeDir = if (Random.nextBoolean()) 1f else -1f
                bot.aiStateTimer = 1.4f + Random.nextFloat() * 1.4f
            }

            if (bot.health < 26f) {
                moveGoalX = bot.x - dx * 0.85f
                moveGoalZ = bot.z - dz * 0.85f
            } else if (targetDist > 18f) {
                moveGoalX = targetX + (dz / targetDist.coerceAtLeast(1f)) * 5f * bot.strafeDir
                moveGoalZ = targetZ - (dx / targetDist.coerceAtLeast(1f)) * 5f * bot.strafeDir
            } else {
                moveGoalX = bot.x + (dz / targetDist.coerceAtLeast(1f)) * 5.5f * bot.strafeDir
                moveGoalZ = bot.z - (dx / targetDist.coerceAtLeast(1f)) * 5.5f * bot.strafeDir
            }

            // Fire burst toward active target (player OR rival bot!)
            if (bot.fireCooldown <= 0f && bot.reactionTimer <= 0f && targetDist < botDetectRange) {
                val weapon = EquipmentManager.weaponById(bot.weaponId)
                bot.fireCooldown = if (targetIsPlayer) {
                    (0.72f + Random.nextFloat() * 0.68f) / difficulty.speedScale
                } else {
                    (0.48f + Random.nextFloat() * 0.56f) / difficulty.speedScale
                }
                bot.muzzleFlash = 0.08f
                bot.recoilKick = 0.28f
                bot.recentFireTimer = 1.25f

                val hitChance = if (targetIsPlayer) {
                    (difficulty.accuracy * (1f - targetDist / 74f)).coerceIn(0.10f, 0.72f)
                } else {
                    // Healthy bot-vs-bot duels that reliably finish within a few bursts
                    (0.56f * (1f - targetDist / (botDetectRange + 16f))).coerceIn(0.24f, 0.76f)
                }
                val hits = Random.nextFloat() < hitChance
                val spreadOffset = if (hits) 0f else (Random.nextFloat() * 3.8f - 1.9f)
                onTracer(bot.x, bot.y + 1.38f, bot.z, targetX + spreadOffset, targetY, targetZ + spreadOffset, bot.isAlly)
                if (hits) {
                    val dmg = if (targetIsPlayer) {
                        (weapon.damage * 0.28f * difficulty.damageScale).coerceAtLeast(3f)
                    } else {
                        (weapon.damage * 0.52f).coerceAtLeast(9f)
                    }
                    if (targetIsPlayer) {
                        onBotShootPlayer(bot, dmg)
                    } else if (targetBot != null) {
                        onBotShootBot(bot, targetBot, dmg)
                    }
                }
            }
        } else {
            // Roam toward nearest alive rival bot (to spark organic map-wide skirmishes) OR named POI landmark
            if (hypot(bot.waypointX - bot.x, bot.waypointZ - bot.z) < 6f || bot.aiStateTimer <= 0f) {
                var nearestEnemy: CombatantActor? = null
                var bestD = Float.MAX_VALUE
                for (other in allBots) {
                    if (!other.alive || other.id == bot.id) continue
                    if (teamBattle && other.isAlly == bot.isAlly) continue
                    val d = hypot(other.x - bot.x, other.z - bot.z)
                    if (d < bestD) {
                        bestD = d
                        nearestEnemy = other
                    }
                }
                val bound = (mapManager.halfSize * 0.80f).coerceAtLeast(68f)
                if (nearestEnemy != null && Random.nextFloat() < 0.72f) {
                    bot.waypointX = (nearestEnemy.x + Random.nextFloat() * 14f - 7f).coerceIn(-bound, bound)
                    bot.waypointZ = (nearestEnemy.z + Random.nextFloat() * 14f - 7f).coerceIn(-bound, bound)
                    bot.aiStateTimer = 3.6f + Random.nextFloat() * 2.5f
                } else {
                    val wp = mapManager.patrolWaypoints.randomOrNull() ?: (0f to 0f)
                    bot.waypointX = (wp.first + Random.nextFloat() * 20f - 10f).coerceIn(-bound, bound)
                    bot.waypointZ = (wp.second + Random.nextFloat() * 20f - 10f).coerceIn(-bound, bound)
                    bot.aiStateTimer = 4.5f + Random.nextFloat() * 3.5f
                }
                moveGoalX = bot.waypointX
                moveGoalZ = bot.waypointZ
            }
        }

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
