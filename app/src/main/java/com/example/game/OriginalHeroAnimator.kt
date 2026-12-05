package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.Direction
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class LimbMotion(
    val leftAngle: Float,
    val leftDx: Float,
    val leftDy: Float,
    val rightAngle: Float,
    val rightDx: Float,
    val rightDy: Float
)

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
        race: String = "Human",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ) {
        if (heroBmp == null) {
            drawRect(
                color = Color.Cyan,
                topLeft = Offset(center.x - sizePx * 0.25f, center.y - sizePx * 0.5f),
                size = Size(sizePx * 0.5f, sizePx)
            )
            return
        }

        val w = heroBmp.width
        val h = heroBmp.height

        val drawH = (sizePx * 1.25f).coerceAtLeast(16f)
        val aspect = w.toFloat() / h.toFloat().coerceAtLeast(1f)
        val drawW = (drawH * aspect).coerceAtLeast(12f)

        // Partition sprite: upper body (top ~66%) and legs (bottom ~34%)
        val upperH = (h * 0.66f).roundToInt().coerceIn(1, h - 1)
        val legsH = (h - upperH).coerceAtLeast(1)
        val halfW = (w / 2).coerceIn(1, w - 1)

        val drawUpperH = drawH * 0.66f
        val drawLegsH = drawH - drawUpperH
        val drawHalfW = drawW * 0.5f

        val ox = center.x - drawW * 0.5f
        val oy = center.y - drawH * 0.5f

        // Calculate dynamic leg motion kinematics
        val limbMotion = when (motionMode) {
            HeroMotionMode.IDLE -> {
                val shift = sin(timeSec * 1.4f) * 1.2f
                LimbMotion(shift, 0f, 0f, -shift, 0f, 0f)
            }
            HeroMotionMode.WALK -> {
                val cycle = stridePhase * 1.6f
                val lAngle = sin(cycle) * 26f
                val lDx = sin(cycle) * (drawW * 0.08f)
                val lDy = -(sin(cycle).coerceAtLeast(0f)) * (drawH * 0.04f)

                val rAngle = -sin(cycle) * 26f
                val rDx = -sin(cycle) * (drawW * 0.08f)
                val rDy = -((-sin(cycle)).coerceAtLeast(0f)) * (drawH * 0.04f)
                LimbMotion(lAngle, lDx, lDy, rAngle, rDx, rDy)
            }
            HeroMotionMode.RUN -> {
                val cycle = stridePhase * 2.2f
                val lAngle = sin(cycle) * 44f
                val lDx = sin(cycle) * (drawW * 0.16f)
                val lDy = -(sin(cycle).coerceAtLeast(0f)) * (drawH * 0.075f)

                val rAngle = -sin(cycle) * 44f
                val rDx = -sin(cycle) * (drawW * 0.16f)
                val rDy = -((-sin(cycle)).coerceAtLeast(0f)) * (drawH * 0.075f)
                LimbMotion(lAngle, lDx, lDy, rAngle, rDx, rDy)
            }
        }

        // Upper body dynamics
        val (torsoHopY, torsoTilt, torsoBreatheScale) = when {
            isHurt -> Triple(0f, -15f, 1f)
            isAttackPose -> Triple(0f, 18f, 1f)
            motionMode == HeroMotionMode.RUN -> Triple(
                abs(sin(stridePhase * 2.4f)) * (drawH * 0.065f),
                12f,
                1f
            )
            motionMode == HeroMotionMode.WALK -> Triple(
                abs(sin(stridePhase * 1.6f)) * (drawH * 0.038f),
                sin(stridePhase * 1.6f) * 2.5f,
                1f
            )
            else -> Triple(
                0f,
                0f,
                1f + sin(timeSec * 3.2f) * 0.022f
            )
        }

        withTransform({
            if (facing == Direction.LEFT) {
                scale(scaleX = -1f, scaleY = 1f, pivot = center)
            }
        }) {
            // 1. Draw Left Leg / Boot
            val lPivot = Offset(ox + drawHalfW * 0.5f, oy + drawUpperH)
            withTransform({
                translate(limbMotion.leftDx, limbMotion.leftDy)
                rotate(limbMotion.leftAngle, pivot = lPivot)
            }) {
                drawImage(
                    image = heroBmp,
                    srcOffset = IntOffset(0, upperH),
                    srcSize = IntSize(halfW, legsH),
                    dstOffset = IntOffset(ox.roundToInt(), (oy + drawUpperH).roundToInt()),
                    dstSize = IntSize(drawHalfW.roundToInt(), drawLegsH.roundToInt()),
                    alpha = alpha,
                    filterQuality = FilterQuality.None
                )
            }

            // 2. Draw Right Leg / Boot
            val rPivot = Offset(ox + drawHalfW * 1.5f, oy + drawUpperH)
            withTransform({
                translate(limbMotion.rightDx, limbMotion.rightDy)
                rotate(limbMotion.rightAngle, pivot = rPivot)
            }) {
                drawImage(
                    image = heroBmp,
                    srcOffset = IntOffset(halfW, upperH),
                    srcSize = IntSize(w - halfW, legsH),
                    dstOffset = IntOffset((ox + drawHalfW).roundToInt(), (oy + drawUpperH).roundToInt()),
                    dstSize = IntSize((drawW - drawHalfW).roundToInt(), drawLegsH.roundToInt()),
                    alpha = alpha,
                    filterQuality = FilterQuality.None
                )
            }

            // 3. Draw Upper Body (Head, Torso, Cape, Arms)
            val torsoPivot = Offset(center.x, oy + drawUpperH)
            withTransform({
                translate(0f, -torsoHopY)
                if (torsoTilt != 0f) rotate(torsoTilt, pivot = torsoPivot)
                if (torsoBreatheScale != 1f) scale(scaleX = 1f, scaleY = torsoBreatheScale, pivot = torsoPivot)
            }) {
                drawImage(
                    image = heroBmp,
                    srcOffset = IntOffset(0, 0),
                    srcSize = IntSize(w, upperH),
                    dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt(), drawUpperH.roundToInt()),
                    alpha = alpha,
                    filterQuality = FilterQuality.None
                )

                // Eye blinking animation
                val isBlinking = ((timeSec * 2.5f).toInt() % 7 == 0) && !isHurt
                val eyeY = oy + drawUpperH * 0.40f
                val eyeX = ox + drawW * 0.58f

                if (isBlinking) {
                    drawRect(
                        color = Color(0xFF6B4226),
                        topLeft = Offset(eyeX - drawW * 0.05f, eyeY),
                        size = Size(drawW * 0.12f, drawH * 0.03f)
                    )
                } else {
                    // Custom Eye Color pupil sparkle
                    val eyeTint = when (eyeColor) {
                        "Ruby Crimson" -> Color(0xFFE11D48)
                        "Sapphire Blue" -> Color(0xFF38BDF8)
                        "Amethyst Violet" -> Color(0xFFA855F7)
                        "Amber Gold" -> Color(0xFFF59E0B)
                        else -> Color(0xFF10B981) // Emerald Green
                    }
                    drawCircle(
                        color = eyeTint.copy(alpha = 0.85f),
                        radius = (drawW * 0.032f).coerceAtLeast(1.5f),
                        center = Offset(eyeX, eyeY)
                    )
                }

                // Race-specific anime attributes
                when (race) {
                    "Elf" -> {
                        // Pointed anime elf ears
                        val earX = ox + drawW * 0.22f
                        val earY = oy + drawUpperH * 0.36f
                        drawCircle(color = Color(0xFFFFD7A8), radius = drawW * 0.06f, center = Offset(earX, earY))
                        drawCircle(color = Color(0xFFFDE68A), radius = drawW * 0.035f, center = Offset(earX - drawW * 0.04f, earY - drawH * 0.02f))
                    }
                    "Orc" -> {
                        // Orc tusks at lower jaw
                        val tuskX = ox + drawW * 0.54f
                        val tuskY = oy + drawUpperH * 0.52f
                        drawRect(color = Color(0xFFF8FAFC), topLeft = Offset(tuskX, tuskY), size = Size(drawW * 0.04f, drawH * 0.04f))
                    }
                    "Demon" -> {
                        // Obsidian curved demonic horns on brow
                        val hornY = oy + drawUpperH * 0.12f
                        drawRect(color = Color(0xFF1E1B4B), topLeft = Offset(ox + drawW * 0.35f, hornY), size = Size(drawW * 0.07f, drawH * 0.07f))
                        drawRect(color = Color(0xFFEF4444), topLeft = Offset(ox + drawW * 0.33f, hornY - drawH * 0.04f), size = Size(drawW * 0.04f, drawH * 0.04f))
                    }
                    "Dwarf" -> {
                        // Dwarf reinforced belt trim
                        drawRect(
                            color = Color(0xFFF59E0B),
                            topLeft = Offset(ox + drawW * 0.36f, oy + drawUpperH * 0.82f),
                            size = Size(drawW * 0.28f, drawH * 0.035f)
                        )
                    }
                }

                // Face Feature Accents
                when (faceFeature) {
                    "Warrior Scar" -> {
                        drawRect(
                            color = Color(0xFFBE123C).copy(alpha = 0.8f),
                            topLeft = Offset(ox + drawW * 0.54f, oy + drawUpperH * 0.34f),
                            size = Size(drawW * 0.03f, drawH * 0.10f)
                        )
                    }
                    "Mystic Warpaint" -> {
                        drawRect(
                            color = Color(0xFF38BDF8).copy(alpha = 0.85f),
                            topLeft = Offset(ox + drawW * 0.64f, oy + drawUpperH * 0.44f),
                            size = Size(drawW * 0.08f, drawH * 0.025f)
                        )
                    }
                    "Battle Mark" -> {
                        val markX = ox + drawW * 0.50f
                        val markY = oy + drawUpperH * 0.25f
                        drawCircle(color = Color(0xFFF59E0B), radius = drawW * 0.035f, center = Offset(markX, markY))
                    }
                }

                // Hair Color Highlight Sheen
                val hairTint = when (hairColor) {
                    "Silver White" -> Color(0xFFE2E8F0)
                    "Crimson Flame" -> Color(0xFFEF4444)
                    "Sunlit Gold" -> Color(0xFFFACC15)
                    "Mystic Violet" -> Color(0xFFC084FC)
                    else -> null // Raven Black
                }
                if (hairTint != null) {
                    drawOval(
                        color = hairTint.copy(alpha = 0.35f),
                        topLeft = Offset(ox + drawW * 0.30f, oy + drawUpperH * 0.08f),
                        size = Size(drawW * 0.45f, drawUpperH * 0.22f)
                    )
                }
            }
        }
    }
}
