package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.RobotAction

data class GestureResult(
    val action: RobotAction = RobotAction.IDLE,
    val fingers: FingerState = FingerState.NONE,
    val handDetected: Boolean = false,
    val confidence: Float = 0f,
)

interface GestureClassifier {
    fun classify(hand: HandFrame?): GestureResult
}
