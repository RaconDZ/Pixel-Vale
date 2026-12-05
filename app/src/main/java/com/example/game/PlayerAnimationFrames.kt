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
