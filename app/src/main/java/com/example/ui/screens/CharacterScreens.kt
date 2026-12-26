package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.PlayerProfile
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.EquipmentManager
import com.example.game.systems.GameEngine
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TacticalStatBar
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.TagBadge
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalBlue
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CharacterSelectScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    onSelectCharacter: (String) -> Unit,
    onOpenCustomize: () -> Unit,
    onBack: () -> Unit,
) {
    val selected = EquipmentManager.characterById(profile.customization.characterId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(title = "Operatives", subtitle = "Choose your 3D survivor", coins = profile.coins, onBack = onBack)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left pane: Live 3D rotating operative preview
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SteelBorder, RoundedCornerShape(12.dp)),
            ) {
                GameGLSurfaceView(
                    engine = engine,
                    lobbyMode = true,
                    enableLobbyDragRotate = true,
                    lobbyVictoryPose = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                        .border(1.dp, TacticalOrange.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                ) {
                    TagBadge(selected.callsign, TacticalOrange)
                    Spacer(Modifier.height(3.dp))
                    Text(selected.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(selected.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                }
            }

            // Right pane: Operative roster + Customize button
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(EquipmentManager.characters) { ch ->
                        val isSel = ch.id == profile.customization.characterId
                        TacticalPanelCard(
                            selected = isSel,
                            onClick = { onSelectCharacter(ch.id) },
                            modifier = Modifier.fillMaxWidth().testTag("char_${ch.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(ch.callsign, style = MaterialTheme.typography.labelSmall, color = TacticalBlue)
                                }
                                if (isSel) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = TacticalOrange, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                TacticalPrimaryButton(
                    text = "Customize Outfit & Weapons",
                    onClick = onOpenCustomize,
                    modifier = Modifier.fillMaxWidth().testTag("open_customize_btn"),
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun CharacterCustomizeScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    onSelectOutfit: (String, Int) -> Unit,
    onSelectHair: (String) -> Unit,
    onSelectHairColor: (Int) -> Unit,
    onSelectAccessory: (String) -> Unit,
    onSelectWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onSelectSkin: (String, Int) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = listOf("Outfits", "Hair", "Weapons", "Skins")
    var tab by remember { mutableIntStateOf(0) }
    val cust = profile.customization

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(title = "Loadout & Style", subtitle = "Live 3D operative preview", coins = profile.coins, onBack = onBack)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left pane: Tall full-height 3D operative preview in landscape
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SteelBorder, RoundedCornerShape(12.dp)),
            ) {
                GameGLSurfaceView(
                    engine = engine,
                    lobbyMode = true,
                    enableLobbyDragRotate = true,
                    lobbyVictoryPose = false,
                    modifier = Modifier.fillMaxSize(),
                )
                TagBadge(
                    "Drag to rotate",
                    TacticalBlue,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }

            // Right pane: Tabs + scrollable options list
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = tab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) TacticalOrange else SlateCard)
                                .border(1.dp, if (active) TacticalOrange else SteelBorder, RoundedCornerShape(6.dp))
                                .clickable { tab = idx }
                                .padding(vertical = 9.dp)
                                .testTag("custom_tab_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (tab) {
                        0 -> items(EquipmentManager.outfits) { outfit ->
                            val unlocked = profile.unlockedOutfits.contains(outfit.id)
                            val equipped = cust.outfitId == outfit.id
                            TacticalPanelCard(
                                selected = equipped,
                                onClick = { onSelectOutfit(outfit.id, outfit.costCoins) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(outfit.torsoRgb[0], outfit.torsoRgb[1], outfit.torsoRgb[2]))
                                            .border(2.dp, Color(outfit.accentRgb[0], outfit.accentRgb[1], outfit.accentRgb[2]), RoundedCornerShape(6.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(outfit.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            when {
                                                equipped -> "Equipped"
                                                unlocked -> "Tap to equip"
                                                else -> "Unlock for ${outfit.costCoins} coins"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (equipped) TacticalOrange else TextSecondary,
                                        )
                                    }
                                    if (!unlocked) Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalGold)
                                    else if (equipped) Icon(Icons.Default.Check, contentDescription = "Equipped", tint = TacticalGreen)
                                }
                            }
                        }
                        1 -> item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("HAIRSTYLE & HELMET", style = MaterialTheme.typography.labelLarge, color = TacticalBlue)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(EquipmentManager.hairStyles) { hs ->
                                        TacticalPanelCard(selected = cust.hairStyleId == hs.id, onClick = { onSelectHair(hs.id) }) {
                                            Text(hs.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                                        }
                                    }
                                }
                                Text("HAIR COLOR", style = MaterialTheme.typography.labelLarge, color = TacticalBlue)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(EquipmentManager.hairColors.indices.toList()) { idx ->
                                        val (name, rgb) = EquipmentManager.hairColors[idx]
                                        val sel = cust.hairColorIndex == idx
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.clickable { onSelectHairColor(idx) }.padding(2.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(rgb[0], rgb[1], rgb[2]))
                                                    .border(if (sel) 3.dp else 1.dp, if (sel) TacticalOrange else SteelBorder, CircleShape)
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(name, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }
                                Text("ACCESSORY", style = MaterialTheme.typography.labelLarge, color = TacticalBlue)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(EquipmentManager.accessories) { acc ->
                                        TacticalPanelCard(selected = cust.accessoryId == acc.id, onClick = { onSelectAccessory(acc.id) }) {
                                            Text(acc.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                                        }
                                    }
                                }
                            }
                        }
                        2 -> items(EquipmentManager.weapons) { w ->
                            val equipped = cust.equippedWeaponId == w.id
                            val lvl = profile.weaponLevels[w.id] ?: 1
                            val dmg = EquipmentManager.upgradedDamage(w, lvl).toInt()
                            val upCost = lvl * 300
                            TacticalPanelCard(
                                selected = equipped,
                                onClick = { onSelectWeapon(w.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${w.name}  Lv.$lvl", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text("${w.category.label} • ${w.description}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1)
                                        }
                                        if (lvl < 5) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(TacticalBlue.copy(alpha = 0.2f))
                                                    .border(1.dp, TacticalBlue, RoundedCornerShape(6.dp))
                                                    .clickable { onUpgradeWeapon(w.id) }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Default.ArrowUpward, contentDescription = "Upgrade", tint = TacticalBlue, modifier = Modifier.size(14.dp))
                                                Text("$upCost", style = MaterialTheme.typography.labelSmall, color = TacticalGold)
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TacticalStatBar("DMG", "$dmg", (dmg / 70f).coerceIn(0.1f, 1f), TacticalOrange, Modifier.weight(1f))
                                        TacticalStatBar("ROF", "${w.fireRate}", (w.fireRate / 12f).coerceIn(0.1f, 1f), TacticalBlue, Modifier.weight(1f))
                                        TacticalStatBar("RNG", "${w.range.toInt()}m", (w.range / 160f).coerceIn(0.1f, 1f), TacticalGreen, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        else -> items(EquipmentManager.weaponSkins) { skin ->
                            val unlocked = profile.unlockedSkins.contains(skin.id)
                            val equipped = cust.weaponSkinId == skin.id
                            TacticalPanelCard(
                                selected = equipped,
                                onClick = { onSelectSkin(skin.id, skin.costCoins) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(skin.primaryRgb[0], skin.primaryRgb[1], skin.primaryRgb[2]))
                                            .border(2.dp, Color(skin.accentRgb[0], skin.accentRgb[1], skin.accentRgb[2]), RoundedCornerShape(4.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(skin.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            when {
                                                equipped -> "Applied"
                                                unlocked -> "Tap to apply"
                                                else -> "Unlock for ${skin.costCoins} coins"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                    if (!unlocked) Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalGold)
                                    else if (equipped) Icon(Icons.Default.Check, contentDescription = "Applied", tint = TacticalGreen)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}
