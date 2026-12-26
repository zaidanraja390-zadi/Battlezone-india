package com.example.game.model

import androidx.annotation.DrawableRes
import com.example.R

enum class ScreenRoute(val routeId: String) {
    SPLASH("splash"),
    LOADING("loading"),
    WELCOME("welcome"),
    LOGIN("login"),
    REGISTER("register"),
    LOBBY("lobby"),
    CHARACTER_SELECT("character_select"),
    CHARACTER_CUSTOMIZE("character_customize"),
    MODE_SELECT("mode_select"),
    MAP_SELECT("map_select"),
    MATCH_LOADING("match_loading"),
    GAMEPLAY("gameplay"),
    INVENTORY("inventory"),
    PAUSE("pause"),
    VICTORY("victory"),
    DEFEAT("defeat"),
    MATCH_RESULTS("match_results"),
    PROFILE("profile"),
    LEADERBOARD("leaderboard"),
    MISSIONS("missions"),
    REWARDS("rewards"),
    SETTINGS("settings"),
    FRIENDS("friends"),
    SQUAD("squad"),
    TRAINING("training"),
}

enum class GameMode(val title: String, val subtitle: String, val tag: String) {
    SURVIVAL("Survival", "Last survivor standing inside the shrinking zone.", "BATTLE ROYALE"),
    TEAM_BATTLE("Team Battle", "Orange vs Blue squad clash with respawns & score.", "4V4 CLASH"),
    TRAINING("Training", "Practice movement, aiming, and target drills freely.", "PRACTICE"),
    OFFLINE("Offline Skirmish", "Pure local AI battle with custom difficulty.", "LOCAL AI"),
}

enum class Difficulty(val title: String, val enemyCount: Int, val accuracy: Float, val damageScale: Float, val speedScale: Float) {
    EASY("Easy", 18, 0.30f, 0.60f, 0.85f),
    MEDIUM("Medium", 28, 0.48f, 0.82f, 1.0f),
    HARD("Hard", 39, 0.70f, 1.10f, 1.15f),
}

enum class TimeOfDay(val label: String) {
    DAY("Day"),
    NIGHT("Night"),
}

enum class BattleMapId(
    val title: String,
    val subtitle: String,
    val terrainSize: Float,
    @DrawableRes val previewRes: Int,
    val defaultTime: TimeOfDay,
    val groundRgb: FloatArray,
    val hillRgb: FloatArray,
    val mountainRgb: FloatArray,
    val waterRgb: FloatArray,
    val fogDayRgb: FloatArray,
    val fogNightRgb: FloatArray,
    val isBigMap: Boolean = false,
) {
    DECCAN_ISLAND(
        title = "Deccan Island",
        subtitle = "Huge 460m tropical island • 12 POIs, fort citadel, airstrip, shipyard & clock square.",
        terrainSize = 460f,
        previewRes = R.drawable.img_map_deccan_1798275546380,
        defaultTime = TimeOfDay.DAY,
        groundRgb = floatArrayOf(0.24f, 0.48f, 0.22f),
        hillRgb = floatArrayOf(0.34f, 0.52f, 0.24f),
        mountainRgb = floatArrayOf(0.42f, 0.39f, 0.34f),
        waterRgb = floatArrayOf(0.06f, 0.52f, 0.72f),
        fogDayRgb = floatArrayOf(0.70f, 0.82f, 0.90f),
        fogNightRgb = floatArrayOf(0.04f, 0.09f, 0.19f),
        isBigMap = true,
    ),
    KAVERI_VALLEY(
        title = "Kaveri Valley",
        subtitle = "Misty highlands, river bridge, village houses & depot.",
        terrainSize = 220f,
        previewRes = R.drawable.img_map_kaveri,
        defaultTime = TimeOfDay.DAY,
        groundRgb = floatArrayOf(0.24f, 0.40f, 0.22f),
        hillRgb = floatArrayOf(0.32f, 0.44f, 0.24f),
        mountainRgb = floatArrayOf(0.34f, 0.36f, 0.40f),
        waterRgb = floatArrayOf(0.10f, 0.42f, 0.66f),
        fogDayRgb = floatArrayOf(0.76f, 0.68f, 0.56f),
        fogNightRgb = floatArrayOf(0.06f, 0.10f, 0.18f),
    ),
    THAR_OUTPOST(
        title = "Thar Outpost",
        subtitle = "Sun-baked desert fort, canyon bridge & radar dunes.",
        terrainSize = 220f,
        previewRes = R.drawable.img_map_thar,
        defaultTime = TimeOfDay.DAY,
        groundRgb = floatArrayOf(0.68f, 0.49f, 0.30f),
        hillRgb = floatArrayOf(0.58f, 0.39f, 0.22f),
        mountainRgb = floatArrayOf(0.42f, 0.27f, 0.20f),
        waterRgb = floatArrayOf(0.16f, 0.44f, 0.52f),
        fogDayRgb = floatArrayOf(0.84f, 0.56f, 0.36f),
        fogNightRgb = floatArrayOf(0.08f, 0.08f, 0.16f),
    ),
    HIMALAYAN_NIGHT(
        title = "Himalayan Ridge",
        subtitle = "Snowy peaks, abandoned bunkers & flare-lit depot.",
        terrainSize = 220f,
        previewRes = R.drawable.img_map_siachen,
        defaultTime = TimeOfDay.NIGHT,
        groundRgb = floatArrayOf(0.66f, 0.74f, 0.84f),
        hillRgb = floatArrayOf(0.52f, 0.60f, 0.72f),
        mountainRgb = floatArrayOf(0.28f, 0.34f, 0.44f),
        waterRgb = floatArrayOf(0.12f, 0.28f, 0.48f),
        fogDayRgb = floatArrayOf(0.68f, 0.78f, 0.90f),
        fogNightRgb = floatArrayOf(0.05f, 0.09f, 0.20f),
    ),
}

