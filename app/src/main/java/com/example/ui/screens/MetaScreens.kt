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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.model.AccountState
import com.example.game.model.AchievementItem
import com.example.game.model.FriendItem
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.LeaderboardEntry
import com.example.game.model.MissionItem
import com.example.game.model.PlayerProfile
import com.example.game.systems.EquipmentManager
import com.example.game.systems.SquadMember
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TacticalStatBar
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
fun ProfileScreen(
    profile: PlayerProfile,
    account: AccountState,
    rankTitle: String,
    xpNeeded: Int,
    achievements: List<AchievementItem>,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Operative Profile", subtitle = "ID: ${profile.playerId}", coins = profile.coins, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                TacticalPanelCard(borderColor = TacticalOrange, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(52.dp).clip(CircleShape).background(TacticalOrange.copy(alpha = 0.25f)).border(2.dp, TacticalOrange, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = TacticalOrange, modifier = Modifier.size(28.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.username, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                Text("$rankTitle • Level ${profile.level}", style = MaterialTheme.typography.titleMedium, color = TacticalBlue)
                                Text(if (account.isGuest) "Guest Mode (Local Storage)" else "Local Account: ${account.email}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        TacticalStatBar("XP PROGRESS", "${profile.xp} / $xpNeeded", profile.xp.toFloat() / xpNeeded.coerceAtLeast(1), TacticalOrange)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniStat("MATCHES", "${profile.matchesPlayed}")
                            MiniStat("WINS", "${profile.matchesWon}")
                            MiniStat("ELIMS", "${profile.totalEliminations}")
                            MiniStat("BEST TIME", "${profile.longestSurvivalSec}s")
                        }
                    }
                }
            }
            item { Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelLarge, color = TacticalGold) }
            items(achievements) { ach ->
                TacticalPanelCard(selected = ach.unlocked, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            TagBadge(if (ach.unlocked) "Unlocked" else "+${ach.rewardCoins}c", if (ach.unlocked) TacticalGreen else TacticalGold)
                        }
                        Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        TacticalStatBar("PROGRESS", "${ach.progress.coerceAtMost(ach.target)}/${ach.target}", ach.progress.toFloat() / ach.target.coerceAtLeast(1), if (ach.unlocked) TacticalGreen else TacticalBlue)
                    }
                }
            }
            item { Text("RECENT MATCH HISTORY", style = MaterialTheme.typography.labelLarge, color = TacticalBlue) }
            if (profile.matchHistory.isEmpty()) {
                item { Text("Complete your first match to see battle history here.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(profile.matchHistory.take(8)) { rec ->
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${rec.mode.title} • ${rec.mapId.title}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Rank #${rec.placement}/${rec.totalPlayers} • ${rec.eliminations} elims • ${rec.survivalSeconds}s", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            TagBadge(if (rec.victory) "WIN" else "DEFEAT", if (rec.victory) TacticalGreen else DangerCrimson)
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                    Text("SWITCH / SIGN OUT ACCOUNT", color = DangerCrimson, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
fun LeaderboardScreen(entries: List<LeaderboardEntry>, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Leaderboard", subtitle = "Offline ladder • Cloud sync ready", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().background(SlateCard, RoundedCornerShape(8.dp)).border(1.dp, TacticalBlue.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = TacticalBlue, modifier = Modifier.size(18.dp))
                    Text("Displaying local benchmark ladder. Global sync activates when a live server is connected.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            items(entries) { e ->
                TacticalPanelCard(selected = e.isSelf, borderColor = if (e.rank <= 3) TacticalGold else SteelBorder, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("#${e.rank}", style = MaterialTheme.typography.titleLarge, color = if (e.rank <= 3) TacticalGold else TextSecondary, modifier = Modifier.width(36.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (e.isSelf) "${e.name} (You)" else e.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Lv.${e.level} • ${e.tier}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${e.wins} Wins", style = MaterialTheme.typography.labelLarge, color = TacticalOrange)
                            Text("${e.eliminations} Elims", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsScreen(
    missions: List<MissionItem>,
    coins: Int,
    onClaim: (String) -> Unit,
    onBack: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val filtered = missions.filter { if (tab == 0) !it.isWeekly else it.isWeekly }
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Missions", subtitle = "Complete objectives for XP & coins", coins = coins, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly").forEachIndexed { i, title ->
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (tab == i) TacticalOrange else SlateCard).clickable { tab = i }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (tab == i) Color.White else TextSecondary)
                }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered) { m ->
                val ready = m.progress >= m.target && !m.claimed
                TacticalPanelCard(selected = ready, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(m.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            if (m.claimed) {
                                TagBadge("Claimed", TacticalGreen)
                            } else if (ready) {
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TacticalOrange).clickable { onClaim(m.id) }.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text("CLAIM", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            } else {
                                TagBadge("+${m.rewardCoins}c • +${m.rewardXp}XP", TacticalGold)
                            }
                        }
                        TacticalStatBar("OBJECTIVE", "${m.progress}/${m.target}", m.progress.toFloat() / m.target.coerceAtLeast(1), if (ready) TacticalOrange else TacticalBlue)
                    }
                }
            }
        }
    }
}

@Composable
fun RewardsScreen(
    profile: PlayerProfile,
    canClaimDaily: Boolean,
    streakCoins: Int,
    onClaimDaily: () -> Unit,
    onUnlockOutfit: (String, Int) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Rewards Vault", subtitle = "Daily bonuses & unlockable gear", coins = profile.coins, onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                TacticalPanelCard(borderColor = if (canClaimDaily) TacticalGold else SteelBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Redeem, contentDescription = null, tint = TacticalGold, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Daily Login Streak • Day ${profile.loginStreak}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("Claim +$streakCoins Battle Coins today.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        TacticalPrimaryButton(
                            text = if (canClaimDaily) "Claim +$streakCoins Coins" else "Claimed Today",
                            enabled = canClaimDaily,
                            accentStart = TacticalGold,
                            accentEnd = TacticalOrange,
                            onClick = onClaimDaily,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { Text("COSMETIC OUTFITS (NO PAY-TO-WIN)", style = MaterialTheme.typography.labelLarge, color = TacticalBlue) }
            items(EquipmentManager.outfits.filter { it.costCoins > 0 }) { o ->
                val owned = profile.unlockedOutfits.contains(o.id)
                TacticalPanelCard(selected = owned, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(o.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(if (owned) "Unlocked in Loadout" else "Cost: ${o.costCoins} Battle Coins", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (owned) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TacticalGreen)
                        } else {
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (profile.coins >= o.costCoins) TacticalOrange else SlateCard).clickable(enabled = profile.coins >= o.costCoins) { onUnlockOutfit(o.id, o.costCoins) }.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text("${o.costCoins}c", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsScreen(
    friends: List<FriendItem>,
    statusNotice: String,
    onInvite: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Friends", subtitle = "Offline squad roster", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { OfflineNoticeCard(statusNotice) }
            items(friends) { f ->
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Lv.${f.level} • ${f.rank} • ${f.status}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (f.invited) TacticalGreen.copy(alpha = 0.25f) else TacticalBlue.copy(alpha = 0.25f)).border(1.dp, if (f.invited) TacticalGreen else TacticalBlue, RoundedCornerShape(6.dp)).clickable { onInvite(f.id) }.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(if (f.invited) "INVITED" else "INVITE", style = MaterialTheme.typography.labelSmall, color = if (f.invited) TacticalGreen else TacticalBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SquadScreen(
    username: String,
    squad: List<SquadMember>,
    botFill: Boolean,
    statusNotice: String,
    onToggleBotFill: (Boolean) -> Unit,
    onDeploySquad: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Squad Lobby", subtitle = "4-Operative Team Battle setup", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { OfflineNoticeCard(statusNotice) }
            item {
                TacticalPanelCard(selected = true, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("$username (Leader)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Ready • Orange Team", style = MaterialTheme.typography.bodyMedium, color = TacticalOrange)
                        }
                        TagBadge("YOU", TacticalOrange)
                    }
                }
            }
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fill Empty Slots with AI Allies", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Adds 3 smart tactical bots in Team Battle.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = botFill, onCheckedChange = onToggleBotFill)
                    }
                }
            }
            items(squad) { m ->
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(m.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(m.callsign, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        TagBadge("AI READY", TacticalGreen)
                    }
                }
            }
        }
        Box(modifier = Modifier.padding(14.dp)) {
            TacticalPrimaryButton("Deploy Team Battle", onClick = onDeploySquad, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    languages: List<String>,
    onGraphics: (GraphicsQuality) -> Unit,
    onFps: (Int) -> Unit,
    onCameraSens: (Float) -> Unit,
    onAimSens: (Float) -> Unit,
    onMasterVol: (Float) -> Unit,
    onMusicVol: (Float) -> Unit,
    onSfxVol: (Float) -> Unit,
    onLanguage: (String) -> Unit,
    onVibration: (Boolean) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onPrivacyShare: (Boolean) -> Unit,
    onDebugRig: (Boolean) -> Unit,
    onControlScale: (Float) -> Unit,
    onJoystickX: (Float) -> Unit,
    onFireX: (Float) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg).safeDrawingPadding()) {
        TacticalTopBar(title = "Settings", subtitle = "Graphics, audio, controls & privacy", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SettingGroup("GRAPHICS & PERFORMANCE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GraphicsQuality.entries.forEach { q ->
                            val sel = q == settings.graphicsQuality
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) TacticalOrange else ObsidianBg)
                                    .border(1.dp, if (sel) TacticalOrange else SteelBorder, RoundedCornerShape(6.dp))
                                    .clickable { onGraphics(q) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(q.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    val activeQ = settings.graphicsQuality
                    Text(
                        "Draw ${activeQ.drawDistance.toInt()}m • Scale ${(activeQ.renderScale * 100).toInt()}% • ${if (activeQ.highResTextures) "HD Textures" else "Balanced Textures"} • ${if (activeQ.softShadows) "Soft Shadows" else "Basic Shadows"} • Foliage ${activeQ.grassTuftCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(30, 60).forEach { fps ->
                            val sel = fps == settings.targetFps
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (sel) TacticalBlue else ObsidianBg)
                                    .clickable { onFps(fps) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$fps FPS", style = MaterialTheme.typography.labelSmall, color = if (sel) ObsidianBg else TextPrimary)
                            }
                        }
                    }
                }
            }
            item {
                SettingGroup("SENSITIVITY & CONTROLS") {
                    SettingSlider("Camera Sensitivity", settings.cameraSensitivity, 0.3f..2.2f, onCameraSens)
                    SettingSlider("Aim (ADS) Sensitivity", settings.aimSensitivity, 0.2f..1.5f, onAimSens)
                    SettingSlider("Touch Control Scale", settings.controlLayout.buttonScale, 0.8f..1.3f, onControlScale)
                    SettingSlider("Joystick Horizontal Offset", settings.controlLayout.joystickOffsetX, -20f..60f, onJoystickX)
                    SettingSlider("Fire Button Offset", settings.controlLayout.fireOffsetX, -60f..20f, onFireX)
                }
            }
            item {
                SettingGroup("AUDIO") {
                    SettingSlider("Master Volume", settings.masterVolume, 0f..1f, onMasterVol)
                    SettingSlider("Lobby & Ambient Music", settings.musicVolume, 0f..1f, onMusicVol)
                    SettingSlider("Weapon & SFX Volume", settings.sfxVolume, 0f..1f, onSfxVol)
                }
            }
            item {
                SettingGroup("LANGUAGE & PREFERENCES") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        languages.take(3).forEach { lang ->
                            val sel = lang == settings.language
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (sel) TacticalOrange.copy(alpha = 0.25f) else ObsidianBg).border(1.dp, if (sel) TacticalOrange else SteelBorder, RoundedCornerShape(6.dp)).clickable { onLanguage(lang) }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lang, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                            }
                        }
                    }
                    SettingToggle("Vibration Feedback", settings.vibrationEnabled, onVibration)
                    SettingToggle("Reward & Mission Notifications", settings.notificationsEnabled, onNotifications)
                    SettingToggle("Share Match Stats (When Online)", settings.shareMatchStats, onPrivacyShare)
                    SettingToggle("Rig Debug Gizmos (Dev Overlay)", settings.debugRigOverlay, onDebugRig)
                }
            }
            item {
                OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = DangerCrimson)
                    Spacer(Modifier.size(6.dp))
                    Text("RESET ALL SETTINGS", color = DangerCrimson, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun OfflineNoticeCard(notice: String) {
    Row(
        modifier = Modifier.fillMaxWidth().background(SlateCard, RoundedCornerShape(8.dp)).border(1.dp, TacticalBlue.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.CloudOff, contentDescription = null, tint = TacticalBlue, modifier = Modifier.size(20.dp))
        Text(notice, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable () -> Unit) {
    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TacticalOrange)
            content()
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = TacticalBlue)
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = TacticalOrange, activeTrackColor = TacticalOrange, inactiveTrackColor = ObsidianBg),
        )
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = TacticalGold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
