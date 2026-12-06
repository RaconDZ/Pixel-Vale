package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.Direction
import com.example.ui.HeroAppearanceMetrics
import com.example.ui.drawSpriteAppearanceOverlay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object OriginalHeroAnimator {

    fun DrawScope.drawSegmentedHero(
        heroBmp: ImageBitmap?,
        center: Offset,
        sizePx: Float,
        facing: Direction,
        motionMode: HeroMotionMode,
        stridePhase: Float,
        timeSec: Float,
        alpha: Float = 1f,
        isAttackPose: Boolean = false,
        isHurt: Boolean = false,
        attackProgress: Float = 0f,
        isWindup: Boolean = false,
        verticalHeroBmp: ImageBitmap? = null,
        colorFilter: ColorFilter? = null,
        race: String = "Human",
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ) {
        val useVertical = !isAttackPose &&
            (facing == Direction.UP || facing == Direction.DOWN) &&
            verticalHeroBmp != null
        val activeBmp = if (useVertical) verticalHeroBmp else heroBmp

        if (activeBmp == null) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = alpha * 0.7f),
                radius = sizePx * 0.28f,
                center = center
            )
            return
        }

        val isSpriteSheet = activeBmp.width >= 256 &&
            activeBmp.height >= 256 &&
            activeBmp.width == activeBmp.height

        if (isSpriteSheet) {
            val cellW = (activeBmp.width / 4).coerceAtLeast(1)
            val cellH = (activeBmp.height / 4).coerceAtLeast(1)

            val row: Int
            val col: Int
            if (useVertical) {
                // Vertical sheet layout:
                // Row 0 = Front (Down) Idle, Row 1 = Front (Down) Walk/Run
                // Row 2 = Back (Up) Idle,    Row 3 = Back (Up) Walk/Run
                val isMoving = motionMode == HeroMotionMode.WALK || motionMode == HeroMotionMode.RUN
                row = when {
                    facing == Direction.UP && isMoving -> 3
                    facing == Direction.UP -> 2
                    isMoving -> 1
                    else -> 0
                }
                col = if (isMoving) {
                    val divisor = if (motionMode == HeroMotionMode.RUN) PI.toFloat() * 0.44f else PI.toFloat() * 0.62f
                    val step = (stridePhase / divisor).toInt()
                    ((step % 4) + 4) % 4
                } else {
                    val step = (timeSec * 3.4f).toInt()
                    ((step % 4) + 4) % 4
                }
            } else {
                // Side + Combat sheet layout:
                // Row 0 = Idle, Row 1 = Walk, Row 2 = Run, Row 3 = Fight / Attack
                row = when {
                    isAttackPose -> 3
                    motionMode == HeroMotionMode.RUN -> 2
                    motionMode == HeroMotionMode.WALK -> 1
                    else -> 0
                }
                col = when (row) {
                    3 -> {
                        val p = if (attackProgress > 0.001f) attackProgress else ((timeSec * 7.5f) % 1f)
                        // Hold peak impact frames (1 & 2) slightly longer for stronger punch
                        when {
                            p < 0.18f -> 0
                            p < 0.45f -> 1
                            p < 0.76f -> 2
                            else -> 3
                        }
                    }
                    2 -> {
                        val step = (stridePhase / (PI.toFloat() * 0.44f)).toInt()
                        ((step % 4) + 4) % 4
                    }
                    1 -> {
                        val step = (stridePhase / (PI.toFloat() * 0.62f)).toInt()
                        ((step % 4) + 4) % 4
                    }
                    else -> {
                        val step = (timeSec * 3.4f).toInt()
                        ((step % 4) + 4) % 4
                    }
                }
            }

            val drawSize = (sizePx * 1.24f).coerceAtLeast(18f)
            val drawInt = drawSize.roundToInt().coerceAtLeast(1)
            val ox = (center.x - drawSize * 0.5f).roundToInt()
            val oy = (center.y - drawSize * 0.54f).roundToInt()
            val feetPivot = Offset(center.x, oy + drawSize * 0.96f)

            // High-FPS squash-and-stretch + anticipation + speed lean kinematics
            var scaleX = 1f
            var scaleY = 1f
            var tiltDeg = 0f
            var shiftX = 0f
            var shiftY = 0f

            when {
                isHurt -> {
                    scaleX = 1.10f
                    scaleY = 0.89f
                    tiltDeg = -13f
                    shiftX = -drawSize * 0.04f
                }
                isAttackPose -> {
                    val p = attackProgress.coerceIn(0f, 1f)
                    when {
                        p < 0.20f -> {
                            // Explosive launch stretch
                            val k = p / 0.20f
                            scaleX = 1f + 0.13f * k
                            scaleY = 1f - 0.09f * k
                            tiltDeg = 8f * k
                        }
                        p < 0.68f -> {
                            // Peak strike slash / cast follow-through
                            val k = sin(((p - 0.20f) / 0.48f) * PI.toFloat())
                            scaleX = 1.05f + 0.07f * k
                            scaleY = 0.95f - 0.04f * k
                            tiltDeg = 10f * k
                        }
                        else -> {
                            // Elastic landing settle
                            val k = 1f - ((p - 0.68f) / 0.32f)
                            scaleX = 1f - 0.05f * k
                            scaleY = 1f + 0.05f * k
                            tiltDeg = 3f * k
                        }
                    }
                }
                isWindup -> {
                    // Coiled anticipation crouch with slight tension shake
                    val tension = sin(timeSec * 32f) * drawSize * 0.012f
                    scaleX = 1.09f
                    scaleY = 0.89f
                    tiltDeg = -7f
                    shiftX = -drawSize * 0.04f + tension
                }
                motionMode == HeroMotionMode.RUN -> {
                    val bounce = abs(sin(stridePhase * 1.45f))
                    val squash = abs(cos(stridePhase * 1.45f))
                    scaleX = 1f + squash * 0.06f
                    scaleY = 1f - squash * 0.06f
                    shiftY = -bounce * drawSize * 0.045f
                    tiltDeg = when (facing) {
                        Direction.LEFT, Direction.RIGHT -> 9.5f
                        else -> sin(stridePhase * 1.45f) * 3.5f
                    }
                }
                motionMode == HeroMotionMode.WALK -> {
                    val bounce = abs(sin(stridePhase * 1.25f))
                    val squash = abs(cos(stridePhase * 1.25f))
                    scaleX = 1f + squash * 0.03f
                    scaleY = 1f - squash * 0.03f
                    shiftY = -bounce * drawSize * 0.022f
                    tiltDeg = when (facing) {
                        Direction.LEFT, Direction.RIGHT -> 3.5f
                        else -> sin(stridePhase * 1.25f) * 2.2f
                    }
                }
                else -> {
                    // Gentle rhythmic anime breathing
                    val breath = sin(timeSec * 3.2f)
                    scaleX = 1f - breath * 0.018f
                    scaleY = 1f + breath * 0.026f
                }
            }

            val (raceScaleX, raceScaleY) = HeroAppearanceMetrics.spriteScaleForRace(race)
            val finalScaleX = scaleX * raceScaleX
            val finalScaleY = scaleY * raceScaleY
            val flipX = if (!useVertical && facing == Direction.LEFT) -1f else 1f

            withTransform({
                if (flipX < 0f) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = center)
                }
                if (shiftX != 0f || shiftY != 0f) {
                    translate(shiftX, shiftY)
                }
                if (tiltDeg != 0f) {
                    rotate(tiltDeg, pivot = feetPivot)
                }
                if (finalScaleX != 1f || finalScaleY != 1f) {
                    scale(scaleX = finalScaleX, scaleY = finalScaleY, pivot = feetPivot)
                }
            }) {
                drawImage(
                    image = activeBmp,
                    srcOffset = IntOffset(col * cellW, row * cellH),
                    srcSize = IntSize(cellW, cellH),
                    dstOffset = IntOffset(ox, oy),
                    dstSize = IntSize(drawInt, drawInt),
                    alpha = alpha,
                    colorFilter = colorFilter,
                    filterQuality = FilterQuality.None
                )
            }
            if (colorFilter == null) {
                withTransform({
                    if (shiftX != 0f || shiftY != 0f) {
                        translate(shiftX, shiftY)
                    }
                    if (tiltDeg != 0f) {
                        rotate(tiltDeg, pivot = feetPivot)
                    }
                    if (finalScaleX != 1f || finalScaleY != 1f) {
                        scale(scaleX = finalScaleX, scaleY = finalScaleY, pivot = feetPivot)
                    }
                }) {
                    drawSpriteAppearanceOverlay(
                        center = Offset(ox + drawSize * 0.5f, oy + drawSize * 0.5f),
                        drawSize = drawSize,
                        feetPivot = feetPivot,
                        facing = facing,
                        timeSec = timeSec,
                        alpha = alpha,
                        race = race,
                        hairStyle = hairStyle,
                        hairColor = hairColor,
                        eyeColor = eyeColor,
                        faceFeature = faceFeature,
                        outfitStyle = outfitStyle
                    )
                }
            }
            return
        }

        // Clean fallback for single-frame sprites
        val w = activeBmp.width
        val h = activeBmp.height
        val drawH = (sizePx * 1.22f).coerceAtLeast(16f)
        val aspect = w.toFloat() / h.toFloat().coerceAtLeast(1f)
        val drawW = (drawH * aspect).coerceAtLeast(12f)
        val ox = (center.x - drawW * 0.5f).roundToInt()
        val oy = (center.y - drawH * 0.52f).roundToInt()
        val breatheScale = if (motionMode == HeroMotionMode.IDLE) 1f + sin(timeSec * 3.0f) * 0.022f else 1f

        withTransform({
            if (facing == Direction.LEFT) {
                scale(scaleX = -1f, scaleY = 1f, pivot = center)
            }
            if (isHurt) {
                rotate(-12f, pivot = center)
            }
            if (breatheScale != 1f) {
                scale(scaleX = 1f, scaleY = breatheScale, pivot = Offset(center.x, oy + drawH))
            }
        }) {
            drawImage(
                image = activeBmp,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                alpha = alpha,
                colorFilter = colorFilter,
                filterQuality = FilterQuality.None
            )
        }
    }
}
