package com.experimental.robot.domain.gesture

import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import kotlin.math.sqrt

internal object HandGeometry {

    private const val MIN_DISTANCE = 1e-4f

    fun distance(a: HandPoint, b: HandPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    fun reachRatio(hand: HandFrame, tip: Int, joint: Int): Float {
        val wrist = hand[L.WRIST]
        val jointDistance = distance(hand[joint], wrist)
        if (jointDistance <= MIN_DISTANCE) return 0f
        return distance(hand[tip], wrist) / jointDistance
    }

    /**
     * Distance from the thumb tip to the farther palm knuckle ([INDEX_MCP] or [PINKY_MCP]),
     * normalised by palm width. Distinguishes an abducted thumb (5-finger crouch) from a
     * thumb tucked across the palm or alongside the index base (4-finger rotate right).
     */
    fun thumbPalmSpreadRatio(hand: HandFrame): Float? {
        val indexMcp = hand[L.INDEX_MCP]
        val pinkyMcp = hand[L.PINKY_MCP]
        val palmWidth = distance(indexMcp, pinkyMcp)
        if (palmWidth <= MIN_DISTANCE) return null
        val tip = hand[L.THUMB_TIP]
        val spread = maxOf(distance(tip, indexMcp), distance(tip, pinkyMcp))
        return spread / palmWidth
    }
}
