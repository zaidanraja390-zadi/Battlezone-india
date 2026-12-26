package com.example.game.systems

class HealthManager {
    var health: Float = 100f
    var maxHealth: Float = 100f
    var shield: Float = 25f
    var maxShield: Float = 100f
    var energy: Float = 100f
    var helmetTier: Int = 1
    var vestTier: Int = 1
    var isHealing: Boolean = false
    var healTimer: Float = 0f
    var healDuration: Float = 1.8f
    private var healAmount: Float = 0f
    private var shieldAmount: Float = 0f
    var damageFlashAlpha: Float = 0f

    fun reset(startingShield: Float = 25f) {
        health = 100f
        maxHealth = 100f
        shield = startingShield
        maxShield = 100f
        energy = 100f
        helmetTier = 1
        vestTier = 1
        isHealing = false
        healTimer = 0f
        healAmount = 0f
        shieldAmount = 0f
        damageFlashAlpha = 0f
    }

    fun applyDamage(rawDamage: Float, ignoreArmor: Boolean = false): Float {
        if (health <= 0f) return 0f
        val reduced = if (ignoreArmor) {
            rawDamage
        } else {
            val dr = EquipmentManager.armorDamageReduction(vestTier, helmetTier)
            rawDamage * (1f - dr)
        }
        var remaining = reduced
        if (!ignoreArmor && shield > 0f) {
            val absorbed = minOf(shield, remaining * 0.65f)
            shield -= absorbed
            remaining -= absorbed
        }
        health = (health - remaining).coerceAtLeast(0f)
        damageFlashAlpha = (damageFlashAlpha + 0.55f).coerceAtMost(0.95f)
        return reduced
    }

    fun startHeal(hpRestore: Float, shieldRestore: Float = 0f, duration: Float = 1.8f): Boolean {
        if (isHealing) return false
        if (hpRestore > 0f && health >= maxHealth && shieldRestore <= 0f) return false
        if (shieldRestore > 0f && shield >= maxShield && hpRestore <= 0f) return false
        isHealing = true
        healTimer = 0f
        healDuration = duration
        healAmount = hpRestore
        shieldAmount = shieldRestore
        return true
    }

    fun cancelHeal() {
        isHealing = false
        healTimer = 0f
    }

    fun tick(dt: Float, isSprinting: Boolean, isMoving: Boolean): Boolean {
        var finishedHeal = false
        damageFlashAlpha = (damageFlashAlpha - dt * 2.2f).coerceAtLeast(0f)
        if (isSprinting && isMoving) {
            energy = (energy - dt * 11f).coerceAtLeast(0f)
        } else {
            energy = (energy + dt * 7.5f).coerceAtMost(100f)
        }
        if (isHealing) {
            healTimer += dt
            if (healTimer >= healDuration) {
                health = (health + healAmount).coerceAtMost(maxHealth)
                shield = (shield + shieldAmount).coerceAtMost(maxShield)
                isHealing = false
                healTimer = 0f
                finishedHeal = true
            }
        }
        return finishedHeal
    }

    fun healProgress(): Float = if (!isHealing) 0f else (healTimer / healDuration).coerceIn(0f, 1f)
}
