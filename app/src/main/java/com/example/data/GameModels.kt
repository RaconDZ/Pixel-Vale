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

enum class MapZone(val id: String, val displayName: String, val isDangerZone: Boolean, val isInterior: Boolean = false) {
    HERO_COTTAGE("hero_cottage", "Hero's Cottage", false, isInterior = true),
    OAKHAVEN_VILLAGE("oakhaven_village", "Oakhaven Village", false),
    BLACKSMITH_INTERIOR("blacksmith_interior", "Ember Forge", false, isInterior = true),
    INN_INTERIOR("inn_interior", "Starlight Inn", false, isInterior = true),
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
    val starterArmorId: String,
    val starterAccessoryId: String,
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
        starterWeaponId = "vanguard_oaken_blade",
        starterArmorId = "vanguard_brigandine",
        starterAccessoryId = "vanguard_iron_buckler",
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
        starterArmorId = "weaver_linen_robe",
        starterAccessoryId = "weaver_mana_prism",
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
        starterArmorId = "traveler_tunic",
        starterAccessoryId = "spellblade_ember_charm",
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
    val accessoryId: String = "",
    val ownedGear: List<String> = listOf("wooden_sword", "traveler_tunic"),
    val openedChests: List<String> = emptyList(),
    val defeatedBosses: List<String> = emptyList(),
    val seenCutscenes: List<String> = emptyList(),
    val discoveredLore: List<String> = emptyList(),
    val questStage: Long = 0L,
    val monstersSlain: Long = 0L,
    val gender: String = "Male",
    val race: String = "Human",
    val hairStyle: String = "Flowing",
    val hairColor: String = "Raven Black",
    val eyeColor: String = "Emerald Green",
    val faceFeature: String = "None",
    val outfitStyle: String = "Adventurer Tunic",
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

    fun effectiveAccessoryId(): String =
        accessoryId.ifBlank { heroClassEnum().starterAccessoryId }

    fun equippedGearList(): List<GearItem> = listOf(
        GameCatalog.weaponById(weaponId),
        GameCatalog.armorById(armorId),
        GameCatalog.accessoryById(effectiveAccessoryId(), heroClassEnum())
    )

    fun totalAtk(): Int = atk.toInt() + equippedGearList().sumOf { it.bonusAtk }
    fun totalDef(): Int = def.toInt() + equippedGearList().sumOf { it.bonusDef }
    fun totalSpd(): Int = spd.toInt() + equippedGearList().sumOf { it.bonusSpd }
    fun effectiveMaxHp(): Int = maxHp.toInt() + equippedGearList().sumOf { it.bonusHp }
    fun effectiveMaxMp(): Int = maxMp.toInt() + equippedGearList().sumOf { it.bonusMp }

    fun availableSkills(): List<HeroSkill> {
        val cls = heroClassEnum()
        val tier = classTier.toInt()
        return GameCatalog.skills.filter { skill ->
            (skill.requiredClass == null || skill.requiredClass == cls) &&
                tier >= skill.minTier
        }
    }
}

enum class GearSlot(val label: String) {
    WEAPON("Weapon"),
    ARMOR("Armor"),
    ACCESSORY("Relic")
}

enum class WeaponStyle { SWORD, MAGIC }

