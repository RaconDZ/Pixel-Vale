package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Direction {
    UP, DOWN, LEFT, RIGHT;

    companion object {
        fun fromRaw(raw: String): Direction =
            entries.firstOrNull { it.name == raw } ?: DOWN
    }
}

enum class MapZone(val id: String, val displayName: String, val isDangerZone: Boolean) {
    OAKHAVEN_VILLAGE("oakhaven_village", "Oakhaven Village", false),
    WHISPERING_WOODS("whispering_woods", "Whispering Woods", true),
    OBSIDIAN_CRYPT("obsidian_crypt", "Obsidian Crypt", true);

    companion object {
        fun fromId(raw: String): MapZone =
            entries.firstOrNull { it.id == raw } ?: OAKHAVEN_VILLAGE
    }
}

enum class HeroClass(
    val displayName: String,
    val tier2Name: String,
    val tier3Name: String,
    val roleTag: String,
    val summary: String,
    val starterWeaponId: String,
    val starterHp: Long,
    val starterMp: Long,
    val starterAtk: Long,
    val starterDef: Long,
    val starterSpd: Long
) {
    BLADE_VANGUARD(
        displayName = "Blade Vanguard",
        tier2Name = "Astral Paladin",
        tier3Name = "Celestial Blademaster",
        roleTag = "Swords & Holy Aegis",
        summary = "High HP & armored swordplay; evolves to channel radiant light slashes.",
        starterWeaponId = "wooden_sword",
        starterHp = 74L,
        starterMp = 20L,
        starterAtk = 14L,
        starterDef = 8L,
        starterSpd = 9L
    ),
    ARCANE_WEAVER(
        displayName = "Arcane Weaver",
        tier2Name = "Chrono Archmage",
        tier3Name = "Astral Seraph",
        roleTag = "Elemental & Star Magic",
        summary = "Massive MP & devastating elemental spells; evolves into celestial meteor magic.",
        starterWeaponId = "apprentice_wand",
        starterHp = 54L,
        starterMp = 40L,
        starterAtk = 13L,
        starterDef = 5L,
        starterSpd = 12L
    ),
    SPELLBLADE(
        displayName = "Spellblade",
        tier2Name = "Runic Valkyrie",
        tier3Name = "Eclipse Sovereign",
        roleTag = "Swords & Magic Hybrid",
        summary = "Agile enchanted swordsmanship & fire/arcane arts; balanced growth.",
        starterWeaponId = "wooden_sword",
        starterHp = 64L,
        starterMp = 30L,
        starterAtk = 13L,
        starterDef = 6L,
        starterSpd = 11L
    );

    fun titleForTier(tier: Int): String = when (tier.coerceIn(1, 3)) {
        1 -> displayName
        2 -> tier2Name
        else -> tier3Name
    }

    companion object {
        fun fromRaw(raw: String): HeroClass =
            entries.firstOrNull { it.name == raw } ?: SPELLBLADE
    }
}

enum class VfxType {
    NONE,
    SWORD_SLASH,
    FIRE_BURST,
    ARCANE_NOVA,
    HOLY_LIGHT,
    ECLIPSE_CLEAVE,
    GUARD_BARRIER,
    ENEMY_STRIKE,
    ENEMY_BREATH,
    BURST_FINISHER,
    PARRY_COUNTER
}

data class EvolutionBonus(
    val nextTier: Int,
    val newTitle: String,
    val bonusHp: Long,
    val bonusMp: Long,
    val bonusAtk: Long,
    val bonusDef: Long,
    val bonusSpd: Long,
    val unlockedSkillName: String
)

