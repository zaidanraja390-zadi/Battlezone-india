package com.example.game.systems

import com.example.game.model.AccessoryDef
import com.example.game.model.CharacterDef
import com.example.game.model.CharacterOutfit
import com.example.game.model.HairStyleDef
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponDef
import com.example.game.model.WeaponSkin

object EquipmentManager {

    val weapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "rudra_ar",
            name = "Rudra AR-7",
            category = WeaponCategory.ASSAULT,
            damage = 22f,
            fireRate = 7.5f,
            magSize = 30,
            reloadTime = 1.65f,
            range = 105f,
            spread = 0.022f,
            zoomFov = 36f,
            unlockLevel = 1,
            description = "Balanced mid-to-long range assault rifle with crisp recoil.",
        ),
        WeaponDef(
            id = "vajra_smg",
            name = "Vajra SMG",
            category = WeaponCategory.SMG,
            damage = 14f,
            fireRate = 12.0f,
            magSize = 36,
            reloadTime = 1.35f,
            range = 52f,
            spread = 0.042f,
            zoomFov = 42f,
            unlockLevel = 1,
            description = "Rapid-fire compact SMG built for close village skirmishes.",
        ),
        WeaponDef(
            id = "agni_shotgun",
            name = "Agni Breacher",
            category = WeaponCategory.SHOTGUN,
            damage = 14f,
            fireRate = 1.45f,
            magSize = 8,
            reloadTime = 2.0f,
            range = 28f,
            spread = 0.088f,
            pellets = 6,
            zoomFov = 45f,
            unlockLevel = 1,
            description = "Heavy scatter shotgun devastating inside warehouses.",
        ),
        WeaponDef(
            id = "drona_dmr",
            name = "Drona Marksman",
            category = WeaponCategory.MARKSMAN,
            damage = 54f,
            fireRate = 1.6f,
            magSize = 10,
            reloadTime = 2.1f,
            range = 160f,
            spread = 0.006f,
            zoomFov = 22f,
            unlockLevel = 2,
            description = "Precision long-range rifle for ridge overwatch.",
        ),
        WeaponDef(
            id = "shakti_pistol",
            name = "Shakti 9mm",
            category = WeaponCategory.SIDEARM,
            damage = 16f,
            fireRate = 4.2f,
            magSize = 15,
            reloadTime = 1.15f,
            range = 42f,
            spread = 0.032f,
            zoomFov = 44f,
            unlockLevel = 1,
            description = "Reliable backup sidearm with fast draw speed.",
        ),
        WeaponDef(
            id = "abhyas_trainer",
            name = "Abhyas Carbine",
            category = WeaponCategory.TRAINING,
            damage = 28f,
            fireRate = 6.0f,
            magSize = 40,
            reloadTime = 1.0f,
            range = 130f,
            spread = 0.01f,
            zoomFov = 34f,
            unlockLevel = 1,
            description = "Low-recoil calibration carbine for training targets.",
        ),
    )

    val weaponSkins: List<WeaponSkin> = listOf(
        WeaponSkin("carbon_steel", "Carbon Steel", floatArrayOf(0.14f, 0.16f, 0.19f), floatArrayOf(0.42f, 0.45f, 0.50f), 0),
        WeaponSkin("saffron_blaze", "FDE Copper", floatArrayOf(0.19f, 0.18f, 0.17f), floatArrayOf(0.70f, 0.44f, 0.24f), 0),
        WeaponSkin("electric_cobalt", "Slate Gunmetal", floatArrayOf(0.13f, 0.17f, 0.21f), floatArrayOf(0.38f, 0.52f, 0.62f), 450),
        WeaponSkin("crimson_tiger", "Oxblood Cerakote", floatArrayOf(0.28f, 0.13f, 0.13f), floatArrayOf(0.68f, 0.56f, 0.34f), 700),
        WeaponSkin("arctic_ghost", "Tungsten Arctic", floatArrayOf(0.56f, 0.59f, 0.62f), floatArrayOf(0.26f, 0.32f, 0.38f), 900),
    )

    val characters: List<CharacterDef> = listOf(
        CharacterDef(
            id = "aarav",
            name = "Aarav",
            callsign = "STORM-1",
            bio = "High-altitude recon specialist raised in the Western Ghats.",
            skinRgb = floatArrayOf(0.68f, 0.48f, 0.35f),
            defaultHairColor = floatArrayOf(0.08f, 0.08f, 0.09f),
            defaultOutfitId = "vanguard_orange",
        ),
        CharacterDef(
            id = "kavya",
            name = "Kavya",
            callsign = "NOVA-4",
            bio = "Tactical breacher known for fearless urban control.",
            skinRgb = floatArrayOf(0.74f, 0.55f, 0.42f),
            defaultHairColor = floatArrayOf(0.13f, 0.09f, 0.08f),
            defaultOutfitId = "sentinel_blue",
        ),
        CharacterDef(
            id = "rohan",
            name = "Rohan",
            callsign = "IRON-7",
            bio = "Armored desert scout who excels in long-range defense.",
            skinRgb = floatArrayOf(0.59f, 0.41f, 0.29f),
            defaultHairColor = floatArrayOf(0.06f, 0.06f, 0.07f),
            defaultOutfitId = "desert_khaki",
        ),
        CharacterDef(
            id = "meera",
            name = "Meera",
            callsign = "FROST-9",
            bio = "Precision sharpshooter trained for sub-zero ridge ops.",
            skinRgb = floatArrayOf(0.78f, 0.61f, 0.49f),
            defaultHairColor = floatArrayOf(0.20f, 0.13f, 0.10f),
            defaultOutfitId = "crimson_viper",
        ),
    )

    val outfits: List<CharacterOutfit> = listOf(
        CharacterOutfit("vanguard_orange", "Vanguard Cordura", floatArrayOf(0.18f, 0.19f, 0.21f), floatArrayOf(0.12f, 0.13f, 0.15f), floatArrayOf(0.72f, 0.43f, 0.23f), 0),
        CharacterOutfit("sentinel_blue", "Sentinel Slate", floatArrayOf(0.16f, 0.20f, 0.24f), floatArrayOf(0.11f, 0.14f, 0.17f), floatArrayOf(0.39f, 0.54f, 0.63f), 0),
        CharacterOutfit("desert_khaki", "Coyote Nomad", floatArrayOf(0.42f, 0.36f, 0.27f), floatArrayOf(0.27f, 0.23f, 0.18f), floatArrayOf(0.68f, 0.55f, 0.34f), 0),
        CharacterOutfit("crimson_viper", "Ranger Oxblood", floatArrayOf(0.29f, 0.15f, 0.15f), floatArrayOf(0.14f, 0.13f, 0.14f), floatArrayOf(0.64f, 0.30f, 0.27f), 600),
        CharacterOutfit("himalayan_slate", "Alpine Titanium", floatArrayOf(0.48f, 0.51f, 0.55f), floatArrayOf(0.22f, 0.25f, 0.29f), floatArrayOf(0.50f, 0.64f, 0.72f), 850),
    )

    val hairStyles: List<HairStyleDef> = listOf(
        HairStyleDef("crop", "Tactical Crop", 0),
        HairStyleDef("crest", "Swept Crest", 1),
        HairStyleDef("helm", "Ballistic Helm", 2),
        HairStyleDef("band", "Recon Band", 3),
    )

    val hairColors: List<Pair<String, FloatArray>> = listOf(
        "Charcoal" to floatArrayOf(0.08f, 0.08f, 0.09f),
        "Espresso" to floatArrayOf(0.21f, 0.14f, 0.10f),
        "Ash Gray" to floatArrayOf(0.46f, 0.48f, 0.51f),
        "Auburn" to floatArrayOf(0.42f, 0.23f, 0.15f),
        "Frost Slate" to floatArrayOf(0.30f, 0.36f, 0.42f),
    )

    val accessories: List<AccessoryDef> = listOf(
        AccessoryDef("visor", "Holo Visor", 0),
        AccessoryDef("goggles", "Tac Goggles", 1),
        AccessoryDef("mask", "Half Mask", 2),
        AccessoryDef("comms", "Comms Headset", 3),
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun skinById(id: String): WeaponSkin = weaponSkins.firstOrNull { it.id == id } ?: weaponSkins.first()
    fun characterById(id: String): CharacterDef = characters.firstOrNull { it.id == id } ?: characters.first()
    fun outfitById(id: String): CharacterOutfit = outfits.firstOrNull { it.id == id } ?: outfits.first()
    fun hairStyleById(id: String): HairStyleDef = hairStyles.firstOrNull { it.id == id } ?: hairStyles.first()
    fun accessoryById(id: String): AccessoryDef = accessories.firstOrNull { it.id == id } ?: accessories.first()

    fun upgradedDamage(weapon: WeaponDef, level: Int): Float {
        val bonus = 1f + (level.coerceIn(1, 5) - 1) * 0.08f
        return weapon.damage * bonus
    }

    fun armorDamageReduction(vestTier: Int, helmetTier: Int): Float {
        val vest = vestTier.coerceIn(0, 3) * 0.10f
        val helm = helmetTier.coerceIn(0, 3) * 0.05f
        return (vest + helm).coerceAtMost(0.45f)
    }
}
