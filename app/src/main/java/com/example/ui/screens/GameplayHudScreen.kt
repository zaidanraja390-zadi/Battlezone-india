package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.ControlLayout
import com.example.game.model.GameMode
import com.example.game.model.HUDState
import com.example.game.render3d.GameGLSurfaceView
import com.example.game.systems.GameEngine
import com.example.ui.theme.DangerCrimson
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
import com.example.ui.theme.ZoneBlue
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameplayHudScreen(
    engine: GameEngine,
    hud: HUDState,
    controlLayout: ControlLayout,
    onOpenPause: () -> Unit,
    onOpenInventory: () -> Unit,
    onFinishTraining: () -> Unit,
) {
    val scale = controlLayout.buttonScale.coerceIn(0.8f, 1.3f)
    var showFullMap by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // 1. Live full-screen 3D battlefield
        GameGLSurfaceView(
            engine = engine,
            lobbyMode = false,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Right-side camera drag look surface
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.58f)
                .align(Alignment.CenterEnd)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        engine.onLookDrag(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // 3. Damage / Outside Safe-Zone Screen Edge Vignette
        if (hud.damageFlashAlpha > 0.02f || hud.outsideSafeZone) {
            val alpha = maxOf(hud.damageFlashAlpha * 0.48f, if (hud.outsideSafeZone) 0.28f else 0f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(16.dp, (if (hud.outsideSafeZone) ZoneBlue else DangerCrimson).copy(alpha = alpha))
            )
        }

        // 4. Center Crosshair & Critical Headshot Hit Marker
        if (!hud.isParachuting) {
            CrosshairOverlay(
                isAiming = hud.isAiming,
                hitMarkerAlpha = hud.hitMarkerAlpha,
                isKill = hud.hitMarkerKill,
                isHeadshot = hud.hitMarkerHeadshot,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // 5. All HUD Overlays & Multi-Touch Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // TOP HUD ROW: Mini-map + Compass + Alive/Kills/Zone + Kill Feed/Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MiniMapRadar(
                        hud = hud,
                        modifier = Modifier
                            .size(86.dp)
                            .clickable { showFullMap = true }
                            .testTag("hud_minimap_btn"),
                    )
                    if (hud.currentPoiName != null) {
                        Text(
                            hud.currentPoiName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = TacticalGold,
                            maxLines = 1,
                            modifier = Modifier
                                .background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                                .border(1.dp, TacticalGold.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                    Text(
                        "${hud.fps} FPS • HS ${hud.headshots} • TAP MAP",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = TextSecondary,
                        modifier = Modifier
                            .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Rotating Tactical Compass Strip
                    CompassStrip(yawDeg = hud.playerYawDeg)

                    // Alive / Kills / Zone or Team Score pill
                    Row(
                        modifier = Modifier
                            .background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (hud.mode) {
                            GameMode.TEAM_BATTLE -> {
                                HudCounter("ORANGE", "${hud.teamOrangeScore}", TacticalOrange)
                                HudCounter("TIME", formatTimer(hud.matchTimeLimit - hud.matchSeconds), TextPrimary)
                                HudCounter("BLUE", "${hud.teamBlueScore}", TacticalBlue)
                            }
                            GameMode.TRAINING -> {
                                HudCounter("TARGETS", "${hud.targetsHit}", TacticalGreen)
                                HudCounter("SCORE", "${hud.score}", TacticalGold)
                            }
                            else -> {
                                HudCounter("ALIVE", "${hud.aliveCount}", TacticalOrange)
                                HudCounter("KILLS", "${hud.eliminations}", TacticalRed)
                                HudCounter(
                                    if (hud.safeZoneShrinking) "SHRINK!" else "ZONE",
                                    formatTimer(hud.zoneCountdown),
                                    if (hud.safeZoneShrinking || hud.outsideSafeZone) ZoneBlue else TextPrimary,
                                )
                            }
                        }
                    }

                    // Bold fiery Kill-Streak / Headshot Popup Banner
                    if (hud.streakBanner != null) {
                        Text(
                            hud.streakBanner,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                            color = Color.White,
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(listOf(TacticalRed.copy(alpha = 0.92f), TacticalOrange.copy(alpha = 0.92f))),
                                    RoundedCornerShape(6.dp),
                                )
                                .border(1.dp, TacticalGold, RoundedCornerShape(6.dp))
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                        )
                    } else if (hud.notificationBanner != null) {
                        Text(
                            hud.notificationBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalGold,
                            modifier = Modifier
                                .background(ObsidianBg.copy(alpha = 0.80f), RoundedCornerShape(6.dp))
                                .border(1.dp, TacticalGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }

                // Right top: Kill Feed + Pause
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (hud.mode == GameMode.TRAINING) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TacticalGreen.copy(alpha = 0.90f))
                                    .clickable { onFinishTraining() }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("hud_finish_training"),
                            ) {
                                Text("DONE", style = MaterialTheme.typography.labelSmall, color = ObsidianBg)
                            }
                        }
                        IconButton(
                            onClick = onOpenPause,
                            modifier = Modifier
                                .testTag("hud_pause_button")
                                .background(ObsidianBg.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                                .border(1.dp, SteelBorder, RoundedCornerShape(8.dp)),
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = stringResource(R.string.cd_pause), tint = TextPrimary)
                        }
                    }
                    hud.killFeed.take(2).forEach { entry ->
                        Text(
                            entry.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.isPlayerInvolved) TacticalGold else TextPrimary,
                            modifier = Modifier
                                .background(ObsidianBg.copy(alpha = 0.68f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // BOTTOM HUD & TOUCH CONTROLS
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // LEFT SIDE: Joystick + Sprint + Backpack
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.offset {
                        IntOffset(controlLayout.joystickOffsetX.roundToInt(), controlLayout.joystickOffsetY.roundToInt())
                    },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TacticalRoundAction(
                            icon = Icons.Default.DirectionsRun,
                            label = if (hud.isSprinting) "RUN" else "SPRINT",
                            active = hud.isSprinting,
                            accent = TacticalBlue,
                            cd = stringResource(R.string.cd_sprint),
                            tag = "hud_sprint_btn",
                            onClick = { engine.toggleSprint() },
                        )
                        TacticalRoundAction(
                            icon = Icons.Default.Backpack,
                            label = "BAG",
                            active = false,
                            accent = TacticalGold,
                            cd = stringResource(R.string.cd_inventory),
                            tag = "hud_inventory_btn",
                            onClick = onOpenInventory,
                        )
                    }
                    VirtualJoystick(
                        sizeDp = (108f * scale).dp,
                        onMove = { mx, my ->
                            engine.moveInputX = mx
                            engine.moveInputY = my
                        },
                    )
                }

                // CENTER BOTTOM: Altitude Meter (if parachuting) OR Health/Shield + Dual Weapon Quick-Switch Strip
                if (hud.isParachuting) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .background(ObsidianBg.copy(alpha = 0.80f), RoundedCornerShape(10.dp))
                            .border(1.5.dp, TacticalOrange, RoundedCornerShape(10.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text("PARACHUTE DESCENT", style = MaterialTheme.typography.labelLarge, color = TacticalGold)
                        Text("ALT ${hud.altitudeMeters}m", style = MaterialTheme.typography.displayMedium, color = TacticalOrange)
                        LinearProgressIndicator(
                            progress = { (hud.altitudeMeters / 45f).coerceIn(0f, 1f) },
                            color = TacticalOrange,
                            trackColor = SlateCard,
                            modifier = Modifier.width(180.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.width(248.dp),
                    ) {
                        if (hud.nearbyLootLabel != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TacticalGold.copy(alpha = 0.94f))
                                    .clickable { engine.interactPickup() }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .testTag("hud_pickup_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = stringResource(R.string.cd_interact), tint = ObsidianBg, modifier = Modifier.size(15.dp))
                                Text("TAKE: ${hud.nearbyLootLabel}", style = MaterialTheme.typography.labelSmall, color = ObsidianBg)
                            }
                        }

                        if (hud.isHealing) {
                            LinearProgressIndicator(
                                progress = { hud.healProgress },
                                color = TacticalGreen,
                                trackColor = SlateCard,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            )
                        }

                        // Armor + Health + Energy Bars
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBg.copy(alpha = 0.74f), RoundedCornerShape(8.dp))
                                .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().height(4.dp).background(SlateCard, RoundedCornerShape(2.dp))) {
                                Box(Modifier.fillMaxWidth((hud.shield / hud.maxShield).coerceIn(0f, 1f)).height(4.dp).background(TacticalBlue, RoundedCornerShape(2.dp)))
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).background(SlateCard, RoundedCornerShape(4.dp))) {
                                Box(
                                    Modifier
                                        .fillMaxWidth((hud.health / hud.maxHealth).coerceIn(0f, 1f))
                                        .height(8.dp)
                                        .background(if (hud.health > 35f) TacticalGreen else DangerCrimson, RoundedCornerShape(4.dp))
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("HP ${hud.health.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                                Text("VEST Lv.${hud.vestTier} • ${hud.shield.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TacticalBlue)
                                Text("EN ${hud.energy.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TacticalGold)
                            }
                        }

                        // Dual Weapon Quick-Switch Cards (slot 1 & slot 2 side by side!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hud.weaponSlots.take(2).forEachIndexed { idx, w ->
                                val active = idx == hud.activeWeaponSlot
                                val ammo = hud.weaponSlotAmmo.getOrNull(idx) ?: (0 to 0)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) ObsidianBg.copy(alpha = 0.88f) else ObsidianBg.copy(alpha = 0.56f))
                                        .border(if (active) 1.5.dp else 1.dp, if (active) TacticalOrange else SteelBorder, RoundedCornerShape(7.dp))
                                        .clickable { engine.switchWeapon(idx) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("hud_weapon_slot_$idx"),
                                ) {
                                    Text(
                                        w.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) TacticalOrange else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        if (active && hud.isReloading) "RELOAD..." else "${ammo.first}/${ammo.second}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) TacticalGold else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGHT SIDE: Combat Cluster (Fast Dive while dropping, OR Fire + Wall + Aim + Jump + Crouch + Reload + Heal)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.offset {
                        IntOffset(controlLayout.fireOffsetX.roundToInt(), controlLayout.fireOffsetY.roundToInt())
                    },
                ) {
                    if (hud.isParachuting) {
                        Box(
                            modifier = Modifier
                                .size((74f * scale).dp)
                                .clip(CircleShape)
                                .background(TacticalOrange)
                                .border(3.dp, Color.White, CircleShape)
                                .clickable { engine.toggleFastDive() }
                                .testTag("hud_fast_dive_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("DROP!", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TacticalRoundAction(
                                icon = Icons.Default.Shield,
                                label = "WALL ${hud.shieldWallCount}",
                                active = false,
                                accent = ZoneBlue,
                                cd = "Deploy energy shield wall",
                                tag = "hud_wall_btn",
                                onClick = { engine.deployShieldWall() },
                            )
                            TacticalRoundAction(
                                icon = Icons.Default.Healing,
                                label = "HEAL ${hud.medkitCount}",
                                active = hud.isHealing,
                                accent = TacticalGreen,
                                cd = stringResource(R.string.cd_heal),
                                tag = "hud_heal_btn",
                                onClick = { engine.useHealKit() },
                            )
                            TacticalRoundAction(
                                icon = Icons.Default.Refresh,
                                label = "RLD",
                                active = hud.isReloading,
                                accent = TacticalGold,
                                cd = stringResource(R.string.cd_reload),
                                tag = "hud_reload_btn",
                                onClick = { engine.startReload() },
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TacticalRoundAction(
                                icon = Icons.Default.KeyboardArrowDown,
                                label = "DUCK",
                                active = hud.isCrouching,
                                accent = TacticalBlue,
                                cd = stringResource(R.string.cd_crouch),
                                tag = "hud_crouch_btn",
                                onClick = { engine.toggleCrouch() },
                            )
                            TacticalRoundAction(
                                icon = Icons.Default.GpsFixed,
                                label = "ADS",
                                active = hud.isAiming,
                                accent = TacticalOrange,
                                cd = stringResource(R.string.cd_aim),
                                tag = "hud_aim_btn",
                                onClick = { engine.toggleAim() },
                            )
                            TacticalRoundAction(
                                icon = Icons.Default.KeyboardArrowUp,
                                label = "JUMP",
                                active = !hud.isGrounded,
                                accent = TacticalBlue,
                                cd = stringResource(R.string.cd_jump),
                                tag = "hud_jump_btn",
                                onClick = { engine.toggleJump() },
                            )
                            // Primary Hold-to-Fire button
                            Box(
                                modifier = Modifier
                                    .size((74f * scale).dp)
                                    .clip(CircleShape)
                                    .background(if (hud.isFiring) TacticalRed else TacticalOrange.copy(alpha = 0.90f))
                                    .border(3.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            engine.firePressed = true
                                            do {
                                                val event = awaitPointerEvent()
                                            } while (event.changes.any { it.pressed })
                                            engine.firePressed = false
                                        }
                                    }
                                    .testTag("hud_fire_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Whatshot,
                                    contentDescription = stringResource(R.string.cd_fire),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Full-screen Interactive Tactical Island Map Overlay
        if (showFullMap) {
            TacticalBigMapModal(
                hud = hud,
                onDismiss = { showFullMap = false },
            )
        }
    }
}

@Composable
private fun CompassStrip(yawDeg: Float) {
    val heading = ((-yawDeg % 360f) + 360f) % 360f
    val cardinal = when {
        heading < 22.5f || heading >= 337.5f -> "N"
        heading < 67.5f -> "NE"
        heading < 112.5f -> "E"
        heading < 157.5f -> "SE"
        heading < 202.5f -> "S"
        heading < 247.5f -> "SW"
        heading < 292.5f -> "W"
        else -> "NW"
    }
    Row(
        modifier = Modifier
            .background(ObsidianBg.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("‹", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        Text("${heading.toInt()}° $cardinal", color = TacticalGold, style = MaterialTheme.typography.labelSmall)
        Text("›", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun VirtualJoystick(
    sizeDp: androidx.compose.ui.unit.Dp,
    onMove: (Float, Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.45f))
            .border(2.dp, TextPrimary.copy(alpha = 0.35f), CircleShape)
            .pointerInput(Unit) {
                val radius = size.width * 0.42f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    fun updateFrom(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > radius) delta * (radius / dist) else delta
                        knob = clamped
                        onMove(clamped.x / radius, -clamped.y / radius)
                    }
                    updateFrom(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change != null) {
                            change.consume()
                            updateFrom(change.position)
                        }
                    } while (event.changes.any { it.pressed })
                    knob = Offset.Zero
                    onMove(0f, 0f)
                }
            }
            .testTag("hud_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(42.dp)
                .clip(CircleShape)
                .background(TacticalOrange.copy(alpha = 0.88f))
                .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape)
        )
    }
}

@Composable
private fun TacticalRoundAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    cd: String,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.90f) else ObsidianBg.copy(alpha = 0.68f))
            .border(1.5.dp, if (active) Color.White else accent.copy(alpha = 0.75f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = cd, tint = if (active) ObsidianBg else TextPrimary, modifier = Modifier.size(17.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
            color = if (active) ObsidianBg else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CrosshairOverlay(
    isAiming: Boolean,
    hitMarkerAlpha: Float,
    isKill: Boolean,
    isHeadshot: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(48.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val gap = if (isAiming) 5f else 9f
        val len = if (isAiming) 10f else 11f
        val col = if (isAiming) TacticalOrange else Color.White.copy(alpha = 0.92f)
        drawLine(col, Offset(c.x - gap - len, c.y), Offset(c.x - gap, c.y), 2.5f)
        drawLine(col, Offset(c.x + gap, c.y), Offset(c.x + gap + len, c.y), 2.5f)
        drawLine(col, Offset(c.x, c.y - gap - len), Offset(c.x, c.y - gap), 2.5f)
        drawLine(col, Offset(c.x, c.y + gap), Offset(c.x, c.y + gap + len), 2.5f)
        drawCircle(if (isAiming) DangerCrimson else TacticalOrange, radius = 2.8f, center = c)
        if (hitMarkerAlpha > 0.05f) {
            val hc = when {
                isKill || isHeadshot -> DangerCrimson
                else -> TacticalGold
            }.copy(alpha = hitMarkerAlpha)
            drawLine(hc, Offset(c.x - 16f, c.y - 16f), Offset(c.x - 6f, c.y - 6f), if (isHeadshot) 4.5f else 3.5f)
            drawLine(hc, Offset(c.x + 16f, c.y - 16f), Offset(c.x + 6f, c.y - 6f), if (isHeadshot) 4.5f else 3.5f)
            drawLine(hc, Offset(c.x - 16f, c.y + 16f), Offset(c.x - 6f, c.y + 6f), if (isHeadshot) 4.5f else 3.5f)
            drawLine(hc, Offset(c.x + 16f, c.y + 16f), Offset(c.x + 6f, c.y + 6f), if (isHeadshot) 4.5f else 3.5f)
        }
    }
}

@Composable
private fun MiniMapRadar(hud: HUDState, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (hud.isBigMap) Color(0xFF0B4F6C) else ObsidianBg.copy(alpha = 0.80f))
            .border(1.5.dp, SteelBorder, RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val scale = (w * 0.48f) / hud.mapHalfSize.coerceAtLeast(1f)

            if (hud.isBigMap) {
                // Tropical island shoreline + green land + paved loop road + central river
                drawCircle(Color(0xFFD8BE82), radius = 196f * scale, center = Offset(cx, cy))
                drawCircle(Color(0xFF2E6F3A), radius = 176f * scale, center = Offset(cx, cy))
                drawCircle(Color(0xFF4B4D52), radius = 112f * scale, center = Offset(cx, cy), style = Stroke(width = 2.4f))
                val riverPath = Path().apply {
                    for (zStep in -175..175 step 14) {
                        val rx = cx + sin(zStep * 0.015f) * 26f * scale
                        val ry = cy + zStep * scale
                        if (zStep == -175) moveTo(rx, ry) else lineTo(rx, ry)
                    }
                }
                drawPath(riverPath, Color(0xFF148FB5), style = Stroke(width = 3.2f))
                hud.mapPois.forEach { poi ->
                    drawCircle(
                        if (poi.highLoot) TacticalGold else Color.White.copy(alpha = 0.72f),
                        radius = if (poi.highLoot) 2.2f else 1.5f,
                        center = Offset(cx + poi.x * scale, cy + poi.z * scale),
                    )
                }
            }

            drawCircle(
                color = ZoneBlue,
                radius = (hud.safeZoneRadius * scale).coerceAtLeast(2f),
                center = Offset(cx + hud.safeZoneCenterX * scale, cy + hud.safeZoneCenterZ * scale),
                style = Stroke(width = 2f),
            )
            // Supply airdrop red marker on mini-map
            if (hud.supplyDropX != null && hud.supplyDropZ != null) {
                val ax = cx + hud.supplyDropX * scale
                val ay = cy + hud.supplyDropZ * scale
                drawCircle(DangerCrimson, radius = 4.5f, center = Offset(ax, ay))
                drawCircle(Color.White, radius = 2.0f, center = Offset(ax, ay))
            }
            hud.miniMapBlips.forEach { b ->
                val bx = cx + b.x * scale
                val by = cy + b.z * scale
                if (bx in 0f..w && by in 0f..h) {
                    val col = when {
                        b.isEnemy -> DangerCrimson
                        b.isAlly -> TacticalGreen
                        else -> TacticalGold
                    }
                    drawCircle(col, radius = if (b.isLoot) 1.9f else 3.0f, center = Offset(bx, by))
                }
            }
            val px = cx + hud.playerX * scale
            val py = cy + hud.playerZ * scale
            val rad = Math.toRadians(hud.playerYawDeg.toDouble())
            val fx = (-sin(rad)).toFloat()
            val fy = (-cos(rad)).toFloat()
            val rx = cos(rad).toFloat()
            val ry = (-sin(rad)).toFloat()
            val path = Path().apply {
                moveTo(px + fx * 6.5f, py + fy * 6.5f)
                lineTo(px - fx * 4.5f + rx * 4f, py - fy * 4.5f + ry * 4f)
                lineTo(px - fx * 4.5f - rx * 4f, py - fy * 4.5f - ry * 4f)
                close()
            }
            drawPath(path, TacticalOrange)
        }
    }
}

@Composable
private fun TacticalBigMapModal(
    hud: HUDState,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f))
            .clickable(onClick = onDismiss)
            .safeDrawingPadding()
            .padding(12.dp)
            .testTag("hud_full_map_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(420.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SlateCard)
                .border(1.5.dp, TacticalBlue, RoundedCornerShape(14.dp))
                .clickable(enabled = false) {}
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "${hud.mapId.title.uppercase()} (${hud.mapId.terrainSize.toInt()}M)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        if (hud.isBigMap) "12 Named POIs • Gold = High Loot" else "Tactical Zone View",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalGold,
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(TacticalOrange)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("hud_close_map_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("CLOSE", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (hud.isBigMap) Color(0xFF0A4964) else ObsidianBg)
                    .border(1.dp, SteelBorder, RoundedCornerShape(10.dp)),
            ) {
                val boxW = maxWidth
                val boxH = maxHeight
                val half = hud.mapHalfSize.coerceAtLeast(1f)
                val mapSpan = minOf(boxW.value, boxH.value)
                val originX = (boxW.value - mapSpan) * 0.5f
                val originY = (boxH.value - mapSpan) * 0.5f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val scale = (minOf(size.width, size.height) * 0.46f) / half

                    if (hud.isBigMap) {
                        // Island shoreline, beach sand, lush interior, loop road, central river & 3 bridges
                        drawCircle(Color(0xFF0F6B8C), radius = 212f * scale, center = Offset(cx, cy))
                        drawCircle(Color(0xFFE0C484), radius = 196f * scale, center = Offset(cx, cy))
                        drawCircle(Color(0xFF2D6E39), radius = 176f * scale, center = Offset(cx, cy))
                        drawCircle(Color(0xFF3E8342), radius = 136f * scale, center = Offset(cx, cy))
                        drawCircle(Color(0xFF4F5359), radius = 112f * scale, center = Offset(cx, cy), style = Stroke(width = 6f))
                        val riverPath = Path().apply {
                            for (zStep in -182..182 step 10) {
                                val rx = cx + sin(zStep * 0.015f) * 26f * scale
                                val ry = cy + zStep * scale
                                if (zStep == -182) moveTo(rx, ry) else lineTo(rx, ry)
                            }
                        }
                        drawPath(riverPath, Color(0xFF1497C0), style = Stroke(width = 10f))
                        for (bz in floatArrayOf(-82f, 2f, 84f)) {
                            val bx = cx + sin(bz * 0.015f) * 26f * scale
                            val by = cy + bz * scale
                            drawLine(TacticalOrange, Offset(bx - 16f * scale, by), Offset(bx + 16f * scale, by), strokeWidth = 5f)
                        }
                    }

                    // Current safe zone & next target zone
                    drawCircle(
                        color = ZoneBlue,
                        radius = (hud.safeZoneRadius * scale).coerceAtLeast(4f),
                        center = Offset(cx + hud.safeZoneCenterX * scale, cy + hud.safeZoneCenterZ * scale),
                        style = Stroke(width = 3.5f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.6f),
                        radius = (hud.nextZoneRadius * scale).coerceAtLeast(2f),
                        center = Offset(cx + hud.safeZoneCenterX * scale, cy + hud.safeZoneCenterZ * scale),
                        style = Stroke(width = 2f),
                    )

                    if (hud.supplyDropX != null && hud.supplyDropZ != null) {
                        val ax = cx + hud.supplyDropX * scale
                        val ay = cy + hud.supplyDropZ * scale
                        drawCircle(DangerCrimson, radius = 8f, center = Offset(ax, ay))
                        drawCircle(Color.White, radius = 3.5f, center = Offset(ax, ay))
                    }

                    hud.miniMapBlips.filter { !it.isLoot }.forEach { b ->
                        val col = if (b.isEnemy) DangerCrimson else TacticalGreen
                        drawCircle(col, radius = 5f, center = Offset(cx + b.x * scale, cy + b.z * scale))
                    }

                    val px = cx + hud.playerX * scale
                    val py = cy + hud.playerZ * scale
                    val rad = Math.toRadians(hud.playerYawDeg.toDouble())
                    val fx = (-sin(rad)).toFloat()
                    val fy = (-cos(rad)).toFloat()
                    val rx = cos(rad).toFloat()
                    val ry = (-sin(rad)).toFloat()
                    val arrow = Path().apply {
                        moveTo(px + fx * 11f, py + fy * 11f)
                        lineTo(px - fx * 7f + rx * 6.5f, py - fy * 7f + ry * 6.5f)
                        lineTo(px - fx * 7f - rx * 6.5f, py - fy * 7f - ry * 6.5f)
                        close()
                    }
                    drawPath(arrow, TacticalOrange)
                }

                // Crisp named POI labels placed directly over the island map
                hud.mapPois.forEach { poi ->
                    val fracX = ((poi.x / half) * 0.46f + 0.5f).coerceIn(0.08f, 0.92f)
                    val fracY = ((poi.z / half) * 0.46f + 0.5f).coerceIn(0.08f, 0.92f)
                    Text(
                        poi.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = if (poi.highLoot) TacticalGold else Color.White,
                        maxLines = 1,
                        modifier = Modifier
                            .offset(
                                x = (originX + mapSpan * fracX - 28f).dp,
                                y = (originY + mapSpan * fracY - 8f).dp,
                            )
                            .background(ObsidianBg.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HudCounter(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

private fun formatTimer(sec: Float): String {
    val s = sec.toInt().coerceAtLeast(0)
    val m = s / 60
    val r = s % 60
    return "%d:%02d".format(m, r)
}
