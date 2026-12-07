package com.experimental.robot.data.hand

import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * The square crop of the camera image the landmark model looks at, in image pixels.
 * [rotation] (radians, clockwise on screen) turns the crop so the fingers point up inside it,
 * which is the orientation the landmark model was trained on.
 */
data class HandRoi(
    val centerX: Float,
    val centerY: Float,
    val size: Float,
    val rotation: Float,
) {
    /** Image pixel for a point given as 0..1 across and down the crop. */
    fun toImage(u: Float, v: Float): HandPoint {
        val localX = (u - 0.5f) * size
        val localY = (v - 0.5f) * size
        val c = cos(rotation)
        val s = sin(rotation)
        return HandPoint(centerX + c * localX - s * localY, centerY + s * localX + c * localY)
    }

    /** Crop pixel (0..[outputSize]) -> image pixel, as the 2x3 matrix warpAffine takes with WARP_INVERSE_MAP. */
    fun cropToImageMatrix(outputSize: Int): DoubleArray {
        val k = size.toDouble() / outputSize
        val c = cos(rotation.toDouble())
        val s = sin(rotation.toDouble())
        val half = size / 2.0
        return doubleArrayOf(
            k * c, -k * s, centerX - half * (c - s),
            k * s, k * c, centerY - half * (s + c),
        )
    }

    companion object {
        // MediaPipe hand_landmark_tracking: palm box -> hand crop, and last landmarks -> next crop.
        private const val PALM_SHIFT_Y = -0.5f
        private const val PALM_SCALE = 2.6f
        private const val LANDMARK_SHIFT_Y = -0.1f
        private const val LANDMARK_SCALE = 2.0f

        /** Landmarks MediaPipe uses to frame the hand: wrist plus the two lowest joints of each finger. */
        private val FRAMING_POINTS = listOf(
            L.WRIST, L.THUMB_CMC, L.THUMB_MCP, L.THUMB_IP,
            L.INDEX_MCP, L.INDEX_PIP, L.MIDDLE_MCP, L.MIDDLE_PIP,
            L.RING_MCP, L.RING_PIP, L.PINKY_MCP, L.PINKY_PIP,
        )

        /** Crop for a palm found by the detector; [palm] must be in image pixels. */
        fun fromPalm(palm: Palm): HandRoi {
            val rotation = uprightRotation(palm.keypoints[0], palm.keypoints[2])
            return transformed(palm.centerX, palm.centerY, palm.width, palm.height, rotation, PALM_SHIFT_Y, PALM_SCALE)
        }

        /** Crop for the next frame from this frame's 21 landmarks (image pixels), so the detector can be skipped. */
        fun fromLandmarks(points: List<HandPoint>): HandRoi {
            val wrist = points[L.WRIST]
            val middle = points[L.MIDDLE_MCP]
            val towardsFingers = HandPoint(
                x = ((points[L.INDEX_MCP].x + points[L.RING_MCP].x) / 2 + middle.x) / 2,
                y = ((points[L.INDEX_MCP].y + points[L.RING_MCP].y) / 2 + middle.y) / 2,
            )
            val rotation = uprightRotation(wrist, towardsFingers)

            val framing = FRAMING_POINTS.map { points[it] }
            val axisCenterX = (framing.minOf { it.x } + framing.maxOf { it.x }) / 2
            val axisCenterY = (framing.minOf { it.y } + framing.maxOf { it.y }) / 2
            // Measure the hand in its own upright frame, then turn that box's centre back into the image.
            val c = cos(rotation)
            val s = sin(rotation)
            val upright = framing.map {
                val dx = it.x - axisCenterX
                val dy = it.y - axisCenterY
                HandPoint(c * dx + s * dy, -s * dx + c * dy)
            }
            val minX = upright.minOf { it.x }
            val maxX = upright.maxOf { it.x }
            val minY = upright.minOf { it.y }
            val maxY = upright.maxOf { it.y }
            val midX = (minX + maxX) / 2
            val midY = (minY + maxY) / 2
            return transformed(
                centerX = axisCenterX + c * midX - s * midY,
                centerY = axisCenterY + s * midX + c * midY,
                width = maxX - minX,
                height = maxY - minY,
                rotation = rotation,
                shiftY = LANDMARK_SHIFT_Y,
                scale = LANDMARK_SCALE,
            )
        }

        /** Rotation that makes the line [from] -> [to] point straight up, wrapped to -PI..PI. */
        internal fun uprightRotation(from: HandPoint, to: HandPoint): Float {
            val radians = PI / 2 - atan2(-(to.y - from.y).toDouble(), (to.x - from.x).toDouble())
            return (radians - 2 * PI * floor((radians + PI) / (2 * PI))).toFloat()
        }

        private fun transformed(
            centerX: Float,
            centerY: Float,
            width: Float,
            height: Float,
            rotation: Float,
            shiftY: Float,
            scale: Float,
        ): HandRoi {
            // Shift along the crop's own "up", then make it a square around the longer side.
            val offset = shiftY * height
            return HandRoi(
                centerX = centerX - sin(rotation) * offset,
                centerY = centerY + cos(rotation) * offset,
                size = max(width, height) * scale,
                rotation = rotation,
            )
        }
    }
}
