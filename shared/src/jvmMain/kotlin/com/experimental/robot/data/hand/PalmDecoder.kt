package com.experimental.robot.data.hand

import com.experimental.robot.domain.model.HandPoint
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * A detected palm. Coordinates are in whatever space the decoder or [mapped] put them in:
 * 0..1 of the model input straight out of [PalmDecoder], image pixels after [Letterbox.toImage].
 * [keypoints] are MediaPipe's 7 palm points: 0 = wrist, 2 = middle-finger base.
 */
data class Palm(
    val score: Float,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val keypoints: List<HandPoint>,
) {
    fun mapped(transform: (HandPoint) -> HandPoint, scale: Float): Palm {
        val center = transform(HandPoint(centerX, centerY))
        return copy(
            centerX = center.x,
            centerY = center.y,
            width = width * scale,
            height = height * scale,
            keypoints = keypoints.map(transform),
        )
    }
}

/**
 * Fits an image of [width] x [height] into the palm model's square input without stretching,
 * centring it on black bars like MediaPipe does.
 */
data class Letterbox(val width: Int, val height: Int, val inputSize: Int) {
    val side: Int = max(width, height)
    val padX: Float = (side - width) / 2f
    val padY: Float = (side - height) / 2f

    /** Image pixel for a point given as 0..1 of the model input. */
    fun toImage(point: HandPoint) = HandPoint(point.x * side - padX, point.y * side - padY)

    /** Maps the decoder's 0..1 palm to image pixels. */
    fun toImage(palm: Palm): Palm = palm.mapped(::toImage, side.toFloat())

    /** Model-input pixel -> image pixel, as the 2x3 matrix warpAffine takes with WARP_INVERSE_MAP. */
    fun inputToImageMatrix(): DoubleArray {
        val k = side.toDouble() / inputSize
        return doubleArrayOf(k, 0.0, -padX.toDouble(), 0.0, k, -padY.toDouble())
    }
}

/**
 * Decodes MediaPipe's palm detector (palm_detection 192x192): 2016 SSD anchors, each with a box,
 * 7 keypoints and a logit score. Keeps only the strongest palm, blended with the boxes that overlap it
 * (MediaPipe's weighted NMS) so its position does not jitter between neighbouring anchors.
 */
class PalmDecoder(private val inputSize: Int = INPUT_SIZE) {

    private val anchors: FloatArray = buildAnchors(inputSize)

    val anchorCount: Int get() = anchors.size / 2

    /** [boxes] is the model's [anchorCount x 18] output, [scores] its [anchorCount] logits. */
    fun decodeBest(boxes: FloatArray, scores: FloatArray, minScore: Float = MIN_SCORE): Palm? {
        require(boxes.size == anchorCount * VALUES_PER_ANCHOR && scores.size == anchorCount) {
            "unexpected palm output sizes ${boxes.size} / ${scores.size}"
        }
        val candidates = (0 until anchorCount)
            .map { it to sigmoid(scores[it]) }
            .filter { it.second >= minScore }
        val best = candidates.maxByOrNull { it.second } ?: return null
        val bestPalm = decode(boxes, best.first, best.second)

        val overlapping = candidates
            .map { (index, score) -> decode(boxes, index, score) }
            .filter { iou(it, bestPalm) >= BLEND_IOU }
        return blend(overlapping, best.second)
    }

    private fun decode(boxes: FloatArray, index: Int, score: Float): Palm {
        val base = index * VALUES_PER_ANCHOR
        val ax = anchors[index * 2]
        val ay = anchors[index * 2 + 1]
        val keypoints = (0 until KEYPOINTS).map { k ->
            HandPoint(
                x = boxes[base + 4 + k * 2] / inputSize + ax,
                y = boxes[base + 5 + k * 2] / inputSize + ay,
            )
        }
        return Palm(
            score = score,
            centerX = boxes[base] / inputSize + ax,
            centerY = boxes[base + 1] / inputSize + ay,
            width = boxes[base + 2] / inputSize,
            height = boxes[base + 3] / inputSize,
            keypoints = keypoints,
        )
    }

    private fun blend(palms: List<Palm>, score: Float): Palm {
        val total = palms.sumOf { it.score.toDouble() }.toFloat()
        fun avg(value: (Palm) -> Float) = palms.sumOf { (value(it) * it.score).toDouble() }.toFloat() / total
        return Palm(
            score = score,
            centerX = avg { it.centerX },
            centerY = avg { it.centerY },
            width = avg { it.width },
            height = avg { it.height },
            keypoints = (0 until KEYPOINTS).map { k ->
                HandPoint(avg { it.keypoints[k].x }, avg { it.keypoints[k].y })
            },
        )
    }

    companion object {
        const val INPUT_SIZE = 192
        const val MIN_SCORE = 0.5f
        private const val VALUES_PER_ANCHOR = 18
        private const val KEYPOINTS = 7
        private const val BLEND_IOU = 0.3f

        /** MediaPipe palm SSD anchors: stride 8 with 2 anchors per cell, stride 16 with 6; centres only. */
        fun buildAnchors(inputSize: Int): FloatArray {
            val centres = ArrayList<Float>()
            for ((stride, perCell) in listOf(8 to 2, 16 to 6)) {
                val cells = inputSize / stride
                for (y in 0 until cells) for (x in 0 until cells) repeat(perCell) {
                    centres += (x + 0.5f) / cells
                    centres += (y + 0.5f) / cells
                }
            }
            return centres.toFloatArray()
        }

        private fun sigmoid(logit: Float): Float = 1f / (1f + exp(-logit.coerceIn(-80f, 80f)))

        private fun iou(a: Palm, b: Palm): Float {
            val left = max(a.centerX - a.width / 2, b.centerX - b.width / 2)
            val right = min(a.centerX + a.width / 2, b.centerX + b.width / 2)
            val top = max(a.centerY - a.height / 2, b.centerY - b.height / 2)
            val bottom = min(a.centerY + a.height / 2, b.centerY + b.height / 2)
            val intersection = max(0f, right - left) * max(0f, bottom - top)
            val union = a.width * a.height + b.width * b.height - intersection
            return if (union <= 0f) 0f else intersection / union
        }
    }
}