enum class GraphicsQuality(
    val label: String,
    val drawDistance: Float,
    val weatherCount: Int,
    val renderScale: Float,
    val highResTextures: Boolean,
    val grassTuftCount: Int,
    val terrainGridRes: Int,
    val softShadows: Boolean,
) {
    LOW("Low", 98f, 12, 0.72f, false, 10, 38, false),
    MEDIUM("Medium", 148f, 28, 0.86f, false, 28, 48, true),
    HIGH("High", 198f, 52, 1.0f, true, 54, 60, true),
    ULTRA("Ultra", 250f, 80, 1.0f, true, 88, 72, true),
}

enum class WeaponCategory(val label: String) {
    ASSAULT("Assault"),
    SMG("Short-Range"),
    SHOTGUN("Shotgun"),
    MARKSMAN("Long-Range"),
    SIDEARM("Sidearm"),
    TRAINING("Training"),
}

data class WeaponSkin(
    val id: String,
    val name: String,
    val primaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val costCoins: Int,
)

data class WeaponDef(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Float,
    val fireRate: Float, // shots per second
    val magSize: Int,
    val reloadTime: Float,
    val range: Float,
    val spread: Float,
    val pellets: Int = 1,
    val zoomFov: Float = 42f,
    val unlockLevel: Int = 1,
    val description: String = "",
)

enum class EquipmentType(val label: String) {
    WEAPON("Weapon"),
    MEDKIT("Health Kit"),
    ENERGY("Energy Pack"),
    SHIELD("Tactical Shield"),
    HELMET("Helmet"),
    VEST("Armor Vest"),
    BACKPACK("Backpack"),
    AMMO("Ammo Crate"),
}

data class CharacterOutfit(
    val id: String,
    val name: String,
    val torsoRgb: FloatArray,
    val legRgb: FloatArray,
    val accentRgb: FloatArray,
    val costCoins: Int,
)

data class HairStyleDef(
    val id: String,
    val name: String,
    val styleIndex: Int, // 0=tactical crop, 1=spiky crest, 2=hood/helm, 3=bun/band
)

data class AccessoryDef(
    val id: String,
    val name: String,
    val typeIndex: Int, // 0=visor, 1=goggles, 2=mask, 3=comms
)

data class CharacterDef(
    val id: String,
    val name: String,
    val callsign: String,
    val bio: String,
    val skinRgb: FloatArray,
    val defaultHairColor: FloatArray,
    val defaultOutfitId: String,
    val unlockCoins: Int = 0,
    val archetype: String = "STANDARD",
    val roleLabel: String = "ASSAULT",
    val defaultPoseIndex: Int = 0,
    val buildScaleX: Float = 1.0f,
    val buildScaleY: Float = 1.0f,
    val isFemale: Boolean = false,
)

