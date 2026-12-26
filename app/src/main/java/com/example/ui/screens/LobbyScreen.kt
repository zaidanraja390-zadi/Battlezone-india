package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.DarkMode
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
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateCardElevated
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalBlue
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalOrangeBright
import com.example.ui.theme.TacticalRed
import com.example.ui.theme.TextMuted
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
    val activeOutfit = EquipmentManager.outfitById(profile.customization.outfitId)
    val xpRatio = (profile.xp.toFloat() / xpNeeded.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isWide = maxWidth > 620.dp

        // Full-bleed live 3D operative on matte-carbon e-sports turntable
        GameGLSurfaceView(
            engine = engine,
            lobbyMode = true,
            lobbyPoseIndex = lobbyPoseIndex,
            lobbyMapId = selectedMap,
            lobbyTimeOfDay = timeOfDay,
            enableLobbyDragRotate = true,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle broadcast vignette framing so typography is razor-sharp without dimming the hero
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.78f),
                        0.22f to ObsidianBg.copy(alpha = 0.16f),
                        0.72f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.88f),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.42f),
                        0.22f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.42f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            // Top broadcast header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CharcoalSurface.copy(alpha = 0.88f))
                        .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .clickable { onNavigate(ScreenRoute.PROFILE) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lobby_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SlateCardElevated)
                            .border(1.dp, TacticalOrange.copy(alpha = 0.8f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${profile.level}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                profile.username,
                                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.6.sp),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                rankTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                color = TacticalGold,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(ObsidianBg.copy(alpha = 0.9f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(xpRatio)
                                        .height(3.dp)
                                        .background(TacticalOrange),
                                )
                            }
                            Text(
                                "${profile.xp}/$xpNeeded XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                CurrencyChip(coins = profile.coins, diamonds = profile.diamonds)

                IconButton(
                    onClick = onToggleTime,
                    modifier = Modifier
                        .background(CharcoalSurface.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                        .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                ) {
                    Icon(
                        if (timeOfDay == TimeOfDay.DAY) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle day or night",
                        tint = if (timeOfDay == TimeOfDay.DAY) TacticalGold else TacticalBlue,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { showNotifications = !showNotifications },
                        modifier = Modifier
                            .testTag("lobby_notifications_button")
                            .background(CharcoalSurface.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                            .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = if (hasDailyReward) TacticalOrangeBright else TextPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (hasDailyReward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(TacticalOrange)
                        )
                    }
                }

                IconButton(
                    onClick = { onNavigate(ScreenRoute.SETTINGS) },
                    modifier = Modifier
                        .testTag("lobby_settings_button")
                        .background(CharcoalSurface.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                        .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(19.dp))
                }
            }

            AnimatedVisibility(
                visible = showNotifications,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .background(SlateCard.copy(alpha = 0.96f), RoundedCornerShape(6.dp))
                        .border(1.dp, SteelBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (hasDailyReward) "Daily reward ready to claim in Rewards."
                        else "Offline tactical servers active. Match ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "DISMISS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                        color = TacticalOrangeBright,
                        modifier = Modifier
                            .clickable { showNotifications = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Middle: Left navigation rail + Clean hero showcase + Right social/ops rail
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(if (isWide) 136.dp else 104.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    LobbySideTile("Character", Icons.Outlined.Person, TacticalOrange, "lobby_char_btn") {
                        onNavigate(ScreenRoute.CHARACTER_SELECT)
                    }
                    LobbySideTile("Weapons", Icons.Outlined.Checkroom, TacticalBlue, "lobby_custom_btn") {
                        onNavigate(ScreenRoute.CHARACTER_CUSTOMIZE)
                    }
                    LobbySideTile("Inventory", Icons.Outlined.Tune, TacticalGold, "lobby_inventory_btn") {
                        onNavigate(ScreenRoute.INVENTORY)
                    }
                    LobbySideTile("Missions", Icons.Outlined.Flag, TacticalGreen, "lobby_missions_btn") {
                        onNavigate(ScreenRoute.MISSIONS)
                    }
                    LobbySideTile(
                        label = "Rewards",
                        icon = Icons.Outlined.Redeem,
                        accent = TacticalGold,
                        tag = "lobby_rewards_btn",
                        badgeDot = hasDailyReward,
                    ) { onNavigate(ScreenRoute.REWARDS) }
                }

                // Uncluttered center hero stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "${activeChar.name.uppercase()}  /  ${activeChar.callsign}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                letterSpacing = 2.0.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = TextPrimary.copy(alpha = 0.94f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${activeOutfit.name}  •  ${activeWeapon.name}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = TextSecondary,
                        )
                    }

                    // Bottom center understated Pose & Environment Backdrop selector
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(16.dp)
                                .background(SteelBorder.copy(alpha = 0.8f)),
                        )
                        val mapLabels = listOf(
                            BattleMapId.DECCAN_ISLAND to "ISLAND",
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
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(if (isWide) 136.dp else 104.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    LobbySideTile("Ranks", Icons.Outlined.Leaderboard, TacticalGold, "lobby_leaderboard_btn") {
                        onNavigate(ScreenRoute.LEADERBOARD)
                    }
                    LobbySideTile("Friends", Icons.Outlined.Group, TacticalBlue, "lobby_friends_btn") {
                        onNavigate(ScreenRoute.FRIENDS)
                    }
                    LobbySideTile("Squad", Icons.Outlined.Groups, TacticalOrange, "lobby_squad_btn") {
                        onNavigate(ScreenRoute.SQUAD)
                    }
                    LobbySideTile("Training", Icons.Outlined.GpsFixed, TacticalRed, "lobby_training_btn") {
                        onNavigate(ScreenRoute.TRAINING)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom tactical launch dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LobbyDockCard(
                    eyebrow = "MODE",
                    title = selectedMode.title,
                    icon = Icons.Outlined.Tune,
                    accent = TacticalOrange,
                    tag = "lobby_mode_select",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ScreenRoute.MODE_SELECT) },
                )

                val mapMeta = if (selectedMap == BattleMapId.DECCAN_ISLAND) {
                    "${timeOfDay.label.uppercase()} • 460M • 12 POIS"
                } else {
                    "${timeOfDay.label.uppercase()} • ARENA"
                }
                LobbyDockCard(
                    eyebrow = mapMeta,
                    title = selectedMap.title,
                    icon = Icons.Outlined.Map,
                    accent = TacticalBlue,
                    tag = "lobby_map_select",
                    modifier = Modifier.weight(1.1f),
                    onClick = { onNavigate(ScreenRoute.MAP_SELECT) },
                )

                TacticalPrimaryButton(
                    text = "Start",
                    icon = Icons.Default.PlayArrow,
                    accentStart = TacticalOrangeBright,
                    accentEnd = TacticalOrange,
                    onClick = onStartGame,
                    modifier = Modifier
                        .weight(if (isWide) 1.3f else 1.15f)
                        .heightIn(min = 54.dp)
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
            .clip(RoundedCornerShape(6.dp))
            .background(CharcoalSurface.copy(alpha = 0.84f))
            .border(1.dp, SteelBorder.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(28.dp)
                    .background(accent.copy(alpha = 0.85f)),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Icon(icon, contentDescription = label, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(TacticalOrange)
            )
        }
    }
}

@Composable
private fun LobbyDockCard(
    eyebrow: String,
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(CharcoalSurface.copy(alpha = 0.90f))
            .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(
                eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    val bg by animateColorAsState(
        targetValue = if (selected) SlateCardElevated.copy(alpha = 0.95f) else CharcoalSurface.copy(alpha = 0.78f),
        animationSpec = tween(160),
        label = "chip_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else SteelBorder.copy(alpha = 0.70f),
        animationSpec = tween(160),
        label = "chip_border",
    )
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(bg)
                .border(1.dp, borderCol, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.9.sp,
                ),
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
            )
        }
    }
}
