package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerAnimationFramesTest {

    @Test
    fun idleHasNoStrideOrHop() {
        val pose = PlayerAnimationFrames.pose(HeroMotionMode.IDLE, 4f, 48f)
        assertEquals(0f, pose.stridePhase, 0f)
        assertEquals(0f, pose.hopOffset, 0f)
        assertTrue(pose.frameIndex in 0..3)
    }

    @Test
    fun walkUsesStableTimeBasedStride() {
        val first = PlayerAnimationFrames.pose(HeroMotionMode.WALK, 0.25f, 48f)
        val second = PlayerAnimationFrames.pose(HeroMotionMode.WALK, 0.50f, 48f)
        assertTrue(second.stridePhase > first.stridePhase)
        assertTrue(first.hopOffset >= 0f)
        assertTrue(first.hopOffset <= 48f * 0.032f)
        assertEquals(1, first.frameIndex)
        assertEquals(2, second.frameIndex)
    }

    @Test
    fun runHasFasterStrideAndHigherHopLimit() {
        val walk = PlayerAnimationFrames.pose(HeroMotionMode.WALK, 0.5f, 48f)
        val run = PlayerAnimationFrames.pose(HeroMotionMode.RUN, 0.5f, 48f)
        assertTrue(run.stridePhase > walk.stridePhase)
        assertTrue(run.hopOffset >= 0f)
        assertTrue(run.hopOffset <= 48f * 0.055f)
        assertEquals(5, run.frameIndex)
    }

    @Test
    fun invalidInputsAreSafelyClamped() {
        val negative = PlayerAnimationFrames.pose(HeroMotionMode.RUN, -5f, -48f)
        val invalid = PlayerAnimationFrames.pose(HeroMotionMode.WALK, Float.NaN, Float.NaN)
        assertEquals(0f, negative.stridePhase, 0f)
        assertEquals(0f, negative.hopOffset, 0f)
        assertEquals(0f, invalid.stridePhase, 0f)
        assertEquals(0f, invalid.hopOffset, 0f)
        assertEquals(0, invalid.frameIndex)
    }
    @Test
    fun wholeSpriteMotionKeepsBodyIntactAndAddsMovement() {
        val idlePose = PlayerAnimationFrames.pose(HeroMotionMode.IDLE, 0.5f, 48f)
        val walkPose = PlayerAnimationFrames.pose(HeroMotionMode.WALK, 0.5f, 48f)
        val runPose = PlayerAnimationFrames.pose(HeroMotionMode.RUN, 0.5f, 48f)
        val idle = wholeSpriteMotion(HeroMotionMode.IDLE, idlePose, 0.5f)
        val walk = wholeSpriteMotion(HeroMotionMode.WALK, walkPose, 0.5f)
        val run = wholeSpriteMotion(HeroMotionMode.RUN, runPose, 0.5f)

        assertEquals(1f, idle.scaleX, 0.001f)
        assertTrue(walk.bobOffset >= 0f)
        assertTrue(run.bobOffset >= 0f)
        assertTrue(kotlin.math.abs(walk.tiltDegrees) <= 2.1f)
        assertTrue(kotlin.math.abs(run.tiltDegrees) <= 4f)
        listOf(idle, walk, run).forEach { motion ->
            assertTrue(motion.scaleX in 0.97f..1.03f)
            assertTrue(motion.scaleY in 0.97f..1.03f)
        }
    }
}
