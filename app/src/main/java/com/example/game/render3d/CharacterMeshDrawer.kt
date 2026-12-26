package com.example.game.render3d

import android.opengl.Matrix
import com.example.game.model.CharacterCustomization
import com.example.game.systems.CharacterPose
import com.example.game.systems.EquipmentManager

/**
 * Draws a sculpted, high-detail multi-part tactical 3D operative with
 * layered armor plates, tactical belt/pouches, knee pads, shoulder pauldrons,
 * detailed hair/helmet/visor/comms, backpack with radio antenna, and a
 * multi-part scoped rifle with glowing skin rails.
 */
object CharacterMeshDrawer {

    fun draw(
        renderer: BattlezoneRenderer,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        cust: CharacterCustomization,
        pose: CharacterPose,
        muzzleFlash: Float,
        hitFlash: Float,
        isAllyTint: Boolean,
    ) {
        val ch = EquipmentManager.characterById(cust.characterId)
        val outfit = EquipmentManager.outfitById(cust.outfitId)
        val skin = EquipmentManager.skinById(cust.weaponSkinId)
        val hairRgb = EquipmentManager.hairColors.getOrNull(cust.hairColorIndex)?.second ?: ch.defaultHairColor
        val flash = hitFlash * 0.65f

        val torso = floatArrayOf(
            (outfit.torsoRgb[0] + flash).coerceAtMost(1f),
            (outfit.torsoRgb[1] + flash).coerceAtMost(1f),
            (outfit.torsoRgb[2] + flash).coerceAtMost(1f),
        )
        val torsoDark = floatArrayOf(torso[0] * 0.58f, torso[1] * 0.58f, torso[2] * 0.62f)
        val leg = outfit.legRgb
        val legDark = floatArrayOf(leg[0] * 0.62f, leg[1] * 0.62f, leg[2] * 0.66f)
        val accent = if (isAllyTint) floatArrayOf(0.20f, 0.95f, 0.45f) else outfit.accentRgb
        val gearDark = floatArrayOf(0.11f, 0.13f, 0.16f)
        val metal = floatArrayOf(0.42f, 0.46f, 0.52f)
        val boot = floatArrayOf(0.08f, 0.08f, 0.10f)
        val sole = floatArrayOf(0.18f, 0.18f, 0.21f)

        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, x, y + pose.bobY, z)
        Matrix.rotateM(root, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(root, 0, 1f, pose.crouchScaleY, 1f)

        // Articulated Legs with thigh cargo pocket, sculpted knee pad, shin greave & combat boot
        drawLeg(renderer, root, -0.165f, pose.leftLegDeg, pose.leftKneeDeg, leg, legDark, gearDark, accent, boot, sole)
        drawLeg(renderer, root, 0.165f, pose.rightLegDeg, pose.rightKneeDeg, leg, legDark, gearDark, accent, boot, sole)

        // Pelvis & Tactical Utility Belt with buckle + pouches + side holster
        renderer.drawChildBox(root, 0f, 0.77f, 0f, 0.50f, 0.16f, 0.30f, legDark[0], legDark[1], legDark[2], spec = 0.25f)
        renderer.drawChildBox(root, 0f, 0.85f, 0f, 0.54f, 0.08f, 0.33f, gearDark[0], gearDark[1], gearDark[2], spec = 0.40f)
        // Metallic belt buckle
        renderer.drawChildBox(root, 0f, 0.85f, -0.175f, 0.11f, 0.07f, 0.04f, accent[0], accent[1], accent[2], unlit = true)
        // Hip ammo pouches & thigh holster
        renderer.drawChildBox(root, -0.22f, 0.81f, -0.12f, 0.11f, 0.13f, 0.10f, gearDark[0] * 1.3f, gearDark[1] * 1.3f, gearDark[2] * 1.3f)
        renderer.drawChildBox(root, 0.22f, 0.81f, -0.12f, 0.11f, 0.13f, 0.10f, gearDark[0] * 1.3f, gearDark[1] * 1.3f, gearDark[2] * 1.3f)
        renderer.drawChildBox(root, -0.28f, 0.78f, 0.04f, 0.08f, 0.14f, 0.16f, gearDark[0] * 1.2f, gearDark[1] * 1.2f, gearDark[2] * 1.2f)
        renderer.drawChildBox(root, 0.28f, 0.74f, 0.02f, 0.09f, 0.20f, 0.14f, gearDark[0], gearDark[1], gearDark[2], spec = 0.35f)

        // Upper Torso transform (leans + twists independently from hips)
        val torsoLocal = FloatArray(16)
        Matrix.setIdentityM(torsoLocal, 0)
        Matrix.translateM(torsoLocal, 0, 0f, 0.89f, 0f)
        Matrix.rotateM(torsoLocal, 0, pose.torsoLeanX, 1f, 0f, 0f)
        Matrix.rotateM(torsoLocal, 0, pose.shoulderTwistDeg, 0f, 1f, 0f)
        val torsoBase = FloatArray(16)
        Matrix.multiplyMM(torsoBase, 0, root, 0, torsoLocal, 0)

        // Tapered abdominal compression core + wide armored upper chest
        renderer.drawChildBox(torsoBase, 0f, 0.11f, 0f, 0.46f, 0.24f, 0.28f, torsoDark[0], torsoDark[1], torsoDark[2], spec = 0.30f)
        renderer.drawChildBox(torsoBase, 0f, 0.34f, 0f, 0.56f, 0.30f, 0.33f, torso[0], torso[1], torso[2], spec = 0.38f)

        // Sculpted Plate Carrier Vest + shoulder straps + 3 front mag pouches + glowing chest core
        renderer.drawChildBox(torsoBase, 0f, 0.31f, -0.02f, 0.58f, 0.36f, 0.36f, gearDark[0] * 1.2f, gearDark[1] * 1.2f, gearDark[2] * 1.2f, spec = 0.55f)
        renderer.drawChildBox(torsoBase, 0f, 0.35f, -0.19f, 0.44f, 0.26f, 0.06f, accent[0] * 0.9f, accent[1] * 0.9f, accent[2] * 0.9f, spec = 0.65f)
        // Glowing tactical chest emblem strip
        renderer.drawChildBox(torsoBase, 0f, 0.38f, -0.228f, 0.22f, 0.045f, 0.02f, accent[0], accent[1], accent[2], unlit = true)
        renderer.drawChildBox(torsoBase, 0f, 0.31f, -0.228f, 0.10f, 0.03f, 0.02f, 0.1f, 0.85f, 1.0f, unlit = true)
        // Diagonal shoulder harness straps
        renderer.drawChildBox(torsoBase, -0.16f, 0.49f, 0f, 0.09f, 0.07f, 0.37f, accent[0] * 0.75f, accent[1] * 0.75f, accent[2] * 0.75f, spec = 0.4f)
        renderer.drawChildBox(torsoBase, 0.16f, 0.49f, 0f, 0.09f, 0.07f, 0.37f, accent[0] * 0.75f, accent[1] * 0.75f, accent[2] * 0.75f, spec = 0.4f)
        // 3 Front rifle magazine pouches
        renderer.drawChildBox(torsoBase, -0.14f, 0.17f, -0.19f, 0.10f, 0.14f, 0.08f, metal[0] * 0.5f, metal[1] * 0.5f, metal[2] * 0.5f, spec = 0.4f)
        renderer.drawChildBox(torsoBase, 0.00f, 0.17f, -0.19f, 0.10f, 0.14f, 0.08f, metal[0] * 0.5f, metal[1] * 0.5f, metal[2] * 0.5f, spec = 0.4f)
        renderer.drawChildBox(torsoBase, 0.14f, 0.17f, -0.19f, 0.10f, 0.14f, 0.08f, metal[0] * 0.5f, metal[1] * 0.5f, metal[2] * 0.5f, spec = 0.4f)

        // Armored neck collar
        renderer.drawChildBox(torsoBase, 0f, 0.51f, 0f, 0.28f, 0.08f, 0.26f, gearDark[0], gearDark[1], gearDark[2], spec = 0.5f)
        renderer.drawChildBox(torsoBase, 0f, 0.54f, 0.08f, 0.26f, 0.06f, 0.14f, accent[0], accent[1], accent[2], spec = 0.5f)

        // Multi-part tactical backpack + bedroll + side pouch + glowing status LED + whip antenna
        renderer.drawChildBox(torsoBase, 0f, 0.30f, 0.25f, 0.40f, 0.42f, 0.18f, gearDark[0] * 1.15f, gearDark[1] * 1.15f, gearDark[2] * 1.2f, spec = 0.42f)
        renderer.drawChildBox(torsoBase, 0f, 0.27f, 0.34f, 0.28f, 0.26f, 0.07f, torsoDark[0], torsoDark[1], torsoDark[2], spec = 0.3f)
        // Top tactical bedroll cylinder / pack
        renderer.drawChildBox(torsoBase, 0f, 0.52f, 0.25f, 0.36f, 0.10f, 0.16f, metal[0] * 0.65f, metal[1] * 0.65f, metal[2] * 0.65f, spec = 0.35f)
        // Side canteen pouches
        renderer.drawChildBox(torsoBase, -0.23f, 0.23f, 0.24f, 0.08f, 0.18f, 0.12f, gearDark[0], gearDark[1], gearDark[2])
        renderer.drawChildBox(torsoBase, 0.23f, 0.23f, 0.24f, 0.08f, 0.18f, 0.12f, gearDark[0], gearDark[1], gearDark[2])
        // Glowing power strip LED on pack
        renderer.drawChildBox(torsoBase, 0f, 0.36f, 0.382f, 0.14f, 0.03f, 0.02f, accent[0], accent[1], accent[2], unlit = true)
        // Whip radio antenna
        renderer.drawChildBox(torsoBase, -0.15f, 0.69f, 0.28f, 0.025f, 0.36f, 0.025f, metal[0], metal[1], metal[2], spec = 0.7f)
        renderer.drawChildBox(torsoBase, -0.15f, 0.88f, 0.28f, 0.045f, 0.045f, 0.045f, 1.0f, 0.28f, 0.12f, unlit = true)

        // Articulated Head
        val headLocal = FloatArray(16)
        Matrix.setIdentityM(headLocal, 0)
        Matrix.translateM(headLocal, 0, 0f, 0.54f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headPitchDeg, 1f, 0f, 0f)
        val headBase = FloatArray(16)
        Matrix.multiplyMM(headBase, 0, torsoBase, 0, headLocal, 0)

        // Neck + sculpted head + subtle jawline/brow
        renderer.drawChildBox(headBase, 0f, 0.04f, 0f, 0.15f, 0.12f, 0.15f, ch.skinRgb[0] * 0.88f, ch.skinRgb[1] * 0.88f, ch.skinRgb[2] * 0.88f)
        renderer.drawChildBox(headBase, 0f, 0.21f, 0f, 0.31f, 0.32f, 0.31f, ch.skinRgb[0], ch.skinRgb[1], ch.skinRgb[2], spec = 0.18f)
        // Ears
        renderer.drawChildBox(headBase, -0.165f, 0.20f, 0.02f, 0.04f, 0.08f, 0.06f, ch.skinRgb[0] * 0.88f, ch.skinRgb[1] * 0.88f, ch.skinRgb[2] * 0.88f)
        renderer.drawChildBox(headBase, 0.165f, 0.20f, 0.02f, 0.04f, 0.08f, 0.06f, ch.skinRgb[0] * 0.88f, ch.skinRgb[1] * 0.88f, ch.skinRgb[2] * 0.88f)
        // Eyes / brows (subtle dark shadow when visor isn't covering)
        val accType = EquipmentManager.accessoryById(cust.accessoryId).typeIndex
        if (accType != 0 && accType != 1) {
            renderer.drawChildBox(headBase, -0.075f, 0.24f, -0.158f, 0.055f, 0.032f, 0.02f, 0.08f, 0.08f, 0.10f)
            renderer.drawChildBox(headBase, 0.075f, 0.24f, -0.158f, 0.055f, 0.032f, 0.02f, 0.08f, 0.08f, 0.10f)
        }

        // Hair / Tactical Helmet
        val hairStyle = EquipmentManager.hairStyleById(cust.hairStyleId).styleIndex
        when (hairStyle) {
            2 -> {
                // Full armored tactical helmet with NVG rail mount & side ear guards
                renderer.drawChildBox(headBase, 0f, 0.29f, 0.01f, 0.37f, 0.24f, 0.38f, torsoDark[0] * 1.15f, torsoDark[1] * 1.15f, torsoDark[2] * 1.2f, spec = 0.72f)
                renderer.drawChildBox(headBase, 0f, 0.42f, 0.01f, 0.31f, 0.06f, 0.32f, accent[0], accent[1], accent[2], spec = 0.7f)
                renderer.drawChildBox(headBase, 0f, 0.33f, -0.19f, 0.11f, 0.08f, 0.05f, metal[0], metal[1], metal[2], spec = 0.85f)
                renderer.drawChildBox(headBase, -0.19f, 0.22f, 0.02f, 0.05f, 0.14f, 0.14f, gearDark[0], gearDark[1], gearDark[2], spec = 0.6f)
                renderer.drawChildBox(headBase, 0.19f, 0.22f, 0.02f, 0.05f, 0.14f, 0.14f, gearDark[0], gearDark[1], gearDark[2], spec = 0.6f)
            }
            1 -> {
                // Spiky layered anime-inspired hero crest
                renderer.drawChildBox(headBase, 0f, 0.37f, 0.02f, 0.34f, 0.12f, 0.35f, hairRgb[0], hairRgb[1], hairRgb[2], spec = 0.32f)
                renderer.drawChildBox(headBase, 0f, 0.44f, -0.05f, 0.18f, 0.10f, 0.36f, hairRgb[0] * 1.12f, hairRgb[1] * 1.12f, hairRgb[2] * 1.12f, spec = 0.38f)
                renderer.drawChildBox(headBase, -0.10f, 0.41f, -0.02f, 0.10f, 0.09f, 0.28f, hairRgb[0], hairRgb[1], hairRgb[2], spec = 0.3f)
                renderer.drawChildBox(headBase, 0.10f, 0.41f, -0.02f, 0.10f, 0.09f, 0.28f, hairRgb[0], hairRgb[1], hairRgb[2], spec = 0.3f)
                renderer.drawChildBox(headBase, 0f, 0.28f, 0.16f, 0.31f, 0.18f, 0.06f, hairRgb[0] * 0.8f, hairRgb[1] * 0.8f, hairRgb[2] * 0.8f)
            }
            3 -> {
                // Combat bun with glowing headband & rear tails
                renderer.drawChildBox(headBase, 0f, 0.36f, 0.02f, 0.34f, 0.12f, 0.34f, hairRgb[0], hairRgb[1], hairRgb[2], spec = 0.3f)
                renderer.drawChildBox(headBase, 0f, 0.29f, 0f, 0.35f, 0.06f, 0.35f, accent[0], accent[1], accent[2], unlit = true)
                renderer.drawChildBox(headBase, 0f, 0.32f, 0.22f, 0.16f, 0.16f, 0.14f, hairRgb[0] * 0.9f, hairRgb[1] * 0.9f, hairRgb[2] * 0.9f)
                renderer.drawChildBox(headBase, -0.05f, 0.23f, 0.20f, 0.04f, 0.18f, 0.03f, accent[0], accent[1], accent[2], unlit = true)
                renderer.drawChildBox(headBase, 0.05f, 0.23f, 0.20f, 0.04f, 0.18f, 0.03f, accent[0], accent[1], accent[2], unlit = true)
            }
            else -> {
                // Tactical short crop with side fades & front swept fringe
                renderer.drawChildBox(headBase, 0f, 0.36f, 0.02f, 0.34f, 0.13f, 0.34f, hairRgb[0], hairRgb[1], hairRgb[2], spec = 0.28f)
                renderer.drawChildBox(headBase, 0f, 0.33f, -0.14f, 0.28f, 0.08f, 0.09f, hairRgb[0] * 1.1f, hairRgb[1] * 1.1f, hairRgb[2] * 1.1f, spec = 0.3f)
                renderer.drawChildBox(headBase, 0f, 0.25f, 0.16f, 0.30f, 0.18f, 0.06f, hairRgb[0] * 0.85f, hairRgb[1] * 0.85f, hairRgb[2] * 0.85f)
            }
        }

        // Detailed Visor / Goggles / Half-Mask / Comms Headset
        when (accType) {
            0 -> {
                // Panoramic glowing sci-fi visor with metallic brow frame
                renderer.drawChildBox(headBase, 0f, 0.24f, -0.165f, 0.33f, 0.12f, 0.06f, gearDark[0], gearDark[1], gearDark[2], spec = 0.85f)
                renderer.drawChildBox(headBase, 0f, 0.24f, -0.185f, 0.28f, 0.08f, 0.03f, 0.0f, 0.86f, 1.0f, unlit = true)
            }
            1 -> {
                // Dual armored tactical goggles with bright amber/cyan lenses
                renderer.drawChildBox(headBase, 0f, 0.24f, -0.16f, 0.34f, 0.10f, 0.06f, gearDark[0], gearDark[1], gearDark[2], spec = 0.7f)
                renderer.drawChildBox(headBase, -0.075f, 0.24f, -0.188f, 0.11f, 0.07f, 0.03f, 1.0f, 0.62f, 0.12f, unlit = true)
                renderer.drawChildBox(headBase, 0.075f, 0.24f, -0.188f, 0.11f, 0.07f, 0.03f, 1.0f, 0.62f, 0.12f, unlit = true)
            }
            2 -> {
                // Armored half-face respirator mask with dual filter pods
                renderer.drawChildBox(headBase, 0f, 0.12f, -0.16f, 0.30f, 0.14f, 0.09f, gearDark[0], gearDark[1], gearDark[2], spec = 0.6f)
                renderer.drawChildBox(headBase, -0.10f, 0.10f, -0.20f, 0.07f, 0.07f, 0.06f, metal[0], metal[1], metal[2], spec = 0.8f)
                renderer.drawChildBox(headBase, 0.10f, 0.10f, -0.20f, 0.07f, 0.07f, 0.06f, metal[0], metal[1], metal[2], spec = 0.8f)
                renderer.drawChildBox(headBase, 0f, 0.12f, -0.21f, 0.08f, 0.03f, 0.02f, accent[0], accent[1], accent[2], unlit = true)
            }
            else -> {
                // Tactical comms headset with glowing ear ring + boom mic
                renderer.drawChildBox(headBase, -0.185f, 0.22f, 0f, 0.06f, 0.13f, 0.12f, gearDark[0], gearDark[1], gearDark[2], spec = 0.7f)
                renderer.drawChildBox(headBase, 0.185f, 0.22f, 0f, 0.06f, 0.13f, 0.12f, gearDark[0], gearDark[1], gearDark[2], spec = 0.7f)
                renderer.drawChildBox(headBase, -0.218f, 0.22f, 0f, 0.015f, 0.07f, 0.07f, 0.0f, 0.86f, 1.0f, unlit = true)
                renderer.drawChildBox(headBase, -0.13f, 0.13f, -0.14f, 0.14f, 0.022f, 0.022f, metal[0], metal[1], metal[2], spec = 0.8f)
            }
        }

        // Left Arm with rounded shoulder pauldron, elbow pad, forearm cuff & armored glove
        drawArm(
            renderer, torsoBase, -0.36f, pose.leftArmDeg, pose.leftElbowDeg,
            torso, gearDark, accent, ch.skinRgb,
        )
        // Right Arm
        val rightForearmEnd = drawArm(
            renderer, torsoBase, 0.36f, pose.rightArmDeg, pose.rightElbowDeg,
            torso, gearDark, accent, ch.skinRgb,
        )

        // Multi-part sculpted tactical rifle mounted to right hand
        val gunM = FloatArray(16)
        Matrix.setIdentityM(gunM, 0)
        Matrix.translateM(gunM, 0, -0.02f, -0.24f, -0.08f + pose.weaponKickZ * 0.22f)
        Matrix.rotateM(gunM, 0, 82f + pose.weaponTiltDeg, 1f, 0f, 0f)
        val gunBase = FloatArray(16)
        Matrix.multiplyMM(gunBase, 0, rightForearmEnd, 0, gunM, 0)

        drawRifle(renderer, gunBase, skin.primaryRgb, skin.accentRgb, gearDark, metal, muzzleFlash)
    }