@Keep
@IgnoreExtraProperties
data class SaveSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heroName: String = "Alden",
    val heroClass: String = HeroClass.SPELLBLADE.name,
    val classTier: Long = 1L,
    val mapId: String = MapZone.OAKHAVEN_VILLAGE.id,
    val posX: Long = 8L,
    val posY: Long = 8L,
    val facing: String = Direction.DOWN.name,
    val level: Long = 1L,
    val xp: Long = 0L,
    val totalXp: Long = 0L,
    val hp: Long = 64L,
    val maxHp: Long = 64L,
    val mp: Long = 30L,
    val maxMp: Long = 30L,
    val atk: Long = 13L,
    val def: Long = 6L,
    val spd: Long = 11L,
    val gold: Long = 50L,
    val potions: Long = 3L,
    val ethers: Long = 1L,
    val elixirs: Long = 0L,
    val weaponId: String = "wooden_sword",
    val armorId: String = "traveler_tunic",
    val ownedGear: List<String> = listOf("wooden_sword", "traveler_tunic"),
    val openedChests: List<String> = emptyList(),
    val defeatedBosses: List<String> = emptyList(),
    val seenCutscenes: List<String> = emptyList(),
    val discoveredLore: List<String> = emptyList(),
    val questStage: Long = 0L,
    val monstersSlain: Long = 0L,
    val gender: String = "Male",
    val race: String = "Human",
    val hairStyle: String = "Flow",
    val hairColor: String = "Black",
    val eyeColor: String = "Green",
    val faceFeature: String = "None",
    val outfitStyle: String = "Jerkin",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun heroClassEnum(): HeroClass = HeroClass.fromRaw(heroClass)

    fun classTitle(): String = heroClassEnum().titleForTier(classTier.toInt())

    fun xpToNextLevel(): Int = (level.toInt() * 45) + 30

    fun nextEvolutionXp(): Int? = when (classTier.toInt()) {
        1 -> 80
        2 -> 240
        else -> null
    }

    fun canEvolve(): Boolean {
        val req = nextEvolutionXp() ?: return false
        return totalXp >= req
    }

    fun totalAtk(): Int = atk.toInt() + GameCatalog.weaponById(weaponId).bonusAtk
    fun totalDef(): Int = def.toInt() + GameCatalog.armorById(armorId).bonusDef
    fun totalSpd(): Int = spd.toInt() + GameCatalog.armorById(armorId).bonusSpd

    fun availableSkills(): List<HeroSkill> {
        val cls = heroClassEnum()
        val tier = classTier.toInt()
        return GameCatalog.skills.filter { skill ->
            (skill.requiredClass == null || skill.requiredClass == cls) &&
                tier >= skill.minTier
        }
    }
}

enum class GearSlot { WEAPON, ARMOR }

enum class WeaponStyle { SWORD, MAGIC }

data class GearItem(
    val id: String,
    val name: String,
    val slot: GearSlot,
    val weaponStyle: WeaponStyle = WeaponStyle.SWORD,
    val bonusAtk: Int = 0,
    val bonusDef: Int = 0,
    val bonusSpd: Int = 0,
    val price: Int = 0,
    val description: String = ""
)

enum class ElementType { PHYSICAL, FIRE, ARCANE, HOLY }

data class HeroSkill(
    val id: String,
    val name: String,
    val mpCost: Int,
    val minLevel: Int,
    val minTier: Int = 1,
    val requiredClass: HeroClass? = null,
    val element: ElementType,
    val powerMultiplier: Float,
    val vfxType: VfxType,
    val isHeal: Boolean = false,
    val description: String
)

enum class EnemyKind {
    MOSS_SLIME,
    GOBLIN_RAIDER,
    THORN_TREANT,
    CRYPT_SKELETON,
    SHADOW_WISP,
    OBSIDIAN_GOLEM,
    DREAD_MALAKOR
}

data class EnemyTemplate(
    val kind: EnemyKind,
    val name: String,
    val maxHp: Int,
    val atk: Int,
    val def: Int,
    val spd: Int,
    val xpReward: Int,
    val goldReward: Int,
    val weakness: ElementType?,
    val isBoss: Boolean = false,
    val dropPotionChance: Float = 0.25f
)

