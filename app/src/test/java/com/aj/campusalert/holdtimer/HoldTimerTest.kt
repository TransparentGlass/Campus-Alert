package com.aj.campusalert.holdtimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RED Phase — Tests for HoldTimer state machine.
 * These will fail because HoldTimer doesn't have these features yet.
 */
class HoldTimerTest {

    // --- Initial State ---

    @Test
    fun `holdTimer starts in Idle state with 0 progress`() {
        val timer = HoldTimer(durationMs = 3000L)
        assertEquals(HoldTimerState.Idle, timer.state)
        assertEquals(0f, timer.progress, 0.001f)
    }

    // --- Start ---

    @Test
    fun `start transitions to Holding state`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 1000L)
        assertEquals(HoldTimerState.Holding, timer.state)
    }

    @Test
    fun `start resets progress to 0`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 1000L)
        assertEquals(0f, timer.progress, 0.001f)
    }

    @Test
    fun `start records the start time`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 5000L)
        assertEquals(5000L, timer.startTimeMs)
    }

    // --- Update / Progress ---

    @Test
    fun `progress advances as time passes`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1500L)
        assertEquals(0.5f, timer.progress, 0.001f)
    }

    @Test
    fun `progress is 0 at start`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 0L)
        assertEquals(0f, timer.progress, 0.001f)
    }

    @Test
    fun `progress is 0_33 after one third of duration`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1000L)
        assertEquals(0.333f, timer.progress, 0.01f)
    }

    @Test
    fun `progress is capped at 1f`() {
        val timer = HoldTimer(durationMs = 1000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 5000L)
        assertEquals(1f, timer.progress, 0.001f)
    }

    // --- Completion ---

    @Test
    fun `completes when progress reaches 1`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 3000L)
        assertEquals(HoldTimerState.Completed, timer.state)
    }

    @Test
    fun `completes when elapsed exceeds duration`() {
        val timer = HoldTimer(durationMs = 2000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 3000L)
        assertEquals(HoldTimerState.Completed, timer.state)
    }

    @Test
    fun `update does not progress after completion`() {
        val timer = HoldTimer(durationMs = 1000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1000L)
        // Try to update again
        timer.update(currentTimeMs = 2000L)
        assertEquals(HoldTimerState.Completed, timer.state)
        assertEquals(1f, timer.progress, 0.001f)
    }

    @Test
    fun `complete triggers onComplete callback`() {
        var completed = false
        val timer = HoldTimer(durationMs = 1000L, onComplete = { completed = true })
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1000L)
        assertTrue(completed)
    }

    @Test
    fun `onComplete is not triggered before completion`() {
        var completed = false
        val timer = HoldTimer(durationMs = 3000L, onComplete = { completed = true })
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1500L)
        assertFalse(completed)
    }

    // --- Cancel ---

    @Test
    fun `cancel transitions to Cancelled state`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.cancel()
        assertEquals(HoldTimerState.Cancelled, timer.state)
    }

    @Test
    fun `cancel resets progress to 0`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1500L)
        timer.cancel()
        assertEquals(0f, timer.progress, 0.001f)
    }

    @Test
    fun `cancel does nothing when already completed`() {
        val timer = HoldTimer(durationMs = 1000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1000L)
        timer.cancel()
        // Should still be Completed
        assertEquals(HoldTimerState.Completed, timer.state)
    }

    @Test
    fun `cancel does nothing when idle`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.cancel()
        assertEquals(HoldTimerState.Idle, timer.state)
        assertEquals(0f, timer.progress, 0.001f)
    }

    // --- Reset ---

    @Test
    fun `reset returns to Idle state with 0 progress`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1500L)
        timer.reset()
        assertEquals(HoldTimerState.Idle, timer.state)
        assertEquals(0f, timer.progress, 0.001f)
        assertEquals(0L, timer.startTimeMs)
    }

    @Test
    fun `reset works after completion`() {
        val timer = HoldTimer(durationMs = 1000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 1000L)
        timer.reset()
        assertEquals(HoldTimerState.Idle, timer.state)
    }

    @Test
    fun `reset works after cancellation`() {
        val timer = HoldTimer(durationMs = 3000L)
        timer.start(currentTimeMs = 0L)
        timer.cancel()
        timer.reset()
        assertEquals(HoldTimerState.Idle, timer.state)
    }

    // --- Duration ---

    @Test
    fun `uses configurable duration`() {
        val timer = HoldTimer(durationMs = 5000L)
        timer.start(currentTimeMs = 0L)
        timer.update(currentTimeMs = 2500L)
        assertEquals(0.5f, timer.progress, 0.001f)
    }

    @Test
    fun `uses default 3000ms duration`() {
        val timer = HoldTimer()
        assertEquals(3000L, timer.durationMs)
    }
}
