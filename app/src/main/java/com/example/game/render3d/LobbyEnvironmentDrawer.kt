package com.example.game.render3d

import com.example.game.model.BattleMapId
import com.example.game.model.TimeOfDay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a cinematic, realistic military base / forward operating tarmac lobby
 * featuring textured asphalt, arched corrugated steel hangar trusses, sculpted
 * organic trees & mountain ridges, weathered shipping containers, rotating radar
 * watchtower, tactical crates, volumetric lighting beams, and grounded AO shadows.
 */
object LobbyEnvironmentDrawer {

    fun draw(
        renderer: BattlezoneRenderer,
        mapId: BattleMapId,
        timeOfDay: TimeOfDay,
        phase: Float,
        softShadows: Boolean,
    ) {
        val isNight = timeOfDay == TimeOfDay.NIGHT
        val tex = renderer.textures
        val accentA = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.76f, 0.50f, 0.28f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.72f, 0.48f, 0.26f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.78f, 0.56f, 0.30f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.46f, 0.62f, 0.72f)
        }
        val accentB = when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(0.44f, 0.58f, 0.66f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.42f, 0.56f, 0.64f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(0.62f, 0.44f, 0.32f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.72f, 0.52f, 0.34f)
        }

        // 1. Textured Military Base Tarmac Ground & Background Environment
        when (mapId) {
            BattleMapId.DECCAN_ISLAND -> drawDeccanBase(renderer, isNight, phase, softShadows)
            BattleMapId.KAVERI_VALLEY -> drawKaveriBase(renderer, isNight, phase, softShadows)
            BattleMapId.THAR_OUTPOST -> drawTharBase(renderer, isNight, phase, softShadows)
            BattleMapId.HIMALAYAN_NIGHT -> drawHimalayanBase(renderer, isNight, phase, softShadows)
        }

        // 2. Foreground Brushed-Steel & Matte-Carbon Military Showcase Helipad Turntable
        renderer.drawTextured(renderer.barrelCylMesh, 0f, -0.22f, 0f, 5.4f, 0.16f, 5.4f, 0.16f, 0.17f, 0.19f, tex.concreteTex, 3.0f, spec = 0.42f)
        renderer.drawDisc(0f, -0.055f, 0f, 2.70f, 0.14f, 0.15f, 0.17f, 1f, false, spec = 0.52f, texId = tex.asphaltTex)
        renderer.drawTextured(renderer.barrelCylMesh, 0f, -0.06f, 0f, 3.65f, 0.08f, 3.65f, 0.13f, 0.14f, 0.16f, tex.carbonTex, 3.0f, spec = 0.66f, metal = 0.45f)
        renderer.drawDisc(0f, 0.02f, 0f, 1.80f, 0.12f, 0.13f, 0.15f, 1f, false, spec = 0.62f, texId = tex.metalTex)

        // Subtle brushed brass/amber calibration rings & machined perimeter lugs
        val pulse = 0.80f + 0.16f * sin(phase * 1.4f)
        renderer.drawRing(0f, 0.025f, 0f, 1.0f, phase * 7f, accentA[0], accentA[1], accentA[2], 0.34f * pulse)
        renderer.drawRing(0f, 0.028f, 0f, 1.18f, -phase * 4.5f, 0.68f, 0.72f, 0.76f, 0.20f)
        for (i in 0 until 8) {
            val ang = phase * 0.12f + i * (Math.PI.toFloat() * 0.25f)
            renderer.drawCubeRot(
                cos(ang) * 2.34f, 0.022f, sin(ang) * 2.34f,
                0.24f, 0.024f, 0.048f,
                Math.toDegrees(-ang.toDouble()).toFloat(),
                0.56f, 0.58f, 0.62f,
                spec = 0.82f,
            )
        }

        // Grounded Ambient-Occlusion Shadow beneath Operative
        if (softShadows) {
            renderer.drawDisc(0f, 0.026f, 0f, 0.92f, 0f, 0f, 0f, 0.34f, true)
            renderer.drawDisc(0f, 0.028f, 0f, 0.56f, 0f, 0f, 0f, 0.52f, true)
        } else {
            renderer.drawDisc(0f, 0.026f, 0f, 0.68f, 0f, 0f, 0f, 0.48f, true)
        }

        // 3. Subtle Military Hangar Lighting Pylons & Tactical Supply Crates flanking stage
        drawLightingTruss(renderer, -3.1f, -2.0f, accentA, phase)
        drawLightingTruss(renderer, 3.1f, -2.0f, accentB, phase + 1.3f)
        renderer.drawTextured(renderer.roundedBoxMesh, -2.85f, 0.32f, -0.55f, 0.95f, 0.64f, 0.70f, 0.26f, 0.28f, 0.24f, tex.corrugatedTex, 1.5f, spec = 0.38f, metal = 0.4f)
        renderer.drawTextured(renderer.roundedBoxMesh, 2.75f, 0.24f, -0.75f, 0.82f, 0.48f, 0.58f, 0.34f, 0.30f, 0.25f, tex.woodTex, 1.5f, spec = 0.22f)

        // 4. Overhead Volumetric Atmosphere Light Cones
        val swayA = sin(phase * 0.30f) * 0.20f
        val swayB = cos(phase * 0.28f) * 0.20f
        renderer.drawBeam(-2.8f + swayA, 0.0f, -1.0f, 2.5f, 6.8f, -15f, 0.96f, 0.91f, 0.82f, if (isNight) 0.075f else 0.042f)
        renderer.drawBeam(2.8f + swayB, 0.0f, -1.0f, 2.5f, 6.8f, 15f, 0.78f, 0.86f, 0.94f, if (isNight) 0.075f else 0.042f)

        // 5. Realistic Drifting Dust Motes / Snowflakes (spherical soft motes, zero cubes)
        val count = 16
        for (i in 0 until count) {
            if (mapId == BattleMapId.HIMALAYAN_NIGHT) {
                val t = ((phase * 0.18f + i * 0.17f) % 1f)
                val px = sin(i * 2.3f + phase * 0.26f) * 5.6f
                val py = 4.6f - t * 4.8f
                val pz = -3.8f + cos(i * 1.9f) * 3.0f
                renderer.drawMeshScaled(renderer.sphereMesh, px, py, pz, 0.042f, 0.042f, 0.042f, 0.88f, 0.91f, 0.95f, tex.noneTex, alpha = 0.42f, unlit = true)
            } else {
                val t = ((phase * 0.14f + i * 0.19f) % 1f)
                val px = sin(i * 2.1f + phase * 0.22f) * 4.6f
                val py = t * 3.9f
                val pz = -3.4f + cos(i * 1.5f) * 2.2f
                renderer.drawMeshScaled(renderer.sphereMesh, px, py, pz, 0.028f, 0.028f, 0.028f, 0.88f, 0.82f, 0.72f, tex.noneTex, alpha = (1f - t) * 0.28f, unlit = true)
            }
        }
    }

    private fun drawLightingTruss(renderer: BattlezoneRenderer, x: Float, z: Float, accent: FloatArray, phase: Float) {
        val tex = renderer.textures
        renderer.drawTextured(renderer.barrelCylMesh, x, 0f, z, 0.22f, 3.8f, 0.22f, 0.18f, 0.19f, 0.21f, tex.metalTex, 2.0f, spec = 0.62f, metal = 0.75f)
        renderer.drawTextured(renderer.roundedBoxMesh, x, 0.18f, z, 0.48f, 0.36f, 0.48f, 0.22f, 0.23f, 0.25f, tex.concreteTex)
        val glow = 0.82f + 0.12f * sin(phase * 1.6f)
        renderer.drawCube(x * 0.96f, 1.95f, z + 0.12f, 0.028f, 2.3f, 0.024f, accent[0] * glow, accent[1] * glow, accent[2] * glow, 0.58f, true)
    }

    private fun drawDeccanBase(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float, shadows: Boolean) {
        val tex = renderer.textures
        val tarmac = if (isNight) floatArrayOf(0.18f, 0.19f, 0.21f) else floatArrayOf(0.32f, 0.32f, 0.31f)
        val grass = if (isNight) floatArrayOf(0.10f, 0.15f, 0.11f) else floatArrayOf(0.24f, 0.36f, 0.20f)
        val water = if (isNight) floatArrayOf(0.06f, 0.13f, 0.22f) else floatArrayOf(0.14f, 0.36f, 0.46f)

        // Weathered coastal airstrip tarmac apron
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.45f, -3.5f, 48f, 0.5f, 12f, tarmac[0], tarmac[1], tarmac[2], tex.asphaltTex, 8.0f, spec = 0.14f)
        val shimmer = 0.02f * sin(phase * 1.3f)
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.48f, -18f, 70f, 0.3f, 22f, water[0] + shimmer, water[1] + shimmer, water[2], tex.waterNormalHintTex, 12f, alpha = 0.92f, spec = 0.88f, metal = 0.32f)

        // Curved Military Aircraft Hangar framing the rear-left
        renderer.drawTextured(renderer.archRoofMesh, -7.8f, -0.2f, -9.2f, 8.2f, 6.4f, 7.6f, 0.28f, 0.30f, 0.32f, tex.corrugatedTex, 3.5f, spec = 0.48f, metal = 0.55f)
        renderer.drawCube(-7.8f, 1.5f, -5.35f, 5.4f, 3.2f, 0.16f, 0.07f, 0.08f, 0.10f)

        // Weathered Shipping Containers (oxide red, slate blue, olive)
        renderer.drawTextured(renderer.roundedBoxMesh, 6.4f, 0.85f, -6.5f, 3.8f, 1.8f, 1.8f, 0.44f, 0.22f, 0.19f, tex.corrugatedTex, 2.2f, spec = 0.40f, metal = 0.45f)
        renderer.drawTextured(renderer.roundedBoxMesh, 6.4f, 0.85f, -8.6f, 3.8f, 1.8f, 1.8f, 0.22f, 0.30f, 0.38f, tex.corrugatedTex, 2.2f, spec = 0.40f, metal = 0.45f)
        renderer.drawTextured(renderer.roundedBoxMesh, 6.4f, 2.65f, -7.5f, 3.8f, 1.8f, 1.8f, 0.30f, 0.34f, 0.24f, tex.corrugatedTex, 2.2f, spec = 0.38f, metal = 0.45f)

        // Distant Natural Ridged Island Hills
        renderer.drawTextured(renderer.mountainMesh, -12f, -0.4f, -22f, 22f, 10.5f, 15f, grass[0], grass[1], grass[2], tex.rockTex, 3.0f, spec = 0.08f)
        renderer.drawTextured(renderer.mountainMesh, 11f, -0.4f, -24f, 24f, 12.2f, 16f, grass[0] * 0.92f, grass[1] * 0.94f, grass[2], tex.rockTex, 3.0f, spec = 0.08f)

        // Realistic Watchtower with Spinning Radar & Coastal Palms
        drawWatchtower(renderer, 9.2f, -0.2f, -12.8f, phase, floatArrayOf(0.32f, 0.34f, 0.36f), floatArrayOf(0.24f, 0.26f, 0.28f))
        renderer.drawRealisticPalm(-4.4f, -0.2f, -4.6f, 1.05f, sin(phase * 1.1f) * 0.05f, floatArrayOf(0.24f, 0.40f, 0.19f), floatArrayOf(0.34f, 0.25f, 0.17f), shadows)
        renderer.drawRealisticPalm(4.4f, -0.2f, -4.8f, 0.98f, sin(phase * 1.2f + 1.1f) * 0.05f, floatArrayOf(0.22f, 0.38f, 0.18f), floatArrayOf(0.34f, 0.25f, 0.17f), shadows)
        renderer.drawTextured(renderer.boulderMesh, -3.9f, -0.2f, -3.8f, 1.4f, 0.85f, 1.2f, 0.42f, 0.40f, 0.37f, tex.rockTex, 1.5f)
    }

    private fun drawKaveriBase(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float, shadows: Boolean) {
        val tex = renderer.textures
        val g = if (isNight) floatArrayOf(0.10f, 0.15f, 0.11f) else floatArrayOf(0.22f, 0.32f, 0.18f)
        val m = if (isNight) floatArrayOf(0.12f, 0.15f, 0.18f) else floatArrayOf(0.30f, 0.33f, 0.36f)
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.45f, -6f, 48f, 0.5f, 30f, g[0], g[1], g[2], tex.grassTex, 10f, spec = 0.08f)
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.18f, -6.2f, 48f, 0.08f, 3.8f, 0.14f, 0.30f, 0.38f, tex.waterNormalHintTex, 10f, alpha = 0.88f, spec = 0.88f, metal = 0.3f)

        // Weathered sandstone fort pillars + hangar awning
        renderer.drawTextured(renderer.roundedBoxMesh, -5.0f, 2.0f, -9.2f, 1.8f, 4.4f, 1.8f, 0.40f, 0.34f, 0.28f, tex.brickTex, 2.2f)
        renderer.drawTextured(renderer.roundedBoxMesh, 5.0f, 2.0f, -9.2f, 1.8f, 4.4f, 1.8f, 0.40f, 0.34f, 0.28f, tex.brickTex, 2.2f)
        renderer.drawTextured(renderer.cubeMesh, 0f, 4.1f, -9.2f, 12.2f, 0.95f, 1.6f, 0.42f, 0.36f, 0.30f, tex.concreteTex, 3.0f)

        // Natural Ridged Mountains
        renderer.drawTextured(renderer.mountainMesh, -13f, -0.3f, -20f, 18f, 11.5f, 14f, m[0], m[1], m[2], tex.rockTex, 3.0f)
        renderer.drawTextured(renderer.mountainMesh, 14f, -0.3f, -21f, 20f, 12.5f, 15f, m[0], m[1], m[2], tex.rockTex, 3.0f)
        renderer.drawTextured(renderer.mountainMesh, 0f, -0.3f, -26f, 26f, 16.5f, 16f, m[0] * 1.05f, m[1] * 1.05f, m[2] * 1.05f, tex.rockTex, 3.5f)

        drawWatchtower(renderer, 7.6f, -0.2f, -11.5f, phase, floatArrayOf(0.28f, 0.30f, 0.32f), floatArrayOf(0.22f, 0.24f, 0.26f))
        val leaf = if (isNight) floatArrayOf(0.10f, 0.20f, 0.14f) else floatArrayOf(0.18f, 0.36f, 0.17f)
        val bark = floatArrayOf(0.28f, 0.21f, 0.15f)
        renderer.drawRealisticBroadleafTree(-5.2f, -0.2f, -5.0f, 1.0f, sin(phase * 0.9f) * 0.04f, leaf, bark, shadows)
        renderer.drawRealisticPineTree(5.4f, -0.2f, -5.4f, 1.05f, sin(phase * 0.8f + 1f) * 0.04f, leaf, bark, false, shadows)
        renderer.drawRealisticPineTree(-3.4f, -0.2f, -12.6f, 1.1f, sin(phase * 0.8f + 2f) * 0.04f, leaf, bark, false, shadows)
    }

    private fun drawTharBase(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float, shadows: Boolean) {
        val tex = renderer.textures
        val sand = if (isNight) floatArrayOf(0.26f, 0.22f, 0.18f) else floatArrayOf(0.62f, 0.50f, 0.35f)
        val mesa = if (isNight) floatArrayOf(0.18f, 0.15f, 0.14f) else floatArrayOf(0.42f, 0.32f, 0.24f)
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.45f, -6f, 50f, 0.5f, 30f, sand[0], sand[1], sand[2], tex.sandTex, 10f, spec = 0.08f)
        renderer.drawTextured(renderer.mountainMesh, -15f, -0.3f, -22f, 24f, 12.0f, 15f, mesa[0], mesa[1], mesa[2], tex.rockTex, 3.0f)
        renderer.drawTextured(renderer.mountainMesh, 15f, -0.3f, -23f, 24f, 13.5f, 15f, mesa[0], mesa[1], mesa[2], tex.rockTex, 3.0f)
        // Curved desert military hangar + watchtower
        renderer.drawTextured(renderer.archRoofMesh, -7.2f, -0.2f, -9.8f, 7.6f, 5.2f, 6.8f, 0.46f, 0.38f, 0.28f, tex.corrugatedTex, 3.0f, spec = 0.38f, metal = 0.4f)
        drawWatchtower(renderer, 7.4f, -0.2f, -11.8f, phase, floatArrayOf(0.46f, 0.36f, 0.27f), floatArrayOf(0.32f, 0.25f, 0.19f))
        renderer.drawRealisticPalm(5.0f, -0.2f, -4.8f, 1.0f, sin(phase * 1.0f) * 0.05f, floatArrayOf(0.28f, 0.42f, 0.19f), floatArrayOf(0.38f, 0.27f, 0.17f), shadows)
        renderer.drawRealisticPalm(-4.6f, -0.2f, -5.2f, 0.94f, sin(phase * 1.1f + 0.9f) * 0.05f, floatArrayOf(0.28f, 0.42f, 0.19f), floatArrayOf(0.38f, 0.27f, 0.17f), shadows)
    }

    private fun drawHimalayanBase(renderer: BattlezoneRenderer, isNight: Boolean, phase: Float, shadows: Boolean) {
        val tex = renderer.textures
        val snow = if (isNight) floatArrayOf(0.42f, 0.48f, 0.56f) else floatArrayOf(0.76f, 0.80f, 0.84f)
        val rock = if (isNight) floatArrayOf(0.16f, 0.19f, 0.24f) else floatArrayOf(0.30f, 0.34f, 0.38f)
        renderer.drawTextured(renderer.cubeMesh, 0f, -0.45f, -6f, 50f, 0.5f, 30f, snow[0], snow[1], snow[2], tex.rockTex, 8f, spec = 0.24f)
        renderer.drawTextured(renderer.mountainMesh, 0f, -0.3f, -24f, 26f, 18.0f, 18f, rock[0], rock[1], rock[2], tex.rockTex, 3.5f)
        renderer.drawTextured(renderer.mountainMesh, -15f, -0.3f, -22f, 20f, 14.5f, 15f, snow[0] * 0.9f, snow[1] * 0.92f, snow[2], tex.rockTex, 3.0f)
        renderer.drawTextured(renderer.mountainMesh, 16f, -0.3f, -22f, 21f, 15.2f, 16f, snow[0] * 0.9f, snow[1] * 0.92f, snow[2], tex.rockTex, 3.0f)
        renderer.drawTextured(renderer.archRoofMesh, -6.2f, -0.2f, -9.4f, 7.2f, 4.6f, 6.2f, 0.28f, 0.31f, 0.35f, tex.corrugatedTex, 3.0f, spec = 0.45f, metal = 0.55f)
        drawWatchtower(renderer, 6.8f, -0.2f, -10.8f, phase, floatArrayOf(0.28f, 0.31f, 0.35f), floatArrayOf(0.18f, 0.20f, 0.24f))
        val leaf = if (isNight) floatArrayOf(0.10f, 0.19f, 0.17f) else floatArrayOf(0.16f, 0.30f, 0.22f)
        val bark = floatArrayOf(0.24f, 0.19f, 0.15f)
        renderer.drawRealisticPineTree(-5.6f, -0.2f, -4.8f, 1.05f, 0f, leaf, bark, true, shadows)
        renderer.drawRealisticPineTree(5.4f, -0.2f, -5.2f, 1.1f, 0f, leaf, bark, true, shadows)
        renderer.drawTextured(renderer.boulderMesh, 3.6f, -0.2f, -4.2f, 1.6f, 1.0f, 1.4f, 0.36f, 0.40f, 0.44f, tex.rockTex, 1.8f)
    }

    private fun drawWatchtower(
        renderer: BattlezoneRenderer,
        x: Float, y: Float, z: Float,
        phase: Float,
        baseRgb: FloatArray,
        topRgb: FloatArray,
    ) {
        val tex = renderer.textures
        val d = 0.85f
        for (sx in floatArrayOf(-d, d)) {
            for (sz in floatArrayOf(-d, d)) {
                renderer.drawTextured(renderer.barrelCylMesh, x + sx, y, z + sz, 0.22f, 5.2f, 0.22f, baseRgb[0], baseRgb[1], baseRgb[2], tex.metalTex, 2.0f, spec = 0.6f, metal = 0.7f)
            }
        }
        renderer.drawTextured(renderer.roundedBoxMesh, x, y + 5.4f, z, 2.55f, 1.15f, 2.55f, topRgb[0], topRgb[1], topRgb[2], tex.concreteTex, 1.6f)
        renderer.drawCubeRot(x, y + 6.45f, z, 2.2f, 0.50f, 0.16f, phase * 54f, 0.74f, 0.78f, 0.84f, spec = 0.85f)
        val on = sin(phase * 4.5f) > 0f
        renderer.drawMeshScaled(renderer.sphereMesh, x, y + 6.95f, z, 0.24f, 0.24f, 0.24f, 0.94f, if (on) 0.22f else 0.08f, 0.10f, tex.noneTex, unlit = on)
    }
}
