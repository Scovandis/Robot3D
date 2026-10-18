package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.FingerState

class EmergencyGestureDetector(private val holdMs: Long = 1_000L) {

    private var heldSinceMs: Long? = null

    var progress: Float = 0f
        private set

    fun update(fingers: FingerState, handDetected: Boolean, nowMs: Long): Boolean {
        val posed = handDetected && fingers.thumb && fingers.extendedCount == 0
        if (!posed) {
            reset()
            return false
        }

        val since = heldSinceMs ?: nowMs.also { heldSinceMs = it }
        val heldMs = nowMs - since
        progress = (heldMs.toFloat() / holdMs).coerceIn(0f, 1f)
        return heldMs >= holdMs
    }

    fun reset() {
        heldSinceMs = null
        progress = 0f
    }
}
