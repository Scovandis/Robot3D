package com.experimental.robot.domain.command

class SlewRateLimiter(
    private val risePerSecond: Float = 2.5f,
    private val fallPerSecond: Float = 6f,
) {

    var value: Float = 0f
        private set

    fun advance(target: Float, deltaSeconds: Float): Float {
        val dt = deltaSeconds.coerceIn(0f, 0.1f)
        val limit = if (target > value) risePerSecond * dt else fallPerSecond * dt
        val delta = target - value
        value = if (delta > 0f) {
            (value + minOf(delta, limit))
        } else {
            (value + maxOf(delta, -limit))
        }
        return value
    }

    fun forceZero() {
        value = 0f
    }
}