object GameCatalog {
    val weapons = listOf(
        GearItem("wooden_sword", "Oak Training Blade", GearSlot.WEAPON, WeaponStyle.SWORD, bonusAtk = 3, price = 0, description = "Balanced wooden sword for aspiring knights."),
        GearItem("apprentice_wand", "Starlight Wand", GearSlot.WEAPON, WeaponStyle.MAGIC, bonusAtk = 4, price = 0, description = "Crystal-tipped rod channeling pure mana."),
        GearItem("iron_blade", "Azure Katana", GearSlot.WEAPON, WeaponStyle.SWORD, bonusAtk = 8, price = 85, description = "Sleek tempered blade infused with windsteel."),
        GearItem("sapphire_staff", "Sapphire Spellstaff", GearSlot.WEAPON, WeaponStyle.MAGIC, bonusAtk = 9, price = 90, description = "Amplifies elemental and arcane spells."),
        GearItem("runic_broadsword", "Runic Valkyrie Blade", GearSlot.WEAPON, WeaponStyle.SWORD, bonusAtk = 15, price = 210, description = "Etched with azure runes to cleave armor."),
        GearItem("astral_grimoire", "Astral Grimoire", GearSlot.WEAPON, WeaponStyle.MAGIC, bonusAtk = 16, price = 220, description = "Ancient tome crackling with starlight runes."),
        GearItem("sunfire_greatsword", "Sunfire Excalibur", GearSlot.WEAPON, WeaponStyle.SWORD, bonusAtk = 26, price = 420, description = "Radiant anime relic blade forged against wyrms."),
        GearItem("seraphic_rod", "Seraphic Celestial Rod", GearSlot.WEAPON, WeaponStyle.MAGIC, bonusAtk = 27, price = 430, description = "Divine scepter radiating golden starfire.")
    )

    val armors = listOf(
        GearItem("traveler_tunic", "Traveler Cloak", GearSlot.ARMOR, bonusDef = 2, bonusSpd = 1, price = 0, description = "Flowing azure cloak worn by Vale wanderers."),
        GearItem("leather_jerkin", "Gale Brigandine", GearSlot.ARMOR, bonusDef = 6, bonusSpd = 2, price = 80, description = "Light cel-steel plates keeping speed sharp."),
        GearItem("knight_mail", "Citadel Warden Coat", GearSlot.ARMOR, bonusDef = 13, bonusSpd = 1, price = 200, description = "Ornate coat worn by Sky Citadel knights."),
        GearItem("dragonplate", "Astral Seraph Vestments", GearSlot.ARMOR, bonusDef = 22, bonusSpd = 3, price = 400, description = "Star-woven armor blessed against dragonfire.")
    )

    val skills = listOf(
        HeroSkill(
            id = "power_slash",
            name = "Crescent Slash",
            mpCost = 4,
            minLevel = 1,
            minTier = 1,
            element = ElementType.PHYSICAL,
            powerMultiplier = 1.65f,
            vfxType = VfxType.SWORD_SLASH,
            description = "Sweeping anime blade arc dealing 1.65x sword damage."
        ),
        HeroSkill(
            id = "ember_bolt",
            name = "Crimson Flare",
            mpCost = 6,
            minLevel = 1,
            minTier = 1,
            element = ElementType.FIRE,
            powerMultiplier = 1.55f,
            vfxType = VfxType.FIRE_BURST,
            description = "Ignites a blazing fire burst. 2x vs Slimes, Treants & Undead!"
        ),
        HeroSkill(
            id = "mend_light",
            name = "Sakura Mend",
            mpCost = 7,
            minLevel = 1,
            minTier = 1,
            element = ElementType.HOLY,
            powerMultiplier = 1.0f,
            vfxType = VfxType.HOLY_LIGHT,
            isHeal = true,
            description = "Golden blossoms restore 48% of your Max HP."
        ),
        HeroSkill(
            id = "arcane_nova",
            name = "Starlight Nova",
            mpCost = 10,
            minLevel = 2,
            minTier = 1,
            element = ElementType.ARCANE,
            powerMultiplier = 2.05f,
            vfxType = VfxType.ARCANE_NOVA,
            description = "Summons a rotating magic circle that pierces defense."
        ),
        // Tier 2 Evolved Class Signatures
        HeroSkill(
            id = "solar_cross",
            name = "Solar Cross",
            mpCost = 12,
            minLevel = 1,
            minTier = 2,
            requiredClass = HeroClass.BLADE_VANGUARD,
            element = ElementType.HOLY,
            powerMultiplier = 2.45f,
            vfxType = VfxType.HOLY_LIGHT,
            description = "Paladin Evolved Art: Twin holy sword beams!"
        ),
        HeroSkill(
            id = "starlight_tempest",
            name = "Starlight Tempest",
            mpCost = 13,
            minLevel = 1,
            minTier = 2,
            requiredClass = HeroClass.ARCANE_WEAVER,
            element = ElementType.ARCANE,
            powerMultiplier = 2.6f,
            vfxType = VfxType.ARCANE_NOVA,
            description = "Archmage Evolved Art: Astral meteors shatter foes!"
        ),
        HeroSkill(
            id = "frostfire_crescent",
            name = "Frostfire Crescent",
            mpCost = 12,
            minLevel = 1,
            minTier = 2,
            requiredClass = HeroClass.SPELLBLADE,
            element = ElementType.FIRE,
            powerMultiplier = 2.45f,
            vfxType = VfxType.ECLIPSE_CLEAVE,
            description = "Valkyrie Evolved Art: Enchanted fire-blade wave!"
        ),
        // Tier 3 Ultimate Class Signatures
        HeroSkill(
            id = "heavenly_judgment",
            name = "Heavenly Judgment",
            mpCost = 16,
            minLevel = 1,
            minTier = 3,
            requiredClass = HeroClass.BLADE_VANGUARD,
            element = ElementType.HOLY,
            powerMultiplier = 3.2f,
            vfxType = VfxType.ECLIPSE_CLEAVE,
            description = "Blademaster Ultimate: Celestial sword rain!"
        ),
        HeroSkill(
            id = "celestial_nova",
            name = "Celestial Nova",
            mpCost = 18,
            minLevel = 1,
            minTier = 3,
            requiredClass = HeroClass.ARCANE_WEAVER,
            element = ElementType.ARCANE,
            powerMultiplier = 3.35f,
            vfxType = VfxType.ARCANE_NOVA,
            description = "Seraph Ultimate: Supernova starlight blast!"
        ),
        HeroSkill(
            id = "eclipse_blade",
            name = "Eclipse Blade",
            mpCost = 16,
            minLevel = 1,
            minTier = 3,
            requiredClass = HeroClass.SPELLBLADE,
            element = ElementType.ARCANE,
            powerMultiplier = 3.2f,
            vfxType = VfxType.ECLIPSE_CLEAVE,
            description = "Sovereign Ultimate: Twin void-magic slash!"
        )
    )

