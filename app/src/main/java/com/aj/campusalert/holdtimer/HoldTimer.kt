package com.aj.campusalert.holdtimer

enum class HoldTimerState { Idle, Holding, Completed, Cancelled }

class HoldTimer(
    val durationMs: Long = 3000L,
    val onComplete: () -> Unit = {},
) {
    var progress: Float = 0f
        private set
    var state: HoldTimerState = HoldTimerState.Idle
        private set
    var startTimeMs: Long = 0L
        private set

    fun start(currentTimeMs: Long) {
        startTimeMs = currentTimeMs
        state = HoldTimerState.Holding
        progress = 0f
    }

    fun update(currentTimeMs: Long) {
        if (state != HoldTimerState.Holding) return
        val elapsed = currentTimeMs - startTimeMs
        progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
        if (progress >= 1f) {
            state = HoldTimerState.Completed
            onComplete()
        }
    }

    fun cancel() {
        if (state == HoldTimerState.Completed) return
        if (state == HoldTimerState.Idle) return
        state = HoldTimerState.Cancelled
        progress = 0f
    }

    fun reset() {
        state = HoldTimerState.Idle
        progress = 0f
        startTimeMs = 0L
    }
}
