package com.example.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.HeroClass
import com.example.data.MapZone
import com.example.data.SaveSlot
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
                    Image(
                        painter = painterResource(id = R.drawable.img_anime_banner_1796372156976),
                        contentDescription = "Pixel Vale anime skyline banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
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
                Image(
                    painter = painterResource(id = saveSlot.heroClassEnum().portraitRes()),
                    contentDescription = "${saveSlot.heroName} portrait",
                    contentScale = ContentScale.Crop,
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
                        text = "HP ${saveSlot.hp}/${saveSlot.maxHp}  MP ${saveSlot.mp}/${saveSlot.maxMp}  ${saveSlot.gold}G",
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
                Text("Create Hero", style = MaterialTheme.typography.headlineSmall, color = SunlitGold)
                PixelBadge(text = selectedRace.uppercase(), accentColor = EmeraldHp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Character Preview Card
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = SunlitGold,
                    padding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = selectedClass.portraitRes()),
                            contentDescription = "Hero portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.dp, SunlitGold, RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = heroName.ifBlank { if (selectedGender == "Female") "Lyra" else "Alden" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentText
                                )
                                PixelBadge(
                                    text = selectedGender.uppercase(),
                                    accentColor = if (selectedGender == "Female") ArcaneMp else SunlitGold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${selectedRace} ${selectedClass.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SunlitGold
                            )
                            Text(
                                text = "${selectedHairStyle} ($selectedHairColor) • ${selectedEyeColor} Eyes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                            Text(
                                text = "Wearing: ${selectedOutfit}${if (selectedFaceFeature != "None") " • $selectedFaceFeature" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHp
                            )
                        }
                    }
                }

                // Name Input
                OutlinedTextField(
                    value = heroName,
                    onValueChange = { if (it.length <= 18) onHeroNameChange(it) },
                    singleLine = true,
                    label = { Text("Hero Name") },
                    placeholder = { Text(if (selectedGender == "Female") "Lyra" else "Alden") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_name_input")
                )

                // Gender Selection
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

                // Race Selection (With bonuses)
                Text("RACE (RACIAL TRAITS)", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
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

                // Class Selection
                Text("STARTING CLASS", style = MaterialTheme.typography.labelSmall, color = SunlitGold)
                HeroClass.entries.forEach { cls ->
                    val isSelected = selectedClass == cls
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
                            Image(
                                painter = painterResource(id = cls.portraitRes()),
                                contentDescription = "${cls.displayName} portrait",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.5.dp, if (isSelected) SunlitGold else MutedSlateText.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cls.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) SunlitGold else ParchmentText
                                )
                                Text(
                                    text = cls.roleTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cls == HeroClass.ARCANE_WEAVER) MysticViolet else ArcaneMp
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

                // Hair Style
                CustomizationChipGroup(
                    title = "HAIR STYLE",
                    options = hairStyles,
                    selected = selectedHairStyle,
                    onSelect = onHairStyleChange,
                    testTagPrefix = "hair_style"
                )

                // Hair Color
                CustomizationChipGroup(
                    title = "HAIR COLOR",
                    options = hairColors,
                    selected = selectedHairColor,
                    onSelect = onHairColorChange,
                    testTagPrefix = "hair_color"
                )

                // Eye Color
                CustomizationChipGroup(
                    title = "EYE COLOR",
                    options = eyeColors,
                    selected = selectedEyeColor,
                    onSelect = onEyeColorChange,
                    testTagPrefix = "eye_color"
                )

                // Face Feature
                CustomizationChipGroup(
                    title = "FACE FEATURE",
                    options = faceFeatures,
                    selected = selectedFaceFeature,
                    onSelect = onFaceFeatureChange,
                    testTagPrefix = "face_feature"
                )

                // Clothing Outfit
                CustomizationChipGroup(
                    title = "CLOTHING & ATTIRE",
                    options = outfits,
                    selected = selectedOutfit,
                    onSelect = onOutfitChange,
                    testTagPrefix = "outfit"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunlitGold,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_new_adventure_button")
            ) {
                Text("Begin Adventure", style = MaterialTheme.typography.labelLarge)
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
    testTagPrefix: String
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
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) SunlitGold else ParchmentText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

