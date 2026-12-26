package com.example.game.systems

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class PlayerController(
    private val mapManager: MapManager,
    private val collisionManager: CollisionManager,
) {
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 12f
    var vy: Float = 0f
    var yawDeg: Float = 0f
    var isGrounded: Boolean = true
    var isSprinting: Boolean = false
    var isCrouching: Boolean = false
    var isAiming: Boolean = false
    var isParachuting: Boolean = false
    var fastDive: Boolean = false
    var animPhase: Float = 0f
    var moveSpeedRatio: Float = 0f
    var recoilKick: Float = 0f
    var muzzleFlashTimer: Float = 0f
    var landingRecoveryTimer: Float = 0f
    var turnRateDeg: Float = 0f
    private var prevYawDeg: Float = 0f
    private var stepAccum: Float = 0f

    fun spawnAt(sx: Float, sz: Float, skyDrop: Boolean = false) {
        x = sx
        z = sz
        val ground = mapManager.groundHeightAt(sx, sz)
        val dropAlt = if (mapManager.activeMap.isBigMap) 64f else 44f
        y = if (skyDrop) ground + dropAlt else ground
        vy = 0f
        yawDeg = 0f
        isGrounded = !skyDrop
        isParachuting = skyDrop
        fastDive = false
        isSprinting = false
        isCrouching = false
        isAiming = false
        animPhase = 0f
        recoilKick = 0f
        muzzleFlashTimer = 0f
        landingRecoveryTimer = 0f
        turnRateDeg = 0f
        prevYawDeg = 0f
    }

    fun jump() {
        if (isParachuting) return
        if (isGrounded) {
            vy = 8.8f
            isGrounded = false
            isCrouching = false
        }
    }

    fun update(
        dt: Float,
        moveX: Float,
        moveY: Float,
        cameraYawDeg: Float,
        energy: Float,
        onStep: () -> Unit,
        onLanded: () -> Unit = {},
    ) {
        val inputMag = hypot(moveX, moveY).coerceAtMost(1f)

        if (isParachuting) {
            val isBig = mapManager.activeMap.isBigMap
            val glideSpeed = if (fastDive) (if (isBig) 24f else 15.5f) else (if (isBig) 18.5f else 12.0f)
            val fallRate = if (fastDive) 18.0f else 7.2f
            val yawRad = cameraYawDeg * (PI / 180.0).toFloat()
            val forwardX = -sin(yawRad)
            val forwardZ = -cos(yawRad)
            val rightX = cos(yawRad)
            val rightZ = -sin(yawRad)
            // Gentle automatic forward glide even if player doesn't steer
            val effY = if (inputMag > 0.08f) moveY else 0.35f
            val effX = moveX
            val wx = rightX * effX + forwardX * effY
            val wz = rightZ * effX + forwardZ * effY
            val norm = hypot(wx, wz).coerceAtLeast(0.001f)
            x = (x + (wx / norm) * glideSpeed * dt).coerceIn(-mapManager.halfSize + 18f, mapManager.halfSize - 18f)
            z = (z + (wz / norm) * glideSpeed * dt).coerceIn(-mapManager.halfSize + 18f, mapManager.halfSize - 18f)
            yawDeg = cameraYawDeg
            y -= fallRate * dt
            val groundY = mapManager.groundHeightAt(x, z)
            animPhase += dt * 4.5f
            if (y <= groundY) {
                y = groundY
                vy = 0f
                isGrounded = true
                isParachuting = false
                fastDive = false
                landingRecoveryTimer = 0.28f
                onLanded()
            }
            return
        }

        val canSprint = isSprinting && energy > 6f && !isCrouching && !isAiming && inputMag > 0.2f
        val baseSpeed = when {
            isCrouching -> 4.6f
            isAiming -> 5.0f
            canSprint -> 11.4f
            else -> 7.8f
        }

        if (inputMag > 0.05f) {
            val yawRad = cameraYawDeg * (PI / 180.0).toFloat()
            val forwardX = -sin(yawRad)
            val forwardZ = -cos(yawRad)
            val rightX = cos(yawRad)
            val rightZ = -sin(yawRad)
            val worldDirX = (rightX * moveX + forwardX * moveY)
            val worldDirZ = (rightZ * moveX + forwardZ * moveY)
            val norm = hypot(worldDirX, worldDirZ).coerceAtLeast(0.001f)
            val vx = (worldDirX / norm) * inputMag * baseSpeed
            val vz = (worldDirZ / norm) * inputMag * baseSpeed

            val resolved = collisionManager.resolveHorizontal(x + vx * dt, z + vz * dt, 0.55f)
            x = resolved.first
            z = resolved.second
            moveSpeedRatio = inputMag
            animPhase += dt * (if (canSprint) 14.5f else 9.6f) * inputMag
            if (isGrounded) {
                stepAccum += dt * (if (canSprint) 1.55f else 1.0f)
                if (stepAccum >= 0.38f) {
                    stepAccum = 0f
                    onStep()
                }
            }
        } else {
            moveSpeedRatio = 0f
            animPhase += dt * 1.8f
        }

        val deltaYaw = ((cameraYawDeg - prevYawDeg + 540f) % 360f) - 180f
        turnRateDeg = (deltaYaw / dt).coerceIn(-240f, 240f)
        prevYawDeg = cameraYawDeg
        yawDeg = cameraYawDeg

        val wasAirborne = !isGrounded
        vy -= 22f * dt
        y += vy * dt
        val groundY = mapManager.groundHeightAt(x, z)
        if (y <= groundY) {
            y = groundY
            vy = 0f
            isGrounded = true
            if (wasAirborne) {
                landingRecoveryTimer = 0.26f
            }
        }

        landingRecoveryTimer = (landingRecoveryTimer - dt).coerceAtLeast(0f)
        recoilKick = (recoilKick - dt * 4.8f).coerceAtLeast(0f)
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
    }

    fun altitudeAboveGround(): Int =
        (y - mapManager.groundHeightAt(x, z)).coerceAtLeast(0f).toInt()
}
