package com.example.game.systems

import android.content.Context
import android.content.SharedPreferences
import com.example.game.model.AccountState
import com.example.game.model.BattleMapId
import com.example.game.model.CharacterCustomization
import com.example.game.model.ControlLayout
import com.example.game.model.GameMode
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.MatchRecord
import com.example.game.model.PlayerProfile
import org.json.JSONArray
import org.json.JSONObject

class StorageManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("battlezone_india_store", Context.MODE_PRIVATE)

    fun saveProfile(profile: PlayerProfile) {
        val obj = JSONObject().apply {
            put("playerId", profile.playerId)
            put("username", profile.username)
            put("avatarIndex", profile.avatarIndex)
            put("level", profile.level)
            put("xp", profile.xp)
            put("coins", profile.coins)
            put("diamonds", profile.diamonds)
            put("matchesPlayed", profile.matchesPlayed)
            put("matchesWon", profile.matchesWon)
            put("totalEliminations", profile.totalEliminations)
            put("totalDamage", profile.totalDamage)
            put("longestSurvivalSec", profile.longestSurvivalSec)
            put("loginStreak", profile.loginStreak)
            put("lastDailyClaimDay", profile.lastDailyClaimDay)
            put("favoriteMode", profile.favoriteMode.name)
            put("unlockedCharacters", JSONArray(profile.unlockedCharacters.toList()))
            put("unlockedOutfits", JSONArray(profile.unlockedOutfits.toList()))
            put("unlockedSkins", JSONArray(profile.unlockedSkins.toList()))
            val levelsObj = JSONObject()
            profile.weaponLevels.forEach { (k, v) -> levelsObj.put(k, v) }
            put("weaponLevels", levelsObj)
            put("customization", JSONObject().apply {
                put("characterId", profile.customization.characterId)
                put("outfitId", profile.customization.outfitId)
                put("hairStyleId", profile.customization.hairStyleId)
                put("hairColorIndex", profile.customization.hairColorIndex)
                put("accessoryId", profile.customization.accessoryId)
                put("weaponSkinId", profile.customization.weaponSkinId)
                put("equippedWeaponId", profile.customization.equippedWeaponId)
                put("opticIndex", profile.customization.opticIndex)
                put("gripIndex", profile.customization.gripIndex)
                put("muzzleIndex", profile.customization.muzzleIndex)
            })
            val hist = JSONArray()
            profile.matchHistory.take(20).forEach { rec ->
                hist.put(JSONObject().apply {
                    put("id", rec.id)
                    put("mode", rec.mode.name)
                    put("mapId", rec.mapId.name)
                    put("placement", rec.placement)
                    put("totalPlayers", rec.totalPlayers)
                    put("eliminations", rec.eliminations)
                    put("damageDealt", rec.damageDealt)
                    put("survivalSeconds", rec.survivalSeconds)
                    put("victory", rec.victory)
                    put("xpEarned", rec.xpEarned)
                    put("coinsEarned", rec.coinsEarned)
                    put("timestampMs", rec.timestampMs)
                })
            }
            put("matchHistory", hist)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    fun loadProfile(): PlayerProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return PlayerProfile()
        return try {
            val obj = JSONObject(raw)
            val characters = mutableSetOf<String>()
            obj.optJSONArray("unlockedCharacters")?.let { arr ->
                for (i in 0 until arr.length()) characters.add(arr.getString(i))
            }
            if (characters.isEmpty()) characters.addAll(listOf("kabir", "aarav", "kavya", "rohan", "meera"))
            characters.addAll(listOf("kabir", "aarav", "kavya", "rohan", "meera"))

            val outfits = mutableSetOf<String>()
            obj.optJSONArray("unlockedOutfits")?.let { arr ->
                for (i in 0 until arr.length()) outfits.add(arr.getString(i))
            }
            if (outfits.isEmpty()) outfits.addAll(listOf("rust_hoodie_vest", "vanguard_orange", "sentinel_blue", "desert_khaki"))
            outfits.add("rust_hoodie_vest")

            val skins = mutableSetOf<String>()
            obj.optJSONArray("unlockedSkins")?.let { arr ->
                for (i in 0 until arr.length()) skins.add(arr.getString(i))
            }
            if (skins.isEmpty()) skins.addAll(listOf("carbon_steel", "saffron_blaze"))

            val weaponLevels = mutableMapOf<String, Int>()
            obj.optJSONObject("weaponLevels")?.let { wl ->
                val keys = wl.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    weaponLevels[k] = wl.optInt(k, 1)
                }
            }
            if (weaponLevels.isEmpty()) {
                weaponLevels["rudra_ar"] = 1
                weaponLevels["vajra_smg"] = 1
            }

            val custObj = obj.optJSONObject("customization")
            val appliedKabirDefault = prefs.getBoolean("default_kabir_applied_v1", false)
            val customization = if (custObj != null && appliedKabirDefault) {
                CharacterCustomization(
                    characterId = custObj.optString("characterId", "kabir"),
                    outfitId = custObj.optString("outfitId", "rust_hoodie_vest"),
                    hairStyleId = custObj.optString("hairStyleId", "cap_beard"),
                    hairColorIndex = custObj.optInt("hairColorIndex", 1),
                    accessoryId = custObj.optString("accessoryId", "visor"),
                    weaponSkinId = custObj.optString("weaponSkinId", "carbon_steel"),
                    equippedWeaponId = custObj.optString("equippedWeaponId", "rudra_ar"),
                    opticIndex = custObj.optInt("opticIndex", 0),
                    gripIndex = custObj.optInt("gripIndex", 0),
                    muzzleIndex = custObj.optInt("muzzleIndex", 0),
                )
            } else {
                prefs.edit().putBoolean("default_kabir_applied_v1", true).apply()
                CharacterCustomization(
                    weaponSkinId = custObj?.optString("weaponSkinId", "carbon_steel") ?: "carbon_steel",
                    equippedWeaponId = custObj?.optString("equippedWeaponId", "rudra_ar") ?: "rudra_ar",
                )
            }

            val history = mutableListOf<MatchRecord>()
            obj.optJSONArray("matchHistory")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    history.add(
                        MatchRecord(
                            id = r.optString("id"),
                            mode = runCatching { GameMode.valueOf(r.optString("mode")) }.getOrDefault(GameMode.SURVIVAL),
                            mapId = runCatching { BattleMapId.valueOf(r.optString("mapId")) }.getOrDefault(BattleMapId.KAVERI_VALLEY),
                            placement = r.optInt("placement", 1),
                            totalPlayers = r.optInt("totalPlayers", 13),
                            eliminations = r.optInt("eliminations", 0),
                            damageDealt = r.optInt("damageDealt", 0),
                            survivalSeconds = r.optInt("survivalSeconds", 0),
                            victory = r.optBoolean("victory", false),
                            xpEarned = r.optInt("xpEarned", 0),
                            coinsEarned = r.optInt("coinsEarned", 0),
                            timestampMs = r.optLong("timestampMs", 0L),
                        )
                    )
                }
            }

            PlayerProfile(
                playerId = obj.optString("playerId", "BZI-10482"),
                username = obj.optString("username", "Vanguard"),
                avatarIndex = obj.optInt("avatarIndex", 0),
                level = obj.optInt("level", 1),
                xp = obj.optInt("xp", 0),
                coins = obj.optInt("coins", 1200),
                diamonds = obj.optInt("diamonds", 240),
                matchesPlayed = obj.optInt("matchesPlayed", 0),
                matchesWon = obj.optInt("matchesWon", 0),
                totalEliminations = obj.optInt("totalEliminations", 0),
                totalDamage = obj.optInt("totalDamage", 0),
                longestSurvivalSec = obj.optInt("longestSurvivalSec", 0),
                loginStreak = obj.optInt("loginStreak", 1),
                lastDailyClaimDay = obj.optInt("lastDailyClaimDay", -1),
                favoriteMode = runCatching { GameMode.valueOf(obj.optString("favoriteMode")) }.getOrDefault(GameMode.SURVIVAL),
                unlockedCharacters = characters,
                unlockedOutfits = outfits,
                unlockedSkins = skins,
                weaponLevels = weaponLevels,
                customization = customization,
                matchHistory = history,
            )
        } catch (_: Exception) {
            PlayerProfile()
        }
    }

    fun saveSettings(settings: GameSettings) {
        val obj = JSONObject().apply {
            put("graphicsQuality", settings.graphicsQuality.name)
            put("targetFps", settings.targetFps)
            put("cameraSensitivity", settings.cameraSensitivity.toDouble())
            put("aimSensitivity", settings.aimSensitivity.toDouble())
            put("masterVolume", settings.masterVolume.toDouble())
            put("musicVolume", settings.musicVolume.toDouble())
            put("sfxVolume", settings.sfxVolume.toDouble())
            put("language", settings.language)
            put("vibrationEnabled", settings.vibrationEnabled)
            put("notificationsEnabled", settings.notificationsEnabled)
            put("shareMatchStats", settings.shareMatchStats)
            put("debugRigOverlay", settings.debugRigOverlay)
            put("joystickOffsetX", settings.controlLayout.joystickOffsetX.toDouble())
            put("joystickOffsetY", settings.controlLayout.joystickOffsetY.toDouble())
            put("fireOffsetX", settings.controlLayout.fireOffsetX.toDouble())
            put("fireOffsetY", settings.controlLayout.fireOffsetY.toDouble())
            put("buttonScale", settings.controlLayout.buttonScale.toDouble())
        }
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    fun loadSettings(): GameSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return GameSettings()
        return try {
            val obj = JSONObject(raw)
            GameSettings(
                graphicsQuality = runCatching {
                    GraphicsQuality.valueOf(obj.optString("graphicsQuality", "MEDIUM"))
                }.getOrDefault(GraphicsQuality.MEDIUM),
                targetFps = obj.optInt("targetFps", 60),
                cameraSensitivity = obj.optDouble("cameraSensitivity", 1.0).toFloat(),
                aimSensitivity = obj.optDouble("aimSensitivity", 0.65).toFloat(),
                masterVolume = obj.optDouble("masterVolume", 0.85).toFloat(),
                musicVolume = obj.optDouble("musicVolume", 0.45).toFloat(),
                sfxVolume = obj.optDouble("sfxVolume", 0.85).toFloat(),
                language = obj.optString("language", "English"),
                vibrationEnabled = obj.optBoolean("vibrationEnabled", true),
                notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                shareMatchStats = obj.optBoolean("shareMatchStats", false),
                debugRigOverlay = obj.optBoolean("debugRigOverlay", false),
                controlLayout = ControlLayout(
                    joystickOffsetX = obj.optDouble("joystickOffsetX", 0.0).toFloat(),
                    joystickOffsetY = obj.optDouble("joystickOffsetY", 0.0).toFloat(),
                    fireOffsetX = obj.optDouble("fireOffsetX", 0.0).toFloat(),
                    fireOffsetY = obj.optDouble("fireOffsetY", 0.0).toFloat(),
                    buttonScale = obj.optDouble("buttonScale", 1.0).toFloat(),
                ),
            )
        } catch (_: Exception) {
            GameSettings()
        }
    }

    fun saveAccount(account: AccountState) {
        val obj = JSONObject().apply {
            put("isSignedIn", account.isSignedIn)
            put("isGuest", account.isGuest)
            put("email", account.email)
            put("username", account.username)
        }
        prefs.edit().putString(KEY_ACCOUNT, obj.toString()).apply()
    }

    fun loadAccount(): AccountState {
        val raw = prefs.getString(KEY_ACCOUNT, null) ?: return AccountState()
        return try {
            val obj = JSONObject(raw)
            AccountState(
                isSignedIn = obj.optBoolean("isSignedIn", false),
                isGuest = obj.optBoolean("isGuest", true),
                email = obj.optString("email", ""),
                username = obj.optString("username", "Vanguard"),
            )
        } catch (_: Exception) {
            AccountState()
        }
    }

    fun saveMissionProgress(map: Map<String, Pair<Int, Boolean>>) {
        val obj = JSONObject()
        map.forEach { (id, pair) ->
            obj.put(id, JSONObject().apply {
                put("progress", pair.first)
                put("claimed", pair.second)
            })
        }
        prefs.edit().putString(KEY_MISSIONS, obj.toString()).apply()
    }

    fun loadMissionProgress(): Map<String, Pair<Int, Boolean>> {
        val raw = prefs.getString(KEY_MISSIONS, null) ?: return emptyMap()
        val result = mutableMapOf<String, Pair<Int, Boolean>>()
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = obj.getJSONObject(k)
                result[k] = item.optInt("progress", 0) to item.optBoolean("claimed", false)
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun registerLocalCredentials(email: String, passwordHash: Int, username: String) {
        prefs.edit()
            .putString(KEY_LOCAL_EMAIL, email.trim().lowercase())
            .putInt(KEY_LOCAL_PWD_HASH, passwordHash)
            .putString(KEY_LOCAL_USER, username.trim())
            .apply()
    }

    fun verifyLocalCredentials(email: String, passwordHash: Int): String? {
        val savedEmail = prefs.getString(KEY_LOCAL_EMAIL, null) ?: return null
        val savedHash = prefs.getInt(KEY_LOCAL_PWD_HASH, 0)
        return if (savedEmail == email.trim().lowercase() && savedHash == passwordHash) {
            prefs.getString(KEY_LOCAL_USER, "Vanguard")
        } else null
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_ACCOUNT = "account_json"
        private const val KEY_MISSIONS = "missions_json"
        private const val KEY_LOCAL_EMAIL = "local_email"
        private const val KEY_LOCAL_PWD_HASH = "local_pwd_hash"
        private const val KEY_LOCAL_USER = "local_username"
    }
}
