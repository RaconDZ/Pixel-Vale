package com.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.RpgAudioEngine
import com.example.audio.SfxKind
import com.example.ui.theme.ArcaneMp
import com.example.ui.theme.CardSlateElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object GameSettingsState {
    private val _showBallJoystick = MutableStateFlow(true)
    val showBallJoystick: StateFlow<Boolean> = _showBallJoystick.asStateFlow()

    private val _graphicsHighQuality = MutableStateFlow(true)
    val graphicsHighQuality: StateFlow<Boolean> = _graphicsHighQuality.asStateFlow()

    private val _musicEnabled = MutableStateFlow(true)
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(true)
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    fun setShowBallJoystick(enabled: Boolean) {
        _showBallJoystick.value = enabled
    }

    fun setGraphicsHighQuality(high: Boolean) {
        _graphicsHighQuality.value = high
    }

    fun setMusicEnabled(enabled: Boolean) {
        _musicEnabled.value = enabled
        RpgAudioEngine.setMusicMuted(!enabled)
    }

    fun setSfxEnabled(enabled: Boolean) {
        _sfxEnabled.value = enabled
        RpgAudioEngine.setSfxMuted(!enabled)
    }
}

@Composable
fun SettingsMenuDialog(
    onReplayIntro: () -> Unit,
    onDismiss: () -> Unit,
    accountActionLabel: String? = null,
    onAccountAction: (() -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)
    val musicEnabled by GameSettingsState.musicEnabled.collectAsStateWithLifecycle()
    val sfxEnabled by GameSettingsState.sfxEnabled.collectAsStateWithLifecycle()
    val showJoystick by GameSettingsState.showBallJoystick.collectAsStateWithLifecycle()
    val highGraphics by GameSettingsState.graphicsHighQuality.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Text(
                text = stringResource(R.string.menu_settings),
                style = MaterialTheme.typography.headlineSmall,
                color = SunlitGold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Background Music Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlateElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (!musicEnabled) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = if (!musicEnabled) MutedSlateText else SunlitGold
                        )
                        Column {
                            Text("Background Music", style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                            Text(
                                text = if (musicEnabled) "Orchestral acoustic JRPG soundtrack active" else "Music muted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = { enabled ->
                            GameSettingsState.setMusicEnabled(enabled)
                            if (sfxEnabled) {
                                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = EmeraldHp
                        ),
                        modifier = Modifier.testTag("settings_music_switch")
                    )
                }

                // Sound FX Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlateElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (!sfxEnabled) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = if (!sfxEnabled) MutedSlateText else ArcaneMp
                        )
                        Column {
                            Text("Sound Effects (SFX)", style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                            Text(
                                text = if (sfxEnabled) "Footsteps, combat swings, spells & impact foley" else "Sound effects disabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    Switch(
                        checked = sfxEnabled,
                        onCheckedChange = { enabled ->
                            GameSettingsState.setSfxEnabled(enabled)
                            if (enabled) {
                                RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = ArcaneMp
                        ),
                        modifier = Modifier.testTag("settings_sfx_switch")
                    )
                }

                // Graphics Resolution Toggle (Low vs High)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlateElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Gamepad,
                            contentDescription = null,
                            tint = SunlitGold
                        )
                        Column {
                            Text("Graphics Resolution", style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                            Text(
                                text = if (highGraphics) "High Resolution (Native HD Filtering)" else "Low Resolution (Retro Pixelated Filter)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    Switch(
                        checked = highGraphics,
                        onCheckedChange = { GameSettingsState.setGraphicsHighQuality(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = SunlitGold
                        ),
                        modifier = Modifier.testTag("settings_graphics_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlateElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Gamepad,
                            contentDescription = null,
                            tint = ArcaneMp
                        )
                        Column {
                            Text("Analog Ball Joystick", style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                            Text(
                                text = if (showJoystick) "Ball pad & tap-to-walk enabled" else "Tap-to-walk only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    Switch(
                        checked = showJoystick,
                        onCheckedChange = { enabled ->
                            RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                            GameSettingsState.setShowBallJoystick(enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = ArcaneMp
                        ),
                        modifier = Modifier.testTag("settings_joystick_switch")
                    )
                }

                HorizontalDivider(color = MutedSlateText.copy(alpha = 0.25f))

                OutlinedButton(
                    onClick = {
                        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                        onDismiss()
                        onReplayIntro()
                    },
                    border = BorderStroke(1.dp, SunlitGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_replay_intro_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = null,
                        tint = SunlitGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Replay Studio & Story Intro", color = SunlitGold)
                }

                if (accountActionLabel != null && onAccountAction != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onAccountAction()
                        },
                        border = BorderStroke(1.dp, EmeraldHp.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_account_button")
                    ) {
                        Text(accountActionLabel, color = EmeraldHp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
fun CreditsDialog(onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Text(
                text = stringResource(R.string.menu_credits),
                style = MaterialTheme.typography.headlineSmall,
                color = SunlitGold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val studioCrest = androidx.compose.runtime.remember { PixelCrestArt.fenrirDzCrestBitmap() }
                Image(
                    bitmap = studioCrest,
                    contentDescription = stringResource(R.string.studio_name),
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(96.dp)
                )
                Text(
                    text = stringResource(R.string.studio_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ParchmentText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.studio_subtitle),
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldHp,
                    textAlign = TextAlign.Center
                )
                PixelPanel(padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PIXEL VALE",
                            style = MaterialTheme.typography.titleSmall,
                            color = SunlitGold
                        )
                        Text(
                            text = "Game Direction, World Concept & Story:\nFenrirDZ",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentText
                        )
                        Text(
                            text = "Art Direction:\n16-Bit Anime Pixel Overworld & Handcrafted Character Portraits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                        Text(
                            text = "Soundtrack:\nOriginal Acoustic Harp, Grand Piano, Flute & Strings Arrangement",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SunlitGold, contentColor = ObsidianBg),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ConfirmExitGameDialog(
    saveFirstMessage: Boolean = false,
    onBeforeExit: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateSurface,
        title = {
            Text("Exit Pixel Vale?", style = MaterialTheme.typography.headlineSmall, color = CrimsonDanger)
        },
        text = {
            Text(
                text = if (saveFirstMessage) {
                    "Your current adventure progress will be saved before closing the game."
                } else {
                    "Close Pixel Vale and return to your home screen?"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ParchmentText
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onBeforeExit?.invoke()
                    onDismiss()
                    (context as? Activity)?.finishAffinity()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = ParchmentText),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_exit_game_button")
            ) {
                Text("Exit Game")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay", color = ParchmentText)
            }
        }
    )
}
