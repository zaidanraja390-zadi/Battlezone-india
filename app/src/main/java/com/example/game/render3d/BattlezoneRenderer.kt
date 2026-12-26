package com.example.game.render3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.BattleMapId
import com.example.game.model.CharacterCustomization
import com.example.game.model.EquipmentType
import com.example.game.model.GraphicsQuality
import com.example.game.model.TimeOfDay
import com.example.game.systems.AnimationManager
import com.example.game.systems.GameEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class BattlezoneRenderer(
    private val engine: GameEngine,
    private val lobbyMode: Boolean = false,
) : GLSurfaceView.Renderer {

    @Volatile var lobbyYawDeg: Float = 162f // 3/4 hero angle facing lobby camera at +Z (character forward is -Z)
    @Volatile private var lobbyDragVel: Float = 0f
    @Volatile var lobbyVictoryPose: Boolean = false
    @Volatile var lobbyPoseIndex: Int = 0
    @Volatile var lobbyMapId: BattleMapId = BattleMapId.DECCAN_ISLAND
    @Volatile var lobbyTimeOfDay: TimeOfDay = TimeOfDay.DAY
    @Volatile var lobbyPreviewCustomization: CharacterCustomization? = null

    private var appContext: Context? = null
    internal var externalHeadMesh: MeshBuffer? = null
    internal var externalWeaponMesh: MeshBuffer? = null

    fun attachContext(ctx: Context) {
        appContext = ctx.applicationContext
    }

    fun onLobbyDrag(deltaX: Float) {
        val d = deltaX * 0.55f
        lobbyYawDeg = (lobbyYawDeg + d) % 360f
        lobbyDragVel = d * 18f
    }

    // GL Programs
    private var solidProgram = 0
    private var terrainProgram = 0
    private var skyProgram = 0

    // Solid PBR Uniforms / Attribs
    private var sMvp = 0; private var sModel = 0
    private var sColor = 0; private var sAlpha = 0
    private var sLightDir = 0; private var sLightCol = 0
    private var sSkyAmbient = 0; private var sGroundAmbient = 0
    private var sCamPos = 0; private var sSpecStrength = 0
    private var sMetalness = 0; private var sSubsurface = 0
    private var sRimColor = 0; private var sRimPower = 0
    private var sFogCol = 0; private var sFogEnd = 0
    private var sUnlit = 0; private var sTex = 0; private var sUvScale = 0
    private var sPos = 0; private var sNorm = 0; private var sUv = 0

    // Terrain Uniforms / Attribs
    private var tMvp = 0; private var tLightDir = 0; private var tLightCol = 0
    private var tSkyAmbient = 0; private var tGroundAmbient = 0
    private var tFogCol = 0; private var tFogEnd = 0
    private var tTex = 0; private var tDetailTex = 0
    private var tPos = 0; private var tNorm = 0; private var tCol = 0; private var tUv = 0

    // Sky Uniforms / Attribs
    private var skyMvp = 0; private var skyTop = 0; private var skyMid = 0
    private var skyHorizon = 0; private var skySunDir = 0; private var skySunCol = 0
    private var skyTime = 0; private var skyNight = 0; private var skyPos = 0

    // Procedural Material Textures
    internal val textures = ProceduralTextureLibrary()
    private var texturesHighRes = false

    // Organic Sculpted Meshes
    internal lateinit var cubeMesh: MeshBuffer
    internal lateinit var roundedBoxMesh: MeshBuffer
    internal lateinit var sphereMesh: MeshBuffer
    internal lateinit var limbMesh: MeshBuffer
    internal lateinit var headMesh: MeshBuffer
    internal lateinit var maleTorsoMesh: MeshBuffer
    internal lateinit var femaleTorsoMesh: MeshBuffer
    internal lateinit var helmetMesh: MeshBuffer
    internal lateinit var plateCarrierMesh: MeshBuffer
    internal lateinit var bootMesh: MeshBuffer
    internal lateinit var taperedCylMesh: MeshBuffer
    internal lateinit var barrelCylMesh: MeshBuffer
    internal lateinit var boulderMesh: MeshBuffer
    internal lateinit var canopyMesh: MeshBuffer
    internal lateinit var pineBoughMesh: MeshBuffer
    internal lateinit var frondMesh: MeshBuffer
    internal lateinit var trunkMesh: MeshBuffer
    internal lateinit var archRoofMesh: MeshBuffer
    internal lateinit var mountainMesh: MeshBuffer
    internal lateinit var grassTuftMesh: MeshBuffer
    internal lateinit var pyramidMesh: MeshBuffer
    internal lateinit var cylMesh: MeshBuffer
    internal lateinit var discMesh: MeshBuffer
    internal lateinit var ringMesh: MeshBuffer
    internal lateinit var beamMesh: MeshBuffer
    private lateinit var skyMesh: MeshBuffer

    private var terrainMesh: ColoredMeshBuffer? = null
    private var builtTerrainMap: BattleMapId? = null
    private var builtTerrainRes = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var aspectRatio = 16f / 9f
    private var lobbyAnimPhase = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        solidProgram = createProgram(SOLID_VERT, SOLID_FRAG)
        sMvp = GLES20.glGetUniformLocation(solidProgram, "uMvp")
        sModel = GLES20.glGetUniformLocation(solidProgram, "uModel")
        sColor = GLES20.glGetUniformLocation(solidProgram, "uColor")
        sAlpha = GLES20.glGetUniformLocation(solidProgram, "uAlpha")
        sLightDir = GLES20.glGetUniformLocation(solidProgram, "uLightDir")
        sLightCol = GLES20.glGetUniformLocation(solidProgram, "uLightColor")
        sSkyAmbient = GLES20.glGetUniformLocation(solidProgram, "uSkyAmbient")
        sGroundAmbient = GLES20.glGetUniformLocation(solidProgram, "uGroundAmbient")
        sCamPos = GLES20.glGetUniformLocation(solidProgram, "uCamPos")
        sSpecStrength = GLES20.glGetUniformLocation(solidProgram, "uSpecStrength")
        sMetalness = GLES20.glGetUniformLocation(solidProgram, "uMetalness")
        sSubsurface = GLES20.glGetUniformLocation(solidProgram, "uSubsurface")
        sRimColor = GLES20.glGetUniformLocation(solidProgram, "uRimColor")
        sRimPower = GLES20.glGetUniformLocation(solidProgram, "uRimPower")
        sFogCol = GLES20.glGetUniformLocation(solidProgram, "uFogColor")
        sFogEnd = GLES20.glGetUniformLocation(solidProgram, "uFogEnd")
        sUnlit = GLES20.glGetUniformLocation(solidProgram, "uUnlit")
        sTex = GLES20.glGetUniformLocation(solidProgram, "uTex")
        sUvScale = GLES20.glGetUniformLocation(solidProgram, "uUvScale")
        sPos = GLES20.glGetAttribLocation(solidProgram, "aPos")
        sNorm = GLES20.glGetAttribLocation(solidProgram, "aNormal")
        sUv = GLES20.glGetAttribLocation(solidProgram, "aUv")

        terrainProgram = createProgram(TERRAIN_VERT, TERRAIN_FRAG)
        tMvp = GLES20.glGetUniformLocation(terrainProgram, "uMvp")
        tLightDir = GLES20.glGetUniformLocation(terrainProgram, "uLightDir")
        tLightCol = GLES20.glGetUniformLocation(terrainProgram, "uLightColor")
        tSkyAmbient = GLES20.glGetUniformLocation(terrainProgram, "uSkyAmbient")
        tGroundAmbient = GLES20.glGetUniformLocation(terrainProgram, "uGroundAmbient")
        tFogCol = GLES20.glGetUniformLocation(terrainProgram, "uFogColor")
        tFogEnd = GLES20.glGetUniformLocation(terrainProgram, "uFogEnd")
        tTex = GLES20.glGetUniformLocation(terrainProgram, "uTex")
        tDetailTex = GLES20.glGetUniformLocation(terrainProgram, "uDetailTex")
        tPos = GLES20.glGetAttribLocation(terrainProgram, "aPos")
        tNorm = GLES20.glGetAttribLocation(terrainProgram, "aNormal")
        tCol = GLES20.glGetAttribLocation(terrainProgram, "aColor")
        tUv = GLES20.glGetAttribLocation(terrainProgram, "aUv")

        skyProgram = createProgram(SKY_VERT, SKY_FRAG)
        skyMvp = GLES20.glGetUniformLocation(skyProgram, "uMvp")
        skyTop = GLES20.glGetUniformLocation(skyProgram, "uSkyTop")
        skyMid = GLES20.glGetUniformLocation(skyProgram, "uSkyMid")
        skyHorizon = GLES20.glGetUniformLocation(skyProgram, "uSkyHorizon")
        skySunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skySunCol = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyNight = GLES20.glGetUniformLocation(skyProgram, "uIsNight")
        skyPos = GLES20.glGetAttribLocation(skyProgram, "aPos")

        val highRes = engine.settingsManager.settings.value.graphicsQuality.highResTextures
        textures.init(highRes)
        texturesHighRes = highRes

        // Build all organic sculpted meshes
        cubeMesh = MeshBuilder.buildUnitCube()
        roundedBoxMesh = MeshBuilder.buildRoundedBox(0.32f, 10, 14)
        sphereMesh = MeshBuilder.buildSphere(12, 18)
        limbMesh = MeshBuilder.buildLimbSegment(0.36f, 0.50f, 0.44f, 14)
        headMesh = MeshBuilder.buildSculptedHead(20)
        maleTorsoMesh = MeshBuilder.buildTorsoMesh(isFemale = false, segments = 20)
        femaleTorsoMesh = MeshBuilder.buildTorsoMesh(isFemale = true, segments = 20)
        helmetMesh = MeshBuilder.buildHelmetMesh(20)
        plateCarrierMesh = MeshBuilder.buildPlateCarrierMesh(18)
        bootMesh = MeshBuilder.buildCombatBoot(16)
        taperedCylMesh = MeshBuilder.buildTaperedCylinder(0.84f, 16)
        barrelCylMesh = MeshBuilder.buildTaperedCylinder(1.0f, 16)
        boulderMesh = MeshBuilder.buildBoulderMesh(9, 14)
        canopyMesh = MeshBuilder.buildBroadleafCanopy(8, 14)
        pineBoughMesh = MeshBuilder.buildPineBough(18)
        frondMesh = MeshBuilder.buildCurvedFrond(6)
        trunkMesh = MeshBuilder.buildTreeTrunk(12)
        archRoofMesh = MeshBuilder.buildArchedRoof(18)
        mountainMesh = MeshBuilder.buildMountainMesh(6, 18)
        grassTuftMesh = MeshBuilder.buildGrassTuft()
        pyramidMesh = MeshBuilder.buildPyramid()
        cylMesh = MeshBuilder.buildOpenCylinder(36)
        discMesh = MeshBuilder.buildDisc(32)
        ringMesh = MeshBuilder.buildRing(1.78f, 2.02f, 44)
        beamMesh = MeshBuilder.buildBeamCone(0.14f, 1.35f, 22)
        skyMesh = MeshBuilder.buildSkySphere(18, 32)

        // Attempt optional external .obj asset load from assets/models/
        appContext?.let { ctx ->
            externalHeadMesh = ObjMeshLoader.loadFromAssets(ctx, "models/character_head.obj")
            externalWeaponMesh = ObjMeshLoader.loadFromAssets(ctx, "models/rifle.obj")
        }

        builtTerrainMap = null
        builtTerrainRes = 0
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val targetFps = engine.settingsManager.settings.value.targetFps
        if (targetFps == 30) {
            val minNs = 31_000_000L
            val elapsed = now - lastFrameNs
            if (elapsed in 1 until minNs) {
                try {
                    Thread.sleep((minNs - elapsed) / 1_000_000L)
                } catch (_: InterruptedException) {
                }
            }
        }
        val frameNow = System.nanoTime()
        val dt = ((frameNow - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = frameNow

        // Live texture resolution switching when player changes graphics quality
        val quality = engine.settingsManager.settings.value.graphicsQuality
        if (quality.highResTextures != texturesHighRes) {
            textures.init(quality.highResTextures)
            texturesHighRes = quality.highResTextures
        }

        if (lobbyMode) {
            renderLobbyShowcase(dt, quality)
        } else {
            engine.step(dt)
            renderGameplay(quality)
        }
    }

    private fun renderLobbyShowcase(dt: Float, quality: GraphicsQuality) {
        lobbyAnimPhase += dt * 1.25f
        // Smooth inertial decay on drag-rotation
        if (abs(lobbyDragVel) > 0.15f) {
            lobbyYawDeg = (lobbyYawDeg + lobbyDragVel * dt) % 360f
            lobbyDragVel *= (1f - (dt * 4.5f)).coerceIn(0f, 1f)
        } else {
            lobbyDragVel = 0f
        }

        val mapId = lobbyMapId
        val isNight = lobbyTimeOfDay == TimeOfDay.NIGHT
        val fog = if (isNight) mapId.fogNightRgb else mapId.fogDayRgb

        GLES20.glClearColor(fog[0], fog[1], fog[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Cinematic low-angle hero camera framing the sculpted character & military hangar base
        val camX = sin(lobbyAnimPhase * 0.22f) * 0.34f
        val camY = 1.62f + sin(lobbyAnimPhase * 0.36f) * 0.05f
        val camZ = 4.18f + cos(lobbyAnimPhase * 0.20f) * 0.12f

        Matrix.perspectiveM(projMatrix, 0, 38f, aspectRatio, 0.30f, 150f)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.10f, -0.35f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunDir = if (isNight) floatArrayOf(-0.38f, 0.45f, -0.80f) else floatArrayOf(0.42f, 0.36f, -0.82f)
        drawSkyDome(mapId, isNight, sunDir, camX, camY, camZ, lobbyAnimPhase * 0.42f)

        // Natural 3-point cinema lighting
        val lightDir = if (isNight) floatArrayOf(0.50f, 0.72f, 0.48f) else floatArrayOf(0.56f, 0.74f, 0.52f)
        val lightCol = if (isNight) floatArrayOf(0.76f, 0.84f, 0.94f) else when (mapId) {
            BattleMapId.DECCAN_ISLAND -> floatArrayOf(1.00f, 0.95f, 0.88f)
            BattleMapId.THAR_OUTPOST -> floatArrayOf(1.00f, 0.90f, 0.78f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.92f, 0.95f, 1.00f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(0.98f, 0.93f, 0.85f)
        }
        val skyAmb = if (isNight) floatArrayOf(0.24f, 0.29f, 0.38f) else floatArrayOf(0.46f, 0.52f, 0.60f)
        val groundAmb = if (isNight) floatArrayOf(0.14f, 0.14f, 0.16f) else floatArrayOf(0.28f, 0.26f, 0.23f)
        val rimCol = if (isNight) floatArrayOf(0.58f, 0.74f, 0.90f) else floatArrayOf(0.92f, 0.88f, 0.80f)

        GLES20.glUseProgram(solidProgram)
        applyLightingUniforms(
            lightDir, lightCol, skyAmb, groundAmb,
            camX, camY, camZ,
            rimCol, if (isNight) 0.68f else 0.50f,
            fog, 54f,
        )

        LobbyEnvironmentDrawer.draw(this, mapId, lobbyTimeOfDay, lobbyAnimPhase, quality.softShadows)

        // Heroic realistic sculpted 3D operative (supports previewing any character in roster)
        val cust = lobbyPreviewCustomization ?: engine.profileManager.profile.value.customization
        val pose = AnimationManager.computePose(
            animPhase = lobbyAnimPhase,
            moveSpeedRatio = 0f,
            isSprinting = false,
            isCrouching = false,
            isGrounded = true,
            isAiming = false,
            recoilKick = 0f,
            victoryMode = lobbyVictoryPose,
            poseMode = lobbyPoseIndex,
        )
        CharacterMeshDrawer.draw(
            renderer = this,
            x = 0f, y = 0.02f, z = 0f,
            yawDeg = lobbyYawDeg,
            cust = cust,
            pose = pose,
            muzzleFlash = 0f,
            hitFlash = 0f,
            isAllyTint = false,
            debugMode = quality.let { engine.settingsManager.settings.value.debugRigOverlay },
        )
    }

    private fun renderGameplay(quality: GraphicsQuality) {
        val mapId = engine.mapManager.activeMap
        val isNight = engine.activeTimeOfDay == TimeOfDay.NIGHT
        val fog = if (isNight) mapId.fogNightRgb else mapId.fogDayRgb
        val fogEnd = quality.drawDistance

        val targetRes = if (mapId.isBigMap) quality.terrainGridRes else (quality.terrainGridRes - 8).coerceAtLeast(34)
        if (builtTerrainMap != mapId || builtTerrainRes != targetRes) {
            terrainMesh = MeshBuilder.buildTerrainMesh(engine.mapManager, gridRes = targetRes)
            builtTerrainMap = mapId
            builtTerrainRes = targetRes
        }

        GLES20.glClearColor(fog[0], fog[1], fog[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val cam = engine.cameraController
        Matrix.perspectiveM(projMatrix, 0, cam.currentFov, aspectRatio, 0.35f, fogEnd + 75f)
        Matrix.setLookAtM(viewMatrix, 0, cam.eyeX, cam.eyeY, cam.eyeZ, cam.lookX, cam.lookY, cam.lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val t = engine.matchTimeForRender
        val lightDir = if (isNight) floatArrayOf(-0.42f, 0.78f, 0.36f) else floatArrayOf(0.58f, 0.74f, 0.44f)
        drawSkyDome(mapId, isNight, lightDir, cam.eyeX, cam.eyeY, cam.eyeZ, t * 0.25f)

        val lightCol = if (isNight) floatArrayOf(0.62f, 0.76f, 0.96f) else floatArrayOf(1.00f, 0.93f, 0.80f)
        val skyAmb = if (isNight) floatArrayOf(0.24f, 0.31f, 0.46f) else floatArrayOf(0.48f, 0.56f, 0.66f)
        val groundAmb = if (isNight) floatArrayOf(0.14f, 0.14f, 0.18f) else floatArrayOf(0.32f, 0.28f, 0.22f)
        val rimCol = if (isNight) floatArrayOf(0.36f, 0.68f, 0.90f) else floatArrayOf(1.00f, 0.86f, 0.66f)

        // 1. Textured Sculpted Terrain Heightfield
        terrainMesh?.let { tm ->
            GLES20.glUseProgram(terrainProgram)
            GLES20.glUniformMatrix4fv(tMvp, 1, false, vpMatrix, 0)
            GLES20.glUniform3fv(tLightDir, 1, lightDir, 0)
            GLES20.glUniform3fv(tLightCol, 1, lightCol, 0)
            GLES20.glUniform3fv(tSkyAmbient, 1, skyAmb, 0)
            GLES20.glUniform3fv(tGroundAmbient, 1, groundAmb, 0)
            GLES20.glUniform3fv(tFogCol, 1, fog, 0)
            GLES20.glUniform1f(tFogEnd, fogEnd)

            val groundTex = when (mapId) {
                BattleMapId.THAR_OUTPOST -> textures.sandTex
                BattleMapId.HIMALAYAN_NIGHT -> textures.rockTex
                else -> textures.grassTex
            }
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, groundTex)
            GLES20.glUniform1i(tTex, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.rockTex)
            GLES20.glUniform1i(tDetailTex, 1)

            tm.vertexBuffer.position(0)
            GLES20.glEnableVertexAttribArray(tPos)
            GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 44, tm.vertexBuffer)
            tm.vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(tNorm)
            GLES20.glVertexAttribPointer(tNorm, 3, GLES20.GL_FLOAT, false, 44, tm.vertexBuffer)
            tm.vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(tCol)
            GLES20.glVertexAttribPointer(tCol, 3, GLES20.GL_FLOAT, false, 44, tm.vertexBuffer)
            tm.vertexBuffer.position(9)
            GLES20.glEnableVertexAttribArray(tUv)
            GLES20.glVertexAttribPointer(tUv, 2, GLES20.GL_FLOAT, false, 44, tm.vertexBuffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, tm.vertexCount)
            GLES20.glDisableVertexAttribArray(tPos)
            GLES20.glDisableVertexAttribArray(tNorm)
            GLES20.glDisableVertexAttribArray(tCol)
            GLES20.glDisableVertexAttribArray(tUv)
        }

        // Switch to Textured PBR program
        GLES20.glUseProgram(solidProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(sTex, 0)
        applyLightingUniforms(
            lightDir, lightCol, skyAmb, groundAmb,
            cam.eyeX, cam.eyeY, cam.eyeZ,
            rimCol, if (isNight) 0.62f else 0.42f,
            fog, fogEnd,
        )

        synchronized(engine.stateLock) {
            val px = engine.playerController.x
            val pz = engine.playerController.z
            val maxDraw = fogEnd + 22f

            // 2. Animated Multi-Wave Reflective Water
            if (mapId == BattleMapId.DECCAN_ISLAND) {
                val shimmer = 0.025f * sin(t * 1.6f)
                drawTextured(
                    cubeMesh, 0f, engine.mapManager.waterLevelY - 0.1f, 0f,
                    mapId.terrainSize + 140f, 0.18f, mapId.terrainSize + 140f,
                    mapId.waterRgb[0] + shimmer, mapId.waterRgb[1] + shimmer, mapId.waterRgb[2],
                    textures.waterNormalHintTex, uvScale = 22f,
                    alpha = 0.84f, spec = 0.92f, metal = 0.35f,
                )
            } else if (mapId != BattleMapId.HIMALAYAN_NIGHT) {
                val shimmer = 0.03f * sin(t * 1.8f)
                drawTextured(
                    cubeMesh, 0f, engine.mapManager.waterLevelY - 0.1f, 0f,
                    54f, 0.18f, mapId.terrainSize,
                    mapId.waterRgb[0] + shimmer, mapId.waterRgb[1] + shimmer, mapId.waterRgb[2],
                    textures.waterNormalHintTex, uvScale = 14f,
                    alpha = 0.82f, spec = 0.92f, metal = 0.30f,
                )
            }

            // 2b. Lush Ground Grass Tufts around Player (scaled by GraphicsQuality!)
            if (mapId != BattleMapId.THAR_OUTPOST && mapId != BattleMapId.HIMALAYAN_NIGHT) {
                val count = quality.grassTuftCount
                val gridSpan = 28f
                val gxBase = kotlin.math.floor(px / 5.5f) * 5.5f
                val gzBase = kotlin.math.floor(pz / 5.5f) * 5.5f
                for (i in 0 until count) {
                    val h1 = sin(i * 12.9898f) * 43758.5453f
                    val h2 = sin(i * 78.233f) * 43758.5453f
                    val ox = (h1 - kotlin.math.floor(h1) - 0.5f) * gridSpan * 2f
                    val oz = (h2 - kotlin.math.floor(h2) - 0.5f) * gridSpan * 2f
                    val tx = gxBase + ox
                    val tz = gzBase + oz
                    if (hypot(tx - px, tz - pz) > 36f) continue
                    val gy = engine.mapManager.groundHeightAt(tx, tz)
                    if (gy < engine.mapManager.waterLevelY + 0.35f) continue
                    val sway = sin(t * 1.9f + tx * 0.4f) * 4f
                    val sc = 0.75f + (i % 4) * 0.16f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, tx, gy - 0.04f, tz)
                    Matrix.rotateM(modelMatrix, 0, (i * 47f) % 360f, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, sway, 1f, 0f, 0f)
                    Matrix.scaleM(modelMatrix, 0, sc * 1.35f, sc * 0.95f, sc * 1.35f)
                    drawMeshMatrix(
                        grassTuftMesh, modelMatrix,
                        0.26f, 0.44f + (i % 3) * 0.04f, 0.18f,
                        alpha = 0.92f, unlit = false, spec = 0.12f,
                        texId = textures.foliageTex, uvScale = 1.0f,
                    )
                }
            }

            // 3. Realistic Textured World Structures, Foliage & Boulders
            for (ob in engine.mapManager.obstacles) {
                val dist = hypot(ob.x - px, ob.z - pz)
                if (dist > maxDraw) continue
                val drawAO = quality.softShadows && dist < 85f
                when (ob.kind) {
                    "house" -> {
                        if (drawAO) drawGroundShadow(ob.x, ob.y, ob.z, ob.halfW * 2.5f, ob.halfD * 2.5f, 0.34f)
                        // Concrete plinth foundation
                        drawTextured(cubeMesh, ob.x, ob.y + 0.25f, ob.z, ob.halfW * 2.10f, 0.52f, ob.halfD * 2.10f, 0.34f, 0.33f, 0.31f, textures.concreteTex, 2.5f)
                        // Masonry textured walls
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.brickTex, 2.2f)
                        // Cornice trim band
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height - 0.10f, ob.z, ob.halfW * 2.10f, 0.22f, ob.halfD * 2.10f, 0.72f, 0.68f, 0.62f, textures.concreteTex, 2.0f)
                        // Pitched terracotta/corrugated roof with eave overhang + ridge + chimney
                        drawTextured(pyramidMesh, ob.x, ob.y + ob.height, ob.z, ob.halfW * 2.38f, 2.3f, ob.halfD * 2.38f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.corrugatedTex, 3.0f, spec = 0.28f)
                        drawTextured(cubeMesh, ob.x + ob.halfW * 0.48f, ob.y + ob.height + 1.25f, ob.z - ob.halfD * 0.34f, 0.72f, 1.35f, 0.72f, 0.42f, 0.36f, 0.32f, textures.brickTex, 1.2f)
                        // Rooftop cylinder water tank
                        drawTextured(barrelCylMesh, ob.x - ob.halfW * 0.45f, ob.y + ob.height + 0.9f, ob.z - ob.halfD * 0.28f, 0.85f, 1.05f, 0.85f, 0.22f, 0.25f, 0.28f, textures.metalTex, 1.5f, spec = 0.55f, metal = 0.45f)
                        // Wood door + portico awning + stone step
                        drawTextured(cubeMesh, ob.x, ob.y + 0.14f, ob.z + ob.halfD + 0.55f, 2.1f, 0.28f, 1.1f, 0.42f, 0.40f, 0.38f, textures.concreteTex, 1.2f)
                        drawTextured(cubeMesh, ob.x, ob.y + 1.12f, ob.z + ob.halfD + 0.05f, 1.32f, 2.24f, 0.14f, 0.34f, 0.24f, 0.16f, textures.woodTex, 1.4f)
                        drawTextured(cubeMesh, ob.x, ob.y + 2.36f, ob.z + ob.halfD + 0.46f, 2.1f, 0.14f, 0.92f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.corrugatedTex, 1.6f)
                        // Reflective framed windows (warmly lit at night)
                        val wc = if (isNight) floatArrayOf(0.95f, 0.76f, 0.40f) else floatArrayOf(0.24f, 0.36f, 0.46f)
                        for (wx in floatArrayOf(-1.85f, 1.85f)) {
                            drawTextured(cubeMesh, ob.x + wx, ob.y + 2.45f, ob.z + ob.halfD + 0.04f, 1.16f, 1.06f, 0.10f, 0.22f, 0.20f, 0.18f, textures.concreteTex)
                            drawCube(ob.x + wx, ob.y + 2.45f, ob.z + ob.halfD + 0.09f, 0.90f, 0.80f, 0.05f, wc[0], wc[1], wc[2], 1f, isNight, spec = 0.92f)
                            drawTextured(cubeMesh, ob.x + wx, ob.y + 1.90f, ob.z + ob.halfD + 0.14f, 1.28f, 0.12f, 0.24f, 0.42f, 0.40f, 0.36f, textures.concreteTex)
                        }
                    }
                    "warehouse" -> {
                        if (drawAO) drawGroundShadow(ob.x, ob.y, ob.z, ob.halfW * 2.4f, ob.halfD * 2.4f, 0.36f)
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.corrugatedTex, 2.8f, spec = 0.42f, metal = 0.38f)
                        for (i in -2..2) {
                            drawTextured(cubeMesh, ob.x + i * (ob.halfW * 0.44f), ob.y + ob.height * 0.5f, ob.z + ob.halfD + 0.06f, 0.30f, ob.height, 0.18f, 0.26f, 0.28f, 0.30f, textures.metalTex, 1.5f, spec = 0.65f, metal = 0.7f)
                        }
                        // Arched corrugated warehouse roof!
                        drawTextured(archRoofMesh, ob.x, ob.y + ob.height - 0.1f, ob.z, ob.halfW * 2.12f, 2.8f, ob.halfD * 2.08f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.corrugatedTex, 3.0f, spec = 0.52f, metal = 0.55f)
                        // Bay door & awning & stacked wood crates
                        drawTextured(cubeMesh, ob.x, ob.y + 1.8f, ob.z + ob.halfD + 0.06f, 4.1f, 3.6f, 0.14f, 0.16f, 0.17f, 0.19f, textures.corrugatedTex, 2.0f, metal = 0.5f)
                        drawTextured(cubeMesh, ob.x, ob.y + 3.7f, ob.z + ob.halfD + 0.62f, 4.7f, 0.18f, 1.3f, 0.28f, 0.30f, 0.33f, textures.metalTex, spec = 0.6f, metal = 0.6f)
                        drawTextured(roundedBoxMesh, ob.x + ob.halfW * 0.62f, ob.y + 0.65f, ob.z + ob.halfD + 0.9f, 1.3f, 1.3f, 1.3f, 0.54f, 0.40f, 0.26f, textures.woodTex, 1.5f)
                    }
                    "hangar" -> {
                        if (drawAO) drawGroundShadow(ob.x, ob.y, ob.z, ob.halfW * 2.5f, ob.halfD * 2.5f, 0.38f)
                        // Concrete apron walls + full curved steel hangar arch
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.22f, ob.z, ob.halfW * 2.04f, ob.height * 0.44f, ob.halfD * 2.04f, 0.42f, 0.43f, 0.42f, textures.concreteTex, 3.0f)
                        drawTextured(archRoofMesh, ob.x, ob.y + ob.height * 0.36f, ob.z, ob.halfW * 2.10f, ob.height * 1.45f, ob.halfD * 2.04f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.corrugatedTex, 3.5f, spec = 0.55f, metal = 0.62f)
                        drawCube(ob.x, ob.y + ob.height * 0.36f, ob.z + ob.halfD + 0.06f, ob.halfW * 1.42f, ob.height * 0.72f, 0.16f, 0.08f, 0.09f, 0.11f, spec = 0.15f)
                    }
                    "tower" -> {
                        val lx = ob.halfW * 0.75f; val lz = ob.halfD * 0.75f
                        for (sx in floatArrayOf(-1f, 1f)) {
                            for (sz in floatArrayOf(-1f, 1f)) {
                                drawTextured(barrelCylMesh, ob.x + sx * lx, ob.y, ob.z + sz * lz, 0.36f, ob.height, 0.36f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.metalTex, 2.0f, spec = 0.58f, metal = 0.65f)
                            }
                        }
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.38f, ob.z, ob.halfW * 1.7f, 0.22f, ob.halfD * 1.7f, 0.32f, 0.34f, 0.36f, textures.metalTex, metal = 0.6f)
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.72f, ob.z, ob.halfW * 1.7f, 0.22f, ob.halfD * 1.7f, 0.32f, 0.34f, 0.36f, textures.metalTex, metal = 0.6f)
                        drawTextured(roundedBoxMesh, ob.x, ob.y + ob.height, ob.z, ob.halfW * 2.55f, 1.45f, ob.halfD * 2.55f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.concreteTex, 1.5f)
                        drawCubeRot(ob.x, ob.y + ob.height + 1.35f, ob.z, 2.9f, 0.68f, 0.20f, t * 48f, 0.74f, 0.78f, 0.82f, spec = 0.85f)
                        val beaconOn = sin(t * 4.5f + ob.x) > 0f
                        drawMeshScaled(sphereMesh, ob.x, ob.y + ob.height + 2.05f, ob.z, 0.38f, 0.38f, 0.38f, 0.92f, if (beaconOn) 0.22f else 0.08f, 0.10f, textures.noneTex, unlit = beaconOn)
                    }
                    "bridge" -> {
                        drawTextured(cubeMesh, ob.x, ob.y, ob.z, ob.halfW * 2f, ob.height * 2f, ob.halfD * 2f, 0.28f, 0.29f, 0.30f, textures.asphaltTex, 4.0f)
                        drawTextured(cubeMesh, ob.x, ob.y + 0.9f, ob.z - ob.halfD + 0.18f, ob.halfW * 2f, 0.9f, 0.34f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.concreteTex, 3.0f)
                        drawTextured(cubeMesh, ob.x, ob.y + 0.9f, ob.z + ob.halfD - 0.18f, ob.halfW * 2f, 0.9f, 0.34f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.concreteTex, 3.0f)
                        for (pxOff in floatArrayOf(-ob.halfW * 0.62f, 0f, ob.halfW * 0.62f)) {
                            drawTextured(barrelCylMesh, ob.x + pxOff, ob.y - 4.4f, ob.z, 1.5f, 4.4f, ob.halfD * 1.65f, 0.44f, 0.43f, 0.40f, textures.concreteTex, 2.0f)
                        }
                    }
                    "container" -> {
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.corrugatedTex, 2.4f, spec = 0.48f, metal = 0.48f)
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height + 0.08f, ob.z, ob.halfW * 2.04f, 0.16f, ob.halfD * 2.04f, ob.colorRgb[0] * 0.78f, ob.colorRgb[1] * 0.78f, ob.colorRgb[2] * 0.78f, textures.metalTex, metal = 0.6f)
                    }
                    "clocktower" -> {
                        if (drawAO) drawGroundShadow(ob.x, ob.y, ob.z, ob.halfW * 3.0f, ob.halfD * 3.0f, 0.38f)
                        drawTextured(cubeMesh, ob.x, ob.y + 0.8f, ob.z, ob.halfW * 2.6f, 1.6f, ob.halfD * 2.6f, 0.42f, 0.38f, 0.33f, textures.concreteTex, 2.0f)
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.48f, ob.z, ob.halfW * 1.8f, ob.height * 0.9f, ob.halfD * 1.8f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.brickTex, 2.6f)
                        drawTextured(cubeMesh, ob.x, ob.y + ob.height * 0.88f, ob.z, ob.halfW * 2.15f, 2.8f, ob.halfD * 2.15f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.concreteTex, 1.8f)
                        val dOff = ob.halfW * 1.09f
                        drawTextured(discMesh, ob.x, ob.y + ob.height * 0.88f, ob.z + dOff, 1.1f, 1.1f, 1.1f, 0.88f, 0.80f, 0.58f, textures.noneTex)
                        drawCube(ob.x, ob.y + ob.height * 0.88f, ob.z + dOff, 1.9f, 1.9f, 0.12f, 0.92f, 0.82f, 0.56f, 1f, isNight)
                        drawCube(ob.x, ob.y + ob.height * 0.88f, ob.z - dOff, 1.9f, 1.9f, 0.12f, 0.92f, 0.82f, 0.56f, 1f, isNight)
                        drawTextured(pyramidMesh, ob.x, ob.y + ob.height + 0.1f, ob.z, ob.halfW * 2.25f, 4.4f, ob.halfD * 2.25f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.corrugatedTex, 2.2f, spec = 0.5f, metal = 0.4f)
                    }
                    "radar_dome" -> {
                        drawTextured(barrelCylMesh, ob.x, ob.y, ob.z, ob.halfW * 1.9f, 4.4f, ob.halfD * 1.9f, 0.36f, 0.39f, 0.43f, textures.concreteTex, 2.4f)
                        // Geodesic spherical observatory dome!
                        drawMeshScaled(sphereMesh, ob.x, ob.y + 4.4f, ob.z, ob.halfW * 2.0f, ob.halfW * 1.65f, ob.halfD * 2.0f, 0.78f, 0.80f, 0.82f, textures.metalTex, uvScale = 2.0f, spec = 0.72f, metal = 0.45f)
                        drawCubeRot(ob.x, ob.y + 9.2f, ob.z, 5.2f, 0.85f, 0.28f, t * 44f, 0.84f, 0.86f, 0.88f, spec = 0.88f)
                    }
                    "silo" -> {
                        drawTextured(barrelCylMesh, ob.x, ob.y, ob.z, ob.halfW * 1.84f, ob.height, ob.halfD * 1.84f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.corrugatedTex, 3.0f, spec = 0.55f, metal = 0.65f)
                        drawTextured(mountainMesh, ob.x, ob.y + ob.height, ob.z, ob.halfW * 1.95f, 2.4f, ob.halfD * 1.95f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.metalTex, 2.0f, spec = 0.55f, metal = 0.55f)
                    }
                    "palm" -> {
                        drawRealisticPalm(ob.x, ob.y, ob.z, 1.15f, sin(t * 1.1f + ob.id) * 0.08f, ob.colorRgb, ob.roofRgb, drawAO)
                    }
                    "tree" -> {
                        if (mapId == BattleMapId.THAR_OUTPOST) {
                            drawRealisticPalm(ob.x, ob.y, ob.z, 1.0f, sin(t * 1.0f + ob.id) * 0.07f, ob.colorRgb, ob.roofRgb, drawAO)
                        } else if (mapId == BattleMapId.DECCAN_ISLAND && ob.id % 2 == 0) {
                            drawRealisticBroadleafTree(ob.x, ob.y, ob.z, 1.05f + (ob.id % 3) * 0.14f, sin(t * 0.9f + ob.id) * 0.06f, ob.colorRgb, ob.roofRgb, drawAO)
                        } else {
                            drawRealisticPineTree(ob.x, ob.y, ob.z, 1.05f + (ob.id % 3) * 0.10f, sin(t * 0.9f + ob.id) * 0.05f, ob.colorRgb, ob.roofRgb, mapId == BattleMapId.HIMALAYAN_NIGHT, drawAO)
                        }
                    }
                    "rock" -> {
                        if (drawAO) drawGroundShadow(ob.x, ob.y, ob.z, ob.halfW * 2.2f, ob.halfD * 2.2f, 0.30f)
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, ob.x, ob.y, ob.z)
                        Matrix.rotateM(modelMatrix, 0, (ob.id * 53f) % 360f, 0f, 1f, 0f)
                        Matrix.scaleM(modelMatrix, 0, ob.halfW * 2.2f, ob.height * 1.35f, ob.halfD * 2.2f)
                        drawMeshMatrix(boulderMesh, modelMatrix, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], 1f, false, 0.18f, textures.rockTex, 1.8f)
                    }
                    "target" -> {
                        val flash = ob.hitFlash
                        val r = (ob.colorRgb[0] + flash * 0.45f).coerceAtMost(1f)
                        val g = (ob.colorRgb[1] + flash * 0.45f).coerceAtMost(1f)
                        val b = (ob.colorRgb[2] + flash * 0.45f).coerceAtMost(1f)
                        drawTextured(barrelCylMesh, ob.x, ob.y, ob.z, 0.22f, 1.5f, 0.22f, 0.24f, 0.25f, 0.26f, textures.metalTex, metal = 0.7f)
                        drawTextured(roundedBoxMesh, ob.x, ob.y + 1.55f, ob.z, ob.halfW * 1.8f, 1.25f, 0.20f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], textures.woodTex)
                        drawMeshScaled(sphereMesh, ob.x, ob.y + 1.55f, ob.z + 0.12f, 0.65f, 0.65f, 0.12f, r, g, b, textures.noneTex, unlit = flash > 0.1f)
                    }
                    "energy_wall" -> {
                        drawTextured(roundedBoxMesh, ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.carbonTex, 2.0f, alpha = 0.68f, unlit = true)
                        drawCube(ob.x, ob.y + ob.height + 0.08f, ob.z, ob.halfW * 2.08f, 0.18f, ob.halfD * 2.12f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], alpha = 0.92f, unlit = true)
                        drawTextured(barrelCylMesh, ob.x - ob.halfW, ob.y, ob.z, 0.24f, ob.height + 0.2f, 0.24f, 0.20f, 0.28f, 0.36f, textures.metalTex, metal = 0.8f)
                        drawTextured(barrelCylMesh, ob.x + ob.halfW, ob.y, ob.z, 0.24f, ob.height + 0.2f, 0.24f, 0.20f, 0.28f, 0.36f, textures.metalTex, metal = 0.8f)
                    }
                    else -> {
                        drawTextured(roundedBoxMesh, ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], textures.concreteTex, 1.8f)
                    }
                }
            }

            // 4. Sculpted Loot Crates with Soft Ground Halo
            for (loot in engine.mapManager.lootSpawns) {
                if (loot.collected) continue
                if (hypot(loot.x - px, loot.z - pz) > 85f) continue
                val bob = sin(t * 2.6f + loot.id) * 0.10f
                val lc = when (loot.type) {
                    EquipmentType.MEDKIT -> floatArrayOf(0.28f, 0.78f, 0.44f)
                    EquipmentType.SHIELD -> floatArrayOf(0.32f, 0.68f, 0.88f)
                    EquipmentType.ENERGY -> floatArrayOf(0.90f, 0.74f, 0.28f)
                    EquipmentType.WEAPON -> floatArrayOf(0.88f, 0.50f, 0.24f)
                    EquipmentType.HELMET, EquipmentType.VEST -> floatArrayOf(0.58f, 0.52f, 0.82f)
                    else -> floatArrayOf(0.86f, 0.88f, 0.90f)
                }
                drawDisc(loot.x, loot.y - 0.50f, loot.z, 0.72f, lc[0], lc[1], lc[2], 0.30f, true)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, loot.x, loot.y + bob, loot.z)
                Matrix.rotateM(modelMatrix, 0, t * 48f + loot.id * 22f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.72f, 0.48f, 0.52f)
                drawMeshMatrix(roundedBoxMesh, modelMatrix, lc[0], lc[1], lc[2], 1f, false, 0.52f, textures.metalTex, 1.0f, metal = 0.45f)
                val beamH = if (loot.type == EquipmentType.WEAPON || loot.type == EquipmentType.VEST) 4.8f else 2.8f
                drawCube(loot.x, loot.y + beamH * 0.5f, loot.z, 0.08f, beamH, 0.08f, lc[0], lc[1], lc[2], 0.20f, true)
            }

            // 4b. Military Supply Airdrop Crate with Curved Parachute Canopy
            if (engine.supplyDropActive) {
                val ax = engine.supplyDropX; val ay = engine.supplyDropY; val az = engine.supplyDropZ
                drawTextured(roundedBoxMesh, ax, ay + 0.9f, az, 1.9f, 1.8f, 1.9f, 0.68f, 0.22f, 0.20f, textures.corrugatedTex, 1.6f, spec = 0.48f, metal = 0.4f)
                drawCube(ax, ay + 0.9f, az, 1.98f, 0.28f, 1.98f, 0.86f, 0.70f, 0.26f, 1f, true)
                drawCube(ax, ay + 18f, az, 0.28f, 34f, 0.28f, 0.88f, 0.26f, 0.22f, 0.26f, true)
                if (!engine.supplyDropLanded) {
                    drawTextured(archRoofMesh, ax, ay + 4.9f, az, 4.8f, 1.5f, 2.6f, 0.90f, 0.88f, 0.84f, textures.fabricTex, 2.0f)
                }
            }

            // 5. Realistic Sculpted Local Player (+ Curved Ram-Air Parachute Canopy)
            val pc = engine.playerController
            val cust = engine.profileManager.profile.value.customization
            val debugRig = engine.settingsManager.settings.value.debugRigOverlay
            val pPose = AnimationManager.computePose(
                animPhase = pc.animPhase,
                moveSpeedRatio = pc.moveSpeedRatio,
                isSprinting = pc.isSprinting,
                isCrouching = pc.isCrouching,
                isGrounded = pc.isGrounded,
                isAiming = pc.isAiming,
                recoilKick = pc.recoilKick,
                isParachuting = pc.isParachuting,
                isReloading = engine.isReloadingForRender,
                isHealing = engine.healthManager.isHealing,
                landingRecovery = pc.landingRecoveryTimer / 0.26f,
                weaponSwitchProgress = engine.weaponSwitchProgressForRender,
                turnRateDeg = pc.turnRateDeg,
                verticalVelocity = pc.vy,
            )
            drawGroundShadow(pc.x, engine.mapManager.groundHeightAt(pc.x, pc.z), pc.z, 1.15f, 1.15f, 0.48f)
            CharacterMeshDrawer.draw(this, pc.x, pc.y, pc.z, pc.yawDeg, cust, pPose, pc.muzzleFlashTimer, 0f, false, debugMode = debugRig)
            if (pc.isParachuting) {
                val sway = sin(t * 2.4f) * 0.14f
                drawTextured(archRoofMesh, pc.x + sway, pc.y + 3.9f, pc.z, 4.8f, 1.6f, 2.4f, 0.80f, 0.42f, 0.22f, textures.fabricTex, 2.5f)
                drawTextured(archRoofMesh, pc.x + sway, pc.y + 3.92f, pc.z, 1.8f, 1.62f, 2.45f, 0.28f, 0.44f, 0.56f, textures.fabricTex, 1.5f)
                drawCube(pc.x - 1.5f + sway * 0.5f, pc.y + 2.8f, pc.z, 0.04f, 2.8f, 0.04f, 0.84f, 0.84f, 0.86f, 0.72f, true)
                drawCube(pc.x + 1.5f + sway * 0.5f, pc.y + 2.8f, pc.z, 0.04f, 2.8f, 0.04f, 0.84f, 0.84f, 0.86f, 0.72f, true)
            }

            // 6. Realistic Sculpted AI Combatants (same canonical -Z rig as Player & Lobby)
            for (bot in engine.bots) {
                if (!bot.alive) continue
                if (hypot(bot.x - px, bot.z - pz) > maxDraw) continue
                val bCust = CharacterCustomization(
                    characterId = if (bot.id % 2 == 0) "aarav" else "kavya",
                    outfitId = bot.outfitId,
                    weaponSkinId = if (bot.isAlly) "saffron_blaze" else "electric_cobalt",
                    equippedWeaponId = bot.weaponId,
                )
                val bPose = AnimationManager.computePose(
                    animPhase = bot.animPhase,
                    moveSpeedRatio = bot.moveRatio,
                    isSprinting = false,
                    isCrouching = false,
                    isGrounded = true,
                    isAiming = bot.muzzleFlash > 0f || bot.recoilKick > 0.05f,
                    recoilKick = bot.recoilKick,
                )
                drawGroundShadow(bot.x, bot.y, bot.z, 1.05f, 1.05f, 0.44f)
                CharacterMeshDrawer.draw(this, bot.x, bot.y, bot.z, bot.yawDeg, bCust, bPose, bot.muzzleFlash, bot.hitFlash, bot.isAlly, debugMode = debugRig)
                val barColor = if (bot.isAlly) floatArrayOf(0.32f, 0.78f, 0.48f) else floatArrayOf(0.84f, 0.30f, 0.28f)
                val ratio = (bot.health / 100f).coerceIn(0f, 1f)
                drawCube(bot.x, bot.y + 2.34f, bot.z, 0.92f * ratio, 0.09f, 0.06f, barColor[0], barColor[1], barColor[2], 0.92f, true)
            }

            // 7. Translucent Safe Zone Barrier
            if (engine.safeAreaManager.currentRadius < engine.mapManager.halfSize + 6f) {
                val za = engine.safeAreaManager
                drawCylinder(za.centerX, -4f, za.centerZ, za.currentRadius, 36f, 0.28f, 0.60f, 0.76f, 0.20f, true)
                drawCylinder(za.centerX, 0.4f, za.centerZ, za.currentRadius, 0.5f, 0.48f, 0.76f, 0.88f, 0.58f, true)
            }

            // 8. Ballistic Bullet Tracers
            for (tr in engine.tracers) {
                if (!tr.active) continue
                val mx = (tr.x1 + tr.x2) * 0.5f
                val my = (tr.y1 + tr.y2) * 0.5f
                val mz = (tr.z1 + tr.z2) * 0.5f
                val dx = tr.x2 - tr.x1; val dy = tr.y2 - tr.y1; val dz = tr.z2 - tr.z1
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
                val yaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                val horiz = hypot(dx, dz).coerceAtLeast(0.001f)
                val pitch = -Math.toDegrees(kotlin.math.atan2(dy.toDouble(), horiz.toDouble())).toFloat()
                val tc = if (tr.isBlue) floatArrayOf(0.45f, 0.78f, 0.94f) else floatArrayOf(1.0f, 0.80f, 0.36f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, mx, my, mz)
                Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.045f, 0.045f, len)
                drawMeshMatrix(cubeMesh, modelMatrix, tc[0], tc[1], tc[2], (tr.life / tr.maxLife).coerceIn(0f, 1f), true, 0f, textures.noneTex)
            }

            // 9. Impact Dust & Spark Particles
            for (pt in engine.particles) {
                if (!pt.active) continue
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawMeshScaled(sphereMesh, pt.x, pt.y, pt.z, 0.14f, 0.14f, 0.14f, pt.r, pt.g, pt.b, textures.noneTex, alpha = a, unlit = true)
            }

            // 10. Ambient Atmosphere Particles (dust motes / snow)
            val weatherCount = quality.weatherCount
            val isSnow = mapId == BattleMapId.HIMALAYAN_NIGHT
            for (i in 0 until weatherCount) {
                val wx = px + (sin(i * 12.7f + t * 0.2f) * 28f)
                val wz = pz + (cos(i * 8.3f + t * 0.25f) * 28f)
                val wy = (t * (if (isSnow) -2.1f else 0.9f) + i * 1.7f) % 12f
                val finalY = engine.mapManager.groundHeightAt(px, pz) + abs(wy)
                if (isSnow) {
                    drawMeshScaled(sphereMesh, wx, finalY, wz, 0.08f, 0.08f, 0.08f, 0.88f, 0.92f, 0.96f, textures.noneTex, alpha = 0.50f, unlit = true)
                } else {
                    drawMeshScaled(sphereMesh, wx, finalY, wz, 0.055f, 0.055f, 0.055f, 0.88f, 0.78f, 0.64f, textures.noneTex, alpha = 0.28f, unlit = true)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Organic Foliage Builders (Zero Minecraft / Block Trees!)
    // -------------------------------------------------------------------------
    internal fun drawRealisticBroadleafTree(
        x: Float, y: Float, z: Float,
        scale: Float, sway: Float,
        leafRgb: FloatArray, barkRgb: FloatArray,
        withShadow: Boolean,
    ) {
        if (withShadow) drawGroundShadow(x, y, z, 3.6f * scale, 3.6f * scale, 0.34f)
        drawTextured(trunkMesh, x, y, z, 0.62f * scale, 2.9f * scale, 0.62f * scale, barkRgb[0], barkRgb[1], barkRgb[2], textures.barkTex, 2.0f)
        // 3 overlapping organic lobed canopy crowns for natural full tree silhouette
        drawMeshScaled(canopyMesh, x + sway, y + 3.4f * scale, z, 3.6f * scale, 2.6f * scale, 3.6f * scale, leafRgb[0], leafRgb[1], leafRgb[2], textures.foliageTex, 2.0f, spec = 0.14f)
        drawMeshScaled(canopyMesh, x + 0.95f * scale + sway * 1.1f, y + 2.9f * scale, z + 0.45f * scale, 2.5f * scale, 1.9f * scale, 2.5f * scale, leafRgb[0] * 0.88f, leafRgb[1] * 0.92f, leafRgb[2] * 0.88f, textures.foliageTex, 2.0f, spec = 0.12f)
        drawMeshScaled(canopyMesh, x - 0.85f * scale + sway * 1.2f, y + 3.1f * scale, z - 0.55f * scale, 2.4f * scale, 1.9f * scale, 2.4f * scale, leafRgb[0] * 1.06f, leafRgb[1] * 1.06f, leafRgb[2] * 0.98f, textures.foliageTex, 2.0f, spec = 0.16f)
    }

    internal fun drawRealisticPineTree(
        x: Float, y: Float, z: Float,
        scale: Float, sway: Float,
        leafRgb: FloatArray, barkRgb: FloatArray,
        snowy: Boolean,
        withShadow: Boolean,
    ) {
        if (withShadow) drawGroundShadow(x, y, z, 3.2f * scale, 3.2f * scale, 0.34f)
        drawTextured(trunkMesh, x, y, z, 0.54f * scale, 3.0f * scale, 0.54f * scale, barkRgb[0], barkRgb[1], barkRgb[2], textures.barkTex, 2.0f)
        drawTextured(pineBoughMesh, x + sway * 0.3f, y + 1.55f * scale, z, 4.1f * scale, 2.4f * scale, 4.1f * scale, leafRgb[0], leafRgb[1], leafRgb[2], textures.foliageTex, 2.0f, spec = 0.12f)
        drawTextured(pineBoughMesh, x + sway * 0.7f, y + 2.85f * scale, z, 3.1f * scale, 2.2f * scale, 3.1f * scale, leafRgb[0] * 1.08f, leafRgb[1] * 1.08f, leafRgb[2] * 1.04f, textures.foliageTex, 2.0f, spec = 0.12f)
        val topRgb = if (snowy) floatArrayOf(0.76f, 0.82f, 0.88f) else floatArrayOf(leafRgb[0] * 1.18f, leafRgb[1] * 1.18f, leafRgb[2] * 1.08f)
        drawTextured(pineBoughMesh, x + sway * 1.1f, y + 4.10f * scale, z, 2.1f * scale, 1.9f * scale, 2.1f * scale, topRgb[0], topRgb[1], topRgb[2], textures.foliageTex, 2.0f, spec = 0.16f)
    }

    internal fun drawRealisticPalm(
        x: Float, y: Float, z: Float,
        scale: Float, sway: Float,
        frondRgb: FloatArray, trunkRgb: FloatArray,
        withShadow: Boolean,
    ) {
        if (withShadow) drawGroundShadow(x, y, z, 2.6f * scale, 2.6f * scale, 0.28f)
        // Curved organic trunk
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, 5.5f + sway * 10f, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.42f * scale, 4.1f * scale, 0.42f * scale)
        drawMeshMatrix(trunkMesh, modelMatrix, trunkRgb[0], trunkRgb[1], trunkRgb[2], 1f, false, 0.12f, textures.barkTex, 2.6f)
        val topX = x - 0.36f * scale + sway * 0.6f
        val topY = y + 3.95f * scale
        // 7 gracefully arching palm fronds radiating organically around the crown
        for (k in 0 until 7) {
            val yaw = k * (360f / 7f) + (x * 11f) % 360f
            val pitch = 14f + (k % 2) * 16f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, topX, topY, z)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 2.1f * scale, 1.5f * scale, 2.6f * scale)
            val shade = if (k % 2 == 0) 1.0f else 0.88f
            drawMeshMatrix(frondMesh, modelMatrix, frondRgb[0] * shade, frondRgb[1] * shade, frondRgb[2] * shade, 1f, false, 0.18f, textures.foliageTex, 1.6f)
        }
    }

    internal fun drawGroundShadow(x: Float, y: Float, z: Float, w: Float, d: Float, alpha: Float) {
        drawDisc(x, y + 0.045f, z, (w + d) * 0.28f, 0f, 0f, 0f, alpha, true)
    }

    private fun drawSkyDome(
        mapId: BattleMapId,
        isNight: Boolean,
        sunDir: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        time: Float,
    ) {
        val top: FloatArray; val mid: FloatArray; val horizon: FloatArray; val sunCol: FloatArray
        if (isNight) {
            top = floatArrayOf(0.03f, 0.05f, 0.11f)
            mid = floatArrayOf(0.06f, 0.11f, 0.20f)
            horizon = mapId.fogNightRgb
            sunCol = floatArrayOf(0.76f, 0.84f, 0.96f)
        } else {
            when (mapId) {
                BattleMapId.DECCAN_ISLAND -> {
                    top = floatArrayOf(0.18f, 0.36f, 0.58f)
                    mid = floatArrayOf(0.42f, 0.60f, 0.74f)
                    horizon = floatArrayOf(0.78f, 0.79f, 0.76f)
                    sunCol = floatArrayOf(1.0f, 0.94f, 0.82f)
                }
                BattleMapId.KAVERI_VALLEY -> {
                    top = floatArrayOf(0.20f, 0.36f, 0.56f)
                    mid = floatArrayOf(0.46f, 0.58f, 0.70f)
                    horizon = floatArrayOf(0.82f, 0.74f, 0.62f)
                    sunCol = floatArrayOf(1.0f, 0.91f, 0.74f)
                }
                BattleMapId.THAR_OUTPOST -> {
                    top = floatArrayOf(0.28f, 0.35f, 0.52f)
                    mid = floatArrayOf(0.68f, 0.52f, 0.40f)
                    horizon = floatArrayOf(0.86f, 0.68f, 0.48f)
                    sunCol = floatArrayOf(1.0f, 0.86f, 0.60f)
                }
                BattleMapId.HIMALAYAN_NIGHT -> {
                    top = floatArrayOf(0.22f, 0.36f, 0.56f)
                    mid = floatArrayOf(0.48f, 0.60f, 0.74f)
                    horizon = floatArrayOf(0.74f, 0.79f, 0.86f)
                    sunCol = floatArrayOf(0.96f, 0.96f, 0.92f)
                }
            }
        }

        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY, camZ)
        Matrix.scaleM(modelMatrix, 0, 110f, 110f, 110f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(skyMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(skyTop, 1, top, 0)
        GLES20.glUniform3fv(skyMid, 1, mid, 0)
        GLES20.glUniform3fv(skyHorizon, 1, horizon, 0)
        GLES20.glUniform3fv(skySunDir, 1, sunDir, 0)
        GLES20.glUniform3fv(skySunCol, 1, sunCol, 0)
        GLES20.glUniform1f(skyTime, time)
        GLES20.glUniform1f(skyNight, if (isNight) 1f else 0f)

        skyMesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(skyPos)
        GLES20.glVertexAttribPointer(skyPos, 3, GLES20.GL_FLOAT, false, 12, skyMesh.vertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyMesh.vertexCount)
        GLES20.glDisableVertexAttribArray(skyPos)
        GLES20.glDepthMask(true)
    }

    // -------------------------------------------------------------------------
    // Drawing Helpers
    // -------------------------------------------------------------------------
    internal fun drawChildMesh(
        parent: FloatArray,
        mesh: MeshBuffer,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        texId: Int = textures.noneTex,
        uvScale: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        unlit: Boolean = false,
        spec: Float = 0.24f,
        metal: Float = 0.0f,
        subsurface: Float = 0.0f,
    ) {
        val m = FloatArray(16)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, py, pz)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(m, 0, parent, 0, modelMatrix, 0)
        drawMeshMatrix(mesh, m, r, g, b, 1f, unlit, spec, texId, uvScale, metal, subsurface)
    }

    internal fun drawChildBox(
        parent: FloatArray,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        unlit: Boolean = false,
        spec: Float = 0.25f,
    ) = drawChildMesh(parent, roundedBoxMesh, px, py, pz, sx, sy, sz, r, g, b, textures.carbonTex, 1.2f, unlit = unlit, spec = spec)

    internal fun drawTextured(
        mesh: MeshBuffer,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        texId: Int,
        uvScale: Float = 1f,
        alpha: Float = 1f,
        unlit: Boolean = false,
        spec: Float = 0.22f,
        metal: Float = 0.0f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMeshMatrix(mesh, modelMatrix, r, g, b, alpha, unlit, spec, texId, uvScale, metal)
    }

    internal fun drawMeshScaled(
        mesh: MeshBuffer,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        texId: Int,
        uvScale: Float = 1f,
        alpha: Float = 1f,
        unlit: Boolean = false,
        spec: Float = 0.25f,
        metal: Float = 0.0f,
    ) = drawTextured(mesh, x, y, z, sx, sy, sz, r, g, b, texId, uvScale, alpha, unlit, spec, metal)

    internal fun drawCube(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1f,
        unlit: Boolean = false,
        spec: Float = 0.18f,
    ) = drawTextured(cubeMesh, x, y, z, sx, sy, sz, r, g, b, textures.concreteTex, 1.5f, alpha, unlit, spec)

    internal fun drawCubeRot(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        r: Float, g: Float, b: Float,
        unlit: Boolean = false,
        spec: Float = 0.25f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMeshMatrix(cubeMesh, modelMatrix, r, g, b, 1f, unlit, spec, textures.metalTex, 1.4f, if (spec > 0.6f) 0.6f else 0.1f)
    }

    internal fun drawPyramid(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, spec: Float = 0.15f) =
        drawTextured(mountainMesh, x, y, z, sx, sy, sz, r, g, b, textures.rockTex, 2.0f, 1f, false, spec)

    internal fun drawCylinder(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, unlit: Boolean,
        spec: Float = 0.35f,
    ) = drawTextured(cylMesh, x, y, z, radius, height, radius, r, g, b, textures.metalTex, 2.0f, alpha, unlit, spec, 0.4f)

    internal fun drawDisc(
        x: Float, y: Float, z: Float,
        radius: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, unlit: Boolean,
        spec: Float = 0.45f,
        texId: Int = textures.noneTex,
    ) = drawTextured(discMesh, x, y, z, radius, 1f, radius, r, g, b, texId, 2.0f, alpha, unlit, spec)

    internal fun drawRing(
        x: Float, y: Float, z: Float,
        scale: Float, yawDeg: Float,
        r: Float, g: Float, b: Float,
        alpha: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale, 1f, scale)
        drawMeshMatrix(ringMesh, modelMatrix, r, g, b, alpha, true, 0f, textures.noneTex)
    }

    internal fun drawBeam(
        x: Float, y: Float, z: Float,
        radiusScale: Float, height: Float,
        tiltZDeg: Float,
        r: Float, g: Float, b: Float,
        alpha: Float,
    ) {
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, tiltZDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, radiusScale, height, radiusScale)
        drawMeshMatrix(beamMesh, modelMatrix, r, g, b, alpha, true, 0f, textures.noneTex)
        GLES20.glDepthMask(true)
    }

    private fun drawMeshMatrix(
        mesh: MeshBuffer,
        world: FloatArray,
        r: Float, g: Float, b: Float,
        alpha: Float,
        unlit: Boolean,
        spec: Float,
        texId: Int,
        uvScale: Float = 1f,
        metal: Float = 0f,
        subsurface: Float = 0f,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, world, 0)
        GLES20.glUniformMatrix4fv(sMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(sModel, 1, false, world, 0)
        GLES20.glUniform3f(sColor, r, g, b)
        GLES20.glUniform1f(sAlpha, alpha)
        GLES20.glUniform1f(sUnlit, if (unlit) 1f else 0f)
        GLES20.glUniform1f(sSpecStrength, spec)
        GLES20.glUniform1f(sMetalness, metal)
        GLES20.glUniform1f(sSubsurface, subsurface)
        GLES20.glUniform1f(sUvScale, uvScale)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)

        val strideBytes = mesh.strideFloats * 4
        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(sPos)
        GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        mesh.vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(sNorm)
        GLES20.glVertexAttribPointer(sNorm, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        mesh.vertexBuffer.position(6)
        GLES20.glEnableVertexAttribArray(sUv)
        GLES20.glVertexAttribPointer(sUv, 2, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(sPos)
        GLES20.glDisableVertexAttribArray(sNorm)
        GLES20.glDisableVertexAttribArray(sUv)
    }

    private fun applyLightingUniforms(
        lightDir: FloatArray, lightCol: FloatArray,
        skyAmb: FloatArray, groundAmb: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        rimCol: FloatArray, rimPower: Float,
        fogCol: FloatArray, fogEnd: Float,
    ) {
        GLES20.glUniform3fv(sLightDir, 1, lightDir, 0)
        GLES20.glUniform3fv(sLightCol, 1, lightCol, 0)
        GLES20.glUniform3fv(sSkyAmbient, 1, skyAmb, 0)
        GLES20.glUniform3fv(sGroundAmbient, 1, groundAmb, 0)
        GLES20.glUniform3f(sCamPos, camX, camY, camZ)
        GLES20.glUniform3fv(sRimColor, 1, rimCol, 0)
        GLES20.glUniform1f(sRimPower, rimPower)
        GLES20.glUniform3fv(sFogCol, 1, fogCol, 0)
        GLES20.glUniform1f(sFogEnd, fogEnd)
    }

    private fun createProgram(vertSrc: String, fragSrc: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, v)
            GLES20.glAttachShader(prog, f)
            GLES20.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, src: String): Int =
        GLES20.glCreateShader(type).also { sh ->
            GLES20.glShaderSource(sh, src)
            GLES20.glCompileShader(sh)
        }

    companion object {
        private const val SOLID_VERT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform float uUvScale;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            varying float vDist;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vec4 clip = uMvp * vec4(aPos, 1.0);
                gl_Position = clip;
                vNormal = mat3(uModel) * aNormal;
                vUv = aUv * uUvScale;
                vDist = clip.z;
            }
        """

        // Physically-inspired PBR shader with texture sampling, metallic Fresnel,
        // skin subsurface wrap lighting, and ACES filmic tone mapping.
        private const val SOLID_FRAG = """
            precision mediump float;
            uniform vec3 uColor;
            uniform float uAlpha;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uCamPos;
            uniform float uSpecStrength;
            uniform float uMetalness;
            uniform float uSubsurface;
            uniform vec3 uRimColor;
            uniform float uRimPower;
            uniform vec3 uFogColor;
            uniform float uFogEnd;
            uniform float uUnlit;
            uniform sampler2D uTex;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            varying float vDist;

            vec3 acesFilm(vec3 x) {
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                vec3 texSample = texture2D(uTex, vUv).rgb;
                vec3 albedo = uColor * texSample;
                vec3 lit;
                if (uUnlit > 0.5) {
                    lit = albedo;
                } else {
                    vec3 N = normalize(vNormal);
                    vec3 L = normalize(uLightDir);
                    vec3 V = normalize(uCamPos - vWorldPos);
                    vec3 H = normalize(L + V);
                    float hemi = N.y * 0.5 + 0.5;
                    vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                    float rawDot = dot(N, L);
                    float ndl = max(rawDot, 0.0);
                    float wrapAmt = mix(0.18, 0.52, uSubsurface);
                    float wrap = max((rawDot + wrapAmt) / (1.0 + wrapAmt), 0.0) * (0.14 + 0.24 * uSubsurface);
                    vec3 sssTint = mix(vec3(1.0), vec3(1.0, 0.56, 0.42), uSubsurface * (1.0 - ndl) * 0.45);
                    // Micro-detail roughness modulation from texture luminance
                    float texLum = dot(texSample, vec3(0.299, 0.587, 0.114));
                    float effSpec = uSpecStrength * mix(0.75, 1.25, texLum);
                    float specExp = mix(12.0, 72.0, clamp(effSpec, 0.0, 1.0));
                    vec3 specTint = mix(vec3(1.0), albedo * 1.25, uMetalness);
                    float spec = pow(max(dot(N, H), 0.0), specExp) * effSpec * 0.78;
                    float ndv = max(dot(N, V), 0.0);
                    float fresnel = pow(1.0 - ndv, 3.8) * uRimPower * (0.28 + 0.72 * hemi);
                    vec3 diffuseCol = albedo * (1.0 - uMetalness * 0.65);
                    lit = diffuseCol * (ambient + (ndl * 0.92 + wrap) * uLightColor * sssTint)
                        + uLightColor * specTint * spec
                        + uRimColor * fresnel * (0.28 + 0.25 * uMetalness);
                    lit = acesFilm(lit * 1.08);
                }
                float fogF = clamp((vDist - 22.0) / max(uFogEnd - 22.0, 1.0), 0.0, 1.0);
                gl_FragColor = vec4(mix(lit, uFogColor, fogF * 0.88), uAlpha);
            }
        """

        private const val TERRAIN_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aUv;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vUv;
            varying float vDist;
            void main() {
                vec4 clip = uMvp * vec4(aPos, 1.0);
                gl_Position = clip;
                vNormal = aNormal;
                vColor = aColor;
                vUv = aUv;
                vDist = clip.z;
            }
        """

        private const val TERRAIN_FRAG = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uFogColor;
            uniform float uFogEnd;
            uniform sampler2D uTex;
            uniform sampler2D uDetailTex;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vUv;
            varying float vDist;

            vec3 acesFilm(vec3 x) {
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                float slope = clamp((1.0 - N.y) * 3.8, 0.0, 1.0);
                vec3 baseT = texture2D(uTex, vUv).rgb;
                vec3 rockT = texture2D(uDetailTex, vUv * 0.65).rgb;
                vec3 detail = mix(baseT, rockT, slope);
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                float ndl = max(dot(N, L), 0.0);
                float wrap = max((dot(N, L) + 0.28) / 1.28, 0.0) * 0.16;
                vec3 lit = (vColor * detail) * (ambient + (ndl * 0.90 + wrap) * uLightColor);
                lit = acesFilm(lit * 1.06);
                float fogF = clamp((vDist - 28.0) / max(uFogEnd - 28.0, 1.0), 0.0, 1.0);
                gl_FragColor = vec4(mix(lit, uFogColor, fogF * 0.92), 1.0);
            }
        """

        private const val SKY_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val SKY_FRAG = """
            precision mediump float;
            uniform vec3 uSkyTop;
            uniform vec3 uSkyMid;
            uniform vec3 uSkyHorizon;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uTime;
            uniform float uIsNight;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 1.15 + 0.06, 0.0, 1.0);
                vec3 sky = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.32, h));
                sky = mix(sky, uSkyTop, smoothstep(0.26, 0.90, h));

                // Multi-layer soft volumetric clouds
                vec2 cuv = d.xz / max(d.y + 0.22, 0.18);
                float c1 = sin(cuv.x * 1.9 + uTime * 0.12) * cos(cuv.y * 1.6 - uTime * 0.08);
                float c2 = 0.55 * sin((cuv.x * 3.7 - cuv.y * 2.9) + uTime * 0.18);
                float c3 = 0.28 * cos((cuv.x * 7.1 + cuv.y * 5.8) - uTime * 0.14);
                float cloudMask = smoothstep(0.06, 0.30, h) * (1.0 - smoothstep(0.58, 0.95, h));
                float cloudA = smoothstep(0.28, 1.15, c1 + c2 + c3) * cloudMask * (uIsNight > 0.5 ? 0.18 : 0.42);
                vec3 cloudShade = mix(uSkyHorizon * 0.85, uSunColor * 0.95 + vec3(0.08), 0.55);
                sky = mix(sky, cloudShade, cloudA);

                // Sun / Moon disc + realistic Mie atmospheric scattering halo
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                float mie = pow(sunDot, 6.0) * (uIsNight > 0.5 ? 0.16 : 0.30);
                float halo = pow(sunDot, 24.0) * (uIsNight > 0.5 ? 0.22 : 0.44);
                float disc = smoothstep(0.9968, 0.9990, sunDot);
                sky += uSunColor * (mie + halo + disc * 1.15);

                if (uIsNight > 0.5 && h > 0.18) {
                    float star = fract(sin(dot(floor(d * 72.0), vec3(12.9898, 78.233, 37.719))) * 43758.5453);
                    float twinkle = 0.65 + 0.35 * sin(uTime * 2.8 + star * 40.0);
                    if (star > 0.988) {
                        sky += vec3(0.86, 0.90, 0.98) * twinkle * smoothstep(0.18, 0.55, h);
                    }
                }
                gl_FragColor = vec4(sky, 1.0);
            }
        """
    }
}
