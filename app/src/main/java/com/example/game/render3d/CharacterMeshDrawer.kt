package com.example.game.render3d

import android.opengl.Matrix
import com.example.game.model.CharacterCustomization
import com.example.game.systems.CharacterPose
import com.example.game.systems.EquipmentManager

/**
 * Renders realistic, anatomically proportioned 3D human characters dressed strictly
 * in a plain white crew-neck t-shirt, plain athletic shorts, and minimal low-top shoes.
 * All tactical armor, vests, backpacks, belts, pouches, holsters, pads, helmets, and
 * accessories are stripped so the full sculpted human silhouette, bare arms, bare legs,
 * bare hands/fingers, and unobstructed face/hair are clearly visible.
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
        val skin = EquipmentManager.skinById(cust.weaponSkinId)
        val hairRgb = EquipmentManager.hairColors.getOrNull(cust.hairColorIndex)?.second ?: ch.defaultHairColor
        val isFemale = ch.id == "kavya" || ch.id == "meera"
        val flash = hitFlash * 0.45f
        val tex = renderer.textures

        // Plain white cotton t-shirt & simple neutral athletic shorts
        val shirtCol = floatArrayOf(
            (0.92f + flash).coerceAtMost(1f),
            (0.92f + flash).coerceAtMost(1f),
            (0.90f + flash).coerceAtMost(1f),
        )
        val shirtTrim = floatArrayOf(0.84f, 0.84f, 0.82f)
        val shortsCol = if (isAllyTint) {
            floatArrayOf(0.24f, 0.30f, 0.27f)
        } else {
            floatArrayOf(0.18f, 0.20f, 0.23f)
        }
        val shoeUpper = floatArrayOf(0.86f, 0.86f, 0.85f)
        val shoeSole = floatArrayOf(0.22f, 0.23f, 0.24f)
        val gearDark = floatArrayOf(0.14f, 0.15f, 0.16f)
        val metal = floatArrayOf(0.42f, 0.45f, 0.49f)
        val skinCol = floatArrayOf(
            (ch.skinRgb[0] + flash * 0.4f).coerceAtMost(1f),
            (ch.skinRgb[1] + flash * 0.2f).coerceAtMost(1f),
            (ch.skinRgb[2] + flash * 0.2f).coerceAtMost(1f),
        )

        val bodyWidthScale = if (isFemale) 0.90f else 1.0f
        val heightScale = if (isFemale) 0.96f else 1.01f

        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, x, y + pose.bobY, z)
        Matrix.rotateM(root, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(root, 0, bodyWidthScale, heightScale * pose.crouchScaleY, bodyWidthScale)

        // 1. Legs: plain shorts covering upper thighs, bare skin knees & calves, minimal low-top shoes
        val hipX = if (isFemale) 0.118f else 0.122f
        drawLeg(renderer, root, -hipX, pose.leftLegDeg, pose.leftKneeDeg, shortsCol, skinCol, shoeUpper, shoeSole)
        drawLeg(renderer, root, hipX, pose.rightLegDeg, pose.rightKneeDeg, shortsCol, skinCol, shoeUpper, shoeSole)

        // 2. Plain shorts waistband & pelvis
        renderer.drawChildMesh(root, renderer.roundedBoxMesh, 0f, 0.80f, 0f, 0.41f, 0.17f, 0.26f, shortsCol[0], shortsCol[1], shortsCol[2], tex.fabricTex, 2.2f, spec = 0.10f)
        renderer.drawChildMesh(root, renderer.taperedCylMesh, 0f, 0.845f, 0f, 0.42f, 0.045f, 0.27f, shortsCol[0] * 0.85f, shortsCol[1] * 0.85f, shortsCol[2] * 0.85f, tex.fabricTex, 2.4f, spec = 0.10f)

        // 3. Upper Torso: ONLY plain fitted white crew-neck t-shirt (no vest, armor, backpack, belt, or straps)
        val torsoLocal = FloatArray(16)
        Matrix.setIdentityM(torsoLocal, 0)
        Matrix.translateM(torsoLocal, 0, 0f, 0.88f, 0f)
        Matrix.rotateM(torsoLocal, 0, pose.torsoLeanX, 1f, 0f, 0f)
        Matrix.rotateM(torsoLocal, 0, pose.shoulderTwistDeg, 0f, 1f, 0f)
        val torsoBase = FloatArray(16)
        Matrix.multiplyMM(torsoBase, 0, root, 0, torsoLocal, 0)

        val torsoMesh = if (isFemale) renderer.femaleTorsoMesh else renderer.maleTorsoMesh
        renderer.drawChildMesh(torsoBase, torsoMesh, 0f, 0.0f, 0f, 1.0f, 1.0f, 1.0f, shirtCol[0], shirtCol[1], shirtCol[2], tex.fabricTex, 2.6f, spec = 0.10f)
        // Subtle white ribbed crew-neck collar & bottom hem
        renderer.drawChildMesh(torsoBase, renderer.taperedCylMesh, 0f, 0.49f, 0f, 0.175f, 0.036f, 0.155f, shirtTrim[0], shirtTrim[1], shirtTrim[2], tex.fabricTex, 2.2f, spec = 0.10f)
        renderer.drawChildMesh(torsoBase, renderer.taperedCylMesh, 0f, 0.005f, 0f, 0.42f, 0.025f, 0.265f, shirtTrim[0], shirtTrim[1], shirtTrim[2], tex.fabricTex, 2.4f, spec = 0.08f)

        // 4. Sculpted Human Head & Unobstructed Face/Hair (no helmet, visor, goggles, mask, or headset)
        val headLocal = FloatArray(16)
        Matrix.setIdentityM(headLocal, 0)
        Matrix.translateM(headLocal, 0, 0f, 0.51f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(headLocal, 0, pose.headPitchDeg, 1f, 0f, 0f)
        val headBase = FloatArray(16)
        Matrix.multiplyMM(headBase, 0, torsoBase, 0, headLocal, 0)

        renderer.drawChildMesh(headBase, renderer.taperedCylMesh, 0f, -0.02f, 0f, 0.125f, 0.115f, 0.12f, skinCol[0] * 0.90f, skinCol[1] * 0.88f, skinCol[2] * 0.86f, tex.skinTex, 1.5f, spec = 0.14f, subsurface = 0.8f)

        val activeHeadMesh = renderer.externalHeadMesh ?: renderer.headMesh
        val headScale = if (isFemale) 0.295f else 0.312f
        renderer.drawChildMesh(headBase, activeHeadMesh, 0f, 0.19f, 0f, headScale, headScale * 1.12f, headScale * 1.05f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, 1.2f, spec = 0.16f, subsurface = 0.85f)

        // Ears
        for (ex in floatArrayOf(-0.122f, 0.122f)) {
            renderer.drawChildMesh(headBase, renderer.sphereMesh, ex, 0.19f, 0.015f, 0.038f, 0.068f, 0.045f, skinCol[0] * 0.88f, skinCol[1] * 0.84f, skinCol[2] * 0.82f, tex.skinTex, spec = 0.14f, subsurface = 0.9f)
        }
        // Nose
        renderer.drawChildMesh(headBase, renderer.taperedCylMesh, 0f, 0.155f, -0.142f, 0.032f, 0.068f, 0.042f, skinCol[0] * 0.96f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, rotX = -18f, spec = 0.18f, subsurface = 0.8f)
        renderer.drawChildMesh(headBase, renderer.sphereMesh, 0f, 0.158f, -0.154f, 0.036f, 0.030f, 0.034f, skinCol[0] * 0.98f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, spec = 0.22f, subsurface = 0.85f)
        // Lips
        renderer.drawChildMesh(headBase, renderer.roundedBoxMesh, 0f, 0.112f, -0.132f, 0.062f, 0.018f, 0.022f, skinCol[0] * 0.78f, skinCol[1] * 0.48f, skinCol[2] * 0.44f, tex.skinTex, spec = 0.28f, subsurface = 0.7f)

        // Detailed Realistic Eyes (fully visible) + eyebrows
        for (ex in floatArrayOf(-0.048f, 0.048f)) {
            renderer.drawChildMesh(headBase, renderer.sphereMesh, ex, 0.215f, -0.128f, 0.038f, 0.026f, 0.022f, 0.92f, 0.90f, 0.88f, tex.noneTex, spec = 0.92f)
            renderer.drawChildMesh(headBase, renderer.sphereMesh, ex, 0.215f, -0.138f, 0.022f, 0.022f, 0.014f, 0.16f, 0.12f, 0.09f, tex.noneTex, spec = 0.96f)
            renderer.drawChildMesh(headBase, renderer.sphereMesh, ex + 0.005f, 0.221f, -0.144f, 0.007f, 0.007f, 0.006f, 0.98f, 0.98f, 1.0f, tex.noneTex, unlit = true)
            renderer.drawChildMesh(headBase, renderer.roundedBoxMesh, ex, 0.244f, -0.132f, 0.056f, 0.014f, 0.022f, hairRgb[0] * 0.9f, hairRgb[1] * 0.9f, hairRgb[2] * 0.9f, tex.fabricTex, rotZ = if (ex < 0f) -6f else 6f, spec = 0.14f)
        }

        // Natural Hair (fallback to natural crop if user previously picked helmet style)
        val hairStyle = EquipmentManager.hairStyleById(cust.hairStyleId).styleIndex
        when (hairStyle) {
            1 -> {
                renderer.drawChildMesh(headBase, renderer.helmetMesh, 0f, 0.19f, 0.018f, 0.305f, 0.32f, 0.31f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.26f)
                renderer.drawChildMesh(headBase, renderer.sphereMesh, 0f, 0.345f, -0.045f, 0.19f, 0.12f, 0.24f, hairRgb[0] * 1.08f, hairRgb[1] * 1.08f, hairRgb[2] * 1.08f, tex.fabricTex, 2.0f, rotX = -14f, spec = 0.28f)
                renderer.drawChildMesh(headBase, renderer.sphereMesh, -0.08f, 0.32f, -0.03f, 0.12f, 0.10f, 0.20f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.24f)
                renderer.drawChildMesh(headBase, renderer.sphereMesh, 0.08f, 0.32f, -0.03f, 0.12f, 0.10f, 0.20f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.24f)
            }
            3 -> {
                renderer.drawChildMesh(headBase, renderer.helmetMesh, 0f, 0.185f, 0.015f, 0.305f, 0.31f, 0.305f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.24f)
                renderer.drawChildMesh(headBase, renderer.sphereMesh, 0f, 0.27f, 0.18f, 0.13f, 0.13f, 0.13f, hairRgb[0] * 0.92f, hairRgb[1] * 0.92f, hairRgb[2] * 0.92f, tex.fabricTex, 2.2f, spec = 0.22f)
                if (isFemale) {
                    renderer.drawChildMesh(headBase, renderer.limbMesh, 0f, 0.14f, 0.22f, 0.11f, 0.26f, 0.10f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, rotX = 18f, spec = 0.24f)
                }
            }
            else -> {
                renderer.drawChildMesh(headBase, renderer.helmetMesh, 0f, 0.185f, 0.016f, 0.304f, 0.315f, 0.308f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.24f)
                renderer.drawChildMesh(headBase, renderer.sphereMesh, 0f, 0.305f, -0.085f, 0.24f, 0.095f, 0.13f, hairRgb[0] * 1.06f, hairRgb[1] * 1.06f, hairRgb[2] * 1.06f, tex.fabricTex, 2.0f, spec = 0.24f)
                if (isFemale) {
                    renderer.drawChildMesh(headBase, renderer.limbMesh, -0.11f, 0.17f, 0.08f, 0.09f, 0.26f, 0.11f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.22f)
                    renderer.drawChildMesh(headBase, renderer.limbMesh, 0.11f, 0.17f, 0.08f, 0.09f, 0.26f, 0.11f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.22f)
                }
            }
        }

        // 5. Bare Arms with Short White T-Shirt Sleeves & Bare Fingered Hands
        val shoulderX = if (isFemale) 0.275f else 0.305f
        drawArm(renderer, torsoBase, -shoulderX, pose.leftArmDeg, pose.leftElbowDeg, shirtCol, skinCol, isLeft = true)
        val rightForearmEnd = drawArm(renderer, torsoBase, shoulderX, pose.rightArmDeg, pose.rightElbowDeg, shirtCol, skinCol, isLeft = false)

        // 6. Equipped Weapon Mounted to Right Hand (so combat remains fully playable)
        val gunM = FloatArray(16)
        Matrix.setIdentityM(gunM, 0)
        Matrix.translateM(gunM, 0, -0.02f, -0.25f, -0.07f + pose.weaponKickZ * 0.20f)
        Matrix.rotateM(gunM, 0, 82f + pose.weaponTiltDeg, 1f, 0f, 0f)
        val gunBase = FloatArray(16)
        Matrix.multiplyMM(gunBase, 0, rightForearmEnd, 0, gunM, 0)

        val extWep = renderer.externalWeaponMesh
        if (extWep != null) {
            renderer.drawChildMesh(gunBase, extWep, 0f, 0f, 0f, 0.85f, 0.85f, 0.85f, skin.primaryRgb[0], skin.primaryRgb[1], skin.primaryRgb[2], tex.metalTex, 2.0f, spec = 0.85f, metal = 0.8f)
        } else {
            drawRealisticWeapon(renderer, cust.equippedWeaponId, gunBase, skin.primaryRgb, skin.accentRgb, gearDark, metal, muzzleFlash)
        }
    }

    private fun drawLeg(
        renderer: BattlezoneRenderer,
        root: FloatArray,
        offsetX: Float,
        hipDeg: Float,
        kneeDeg: Float,
        shortsCol: FloatArray,
        skinCol: FloatArray,
        shoeUpper: FloatArray,
        shoeSole: FloatArray,
    ) {
        val tex = renderer.textures
        val hipLocal = FloatArray(16)
        Matrix.setIdentityM(hipLocal, 0)
        Matrix.translateM(hipLocal, 0, offsetX, 0.77f, 0f)
        Matrix.rotateM(hipLocal, 0, hipDeg, 1f, 0f, 0f)
        val hipBase = FloatArray(16)
        Matrix.multiplyMM(hipBase, 0, root, 0, hipLocal, 0)

        // Shorts leg sleeve covering upper thigh down to above the knee
        renderer.drawChildMesh(hipBase, renderer.sphereMesh, 0f, 0f, 0f, 0.195f, 0.195f, 0.205f, shortsCol[0], shortsCol[1], shortsCol[2], tex.fabricTex, 2.0f, spec = 0.10f)
        renderer.drawChildMesh(hipBase, renderer.limbMesh, 0f, -0.115f, 0f, 0.215f, 0.25f, 0.222f, shortsCol[0], shortsCol[1], shortsCol[2], tex.fabricTex, 2.2f, spec = 0.10f)

        // Bare lower thigh emerging from shorts
        renderer.drawChildMesh(hipBase, renderer.limbMesh, 0f, -0.255f, 0f, 0.175f, 0.26f, 0.184f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, 1.8f, spec = 0.15f, subsurface = 0.80f)

        val kneeLocal = FloatArray(16)
        Matrix.setIdentityM(kneeLocal, 0)
        Matrix.translateM(kneeLocal, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(kneeLocal, 0, kneeDeg, 1f, 0f, 0f)
        val kneeBase = FloatArray(16)
        Matrix.multiplyMM(kneeBase, 0, hipBase, 0, kneeLocal, 0)

        // Bare knee joint & bare calf / shin (no knee pads or tactical pants)
        renderer.drawChildMesh(kneeBase, renderer.sphereMesh, 0f, 0f, 0f, 0.148f, 0.148f, 0.158f, skinCol[0] * 0.96f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, 1.6f, spec = 0.16f, subsurface = 0.82f)
        renderer.drawChildMesh(kneeBase, renderer.limbMesh, 0f, -0.175f, 0.008f, 0.148f, 0.35f, 0.158f, skinCol[0] * 0.98f, skinCol[1] * 0.96f, skinCol[2] * 0.94f, tex.skinTex, 1.8f, spec = 0.16f, subsurface = 0.82f)

        // Minimal low-top white casual shoes
        renderer.drawChildMesh(kneeBase, renderer.bootMesh, 0f, -0.335f, -0.035f, 0.175f, 0.105f, 0.255f, shoeUpper[0], shoeUpper[1], shoeUpper[2], tex.fabricTex, 1.8f, spec = 0.18f)
        renderer.drawChildMesh(kneeBase, renderer.roundedBoxMesh, 0f, -0.382f, -0.055f, 0.140f, 0.032f, 0.248f, shoeSole[0], shoeSole[1], shoeSole[2], tex.concreteTex, 1.6f, spec = 0.12f)
    }

    private fun drawArm(
        renderer: BattlezoneRenderer,
        torsoBase: FloatArray,
        offsetX: Float,
        shoulderDeg: Float,
        elbowDeg: Float,
        shirtCol: FloatArray,
        skinCol: FloatArray,
        isLeft: Boolean,
    ): FloatArray {
        val tex = renderer.textures
        val shLocal = FloatArray(16)
        Matrix.setIdentityM(shLocal, 0)
        Matrix.translateM(shLocal, 0, offsetX, 0.41f, 0f)
        Matrix.rotateM(shLocal, 0, shoulderDeg, 1f, 0f, 0f)
        val shBase = FloatArray(16)
        Matrix.multiplyMM(shBase, 0, torsoBase, 0, shLocal, 0)

        // Short white t-shirt sleeve over shoulder & upper bicep (no pauldrons)
        renderer.drawChildMesh(shBase, renderer.sphereMesh, 0f, 0f, 0f, 0.165f, 0.162f, 0.165f, shirtCol[0], shirtCol[1], shirtCol[2], tex.fabricTex, 2.0f, spec = 0.10f)
        renderer.drawChildMesh(shBase, renderer.limbMesh, 0f, -0.082f, 0f, 0.156f, 0.165f, 0.160f, shirtCol[0], shirtCol[1], shirtCol[2], tex.fabricTex, 2.2f, spec = 0.10f)

        // Bare lower bicep emerging from short sleeve
        renderer.drawChildMesh(shBase, renderer.limbMesh, 0f, -0.195f, 0f, 0.128f, 0.205f, 0.132f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, 1.6f, spec = 0.16f, subsurface = 0.80f)

        val elLocal = FloatArray(16)
        Matrix.setIdentityM(elLocal, 0)
        Matrix.translateM(elLocal, 0, 0f, -0.28f, 0f)
        Matrix.rotateM(elLocal, 0, elbowDeg, 1f, 0f, 0f)
        val elBase = FloatArray(16)
        Matrix.multiplyMM(elBase, 0, shBase, 0, elLocal, 0)

        // Bare elbow joint & forearm (no elbow pads or tactical cuffs)
        renderer.drawChildMesh(elBase, renderer.sphereMesh, 0f, 0f, 0f, 0.114f, 0.114f, 0.118f, skinCol[0] * 0.94f, skinCol[1] * 0.92f, skinCol[2] * 0.90f, tex.skinTex, spec = 0.16f, subsurface = 0.78f)
        renderer.drawChildMesh(elBase, renderer.limbMesh, 0f, -0.115f, 0f, 0.112f, 0.25f, 0.118f, skinCol[0] * 0.96f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, 1.6f, spec = 0.16f, subsurface = 0.80f)

        // Bare articulated human hand: palm + thumb + 4 curled fingers (no gloves)
        val outSign = if (isLeft) -1f else 1f
        renderer.drawChildMesh(elBase, renderer.roundedBoxMesh, 0f, -0.252f, -0.005f, 0.084f, 0.082f, 0.052f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, spec = 0.18f, subsurface = 0.82f)
        renderer.drawChildMesh(elBase, renderer.taperedCylMesh, -outSign * 0.040f, -0.265f, -0.030f, 0.020f, 0.050f, 0.020f, skinCol[0] * 0.97f, skinCol[1] * 0.95f, skinCol[2] * 0.93f, tex.skinTex, rotX = -42f, rotZ = -outSign * 22f, spec = 0.18f, subsurface = 0.82f)
        for (fi in 0 until 4) {
            val fx = -0.028f + fi * 0.019f
            val fLen = if (fi == 1 || fi == 2) 0.056f else 0.046f
            renderer.drawChildMesh(elBase, renderer.taperedCylMesh, fx, -0.292f, -0.014f, 0.015f, fLen, 0.015f, skinCol[0] * 0.97f, skinCol[1] * 0.95f, skinCol[2] * 0.93f, tex.skinTex, rotX = -28f, spec = 0.18f, subsurface = 0.82f)
        }
        return elBase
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
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.04f, 0.01f, 0.040f, 0.11f, 0.055f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = 14f, spec = 0.24f)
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
        renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.072f, 0.13f, 0.048f, 0.135f, 0.062f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = 16f, spec = 0.20f)

        if (isShotgun) {
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, -0.018f, -0.20f, 0.038f, 0.42f, 0.038f, metal[0] * 0.8f, metal[1] * 0.8f, metal[2] * 0.8f, tex.metalTex, rotX = -90f, spec = 0.84f, metal = 0.85f)
            renderer.drawChildMesh(gunBase, renderer.barrelCylMesh, 0f, -0.022f, -0.26f, 0.064f, 0.18f, 0.064f, gearDark[0], gearDark[1], gearDark[2], tex.carbonTex, rotX = -90f, spec = 0.30f)
        } else {
            val magH = if (isSniper) 0.13f else if (isSmg) 0.22f else 0.185f
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.095f, -0.06f, 0.046f, magH, 0.082f, metal[0] * 0.56f, metal[1] * 0.56f, metal[2] * 0.58f, tex.metalTex, rotX = -10f, spec = 0.74f, metal = 0.80f)
            renderer.drawChildMesh(gunBase, renderer.roundedBoxMesh, 0f, -0.095f - magH * 0.48f, -0.075f, 0.050f, 0.030f, 0.088f, accent[0] * 0.85f, accent[1] * 0.85f, accent[2] * 0.85f, tex.metalTex, spec = 0.68f, metal = 0.72f)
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
