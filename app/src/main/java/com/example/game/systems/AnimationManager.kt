package com.example.game.systems

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Canonical Character Rig Pose (Right-Handed OpenGL ES, Y-Up, Local Forward = -Z, Right = +X):
 *
 * Sign conventions (verified against Matrix.rotateM):
 *   - torsoLeanX    (around +X): NEGATIVE leans chest forward (-Z); POSITIVE leans backward (+Z)
 *   - shoulderTwistDeg (+Y):     POSITIVE rotates chest left (-X); NEGATIVE rotates chest right (+X)
 *   - headYawDeg    (around +Y): POSITIVE looks left (-X); NEGATIVE looks right (+X), clamped [-65, 65]
 *   - headPitchDeg  (around +X): POSITIVE looks up (+Y); NEGATIVE looks down (-Y), clamped [-35, 40]
 *   - leftLegDeg / rightLegDeg (+X): POSITIVE swings leg forward (-Z); NEGATIVE swings backward (+Z)
 *   - leftKneeDeg / rightKneeDeg (+X): NEGATIVE bends shin backward (+Z), clamped [-135, 0]
 *   - leftArmDeg / rightArmDeg (+X): POSITIVE raises arm forward (-Z); NEGATIVE swings backward (+Z)
 *   - leftElbowDeg / rightElbowDeg (+X): POSITIVE bends forearm forward/up (-Z/+Y), clamped [0, 138]
 *   - leftArmYawDeg / rightArmYawDeg (+Y): swings raised arm inward/outward (L negative = inward, R positive = inward)
 *   - weaponTiltDeg (around +X, relative to leveled -Z): POSITIVE tilts muzzle UP (+Y); NEGATIVE tilts DOWN (-Y)
 *   - weaponKickZ: POSITIVE pushes weapon backward (+Z) into shoulder during recoil
 */
data class CharacterPose(
    val stateName: String = "IDLE",
    val bobY: Float = 0f,
    val torsoLeanX: Float = -1.5f,
    val shoulderTwistDeg: Float = 0f,
    val headYawDeg: Float = 0f,
    val headPitchDeg: Float = 0f,
    val leftLegDeg: Float = 0f,
    val rightLegDeg: Float = 0f,
    val leftKneeDeg: Float = 0f,
    val rightKneeDeg: Float = 0f,
    val leftArmDeg: Float = 24f,
    val leftElbowDeg: Float = 28f,
    val leftArmYawDeg: Float = -10f,
    val leftArmRollZ: Float = -6f,
    val rightArmDeg: Float = 50f,
    val rightElbowDeg: Float = 28f,
    val rightArmYawDeg: Float = 8f,
    val rightArmRollZ: Float = 4f,
    val weaponTiltDeg: Float = -14f,
    val weaponYawDeg: Float = 0f,
    val crouchScaleY: Float = 1f,
    val weaponKickZ: Float = 0f,
    val rootPitchX: Float = 0f,
    val rootOffsetY: Float = 0f,
    val victoryWave: Boolean = false,
)

object AnimationManager {

    private fun clampPose(pose: CharacterPose): CharacterPose = pose.copy(
        torsoLeanX = pose.torsoLeanX.coerceIn(-86f, 26f),
        shoulderTwistDeg = pose.shoulderTwistDeg.coerceIn(-45f, 45f),
        headYawDeg = pose.headYawDeg.coerceIn(-65f, 65f),
        headPitchDeg = pose.headPitchDeg.coerceIn(-35f, 40f),
        leftKneeDeg = pose.leftKneeDeg.coerceIn(-135f, 0f),
        rightKneeDeg = pose.rightKneeDeg.coerceIn(-135f, 0f),
        leftElbowDeg = pose.leftElbowDeg.coerceIn(0f, 138f),
        rightElbowDeg = pose.rightElbowDeg.coerceIn(0f, 138f),
        weaponTiltDeg = pose.weaponTiltDeg.coerceIn(-65f, 45f),
    )

