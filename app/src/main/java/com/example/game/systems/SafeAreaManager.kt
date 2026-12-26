package com.example.game.systems

import kotlin.math.hypot
import kotlin.random.Random

class SafeAreaManager {
    var centerX: Float = 0f
    var centerZ: Float = 0f
    var currentRadius: Float = 96f
    var targetCenterX: Float = 0f
    var targetCenterZ: Float = 0f
    var targetRadius: Float = 62f
    var startRadius: Float = 96f
    var phase: Int = 1
    var isShrinking: Boolean = false
    var timer: Float = 18f
    private var shrinkDuration: Float = 24f
    private var shrinkElapsed: Float = 0f
    private var maxShift: Float = 28f

    private var phaseRadii = floatArrayOf(96f, 64f, 40f, 22f, 10f, 4f)

    fun reset(enabled: Boolean, mapHalfSize: Float = 110f) {
        val isBig = mapHalfSize > 160f
        phaseRadii = if (isBig) {
            floatArrayOf(mapHalfSize * 0.88f, mapHalfSize * 0.62f, mapHalfSize * 0.40f, mapHalfSize * 0.24f, mapHalfSize * 0.12f, 8f)
        } else {
            floatArrayOf(96f, 64f, 40f, 22f, 10f, 4f)
        }
        maxShift = if (isBig) mapHalfSize * 0.34f else 28f
        centerX = 0f
        centerZ = 0f
        targetCenterX = Random.nextFloat() * maxShift - maxShift * 0.5f
        targetCenterZ = Random.nextFloat() * maxShift - maxShift * 0.5f
        currentRadius = if (enabled) phaseRadii[0] else mapHalfSize + 10f
        startRadius = currentRadius
        targetRadius = if (enabled) phaseRadii[1] else mapHalfSize + 10f
        phase = 1
        isShrinking = false
        timer = if (isBig) 22f else 16f
        shrinkElapsed = 0f
        shrinkDuration = if (isBig) 30f else 22f
    }

    fun update(dt: Float, enabled: Boolean) {
        if (!enabled) return
        if (!isShrinking) {
            timer -= dt
            if (timer <= 0f) {
                isShrinking = true
                startRadius = currentRadius
                shrinkElapsed = 0f
                shrinkDuration = ((if (maxShift > 40f) 32f else 24f) - phase * 2f).coerceAtLeast(14f)
            }
        } else {
            shrinkElapsed += dt
            val t = (shrinkElapsed / shrinkDuration).coerceIn(0f, 1f)
            currentRadius = startRadius + (targetRadius - startRadius) * t
            centerX += (targetCenterX - centerX) * dt * 0.14f
            centerZ += (targetCenterZ - centerZ) * dt * 0.14f
            timer = (shrinkDuration - shrinkElapsed).coerceAtLeast(0f)
            if (t >= 1f) {
                isShrinking = false
                phase = (phase + 1).coerceAtMost(phaseRadii.lastIndex)
                targetRadius = phaseRadii[minOf(phase, phaseRadii.lastIndex)]
                val jitter = if (maxShift > 40f) 28f else 14f
                targetCenterX = (centerX + (Random.nextFloat() * jitter - jitter * 0.5f)).coerceIn(-maxShift, maxShift)
                targetCenterZ = (centerZ + (Random.nextFloat() * jitter - jitter * 0.5f)).coerceIn(-maxShift, maxShift)
                timer = if (maxShift > 40f) 18f else 14f
            }
        }
    }

    fun isOutside(x: Float, z: Float): Boolean = hypot(x - centerX, z - centerZ) > currentRadius

    fun damagePerSecond(): Float = 2.5f + (phase - 1) * 2.2f
}
