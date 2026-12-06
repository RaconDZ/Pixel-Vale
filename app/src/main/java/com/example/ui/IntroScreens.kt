package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.RpgAudioEngine
import com.example.audio.SfxKind
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.delay

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import com.example.ui.PixelCrestArt

enum class IntroStage {
    STUDIO_SPLASH,
    GAME_LOGO,
    STORY_PROLOGUE,
    DONE
}

private data class PrologueSlide(
    val imageRes: Int,
    val titleRes: Int,
    val textRes: Int,
    val accent: Color
)

@Composable
fun PreMenuIntroSequence(
    onFinished: () -> Unit
) {
    var stage by remember { mutableStateOf(IntroStage.STUDIO_SPLASH) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        when (stage) {
            IntroStage.STUDIO_SPLASH -> {
                StudioCrestFadeScreen(
                    onComplete = { stage = IntroStage.GAME_LOGO },
                    onSkipAll = {
                        stage = IntroStage.DONE
                        onFinished()
                    }
                )
            }
            IntroStage.GAME_LOGO -> {
                GameLogoFadeScreen(
                    onComplete = { stage = IntroStage.STORY_PROLOGUE },
                    onSkipAll = {
                        stage = IntroStage.DONE
                        onFinished()
                    }
                )
            }
            IntroStage.STORY_PROLOGUE -> {
                StoryPrologueIntroScreen(
                    onComplete = {
                        stage = IntroStage.DONE
                        onFinished()
                    }
                )
            }
            IntroStage.DONE -> Unit
        }
    }
}