    val enemies = mapOf(
        EnemyKind.MOSS_SLIME to EnemyTemplate(
            kind = EnemyKind.MOSS_SLIME,
            name = "Spirit Slime",
            maxHp = 34,
            atk = 10,
            def = 3,
            spd = 7,
            xpReward = 26,
            goldReward = 20,
            weakness = ElementType.FIRE,
            dropPotionChance = 0.30f
        ),
        EnemyKind.GOBLIN_RAIDER to EnemyTemplate(
            kind = EnemyKind.GOBLIN_RAIDER,
            name = "Shadow Imp",
            maxHp = 46,
            atk = 14,
            def = 5,
            spd = 13,
            xpReward = 38,
            goldReward = 30,
            weakness = ElementType.ARCANE,
            dropPotionChance = 0.35f
        ),
        EnemyKind.THORN_TREANT to EnemyTemplate(
            kind = EnemyKind.THORN_TREANT,
            name = "Elder Thorn Treant",
            maxHp = 118,
            atk = 19,
            def = 9,
            spd = 8,
            xpReward = 105,
            goldReward = 95,
            weakness = ElementType.FIRE,
            isBoss = true,
            dropPotionChance = 1.0f
        ),
        EnemyKind.CRYPT_SKELETON to EnemyTemplate(
            kind = EnemyKind.CRYPT_SKELETON,
            name = "Cursed Knight",
            maxHp = 68,
            atk = 21,
            def = 8,
            spd = 12,
            xpReward = 58,
            goldReward = 45,
            weakness = ElementType.HOLY,
            dropPotionChance = 0.30f
        ),
        EnemyKind.SHADOW_WISP to EnemyTemplate(
            kind = EnemyKind.SHADOW_WISP,
            name = "Astral Phantom",
            maxHp = 60,
            atk = 23,
            def = 6,
            spd = 18,
            xpReward = 66,
            goldReward = 55,
            weakness = ElementType.ARCANE,
            dropPotionChance = 0.35f
        ),
        EnemyKind.OBSIDIAN_GOLEM to EnemyTemplate(
            kind = EnemyKind.OBSIDIAN_GOLEM,
            name = "Rune Sentinel",
            maxHp = 108,
            atk = 25,
            def = 16,
            spd = 6,
            xpReward = 90,
            goldReward = 80,
            weakness = ElementType.ARCANE,
            dropPotionChance = 0.45f
        ),
        EnemyKind.DREAD_MALAKOR to EnemyTemplate(
            kind = EnemyKind.DREAD_MALAKOR,
            name = "Crimson Wyrm Malakor",
            maxHp = 250,
            atk = 28,
            def = 12,
            spd = 15,
            xpReward = 320,
            goldReward = 360,
            weakness = ElementType.ARCANE,
            isBoss = true,
            dropPotionChance = 1.0f
        )
    )

