package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ElementType
import com.example.data.EvolutionBonus
import com.example.data.GameCatalog
import com.example.data.HeroClass
import com.example.data.HeroSkill
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.VfxType
import com.example.data.WeaponStyle
import com.example.game.BattleOutcome
import com.example.game.BattleState
import com.example.game.EnemyBattleStance
import com.example.game.PixelBattleStage.drawPixelBattleStage
import com.example.game.TimingGrade
import com.example.ui.AnimeBattleArt.drawAmbientAnimeMotes
import com.example.ui.AnimeBattleArt.drawAnimeEnemy
import com.example.ui.AnimeBattleArt.drawAnimeHero
import com.example.ui.AnimeBattleArt.drawBattleVfx
import com.example.ui.AnimeBattleArt.drawParryTelegraphRing
import com.example.ui.AnimeBattleArt.drawTimedStrikeRing
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ArcaneMp
import com.example.ui.theme.ArcaneMpDark
import com.example.ui.theme.CardSlateElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EmeraldHpDark
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SakuraPink
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class BattleCommandTab { MAIN, SKILLS, BAG }

private sealed interface PendingTimedAction {
    data object BasicStrike : PendingTimedAction
    data class SkillCast(val skill: HeroSkill) : PendingTimedAction
}

@Composable
fun BattleScreen(
    slot: SaveSlot,
    battle: BattleState,
    onAttack: (TimingGrade) -> Unit,
    onSkill: (HeroSkill, TimingGrade) -> Unit,
    onBurst: () -> Unit,
    onParryTap: () -> Unit,
    onDefend: () -> Unit,
    onUsePotion: () -> Unit,
    onUseEther: () -> Unit,
    onUseElixir: () -> Unit,
    onFlee: () -> Unit,
    onEvolveClass: () -> Unit,
    onVictoryContinue: () -> Unit,
    onDefeatRecover: () -> Unit
) {
    BackHandler {
        if (battle.outcome == BattleOutcome.ONGOING && battle.isHeroTurn && !battle.enemy.isBoss) {
            onFlee()
        }
    }

    var activeTab by remember { mutableStateOf(BattleCommandTab.MAIN) }
    var pendingTimedAction by remember(battle.turnNumber, battle.isHeroTurn) {
        mutableStateOf<PendingTimedAction?>(null)
    }
    var activeCutIn by remember { mutableStateOf<BattleCutInEvent?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "anime_idle")
    val idlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "idle_phase"
    )

    val timedRingProgress = remember { Animatable(0f) }
    LaunchedEffect(pendingTimedAction) {
        val action = pendingTimedAction ?: return@LaunchedEffect
        timedRingProgress.snapTo(0f)
        timedRingProgress.animateTo(1f, animationSpec = tween(durationMillis = 760, easing = LinearEasing))
        if (pendingTimedAction == action) {
            pendingTimedAction = null
            when (action) {
                PendingTimedAction.BasicStrike -> onAttack(TimingGrade.NONE)
                is PendingTimedAction.SkillCast -> onSkill(action.skill, TimingGrade.NONE)
            }
        }
    }

    val parryRingProgress = remember { Animatable(0f) }
    LaunchedEffect(battle.isEnemyTelegraphing, battle.turnNumber) {
        if (battle.isEnemyTelegraphing) {
            parryRingProgress.snapTo(0f)
            parryRingProgress.animateTo(1f, animationSpec = tween(durationMillis = 950, easing = LinearEasing))
        } else {
            parryRingProgress.snapTo(0f)
        }
    }

    fun resolveTimedTap() {
        val action = pendingTimedAction ?: return
        val p = timedRingProgress.value
        val grade = when {
            p in 0.50f..0.86f -> TimingGrade.PERFECT
            p in 0.34f..0.96f -> TimingGrade.GOOD
            else -> TimingGrade.NONE
        }
        pendingTimedAction = null
        if (grade == TimingGrade.PERFECT) {
            val title = when (action) {
                PendingTimedAction.BasicStrike -> "PERFECT CRITICAL!"
                is PendingTimedAction.SkillCast -> "${action.skill.name.uppercase()} (CRIT!)"
            }
            activeCutIn = BattleCutInEvent(
                abilityName = title,
                subtitle = "TIMED PRECISION STRIKE",
                themeColor = SunlitGold
            )
        }
        when (action) {
            PendingTimedAction.BasicStrike -> onAttack(grade)
            is PendingTimedAction.SkillCast -> onSkill(action.skill, grade)
        }
    }

    // Smooth parabolic jump-dash curve (0 -> 1 over 440ms)
    val heroCurve = remember { Animatable(0f) }
    LaunchedEffect(battle.heroAnimTick) {
        if (battle.heroAnimTick > 0) {
            heroCurve.snapTo(0f)
            heroCurve.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = LinearEasing))
            heroCurve.snapTo(0f)
        }
    }

    // Smooth enemy curved pounce (0 -> 1 over 420ms)
    val enemyCurve = remember { Animatable(0f) }
    LaunchedEffect(battle.enemyAnimTick) {
        if (battle.enemyAnimTick > 0) {
            enemyCurve.snapTo(0f)
            enemyCurve.animateTo(1f, animationSpec = tween(durationMillis = 400, easing = LinearEasing))
            enemyCurve.snapTo(0f)
        }
    }

    val vfxProgress = remember { Animatable(1f) }
    val shakeOffsetX = remember { Animatable(0f) }
    val shakeOffsetY = remember { Animatable(0f) }
    val shakeRotation = remember { Animatable(0f) }
    val edgeVignetteAlpha = remember { Animatable(0f) }
    val isCritVignette = remember { mutableStateOf(false) }
    val enemyFlash = remember { Animatable(0f) }
    val heroFlash = remember { Animatable(0f) }

    LaunchedEffect(battle.vfxTick) {
        if (battle.vfxTick > 0) {
            vfxProgress.snapTo(0.01f)
            vfxProgress.animateTo(1f, animationSpec = tween(durationMillis = 430, easing = LinearEasing))
        }
    }

    LaunchedEffect(battle.lastPopup?.id) {
        val popup = battle.lastPopup ?: return@LaunchedEffect
        if (!popup.isHeal) {
            val isCrit = popup.isCrit
            // True arcade hit-stop: 110ms on crits, 55ms on regular strikes
            delay(if (isCrit) 110L else 55L)
            if (popup.isHeroTarget) {
                heroFlash.snapTo(0.92f)
                heroFlash.animateTo(0f, tween(durationMillis = 240))
            } else {
                enemyFlash.snapTo(0.95f)
                enemyFlash.animateTo(0f, tween(durationMillis = 240))
            }
            if (isCrit) {
                isCritVignette.value = !popup.isHeroTarget
                val amp = 24f
                val rot = 2.4f
                edgeVignetteAlpha.snapTo(0.70f)
                launch {
                    edgeVignetteAlpha.animateTo(0f, tween(320))
                }
                launch {
                    shakeOffsetX.snapTo(amp)
                    shakeOffsetX.animateTo(-amp * 0.85f, tween(35))
                    shakeOffsetX.animateTo(amp * 0.65f, tween(35))
                    shakeOffsetX.animateTo(-amp * 0.40f, tween(35))
                    shakeOffsetX.animateTo(amp * 0.20f, tween(40))
                    shakeOffsetX.animateTo(0f, tween(45))
                }
                launch {
                    shakeOffsetY.snapTo(amp * 0.7f)
                    shakeOffsetY.animateTo(-amp * 0.6f, tween(35))
                    shakeOffsetY.animateTo(amp * 0.4f, tween(35))
                    shakeOffsetY.animateTo(-amp * 0.2f, tween(35))
                    shakeOffsetY.animateTo(0f, tween(45))
                }
                launch {
                    shakeRotation.snapTo(rot)
                    shakeRotation.animateTo(-rot * 0.8f, tween(35))
                    shakeRotation.animateTo(rot * 0.5f, tween(35))
                    shakeRotation.animateTo(-rot * 0.25f, tween(35))
                    shakeRotation.animateTo(0f, tween(45))
                }
            } else {
                val amp = 8f
                shakeOffsetX.snapTo(amp)
                shakeOffsetX.animateTo(-amp * 0.7f, tween(45))
                shakeOffsetX.animateTo(amp * 0.4f, tween(45))
                shakeOffsetX.animateTo(0f, tween(55))
            }
        }
    }

    val zone = MapZone.fromId(slot.mapId)
    val backdropRes = if (zone == MapZone.OBSIDIAN_CRYPT) {
        R.drawable.img_battle_bg_obsidian_crypt_1796595357733
    } else {
        R.drawable.img_battle_bg_forest_glade_1796595357890
    }
    val backdropBmp = AnimeWorldArt.rememberAsyncDrawableBitmap(backdropRes, maxDimPx = 1200)

    val equippedWeapon = GameCatalog.weaponById(slot.weaponId)
    val isMagicAttack = equippedWeapon.weaponStyle == WeaponStyle.MAGIC ||
        slot.heroClassEnum() == HeroClass.ARCANE_WEAVER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Enemy Status, Break Shields & Intent Banner
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = when {
                    battle.isEnemyBroken -> SunlitGold
                    battle.enemy.isBoss -> CrimsonDanger
                    else -> SunlitGold
                },
                padding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = battle.enemy.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentText
                            )
                            if (battle.enemy.isBoss) {
                                PixelBadge(text = "BOSS", accentColor = CrimsonDanger)
                            }
                            if (battle.isEnemyBroken) {
                                PixelBadge(text = "BROKEN 1.65x", accentColor = SunlitGold)
                            }
                            if (battle.isAmbush && battle.turnNumber == 1) {
                                PixelBadge(text = "AMBUSHED!", accentColor = CrimsonDanger)
                            }
                        }
                        Text(
                            text = "ATK ${battle.enemy.atk}  DEF ${battle.enemy.def}  SPD ${battle.enemy.spd}" +
                                (battle.enemy.weakness?.let { "  •  Weak: ${it.name}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcaneMp
                        )
                    }
                    PixelBadge(
                        text = "Turn ${battle.turnNumber}",
                        accentColor = SunlitGold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                PixelStatBar(
                    label = "ENEMY HP",
                    current = battle.enemyHp,
                    max = battle.enemyMaxHp,
                    fillColor = CrimsonDanger,
                    trackColor = CrimsonDark
                )

                // Break Shield Pips Bar
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (battle.isEnemyBroken) "GUARD SHATTERED!" else "BREAK SHIELDS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (battle.isEnemyBroken) SunlitGold else ArcaneMp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (pip in 1..battle.enemyMaxShields) {
                            val intact = !battle.isEnemyBroken && pip <= battle.enemyShields
                            Box(
                                modifier = Modifier
                                    .size(width = 18.dp, height = 10.dp)
                                    .background(
                                        color = if (intact) ArcaneMp else DeepSlateSurface,
                                        shape = RoundedCornerShape(3.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (intact) ParchmentText else MutedSlateText.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(3.dp)
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            when {
                                battle.isEnemyBroken -> SunlitGold.copy(alpha = 0.2f)
                                battle.isEnemyTelegraphing || battle.enemyIntent.isHeavy -> CrimsonDark.copy(alpha = 0.65f)
                                else -> CardSlateElevated
                            },
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (battle.enemyIntent.isHeavy || battle.isEnemyTelegraphing) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Incoming enemy attack warning",
                            tint = AmberWarning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = when {
                            battle.isEnemyBroken -> "Staggered! Enemy skips its next attack!"
                            battle.isEnemyTelegraphing -> "INCOMING! Tap PARRY as the golden ring closes!"
                            else -> "Enemy Intent: ${battle.enemyIntent.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            battle.isEnemyBroken -> SunlitGold
                            battle.isEnemyTelegraphing || battle.enemyIntent.isHeavy -> AmberWarning
                            else -> MutedSlateText
                        }
                    )
                }
            }

            // Cel-Shaded Tactical Battle Stage & 60fps VFX Overlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = shakeOffsetX.value
                        translationY = shakeOffsetY.value
                        rotationZ = shakeRotation.value
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 2.dp,
                        color = if (battle.isEnemyTelegraphing) CrimsonDanger else SunlitGold.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .pointerInput(pendingTimedAction, battle.isEnemyTelegraphing) {
                        detectTapGestures {
                            when {
                                pendingTimedAction != null -> resolveTimedTap()
                                battle.isEnemyTelegraphing -> onParryTap()
                            }
                        }
                    }
            ) {
                val heroClassEnum = slot.heroClassEnum()
                val heroBmp = AnimeWorldArt.rememberHeroSpriteSheet(slot.outfitStyle, slot.gender)
                val verticalHeroBmp = AnimeWorldArt.rememberHeroVerticalSpriteSheet(slot.outfitStyle, slot.gender)
                val enemyBmp0 = AnimeWorldArt.rememberEnemySprite(battle.enemy.kind, 0)
                val enemyBmp1 = AnimeWorldArt.rememberEnemySprite(battle.enemy.kind, 1)
                val classAuraColor = when (heroClassEnum) {
                    HeroClass.BLADE_VANGUARD -> SunlitGold
                    HeroClass.ARCANE_WEAVER -> MysticViolet
                    HeroClass.SPELLBLADE -> ArcaneMp
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPixelBattleStage(zone, backdropBmp, idlePhase * 2.2f)
                    drawAmbientAnimeMotes(idlePhase)

                    val unitSize = (minOf(size.width, size.height) * 0.36f).coerceIn(88f, 210f)
                    val hArc = sin(heroCurve.value * PI.toFloat())
                    val heroBaseCenter = Offset(size.width * 0.22f, size.height * 0.74f)
                    // Coiled windup steps back slightly before explosive lunge
                    val windupStep = if (pendingTimedAction != null) -size.width * 0.032f else 0f
                    val heroRecoilX = -heroFlash.value * size.width * 0.07f
                    val heroCenter = Offset(
                        x = heroBaseCenter.x + windupStep + hArc * size.width * 0.38f + heroRecoilX,
                        y = heroBaseCenter.y - hArc * size.height * 0.15f
                    )

                    val eArc = sin(enemyCurve.value * PI.toFloat())
                    val enemyScale = if (battle.enemy.isBoss) unitSize * 1.35f else unitSize * 1.15f
                    val enemyRecoilX = enemyFlash.value * size.width * 0.08f
                    val enemyCenter = Offset(
                        x = size.width * 0.76f - eArc * size.width * 0.26f + enemyRecoilX,
                        y = size.height * 0.72f + eArc * size.height * 0.08f
                    )

                    // 3 class-tinted anime smear afterimages along parabolic jump-dash curve
                    if (hArc > 0.06f) {
                        for (ghostIdx in 3 downTo 1) {
                            val ghostT = (heroCurve.value - ghostIdx * 0.075f).coerceIn(0f, 1f)
                            val gArc = sin(ghostT * PI.toFloat())
                            val ghostCenter = Offset(
                                x = heroBaseCenter.x + gArc * size.width * 0.38f,
                                y = heroBaseCenter.y - gArc * size.height * 0.15f
                            )
                            drawAnimeHero(
                                center = ghostCenter,
                                unitSize = unitSize,
                                heroBmp = heroBmp,
                                verticalHeroBmp = verticalHeroBmp,
                                classTier = slot.classTier.toInt(),
                                stance = battle.heroStance,
                                isDefending = false,
                                idlePhase = idlePhase,
                                alpha = 0.28f / ghostIdx,
                                isAttackPose = true,
                                attackProgress = ghostT,
                                smearTint = classAuraColor,
                                race = slot.race,
                                hairStyle = slot.hairStyle,
                                hairColor = slot.hairColor,
                                eyeColor = slot.eyeColor,
                                faceFeature = slot.faceFeature,
                                outfitStyle = slot.outfitStyle
                            )
                        }
                    }

                    drawAnimeHero(
                        center = heroCenter,
                        unitSize = unitSize,
                        heroBmp = heroBmp,
                        verticalHeroBmp = verticalHeroBmp,
                        classTier = slot.classTier.toInt(),
                        stance = battle.heroStance,
                        isDefending = battle.isHeroDefending,
                        idlePhase = idlePhase,
                        isAttackPose = hArc > 0.06f,
                        isWindupDash = pendingTimedAction != null,
                        attackProgress = heroCurve.value,
                        hitFlashAlpha = heroFlash.value,
                        race = slot.race,
                        hairStyle = slot.hairStyle,
                        hairColor = slot.hairColor,
                        eyeColor = slot.eyeColor,
                        faceFeature = slot.faceFeature,
                        outfitStyle = slot.outfitStyle
                    )

                    val enemyFrame = when {
                        battle.isEnemyBroken -> 0
                        battle.enemyStance == EnemyBattleStance.TELEGRAPH_CHARGE -> if ((idlePhase * 12f).toInt() % 2 == 0) 1 else 0
                        idlePhase < 0.5f -> 0
                        else -> 1
                    }
                    val activeEnemyBmp = if (enemyFrame == 0) enemyBmp0 else enemyBmp1

                    drawAnimeEnemy(
                        center = enemyCenter,
                        unitSize = enemyScale,
                        kind = battle.enemy.kind,
                        stance = battle.enemyStance,
                        isBroken = battle.isEnemyBroken,
                        idlePhase = idlePhase,
                        enemyBitmap = activeEnemyBmp,
                        hitFlashAlpha = enemyFlash.value
                    )

                    if (pendingTimedAction != null) {
                        drawTimedStrikeRing(
                            enemyCenter = enemyCenter,
                            progress = timedRingProgress.value,
                            unitSize = enemyScale
                        )
                    }

                    if (battle.isEnemyTelegraphing) {
                        drawParryTelegraphRing(
                            heroCenter = heroCenter,
                            progress = parryRingProgress.value,
                            unitSize = unitSize
                        )
                    }

                    drawBattleVfx(
                        vfxType = battle.vfxType,
                        progress = vfxProgress.value,
                        heroCenter = heroCenter,
                        enemyCenter = enemyCenter
                    )
                }

                if (edgeVignetteAlpha.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        if (isCritVignette.value) SunlitGold.copy(alpha = edgeVignetteAlpha.value)
                                        else CrimsonDanger.copy(alpha = edgeVignetteAlpha.value)
                                    )
                                )
                            )
                    )
                }

                if (pendingTimedAction != null) {
                    PixelBadge(
                        text = "TAP STAGE OR STRIKE FOR TIMED CRIT!",
                        accentColor = SunlitGold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                } else if (battle.isEnemyTelegraphing) {
                    PixelBadge(
                        text = "INCOMING ATTACK — PARRY!",
                        accentColor = CrimsonDanger,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                } else if (battle.isAmbush && battle.turnNumber == 1 && !battle.isHeroTurn) {
                    PixelBadge(
                        text = "AMBUSHED — ENEMY STRIKES FIRST!",
                        accentColor = CrimsonDanger,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }

                // Floating damage / heal / parry / break popup badge
                val popup = battle.lastPopup
                if (popup != null) {
                    val popupAlign = if (popup.isHeroTarget) Alignment.BottomStart else Alignment.TopEnd
                    val popupColor = when {
                        popup.isHeal -> EmeraldHp
                        popup.isCrit -> SunlitGold
                        else -> CrimsonDanger
                    }
                    PixelBadge(
                        text = popup.text,
                        accentColor = popupColor,
                        modifier = Modifier
                            .align(popupAlign)
                            .padding(18.dp)
                    )
                }
            }

            // Battle Chronicle Log
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                padding = 8.dp
            ) {
                battle.battleLog.takeLast(2).forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText,
                        maxLines = 1
                    )
                }
            }

            // Hero Status + Tactical Command Deck
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                padding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroAppearanceBustCanvas(
                        heroClass = slot.heroClassEnum(),
                        gender = slot.gender,
                        race = slot.race,
                        hairStyle = slot.hairStyle,
                        hairColor = slot.hairColor,
                        eyeColor = slot.eyeColor,
                        faceFeature = slot.faceFeature,
                        outfitStyle = slot.outfitStyle,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, SunlitGold, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${slot.heroName}  Lv.${slot.level} • ${slot.classTitle()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlitGold
                        )
                        Text(
                            text = "${equippedWeapon.name}  •  ATK ${slot.totalAtk()}  DEF ${slot.totalDef()}  SPD ${slot.totalSpd()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlateText
                        )
                    }
                    PixelBadge(
                        text = when {
                            battle.isEnemyTelegraphing -> "PARRY!"
                            battle.isHeroTurn -> "PLAYER TURN"
                            else -> "ENEMY TURN"
                        },
                        accentColor = when {
                            battle.isEnemyTelegraphing -> CrimsonDanger
                            battle.isHeroTurn -> EmeraldHp
                            else -> AmberWarning
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelStatBar(
                        label = "HP",
                        current = slot.hp.toInt(),
                        max = slot.effectiveMaxHp(),
                        fillColor = EmeraldHp,
                        trackColor = EmeraldHpDark,
                        modifier = Modifier.weight(1f)
                    )
                    PixelStatBar(
                        label = "MP",
                        current = slot.mp.toInt(),
                        max = slot.effectiveMaxMp(),
                        fillColor = ArcaneMp,
                        trackColor = ArcaneMpDark,
                        modifier = Modifier.weight(1f)
                    )
                    PixelStatBar(
                        label = "BURST",
                        current = battle.heroBurstMeter,
                        max = 100,
                        fillColor = if (battle.heroBurstMeter >= 100) SunlitGold else MysticViolet,
                        trackColor = DeepSlateSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (pendingTimedAction != null) {
                    Button(
                        onClick = ::resolveTimedTap,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunlitGold,
                            contentColor = ObsidianBg
                        ),
                        border = BorderStroke(2.dp, ParchmentText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("battle_timed_hit_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TAP FOR TIMED CRIT!", style = MaterialTheme.typography.titleMedium)
                    }
                } else if (battle.isEnemyTelegraphing && battle.outcome == BattleOutcome.ONGOING) {
                    Button(
                        onClick = onParryTap,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonDanger,
                            contentColor = ParchmentText
                        ),
                        border = BorderStroke(2.dp, SunlitGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("battle_parry_button")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PARRY & RIPOSTE!", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    when (activeTab) {
                        BattleCommandTab.MAIN -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (battle.heroBurstMeter >= 100 && battle.isHeroTurn && battle.outcome == BattleOutcome.ONGOING) {
                                    Button(
                                        onClick = {
                                            val burstName = when (slot.heroClassEnum()) {
                                                HeroClass.BLADE_VANGUARD -> "DIVINE RADIANCE"
                                                HeroClass.ARCANE_WEAVER -> "ASTRAL CATACLYSM"
                                                HeroClass.SPELLBLADE -> "ECLIPSE CLEAVE"
                                            }
                                            val themeColor = when (slot.heroClassEnum()) {
                                                HeroClass.BLADE_VANGUARD -> SunlitGold
                                                HeroClass.ARCANE_WEAVER -> MysticViolet
                                                HeroClass.SPELLBLADE -> Color(0xFF38BDF8)
                                            }
                                            activeCutIn = BattleCutInEvent(
                                                abilityName = "BURST: $burstName",
                                                subtitle = "ULTIMATE CLASS FINISHER",
                                                themeColor = themeColor
                                            )
                                            onBurst()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MysticViolet,
                                            contentColor = SunlitGold
                                        ),
                                        border = BorderStroke(2.dp, SunlitGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("battle_burst_button")
                                    ) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("UNLEASH CLASS BURST! (100%)", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { pendingTimedAction = PendingTimedAction.BasicStrike },
                                        enabled = battle.isHeroTurn && battle.outcome == BattleOutcome.ONGOING,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isMagicAttack) ArcaneMp else SunlitGold,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("battle_attack_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMagicAttack) Icons.Filled.AutoAwesome else Icons.Filled.SportsMartialArts,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isMagicAttack) "Magic Bolt" else "Sword Strike",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Button(
                                        onClick = onDefend,
                                        enabled = battle.isHeroTurn && battle.outcome == BattleOutcome.ONGOING,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldHp,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("battle_defend_button")
                                    ) {
                                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Defend", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { activeTab = BattleCommandTab.SKILLS },
                                        enabled = battle.isHeroTurn && battle.outcome == BattleOutcome.ONGOING,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MysticViolet,
                                            contentColor = ParchmentText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("battle_skills_button")
                                    ) {
                                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Arts & Spells", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Button(
                                        onClick = { activeTab = BattleCommandTab.BAG },
                                        enabled = battle.isHeroTurn && battle.outcome == BattleOutcome.ONGOING,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CardSlateElevated,
                                            contentColor = ParchmentText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("battle_bag_button")
                                    ) {
                                        Icon(Icons.Filled.Backpack, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Bag / Flee", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        BattleCommandTab.SKILLS -> {
                            val availableSkills = slot.availableSkills()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Column(
                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    availableSkills.chunked(2).forEach { rowSkills ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowSkills.forEach { skill ->
                                                val unlocked = slot.level >= skill.minLevel
                                                val enoughMp = slot.mp >= skill.mpCost
                                                val btnColor = when (skill.element) {
                                                    ElementType.FIRE -> CrimsonDanger
                                                    ElementType.ARCANE -> MysticViolet
                                                    ElementType.HOLY -> SunlitGold
                                                    ElementType.PHYSICAL -> ArcaneMp
                                                }
                                                Button(
                                                    onClick = {
                                                        activeTab = BattleCommandTab.MAIN
                                                        if (skill.isHeal) {
                                                            activeCutIn = BattleCutInEvent(
                                                                abilityName = skill.name.uppercase(),
                                                                subtitle = "RECOVERY ART • ${skill.mpCost} MP",
                                                                themeColor = EmeraldHp
                                                            )
                                                            onSkill(skill, TimingGrade.NONE)
                                                        } else {
                                                            activeCutIn = BattleCutInEvent(
                                                                abilityName = skill.name.uppercase(),
                                                                subtitle = "${skill.powerMultiplier}x IMPACT • ${skill.mpCost} MP",
                                                                themeColor = btnColor
                                                            )
                                                            pendingTimedAction = PendingTimedAction.SkillCast(skill)
                                                        }
                                                    },
                                                    enabled = unlocked && enoughMp && battle.isHeroTurn,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = btnColor,
                                                        contentColor = if (skill.element == ElementType.HOLY || skill.element == ElementType.PHYSICAL) ObsidianBg else ParchmentText
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Text(
                                                        text = if (unlocked) "${skill.name} (${skill.mpCost}MP)" else "Lv.${skill.minLevel}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            if (rowSkills.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { activeTab = BattleCommandTab.MAIN },
                                    border = BorderStroke(1.dp, MutedSlateText),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Back to Commands", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        BattleCommandTab.BAG -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            activeTab = BattleCommandTab.MAIN
                                            onUsePotion()
                                        },
                                        enabled = slot.potions > 0 && battle.isHeroTurn,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Potion (${slot.potions})", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = {
                                            activeTab = BattleCommandTab.MAIN
                                            onUseEther()
                                        },
                                        enabled = slot.ethers > 0 && battle.isHeroTurn,
                                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneMp, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Ether (${slot.ethers})", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            activeTab = BattleCommandTab.MAIN
                                            onUseElixir()
                                        },
                                        enabled = slot.elixirs > 0 && battle.isHeroTurn,
                                        colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Elixir (${slot.elixirs})", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = {
                                            activeTab = BattleCommandTab.MAIN
                                            onFlee()
                                        },
                                        enabled = !battle.enemy.isBoss && battle.isHeroTurn,
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = ParchmentText),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (battle.enemy.isBoss) "No Flee" else "Flee", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { activeTab = BattleCommandTab.MAIN },
                                    border = BorderStroke(1.dp, MutedSlateText),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Back to Commands", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Victory / Defeat Modal Overlay
        if (battle.outcome == BattleOutcome.VICTORY && battle.rewards != null) {
            val rewards = battle.rewards
            val evoReq = slot.nextEvolutionXp()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.74f)),
                contentAlignment = Alignment.Center
            ) {
                PixelPanel(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    borderColor = SunlitGold,
                    backgroundColor = DeepSlateSurface,
                    padding = 20.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("VICTORY!", style = MaterialTheme.typography.displaySmall, color = SunlitGold)
                        Text(
                            text = "${battle.enemy.name} defeated!",
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentText
                        )
                        Text(
                            text = "+${rewards.xpGained} EXP   •   +${rewards.goldGained} Gold",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldHp
                        )
                        if (rewards.droppedPotion) {
                            Text("Looted 1 Potion!", style = MaterialTheme.typography.bodyMedium, color = ArcaneMp)
                        }
                        if (rewards.leveledUpTo != null) {
                            PixelBadge(
                                text = "LEVEL UP! NOW LV.${rewards.leveledUpTo}",
                                accentColor = SunlitGold
                            )
                        }
                        if (evoReq != null) {
                            PixelStatBar(
                                label = "Class Evolution EXP (${slot.classTitle()})",
                                current = slot.totalXp.toInt().coerceAtMost(evoReq),
                                max = evoReq,
                                fillColor = MysticViolet,
                                trackColor = ObsidianBg,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (rewards.evolutionReady || slot.canEvolve()) {
                            Button(
                                onClick = onEvolveClass,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MysticViolet,
                                    contentColor = ParchmentText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("victory_evolve_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "EVOLVE TO ${slot.heroClassEnum().titleForTier(slot.classTier.toInt() + 1).uppercase()}!",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onVictoryContinue,
                            colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("victory_continue_button")
                        ) {
                            Text("Continue Adventure", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else if (battle.outcome == BattleOutcome.DEFEAT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                PixelPanel(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    borderColor = CrimsonDanger,
                    backgroundColor = DeepSlateSurface,
                    padding = 20.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("FALLEN", style = MaterialTheme.typography.displaySmall, color = CrimsonDanger)
                        Text(
                            text = "You collapsed in battle, but villagers can carry you back to Oakhaven Inn.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentText,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onDefeatRecover,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = ObsidianBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("defeat_recover_button")
                        ) {
                            Text("Revive at Oakhaven Inn", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        activeCutIn?.let { cutIn ->
            AnimeActionCutInOverlay(
                event = cutIn,
                slot = slot,
                onFinished = { activeCutIn = null }
            )
        }
    }
}

@Composable
fun ClassEvolutionCeremonyOverlay(
    slot: SaveSlot,
    bonus: EvolutionBonus,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            borderColor = SakuraPink,
            backgroundColor = DeepSlateSurface,
            padding = 22.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroAppearanceBustCanvas(
                    heroClass = slot.heroClassEnum(),
                    gender = slot.gender,
                    race = slot.race,
                    hairStyle = slot.hairStyle,
                    hairColor = slot.hairColor,
                    eyeColor = slot.eyeColor,
                    faceFeature = slot.faceFeature,
                    outfitStyle = slot.outfitStyle,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, SunlitGold, RoundedCornerShape(18.dp))
                )
                PixelBadge(
                    text = "CLASS EVOLUTION • TIER ${bonus.nextTier}",
                    accentColor = SunlitGold
                )
                Text(
                    text = bonus.newTitle.uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = SunlitGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${slot.heroName} ascended with celestial power!",
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentText,
                    textAlign = TextAlign.Center
                )
                PixelPanel(
                    padding = 12.dp,
                    borderColor = MysticViolet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "HP +${bonus.bonusHp}  •  MP +${bonus.bonusMp}  •  ATK +${bonus.bonusAtk}  •  DEF +${bonus.bonusDef}  •  SPD +${bonus.bonusSpd}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldHp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Unlocked Signature Art: ${bonus.unlockedSkillName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArcaneMp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunlitGold,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_evolution_ceremony_button")
                ) {
                    Text("Embrace New Power", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
