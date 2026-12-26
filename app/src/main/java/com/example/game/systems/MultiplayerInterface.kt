package com.example.game.systems

import com.example.game.model.BattleMapId
import com.example.game.model.FriendItem
import com.example.game.model.GameMode

enum class ConnectionState(val label: String) {
    OFFLINE_LOCAL("Offline — Local AI Active"),
    CONNECTING("Connecting to Match Server…"),
    RECONNECTING("Reconnecting…"),
}

data class SquadMember(
    val id: String,
    val name: String,
    val callsign: String,
    val ready: Boolean,
    val isBotFill: Boolean,
)

/**
 * Server-authoritative multiplayer boundary designed so a real WebSocket/REST
 * matchmaking backend can be plugged in without rewriting gameplay or UI.
 */
interface MultiplayerInterface {
    fun getConnectionState(): ConnectionState
    fun getStatusNotice(): String
    fun requestMatchmaking(mode: GameMode, mapId: BattleMapId): Boolean
    fun getFriends(): List<FriendItem>
    fun inviteFriend(friendId: String)
    fun getSquadMembers(): List<SquadMember>
    fun toggleSquadFill(enabled: Boolean)
    fun reconnect(): ConnectionState
}

class LocalOfflineMultiplayerService : MultiplayerInterface {
    private val friends = mutableListOf(
        FriendItem("f1", "Aarav_Squad", 14, "Tactical Sentinel", "Local Bot Ready"),
        FriendItem("f2", "KavyaOps", 11, "Field Vanguard", "Local Bot Ready"),
        FriendItem("f3", "RohanSnipes", 8, "Field Vanguard", "Offline"),
        FriendItem("f4", "MeeraFrost", 16, "Tactical Sentinel", "Offline"),
        FriendItem("f5", "Vikram_IND", 22, "Apex Commander", "Offline"),
    )

    private var botFillEnabled = true

    override fun getConnectionState(): ConnectionState = ConnectionState.OFFLINE_LOCAL

    override fun getStatusNotice(): String =
        "No live multiplayer server is connected. Matches run locally against AI opponents while preserving cloud-ready architecture."

    override fun requestMatchmaking(mode: GameMode, mapId: BattleMapId): Boolean = true

    override fun getFriends(): List<FriendItem> = friends.toList()

    override fun inviteFriend(friendId: String) {
        val idx = friends.indexOfFirst { it.id == friendId }
        if (idx >= 0) {
            val cur = friends[idx]
            friends[idx] = cur.copy(invited = !cur.invited)
        }
    }

    override fun getSquadMembers(): List<SquadMember> {
        val members = mutableListOf<SquadMember>()
        if (botFillEnabled) {
            members.add(SquadMember("bot_1", "Aarav AI", "STORM-1", true, true))
            members.add(SquadMember("bot_2", "Kavya AI", "NOVA-4", true, true))
            members.add(SquadMember("bot_3", "Rohan AI", "IRON-7", true, true))
        }
        return members
    }

    override fun toggleSquadFill(enabled: Boolean) {
        botFillEnabled = enabled
    }

    override fun reconnect(): ConnectionState = ConnectionState.OFFLINE_LOCAL
}
