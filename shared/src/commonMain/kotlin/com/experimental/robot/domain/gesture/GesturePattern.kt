package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.RobotAction

internal data class GesturePattern(
    val action: RobotAction,
    val thumb: Boolean?,
    val index: Boolean,
    val middle: Boolean,
    val ring: Boolean,
    val pinky: Boolean,
) {
    fun matches(fingers: FingerState): Boolean =
        (thumb == null || fingers.thumb == thumb) &&
            fingers.index == index &&
            fingers.middle == middle &&
            fingers.ring == ring &&
            fingers.pinky == pinky

    companion object {
        val ALL: List<GesturePattern> = listOf(
            GesturePattern(RobotAction.CROUCH, thumb = true, index = true, middle = true, ring = true, pinky = true),
            GesturePattern(RobotAction.ROTATE_RIGHT, thumb = false, index = true, middle = true, ring = true, pinky = true),
            GesturePattern(RobotAction.ROTATE_LEFT, thumb = null, index = true, middle = true, ring = true, pinky = false),
            GesturePattern(RobotAction.MOVE_BACKWARD, thumb = null, index = true, middle = true, ring = false, pinky = false),
            GesturePattern(RobotAction.MOVE_FORWARD, thumb = null, index = true, middle = false, ring = false, pinky = false),
            GesturePattern(RobotAction.IDLE, thumb = null, index = false, middle = false, ring = false, pinky = false),
        )

        fun of(action: RobotAction): GesturePattern = ALL.first { it.action == action }
    }
}
