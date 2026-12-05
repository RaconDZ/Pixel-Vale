package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Time-based overworld animation timing.
 *
 * The movement clock advances only while the hero actually moves, so animation
 * speed is independent of frame rate and does not jump after a long idle period.
 */
data class PlayerAnimationPose(
    val stridePhase: Float,
    val hopOffset: Float,
    val frameIndex: Int
)

object PlayerAnimationFrames {
    private const val WALK_CYCLES_PER_SECOND = 1.25f
    private const val RUN_CYCLES_PER_SECOND = 1.9f
    private const val WALK_PHASE_SCALE = 1.6f
    private const val RUN_PHASE_SCALE = 2.2f
    private const val WALK_HOP_FACTOR = 0.032f
    private const val RUN_HOP_FACTOR = 0.055f

    fun pose(mode: HeroMotionMode, elapsedSec: Float, tilePx: Float): PlayerAnimationPose {
        val safeTime = if (elapsedSec.isFinite()) elapsedSec.coerceAtLeast(0f) else 0f
        val safeTile = if (tilePx.isFinite()) tilePx.coerceAtLeast(0f) else 0f

        return when (mode) {
            HeroMotionMode.IDLE -> PlayerAnimationPose(0f, 0f, (safeTime * 1.6f).toInt() % 4)
            HeroMotionMode.WALK -> {
                val phase = safeTime * (2f * PI.toFloat() * WALK_CYCLES_PER_SECOND / WALK_PHASE_SCALE)
                val hop = abs(sin(phase * WALK_PHASE_SCALE)) * safeTile * WALK_HOP_FACTOR
                PlayerAnimationPose(phase, hop, (safeTime * WALK_CYCLES_PER_SECOND * 4f).toInt() % 4)
            }
            HeroMotionMode.RUN -> {
                val phase = safeTime * (2f * PI.toFloat() * RUN_CYCLES_PER_SECOND / RUN_PHASE_SCALE)
                val hop = abs(sin(phase * RUN_PHASE_SCALE)) * safeTile * RUN_HOP_FACTOR
                PlayerAnimationPose(phase, hop, (safeTime * RUN_CYCLES_PER_SECOND * 6f).toInt() % 6)
            }
        }
    }
}

/** Whole-sprite motion keeps illustrated class art intact while adding readable movement. */
data class HeroSpriteMotion(
    val bobOffset: Float,
    val tiltDegrees: Float,
    val scaleX: Float,
    val scaleY: Float
)

fun wholeSpriteMotion(mode: HeroMotionMode, pose: PlayerAnimationPose, elapsedSec: Float): HeroSpriteMotion {
    val t = if (elapsedSec.isFinite()) elapsedSec.coerceAtLeast(0f) else 0f
    return when (mode) {
        HeroMotionMode.IDLE -> {
            val breath = sin(t * 2.4f)
            HeroSpriteMotion(breath * 1.1f, sin(t * 1.2f) * 0.6f, 1f, 1f + breath * 0.012f)
        }
        HeroMotionMode.WALK -> {
            val stride = sin(pose.stridePhase * 1.6f)
            val lift = abs(stride)
            HeroSpriteMotion(lift * 1.7f, stride * 2.1f, 1f + lift * 0.012f, 1f - lift * 0.008f)
        }
        HeroMotionMode.RUN -> {
            val stride = sin(pose.stridePhase * 2.2f)
            val lift = abs(stride)
            HeroSpriteMotion(lift * 3.2f, stride * 4f, 1f + lift * 0.022f, 1f - lift * 0.016f)
        }
    }
}
