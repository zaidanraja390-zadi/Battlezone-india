package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.PlayerProfile
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.EquipmentManager
import com.example.game.systems.GameEngine
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TacticalStatBar
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.TagBadge
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateCardElevated
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalBlue
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class OperatorMeta(
    val role: String,
    val trait: String,
    val mobility: Float,
    val armor: Float,
    val recon: Float,
    val accent: Color,
)

private fun operatorMetaFor(id: String): OperatorMeta = when (id) {
    "kabir" -> OperatorMeta("RANGER", "Street Assault", 0.86f, 0.76f, 0.84f, TacticalOrange)
    "aarav" -> OperatorMeta("RECON", "Ridge Traversal", 0.88f, 0.62f, 0.90f, TacticalOrange)
    "kavya" -> OperatorMeta("BREACHER", "Close-Quarters Control", 0.80f, 0.78f, 0.70f, TacticalBlue)
    "rohan" -> OperatorMeta("DEFENDER", "Sustained Armor", 0.60f, 0.94f, 0.68f, TacticalGold)
    "meera" -> OperatorMeta("MARKSMAN", "Long-Range Overwatch", 0.74f, 0.66f, 0.95f, TacticalGreen)
    else -> OperatorMeta("TACTICAL", "All-Terrain", 0.75f, 0.75f, 0.75f, TacticalBlue)
}

private fun outfitMaterialTag(id: String): String = when (id) {
    "rust_hoodie_vest" -> "Rust Hooded Vest • Cargo Twill • Tan Leather"
    "vanguard_orange" -> "Ballistic Cordura • Anodized Copper"
    "sentinel_blue" -> "Ripstop Slate • Matte Polymer"
    "desert_khaki" -> "Desert Canvas • Brushed Brass"
    "crimson_viper" -> "Oxblood Nylon • Carbon Plate"
    "himalayan_slate" -> "Insulated Gore-Shell • Titanium"
    else -> "Tactical Composite"
}

private fun skinFinishTag(id: String): String = when (id) {
    "carbon_steel" -> "Raw Machined Steel"
    "saffron_blaze" -> "Matte FDE / Anodized Copper"
    "electric_cobalt" -> "Brushed Slate Gunmetal"
    "crimson_tiger" -> "Baked Oxblood Cerakote"
    "arctic_ghost" -> "Sandblasted Tungsten"
    else -> "Cerakote Finish"
}

