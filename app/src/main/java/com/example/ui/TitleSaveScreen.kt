package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material3.Surface
import com.example.R
import com.example.data.Direction
import com.example.data.HeroClass
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.VfxType
import com.example.game.HeroMotionMode
import com.example.game.OriginalHeroAnimator
import com.example.ui.AnimeBattleArt.drawBattleVfx
import com.example.ui.theme.ArcaneMp
import com.example.ui.theme.CardSlateElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.UiState

@Composable
fun TitleSaveScreen(
    slotsState: UiState<List<SaveSlot>>,
    isGuestMode: Boolean,
    isSaving: Boolean,
    statusBanner: String?,
    onCreateSlot: (
        slotId: String,
        heroName: String,
        heroClass: HeroClass,
        gender: String,
        race: String,
        hairStyle: String,
        hairColor: String,
        eyeColor: String,
        faceFeature: String,
        outfitStyle: String
    ) -> Unit,
    onContinueSlot: (SaveSlot) -> Unit,
    onDeleteSlot: (slotId: String) -> Unit,
    onRequestSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    onReplayIntro: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var pendingCreateSlotId by remember { mutableStateOf<String?>(null) }
    var heroNameInput by remember { mutableStateOf("Alden") }
    var selectedClass by remember { mutableStateOf(HeroClass.SPELLBLADE) }
    var selectedGender by remember { mutableStateOf("Male") }
    var selectedRace by remember { mutableStateOf("Human") }
    var selectedHairStyle by remember { mutableStateOf("Flowing") }
    var selectedHairColor by remember { mutableStateOf("Raven Black") }
    var selectedEyeColor by remember { mutableStateOf("Emerald Green") }
    var selectedFaceFeature by remember { mutableStateOf("None") }
    var selectedOutfit by remember { mutableStateOf("Adventurer Tunic") }

    var pendingDeleteSlotId by remember { mutableStateOf<String?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSaveSlots by remember { mutableStateOf(true) }

    androidx.activity.compose.BackHandler {
        when {
            pendingCreateSlotId != null -> pendingCreateSlotId = null
            pendingDeleteSlotId != null -> pendingDeleteSlotId = null
            showSettingsDialog -> showSettingsDialog = false
            showCreditsDialog -> showCreditsDialog = false
            showExitConfirm -> showExitConfirm = false
            else -> showExitConfirm = true
        }
    }

    val slotIds = listOf("slot_1", "slot_2", "slot_3")
    val existingSlots = (slotsState as? UiState.Success)?.data.orEmpty()
    val latestSlot = existingSlots.maxWithOrNull(
        compareBy<SaveSlot> { it.updatedAt?.seconds ?: 0L }.thenBy { it.totalXp }
    )
    val firstEmptySlotId = slotIds.firstOrNull { id -> existingSlots.none { it.id == id } } ?: "slot_1"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with Title Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, SunlitGold, RoundedCornerShape(8.dp))
                ) {
                    val titleBannerBmp = AnimeWorldArt.rememberAsyncDrawableBitmap(R.drawable.img_anime_banner_1796372156976, maxDimPx = 900)
                    if (titleBannerBmp != null) {
                        Image(
                            bitmap = titleBannerBmp,
                            contentDescription = "Pixel Vale anime skyline banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(DeepSlateSurface))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        ObsidianBg.copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                    if (isGuestMode) {
                        Button(
                            onClick = onRequestSignIn,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianBg.copy(alpha = 0.82f),
                                contentColor = SunlitGold
                            ),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("switch_to_google_signin_button")
                        ) {
                            Text("Google Sign-In", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                signOut(credentialManager, scope, onSignedOut)
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(ObsidianBg.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.sign_out),
                                tint = ParchmentText
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "PIXEL VALE",
                            style = MaterialTheme.typography.displaySmall,
                            color = SunlitGold
                        )
                        Text(
                            text = stringResource(R.string.title_tagline),
                            style = MaterialTheme.typography.titleSmall,
                            color = ParchmentText
                        )
                    }
                }

                if (statusBanner != null) {
                    PixelBadge(
                        text = statusBanner,
                        accentColor = EmeraldHp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                // Classic JRPG Main Menu Command Deck
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = SunlitGold.copy(alpha = 0.85f),
                    padding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                latestSlot?.let(onContinueSlot)
                            },
                            enabled = latestSlot != null && !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldHp,
                                contentColor = ObsidianBg,
                                disabledContainerColor = CardSlateElevated,
                                disabledContentColor = MutedSlateText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("main_continue_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (latestSlot != null) {
                                    "Continue (${latestSlot.heroName} Lv.${latestSlot.level})"
                                } else {
                                    "Continue (No Save Yet)"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                    heroNameInput = "Alden"
                                    pendingCreateSlotId = firstEmptySlotId
                                },
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SunlitGold,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("main_new_game_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Game", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = {
                                    com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                    showSaveSlots = !showSaveSlots
                                },
                                border = BorderStroke(1.dp, ArcaneMp.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("main_load_slots_button")
                            ) {
                                Text(
                                    text = if (showSaveSlots) "Slots (${existingSlots.size}/3)" else "Load Game",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcaneMp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                    showSettingsDialog = true
                                },
                                border = BorderStroke(1.dp, MutedSlateText.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("main_settings_button")
                            ) {
                                Text("Settings", style = MaterialTheme.typography.labelMedium, color = ParchmentText)
                            }
                            OutlinedButton(
                                onClick = {
                                    com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                    showCreditsDialog = true
                                },
                                border = BorderStroke(1.dp, MutedSlateText.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("main_credits_button")
                            ) {
                                Text("Credits", style = MaterialTheme.typography.labelMedium, color = ParchmentText)
                            }
                            OutlinedButton(
                                onClick = {
                                    com.example.audio.RpgAudioEngine.playSfx(com.example.audio.SfxKind.UI_CLICK)
                                    showExitConfirm = true
                                },
                                border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("main_exit_button")
                            ) {
                                Text("Exit", style = MaterialTheme.typography.labelMedium, color = CrimsonDanger)
                            }
                        }
                    }
                }

                if (showSaveSlots) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGuestMode) "LOCAL SAVE SLOTS" else "CLOUD SAVE SLOTS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ParchmentText
                        )
                        PixelBadge(
                            text = if (isGuestMode) "OFFLINE GUEST" else "GOOGLE CLOUD",
                            accentColor = if (isGuestMode) SunlitGold else EmeraldHp
                        )
                    }

                    when (slotsState) {
                        is UiState.Loading -> {
                            PixelPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = SunlitGold,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Loading save slots...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            PixelPanel(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = CrimsonDanger
                            ) {
                                Text(
                                    text = slotsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrimsonDanger
                                )
                            }
                        }

                        is UiState.Success -> {
                            val slotMap = slotsState.data.associateBy { it.id }
                            slotIds.forEachIndexed { idx, slotId ->
                                val existing = slotMap[slotId]
                                SaveSlotCard(
                                    slotNumber = idx + 1,
                                    slotId = slotId,
                                    saveSlot = existing,
                                    isBusy = isSaving,
                                    onStartNew = {
                                        heroNameInput = "Alden"
                                        pendingCreateSlotId = slotId
                                    },
                                    onContinue = { if (existing != null) onContinueSlot(existing) },
                                    onDelete = { pendingDeleteSlotId = slotId }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsMenuDialog(
            onReplayIntro = onReplayIntro,
            onDismiss = { showSettingsDialog = false },
            accountActionLabel = if (isGuestMode) "Sign in with Google Cloud" else "Sign Out of Google Account",
            onAccountAction = {
                if (isGuestMode) {
                    onRequestSignIn()
                } else {
                    signOut(credentialManager, scope, onSignedOut)
                }
            }
        )
    }

    if (showCreditsDialog) {
        CreditsDialog(onDismiss = { showCreditsDialog = false })
    }

    if (showExitConfirm) {
        ConfirmExitGameDialog(onDismiss = { showExitConfirm = false })
    }

    if (pendingCreateSlotId != null) {
        val targetSlot = pendingCreateSlotId!!
        CharacterCreationDialog(
            slotId = targetSlot,
            heroName = heroNameInput,
            onHeroNameChange = { heroNameInput = it },
            selectedGender = selectedGender,
            onGenderChange = { selectedGender = it },
            selectedRace = selectedRace,
            onRaceChange = { selectedRace = it },
            selectedClass = selectedClass,
            onClassChange = { selectedClass = it },
            selectedHairStyle = selectedHairStyle,
            onHairStyleChange = { selectedHairStyle = it },
            selectedHairColor = selectedHairColor,
            onHairColorChange = { selectedHairColor = it },
            selectedEyeColor = selectedEyeColor,
            onEyeColorChange = { selectedEyeColor = it },
            selectedFaceFeature = selectedFaceFeature,
            onFaceFeatureChange = { selectedFaceFeature = it },
            selectedOutfit = selectedOutfit,
            onOutfitChange = { selectedOutfit = it },
            onConfirm = {
                pendingCreateSlotId = null
                onCreateSlot(
                    targetSlot,
                    heroNameInput.ifBlank { if (selectedGender == "Female") "Lyra" else "Alden" },
                    selectedClass,
                    selectedGender,
                    selectedRace,
                    selectedHairStyle,
                    selectedHairColor,
                    selectedEyeColor,
                    selectedFaceFeature,
                    selectedOutfit
                )
            },
            onDismiss = { pendingCreateSlotId = null }
        )
    }

    if (pendingDeleteSlotId != null) {
        val targetSlot = pendingDeleteSlotId!!
        AlertDialog(
            onDismissRequest = { pendingDeleteSlotId = null },
            containerColor = DeepSlateSurface,
            title = {
                Text("Delete Save Slot?", style = MaterialTheme.typography.headlineSmall, color = CrimsonDanger)
            },
            text = {
                Text(
                    "This will permanently erase the adventure stored in this cloud slot.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteSlotId = null
                        onDeleteSlot(targetSlot)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSlotId = null }) {
                    Text("Keep", color = ParchmentText)
                }
            }
        )
    }
}

@Composable
private fun SaveSlotCard(
    slotNumber: Int,
    slotId: String,
    saveSlot: SaveSlot?,
    isBusy: Boolean,
    onStartNew: () -> Unit,
    onContinue: () -> Unit,
    onDelete: () -> Unit
) {
    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_slot_card_$slotId"),
        backgroundColor = if (saveSlot != null) CardSlateElevated else DeepSlateSurface,
        borderColor = if (saveSlot != null) SunlitGold else MutedSlateText.copy(alpha = 0.45f)
    ) {
        if (saveSlot == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SLOT $slotNumber",
                        style = MaterialTheme.typography.titleSmall,
                        color = MutedSlateText
                    )
                    Text(
                        text = stringResource(R.string.empty_slot_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlateText
                    )
                }
                Button(
                    onClick = onStartNew,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunlitGold,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("new_game_button_$slotId")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_new_game),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else {
            val zone = MapZone.fromId(saveSlot.mapId)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroAppearanceBustCanvas(
                    heroClass = saveSlot.heroClassEnum(),
                    gender = saveSlot.gender,
                    race = saveSlot.race,
                    hairStyle = saveSlot.hairStyle,
                    hairColor = saveSlot.hairColor,
                    eyeColor = saveSlot.eyeColor,
                    faceFeature = saveSlot.faceFeature,
                    outfitStyle = saveSlot.outfitStyle,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, SunlitGold, RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = saveSlot.heroName,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PixelBadge(text = "LV ${saveSlot.level}", accentColor = SunlitGold)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${saveSlot.classTitle()} (Tier ${saveSlot.classTier}) • ${zone.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcaneMp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "HP ${saveSlot.hp}/${saveSlot.effectiveMaxHp()}  MP ${saveSlot.mp}/${saveSlot.effectiveMaxMp()}  ${saveSlot.gold}G",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHp
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onContinue,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldHp,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("continue_button_$slotId")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_button_$slotId")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete slot $slotNumber",
                            tint = CrimsonDanger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterCreationDialog(
    slotId: String,
    heroName: String,
    onHeroNameChange: (String) -> Unit,
    selectedGender: String,
    onGenderChange: (String) -> Unit,
    selectedRace: String,
    onRaceChange: (String) -> Unit,
    selectedClass: HeroClass,
    onClassChange: (HeroClass) -> Unit,
    selectedHairStyle: String,
    onHairStyleChange: (String) -> Unit,
    selectedHairColor: String,
    onHairColorChange: (String) -> Unit,
    selectedEyeColor: String,
    onEyeColorChange: (String) -> Unit,
    selectedFaceFeature: String,
    onFaceFeatureChange: (String) -> Unit,
    selectedOutfit: String,
    onOutfitChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)

    var activeTab by remember { mutableIntStateOf(0) } // 0: Identity, 1: Appearance & Traits, 2: Class & Gear

    val races = listOf(
        "Human" to "Balanced Stats (All-around)",
        "Elf" to "+8 Max MP, +4 Speed (Arcane Grace)",
        "Orc" to "+15 Max HP, +5 Attack (Berserker)",
        "Dwarf" to "+20 Max HP, +4 Defense (Iron Fortress)",
        "Demon" to "+6 Attack, +3 Speed (Abyssal Might)"
    )

    val hairStyles = listOf("Flowing", "Short Crop", "Spiky Crest", "Long Braids")
    val hairColors = listOf("Raven Black", "Silver White", "Crimson Flame", "Sunlit Gold", "Mystic Violet")
    val eyeColors = listOf("Emerald Green", "Ruby Crimson", "Sapphire Blue", "Amethyst Violet", "Amber Gold")
    val faceFeatures = listOf("None", "Warrior Scar", "Mystic Warpaint", "Battle Mark")
    val outfits = listOf("Adventurer Tunic", "Knight Armor", "Archmage Robes", "Rogue Cloak")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        titleContentColor = SunlitGold,
        textContentColor = ParchmentText,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Character Creation Studio", style = MaterialTheme.typography.titleMedium, color = SunlitGold)
                PixelBadge(text = "Step ${activeTab + 1}/3", accentColor = EmeraldHp)
            }
        },
        text = {
            val previewSheet = AnimeWorldArt.rememberHeroSpriteSheet(selectedOutfit, selectedGender)
            val previewVerticalSheet = AnimeWorldArt.rememberHeroVerticalSpriteSheet(selectedOutfit, selectedGender)
            var previewTimeSec by remember { mutableFloatStateOf(0f) }
            var previewPoseLock by remember { mutableIntStateOf(-1) }
            LaunchedEffect(Unit) {
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { frameNanos ->
                        if (lastNanos != 0L) {
                            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                            previewTimeSec += dt
                        }
                        lastNanos = frameNanos
                    }
                }
            }
            val previewPhase = if (previewPoseLock >= 0) previewPoseLock else ((previewTimeSec / 1.35f).toInt() % 5)
            val previewPoseLabel = when (previewPhase) {
                0 -> "FRONT"
                1 -> "WALK"
                2 -> "BACK"
                3 -> "WINDUP"
                else -> "FIGHT"
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 3 Interactive Tabs Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabTitles = listOf("1. Identity", "2. Appearance", "3. Class")
                    tabTitles.forEachIndexed { idx, title ->
                        val isSel = activeTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activeTab = idx }
                                .testTag("creation_tab_$idx"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSel) CardSlateElevated else ObsidianBg.copy(alpha = 0.6f),
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) SunlitGold else MutedSlateText.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) SunlitGold else ParchmentText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // Live Preview Studio (Updates instantly on every change!)
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = SunlitGold,
                    padding = 8.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 68.dp, height = 78.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, SunlitGold, RoundedCornerShape(8.dp))
                                .testTag("hero_bust_preview")
                        ) {
                            HeroAppearanceBustCanvas(
                                heroClass = selectedClass,
                                gender = selectedGender,
                                race = selectedRace,
                                hairStyle = selectedHairStyle,
                                hairColor = selectedHairColor,
                                eyeColor = selectedEyeColor,
                                faceFeature = selectedFaceFeature,
                                outfitStyle = selectedOutfit
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 68.dp, height = 78.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianBg)
                                .border(1.5.dp, ArcaneMp, RoundedCornerShape(8.dp))
                                .clickable {
                                    previewPoseLock = when (previewPoseLock) {
                                        -1 -> 0
                                        4 -> -1
                                        else -> previewPoseLock + 1
                                    }
                                }
                                .testTag("hero_sprite_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val dir = when (previewPhase) {
                                    0 -> Direction.DOWN
                                    2 -> Direction.UP
                                    else -> Direction.RIGHT
                                }
                                val mode = when (previewPhase) {
                                    1 -> HeroMotionMode.WALK
                                    2 -> HeroMotionMode.RUN
                                    else -> HeroMotionMode.IDLE
                                }
                                val isWindup = previewPhase == 3
                                val isAttack = previewPhase == 4
                                val cycleProg = (previewTimeSec % 1.35f) / 1.35f
                                val heroPos = Offset(size.width * 0.5f, size.height * 0.48f)
                                with(OriginalHeroAnimator) {
                                    drawSegmentedHero(
                                        heroBmp = previewSheet,
                                        verticalHeroBmp = previewVerticalSheet,
                                        center = heroPos,
                                        sizePx = size.minDimension * 0.76f,
                                        facing = dir,
                                        motionMode = mode,
                                        stridePhase = previewTimeSec * 8.2f,
                                        timeSec = previewTimeSec,
                                        isAttackPose = isAttack,
                                        attackProgress = if (isAttack) cycleProg else 0f,
                                        isWindup = isWindup,
                                        race = selectedRace,
                                        hairStyle = selectedHairStyle,
                                        hairColor = selectedHairColor,
                                        eyeColor = selectedEyeColor,
                                        faceFeature = selectedFaceFeature,
                                        outfitStyle = selectedOutfit
                                    )
                                }
                            }
                            Text(
                                text = previewPoseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcaneMp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = heroName.ifBlank { if (selectedGender == "Female") "Lyra" else "Alden" },
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$selectedRace $selectedGender • ${selectedClass.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunlitGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$selectedHairStyle • $selectedHairColor • $selectedEyeColor",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$selectedOutfit${if (selectedFaceFeature != "None") " • $selectedFaceFeature" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Tab Content Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            // TAB 1: IDENTITY (Name, Gender, Race)
                            Text("HERO NAME", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                            OutlinedTextField(
                                value = heroName,
                                onValueChange = { if (it.length <= 18) onHeroNameChange(it) },
                                singleLine = true,
                                label = { Text("Name") },
                                placeholder = { Text(if (selectedGender == "Female") "Lyra" else "Alden") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hero_name_input")
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            Text("GENDER", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Male", "Female").forEach { gender ->
                                    val isSel = selectedGender == gender
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onGenderChange(gender)
                                                if (heroName.isBlank() || heroName == "Alden" || heroName == "Lyra") {
                                                    onHeroNameChange(if (gender == "Female") "Lyra" else "Alden")
                                                }
                                            }
                                            .testTag("gender_chip_${gender.lowercase()}"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) CardSlateElevated else ObsidianBg.copy(alpha = 0.5f),
                                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) SunlitGold else MutedSlateText.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = gender,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSel) SunlitGold else ParchmentText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text("RACE (RACIAL BONUSES)", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                races.forEach { (raceName, perk) ->
                                    val isSel = selectedRace == raceName
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onRaceChange(raceName) }
                                            .testTag("race_chip_${raceName.lowercase()}"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) CardSlateElevated else ObsidianBg.copy(alpha = 0.5f),
                                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) SunlitGold else MutedSlateText.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = raceName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSel) SunlitGold else ParchmentText
                                            )
                                            Text(
                                                text = perk,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) EmeraldHp else MutedSlateText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // TAB 2: APPEARANCE & TRAITS (Hair Style, Hair Color, Eye Color, Face Feature, Outfit)
                            CustomizationChipGroup(
                                title = "HAIR STYLE",
                                options = hairStyles,
                                selected = selectedHairStyle,
                                onSelect = onHairStyleChange,
                                testTagPrefix = "hair_style"
                            )
                            CustomizationChipGroup(
                                title = "HAIR COLOR",
                                options = hairColors,
                                selected = selectedHairColor,
                                onSelect = onHairColorChange,
                                testTagPrefix = "hair_color",
                                swatchProvider = { HairColorOption.fromRaw(it).main }
                            )
                            CustomizationChipGroup(
                                title = "EYE COLOR",
                                options = eyeColors,
                                selected = selectedEyeColor,
                                onSelect = onEyeColorChange,
                                testTagPrefix = "eye_color",
                                swatchProvider = { EyeColorOption.fromRaw(it).iris }
                            )
                            CustomizationChipGroup(
                                title = "FACE FEATURE / WARPAINT",
                                options = faceFeatures,
                                selected = selectedFaceFeature,
                                onSelect = onFaceFeatureChange,
                                testTagPrefix = "face_feature"
                            )
                            CustomizationChipGroup(
                                title = "CLOTHING & ATTIRE",
                                options = outfits,
                                selected = selectedOutfit,
                                onSelect = onOutfitChange,
                                testTagPrefix = "outfit",
                                swatchProvider = { OutfitStyleOption.fromRaw(it).primary }
                            )
                        }

                        2 -> {
                            // TAB 3: CLASS & GEAR (Weapon, stats, and skill trees only — keeps hero's custom look!)
                            Text("STARTING CLASS (WEAPON & SKILLS)", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                            Text(
                                text = "Class sets your starting weapon, stats & skill tree without altering your custom hero look.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HeroClass.entries.forEach { cls ->
                                    val isSelected = selectedClass == cls
                                    val starterWeapon = remember(cls) { com.example.data.GameCatalog.weaponById(cls.starterWeaponId) }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onClassChange(cls) }
                                            .testTag("class_option_${cls.name.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) CardSlateElevated else ObsidianBg.copy(alpha = 0.6f),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) SunlitGold else MutedSlateText.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val clsBmp = AnimeWorldArt.rememberAsyncDrawableBitmap(cls.portraitRes(), maxDimPx = 200)
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(DeepSlateSurface)
                                                    .border(1.5.dp, if (isSelected) SunlitGold else MutedSlateText.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (clsBmp != null) {
                                                    Image(
                                                        bitmap = clsBmp,
                                                        contentDescription = "${cls.displayName} crest",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cls.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isSelected) SunlitGold else ParchmentText
                                                )
                                                Text(
                                                    text = "${cls.roleTag} • Gear: ${starterWeapon.name}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ArcaneMp
                                                )
                                                Text(
                                                    text = "HP ${cls.starterHp} • MP ${cls.starterMp} • ATK ${cls.starterAtk} • DEF ${cls.starterDef} • SPD ${cls.starterSpd}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldHp
                                                )
                                                Text(
                                                    text = cls.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedSlateText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeTab > 0) {
                    OutlinedButton(
                        onClick = { activeTab -= 1 },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Back", color = ParchmentText)
                    }
                }
                if (activeTab < 2) {
                    Button(
                        onClick = { activeTab += 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Next Step")
                    }
                } else {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldHp,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("confirm_new_adventure_button")
                    ) {
                        Text("Begin Adventure!", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel", color = MutedSlateText)
            }
        }
    )
}

@Composable
private fun CustomizationChipGroup(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String,
    swatchProvider: ((String) -> Color)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = SunlitGold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                val isSel = selected == option
                Surface(
                    modifier = Modifier
                        .clickable { onSelect(option) }
                        .testTag("${testTagPrefix}_${option.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSel) CardSlateElevated else ObsidianBg.copy(alpha = 0.5f),
                    border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) SunlitGold else MutedSlateText.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (swatchProvider != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(swatchProvider(option))
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSel) SunlitGold else ParchmentText
                        )
                    }
                }
            }
        }
    }
}

