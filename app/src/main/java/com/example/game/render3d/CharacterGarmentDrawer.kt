package com.example.game.render3d

import android.opengl.Matrix

/**
 * Renders the sculpted multi-layer garment, headgear, facial hair, cargo pants,
 * rolled sleeve cuffs, and lace-up leather work boots attached strictly to the
 * canonical (-Z forward, +Y up, +X right) bone frames in [CharacterMeshDrawer].
 */
internal object CharacterGarmentDrawer {

    fun drawPelvisAndWaist(
        renderer: BattlezoneRenderer,
        characterRoot: FloatArray,
        p: CharacterMeshDrawer.OutfitPalette,
    ) {
        val tex = renderer.textures
        // Relaxed slate-grey cargo pelvis & hip volume
        renderer.drawChildMesh(characterRoot, renderer.roundedBoxMesh, 0f, 0.80f, 0.005f, 0.42f, 0.18f, 0.27f, p.pantsCol[0], p.pantsCol[1], p.pantsCol[2], tex.fabricTex, 2.2f, spec = 0.09f)
        // Waistband seam
        renderer.drawChildMesh(characterRoot, renderer.taperedCylMesh, 0f, 0.858f, 0.005f, 0.43f, 0.048f, 0.28f, p.pantsTrim[0], p.pantsTrim[1], p.pantsTrim[2], tex.fabricTex, 2.4f, spec = 0.09f)
        // Center front fly placket & button
        renderer.drawChildMesh(characterRoot, renderer.roundedBoxMesh, 0f, 0.785f, -0.132f, 0.032f, 0.12f, 0.018f, p.pantsTrim[0], p.pantsTrim[1], p.pantsTrim[2], tex.fabricTex, spec = 0.10f)
        // Angled front hip pocket flaps with darker piped trim
        for (sx in floatArrayOf(-1f, 1f)) {
            renderer.drawChildMesh(characterRoot, renderer.roundedBoxMesh, sx * 0.172f, 0.795f, -0.098f, 0.115f, 0.088f, 0.068f, p.pantsCol[0] * 0.94f, p.pantsCol[1] * 0.94f, p.pantsCol[2] * 0.94f, tex.fabricTex, 2.0f, rotY = sx * -22f, rotZ = sx * 12f, spec = 0.09f)
            renderer.drawChildMesh(characterRoot, renderer.roundedBoxMesh, sx * 0.176f, 0.828f, -0.102f, 0.118f, 0.024f, 0.072f, p.pantsTrim[0], p.pantsTrim[1], p.pantsTrim[2], tex.fabricTex, rotY = sx * -22f, rotZ = sx * 12f, spec = 0.10f)
        }
    }

