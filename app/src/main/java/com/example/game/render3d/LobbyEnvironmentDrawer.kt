package com.example.game.render3d

import com.example.game.model.BattleMapId
import com.example.game.model.TimeOfDay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders animated, map-themed 3D environments for the Lobby Showcase:
 *   - KAVERI_VALLEY: emerald ridges, misty mountain peaks, shimmering river, fort arch, pines & glowing lanterns
 *   - THAR_OUTPOST: golden dunes, sandstone fort battlements, watchtower w/ spinning radar & desert palms
 *   - HIMALAYAN_NIGHT: icy alpine peaks, bunker depot, snow-frosted pines, glowing orange flares & snowfall
 * Plus rotating holographic pedestal rings and sweeping translucent volumetric spotlights.
 */
object LobbyEnvironmentDrawer {

    fun draw(
        renderer: BattlezoneRenderer,
        mapId: BattleMapId,
        timeOfDay: TimeOfDay,
        phase: Float,
    ) {
        val isNight = timeOfDay == TimeOfDay.NIGHT
        val accentA = when (mapId) {
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(1.0f, 0.42f, 0.12f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(1.0f, 0.62f, 0.14f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.10f, 0.80f, 1.0f)
        }
        val accentB = when (mapId) {
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.0f, 0.82f, 1.0f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.95f, 0.28f, 0.16f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(1.0f, 0.38f, 0.12f)
        }

        // 1. World horizon floor & distant map terrain silhouettes
        when (mapId) {
            BattleMapId.KAVERI_VALLEY -> drawKaveriBackdrop(renderer, isNight, phase)
            BattleMapId.THAR_OUTPOST -> drawTharBackdrop(renderer, isNight, phase)
            BattleMapId.HIMALAYAN_NIGHT -> drawHimalayanBackdrop(renderer, isNight, phase)
        }

        // 2. Hero Command Pedestal with counter-rotating glowing holographic rings
        val deckR = 0.10f; val deckG = 0.13f; val deckB = 0.18f
        renderer.drawDisc(0f, -0.18f, 0f, 2.65f, deckR * 0.7f, deckG * 0.7f, deckB * 0.8f, 1f, false, spec = 0.6f)
        renderer.drawCylinder(0f, -0.18f, 0f, 2.65f, 0.14f, deckR * 1.1f, deckG * 1.1f, deckB * 1.2f, 1f, false, spec = 0.7f)
        renderer.drawDisc(0f, 0.0f, 0f, 1.78f, deckR, deckG, deckB, 1f, false, spec = 0.75f)
        renderer.drawCylinder(0f, -0.04f, 0f, 1.78f, 0.12f, accentA[0], accentA[1], accentA[2], 0.90f, true)

        // Pulsing holographic concentric rings
        val pulse = 0.65f + 0.30f * sin(phase * 2.4f)
        renderer.drawRing(0f, 0.02f, 0f, 1.0f, phase * 26f, accentA[0], accentA[1], accentA[2], 0.82f * pulse)
        renderer.drawRing(0f, 0.03f, 0f, 1.16f, -phase * 18f, accentB[0], accentB[1], accentB[2], 0.70f)
        // Floating orbiting tick segments around outer ring
        for (i in 0 until 8) {
            val ang = phase * 0.55f + i * (Math.PI.toFloat() * 0.25f)
            val rx = cos(ang) * 2.28f
            val rz = sin(ang) * 2.28f
            renderer.drawCubeRot(
                rx, 0.05f + sin(phase * 2f + i) * 0.03f, rz,
                0.28f, 0.05f, 0.08f,
                Math.toDegrees(-ang.toDouble()).toFloat(),
                accentB[0], accentB[1], accentB[2],
                unlit = true,
            )
        }

        // Twin glowing angled side pylons framing the operative
        drawSidePylon(renderer, -2.55f, -1.6f, accentA, phase)
        drawSidePylon(renderer, 2.55f, -1.6f, accentB, phase + 1.4f)

        // Soft grounded shadow directly under hero
        renderer.drawDisc(0f, 0.025f, 0f, 0.72f, 0f, 0f, 0f, 0.50f, true)

        // 3. Sweeping translucent volumetric spotlight cones overhead
        val swayA = sin(phase * 0.7f) * 0.5f
        val swayB = cos(phase * 0.55f) * 0.5f
        renderer.drawBeam(-2.8f + swayA, 0.0f, -0.8f, 2.6f, 6.2f, -14f, accentA[0], accentA[1], accentA[2], if (isNight) 0.14f else 0.08f)
        renderer.drawBeam(2.8f + swayB, 0.0f, -0.8f, 2.6f, 6.2f, 14f, accentB[0], accentB[1], accentB[2], if (isNight) 0.14f else 0.08f)

        // 4. Atmospheric drifting particles (golden embers, desert sand dust, or crisp alpine snow)
        val count = 26
        for (i in 0 until count) {
            if (mapId == BattleMapId.HIMALAYAN_NIGHT) {
                val t = ((phase * 0.28f + i * 0.17f) % 1f)
                val px = sin(i * 2.3f + phase * 0.4f) * 5.8f
                val py = 4.6f - t * 4.8f
                val pz = -3.8f + cos(i * 1.9f) * 3.2f
                renderer.drawCube(px, py, pz, 0.055f, 0.055f, 0.055f, 0.92f, 0.96f, 1.0f, 0.72f, true)
            } else {
                val t = ((phase * 0.26f + i * 0.19f) % 1f)
                val px = sin(i * 2.1f + phase * 0.45f) * 4.6f
                val py = t * 4.2f
                val pz = -3.4f + cos(i * 1.5f) * 2.4f
                val pc = if (mapId == BattleMapId.THAR_OUTPOST && i % 2 == 0) floatArrayOf(1f, 0.72f, 0.30f) else accentA
                renderer.drawCube(px, py, pz, 0.048f, 0.048f, 0.048f, pc[0], pc[1], pc[2], (1f - t) * 0.82f, true)
            }
        }
    }

    private fun drawSidePylon(renderer: BattlezoneRenderer, x: Float, z: Float, accent: FloatArray, phase: Float) {
        renderer.drawCube(x, 1.6f, z, 0.24f, 3.2f, 0.24f, 0.10f, 0.13f, 0.18f, spec = 0.6f)
        renderer.drawCube(x, 0.2f, z, 0.46f, 0.4f, 0.46f, 0.14f, 0.17f, 0.22f, spec = 0.6f)
        val glowH = 2.4f + sin(phase * 3f) * 0.15f
        renderer.drawCube(x * 0.97f, 1.6f, z + 0.13f, 0.07f, glowH, 0.04f, accent[0], accent[1], accent[2], 0.95f, true)
    }

    private fun drawKaveriBackdrop(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float) {
        val g = if (isNight) floatArrayOf(0.08f, 0.15f, 0.12f) else floatArrayOf(0.18f, 0.34f, 0.18f)
        val h = if (isNight) floatArrayOf(0.10f, 0.18f, 0.16f) else floatArrayOf(0.24f, 0.38f, 0.20f)
        val m = if (isNight) floatArrayOf(0.10f, 0.14f, 0.22f) else floatArrayOf(0.28f, 0.35f, 0.40f)

        // Lush ground slab & shimmering river cutting across mid-ground
        renderer.drawCube(0f, -0.45f, -6f, 44f, 0.5f, 28f, g[0], g[1], g[2])
        val shimmer = 0.05f * sin(phase * 2.1f)
        renderer.drawCube(0f, -0.18f, -5.8f, 44f, 0.08f, 3.6f, 0.08f + shimmer, 0.40f + shimmer, 0.64f, 0.85f, false, spec = 0.9f)
        // Animated river highlight ripples
        for (i in 0 until 5) {
            val rx = ((i * 5.2f + phase * 1.4f) % 24f) - 12f
            renderer.drawCube(rx, -0.13f, -5.5f + (i % 2) * 0.9f, 2.2f, 0.03f, 0.18f, 0.58f, 0.86f, 1.0f, 0.42f, true)
        }

        // Ancient stone fort archway spanning behind hero
        renderer.drawCube(-4.6f, 2.0f, -8.8f, 1.6f, 4.4f, 1.6f, 0.38f, 0.32f, 0.26f)
        renderer.drawCube(4.6f, 2.0f, -8.8f, 1.6f, 4.4f, 1.6f, 0.38f, 0.32f, 0.26f)
        renderer.drawCube(0f, 4.1f, -8.8f, 11.2f, 0.95f, 1.5f, 0.42f, 0.35f, 0.28f)
        // Warm saffron glowing hanging lanterns on fort arch
        val lGlow = 0.85f + 0.15f * sin(phase * 4.5f)
        renderer.drawCube(-3.1f, 3.1f, -8.1f, 0.28f, 0.38f, 0.28f, 1.0f * lGlow, 0.58f * lGlow, 0.16f, 1f, true)
        renderer.drawCube(3.1f, 3.1f, -8.1f, 0.28f, 0.38f, 0.28f, 1.0f * lGlow, 0.58f * lGlow, 0.16f, 1f, true)

        // Watchtower w/ rotating radar dish on right ridge
        drawMiniWatchtower(renderer, 7.6f, 0f, -11.5f, phase, floatArrayOf(0.32f, 0.34f, 0.38f), floatArrayOf(0.24f, 0.26f, 0.30f))

        // Lush layered hills & misty mountains on horizon
        renderer.drawPyramid(-10f, -0.3f, -16f, 14f, 8.5f, 11f, h[0], h[1], h[2])
        renderer.drawPyramid(11f, -0.3f, -16.5f, 15f, 9.2f, 11f, h[0], h[1], h[2])
        renderer.drawPyramid(0f, -0.3f, -24f, 24f, 15.5f, 14f, m[0], m[1], m[2])
        renderer.drawPyramid(-18f, -0.3f, -25f, 20f, 13.0f, 14f, m[0], m[1], m[2])
        renderer.drawPyramid(19f, -0.3f, -25f, 22f, 14.0f, 14f, m[0], m[1], m[2])

        // Multi-tier stylized pine trees gently swaying
        val trees = arrayOf(
            floatArrayOf(-5.6f, -4.6f, 1.05f),
            floatArrayOf(-7.2f, -9.2f, 1.25f),
            floatArrayOf(-3.2f, -12.0f, 0.95f),
            floatArrayOf(5.8f, -4.8f, 1.0f),
            floatArrayOf(3.8f, -12.4f, 1.15f),
            floatArrayOf(9.4f, -8.5f, 1.20f),
        )
        for ((idx, tr) in trees.withIndex()) {
            val sway = sin(phase * 1.1f + idx) * 0.06f
            drawPine(renderer, tr[0], -0.2f, tr[1], tr[2], sway, isNight, snowy = false)
        }
    }

    private fun drawTharBackdrop(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float) {
        val sand = if (isNight) floatArrayOf(0.28f, 0.21f, 0.16f) else floatArrayOf(0.76f, 0.54f, 0.30f)
        val dune = if (isNight) floatArrayOf(0.22f, 0.16f, 0.14f) else floatArrayOf(0.66f, 0.44f, 0.24f)
        val fort = if (isNight) floatArrayOf(0.26f, 0.20f, 0.16f) else floatArrayOf(0.58f, 0.38f, 0.24f)
        val mesa = if (isNight) floatArrayOf(0.18f, 0.14f, 0.16f) else floatArrayOf(0.46f, 0.28f, 0.20f)

        // Desert floor & sweeping golden dunes
        renderer.drawCube(0f, -0.45f, -6f, 46f, 0.5f, 28f, sand[0], sand[1], sand[2])
        renderer.drawPyramid(-9f, -0.3f, -13f, 18f, 4.8f, 10f, dune[0], dune[1], dune[2])
        renderer.drawPyramid(10f, -0.3f, -14f, 20f, 5.4f, 11f, dune[0], dune[1], dune[2])
        renderer.drawPyramid(-16f, -0.3f, -24f, 22f, 12.0f, 14f, mesa[0], mesa[1], mesa[2])
        renderer.drawPyramid(16f, -0.3f, -24f, 24f, 13.5f, 14f, mesa[0], mesa[1], mesa[2])
        renderer.drawCube(0f, 2.8f, -25f, 16f, 7.0f, 6f, mesa[0], mesa[1], mesa[2]) // flat desert mesa plateau

        // Sandstone fort bastion walls with crenellated battlements
        renderer.drawCube(-5.8f, 1.5f, -8.2f, 4.8f, 3.4f, 1.4f, fort[0], fort[1], fort[2])
        renderer.drawCube(5.8f, 1.5f, -8.2f, 4.8f, 3.4f, 1.4f, fort[0], fort[1], fort[2])
        for (i in -3..3) {
            if (abs(i) < 1) continue
            renderer.drawCube(i * 1.9f, 3.45f, -8.2f, 0.9f, 0.65f, 1.5f, fort[0] * 1.08f, fort[1] * 1.08f, fort[2] * 1.08f)
        }

        // Flickering fire braziers flanking the fort gate
        val flick = 0.85f + 0.15f * sin(phase * 9.0f)
        renderer.drawCube(-3.2f, 0.65f, -6.4f, 0.55f, 1.3f, 0.55f, 0.22f, 0.16f, 0.14f)
        renderer.drawCube(-3.2f, 1.55f, -6.4f, 0.42f * flick, 0.65f * flick, 0.42f * flick, 1.0f, 0.48f, 0.10f, 1f, true)
        renderer.drawCube(3.2f, 0.65f, -6.4f, 0.55f, 1.3f, 0.55f, 0.22f, 0.16f, 0.14f)
        renderer.drawCube(3.2f, 1.55f, -6.4f, 0.42f * flick, 0.65f * flick, 0.42f * flick, 1.0f, 0.48f, 0.10f, 1f, true)

        // Desert outpost watchtower + palms
        drawMiniWatchtower(renderer, -7.8f, 0f, -12.0f, phase, fort, floatArrayOf(0.32f, 0.22f, 0.16f))
        drawPalm(renderer, 5.2f, -0.2f, -4.6f, 1.05f, sin(phase * 1.2f) * 0.08f)
        drawPalm(renderer, 7.6f, -0.2f, -7.6f, 1.2f, sin(phase * 1.1f + 1.5f) * 0.08f)
        drawPalm(renderer, -5.0f, -0.2f, -4.8f, 0.95f, sin(phase * 1.3f + 0.8f) * 0.08f)
    }

    private fun drawHimalayanBackdrop(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float) {
        val snow = if (isNight) floatArrayOf(0.46f, 0.56f, 0.70f) else floatArrayOf(0.80f, 0.88f, 0.96f)
        val rock = if (isNight) floatArrayOf(0.14f, 0.20f, 0.30f) else floatArrayOf(0.34f, 0.42f, 0.52f)
        val bunker = if (isNight) floatArrayOf(0.18f, 0.22f, 0.28f) else floatArrayOf(0.38f, 0.42f, 0.48f)

        // Snowy alpine plateau
        renderer.drawCube(0f, -0.45f, -6f, 46f, 0.5f, 28f, snow[0], snow[1], snow[2], spec = 0.45f)

        // Towering jagged Himalayan snow-capped peaks
        drawSnowPeak(renderer, 0f, -24f, 22f, 17.5f, rock, snow)
        drawSnowPeak(renderer, -15f, -22f, 18f, 14.5f, rock, snow)
        drawSnowPeak(renderer, 16f, -22f, 19f, 15.2f, rock, snow)
        drawSnowPeak(renderer, -9f, -15f, 12f, 9.0f, rock, snow)
        drawSnowPeak(renderer, 10f, -15.5f, 12f, 9.8f, rock, snow)

        // Abandoned military concrete bunker depot with lit amber slit windows
        renderer.drawCube(-5.2f, 1.35f, -8.8f, 5.2f, 2.7f, 3.6f, bunker[0], bunker[1], bunker[2])
        renderer.drawCube(-5.2f, 2.78f, -8.8f, 5.5f, 0.25f, 3.8f, snow[0], snow[1], snow[2])
        renderer.drawCube(-5.2f, 1.75f, -6.96f, 2.6f, 0.38f, 0.08f, 1.0f, 0.68f, 0.22f, 1f, true)

        drawMiniWatchtower(renderer, 6.8f, 0f, -10.5f, phase, bunker, floatArrayOf(0.14f, 0.18f, 0.24f))

        // Glowing orange emergency snow flares with pulsing radiance
        val pulse = 0.85f + 0.15f * sin(phase * 6.5f)
        renderer.drawCube(-2.6f, 0.18f, -3.8f, 0.24f, 0.36f, 0.24f, 1.0f, 0.28f, 0.10f, 1f, true)
        renderer.drawCube(-2.6f, 0.9f, -3.8f, 0.18f * pulse, 1.4f, 0.18f * pulse, 1.0f, 0.42f, 0.14f, 0.35f, true)
        renderer.drawCube(3.1f, 0.18f, -4.4f, 0.24f, 0.36f, 0.24f, 1.0f, 0.28f, 0.10f, 1f, true)
        renderer.drawCube(3.1f, 0.9f, -4.4f, 0.18f * pulse, 1.4f, 0.18f * pulse, 1.0f, 0.42f, 0.14f, 0.35f, true)

        // Snow-frosted pine trees
        drawPine(renderer, -6.4f, -0.2f, -4.6f, 1.1f, 0f, isNight, snowy = true)
        drawPine(renderer, 5.4f, -0.2f, -5.2f, 1.15f, 0f, isNight, snowy = true)
        drawPine(renderer, 8.6f, -0.2f, -8.2f, 1.25f, 0f, isNight, snowy = true)
        drawPine(renderer, -3.4f, -0.2f, -12.8f, 1.05f, 0f, isNight, snowy = true)
    }

    private fun drawSnowPeak(renderer: BattlezoneRenderer, x: Float, z: Float, w: Float, h: Float, rock: FloatArray, snow: FloatArray) {
        renderer.drawPyramid(x, -0.3f, z, w, h, w * 0.72f, rock[0], rock[1], rock[2])
        renderer.drawPyramid(x, -0.3f + h * 0.56f, z, w * 0.46f, h * 0.46f, w * 0.34f, snow[0], snow[1], snow[2], spec = 0.4f)
    }

    private fun drawMiniWatchtower(
        renderer: BattlezoneRenderer,
        x: Float, y: Float, z: Float,
        phase: Float,
        baseRgb: FloatArray,
        topRgb: FloatArray,
    ) {
        // 4 corner legs
        val d = 0.85f
        renderer.drawCube(x - d, y + 2.6f, z - d, 0.24f, 5.2f, 0.24f, baseRgb[0], baseRgb[1], baseRgb[2])
        renderer.drawCube(x + d, y + 2.6f, z - d, 0.24f, 5.2f, 0.24f, baseRgb[0], baseRgb[1], baseRgb[2])
        renderer.drawCube(x - d, y + 2.6f, z + d, 0.24f, 5.2f, 0.24f, baseRgb[0], baseRgb[1], baseRgb[2])
        renderer.drawCube(x + d, y + 2.6f, z + d, 0.24f, 5.2f, 0.24f, baseRgb[0], baseRgb[1], baseRgb[2])
        // Platform cabin
        renderer.drawCube(x, y + 5.4f, z, 2.5f, 1.1f, 2.5f, topRgb[0], topRgb[1], topRgb[2], spec = 0.5f)
        // Spinning radar dish
        renderer.drawCubeRot(x, y + 6.45f, z, 2.1f, 0.48f, 0.16f, phase * 58f, 0.72f, 0.78f, 0.86f, spec = 0.85f)
        // Pulsing red beacon
        val on = sin(phase * 5.0f) > 0f
        renderer.drawCube(x, y + 6.95f, z, 0.28f, 0.28f, 0.28f, 1.0f, if (on) 0.20f else 0.08f, 0.10f, 1f, on)
    }

    private fun drawPine(renderer: BattlezoneRenderer, x: Float, y: Float, z: Float, scale: Float, sway: Float, isNight: Boolean, snowy: Boolean) {
        val leaf = if (isNight) floatArrayOf(0.08f, 0.18f, 0.15f) else floatArrayOf(0.14f, 0.34f, 0.16f)
        val tip = if (snowy) floatArrayOf(0.76f, 0.86f, 0.96f) else floatArrayOf(leaf[0] * 1.25f, leaf[1] * 1.25f, leaf[2] * 1.15f)
        renderer.drawCube(x, y + 1.0f * scale, z, 0.38f * scale, 2.0f * scale, 0.38f * scale, 0.28f, 0.18f, 0.12f)
        renderer.drawCone(x + sway * 0.4f, y + 1.4f * scale, z, 2.6f * scale, 2.1f * scale, 2.6f * scale, leaf[0], leaf[1], leaf[2])
        renderer.drawCone(x + sway * 0.8f, y + 2.5f * scale, z, 2.0f * scale, 1.8f * scale, 2.0f * scale, leaf[0] * 1.1f, leaf[1] * 1.1f, leaf[2] * 1.05f)
        renderer.drawCone(x + sway * 1.1f, y + 3.5f * scale, z, 1.3f * scale, 1.5f * scale, 1.3f * scale, tip[0], tip[1], tip[2])
    }

    private fun drawPalm(renderer: BattlezoneRenderer, x: Float, y: Float, z: Float, scale: Float, sway: Float) {
        val trunk = floatArrayOf(0.36f, 0.24f, 0.14f)
        val frond = floatArrayOf(0.24f, 0.44f, 0.18f)
        renderer.drawCube(x, y + 1.6f * scale, z, 0.34f * scale, 3.2f * scale, 0.34f * scale, trunk[0], trunk[1], trunk[2])
        renderer.drawCube(x + sway, y + 3.3f * scale, z, 2.5f * scale, 0.22f * scale, 0.55f * scale, frond[0], frond[1], frond[2])
        renderer.drawCube(x + sway, y + 3.3f * scale, z, 0.55f * scale, 0.22f * scale, 2.5f * scale, frond[0], frond[1], frond[2])
        renderer.drawCubeRot(x + sway, y + 3.45f * scale, z, 2.2f * scale, 0.20f * scale, 0.45f * scale, 45f, frond[0] * 1.15f, frond[1] * 1.15f, frond[2])
        renderer.drawCubeRot(x + sway, y + 3.45f * scale, z, 2.2f * scale, 0.20f * scale, 0.45f * scale, -45f, frond[0] * 1.15f, frond[1] * 1.15f, frond[2])
    }
}
