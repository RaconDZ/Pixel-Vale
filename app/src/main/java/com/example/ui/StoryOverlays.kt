package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.RpgAudioEngine
import com.example.audio.SfxKind
import com.example.data.SaveSlot
import com.example.game.CutsceneBeat
import com.example.game.CutsceneScript
import com.example.game.DialogueChoice
import com.example.game.LoreEntry
import com.example.game.PortraitKind
import com.example.game.PortraitMood
import com.example.game.StoryCatalog
import com.example.ui.theme.AmberWarning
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CutsceneTheaterOverlay(
    slot: SaveSlot,
    script: CutsceneScript,
    isBossIntro: Boolean,
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    BackHandler { onSkip() }

    var beatIndex by remember(script.id) { mutableIntStateOf(0) }
    val beat = script.beats[beatIndex.coerceIn(0, script.beats.lastIndex)]
    var visibleChars by remember(script.id, beatIndex) { mutableIntStateOf(0) }
    val isTyping = visibleChars < beat.text.length

    LaunchedEffect(script.id, beatIndex) {
        visibleChars = 0
        for (len in 1..beat.text.length) {
            visibleChars = len
            delay(16L)
        }
    }

    val moodColor = when (beat.mood) {
        PortraitMood.CALM -> EmeraldHp
        PortraitMood.DETERMINED -> SunlitGold
        PortraitMood.WORRIED -> AmberWarning
        PortraitMood.MYSTERIOUS -> ArcaneMp
        PortraitMood.MENACING -> CrimsonDanger
        PortraitMood.TRIUMPHANT -> MysticViolet
    }

    fun advanceOrFinish() {
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        if (isTyping) {
            visibleChars = beat.text.length
        } else if (beatIndex < script.beats.lastIndex) {
            beatIndex++
        } else {
            onComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.68f),
                        Color.Black.copy(alpha = 0.42f),
                        Color.Black.copy(alpha = 0.78f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { advanceOrFinish() }
            .padding(14.dp)
            .testTag("cutscene_theater_overlay")
    ) {
        if (script.chapterTitle != null && beatIndex == 0) {
            PixelPanel(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
                    .fillMaxWidth(),
                borderColor = SunlitGold,
                backgroundColor = DeepSlateSurface.copy(alpha = 0.94f),
                padding = 14.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = script.chapterTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = SunlitGold
                    )
                    if (script.chapterSubtitle != null) {
                        Text(
                            text = script.chapterSubtitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ParchmentText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        PixelPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            borderColor = moodColor,
            backgroundColor = DeepSlateSurface.copy(alpha = 0.97f),
            padding = 14.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                StoryPortraitBox(
                    slot = slot,
                    portrait = beat.portrait,
                    mood = beat.mood,
                    borderColor = moodColor
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = beat.speaker,
                                style = MaterialTheme.typography.titleMedium,
                                color = SunlitGold
                            )
                            Text(
                                text = beat.roleTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                        PixelBadge(
                            text = "${beatIndex + 1}/${script.beats.size}",
                            accentColor = moodColor
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = beat.text.take(visibleChars),
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParchmentText,
                        modifier = Modifier.height(82.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                        onSkip()
                    },
                    border = BorderStroke(1.dp, MutedSlateText.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cutscene_skip_button")
                ) {
                    Text("Skip", style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                }

                val isLast = beatIndex >= script.beats.lastIndex && !isTyping
                Button(
                    onClick = { advanceOrFinish() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast && isBossIntro) CrimsonDanger else SunlitGold,
                        contentColor = if (isLast && isBossIntro) ParchmentText else ObsidianBg
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cutscene_next_button")
                ) {
                    Text(
                        text = when {
                            isTyping -> "Reveal"
                            beatIndex < script.beats.lastIndex -> "Next"
                            isBossIntro -> "Begin Battle!"
                            else -> "Continue"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun StoryPortraitBox(
    slot: SaveSlot,
    portrait: PortraitKind,
    mood: PortraitMood,
    borderColor: Color
) {
    val heroClass = slot.heroClassEnum()
    val bmp = if (portrait != PortraitKind.HERO) {
        AnimePortraitProvider.rememberPortraitBitmap(
            kind = portrait,
            heroClass = heroClass
        )
    } else null

    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        borderColor.copy(alpha = 0.25f),
                        CardSlateElevated,
                        ObsidianBg
                    )
                )
            )
            .border(2.dp, borderColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (portrait == PortraitKind.HERO) {
            HeroAppearanceBustCanvas(
                heroClass = heroClass,
                gender = slot.gender,
                race = slot.race,
                hairStyle = slot.hairStyle,
                hairColor = slot.hairColor,
                eyeColor = slot.eyeColor,
                faceFeature = slot.faceFeature,
                outfitStyle = slot.outfitStyle,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
            )
        } else if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "${portrait.name} anime portrait (${mood.badgeLabel})",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
            )
        }
    }
}

@Composable
fun WorldDialogueBox(
    slot: SaveSlot,
    beats: List<CutsceneBeat>,
    beatIndex: Int,
    choices: List<DialogueChoice>,
    onAdvanceBeat: () -> Unit,
    onSelectChoice: (DialogueChoice) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = beatIndex.coerceIn(0, (beats.size - 1).coerceAtLeast(0))
    val beat = beats.getOrNull(safeIndex) ?: return
    val isLastBeat = safeIndex >= beats.lastIndex

    var visibleChars by remember(beats, safeIndex) { mutableIntStateOf(0) }
    val isTyping = visibleChars < beat.text.length

    LaunchedEffect(beats, safeIndex) {
        visibleChars = 0
        for (len in 1..beat.text.length) {
            visibleChars = len
            delay(14L)
        }
    }

    val moodColor = when (beat.mood) {
        PortraitMood.CALM -> EmeraldHp
        PortraitMood.DETERMINED -> SunlitGold
        PortraitMood.WORRIED -> AmberWarning
        PortraitMood.MYSTERIOUS -> ArcaneMp
        PortraitMood.MENACING -> CrimsonDanger
        PortraitMood.TRIUMPHANT -> MysticViolet
    }

    fun handleTapPanel() {
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        if (isTyping) {
            visibleChars = beat.text.length
        } else if (!isLastBeat) {
            onAdvanceBeat()
        } else if (choices.isEmpty()) {
            onDismiss()
        }
    }

    PixelPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(10.dp)
            .clickable { handleTapPanel() }
            .testTag("dialogue_box"),
        borderColor = moodColor,
        backgroundColor = DeepSlateSurface.copy(alpha = 0.97f),
        padding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            StoryPortraitBox(
                slot = slot,
                portrait = beat.portrait,
                mood = beat.mood,
                borderColor = moodColor
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = beat.speaker,
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlitGold
                        )
                        if (beat.roleTitle.isNotBlank()) {
                            Text(
                                text = beat.roleTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    if (beats.size > 1) {
                        PixelBadge(
                            text = "${safeIndex + 1}/${beats.size}",
                            accentColor = moodColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = beat.text.take(visibleChars),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText,
                    modifier = Modifier.heightIn(min = 52.dp)
                )
            }
        }

        if (isLastBeat && choices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                choices.forEachIndexed { idx, choice ->
                    if (choice.isPrimary) {
                        Button(
                            onClick = { onSelectChoice(choice) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunlitGold,
                                contentColor = ObsidianBg
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dialogue_choice_$idx")
                        ) {
                            Text(choice.label, style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSelectChoice(choice) },
                            border = BorderStroke(1.dp, ArcaneMp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dialogue_choice_$idx")
                        ) {
                            Text(choice.label, style = MaterialTheme.typography.labelSmall, color = ArcaneMp)
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dialogue_leave_button")
                ) {
                    Text("Leave", style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                }
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    isTyping -> "Tap to reveal"
                    !isLastBeat -> "Tap for next ▶"
                    else -> "Tap to close"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlateText,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

private enum class JournalTab { CHRONICLE, LORE }

@Composable
fun QuestJournalDialog(
    slot: SaveSlot,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var selectedTab by remember { mutableStateOf(JournalTab.CHRONICLE) }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = SunlitGold
                    )
                    Text("Quest Journal", style = MaterialTheme.typography.titleMedium, color = SunlitGold)
                }
                PixelBadge(
                    text = "Ch.${activeChapter.number}/4",
                    accentColor = ArcaneMp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                            selectedTab = JournalTab.CHRONICLE
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == JournalTab.CHRONICLE) SunlitGold else CardSlateElevated,
                            contentColor = if (selectedTab == JournalTab.CHRONICLE) ObsidianBg else ParchmentText
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("journal_tab_chronicle")
                    ) {
                        Text("Story", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                            selectedTab = JournalTab.LORE
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == JournalTab.LORE) ArcaneMp else CardSlateElevated,
                            contentColor = if (selectedTab == JournalTab.LORE) ObsidianBg else ParchmentText
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("journal_tab_lore")
                    ) {
                        Text(
                            "Lore (${slot.discoveredLore.size}/${StoryCatalog.loreEntries.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        JournalTab.CHRONICLE -> {
                            PixelPanel(
                                borderColor = SunlitGold,
                                padding = 10.dp
                            ) {
                                Text(
                                    text = activeChapter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SunlitGold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = activeChapter.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentText
                                )
                            }

                            StoryCatalog.chapters.forEach { chapter ->
                                val isUnlocked = chapter.number <= activeChapter.number
                                PixelPanel(
                                    borderColor = when {
                                        chapter.number == activeChapter.number -> ArcaneMp
                                        isUnlocked -> EmeraldHp
                                        else -> MutedSlateText.copy(alpha = 0.45f)
                                    },
                                    padding = 10.dp
                                ) {
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isUnlocked) SunlitGold else MutedSlateText
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    chapter.objectives.forEach { milestone ->
                                        val done = milestone.isCompleted(slot)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (done) EmeraldHp else MutedSlateText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isUnlocked || done) milestone.label else "Continue the adventure to unlock...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = when {
                                                    done -> EmeraldHp
                                                    isUnlocked -> ParchmentText
                                                    else -> MutedSlateText
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        JournalTab.LORE -> {
                            PixelStatBar(
                                label = "Ancient Tablets Archived",
                                current = slot.discoveredLore.size,
                                max = StoryCatalog.loreEntries.size,
                                fillColor = ArcaneMp,
                                trackColor = ObsidianBg
                            )
                            StoryCatalog.loreEntries.forEach { entry ->
                                val discovered = entry.id in slot.discoveredLore
                                PixelPanel(
                                    borderColor = if (discovered) SunlitGold else MutedSlateText.copy(alpha = 0.4f),
                                    padding = 10.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (discovered) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (discovered) SunlitGold else MutedSlateText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (discovered) entry.title else "Sealed Rune Tablet",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (discovered) SunlitGold else MutedSlateText
                                            )
                                        }
                                        PixelBadge(
                                            text = entry.zone.displayName,
                                            accentColor = if (discovered) ArcaneMp else MutedSlateText
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (discovered) {
                                        Text(
                                            text = entry.summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArcaneMp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        HorizontalDivider(color = MutedSlateText.copy(alpha = 0.25f))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = entry.inscription,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ParchmentText
                                        )
                                    } else {
                                        Text(
                                            text = "Search ${entry.zone.displayName} for glowing stone tablets and press READ.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSlateText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close Journal", color = SunlitGold)
            }
        }
    )
}

@Composable
fun LoreTabletDialog(
    entry: LoreEntry,
    isNewlyDiscovered: Boolean,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isNewlyDiscovered) {
                    PixelBadge(text = "NEW LORE DISCOVERED!", accentColor = EmeraldHp)
                }
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = SunlitGold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = entry.summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcaneMp
                )
                PixelPanel(borderColor = ArcaneMp, padding = 10.dp) {
                    Text(
                        text = "\"${entry.inscription}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParchmentText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lore_dialog_confirm_button")
            ) {
                Text("Archive in Codex", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
