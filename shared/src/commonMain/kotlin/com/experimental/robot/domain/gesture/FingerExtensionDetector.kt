package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L

class FingerExtensionDetector(private val config: GestureConfig = GestureConfig()) {

    fun detect(hand: HandFrame): FingerState {
        if (!hand.isValid) return FingerState.NONE
        return FingerState(
            thumb = isThumbExtended(hand),
            index = isFingerExtended(hand, L.INDEX_TIP, L.INDEX_PIP),
            middle = isFingerExtended(hand, L.MIDDLE_TIP, L.MIDDLE_PIP),
            ring = isFingerExtended(hand, L.RING_TIP, L.RING_PIP),
            pinky = isFingerExtended(hand, L.PINKY_TIP, L.PINKY_PIP),
        )
    }

    private fun isFingerExtended(hand: HandFrame, tip: Int, pip: Int): Boolean =
        HandGeometry.reachRatio(hand, tip, pip) > config.fingerExtensionRatio

    private fun isThumbExtended(hand: HandFrame): Boolean {
        if (HandGeometry.reachRatio(hand, L.THUMB_TIP, L.THUMB_IP) <= config.thumbExtensionRatio) {
            return false
        }
        val palmSpread = HandGeometry.thumbPalmSpreadRatio(hand) ?: return true
        return palmSpread > config.thumbPalmSpreadRatio
    }
}
