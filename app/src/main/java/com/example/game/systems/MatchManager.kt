package com.example.game.systems

import com.example.game.model.BattleMapId
import com.example.game.model.GameMode
import com.example.game.model.MatchResultSummary

class MatchManager {
    var mode: GameMode = GameMode.SURVIVAL
    var mapId: BattleMapId = BattleMapId.KAVERI_VALLEY
    var elapsedSeconds: Float = 0f
    var timeLimitSeconds: Float = 300f
    var eliminations: Int = 0
    var damageDealt: Int = 0
    var lootCollected: Int = 0
    var targetsHit: Int = 0
    var score: Int = 0
    var teamOrangeScore: Int = 0
    var teamBlueScore: Int = 0
    var finished: Boolean = false
    var victory: Boolean = false

    fun reset(selectedMode: GameMode, selectedMap: BattleMapId) {
        mode = selectedMode
        mapId = selectedMap
        elapsedSeconds = 0f
        timeLimitSeconds = when (selectedMode) {
            GameMode.TEAM_BATTLE -> 180f
            GameMode.TRAINING -> 999f
            else -> 300f
        }
        eliminations = 0
        damageDealt = 0
        lootCollected = 0
        targetsHit = 0
        score = 0
        teamOrangeScore = 0
        teamBlueScore = 0
        finished = false
        victory = false
    }

    fun buildSummary(
        placement: Int,
        totalPlayers: Int,
        isVictory: Boolean,
        leveledUp: Boolean,
        newLevel: Int,
    ): MatchResultSummary {
        val baseXp = when (mode) {
            GameMode.TRAINING -> 60 + targetsHit * 12
            GameMode.TEAM_BATTLE -> 110 + teamOrangeScore * 14
            else -> 90 + (totalPlayers - placement).coerceAtLeast(0) * 18
        }
        val xp = baseXp + eliminations * 35 + if (isVictory) 140 else 0
        val coins = 80 + eliminations * 40 + (if (isVictory) 220 else 0) + targetsHit * 10
        return MatchResultSummary(
            victory = isVictory,
            mode = mode,
            mapId = mapId,
            placement = placement,
            totalPlayers = totalPlayers,
            eliminations = eliminations,
            damageDealt = damageDealt,
            lootCollected = lootCollected,
            survivalSeconds = elapsedSeconds.toInt(),
            score = score,
            teamOrangeScore = teamOrangeScore,
            teamBlueScore = teamBlueScore,
            xpEarned = xp,
            coinsEarned = coins,
            leveledUp = leveledUp,
            newLevel = newLevel,
            targetsHit = targetsHit,
        )
    }
}
