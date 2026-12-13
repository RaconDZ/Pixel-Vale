package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.RpgAudioEngine
import com.example.audio.SfxKind
import com.example.data.Direction
import com.example.data.GameCatalog
import com.example.data.GearItem
import com.example.data.GearSlot
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.WeaponStyle
import com.example.game.DialogueChoice
import com.example.game.HeroMotionMode
import com.example.game.NpcRole
import com.example.game.PortraitKind
import com.example.game.RoamingEnemySpawn
import com.example.game.StoryCatalog
import com.example.game.WorldCollision
import com.example.game.WorldMaps
import com.example.ui.AnimeWorldArt.drawAnimeChest
import com.example.ui.AnimeWorldArt.drawAnimeNpc
import com.example.ui.AnimeWorldArt.drawIllustratedZoneMap
import com.example.ui.AnimeWorldArt.drawLoreTablet
import com.example.ui.AnimeWorldArt.drawOverworldAnimeHero
import com.example.ui.AnimeWorldArt.drawOverworldAtmosphere
import com.example.ui.AnimeWorldArt.drawOverworldBoss
import com.example.ui.AnimeWorldArt.drawRoamingEnemy
import com.example.ui.AnimeWorldArt.drawRunDustPuffs
import com.example.ui.theme.ArcaneMp
import com.example.ui.theme.ArcaneMpDark
import com.example.ui.theme.CardSlateElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EmeraldHpDark
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.PixelBorderOuter
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.DialogueState
import com.example.viewmodel.TransitionPhase
import com.example.viewmodel.ZoneTransitionState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun WorldScreen(
    slot: SaveSlot,
    walkStepCount: Int,
    dialogue: DialogueState?,
    showShopDialog: Boolean,
    showCampMenu: Boolean,
    isStoryBlocking: Boolean,
    defeatedRoamingEnemies: Set<String>,
    encounterGraceUntilMs: Long,
    isSaving: Boolean,
    statusBanner: String?,
    zoneTransition: ZoneTransitionState = ZoneTransitionState(),
    onMove: (Direction) -> Unit,
    onStepToTile: (Int, Int, Direction) -> Unit,
    onInteract: () -> Unit,
    onEncounterRoamingEnemy: (RoamingEnemySpawn, Boolean) -> Unit,
    onAdvanceDialogue: () -> Unit,
    onSelectDialogueChoice: (DialogueChoice) -> Unit,
    onDismissDialogue: () -> Unit,
    onOpenCampMenu: () -> Unit,
    onCloseCampMenu: () -> Unit,
    onOpenJournal: () -> Unit,
    onCloseShop: () -> Unit,
    onBuyGear: (GearItem) -> Unit,
    onEquipGear: (GearItem) -> Unit,
    onBuySupply: (String, Int) -> Unit,
    onUsePotion: () -> Unit,
    onUseEther: () -> Unit,
    onEvolveClass: () -> Unit,
    onSaveNow: () -> Unit,
    onReturnToTitle: () -> Unit,
    onReplayIntro: () -> Unit = {}
) {
    var showSettingsInWorld by remember { mutableStateOf(false) }
    var showCreditsInWorld by remember { mutableStateOf(false) }
    var showExitConfirmInWorld by remember { mutableStateOf(false) }
    var showReturnTitleConfirm by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showExitConfirmInWorld -> showExitConfirmInWorld = false
            showReturnTitleConfirm -> showReturnTitleConfirm = false
            showSettingsInWorld -> showSettingsInWorld = false
            showCreditsInWorld -> showCreditsInWorld = false
            dialogue != null -> onDismissDialogue()
            showShopDialog -> onCloseShop()
            showCampMenu -> onCloseCampMenu()
            else -> onOpenCampMenu()
        }
    }

    val isMuted by RpgAudioEngine.isMuted.collectAsStateWithLifecycle()
    val showJoystick by GameSettingsState.showBallJoystick.collectAsStateWithLifecycle()

    val zone = MapZone.fromId(slot.mapId)
    val mapDef = remember(zone) { WorldMaps.byZone(zone) }
    val activeChapter = remember(slot) { StoryCatalog.currentChapter(slot) }
    val zoneMapBitmap = AnimeWorldArt.rememberZoneMapBitmap(zone)
    val npcChibiBmps = AnimeWorldArt.rememberNpcChibiSprites()
    val enemySprites = AnimeWorldArt.rememberAllEnemySprites()

    val runInteractionSource = remember { MutableInteractionSource() }
    val isRunButtonPressed by runInteractionSource.collectIsPressedAsState()

    // 60fps continuous world time + smooth sub-tile analog hero movement & roaming monster aggro AI
    var timeSec by remember { mutableFloatStateOf(0f) }
    val roamingStates = remember(slot.id, slot.mapId) {
        mapDef.roamingEnemies.map {
            RoamingEnemyRuntime(
                spawn = it,
                x = it.homeX.toFloat(),
                y = it.homeY.toFloat(),
                patrolClock = 0f,
                isAlerted = false
            )
        }
    }
    var heroFloatX by remember(slot.id, slot.mapId) { mutableFloatStateOf(slot.posX.toFloat()) }
    var heroFloatY by remember(slot.id, slot.mapId) { mutableFloatStateOf(slot.posY.toFloat()) }
    var joyVecX by remember { mutableFloatStateOf(0f) }
    var joyVecY by remember { mutableFloatStateOf(0f) }
    var tapTarget by remember(slot.id, slot.mapId) { mutableStateOf<Pair<Float, Float>?>(null) }
    var strideAccum by remember { mutableFloatStateOf(0f) }
    var motionModeState by remember { mutableStateOf(HeroMotionMode.IDLE) }
    var dustPuffs by remember(slot.id, slot.mapId) { mutableStateOf<List<RunDustPuff>>(emptyList()) }
    var lastDustSpawnSec by remember { mutableFloatStateOf(0f) }
    var localFacing by remember(slot.id, slot.mapId) { mutableStateOf(Direction.fromRaw(slot.facing)) }

    val latestSlot by rememberUpdatedState(slot)
    val latestMap by rememberUpdatedState(mapDef)
    val latestDialogue by rememberUpdatedState(dialogue)
    val latestShop by rememberUpdatedState(showShopDialog)
    val latestCamp by rememberUpdatedState(showCampMenu)
    val latestStoryBlocking by rememberUpdatedState(isStoryBlocking)
    val latestDefeatedRoaming by rememberUpdatedState(defeatedRoamingEnemies)
    val latestGraceUntil by rememberUpdatedState(encounterGraceUntilMs)
    val latestStepToTile by rememberUpdatedState(onStepToTile)
    val latestEncounterRoaming by rememberUpdatedState(onEncounterRoamingEnemy)
    val latestRunHeld by rememberUpdatedState(isRunButtonPressed)

    // Snap float coordinates if ViewModel teleports the hero (revive/portal)
    LaunchedEffect(slot.posX, slot.posY) {
        val sx = slot.posX.toFloat()
        val sy = slot.posY.toFloat()
        if (abs(heroFloatX - sx) > 1.8f || abs(heroFloatY - sy) > 1.8f) {
            heroFloatX = sx
            heroFloatY = sy
            tapTarget = null
            motionModeState = HeroMotionMode.IDLE
        }
    }

    LaunchedEffect(slot.id, slot.mapId) {
        var lastNanos = 0L
        var blockedFrames = 0
        while (true) {
            withFrameNanos { frameTime ->
                if (lastNanos != 0L) {
                    val dt = ((frameTime - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec += dt
                    if (dustPuffs.isNotEmpty()) {
                        dustPuffs = dustPuffs.filter { (timeSec - it.birthSec) < 0.45f }
                    }

                    val modalOpen = latestDialogue != null || latestShop || latestCamp || latestStoryBlocking
                    if (modalOpen) {
                        tapTarget = null
                        motionModeState = HeroMotionMode.IDLE
                        blockedFrames = 0
                    } else {
                        val jMag = hypot(joyVecX.toDouble(), joyVecY.toDouble()).toFloat()
                        var vx = 0f
                        var vy = 0f
                        var desiredMode = HeroMotionMode.IDLE
                        if (jMag > 0.14f) {
                            tapTarget = null
                            val isSprint = latestRunHeld || jMag > 0.72f
                            desiredMode = if (isSprint) HeroMotionMode.RUN else HeroMotionMode.WALK
                            val speed = if (isSprint) 6.2f else 3.7f * (jMag / 0.72f).coerceIn(0.45f, 1.0f)
                            vx = (joyVecX / jMag) * speed
                            vy = (joyVecY / jMag) * speed
                        } else {
                            val target = tapTarget
                            if (target != null) {
                                val dx = target.first - heroFloatX
                                val dy = target.second - heroFloatY
                                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                if (dist < 0.08f) {
                                    tapTarget = null
                                } else {
                                    desiredMode = if (latestRunHeld) HeroMotionMode.RUN else HeroMotionMode.WALK
                                    val speed = if (latestRunHeld) 6.0f else 3.7f
                                    vx = (dx / dist) * speed
                                    vy = (dy / dist) * speed
                                }
                            }
                        }

                        if (vx != 0f || vy != 0f) {
                            val newFacing = if (abs(vx) >= abs(vy)) {
                                if (vx > 0f) Direction.RIGHT else Direction.LEFT
                            } else {
                                if (vy > 0f) Direction.DOWN else Direction.UP
                            }
                            localFacing = newFacing

                            var actualX = heroFloatX
                            var actualY = heroFloatY
                            val defeated = latestSlot.defeatedBosses

                            val candX = heroFloatX + vx * dt
                            if (WorldCollision.canStandSubTile(latestMap, defeated, candX, actualY)) {
                                actualX = candX
                            } else if (abs(vy) < 0.35f) {
                                val snapY = heroFloatY.roundToInt().toFloat()
                                val diffY = snapY - heroFloatY
                                if (abs(diffY) in 0.03f..0.44f &&
                                    WorldCollision.canStandSubTile(latestMap, defeated, candX, snapY)
                                ) {
                                    val nudge = (diffY.coerceIn(-1f, 1f)) * 3.6f * dt
                                    actualY = if (abs(diffY) <= abs(nudge)) snapY else heroFloatY + nudge
                                }
                            }

                            val candY = actualY + vy * dt
                            if (WorldCollision.canStandSubTile(latestMap, defeated, actualX, candY)) {
                                actualY = candY
                            } else if (abs(vx) < 0.35f) {
                                val snapX = actualX.roundToInt().toFloat()
                                val diffX = snapX - actualX
                                if (abs(diffX) in 0.03f..0.44f &&
                                    WorldCollision.canStandSubTile(latestMap, defeated, snapX, candY)
                                ) {
                                    val nudge = (diffX.coerceIn(-1f, 1f)) * 3.6f * dt
                                    actualX = if (abs(diffX) <= abs(nudge)) snapX else actualX + nudge
                                }
                            }

                            val moved = hypot((actualX - heroFloatX).toDouble(), (actualY - heroFloatY).toDouble()).toFloat()
                            heroFloatX = actualX
                            heroFloatY = actualY

                            if (moved > 0.001f) {
                                motionModeState = desiredMode
                                blockedFrames = 0
                                val cadence = if (desiredMode == HeroMotionMode.RUN) 9.8f else 7.2f
                                strideAccum += moved * cadence
                                if (desiredMode == HeroMotionMode.RUN && (timeSec - lastDustSpawnSec) >= 0.11f) {
                                    lastDustSpawnSec = timeSec
                                    dustPuffs = (dustPuffs + RunDustPuff(heroFloatX, heroFloatY, timeSec)).takeLast(8)
                                }
                                val tileX = heroFloatX.roundToInt()
                                val tileY = heroFloatY.roundToInt()
                                if (tileX != latestSlot.posX.toInt() || tileY != latestSlot.posY.toInt()) {
                                    if (latestMap.portals.any { it.x == tileX && it.y == tileY }) {
                                        tapTarget = null
                                    }
                                    latestStepToTile(tileX, tileY, newFacing)
                                }
                            } else {
                                motionModeState = HeroMotionMode.IDLE
                                blockedFrames++
                                if (blockedFrames > 10 && tapTarget != null) {
                                    tapTarget = null
                                }
                                if (newFacing.name != latestSlot.facing) {
                                    latestStepToTile(latestSlot.posX.toInt(), latestSlot.posY.toInt(), newFacing)
                                }
                            }
                        } else {
                            if (motionModeState != HeroMotionMode.IDLE) {
                                motionModeState = HeroMotionMode.IDLE
                                if (localFacing.name != latestSlot.facing) {
                                    latestStepToTile(latestSlot.posX.toInt(), latestSlot.posY.toInt(), localFacing)
                                }
                            }
                            blockedFrames = 0
                        }

                        // Roaming enemy aggro chase AI & first-strike ambush in danger zones
                        if (latestMap.zone.isDangerZone) {
                            val graceActive = System.currentTimeMillis() < latestGraceUntil
                            val defeated = latestSlot.defeatedBosses
                            var collidedAmbush: RoamingEnemySpawn? = null
                            for (enemy in roamingStates) {
                                if (enemy.spawn.id in latestDefeatedRoaming) continue
                                enemy.patrolClock += dt
                                val (patrolX, patrolY) = roamingEnemyWorldPos(enemy.spawn, enemy.patrolClock)
                                val distToHero = hypot((heroFloatX - enemy.x).toDouble(), (heroFloatY - enemy.y).toDouble()).toFloat()
                                val distFromHome = hypot((enemy.x - enemy.spawn.homeX).toDouble(), (enemy.y - enemy.spawn.homeY).toDouble()).toFloat()

                                val shouldChase = !graceActive && distToHero <= 3.5f && distFromHome <= 5.5f
                                enemy.isAlerted = shouldChase

                                val targetX = if (shouldChase) heroFloatX else patrolX
                                val targetY = if (shouldChase) heroFloatY else patrolY
                                val speed = if (shouldChase) {
                                    enemy.spawn.speedTilesPerSec * 1.48f
                                } else {
                                    enemy.spawn.speedTilesPerSec * 1.18f
                                }
                                val dx = targetX - enemy.x
                                val dy = targetY - enemy.y
                                val moveDist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                if (moveDist > 0.04f) {
                                    val step = (speed * dt).coerceAtMost(moveDist)
                                    val candX = enemy.x + (dx / moveDist) * step
                                    if (WorldCollision.canStandSubTile(latestMap, defeated, candX, enemy.y)) {
                                        enemy.x = candX
                                    }
                                    val candY = enemy.y + (dy / moveDist) * step
                                    if (WorldCollision.canStandSubTile(latestMap, defeated, enemy.x, candY)) {
                                        enemy.y = candY
                                    }
                                }

                                val postDist = hypot((heroFloatX - enemy.x).toDouble(), (heroFloatY - enemy.y).toDouble()).toFloat()
                                if (!graceActive && postDist <= 0.72f && collidedAmbush == null) {
                                    collidedAmbush = enemy.spawn
                                }
                            }
                            if (collidedAmbush != null) {
                                tapTarget = null
                                motionModeState = HeroMotionMode.IDLE
                                latestEncounterRoaming(collidedAmbush, true)
                            }
                        }
                    }
                }
                lastNanos = frameTime
            }
        }
    }

    val facingDir = localFacing
    val heroTileX = heroFloatX.roundToInt()
    val heroTileY = heroFloatY.roundToInt()
    val frontX = heroTileX + when (facingDir) {
        Direction.LEFT -> -1
        Direction.RIGHT -> 1
        else -> 0
    }
    val frontY = heroTileY + when (facingDir) {
        Direction.UP -> -1
        Direction.DOWN -> 1
        else -> 0
    }

    val contextActionLabel = remember(slot, mapDef, frontX, frontY) {
        when {
            mapDef.bosses.any { it.x == frontX && it.y == frontY && it.id !in slot.defeatedBosses } -> "FIGHT"
            mapDef.npcs.any { it.x == frontX && it.y == frontY } -> "TALK"
            mapDef.chests.any { it.x == frontX && it.y == frontY } -> "OPEN"
            mapDef.fountains.any { it.first == frontX && it.second == frontY } ||
                mapDef.campfires.any { it.first == frontX && it.second == frontY } -> "REST"
            mapDef.loreTablets.any { it.x == frontX && it.y == frontY } ||
                mapDef.signposts.any { it.x == frontX && it.y == frontY } -> "READ"
            else -> "ACT"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        // Top RPG HUD
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            padding = 8.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, SunlitGold, RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${slot.heroName} Lv.${slot.level} • ${slot.classTitle()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlitGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${slot.gold}G",
                            style = MaterialTheme.typography.labelLarge,
                            color = SunlitGold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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
                    }
                }
                IconButton(
                    onClick = {
                        RpgAudioEngine.toggleMute()
                        if (!RpgAudioEngine.isMuted.value) {
                            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                        }
                    },
                    modifier = Modifier
                        .background(CardSlateElevated, RoundedCornerShape(6.dp))
                        .border(1.dp, MutedSlateText.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .minimumInteractiveComponentSize()
                        .testTag("audio_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute Sound" else "Mute Sound",
                        tint = if (isMuted) MutedSlateText else SunlitGold
                    )
                }
                IconButton(
                    onClick = {
                        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                        onOpenCampMenu()
                    },
                    modifier = Modifier
                        .background(CardSlateElevated, RoundedCornerShape(6.dp))
                        .border(1.dp, SunlitGold, RoundedCornerShape(6.dp))
                        .minimumInteractiveComponentSize()
                        .testTag("camp_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open Game Pause Menu",
                        tint = SunlitGold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = EmeraldHp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Ch.${activeChapter.number} • ${zone.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (slot.canEvolve()) {
                        Button(
                            onClick = onEvolveClass,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MysticViolet,
                                contentColor = ParchmentText
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hud_evolve_button")
                        ) {
                            Text("EVOLVE!", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenJournal,
                        border = BorderStroke(1.dp, ArcaneMp.copy(alpha = 0.85f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quest_journal_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Open Quest Journal",
                            tint = ArcaneMp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Journal (${slot.discoveredLore.size}/${StoryCatalog.loreEntries.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcaneMp
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelBadge(
                    text = if (zone.isDangerZone) "DANGER ZONE" else "SAFE ZONE",
                    accentColor = if (zone.isDangerZone) CrimsonDanger else EmeraldHp
                )
                Text(
                    text = GameCatalog.questObjective(slot.questStage.toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top-Down Anime World Map Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, SunlitGold.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                .background(PixelBorderOuter)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val canvasW = constraints.maxWidth.toFloat()
                val canvasH = constraints.maxHeight.toFloat()
                val visibleSpan = 13.0f
                val tilePx = (minOf(canvasW, canvasH) / visibleSpan).coerceAtLeast(24f)
                val tilesX = canvasW / tilePx
                val tilesY = canvasH / tilePx

                val heroX = heroFloatX
                val heroY = heroFloatY
                val activeMotionMode = motionModeState
                val activeStride = strideAccum

                val overworldHeroBmp = AnimeWorldArt.rememberHeroSpriteSheet(slot.outfitStyle, slot.gender)
                val verticalHeroBmp = AnimeWorldArt.rememberHeroVerticalSpriteSheet(slot.outfitStyle, slot.gender)

                val camX = (heroX + 0.5f - tilesX / 2f).coerceIn(0f, (mapDef.width - tilesX).coerceAtLeast(0f))
                val camY = (heroY + 0.5f - tilesY / 2f).coerceIn(0f, (mapDef.height - tilesY).coerceAtLeast(0f))
                val weaponStyle = remember(slot.weaponId) { GameCatalog.weaponById(slot.weaponId).weaponStyle }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(camX, camY, tilePx) {
                            detectTapGestures { tap ->
                                val tappedWorldX = (camX + tap.x / tilePx - 0.5f).coerceIn(0f, (mapDef.width - 1).toFloat())
                                val tappedWorldY = (camY + tap.y / tilePx - 0.5f).coerceIn(0f, (mapDef.height - 1).toFloat())
                                val dist = hypot((tappedWorldX - heroFloatX).toDouble(), (tappedWorldY - heroFloatY).toDouble()).toFloat()
                                if (dist < 0.55f) {
                                    tapTarget = null
                                    onInteract()
                                } else {
                                    val tx = tappedWorldX.roundToInt()
                                    val ty = tappedWorldY.roundToInt()
                                    tapTarget = Pair(tx.toFloat(), ty.toFloat())
                                }
                            }
                        }
                ) {
                    drawIllustratedZoneMap(
                        zoneBitmap = zoneMapBitmap,
                        mapDef = mapDef,
                        zone = zone,
                        slot = slot,
                        camX = camX,
                        camY = camY,
                        tilesX = tilesX,
                        tilesY = tilesY,
                        tilePx = tilePx,
                        timeSec = timeSec
                    )

                    val startRow = floor(camY).toInt().coerceIn(0, mapDef.height - 1)
                    val endRow = kotlin.math.ceil(camY + tilesY).toInt().coerceIn(0, mapDef.height - 1)

                    // Ornate Chests
                    mapDef.chests.forEach { chest ->
                        val sx = (chest.x - camX) * tilePx
                        val sy = (chest.y - camY) * tilePx
                        drawAnimeChest(
                            topLeft = Offset(sx, sy),
                            tilePx = tilePx,
                            isOpened = chest.id in slot.openedChests,
                            timeSec = timeSec
                        )
                    }

                    drawRunDustPuffs(
                        puffs = dustPuffs,
                        camX = camX,
                        camY = camY,
                        tilePx = tilePx,
                        timeSec = timeSec
                    )

                    // Y-sorted Lore Tablets, NPCs, Bosses, Roaming Enemies & Animated Pixel Hero
                    val heroSortRow = kotlin.math.round(heroY).toInt().coerceIn(startRow, endRow)
                    for (ty in startRow..endRow) {
                        mapDef.loreTablets.filter { it.y == ty }.forEach { tablet ->
                            drawLoreTablet(
                                topLeft = Offset((tablet.x - camX) * tilePx, (tablet.y - camY) * tilePx),
                                tilePx = tilePx,
                                discovered = tablet.id in slot.discoveredLore,
                                timeSec = timeSec
                            )
                        }
                        mapDef.npcs.filter { it.y == ty }.forEach { npc ->
                            drawAnimeNpc(
                                topLeft = Offset((npc.x - camX) * tilePx, (npc.y - camY) * tilePx),
                                tilePx = tilePx,
                                role = npc.role,
                                spriteBmp = npcChibiBmps[npc.role],
                                timeSec = timeSec
                            )
                        }
                        mapDef.bosses.filter { it.y == ty && it.id !in slot.defeatedBosses }.forEach { boss ->
                            drawOverworldBoss(
                                topLeft = Offset((boss.x - camX) * tilePx, (boss.y - camY) * tilePx),
                                tilePx = tilePx,
                                kind = boss.enemyKind,
                                timeSec = timeSec,
                                enemySprites = enemySprites
                            )
                        }
                        roamingStates.forEach { enemy ->
                            if (enemy.spawn.id !in defeatedRoamingEnemies) {
                                if (enemy.y.roundToInt().coerceIn(startRow, endRow) == ty) {
                                    val distToHero = hypot((heroX - enemy.x).toDouble(), (heroY - enemy.y).toDouble()).toFloat()
                                    drawRoamingEnemy(
                                        topLeft = Offset((enemy.x - camX) * tilePx, (enemy.y - camY) * tilePx),
                                        tilePx = tilePx,
                                        kind = enemy.spawn.enemyKind,
                                        isAlerted = enemy.isAlerted || distToHero <= 2.4f,
                                        timeSec = timeSec,
                                        enemySprites = enemySprites
                                    )
                                }
                            }
                        }
                        if (heroSortRow == ty) {
                            val hx = (heroX - camX) * tilePx
                            val hy = (heroY - camY) * tilePx
                            drawOverworldAnimeHero(
                                topLeft = Offset(hx, hy),
                                tilePx = tilePx,
                                facing = facingDir,
                                heroBmp = overworldHeroBmp,
                                verticalHeroBmp = verticalHeroBmp,
                                classTier = slot.classTier.toInt(),
                                motionMode = activeMotionMode,
                                stridePhase = activeStride,
                                timeSec = timeSec,
                                race = slot.race,
                                hairStyle = slot.hairStyle,
                                hairColor = slot.hairColor,
                                eyeColor = slot.eyeColor,
                                faceFeature = slot.faceFeature,
                                outfitStyle = slot.outfitStyle
                            )
                        }
                    }

                    // Drifting sunlit motes & petals
                    drawOverworldAtmosphere(zone = zone, timeSec = timeSec)
                }
            }

            // Status toast banner
            if (statusBanner != null) {
                PixelBadge(
                    text = statusBanner,
                    accentColor = SunlitGold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                )
            }

            // Expressive Portrait Dialogue Overlay inside viewport
            if (dialogue != null) {
                WorldDialogueBox(
                    slot = slot,
                    beats = dialogue.beats,
                    beatIndex = dialogue.beatIndex,
                    choices = dialogue.choices,
                    onAdvanceBeat = onAdvanceDialogue,
                    onSelectChoice = onSelectDialogueChoice,
                    onDismiss = onDismissDialogue,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Cinematic Portal / Doorway Fade Curtain & Zone Nameplate Banner Overlay
            val curtainAlpha by animateFloatAsState(
                targetValue = if (zoneTransition.phase == TransitionPhase.FADING_OUT) 1f else 0f,
                animationSpec = tween(durationMillis = 210),
                label = "zone_transition_curtain"
            )
            if (curtainAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg.copy(alpha = curtainAlpha))
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = zoneTransition.phase == TransitionPhase.FADING_IN ||
                    zoneTransition.phase == TransitionPhase.BANNER_HOLD,
                enter = fadeIn(tween(240)) + slideInVertically { -it / 3 },
                exit = fadeOut(tween(300)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp, start = 18.dp, end = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepSlateSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, SunlitGold),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = zoneTransition.zone.displayName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = SunlitGold,
                            textAlign = TextAlign.Center
                        )
                        if (zoneTransition.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = zoneTransition.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls: Ball Cursor Joystick + Primary Contextual Action + Save/Home
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showJoystick) {
                BallCursorPad(
                    onVectorChanged = { vx, vy ->
                        joyVecX = vx
                        joyVecY = vy
                    }
                )
            } else {
                PixelPanel(
                    padding = 10.dp,
                    borderColor = MutedSlateText.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                ) {
                    Text(
                        text = "Tap on the map to walk.\nToggle Joystick in Menu > Settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlateText
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sprintActive = isRunButtonPressed || motionModeState == HeroMotionMode.RUN
                    Button(
                        onClick = {},
                        interactionSource = runInteractionSource,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sprintActive) EmeraldHp else CardSlateElevated,
                            contentColor = if (sprintActive) ObsidianBg else ParchmentText
                        ),
                        border = BorderStroke(
                            2.dp,
                            if (sprintActive) SunlitGold else MutedSlateText.copy(alpha = 0.7f)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("sprint_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = "Hold to Sprint",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RUN", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onInteract,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (contextActionLabel != "ACT") SunlitGold else CardSlateElevated,
                            contentColor = if (contextActionLabel != "ACT") ObsidianBg else ParchmentText
                        ),
                        border = BorderStroke(2.dp, SunlitGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(width = 114.dp, height = 54.dp)
                            .testTag("interact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TouchApp,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = contextActionLabel,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSaveNow,
                        enabled = !isSaving,
                        border = BorderStroke(1.5.dp, EmeraldHp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = "Save to Cloud",
                            tint = EmeraldHp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", style = MaterialTheme.typography.labelSmall, color = EmeraldHp)
                    }
                    OutlinedButton(
                        onClick = onReturnToTitle,
                        border = BorderStroke(1.5.dp, MutedSlateText),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("title_return_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Title Screen",
                            tint = ParchmentText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showShopDialog) {
        BlacksmithShopDialog(
            slot = slot,
            onBuyGear = onBuyGear,
            onBuySupply = onBuySupply,
            onDismiss = onCloseShop
        )
    }

    if (showCampMenu) {
        CampMenuDialog(
            slot = slot,
            onUsePotion = onUsePotion,
            onUseEther = onUseEther,
            onEquipGear = onEquipGear,
            onEvolveClass = onEvolveClass,
            onOpenJournal = onOpenJournal,
            onSaveNow = onSaveNow,
            onOpenSettings = {
                onCloseCampMenu()
                showSettingsInWorld = true
            },
            onOpenCredits = {
                onCloseCampMenu()
                showCreditsInWorld = true
            },
            onReturnToTitle = {
                onCloseCampMenu()
                showReturnTitleConfirm = true
            },
            onRequestExit = {
                onCloseCampMenu()
                showExitConfirmInWorld = true
            },
            onDismiss = onCloseCampMenu
        )
    }

    if (showSettingsInWorld) {
        SettingsMenuDialog(
            onReplayIntro = onReplayIntro,
            onDismiss = { showSettingsInWorld = false }
        )
    }

    if (showCreditsInWorld) {
        CreditsDialog(onDismiss = { showCreditsInWorld = false })
    }

    if (showReturnTitleConfirm) {
        AlertDialog(
            onDismissRequest = { showReturnTitleConfirm = false },
            containerColor = DeepSlateSurface,
            title = {
                Text("Return to Main Menu?", style = MaterialTheme.typography.headlineSmall, color = SunlitGold)
            },
            text = {
                Text(
                    "Your current progress will be saved automatically before returning to the Main Menu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReturnTitleConfirm = false
                        onReturnToTitle()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_return_main_menu_button")
                ) {
                    Text("Main Menu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReturnTitleConfirm = false }) {
                    Text("Keep Playing", color = ParchmentText)
                }
            }
        )
    }

    if (showExitConfirmInWorld) {
        ConfirmExitGameDialog(
            saveFirstMessage = true,
            onBeforeExit = onSaveNow,
            onDismiss = { showExitConfirmInWorld = false }
        )
    }
}

private class RoamingEnemyRuntime(
    val spawn: RoamingEnemySpawn,
    var x: Float,
    var y: Float,
    var patrolClock: Float = 0f,
    var isAlerted: Boolean = false
)

private fun roamingEnemyWorldPos(spawn: RoamingEnemySpawn, timeSec: Float): Pair<Float, Float> {
    val span = hypot(spawn.patrolDx.toDouble(), spawn.patrolDy.toDouble()).toFloat().coerceAtLeast(1f)
    val cycle = (timeSec * spawn.speedTilesPerSec / span) % 2f
    val progress = 1f - abs(cycle - 1f)
    return (spawn.homeX + spawn.patrolDx * progress) to (spawn.homeY + spawn.patrolDy * progress)
}

@Composable
private fun BallCursorPad(onVectorChanged: (Float, Float) -> Unit) {
    val latestOnVector by rememberUpdatedState(onVectorChanged)
    var isDragging by remember { mutableStateOf(false) }
    val knobX = remember { Animatable(0f) }
    val knobY = remember { Animatable(0f) }

    LaunchedEffect(isDragging) {
        if (!isDragging) {
            launch { knobX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f)) }
            launch { knobY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f)) }
        }
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(134.dp)
            .testTag("ball_cursor_pad")
            .pointerInput(Unit) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = size.width * 0.34f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isDragging = true
                    fun updatePos(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        val clampedDist = dist.coerceAtMost(maxR)
                        val scale = if (dist > 0.001f) clampedDist / dist else 0f
                        val cx = dx * scale
                        val cy = dy * scale
                        val nx = (cx / maxR).coerceIn(-1f, 1f)
                        val ny = (cy / maxR).coerceIn(-1f, 1f)
                        latestOnVector(nx, ny)
                        scope.launch {
                            knobX.snapTo(cx)
                            knobY.snapTo(cy)
                        }
                    }
                    updatePos(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) break
                        change.consume()
                        updatePos(change.position)
                    }
                    latestOnVector(0f, 0f)
                    isDragging = false
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val outerR = size.minDimension * 0.46f
            val sprintRingR = outerR * 0.72f
            val ballR = size.minDimension * 0.19f
            val ballCenter = Offset(center.x + knobX.value, center.y + knobY.value)
            val maxR = size.width * 0.34f
            val mag = hypot(knobX.value.toDouble(), knobY.value.toDouble()).toFloat() / maxR.coerceAtLeast(1f)
            val isSprinting = isDragging && mag > 0.72f

            // Outer obsidian-slate circular track with golden/emerald sprint ring
            drawCircle(color = DeepSlateSurface, radius = outerR, center = center)
            drawCircle(
                color = if (isSprinting) EmeraldHp else SunlitGold.copy(alpha = if (isDragging) 0.9f else 0.55f),
                radius = outerR,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isSprinting) 3.5.dp.toPx() else 3.dp.toPx())
            )
            drawCircle(
                color = CardSlateElevated,
                radius = sprintRingR,
                center = center
            )
            drawCircle(
                color = if (isSprinting) EmeraldHp.copy(alpha = 0.65f) else SunlitGold.copy(alpha = 0.25f),
                radius = sprintRingR,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
            )
            if (isDragging) {
                drawLine(
                    color = (if (isSprinting) EmeraldHp else SunlitGold).copy(alpha = 0.55f),
                    start = center,
                    end = ballCenter,
                    strokeWidth = 3.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
            // Subtle directional compass pips
            val pipR = outerR * 0.85f
            listOf(
                Offset(center.x, center.y - pipR),
                Offset(center.x, center.y + pipR),
                Offset(center.x - pipR, center.y),
                Offset(center.x + pipR, center.y)
            ).forEach { pip ->
                drawCircle(
                    color = (if (isSprinting) EmeraldHp else SunlitGold).copy(alpha = 0.55f),
                    radius = 2.5.dp.toPx(),
                    center = pip
                )
            }

            // Ball cursor drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = ballR * 1.04f,
                center = Offset(ballCenter.x + 2.dp.toPx(), ballCenter.y + 3.dp.toPx())
            )
            // Tactile glowing Ball Cursor sphere
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = when {
                        isSprinting -> listOf(Color(0xFFECFDF5), EmeraldHp, Color(0xFF047857))
                        isDragging -> listOf(Color(0xFFFFFBEB), SunlitGold, Color(0xFFB45309))
                        else -> listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155))
                    },
                    center = Offset(ballCenter.x - ballR * 0.28f, ballCenter.y - ballR * 0.28f),
                    radius = ballR * 1.25f
                ),
                radius = ballR,
                center = ballCenter
            )
            drawCircle(
                color = if (isDragging) Color(0xFFFFFBEB) else SunlitGold.copy(alpha = 0.75f),
                radius = ballR,
                center = ballCenter,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun BlacksmithShopDialog(
    slot: SaveSlot,
    onBuyGear: (GearItem) -> Unit,
    onBuySupply: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val heroClass = slot.heroClassEnum()
    var showAllClasses by remember { mutableStateOf(false) }
    val catalogGear = remember(heroClass, showAllClasses) {
        GameCatalog.allGear.filter { it.price > 0 && (showAllClasses || it.isCompatibleWith(heroClass)) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gareth's Forge & Atelier", style = MaterialTheme.typography.titleMedium, color = SunlitGold)
                PixelBadge(text = "${slot.gold}G", accentColor = SunlitGold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelPanel(borderColor = SunlitGold.copy(alpha = 0.65f), padding = 8.dp) {
                    Text(
                        text = StoryCatalog.npcStoryQuote(NpcRole.BLACKSMITH, slot),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                }
                Text("SUPPLIES", style = MaterialTheme.typography.titleSmall, color = EmeraldHp)
                ShopSupplyRow("Potion (+38 HP)", "Owned: ${slot.potions}", 25, slot.gold >= 25) {
                    onBuySupply("potion", 25)
                }
                ShopSupplyRow("Ether (+20 MP)", "Owned: ${slot.ethers}", 35, slot.gold >= 35) {
                    onBuySupply("ether", 35)
                }
                ShopSupplyRow("Elixir (Full Restore)", "Owned: ${slot.elixirs}", 95, slot.gold >= 95) {
                    onBuySupply("elixir", 95)
                }

                HorizontalDivider(color = MutedSlateText.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CLASS ARMORY & RELICS", style = MaterialTheme.typography.titleSmall, color = SunlitGold)
                    OutlinedButton(
                        onClick = { showAllClasses = !showAllClasses },
                        border = BorderStroke(1.dp, ArcaneMp.copy(alpha = 0.8f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_class_filter_button")
                    ) {
                        Text(
                            text = if (showAllClasses) "All Classes" else heroClass.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcaneMp
                        )
                    }
                }

                catalogGear.forEach { gear ->
                    val compatible = gear.isCompatibleWith(heroClass)
                    val owned = gear.id in slot.ownedGear
                    val equipped = slot.weaponId == gear.id ||
                        slot.armorId == gear.id ||
                        slot.effectiveAccessoryId() == gear.id
                    val typeTag = when (gear.slot) {
                        GearSlot.WEAPON -> if (gear.weaponStyle == WeaponStyle.MAGIC) "MAGIC" else "WEAPON"
                        GearSlot.ARMOR -> "ARMOR"
                        GearSlot.ACCESSORY -> "RELIC"
                    }
                    val statText = buildString {
                        append("[$typeTag] ")
                        if (gear.bonusAtk > 0) append("+${gear.bonusAtk} ATK ")
                        if (gear.bonusDef > 0) append("+${gear.bonusDef} DEF ")
                        if (gear.bonusSpd > 0) append("+${gear.bonusSpd} SPD ")
                        if (gear.bonusHp > 0) append("+${gear.bonusHp} HP ")
                        if (gear.bonusMp > 0) append("+${gear.bonusMp} MP ")
                        if (gear.perkSummary.isNotBlank()) append("• ${gear.perkSummary}")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardSlateElevated, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(gear.name, style = MaterialTheme.typography.labelLarge, color = ParchmentText)
                            Text(
                                statText.trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (gear.slot == GearSlot.ACCESSORY) SunlitGold else if (gear.weaponStyle == WeaponStyle.MAGIC) MysticViolet else ArcaneMp
                            )
                            if (!compatible) {
                                Text(
                                    text = "Locked (${gear.allowedClasses.joinToString { it.displayName }})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonDanger
                                )
                            }
                        }
                        Button(
                            onClick = { onBuyGear(gear) },
                            enabled = compatible && (equipped || owned || slot.gold >= gear.price),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    !compatible -> DeepSlateSurface
                                    equipped -> EmeraldHpDark
                                    else -> SunlitGold
                                },
                                contentColor = if (equipped || !compatible) ParchmentText else ObsidianBg
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = when {
                                    !compatible -> "Locked"
                                    equipped -> "Equipped"
                                    owned -> "Equip"
                                    else -> "${gear.price}G"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Leave Forge", color = SunlitGold)
            }
        }
    )
}

@Composable
private fun ShopSupplyRow(
    title: String,
    ownedText: String,
    price: Int,
    canAfford: Boolean,
    onBuy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSlateElevated, RoundedCornerShape(6.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = ParchmentText)
            Text(ownedText, style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
        }
        Button(
            onClick = onBuy,
            enabled = canAfford,
            colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text("${price}G", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CampMenuDialog(
    slot: SaveSlot,
    onUsePotion: () -> Unit,
    onUseEther: () -> Unit,
    onEquipGear: (GearItem) -> Unit,
    onEvolveClass: () -> Unit,
    onOpenJournal: () -> Unit,
    onSaveNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCredits: () -> Unit,
    onReturnToTitle: () -> Unit,
    onRequestExit: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val evoReq = slot.nextEvolutionXp()
    val activeChapter = remember(slot) { StoryCatalog.currentChapter(slot) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("GAME MENU", style = MaterialTheme.typography.labelSmall, color = ArcaneMp)
                    Text(
                        text = "${slot.heroName} — ${slot.classTitle()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SunlitGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PixelBadge(text = "LV ${slot.level}", accentColor = SunlitGold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("pause_resume_button")
                ) {
                    Text("Resume Adventure", style = MaterialTheme.typography.labelLarge)
                }

                // System Actions Grid (Save, Settings, Credits, Main Menu, Exit)
                PixelPanel(padding = 10.dp, borderColor = SunlitGold.copy(alpha = 0.65f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SYSTEM MENU", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSaveNow,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pause_save_button")
                            ) {
                                Text("Save Game", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                border = BorderStroke(1.dp, ArcaneMp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pause_settings_button")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, tint = ArcaneMp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Settings", style = MaterialTheme.typography.labelSmall, color = ArcaneMp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenCredits,
                                border = BorderStroke(1.dp, MutedSlateText.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pause_credits_button")
                            ) {
                                Text("Credits", style = MaterialTheme.typography.labelSmall, color = ParchmentText)
                            }
                            OutlinedButton(
                                onClick = onReturnToTitle,
                                border = BorderStroke(1.dp, MutedSlateText.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pause_main_menu_button")
                            ) {
                                Text("Main Menu", style = MaterialTheme.typography.labelSmall, color = ParchmentText)
                            }
                        }
                        OutlinedButton(
                            onClick = onRequestExit,
                            border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pause_exit_button")
                        ) {
                            Text("Exit Game", style = MaterialTheme.typography.labelSmall, color = CrimsonDanger)
                        }
                    }
                }

                PixelPanel(padding = 8.dp) {
                    Text("CLASS & EVOLUTION (TIER ${slot.classTier}/3)", style = MaterialTheme.typography.labelSmall, color = MysticViolet)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (evoReq != null) {
                        PixelStatBar(
                            label = "Evolution EXP",
                            current = slot.totalXp.toInt().coerceAtMost(evoReq),
                            max = evoReq,
                            fillColor = MysticViolet,
                            trackColor = ObsidianBg
                        )
                        if (slot.canEvolve()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onEvolveClass,
                                colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = ParchmentText),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("camp_evolve_button")
                            ) {
                                Text("Evolve to ${slot.heroClassEnum().titleForTier(slot.classTier.toInt() + 1)}!", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        Text("Peak Celestial Class Unlocked!", style = MaterialTheme.typography.bodyMedium, color = SunlitGold)
                    }
                }

                PixelPanel(padding = 8.dp) {
                    Text(activeChapter.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                    Text(
                        text = GameCatalog.questObjective(slot.questStage.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenJournal,
                        border = BorderStroke(1.dp, ArcaneMp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("camp_journal_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = ArcaneMp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Open Quest Journal & Lore (${slot.discoveredLore.size}/${StoryCatalog.loreEntries.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcaneMp
                        )
                    }
                }

                PixelPanel(padding = 8.dp) {
                    Text(
                        text = "LV ${slot.level}  •  XP ${slot.xp}/${slot.xpToNextLevel()}  •  Slain: ${slot.monstersSlain}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ATK ${slot.totalAtk()}   DEF ${slot.totalDef()}   SPD ${slot.totalSpd()}   GOLD ${slot.gold}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentText
                    )
                }

                Text("FIELD ITEMS", style = MaterialTheme.typography.titleSmall, color = EmeraldHp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onUsePotion,
                        enabled = slot.potions > 0 && slot.hp < slot.effectiveMaxHp(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Potion (${slot.potions})", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = onUseEther,
                        enabled = slot.ethers > 0 && slot.mp < slot.effectiveMaxMp(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ether (${slot.ethers})", style = MaterialTheme.typography.labelSmall)
                    }
                }

                val equippedWeapon = GameCatalog.weaponById(slot.weaponId)
                val equippedArmor = GameCatalog.armorById(slot.armorId)
                val equippedRelic = GameCatalog.accessoryById(slot.effectiveAccessoryId(), slot.heroClassEnum())
                PixelPanel(padding = 8.dp, borderColor = ArcaneMp.copy(alpha = 0.65f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("EQUIPPED LOADOUT", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                        Text("Weapon: ${equippedWeapon.name}", style = MaterialTheme.typography.labelSmall, color = ParchmentText)
                        Text("Armor: ${equippedArmor.name}", style = MaterialTheme.typography.labelSmall, color = ParchmentText)
                        Text(
                            text = "Relic: ${equippedRelic.name}" +
                                if (equippedRelic.perkSummary.isNotBlank()) " (${equippedRelic.perkSummary})" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldHp
                        )
                    }
                }

                Text("OWNED GEAR", style = MaterialTheme.typography.titleSmall, color = ArcaneMp)
                val heroClass = slot.heroClassEnum()
                GameCatalog.allGear
                    .filter { it.id in slot.ownedGear }
                    .forEach { gear ->
                        val equipped = slot.weaponId == gear.id ||
                            slot.armorId == gear.id ||
                            slot.effectiveAccessoryId() == gear.id
                        val compatible = gear.isCompatibleWith(heroClass)
                        val slotBadge = gear.slot.label.uppercase()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardSlateElevated, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(gear.name, style = MaterialTheme.typography.labelLarge, color = ParchmentText)
                                Text(
                                    text = buildString {
                                        append("[$slotBadge]")
                                        if (gear.perkSummary.isNotBlank()) append(" ${gear.perkSummary}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (compatible) ArcaneMp else CrimsonDanger
                                )
                            }
                            OutlinedButton(
                                onClick = { onEquipGear(gear) },
                                enabled = !equipped && compatible,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = when {
                                        !compatible -> "Locked"
                                        equipped -> "Equipped"
                                        else -> "Equip"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SunlitGold)
            }
        }
    )
}
