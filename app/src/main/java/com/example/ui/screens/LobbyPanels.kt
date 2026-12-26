package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.CharacterDef
import com.example.game.model.FriendItem
import com.example.game.model.PlayerProfile
import com.example.game.systems.EquipmentManager
import com.example.game.systems.SquadMember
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

/**
 * Left-side high-contrast inventory panel rail displaying Weapon Slots, Backpack,
 * interactive Attachments, and Consumables.
 */
@Composable
internal fun LobbyInventoryRail(
    profile: PlayerProfile,
    modifier: Modifier = Modifier,
    onOpenWeapons: () -> Unit,
    onOpenInventory: () -> Unit,
    onCycleOptic: () -> Unit,
    onCycleGrip: () -> Unit,
    onCycleMuzzle: () -> Unit,
) {
    val primary = EquipmentManager.weaponById(profile.customization.equippedWeaponId)
    val secondary = EquipmentManager.weaponById(
        if (primary.id == "shakti_pistol") "rudra_ar" else "shakti_pistol"
    )
    val opticName = EquipmentManager.opticAttachments.getOrElse(profile.customization.opticIndex) { "Red Dot" }
    val gripName = EquipmentManager.gripAttachments.getOrElse(profile.customization.gripIndex) { "Angled Grip" }
    val muzzleName = EquipmentManager.muzzleAttachments.getOrElse(profile.customization.muzzleIndex) { "Compensator" }
    val pLevel = profile.weaponLevels[primary.id] ?: 1

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("lobby_inventory_rail"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. WEAPON SLOTS
        LobbyPanelBox(title = "WEAPONS", accent = TacticalOrange) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                WeaponSlotRow(
                    slotLabel = "PRIMARY",
                    name = primary.name,
                    badge = "LV $pLevel",
                    accent = TacticalOrange,
                    tag = "lobby_primary_weapon_slot",
                    onClick = onOpenWeapons,
                )
                WeaponSlotRow(
                    slotLabel = "SIDEARM",
                    name = secondary.name,
                    badge = "BACKUP",
                    accent = TacticalBlue,
                    tag = "lobby_secondary_weapon_slot",
                    onClick = onOpenWeapons,
                )
            }
        }

        // 2. BACKPACK
        LobbyPanelBox(
            title = "BACKPACK",
            accent = TacticalGold,
            onClick = onOpenInventory,
            tag = "lobby_inventory_btn",
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Backpack, contentDescription = "Backpack", tint = TacticalGold, modifier = Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("LV 2 RIG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("42 / 60", style = MaterialTheme.typography.labelSmall, color = TacticalGold)
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ObsidianBg),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.70f)
                                .height(4.dp)
                                .background(TacticalGold),
                        )
                    }
                }
            }
        }

        // 3. ATTACHMENTS (interactive real loadout selectors)
        LobbyPanelBox(title = "ATTACHMENTS", accent = TacticalBlue) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AttachmentCycleRow("OPTIC", opticName, TacticalBlue, "lobby_optic_chip", onCycleOptic)
                AttachmentCycleRow("GRIP", gripName, TacticalBlue, "lobby_grip_chip", onCycleGrip)
                AttachmentCycleRow("MUZZLE", muzzleName, TacticalBlue, "lobby_muzzle_chip", onCycleMuzzle)
            }
        }

        // 4. CONSUMABLES
        LobbyPanelBox(
            title = "CONSUMABLES",
            accent = TacticalGreen,
            onClick = onOpenInventory,
            tag = "lobby_consumables_panel",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ConsumablePill("MED", "x2", TacticalGreen, Icons.Outlined.LocalHospital)
                ConsumablePill("WALL", "x3", TacticalBlue, Icons.Outlined.Shield)
                ConsumablePill("BOOST", "x1", TacticalGold, Icons.Outlined.Build)
            }
        }
    }
}

@Composable
private fun WeaponSlotRow(
    slotLabel: String,
    name: String,
    badge: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(SlateCardElevated.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(slotLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp), color = accent)
            Text(name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = TextSecondary)
    }
}

@Composable
private fun AttachmentCycleRow(
    slot: String,
    value: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianBg.copy(alpha = 0.78f))
            .border(1.dp, SteelBorder.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(slot, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp), color = accent)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ConsumablePill(
    label: String,
    count: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text("$label $count", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = TextPrimary)
    }
}

/**
 * Right-side quick Team / Party info, Invites, and Incoming Join Requests rail.
 */
