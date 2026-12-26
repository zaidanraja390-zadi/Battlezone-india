package com.example.game.systems

import com.example.game.model.AchievementItem
import com.example.game.model.LeaderboardEntry
import com.example.game.model.MatchResultSummary
import com.example.game.model.MissionItem
import com.example.game.model.PlayerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

class ProgressionManager(private val storage: StorageManager) {
    private val missionProgressMap = storage.loadMissionProgress().toMutableMap()

    private val _missions = MutableStateFlow(buildMissions())
    val missions: StateFlow<List<MissionItem>> = _missions.asStateFlow()

    fun xpForNextLevel(level: Int): Int = 250 + (level - 1) * 140

    fun rankForLevel(level: Int): String = when {
        level >= 25 -> "Mythic Sovereign"
        level >= 18 -> "Apex Commander"
        level >= 12 -> "Tactical Sentinel"
        level >= 7 -> "Field Vanguard"
        level >= 4 -> "Strike Commando"
        else -> "Recruit Scout"
    }

    fun buildAchievements(profile: PlayerProfile): List<AchievementItem> = listOf(
        AchievementItem("first_drop", "First Deployment", "Complete your first battlefield match.", 1, profile.matchesPlayed, 150, profile.matchesPlayed >= 1),
        AchievementItem("first_victory", "Last One Standing", "Win a Survival or Skirmish match.", 1, profile.matchesWon, 400, profile.matchesWon >= 1),
        AchievementItem("sharpshooter", "Sharp Marksman", "Score 10 total eliminations.", 10, profile.totalEliminations, 300, profile.totalEliminations >= 10),
        AchievementItem("veteran", "Battle Veteran", "Play 10 matches across any mode.", 10, profile.matchesPlayed, 500, profile.matchesPlayed >= 10),
        AchievementItem("survivor_180", "Endurance Ghost", "Survive 180 seconds in a single match.", 180, profile.longestSurvivalSec, 350, profile.longestSurvivalSec >= 180),
        AchievementItem("damage_dealer", "Iron Breaker", "Deal 1,500 cumulative damage.", 1500, profile.totalDamage, 450, profile.totalDamage >= 1500),
    )

    fun buildLeaderboard(profile: PlayerProfile): List<LeaderboardEntry> {
        val seedEntries = listOf(
            LeaderboardEntry(0, "BZI-90211", "Vikram_IND", 24, 48, 312, "Apex Commander"),
            LeaderboardEntry(0, "BZI-77104", "Ananya_Ops", 21, 41, 276, "Apex Commander"),
            LeaderboardEntry(0, "BZI-51822", "KabirStrike", 18, 34, 238, "Apex Commander"),
            LeaderboardEntry(0, "BZI-33091", "DiyaShadow", 15, 26, 191, "Tactical Sentinel"),
            LeaderboardEntry(0, "BZI-66420", "ArjunRidge", 12, 19, 144, "Tactical Sentinel"),
            LeaderboardEntry(0, "BZI-44908", "NehaPulse", 9, 12, 98, "Field Vanguard"),
            LeaderboardEntry(0, "BZI-21045", "Siddharth_X", 6, 7, 54, "Strike Commando"),
            LeaderboardEntry(0, profile.playerId, profile.username, profile.level, profile.matchesWon, profile.totalEliminations, rankForLevel(profile.level), isSelf = true),
        )
        return seedEntries
            .sortedWith(compareByDescending<LeaderboardEntry> { it.wins }.thenByDescending { it.eliminations }.thenByDescending { it.level })
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
    }

    fun applyMatchToMissions(summary: MatchResultSummary) {
        incrementMission("d_play", 1)
        incrementMission("d_elims", summary.eliminations)
        incrementMission("d_loot", summary.lootCollected)
        if (summary.victory) incrementMission("d_win", 1)
        incrementMission("w_matches", 1)
        incrementMission("w_damage", summary.damageDealt)
        incrementMission("w_elims", summary.eliminations)
        storage.saveMissionProgress(missionProgressMap)
        _missions.value = buildMissions()
    }

    fun claimMission(id: String): Pair<Int, Int>? {
        val mission = _missions.value.firstOrNull { it.id == id } ?: return null
        if (mission.claimed || mission.progress < mission.target) return null
        missionProgressMap[id] = mission.progress to true
        storage.saveMissionProgress(missionProgressMap)
        _missions.value = buildMissions()
        return mission.rewardCoins to mission.rewardXp
    }

    fun canClaimDailyLogin(profile: PlayerProfile): Boolean {
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return profile.lastDailyClaimDay != today
    }

    fun dailyRewardCoinsForDay(streakDay: Int): Int = listOf(150, 220, 300, 400, 500, 650, 1000)[(streakDay - 1).coerceIn(0, 6)]

    fun todayDayOfYear(): Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    private fun incrementMission(id: String, delta: Int) {
        if (delta <= 0) return
        val current = missionProgressMap[id] ?: (0 to false)
        if (current.second) return
        missionProgressMap[id] = (current.first + delta) to false
    }

    private fun buildMissions(): List<MissionItem> {
        fun entry(
            id: String,
            title: String,
            desc: String,
            weekly: Boolean,
            target: Int,
            coins: Int,
            xp: Int,
        ): MissionItem {
            val saved = missionProgressMap[id] ?: (0 to false)
            return MissionItem(id, title, desc, weekly, target, saved.first.coerceAtMost(target), coins, xp, saved.second)
        }
        return listOf(
            entry("d_play", "Field Warmup", "Play 1 match in any mode.", false, 1, 150, 100),
            entry("d_elims", "Close Contact", "Eliminate 3 opponents.", false, 3, 250, 160),
            entry("d_loot", "Supply Scavenger", "Collect 5 battlefield supplies.", false, 5, 180, 120),
            entry("d_win", "Zone Champion", "Secure 1 victory.", false, 1, 400, 260),
            entry("w_matches", "Marathon Survivor", "Complete 5 matches this week.", true, 5, 650, 420),
            entry("w_damage", "Heavy Firepower", "Deal 1,000 total damage.", true, 1000, 750, 500),
            entry("w_elims", "Apex Hunter", "Score 15 eliminations.", true, 15, 900, 620),
        )
    }
}