data class GearItem(
    val id: String,
    val name: String,
    val slot: GearSlot,
    val allowedClasses: Set<HeroClass> = HeroClass.entries.toSet(),
    val weaponStyle: WeaponStyle = WeaponStyle.SWORD,
    val bonusAtk: Int = 0,
    val bonusDef: Int = 0,
    val bonusSpd: Int = 0,
    val bonusHp: Int = 0,
    val bonusMp: Int = 0,
    val price: Int = 0,
    val perkSummary: String = "",
    val description: String = ""
) {
    fun isCompatibleWith(heroClass: HeroClass): Boolean = heroClass in allowedClasses
}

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
        // Blade Vanguard Exclusive Swords
        GearItem("vanguard_oaken_blade", "Oak Squire Sword", GearSlot.WEAPON, setOf(HeroClass.BLADE_VANGUARD), WeaponStyle.SWORD, bonusAtk = 4, bonusHp = 4, price = 0, description = "Sturdy broadblade balanced for Paladin guards."),
        GearItem("vanguard_sky_claymore", "Sky Citadel Claymore", GearSlot.WEAPON, setOf(HeroClass.BLADE_VANGUARD), WeaponStyle.SWORD, bonusAtk = 9, bonusHp = 12, price = 90, perkSummary = "+12 Max HP", description = "Heavy knight claymore forged by Oakhaven's smithy."),
        GearItem("vanguard_paladin_brand", "Radiant Paladin Brand", GearSlot.WEAPON, setOf(HeroClass.BLADE_VANGUARD), WeaponStyle.SWORD, bonusAtk = 17, bonusHp = 22, price = 215, perkSummary = "+22 Max HP", description = "Holy greatsword gleaming with sunlit dawn runes."),
        GearItem("sunfire_greatsword", "Sunfire Excalibur", GearSlot.WEAPON, setOf(HeroClass.BLADE_VANGUARD), WeaponStyle.SWORD, bonusAtk = 27, bonusHp = 35, price = 420, perkSummary = "+35 Max HP", description = "Radiant anime relic blade forged against wyrms."),

        // Arcane Weaver Exclusive Staves & Tomes
        GearItem("apprentice_wand", "Starlight Wand", GearSlot.WEAPON, setOf(HeroClass.ARCANE_WEAVER), WeaponStyle.MAGIC, bonusAtk = 4, bonusMp = 6, price = 0, description = "Crystal-tipped rod channeling pure mana."),
        GearItem("sapphire_staff", "Sapphire Spellstaff", GearSlot.WEAPON, setOf(HeroClass.ARCANE_WEAVER), WeaponStyle.MAGIC, bonusAtk = 10, bonusMp = 14, price = 90, perkSummary = "+14 Max MP", description = "Amplifies elemental and arcane spells."),
        GearItem("astral_grimoire", "Astral Grimoire", GearSlot.WEAPON, setOf(HeroClass.ARCANE_WEAVER), WeaponStyle.MAGIC, bonusAtk = 17, bonusMp = 24, price = 220, perkSummary = "+24 Max MP", description = "Ancient tome crackling with starlight runes."),
        GearItem("seraphic_rod", "Seraphic Celestial Rod", GearSlot.WEAPON, setOf(HeroClass.ARCANE_WEAVER), WeaponStyle.MAGIC, bonusAtk = 28, bonusMp = 36, price = 430, perkSummary = "+36 Max MP", description = "Divine scepter radiating golden starfire."),

        // Spellblade Exclusive Agile Runic Blades
        GearItem("wooden_sword", "Oak Training Blade", GearSlot.WEAPON, setOf(HeroClass.SPELLBLADE), WeaponStyle.SWORD, bonusAtk = 3, bonusSpd = 1, price = 0, description = "Nimble childhood wooden sword tuned for quick combos."),
        GearItem("iron_blade", "Azure Wind Katana", GearSlot.WEAPON, setOf(HeroClass.SPELLBLADE), WeaponStyle.SWORD, bonusAtk = 9, bonusSpd = 3, price = 85, perkSummary = "+3 SPD", description = "Sleek tempered blade infused with windsteel."),
        GearItem("runic_broadsword", "Runic Valkyrie Blade", GearSlot.WEAPON, setOf(HeroClass.SPELLBLADE), WeaponStyle.SWORD, bonusAtk = 16, bonusSpd = 4, bonusMp = 10, price = 215, perkSummary = "+4 SPD • +10 MP", description = "Etched with dual flame-and-frost runes."),
        GearItem("spellblade_eclipse_saber", "Eclipse Sovereign Saber", GearSlot.WEAPON, setOf(HeroClass.SPELLBLADE), WeaponStyle.SWORD, bonusAtk = 26, bonusSpd = 6, bonusMp = 18, price = 425, perkSummary = "+6 SPD • +18 MP", description = "Twin-edged astral katana weaving steel and starfire.")
    )

    val armors = listOf(
        // Blade Vanguard Heavy Plate
        GearItem("vanguard_brigandine", "Vanguard Brigandine", GearSlot.ARMOR, setOf(HeroClass.BLADE_VANGUARD), bonusDef = 3, bonusHp = 8, price = 0, description = "Reinforced leather-and-iron chestplate."),
        GearItem("vanguard_iron_cuirass", "Aegis Iron Cuirass", GearSlot.ARMOR, setOf(HeroClass.BLADE_VANGUARD), bonusDef = 7, bonusHp = 18, price = 85, perkSummary = "+18 Max HP", description = "Tempered forge cuirass built to weather heavy blows."),
        GearItem("knight_mail", "Citadel Warden Plate", GearSlot.ARMOR, setOf(HeroClass.BLADE_VANGUARD), bonusDef = 14, bonusSpd = 1, bonusHp = 28, price = 210, perkSummary = "+28 Max HP", description = "Ornate heavy plate worn by Sky Citadel knights."),
        GearItem("vanguard_celestial_aegis", "Celestial Aegis Plate", GearSlot.ARMOR, setOf(HeroClass.BLADE_VANGUARD), bonusDef = 24, bonusSpd = 3, bonusHp = 45, price = 415, perkSummary = "+45 Max HP", description = "Dawn-blessed dragonplate forged for champions."),

        // Arcane Weaver Starlit Vestments
        GearItem("weaver_linen_robe", "Starweave Mantle", GearSlot.ARMOR, setOf(HeroClass.ARCANE_WEAVER), bonusDef = 2, bonusSpd = 2, bonusMp = 8, price = 0, description = "Light woven mantle threaded with mana silk."),
        GearItem("weaver_azure_vestment", "Sapphire Mystic Robe", GearSlot.ARMOR, setOf(HeroClass.ARCANE_WEAVER), bonusDef = 5, bonusSpd = 3, bonusMp = 16, price = 85, perkSummary = "+16 Max MP", description = "Arcane robe shimmering with protective wards."),
        GearItem("weaver_chrono_coat", "Chrono Archmage Coat", GearSlot.ARMOR, setOf(HeroClass.ARCANE_WEAVER), bonusDef = 10, bonusSpd = 4, bonusMp = 26, price = 205, perkSummary = "+26 Max MP", description = "Astral coat accelerating chant speed and focus."),
        GearItem("dragonplate", "Astral Seraph Vestments", GearSlot.ARMOR, setOf(HeroClass.ARCANE_WEAVER), bonusDef = 17, bonusSpd = 6, bonusMp = 40, price = 410, perkSummary = "+40 Max MP", description = "Star-woven vestments blessed against dragonfire."),

        // Spellblade Agile Battlemage Coats
        GearItem("traveler_tunic", "Traveler Cloak", GearSlot.ARMOR, setOf(HeroClass.SPELLBLADE), bonusDef = 2, bonusSpd = 2, price = 0, description = "Flowing azure cloak worn since childhood travels."),
        GearItem("leather_jerkin", "Gale Duelist Jerkin", GearSlot.ARMOR, setOf(HeroClass.SPELLBLADE), bonusDef = 6, bonusSpd = 4, price = 80, perkSummary = "+4 SPD", description = "Light cel-steel plates keeping footwork razor sharp."),
        GearItem("spellblade_runic_coat", "Valkyrie Storm Coat", GearSlot.ARMOR, setOf(HeroClass.SPELLBLADE), bonusDef = 12, bonusSpd = 5, bonusMp = 14, price = 205, perkSummary = "+5 SPD • +14 MP", description = "Enchanted trench-coat etched with runic threads."),
        GearItem("spellblade_eclipse_garb", "Eclipse Sovereign Garb", GearSlot.ARMOR, setOf(HeroClass.SPELLBLADE), bonusDef = 20, bonusSpd = 8, bonusMp = 22, price = 415, perkSummary = "+8 SPD • +22 MP", description = "Regal battle-cloak channeling void and flame.")
    )

    val accessories = listOf(
        // Blade Vanguard Relic Accessories
        GearItem("vanguard_iron_buckler", "Squire Valor Crest", GearSlot.ACCESSORY, setOf(HeroClass.BLADE_VANGUARD), bonusDef = 2, bonusHp = 8, price = 0, perkSummary = "Shield Guard +8 HP", description = "Childhood brass crest carried as a knight's vow."),
        GearItem("vanguard_lion_signet", "Golden Lion Signet", GearSlot.ACCESSORY, setOf(HeroClass.BLADE_VANGUARD), bonusAtk = 4, bonusDef = 4, bonusHp = 16, price = 115, perkSummary = "Counter Riposte +20%", description = "Royal signet amplifying shield parries and vigor."),
        GearItem("vanguard_dawn_emblem", "Aether Vanguard Emblem", GearSlot.ACCESSORY, setOf(HeroClass.BLADE_VANGUARD), bonusAtk = 8, bonusDef = 8, bonusHp = 28, price = 265, perkSummary = "Counter +30% • Guard Ward", description = "Radiant Aether crest reducing heavy enemy blasts."),

        // Arcane Weaver Relic Accessories
        GearItem("weaver_mana_prism", "Quartz Mana Prism", GearSlot.ACCESSORY, setOf(HeroClass.ARCANE_WEAVER), bonusAtk = 1, bonusMp = 10, price = 0, perkSummary = "Mana Focus +10 MP", description = "Clear crystal keepsake glowing beside your cottage hearth."),
        GearItem("weaver_moonstone_ring", "Moonstone Spell Ring", GearSlot.ACCESSORY, setOf(HeroClass.ARCANE_WEAVER), bonusAtk = 5, bonusSpd = 2, bonusMp = 18, price = 115, perkSummary = "Spell Power +12%", description = "Resonates with elemental surges to boost magic skills."),
        GearItem("weaver_star_astrolabe", "Celestial Astrolabe", GearSlot.ACCESSORY, setOf(HeroClass.ARCANE_WEAVER), bonusAtk = 10, bonusSpd = 4, bonusMp = 30, price = 270, perkSummary = "Spell Power +20%", description = "Master relic aligning starlight mana with every cast."),

        // Spellblade Relic Accessories
        GearItem("spellblade_ember_charm", "Ember Spark Charm", GearSlot.ACCESSORY, setOf(HeroClass.SPELLBLADE), bonusAtk = 2, bonusSpd = 2, price = 0, perkSummary = "Quick Step +2 SPD", description = "Warm amber talisman worn since childhood."),
        GearItem("spellblade_twin_band", "Twin-Rune Band", GearSlot.ACCESSORY, setOf(HeroClass.SPELLBLADE), bonusAtk = 4, bonusSpd = 4, bonusMp = 8, price = 115, perkSummary = "Crit Chance +12%", description = "Dual crimson-cyan ring sharpening strike precision."),
        GearItem("spellblade_eclipse_crest", "Eclipse Horizon Crest", GearSlot.ACCESSORY, setOf(HeroClass.SPELLBLADE), bonusAtk = 9, bonusSpd = 6, bonusMp = 16, price = 265, perkSummary = "Crit +18% & +10% Skill", description = "Legendary dual-blade talisman uniting steel and arcane.")
    )

    val allGear: List<GearItem> get() = weapons + armors + accessories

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
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ): SaveSlot {
        val raceHpBonus = when (race) { "Dwarf" -> 20L; "Orc" -> 15L; else -> 0L }
        val raceMpBonus = when (race) { "Elf" -> 8L; else -> 0L }
        val raceAtkBonus = when (race) { "Orc" -> 5L; "Demon" -> 6L; else -> 0L }
        val raceDefBonus = when (race) { "Dwarf" -> 4L; else -> 0L }
        val raceSpdBonus = when (race) { "Elf" -> 4L; "Demon" -> 3L; else -> 0L }

        val starterGear = listOf(
            heroClass.starterWeaponId,
            heroClass.starterArmorId,
            heroClass.starterAccessoryId
        )
        val initialMaxHp = heroClass.starterHp + raceHpBonus
        val initialMaxMp = heroClass.starterMp + raceMpBonus
        val initialSlot = SaveSlot(
            id = slotId,
            userId = userId,
            heroName = heroName,
            heroClass = heroClass.name,
            classTier = 1L,
            mapId = MapZone.HERO_COTTAGE.id,
            posX = 5L,
            posY = 5L,
            facing = Direction.DOWN.name,
            hp = initialMaxHp,
            maxHp = initialMaxHp,
            mp = initialMaxMp,
            maxMp = initialMaxMp,
            atk = heroClass.starterAtk + raceAtkBonus,
            def = heroClass.starterDef + raceDefBonus,
            spd = heroClass.starterSpd + raceSpdBonus,
            weaponId = heroClass.starterWeaponId,
            armorId = heroClass.starterArmorId,
            accessoryId = heroClass.starterAccessoryId,
            ownedGear = starterGear,
            gender = gender,
            race = race,
            hairStyle = hairStyle,
            hairColor = hairColor,
            eyeColor = eyeColor,
            faceFeature = faceFeature,
            outfitStyle = outfitStyle
        )
        return initialSlot.copy(
            hp = initialSlot.effectiveMaxHp().toLong(),
            mp = initialSlot.effectiveMaxMp().toLong()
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

    fun gearById(id: String): GearItem =
        allGear.firstOrNull { it.id == id } ?: weapons.first()

    fun weaponById(id: String): GearItem =
        weapons.firstOrNull { it.id == id } ?: weapons.first()

    fun armorById(id: String): GearItem =
        armors.firstOrNull { it.id == id } ?: armors.first()

    fun accessoryById(id: String, fallbackClass: HeroClass = HeroClass.SPELLBLADE): GearItem =
        accessories.firstOrNull { it.id == id }
            ?: accessories.firstOrNull { it.id == fallbackClass.starterAccessoryId }
            ?: accessories.first()

    fun classTierRewardGear(heroClass: HeroClass, tier: Int): GearItem {
        return when (heroClass) {
            HeroClass.BLADE_VANGUARD -> if (tier <= 1) gearById("vanguard_iron_cuirass") else gearById("vanguard_paladin_brand")
            HeroClass.ARCANE_WEAVER -> if (tier <= 1) gearById("weaver_azure_vestment") else gearById("astral_grimoire")
            HeroClass.SPELLBLADE -> if (tier <= 1) gearById("leather_jerkin") else gearById("runic_broadsword")
        }
    }

    fun questObjective(questStage: Int): String = when (questStage) {
        0 -> "Leave your cottage & speak with Elder Rowan in Oakhaven."
        1 -> "Defeat the Elder Thorn Treant in Whispering Woods."
        2 -> "Enter Obsidian Sanctuary and slay Crimson Wyrm Malakor."
        else -> "Peace restored to Pixel Vale! Master your evolved class."
    }
}
