package com.example.game.systems

import com.example.game.model.AccountState
import com.example.game.model.CharacterCustomization
import com.example.game.model.MatchRecord
import com.example.game.model.MatchResultSummary
import com.example.game.model.PlayerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class ProfileManager(
    private val storage: StorageManager,
    private val progression: ProgressionManager,
) {
    private val _profile = MutableStateFlow(storage.loadProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _account = MutableStateFlow(storage.loadAccount())
    val account: StateFlow<AccountState> = _account.asStateFlow()

    fun continueAsGuest() {
        val acc = AccountState(isSignedIn = true, isGuest = true, email = "", username = _profile.value.username)
        _account.value = acc
        storage.saveAccount(acc)
    }

    fun registerLocalAccount(username: String, email: String, password: String): String? {
        if (username.trim().length < 3) return "Username must be at least 3 characters."
        if (!email.contains("@")) return "Enter a valid email address."
        if (password.length < 4) return "Password must be at least 4 characters."
        storage.registerLocalCredentials(email, password.hashCode(), username.trim())
        val updatedProfile = _profile.value.copy(username = username.trim())
        _profile.value = updatedProfile
        storage.saveProfile(updatedProfile)
        val acc = AccountState(isSignedIn = true, isGuest = false, email = email.trim(), username = username.trim())
        _account.value = acc
        storage.saveAccount(acc)
        return null
    }

    fun loginLocalAccount(email: String, password: String): String? {
        val matchedUser = storage.verifyLocalCredentials(email, password.hashCode())
            ?: return "Invalid local account credentials. Register first or use Guest Mode."
        val updatedProfile = _profile.value.copy(username = matchedUser)
        _profile.value = updatedProfile
        storage.saveProfile(updatedProfile)
        val acc = AccountState(isSignedIn = true, isGuest = false, email = email.trim(), username = matchedUser)
        _account.value = acc
        storage.saveAccount(acc)
        return null
    }

    fun signOut() {
        val acc = AccountState(isSignedIn = false, isGuest = true, email = "", username = _profile.value.username)
        _account.value = acc
        storage.saveAccount(acc)
    }

    fun updateUsername(newName: String) {
        val clean = newName.trim().take(16)
        if (clean.length < 2) return
        val updated = _profile.value.copy(username = clean)
        _profile.value = updated
        storage.saveProfile(updated)
    }

    fun updateAvatar(index: Int) {
        val updated = _profile.value.copy(avatarIndex = index.coerceIn(0, 3))
        _profile.value = updated
        storage.saveProfile(updated)
    }

    fun updateCustomization(transform: (CharacterCustomization) -> CharacterCustomization) {
        val updated = _profile.value.copy(customization = transform(_profile.value.customization))
        _profile.value = updated
        storage.saveProfile(updated)
    }

    fun unlockCharacter(characterId: String, cost: Int, defaultOutfitId: String): Boolean {
        val current = _profile.value
        if (current.unlockedCharacters.contains(characterId)) return true
        if (current.coins < cost) return false
        val updated = current.copy(
            coins = current.coins - cost,
            unlockedCharacters = current.unlockedCharacters + characterId,
            unlockedOutfits = current.unlockedOutfits + defaultOutfitId,
            customization = current.customization.copy(characterId = characterId, outfitId = defaultOutfitId),
        )
        _profile.value = updated
        storage.saveProfile(updated)
        return true
    }

    fun unlockOutfit(outfitId: String, cost: Int): Boolean {
        val current = _profile.value
        if (current.unlockedOutfits.contains(outfitId)) return true
        if (current.coins < cost) return false
        val updated = current.copy(
            coins = current.coins - cost,
            unlockedOutfits = current.unlockedOutfits + outfitId,
            customization = current.customization.copy(outfitId = outfitId),
        )
        _profile.value = updated
        storage.saveProfile(updated)
        return true
    }

    fun unlockSkin(skinId: String, cost: Int): Boolean {
        val current = _profile.value
        if (current.unlockedSkins.contains(skinId)) return true
        if (current.coins < cost) return false
        val updated = current.copy(
            coins = current.coins - cost,
            unlockedSkins = current.unlockedSkins + skinId,
            customization = current.customization.copy(weaponSkinId = skinId),
        )
        _profile.value = updated
        storage.saveProfile(updated)
        return true
    }

    fun upgradeWeapon(weaponId: String): Boolean {
        val current = _profile.value
        val curLevel = current.weaponLevels[weaponId] ?: 1
        if (curLevel >= 5) return false
        val cost = curLevel * 300
        if (current.coins < cost) return false
        val nextMap = current.weaponLevels.toMutableMap().apply { put(weaponId, curLevel + 1) }
        val updated = current.copy(coins = current.coins - cost, weaponLevels = nextMap)
        _profile.value = updated
        storage.saveProfile(updated)
        return true
    }

    fun grantRewards(coins: Int, xp: Int) {
        val cur = _profile.value
        var level = cur.level
        var nextXp = cur.xp + xp
        while (nextXp >= progression.xpForNextLevel(level)) {
            nextXp -= progression.xpForNextLevel(level)
            level += 1
        }
        val updated = cur.copy(coins = cur.coins + coins, level = level, xp = nextXp)
        _profile.value = updated
        storage.saveProfile(updated)
    }

    fun claimDailyLoginReward(): Int? {
        val cur = _profile.value
        if (!progression.canClaimDailyLogin(cur)) return null
        val today = progression.todayDayOfYear()
        val streak = if (cur.lastDailyClaimDay == today - 1) (cur.loginStreak % 7) + 1 else 1
        val reward = progression.dailyRewardCoinsForDay(streak)
        val updated = cur.copy(
            coins = cur.coins + reward,
            loginStreak = streak,
            lastDailyClaimDay = today,
        )
        _profile.value = updated
        storage.saveProfile(updated)
        return reward
    }

    fun recordMatchResult(summary: MatchResultSummary): Pair<Boolean, Int> {
        val cur = _profile.value
        var level = cur.level
        var nextXp = cur.xp + summary.xpEarned
        var leveledUp = false
        while (nextXp >= progression.xpForNextLevel(level)) {
            nextXp -= progression.xpForNextLevel(level)
            level += 1
            leveledUp = true
        }
        val rec = MatchRecord(
            id = UUID.randomUUID().toString().take(8),
            mode = summary.mode,
            mapId = summary.mapId,
            placement = summary.placement,
            totalPlayers = summary.totalPlayers,
            eliminations = summary.eliminations,
            damageDealt = summary.damageDealt,
            survivalSeconds = summary.survivalSeconds,
            victory = summary.victory,
            xpEarned = summary.xpEarned,
            coinsEarned = summary.coinsEarned,
            timestampMs = System.currentTimeMillis(),
        )
        val updated = cur.copy(
            level = level,
            xp = nextXp,
            coins = cur.coins + summary.coinsEarned,
            matchesPlayed = cur.matchesPlayed + 1,
            matchesWon = cur.matchesWon + if (summary.victory) 1 else 0,
            totalEliminations = cur.totalEliminations + summary.eliminations,
            totalDamage = cur.totalDamage + summary.damageDealt,
            longestSurvivalSec = maxOf(cur.longestSurvivalSec, summary.survivalSeconds),
            favoriteMode = summary.mode,
            matchHistory = (listOf(rec) + cur.matchHistory).take(20),
        )
        _profile.value = updated
        storage.saveProfile(updated)
        progression.applyMatchToMissions(summary)
        return leveledUp to level
    }
}
