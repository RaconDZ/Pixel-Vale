package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.BgmTheme
import com.example.audio.RpgAudioEngine
import com.example.data.LocalSaveSlotRepository
import com.example.data.MapZone
import com.example.data.SaveSlotRepository
import com.example.ui.AuthScreen
import com.example.ui.BattleScreen
import com.example.ui.ClassEvolutionCeremonyOverlay
import com.example.ui.CutsceneTheaterOverlay
import com.example.ui.LoreTabletDialog
import com.example.ui.PreMenuIntroSequence
import com.example.ui.QuestJournalDialog
import com.example.ui.TitleSaveScreen
import com.example.ui.WorldScreen
import com.example.ui.theme.PixelValeTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.ScreenMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RpgAudioEngine.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            PixelValeTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        com.example.ui.AnimeWorldArt.prewarmStartupAssets(appContext)
    }

    var introCompleted by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> RpgAudioEngine.setPaused(true)
                Lifecycle.Event.ON_RESUME -> RpgAudioEngine.setPaused(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (!introCompleted) {
        LaunchedEffect(Unit) {
            RpgAudioEngine.setTheme(BgmTheme.TITLE)
        }
        PreMenuIntroSequence(
            onFinished = { introCompleted = true }
        )
        return
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                PixelValeApp(
                    sessionKey = user.uid,
                    isGuestMode = false,
                    onRequestSignIn = {},
                    onReplayIntro = { introCompleted = false }
                )
            }
        }
        isGuestMode -> {
            key("guest_local") {
                PixelValeApp(
                    sessionKey = "guest_local",
                    isGuestMode = true,
                    onRequestSignIn = { isGuestMode = false },
                    onReplayIntro = { introCompleted = false }
                )
            }
        }
        else -> {
            LaunchedEffect(Unit) {
                RpgAudioEngine.setTheme(BgmTheme.TITLE)
            }
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onSkipSignIn = {
                    isGuestMode = true
                }
            )
        }
    }
}

