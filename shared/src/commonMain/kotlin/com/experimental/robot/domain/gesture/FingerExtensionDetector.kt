package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import kotlin.math.sqrt

class FingerExtensionDetector(private val config: GestureConfig = GestureConfig()) {

    fun detect(hand: HandFrame): FingerState {
        if (!hand.isValid) return FingerState.NONE
        val wrist = hand[L.WRIST]
        return FingerState(
            thumb = isThumbExtended(hand, wrist),
            index = isFingerExtended(hand, wrist, L.INDEX_TIP, L.INDEX_PIP),
            middle = isFingerExtended(hand, wrist, L.MIDDLE_TIP, L.MIDDLE_PIP),
            ring = isFingerExtended(hand, wrist, L.RING_TIP, L.RING_PIP),
            pinky = isFingerExtended(hand, wrist, L.PINKY_TIP, L.PINKY_PIP),
        )
    }

    private fun isFingerExtended(hand: HandFrame, wrist: HandPoint, tip: Int, pip: Int): Boolean =
        distance(hand[tip], wrist) > distance(hand[pip], wrist) * config.fingerExtensionRatio

    private fun isThumbExtended(hand: HandFrame, wrist: HandPoint): Boolean {
        val tipDistance = distance(hand[L.THUMB_TIP], wrist)
        val ipDistance = distance(hand[L.THUMB_IP], wrist)
        return tipDistance > ipDistance * config.thumbExtensionRatio
    }

    private fun distance(a: HandPoint, b: HandPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }
}
