package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.RobotAction

class HandGestureClassifier(
    private val config: GestureConfig = GestureConfig(),
    private val fingerDetector: FingerExtensionDetector = FingerExtensionDetector(config),
    private val confidenceScorer: GestureConfidenceScorer = GestureConfidenceScorer(config),
) : GestureClassifier {

    override fun classify(hand: HandFrame?): GestureResult {
        if (hand == null || !hand.isValid) return GestureResult()

        val fingers = fingerDetector.detect(hand)
        val action = GesturePattern.ALL.firstOrNull { it.matches(fingers) }?.action ?: RobotAction.IDLE

        return GestureResult(
            action = action,
            fingers = fingers,
            handDetected = true,
            confidence = confidenceScorer.score(hand, action),
        )
    }
}
