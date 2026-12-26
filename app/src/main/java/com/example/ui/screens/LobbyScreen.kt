package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.model.BattleMapId
import com.example.game.model.GameMode
import com.example.game.model.PlayerProfile
import com.example.game.model.ScreenRoute
import com.example.game.model.TimeOfDay
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.EquipmentManager
import com.example.game.systems.GameEngine
import com.example.ui.components.CurrencyChip
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TagBadge
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalBlue
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    rankTitle: String,
    xpNeeded: Int,
    selectedMode: GameMode,
    selectedMap: BattleMapId,
    timeOfDay: TimeOfDay,
    hasDailyReward: Boolean,
    onNavigate: (ScreenRoute) -> Unit,
    onStartGame: () -> Unit,
    onToggleTime: () -> Unit,
    onSelectMap: (BattleMapId) -> Unit,
) {
    var showNotifications by remember { mutableStateOf(false) }
    var lobbyPoseIndex by remember { mutableIntStateOf(0) }
    val activeChar = EquipmentManager.characterById(profile.customization.characterId)
    val activeWeapon = EquipmentManager.weaponById(profile.customization.equippedWeaponId)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isWide = maxWidth > 620.dp

        // Full-bleed LIVE animated 3D operative showcase behind lobby HUD
        GameGLSurfaceView(
            engine = engine,
            lobbyMode = true,
            lobbyPoseIndex = lobbyPoseIndex,
            lobbyMapId = selectedMap,
            lobbyTimeOfDay = timeOfDay,
            enableLobbyDragRotate = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle dark atmospheric frame so text stays razor sharp over 3D
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.72f),
                            Color.Transparent,
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.88f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // Top bar: Profile / XP / Currency / Notifications / Day-Night / Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateCard.copy(alpha = 0.86f))
                        .border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                        .clickable { onNavigate(ScreenRoute.PROFILE) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lobby_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(TacticalOrange, TacticalRed))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${profile.level}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            profile.username,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "$rankTitle • ${profile.xp}/$xpNeeded XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                CurrencyChip(coins = profile.coins)

                IconButton(
                    onClick = onToggleTime,
                    modifier = Modifier
                        .background(SlateCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .border(1.dp, SteelBorder, RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        Icons.Default.WbSunny,
                        contentDescription = "Toggle day or night",
                        tint = if (timeOfDay == TimeOfDay.DAY) TacticalGold else TacticalBlue,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { showNotifications = !showNotifications },
                        modifier = Modifier
                            .testTag("lobby_notifications_button")
                            .background(SlateCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .border(1.dp, SteelBorder, RoundedCornerShape(8.dp)),
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = if (hasDailyReward) TacticalOrange else TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (hasDailyReward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(TacticalRed)
                        )
                    }
                }

                IconButton(
                    onClick = { onNavigate(ScreenRoute.SETTINGS) },
                    modifier = Modifier
                        .testTag("lobby_settings_button")
                        .background(SlateCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .border(1.dp, SteelBorder, RoundedCornerShape(8.dp)),
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }

            if (showNotifications) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateCard.copy(alpha = 0.96f), RoundedCornerShape(8.dp))
                        .border(1.dp, TacticalOrange.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (hasDailyReward) "Daily login reward ready! Tap Rewards to claim."
                        else "Offline AI match mode ready. Live multiplayer connects later.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "DISMISS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalOrange,
                        modifier = Modifier.clickable { showNotifications = false }.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Middle section: Left rail + Center 3D operative viewport + Right rail
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.width(if (isWide) 128.dp else 94.dp),
                ) {
                    LobbySideTile("Operative", Icons.Default.Person, TacticalOrange, "lobby_char_btn") {
                        onNavigate(ScreenRoute.CHARACTER_SELECT)
                    }
                    LobbySideTile("Loadout", Icons.Default.Checkroom, TacticalBlue, "lobby_custom_btn") {
                        onNavigate(ScreenRoute.CHARACTER_CUSTOMIZE)
                    }
                    LobbySideTile("Missions", Icons.Default.Flag, TacticalGreen, "lobby_missions_btn") {
                        onNavigate(ScreenRoute.MISSIONS)
                    }
                    LobbySideTile(
                        label = "Rewards",
                        icon = Icons.Default.Redeem,
                        accent = TacticalGold,
                        tag = "lobby_rewards_btn",
                        badgeDot = hasDailyReward,
                    ) { onNavigate(ScreenRoute.REWARDS) }
                }

                // Transparent center area lets player admire and drag-rotate their live 3D operative
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TagBadge("${activeChar.callsign} • ${activeWeapon.name}", TacticalBlue)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Drag to rotate 3D operative",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.85f),
                        )
                    }

                    // Bottom center quick Lobby Map Backdrop & Pose Emote strip
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val poses = listOf("IDLE", "READY", "SALUTE")
                        poses.forEachIndexed { idx, label ->
                            LobbyPillChip(
                                label = label,
                                selected = lobbyPoseIndex == idx,
                                accent = TacticalOrange,
                                tag = "lobby_pose_$idx",
                                onClick = { lobbyPoseIndex = idx },
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        val mapLabels = listOf(
                            BattleMapId.KAVERI_VALLEY to "KAVERI",
                            BattleMapId.THAR_OUTPOST to "THAR",
                            BattleMapId.HIMALAYAN_NIGHT to "RIDGE",
                        )
                        mapLabels.forEach { (map, short) ->
                            LobbyPillChip(
                                label = short,
                                selected = selectedMap == map,
                                accent = TacticalBlue,
                                tag = "lobby_backdrop_${map.name.lowercase()}",
                                onClick = { onSelectMap(map) },
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.width(if (isWide) 128.dp else 94.dp),
                ) {
                    LobbySideTile("Ranks", Icons.Default.Leaderboard, TacticalGold, "lobby_leaderboard_btn") {
                        onNavigate(ScreenRoute.LEADERBOARD)
                    }
                    LobbySideTile("Friends", Icons.Default.Group, TacticalBlue, "lobby_friends_btn") {
                        onNavigate(ScreenRoute.FRIENDS)
                    }
                    LobbySideTile("Squad", Icons.Default.Groups, TacticalOrange, "lobby_squad_btn") {
                        onNavigate(ScreenRoute.SQUAD)
                    }
                    LobbySideTile("Training", Icons.Default.GpsFixed, TacticalRed, "lobby_training_btn") {
                        onNavigate(ScreenRoute.TRAINING)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom launch dock: Mode chip, Map chip, START GAME CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateCard.copy(alpha = 0.90f))
                        .border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                        .clickable { onNavigate(ScreenRoute.MODE_SELECT) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("lobby_mode_select"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = TacticalOrange, modifier = Modifier.size(16.dp))
                        Text("MODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Text(
                        selectedMode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateCard.copy(alpha = 0.90f))
                        .border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                        .clickable { onNavigate(ScreenRoute.MAP_SELECT) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("lobby_map_select"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = TacticalBlue, modifier = Modifier.size(16.dp))
                        Text(timeOfDay.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Text(
                        selectedMap.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                TacticalPrimaryButton(
                    text = "Start",
                    icon = Icons.Default.PlayArrow,
                    accentStart = TacticalGold,
                    accentEnd = TacticalOrange,
                    onClick = onStartGame,
                    modifier = Modifier
                        .weight(if (isWide) 1.35f else 1.25f)
                        .heightIn(min = 56.dp)
                        .testTag("lobby_start_game_button"),
                )
            }
        }
    }
}

@Composable
private fun LobbySideTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    badgeDot: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SlateCard.copy(alpha = 0.86f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag(tag),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TacticalRed)
            )
        }
    }
}

@Composable
private fun LobbyPillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) accent.copy(alpha = 0.90f) else SlateCard.copy(alpha = 0.82f))
                .border(1.dp, if (selected) accent else SteelBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
            )
        }
    }
}
