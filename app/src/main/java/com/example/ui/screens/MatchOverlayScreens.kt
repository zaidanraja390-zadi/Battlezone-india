package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.model.EquipmentType
import com.example.game.model.HUDState
import com.example.game.model.MatchResultSummary
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.GameEngine
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.TagBadge
import com.example.ui.theme.DangerCrimson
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
fun InventoryScreen(
    hud: HUDState,
    onEquipWeapon: (String) -> Unit,
    onUseMedkit: () -> Unit,
    onUseShield: () -> Unit,
    onUseEnergy: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.96f))
            .safeDrawingPadding(),
    ) {
        TacticalTopBar(
            title = "Backpack & Gear",
            subtitle = "HP ${hud.health.toInt()} • Shield ${hud.shield.toInt()} • Lv.${hud.backpackTier} Pack",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(hud.inventoryItems) { item ->
                TacticalPanelCard(
                    selected = item.equipped,
                    onClick = {
                        when (item.type) {
                            EquipmentType.WEAPON -> item.weaponId?.let(onEquipWeapon)
                            EquipmentType.MEDKIT -> onUseMedkit()
                            EquipmentType.SHIELD -> onUseShield()
                            EquipmentType.ENERGY -> onUseEnergy()
                            else -> Unit
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            TagBadge(item.type.label, if (item.equipped) TacticalOrange else TacticalBlue)
                            Spacer(Modifier.height(4.dp))
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Text(
                            when {
                                item.type == EquipmentType.WEAPON && item.equipped -> "ACTIVE"
                                item.type == EquipmentType.MEDKIT || item.type == EquipmentType.SHIELD || item.type == EquipmentType.ENERGY -> "x${item.quantity} • USE"
                                else -> "Lv.${item.tier}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PauseScreen(
    onResume: () -> Unit,
    onSettings: () -> Unit,
    onRestart: () -> Unit,
    onLobby: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .background(SlateCard, RoundedCornerShape(14.dp))
                .border(1.5.dp, TacticalOrange.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TagBadge("Match Paused", TacticalOrange)
            Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
            TacticalPrimaryButton("Resume Match", icon = Icons.Default.PlayArrow, onClick = onResume, modifier = Modifier.fillMaxWidth().testTag("pause_resume_btn"))
            OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = TacticalBlue)
                Spacer(Modifier.size(8.dp))
                Text("SETTINGS", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = TacticalGold)
                Spacer(Modifier.size(8.dp))
                Text("RESTART MATCH", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = onLobby, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Home, contentDescription = null, tint = DangerCrimson)
                Spacer(Modifier.size(8.dp))
                Text("RETURN TO LOBBY", color = DangerCrimson, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun OutcomeScreen(
    engine: GameEngine,
    victory: Boolean,
    summary: MatchResultSummary?,
    onViewResults: () -> Unit,
    onRestart: () -> Unit,
    onLobby: () -> Unit,
) {
    val accent = if (victory) TacticalGold else DangerCrimson
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        GameGLSurfaceView(
            engine = engine,
            lobbyMode = true,
            lobbyVictoryPose = victory,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.45f), ObsidianBg.copy(alpha = 0.92f))))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    if (victory) "VICTORY ROYALE!" else "ELIMINATED",
                    style = MaterialTheme.typography.displayMedium,
                    color = accent,
                )
                if (summary != null) {
                    Text(
                        "Rank #${summary.placement}/${summary.totalPlayers} • ${summary.eliminations} Eliminations • +${summary.xpEarned} XP",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalPrimaryButton(
                    text = "View Match Breakdown",
                    onClick = onViewResults,
                    accentStart = accent,
                    accentEnd = TacticalOrange,
                    modifier = Modifier.fillMaxWidth().testTag("outcome_results_btn"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onRestart, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(8.dp)) {
                        Text("PLAY AGAIN", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(onClick = onLobby, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(8.dp)) {
                        Text("LOBBY", color = TacticalBlue, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun MatchResultsScreen(
    summary: MatchResultSummary?,
    onRestart: () -> Unit,
    onLobby: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        TacticalTopBar(
            title = "Match Results",
            subtitle = summary?.let { "${it.mode.title} • ${it.mapId.title}" } ?: "Latest report",
            onBack = onLobby,
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (summary == null) {
                Text("No completed match summary available yet.", color = TextSecondary)
            } else {
                TacticalPanelCard(borderColor = if (summary.victory) TacticalGold else DangerCrimson, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TagBadge(if (summary.victory) "Victory" else "Defeat", if (summary.victory) TacticalGreen else DangerCrimson)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatCell("PLACEMENT", "#${summary.placement}/${summary.totalPlayers}", TacticalGold)
                            StatCell("ELIMS", "${summary.eliminations}", TacticalOrange)
                            StatCell("DAMAGE", "${summary.damageDealt}", TacticalBlue)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatCell("SURVIVED", "${summary.survivalSeconds}s", TextPrimary)
                            StatCell("LOOT", "${summary.lootCollected}", TacticalGreen)
                            StatCell("SCORE", "${summary.score}", TacticalGold)
                        }
                    }
                }
                TacticalPanelCard(borderColor = TacticalBlue, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("REWARDS EARNED", style = MaterialTheme.typography.labelLarge, color = TacticalBlue)
                        Text("+${summary.xpEarned} Experience Points", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("+${summary.coinsEarned} Battle Coins", style = MaterialTheme.typography.titleMedium, color = TacticalGold)
                        if (summary.leveledUp) {
                            Spacer(Modifier.height(4.dp))
                            TagBadge("Level Up! Now Lv.${summary.newLevel}", TacticalGreen)
                        }
                    }
                }
            }
            TacticalPrimaryButton("Play Another Match", icon = Icons.Default.PlayArrow, onClick = onRestart, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = onLobby, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                Text("RETURN TO LOBBY", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}
