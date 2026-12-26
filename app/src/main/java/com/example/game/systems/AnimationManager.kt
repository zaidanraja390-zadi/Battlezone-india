package com.example.game.systems

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class CharacterPose(
    val bobY: Float = 0f,
    val torsoLeanX: Float = 0f,
    val shoulderTwistDeg: Float = 0f,
    val headYawDeg: Float = 0f,
    val headPitchDeg: Float = 0f,
    val leftLegDeg: Float = 0f,
    val rightLegDeg: Float = 0f,
    val leftKneeDeg: Float = 0f,
    val rightKneeDeg: Float = 0f,
    val leftArmDeg: Float = -18f,
    val leftElbowDeg: Float = -22f,
    val rightArmDeg: Float = -62f,
    val rightElbowDeg: Float = -18f,
    val weaponTiltDeg: Float = 0f,
    val crouchScaleY: Float = 1f,
    val weaponKickZ: Float = 0f,
    val victoryWave: Boolean = false,
)

object AnimationManager {
    /**
     * poseMode (used in lobby showcase):
     *   0 = Heroic Breathing Idle (subtle weight shift, weapon ready low, head scan)
     *   1 = Combat Ready (shoulder twist, raised weapon aim stance, athletic bend)
     *   2 = Victory Salute (energetic salute/wave & celebratory stance)
     */
    fun computePose(
        animPhase: Float,
        moveSpeedRatio: Float,
        isSprinting: Boolean,
        isCrouching: Boolean,
        isGrounded: Boolean,
        isAiming: Boolean,
        recoilKick: Float,
        victoryMode: Boolean = false,
        poseMode: Int = 0,
    ): CharacterPose {
        val activePose = if (victoryMode) 2 else poseMode

        if (activePose == 2 && moveSpeedRatio <= 0.08f) {
            val bounce = abs(sin(animPhase * 2.8f)) * 0.045f
            return CharacterPose(
                bobY = bounce,
                torsoLeanX = -4f,
                shoulderTwistDeg = sin(animPhase * 1.4f) * 8f,
                headYawDeg = sin(animPhase * 1.8f) * 10f,
                headPitchDeg = -6f + sin(animPhase * 2.8f) * 3f,
                leftLegDeg = -10f,
                rightLegDeg = 10f,
                leftKneeDeg = 8f,
                rightKneeDeg = 8f,
                leftArmDeg = -148f + sin(animPhase * 5.2f) * 16f,
                leftElbowDeg = -28f,
                rightArmDeg = -132f - sin(animPhase * 5.2f) * 12f,
                rightElbowDeg = -24f,
                weaponTiltDeg = -22f,
                victoryWave = true,
            )
        }

        val crouchScale = if (isCrouching) 0.74f else 1f
        if (!isGrounded) {
            return CharacterPose(
                bobY = 0.08f,
                torsoLeanX = 9f,
                headPitchDeg = -4f,
                leftLegDeg = -32f,
                rightLegDeg = 28f,
                leftKneeDeg = 34f,
                rightKneeDeg = 26f,
                leftArmDeg = -42f,
                leftElbowDeg = -36f,
                rightArmDeg = -76f,
                rightElbowDeg = -16f,
                crouchScaleY = crouchScale,
                weaponKickZ = recoilKick,
            )
        }

        if (moveSpeedRatio > 0.08f) {
            val stride = if (isSprinting) 44f else 28f
            val legSwing = sin(animPhase) * stride * moveSpeedRatio
            val leftKnee = (sin(animPhase + 0.9f).coerceAtLeast(0f)) * (if (isSprinting) 48f else 28f) * moveSpeedRatio
            val rightKnee = (sin(animPhase + Math.PI.toFloat() + 0.9f).coerceAtLeast(0f)) * (if (isSprinting) 48f else 28f) * moveSpeedRatio
            val bob = abs(sin(animPhase)) * (if (isSprinting) 0.10f else 0.055f) * moveSpeedRatio
            return CharacterPose(
                bobY = bob,
                torsoLeanX = if (isSprinting) 13f else if (isCrouching) 15f else 5f,
                shoulderTwistDeg = sin(animPhase) * 8f * moveSpeedRatio,
                headPitchDeg = if (isSprinting) -6f else -2f,
                leftLegDeg = legSwing,
                rightLegDeg = -legSwing,
                leftKneeDeg = leftKnee,
                rightKneeDeg = rightKnee,
                leftArmDeg = -legSwing * 0.45f - 30f,
                leftElbowDeg = -34f,
                rightArmDeg = if (isAiming) -86f else -66f,
                rightElbowDeg = if (isAiming) -10f else -20f,
                weaponTiltDeg = if (isAiming) 0f else -6f,
                crouchScaleY = crouchScale,
                weaponKickZ = recoilKick,
            )
        }

        // Combat Ready lobby/aim stance
        if (activePose == 1 || isAiming) {
            val breath = sin(animPhase * 1.9f)
            return CharacterPose(
                bobY = breath * 0.022f - 0.03f,
                torsoLeanX = if (isCrouching) 14f else 7f,
                shoulderTwistDeg = -14f + breath * 2f,
                headYawDeg = 14f + sin(animPhase * 0.85f) * 6f,
                headPitchDeg = -3f,
                leftLegDeg = -16f,
                rightLegDeg = 14f,
                leftKneeDeg = 18f,
                rightKneeDeg = 14f,
                leftArmDeg = -64f + breath * 2f,
                leftElbowDeg = -52f,
                rightArmDeg = -84f + breath * 1.5f,
                rightElbowDeg = -14f,
                weaponTiltDeg = 2f,
                crouchScaleY = crouchScale,
                weaponKickZ = recoilKick,
            )
        }

        // Default heroic breathing idle with gentle head scan & weight shift
        val breath = sin(animPhase * 1.45f)
        val scan = sin(animPhase * 0.58f)
        return CharacterPose(
            bobY = breath * 0.026f,
            torsoLeanX = if (isCrouching) 14f else 1.5f + breath * 1.2f,
            shoulderTwistDeg = cos(animPhase * 0.58f) * 5f,
            headYawDeg = scan * 11f,
            headPitchDeg = breath * 2.2f - 1.5f,
            leftLegDeg = -6f,
            rightLegDeg = 6f,
            leftKneeDeg = 5f,
            rightKneeDeg = 5f,
            leftArmDeg = -20f + breath * 2.5f,
            leftElbowDeg = -26f,
            rightArmDeg = -56f + breath * 2.5f,
            rightElbowDeg = -24f,
            weaponTiltDeg = -14f,
            crouchScaleY = crouchScale,
            weaponKickZ = recoilKick,
        )
    }
}
