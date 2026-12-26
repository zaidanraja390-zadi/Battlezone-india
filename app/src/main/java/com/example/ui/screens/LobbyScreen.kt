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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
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
import com.example.game.model.CharacterCustomization
import com.example.game.model.GameMode
import com.example.game.model.PlayerProfile
import com.example.game.model.ScreenRoute
import com.example.game.model.TimeOfDay
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.EquipmentManager
import com.example.game.systems.GameEngine
import com.example.game.systems.MultiplayerInterface
import com.example.ui.components.CurrencyChip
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    engine: GameEngine,
    multiplayer: MultiplayerInterface,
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
    var previewCharId by remember { mutableStateOf<String?>(null) }
    var lobbyPoseIndex by remember {
        mutableIntStateOf(EquipmentManager.characterById(profile.customization.characterId).defaultPoseIndex)
    }
    var matchmakingActive by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    // Real local multiplayer party state
    var friends by remember { mutableStateOf(multiplayer.getFriends()) }
    var squadMembers by remember { mutableStateOf(multiplayer.getSquadMembers()) }
    var autoFillEnabled by remember { mutableStateOf(true) }
    var incomingRequests by remember { mutableStateOf(listOf("Vikram_IND", "NainaOps")) }

    val showcaseCharId = previewCharId ?: profile.customization.characterId
    val activeChar = EquipmentManager.characterById(showcaseCharId)
    val isUnlocked = profile.unlockedCharacters.contains(activeChar.id)
    val previewOutfitId = if (previewCharId != null) activeChar.defaultOutfitId else profile.customization.outfitId
    val activeOutfit = EquipmentManager.outfitById(previewOutfitId)
    val activeWeapon = EquipmentManager.weaponById(profile.customization.equippedWeaponId)
    val xpRatio = (profile.xp.toFloat() / xpNeeded.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    // Pass live preview customization to the 3D turntable when browsing locked characters
    val previewCustomization = remember(previewCharId, activeChar, profile.customization) {
        if (previewCharId == null) null
        else profile.customization.copy(
            characterId = activeChar.id,
            outfitId = activeChar.defaultOutfitId,
            hairStyleId = if (activeChar.archetype == "RANGER_CAP") "cap_beard" else "crop",
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isWide = maxWidth > 680.dp
        val leftWidth = if (isWide) 178.dp else 148.dp
        val rightWidth = if (isWide) 182.dp else 150.dp

        // Full-bleed live 3D showcase turntable (drag horizontally to spin character)
        GameGLSurfaceView(
            engine = engine,
            lobbyMode = true,
            lobbyPoseIndex = lobbyPoseIndex,
            lobbyMapId = selectedMap,
            lobbyTimeOfDay = timeOfDay,
            lobbyPreviewCustomization = previewCustomization,
            enableLobbyDragRotate = true,
            modifier = Modifier.fillMaxSize(),
        )

        // High-contrast radial & edge vignette so side panels stay crisp without dimming the hero
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.80f),
                        0.18f to ObsidianBg.copy(alpha = 0.14f),
                        0.72f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.90f),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.62f),
                        0.24f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to ObsidianBg.copy(alpha = 0.62f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            // ── TOP BAR: Profile icon + name + level on left | Currencies + quick icons on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Top-left Player Profile card
                Row(
                    modifier = Modifier
                        .width(if (isWide) 270.dp else 224.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(CharcoalSurface.copy(alpha = 0.92f))
                        .border(1.dp, TacticalOrange.copy(alpha = 0.72f), RoundedCornerShape(7.dp))
                        .clickable { onNavigate(ScreenRoute.PROFILE) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("lobby_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.linearGradient(listOf(TacticalOrange, Color(0xFF7D2E16)))
                            )
                            .border(1.dp, Color(0xFFFFD099).copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(topStart = 4.dp))
                                .background(ObsidianBg.copy(alpha = 0.92f))
                                .padding(horizontal = 3.dp),
                        ) {
                            Text(
                                "${profile.level}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = TacticalGold,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                profile.username,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "LV ${profile.level}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = TacticalOrangeBright,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(ObsidianBg),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(xpRatio)
                                        .height(3.dp)
                                        .background(TacticalOrange),
                                )
                            }
                            Text(
                                rankTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = TacticalGold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                CurrencyChip(coins = profile.coins, diamonds = profile.diamonds)

                IconButton(
                    onClick = onToggleTime,
                    modifier = Modifier
                        .background(CharcoalSurface.copy(alpha = 0.90f), RoundedCornerShape(6.dp))
                        .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                ) {
                    Icon(
                        if (timeOfDay == TimeOfDay.DAY) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle day or night",
                        tint = if (timeOfDay == TimeOfDay.DAY) TacticalGold else TacticalBlue,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { showNotifications = !showNotifications },
                        modifier = Modifier
                            .testTag("lobby_notifications_button")
                            .background(CharcoalSurface.copy(alpha = 0.90f), RoundedCornerShape(6.dp))
                            .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = if (hasDailyReward) TacticalOrangeBright else TextPrimary,
                            modifier = Modifier.size(18.dp),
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
                        .background(CharcoalSurface.copy(alpha = 0.90f), RoundedCornerShape(6.dp))
                        .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Optional notification / toast banner
            AnimatedVisibility(
                visible = showNotifications || statusNotice != null,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .background(SlateCard.copy(alpha = 0.96f), RoundedCornerShape(6.dp))
                        .border(1.dp, TacticalOrange.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        statusNotice ?: if (hasDailyReward) "Daily reward ready to claim in Rewards." else "Local offline servers active. All 14 operators ready.",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "OK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = TacticalOrangeBright,
                        modifier = Modifier
                            .clickable {
                                showNotifications = false
                                statusNotice = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // ── MIDDLE 3-COLUMN STAGE: Left Inventory | Center 3D Showcase | Right Party & Invites
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // LEFT SIDE: Clearly labeled Inventory panels
                LobbyInventoryRail(
                    profile = profile,
                    modifier = Modifier
                        .width(leftWidth)
                        .fillMaxHeight(),
                    onOpenWeapons = { onNavigate(ScreenRoute.CHARACTER_CUSTOMIZE) },
                    onOpenInventory = { onNavigate(ScreenRoute.INVENTORY) },
                    onCycleOptic = {
                        engine.audioManager.playClick()
                        val next = (profile.customization.opticIndex + 1) % EquipmentManager.opticAttachments.size
                        engine.profileManager.updateCustomization { it.copy(opticIndex = next) }
                    },
                    onCycleGrip = {
                        engine.audioManager.playClick()
                        val next = (profile.customization.gripIndex + 1) % EquipmentManager.gripAttachments.size
                        engine.profileManager.updateCustomization { it.copy(gripIndex = next) }
                    },
                    onCycleMuzzle = {
                        engine.audioManager.playClick()
                        val next = (profile.customization.muzzleIndex + 1) % EquipmentManager.muzzleAttachments.size
                        engine.profileManager.updateCustomization { it.copy(muzzleIndex = next) }
                    },
                )

                // CENTER: Uncluttered 3D Character Showcase + Unlockable 14-Character Carousel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    // Top-center operator header & Unlock CTA if previewing locked character
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "${activeChar.name.uppercase()}  •  ${activeChar.callsign}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = TextPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(TacticalOrange.copy(alpha = 0.22f))
                                    .border(1.dp, TacticalOrange.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    activeChar.roleLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = TacticalOrangeBright,
                                )
                            }
                        }
                        Text(
                            "${activeOutfit.name}  •  ${activeWeapon.name}  •  Drag to rotate",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        if (!isUnlocked) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(TacticalGold)
                                    .clickable {
                                        val ok = engine.profileManager.unlockCharacter(
                                            activeChar.id,
                                            activeChar.unlockCoins,
                                            activeChar.defaultOutfitId,
                                        )
                                        if (ok) {
                                            engine.audioManager.playPickup()
                                            previewCharId = null
                                            statusNotice = "${activeChar.name} unlocked and equipped!"
                                        } else {
                                            statusNotice = "Need ${activeChar.unlockCoins} coins to unlock ${activeChar.name}."
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("lobby_unlock_char_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(14.dp))
                                Text(
                                    "UNLOCK • ${activeChar.unlockCoins} COINS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                                    color = ObsidianBg,
                                )
                            }
                        }
                    }

                    // Bottom-center Pose Selector + 14 Unlockable Characters Carousel
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val poses = listOf("IDLE", "READY", "SALUTE", "PROUD", "GUARD", "AIM", "SHADOW")
                            poses.forEachIndexed { idx, label ->
                                LobbyMiniChip(
                                    label = label,
                                    selected = lobbyPoseIndex == idx,
                                    accent = TacticalOrange,
                                    tag = "lobby_pose_$idx",
                                    onClick = { lobbyPoseIndex = idx },
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            EquipmentManager.characters.forEach { ch ->
                                val unlocked = profile.unlockedCharacters.contains(ch.id)
                                val selected = ch.id == showcaseCharId
                                CharacterCarouselCard(
                                    character = ch,
                                    selected = selected,
                                    unlocked = unlocked,
                                    onClick = {
                                        engine.audioManager.playClick()
                                        lobbyPoseIndex = ch.defaultPoseIndex
                                        if (unlocked) {
                                            previewCharId = null
                                            engine.profileManager.updateCustomization {
                                                it.copy(
                                                    characterId = ch.id,
                                                    outfitId = ch.defaultOutfitId,
                                                    hairStyleId = if (ch.archetype == "RANGER_CAP") "cap_beard" else "crop",
                                                )
                                            }
                                        } else {
                                            previewCharId = ch.id
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // RIGHT SIDE: Quick Team / Party Info, Invites & Join Requests
                LobbyPartyRail(
                    username = profile.username,
                    squadMembers = squadMembers,
                    friends = friends,
                    incomingRequests = incomingRequests,
                    autoFillEnabled = autoFillEnabled,
                    modifier = Modifier
                        .width(rightWidth)
                        .fillMaxHeight(),
                    onToggleAutoFill = {
                        engine.audioManager.playClick()
                        autoFillEnabled = !autoFillEnabled
                        multiplayer.toggleSquadFill(autoFillEnabled)
                        squadMembers = multiplayer.getSquadMembers()
                    },
                    onInviteFriend = { id ->
                        engine.audioManager.playClick()
                        multiplayer.inviteFriend(id)
                        friends = multiplayer.getFriends()
                    },
                    onAcceptRequest = { name ->
                        engine.audioManager.playPickup()
                        incomingRequests = incomingRequests.filterNot { it == name }
                        squadMembers = (squadMembers + com.example.game.systems.SquadMember("req_$name", name, "SQUAD", true, false)).take(3)
                        statusNotice = "$name joined your party!"
                    },
                    onDeclineRequest = { name ->
                        engine.audioManager.playClick()
                        incomingRequests = incomingRequests.filterNot { it == name }
                    },
                    onOpenFriends = { onNavigate(ScreenRoute.FRIENDS) },
                    onOpenSquad = { onNavigate(ScreenRoute.SQUAD) },
                )
            }

            Spacer(Modifier.height(6.dp))

            // ── BOTTOM LAUNCH BAR: Mode, Matchmaking/Map, Settings + Large Glowing START button on bottom right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Quick map backdrop pills on bottom-left
                if (isWide) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val mapLabels = listOf(
                            BattleMapId.DECCAN_ISLAND to "ISLAND",
                            BattleMapId.KAVERI_VALLEY to "KAVERI",
                            BattleMapId.THAR_OUTPOST to "THAR",
                            BattleMapId.HIMALAYAN_NIGHT to "RIDGE",
                        )
                        mapLabels.forEach { (map, short) ->
                            LobbyMiniChip(
                                label = short,
                                selected = selectedMap == map,
                                accent = TacticalBlue,
                                tag = "lobby_backdrop_${map.name.lowercase()}",
                                onClick = { onSelectMap(map) },
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Smaller quick action buttons clustered beside START: Mode, Matchmaking, Settings
                LobbyCompactDockButton(
                    eyebrow = "MODE",
                    title = selectedMode.title,
                    icon = Icons.Outlined.Tune,
                    accent = TacticalOrange,
                    tag = "lobby_mode_select",
                    onClick = { onNavigate(ScreenRoute.MODE_SELECT) },
                )

                LobbyCompactDockButton(
                    eyebrow = if (matchmakingActive) "QUEUEING" else "MATCHMAKING",
                    title = if (matchmakingActive) "READY • ${selectedMap.title.substringBefore(" ")}" else selectedMap.title,
                    icon = Icons.Outlined.Map,
                    accent = if (matchmakingActive) TacticalGreen else TacticalBlue,
                    tag = "lobby_map_select",
                    onClick = {
                        matchmakingActive = !matchmakingActive
                        onNavigate(ScreenRoute.MAP_SELECT)
                    },
                )

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CharcoalSurface.copy(alpha = 0.92f))
                        .border(1.dp, SteelBorder.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                        .clickable { onNavigate(ScreenRoute.SETTINGS) }
                        .testTag("lobby_dock_settings_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                GlowingStartButton(
                    text = "START",
                    subtext = if (matchmakingActive) "MATCH READY" else "DEPLOY • ${selectedMode.tag}",
                    modifier = Modifier.width(if (isWide) 196.dp else 166.dp),
                    onClick = onStartGame,
                )
            }
        }
    }
}

@Composable
private fun LobbyCompactDockButton(
    eyebrow: String,
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(CharcoalSurface.copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            Text(
                eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.8.sp),
                color = accent,
                maxLines = 1,
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LobbyMiniChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) SlateCardElevated.copy(alpha = 0.96f) else CharcoalSurface.copy(alpha = 0.82f),
        animationSpec = tween(150),
        label = "mini_chip_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else SteelBorder.copy(alpha = 0.72f),
        animationSpec = tween(150),
        label = "mini_chip_border",
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
            ),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
        )
    }
}