    private fun drawLeg(
        renderer: BattlezoneRenderer,
        root: FloatArray,
        offsetX: Float,
        hipDeg: Float,
        kneeDeg: Float,
        legRgb: FloatArray,
        legDark: FloatArray,
        gearDark: FloatArray,
        accent: FloatArray,
        boot: FloatArray,
        sole: FloatArray,
    ) {
        val hipLocal = FloatArray(16)
        Matrix.setIdentityM(hipLocal, 0)
        Matrix.translateM(hipLocal, 0, offsetX, 0.74f, 0f)
        Matrix.rotateM(hipLocal, 0, hipDeg, 1f, 0f, 0f)
        val hipBase = FloatArray(16)
        Matrix.multiplyMM(hipBase, 0, root, 0, hipLocal, 0)

        // Thigh + strap
        renderer.drawChildBox(hipBase, 0f, -0.18f, 0f, 0.19f, 0.36f, 0.21f, legRgb[0], legRgb[1], legRgb[2], spec = 0.25f)
        renderer.drawChildBox(hipBase, 0f, -0.24f, 0f, 0.205f, 0.045f, 0.225f, gearDark[0], gearDark[1], gearDark[2], spec = 0.45f)

        // Knee hinge
        val kneeLocal = FloatArray(16)
        Matrix.setIdentityM(kneeLocal, 0)
        Matrix.translateM(kneeLocal, 0, 0f, -0.36f, 0f)
        Matrix.rotateM(kneeLocal, 0, kneeDeg, 1f, 0f, 0f)
        val kneeBase = FloatArray(16)
        Matrix.multiplyMM(kneeBase, 0, hipBase, 0, kneeLocal, 0)

        // Sculpted tactical knee pad with accent trim
        renderer.drawChildBox(kneeBase, 0f, 0f, -0.105f, 0.15f, 0.13f, 0.08f, gearDark[0], gearDark[1], gearDark[2], spec = 0.65f)
        renderer.drawChildBox(kneeBase, 0f, 0.01f, -0.148f, 0.09f, 0.05f, 0.02f, accent[0], accent[1], accent[2], unlit = true)

        // Shin greave + ankle cuff
        renderer.drawChildBox(kneeBase, 0f, -0.16f, 0.01f, 0.165f, 0.31f, 0.185f, legDark[0], legDark[1], legDark[2], spec = 0.32f)
        // Combat boot + thick rubber sole + toe cap
        renderer.drawChildBox(kneeBase, 0f, -0.31f, -0.04f, 0.19f, 0.13f, 0.28f, boot[0], boot[1], boot[2], spec = 0.50f)
        renderer.drawChildBox(kneeBase, 0f, -0.365f, -0.04f, 0.20f, 0.04f, 0.30f, sole[0], sole[1], sole[2], spec = 0.25f)
        renderer.drawChildBox(kneeBase, 0f, -0.31f, -0.165f, 0.16f, 0.07f, 0.05f, gearDark[0] * 1.4f, gearDark[1] * 1.4f, gearDark[2] * 1.4f, spec = 0.72f)
    }