    /**
     * poseMode (used in lobby showcase):
     *   0 = Heroic Breathing Idle (natural weight shift, weapon low-ready, head scan)
     *   1 = Combat Ready (bladed shooter stance, raised weapon aim, athletic bend)
     *   2 = Victory Salute (energetic celebratory salute/wave)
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
        isProne: Boolean = false,
        isParachuting: Boolean = false,
        isReloading: Boolean = false,
        isHealing: Boolean = false,
        isEliminated: Boolean = false,
        landingRecovery: Float = 0f,
        weaponSwitchProgress: Float = 0f,
        turnRateDeg: Float = 0f,
        verticalVelocity: Float = 0f,
    ): CharacterPose {
        val recoilMuzzleUp = recoilKick * 12f
        val turnLean = (turnRateDeg * 0.08f).coerceIn(-10f, 10f)

        // 1. Eliminated (grounded on back/side, never twisted or floating)
        if (isEliminated) {
            return clampPose(
                CharacterPose(
                    stateName = "ELIMINATED",
                    bobY = 0f,
                    rootPitchX = 88f, // positive X rotates upright +Y spine flat backward onto +Z
                    rootOffsetY = 0.14f,
                    torsoLeanX = 0f,
                    shoulderTwistDeg = 8f,
                    headYawDeg = 24f,
                    headPitchDeg = -8f,
                    leftLegDeg = 10f,
                    rightLegDeg = 4f,
                    leftKneeDeg = -22f,
                    rightKneeDeg = -10f,
                    leftArmDeg = 32f,
                    leftElbowDeg = 22f,
                    leftArmRollZ = -26f,
                    rightArmDeg = 18f,
                    rightElbowDeg = 16f,
                    rightArmRollZ = 24f,
                    weaponTiltDeg = -28f,
                )
            )
        }

        // 2. Victory celebration / Lobby Pose 2
        val activePose = if (victoryMode) 2 else poseMode
        if (activePose == 2 && moveSpeedRatio <= 0.08f && isGrounded && !isParachuting) {
            val bounce = abs(sin(animPhase * 2.8f)) * 0.042f
            return clampPose(
                CharacterPose(
                    stateName = "VICTORY",
                    bobY = bounce,
                    torsoLeanX = 3f,
                    shoulderTwistDeg = sin(animPhase * 1.4f) * 8f,
                    headYawDeg = sin(animPhase * 1.6f) * 10f,
                    headPitchDeg = 6f + sin(animPhase * 2.6f) * 3f,
                    leftLegDeg = 10f,
                    rightLegDeg = -8f,
                    leftKneeDeg = -12f,
                    rightKneeDeg = -10f,
                    leftArmDeg = 142f + sin(animPhase * 4.8f) * 14f,
                    leftElbowDeg = 30f,
                    leftArmYawDeg = -6f,
                    leftArmRollZ = -18f,
                    rightArmDeg = 126f - sin(animPhase * 4.8f) * 10f,
                    rightElbowDeg = 24f,
                    rightArmYawDeg = 6f,
                    rightArmRollZ = 14f,
                    weaponTiltDeg = 22f,
                    victoryWave = true,
                )
            )
        }

        // 2b. Unique Lobby Showcase Poses (3 = Confident, 4 = Heavy Guard, 5 = Marksman Watch, 6 = Shadow Ready)
        if (moveSpeedRatio <= 0.08f && isGrounded && !isParachuting) {
            when (activePose) {
                3 -> { // Confident Breacher / Support Stance (left hand braced near hip, hero weapon angle)
                    val sway = sin(animPhase * 1.5f)
                    return clampPose(
                        CharacterPose(
                            stateName = "CONFIDENT",
                            bobY = sway * 0.018f,
                            torsoLeanX = 2f,
                            shoulderTwistDeg = -14f + sway * 3f,
                            headYawDeg = 14f + sin(animPhase * 0.7f) * 6f,
                            headPitchDeg = 4f,
                            leftLegDeg = 8f,
                            rightLegDeg = -10f,
                            leftKneeDeg = -8f,
                            rightKneeDeg = -10f,
                            leftArmDeg = -8f,
                            leftElbowDeg = 58f,
                            leftArmYawDeg = -22f,
                            leftArmRollZ = -18f,
                            rightArmDeg = 42f + sway * 2f,
                            rightElbowDeg = 38f,
                            rightArmYawDeg = 8f,
                            rightArmRollZ = 10f,
                            weaponTiltDeg = 10f,
                            weaponYawDeg = 14f,
                        )
                    )
                }
                4 -> { // Heavy Guard / Tank Stance (wide planted legs, broad commanding shoulders)
                    val breathe = sin(animPhase * 1.15f)
                    return clampPose(
                        CharacterPose(
                            stateName = "GUARD",
                            bobY = breathe * 0.012f,
                            torsoLeanX = -4f + breathe * 1f,
                            shoulderTwistDeg = 8f,
                            headYawDeg = -8f + sin(animPhase * 0.5f) * 5f,
                            headPitchDeg = -2f,
                            leftLegDeg = 14f,
                            rightLegDeg = -14f,
                            leftKneeDeg = -14f,
                            rightKneeDeg = -14f,
                            leftArmDeg = 42f,
                            leftElbowDeg = 64f,
                            leftArmYawDeg = -32f,
                            leftArmRollZ = -10f,
                            rightArmDeg = 60f + breathe * 1.5f,
                            rightElbowDeg = 28f,
                            rightArmYawDeg = 16f,
                            rightArmRollZ = 8f,
                            weaponTiltDeg = -6f,
                            weaponYawDeg = 12f,
                        )
                    )
                }
                5 -> { // Marksman Overwatch (bladed side profile, raised precision rifle aim)
                    val steady = sin(animPhase * 0.9f)
                    return clampPose(
                        CharacterPose(
                            stateName = "OVERWATCH",
                            bobY = steady * 0.010f,
                            torsoLeanX = -7f,
                            shoulderTwistDeg = 22f,
                            headYawDeg = -20f + steady * 3f,
                            headPitchDeg = 4f,
                            leftLegDeg = 16f,
                            rightLegDeg = -12f,
                            leftKneeDeg = -16f,
                            rightKneeDeg = -10f,
                            leftArmDeg = 72f + steady * 1f,
                            leftElbowDeg = 46f,
                            leftArmYawDeg = -26f,
                            rightArmDeg = 84f,
                            rightElbowDeg = 14f,
                            rightArmYawDeg = 12f,
                            weaponTiltDeg = 6f,
                            weaponYawDeg = -4f,
                        )
                    )
                }
                6 -> { // Shadow Ready / Duelist (low coiled martial stance, alert head tilt)
                    val pulse = sin(animPhase * 2.0f)
                    return clampPose(
                        CharacterPose(
                            stateName = "SHADOW",
                            bobY = pulse * 0.020f - 0.05f,
                            torsoLeanX = -18f + pulse * 1.5f,
                            shoulderTwistDeg = -18f,
                            headYawDeg = 18f + sin(animPhase * 0.9f) * 6f,
                            headPitchDeg = 14f,
                            leftLegDeg = 22f,
                            rightLegDeg = -20f,
                            leftKneeDeg = -34f,
                            rightKneeDeg = -28f,
                            leftArmDeg = 32f + pulse * 3f,
                            leftElbowDeg = 68f,
                            leftArmYawDeg = -16f,
                            leftArmRollZ = -14f,
                            rightArmDeg = 54f,
                            rightElbowDeg = 42f,
                            rightArmYawDeg = 14f,
                            rightArmRollZ = 12f,
                            weaponTiltDeg = -24f,
                            weaponYawDeg = 18f,
                            crouchScaleY = 0.89f,
                        )
                    )
                }
            }
        }

        // 3. Parachuting (arms raised gripping overhead canopy risers, legs tucked slightly)
        if (isParachuting) {
            val sway = sin(animPhase * 1.8f)
            return clampPose(
                CharacterPose(
                    stateName = "PARACHUTE",
                    bobY = sway * 0.025f,
                    torsoLeanX = -8f,
                    shoulderTwistDeg = sway * 4f,
                    headYawDeg = sway * 8f,
                    headPitchDeg = -12f, // glancing downward toward LZ
                    leftLegDeg = 22f + sway * 5f,
                    rightLegDeg = 16f - sway * 5f,
                    leftKneeDeg = -34f,
                    rightKneeDeg = -28f,
                    leftArmDeg = 152f,
                    leftElbowDeg = 26f,
                    leftArmYawDeg = 6f,
                    leftArmRollZ = -22f,
                    rightArmDeg = 150f,
                    rightElbowDeg = 28f,
                    rightArmYawDeg = -6f,
                    rightArmRollZ = 22f,
                    weaponTiltDeg = -48f,
                    weaponYawDeg = 12f,
                )
            )
        }

        // 4. Prone (lying flat along canonical forward -Z with head lifted to aim)
        if (isProne) {
            val crawl = sin(animPhase * 1.1f) * moveSpeedRatio
            return clampPose(
                CharacterPose(
                    stateName = "PRONE",
                    bobY = 0f,
                    rootPitchX = -84f, // negative X pitches upright +Y body forward flat along -Z
                    rootOffsetY = 0.16f,
                    torsoLeanX = -2f,
                    shoulderTwistDeg = 4f,
                    headPitchDeg = 38f, // lift chin to sight forward downrange
                    leftLegDeg = 6f + crawl * 14f,
                    rightLegDeg = -4f - crawl * 14f,
                    leftKneeDeg = -14f - abs(crawl) * 18f,
                    rightKneeDeg = -12f - abs(crawl) * 18f,
                    leftArmDeg = 82f + crawl * 12f,
                    leftElbowDeg = 42f,
                    leftArmYawDeg = -22f,
                    rightArmDeg = 76f,
                    rightElbowDeg = 38f,
                    rightArmYawDeg = 14f,
                    weaponTiltDeg = recoilMuzzleUp,
                    weaponKickZ = recoilKick,
                )
            )
        }

        val crouchScale = if (isCrouching) 0.76f else 1f
        val switchDip = if (weaponSwitchProgress > 0f) sin(weaponSwitchProgress * Math.PI.toFloat()) * 42f else 0f

        // 5. Healing (left hand lifts medkit/bandage toward chest, weapon lowered)
        if (isHealing) {
            val pulse = sin(animPhase * 4.2f)
            return clampPose(
                CharacterPose(
                    stateName = "HEAL",
                    bobY = if (isCrouching) -0.04f else -0.02f,
                    torsoLeanX = if (isCrouching) -20f else -10f,
                    shoulderTwistDeg = 6f,
                    headYawDeg = 4f,
                    headPitchDeg = -14f,
                    leftLegDeg = if (isCrouching) 24f else 8f,
                    rightLegDeg = if (isCrouching) -18f else -8f,
                    leftKneeDeg = if (isCrouching) -42f else -12f,
                    rightKneeDeg = if (isCrouching) -36f else -10f,
                    leftArmDeg = 68f + pulse * 6f,
                    leftElbowDeg = 84f + pulse * 8f,
                    leftArmYawDeg = -28f,
                    rightArmDeg = 36f,
                    rightElbowDeg = 42f,
                    rightArmYawDeg = 18f,
                    weaponTiltDeg = -32f - switchDip,
                    crouchScaleY = crouchScale,
                )
            )
        }

        // 6. Reloading (right hand holds grip, left hand dips to mag well and cycles up)
        if (isReloading) {
            val reloadWave = sin(animPhase * 6.0f)
            val baseLegs = if (moveSpeedRatio > 0.08f) sin(animPhase) * 24f * moveSpeedRatio else 8f
            return clampPose(
                CharacterPose(
                    stateName = "RELOAD",
                    bobY = abs(sin(animPhase)) * 0.03f * moveSpeedRatio,
                    torsoLeanX = if (isCrouching) -16f else -6f,
                    shoulderTwistDeg = 10f,
                    headYawDeg = -8f,
                    headPitchDeg = -8f,
                    leftLegDeg = baseLegs,
                    rightLegDeg = -baseLegs,
                    leftKneeDeg = -(cos(animPhase).coerceAtLeast(0f)) * 24f * moveSpeedRatio - (if (isCrouching) 24f else 8f),
                    rightKneeDeg = -((-cos(animPhase)).coerceAtLeast(0f)) * 24f * moveSpeedRatio - (if (isCrouching) 24f else 8f),
                    leftArmDeg = 58f + reloadWave * 10f,
                    leftElbowDeg = 72f + reloadWave * 14f,
                    leftArmYawDeg = -26f,
                    rightArmDeg = 68f,
                    rightElbowDeg = 28f,
                    rightArmYawDeg = 12f,
                    weaponTiltDeg = -18f + reloadWave * 6f,
                    weaponYawDeg = 10f,
                    crouchScaleY = crouchScale,
                )
            )
        }

        // 7. Airborne Jump / Fall
        if (!isGrounded) {
            val rising = verticalVelocity >= -1.0f
            return clampPose(
                CharacterPose(
                    stateName = if (rising) "JUMP" else "FALL",
                    bobY = 0.05f,
                    torsoLeanX = if (rising) -10f else -4f,
                    shoulderTwistDeg = 4f,
                    headPitchDeg = if (rising) 6f else -8f,
                    leftLegDeg = if (rising) 36f else 18f,
                    rightLegDeg = if (rising) -22f else -12f,
                    leftKneeDeg = if (rising) -48f else -28f,
                    rightKneeDeg = if (rising) -34f else -22f,
                    leftArmDeg = 56f,
                    leftElbowDeg = 46f,
                    leftArmYawDeg = -18f,
                    rightArmDeg = 72f,
                    rightElbowDeg = 22f,
                    rightArmYawDeg = 10f,
                    weaponTiltDeg = -4f + recoilMuzzleUp - switchDip,
                    crouchScaleY = crouchScale,
                    weaponKickZ = recoilKick,
                )
            )
        }

        // 8. Landing absorption crouch
        if (landingRecovery > 0.05f && moveSpeedRatio <= 0.25f) {
            val k = landingRecovery.coerceIn(0f, 1f)
            return clampPose(
                CharacterPose(
                    stateName = "LAND",
                    bobY = -0.10f * k,
                    torsoLeanX = -18f * k - 2f,
                    shoulderTwistDeg = 6f,
                    headPitchDeg = 12f * k,
                    leftLegDeg = 22f * k,
                    rightLegDeg = -14f * k,
                    leftKneeDeg = -46f * k,
                    rightKneeDeg = -36f * k,
                    leftArmDeg = 52f,
                    leftElbowDeg = 42f,
                    leftArmYawDeg = -18f,
                    rightArmDeg = 68f,
                    rightElbowDeg = 24f,
                    rightArmYawDeg = 10f,
                    weaponTiltDeg = -10f * k + recoilMuzzleUp - switchDip,
                    crouchScaleY = crouchScale * (1f - 0.14f * k),
                    weaponKickZ = recoilKick,
                )
            )
        }

        // 9. Locomotion: Walk / Run / Sprint
        if (moveSpeedRatio > 0.08f) {
            val isRun = moveSpeedRatio > 0.55f && !isCrouching && !isAiming
            val stride = when {
                isSprinting -> 44f
                isCrouching -> 22f
                isRun -> 34f
                else -> 24f
            }
            val kneeFlex = when {
                isSprinting -> 52f
                isCrouching -> 38f
                isRun -> 38f
                else -> 24f
            }
            val legSwing = sin(animPhase) * stride * moveSpeedRatio
            // Knee bends backward (NEGATIVE X) cleanly during the forward passing phase (cos(phase) > 0 for L, < 0 for R)
            val leftKnee = -(cos(animPhase).coerceAtLeast(0f)) * kneeFlex * moveSpeedRatio - (if (isCrouching) 22f else 6f)
            val rightKnee = -((-cos(animPhase)).coerceAtLeast(0f)) * kneeFlex * moveSpeedRatio - (if (isCrouching) 22f else 6f)
            val bob = abs(sin(animPhase)) * (if (isSprinting) 0.085f else if (isRun) 0.055f else 0.032f) * moveSpeedRatio

            val stateLabel = when {
                weaponSwitchProgress > 0f -> "SWITCH"
                recoilKick > 0.08f -> "SHOOT"
                isAiming -> "AIM"
                isCrouching -> "CROUCH"
                isSprinting -> "SPRINT"
                isRun -> "RUN"
                else -> "WALK"
            }

            // Sprinting pumps arms slightly more dynamically while holding weapon ready; Aim/Walk keeps two-hand grip forward
            val leftArmFwd = if (isSprinting) (36f - legSwing * 0.45f) else (58f - legSwing * 0.14f)
            val rightArmFwd = if (isAiming) 78f else if (isSprinting) 52f else 64f
            val torsoPitch = if (isSprinting) -15f else if (isCrouching) -16f else if (isRun) -7f else -3f

            return clampPose(
                CharacterPose(
                    stateName = stateLabel,
                    bobY = bob,
                    torsoLeanX = torsoPitch,
                    shoulderTwistDeg = sin(animPhase) * (if (isSprinting) 10f else 6f) * moveSpeedRatio + turnLean,
                    headYawDeg = -turnLean * 0.7f,
                    headPitchDeg = -torsoPitch * 0.75f, // counter-pitch head so eyes look level forward (-Z)
                    leftLegDeg = legSwing,
                    rightLegDeg = -legSwing,
                    leftKneeDeg = leftKnee,
                    rightKneeDeg = rightKnee,
                    leftArmDeg = leftArmFwd,
                    leftElbowDeg = if (isSprinting) 58f else if (isAiming) 48f else 42f,
                    leftArmYawDeg = if (isSprinting) -12f else -22f,
                    leftArmRollZ = if (isSprinting) -6f else 0f,
                    rightArmDeg = rightArmFwd,
                    rightElbowDeg = if (isAiming) 12f else 22f,
                    rightArmYawDeg = if (isAiming) 10f else 12f,
                    weaponTiltDeg = (if (isAiming) 0f else if (isSprinting) -20f else -6f) + recoilMuzzleUp - switchDip,
                    crouchScaleY = crouchScale,
                    weaponKickZ = recoilKick,
                )
            )
        }

        // 10. Combat Ready / ADS Aiming (real bladed right-handed shooter stance facing -Z)
        if (activePose == 1 || isAiming || recoilKick > 0.08f) {
            val breath = sin(animPhase * 1.9f)
            val stateLabel = when {
                weaponSwitchProgress > 0f -> "SWITCH"
                recoilKick > 0.08f -> "SHOOT"
                isCrouching -> "CROUCH"
                else -> "AIM"
            }
            val lean = if (isCrouching) -16f else -6f
            return clampPose(
                CharacterPose(
                    stateName = stateLabel,
                    bobY = breath * 0.014f - (if (isCrouching) 0.03f else 0.01f),
                    torsoLeanX = lean,
                    shoulderTwistDeg = 12f + breath * 1.4f + turnLean * 0.5f, // right shoulder slightly back (+Y twist left)
                    headYawDeg = -12f + sin(animPhase * 0.85f) * 3f,           // head counter-turned straight downrange (-Z)
                    headPitchDeg = -lean * 0.7f,
                    leftLegDeg = 14f,
                    rightLegDeg = -12f,
                    leftKneeDeg = if (isCrouching) -36f else -14f,
                    rightKneeDeg = if (isCrouching) -30f else -12f,
                    leftArmDeg = 64f + breath * 1.5f,
                    leftElbowDeg = 50f,
                    leftArmYawDeg = -24f,
                    rightArmDeg = 78f + breath * 1.2f,
                    rightElbowDeg = 12f,
                    rightArmYawDeg = 10f,
                    weaponTiltDeg = recoilMuzzleUp - switchDip,
                    crouchScaleY = crouchScale,
                    weaponKickZ = recoilKick,
                )
            )
        }

        // 11. Default Heroic Breathing Idle (weapon low-ready across right side, unobstructed face facing -Z)
        val breath = sin(animPhase * 1.45f)
        val scan = sin(animPhase * 0.58f)
        val lean = if (isCrouching) -14f else -2f + breath * 0.8f
        val stateLabel = when {
            weaponSwitchProgress > 0f -> "SWITCH"
            isCrouching -> "CROUCH"
            abs(turnRateDeg) > 12f -> "TURN"
            else -> "IDLE"
        }
        return clampPose(
            CharacterPose(
                stateName = stateLabel,
                bobY = breath * 0.016f,
                torsoLeanX = lean,
                shoulderTwistDeg = cos(animPhase * 0.58f) * 4f + turnLean,
                headYawDeg = scan * 9f,
                headPitchDeg = -lean * 0.6f + breath * 1.6f,
                leftLegDeg = 6f,
                rightLegDeg = -5f,
                leftKneeDeg = if (isCrouching) -34f else -6f,
                rightKneeDeg = if (isCrouching) -28f else -6f,
                leftArmDeg = 22f + breath * 2f,
                leftElbowDeg = 28f,
                leftArmYawDeg = -8f,
                leftArmRollZ = -6f,
                rightArmDeg = 50f + breath * 2f,
                rightElbowDeg = 32f,
                rightArmYawDeg = 10f,
                rightArmRollZ = 4f,
                weaponTiltDeg = -18f - switchDip,
                weaponYawDeg = 6f,
                crouchScaleY = crouchScale,
                weaponKickZ = recoilKick,
            )
        )
    }
}
