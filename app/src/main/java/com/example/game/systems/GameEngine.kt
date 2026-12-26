package com.example.game.systems

import com.example.game.model.BattleMapId
import com.example.game.model.Difficulty
import com.example.game.model.GameMode
import com.example.game.model.HUDState
import com.example.game.model.KillFeedEntry
import com.example.game.model.LootItemState
import com.example.game.model.MiniMapBlip
import com.example.game.model.TimeOfDay
import com.example.game.model.WorldObstacle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class TracerEffect(
    var active: Boolean = false,
    var x1: Float = 0f, var y1: Float = 0f, var z1: Float = 0f,
    var x2: Float = 0f, var y2: Float = 0f, var z2: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.08f,
    var isBlue: Boolean = false,
)

data class ParticleEffect(
    var active: Boolean = false,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var r: Float = 1f, var g: Float = 0.5f, var b: Float = 0.1f,
)

class GameEngine(
    val settingsManager: SettingsManager,
    val profileManager: ProfileManager,
    val audioManager: AudioManager,
) {
    val mapManager = MapManager()
    val collisionManager = CollisionManager(mapManager)
    val healthManager = HealthManager()
    val inventoryManager = InventoryManager()
    val safeAreaManager = SafeAreaManager()
    val playerController = PlayerController(mapManager, collisionManager)
    val cameraController = CameraController()
    val enemyAI = EnemyAI(mapManager, collisionManager, safeAreaManager)
    val matchManager = MatchManager()

    var difficulty: Difficulty = Difficulty.MEDIUM
    var activeTimeOfDay: TimeOfDay = TimeOfDay.DAY
    var isPaused: Boolean = false
        private set
    var bots: MutableList<CombatantActor> = mutableListOf()

    // Object-pooled tracers & particles for mobile-friendly GC-free rendering
    val tracers = Array(28) { TracerEffect() }
    val particles = Array(64) { ParticleEffect() }

    private val killFeed = mutableListOf<KillFeedEntry>()
    private var nextFeedId = 1

    // Real-time touch input state written by UI layer
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f
    @Volatile var firePressed: Boolean = false

    private var fireCooldown = 0f
    private var isReloading = false
    private var reloadTimer = 0f
    private var reloadDuration = 1.6f
    private var weaponSwitchTimer = 0f
    private val weaponSwitchDuration = 0.36f
    val isReloadingForRender: Boolean get() = isReloading
    val weaponSwitchProgressForRender: Float
        get() = if (weaponSwitchTimer > 0f) (weaponSwitchTimer / weaponSwitchDuration).coerceIn(0f, 1f) else 0f
    private var hitMarkerAlpha = 0f
    private var hitMarkerKill = false
    private var hitMarkerHeadshot = false
    private var notificationText: String? = null
    private var notificationTimer = 0f
    private var streakBanner: String? = null
    private var streakTimer = 0f
    private var headshots = 0
    private var shieldWallCount = 3
    private var nextWallId = 9000
    private var supplyDropSpawned = false
    var supplyDropActive = false
    var supplyDropX = 0f
    var supplyDropY = 48f
    var supplyDropZ = 0f
    var supplyDropLanded = false
    var supplyDropClaimed = false
    private var hudPushAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var respawnTimer = 0f
    private var matchResultRecorded = false
    var matchTimeForRender: Float = 0f

    private val _hudState = MutableStateFlow(HUDState())
    val hudState: StateFlow<HUDState> = _hudState.asStateFlow()

    val stateLock = Any()

    fun startMatch(
        mode: GameMode,
        mapId: BattleMapId,
        selectedDifficulty: Difficulty,
        timeOfDay: TimeOfDay,
    ) {
        synchronized(stateLock) {
            difficulty = selectedDifficulty
            activeTimeOfDay = timeOfDay
            isPaused = false
            matchResultRecorded = false
            matchTimeForRender = 0f
            mapManager.loadMap(mapId, mode)
            matchManager.reset(mode, mapId)
            val zoneEnabled = mode == GameMode.SURVIVAL || mode == GameMode.OFFLINE
            safeAreaManager.reset(zoneEnabled, mapManager.halfSize)
            healthManager.reset(if (mode == GameMode.TRAINING) 100f else 25f)
            val chosenWeapon = profileManager.profile.value.customization.equippedWeaponId
            inventoryManager.reset(chosenWeapon, mode == GameMode.TRAINING)

            val skyDrop = mode == GameMode.SURVIVAL || mode == GameMode.OFFLINE
            val spawnMax = if (mapId.isBigMap) 95f else 36f
            val spawn = if (mode == GameMode.TRAINING) (0f to 6f) else mapManager.getSafeSpawnPoint(12f, spawnMax)
            playerController.spawnAt(spawn.first, spawn.second, skyDrop = skyDrop)
            cameraController.reset(0f)

            val botCount = when (mode) {
                GameMode.TRAINING -> 0
                GameMode.TEAM_BATTLE -> 7 // 3 allies + 4 enemies
                else -> difficulty.enemyCount
            }
            bots = enemyAI.spawnBots(botCount, mode == GameMode.TEAM_BATTLE)
            tracers.forEach { it.active = false }
            particles.forEach { it.active = false }
            killFeed.clear()
            fireCooldown = 0f
            isReloading = false
            reloadTimer = 0f
            weaponSwitchTimer = 0f
            hitMarkerAlpha = 0f
            hitMarkerHeadshot = false
            streakBanner = null
            streakTimer = 0f
            headshots = 0
            shieldWallCount = if (mode == GameMode.TRAINING) 9 else 3
            supplyDropSpawned = false
            supplyDropActive = false
            supplyDropLanded = false
            supplyDropClaimed = false
            respawnTimer = 0f
            showBanner(
                when (mode) {
                    GameMode.TRAINING -> "Target Range Ready — Aim & Fire!"
                    GameMode.TEAM_BATTLE -> "Team Battle — First Squad to 15!"
                    else -> "AIRDROP! Steer Parachute & Land Near Loot!"
                }
            )
            audioManager.setGameplayAmbience(true)
            pushHudSnapshot()
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsAccum = 0f
            fpsFrames = 0
        }

        synchronized(stateLock) {
            if (isPaused || matchManager.finished) return
            matchTimeForRender += dt
            matchManager.elapsedSeconds += dt

            val zoneEnabled = matchManager.mode == GameMode.SURVIVAL || matchManager.mode == GameMode.OFFLINE
            safeAreaManager.update(dt, zoneEnabled)

            // Update particles & tracers
            for (tr in tracers) {
                if (!tr.active) continue
                tr.life -= dt
                if (tr.life <= 0f) tr.active = false
            }
            for (pt in particles) {
                if (!pt.active) continue
                pt.life -= dt
                if (pt.life <= 0f) {
                    pt.active = false
                } else {
                    pt.vy -= 12f * dt
                    pt.x += pt.vx * dt
                    pt.y += pt.vy * dt
                    pt.z += pt.vz * dt
                }
            }

            // Decay target flashes & respawn knocked targets in Training
            for (ob in mapManager.obstacles) {
                if (ob.hitFlash > 0f) ob.hitFlash = (ob.hitFlash - dt * 5f).coerceAtLeast(0f)
                if (ob.kind == "target" && ob.destructibleHp <= 0f) {
                    ob.destructibleHp = 60f
                }
            }

            hitMarkerAlpha = (hitMarkerAlpha - dt * 3.8f).coerceAtLeast(0f)
            if (streakTimer > 0f) {
                streakTimer -= dt
                if (streakTimer <= 0f) streakBanner = null
            }
            if (notificationTimer > 0f) {
                notificationTimer -= dt
                if (notificationTimer <= 0f) notificationText = null
            }

            // Spawn red-smoke Supply Airdrop inside safe zone 10s into Survival/Offline matches
            if (zoneEnabled && !supplyDropSpawned && matchManager.elapsedSeconds > 10f) {
                supplyDropSpawned = true
                supplyDropActive = true
                supplyDropLanded = false
                supplyDropClaimed = false
                supplyDropX = safeAreaManager.centerX + (Random.nextFloat() * 14f - 7f)
                supplyDropZ = safeAreaManager.centerZ + (Random.nextFloat() * 14f - 7f)
                supplyDropY = mapManager.groundHeightAt(supplyDropX, supplyDropZ) + 46f
                showBanner("AIRDROP INCOMING — Follow the Red Smoke!")
                audioManager.playNotification()
            }
            if (supplyDropActive && !supplyDropLanded) {
                supplyDropY -= dt * 8.5f
                val gy = mapManager.groundHeightAt(supplyDropX, supplyDropZ)
                if (supplyDropY <= gy) {
                    supplyDropY = gy
                    supplyDropLanded = true
                    spawnImpactParticles(supplyDropX, supplyDropY + 0.6f, supplyDropZ, false)
                }
            }
            if (supplyDropActive && supplyDropLanded && !supplyDropClaimed &&
                hypot(supplyDropX - playerController.x, supplyDropZ - playerController.z) < 3.4f
            ) {
                supplyDropClaimed = true
                supplyDropActive = false
                healthManager.vestTier = 3
                healthManager.helmetTier = 3
                healthManager.shield = 100f
                healthManager.health = 100f
                inventoryManager.medkitCount += 2
                shieldWallCount += 2
                matchManager.lootCollected += 2
                matchManager.score += 180
                val dmr = EquipmentManager.weaponById("drona_dmr")
                if (inventoryManager.weaponSlots.none { it.id == dmr.id }) {
                    inventoryManager.weaponSlots[0] = dmr
                    inventoryManager.magAmmo[dmr.id] = dmr.magSize
                    inventoryManager.reserveAmmo[dmr.id] = dmr.magSize * 4
                }
                audioManager.playKill()
                showStreak("AIRDROP SECURED! LV.3 GEAR!")
            }

            for (i in killFeed.indices) {
                killFeed[i] = killFeed[i].copy(remainingTime = killFeed[i].remainingTime - dt)
            }
            killFeed.removeAll { it.remainingTime <= 0f }

            // Handle Team Battle respawn
            if (respawnTimer > 0f) {
                respawnTimer -= dt
                if (respawnTimer <= 0f) {
                    val sp = mapManager.getSafeSpawnPoint(10f, 36f)
                    playerController.spawnAt(sp.first, sp.second)
                    healthManager.reset(40f)
                    showBanner("Respawned!")
                }
                pushHudSnapshot()
                return
            }

            // Player movement & camera
            val moving = hypot(moveInputX, moveInputY) > 0.1f
            if (moving && healthManager.isHealing && healthManager.healProgress() > 0.05f && playerController.isSprinting) {
                healthManager.cancelHeal()
            }
            playerController.update(
                dt = dt,
                moveX = moveInputX,
                moveY = moveInputY,
                cameraYawDeg = cameraController.yawDeg,
                energy = healthManager.energy,
                onStep = { audioManager.playStep() },
                onLanded = {
                    spawnImpactParticles(playerController.x, playerController.y + 0.2f, playerController.z, false)
                    audioManager.vibrateShort(28L)
                    showBanner("LANDED! Grab Loot & Eliminate Opponents!")
                },
            )
            cameraController.update(
                dt = dt,
                targetX = playerController.x,
                targetY = playerController.y,
                targetZ = playerController.z,
                isAiming = playerController.isAiming,
                isCrouching = playerController.isCrouching,
                aimFov = inventoryManager.activeWeapon().zoomFov,
                mapManager = mapManager,
            )

            // Health, stamina, safe zone bleed
            if (healthManager.tick(dt, playerController.isSprinting, moving)) {
                audioManager.playHeal()
                showBanner("Restored!")
            }
            val outsideZone = zoneEnabled && !playerController.isParachuting && safeAreaManager.isOutside(playerController.x, playerController.z)
            if (outsideZone) {
                healthManager.applyDamage(safeAreaManager.damagePerSecond() * dt, ignoreArmor = true)
            }

            // Auto-pickup ammo/meds lightly only via Interact button? Better: show prompt & allow auto-loot on very close walk-over (<1.45m) OR Interact tap!
            val nearby = findNearbyLoot(3.2f)
            if (nearby != null && hypot(nearby.x - playerController.x, nearby.z - playerController.z) < 1.35f) {
                collectLootInternal(nearby)
            }

            // Weapon reload, switch transition & shooting
            fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
            weaponSwitchTimer = (weaponSwitchTimer - dt).coerceAtLeast(0f)
            if (isReloading) {
                reloadTimer += dt
                if (reloadTimer >= reloadDuration) {
                    isReloading = false
                    reloadTimer = 0f
                    inventoryManager.finishReload()
                }
            } else if (firePressed && fireCooldown <= 0f) {
                firePlayerWeapon()
            }

            // Update AI combatants
            val playerAlive = healthManager.health > 0f && respawnTimer <= 0f
            for (bot in bots) {
                if (!bot.alive) {
                    if (matchManager.mode == GameMode.TEAM_BATTLE) {
                        bot.respawnTimer -= dt
                        if (bot.respawnTimer <= 0f) {
                            val sp = mapManager.getSafeSpawnPoint(18f, 60f)
                            bot.x = sp.first
                            bot.z = sp.second
                            bot.y = mapManager.groundHeightAt(sp.first, sp.second)
                            bot.health = 100f
                            bot.shield = 20f
                            bot.alive = true
                        }
                    }
                    continue
                }
                enemyAI.updateBot(
                    bot = bot,
                    dt = dt,
                    difficulty = difficulty,
                    playerX = playerController.x,
                    playerY = playerController.y,
                    playerZ = playerController.z,
                    playerAlive = playerAlive,
                    allBots = bots,
                    zoneEnabled = zoneEnabled,
                    teamBattle = matchManager.mode == GameMode.TEAM_BATTLE,
                    onBotShootPlayer = { _, dmg ->
                        if (matchManager.mode != GameMode.TRAINING) {
                            healthManager.applyDamage(dmg)
                            audioManager.vibrateShort(35L)
                            cameraController.addShake(0.18f, 0.1f)
                        }
                    },
                    onBotShootBot = { attacker, victim, dmg ->
                        victim.health -= dmg
                        victim.hitFlash = 1f
                        victim.lastAttackerId = attacker.id
                        victim.lastAttackerTimer = 6.0f
                        if (victim.health <= 0f) {
                            victim.alive = false
                            victim.health = 0f
                            attacker.kills++
                            if (matchManager.mode == GameMode.TEAM_BATTLE) {
                                victim.respawnTimer = 4f
                                if (attacker.isAlly) matchManager.teamOrangeScore++ else matchManager.teamBlueScore++
                            }
                            val wName = EquipmentManager.weaponById(attacker.weaponId).name
                            pushFeed("${attacker.name} [$wName] ${victim.name}", false)
                        }
                    },
                    onTracer = { x1, y1, z1, x2, y2, z2, blue ->
                        spawnTracer(x1, y1, z1, x2, y2, z2, blue)
                    },
                )
            }

            // Check match end conditions
            evaluateMatchEnd()

            hudPushAccum += dt
            if (hudPushAccum >= 0.05f) {
                hudPushAccum = 0f
                pushHudSnapshot()
            }
        }
    }

    private fun firePlayerWeapon() {
        if (playerController.isParachuting) return
        val weapon = inventoryManager.activeWeapon()
        if (!inventoryManager.consumeBullet(matchManager.mode == GameMode.TRAINING)) {
            startReload()
            return
        }
        fireCooldown = 1f / weapon.fireRate
        playerController.recoilKick = 0.42f
        playerController.muzzleFlashTimer = 0.07f
        audioManager.playShot(weapon.id)
        audioManager.vibrateShort(18L)
        cameraController.addShake(if (weapon.id == "agni_shotgun") 0.24f else 0.09f, 0.07f)

        val level = profileManager.profile.value.weaponLevels[weapon.id] ?: 1
        val dmgPerPellet = EquipmentManager.upgradedDamage(weapon, level)

        val muzzleX = playerController.x
        val muzzleY = playerController.y + if (playerController.isCrouching) 1.08f else 1.44f
        val muzzleZ = playerController.z

        val ox = cameraController.eyeX
        val oy = cameraController.eyeY
        val oz = cameraController.eyeZ

        repeat(weapon.pellets) {
            val spreadScale = if (playerController.isAiming) 0.36f else 0.92f
            val sx = (Random.nextFloat() * 2f - 1f) * weapon.spread * spreadScale
            val sy = (Random.nextFloat() * 2f - 1f) * weapon.spread * spreadScale
            val sz = (Random.nextFloat() * 2f - 1f) * weapon.spread * spreadScale
            var dx = cameraController.forwardX + sx
            var dy = cameraController.forwardY + sy
            var dz = cameraController.forwardZ + sz
            val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
            dx /= len; dy /= len; dz /= len

            var bestDist = weapon.range
            var hitBot: CombatantActor? = null
            var isHeadshot = false
            for (bot in bots) {
                if (!bot.alive || bot.isAlly) continue
                // Check critical headshot sphere first
                val tHead = collisionManager.rayHitSphere(
                    ox, oy, oz, dx, dy, dz,
                    bot.x, bot.y + 1.62f, bot.z, 0.44f, bestDist,
                )
                if (tHead != null && tHead < bestDist) {
                    bestDist = tHead
                    hitBot = bot
                    isHeadshot = true
                } else {
                    val tBody = collisionManager.rayHitSphere(
                        ox, oy, oz, dx, dy, dz,
                        bot.x, bot.y + 0.98f, bot.z, 0.92f, bestDist,
                    )
                    if (tBody != null && tBody < bestDist) {
                        bestDist = tBody
                        hitBot = bot
                        isHeadshot = false
                    }
                }
            }

            val obHit = collisionManager.rayHitObstacle(ox, oy, oz, dx, dy, dz, bestDist)
            if (obHit != null && obHit.second < bestDist) {
                bestDist = obHit.second
                hitBot = null
                val ob = obHit.first
                val hx = ox + dx * bestDist
                val hy = oy + dy * bestDist
                val hz = oz + dz * bestDist
                spawnTracer(muzzleX, muzzleY, muzzleZ, hx, hy, hz, ob.kind == "energy_wall")
                spawnImpactParticles(hx, hy, hz, ob.kind == "target")
                if (ob.kind == "target") {
                    ob.hitFlash = 1f
                    ob.destructibleHp -= dmgPerPellet
                    matchManager.targetsHit++
                    matchManager.score += 50
                    hitMarkerAlpha = 1f
                    hitMarkerKill = ob.destructibleHp <= 0f
                    hitMarkerHeadshot = false
                    audioManager.playHit()
                }
            } else if (hitBot != null) {
                val hx = ox + dx * bestDist
                val hy = oy + dy * bestDist
                val hz = oz + dz * bestDist
                val dealt = if (isHeadshot) dmgPerPellet * 2.0f else dmgPerPellet
                spawnTracer(muzzleX, muzzleY, muzzleZ, hx, hy, hz, false)
                spawnImpactParticles(hx, hy, hz, true)
                hitBot.hitFlash = 1f
                hitBot.lastAttackerId = -1
                hitBot.lastAttackerTimer = 6.5f
                hitBot.health -= dealt
                matchManager.damageDealt += dealt.toInt()
                hitMarkerAlpha = 1f
                hitMarkerHeadshot = isHeadshot
                if (isHeadshot) headshots++
                if (hitBot.health <= 0f) {
                    hitBot.health = 0f
                    hitBot.alive = false
                    hitMarkerKill = true
                    matchManager.eliminations++
                    matchManager.score += if (isHeadshot) 220 else 130
                    if (matchManager.mode == GameMode.TEAM_BATTLE) {
                        hitBot.respawnTimer = 4f
                        matchManager.teamOrangeScore++
                    }
                    audioManager.playKill()
                    val tag = if (isHeadshot) "HEADSHOT! " else ""
                    pushFeed("${tag}You eliminated ${hitBot.name}", true)
                    showStreak(streakNameFor(matchManager.eliminations, isHeadshot))
                } else {
                    hitMarkerKill = false
                    audioManager.playHit()
                    if (isHeadshot) showStreak("HEADSHOT! +${dealt.toInt()}")
                }
            } else {
                val hx = ox + dx * weapon.range
                val hy = oy + dy * weapon.range
                val hz = oz + dz * weapon.range
                spawnTracer(muzzleX, muzzleY, muzzleZ, hx, hy, hz, false)
            }
        }
    }

    private fun evaluateMatchEnd() {
        val aliveEnemies = bots.count { it.alive && !it.isAlly }
        when (matchManager.mode) {
            GameMode.TRAINING -> {
                // Free play until player chooses to exit
            }
            GameMode.TEAM_BATTLE -> {
                if (healthManager.health <= 0f && respawnTimer <= 0f) {
                    matchManager.teamBlueScore++
                    respawnTimer = 2.5f
                    pushFeed("You were downed — respawning...", true)
                }
                if (matchManager.teamOrangeScore >= 15 || matchManager.teamBlueScore >= 15 ||
                    matchManager.elapsedSeconds >= matchManager.timeLimitSeconds
                ) {
                    finishMatch(matchManager.teamOrangeScore >= matchManager.teamBlueScore, 1)
                }
            }
            GameMode.SURVIVAL, GameMode.OFFLINE -> {
                if (healthManager.health <= 0f) {
                    finishMatch(false, aliveEnemies + 1)
                } else if (aliveEnemies == 0 && bots.isNotEmpty()) {
                    finishMatch(true, 1)
                } else if (matchManager.elapsedSeconds >= matchManager.timeLimitSeconds) {
                    finishMatch(healthManager.health > 0f, aliveEnemies + 1)
                }
            }
        }
    }

    private fun finishMatch(victory: Boolean, placement: Int) {
        if (matchResultRecorded) return
        matchResultRecorded = true
        matchManager.finished = true
        matchManager.victory = victory
        firePressed = false
        moveInputX = 0f
        moveInputY = 0f
        audioManager.setGameplayAmbience(false)
        if (victory) audioManager.playVictory() else audioManager.playDefeat()
        val total = bots.size + 1
        val tempSummary = matchManager.buildSummary(placement, total, victory, false, profileManager.profile.value.level)
        val (leveledUp, newLevel) = profileManager.recordMatchResult(tempSummary)
        val finalSummary = tempSummary.copy(leveledUp = leveledUp, newLevel = newLevel)
        _hudState.value = _hudState.value.copy(
            matchFinished = true,
            matchVictory = victory,
            resultSummary = finalSummary,
        )
    }

    fun exitTrainingAndFinish() {
        synchronized(stateLock) {
            finishMatch(true, 1)
        }
    }

    fun onLookDrag(dx: Float, dy: Float) {
        val sens = if (playerController.isAiming) {
            settingsManager.settings.value.aimSensitivity
        } else {
            settingsManager.settings.value.cameraSensitivity
        }
        cameraController.applyLookDelta(dx, dy, sens)
    }

    fun toggleJump() {
        synchronized(stateLock) {
            playerController.jump()
            audioManager.playJump()
        }
    }

    fun toggleCrouch() {
        synchronized(stateLock) {
            playerController.isCrouching = !playerController.isCrouching
            if (playerController.isCrouching) playerController.isSprinting = false
            audioManager.playClick()
        }
    }

    fun toggleSprint() {
        synchronized(stateLock) {
            playerController.isSprinting = !playerController.isSprinting
            if (playerController.isSprinting) playerController.isCrouching = false
            audioManager.playClick()
        }
    }

    fun toggleAim() {
        synchronized(stateLock) {
            playerController.isAiming = !playerController.isAiming
            audioManager.playClick()
        }
    }

    fun startReload() {
        synchronized(stateLock) {
            if (isReloading) return
            val w = inventoryManager.activeWeapon()
            if (inventoryManager.currentMag() >= w.magSize) return
            if (inventoryManager.currentReserve() <= 0) {
                showBanner("No reserve ammo!")
                return
            }
            isReloading = true
            reloadTimer = 0f
            reloadDuration = w.reloadTime
            audioManager.playReload()
        }
    }

    fun switchWeapon(slot: Int? = null) {
        synchronized(stateLock) {
            isReloading = false
            weaponSwitchTimer = weaponSwitchDuration
            val w = inventoryManager.switchWeapon(slot)
            showBanner("Equipped ${w.name}")
            audioManager.playClick()
        }
    }

    fun useHealKit() {
        synchronized(stateLock) {
            if (inventoryManager.medkitCount <= 0) {
                showBanner("No Health Kits left")
                return
            }
            if (healthManager.startHeal(hpRestore = 50f, duration = 1.6f)) {
                inventoryManager.medkitCount--
                showBanner("Applying Health Kit...")
                audioManager.playClick()
            }
        }
    }

    fun useShieldCell() {
        synchronized(stateLock) {
            if (inventoryManager.shieldCellCount <= 0) {
                showBanner("No Shield Cells left")
                return
            }
            if (healthManager.startHeal(hpRestore = 0f, shieldRestore = 45f, duration = 1.4f)) {
                inventoryManager.shieldCellCount--
                showBanner("Charging Shield...")
                audioManager.playClick()
            }
        }
    }

    fun useEnergyPack() {
        synchronized(stateLock) {
            if (inventoryManager.energyPackCount <= 0) {
                showBanner("No Energy Packs left")
                return
            }
            inventoryManager.energyPackCount--
            healthManager.energy = 100f
            healthManager.health = (healthManager.health + 15f).coerceAtMost(healthManager.maxHealth)
            audioManager.playHeal()
            showBanner("Energy Restored +15 HP")
        }
    }

    fun interactPickup() {
        synchronized(stateLock) {
            val loot = findNearbyLoot(4.2f)
            if (loot != null) {
                collectLootInternal(loot)
            } else {
                showBanner("No supplies nearby")
            }
        }
    }

    fun deployShieldWall() {
        synchronized(stateLock) {
            if (playerController.isParachuting) return
            if (shieldWallCount <= 0) {
                showBanner("No Energy Walls left!")
                return
            }
            shieldWallCount--
            val yawRad = playerController.yawDeg * (PI / 180.0).toFloat()
            val wx = playerController.x - sin(yawRad) * 2.8f
            val wz = playerController.z - cos(yawRad) * 2.8f
            val wy = mapManager.groundHeightAt(wx, wz)
            val faceAlongZ = kotlin.math.abs(sin(yawRad)) > 0.7f
            mapManager.obstacles.add(
                WorldObstacle(
                    id = nextWallId++,
                    kind = "energy_wall",
                    x = wx,
                    y = wy,
                    z = wz,
                    halfW = if (faceAlongZ) 0.35f else 2.6f,
                    height = 2.4f,
                    halfD = if (faceAlongZ) 2.6f else 0.35f,
                    colorRgb = floatArrayOf(0.0f, 0.78f, 1.0f),
                    roofRgb = floatArrayOf(0.55f, 0.96f, 1.0f),
                    destructibleHp = 180f,
                )
            )
            spawnImpactParticles(wx, wy + 1.1f, wz, false)
            audioManager.playPickup()
            audioManager.vibrateShort(30L)
            showBanner("ENERGY WALL DEPLOYED!")
        }
    }

    fun toggleFastDive() {
        synchronized(stateLock) {
            if (playerController.isParachuting) {
                playerController.fastDive = !playerController.fastDive
                audioManager.playClick()
            }
        }
    }

    private fun streakNameFor(elims: Int, headshot: Boolean): String = when {
        elims == 1 && headshot -> "FIRST BLOOD • HEADSHOT!"
        elims == 1 -> "FIRST BLOOD!"
        elims == 2 -> "DOUBLE KILL!"
        elims == 3 -> "TRIPLE KILL!"
        elims == 4 -> "QUADRA KILL!"
        elims >= 5 -> "RAMPAGE! x$elims"
        headshot -> "HEADSHOT ELIMINATION!"
        else -> "ELIMINATED!"
    }

    private fun showStreak(text: String) {
        streakBanner = text
        streakTimer = 2.2f
    }

    fun setPaused(paused: Boolean) {
        synchronized(stateLock) {
            isPaused = paused
            firePressed = false
            moveInputX = 0f
            moveInputY = 0f
            pushHudSnapshot()
        }
    }

    private fun findNearbyLoot(maxDist: Float): LootItemState? {
        var best: LootItemState? = null
        var bestD = maxDist
        for (l in mapManager.lootSpawns) {
            if (l.collected) continue
            val d = hypot(l.x - playerController.x, l.z - playerController.z)
            if (d < bestD) {
                bestD = d
                best = l
            }
        }
        return best
    }

    private fun collectLootInternal(loot: LootItemState) {
        val idx = mapManager.lootSpawns.indexOfFirst { it.id == loot.id }
        if (idx < 0) return
        mapManager.lootSpawns[idx] = loot.copy(collected = true)
        val msg = inventoryManager.collectLoot(loot, healthManager)
        matchManager.lootCollected++
        matchManager.score += 25
        audioManager.playPickup()
        showBanner(msg)
    }

    private fun showBanner(text: String) {
        notificationText = text
        notificationTimer = 2.6f
    }

    private fun pushFeed(msg: String, playerInvolved: Boolean) {
        killFeed.add(0, KillFeedEntry(nextFeedId++, msg, playerInvolved, 4.2f))
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun spawnTracer(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, blue: Boolean) {
        val slot = tracers.firstOrNull { !it.active } ?: tracers[0]
        slot.active = true
        slot.x1 = x1; slot.y1 = y1; slot.z1 = z1
        slot.x2 = x2; slot.y2 = y2; slot.z2 = z2
        slot.life = 0.08f
        slot.maxLife = 0.08f
        slot.isBlue = blue
    }

    private fun spawnImpactParticles(x: Float, y: Float, z: Float, isHit: Boolean) {
        var spawned = 0
        for (pt in particles) {
            if (pt.active) continue
            pt.active = true
            pt.x = x; pt.y = y; pt.z = z
            pt.vx = (Random.nextFloat() * 2f - 1f) * 4.5f
            pt.vy = 2.0f + Random.nextFloat() * 3.8f
            pt.vz = (Random.nextFloat() * 2f - 1f) * 4.5f
            pt.life = 0.35f + Random.nextFloat() * 0.25f
            pt.maxLife = pt.life
            if (isHit) {
                pt.r = 1f; pt.g = 0.38f; pt.b = 0.12f
            } else {
                pt.r = 0.85f; pt.g = 0.80f; pt.b = 0.68f
            }
            spawned++
            if (spawned >= 6) break
        }
    }

    private fun pushHudSnapshot() {
        val activeW = inventoryManager.activeWeapon()
        val blips = mutableListOf<MiniMapBlip>()
        bots.filter { it.alive }.forEach { b ->
            val firing = b.recentFireTimer > 0f
            val dist = hypot(b.x - playerController.x, b.z - playerController.z)
            // Just like Free Fire: firing enemies ping sharply red; nearby enemies & allies always show
            if (b.isAlly || firing || dist < 68f) {
                blips.add(MiniMapBlip(b.x, b.z, isEnemy = !b.isAlly, isAlly = b.isAlly, isLoot = false, isFiring = firing))
            }
        }
        mapManager.lootSpawns.filter { !it.collected }.take(12).forEach { l ->
            blips.add(MiniMapBlip(l.x, l.z, isEnemy = false, isAlly = false, isLoot = true))
        }
        val aliveCount = bots.count { it.alive && !it.isAlly } + if (healthManager.health > 0f) 1 else 0
        val nearby = findNearbyLoot(4.2f)
        val zoneEnabled = matchManager.mode == GameMode.SURVIVAL || matchManager.mode == GameMode.OFFLINE
        _hudState.value = HUDState(
            mode = matchManager.mode,
            mapId = matchManager.mapId,
            timeOfDay = activeTimeOfDay,
            health = healthManager.health,
            maxHealth = healthManager.maxHealth,
            shield = healthManager.shield,
            maxShield = healthManager.maxShield,
            energy = healthManager.energy,
            helmetTier = healthManager.helmetTier,
            vestTier = healthManager.vestTier,
            backpackTier = inventoryManager.backpackTier,
            aliveCount = aliveCount,
            totalCount = bots.count { !it.isAlly } + 1,
            eliminations = matchManager.eliminations,
            damageDealt = matchManager.damageDealt,
            lootCollected = matchManager.lootCollected,
            score = matchManager.score,
            targetsHit = matchManager.targetsHit,
            matchSeconds = matchManager.elapsedSeconds,
            matchTimeLimit = matchManager.timeLimitSeconds,
            teamOrangeScore = matchManager.teamOrangeScore,
            teamBlueScore = matchManager.teamBlueScore,
            safeZoneRadius = safeAreaManager.currentRadius,
            nextZoneRadius = safeAreaManager.targetRadius,
            safeZoneCenterX = safeAreaManager.centerX,
            safeZoneCenterZ = safeAreaManager.centerZ,
            safeZonePhase = safeAreaManager.phase,
            safeZoneShrinking = safeAreaManager.isShrinking,
            zoneCountdown = safeAreaManager.timer,
            outsideSafeZone = zoneEnabled && safeAreaManager.isOutside(playerController.x, playerController.z),
            activeWeaponName = activeW.name,
            activeWeaponId = activeW.id,
            ammoInMag = inventoryManager.currentMag(),
            magSize = activeW.magSize,
            reserveAmmo = inventoryManager.currentReserve(),
            isReloading = isReloading,
            reloadProgress = if (isReloading) (reloadTimer / reloadDuration).coerceIn(0f, 1f) else 0f,
            isAiming = playerController.isAiming,
            isCrouching = playerController.isCrouching,
            isSprinting = playerController.isSprinting,
            isGrounded = playerController.isGrounded,
            isFiring = firePressed,
            medkitCount = inventoryManager.medkitCount,
            energyPackCount = inventoryManager.energyPackCount,
            shieldCellCount = inventoryManager.shieldCellCount,
            isHealing = healthManager.isHealing,
            healProgress = healthManager.healProgress(),
            nearbyLootLabel = nearby?.label,
            hitMarkerAlpha = hitMarkerAlpha,
            hitMarkerKill = hitMarkerKill,
            damageFlashAlpha = healthManager.damageFlashAlpha,
            playerX = playerController.x,
            playerZ = playerController.z,
            playerYawDeg = playerController.yawDeg,
            mapHalfSize = mapManager.halfSize,
            isBigMap = mapManager.activeMap.isBigMap,
            currentPoiName = mapManager.poiNameAt(playerController.x, playerController.z),
            mapPois = mapManager.activePois.toList(),
            miniMapBlips = blips,
            killFeed = killFeed.toList(),
            inventoryItems = inventoryManager.buildSlotItems(healthManager),
            weaponSlots = inventoryManager.weaponSlots.toList(),
            weaponSlotAmmo = inventoryManager.weaponSlots.map { w ->
                (inventoryManager.magAmmo[w.id] ?: 0) to (inventoryManager.reserveAmmo[w.id] ?: 0)
            },
            activeWeaponSlot = inventoryManager.activeSlotIndex,
            isParachuting = playerController.isParachuting,
            altitudeMeters = playerController.altitudeAboveGround(),
            shieldWallCount = shieldWallCount,
            headshots = headshots,
            hitMarkerHeadshot = hitMarkerHeadshot,
            streakBanner = streakBanner,
            supplyDropX = if (supplyDropActive) supplyDropX else null,
            supplyDropZ = if (supplyDropActive) supplyDropZ else null,
            supplyDropLanded = supplyDropLanded,
            notificationBanner = notificationText,
            matchFinished = matchManager.finished,
            matchVictory = matchManager.victory,
            resultSummary = _hudState.value.resultSummary,
            fps = currentFps,
            isPaused = isPaused,
            activeAnimState = AnimationManager.computePose(
                animPhase = playerController.animPhase,
                moveSpeedRatio = playerController.moveSpeedRatio,
                isSprinting = playerController.isSprinting,
                isCrouching = playerController.isCrouching,
                isGrounded = playerController.isGrounded,
                isAiming = playerController.isAiming,
                recoilKick = playerController.recoilKick,
                isParachuting = playerController.isParachuting,
                isReloading = isReloading,
                isHealing = healthManager.isHealing,
                landingRecovery = playerController.landingRecoveryTimer / 0.26f,
                weaponSwitchProgress = weaponSwitchProgressForRender,
                turnRateDeg = playerController.turnRateDeg,
                verticalVelocity = playerController.vy,
            ).stateName,
        )
    }
}