@Composable
fun CharacterSelectScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    onSelectCharacter: (String) -> Unit,
    onOpenCustomize: () -> Unit,
    onBack: () -> Unit,
) {
    val selected = EquipmentManager.characterById(profile.customization.characterId)
    val selectedMeta = operatorMetaFor(selected.id)
    val outfit = EquipmentManager.outfitById(profile.customization.outfitId)
    val weapon = EquipmentManager.weaponById(profile.customization.equippedWeaponId)
    val headgear = EquipmentManager.hairStyleById(profile.customization.hairStyleId)
    val accessory = EquipmentManager.accessoryById(profile.customization.accessoryId)
    var poseIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(
            title = "Operatives",
            subtitle = "Select operator & inspect tactical gear",
            coins = profile.coins,
            onBack = onBack,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left pane: Studio 3D Showcase + Pose Control + Equipped Gear Strip
            Box(
                modifier = Modifier
                    .weight(1.12f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, SteelBorder.copy(alpha = 0.9f), RoundedCornerShape(8.dp)),
            ) {
                GameGLSurfaceView(
                    engine = engine,
                    lobbyMode = true,
                    lobbyPoseIndex = poseIndex,
                    enableLobbyDragRotate = true,
                    lobbyVictoryPose = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to ObsidianBg.copy(alpha = 0.48f),
                                0.25f to Color.Transparent,
                                0.62f to Color.Transparent,
                                1.0f to ObsidianBg.copy(alpha = 0.88f),
                            )
                        )
                )

                // Top studio header: Rotate hint + pose selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TagBadge("360° Inspect", TacticalBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("IDLE", "READY", "SALUTE").forEachIndexed { idx, label ->
                            StudioPoseButton(
                                label = label,
                                active = poseIndex == idx,
                                onClick = { poseIndex = idx },
                            )
                        }
                    }
                }

                // Bottom studio dossier: active operative + equipped gear strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedContent(
                        targetState = selected,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "operator_dossier",
                    ) { op ->
                        val meta = operatorMetaFor(op.id)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TagBadge(op.callsign, meta.accent)
                                Text(
                                    "${meta.role}  •  ${meta.trait}",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                op.name.uppercase(),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 26.sp,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = TextPrimary,
                            )
                            Text(
                                op.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Active Gear Loadout Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GearSpecChip("OUTFIT", outfit.name, Modifier.weight(1f))
                        GearSpecChip("WEAPON", weapon.name, Modifier.weight(1f))
                        GearSpecChip("GEAR", "${headgear.name} / ${accessory.name}", Modifier.weight(1.1f))
                    }
                }
            }

            // Right pane: E-Sports Operator Roster + Stat Breakdown + Customize CTA
            Column(
                modifier = Modifier
                    .weight(0.98f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "ROSTER (${EquipmentManager.characters.size})",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = TextMuted,
                    )
                    Text(
                        "ACTIVE: ${selected.callsign}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                        color = selectedMeta.accent,
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(EquipmentManager.characters) { ch ->
                        val isSel = ch.id == profile.customization.characterId
                        val meta = operatorMetaFor(ch.id)
                        TacticalPanelCard(
                            selected = isSel,
                            onClick = { onSelectCharacter(ch.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("char_${ch.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CharcoalSurface)
                                            .border(
                                                1.dp,
                                                if (isSel) meta.accent else SteelBorder,
                                                RoundedCornerShape(4.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            ch.name.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = if (isSel) meta.accent else TextSecondary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                ch.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary,
                                            )
                                            Text(
                                                ch.callsign,
                                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                                color = meta.accent,
                                            )
                                        }
                                        Text(
                                            "${meta.role}  •  ${meta.trait}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isSel) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(meta.accent.copy(alpha = 0.18f))
                                                .border(1.dp, meta.accent, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected operative",
                                                tint = meta.accent,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TacticalStatBar("MOB", "${(meta.mobility * 100).toInt()}", meta.mobility, meta.accent, Modifier.weight(1f))
                                    TacticalStatBar("ARM", "${(meta.armor * 100).toInt()}", meta.armor, TacticalBlue, Modifier.weight(1f))
                                    TacticalStatBar("REC", "${(meta.recon * 100).toInt()}", meta.recon, TacticalGold, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                TacticalPrimaryButton(
                    text = "Customize Outfit & Weapons",
                    icon = Icons.Outlined.Tune,
                    onClick = onOpenCustomize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_customize_btn"),
                )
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
    val tabs = listOf("Outfits", "Gear & Hair", "Weapons", "Finishes")
    var tab by remember { mutableIntStateOf(0) }
    var poseIndex by remember { mutableIntStateOf(0) }
    val cust = profile.customization
    val activeOutfit = EquipmentManager.outfitById(cust.outfitId)
    val activeWeapon = EquipmentManager.weaponById(cust.equippedWeaponId)
    val activeSkin = EquipmentManager.skinById(cust.weaponSkinId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(
            title = "Loadout & Materials",
            subtitle = "Real-time 3D studio inspection",
            coins = profile.coins,
            onBack = onBack,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left pane: Full-height clean 3D studio turntable
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, SteelBorder.copy(alpha = 0.9f), RoundedCornerShape(8.dp)),
            ) {
                GameGLSurfaceView(
                    engine = engine,
                    lobbyMode = true,
                    lobbyPoseIndex = poseIndex,
                    enableLobbyDragRotate = true,
                    lobbyVictoryPose = false,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to ObsidianBg.copy(alpha = 0.42f),
                                0.25f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to ObsidianBg.copy(alpha = 0.82f),
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TagBadge("Drag to rotate", TacticalBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("IDLE", "READY", "SALUTE").forEachIndexed { idx, label ->
                            StudioPoseButton(
                                label = label,
                                active = poseIndex == idx,
                                onClick = { poseIndex = idx },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GearSpecChip("ACTIVE OUTFIT", "${activeOutfit.name} — ${outfitMaterialTag(activeOutfit.id)}")
                    GearSpecChip("ACTIVE WEAPON", "${activeWeapon.name}  •  ${activeSkin.name}")
                }
            }

            // Right pane: Segmented Tabs + Animated Options Content
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(CharcoalSurface)
                        .border(1.dp, SteelBorder.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = tab == idx
                        val tabBg by animateColorAsState(
                            if (active) SlateCardElevated else Color.Transparent,
                            animationSpec = tween(160),
                            label = "tab_bg",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(tabBg)
                                .border(
                                    1.dp,
                                    if (active) TacticalOrange.copy(alpha = 0.85f) else Color.Transparent,
                                    RoundedCornerShape(4.dp),
                                )
                                .clickable { tab = idx }
                                .testTag("custom_tab_$idx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.7.sp,
                                ),
                                color = if (active) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "custom_tab_content",
                    modifier = Modifier.weight(1f),
                ) { currentTab ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (currentTab) {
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
                                        // 3-tone material swatch block (primary / secondary / trim)
                                        Row(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(1.dp, SteelBorder, RoundedCornerShape(4.dp)),
                                        ) {
                                            Box(
                                                Modifier
                                                    .weight(1.4f)
                                                    .fillMaxHeight()
                                                    .background(Color(outfit.torsoRgb[0], outfit.torsoRgb[1], outfit.torsoRgb[2]))
                                            )
                                            Box(
                                                Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .background(Color(outfit.legRgb[0], outfit.legRgb[1], outfit.legRgb[2]))
                                            )
                                            Box(
                                                Modifier
                                                    .weight(0.55f)
                                                    .fillMaxHeight()
                                                    .background(Color(outfit.accentRgb[0], outfit.accentRgb[1], outfit.accentRgb[2]))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(outfit.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                outfitMaterialTag(outfit.id),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                when {
                                                    equipped -> "EQUIPPED"
                                                    unlocked -> "OWNED • TAP TO EQUIP"
                                                    else -> "UNLOCK FOR ${outfit.costCoins}"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                                                color = if (equipped) TacticalOrange else if (unlocked) TacticalGreen else TacticalGold,
                                            )
                                        }
                                        if (!unlocked) Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalGold, modifier = Modifier.size(18.dp))
                                        else if (equipped) Icon(Icons.Default.Check, contentDescription = "Equipped", tint = TacticalOrange, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            1 -> item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("HELMET & HAIRSTYLE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp), color = TacticalBlue)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(EquipmentManager.hairStyles) { hs ->
                                            TacticalPanelCard(selected = cust.hairStyleId == hs.id, onClick = { onSelectHair(hs.id) }) {
                                                Text(
                                                    hs.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text("HAIR SHADE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp), color = TacticalBlue)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(EquipmentManager.hairColors.indices.toList()) { idx ->
                                            val (name, rgb) = EquipmentManager.hairColors[idx]
                                            val sel = cust.hairColorIndex == idx
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSelectHairColor(idx) }
                                                    .padding(4.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(rgb[0], rgb[1], rgb[2]))
                                                        .border(if (sel) 2.dp else 1.dp, if (sel) TacticalOrange else SteelBorder, RoundedCornerShape(6.dp))
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(name, style = MaterialTheme.typography.labelSmall, color = if (sel) TextPrimary else TextSecondary)
                                            }
                                        }
                                    }
                                    Text("OPTICS & HEADGEAR", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp), color = TacticalBlue)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(EquipmentManager.accessories) { acc ->
                                            TacticalPanelCard(selected = cust.accessoryId == acc.id, onClick = { onSelectAccessory(acc.id) }) {
                                                Text(
                                                    acc.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                )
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
                                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(w.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
                                                    TagBadge("LV.$lvl", if (equipped) TacticalOrange else TacticalBlue)
                                                }
                                                Text(
                                                    "${w.category.label}  •  ${w.description}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (lvl < 5) {
                                                Row(
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { onUpgradeWeapon(w.id) }
                                                        .padding(vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(CharcoalSurface)
                                                            .border(1.dp, TacticalBlue.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Upgrade weapon", tint = TacticalBlue, modifier = Modifier.size(14.dp))
                                                        Text("$upCost", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TacticalGold)
                                                    }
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
                                        Row(
                                            modifier = Modifier
                                                .width(46.dp)
                                                .height(24.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(1.dp, SteelBorder, RoundedCornerShape(4.dp)),
                                        ) {
                                            Box(
                                                Modifier
                                                    .weight(1.7f)
                                                    .fillMaxHeight()
                                                    .background(Color(skin.primaryRgb[0], skin.primaryRgb[1], skin.primaryRgb[2]))
                                            )
                                            Box(
                                                Modifier
                                                    .weight(0.9f)
                                                    .fillMaxHeight()
                                                    .background(Color(skin.accentRgb[0], skin.accentRgb[1], skin.accentRgb[2]))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(skin.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                skinFinishTag(skin.id),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                when {
                                                    equipped -> "APPLIED"
                                                    unlocked -> "OWNED • TAP TO APPLY"
                                                    else -> "UNLOCK FOR ${skin.costCoins}"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                                                color = if (equipped) TacticalOrange else if (unlocked) TacticalGreen else TacticalGold,
                                            )
                                        }
                                        if (!unlocked) Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TacticalGold, modifier = Modifier.size(18.dp))
                                        else if (equipped) Icon(Icons.Default.Check, contentDescription = "Applied", tint = TacticalOrange, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(6.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GearSpecChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(CharcoalSurface.copy(alpha = 0.88f))
            .border(1.dp, SteelBorder.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp, fontSize = 9.sp),
            color = TextMuted,
            maxLines = 1,
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StudioPoseButton(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (active) SlateCardElevated.copy(alpha = 0.95f) else CharcoalSurface.copy(alpha = 0.78f))
                .border(1.dp, if (active) TacticalOrange else SteelBorder.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.7.sp,
                ),
                color = if (active) TextPrimary else TextSecondary,
            )
        }
    }
}
