package com.example.game

import com.example.data.ElementType
import com.example.data.EnemyKind
import com.example.data.EnemyTemplate
import com.example.data.EvolutionBonus
import com.example.data.GameCatalog
import com.example.data.HeroClass
import com.example.data.HeroSkill
import com.example.data.SaveSlot
import com.example.data.VfxType
import com.example.data.WeaponStyle
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

enum class EnemyIntent(val label: String, val isHeavy: Boolean = false) {
    STRIKE("Preparing Strike"),
    HEAVY_CHARGE("Charging Heavy Blow!", isHeavy = true),
    DREAD_BREATH("Gathering Dread Flame!", isHeavy = true),
    MEND_ROOTS("Channeling Forest Mend"),
    DARK_BOLT("Casting Shadow Bolt")
}

enum class BattleOutcome {
    ONGOING, VICTORY, DEFEAT, FLED
}

enum class TimingGrade {
    NONE,
    GOOD,
    PERFECT
}

enum class ParryOutcome {
    NONE,
    GUARD,
    PERFECT_PARRY
}

enum class HeroBattleStance {
    READY,
    DASH_STRIKE,
    CAST_SPELL,
    GUARD_PARRY,
    HURT,
    VICTORY
}

enum class EnemyBattleStance {
    IDLE,
    TELEGRAPH_CHARGE,
    ATTACK,
    HURT,
    BROKEN
}

data class FloatingDamage(
    val id: Long,
    val text: String,
    val isHeroTarget: Boolean,
    val isHeal: Boolean = false,
    val isCrit: Boolean = false
)

data class BattleRewards(
    val xpGained: Int,
    val goldGained: Int,
    val leveledUpTo: Int? = null,
    val evolutionReady: Boolean = false,
    val droppedPotion: Boolean = false,
    val bossDefeatedId: String? = null
)

data class BattleState(
    val enemy: EnemyTemplate,
    val enemyHp: Int,
    val enemyMaxHp: Int,
    val bossNodeId: String? = null,
    val turnNumber: Int = 1,
    val isHeroTurn: Boolean = true,
    val isHeroDefending: Boolean = false,
    val enemyIntent: EnemyIntent = EnemyIntent.STRIKE,
    val battleLog: List<String> = emptyList(),
    val outcome: BattleOutcome = BattleOutcome.ONGOING,
    val rewards: BattleRewards? = null,
    val heroAnimTick: Int = 0,
    val enemyAnimTick: Int = 0,
    val vfxType: VfxType = VfxType.NONE,
    val vfxTick: Int = 0,
    val lastPopup: FloatingDamage? = null,
    val enemyShields: Int = if (enemy.isBoss) 5 else 2,
    val enemyMaxShields: Int = if (enemy.isBoss) 5 else 2,
    val isEnemyBroken: Boolean = false,
    val heroBurstMeter: Int = 0,
    val heroStance: HeroBattleStance = HeroBattleStance.READY,
    val enemyStance: EnemyBattleStance = EnemyBattleStance.IDLE,
    val isEnemyTelegraphing: Boolean = false,
    val isAmbush: Boolean = false
)

object CombatEngine {

    fun startBattle(
        enemyKind: EnemyKind,
        heroSpd: Int,
        bossNodeId: String? = null,
        enemyAmbush: Boolean = false
    ): BattleState {
        val template = GameCatalog.enemies.getValue(enemyKind)
        val heroFirst = if (enemyAmbush) false else heroSpd >= template.spd
        val initialIntent = pickEnemyIntent(template, turn = 1)
        val shields = if (template.isBoss) 5 else 2
        val intro = when {
            enemyAmbush -> "AMBUSHED! ${template.name} pounced before you could react!"
            template.isBoss -> "${template.name} blocks your path!"
            else -> "${template.name} appears in a flash of mana!"
        }
        return BattleState(
            enemy = template,
            enemyHp = template.maxHp,
            enemyMaxHp = template.maxHp,
            bossNodeId = bossNodeId,
            turnNumber = 1,
            isHeroTurn = heroFirst,
            enemyIntent = initialIntent,
            battleLog = listOf(intro),
            enemyShields = shields,
            enemyMaxShields = shields,
            isAmbush = enemyAmbush
        )
    }

