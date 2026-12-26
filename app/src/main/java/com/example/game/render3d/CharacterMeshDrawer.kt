package com.example.game.render3d

import android.opengl.Matrix
import com.example.game.model.CharacterCustomization
import com.example.game.systems.CharacterPose
import com.example.game.systems.EquipmentManager

/**
 * Renders realistic, anatomically proportioned 3D human characters with a unified,
 * consistent skeletal hierarchy and canonical local orientation:
 *
 *   Canonical Space (Right-Handed OpenGL ES, Y-Up):
 *     - Forward = -Z (0, 0, -1)  [face, eyes, nose, chest, hands, weapon barrel, toes]
 *     - Up      = +Y (0, 1,  0)
 *     - Right   = +X (1, 0,  0)
 *     - Left    = -X (-1, 0, 0)
 *
 *   Hierarchy:
 *     CharacterRoot -> Pelvis -> { LeftHip -> LeftKnee -> LeftFoot,
 *                                  RightHip -> RightKnee -> RightFoot,
 *                                  Spine -> { Neck -> Head,
 *                                             LeftShoulder -> LeftElbow -> LeftHand,
 *                                             RightShoulder -> RightElbow -> RightHand } }
 *                   -> WeaponSocket (positioned at exact RightHand palm, oriented straight along -Z)
 *                   -> CameraTarget (reference eye/shoulder height marker)
 */
object CharacterMeshDrawer {

    internal data class OutfitPalette(
        val isRangerHero: Boolean,
        val vestMain: FloatArray,
        val vestTrim: FloatArray,
        val innerShirt: FloatArray,
        val innerShirtTrim: FloatArray,
        val overshirtDark: FloatArray,
        val sleeveGrey: FloatArray,
        val sleeveCuff: FloatArray,
        val pantsCol: FloatArray,
        val pantsTrim: FloatArray,
        val pantsCuff: FloatArray,
        val bootLeather: FloatArray,
        val bootCollar: FloatArray,
        val bootSole: FloatArray,
        val bootWelt: FloatArray,
        val capGrey: FloatArray,
        val capPatch: FloatArray,
    )

