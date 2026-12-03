package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.RobotAction
import kotlin.math.sqrt

class GestureConfidenceScorer(
    private val gestureConfig: GestureConfig = GestureConfig(),
    private val config: ConfidenceConfig = ConfidenceConfig(),
) {

    fun score(hand: HandFrame?, action: RobotAction): Float {
        if (hand == null || !hand.isValid) return 0f

        val presence = if (hand.confidence > 0f) {
            hand.confidence.coerceIn(0f, 1f)
        } else {
            config.neutralPresence
        }

        val pattern = GesturePattern.of(action)
        val parts = buildList {
            pattern.thumb?.let { add(thumbClarity(hand, it)) }
            add(fingerClarity(hand, L.INDEX_TIP, L.INDEX_PIP, pattern.index))
            add(fingerClarity(hand, L.MIDDLE_TIP, L.MIDDLE_PIP, pattern.middle))
            add(fingerClarity(hand, L.RING_TIP, L.RING_PIP, pattern.ring))
            add(fingerClarity(hand, L.PINKY_TIP, L.PINKY_PIP, pattern.pinky))
        }

        return (presence * parts.min()).coerceIn(0f, 1f)
    }

    private fun fingerClarity(hand: HandFrame, tip: Int, pip: Int, open: Boolean): Float {
        val margin = reachRatio(hand, tip, pip) - gestureConfig.fingerExtensionRatio
        return ramp(if (open) margin else -margin, config.extensionSpan)
    }

    private fun thumbClarity(hand: HandFrame, open: Boolean): Float {
        val margin = reachRatio(hand, L.THUMB_TIP, L.THUMB_IP) - gestureConfig.thumbExtensionRatio
        return ramp(if (open) margin else -margin, config.thumbSpan)
    }

    private fun reachRatio(hand: HandFrame, tip: Int, joint: Int): Float {
        val wrist = hand[L.WRIST]
        val jointDistance = distance(hand[joint], wrist)
        if (jointDistance <= 0f) return 0f
        return distance(hand[tip], wrist) / jointDistance
    }

    private fun distance(a: HandPoint, b: HandPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun ramp(value: Float, span: Float): Float =
        if (span <= 0f) 0f else (value / span).coerceIn(0f, 1f)
}
