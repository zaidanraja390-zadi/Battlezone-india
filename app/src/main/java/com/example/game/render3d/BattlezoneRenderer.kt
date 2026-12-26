package com.example.game.render3d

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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class BattlezoneRenderer(
    private val engine: GameEngine,
    private val lobbyMode: Boolean = false,
) : GLSurfaceView.Renderer {

    @Volatile var lobbyYawDeg: Float = 20f
    @Volatile var lobbyVictoryPose: Boolean = false
    @Volatile var lobbyPoseIndex: Int = 0
    @Volatile var lobbyMapId: BattleMapId = BattleMapId.KAVERI_VALLEY
    @Volatile var lobbyTimeOfDay: TimeOfDay = TimeOfDay.DAY

    private var solidProgram = 0
    private var terrainProgram = 0
    private var skyProgram = 0

    // Solid PBR-lite shader handles
    private var sMvp = 0
    private var sModel = 0
    private var sColor = 0
    private var sAlpha = 0
    private var sLightDir = 0
    private var sLightCol = 0
    private var sSkyAmbient = 0
    private var sGroundAmbient = 0
    private var sCamPos = 0
    private var sSpecStrength = 0
    private var sRimColor = 0
    private var sRimPower = 0
    private var sFogCol = 0
    private var sFogEnd = 0
    private var sUnlit = 0
    private var sPos = 0
    private var sNorm = 0

    // Terrain shader handles
    private var tMvp = 0
    private var tLightDir = 0
    private var tLightCol = 0
    private var tSkyAmbient = 0
    private var tGroundAmbient = 0
    private var tFogCol = 0
    private var tFogEnd = 0
    private var tPos = 0
    private var tNorm = 0
    private var tCol = 0

    // Sky Dome shader handles
    private var skyMvp = 0
    private var skyTop = 0
    private var skyMid = 0
    private var skyHorizon = 0
    private var skySunDir = 0
    private var skySunCol = 0
    private var skyTime = 0
    private var skyNight = 0
    private var skyPos = 0

    private lateinit var cubeMesh: MeshBuffer
    private lateinit var pyramidMesh: MeshBuffer
    private lateinit var coneMesh: MeshBuffer
    private lateinit var cylMesh: MeshBuffer
    private lateinit var discMesh: MeshBuffer
    private lateinit var ringMesh: MeshBuffer
    private lateinit var beamMesh: MeshBuffer
    private lateinit var skyMesh: MeshBuffer
    private var terrainMesh: ColoredMeshBuffer? = null
    private var builtTerrainMap: BattleMapId? = null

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
        sRimColor = GLES20.glGetUniformLocation(solidProgram, "uRimColor")
        sRimPower = GLES20.glGetUniformLocation(solidProgram, "uRimPower")
        sFogCol = GLES20.glGetUniformLocation(solidProgram, "uFogColor")
        sFogEnd = GLES20.glGetUniformLocation(solidProgram, "uFogEnd")
        sUnlit = GLES20.glGetUniformLocation(solidProgram, "uUnlit")
        sPos = GLES20.glGetAttribLocation(solidProgram, "aPos")
        sNorm = GLES20.glGetAttribLocation(solidProgram, "aNormal")

        terrainProgram = createProgram(TERRAIN_VERT, TERRAIN_FRAG)
        tMvp = GLES20.glGetUniformLocation(terrainProgram, "uMvp")
        tLightDir = GLES20.glGetUniformLocation(terrainProgram, "uLightDir")
        tLightCol = GLES20.glGetUniformLocation(terrainProgram, "uLightColor")
        tSkyAmbient = GLES20.glGetUniformLocation(terrainProgram, "uSkyAmbient")
        tGroundAmbient = GLES20.glGetUniformLocation(terrainProgram, "uGroundAmbient")
        tFogCol = GLES20.glGetUniformLocation(terrainProgram, "uFogColor")
        tFogEnd = GLES20.glGetUniformLocation(terrainProgram, "uFogEnd")
        tPos = GLES20.glGetAttribLocation(terrainProgram, "aPos")
        tNorm = GLES20.glGetAttribLocation(terrainProgram, "aNormal")
        tCol = GLES20.glGetAttribLocation(terrainProgram, "aColor")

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

        cubeMesh = MeshBuilder.buildUnitCube()
        pyramidMesh = MeshBuilder.buildPyramid()
        coneMesh = MeshBuilder.buildCone(14)
        cylMesh = MeshBuilder.buildOpenCylinder(36)
        discMesh = MeshBuilder.buildDisc(28)
        ringMesh = MeshBuilder.buildRing(1.78f, 2.02f, 44)
        beamMesh = MeshBuilder.buildBeamCone(0.14f, 1.35f, 20)
        skyMesh = MeshBuilder.buildSkySphere(14, 24)
        builtTerrainMap = null
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        if (lobbyMode) {
            renderLobbyShowcase(dt)
        } else {
            engine.step(dt)
            renderGameplay()
        }
    }

    private fun renderLobbyShowcase(dt: Float) {
        lobbyAnimPhase += dt * 1.35f
        val mapId = lobbyMapId
        val isNight = lobbyTimeOfDay == TimeOfDay.NIGHT
        val fog = if (isNight) mapId.fogNightRgb else mapId.fogDayRgb

        GLES20.glClearColor(fog[0], fog[1], fog[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Subtle cinematic camera orbit sway
        val camX = sin(lobbyAnimPhase * 0.28f) * 0.42f
        val camY = 1.92f + sin(lobbyAnimPhase * 0.42f) * 0.08f
        val camZ = 4.65f + cos(lobbyAnimPhase * 0.24f) * 0.16f

        Matrix.perspectiveM(projMatrix, 0, 42f, aspectRatio, 0.35f, 140f)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.18f, -0.2f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunDir = if (isNight) floatArrayOf(-0.35f, 0.42f, -0.82f) else floatArrayOf(0.32f, 0.28f, -0.90f)
        drawSkyDome(mapId, isNight, sunDir, camX, camY, camZ, lobbyAnimPhase * 0.55f)

        val lightDir = if (isNight) floatArrayOf(0.45f, 0.72f, 0.52f) else floatArrayOf(0.62f, 0.76f, 0.48f)
        val lightCol = if (isNight) {
            floatArrayOf(0.70f, 0.84f, 1.0f)
        } else {
            when (mapId) {
                BattleMapId.THAR_OUTPOST -> floatArrayOf(1.0f, 0.84f, 0.62f)
                BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.92f, 0.96f, 1.0f)
                BattleMapId.KAVERI_VALLEY -> floatArrayOf(1.0f, 0.92f, 0.78f)
            }
        }
        val skyAmb = if (isNight) floatArrayOf(0.20f, 0.28f, 0.46f) else floatArrayOf(0.44f, 0.50f, 0.60f)
        val groundAmb = if (isNight) floatArrayOf(0.16f, 0.12f, 0.14f) else floatArrayOf(0.32f, 0.24f, 0.18f)
        val rimCol = when (mapId) {
            BattleMapId.THAR_OUTPOST -> floatArrayOf(1.0f, 0.62f, 0.22f)
            BattleMapId.HIMALAYAN_NIGHT -> floatArrayOf(0.24f, 0.86f, 1.0f)
            BattleMapId.KAVERI_VALLEY -> floatArrayOf(1.0f, 0.60f, 0.28f)
        }

        GLES20.glUseProgram(solidProgram)
        applyLightingUniforms(
            lightDir = lightDir,
            lightCol = lightCol,
            skyAmb = skyAmb,
            groundAmb = groundAmb,
            camX = camX, camY = camY, camZ = camZ,
            rimCol = rimCol,
            rimPower = if (isNight) 0.95f else 0.70f,
            fogCol = fog,
            fogEnd = 42f,
        )

        LobbyEnvironmentDrawer.draw(this, mapId, lobbyTimeOfDay, lobbyAnimPhase)

        // Heroic detailed 3D operative with selectable emote/pose
        val cust = engine.profileManager.profile.value.customization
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
            x = 0f,
            y = 0.02f,
            z = 0f,
            yawDeg = lobbyYawDeg,
            cust = cust,
            pose = pose,
            muzzleFlash = 0f,
            hitFlash = 0f,
            isAllyTint = false,
        )
    }

    private fun renderGameplay() {
        val mapId = engine.mapManager.activeMap
        val isNight = engine.activeTimeOfDay == TimeOfDay.NIGHT
        val quality = engine.settingsManager.settings.value.graphicsQuality
        val fog = if (isNight) mapId.fogNightRgb else mapId.fogDayRgb
        val fogEnd = quality.drawDistance

        if (builtTerrainMap != mapId) {
            terrainMesh = MeshBuilder.buildTerrainMesh(
                engine.mapManager,
                gridRes = if (quality == GraphicsQuality.LOW) 34 else 48,
            )
            builtTerrainMap = mapId
        }

        GLES20.glClearColor(fog[0], fog[1], fog[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val cam = engine.cameraController
        Matrix.perspectiveM(projMatrix, 0, cam.currentFov, aspectRatio, 0.4f, fogEnd + 65f)
        Matrix.setLookAtM(viewMatrix, 0, cam.eyeX, cam.eyeY, cam.eyeZ, cam.lookX, cam.lookY, cam.lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val t = engine.matchTimeForRender
        val lightDir = if (isNight) floatArrayOf(-0.42f, 0.78f, 0.36f) else floatArrayOf(0.58f, 0.76f, 0.44f)
        drawSkyDome(mapId, isNight, lightDir, cam.eyeX, cam.eyeY, cam.eyeZ, t * 0.3f)

        val lightCol = if (isNight) floatArrayOf(0.62f, 0.76f, 1.0f) else floatArrayOf(1.0f, 0.92f, 0.78f)
        val skyAmb = if (isNight) floatArrayOf(0.22f, 0.30f, 0.48f) else floatArrayOf(0.46f, 0.52f, 0.62f)
        val groundAmb = if (isNight) floatArrayOf(0.14f, 0.14f, 0.18f) else floatArrayOf(0.32f, 0.26f, 0.20f)
        val rimCol = if (isNight) floatArrayOf(0.22f, 0.78f, 1.0f) else floatArrayOf(1.0f, 0.80f, 0.52f)

        // 1. Sculpted Terrain Heightfield
        terrainMesh?.let { tm ->
            GLES20.glUseProgram(terrainProgram)
            GLES20.glUniformMatrix4fv(tMvp, 1, false, vpMatrix, 0)
            GLES20.glUniform3fv(tLightDir, 1, lightDir, 0)
            GLES20.glUniform3fv(tLightCol, 1, lightCol, 0)
            GLES20.glUniform3fv(tSkyAmbient, 1, skyAmb, 0)
            GLES20.glUniform3fv(tGroundAmbient, 1, groundAmb, 0)
            GLES20.glUniform3fv(tFogCol, 1, fog, 0)
            GLES20.glUniform1f(tFogEnd, fogEnd)

            tm.vertexBuffer.position(0)
            GLES20.glEnableVertexAttribArray(tPos)
            GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 36, tm.vertexBuffer)
            tm.vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(tNorm)
            GLES20.glVertexAttribPointer(tNorm, 3, GLES20.GL_FLOAT, false, 36, tm.vertexBuffer)
            tm.vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(tCol)
            GLES20.glVertexAttribPointer(tCol, 3, GLES20.GL_FLOAT, false, 36, tm.vertexBuffer)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, tm.vertexCount)
            GLES20.glDisableVertexAttribArray(tPos)
            GLES20.glDisableVertexAttribArray(tNorm)
            GLES20.glDisableVertexAttribArray(tCol)
        }

        // Switch to Solid PBR-lite program
        GLES20.glUseProgram(solidProgram)
        applyLightingUniforms(
            lightDir, lightCol, skyAmb, groundAmb,
            cam.eyeX, cam.eyeY, cam.eyeZ,
            rimCol, if (isNight) 0.65f else 0.40f,
            fog, fogEnd,
        )

        synchronized(engine.stateLock) {
            // 2. Animated shimmering river water plane on Kaveri/Thar
            if (mapId != BattleMapId.HIMALAYAN_NIGHT) {
                val shimmer = 0.04f * sin(t * 2.2f)
                drawCube(
                    0f, engine.mapManager.waterLevelY - 0.1f, 0f,
                    52f, 0.18f, mapId.terrainSize,
                    mapId.waterRgb[0] + shimmer, mapId.waterRgb[1] + shimmer, mapId.waterRgb[2],
                    alpha = 0.80f, spec = 0.90f,
                )
                for (i in 0 until 6) {
                    val rz = ((i * 26f + t * 2.8f) % 130f) - 65f
                    drawCube(
                        sin(i * 1.7f) * 14f, engine.mapManager.waterLevelY + 0.02f, rz,
                        6.5f, 0.04f, 0.5f,
                        0.68f, 0.90f, 1.0f, alpha = 0.28f, unlit = true,
                    )
                }
            }

            // 3. Enriched World Obstacles & Landmarks
            val px = engine.playerController.x
            val pz = engine.playerController.z
            val maxDraw = fogEnd + 18f
            for (ob in engine.mapManager.obstacles) {
                if (hypot(ob.x - px, ob.z - pz) > maxDraw) continue
                when (ob.kind) {
                    "house" -> {
                        // Stone foundation plinth
                        drawCube(ob.x, ob.y + 0.25f, ob.z, ob.halfW * 2.08f, 0.5f, ob.halfD * 2.08f, 0.24f, 0.23f, 0.22f)
                        drawCube(ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                        // Pitched roof with eave overhang + ridge cap + rooftop tank/chimney
                        drawPyramid(ob.x, ob.y + ob.height, ob.z, ob.halfW * 2.34f, 2.2f, ob.halfD * 2.34f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], spec = 0.35f)
                        drawCube(ob.x, ob.y + ob.height + 0.06f, ob.z, ob.halfW * 2.36f, 0.16f, ob.halfD * 2.36f, ob.roofRgb[0] * 0.72f, ob.roofRgb[1] * 0.72f, ob.roofRgb[2] * 0.72f)
                        drawCube(ob.x + ob.halfW * 0.45f, ob.y + ob.height + 1.3f, ob.z - ob.halfD * 0.35f, 0.8f, 0.9f, 0.8f, 0.26f, 0.30f, 0.36f, spec = 0.5f)
                        // Recessed door frame + small awning
                        drawCube(ob.x, ob.y + 1.15f, ob.z + ob.halfD + 0.04f, 1.55f, 2.3f, 0.14f, 0.14f, 0.12f, 0.10f)
                        drawCube(ob.x, ob.y + 1.05f, ob.z + ob.halfD + 0.08f, 1.25f, 2.0f, 0.10f, 0.26f, 0.18f, 0.12f)
                        drawCube(ob.x, ob.y + 2.35f, ob.z + ob.halfD + 0.38f, 1.95f, 0.14f, 0.76f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                        // Framed windows glowing warmly at night
                        val wc = if (isNight) floatArrayOf(1f, 0.78f, 0.30f) else floatArrayOf(0.22f, 0.36f, 0.50f)
                        for (wx in floatArrayOf(-1.9f, 1.9f)) {
                            drawCube(ob.x + wx, ob.y + 2.45f, ob.z + ob.halfD + 0.04f, 1.12f, 1.02f, 0.10f, 0.16f, 0.14f, 0.12f)
                            drawCube(ob.x + wx, ob.y + 2.45f, ob.z + ob.halfD + 0.08f, 0.88f, 0.78f, 0.06f, wc[0], wc[1], wc[2], 1f, isNight, spec = 0.85f)
                            drawCube(ob.x + wx, ob.y + 1.92f, ob.z + ob.halfD + 0.14f, 1.24f, 0.12f, 0.24f, 0.34f, 0.32f, 0.30f)
                        }
                    }
                    "warehouse" -> {
                        drawCube(ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                        // Steel vertical ribbing pillars along front
                        for (i in -2..2) {
                            drawCube(ob.x + i * (ob.halfW * 0.44f), ob.y + ob.height * 0.5f, ob.z + ob.halfD + 0.05f, 0.32f, ob.height, 0.18f, ob.roofRgb[0] * 0.85f, ob.roofRgb[1] * 0.85f, ob.roofRgb[2] * 0.85f, spec = 0.6f)
                        }
                        // Corrugated roof cap + safety strip
                        drawCube(ob.x, ob.y + ob.height + 0.38f, ob.z, ob.halfW * 2.12f, 0.76f, ob.halfD * 2.12f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], spec = 0.55f)
                        drawCube(ob.x, ob.y + ob.height - 0.12f, ob.z + ob.halfD + 0.1f, ob.halfW * 2.02f, 0.24f, 0.12f, 1.0f, 0.52f, 0.12f, 1f, isNight)
                        // Loading bay + angled awning + cargo crates
                        drawCube(ob.x, ob.y + 1.75f, ob.z + ob.halfD + 0.06f, 4.0f, 3.5f, 0.12f, 0.10f, 0.12f, 0.16f)
                        drawCube(ob.x, ob.y + 3.65f, ob.z + ob.halfD + 0.55f, 4.6f, 0.20f, 1.2f, 0.28f, 0.30f, 0.34f, spec = 0.6f)
                        drawCube(ob.x + ob.halfW * 0.62f, ob.y + 0.65f, ob.z + ob.halfD + 0.9f, 1.3f, 1.3f, 1.3f, 0.52f, 0.34f, 0.18f)
                        if (isNight) {
                            drawCube(ob.x, ob.y + 3.85f, ob.z + ob.halfD + 1.0f, 1.1f, 0.16f, 0.16f, 1.0f, 0.72f, 0.26f, 1f, true)
                        }
                    }
                    "tower" -> {
                        val lx = ob.halfW * 0.75f; val lz = ob.halfD * 0.75f
                        // 4 corner steel legs + mid horizontal cross-braces
                        for (sx in floatArrayOf(-1f, 1f)) {
                            for (sz in floatArrayOf(-1f, 1f)) {
                                drawCube(ob.x + sx * lx, ob.y + ob.height * 0.5f, ob.z + sz * lz, 0.38f, ob.height, 0.38f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], spec = 0.55f)
                            }
                        }
                        drawCube(ob.x, ob.y + ob.height * 0.35f, ob.z, ob.halfW * 1.6f, 0.24f, ob.halfD * 1.6f, ob.colorRgb[0] * 0.8f, ob.colorRgb[1] * 0.8f, ob.colorRgb[2] * 0.8f)
                        drawCube(ob.x, ob.y + ob.height * 0.70f, ob.z, ob.halfW * 1.6f, 0.24f, ob.halfD * 1.6f, ob.colorRgb[0] * 0.8f, ob.colorRgb[1] * 0.8f, ob.colorRgb[2] * 0.8f)
                        // Elevated catwalk cabin + glowing slit window
                        drawCube(ob.x, ob.y + ob.height, ob.z, ob.halfW * 2.5f, 1.4f, ob.halfD * 2.5f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], spec = 0.55f)
                        if (isNight) {
                            drawCube(ob.x, ob.y + ob.height + 0.1f, ob.z + ob.halfD * 1.28f, ob.halfW * 1.5f, 0.32f, 0.08f, 1f, 0.76f, 0.30f, 1f, true)
                        }
                        // Rotating radar dish + pulsing red warning beacon
                        drawCubeRot(ob.x, ob.y + ob.height + 1.35f, ob.z, 2.8f, 0.62f, 0.22f, t * 54f, 0.72f, 0.78f, 0.86f, spec = 0.85f)
                        val beaconOn = sin(t * 5.2f + ob.x) > 0f
                        drawCube(ob.x, ob.y + ob.height + 2.0f, ob.z, 0.42f, 0.42f, 0.42f, 1f, if (beaconOn) 0.22f else 0.08f, 0.10f, 1f, beaconOn)
                    }
                    "bridge" -> {
                        drawCube(ob.x, ob.y, ob.z, ob.halfW * 2f, ob.height * 2f, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                        drawCube(ob.x, ob.y + 0.9f, ob.z - ob.halfD + 0.18f, ob.halfW * 2f, 0.9f, 0.32f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                        drawCube(ob.x, ob.y + 0.9f, ob.z + ob.halfD - 0.18f, ob.halfW * 2f, 0.9f, 0.32f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                        // Support piers & glowing side bollards at night
                        for (pxOff in floatArrayOf(-ob.halfW * 0.62f, 0f, ob.halfW * 0.62f)) {
                            drawCube(ob.x + pxOff, ob.y - 2.2f, ob.z, 1.3f, 4.2f, ob.halfD * 1.9f, ob.colorRgb[0] * 0.75f, ob.colorRgb[1] * 0.75f, ob.colorRgb[2] * 0.75f)
                            if (isNight) {
                                drawCube(ob.x + pxOff, ob.y + 1.55f, ob.z - ob.halfD + 0.18f, 0.28f, 0.35f, 0.28f, 1f, 0.72f, 0.24f, 1f, true)
                                drawCube(ob.x + pxOff, ob.y + 1.55f, ob.z + ob.halfD - 0.18f, 0.28f, 0.35f, 0.28f, 1f, 0.72f, 0.24f, 1f, true)
                            }
                        }
                    }
                    "tree" -> {
                        if (mapId == BattleMapId.THAR_OUTPOST) {
                            // Stylized desert palm
                            drawCube(ob.x, ob.y + 1.9f, ob.z, 0.52f, 3.8f, 0.52f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                            drawCube(ob.x, ob.y + 3.9f, ob.z, 3.6f, 0.28f, 0.75f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                            drawCube(ob.x, ob.y + 3.9f, ob.z, 0.75f, 0.28f, 3.6f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                            drawCubeRot(ob.x, ob.y + 4.1f, ob.z, 3.1f, 0.25f, 0.65f, 45f, ob.colorRgb[0] * 1.15f, ob.colorRgb[1] * 1.15f, ob.colorRgb[2])
                            drawCubeRot(ob.x, ob.y + 4.1f, ob.z, 3.1f, 0.25f, 0.65f, -45f, ob.colorRgb[0] * 1.15f, ob.colorRgb[1] * 1.15f, ob.colorRgb[2])
                        } else {
                            // 3-tier sculpted pine (snow-tipped on Himalayan Ridge)
                            drawCube(ob.x, ob.y + 1.4f, ob.z, 0.6f, 2.8f, 0.6f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                            drawCone(ob.x, ob.y + 1.7f, ob.z, 3.9f, 3.0f, 3.9f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                            drawCone(ob.x, ob.y + 3.2f, ob.z, 2.9f, 2.6f, 2.9f, ob.colorRgb[0] * 1.12f, ob.colorRgb[1] * 1.12f, ob.colorRgb[2] * 1.08f)
                            val tipRgb = if (mapId == BattleMapId.HIMALAYAN_NIGHT) floatArrayOf(0.80f, 0.88f, 0.96f) else floatArrayOf(ob.colorRgb[0] * 1.25f, ob.colorRgb[1] * 1.25f, ob.colorRgb[2] * 1.15f)
                            drawCone(ob.x, ob.y + 4.6f, ob.z, 1.9f, 2.1f, 1.9f, tipRgb[0], tipRgb[1], tipRgb[2])
                        }
                    }
                    "rock" -> {
                        drawCube(ob.x, ob.y + ob.height * 0.42f, ob.z, ob.halfW * 1.9f, ob.height * 0.85f, ob.halfD * 1.9f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                        drawPyramid(ob.x + ob.halfW * 0.2f, ob.y + ob.height * 0.72f, ob.z, ob.halfW * 1.4f, ob.height * 0.55f, ob.halfD * 1.4f, ob.colorRgb[0] * 1.12f, ob.colorRgb[1] * 1.12f, ob.colorRgb[2] * 1.14f)
                    }
                    "target" -> {
                        val flash = ob.hitFlash
                        val r = (ob.colorRgb[0] + flash * 0.5f).coerceAtMost(1f)
                        val g = (ob.colorRgb[1] + flash * 0.5f).coerceAtMost(1f)
                        val b = (ob.colorRgb[2] + flash * 0.5f).coerceAtMost(1f)
                        drawCube(ob.x, ob.y + 0.7f, ob.z, 0.25f, 1.4f, 0.25f, 0.25f, 0.25f, 0.28f)
                        drawCube(ob.x, ob.y + 1.55f, ob.z, ob.halfW * 1.8f, 1.25f, 0.22f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2])
                        drawCube(ob.x, ob.y + 1.55f, ob.z + 0.14f, 0.8f, 0.8f, 0.12f, r, g, b, 1f, flash > 0.1f)
                    }
                    "energy_wall" -> {
                        drawCube(ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2], alpha = 0.64f, unlit = true)
                        drawCube(ob.x, ob.y + ob.height + 0.08f, ob.z, ob.halfW * 2.08f, 0.18f, ob.halfD * 2.12f, ob.roofRgb[0], ob.roofRgb[1], ob.roofRgb[2], alpha = 0.96f, unlit = true)
                        drawCube(ob.x, ob.y + 0.14f, ob.z, ob.halfW * 2.08f, 0.28f, ob.halfD * 2.12f, 0.10f, 0.22f, 0.36f, spec = 0.7f)
                        // Side emitter pylons
                        drawCube(ob.x - ob.halfW, ob.y + ob.height * 0.5f, ob.z, 0.22f, ob.height + 0.2f, 0.28f, 0.14f, 0.26f, 0.42f, spec = 0.8f)
                        drawCube(ob.x + ob.halfW, ob.y + ob.height * 0.5f, ob.z, 0.22f, ob.height + 0.2f, 0.28f, 0.14f, 0.26f, 0.42f, spec = 0.8f)
                    }
                    else -> {
                        drawCube(ob.x, ob.y + ob.height * 0.5f, ob.z, ob.halfW * 2f, ob.height, ob.halfD * 2f, ob.colorRgb[0], ob.colorRgb[1], ob.colorRgb[2])
                    }
                }
            }

            // 4. Floating rotating glowing loot crates with vertical light beacons
            for (loot in engine.mapManager.lootSpawns) {
                if (loot.collected) continue
                if (hypot(loot.x - px, loot.z - pz) > 85f) continue
                val bob = sin(t * 3.0f + loot.id) * 0.16f
                val lc = when (loot.type) {
                    EquipmentType.MEDKIT -> floatArrayOf(0.18f, 0.92f, 0.42f)
                    EquipmentType.SHIELD -> floatArrayOf(0.0f, 0.72f, 1.0f)
                    EquipmentType.ENERGY -> floatArrayOf(1.0f, 0.82f, 0.16f)
                    EquipmentType.WEAPON -> floatArrayOf(1.0f, 0.42f, 0.10f)
                    EquipmentType.HELMET, EquipmentType.VEST -> floatArrayOf(0.62f, 0.42f, 1.0f)
                    else -> floatArrayOf(0.95f, 0.96f, 1.0f)
                }
                drawDisc(loot.x, loot.y - 0.52f, loot.z, 0.82f, lc[0], lc[1], lc[2], 0.40f, true)
                drawCubeRot(loot.x, loot.y + bob, loot.z, 0.68f, 0.52f, 0.68f, t * 65f + loot.id * 22f, lc[0], lc[1], lc[2], unlit = true)
                val beamHeight = if (loot.type == EquipmentType.WEAPON || loot.type == EquipmentType.VEST) 6.5f else 3.8f
                drawCube(loot.x, loot.y + beamHeight * 0.5f, loot.z, 0.14f, beamHeight, 0.14f, lc[0], lc[1], lc[2], 0.28f, true)
            }

            // 4b. Red-Smoke Supply Airdrop Crate
            if (engine.supplyDropActive) {
                val ax = engine.supplyDropX
                val ay = engine.supplyDropY
                val az = engine.supplyDropZ
                drawCube(ax, ay + 0.9f, az, 1.8f, 1.8f, 1.8f, 0.95f, 0.18f, 0.16f, spec = 0.55f)
                drawCube(ax, ay + 0.9f, az, 1.92f, 0.32f, 1.92f, 1.0f, 0.82f, 0.16f, 1f, true)
                drawCube(ax, ay + 20f, az, 0.42f, 38f, 0.42f, 1.0f, 0.18f, 0.14f, 0.36f, true)
                if (!engine.supplyDropLanded) {
                    drawCube(ax, ay + 5.6f, az, 4.4f, 0.65f, 2.4f, 1.0f, 0.96f, 0.92f, 0.95f, true)
                    drawCube(ax - 1.5f, ay + 3.4f, az, 0.08f, 4.2f, 0.08f, 0.9f, 0.9f, 0.9f, 0.7f, true)
                    drawCube(ax + 1.5f, ay + 3.4f, az, 0.08f, 4.2f, 0.08f, 0.9f, 0.9f, 0.9f, 0.7f, true)
                }
            }

            // 5. High-Detail Local Player 3D Character (+ Parachute Canopy during sky-drop!)
            val pc = engine.playerController
            val cust = engine.profileManager.profile.value.customization
            val pPose = AnimationManager.computePose(
                animPhase = pc.animPhase,
                moveSpeedRatio = pc.moveSpeedRatio,
                isSprinting = pc.isSprinting,
                isCrouching = pc.isCrouching,
                isGrounded = pc.isGrounded,
                isAiming = pc.isAiming,
                recoilKick = pc.recoilKick,
            )
            drawDisc(pc.x, engine.mapManager.groundHeightAt(pc.x, pc.z) + 0.04f, pc.z, 0.66f, 0f, 0f, 0f, 0.44f, true)
            CharacterMeshDrawer.draw(this, pc.x, pc.y, pc.z, pc.yawDeg, cust, pPose, pc.muzzleFlashTimer, 0f, false)
            if (pc.isParachuting) {
                val sway = sin(t * 2.8f) * 0.16f
                drawCube(pc.x + sway, pc.y + 4.3f, pc.z, 4.6f, 0.48f, 2.2f, 1.0f, 0.37f, 0.10f, 0.96f, true)
                drawCube(pc.x + sway, pc.y + 4.4f, pc.z, 1.6f, 0.50f, 2.25f, 0.0f, 0.76f, 1.0f, 0.96f, true)
                drawCube(pc.x - 1.4f + sway * 0.5f, pc.y + 2.9f, pc.z, 0.07f, 2.9f, 0.07f, 0.92f, 0.92f, 0.95f, 0.8f, true)
                drawCube(pc.x + 1.4f + sway * 0.5f, pc.y + 2.9f, pc.z, 0.07f, 2.9f, 0.07f, 0.92f, 0.92f, 0.95f, 0.8f, true)
            }

            // 6. AI Combatants (Allies & Enemies)
            for (bot in engine.bots) {
                if (!bot.alive) continue
                if (hypot(bot.x - px, bot.z - pz) > maxDraw) continue
                val bCust = CharacterCustomization(
                    characterId = "aarav",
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
                    isAiming = bot.muzzleFlash > 0f,
                    recoilKick = bot.recoilKick,
                )
                drawDisc(bot.x, bot.y + 0.04f, bot.z, 0.62f, 0f, 0f, 0f, 0.40f, true)
                CharacterMeshDrawer.draw(this, bot.x, bot.y, bot.z, bot.yawDeg, bCust, bPose, bot.muzzleFlash, bot.hitFlash, bot.isAlly)
                val barColor = if (bot.isAlly) floatArrayOf(0.15f, 0.92f, 0.45f) else floatArrayOf(1f, 0.22f, 0.22f)
                val ratio = (bot.health / 100f).coerceIn(0f, 1f)
                drawCube(bot.x, bot.y + 2.42f, bot.z, 0.95f * ratio, 0.11f, 0.08f, barColor[0], barColor[1], barColor[2], 0.95f, true)
                if (!bot.isAlly) {
                    drawCubeRot(bot.x, bot.y + 2.80f + sin(t * 5f + bot.id) * 0.07f, bot.z, 0.28f, 0.28f, 0.28f, t * 90f, 1f, 0.20f, 0.16f, true)
                }
            }

            // 7. Translucent Electric-Blue Shrinking Safe Zone Wall
            if (engine.safeAreaManager.currentRadius < 118f) {
                val za = engine.safeAreaManager
                drawCylinder(za.centerX, -4f, za.centerZ, za.currentRadius, 36f, 0.0f, 0.72f, 1.0f, 0.22f, true)
                drawCylinder(za.centerX, 0.4f, za.centerZ, za.currentRadius, 0.6f, 0.2f, 0.92f, 1.0f, 0.65f, true)
            }

            // 8. Bullet Tracers
            for (tr in engine.tracers) {
                if (!tr.active) continue
                val mx = (tr.x1 + tr.x2) * 0.5f
                val my = (tr.y1 + tr.y2) * 0.5f
                val mz = (tr.z1 + tr.z2) * 0.5f
                val dx = tr.x2 - tr.x1; val dy = tr.y2 - tr.y1; val dz = tr.z2 - tr.z1
                val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
                val yaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                val horiz = hypot(dx, dz).coerceAtLeast(0.001f)
                val pitch = -Math.toDegrees(kotlin.math.atan2(dy.toDouble(), horiz.toDouble())).toFloat()
                val tc = if (tr.isBlue) floatArrayOf(0.2f, 0.85f, 1f) else floatArrayOf(1f, 0.78f, 0.25f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, mx, my, mz)
                Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.06f, 0.06f, len)
                drawMeshMatrix(cubeMesh, modelMatrix, tc[0], tc[1], tc[2], (tr.life / tr.maxLife).coerceIn(0f, 1f), true, 0f)
            }

            // 9. Pooled Impact Particles
            for (pt in engine.particles) {
                if (!pt.active) continue
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawCube(pt.x, pt.y, pt.z, 0.16f, 0.16f, 0.16f, pt.r, pt.g, pt.b, a, true)
            }

            // 10. Ambient Weather Particles (dust embers / snow)
            val weatherCount = quality.weatherCount
            val isSnow = mapId == BattleMapId.HIMALAYAN_NIGHT
            for (i in 0 until weatherCount) {
                val wx = px + (sin(i * 12.7f + t * 0.2f) * 28f)
                val wz = pz + (cos(i * 8.3f + t * 0.25f) * 28f)
                val wy = (t * (if (isSnow) -2.2f else 1.4f) + i * 1.7f) % 12f
                val finalY = engine.mapManager.groundHeightAt(px, pz) + abs(wy)
                if (isSnow) {
                    drawCube(wx, finalY, wz, 0.09f, 0.09f, 0.09f, 0.86f, 0.92f, 1.0f, 0.55f, true)
                } else {
                    drawCube(wx, finalY, wz, 0.07f, 0.07f, 0.07f, 1.0f, 0.56f, 0.24f, 0.38f, true)
                }
            }
        }
    }

    private fun drawSkyDome(
        mapId: BattleMapId,
        isNight: Boolean,
        sunDir: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        time: Float,
    ) {
        val top: FloatArray
        val mid: FloatArray
        val horizon: FloatArray
        val sunCol: FloatArray

        if (isNight) {
            top = floatArrayOf(0.02f, 0.04f, 0.12f)
            mid = floatArrayOf(0.05f, 0.10f, 0.24f)
            horizon = mapId.fogNightRgb
            sunCol = floatArrayOf(0.75f, 0.86f, 1.0f)
        } else {
            when (mapId) {
                BattleMapId.KAVERI_VALLEY -> {
                    top = floatArrayOf(0.16f, 0.38f, 0.72f)
                    mid = floatArrayOf(0.42f, 0.62f, 0.82f)
                    horizon = floatArrayOf(0.92f, 0.74f, 0.52f)
                    sunCol = floatArrayOf(1.0f, 0.90f, 0.68f)
                }
                BattleMapId.THAR_OUTPOST -> {
                    top = floatArrayOf(0.28f, 0.34f, 0.60f)
                    mid = floatArrayOf(0.78f, 0.46f, 0.30f)
                    horizon = floatArrayOf(0.98f, 0.68f, 0.36f)
                    sunCol = floatArrayOf(1.0f, 0.82f, 0.48f)
                }
                BattleMapId.HIMALAYAN_NIGHT -> {
                    top = floatArrayOf(0.18f, 0.36f, 0.66f)
                    mid = floatArrayOf(0.46f, 0.64f, 0.86f)
                    horizon = floatArrayOf(0.78f, 0.86f, 0.96f)
                    sunCol = floatArrayOf(1.0f, 0.96f, 0.88f)
                }
            }
        }

        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY, camZ)
        Matrix.scaleM(modelMatrix, 0, 100f, 100f, 100f)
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

    internal fun drawChildBox(
        parent: FloatArray,
        px: Float, py: Float, pz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        unlit: Boolean = false,
        spec: Float = 0.25f,
    ) {
        val m = FloatArray(16)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, py, pz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(m, 0, parent, 0, modelMatrix, 0)
        drawMeshMatrix(cubeMesh, m, r, g, b, 1f, unlit, spec)
    }

    internal fun drawCube(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1f,
        unlit: Boolean = false,
        spec: Float = 0.18f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMeshMatrix(cubeMesh, modelMatrix, r, g, b, alpha, unlit, spec)
    }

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
        drawMeshMatrix(cubeMesh, modelMatrix, r, g, b, 1f, unlit, spec)
    }

    internal fun drawPyramid(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, spec: Float = 0.15f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMeshMatrix(pyramidMesh, modelMatrix, r, g, b, 1f, false, spec)
    }

    internal fun drawCone(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, spec: Float = 0.12f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMeshMatrix(coneMesh, modelMatrix, r, g, b, 1f, false, spec)
    }

    internal fun drawCylinder(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, unlit: Boolean,
        spec: Float = 0.35f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, height, radius)
        drawMeshMatrix(cylMesh, modelMatrix, r, g, b, alpha, unlit, spec)
    }

    internal fun drawDisc(
        x: Float, y: Float, z: Float,
        radius: Float,
        r: Float, g: Float, b: Float,
        alpha: Float, unlit: Boolean,
        spec: Float = 0.45f,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        drawMeshMatrix(discMesh, modelMatrix, r, g, b, alpha, unlit, spec)
    }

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
        drawMeshMatrix(ringMesh, modelMatrix, r, g, b, alpha, true, 0f)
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
        drawMeshMatrix(beamMesh, modelMatrix, r, g, b, alpha, true, 0f)
        GLES20.glDepthMask(true)
    }

    private fun drawMeshMatrix(
        mesh: MeshBuffer,
        world: FloatArray,
        r: Float, g: Float, b: Float,
        alpha: Float,
        unlit: Boolean,
        spec: Float,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, world, 0)
        GLES20.glUniformMatrix4fv(sMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(sModel, 1, false, world, 0)
        GLES20.glUniform3f(sColor, r, g, b)
        GLES20.glUniform1f(sAlpha, alpha)
        GLES20.glUniform1f(sUnlit, if (unlit) 1f else 0f)
        GLES20.glUniform1f(sSpecStrength, spec)

        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(sPos)
        GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, 24, mesh.vertexBuffer)
        mesh.vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(sNorm)
        GLES20.glVertexAttribPointer(sNorm, 3, GLES20.GL_FLOAT, false, 24, mesh.vertexBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(sPos)
        GLES20.glDisableVertexAttribArray(sNorm)
    }

    private fun applyLightingUniforms(
        lightDir: FloatArray,
        lightCol: FloatArray,
        skyAmb: FloatArray,
        groundAmb: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        rimCol: FloatArray,
        rimPower: Float,
        fogCol: FloatArray,
        fogEnd: Float,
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
            attribute vec3 aPos;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vec4 clip = uMvp * vec4(aPos, 1.0);
                gl_Position = clip;
                vNormal = mat3(uModel) * aNormal;
                vDist = clip.z;
            }
        """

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
            uniform vec3 uRimColor;
            uniform float uRimPower;
            uniform vec3 uFogColor;
            uniform float uFogEnd;
            uniform float uUnlit;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec3 lit;
                if (uUnlit > 0.5) {
                    lit = uColor;
                } else {
                    vec3 N = normalize(vNormal);
                    vec3 L = normalize(uLightDir);
                    vec3 V = normalize(uCamPos - vWorldPos);
                    vec3 H = normalize(L + V);
                    float hemi = N.y * 0.5 + 0.5;
                    vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                    float ndl = max(dot(N, L), 0.0);
                    float wrap = max((dot(N, L) + 0.25) / 1.25, 0.0) * 0.22;
                    float spec = pow(max(dot(N, H), 0.0), 28.0) * uSpecStrength;
                    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0) * uRimPower * (0.35 + 0.65 * hemi);
                    lit = uColor * (ambient + (ndl * 0.85 + wrap) * uLightColor)
                        + uLightColor * spec * 0.55
                        + uRimColor * fresnel * 0.42;
                }
                float fogF = clamp((vDist - 18.0) / max(uFogEnd - 18.0, 1.0), 0.0, 1.0);
                gl_FragColor = vec4(mix(lit, uFogColor, fogF * 0.86), uAlpha);
            }
        """

        private const val TERRAIN_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDist;
            void main() {
                vec4 clip = uMvp * vec4(aPos, 1.0);
                gl_Position = clip;
                vNormal = aNormal;
                vColor = aColor;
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
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDist;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);
                float ndl = max(dot(N, L), 0.0);
                float wrap = max((dot(N, L) + 0.3) / 1.3, 0.0) * 0.18;
                vec3 lit = vColor * (ambient + (ndl * 0.88 + wrap) * uLightColor);
                float fogF = clamp((vDist - 22.0) / max(uFogEnd - 22.0, 1.0), 0.0, 1.0);
                gl_FragColor = vec4(mix(lit, uFogColor, fogF * 0.90), 1.0);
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
                vec3 sky = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.34, h));
                sky = mix(sky, uSkyTop, smoothstep(0.28, 0.92, h));

                // Soft drifting procedural cloud bands
                float cloudWave = sin(d.x * 5.2 + uTime * 0.18) * cos(d.z * 4.1 - uTime * 0.12)
                                + 0.5 * sin((d.x + d.z) * 9.0 + uTime * 0.25);
                float cloudMask = smoothstep(0.10, 0.42, h) * (1.0 - smoothstep(0.55, 0.95, h));
                float cloudAlpha = smoothstep(0.45, 1.25, cloudWave) * cloudMask * (uIsNight > 0.5 ? 0.16 : 0.30);
                sky = mix(sky, uSunColor * 0.92 + vec3(0.15), cloudAlpha);

                // Glowing sun / moon disc + atmospheric halo
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                float halo = pow(sunDot, 10.0) * (uIsNight > 0.5 ? 0.22 : 0.42);
                float disc = smoothstep(0.9965, 0.9990, sunDot);
                sky += uSunColor * (halo + disc * 1.1);

                // Subtle night stars twinkle
                if (uIsNight > 0.5 && h > 0.18) {
                    float star = fract(sin(dot(floor(d * 64.0), vec3(12.9898, 78.233, 37.719))) * 43758.5453);
                    float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + star * 40.0);
                    if (star > 0.986) {
                        sky += vec3(0.85, 0.92, 1.0) * twinkle * smoothstep(0.18, 0.55, h);
                    }
                }
                gl_FragColor = vec4(sky, 1.0);
            }
        """
    }
}
