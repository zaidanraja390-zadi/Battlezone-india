package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.BattleMapId
import com.example.game.model.Difficulty
import com.example.game.model.GameMode
import com.example.game.model.TimeOfDay
import com.example.ui.components.LocalArtImage
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPrimaryButton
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
fun ModeSelectScreen(
    selectedMode: GameMode,
    difficulty: Difficulty,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onContinueToMap: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(title = "Game Modes", subtitle = "Choose your combat rules", onBack = onBack)

        // 2x2 Landscape grid for all 4 game modes
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeGridCard(GameMode.SURVIVAL, selectedMode, onSelectMode, Modifier.weight(1f).fillMaxHeight())
                ModeGridCard(GameMode.TEAM_BATTLE, selectedMode, onSelectMode, Modifier.weight(1f).fillMaxHeight())
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeGridCard(GameMode.TRAINING, selectedMode, onSelectMode, Modifier.weight(1f).fillMaxHeight())
                ModeGridCard(GameMode.OFFLINE, selectedMode, onSelectMode, Modifier.weight(1f).fillMaxHeight())
            }
        }

        // Compact bottom row: Difficulty selector + Continue CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectedMode != GameMode.TRAINING) {
                Row(
                    modifier = Modifier.weight(1.2f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Difficulty.entries.forEach { d ->
                        val active = d == difficulty
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TacticalOrange.copy(alpha = 0.22f) else SlateCard)
                                .border(if (active) 2.dp else 1.dp, if (active) TacticalOrange else SteelBorder, RoundedCornerShape(8.dp))
                                .clickable { onSelectDifficulty(d) }
                                .padding(vertical = 8.dp)
                                .testTag("diff_${d.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(d.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (active) TacticalOrange else TextPrimary)
                            Text("${d.enemyCount} Bots", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            } else {
                Text("Free target practice — no bot pressure", style = MaterialTheme.typography.bodyMedium, color = TacticalGreen, modifier = Modifier.weight(1.2f))
            }
            TacticalPrimaryButton(
                text = "Select Battlefield",
                onClick = onContinueToMap,
                modifier = Modifier.weight(0.95f).testTag("mode_continue_btn"),
            )
        }
    }
}

@Composable
private fun ModeGridCard(
    mode: GameMode,
    selectedMode: GameMode,
    onSelect: (GameMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sel = mode == selectedMode
    val accent = when (mode) {
        GameMode.SURVIVAL -> TacticalOrange
        GameMode.TEAM_BATTLE -> TacticalBlue
        GameMode.TRAINING -> TacticalGreen
        GameMode.OFFLINE -> TacticalGold
    }
    TacticalPanelCard(
        selected = sel,
        borderColor = if (sel) accent else SteelBorder,
        onClick = { onSelect(mode) },
        modifier = modifier.testTag("mode_${mode.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                TagBadge(mode.tag, accent)
                Spacer(Modifier.height(5.dp))
                Text(mode.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
            }
            if (sel) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = accent, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun MapSelectScreen(
    selectedMap: BattleMapId,
    timeOfDay: TimeOfDay,
    onSelectMap: (BattleMapId) -> Unit,
    onSetTimeOfDay: (TimeOfDay) -> Unit,
    onLaunchMatch: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(
            title = "Battlefields",
            subtitle = "Select terrain & lighting",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeOfDay.entries.forEach { tod ->
                        val active = tod == timeOfDay
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TacticalBlue.copy(alpha = 0.25f) else SlateCard)
                                .border(1.dp, if (active) TacticalBlue else SteelBorder, RoundedCornerShape(8.dp))
                                .clickable { onSetTimeOfDay(tod) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("tod_${tod.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (tod == TimeOfDay.DAY) Icons.Default.WbSunny else Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = if (active) TacticalGold else TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(tod.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            },
        )

        // Horizontally scrollable landscape map showcase (Deccan Island Big Map + 3 classic arenas)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BattleMapId.entries.forEach { map ->
                val sel = map == selectedMap
                Box(
                    modifier = Modifier
                        .width(if (map.isBigMap) 256.dp else 210.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) TacticalOrange else SteelBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectMap(map) }
                        .testTag("map_${map.name.lowercase()}"),
                ) {
                    LocalArtImage(
                        resId = map.previewRes,
                        contentDescription = stringResource(R.string.cd_map_preview),
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.90f))))
                    )
                    if (map.isBigMap) {
                        TagBadge("BIG MAP • 12 POIs", TacticalGold, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
                    }
                    if (sel) {
                        TagBadge("Selected", TacticalOrange, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                    ) {
                        Text(map.title.uppercase(), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(map.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                    }
                }
            }
        }

        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            TacticalPrimaryButton(
                text = "Deploy to ${selectedMap.title}",
                icon = Icons.Default.PlayArrow,
                onClick = onLaunchMatch,
                modifier = Modifier.fillMaxWidth().testTag("map_deploy_btn"),
            )
        }
    }
}

@Composable
fun TrainingHubScreen(
    onStartTraining: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(title = "Training Ground", subtitle = "Zero-pressure combat practice", onBack = onBack)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, TacticalGreen.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            ) {
                LocalArtImage(
                    resId = R.drawable.img_map_kaveri,
                    contentDescription = stringResource(R.string.cd_map_preview),
                    modifier = Modifier.fillMaxSize(),
                )
                Box(modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.40f)))
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    TagBadge("Unlimited Ammo", TacticalGreen)
                    Text("Abhyas Firing Range", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("WHAT TO PRACTICE", style = MaterialTheme.typography.labelLarge, color = TacticalOrange)
                        Text("• Left joystick for running, sprinting, and crouch-peeking.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• Right screen drag for smooth camera aim and ADS zoom.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• 12 regenerating targets at 14m, 24m, 34m, and 44m.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• Free XP & coin bonus for every target hit.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                TacticalPrimaryButton(
                    text = "Enter Training Range",
                    icon = Icons.Default.GpsFixed,
                    accentStart = TacticalGreen,
                    accentEnd = TacticalBlue,
                    onClick = onStartTraining,
                    modifier = Modifier.fillMaxWidth().testTag("start_training_btn"),
                )
            }
        }
    }
}