@Composable
private fun StudioCrestFadeScreen(
    onComplete: () -> Unit,
    onSkipAll: () -> Unit
) {
    BackHandler { onSkipAll() }
    val studioCrest: ImageBitmap = remember { PixelCrestArt.fenrirDzCrestBitmap() }
    val stageAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    val scale = remember { androidx.compose.animation.core.Animatable(0.92f) }
    var skipping by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        stageAlpha.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        scale.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        delay(1750L)
        if (!skipping) {
            stageAlpha.animateTo(0f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
            onComplete()
        }
    }

    LaunchedEffect(skipping) {
        if (skipping) {
            stageAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
            onComplete()
        }
    }

    val pulse = rememberInfiniteTransition(label = "dzPulse")
    val auraAlpha by pulse.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .alpha(stageAlpha.value)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!skipping) {
                    RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                    skipping = true
                }
            }
            .padding(24.dp)
            .testTag("fenrirdz_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .scale(scale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    EmeraldHp.copy(alpha = auraAlpha * 0.34f),
                                    CrimsonDanger.copy(alpha = auraAlpha * 0.20f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Image(
                    bitmap = studioCrest,
                    contentDescription = stringResource(R.string.studio_name),
                    filterQuality = FilterQuality.None,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(164.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.studio_name),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    letterSpacing = 4.sp
                ),
                color = ParchmentText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(width = 18.dp, height = 3.dp).background(EmeraldHp))
                Box(modifier = Modifier.size(width = 12.dp, height = 3.dp).background(ParchmentText))
                Box(modifier = Modifier.size(width = 18.dp, height = 3.dp).background(CrimsonDanger))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(
                    letterSpacing = 0.8.sp
                ),
                color = EmeraldHp.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "Tap anywhere to continue",
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlateText.copy(alpha = 0.68f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun GameLogoFadeScreen(
    onComplete: () -> Unit,
    onSkipAll: () -> Unit
) {
    BackHandler { onSkipAll() }
    val gameCrest: ImageBitmap = remember { PixelCrestArt.pixelValeCrestBitmap() }
    val stageAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    val crestScale = remember { androidx.compose.animation.core.Animatable(0.90f) }
    var skipping by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        stageAlpha.animateTo(1f, tween(durationMillis = 760, easing = FastOutSlowInEasing))
        crestScale.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        delay(2050L)
        if (!skipping) {
            stageAlpha.animateTo(0f, tween(durationMillis = 640, easing = FastOutSlowInEasing))
            onComplete()
        }
    }

    LaunchedEffect(skipping) {
        if (skipping) {
            stageAlpha.animateTo(0f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
            onComplete()
        }
    }

    val shimmer = rememberInfiniteTransition(label = "valeShimmer")
    val glowAlpha by shimmer.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "valeGlow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .alpha(stageAlpha.value)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!skipping) {
                    RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                    skipping = true
                }
            }
            .padding(24.dp)
            .testTag("game_logo_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .scale(crestScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(width = 270.dp, height = 148.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SunlitGold.copy(alpha = glowAlpha * 0.28f),
                                    EmeraldHp.copy(alpha = glowAlpha * 0.24f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Image(
                    bitmap = gameCrest,
                    contentDescription = stringResource(R.string.app_name),
                    filterQuality = FilterQuality.None,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = 264.dp, height = 142.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "PIXEL VALE",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 38.sp,
                    letterSpacing = 5.sp
                ),
                color = SunlitGold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "CHRONICLES OF THE AETHER CROWN",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 2.4.sp
                ),
                color = EmeraldHp,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "Tap to continue",
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlateText.copy(alpha = 0.68f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun StoryPrologueIntroScreen(
    onComplete: () -> Unit
) {
    BackHandler { onComplete() }

    val screenAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        screenAlpha.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    val slides = remember {
        listOf(
            PrologueSlide(
                imageRes = R.drawable.img_prologue_crown_1796478240367,
                titleRes = R.string.prologue_title_1,
                textRes = R.string.prologue_text_1,
                accent = SunlitGold
            ),
            PrologueSlide(
                imageRes = R.drawable.img_anime_battle_forest_1796372158046,
                titleRes = R.string.prologue_title_2,
                textRes = R.string.prologue_text_2,
                accent = EmeraldHp
            ),
            PrologueSlide(
                imageRes = R.drawable.img_anime_banner_1796372156976,
                titleRes = R.string.prologue_title_3,
                textRes = R.string.prologue_text_3,
                accent = CrimsonDanger
            )
        )
    }

    var slideIdx by remember { mutableIntStateOf(0) }
    val slide = slides[slideIdx]
    val fullText = stringResource(slide.textRes)
    var visibleChars by remember(slideIdx) { mutableIntStateOf(0) }
    val isTyping = visibleChars < fullText.length
    val isMuted by RpgAudioEngine.isMuted.collectAsStateWithLifecycle()

    LaunchedEffect(slideIdx, fullText) {
        visibleChars = 0
        for (len in 1..fullText.length) {
            visibleChars = len
            delay(18L)
        }
    }

    fun advanceOrFinish() {
        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
        if (isTyping) {
            visibleChars = fullText.length
        } else if (slideIdx < slides.lastIndex) {
            slideIdx++
        } else {
            onComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .alpha(screenAlpha.value)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { advanceOrFinish() }
            .testTag("story_prologue_screen")
    ) {
        AnimatedContent(
            targetState = slide,
            transitionSpec = {
                fadeIn(tween(650)) togetherWith fadeOut(tween(450))
            },
            label = "prologueImage"
        ) { activeSlide ->
            val slideBitmap = AnimeWorldArt.rememberAsyncDrawableBitmap(activeSlide.imageRes, maxDimPx = 960)
            if (slideBitmap != null) {
                Image(
                    bitmap = slideBitmap,
                    contentDescription = stringResource(activeSlide.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(ObsidianBg))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.58f),
                            ObsidianBg.copy(alpha = 0.22f),
                            ObsidianBg.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { RpgAudioEngine.toggleMute() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DeepSlateSurface.copy(alpha = 0.85f))
                            .testTag("prologue_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute soundtrack" else "Mute soundtrack",
                            tint = if (isMuted) MutedSlateText else SunlitGold
                        )
                    }
                    PixelBadge(
                        text = stringResource(R.string.prologue_badge),
                        accentColor = slide.accent
                    )
                }

                OutlinedButton(
                    onClick = {
                        RpgAudioEngine.playSfx(SfxKind.UI_CLICK)
                        onComplete()
                    },
                    border = BorderStroke(1.dp, ParchmentText.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("prologue_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.intro_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentText
                    )
                }
            }

            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally),
                borderColor = slide.accent,
                backgroundColor = DeepSlateSurface.copy(alpha = 0.94f),
                padding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = slide.accent
                    )
                    PixelBadge(
                        text = "${slideIdx + 1}/${slides.size}",
                        accentColor = slide.accent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = fullText.take(visibleChars),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentText,
                    modifier = Modifier.height(84.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slides.forEachIndexed { idx, s ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (idx == slideIdx) 20.dp else 8.dp, height = 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (idx == slideIdx) s.accent else MutedSlateText.copy(alpha = 0.45f))
                            )
                        }
                    }

                    Button(
                        onClick = { advanceOrFinish() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = slide.accent,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("prologue_next_button")
                    ) {
                        Text(
                            text = when {
                                isTyping -> "Reveal"
                                slideIdx < slides.lastIndex -> stringResource(R.string.intro_next)
                                else -> stringResource(R.string.intro_enter_game)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
