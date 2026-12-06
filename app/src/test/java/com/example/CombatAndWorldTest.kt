package com.example

import com.example.data.EnemyKind
import com.example.data.GameCatalog
import com.example.data.HeroClass
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.VfxType
import com.example.data.WeaponStyle
import com.example.game.BattleOutcome
import com.example.game.CombatEngine
import com.example.game.DialogueActionKind
import com.example.game.EnemyIntent
import com.example.game.NpcRole
import com.example.game.ParryOutcome
import com.example.game.PortraitKind
import com.example.game.StoryCatalog
import com.example.game.TimingGrade
import com.example.game.WorldCollision
import com.example.game.WorldMaps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CombatAndWorldTest {

    @Test
    fun heroDefeatingEnemyGrantsXpGoldAndLevelsUp() {
        val hero = SaveSlot(id = "slot_1", userId = "u1", level = 1L, xp = 65L, totalXp = 65L, atk = 25L, gold = 10L)
        val battle = CombatEngine.startBattle(EnemyKind.MOSS_SLIME, hero.totalSpd())
        val (updatedHero, updatedBattle) = CombatEngine.heroBasicStrike(hero, battle, Random(42))
        if (updatedBattle.enemyHp == 0) {
            assertEquals(BattleOutcome.VICTORY, updatedBattle.outcome)
            assertTrue(updatedHero.level >= 2L)
            assertTrue(updatedHero.totalXp >= 80L)
            assertTrue(updatedHero.canEvolve())
            assertTrue(updatedHero.gold > 10L)
        }
    }

    @Test
    fun fireSkillDealsWeaknessBonusAgainstTreant() {
        val hero = SaveSlot(id = "slot_1", userId = "u1", level = 2L, mp = 30L, atk = 15L)
        val battle = CombatEngine.startBattle(EnemyKind.THORN_TREANT, hero.totalSpd())
        val emberBolt = GameCatalog.skills.first { it.id == "ember_bolt" }
        val (spentHero, afterSkill) = CombatEngine.heroUseSkill(hero, battle, emberBolt, Random(1))
        assertEquals(24L, spentHero.mp)
        assertTrue(afterSkill.enemyHp < battle.enemyMaxHp)
        assertTrue(afterSkill.battleLog.last().contains("WEAKNESS!"))
    }

    @Test
    fun defendMitigatesDreadBreathAndRestoresMp() {
        val hero = SaveSlot(id = "slot_1", userId = "u1", hp = 120L, maxHp = 120L, mp = 10L, maxMp = 40L, def = 10L)
        val battle = CombatEngine.startBattle(EnemyKind.DREAD_MALAKOR, hero.totalSpd())
            .copy(enemyIntent = EnemyIntent.DREAD_BREATH)
        val (guardedHero, guardedBattle) = CombatEngine.heroDefend(hero, battle)
        assertEquals(16L, guardedHero.mp)
        assertEquals(15, guardedBattle.heroBurstMeter)
        assertEquals(VfxType.GUARD_BARRIER, guardedBattle.vfxType)
        val (afterEnemyHero, _) = CombatEngine.executeEnemyTurn(guardedHero, guardedBattle, Random(7))
        assertTrue(afterEnemyHero.hp > 60L)
    }

    @Test
    fun arcaneWeaverStartsWithMagicStaffAndEvolvesThroughTiers() {
        val mage = GameCatalog.newSlotForClass("slot_1", "u1", "Lyra", HeroClass.ARCANE_WEAVER)
        assertEquals("apprentice_wand", mage.weaponId)
        assertEquals(WeaponStyle.MAGIC, GameCatalog.weaponById(mage.weaponId).weaponStyle)
        assertEquals("Arcane Weaver", mage.classTitle())
        assertFalse(mage.canEvolve())

        val battle = CombatEngine.startBattle(EnemyKind.MOSS_SLIME, mage.totalSpd())
        val (_, afterCast) = CombatEngine.heroBasicStrike(mage, battle, Random(3))
        assertEquals(VfxType.ARCANE_NOVA, afterCast.vfxType)

        // Gain enough EXP for Tier 2
        val readyTier2 = mage.copy(totalXp = 85L)
        assertTrue(readyTier2.canEvolve())
        val evo2 = CombatEngine.evolveHeroClass(readyTier2)
        assertNotNull(evo2)
        val (tier2Hero, bonus2) = evo2!!
        assertEquals(2L, tier2Hero.classTier)
        assertEquals("Chrono Archmage", tier2Hero.classTitle())
        assertEquals("Starlight Tempest", bonus2.unlockedSkillName)
        assertTrue(tier2Hero.availableSkills().any { it.id == "starlight_tempest" })

        // Gain enough EXP for Tier 3
        val readyTier3 = tier2Hero.copy(totalXp = 250L)
        assertTrue(readyTier3.canEvolve())
        val evo3 = CombatEngine.evolveHeroClass(readyTier3)
        assertNotNull(evo3)
        val (tier3Hero, bonus3) = evo3!!
        assertEquals(3L, tier3Hero.classTier)
        assertEquals("Astral Seraph", tier3Hero.classTitle())
        assertEquals("Celestial Nova", bonus3.unlockedSkillName)
        assertTrue(tier3Hero.availableSkills().any { it.id == "celestial_nova" })
    }

    @Test
    fun allWorldMapsHaveExpectedDimensionsAndPortalsTargetValidWalkableTiles() {
        MapZone.entries.forEach { zone ->
            val map = WorldMaps.byZone(zone)
            val expectedSize = if (zone.isInterior) 12 else 18
            assertEquals(expectedSize, map.width)
            assertEquals(expectedSize, map.height)
            assertEquals(expectedSize, map.tiles.size)
            map.tiles.forEach { row -> assertEquals(expectedSize, row.size) }
            map.portals.forEach { portal ->
                val destMap = WorldMaps.byZone(portal.targetZone)
                assertTrue(
                    "Portal target (${portal.targetX},${portal.targetY}) in ${portal.targetZone} not walkable",
                    destMap.tileAt(portal.targetX, portal.targetY).walkable
                )
            }
        }
    }

    @Test
    fun storyLoreTabletsExistOnClearMapTilesAndAllCutscenesLoad() {
        assertEquals(5, StoryCatalog.loreEntries.size)
        StoryCatalog.loreEntries.forEach { lore ->
            val map = WorldMaps.byZone(lore.zone)
            assertTrue(map.loreTablets.any { it.id == lore.id && it.x == lore.tabletX && it.y == lore.tabletY })
            assertTrue(map.tileAt(lore.tabletX, lore.tabletY).walkable)
            assertFalse(map.portals.any { it.x == lore.tabletX && it.y == lore.tabletY })
            assertFalse(map.npcs.any { it.x == lore.tabletX && it.y == lore.tabletY })
            assertFalse(map.chests.any { it.x == lore.tabletX && it.y == lore.tabletY })
            assertFalse(map.bosses.any { it.x == lore.tabletX && it.y == lore.tabletY })
        }

        val slot = GameCatalog.newSlotForClass("slot_1", "u1", "Alden", HeroClass.SPELLBLADE)
        val cutsceneIds = listOf(
            StoryCatalog.CUTSCENE_PROLOGUE,
            StoryCatalog.CUTSCENE_ENTER_WOODS,
            StoryCatalog.CUTSCENE_PRE_TREANT,
            StoryCatalog.CUTSCENE_POST_TREANT,
            StoryCatalog.CUTSCENE_ENTER_CRYPT,
            StoryCatalog.CUTSCENE_PRE_MALAKOR,
            StoryCatalog.CUTSCENE_FINALE
        )
        cutsceneIds.forEach { id ->
            val script = StoryCatalog.buildCutscene(id, slot)
            assertNotNull("Missing script for $id", script)
            assertTrue("Empty beats for $id", script!!.beats.isNotEmpty())
        }

        assertEquals(1, StoryCatalog.currentChapter(slot).number)
        assertEquals(2, StoryCatalog.currentChapter(slot.copy(mapId = MapZone.WHISPERING_WOODS.id)).number)
        assertEquals(3, StoryCatalog.currentChapter(slot.copy(defeatedBosses = listOf("boss_thorn_treant"))).number)
        assertEquals(4, StoryCatalog.currentChapter(slot.copy(defeatedBosses = listOf("boss_dread_malakor"))).number)

        val stage0Quote = StoryCatalog.npcStoryQuote(NpcRole.ELDER, slot)
        val stage3Quote = StoryCatalog.npcStoryQuote(NpcRole.ELDER, slot.copy(questStage = 3L))
        assertNotEquals(stage0Quote, stage3Quote)
    }

    @Test
    fun npcConversationsIncludeHeroReplyAndServiceChoices() {
        val slot = GameCatalog.newSlotForClass("slot_1", "u1", "Alden", HeroClass.BLADE_VANGUARD)
        val elderConv = StoryCatalog.buildNpcConversation(NpcRole.ELDER, slot)
        assertTrue(elderConv.beats.any { it.portrait == PortraitKind.ELDER_ROWAN })
        assertTrue(elderConv.beats.any { it.portrait == PortraitKind.HERO })
        assertTrue(elderConv.choices.any { it.action == DialogueActionKind.OPEN_JOURNAL })

        val smithConv = StoryCatalog.buildNpcConversation(NpcRole.BLACKSMITH, slot)
        assertTrue(smithConv.beats.any { it.portrait == PortraitKind.BLACKSMITH_GARETH })
        assertTrue(smithConv.beats.any { it.portrait == PortraitKind.HERO })
        assertTrue(smithConv.choices.any { it.action == DialogueActionKind.OPEN_FORGE })

        val innConv = StoryCatalog.buildNpcConversation(NpcRole.INNKEEPER, slot)
        assertTrue(innConv.beats.any { it.portrait == PortraitKind.INNKEEPER_MIRA })
        assertTrue(innConv.beats.any { it.portrait == PortraitKind.HERO })
        assertTrue(innConv.choices.any { it.action == DialogueActionKind.INN_REST })

        NpcRole.entries.forEach { role ->
            val rumor = StoryCatalog.buildNpcRumorFollowup(role, slot)
            assertEquals(2, rumor.beats.size)
            assertTrue(rumor.choices.isNotEmpty())
        }
    }

    @Test
    fun safeVillageHasNoEnemiesAndDangerZonePatrolsStayOnWalkableTiles() {
        val village = WorldMaps.oakhavenVillage
        assertFalse(village.zone.isDangerZone)
        assertTrue(village.roamingEnemies.isEmpty())
        village.tiles.flatten().forEach { tile ->
            assertFalse(tile.triggersEncounter)
        }

        listOf(WorldMaps.whisperingWoods, WorldMaps.obsidianCrypt).forEach { dangerMap ->
            assertTrue(dangerMap.zone.isDangerZone)
            assertTrue(dangerMap.roamingEnemies.isNotEmpty())
            dangerMap.roamingEnemies.forEach { spawn ->
                val minX = minOf(spawn.homeX, spawn.homeX + spawn.patrolDx)
                val maxX = maxOf(spawn.homeX, spawn.homeX + spawn.patrolDx)
                val minY = minOf(spawn.homeY, spawn.homeY + spawn.patrolDy)
                val maxY = maxOf(spawn.homeY, spawn.homeY + spawn.patrolDy)
                for (py in minY..maxY) {
                    for (px in minX..maxX) {
                        assertTrue("${spawn.id} tile ($px,$py) not walkable", dangerMap.tileAt(px, py).walkable)
                        assertFalse(dangerMap.portals.any { it.x == px && it.y == py })
                        assertFalse(dangerMap.chests.any { it.x == px && it.y == py })
                        assertFalse(dangerMap.loreTablets.any { it.x == px && it.y == py })
                        assertFalse(dangerMap.campfires.any { it.first == px && it.second == py })
                    }
                }
            }
        }
    }

    @Test
    fun bridgeAndCliffCollisionBlocksWalkingIntoAirOrWater() {
        val village = WorldMaps.oakhavenVillage
        // Standing squarely on the Oakhaven river bridge (x=2..3, y=15) is allowed
        assertTrue(WorldCollision.canStandSubTile(village, emptyList(), 2.0f, 15.0f))
        assertTrue(WorldCollision.canStandSubTile(village, emptyList(), 3.0f, 15.0f))
        // Solid obstacles (Elder Rowan (7,9), village chest (1,16), fountain (8,8)) cannot be walked through
        assertFalse(WorldCollision.isTilePassable(village, emptyList(), 7, 9))
        assertFalse(WorldCollision.isTilePassable(village, emptyList(), 1, 16))
        assertFalse(WorldCollision.isTilePassable(village, emptyList(), 8, 8))

        val woods = WorldMaps.whisperingWoods
        // South bridge center (x=8..9, y=11..13) is passable
        assertTrue(WorldCollision.canStandSubTile(woods, emptyList(), 8.5f, 12.0f))

        val crypt = WorldMaps.obsidianCrypt
        // Crypt bridges (x=8..9, y=6..8 and y=12..14)
        assertTrue(WorldCollision.canStandSubTile(crypt, emptyList(), 8.5f, 13.0f))
        assertTrue(WorldCollision.canStandSubTile(crypt, emptyList(), 8.0f, 8.0f))
    }

    @Test
    fun tacticalCombatTimedHitBreakParryAndBurstWorkAsDesigned() {
        val hero = GameCatalog.newSlotForClass("slot_1", "u1", "Alden", HeroClass.SPELLBLADE).copy(
            level = 3L,
            hp = 120L,
            maxHp = 120L,
            mp = 20L,
            maxMp = 40L,
            atk = 22L,
            def = 12L
        )

        val start = CombatEngine.startBattle(EnemyKind.OBSIDIAN_GOLEM, hero.totalSpd())
        assertEquals(2, start.enemyShields)
        assertFalse(start.isEnemyBroken)

        // Perfect timed strike deals more damage than untimed strike, cracks 2 shields -> BROKEN!
        val (_, untimedBattle) = CombatEngine.heroBasicStrike(hero, start, Random(5), TimingGrade.NONE)
        val (_, perfectBattle) = CombatEngine.heroBasicStrike(hero, start, Random(5), TimingGrade.PERFECT)
        val untimedDmg = start.enemyHp - untimedBattle.enemyHp
        val perfectDmg = start.enemyHp - perfectBattle.enemyHp
        assertTrue(perfectDmg > untimedDmg)
        assertEquals(0, perfectBattle.enemyShields)
        assertTrue(perfectBattle.isEnemyBroken)
        assertTrue(perfectBattle.heroBurstMeter >= 40)

        // While Broken, enemy turn skips its attack (0 HP lost) and resets shields
        val (heroAfterBrokenTurn, battleAfterBrokenTurn) = CombatEngine.executeEnemyTurn(hero, perfectBattle, Random(5))
        assertEquals(hero.hp, heroAfterBrokenTurn.hp)
        assertFalse(battleAfterBrokenTurn.isEnemyBroken)
        assertEquals(battleAfterBrokenTurn.enemyMaxShields, battleAfterBrokenTurn.enemyShields)
        assertTrue(battleAfterBrokenTurn.isHeroTurn)

        // Perfect Parry mitigates damage, deals Counter Riposte, restores +10 MP, and adds +25 Burst
        val parrySetup = battleAfterBrokenTurn.copy(heroBurstMeter = 50, enemyHp = battleAfterBrokenTurn.enemyMaxHp)
        val (parryHero, afterParry) = CombatEngine.executeEnemyTurn(
            hero,
            parrySetup,
            Random(5),
            ParryOutcome.PERFECT_PARRY
        )
        val (noParryHero, _) = CombatEngine.executeEnemyTurn(
            hero,
            parrySetup,
            Random(5),
            ParryOutcome.NONE
        )
        assertTrue(parryHero.hp > noParryHero.hp)
        assertEquals(30L, parryHero.mp)
        assertTrue(afterParry.enemyHp < parrySetup.enemyHp)
        assertTrue(afterParry.heroBurstMeter >= 75)

        // Full 100% Burst meter triggers Class Burst Finisher and resets meter to 0
        val readyBurst = afterParry.copy(heroBurstMeter = 100, enemyHp = 120, enemyMaxHp = 120)
        val (_, afterBurst) = CombatEngine.heroBurstFinisher(parryHero, readyBurst, Random(5))
        assertEquals(0, afterBurst.heroBurstMeter)
        assertTrue(120 - afterBurst.enemyHp >= 28)
        assertEquals(VfxType.BURST_FINISHER, afterBurst.vfxType)
    }

    @Test
    fun newGameSpawnsInsideOrphanCottageWithClassLockedEquipmentAndAmbushSupport() {
        val vanguard = GameCatalog.newSlotForClass("slot_1", "u1", "Kael", HeroClass.BLADE_VANGUARD)
        assertEquals(MapZone.HERO_COTTAGE.id, vanguard.mapId)
        assertEquals(5L, vanguard.posX)
        assertEquals(5L, vanguard.posY)

        // Each class owns & equips its class-locked weapon, armor, and relic accessory
        val staff = GameCatalog.weaponById("sapphire_staff")
        assertFalse(staff.isCompatibleWith(HeroClass.BLADE_VANGUARD))
        assertTrue(staff.isCompatibleWith(HeroClass.ARCANE_WEAVER))

        // Village connects to all 3 building interiors cleanly
        val villageDoors = WorldMaps.oakhavenVillage.portals.map { it.targetZone }.toSet()
        assertTrue(MapZone.HERO_COTTAGE in villageDoors)
        assertTrue(MapZone.BLACKSMITH_INTERIOR in villageDoors)
        assertTrue(MapZone.INN_INTERIOR in villageDoors)

        // Overworld ambush forces enemy to act first regardless of hero speed
        val ambushed = CombatEngine.startBattle(EnemyKind.MOSS_SLIME, heroSpd = 99, enemyAmbush = true)
        assertTrue(ambushed.isAmbush)
        assertFalse(ambushed.isHeroTurn)
        assertTrue(ambushed.battleLog.first().contains("AMBUSH", ignoreCase = true))
    }
}
