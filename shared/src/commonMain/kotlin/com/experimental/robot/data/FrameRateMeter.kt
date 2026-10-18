package com.experimental.robot.data

class FrameRateMeter(private val windowMs: Long = 500L) {

    private var count = 0
    private var windowStartMs = -1L

    var current: Int = 0
        private set

    fun tick(nowMs: Long): Int {
        if (windowStartMs < 0L) {
            windowStartMs = nowMs
            count = 0
        }
        count++

        val elapsed = nowMs - windowStartMs
        if (elapsed >= windowMs) {
            current = ((count * 1000L) / elapsed).toInt()
            count = 0
            windowStartMs = nowMs
        }
        return current
    }

    fun reset() {
        count = 0
        windowStartMs = -1L
        current = 0
    }
}