    private fun drawArm(
        renderer: BattlezoneRenderer,
        torsoBase: FloatArray,
        offsetX: Float,
        shoulderDeg: Float,
        elbowDeg: Float,
        torsoRgb: FloatArray,
        gearDark: FloatArray,
        accent: FloatArray,
        skinRgb: FloatArray,
    ): FloatArray {
        val shLocal = FloatArray(16)
        Matrix.setIdentityM(shLocal, 0)
        Matrix.translateM(shLocal, 0, offsetX, 0.42f, 0f)
        Matrix.rotateM(shLocal, 0, shoulderDeg, 1f, 0f, 0f)
        val shBase = FloatArray(16)
        Matrix.multiplyMM(shBase, 0, torsoBase, 0, shLocal, 0)

        // Armored shoulder pauldron + glowing trim
        val outDir = if (offsetX < 0f) -0.03f else 0.03f
        renderer.drawChildBox(shBase, outDir, 0.02f, 0f, 0.20f, 0.16f, 0.21f, gearDark[0] * 1.25f, gearDark[1] * 1.25f, gearDark[2] * 1.3f, spec = 0.68f)
        renderer.drawChildBox(shBase, outDir * 3.8f, 0.02f, 0f, 0.02f, 0.06f, 0.15f, accent[0], accent[1], accent[2], unlit = true)

        // Upper arm sleeve
        renderer.drawChildBox(shBase, 0f, -0.14f, 0f, 0.145f, 0.28f, 0.155f, torsoRgb[0], torsoRgb[1], torsoRgb[2], spec = 0.28f)

        // Elbow joint
        val elLocal = FloatArray(16)
        Matrix.setIdentityM(elLocal, 0)
        Matrix.translateM(elLocal, 0, 0f, -0.28f, 0f)
        Matrix.rotateM(elLocal, 0, elbowDeg, 1f, 0f, 0f)
        val elBase = FloatArray(16)
        Matrix.multiplyMM(elBase, 0, shBase, 0, elLocal, 0)

        // Elbow pad
        renderer.drawChildBox(elBase, 0f, 0f, 0.075f, 0.11f, 0.10f, 0.06f, gearDark[0], gearDark[1], gearDark[2], spec = 0.6f)
        // Forearm + tactical bracer
        renderer.drawChildBox(elBase, 0f, -0.11f, 0f, 0.125f, 0.22f, 0.135f, skinRgb[0] * 0.92f, skinRgb[1] * 0.92f, skinRgb[2] * 0.92f, spec = 0.2f)
        renderer.drawChildBox(elBase, 0f, -0.14f, 0f, 0.142f, 0.12f, 0.15f, gearDark[0], gearDark[1], gearDark[2], spec = 0.55f)
        // Armored glove
        renderer.drawChildBox(elBase, 0f, -0.25f, 0f, 0.12f, 0.10f, 0.13f, gearDark[0] * 0.9f, gearDark[1] * 0.9f, gearDark[2] * 0.9f, spec = 0.45f)
        return elBase
    }