    fun newSlotForClass(
        slotId: String,
        userId: String,
        heroName: String,
        heroClass: HeroClass,
        gender: String = "Male",
        race: String = "Human",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green",
        faceFeature: String = "None",
        outfitStyle: String = "Jerkin"
    ): SaveSlot {
        val raceHpBonus = when (race) { "Dwarf" -> 6L; "Orc" -> 2L; else -> 0L }
        val raceMpBonus = when (race) { "Elf" -> 4L; else -> 0L }
        val raceAtkBonus = when (race) { "Orc", "Demon" -> 3L; else -> 0L }
        val raceDefBonus = when (race) { "Dwarf" -> 2L; else -> 0L }
        val raceSpdBonus = when (race) { "Elf", "Demon" -> 2L; else -> 0L }

        return SaveSlot(
            id = slotId,
            userId = userId,
            heroName = heroName,
            heroClass = heroClass.name,
            classTier = 1L,
            hp = heroClass.starterHp + raceHpBonus,
            maxHp = heroClass.starterHp + raceHpBonus,
            mp = heroClass.starterMp + raceMpBonus,
            maxMp = heroClass.starterMp + raceMpBonus,
            atk = heroClass.starterAtk + raceAtkBonus,
            def = heroClass.starterDef + raceDefBonus,
            spd = heroClass.starterSpd + raceSpdBonus,
            weaponId = heroClass.starterWeaponId,
            armorId = "traveler_tunic",
            ownedGear = listOf(heroClass.starterWeaponId, "traveler_tunic"),
            gender = gender,
            race = race,
            hairStyle = hairStyle,
            hairColor = hairColor,
            eyeColor = eyeColor,
            faceFeature = faceFeature,
            outfitStyle = outfitStyle
        )
    }

    fun evolutionBonusFor(heroClass: HeroClass, currentTier: Int): EvolutionBonus? {
        return when (currentTier) {
            1 -> when (heroClass) {
                HeroClass.BLADE_VANGUARD -> EvolutionBonus(2, heroClass.tier2Name, 20L, 8L, 4L, 4L, 1L, "Solar Cross")
                HeroClass.ARCANE_WEAVER -> EvolutionBonus(2, heroClass.tier2Name, 12L, 18L, 6L, 2L, 3L, "Starlight Tempest")
                HeroClass.SPELLBLADE -> EvolutionBonus(2, heroClass.tier2Name, 16L, 14L, 5L, 3L, 3L, "Frostfire Crescent")
            }
            2 -> when (heroClass) {
                HeroClass.BLADE_VANGUARD -> EvolutionBonus(3, heroClass.tier3Name, 30L, 12L, 7L, 5L, 2L, "Heavenly Judgment")
                HeroClass.ARCANE_WEAVER -> EvolutionBonus(3, heroClass.tier3Name, 18L, 26L, 9L, 3L, 4L, "Celestial Nova")
                HeroClass.SPELLBLADE -> EvolutionBonus(3, heroClass.tier3Name, 22L, 18L, 8L, 4L, 5L, "Eclipse Blade")
            }
            else -> null
        }
    }

    fun weaponById(id: String): GearItem =
        weapons.firstOrNull { it.id == id } ?: weapons.first()

    fun armorById(id: String): GearItem =
        armors.firstOrNull { it.id == id } ?: armors.first()

    fun questObjective(questStage: Int): String = when (questStage) {
        0 -> "Speak with Elder Rowan in Oakhaven Village."
        1 -> "Defeat the Elder Thorn Treant in Whispering Woods."
        2 -> "Enter Obsidian Sanctuary and slay Crimson Wyrm Malakor."
        else -> "Peace restored to Pixel Vale! Master your evolved class."
    }
}