data class CharacterCustomization(
    val characterId: String = "kabir",
    val outfitId: String = "rust_hoodie_vest",
    val hairStyleId: String = "cap_beard",
    val hairColorIndex: Int = 1,
    val accessoryId: String = "visor",
    val weaponSkinId: String = "carbon_steel",
    val equippedWeaponId: String = "rudra_ar",
    val opticIndex: Int = 0,
    val gripIndex: Int = 0,
    val muzzleIndex: Int = 0,
)

data class ControlLayout(
    val joystickOffsetX: Float = 0f,
    val joystickOffsetY: Float = 0f,
    val fireOffsetX: Float = 0f,
    val fireOffsetY: Float = 0f,
    val buttonScale: Float = 1.0f,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val targetFps: Int = 60,
    val cameraSensitivity: Float = 1.0f,
    val aimSensitivity: Float = 0.65f,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val sfxVolume: Float = 0.85f,
    val language: String = "English",
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val shareMatchStats: Boolean = false,
    val debugRigOverlay: Boolean = false,
    val controlLayout: ControlLayout = ControlLayout(),
)

data class MatchRecord(
    val id: String,
    val mode: GameMode,
    val mapId: BattleMapId,
    val placement: Int,
    val totalPlayers: Int,
    val eliminations: Int,
    val damageDealt: Int,
    val survivalSeconds: Int,
    val victory: Boolean,
    val xpEarned: Int,
    val coinsEarned: Int,
    val timestampMs: Long,
)

data class MissionItem(
    val id: String,
    val title: String,
    val description: String,
    val isWeekly: Boolean,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
)

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val unlocked: Boolean,
)

data class FriendItem(
    val id: String,
    val name: String,
    val level: Int,
    val rank: String,
    val status: String, // "Offline" or "Local Bot Ready"
    val invited: Boolean = false,
)

data class LeaderboardEntry(
    val rank: Int,
    val playerId: String,
    val name: String,
    val level: Int,
    val wins: Int,
    val eliminations: Int,
    val tier: String,
    val isSelf: Boolean = false,
)

data class AccountState(
    val isSignedIn: Boolean = false,
    val isGuest: Boolean = true,
    val email: String = "",
    val username: String = "Vanguard",
)

data class PlayerProfile(
    val playerId: String = "BZI-10482",
    val username: String = "Vanguard",
    val avatarIndex: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 1200,
    val diamonds: Int = 240,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalEliminations: Int = 0,
    val totalDamage: Int = 0,
    val longestSurvivalSec: Int = 0,
    val loginStreak: Int = 1,
    val lastDailyClaimDay: Int = -1,
    val favoriteMode: GameMode = GameMode.SURVIVAL,
    val unlockedCharacters: Set<String> = setOf("kabir", "aarav", "kavya", "rohan", "meera"),
    val unlockedOutfits: Set<String> = setOf("rust_hoodie_vest", "vanguard_orange", "sentinel_blue", "desert_khaki"),
    val unlockedSkins: Set<String> = setOf("carbon_steel", "saffron_blaze"),
    val weaponLevels: Map<String, Int> = mapOf("rudra_ar" to 1, "vajra_smg" to 1),
    val customization: CharacterCustomization = CharacterCustomization(),
    val matchHistory: List<MatchRecord> = emptyList(),
)

data class MatchResultSummary(
    val victory: Boolean,
    val mode: GameMode,
    val mapId: BattleMapId,
    val placement: Int,
    val totalPlayers: Int,
    val eliminations: Int,
    val damageDealt: Int,
    val lootCollected: Int,
    val survivalSeconds: Int,
    val score: Int,
    val teamOrangeScore: Int,
    val teamBlueScore: Int,
    val xpEarned: Int,
    val coinsEarned: Int,
    val leveledUp: Boolean,
    val newLevel: Int,
    val targetsHit: Int = 0,
)

data class LootItemState(
    val id: Int,
    val type: EquipmentType,
    val label: String,
    val weaponId: String? = null,
    val tier: Int = 1,
    val amount: Int = 1,
    val x: Float,
    val y: Float,
    val z: Float,
    val collected: Boolean = false,
)