    private fun drawRifle(
        renderer: BattlezoneRenderer,
        gunBase: FloatArray,
        primary: FloatArray,
        accent: FloatArray,
        gearDark: FloatArray,
        metal: FloatArray,
        muzzleFlash: Float,
    ) {
        // Buttstock
        renderer.drawChildBox(gunBase, 0f, 0.01f, 0.30f, 0.075f, 0.12f, 0.24f, gearDark[0], gearDark[1], gearDark[2], spec = 0.45f)
        // Main sculpted receiver body
        renderer.drawChildBox(gunBase, 0f, 0.03f, 0.02f, 0.095f, 0.135f, 0.44f, primary[0], primary[1], primary[2], spec = 0.72f)
        // Glowing side weapon-skin rail strips
        renderer.drawChildBox(gunBase, -0.052f, 0.045f, -0.04f, 0.016f, 0.032f, 0.38f, accent[0], accent[1], accent[2], unlit = true)
        renderer.drawChildBox(gunBase, 0.052f, 0.045f, -0.04f, 0.016f, 0.032f, 0.38f, accent[0], accent[1], accent[2], unlit = true)
        // Pistol grip
        renderer.drawChildBox(gunBase, 0f, -0.075f, 0.14f, 0.055f, 0.13f, 0.065f, gearDark[0], gearDark[1], gearDark[2], spec = 0.35f)
        // Curved extended magazine
        renderer.drawChildBox(gunBase, 0f, -0.105f, -0.06f, 0.058f, 0.19f, 0.095f, metal[0] * 0.6f, metal[1] * 0.6f, metal[2] * 0.6f, spec = 0.65f)
        renderer.drawChildBox(gunBase, 0f, -0.19f, -0.08f, 0.062f, 0.04f, 0.10f, accent[0], accent[1], accent[2], unlit = true)
        // Ventilated handguard shroud
        renderer.drawChildBox(gunBase, 0f, 0.035f, -0.32f, 0.082f, 0.105f, 0.28f, primary[0] * 0.85f, primary[1] * 0.85f, primary[2] * 0.85f, spec = 0.65f)
        // Top Picatinny rail + holographic scope housing + glowing cyan lens
        renderer.drawChildBox(gunBase, 0f, 0.11f, 0.02f, 0.05f, 0.028f, 0.38f, metal[0], metal[1], metal[2], spec = 0.85f)
        renderer.drawChildBox(gunBase, 0f, 0.155f, 0.04f, 0.068f, 0.072f, 0.15f, gearDark[0], gearDark[1], gearDark[2], spec = 0.8f)
        renderer.drawChildBox(gunBase, 0f, 0.155f, -0.04f, 0.050f, 0.050f, 0.018f, 0.0f, 0.88f, 1.0f, unlit = true)
        // Extended steel barrel + suppressor/muzzle brake
        renderer.drawChildBox(gunBase, 0f, 0.04f, -0.56f, 0.038f, 0.038f, 0.28f, metal[0], metal[1], metal[2], spec = 0.90f)
        renderer.drawChildBox(gunBase, 0f, 0.04f, -0.71f, 0.062f, 0.062f, 0.10f, gearDark[0], gearDark[1], gearDark[2], spec = 0.80f)

        // Multi-layered glowing muzzle flash burst
        if (muzzleFlash > 0f) {
            val s = 0.18f + muzzleFlash * 2.2f
            renderer.drawChildBox(gunBase, 0f, 0.04f, -0.82f, s * 1.4f, s * 0.38f, s * 0.38f, 1.0f, 0.86f, 0.28f, unlit = true)
            renderer.drawChildBox(gunBase, 0f, 0.04f, -0.82f, s * 0.38f, s * 1.4f, s * 0.38f, 1.0f, 0.86f, 0.28f, unlit = true)
            renderer.drawChildBox(gunBase, 0f, 0.04f, -0.90f, s * 0.45f, s * 0.45f, s * 1.25f, 1.0f, 0.52f, 0.12f, unlit = true)
        }
    }
}
