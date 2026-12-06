package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.SaveSlot
import com.example.ui.theme.ArcaneMp
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SunlitGold
import kotlin.math.roundToInt

data class BattleCutInEvent(
    val id: Long = System.currentTimeMillis(),
    val abilityName: String,
    val subtitle: String,
    val themeColor: Color = SunlitGold
)

private val AngledSlashShape = GenericShape { size, _ ->
    val skew = size.height * 0.28f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - skew, size.height)
    lineTo(-skew, size.height)
    close()
}

@Composable
fun AnimeActionCutInOverlay(
    event: BattleCutInEvent,
    slot: SaveSlot,
    onFinished: () -> Unit
) {
    val slideAnim = remember { Animatable(-1.2f) }
    val glowPulse = remember { Animatable(0f) }

    LaunchedEffect(event.id) {
        // Phase 1: Rapid streak in from left
        slideAnim.snapTo(-1.2f)
        glowPulse.snapTo(0.2f)
        slideAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
        )
        glowPulse.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 180, easing = LinearEasing)
        )
        // Phase 2: Hold for dramatic focus
        kotlinx.coroutines.delay(360L)
        // Phase 3: Slashes away to the right
        slideAnim.animateTo(
            targetValue = 1.35f,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("battle_action_cutin_overlay")
    ) {
        // Cinematic top and bottom letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.82f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.82f))
        )

        // Angled slash banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .align(Alignment.Center)
                .offset {
                    IntOffset((slideAnim.value * 600f).roundToInt(), 0)
                }
        ) {
            // Speedline and aura background canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Angled banner base gradient
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            event.themeColor.copy(alpha = 0.90f),
                            ObsidianBg.copy(alpha = 0.95f),
                            event.themeColor.copy(alpha = 0.75f),
                            Color.Transparent
                        )
                    )
                )

                // Rushing speedlines
                val seed = (event.id % 100).toInt()
                for (i in 0 until 18) {
                    val y = (i * 7.5f + seed) % h
                    val xStart = ((i * 37) % w.toInt()).toFloat()
                    val len = 80f + ((i * 23) % 140)
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f + glowPulse.value * 0.4f),
                        start = Offset(xStart, y),
                        end = Offset(xStart + len, y),
                        strokeWidth = if (i % 3 == 0) 2.5f else 1.2f
                    )
                }

                // Glowing boundary lines
                drawLine(
                    color = event.themeColor,
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = 3f
                )
                drawLine(
                    color = event.themeColor,
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 3f
                )
            }

            // Banner content (Hero Portrait + Title & Ability Details)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Character Portrait with angled frame
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.5.dp, event.themeColor, RoundedCornerShape(12.dp))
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
                        modifier = Modifier.fillMaxSize()
                    )
                    // Eye glint streak
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.Center)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.White, event.themeColor, Color.Transparent)
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = slot.heroName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ParchmentText
                        )
                        PixelBadge(
                            text = slot.classTitle().uppercase(),
                            accentColor = event.themeColor
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = event.abilityName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )

                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = event.themeColor
                    )
                }
            }
        }
    }
}
