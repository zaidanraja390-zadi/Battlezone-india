package com.example.game.systems

import com.example.game.model.EquipmentType
import com.example.game.model.InventorySlotItem
import com.example.game.model.LootItemState
import com.example.game.model.WeaponDef

class InventoryManager {
    val weaponSlots: MutableList<WeaponDef> = mutableListOf()
    val magAmmo: MutableMap<String, Int> = mutableMapOf()
    val reserveAmmo: MutableMap<String, Int> = mutableMapOf()
    var activeSlotIndex: Int = 0
    var medkitCount: Int = 2
    var energyPackCount: Int = 1
    var shieldCellCount: Int = 1
    var backpackTier: Int = 1

    fun reset(primaryWeaponId: String, isTraining: Boolean) {
        weaponSlots.clear()
        magAmmo.clear()
        reserveAmmo.clear()
        val primary = EquipmentManager.weaponById(if (isTraining) "abhyas_trainer" else primaryWeaponId)
        val secondary = EquipmentManager.weaponById(if (primary.id == "vajra_smg") "agni_shotgun" else "vajra_smg")
        val sidearm = EquipmentManager.weaponById("shakti_pistol")
        weaponSlots.addAll(listOf(primary, secondary, sidearm))
        weaponSlots.forEach { w ->
            magAmmo[w.id] = w.magSize
            reserveAmmo[w.id] = if (isTraining) 999 else w.magSize * 4
        }
        activeSlotIndex = 0
        medkitCount = if (isTraining) 5 else 2
        energyPackCount = if (isTraining) 5 else 1
        shieldCellCount = if (isTraining) 5 else 1
        backpackTier = 1
    }

    fun activeWeapon(): WeaponDef = weaponSlots.getOrElse(activeSlotIndex) { EquipmentManager.weaponById("rudra_ar") }
    fun currentMag(): Int = magAmmo[activeWeapon().id] ?: 0
    fun currentReserve(): Int = reserveAmmo[activeWeapon().id] ?: 0

    fun consumeBullet(isTraining: Boolean): Boolean {
        val w = activeWeapon()
        val cur = magAmmo[w.id] ?: 0
        if (cur <= 0) return false
        magAmmo[w.id] = if (isTraining && cur <= 1) w.magSize else cur - 1
        return true
    }

    fun finishReload() {
        val w = activeWeapon()
        val cur = magAmmo[w.id] ?: 0
        val res = reserveAmmo[w.id] ?: 0
        val need = w.magSize - cur
        val take = minOf(need, res)
        magAmmo[w.id] = cur + take
        reserveAmmo[w.id] = (res - take).coerceAtLeast(0)
    }

    fun switchWeapon(slot: Int? = null): WeaponDef {
        if (weaponSlots.isEmpty()) return EquipmentManager.weaponById("rudra_ar")
        activeSlotIndex = if (slot != null) {
            slot.coerceIn(0, weaponSlots.lastIndex)
        } else {
            (activeSlotIndex + 1) % weaponSlots.size
        }
        return activeWeapon()
    }

    fun collectLoot(loot: LootItemState, healthManager: HealthManager): String {
        val maxConsumable = 4 + backpackTier * 2
        return when (loot.type) {
            EquipmentType.WEAPON -> {
                val w = EquipmentManager.weaponById(loot.weaponId ?: "rudra_ar")
                val existing = weaponSlots.indexOfFirst { it.id == w.id }
                if (existing >= 0) {
                    reserveAmmo[w.id] = (reserveAmmo[w.id] ?: 0) + w.magSize * 2
                    "+${w.magSize * 2} ammo for ${w.name}"
                } else {
                    if (weaponSlots.size < 3) {
                        weaponSlots.add(w)
                        activeSlotIndex = weaponSlots.lastIndex
                    } else {
                        weaponSlots[activeSlotIndex] = w
                    }
                    magAmmo[w.id] = w.magSize
                    reserveAmmo[w.id] = (reserveAmmo[w.id] ?: 0) + w.magSize * 3
                    "Equipped ${w.name}"
                }
            }
            EquipmentType.MEDKIT -> {
                medkitCount = (medkitCount + loot.amount).coerceAtMost(maxConsumable)
                "Picked up Health Kit (+${loot.amount})"
            }
            EquipmentType.ENERGY -> {
                energyPackCount = (energyPackCount + loot.amount).coerceAtMost(maxConsumable)
                "Picked up Energy Pack (+${loot.amount})"
            }
            EquipmentType.SHIELD -> {
                shieldCellCount = (shieldCellCount + loot.amount).coerceAtMost(maxConsumable)
                healthManager.shield = (healthManager.shield + 25f).coerceAtMost(healthManager.maxShield)
                "Tactical Shield +25"
            }
            EquipmentType.HELMET -> {
                healthManager.helmetTier = maxOf(healthManager.helmetTier, loot.tier)
                "Helmet Lv.${healthManager.helmetTier} equipped"
            }
            EquipmentType.VEST -> {
                healthManager.vestTier = maxOf(healthManager.vestTier, loot.tier)
                healthManager.shield = (healthManager.shield + 20f).coerceAtMost(healthManager.maxShield)
                "Armor Vest Lv.${healthManager.vestTier} equipped"
            }
            EquipmentType.BACKPACK -> {
                backpackTier = maxOf(backpackTier, loot.tier)
                "Backpack Lv.$backpackTier equipped"
            }
            EquipmentType.AMMO -> {
                weaponSlots.forEach { w ->
                    reserveAmmo[w.id] = (reserveAmmo[w.id] ?: 0) + w.magSize
                }
                "Ammo resupplied"
            }
        }
    }

    fun buildSlotItems(healthManager: HealthManager): List<InventorySlotItem> {
        val list = mutableListOf<InventorySlotItem>()
        weaponSlots.forEachIndexed { idx, w ->
            list.add(
                InventorySlotItem(
                    id = "w_${w.id}",
                    name = "${w.name} (${magAmmo[w.id] ?: 0}/${reserveAmmo[w.id] ?: 0})",
                    type = EquipmentType.WEAPON,
                    quantity = 1,
                    tier = 1,
                    weaponId = w.id,
                    equipped = idx == activeSlotIndex,
                )
            )
        }
        list.add(InventorySlotItem("medkit", "Health Kit (+50 HP)", EquipmentType.MEDKIT, medkitCount))
        list.add(InventorySlotItem("shield", "Shield Cell (+45 Armor)", EquipmentType.SHIELD, shieldCellCount))
        list.add(InventorySlotItem("energy", "Energy Pack (+100 Stamina)", EquipmentType.ENERGY, energyPackCount))
        list.add(InventorySlotItem("helm", "Combat Helmet", EquipmentType.HELMET, 1, tier = healthManager.helmetTier, equipped = true))
        list.add(InventorySlotItem("vest", "Tactical Vest", EquipmentType.VEST, 1, tier = healthManager.vestTier, equipped = true))
        list.add(InventorySlotItem("pack", "Field Backpack", EquipmentType.BACKPACK, 1, tier = backpackTier, equipped = true))
        return list
    }
}
