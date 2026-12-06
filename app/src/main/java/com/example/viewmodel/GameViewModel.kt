package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RpgAudioEngine
import com.example.audio.SfxKind
import com.example.data.Direction
import com.example.data.EnemyKind
import com.example.data.EvolutionBonus
import com.example.data.GameCatalog
import com.example.data.GearItem
import com.example.data.GearSlot
import com.example.data.HeroClass
import com.example.data.HeroSkill
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.WeaponStyle
import com.example.game.BattleOutcome
import com.example.game.BattleState
import com.example.game.BossEncounterNode
import com.example.game.CombatEngine
import com.example.game.CutsceneBeat
import com.example.game.CutsceneScript
import com.example.game.DialogueActionKind
import com.example.game.DialogueChoice
import com.example.game.EnemyBattleStance
import com.example.game.EnemyIntent
import com.example.game.HeroBattleStance
import com.example.game.LoreEntry
import com.example.game.NpcRole
import com.example.game.ParryOutcome
import com.example.game.PortraitKind
import com.example.game.PortraitMood
import com.example.game.RoamingEnemySpawn
import com.example.game.StoryCatalog
import com.example.game.TimingGrade
import com.example.game.WorldMaps
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ScreenMode {
    TITLE_SLOTS,
    WORLD,
    BATTLE
}

data class DialogueState(
    val beats: List<CutsceneBeat>,
    val beatIndex: Int = 0,
    val choices: List<DialogueChoice> = emptyList(),
    val npcRole: NpcRole? = null
)

private fun noticeDialogue(
    speaker: String,
    roleTitle: String,
    portrait: PortraitKind,
    mood: PortraitMood,
    message: String
): DialogueState = DialogueState(
    beats = listOf(CutsceneBeat(speaker, roleTitle, portrait, mood, message))
)

enum class TransitionPhase {
    NONE,
    FADING_OUT,
    FADING_IN,
    BANNER_HOLD
}

data class ZoneTransitionState(
    val phase: TransitionPhase = TransitionPhase.NONE,
    val zone: MapZone = MapZone.HERO_COTTAGE,
    val subtitle: String = ""
)

data class RpgUiState(
    val screenMode: ScreenMode = ScreenMode.TITLE_SLOTS,
    val activeSlot: SaveSlot? = null,
    val battleState: BattleState? = null,
    val dialogue: DialogueState? = null,
    val activeCutscene: CutsceneScript? = null,
    val pendingBossBattle: BossEncounterNode? = null,
    val activeLoreModal: Pair<LoreEntry, Boolean>? = null,
    val evolutionCeremony: EvolutionBonus? = null,
    val zoneTransition: ZoneTransitionState = ZoneTransitionState(),
    val showShopDialog: Boolean = false,
    val showCampMenu: Boolean = false,
    val showJournalDialog: Boolean = false,
    val defeatedRoamingEnemies: Set<String> = emptySet(),
    val activeRoamingEnemyId: String? = null,
    val encounterGraceUntilMs: Long = 0L,
    val isSaving: Boolean = false,
    val statusBanner: String? = null,
    val walkStepCount: Int = 0,
    val stepsSinceLastBattle: Int = 0
)