data class InventorySlotItem(
    val id: String,
    val name: String,
    val type: EquipmentType,
    val quantity: Int,
    val tier: Int = 1,
    val weaponId: String? = null,
    val equipped: Boolean = false,
)

data class MapPoi(
    val name: String,
    val x: Float,
    val z: Float,
    val radius: Float = 28f,
    val highLoot: Boolean = false,
)

data class MiniMapBlip(
    val x: Float,
    val z: Float,
    val isEnemy: Boolean,
    val isAlly: Boolean,
    val isLoot: Boolean,
    val isFiring: Boolean = false,
)

data class KillFeedEntry(
    val id: Int,
    val message: String,
    val isPlayerInvolved: Boolean,
    val remainingTime: Float,
)

data class WorldObstacle(
    val id: Int,
    val kind: String, // house, warehouse, tower, wall, crate, tree, rock, bridge, bunker, target
    val x: Float,
    val y: Float,
    val z: Float,
    val halfW: Float,
    val height: Float,
    val halfD: Float,
    val rotationDeg: Float = 0f,
    val colorRgb: FloatArray,
    val roofRgb: FloatArray = floatArrayOf(0.55f, 0.25f, 0.16f),
    val walkableTop: Boolean = false,
    var destructibleHp: Float = 0f,
    var hitFlash: Float = 0f,
)

data class HUDState(
    val mode: GameMode = GameMode.SURVIVAL,
    val mapId: BattleMapId = BattleMapId.KAVERI_VALLEY,
    val timeOfDay: TimeOfDay = TimeOfDay.DAY,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val shield: Float = 25f,
    val maxShield: Float = 100f,
    val energy: Float = 100f,
    val helmetTier: Int = 1,
    val vestTier: Int = 1,
    val backpackTier: Int = 1,
    val aliveCount: Int = 1,
    val totalCount: Int = 13,
    val eliminations: Int = 0,
    val damageDealt: Int = 0,
    val lootCollected: Int = 0,
    val score: Int = 0,
    val targetsHit: Int = 0,
    val matchSeconds: Float = 0f,
    val matchTimeLimit: Float = 300f,
    val teamOrangeScore: Int = 0,
    val teamBlueScore: Int = 0,
    val safeZoneRadius: Float = 96f,
    val nextZoneRadius: Float = 62f,
    val safeZoneCenterX: Float = 0f,
    val safeZoneCenterZ: Float = 0f,
    val safeZonePhase: Int = 1,
    val safeZoneShrinking: Boolean = false,
    val zoneCountdown: Float = 18f,
    val outsideSafeZone: Boolean = false,
    val activeWeaponName: String = "Rudra AR-7",
    val activeWeaponId: String = "rudra_ar",
    val ammoInMag: Int = 30,
    val magSize: Int = 30,
    val reserveAmmo: Int = 120,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAiming: Boolean = false,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val isGrounded: Boolean = true,
    val isFiring: Boolean = false,
    val medkitCount: Int = 2,
    val energyPackCount: Int = 1,
    val shieldCellCount: Int = 1,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val nearbyLootLabel: String? = null,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerKill: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYawDeg: Float = 0f,
    val mapHalfSize: Float = 110f,
    val isBigMap: Boolean = false,
    val currentPoiName: String? = null,
    val mapPois: List<MapPoi> = emptyList(),
    val miniMapBlips: List<MiniMapBlip> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val inventoryItems: List<InventorySlotItem> = emptyList(),
    val weaponSlots: List<WeaponDef> = emptyList(),
    val weaponSlotAmmo: List<Pair<Int, Int>> = emptyList(),
    val activeWeaponSlot: Int = 0,
    val isParachuting: Boolean = false,
    val altitudeMeters: Int = 0,
    val shieldWallCount: Int = 3,
    val headshots: Int = 0,
    val hitMarkerHeadshot: Boolean = false,
    val streakBanner: String? = null,
    val supplyDropX: Float? = null,
    val supplyDropZ: Float? = null,
    val supplyDropLanded: Boolean = false,
    val notificationBanner: String? = null,
    val matchFinished: Boolean = false,
    val matchVictory: Boolean = false,
    val resultSummary: MatchResultSummary? = null,
    val fps: Int = 60,
    val isPaused: Boolean = false,
    val activeAnimState: String = "IDLE",
)
