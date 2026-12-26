package com.example.game.systems

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class CameraController {
    var yawDeg: Float = 0f
    var pitchDeg: Float = 14f
    var currentFov: Float = 58f
    var currentDistance: Float = 6.4f
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f

    var eyeX: Float = 0f
    var eyeY: Float = 4f
    var eyeZ: Float = 18f
    var lookX: Float = 0f
    var lookY: Float = 1.6f
    var lookZ: Float = 12f
    var forwardX: Float = 0f
    var forwardY: Float = 0f
    var forwardZ: Float = -1f

    fun reset(initialYaw: Float = 0f) {
        yawDeg = initialYaw
        pitchDeg = 14f
        currentFov = 58f
        currentDistance = 6.4f
        shakeTimer = 0f
        shakeIntensity = 0f
    }

    fun applyLookDelta(dx: Float, dy: Float, sensitivity: Float) {
        yawDeg = (yawDeg - dx * 0.24f * sensitivity) % 360f
        pitchDeg = (pitchDeg + dy * 0.18f * sensitivity).coerceIn(-22f, 48f)
    }

    fun addShake(intensity: Float, duration: Float = 0.12f) {
        shakeIntensity = maxOf(shakeIntensity, intensity)
        shakeTimer = maxOf(shakeTimer, duration)
    }

    fun update(
        dt: Float,
        targetX: Float,
        targetY: Float,
        targetZ: Float,
        isAiming: Boolean,
        isCrouching: Boolean,
        aimFov: Float,
        mapManager: MapManager,
    ) {
        val desiredFov = if (isAiming) aimFov else 58f
        val desiredDist = if (isAiming) 3.4f else 6.4f
        currentFov += (desiredFov - currentFov) * (dt * 11f).coerceAtMost(1f)
        currentDistance += (desiredDist - currentDistance) * (dt * 11f).coerceAtMost(1f)

        val yawRad = yawDeg * (PI / 180.0).toFloat()
        val pitchRad = pitchDeg * (PI / 180.0).toFloat()

        // Over-the-shoulder right offset so player character stays cleanly left of center crosshair
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val shoulderOffset = if (isAiming) 0.92f else 0.72f
        val headHeight = if (isCrouching) 1.38f else 1.82f

        val anchorX = targetX + rightX * shoulderOffset
        val anchorY = targetY + headHeight
        val anchorZ = targetZ + rightZ * shoulderOffset

        val backX = sin(yawRad) * cos(pitchRad)
        val backY = sin(pitchRad)
        val backZ = cos(yawRad) * cos(pitchRad)

        var camX = anchorX + backX * currentDistance
        var camY = anchorY + backY * currentDistance + 0.35f
        var camZ = anchorZ + backZ * currentDistance

        // Prevent camera dipping under terrain
        val groundUnderCam = mapManager.groundHeightAt(camX, camZ) + 0.75f
        if (camY < groundUnderCam) camY = groundUnderCam

        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
            val s = shakeIntensity * (shakeTimer / 0.14f).coerceIn(0f, 1f)
            camX += (kotlin.random.Random.nextFloat() - 0.5f) * s
            camY += (kotlin.random.Random.nextFloat() - 0.5f) * s
        } else {
            shakeIntensity = 0f
        }

        eyeX = camX
        eyeY = camY
        eyeZ = camZ

        forwardX = -backX
        forwardY = -backY
        forwardZ = -backZ

        lookX = anchorX + forwardX * 22f
        lookY = anchorY + forwardY * 22f
        lookZ = anchorZ + forwardZ * 22f
    }
}