class GameViewModel(
    private val repository: com.example.data.SaveDataSource,
    private val isGuestMode: Boolean
) : ViewModel() {

    val saveSlotsState: StateFlow<UiState<List<SaveSlot>>> =
        repository.observeSaveSlots()
            .map<List<SaveSlot>, UiState<List<SaveSlot>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing save slots", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load saves"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _uiState = MutableStateFlow(RpgUiState())
    val uiState: StateFlow<RpgUiState> = _uiState.asStateFlow()

    private var enemyTurnJob: Job? = null
    private var bannerJob: Job? = null
    private var transitionJob: Job? = null
    private var telegraphStartMs: Long = 0L
    private var pendingParryOutcome: ParryOutcome = ParryOutcome.NONE

    fun createAndStartAdventure(
        slotId: String,
        heroName: String,
        heroClass: HeroClass = HeroClass.SPELLBLADE,
        gender: String = "Male",
        race: String = "Human",
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.createSaveSlot(
                slotId = slotId,
                heroName = heroName,
                heroClass = heroClass,
                gender = gender,
                race = race,
                hairStyle = hairStyle,
                hairColor = hairColor,
                eyeColor = eyeColor,
                faceFeature = faceFeature,
                outfitStyle = outfitStyle
            )
            result.onSuccess { created ->
                transitionJob?.cancel()
                val prologue = StoryCatalog.buildCutscene(StoryCatalog.CUTSCENE_PROLOGUE, created)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        screenMode = ScreenMode.WORLD,
                        activeSlot = created,
                        dialogue = null,
                        activeCutscene = prologue,
                        pendingBossBattle = null,
                        activeLoreModal = null,
                        zoneTransition = ZoneTransitionState(),
                        showJournalDialog = false,
                        defeatedRoamingEnemies = emptySet(),
                        activeRoamingEnemyId = null,
                        encounterGraceUntilMs = 0L,
                        stepsSinceLastBattle = 0
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isSaving = false) }
                showBanner(err.localizedMessage ?: "Could not create save slot")
            }
        }
    }

    fun triggerClassEvolution() {
        val slot = _uiState.value.activeSlot ?: return
        val evolvedPair = CombatEngine.evolveHeroClass(slot) ?: run {
            showBanner("Need more EXP to evolve class!")
            return
        }
        val (evolvedSlot, bonus) = evolvedPair
        RpgAudioEngine.playSfx(SfxKind.EVOLVE)
        val updatedBattle = _uiState.value.battleState?.let { b ->
            b.copy(rewards = b.rewards?.copy(evolutionReady = false))
        }
        _uiState.update {
            it.copy(
                activeSlot = evolvedSlot,
                battleState = updatedBattle,
                showCampMenu = false,
                evolutionCeremony = bonus
            )
        }
        persistSlot(evolvedSlot, announce = false)
    }

    fun dismissEvolutionCeremony() {
        _uiState.update { it.copy(evolutionCeremony = null) }
    }

    fun continueAdventure(slot: SaveSlot) {
        enemyTurnJob?.cancel()
        val introCutscene = if (StoryCatalog.CUTSCENE_PROLOGUE !in slot.seenCutscenes && slot.questStage == 0L) {
            StoryCatalog.buildCutscene(StoryCatalog.CUTSCENE_PROLOGUE, slot)
        } else null
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.WORLD,
                activeSlot = slot,
                battleState = null,
                dialogue = null,
                activeCutscene = introCutscene,
                pendingBossBattle = null,
                activeLoreModal = null,
                showShopDialog = false,
                showCampMenu = false,
                showJournalDialog = false,
                defeatedRoamingEnemies = emptySet(),
                activeRoamingEnemyId = null,
                encounterGraceUntilMs = 0L,
                stepsSinceLastBattle = 0
            )
        }
    }

    fun deleteSaveSlot(slotId: String) {
        viewModelScope.launch {
            val result = repository.deleteSaveSlot(slotId)
            result.onSuccess { showBanner("Save slot cleared.") }
                .onFailure { err -> showBanner(err.localizedMessage ?: "Delete failed") }
        }
    }

    fun triggerRoamingEnemyEncounter(spawn: RoamingEnemySpawn, isAmbush: Boolean = false) {
        val state = _uiState.value
        if (state.screenMode != ScreenMode.WORLD || hasBlockingOverlay(state)) return
        if (spawn.id in state.defeatedRoamingEnemies) return
        if (System.currentTimeMillis() < state.encounterGraceUntilMs) return
        val slot = state.activeSlot ?: return
        val zone = MapZone.fromId(slot.mapId)
        if (!zone.isDangerZone) return

        val battle = CombatEngine.startBattle(
            enemyKind = spawn.enemyKind,
            heroSpd = slot.totalSpd(),
            enemyAmbush = isAmbush
        )
        RpgAudioEngine.playSfx(SfxKind.SWING)
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.BATTLE,
                battleState = battle,
                dialogue = null,
                showShopDialog = false,
                showCampMenu = false,
                activeRoamingEnemyId = spawn.id,
                stepsSinceLastBattle = 0
            )
        }
        if (!battle.isHeroTurn) scheduleEnemyTurn()
    }

    fun returnToTitle() {
        enemyTurnJob?.cancel()
        transitionJob?.cancel()
        val current = _uiState.value.activeSlot
        if (current != null) {
            persistSlot(current, announce = false)
        }
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.TITLE_SLOTS,
                battleState = null,
                dialogue = null,
                zoneTransition = ZoneTransitionState(),
                showShopDialog = false,
                showCampMenu = false
            )
        }
    }

    fun saveProgressNow() {
        val slot = _uiState.value.activeSlot ?: return
        persistSlot(slot, announce = true)
    }

    private fun persistSlot(slot: SaveSlot, announce: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.saveProgress(slot)
            _uiState.update { it.copy(isSaving = false) }
            result.onSuccess {
                if (announce) showBanner(if (isGuestMode) "Saved on Device!" else "Saved to Cloud!")
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Save failed")
            }
        }
    }

    fun dismissDialogue() {
        _uiState.update { it.copy(dialogue = null) }
    }

    fun advanceDialogueBeat() {
        val current = _uiState.value.dialogue ?: return
        if (current.beatIndex < current.beats.lastIndex) {
            _uiState.update {
                it.copy(dialogue = current.copy(beatIndex = current.beatIndex + 1))
            }
        } else if (current.choices.isEmpty()) {
            dismissDialogue()
        }
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        val state = _uiState.value
        val slot = state.activeSlot ?: return
        val role = state.dialogue?.npcRole
        when (choice.action) {
            DialogueActionKind.OPEN_FORGE -> {
                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                _uiState.update { it.copy(dialogue = null, showShopDialog = true) }
            }
            DialogueActionKind.INN_REST -> {
                RpgAudioEngine.playSfx(SfxKind.HEAL)
                val rested = slot.copy(
                    hp = slot.effectiveMaxHp().toLong(),
                    mp = slot.effectiveMaxMp().toLong()
                )
                _uiState.update {
                    it.copy(
                        activeSlot = rested,
                        defeatedRoamingEnemies = emptySet(),
                        dialogue = noticeDialogue(
                            speaker = "Innkeeper Mira",
                            roleTitle = "Starlight Inn",
                            portrait = PortraitKind.INNKEEPER_MIRA,
                            mood = PortraitMood.TRIUMPHANT,
                            message = "All rested up, ${slot.heroName}! HP and MP are completely restored and your journal is saved."
                        )
                    )
                }
                persistSlot(rested, announce = true)
            }
            DialogueActionKind.OPEN_JOURNAL -> {
                openJournalDialog()
            }
            DialogueActionKind.TALK_RUMORS -> {
                if (role != null) {
                    RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                    val followup = StoryCatalog.buildNpcRumorFollowup(role, slot)
                    _uiState.update {
                        it.copy(
                            dialogue = DialogueState(
                                beats = followup.beats,
                                beatIndex = 0,
                                choices = followup.choices,
                                npcRole = role
                            )
                        )
                    }
                } else {
                    dismissDialogue()
                }
            }
        }
    }

    fun openCampMenu() {
        _uiState.update {
            it.copy(
                showCampMenu = true,
                showShopDialog = false,
                showJournalDialog = false,
                dialogue = null
            )
        }
    }

    fun closeCampMenu() {
        _uiState.update { it.copy(showCampMenu = false) }
    }

    fun closeShopDialog() {
        _uiState.update { it.copy(showShopDialog = false) }
    }

    fun openJournalDialog() {
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        _uiState.update {
            it.copy(
                showJournalDialog = true,
                showCampMenu = false,
                showShopDialog = false,
                dialogue = null
            )
        }
    }

    fun closeJournalDialog() {
        _uiState.update { it.copy(showJournalDialog = false) }
    }

    fun dismissLoreModal() {
        _uiState.update { it.copy(activeLoreModal = null) }
    }

    fun completeActiveCutscene() {
        val state = _uiState.value
        val slot = state.activeSlot ?: return
        val script = state.activeCutscene ?: return
        val pendingBoss = state.pendingBossBattle
        val updatedSlot = if (script.id !in slot.seenCutscenes) {
            slot.copy(seenCutscenes = slot.seenCutscenes + script.id)
        } else {
            slot
        }
        if (pendingBoss != null) {
            RpgAudioEngine.playSfx(SfxKind.SWING)
            val battle = CombatEngine.startBattle(pendingBoss.enemyKind, updatedSlot.totalSpd(), bossNodeId = pendingBoss.id)
            _uiState.update {
                it.copy(
                    activeSlot = updatedSlot,
                    activeCutscene = null,
                    pendingBossBattle = null,
                    screenMode = ScreenMode.BATTLE,
                    battleState = battle,
                    stepsSinceLastBattle = 0
                )
            }
            if (!battle.isHeroTurn) scheduleEnemyTurn()
        } else {
            _uiState.update {
                it.copy(
                    activeSlot = updatedSlot,
                    activeCutscene = null,
                    pendingBossBattle = null
                )
            }
        }
        persistSlot(updatedSlot, announce = false)
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(msg: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = msg) }
        bannerJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    private fun zoneSubtitle(zone: MapZone): String = when (zone) {
        MapZone.HERO_COTTAGE -> "Childhood Sanctuary"
        MapZone.OAKHAVEN_VILLAGE -> "Safe Haven • Village Square"
        MapZone.BLACKSMITH_INTERIOR -> "Ember Forge & Armory"
        MapZone.INN_INTERIOR -> "Starlight Hearth & Rest"
        MapZone.WHISPERING_WOODS -> "Wilderness • Danger Zone"
        MapZone.OBSIDIAN_CRYPT -> "Abyssal Sanctum • Danger Zone"
    }

    private fun hasBlockingOverlay(state: RpgUiState): Boolean =
        state.dialogue != null ||
            state.activeCutscene != null ||
            state.activeLoreModal != null ||
            state.showShopDialog ||
            state.showCampMenu ||
            state.showJournalDialog ||
            state.zoneTransition.phase == TransitionPhase.FADING_OUT ||
            state.zoneTransition.phase == TransitionPhase.FADING_IN

    fun moveHero(direction: Direction) {
        val state = _uiState.value
        if (state.screenMode != ScreenMode.WORLD || hasBlockingOverlay(state)) {
            return
        }
        val slot = state.activeSlot ?: return
        val zone = MapZone.fromId(slot.mapId)
        val map = WorldMaps.byZone(zone)

        val dx = when (direction) {
            Direction.LEFT -> -1
            Direction.RIGHT -> 1
            else -> 0
        }
        val dy = when (direction) {
            Direction.UP -> -1
            Direction.DOWN -> 1
            else -> 0
        }

        val targetX = slot.posX.toInt() + dx
        val targetY = slot.posY.toInt() + dy
        stepToTileInternal(slot, zone, map, targetX, targetY, direction, state.stepsSinceLastBattle)
    }

    fun stepToTile(targetX: Int, targetY: Int, facing: Direction) {
        val state = _uiState.value
        if (state.screenMode != ScreenMode.WORLD || hasBlockingOverlay(state)) {
            return
        }
        val slot = state.activeSlot ?: return
        val zone = MapZone.fromId(slot.mapId)
        val map = WorldMaps.byZone(zone)
        stepToTileInternal(slot, zone, map, targetX, targetY, facing, state.stepsSinceLastBattle)
    }

    private fun stepToTileInternal(
        slot: SaveSlot,
        zone: MapZone,
        map: com.example.game.MapDefinition,
        targetX: Int,
        targetY: Int,
        direction: Direction,
        currentStepsSinceBattle: Int
    ) {
        val turnedSlot = slot.copy(facing = direction.name)

        // Check portal first
        val portal = map.portals.firstOrNull { it.x == targetX && it.y == targetY }
        if (portal != null) {
            val reqBoss = portal.requiresBossDefeated
            if (reqBoss != null && reqBoss !in slot.defeatedBosses) {
                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                _uiState.update {
                    it.copy(
                        activeSlot = turnedSlot,
                        dialogue = noticeDialogue(
                            speaker = "Sealed Gate",
                            roleTitle = "Thorny Barrier",
                            portrait = PortraitKind.HERO,
                            mood = PortraitMood.WORRIED,
                            message = "Thick thorny roots seal the Obsidian Crypt. Defeat the Elder Thorn Treant nearby to open the passage!"
                        )
                    )
                }
                return
            }
            val isBuildingDoor = portal.targetZone.isInterior || zone.isInterior
            RpgAudioEngine.playSfx(if (isBuildingDoor) SfxKind.STEP else SfxKind.MAGIC)
            val targetZone = portal.targetZone
            val targetSubtitle = zoneSubtitle(targetZone)
            val warpedSlot = turnedSlot.copy(
                mapId = targetZone.id,
                posX = portal.targetX.toLong(),
                posY = portal.targetY.toLong()
            )
            val enterCutsceneId = when (targetZone) {
                MapZone.WHISPERING_WOODS -> StoryCatalog.CUTSCENE_ENTER_WOODS
                MapZone.OBSIDIAN_CRYPT -> StoryCatalog.CUTSCENE_ENTER_CRYPT
                else -> null
            }
            val enterCutscene = if (enterCutsceneId != null && enterCutsceneId !in warpedSlot.seenCutscenes) {
                StoryCatalog.buildCutscene(enterCutsceneId, warpedSlot)
            } else null

            transitionJob?.cancel()
            _uiState.update {
                it.copy(
                    activeSlot = turnedSlot,
                    zoneTransition = ZoneTransitionState(
                        phase = TransitionPhase.FADING_OUT,
                        zone = targetZone,
                        subtitle = targetSubtitle
                    )
                )
            }
            transitionJob = viewModelScope.launch {
                delay(220L)
                _uiState.update {
                    it.copy(
                        activeSlot = warpedSlot,
                        walkStepCount = it.walkStepCount + 1,
                        stepsSinceLastBattle = 0,
                        defeatedRoamingEnemies = emptySet(),
                        activeCutscene = enterCutscene,
                        zoneTransition = ZoneTransitionState(
                            phase = TransitionPhase.FADING_IN,
                            zone = targetZone,
                            subtitle = targetSubtitle
                        )
                    )
                }
                persistSlot(warpedSlot, announce = false)
                delay(260L)
                _uiState.update {
                    it.copy(
                        zoneTransition = ZoneTransitionState(
                            phase = TransitionPhase.BANNER_HOLD,
                            zone = targetZone,
                            subtitle = targetSubtitle
                        )
                    )
                }
                delay(1550L)
                _uiState.update {
                    if (it.zoneTransition.zone == targetZone && it.zoneTransition.phase == TransitionPhase.BANNER_HOLD) {
                        it.copy(zoneTransition = ZoneTransitionState())
                    } else {
                        it
                    }
                }
            }
            return
        }

        if (targetX == slot.posX.toInt() && targetY == slot.posY.toInt()) {
            if (slot.facing != direction.name) {
                _uiState.update { it.copy(activeSlot = turnedSlot) }
            }
            return
        }

        // Check blocking actors (NPCs, chests, bosses, fountains, campfires, signposts, lore tablets)
        val blockedByNpc = map.npcs.any { it.x == targetX && it.y == targetY }
        val blockedByChest = map.chests.any { it.x == targetX && it.y == targetY }
        val blockedByBoss = map.bosses.any { it.x == targetX && it.y == targetY && it.id !in slot.defeatedBosses }
        val blockedByFountain = map.fountains.any { it.first == targetX && it.second == targetY }
        val blockedByCampfire = map.campfires.any { it.first == targetX && it.second == targetY }
        val blockedBySign = map.signposts.any { it.x == targetX && it.y == targetY }
        val blockedByTablet = map.loreTablets.any { it.x == targetX && it.y == targetY }
        val tile = map.tileAt(targetX, targetY)

        if (!tile.walkable || blockedByNpc || blockedByChest || blockedByBoss || blockedByFountain || blockedByCampfire || blockedBySign || blockedByTablet) {
            _uiState.update { it.copy(activeSlot = turnedSlot) }
            return
        }

        RpgAudioEngine.playSfx(SfxKind.STEP)
        val movedSlot = turnedSlot.copy(posX = targetX.toLong(), posY = targetY.toLong())
        val nextSteps = currentStepsSinceBattle + 1

        // Danger terrain encounters ONLY trigger outside safe zones (Oakhaven is 100% safe!)
        if (zone.isDangerZone && tile.triggersEncounter && nextSteps >= 5 && Random.nextFloat() < 0.14f) {
            val enemyKind = pickZoneEnemy(zone)
            val battle = CombatEngine.startBattle(enemyKind, movedSlot.totalSpd())
            RpgAudioEngine.playSfx(SfxKind.MAGIC)
            _uiState.update {
                it.copy(
                    activeSlot = movedSlot,
                    walkStepCount = it.walkStepCount + 1,
                    stepsSinceLastBattle = 0,
                    activeRoamingEnemyId = null,
                    screenMode = ScreenMode.BATTLE,
                    battleState = battle
                )
            }
            if (!battle.isHeroTurn) scheduleEnemyTurn()
        } else {
            _uiState.update {
                it.copy(
                    activeSlot = movedSlot,
                    walkStepCount = it.walkStepCount + 1,
                    stepsSinceLastBattle = nextSteps
                )
            }
        }
    }

    private fun pickZoneEnemy(zone: MapZone): EnemyKind = when (zone) {
        MapZone.WHISPERING_WOODS -> if (Random.nextFloat() < 0.58f) EnemyKind.MOSS_SLIME else EnemyKind.GOBLIN_RAIDER
        MapZone.OBSIDIAN_CRYPT -> when (Random.nextInt(100)) {
            in 0..39 -> EnemyKind.CRYPT_SKELETON
            in 40..74 -> EnemyKind.SHADOW_WISP
            else -> EnemyKind.OBSIDIAN_GOLEM
        }
        else -> EnemyKind.MOSS_SLIME
    }

    fun interactInFront() {
        val state = _uiState.value
        if (state.screenMode != ScreenMode.WORLD) return
        if (state.dialogue != null) {
            advanceDialogueBeat()
            return
        }
        val slot = state.activeSlot ?: return
        val map = WorldMaps.byZone(MapZone.fromId(slot.mapId))
        val facing = Direction.fromRaw(slot.facing)
        val fx = slot.posX.toInt() + when (facing) {
            Direction.LEFT -> -1
            Direction.RIGHT -> 1
            else -> 0
        }
        val fy = slot.posY.toInt() + when (facing) {
            Direction.UP -> -1
            Direction.DOWN -> 1
            else -> 0
        }

        // Check Boss in front (plays dramatic story intro cutscene on first challenge)
        val boss = map.bosses.firstOrNull { it.x == fx && it.y == fy && it.id !in slot.defeatedBosses }
        if (boss != null) {
            val introId = when (boss.id) {
                "boss_thorn_treant" -> StoryCatalog.CUTSCENE_PRE_TREANT
                "boss_dread_malakor" -> StoryCatalog.CUTSCENE_PRE_MALAKOR
                else -> null
            }
            val introScript = if (introId != null && introId !in slot.seenCutscenes) {
                StoryCatalog.buildCutscene(introId, slot)
            } else null
            if (introScript != null) {
                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                _uiState.update {
                    it.copy(
                        activeCutscene = introScript,
                        pendingBossBattle = boss,
                        dialogue = null
                    )
                }
            } else {
                RpgAudioEngine.playSfx(SfxKind.SWING)
                val battle = CombatEngine.startBattle(boss.enemyKind, slot.totalSpd(), bossNodeId = boss.id)
                _uiState.update {
                    it.copy(
                        screenMode = ScreenMode.BATTLE,
                        battleState = battle,
                        activeRoamingEnemyId = null,
                        stepsSinceLastBattle = 0
                    )
                }
                if (!battle.isHeroTurn) scheduleEnemyTurn()
            }
            return
        }

        // Check NPC in front
        val npc = map.npcs.firstOrNull { it.x == fx && it.y == fy }
        if (npc != null) {
            handleNpcInteraction(slot, npc.role)
            return
        }

        // Check Chest in front
        val chest = map.chests.firstOrNull { it.x == fx && it.y == fy }
        if (chest != null) {
            if (chest.id in slot.openedChests) {
                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                _uiState.update {
                    it.copy(
                        dialogue = noticeDialogue(
                            speaker = slot.heroName,
                            roleTitle = "Empty Chest",
                            portrait = PortraitKind.HERO,
                            mood = PortraitMood.CALM,
                            message = "This chest has already been looted."
                        )
                    )
                }
            } else {
                RpgAudioEngine.playSfx(SfxKind.CHEST)
                val lootParts = mutableListOf<String>()
                if (chest.gold > 0) lootParts += "${chest.gold} Gold"
                if (chest.potions > 0) lootParts += "${chest.potions} Potion(s)"
                if (chest.ethers > 0) lootParts += "${chest.ethers} Ether(s)"
                if (chest.elixirs > 0) lootParts += "${chest.elixirs} Elixir(s)"
                var newOwned = slot.ownedGear
                if (chest.gearId != null) {
                    val rawGear = GameCatalog.gearById(chest.gearId)
                    val resolvedGear = if (rawGear.isCompatibleWith(slot.heroClassEnum())) {
                        rawGear
                    } else {
                        val tier = if (chest.id.contains("crypt")) 2 else 1
                        GameCatalog.classTierRewardGear(slot.heroClassEnum(), tier)
                    }
                    if (resolvedGear.id !in newOwned) {
                        newOwned = newOwned + resolvedGear.id
                    }
                    lootParts += resolvedGear.name
                }
                val updated = slot.copy(
                    gold = slot.gold + chest.gold,
                    potions = slot.potions + chest.potions,
                    ethers = slot.ethers + chest.ethers,
                    elixirs = slot.elixirs + chest.elixirs,
                    ownedGear = newOwned,
                    openedChests = slot.openedChests + chest.id
                )
                _uiState.update {
                    it.copy(
                        activeSlot = updated,
                        dialogue = noticeDialogue(
                            speaker = slot.heroName,
                            roleTitle = "Treasure Found!",
                            portrait = PortraitKind.HERO,
                            mood = PortraitMood.TRIUMPHANT,
                            message = "Opened the chest and found: ${lootParts.joinToString(", ")}!"
                        )
                    )
                }
                persistSlot(updated, announce = false)
            }
            return
        }

        // Check Fountain or Campfire
        if (map.fountains.any { it.first == fx && it.second == fy } ||
            map.campfires.any { it.first == fx && it.second == fy }
        ) {
            RpgAudioEngine.playSfx(SfxKind.HEAL)
            val healed = slot.copy(
                hp = slot.effectiveMaxHp().toLong(),
                mp = slot.effectiveMaxMp().toLong()
            )
            _uiState.update {
                it.copy(
                    activeSlot = healed,
                    dialogue = noticeDialogue(
                        speaker = slot.heroName,
                        roleTitle = "Restored",
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.TRIUMPHANT,
                        message = "Warm light rejuvenates me! HP and MP are completely restored."
                    )
                )
            }
            persistSlot(healed, announce = false)
            return
        }

        // Check Lore Tablet
        val tablet = map.loreTablets.firstOrNull { it.x == fx && it.y == fy }
        if (tablet != null) {
            val entry = StoryCatalog.loreEntries.firstOrNull { it.id == tablet.id }
            if (entry != null) {
                val isNew = entry.id !in slot.discoveredLore
                RpgAudioEngine.playSfx(if (isNew) SfxKind.CHEST else SfxKind.UI_CLICK)
                val updated = if (isNew) slot.copy(discoveredLore = slot.discoveredLore + entry.id) else slot
                _uiState.update {
                    it.copy(
                        activeSlot = updated,
                        activeLoreModal = entry to isNew
                    )
                }
                if (isNew) persistSlot(updated, announce = false)
                return
            }
        }

        // Check Signpost
        val sign = map.signposts.firstOrNull { it.x == fx && it.y == fy }
        if (sign != null) {
            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
            _uiState.update {
                it.copy(
                    dialogue = noticeDialogue(
                        speaker = "Wooden Sign",
                        roleTitle = "Trail Marker",
                        portrait = PortraitKind.LORE_STONE,
                        mood = PortraitMood.CALM,
                        message = sign.message
                    )
                )
            }
            return
        }

        showBanner("Nothing to inspect here.")
    }

    private fun handleNpcInteraction(slot: SaveSlot, role: NpcRole) {
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        val effectiveSlot = if (role == NpcRole.ELDER && slot.questStage == 0L) {
            slot.copy(questStage = 1L, potions = slot.potions + 1L)
        } else {
            slot
        }
        val conversation = StoryCatalog.buildNpcConversation(role, effectiveSlot)
        _uiState.update {
            it.copy(
                activeSlot = effectiveSlot,
                dialogue = DialogueState(
                    beats = conversation.beats,
                    beatIndex = 0,
                    choices = conversation.choices,
                    npcRole = role
                )
            )
        }
        if (effectiveSlot !== slot) {
            persistSlot(effectiveSlot, announce = false)
        }
    }

    fun buyGear(gear: GearItem) {
        val slot = _uiState.value.activeSlot ?: return
        val cls = slot.heroClassEnum()
        if (!gear.isCompatibleWith(cls)) {
            showBanner("${cls.displayName} cannot equip ${gear.name}!")
            return
        }
        if (gear.id in slot.ownedGear) {
            equipGear(gear)
            return
        }
        if (slot.gold < gear.price) {
            showBanner("Not enough Gold!")
            return
        }
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        val rawUpdated = slot.copy(
            gold = slot.gold - gear.price,
            ownedGear = slot.ownedGear + gear.id,
            weaponId = if (gear.slot == GearSlot.WEAPON) gear.id else slot.weaponId,
            armorId = if (gear.slot == GearSlot.ARMOR) gear.id else slot.armorId,
            accessoryId = if (gear.slot == GearSlot.ACCESSORY) gear.id else slot.effectiveAccessoryId()
        )
        val updated = rawUpdated.copy(
            hp = minOf(rawUpdated.hp, rawUpdated.effectiveMaxHp().toLong()),
            mp = minOf(rawUpdated.mp, rawUpdated.effectiveMaxMp().toLong())
        )
        _uiState.update { it.copy(activeSlot = updated) }
        persistSlot(updated, announce = false)
        showBanner("Purchased & equipped ${gear.name}!")
    }

    fun equipGear(gear: GearItem) {
        val slot = _uiState.value.activeSlot ?: return
        val cls = slot.heroClassEnum()
        if (!gear.isCompatibleWith(cls)) {
            showBanner("${cls.displayName} cannot equip ${gear.name}!")
            return
        }
        if (gear.id !in slot.ownedGear) return
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        val rawUpdated = slot.copy(
            weaponId = if (gear.slot == GearSlot.WEAPON) gear.id else slot.weaponId,
            armorId = if (gear.slot == GearSlot.ARMOR) gear.id else slot.armorId,
            accessoryId = if (gear.slot == GearSlot.ACCESSORY) gear.id else slot.effectiveAccessoryId()
        )
        val updated = rawUpdated.copy(
            hp = minOf(rawUpdated.hp, rawUpdated.effectiveMaxHp().toLong()),
            mp = minOf(rawUpdated.mp, rawUpdated.effectiveMaxMp().toLong())
        )
        _uiState.update { it.copy(activeSlot = updated) }
        persistSlot(updated, announce = false)
        showBanner("Equipped ${gear.name}")
    }

    fun buySupply(kind: String, price: Int) {
        val slot = _uiState.value.activeSlot ?: return
        if (slot.gold < price) {
            showBanner("Not enough Gold!")
            return
        }
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        val updated = when (kind) {
            "potion" -> slot.copy(gold = slot.gold - price, potions = (slot.potions + 1L).coerceAtMost(99L))
            "ether" -> slot.copy(gold = slot.gold - price, ethers = (slot.ethers + 1L).coerceAtMost(99L))
            "elixir" -> slot.copy(gold = slot.gold - price, elixirs = (slot.elixirs + 1L).coerceAtMost(99L))
            else -> slot
        }
        _uiState.update { it.copy(activeSlot = updated) }
        persistSlot(updated, announce = false)
        showBanner("Bought $kind!")
    }

    fun useWorldPotion() {
        val slot = _uiState.value.activeSlot ?: return
        val capHp = slot.effectiveMaxHp().toLong()
        if (slot.potions <= 0L || slot.hp >= capHp) return
        RpgAudioEngine.playSfx(SfxKind.HEAL)
        val updated = slot.copy(
            hp = minOf(capHp, slot.hp + 38L),
            potions = slot.potions - 1L
        )
        _uiState.update { it.copy(activeSlot = updated) }
        showBanner("Used Potion (+38 HP)")
    }

    fun useWorldEther() {
        val slot = _uiState.value.activeSlot ?: return
        val capMp = slot.effectiveMaxMp().toLong()
        if (slot.ethers <= 0L || slot.mp >= capMp) return
        RpgAudioEngine.playSfx(SfxKind.HEAL)
        val updated = slot.copy(
            mp = minOf(capMp, slot.mp + 20L),
            ethers = slot.ethers - 1L
        )
        _uiState.update { it.copy(activeSlot = updated) }
        showBanner("Used Ether (+20 MP)")
    }

    // Combat Controls
    fun performBasicStrike(timingGrade: TimingGrade = TimingGrade.NONE) {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING) return
        val weaponStyle = GameCatalog.weaponById(slot.weaponId).weaponStyle
        RpgAudioEngine.playSfx(
            if (weaponStyle == WeaponStyle.MAGIC || slot.heroClassEnum() == HeroClass.ARCANE_WEAVER) {
                SfxKind.MAGIC
            } else {
                SfxKind.SWING
            }
        )
        val (nextSlot, nextBattle) = CombatEngine.heroBasicStrike(slot, battle, timingGrade = timingGrade)
        if (nextBattle.outcome == BattleOutcome.VICTORY) {
            RpgAudioEngine.playSfx(SfxKind.VICTORY)
        } else if (timingGrade == TimingGrade.PERFECT || nextBattle.isEnemyBroken) {
            RpgAudioEngine.playSfx(SfxKind.HIT)
        }
        applyBattleStep(nextSlot, nextBattle)
    }

    fun performSkill(skill: HeroSkill, timingGrade: TimingGrade = TimingGrade.NONE) {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING) return
        if (slot.level < skill.minLevel) {
            showBanner("Unlocks at Lv.${skill.minLevel}")
            return
        }
        RpgAudioEngine.playSfx(if (skill.isHeal) SfxKind.HEAL else SfxKind.MAGIC)
        val (nextSlot, nextBattle) = CombatEngine.heroUseSkill(slot, battle, skill, timingGrade = timingGrade)
        if (nextBattle.outcome == BattleOutcome.VICTORY) {
            RpgAudioEngine.playSfx(SfxKind.VICTORY)
        } else if (timingGrade == TimingGrade.PERFECT || nextBattle.isEnemyBroken) {
            RpgAudioEngine.playSfx(SfxKind.HIT)
        }
        applyBattleStep(nextSlot, nextBattle)
    }

    fun performBurstFinisher() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING || battle.heroBurstMeter < 100) return
        RpgAudioEngine.playSfx(SfxKind.EVOLVE)
        val (nextSlot, nextBattle) = CombatEngine.heroBurstFinisher(slot, battle)
        if (nextBattle.outcome == BattleOutcome.VICTORY) {
            RpgAudioEngine.playSfx(SfxKind.VICTORY)
        }
        applyBattleStep(nextSlot, nextBattle)
    }

    fun submitParryTap() {
        val currentSlot = _uiState.value.activeSlot ?: return
        val currentBattle = _uiState.value.battleState ?: return
        if (currentBattle.outcome != BattleOutcome.ONGOING || currentBattle.isHeroTurn || !currentBattle.isEnemyTelegraphing) {
            return
        }
        val elapsed = ((System.currentTimeMillis() - telegraphStartMs).toFloat() / TELEGRAPH_WINDOW_MS.toFloat())
            .coerceIn(0f, 1.2f)
        if (elapsed in 0.38f..0.98f) {
            enemyTurnJob?.cancel()
            pendingParryOutcome = ParryOutcome.NONE
            RpgAudioEngine.playSfx(SfxKind.DEFEND)
            val (afterSlot, afterBattle) = CombatEngine.executeEnemyTurn(
                slot = currentSlot,
                battle = currentBattle,
                parryOutcome = ParryOutcome.PERFECT_PARRY
            )
            if (afterBattle.outcome == BattleOutcome.VICTORY) {
                RpgAudioEngine.playSfx(SfxKind.VICTORY)
            } else {
                RpgAudioEngine.playSfx(SfxKind.SWING)
            }
            _uiState.update { it.copy(activeSlot = afterSlot, battleState = afterBattle) }
        } else if (pendingParryOutcome == ParryOutcome.NONE) {
            pendingParryOutcome = ParryOutcome.GUARD
            RpgAudioEngine.playSfx(SfxKind.DEFEND)
            _uiState.update {
                it.copy(
                    battleState = currentBattle.copy(
                        heroStance = HeroBattleStance.GUARD_PARRY,
                        battleLog = (currentBattle.battleLog + "${currentSlot.heroName} braces for impact!").takeLast(4)
                    )
                )
            }
        }
    }

    fun performDefend() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING) return
        RpgAudioEngine.playSfx(SfxKind.DEFEND)
        val (nextSlot, nextBattle) = CombatEngine.heroDefend(slot, battle)
        applyBattleStep(nextSlot, nextBattle)
    }

    fun useBattlePotion() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING || slot.potions <= 0L) return
        RpgAudioEngine.playSfx(SfxKind.HEAL)
        val (nextSlot, nextBattle) = CombatEngine.heroUsePotion(slot, battle)
        applyBattleStep(nextSlot, nextBattle)
    }

    fun useBattleEther() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING || slot.ethers <= 0L) return
        RpgAudioEngine.playSfx(SfxKind.HEAL)
        val (nextSlot, nextBattle) = CombatEngine.heroUseEther(slot, battle)
        applyBattleStep(nextSlot, nextBattle)
    }

    fun useBattleElixir() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING || slot.elixirs <= 0L) return
        RpgAudioEngine.playSfx(SfxKind.HEAL)
        val (nextSlot, nextBattle) = CombatEngine.heroUseElixir(slot, battle)
        applyBattleStep(nextSlot, nextBattle)
    }

    fun attemptFlee() {
        val slot = _uiState.value.activeSlot ?: return
        val battle = _uiState.value.battleState ?: return
        if (!battle.isHeroTurn || battle.outcome != BattleOutcome.ONGOING) return
        val nextBattle = CombatEngine.heroAttemptFlee(slot, battle)
        if (nextBattle.outcome == BattleOutcome.FLED) {
            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
            _uiState.update {
                it.copy(
                    screenMode = ScreenMode.WORLD,
                    battleState = null,
                    activeRoamingEnemyId = null,
                    encounterGraceUntilMs = System.currentTimeMillis() + 2600L
                )
            }
            showBanner("Escaped from battle!")
        } else {
            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
            applyBattleStep(slot, nextBattle)
        }
    }

    fun finishVictoryAndReturnToWorld() {
        val state = _uiState.value
        val slot = state.activeSlot ?: return
        val battle = state.battleState ?: return
        val bossId = battle.rewards?.bossDefeatedId
        val clearedRoaming = state.activeRoamingEnemyId?.let { state.defeatedRoamingEnemies + it }
            ?: state.defeatedRoamingEnemies
        val postCutsceneId = when (bossId) {
            "boss_thorn_treant" -> StoryCatalog.CUTSCENE_POST_TREANT
            "boss_dread_malakor" -> StoryCatalog.CUTSCENE_FINALE
            else -> null
        }
        val postScript = if (postCutsceneId != null && postCutsceneId !in slot.seenCutscenes) {
            StoryCatalog.buildCutscene(postCutsceneId, slot)
        } else null

        _uiState.update {
            it.copy(
                screenMode = ScreenMode.WORLD,
                battleState = null,
                activeCutscene = postScript,
                pendingBossBattle = null,
                defeatedRoamingEnemies = clearedRoaming,
                activeRoamingEnemyId = null,
                dialogue = if (postScript == null && bossId == "boss_dread_malakor") {
                    noticeDialogue(
                        speaker = slot.heroName,
                        roleTitle = "Victory!",
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.TRIUMPHANT,
                        message = "Crimson Wyrm Malakor crumbles into embers! Peace shines over Pixel Vale once again."
                    )
                } else if (postScript == null && bossId == "boss_thorn_treant") {
                    noticeDialogue(
                        speaker = slot.heroName,
                        roleTitle = "Path Unsealed!",
                        portrait = PortraitKind.HERO,
                        mood = PortraitMood.TRIUMPHANT,
                        message = "With the Thorn Treant purified, the ancient roots part—the Obsidian Crypt gate is open!"
                    )
                } else null
            )
        }
        persistSlot(slot, announce = false)
    }

    fun recoverFromDefeat() {
        val slot = _uiState.value.activeSlot ?: return
        val revived = slot.copy(
            mapId = MapZone.INN_INTERIOR.id,
            posX = 9L,
            posY = 6L,
            facing = Direction.LEFT.name,
            hp = maxOf(10L, slot.effectiveMaxHp() / 2L),
            mp = maxOf(5L, slot.effectiveMaxMp() / 2L)
        )
        _uiState.update {
            it.copy(
                activeSlot = revived,
                screenMode = ScreenMode.WORLD,
                battleState = null,
                defeatedRoamingEnemies = emptySet(),
                activeRoamingEnemyId = null,
                dialogue = noticeDialogue(
                    speaker = "Innkeeper Mira",
                    roleTitle = "Starlight Inn",
                    portrait = PortraitKind.INNKEEPER_MIRA,
                    mood = PortraitMood.WORRIED,
                    message = "You were rescued and carried to Starlight Inn! Rest by the hearth or head north to Ember Forge before venturing out again."
                )
            )
        }
        persistSlot(revived, announce = false)
    }

    private fun applyBattleStep(nextSlot: SaveSlot, nextBattle: BattleState) {
        _uiState.update { it.copy(activeSlot = nextSlot, battleState = nextBattle) }
        if (nextBattle.outcome == BattleOutcome.ONGOING && !nextBattle.isHeroTurn) {
            scheduleEnemyTurn()
        }
    }

    private fun scheduleEnemyTurn() {
        enemyTurnJob?.cancel()
        enemyTurnJob = viewModelScope.launch {
            val initialBattle = _uiState.value.battleState ?: return@launch
            if (initialBattle.outcome != BattleOutcome.ONGOING || initialBattle.isHeroTurn) return@launch

            if (initialBattle.isEnemyBroken || initialBattle.enemyIntent == EnemyIntent.MEND_ROOTS) {
                delay(550L)
                val currentSlot = _uiState.value.activeSlot ?: return@launch
                val currentBattle = _uiState.value.battleState ?: return@launch
                if (currentBattle.outcome != BattleOutcome.ONGOING || currentBattle.isHeroTurn) return@launch
                val (afterSlot, afterBattle) = CombatEngine.executeEnemyTurn(currentSlot, currentBattle)
                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                _uiState.update { it.copy(activeSlot = afterSlot, battleState = afterBattle) }
                return@launch
            }

            pendingParryOutcome = ParryOutcome.NONE
            telegraphStartMs = System.currentTimeMillis()
            _uiState.update { state ->
                val b = state.battleState ?: return@update state
                state.copy(
                    battleState = b.copy(
                        isEnemyTelegraphing = true,
                        enemyStance = EnemyBattleStance.TELEGRAPH_CHARGE
                    )
                )
            }
            delay(TELEGRAPH_WINDOW_MS)
            val currentSlot = _uiState.value.activeSlot ?: return@launch
            val currentBattle = _uiState.value.battleState ?: return@launch
            if (currentBattle.outcome != BattleOutcome.ONGOING || currentBattle.isHeroTurn) return@launch
            val parryUsed = pendingParryOutcome
            pendingParryOutcome = ParryOutcome.NONE
            val (afterSlot, afterBattle) = CombatEngine.executeEnemyTurn(
                slot = currentSlot,
                battle = currentBattle,
                parryOutcome = parryUsed
            )
            RpgAudioEngine.playSfx(if (parryUsed == ParryOutcome.GUARD) SfxKind.DEFEND else SfxKind.HIT)
            _uiState.update { it.copy(activeSlot = afterSlot, battleState = afterBattle) }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val TELEGRAPH_WINDOW_MS = 950L
    }
}