    fun pickEnemyIntent(enemy: EnemyTemplate, turn: Int): EnemyIntent {
        return when (enemy.kind) {
            EnemyKind.DREAD_MALAKOR -> when {
                turn % 3 == 0 -> EnemyIntent.DREAD_BREATH
                turn % 2 == 0 -> EnemyIntent.DARK_BOLT
                else -> EnemyIntent.STRIKE
            }
            EnemyKind.THORN_TREANT -> when {
                turn % 3 == 0 -> EnemyIntent.HEAVY_CHARGE
                turn % 4 == 0 -> EnemyIntent.MEND_ROOTS
                else -> EnemyIntent.STRIKE
            }
            EnemyKind.SHADOW_WISP -> EnemyIntent.DARK_BOLT
            EnemyKind.OBSIDIAN_GOLEM -> if (turn % 2 == 0) EnemyIntent.HEAVY_CHARGE else EnemyIntent.STRIKE
            else -> EnemyIntent.STRIKE
        }
    }

    fun heroBasicStrike(
        slot: SaveSlot,
        battle: BattleState,
        rng: Random = Random.Default,
        timingGrade: TimingGrade = TimingGrade.NONE
    ): Pair<SaveSlot, BattleState> {
        val weapon = GameCatalog.weaponById(slot.weaponId)
        val accessoryId = slot.effectiveAccessoryId()
        val isMagicBasic = weapon.weaponStyle == WeaponStyle.MAGIC || slot.heroClassEnum() == HeroClass.ARCANE_WEAVER
        val timedCrit = timingGrade == TimingGrade.PERFECT
        val critBonus = when (accessoryId) {
            "spellblade_twin_band" -> 0.12f
            "spellblade_eclipse_crest" -> 0.18f
            else -> 0f
        }
        val isCrit = timedCrit || rng.nextFloat() < (0.18f + critBonus)
        val variance = rng.nextFloat() * 0.16f + 0.92f
        val defMitigation = if (isMagicBasic) 0.35f else 0.55f
        val timingMult = when (timingGrade) {
            TimingGrade.PERFECT -> 1.50f
            TimingGrade.GOOD -> 1.22f
            TimingGrade.NONE -> if (isCrit) 1.50f else 1.0f
        }
        val breakMult = if (battle.isEnemyBroken) 1.65f else 1.0f
        val raw = (slot.totalAtk() * 1.38f - battle.enemy.def * defMitigation) * variance
        val dmg = max(5, (raw * timingMult * breakMult).roundToInt())
        val newEnemyHp = max(0, battle.enemyHp - dmg)

        val shieldHit = when (timingGrade) {
            TimingGrade.PERFECT -> 2
            else -> 1
        }
        val (nextShields, nowBroken) = applyShieldDamage(battle, shieldHit, newEnemyHp)
        val burstGain = when (timingGrade) {
            TimingGrade.PERFECT -> 24
            TimingGrade.GOOD -> 15
            TimingGrade.NONE -> 10
        } + if (nowBroken) 18 else 0
        val nextBurst = (battle.heroBurstMeter + burstGain).coerceAtMost(100)

        val verb = if (isMagicBasic) "fires an Arcane Bolt at" else "slashes"
        val prefix = when {
            nowBroken -> "BREAK! "
            timingGrade == TimingGrade.PERFECT -> "TIMED CRIT! "
            timingGrade == TimingGrade.GOOD -> "TIMED! "
            isCrit -> "CRITICAL! "
            else -> ""
        }
        val logLine = "$prefix${slot.heroName} $verb ${battle.enemy.name} for $dmg dmg!"
        val popupText = when {
            nowBroken -> "BROKEN! -$dmg"
            timingGrade == TimingGrade.PERFECT -> "TIMED CRIT -$dmg"
            isCrit -> "CRIT -$dmg"
            else -> "-$dmg"
        }

        val vfx = if (isMagicBasic) VfxType.ARCANE_NOVA else VfxType.SWORD_SLASH
        val updatedBattle = battle.copy(
            enemyHp = newEnemyHp,
            enemyShields = nextShields,
            isEnemyBroken = battle.isEnemyBroken || nowBroken,
            heroBurstMeter = nextBurst,
            isHeroDefending = false,
            heroAnimTick = battle.heroAnimTick + 1,
            heroStance = if (isMagicBasic) HeroBattleStance.CAST_SPELL else HeroBattleStance.DASH_STRIKE,
            enemyStance = if (battle.isEnemyBroken || nowBroken) EnemyBattleStance.BROKEN else EnemyBattleStance.HURT,
            vfxType = vfx,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = popupText,
                isHeroTarget = false,
                isCrit = isCrit || nowBroken
            ),
            battleLog = (battle.battleLog + logLine).takeLast(4)
        )
        return resolvePostHeroAction(slot, updatedBattle, rng)
    }

    fun heroUseSkill(
        slot: SaveSlot,
        battle: BattleState,
        skill: HeroSkill,
        rng: Random = Random.Default,
        timingGrade: TimingGrade = TimingGrade.NONE
    ): Pair<SaveSlot, BattleState> {
        if (slot.mp < skill.mpCost) {
            return slot to battle.copy(
                battleLog = (battle.battleLog + "Not enough MP for ${skill.name}!").takeLast(4)
            )
        }
        val spentSlot = slot.copy(mp = (slot.mp - skill.mpCost).coerceAtLeast(0L))

        if (skill.isHeal) {
            val healBoost = if (timingGrade == TimingGrade.PERFECT) 1.25f else 1.0f
            val capHp = spentSlot.effectiveMaxHp()
            val healAmt = max(20, (capHp * 0.48f * healBoost).roundToInt())
            val newHp = minOf(capHp, spentSlot.hp.toInt() + healAmt)
            val healedSlot = spentSlot.copy(hp = newHp.toLong())
            val nextBurst = (battle.heroBurstMeter + 14).coerceAtMost(100)
            val nextBattle = battle.copy(
                isHeroDefending = false,
                isHeroTurn = false,
                heroBurstMeter = nextBurst,
                heroAnimTick = battle.heroAnimTick + 1,
                heroStance = HeroBattleStance.CAST_SPELL,
                vfxType = skill.vfxType,
                vfxTick = battle.vfxTick + 1,
                lastPopup = FloatingDamage(
                    id = System.nanoTime(),
                    text = "+$healAmt HP",
                    isHeroTarget = true,
                    isHeal = true
                ),
                battleLog = (battle.battleLog + "${slot.heroName} casts ${skill.name}! +$healAmt HP.").takeLast(4)
            )
            return healedSlot to nextBattle
        }

        val isWeak = battle.enemy.weakness == skill.element
        val pierceFactor = if (skill.element == ElementType.ARCANE || skill.element == ElementType.HOLY) 0.2f else 0.45f
        val base = (spentSlot.totalAtk() * skill.powerMultiplier - battle.enemy.def * pierceFactor)
        val weakMult = if (isWeak) 1.85f else 1.0f
        val timingMult = when (timingGrade) {
            TimingGrade.PERFECT -> 1.45f
            TimingGrade.GOOD -> 1.20f
            TimingGrade.NONE -> 1.0f
        }
        val breakMult = if (battle.isEnemyBroken) 1.65f else 1.0f
        val skillRelicMult = when (spentSlot.effectiveAccessoryId()) {
            "weaver_moonstone_ring" -> 1.12f
            "weaver_star_astrolabe" -> 1.20f
            "spellblade_eclipse_crest" -> 1.10f
            else -> 1.0f
        }
        val dmg = max(8, (base * weakMult * timingMult * breakMult * skillRelicMult).roundToInt())
        val newEnemyHp = max(0, battle.enemyHp - dmg)

        val shieldDamage = (if (isWeak) 2 else 1) + (if (timingGrade == TimingGrade.PERFECT) 1 else 0)
        val (nextShields, nowBroken) = applyShieldDamage(battle, shieldDamage, newEnemyHp)
        val burstGain = when (timingGrade) {
            TimingGrade.PERFECT -> 26
            TimingGrade.GOOD -> 18
            TimingGrade.NONE -> 12
        } + (if (isWeak) 8 else 0) + (if (nowBroken) 18 else 0)
        val nextBurst = (battle.heroBurstMeter + burstGain).coerceAtMost(100)

        val weakNote = if (isWeak) " WEAKNESS!" else ""
        val breakNote = if (nowBroken) " BROKEN!" else ""
        val timedNote = if (timingGrade == TimingGrade.PERFECT) " TIMED CRIT!" else ""
        val popupText = when {
            nowBroken -> "BROKEN! -$dmg"
            isWeak -> "WEAK -$dmg"
            timingGrade == TimingGrade.PERFECT -> "TIMED -$dmg"
            else -> "-$dmg"
        }

        val nextBattle = battle.copy(
            enemyHp = newEnemyHp,
            enemyShields = nextShields,
            isEnemyBroken = battle.isEnemyBroken || nowBroken,
            heroBurstMeter = nextBurst,
            isHeroDefending = false,
            heroAnimTick = battle.heroAnimTick + 1,
            heroStance = HeroBattleStance.CAST_SPELL,
            enemyStance = if (battle.isEnemyBroken || nowBroken) EnemyBattleStance.BROKEN else EnemyBattleStance.HURT,
            vfxType = skill.vfxType,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = popupText,
                isHeroTarget = false,
                isCrit = isWeak || nowBroken || timingGrade == TimingGrade.PERFECT
            ),
            battleLog = (battle.battleLog + "${slot.heroName} unleashes ${skill.name}!$weakNote$timedNote$breakNote -$dmg HP.").takeLast(4)
        )
        return resolvePostHeroAction(spentSlot, nextBattle, rng)
    }

    fun heroBurstFinisher(
        slot: SaveSlot,
        battle: BattleState,
        rng: Random = Random.Default
    ): Pair<SaveSlot, BattleState> {
        if (battle.heroBurstMeter < 100 || battle.outcome != BattleOutcome.ONGOING) {
            return slot to battle
        }
        val tierFactor = 3.15f + 0.35f * slot.classTier.toInt()
        val breakMult = if (battle.isEnemyBroken) 1.65f else 1.0f
        val base = slot.totalAtk() * tierFactor - battle.enemy.def * 0.2f
        val dmg = max(28, (base * breakMult).roundToInt())
        val newEnemyHp = max(0, battle.enemyHp - dmg)
        val (nextShields, nowBroken) = applyShieldDamage(battle, 3, newEnemyHp)

        val finisherName = when (slot.heroClassEnum()) {
            HeroClass.BLADE_VANGUARD -> "Aegis Radiance Burst"
            HeroClass.ARCANE_WEAVER -> "Astral Starfall Burst"
            HeroClass.SPELLBLADE -> "Eclipse Tempest Burst"
        }

        val nextBattle = battle.copy(
            enemyHp = newEnemyHp,
            enemyShields = nextShields,
            isEnemyBroken = battle.isEnemyBroken || nowBroken,
            heroBurstMeter = 0,
            isHeroDefending = false,
            heroAnimTick = battle.heroAnimTick + 1,
            heroStance = HeroBattleStance.DASH_STRIKE,
            enemyStance = if (battle.isEnemyBroken || nowBroken) EnemyBattleStance.BROKEN else EnemyBattleStance.HURT,
            vfxType = VfxType.BURST_FINISHER,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = if (nowBroken) "BURST BREAK -$dmg" else "BURST -$dmg",
                isHeroTarget = false,
                isCrit = true
            ),
            battleLog = (battle.battleLog + "${slot.heroName} unleashes $finisherName for $dmg dmg!").takeLast(4)
        )
        return resolvePostHeroAction(slot, nextBattle, rng)
    }

    fun heroDefend(slot: SaveSlot, battle: BattleState): Pair<SaveSlot, BattleState> {
        val mpGain = 6L
        val nextMp = minOf(slot.effectiveMaxMp().toLong(), slot.mp + mpGain)
        val updatedSlot = slot.copy(mp = nextMp)
        val nextBurst = (battle.heroBurstMeter + 15).coerceAtMost(100)
        val nextBattle = battle.copy(
            isHeroDefending = true,
            isHeroTurn = false,
            heroBurstMeter = nextBurst,
            heroStance = HeroBattleStance.GUARD_PARRY,
            vfxType = VfxType.GUARD_BARRIER,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = "AEGIS +6 MP",
                isHeroTarget = true,
                isHeal = true
            ),
            battleLog = (battle.battleLog + "${slot.heroName} raises an Aegis Barrier (+6 MP, +15% Burst).").takeLast(4)
        )
        return updatedSlot to nextBattle
    }

    fun heroUsePotion(slot: SaveSlot, battle: BattleState): Pair<SaveSlot, BattleState> {
        if (slot.potions <= 0L) return slot to battle
        val healAmt = 40
        val newHp = minOf(slot.effectiveMaxHp(), slot.hp.toInt() + healAmt)
        val updatedSlot = slot.copy(hp = newHp.toLong(), potions = slot.potions - 1L)
        return updatedSlot to battle.copy(
            isHeroDefending = false,
            isHeroTurn = false,
            heroStance = HeroBattleStance.CAST_SPELL,
            vfxType = VfxType.HOLY_LIGHT,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = "+$healAmt HP",
                isHeroTarget = true,
                isHeal = true
            ),
            battleLog = (battle.battleLog + "Used Potion! Restored $healAmt HP.").takeLast(4)
        )
    }

    fun heroUseEther(slot: SaveSlot, battle: BattleState): Pair<SaveSlot, BattleState> {
        if (slot.ethers <= 0L) return slot to battle
        val mpAmt = 22
        val newMp = minOf(slot.effectiveMaxMp(), slot.mp.toInt() + mpAmt)
        val updatedSlot = slot.copy(mp = newMp.toLong(), ethers = slot.ethers - 1L)
        return updatedSlot to battle.copy(
            isHeroDefending = false,
            isHeroTurn = false,
            heroStance = HeroBattleStance.CAST_SPELL,
            vfxType = VfxType.ARCANE_NOVA,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = "+$mpAmt MP",
                isHeroTarget = true,
                isHeal = true
            ),
            battleLog = (battle.battleLog + "Used Ether! Restored $mpAmt MP.").takeLast(4)
        )
    }

    fun heroUseElixir(slot: SaveSlot, battle: BattleState): Pair<SaveSlot, BattleState> {
        if (slot.elixirs <= 0L) return slot to battle
        val updatedSlot = slot.copy(
            hp = slot.effectiveMaxHp().toLong(),
            mp = slot.effectiveMaxMp().toLong(),
            elixirs = slot.elixirs - 1L
        )
        return updatedSlot to battle.copy(
            isHeroDefending = false,
            isHeroTurn = false,
            heroStance = HeroBattleStance.CAST_SPELL,
            vfxType = VfxType.HOLY_LIGHT,
            vfxTick = battle.vfxTick + 1,
            lastPopup = FloatingDamage(
                id = System.nanoTime(),
                text = "FULL RESTORE",
                isHeroTarget = true,
                isHeal = true
            ),
            battleLog = (battle.battleLog + "Used Elixir! HP & MP fully restored!").takeLast(4)
        )
    }

    fun heroAttemptFlee(
        slot: SaveSlot,
        battle: BattleState,
        rng: Random = Random.Default
    ): BattleState {
        if (battle.enemy.isBoss) {
            return battle.copy(
                battleLog = (battle.battleLog + "Cannot flee from a Guardian Boss!").takeLast(4)
            )
        }
        val fleeChance = if (slot.totalSpd() >= battle.enemy.spd) 0.82f else 0.55f
        return if (rng.nextFloat() < fleeChance) {
            battle.copy(
                outcome = BattleOutcome.FLED,
                battleLog = (battle.battleLog + "${slot.heroName} vanished in a wind step!").takeLast(4)
            )
        } else {
            battle.copy(
                isHeroTurn = false,
                isHeroDefending = false,
                battleLog = (battle.battleLog + "Couldn't escape!").takeLast(4)
            )
        }
    }

    fun executeEnemyTurn(
        slot: SaveSlot,
        battle: BattleState,
        rng: Random = Random.Default,
        parryOutcome: ParryOutcome = ParryOutcome.NONE
    ): Pair<SaveSlot, BattleState> {
        if (battle.outcome != BattleOutcome.ONGOING) return slot to battle

        val intent = battle.enemyIntent
        val nextTurn = battle.turnNumber + 1
        val nextIntent = pickEnemyIntent(battle.enemy, nextTurn)

        if (battle.isEnemyBroken) {
            return slot to battle.copy(
                enemyShields = battle.enemyMaxShields,
                isEnemyBroken = false,
                isEnemyTelegraphing = false,
                turnNumber = nextTurn,
                isHeroTurn = true,
                isHeroDefending = false,
                enemyIntent = nextIntent,
                heroStance = HeroBattleStance.READY,
                enemyStance = EnemyBattleStance.IDLE,
                lastPopup = FloatingDamage(
                    id = System.nanoTime(),
                    text = "STUNNED!",
                    isHeroTarget = false,
                    isCrit = true
                ),
                battleLog = (battle.battleLog + "${battle.enemy.name} recovers from Break and resets its guard!").takeLast(4)
            )
        }

        if (intent == EnemyIntent.MEND_ROOTS) {
            val heal = 18
            val nextEnemyHp = minOf(battle.enemyMaxHp, battle.enemyHp + heal)
            return slot to battle.copy(
                enemyHp = nextEnemyHp,
                isEnemyTelegraphing = false,
                turnNumber = nextTurn,
                isHeroTurn = true,
                isHeroDefending = false,
                enemyIntent = nextIntent,
                enemyAnimTick = battle.enemyAnimTick + 1,
                heroStance = HeroBattleStance.READY,
                enemyStance = EnemyBattleStance.IDLE,
                vfxType = VfxType.HOLY_LIGHT,
                vfxTick = battle.vfxTick + 1,
                lastPopup = FloatingDamage(
                    id = System.nanoTime(),
                    text = "+$heal HP",
                    isHeroTarget = false,
                    isHeal = true
                ),
                battleLog = (battle.battleLog + "${battle.enemy.name} regrows bark (+$heal HP)!").takeLast(4)
            )
        }

        val mult = when (intent) {
            EnemyIntent.DREAD_BREATH -> 1.85f
            EnemyIntent.HEAVY_CHARGE -> 1.55f
            EnemyIntent.DARK_BOLT -> 1.25f
            else -> 1.0f
        }
        val defenseMitigation = if (intent == EnemyIntent.DARK_BOLT) 0.4f else 0.65f
        val raw = battle.enemy.atk * mult - slot.totalDef() * defenseMitigation
        val guardFactor = if (battle.isHeroDefending) 0.35f else 1.0f
        val parryFactor = when (parryOutcome) {
            ParryOutcome.PERFECT_PARRY -> 0.25f
            ParryOutcome.GUARD -> 0.55f
            ParryOutcome.NONE -> 1.0f
        }
        val accessoryId = slot.effectiveAccessoryId()
        val guardWardFactor = if (accessoryId == "vanguard_dawn_emblem") 0.85f else 1.0f
        val effectiveFactor = minOf(guardFactor, parryFactor) * guardWardFactor
        val dmg = max(2, (raw * effectiveFactor * (rng.nextFloat() * 0.18f + 0.91f)).roundToInt())

        val newHp = max(0, slot.hp.toInt() - dmg)
        var updatedSlot = slot.copy(hp = newHp.toLong())

        var nextEnemyHp = battle.enemyHp
        var nextShields = battle.enemyShields
        var nowBroken = false
        var burstGain = when (parryOutcome) {
            ParryOutcome.PERFECT_PARRY -> 25
            ParryOutcome.GUARD -> 12
            ParryOutcome.NONE -> 4
        }

        val enemyVfx: VfxType
        val logText: String
        val popup: FloatingDamage

        if (parryOutcome == ParryOutcome.PERFECT_PARRY && newHp > 0) {
            val parryRelicMult = when (accessoryId) {
                "vanguard_lion_signet" -> 1.20f
                "vanguard_dawn_emblem" -> 1.30f
                else -> 1.0f
            }
            val counterDmg = max(6, ((slot.totalAtk() * 0.78f - battle.enemy.def * 0.25f) * parryRelicMult).roundToInt())
            nextEnemyHp = max(0, battle.enemyHp - counterDmg)
            val breakResult = applyShieldDamage(battle, 1, nextEnemyHp)
            nextShields = breakResult.first
            nowBroken = breakResult.second
            if (nowBroken) burstGain += 16
            updatedSlot = updatedSlot.copy(mp = minOf(updatedSlot.effectiveMaxMp().toLong(), updatedSlot.mp + 10L))
            enemyVfx = VfxType.PARRY_COUNTER
            logText = "PERFECT PARRY! -$dmg HP, Counter Riposte for $counterDmg dmg (+10 MP)!"
            popup = FloatingDamage(
                id = System.nanoTime(),
                text = if (nowBroken) "PARRY BREAK -$counterDmg" else "PARRY! -$counterDmg",
                isHeroTarget = false,
                isCrit = true
            )
        } else {
            val guardNote = when {
                parryOutcome == ParryOutcome.GUARD -> " (Guarded!)"
                battle.isHeroDefending -> " (Guarded!)"
                else -> ""
            }
            enemyVfx = if (intent == EnemyIntent.DREAD_BREATH || intent == EnemyIntent.DARK_BOLT) {
                VfxType.ENEMY_BREATH
            } else {
                VfxType.ENEMY_STRIKE
            }
            logText = "${battle.enemy.name} attacks for $dmg dmg!$guardNote"
            popup = FloatingDamage(
                id = System.nanoTime(),
                text = if (parryOutcome == ParryOutcome.GUARD) "GUARD -$dmg" else "-$dmg",
                isHeroTarget = true
            )
        }

        val nextBurst = (battle.heroBurstMeter + burstGain).coerceAtMost(100)
        val steppedBattle = battle.copy(
            enemyHp = nextEnemyHp,
            enemyShields = nextShields,
            isEnemyBroken = battle.isEnemyBroken || nowBroken,
            heroBurstMeter = nextBurst,
            turnNumber = nextTurn,
            isHeroTurn = newHp > 0 && nextEnemyHp > 0,
            isHeroDefending = false,
            isEnemyTelegraphing = false,
            enemyIntent = nextIntent,
            enemyAnimTick = battle.enemyAnimTick + 1,
            heroStance = when {
                parryOutcome == ParryOutcome.PERFECT_PARRY || parryOutcome == ParryOutcome.GUARD || battle.isHeroDefending -> HeroBattleStance.GUARD_PARRY
                else -> HeroBattleStance.HURT
            },
            enemyStance = if (nowBroken) EnemyBattleStance.BROKEN else EnemyBattleStance.ATTACK,
            vfxType = enemyVfx,
            vfxTick = battle.vfxTick + 1,
            outcome = if (newHp <= 0) BattleOutcome.DEFEAT else BattleOutcome.ONGOING,
            lastPopup = popup,
            battleLog = (battle.battleLog + logText).takeLast(4)
        )

        if (nextEnemyHp <= 0 && newHp > 0) {
            return resolvePostHeroAction(updatedSlot, steppedBattle, rng).let { (winSlot, winBattle) ->
                winSlot to winBattle.copy(heroStance = HeroBattleStance.VICTORY)
            }
        }
        return updatedSlot to steppedBattle
    }

    private fun applyShieldDamage(
        battle: BattleState,
        shieldHit: Int,
        remainingEnemyHp: Int
    ): Pair<Int, Boolean> {
        if (battle.isEnemyBroken || remainingEnemyHp <= 0) {
            return battle.enemyShields to false
        }
        val remaining = max(0, battle.enemyShields - shieldHit)
        return remaining to (remaining == 0)
    }

    fun evolveHeroClass(slot: SaveSlot): Pair<SaveSlot, EvolutionBonus>? {
        if (!slot.canEvolve()) return null
        val bonus = GameCatalog.evolutionBonusFor(slot.heroClassEnum(), slot.classTier.toInt()) ?: return null
        val newMaxHp = slot.maxHp + bonus.bonusHp
        val newMaxMp = slot.maxMp + bonus.bonusMp
        val evolved = slot.copy(
            classTier = bonus.nextTier.toLong(),
            maxHp = newMaxHp,
            maxMp = newMaxMp,
            atk = slot.atk + bonus.bonusAtk,
            def = slot.def + bonus.bonusDef,
            spd = slot.spd + bonus.bonusSpd
        ).let { s ->
            s.copy(
                hp = s.effectiveMaxHp().toLong(),
                mp = s.effectiveMaxMp().toLong()
            )
        }
        return evolved to bonus
    }

    private fun resolvePostHeroAction(
        slot: SaveSlot,
        battle: BattleState,
        rng: Random
    ): Pair<SaveSlot, BattleState> {
        if (battle.enemyHp > 0) {
            return slot to battle.copy(isHeroTurn = false)
        }

        val droppedPotion = rng.nextFloat() < battle.enemy.dropPotionChance
        var newSlot = slot.copy(
            xp = slot.xp + battle.enemy.xpReward,
            totalXp = slot.totalXp + battle.enemy.xpReward,
            gold = slot.gold + battle.enemy.goldReward,
            potions = slot.potions + if (droppedPotion) 1L else 0L,
            monstersSlain = slot.monstersSlain + 1L,
            defeatedBosses = if (battle.bossNodeId != null && battle.bossNodeId !in slot.defeatedBosses) {
                slot.defeatedBosses + battle.bossNodeId
            } else {
                slot.defeatedBosses
            },
            questStage = when (battle.bossNodeId) {
                "boss_thorn_treant" -> maxOf(slot.questStage, 2L)
                "boss_dread_malakor" -> maxOf(slot.questStage, 3L)
                else -> slot.questStage
            }
        )

        var leveledUpTo: Int? = null
        while (newSlot.xp >= newSlot.xpToNextLevel() && newSlot.level < 99L) {
            val needed = newSlot.xpToNextLevel()
            val nextLevel = newSlot.level + 1L
            val cls = newSlot.heroClassEnum()
            val hpGain = when (cls) {
                HeroClass.BLADE_VANGUARD -> 17L
                HeroClass.ARCANE_WEAVER -> 11L
                HeroClass.SPELLBLADE -> 14L
            }
            val mpGain = when (cls) {
                HeroClass.BLADE_VANGUARD -> 4L
                HeroClass.ARCANE_WEAVER -> 10L
                HeroClass.SPELLBLADE -> 7L
            }
            val newMaxHp = newSlot.maxHp + hpGain
            val newMaxMp = newSlot.maxMp + mpGain
            newSlot = newSlot.copy(
                level = nextLevel,
                xp = newSlot.xp - needed,
                maxHp = newMaxHp,
                maxMp = newMaxMp,
                atk = newSlot.atk + 3L,
                def = newSlot.def + 2L,
                spd = newSlot.spd + 2L
            ).let { s ->
                s.copy(
                    hp = s.effectiveMaxHp().toLong(),
                    mp = s.effectiveMaxMp().toLong()
                )
            }
            leveledUpTo = nextLevel.toInt()
        }

        val rewards = BattleRewards(
            xpGained = battle.enemy.xpReward,
            goldGained = battle.enemy.goldReward,
            leveledUpTo = leveledUpTo,
            evolutionReady = newSlot.canEvolve(),
            droppedPotion = droppedPotion,
            bossDefeatedId = battle.bossNodeId
        )

        val winBattle = battle.copy(
            isHeroTurn = false,
            isEnemyTelegraphing = false,
            heroStance = HeroBattleStance.VICTORY,
            outcome = BattleOutcome.VICTORY,
            rewards = rewards,
            battleLog = (battle.battleLog + "${battle.enemy.name} defeated! +${rewards.xpGained} XP, +${rewards.goldGained}G").takeLast(4)
        )
        return newSlot to winBattle
    }
}