    fun drawCargoLeg(
        renderer: BattlezoneRenderer,
        characterRoot: FloatArray,
        offsetX: Float,
        hipDeg: Float,
        kneeDeg: Float,
        p: CharacterMeshDrawer.OutfitPalette,
        debugMode: Boolean,
    ): FloatArray {
        val tex = renderer.textures
        val outSign = if (offsetX < 0f) -1f else 1f
        val hipLocal = FloatArray(16)
        Matrix.setIdentityM(hipLocal, 0)
        Matrix.translateM(hipLocal, 0, offsetX, 0.79f, 0f)
        Matrix.rotateM(hipLocal, 0, hipDeg, 1f, 0f, 0f)
        val hipWorld = FloatArray(16)
        Matrix.multiplyMM(hipWorld, 0, characterRoot, 0, hipLocal, 0)

        // Upper thigh relaxed cargo pants
        renderer.drawChildMesh(hipWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.215f, 0.210f, 0.222f, p.pantsCol[0], p.pantsCol[1], p.pantsCol[2], tex.fabricTex, 2.2f, spec = 0.09f)
        renderer.drawChildMesh(hipWorld, renderer.limbMesh, 0f, -0.185f, -0.004f, 0.228f, 0.39f, 0.236f, p.pantsCol[0], p.pantsCol[1], p.pantsCol[2], tex.fabricTex, 2.4f, spec = 0.09f)

        // Rectangular front-outer thigh cargo pocket + flap
        renderer.drawChildMesh(hipWorld, renderer.roundedBoxMesh, outSign * 0.056f, -0.195f, -0.092f, 0.092f, 0.135f, 0.054f, p.pantsCol[0] * 0.91f, p.pantsCol[1] * 0.91f, p.pantsCol[2] * 0.91f, tex.fabricTex, 2.0f, rotY = outSign * -22f, spec = 0.09f)
        renderer.drawChildMesh(hipWorld, renderer.roundedBoxMesh, outSign * 0.058f, -0.135f, -0.096f, 0.096f, 0.036f, 0.060f, p.pantsTrim[0], p.pantsTrim[1], p.pantsTrim[2], tex.fabricTex, 2.0f, rotY = outSign * -22f, spec = 0.10f)
        // Outer side thigh pocket seam fold
        renderer.drawChildMesh(hipWorld, renderer.roundedBoxMesh, outSign * 0.112f, -0.195f, -0.012f, 0.032f, 0.125f, 0.105f, p.pantsTrim[0] * 1.05f, p.pantsTrim[1] * 1.05f, p.pantsTrim[2] * 1.05f, tex.fabricTex, 2.0f, spec = 0.09f)

        val kneeLocal = FloatArray(16)
        Matrix.setIdentityM(kneeLocal, 0)
        Matrix.translateM(kneeLocal, 0, 0f, -0.39f, 0f)
        Matrix.rotateM(kneeLocal, 0, kneeDeg, 1f, 0f, 0f)
        val kneeWorld = FloatArray(16)
        Matrix.multiplyMM(kneeWorld, 0, hipWorld, 0, kneeLocal, 0)

        // Subtle bunched knee folds giving relaxed cargo silhouette
        renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, 0f, 0.012f, -0.016f, 0.188f, 0.165f, 0.205f, p.pantsCol[0] * 1.04f, p.pantsCol[1] * 1.04f, p.pantsCol[2] * 1.04f, tex.fabricTex, 2.2f, spec = 0.09f)
        renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, 0f, -0.065f, 0.008f, 0.192f, 0.110f, 0.195f, p.pantsCol[0] * 0.96f, p.pantsCol[1] * 0.96f, p.pantsCol[2] * 0.96f, tex.fabricTex, 2.2f, rotX = -6f, spec = 0.09f)
        // Full tapered calf pant leg down to cuff
        renderer.drawChildMesh(kneeWorld, renderer.limbMesh, 0f, -0.135f, 0.006f, 0.188f, 0.285f, 0.196f, p.pantsCol[0], p.pantsCol[1], p.pantsCol[2], tex.fabricTex, 2.4f, spec = 0.09f)
        // Lower stacked cloth bunch resting above rolled cuff
        renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, 0f, -0.220f, 0.006f, 0.196f, 0.092f, 0.202f, p.pantsCol[0] * 0.93f, p.pantsCol[1] * 0.93f, p.pantsCol[2] * 0.93f, tex.fabricTex, 2.2f, spec = 0.09f)

        // Thick off-white / light-grey rolled ankle cuff sitting right above boot collar
        renderer.drawChildMesh(kneeWorld, renderer.taperedCylMesh, 0f, -0.258f, 0.006f, 0.218f, 0.070f, 0.224f, p.pantsCuff[0], p.pantsCuff[1], p.pantsCuff[2], tex.fabricTex, 2.0f, spec = 0.10f)
        renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, 0f, -0.262f, 0.006f, 0.226f, 0.068f, 0.232f, p.pantsCuff[0] * 0.95f, p.pantsCuff[1] * 0.95f, p.pantsCuff[2] * 0.95f, tex.fabricTex, 2.0f, spec = 0.10f)
        renderer.drawChildMesh(kneeWorld, renderer.taperedCylMesh, 0f, -0.292f, 0.006f, 0.195f, 0.018f, 0.200f, p.pantsCuff[0] * 0.72f, p.pantsCuff[1] * 0.72f, p.pantsCuff[2] * 0.72f, tex.fabricTex, spec = 0.08f)

        // Warm tan leather lace-up work boot (toe facing -Z, chunky dark lug sole grounded at y ≈ 0.00)
        renderer.drawChildMesh(kneeWorld, renderer.taperedCylMesh, 0f, -0.300f, 0.004f, 0.155f, 0.044f, 0.162f, p.bootCollar[0], p.bootCollar[1], p.bootCollar[2], tex.fabricTex, 1.8f, spec = 0.16f)
        renderer.drawChildMesh(kneeWorld, renderer.bootMesh, 0f, -0.326f, -0.036f, 0.196f, 0.132f, 0.278f, p.bootLeather[0], p.bootLeather[1], p.bootLeather[2], tex.fabricTex, 1.9f, spec = 0.24f)
        // Dark tongue strip facing -Z
        renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, -0.312f, -0.082f, 0.056f, 0.095f, 0.024f, p.bootCollar[0], p.bootCollar[1], p.bootCollar[2], tex.fabricTex, rotX = -22f, spec = 0.16f)
        // Criss-cross light laces + metallic silver eyelets facing -Z
        val laceCol = floatArrayOf(0.84f, 0.78f, 0.68f)
        val eyeletCol = floatArrayOf(0.76f, 0.78f, 0.80f)
        for (li in 0 until 3) {
            val ly = -0.292f - li * 0.022f
            val lz = -0.082f - li * 0.015f
            renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, ly, lz, 0.068f, 0.009f, 0.012f, laceCol[0], laceCol[1], laceCol[2], tex.noneTex, rotX = -22f, rotZ = if (li % 2 == 0) 6f else -6f, spec = 0.12f)
            for (ex in floatArrayOf(-0.036f, 0.036f)) {
                renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, ex, ly, lz + 0.002f, 0.014f, 0.014f, 0.012f, eyeletCol[0], eyeletCol[1], eyeletCol[2], tex.metalTex, spec = 0.90f, metal = 0.9f)
            }
        }
        // Chunky dark charcoal lug rubber sole + heel + rust-amber welt accents
        renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, -0.380f, -0.048f, 0.158f, 0.038f, 0.274f, p.bootSole[0], p.bootSole[1], p.bootSole[2], tex.concreteTex, 1.8f, spec = 0.14f)
        renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, -0.388f, -0.168f, 0.146f, 0.024f, 0.060f, p.bootSole[0] * 0.85f, p.bootSole[1] * 0.85f, p.bootSole[2] * 0.85f, tex.concreteTex, spec = 0.12f)
        renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, -0.385f, 0.045f, 0.152f, 0.028f, 0.088f, p.bootSole[0] * 0.88f, p.bootSole[1] * 0.88f, p.bootSole[2] * 0.88f, tex.concreteTex, spec = 0.12f)
        // Subtle midsole welt stripe
        renderer.drawChildMesh(kneeWorld, renderer.roundedBoxMesh, 0f, -0.363f, -0.048f, 0.162f, 0.011f, 0.272f, p.bootWelt[0], p.bootWelt[1], p.bootWelt[2], tex.fabricTex, spec = 0.14f)

        if (debugMode) {
            renderer.drawChildMesh(hipWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.06f, 0.06f, 0.06f, 0.2f, 0.7f, 1.0f, tex.noneTex, unlit = true)
            renderer.drawChildMesh(kneeWorld, renderer.sphereMesh, 0f, -0.36f, 0f, 0.06f, 0.06f, 0.06f, 1.0f, 1.0f, 1.0f, tex.noneTex, unlit = true)
        }
        return kneeWorld
    }

    fun drawLayeredTorso(
        renderer: BattlezoneRenderer,
        spineWorld: FloatArray,
        isFemale: Boolean,
        p: CharacterMeshDrawer.OutfitPalette,
        skinCol: FloatArray,
    ) {
        val tex = renderer.textures
        val torsoMesh = if (isFemale) renderer.femaleTorsoMesh else renderer.maleTorsoMesh

        // Layer 1: Inner off-white V-neck t-shirt base (scaled slightly inward so outer layers never clip)
        renderer.drawChildMesh(spineWorld, torsoMesh, 0f, 0.0f, 0.0f, 0.88f, 0.99f, 0.84f, p.innerShirt[0], p.innerShirt[1], p.innerShirt[2], tex.fabricTex, 2.4f, spec = 0.08f)
        // Visible skin collarbone triangle inside V-neck opening
        renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0f, 0.455f, -0.068f, 0.140f, 0.105f, 0.088f, skinCol[0] * 0.96f, skinCol[1] * 0.93f, skinCol[2] * 0.90f, tex.skinTex, rotX = 14f, spec = 0.15f, subsurface = 0.8f)
        // Crisp V-neck ribbed border strips on front chest (-Z)
        for (sx in floatArrayOf(-1f, 1f)) {
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.044f, 0.375f, -0.156f, 0.022f, 0.145f, 0.024f, p.innerShirtTrim[0], p.innerShirtTrim[1], p.innerShirtTrim[2], tex.fabricTex, rotZ = sx * -26f, rotX = 8f, spec = 0.08f)
        }

        // Layer 2: Dark charcoal open overshirt worn underneath the vest (extends below vest hem!)
        renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.21f, 0.082f, 0.440f, 0.50f, 0.175f, p.overshirtDark[0], p.overshirtDark[1], p.overshirtDark[2], tex.fabricTex, 2.6f, spec = 0.10f)
        // Left & right charcoal open front flaps exposing the white V-neck down center chest
        for (sx in floatArrayOf(-1f, 1f)) {
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.132f, 0.205f, -0.086f, 0.188f, 0.49f, 0.178f, p.overshirtDark[0], p.overshirtDark[1], p.overshirtDark[2], tex.fabricTex, 2.6f, rotY = sx * 10f, spec = 0.10f)
            // Angled open front lapels hugging white V-neck
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.086f, 0.345f, -0.168f, 0.036f, 0.23f, 0.034f, p.overshirtDark[0] * 0.88f, p.overshirtDark[1] * 0.88f, p.overshirtDark[2] * 0.88f, tex.fabricTex, rotZ = sx * -18f, spec = 0.10f)
            // Slightly flared bottom overshirt tail hanging beneath the orange vest
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.108f, 0.005f, -0.080f, 0.208f, 0.145f, 0.172f, p.overshirtDark[0] * 0.94f, p.overshirtDark[1] * 0.94f, p.overshirtDark[2] * 0.94f, tex.fabricTex, 2.4f, rotZ = sx * -5f, spec = 0.10f)
        }
        // Lower overshirt closed front buttons below V opening
        renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.068f, -0.152f, 0.125f, 0.165f, 0.044f, p.overshirtDark[0] * 0.92f, p.overshirtDark[1] * 0.92f, p.overshirtDark[2] * 0.92f, tex.fabricTex, 2.2f, spec = 0.10f)
        for (by in floatArrayOf(0.08f, 0.025f)) {
            renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0f, by, -0.176f, 0.014f, 0.014f, 0.010f, 0.13f, 0.13f, 0.15f, tex.noneTex, spec = 0.45f)
        }

        // Layer 3: Outer burnt rust-orange sleeveless hooded vest (open front!)
        val vMain = p.vestMain
        val vTrim = p.vestTrim
        val btnCol = floatArrayOf(0.14f, 0.14f, 0.15f)
        // Sculpted vest back panel
        renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.268f, 0.102f, 0.476f, 0.415f, 0.184f, vMain[0], vMain[1], vMain[2], tex.fabricTex, 2.4f, spec = 0.13f)
        renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0f, 0.072f, 0.045f, 0.472f, 0.045f, 0.278f, vTrim[0], vTrim[1], vTrim[2], tex.fabricTex, 2.2f, spec = 0.11f)

        // Left & right open front vest panels, shoulder seams, placket, angled pockets & snap buttons
        for (sx in floatArrayOf(-1f, 1f)) {
            // Main puffy vest front half
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.174f, 0.265f, -0.056f, 0.190f, 0.410f, 0.256f, vMain[0], vMain[1], vMain[2], tex.fabricTex, 2.4f, rotY = sx * 9f, spec = 0.14f)
            // Soft outer shoulder yoke seam curving over shoulder
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.205f, 0.448f, -0.004f, 0.156f, 0.072f, 0.268f, vMain[0] * 1.04f, vMain[1] * 1.04f, vMain[2] * 1.04f, tex.fabricTex, 2.0f, rotZ = sx * -10f, spec = 0.14f)
            // Horizontal upper chest seam stitch line
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.180f, 0.362f, -0.180f, 0.155f, 0.015f, 0.022f, vTrim[0], vTrim[1], vTrim[2], tex.fabricTex, rotY = sx * 9f, spec = 0.10f)
            // Front vertical placket strip framing the open charcoal overshirt
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.098f, 0.258f, -0.182f, 0.036f, 0.402f, 0.032f, vTrim[0] * 1.08f, vTrim[1] * 1.08f, vTrim[2] * 1.08f, tex.fabricTex, rotZ = sx * -4f, spec = 0.12f)
            // Bottom vest hem band on front halves
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.174f, 0.068f, -0.058f, 0.196f, 0.034f, 0.260f, vTrim[0], vTrim[1], vTrim[2], tex.fabricTex, rotY = sx * 9f, spec = 0.12f)
            // Angled front welt pocket + outer trim border
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.184f, 0.178f, -0.184f, 0.088f, 0.142f, 0.024f, vTrim[0], vTrim[1], vTrim[2], tex.fabricTex, 2.0f, rotY = sx * 12f, rotZ = sx * 11f, spec = 0.12f)
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.186f, 0.178f, -0.191f, 0.068f, 0.122f, 0.020f, vMain[0] * 0.96f, vMain[1] * 0.96f, vMain[2] * 0.96f, tex.fabricTex, 2.0f, rotY = sx * 12f, rotZ = sx * 11f, spec = 0.14f)
            // Side seam detail connecting back & front smoothly
            renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.252f, 0.215f, 0.015f, 0.044f, 0.300f, 0.155f, vTrim[0] * 0.95f, vTrim[1] * 0.95f, vTrim[2] * 0.95f, tex.fabricTex, spec = 0.11f)
        }

        // 3 dark snap buttons down the character's left (-X) front vest placket (viewer's right from front!)
        for (by in floatArrayOf(0.355f, 0.255f, 0.152f)) {
            renderer.drawChildMesh(spineWorld, renderer.sphereMesh, -0.106f, by, -0.198f, 0.020f, 0.020f, 0.014f, btnCol[0], btnCol[1], btnCol[2], tex.metalTex, spec = 0.55f, metal = 0.5f)
        }

        // Plush draped orange hood collar curving smoothly around neck & shoulders
        drawHoodCollar(renderer, spineWorld, vMain, vTrim)
    }

    private fun drawHoodCollar(
        renderer: BattlezoneRenderer,
        spineWorld: FloatArray,
        vMain: FloatArray,
        vTrim: FloatArray,
    ) {
        val tex = renderer.textures
        // Center bunched hood drape resting across upper back (+Z)
        renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0f, 0.495f, 0.118f, 0.255f, 0.132f, 0.165f, vMain[0], vMain[1], vMain[2], tex.fabricTex, 2.0f, rotX = -16f, spec = 0.14f)
        renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0f, 0.465f, 0.155f, 0.225f, 0.120f, 0.115f, vTrim[0] * 1.12f, vTrim[1] * 1.12f, vTrim[2] * 1.12f, tex.fabricTex, 2.0f, spec = 0.12f)
        // Curved outer hood ridges wrapping around neck sides down to front lapels
        for (sx in floatArrayOf(-1f, 1f)) {
            renderer.drawChildMesh(spineWorld, renderer.sphereMesh, sx * 0.155f, 0.502f, 0.065f, 0.148f, 0.128f, 0.195f, vMain[0] * 1.06f, vMain[1] * 1.06f, vMain[2] * 1.06f, tex.fabricTex, 2.0f, rotY = sx * -26f, spec = 0.15f)
            renderer.drawChildMesh(spineWorld, renderer.sphereMesh, sx * 0.148f, 0.472f, -0.052f, 0.126f, 0.118f, 0.178f, vMain[0], vMain[1], vMain[2], tex.fabricTex, 2.0f, rotX = -14f, rotY = sx * 18f, spec = 0.14f)
            renderer.drawChildMesh(spineWorld, renderer.limbMesh, sx * 0.116f, 0.372f, -0.142f, 0.072f, 0.225f, 0.064f, vMain[0] * 0.96f, vMain[1] * 0.96f, vMain[2] * 0.96f, tex.fabricTex, 2.0f, rotZ = sx * -14f, rotX = 12f, spec = 0.14f)
            // Inner hood fold shadow rim framing neck
            renderer.drawChildMesh(spineWorld, renderer.sphereMesh, sx * 0.110f, 0.505f, 0.015f, 0.078f, 0.095f, 0.145f, vTrim[0], vTrim[1], vTrim[2], tex.fabricTex, spec = 0.10f)
        }
    }

    fun drawHeadgearAndHair(
        renderer: BattlezoneRenderer,
        headWorld: FloatArray,
        hairStyle: Int,
        isFemale: Boolean,
        hairRgb: FloatArray,
        p: CharacterMeshDrawer.OutfitPalette,
    ) {
        val tex = renderer.textures
        if (hairStyle == 4 || p.isRangerHero) {
            // 1. Trimmed dark brown beard, mustache, chinstrap & goatee (male hero look)
            if (!isFemale) {
                val bCol = floatArrayOf(hairRgb[0] * 0.92f, hairRgb[1] * 0.86f, hairRgb[2] * 0.82f)
                // Jawline / chinstrap hugging sculpted jaw curve from ears to chin
                for (sx in floatArrayOf(-1f, 1f)) {
                    renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, sx * 0.106f, 0.148f, -0.025f, 0.024f, 0.125f, 0.056f, bCol[0], bCol[1], bCol[2], tex.fabricTex, 2.2f, rotX = -16f, rotZ = sx * -8f, spec = 0.12f)
                    renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, sx * 0.088f, 0.082f, -0.072f, 0.032f, 0.044f, 0.095f, bCol[0], bCol[1], bCol[2], tex.fabricTex, 2.2f, rotY = sx * -32f, rotX = -20f, spec = 0.12f)
                    // Upper-lip mustache halves sloping gently around mouth
                    renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, sx * 0.028f, 0.126f, -0.135f, 0.050f, 0.014f, 0.022f, bCol[0], bCol[1], bCol[2], tex.fabricTex, rotZ = sx * -12f, spec = 0.12f)
                    // Mouth-corner goatee connectors
                    renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, sx * 0.048f, 0.092f, -0.124f, 0.016f, 0.062f, 0.022f, bCol[0], bCol[1], bCol[2], tex.fabricTex, rotZ = sx * -8f, spec = 0.12f)
                }
                // Chin beard & soul patch beneath lower lip
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.048f, -0.096f, 0.096f, 0.072f, 0.094f, bCol[0], bCol[1], bCol[2], tex.fabricTex, 2.0f, spec = 0.12f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.090f, -0.132f, 0.024f, 0.028f, 0.020f, bCol[0], bCol[1], bCol[2], tex.fabricTex, spec = 0.12f)
            }

            // 2. Dark hair fringe peeking cleanly under front brim + nape/back tufts
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0.012f, 0.258f, -0.118f, 0.215f, 0.066f, 0.095f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, rotZ = -10f, spec = 0.20f)
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, -0.062f, 0.244f, -0.105f, 0.120f, 0.056f, 0.090f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, rotZ = 14f, spec = 0.20f)
            // Hair peeking beneath rear cap edge at nape (+Z)
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.165f, 0.145f, 0.155f, 0.088f, 0.052f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, rotX = 16f, spec = 0.18f)
            for (sx in floatArrayOf(-1f, 1f)) {
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, sx * 0.114f, 0.228f, 0.032f, 0.044f, 0.098f, 0.120f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.18f)
            }

            // 3. Medium slate-grey baseball cap (positioned cleanly above eyebrows/eyes!)
            renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.258f, 0.014f, 0.336f, 0.258f, 0.340f, p.capGrey[0], p.capGrey[1], p.capGrey[2], tex.fabricTex, 2.4f, spec = 0.14f)
            renderer.drawChildMesh(headWorld, renderer.taperedCylMesh, 0f, 0.270f, 0.014f, 0.304f, 0.036f, 0.326f, p.capGrey[0] * 0.84f, p.capGrey[1] * 0.84f, p.capGrey[2] * 0.84f, tex.fabricTex, 2.4f, spec = 0.12f)
            // Top cap button
            renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.398f, 0.015f, 0.034f, 0.018f, 0.034f, p.capGrey[0] * 0.78f, p.capGrey[1] * 0.78f, p.capGrey[2] * 0.78f, tex.fabricTex, spec = 0.12f)
            // Dark slate-navy rectangular front patch (tilted back with crown forehead via +rotX)
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.322f, -0.138f, 0.114f, 0.068f, 0.022f, p.capGrey[0] * 1.08f, p.capGrey[1] * 1.08f, p.capGrey[2] * 1.08f, tex.fabricTex, rotX = 24f, spec = 0.12f)
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.322f, -0.144f, 0.096f, 0.052f, 0.020f, p.capPatch[0], p.capPatch[1], p.capPatch[2], tex.fabricTex, rotX = 24f, spec = 0.16f)
            // Curved forward-pointing grey visor/brim (-Z, angled downward with negative rotX!)
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.268f, -0.200f, 0.178f, 0.019f, 0.168f, p.capGrey[0], p.capGrey[1], p.capGrey[2], tex.fabricTex, 2.2f, rotX = -10f, spec = 0.14f)
            for (sx in floatArrayOf(-1f, 1f)) {
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, sx * 0.095f, 0.258f, -0.190f, 0.088f, 0.018f, 0.152f, p.capGrey[0] * 0.94f, p.capGrey[1] * 0.94f, p.capGrey[2] * 0.94f, tex.fabricTex, 2.0f, rotX = -11f, rotZ = sx * -16f, rotY = sx * -10f, spec = 0.12f)
            }
            // Dark shadow underside of visor
            renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.260f, -0.196f, 0.168f, 0.008f, 0.156f, p.capGrey[0] * 0.42f, p.capGrey[1] * 0.42f, p.capGrey[2] * 0.42f, tex.fabricTex, rotX = -10f, spec = 0.06f)
            return
        }

        when (hairStyle) {
            1 -> {
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.19f, 0.018f, 0.305f, 0.32f, 0.31f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.26f)
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.345f, -0.045f, 0.19f, 0.12f, 0.24f, hairRgb[0] * 1.08f, hairRgb[1] * 1.08f, hairRgb[2] * 1.08f, tex.fabricTex, 2.0f, rotX = -14f, spec = 0.28f)
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, -0.08f, 0.32f, -0.03f, 0.12f, 0.10f, 0.20f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.24f)
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0.08f, 0.32f, -0.03f, 0.12f, 0.10f, 0.20f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.24f)
            }
            3 -> {
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.185f, 0.015f, 0.305f, 0.31f, 0.305f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.24f)
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.27f, 0.18f, 0.13f, 0.13f, 0.13f, hairRgb[0] * 0.92f, hairRgb[1] * 0.92f, hairRgb[2] * 0.92f, tex.fabricTex, 2.2f, spec = 0.22f)
                if (isFemale) {
                    renderer.drawChildMesh(headWorld, renderer.limbMesh, 0f, 0.14f, 0.22f, 0.11f, 0.26f, 0.10f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, rotX = -18f, spec = 0.24f)
                }
            }
            else -> {
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.185f, 0.016f, 0.304f, 0.315f, 0.308f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.4f, spec = 0.24f)
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0f, 0.305f, -0.085f, 0.24f, 0.095f, 0.13f, hairRgb[0] * 1.06f, hairRgb[1] * 1.06f, hairRgb[2] * 1.06f, tex.fabricTex, 2.0f, spec = 0.24f)
                if (isFemale) {
                    renderer.drawChildMesh(headWorld, renderer.limbMesh, -0.11f, 0.17f, 0.08f, 0.09f, 0.26f, 0.11f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.22f)
                    renderer.drawChildMesh(headWorld, renderer.limbMesh, 0.11f, 0.17f, 0.08f, 0.09f, 0.26f, 0.11f, hairRgb[0], hairRgb[1], hairRgb[2], tex.fabricTex, 2.0f, spec = 0.22f)
                }
            }
        }
    }

    fun drawRolledSleeveArm(
        renderer: BattlezoneRenderer,
        spineLocal: FloatArray,
        spineWorld: FloatArray,
        offsetX: Float,
        shoulderDeg: Float,
        shoulderYawDeg: Float,
        shoulderRollZ: Float,
        elbowDeg: Float,
        p: CharacterMeshDrawer.OutfitPalette,
        skinCol: FloatArray,
        isLeft: Boolean,
        debugMode: Boolean,
    ): CharacterMeshDrawer.ArmChainResult {
        val tex = renderer.textures
        val shLocal = FloatArray(16)
        Matrix.setIdentityM(shLocal, 0)
        Matrix.translateM(shLocal, 0, offsetX, 0.41f, 0f)
        if (shoulderYawDeg != 0f) Matrix.rotateM(shLocal, 0, shoulderYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(shLocal, 0, shoulderDeg, 1f, 0f, 0f)
        if (shoulderRollZ != 0f) Matrix.rotateM(shLocal, 0, shoulderRollZ, 0f, 0f, 1f)

        val shToRoot = FloatArray(16)
        Matrix.multiplyMM(shToRoot, 0, spineLocal, 0, shLocal, 0)
        val shWorld = FloatArray(16)
        Matrix.multiplyMM(shWorld, 0, spineWorld, 0, shLocal, 0)

        // Medium-grey overshirt sleeve over full shoulder & upper arm with soft bunched fabric folds
        renderer.drawChildMesh(shWorld, renderer.sphereMesh, 0f, 0.005f, 0f, 0.186f, 0.182f, 0.186f, p.sleeveGrey[0], p.sleeveGrey[1], p.sleeveGrey[2], tex.fabricTex, 2.2f, spec = 0.11f)
        renderer.drawChildMesh(shWorld, renderer.limbMesh, 0f, -0.135f, 0f, 0.182f, 0.295f, 0.186f, p.sleeveGrey[0], p.sleeveGrey[1], p.sleeveGrey[2], tex.fabricTex, 2.4f, spec = 0.11f)
        renderer.drawChildMesh(shWorld, renderer.sphereMesh, 0f, -0.175f, 0f, 0.194f, 0.088f, 0.198f, p.sleeveGrey[0] * 0.94f, p.sleeveGrey[1] * 0.94f, p.sleeveGrey[2] * 0.94f, tex.fabricTex, 2.2f, spec = 0.10f)

        val elLocal = FloatArray(16)
        Matrix.setIdentityM(elLocal, 0)
        Matrix.translateM(elLocal, 0, 0f, -0.28f, 0f)
        Matrix.rotateM(elLocal, 0, elbowDeg, 1f, 0f, 0f)

        val elToRoot = FloatArray(16)
        Matrix.multiplyMM(elToRoot, 0, shToRoot, 0, elLocal, 0)
        val elWorld = FloatArray(16)
        Matrix.multiplyMM(elWorld, 0, shWorld, 0, elLocal, 0)

        // Rolled sleeve elbow bunch + ribbed dark-grey rolled cuff ending mid-forearm!
        renderer.drawChildMesh(elWorld, renderer.sphereMesh, 0f, 0.005f, 0.006f, 0.168f, 0.145f, 0.174f, p.sleeveGrey[0] * 0.96f, p.sleeveGrey[1] * 0.96f, p.sleeveGrey[2] * 0.96f, tex.fabricTex, 2.2f, spec = 0.11f)
        renderer.drawChildMesh(elWorld, renderer.limbMesh, 0f, -0.052f, 0f, 0.162f, 0.120f, 0.166f, p.sleeveGrey[0] * 0.92f, p.sleeveGrey[1] * 0.92f, p.sleeveGrey[2] * 0.92f, tex.fabricTex, 2.2f, spec = 0.10f)
        renderer.drawChildMesh(elWorld, renderer.taperedCylMesh, 0f, -0.102f, 0f, 0.164f, 0.044f, 0.168f, p.sleeveCuff[0], p.sleeveCuff[1], p.sleeveCuff[2], tex.fabricTex, 2.4f, spec = 0.10f)

        // Bare lower forearm emerging cleanly from rolled sleeve cuff
        renderer.drawChildMesh(elWorld, renderer.limbMesh, 0f, -0.172f, 0f, 0.112f, 0.175f, 0.116f, skinCol[0] * 0.96f, skinCol[1] * 0.94f, skinCol[2] * 0.92f, tex.skinTex, 1.6f, spec = 0.16f, subsurface = 0.80f)

        // Bare articulated human hand: palm + thumb + 4 curled fingers (POSITIVE rotX curls forward toward -Z!)
        val outSign = if (isLeft) -1f else 1f
        renderer.drawChildMesh(elWorld, renderer.roundedBoxMesh, 0f, -0.252f, -0.005f, 0.084f, 0.082f, 0.052f, skinCol[0], skinCol[1], skinCol[2], tex.skinTex, spec = 0.18f, subsurface = 0.82f)
        renderer.drawChildMesh(elWorld, renderer.taperedCylMesh, -outSign * 0.040f, -0.265f, -0.026f, 0.020f, 0.050f, 0.020f, skinCol[0] * 0.97f, skinCol[1] * 0.95f, skinCol[2] * 0.93f, tex.skinTex, rotX = 36f, rotZ = -outSign * 20f, spec = 0.18f, subsurface = 0.82f)
        for (fi in 0 until 4) {
            val fx = -0.028f + fi * 0.019f
            val fLen = if (fi == 1 || fi == 2) 0.056f else 0.046f
            renderer.drawChildMesh(elWorld, renderer.taperedCylMesh, fx, -0.292f, -0.012f, 0.015f, fLen, 0.015f, skinCol[0] * 0.97f, skinCol[1] * 0.95f, skinCol[2] * 0.93f, tex.skinTex, rotX = 28f, spec = 0.18f, subsurface = 0.82f)
        }

        if (debugMode) {
            renderer.drawChildMesh(shWorld, renderer.sphereMesh, 0f, 0f, 0f, 0.06f, 0.06f, 0.06f, 0.2f, 0.8f, 1.0f, tex.noneTex, unlit = true)
            renderer.drawChildMesh(elWorld, renderer.sphereMesh, 0f, -0.252f, 0f, 0.06f, 0.06f, 0.06f, 1.0f, 1.0f, 1.0f, tex.noneTex, unlit = true)
        }
        return CharacterMeshDrawer.ArmChainResult(elbowToRoot = elToRoot, elbowWorld = elWorld)
    }

    /**
     * Adds distinctive 3D headgear, shoulder armor, capes, scarves, and backpack
     * silhouettes per operator archetype so every character reads uniquely on the showcase turntable.
     */
    fun drawArchetypeSilhouette(
        renderer: BattlezoneRenderer,
        spineWorld: FloatArray,
        headWorld: FloatArray,
        archetype: String,
        p: CharacterMeshDrawer.OutfitPalette,
    ) {
        val tex = renderer.textures
        val acc = p.vestMain
        val dark = p.overshirtDark
        val trim = p.vestTrim
        when (archetype) {
            "RANGER_CAP" -> Unit // Kabir's exact reference-image silhouette is already drawn by base layers
            "HEAVY_ARMOR", "BREACHER_SHIELD" -> {
                // Broad heavy ballistic pauldrons + tall armor collar + armored visor helmet
                for (sx in floatArrayOf(-1f, 1f)) {
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.305f, 0.435f, 0f, 0.145f, 0.115f, 0.245f, acc[0], acc[1], acc[2], tex.metalTex, rotZ = sx * -18f, spec = 0.65f, metal = 0.6f)
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.320f, 0.385f, 0f, 0.130f, 0.075f, 0.215f, dark[0], dark[1], dark[2], tex.carbonTex, rotZ = sx * -12f, spec = 0.35f)
                }
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.28f, 0.215f, 0.32f, 0.38f, 0.14f, dark[0], dark[1], dark[2], tex.metalTex, spec = 0.55f, metal = 0.5f)
                if (archetype == "BREACHER_SHIELD") {
                    // Compact tactical riot shield strapped diagonally on back (+Z)
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.24f, 0.305f, 0.46f, 0.72f, 0.055f, dark[0] * 0.9f, dark[1] * 0.9f, dark[2] * 0.9f, tex.metalTex, spec = 0.75f, metal = 0.7f)
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.44f, 0.335f, 0.30f, 0.11f, 0.025f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
                }
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.23f, 0.01f, 0.355f, 0.285f, 0.355f, dark[0], dark[1], dark[2], tex.metalTex, spec = 0.55f, metal = 0.5f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.218f, -0.155f, 0.195f, 0.052f, 0.042f, acc[0], acc[1], acc[2], tex.noneTex, spec = 0.9f, unlit = true)
            }
            "SNIPER_CLOAK" -> {
                // Flowing sniper half-cape drifting behind back (+Z) + draped collar scarf
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.10f, 0.215f, 0.44f, 0.72f, 0.045f, acc[0] * 0.85f, acc[1] * 0.85f, acc[2] * 0.85f, tex.fabricTex, rotX = -10f, spec = 0.08f)
                renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0f, 0.50f, 0.02f, 0.295f, 0.105f, 0.265f, trim[0], trim[1], trim[2], tex.fabricTex, spec = 0.10f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.245f, -0.138f, 0.175f, 0.036f, 0.035f, acc[0], acc[1], acc[2], tex.metalTex, spec = 0.85f)
            }
            "SHADOW_NINJA" -> {
                // Pointed stealth cloak tail + half face mask + flowing accent ribbon
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.08f, 0.20f, 0.36f, 0.68f, 0.04f, dark[0] * 0.85f, dark[1] * 0.85f, dark[2] * 0.85f, tex.fabricTex, rotX = -12f, spec = 0.10f)
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0.14f, 0.24f, 0.245f, 0.085f, 0.56f, 0.030f, acc[0], acc[1], acc[2], tex.fabricTex, rotX = -20f, rotZ = 14f, spec = 0.18f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.118f, -0.136f, 0.168f, 0.105f, 0.072f, dark[0], dark[1], dark[2], tex.fabricTex, spec = 0.14f)
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.225f, 0.025f, 0.358f, 0.31f, 0.358f, dark[0] * 0.9f, dark[1] * 0.9f, dark[2] * 0.9f, tex.fabricTex, spec = 0.10f)
            }
            "MEDIC_PACK" -> {
                // White/teal trauma backpack with crisp glowing cross emblem
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.27f, 0.225f, 0.34f, 0.38f, 0.17f, 0.88f, 0.90f, 0.92f, tex.fabricTex, spec = 0.22f)
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.27f, 0.316f, 0.14f, 0.042f, 0.018f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.27f, 0.316f, 0.042f, 0.14f, 0.018f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.222f, -0.142f, 0.168f, 0.036f, 0.032f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
            }
            "DESERT_NOMAD" -> {
                // Thick wrapped desert shemagh scarf + brass aviator goggles
                renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0f, 0.50f, 0.0f, 0.32f, 0.125f, 0.285f, 0.72f, 0.58f, 0.38f, tex.fabricTex, spec = 0.08f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.275f, -0.135f, 0.195f, 0.056f, 0.055f, 0.30f, 0.22f, 0.14f, tex.metalTex, spec = 0.7f)
                for (ex in floatArrayOf(-0.052f, 0.052f)) {
                    renderer.drawChildMesh(headWorld, renderer.sphereMesh, ex, 0.276f, -0.160f, 0.058f, 0.048f, 0.025f, acc[0], acc[1], acc[2], tex.noneTex, spec = 0.95f)
                }
            }
            "PILOT_FLIGHT" -> {
                // Pressurized flight helmet + glowing amber wrap visor + dual oxygen pack
                renderer.drawChildMesh(headWorld, renderer.helmetMesh, 0f, 0.205f, 0.01f, 0.358f, 0.315f, 0.358f, 0.22f, 0.24f, 0.28f, tex.metalTex, spec = 0.78f, metal = 0.7f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.215f, -0.145f, 0.225f, 0.082f, 0.068f, acc[0], acc[1], acc[2], tex.noneTex, spec = 1.0f, unlit = true)
                for (sx in floatArrayOf(-0.08f, 0.08f)) {
                    renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, sx, 0.28f, 0.22f, 0.105f, 0.36f, 0.105f, acc[0] * 0.9f, acc[1] * 0.9f, acc[2] * 0.9f, tex.metalTex, spec = 0.8f, metal = 0.8f)
                }
            }
            "TECH_VISOR" -> {
                // Telemetry drone backpack + tall glowing antenna + violet holo visor
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.28f, 0.22f, 0.32f, 0.34f, 0.15f, dark[0], dark[1], dark[2], tex.carbonTex, spec = 0.55f)
                renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0.13f, 0.58f, 0.22f, 0.022f, 0.44f, 0.022f, 0.72f, 0.74f, 0.80f, tex.metalTex, spec = 0.9f, metal = 0.9f)
                renderer.drawChildMesh(spineWorld, renderer.sphereMesh, 0.13f, 0.81f, 0.22f, 0.048f, 0.048f, 0.048f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.218f, -0.148f, 0.215f, 0.056f, 0.044f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
            }
            "CYBER_SAMURAI" -> {
                // Layered crimson shoulder sode armor plates + menacing half-mask + flowing crimson tail
                for (sx in floatArrayOf(-1f, 1f)) {
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.325f, 0.445f, 0f, 0.175f, 0.075f, 0.265f, acc[0], acc[1], acc[2], tex.metalTex, rotZ = sx * -26f, spec = 0.72f, metal = 0.65f)
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx * 0.345f, 0.365f, 0f, 0.155f, 0.068f, 0.235f, dark[0], dark[1], dark[2], tex.metalTex, rotZ = sx * -20f, spec = 0.65f, metal = 0.65f)
                }
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, -0.10f, 0.12f, 0.23f, 0.11f, 0.64f, 0.032f, acc[0], acc[1], acc[2], tex.fabricTex, rotX = -16f, rotZ = -10f, spec = 0.14f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.105f, -0.136f, 0.172f, 0.095f, 0.078f, acc[0], acc[1], acc[2], tex.metalTex, spec = 0.75f, metal = 0.6f)
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.36f, -0.145f, 0.19f, 0.055f, 0.025f, acc[0], acc[1], acc[2], tex.metalTex, rotZ = 0f, spec = 0.9f, metal = 0.8f)
            }
            "SNOW_PARKA" -> {
                // Thick white faux-fur parka hood trim around neck + compact alpine pack
                renderer.drawChildMesh(spineWorld, renderer.taperedCylMesh, 0f, 0.50f, 0.02f, 0.365f, 0.135f, 0.335f, 0.92f, 0.94f, 0.96f, tex.fabricTex, spec = 0.06f)
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.26f, 0.22f, 0.32f, 0.36f, 0.16f, 0.84f, 0.87f, 0.90f, tex.fabricTex, spec = 0.12f)
            }
            "SCOUT_BERET" -> {
                // Angled military beret on top of head + slim recon harness
                renderer.drawChildMesh(headWorld, renderer.sphereMesh, 0.03f, 0.348f, 0.01f, 0.305f, 0.095f, 0.295f, acc[0], acc[1], acc[2], tex.fabricTex, rotZ = -14f, spec = 0.12f)
                renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, 0f, 0.26f, 0.195f, 0.24f, 0.28f, 0.10f, dark[0], dark[1], dark[2], tex.fabricTex, spec = 0.16f)
            }
            "STRIKER_VEST" -> {
                // Twin high-contrast energy harness straps on back + glowing visor strip
                for (sx in floatArrayOf(-0.11f, 0.11f)) {
                    renderer.drawChildMesh(spineWorld, renderer.roundedBoxMesh, sx, 0.28f, 0.205f, 0.065f, 0.36f, 0.065f, acc[0], acc[1], acc[2], tex.metalTex, spec = 0.65f, metal = 0.5f)
                }
                renderer.drawChildMesh(headWorld, renderer.roundedBoxMesh, 0f, 0.218f, -0.145f, 0.185f, 0.032f, 0.032f, acc[0], acc[1], acc[2], tex.noneTex, unlit = true)
            }
        }
    }
}