    private fun buildPalette(
        outfitId: String,
        flash: Float,
        isAllyTint: Boolean,
    ): OutfitPalette {
        fun tint(r: Float, g: Float, b: Float) = floatArrayOf(
            (r + flash).coerceAtMost(1f),
            (g + flash).coerceAtMost(1f),
            (b + flash).coerceAtMost(1f),
        )
        if (outfitId == "rust_hoodie_vest") {
            return OutfitPalette(
                isRangerHero = true,
                vestMain = tint(0.73f, 0.25f, 0.14f),      // Burnt rust-orange sleeveless hooded vest
                vestTrim = tint(0.49f, 0.15f, 0.09f),      // Darker terracotta seam/pocket trim
                innerShirt = tint(0.86f, 0.86f, 0.84f),    // Off-white V-neck inner shirt
                innerShirtTrim = tint(0.72f, 0.72f, 0.70f),
                overshirtDark = tint(0.27f, 0.29f, 0.31f), // Dark charcoal open overshirt
                sleeveGrey = tint(0.44f, 0.46f, 0.49f),    // Medium heather-grey rolled sleeves
                sleeveCuff = tint(0.28f, 0.30f, 0.33f),    // Dark grey rolled cuff edge
                pantsCol = tint(0.35f, 0.37f, 0.40f),      // Slate-grey relaxed cargo pants
                pantsTrim = tint(0.24f, 0.26f, 0.29f),     // Cargo pocket seam & waistband trim
                pantsCuff = tint(0.78f, 0.78f, 0.76f),     // Off-white rolled ankle cuffs
                bootLeather = tint(0.68f, 0.42f, 0.17f),   // Warm camel-tan leather work boots
                bootCollar = tint(0.25f, 0.16f, 0.10f),    // Dark brown padded collar & tongue
                bootSole = tint(0.21f, 0.22f, 0.24f),      // Chunky dark charcoal lug sole
                bootWelt = tint(0.56f, 0.28f, 0.14f),      // Subtle rust midsole tread accent
                capGrey = tint(0.52f, 0.54f, 0.56f),       // Medium slate-grey baseball cap
                capPatch = floatArrayOf(0.19f, 0.26f, 0.35f), // Dark slate-navy rectangular front patch
            )
        }
        val outfit = EquipmentManager.outfitById(outfitId)
        val torsoBase = if (isAllyTint) floatArrayOf(0.24f, 0.44f, 0.36f) else outfit.torsoRgb
        val legBase = if (isAllyTint) floatArrayOf(0.20f, 0.26f, 0.24f) else outfit.legRgb
        val acc = outfit.accentRgb
        return OutfitPalette(
            isRangerHero = false,
            vestMain = tint(acc[0], acc[1], acc[2]),
            vestTrim = tint(acc[0] * 0.68f, acc[1] * 0.68f, acc[2] * 0.68f),
            innerShirt = tint(0.84f, 0.84f, 0.82f),
            innerShirtTrim = tint(0.68f, 0.68f, 0.66f),
            overshirtDark = tint(torsoBase[0], torsoBase[1], torsoBase[2]),
            sleeveGrey = tint(torsoBase[0] * 1.18f, torsoBase[1] * 1.18f, torsoBase[2] * 1.18f),
            sleeveCuff = tint(torsoBase[0] * 0.78f, torsoBase[1] * 0.78f, torsoBase[2] * 0.78f),
            pantsCol = tint(legBase[0], legBase[1], legBase[2]),
            pantsTrim = tint(legBase[0] * 0.72f, legBase[1] * 0.72f, legBase[2] * 0.72f),
            pantsCuff = tint(0.62f, 0.64f, 0.65f),
            bootLeather = tint(0.22f, 0.20f, 0.18f),
            bootCollar = tint(0.14f, 0.14f, 0.15f),
            bootSole = tint(0.12f, 0.13f, 0.14f),
            bootWelt = tint(acc[0] * 0.55f, acc[1] * 0.55f, acc[2] * 0.55f),
            capGrey = tint(torsoBase[0] * 1.12f, torsoBase[1] * 1.12f, torsoBase[2] * 1.12f),
            capPatch = floatArrayOf(acc[0] * 0.7f, acc[1] * 0.7f, acc[2] * 0.7f),
        )
    }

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
        debugMode: Boolean = false,
    ) {
        val ch = EquipmentManager.characterById(cust.characterId)
        val skin = EquipmentManager.skinById(cust.weaponSkinId)
        val hairRgb = EquipmentManager.hairColors.getOrNull(cust.hairColorIndex)?.second ?: ch.defaultHairColor
        val isFemale = ch.isFemale
        val flash = hitFlash * 0.45f
        val tex = renderer.textures
        val palette = buildPalette(cust.outfitId, flash, isAllyTint)

        val gearDark = floatArrayOf(0.14f, 0.15f, 0.16f)
        val metal = floatArrayOf(0.42f, 0.45f, 0.49f)
        val skinCol = floatArrayOf(
            (ch.skinRgb[0] + flash * 0.4f).coerceAtMost(1f),
            (ch.skinRgb[1] + flash * 0.2f).coerceAtMost(1f),
            (ch.skinRgb[2] + flash * 0.2f).coerceAtMost(1f),
        )

        val bodyWidthScale = ch.buildScaleX
        val heightScale = ch.buildScaleY

        // ---------------------------------------------------------------------
        // CharacterRoot (matches PlayerController / CameraController / EnemyAI -Z forward)
        // ---------------------------------------------------------------------
        val characterRoot = FloatArray(16)
        Matrix.setIdentityM(characterRoot, 0)
        Matrix.translateM(characterRoot, 0, x, y + pose.bobY + pose.rootOffsetY, z)
        Matrix.rotateM(characterRoot, 0, yawDeg, 0f, 1f, 0f)
        if (pose.rootPitchX != 0f) {
            Matrix.rotateM(characterRoot, 0, pose.rootPitchX, 1f, 0f, 0f)
        }
        Matrix.scaleM(characterRoot, 0, bodyWidthScale, heightScale * pose.crouchScaleY, bodyWidthScale)

        // ---------------------------------------------------------------------
        // Pelvis & Cargo Pants Legs (hips at y = 0.79f so boot lug sole sits at y = 0.00f)
        // ---------------------------------------------------------------------
        val hipX = if (isFemale) 0.118f else 0.122f
        val leftKneeBase = CharacterGarmentDrawer.drawCargoLeg(
            renderer, characterRoot, -hipX, pose.leftLegDeg, pose.leftKneeDeg, palette, debugMode,
        )
        val rightKneeBase = CharacterGarmentDrawer.drawCargoLeg(
            renderer, characterRoot, hipX, pose.rightLegDeg, pose.rightKneeDeg, palette, debugMode,
        )
        CharacterGarmentDrawer.drawPelvisAndWaist(renderer, characterRoot, palette)

        // ---------------------------------------------------------------------
        // Spine / Upper Torso (3-layer white V-neck, charcoal overshirt, rust hooded vest)
        // ---------------------------------------------------------------------
        val spineLocal = FloatArray(16)
        Matrix.setIdentityM(spineLocal, 0)
        Matrix.translateM(spineLocal, 0, 0f, 0.89f, 0f)
        Matrix.rotateM(spineLocal, 0, pose.shoulderTwistDeg, 0f, 1f, 0f)
        Matrix.rotateM(spineLocal, 0, pose.torsoLeanX, 1f, 0f, 0f)
        val spineWorld = FloatArray(16)
        Matrix.multiplyMM(spineWorld, 0, characterRoot, 0, spineLocal, 0)

        CharacterGarmentDrawer.drawLayeredTorso(renderer, spineWorld, isFemale, palette, skinCol)

        // ---------------------------------------------------------------------
        // Neck & Sculpted Human Head (face, eyes, nose, lips, beard, cap ALL facing -Z)
        // ---------------------------------------------------------------------
        val headLocal = FloatArray(16)
        Matrix.setIdentityM(headLocal, 0)
        Matrix.translateM(headLocal, 0, 0f, 0.51f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headPitchDeg, 1f, 0f, 0f)
        val headWorld = FloatArray(16)
        Matrix.multiplyMM(headWorld, 0, spineWorld, 0, headLocal, 0)

        renderer.drawChildMesh(headWorld, renderer.taperedCylMesh, 0f, -0.02f, 0f, 0.125f, 0.12f, 0.12f, skinCol[0] * 0.90f, skinCol[1] * 0.88f, skinCol[2] * 0.86f, tex.skinTex, 1.5f, spec = 0.14f, subsurface = 0.8f)

        val activeHeadMesh = renderer.externalHeadMesh ?: renderer.headMesh
        val headScale = if (isFemale) 0.295f else 0.312f
        renderer.drawChildMesh(headWorld, activeHeadMesh, 0f, 0.19f, 0f, headScale, headScale * 1.12f, headScale * 1.05f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, 1.2f, spec = 0.16f, subsurface = 0.85f)

        // Ears (sides, slightly behind head midline)
        for (ex in floatArrayOf(-0.122f, 0.122f)) {
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, ex, 0.19f, 0.015f, 0.038f, 0.068f, 0.045f, skinCol[0] * 0.88f, skinCol[1] * 0.84f, skinCol[2] * 0.82f, tex.skinTex, spec = 0.14f, subsurface = 0.9f)
        }
        // Nose (bridge slopes from brow down-forward to tip along -Z)
        renderer.drawChildMesh(headWorld, renderer.taperedCylMesh, 0f, 0.152f, -0.144f, 0.032f, 0.068f, 0.042f, skinCol[0] * 0.96f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, rotX = 16f, spec = 0.18f, subsurface = 0.8f)
        renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.156f, -0.154f, 0.036f, 0.030f, 0.034f, skinCol[0] * 0.98f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, spec = 0.22f, subsurface = 0.85f)
        // Lips
        renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.112f, -0.132f, 0.060f, 0.017f, 0.022f, skinCol[0] * 0.78f, skinCol[1] * 0.48f, skinCol[2] * 0.44f, tex.skinTex, spec = 0.26f, subsurface = 0.7f)

        val hairStyle = EquipmentManager.hairStyleById(cust.hairStyleId).styleIndex
        val browThick = if (hairStyle == 4 || palette.isRangerHero) 0.018f else 0.014f
        // Detailed Realistic Eyes + Eyebrows (facing -Z)
        for (ex in floatArrayOf(-0.048f, 0.048f)) {
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, ex, 0.215f, -0.128f, 0.038f, 0.026f, 0.022f, 0.92f, 0.90f, 0.88f, tex.noneTex, spec = 0.92f)
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, ex, 0.215f, -0.138f, 0.022f, 0.022f, 0.014f, 0.18f, 0.12f, 0.08f, tex.noneTex, spec = 0.96f)
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, ex + 0.005f, 0.221f, -0.144f, 0.007f, 0.007f, 0.006f, 0.98f, 0.98f, 1.0f, tex.noneTex, unlit = true)
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, ex, 0.244f, -0.133f, 0.060f, browThick, 0.022f, hairRgb[0] * 0.86f, hairRgb[1] * 0.86f, hairRgb[2] * 0.86f, tex.fabricTex, rotZ = if (ex < 0f) -6f else 6f, spec = 0.12f)
        }

        // Hair, Baseball Cap & Trimmed Beard + unique character archetype silhouettes
        val effectiveHairStyle = if (palette.isRangerHero) 4 else if (ch.archetype == "RANGER_CAP") 4 else hairStyle
        CharacterGarmentDrawer.drawHeadgearAndHair(
            renderer = renderer,
            headWorld = headWorld,
            hairStyle = effectiveHairStyle,
            isFemale = isFemale,
            hairRgb = hairRgb,
            p = palette,
        )
        CharacterGarmentDrawer.drawArchetypeSilhouette(
            renderer = renderer,
            spineWorld = spineWorld,
            headWorld = headWorld,
            archetype = ch.archetype,
            p = palette,
        )

        // ---------------------------------------------------------------------
        // Arms (Rolled grey overshirt sleeves + bare forearms + articulated hands)
        // ---------------------------------------------------------------------
        val shoulderX = if (isFemale) 0.265f else 0.295f
        val leftArmChain = CharacterGarmentDrawer.drawRolledSleeveArm(
            renderer = renderer,
            spineLocal = spineLocal,
            spineWorld = spineWorld,
            offsetX = -shoulderX,
            shoulderDeg = pose.leftArmDeg,
            shoulderYawDeg = pose.leftArmYawDeg,
            shoulderRollZ = pose.leftArmRollZ,
            elbowDeg = pose.leftElbowDeg,
            p = palette,
            skinCol = skinCol,
            isLeft = true,
            debugMode = debugMode,
        )
        val rightArmChain = CharacterGarmentDrawer.drawRolledSleeveArm(
            renderer = renderer,
            spineLocal = spineLocal,
            spineWorld = spineWorld,
            offsetX = shoulderX,
            shoulderDeg = pose.rightArmDeg,
            shoulderYawDeg = pose.rightArmYawDeg,
            shoulderRollZ = pose.rightArmRollZ,
            elbowDeg = pose.rightElbowDeg,
            p = palette,
            skinCol = skinCol,
            isLeft = false,
            debugMode = debugMode,
        )

        // ---------------------------------------------------------------------
        // WeaponSocket: anchored to EXACT RightHand palm in CharacterRoot space,
        // oriented along canonical forward -Z (+ weaponYawDeg / weaponTiltDeg).
        // ---------------------------------------------------------------------
        val palmToRoot = FloatArray(16)
        val palmOffset = FloatArray(16)
        Matrix.setIdentityM(palmOffset, 0)
        Matrix.translateM(palmOffset, 0, -0.008f, -0.252f, -0.015f)
        Matrix.multiplyMM(palmToRoot, 0, rightArmChain.elbowToRoot, 0, palmOffset, 0)

        val palmX = palmToRoot[12]
        val palmY = palmToRoot[13]
        val palmZ = palmToRoot[14]

        val isPistol = cust.equippedWeaponId == "shakti_pistol"
        val weaponSocketLocal = FloatArray(16)
        Matrix.setIdentityM(weaponSocketLocal, 0)
        Matrix.translateM(weaponSocketLocal, 0, palmX, palmY, palmZ + pose.weaponKickZ * 0.16f)
        if (pose.weaponYawDeg != 0f) {
            Matrix.rotateM(weaponSocketLocal, 0, pose.weaponYawDeg, 0f, 1f, 0f)
        }
        if (pose.weaponTiltDeg != 0f) {
            Matrix.rotateM(weaponSocketLocal, 0, pose.weaponTiltDeg, 1f, 0f, 0f)
        }
        if (isPistol) {
            Matrix.translateM(weaponSocketLocal, 0, 0f, 0.036f, -0.018f)
        } else {
            Matrix.translateM(weaponSocketLocal, 0, 0f, 0.068f, -0.118f)
        }

        val weaponSocketWorld = FloatArray(16)
        Matrix.multiplyMM(weaponSocketWorld, 0, characterRoot, 0, weaponSocketLocal, 0)

        val extWep = renderer.externalWeaponMesh
        if (extWep != null) {
            renderer.drawChildMesh(weaponSocketWorld, extWep, 0f, 0f, 0f, 0.85f, 0.85f, 0.85f, skin.primaryRgb[0], skin.primaryRgb[1], skin.primaryRgb[2], tex.metalTex, 2.0f, spec = 0.85f, metal = 0.8f)
        } else {
            drawRealisticWeapon(renderer, cust.equippedWeaponId, weaponSocketWorld, skin.primaryRgb, skin.accentRgb, gearDark, metal, muzzleFlash)
        }

        if (debugMode) {
            drawDebugGizmos(
                renderer = renderer,
                characterRoot = characterRoot,
                spineWorld = spineWorld,
                headWorld = headWorld,
                weaponSocketWorld = weaponSocketWorld,
                leftKneeWorld = leftKneeBase,
                rightKneeWorld = rightKneeBase,
                leftElbowWorld = leftArmChain.elbowWorld,
                rightElbowWorld = rightArmChain.elbowWorld,
            )
        }
    }

    internal data class ArmChainResult(
        val elbowToRoot: FloatArray,
        val elbowWorld: FloatArray,
    )

    private fun drawDebugGizmos(
        renderer: BattlezoneRenderer,
        characterRoot: FloatArray,
        spineWorld: FloatArray,
        headWorld: FloatArray,
        weaponSocketWorld: FloatArray,
        leftKneeWorld: FloatArray,
        rightKneeWorld: FloatArray,
        leftElbowWorld: FloatArray,
        rightElbowWorld: FloatArray,
    ) {
        val none = renderer.textures.noneTex
        renderer.drawChildMesh(characterRoot, renderer.cubeMesh, 0f, 0.85f, -0.50f, 0.025f, 0.025f, 1.0f, 0f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(characterRoot, renderer.sphereMesh, 0f, 0.85f, -1.02f, 0.08f, 0.08f, 0.08f, 0f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(spineWorld, renderer.cubeMesh, 0f, 0.30f, -0.45f, 0.022f, 0.022f, 0.90f, 0.1f, 1f, 0.25f, none, unlit = true)
        renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0f, 0.30f, -0.92f, 0.07f, 0.07f, 0.07f, 0.1f, 1f, 0.25f, none, unlit = true)
        renderer.drawChildMesh(headWorld, renderer.cubeMesh, 0f, 0.20f, -0.40f, 0.020f, 0.020f, 0.80f, 1f, 0.92f, 0.1f, none, unlit = true)
        renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.20f, -0.82f, 0.065f, 0.065f, 0.065f, 1f, 0.92f, 0.1f, none, unlit = true)
        renderer.drawChildMesh(weaponSocketWorld, renderer.cubeMesh, 0f, 0.04f, -0.58f, 0.020f, 0.020f, 1.15f, 1f, 0.18f, 0.18f, none, unlit = true)
        renderer.drawChildMesh(weaponSocketWorld, renderer.sphereMesh, 0f, 0.04f, -1.16f, 0.07f, 0.07f, 0.07f, 1f, 0.18f, 0.18f, none, unlit = true)
        renderer.drawChildMesh(characterRoot, renderer.sphereMesh, 0.72f, 1.82f, 0f, 0.09f, 0.09f, 0.09f, 1f, 0.25f, 1f, none, unlit = true)
        renderer.drawChildMesh(characterRoot, renderer.sphereMesh, 0f, 0.85f, 0f, 0.08f, 0.08f, 0.08f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.08f, 0.08f, 0.08f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.07f, 0.07f, 0.07f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(leftKneeWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.07f, 0.07f, 0.07f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(rightKneeWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.07f, 0.07f, 0.07f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(leftElbowWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.06f, 0.06f, 0.06f, 1f, 1f, 1f, none, unlit = true)
        renderer.drawChildMesh(rightElbowWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.06f, 0.06f, 0.06f, 1f, 1f, 1f, none, unlit = true)
    }

    private fun drawRealisticWeapon(
        renderer: BattlezoneRenderer,
        weaponId: String,
        gunBase: FloatArray,
        primary: FloatArray,
        accent: FloatArray,
        gearDark: FloatArray,
        metal: FloatArray,
        muzzleFlash: Float,
    ) {
        val tex = renderer.textures
        val isSniper = weaponId == "drona_dmr"
        val isSmg = weaponId == "vajra_smg"
        val isShotgun = weaponId == "agni_shotgun"
        val isPistol = weaponId == "shakti_pistol"

        if (isPistol) {
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.04f, -0.06f, 0.044f, 0.058f, 0.25f, primary[0], primary[1], primary[2], tex.metalTex, spec = 0.88f, metal = 0.82f)
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.04f, 0.01f, 0.040f, 0.11f, 0.055f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = -14f, spec = 0.24f)
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.045f, -0.18f, 0.024f, 0.09f, 0.024f, metal[0], metal[1], metal[2], tex.metalTex, rotX = -90f, spec = 0.94f, metal = 0.92f)
            drawMuzzleFlash(renderer, gunBase, -0.28f, muzzleFlash)
            return
        }

        val barrelLen = when {
            isSniper -> 0.56f
            isShotgun -> 0.34f
            isSmg -> 0.14f
            else -> 0.30f
        }
        val recvLen = if (isSmg) 0.34f else if (isSniper) 0.48f else 0.42f

        if (!isSmg) {
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.03f, 0.19f, 0.042f, 0.20f, 0.042f, metal[0] * 0.7f, metal[1] * 0.7f, metal[2] * 0.7f, tex.metalTex, rotX = 90f, spec = 0.72f, metal = 0.8f)
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.015f, 0.35f, 0.062f, 0.125f, 0.14f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, spec = 0.28f)
            if (isSniper) {
                renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.088f, 0.33f, 0.056f, 0.036f, 0.13f, gearDark[0], gearDark[1], gearDark[2], tex.fabricTex, spec = 0.22f)
            }
        }

        renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.036f, 0.01f, 0.080f, 0.122f, recvLen, primary[0], primary[1], primary[2], tex.metalTex, 1.8f, spec = 0.84f, metal = 0.80f)
        for (sx in floatArrayOf(-0.042f, 0.042f)) {
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, sx, 0.046f, -0.02f, 0.012f, 0.022f, recvLen * 0.82f, accent[0], accent[1], accent[2], tex.metalTex, spec = 0.78f, metal = 0.75f)
        }
        renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.072f, 0.13f, 0.048f, 0.135f, 0.062f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = -16f, spec = 0.20f)

        if (isShotgun) {
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, -0.018f, -0.20f, 0.038f, 0.42f, 0.038f, metal[0] * 0.8f, metal[1] * 0.8f, metal[2] * 0.8f, tex.metalTex, rotX = -90f, spec = 0.84f, metal = 0.85f)
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, -0.022f, -0.26f, 0.064f, 0.18f, 0.064f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = -90f, spec = 0.30f)
        } else {
            val magH = if (isSniper) 0.13f else if (isSmg) 0.22f else 0.185f
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.095f, -0.06f, 0.046f, magH, 0.082f, metal[0] * 0.56f, metal[1] * 0.56f, metal[2] * 0.58f, tex.metalTex, rotX = 12f, spec = 0.74f, metal = 0.80f)
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.095f - magH * 0.48f, -0.078f, 0.050f, 0.030f, 0.088f, accent[0] * 0.85f, accent[1] * 0.85f, accent[2] * 0.85f, tex.metalTex, spec = 0.68f, metal = 0.72f)
        }

        val guardLen = if (isSmg) 0.18f else if (isSniper) 0.34f else 0.28f
        renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.038f, -recvLen * 0.5f, 0.068f, guardLen, 0.068f, primary[0] * 0.88f, primary[1] * 0.88f, primary[2] * 0.88f, tex.carbonTex, rotX = -90f, spec = 0.72f, metal = 0.68f)

        if (!isSniper && !isShotgun) {
            renderer.drawChildMesh(gunBase, renderer.taperedCylMesh, 0f, -0.045f, -0.26f, 0.034f, 0.095f, 0.034f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, spec = 0.24f)
        }

        renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.098f, 0.0f, 0.040f, 0.020f, recvLen * 0.88f, metal[0], metal[1], metal[2], tex.metalTex, spec = 0.90f, metal = 0.90f)
        if (isSniper) {
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.155f, 0.12f, 0.052f, 0.30f, 0.052f, gearDark[0], gearDark[1], gearDark[2], tex.metalTex, rotX = -90f, spec = 0.82f, metal = 0.85f)
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.155f, -0.14f, 0.072f, 0.09f, 0.072f, gearDark[0], gearDark[1], gearDark[2], tex.metalTex, rotX = -90f, spec = 0.82f, metal = 0.85f)
            renderer.drawChildMesh(gunBase, renderer.sphereMesh, 0f, 0.155f, -0.23f, 0.058f, 0.058f, 0.020f, 0.26f, 0.44f, 0.54f, tex.noneTex, spec = 1.0f, metal = 0.9f)
        } else {
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.135f, 0.04f, 0.058f, 0.062f, 0.12f, gearDark[0], gearDark[1], gearDark[2], tex.metalTex, spec = 0.78f, metal = 0.75f)
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, 0.135f, -0.024f, 0.042f, 0.042f, 0.015f, 0.22f, 0.38f, 0.46f, tex.noneTex, spec = 1.0f, metal = 0.9f)
        }

        val barrelStartZ = -recvLen * 0.5f - guardLen + 0.02f
        renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.040f, barrelStartZ, 0.032f, barrelLen, 0.032f, metal[0], metal[1], metal[2], tex.metalTex, rotX = -90f, spec = 0.94f, metal = 0.94f)
        val muzzleZ = barrelStartZ - barrelLen
        renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, 0.040f, muzzleZ, 0.054f, if (isSmg) 0.13f else 0.11f, 0.054f, gearDark[0], gearDark[1], gearDark[2], tex.metalTex, rotX = -90f, spec = 0.72f, metal = 0.78f)

        drawMuzzleFlash(renderer, gunBase, muzzleZ - 0.16f, muzzleFlash)
    }

    private fun drawMuzzleFlash(renderer: BattlezoneRenderer, gunBase: FloatArray, zPos: Float, muzzleFlash: Float) {
        if (muzzleFlash <= 0f) return
        val s = 0.16f + muzzleFlash * 1.9f
        renderer.drawChildMesh(gunBase, renderer.sphereMesh, 0f, 0.040f, zPos, s * 0.8f, s * 0.8f, s * 1.35f, 1.0f, 0.82f, 0.36f, renderer.textures.noneTex, unlit = true)
        renderer.drawChildMesh(gunBase, renderer.sphereMesh, 0f, 0.040f, zPos - s * 0.4f, s * 0.38f, s * 0.38f, s * 1.15f, 0.98f, 0.54f, 0.18f, renderer.textures.noneTex, unlit = true)
    }
}