@Composable
fun PixelValeApp(
    sessionKey: String,
    isGuestMode: Boolean,
    onRequestSignIn: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val gameViewModel: GameViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode) {
                    LocalSaveSlotRepository(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    SaveSlotRepository(db, sessionKey)
                }
                GameViewModel(dataSource, isGuestMode = isGuestMode)
            }
        }
    )

    val slotsState by gameViewModel.saveSlotsState.collectAsStateWithLifecycle()
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.screenMode, uiState.activeSlot?.mapId) {
        val theme = when (uiState.screenMode) {
            ScreenMode.TITLE_SLOTS -> BgmTheme.TITLE
            ScreenMode.WORLD -> {
                val zone = MapZone.fromId(uiState.activeSlot?.mapId ?: MapZone.OAKHAVEN_VILLAGE.id)
                if (!zone.isDangerZone) BgmTheme.VILLAGE else BgmTheme.EXPLORE
            }
            ScreenMode.BATTLE -> BgmTheme.BATTLE
        }
        RpgAudioEngine.setTheme(theme)
    }

    when (uiState.screenMode) {
        ScreenMode.TITLE_SLOTS -> {
            TitleSaveScreen(
                slotsState = slotsState,
                isGuestMode = isGuestMode,
                isSaving = uiState.isSaving,
                statusBanner = uiState.statusBanner,
                onCreateSlot = gameViewModel::createAndStartAdventure,
                onContinueSlot = gameViewModel::continueAdventure,
                onDeleteSlot = gameViewModel::deleteSaveSlot,
                onRequestSignIn = onRequestSignIn,
                onSignedOut = {},
                onReplayIntro = onReplayIntro
            )
        }

        ScreenMode.WORLD -> {
            val slot = uiState.activeSlot
            if (slot != null) {
                WorldScreen(
                    slot = slot,
                    walkStepCount = uiState.walkStepCount,
                    dialogue = uiState.dialogue,
                    showShopDialog = uiState.showShopDialog,
                    showCampMenu = uiState.showCampMenu,
                    isStoryBlocking = uiState.activeCutscene != null ||
                        uiState.activeLoreModal != null ||
                        uiState.showJournalDialog,
                    defeatedRoamingEnemies = uiState.defeatedRoamingEnemies,
                    encounterGraceUntilMs = uiState.encounterGraceUntilMs,
                    isSaving = uiState.isSaving,
                    statusBanner = uiState.statusBanner,
                    zoneTransition = uiState.zoneTransition,
                    onMove = gameViewModel::moveHero,
                    onStepToTile = gameViewModel::stepToTile,
                    onInteract = gameViewModel::interactInFront,
                    onEncounterRoamingEnemy = gameViewModel::triggerRoamingEnemyEncounter,
                    onAdvanceDialogue = gameViewModel::advanceDialogueBeat,
                    onSelectDialogueChoice = gameViewModel::selectDialogueChoice,
                    onDismissDialogue = gameViewModel::dismissDialogue,
                    onOpenCampMenu = gameViewModel::openCampMenu,
                    onCloseCampMenu = gameViewModel::closeCampMenu,
                    onOpenJournal = gameViewModel::openJournalDialog,
                    onCloseShop = gameViewModel::closeShopDialog,
                    onBuyGear = gameViewModel::buyGear,
                    onEquipGear = gameViewModel::equipGear,
                    onBuySupply = gameViewModel::buySupply,
                    onUsePotion = gameViewModel::useWorldPotion,
                    onUseEther = gameViewModel::useWorldEther,
                    onEvolveClass = gameViewModel::triggerClassEvolution,
                    onSaveNow = gameViewModel::saveProgressNow,
                    onReturnToTitle = gameViewModel::returnToTitle,
                    onReplayIntro = onReplayIntro
                )
            }
        }

        ScreenMode.BATTLE -> {
            val slot = uiState.activeSlot
            val battle = uiState.battleState
            if (slot != null && battle != null) {
                BattleScreen(
                    slot = slot,
                    battle = battle,
                    onAttack = gameViewModel::performBasicStrike,
                    onSkill = gameViewModel::performSkill,
                    onBurst = gameViewModel::performBurstFinisher,
                    onParryTap = gameViewModel::submitParryTap,
                    onDefend = gameViewModel::performDefend,
                    onUsePotion = gameViewModel::useBattlePotion,
                    onUseEther = gameViewModel::useBattleEther,
                    onUseElixir = gameViewModel::useBattleElixir,
                    onFlee = gameViewModel::attemptFlee,
                    onEvolveClass = gameViewModel::triggerClassEvolution,
                    onVictoryContinue = gameViewModel::finishVictoryAndReturnToWorld,
                    onDefeatRecover = gameViewModel::recoverFromDefeat
                )
            }
        }
    }

    val activeSlot = uiState.activeSlot
    if (uiState.screenMode == ScreenMode.WORLD && activeSlot != null) {
        val activeCutscene = uiState.activeCutscene
        if (activeCutscene != null) {
            CutsceneTheaterOverlay(
                slot = activeSlot,
                script = activeCutscene,
                isBossIntro = uiState.pendingBossBattle != null,
                onComplete = gameViewModel::completeActiveCutscene,
                onSkip = gameViewModel::completeActiveCutscene
            )
        }
        val activeLore = uiState.activeLoreModal
        if (activeLore != null) {
            LoreTabletDialog(
                entry = activeLore.first,
                isNewlyDiscovered = activeLore.second,
                onDismiss = gameViewModel::dismissLoreModal
            )
        }
        if (uiState.showJournalDialog) {
            QuestJournalDialog(
                slot = activeSlot,
                onDismiss = gameViewModel::closeJournalDialog
            )
        }
    }

    val evoBonus = uiState.evolutionCeremony
    if (activeSlot != null && evoBonus != null) {
        ClassEvolutionCeremonyOverlay(
            slot = activeSlot,
            bonus = evoBonus,
            onDismiss = gameViewModel::dismissEvolutionCeremony
        )
    }
}
