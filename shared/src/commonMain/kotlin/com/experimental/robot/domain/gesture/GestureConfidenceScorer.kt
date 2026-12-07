package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.RobotAction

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
        val margin = HandGeometry.reachRatio(hand, tip, pip) - gestureConfig.fingerExtensionRatio
        return ramp(if (open) margin else -margin, config.extensionSpan)
    }

    private fun thumbClarity(hand: HandFrame, open: Boolean): Float {
        val wristMargin = HandGeometry.reachRatio(hand, L.THUMB_TIP, L.THUMB_IP) - gestureConfig.thumbExtensionRatio
        val wristClarity = ramp(if (open) wristMargin else -wristMargin, config.thumbSpan)
        val palmSpread = HandGeometry.thumbPalmSpreadRatio(hand) ?: return wristClarity
        val spreadMargin = palmSpread - gestureConfig.thumbPalmSpreadRatio
        val spreadClarity = ramp(if (open) spreadMargin else -spreadMargin, config.thumbSpreadSpan)
        return if (open) minOf(wristClarity, spreadClarity) else maxOf(wristClarity, spreadClarity)
    }

    private fun ramp(value: Float, span: Float): Float =
        if (span <= 0f) 0f else (value / span).coerceIn(0f, 1f)
}