@Composable
internal fun LobbyPartyRail(
    username: String,
    squadMembers: List<SquadMember>,
    friends: List<FriendItem>,
    incomingRequests: List<String>,
    autoFillEnabled: Boolean,
    modifier: Modifier = Modifier,
    onToggleAutoFill: () -> Unit,
    onInviteFriend: (String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onOpenFriends: () -> Unit,
    onOpenSquad: () -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("lobby_party_rail"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. SQUAD / PARTY STATUS
        LobbyPanelBox(
            title = "SQUAD  ${(1 + squadMembers.size).coerceAtMost(4)}/4",
            accent = TacticalOrange,
            onClick = onOpenSquad,
            tag = "lobby_squad_btn",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PartyMemberLine(name = "$username (YOU)", role = "LEADER", ready = true, isSelf = true)
                squadMembers.take(3).forEach { m ->
                    PartyMemberLine(name = m.name, role = m.callsign, ready = m.ready, isSelf = false)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (autoFillEnabled) TacticalGreen.copy(alpha = 0.2f) else ObsidianBg)
                            .border(1.dp, if (autoFillEnabled) TacticalGreen else SteelBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onToggleAutoFill)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("lobby_autofill_toggle"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (autoFillEnabled) TacticalGreen else TextMuted)
                        )
                        Text(
                            if (autoFillEnabled) "FILL ON" else "SOLO",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (autoFillEnabled) TacticalGreen else TextSecondary,
                        )
                    }
                    Icon(Icons.Outlined.Groups, contentDescription = "Open squad", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // 2. INVITES
        LobbyPanelBox(
            title = "INVITES",
            accent = TacticalBlue,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                friends.take(3).forEach { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(ObsidianBg.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("LV ${f.level} • ${if (f.status.contains("Bot")) "READY" else "AWAY"}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = if (f.status.contains("Bot")) TacticalGreen else TextMuted, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (f.invited) TacticalGreen.copy(alpha = 0.22f) else TacticalBlue.copy(alpha = 0.22f))
                                .border(1.dp, if (f.invited) TacticalGreen else TacticalBlue, RoundedCornerShape(4.dp))
                                .clickable { onInviteFriend(f.id) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("lobby_invite_${f.id}"),
                        ) {
                            Text(
                                if (f.invited) "SENT" else "INVITE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = if (f.invited) TacticalGreen else TextPrimary,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenFriends)
                        .padding(vertical = 3.dp)
                        .testTag("lobby_friends_btn"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = TacticalBlue, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ALL FRIENDS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp), color = TacticalBlue)
                }
            }
        }

        // 3. JOIN REQUESTS
        LobbyPanelBox(title = "REQUESTS (${incomingRequests.size})", accent = TacticalGold) {
            if (incomingRequests.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    Icon(Icons.Outlined.GroupAdd, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text("No pending requests", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    incomingRequests.forEach { requester ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(ObsidianBg.copy(alpha = 0.78f))
                                .border(1.dp, TacticalGold.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                requester,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(TacticalGreen.copy(alpha = 0.25f))
                                        .border(1.dp, TacticalGreen, RoundedCornerShape(4.dp))
                                        .clickable { onAcceptRequest(requester) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Accept $requester", tint = TacticalGreen, modifier = Modifier.size(14.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(TacticalRed.copy(alpha = 0.22f))
                                        .border(1.dp, TacticalRed, RoundedCornerShape(4.dp))
                                        .clickable { onDeclineRequest(requester) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Decline $requester", tint = TacticalRed, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyMemberLine(
    name: String,
    role: String,
    ready: Boolean,
    isSelf: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelf) TacticalOrange.copy(alpha = 0.14f) else ObsidianBg.copy(alpha = 0.7f))
            .border(1.dp, if (isSelf) TacticalOrange.copy(alpha = 0.6f) else SteelBorder.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (ready) TacticalGreen else TextMuted)
            )
            Text(name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(role, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp), color = if (isSelf) TacticalOrangeBright else TextMuted, maxLines = 1)
    }
}

@Composable
internal fun LobbyPanelBox(
    title: String,
    accent: Color,
    tag: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val baseMod = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(7.dp))
        .background(CharcoalSurface.copy(alpha = 0.90f))
        .border(1.dp, SteelBorder.copy(alpha = 0.90f), RoundedCornerShape(7.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .let { if (tag != null) it.testTag(tag) else it }
        .padding(8.dp)

    Column(modifier = baseMod) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(10.dp)
                    .background(accent),
            )
            Text(
                title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
internal fun CharacterCarouselCard(
    character: CharacterDef,
    selected: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val outfit = EquipmentManager.outfitById(character.defaultOutfitId)
    val accent = Color(outfit.accentRgb[0], outfit.accentRgb[1], outfit.accentRgb[2])
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else SteelBorder.copy(alpha = 0.85f),
        animationSpec = tween(160),
        label = "char_card_border",
    )
    Column(
        modifier = Modifier
            .width(78.dp)
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (selected) SlateCardElevated.copy(alpha = 0.96f)
                else CharcoalSurface.copy(alpha = 0.86f)
            )
            .border(if (selected) 2.dp else 1.dp, borderCol, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("lobby_char_card_${character.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (!unlocked) {
                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalGold, modifier = Modifier.size(10.dp))
            }
            Text(
                character.name.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                ),
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            if (unlocked) character.roleLabel else "${character.unlockCoins} C",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.4.sp),
            color = if (unlocked) accent else TacticalGold,
            maxLines = 1,
        )
    }
}

/**
 * Large glowing START launch button with pulsing amber-orange aura.
 */
@Composable
internal fun GlowingStartButton(
    text: String = "START",
    subtext: String = "DEPLOY NOW",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "start_glow")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    Box(
        modifier = modifier
            .heightIn(min = 58.dp)
            .drawBehind {
                val pad = 7.dp.toPx()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TacticalOrangeBright.copy(alpha = glowAlpha),
                            TacticalOrange.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent,
                        ),
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(-pad, -pad),
                    size = androidx.compose.ui.geometry.Size(size.width + pad * 2, size.height + pad * 2),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Fill,
                )
            }
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFFF8C24), Color(0xFFE24E1B))
                )
            )
            .border(1.5.dp, Color(0xFFFFD099).copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .testTag("lobby_start_game_button"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "Start match",
                tint = ObsidianBg,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(
                    text,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.0.sp,
                    ),
                    color = ObsidianBg,
                    maxLines = 1,
                )
                Text(
                    subtext,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = ObsidianBg.copy(alpha = 0.78f),
                    maxLines = 1,
                )
            }
        }
    }
}
