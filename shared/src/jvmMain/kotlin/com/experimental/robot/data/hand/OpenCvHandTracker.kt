package com.experimental.robot.data.hand

import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.Handedness
import org.bytedeco.javacpp.FloatPointer
import org.bytedeco.javacpp.indexer.DoubleIndexer
import org.bytedeco.opencv.global.opencv_core.BORDER_CONSTANT
import org.bytedeco.opencv.global.opencv_core.CV_32F
import org.bytedeco.opencv.global.opencv_core.CV_64F
import org.bytedeco.opencv.global.opencv_dnn.readNetFromONNX
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2RGB
import org.bytedeco.opencv.global.opencv_imgproc.INTER_LINEAR
import org.bytedeco.opencv.global.opencv_imgproc.WARP_INVERSE_MAP
import org.bytedeco.opencv.global.opencv_imgproc.cvtColor
import org.bytedeco.opencv.global.opencv_imgproc.warpAffine
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.MatVector
import org.bytedeco.opencv.opencv_core.Scalar
import org.bytedeco.opencv.opencv_core.Size
import org.bytedeco.opencv.opencv_core.StringVector
import org.bytedeco.opencv.opencv_dnn.Net

/**
 * MediaPipe's two-stage hand tracker on desktop, run through OpenCV DNN with the ONNX exports of
 * MediaPipe's models (opencv_zoo, Apache 2.0): a palm detector finds a hand, then the landmark model
 * reads 21 points from a rotated crop around it. While a hand stays in view the next crop comes from the
 * last landmarks and the palm detector is skipped, as in MediaPipe.
 *
 * Not thread-safe: OpenCV nets keep per-call state, so use one instance from one thread.
 */
class OpenCvHandTracker private constructor(
    private val palmNet: Net,
    private val landmarkNet: Net,
) : AutoCloseable {

    private val palmDecoder = PalmDecoder()
    private val palmOutputs = palmNet.getUnconnectedOutLayersNames()
    private val landmarkOutputs = landmarkNet.getUnconnectedOutLayersNames()

    private val warped = Mat()
    private val rgb = Mat()
    private val floats = Mat()

    /** Crop for the next frame, from the hand found in the last one; null means run the palm detector. */
    private var trackedRoi: HandRoi? = null

    /** Finds one hand in a BGR frame. Landmarks come back as 0..1 of the frame, like MediaPipe's. */
    fun track(bgr: Mat, timestampMs: Long): HandFrame? {
        val tracked = trackedRoi?.let { landmarks(bgr, it) }
        val hand = tracked ?: detectPalm(bgr)?.let { landmarks(bgr, HandRoi.fromPalm(it)) }
        if (hand == null) {
            trackedRoi = null
            return null
        }
        trackedRoi = HandRoi.fromLandmarks(hand.pixels)

        val width = bgr.cols().toFloat()
        val height = bgr.rows().toFloat()
        return HandFrame(
            landmarks = hand.pixels.map { HandPoint(it.x / width, it.y / height, it.z / width) },
            handedness = hand.handedness,
            confidence = hand.presence,
            timestampMs = timestampMs,
        )
    }

    /** Forget the tracked hand, e.g. when the camera restarts. */
    fun reset() {
        trackedRoi = null
    }

    private fun detectPalm(bgr: Mat): Palm? {
        val letterbox = Letterbox(bgr.cols(), bgr.rows(), PalmDecoder.INPUT_SIZE)
        val input = nhwcInput(bgr, letterbox.inputToImageMatrix(), PalmDecoder.INPUT_SIZE)
        val outputs = run(palmNet, input, palmOutputs)
        // Identity = [1, 2016, 18] boxes and keypoints, Identity_1 = [1, 2016, 1] scores.
        val palm = palmDecoder.decodeBest(boxes = outputs.getValue("Identity"), scores = outputs.getValue("Identity_1"))
        return palm?.let(letterbox::toImage)
    }

    private fun landmarks(bgr: Mat, roi: HandRoi): TrackedHand? {
        val input = nhwcInput(bgr, roi.cropToImageMatrix(LANDMARK_INPUT_SIZE), LANDMARK_INPUT_SIZE)
        val outputs = run(landmarkNet, input, landmarkOutputs)
        // Identity = 21 x (x, y, z) in crop pixels, Identity_1 = hand presence, Identity_2 = handedness.
        val presence = outputs.getValue("Identity_1")[0]
        if (presence < MIN_PRESENCE) return null
        val raw = outputs.getValue("Identity")
        val pixels = List(LANDMARK_COUNT) { i ->
            val point = roi.toImage(raw[i * 3] / LANDMARK_INPUT_SIZE, raw[i * 3 + 1] / LANDMARK_INPUT_SIZE)
            point.copy(z = raw[i * 3 + 2] / LANDMARK_INPUT_SIZE * roi.size)
        }
        val handedness = if (outputs.getValue("Identity_2")[0] > 0.5f) Handedness.RIGHT else Handedness.LEFT
        return TrackedHand(pixels, presence, handedness)
    }

    /** Warps [bgr] into a size x size RGB crop scaled to 0..1, shaped as the [1, size, size, 3] tensor both models take. */
    private fun nhwcInput(bgr: Mat, inputToImage: DoubleArray, size: Int): Mat {
        val matrix = Mat(2, 3, CV_64F)
        matrix.createIndexer<DoubleIndexer>().use { indexer ->
            inputToImage.forEachIndexed { i, value -> indexer.put(i / 3L, i % 3L, value) }
        }
        warpAffine(bgr, warped, matrix, Size(size, size), INTER_LINEAR or WARP_INVERSE_MAP, BORDER_CONSTANT, Scalar(0.0))
        matrix.release()
        cvtColor(warped, rgb, COLOR_BGR2RGB)
        rgb.convertTo(floats, CV_32F, 1.0 / 255.0, 0.0)
        return floats.reshape(1, intArrayOf(1, size, size, 3))
    }

    private fun run(net: Net, input: Mat, names: StringVector): Map<String, FloatArray> {
        net.setInput(input)
        val outputs = MatVector()
        net.forward(outputs, names)
        val result = (0 until outputs.size()).associate { i ->
            val mat = outputs.get(i)
            val values = FloatArray(mat.total().toInt())
            FloatPointer(mat.data()).get(values)
            // BytePointer strings keep the C string's terminating NUL.
            names.get(i).string.trimEnd('\u0000') to values
        }
        outputs.close()
        input.release()
        return result
    }

    override fun close() {
        palmNet.close()
        landmarkNet.close()
        warped.release()
        rgb.release()
        floats.release()
    }

    private class TrackedHand(val pixels: List<HandPoint>, val presence: Float, val handedness: Handedness)

    companion object {
        private const val LANDMARK_INPUT_SIZE = 224
        private const val LANDMARK_COUNT = 21
        private const val MIN_PRESENCE = 0.5f

        private const val PALM_MODEL = "/models/palm_detection_mediapipe_2023feb.onnx"
        private const val LANDMARK_MODEL = "/models/handpose_estimation_mediapipe_2023feb.onnx"

        /** Loads both models from the app's resources; throws if either is missing or unreadable. */
        fun load(): OpenCvHandTracker = OpenCvHandTracker(
            palmNet = readNetFromONNX(readResource(PALM_MODEL)),
            landmarkNet = readNetFromONNX(readResource(LANDMARK_MODEL)),
        )

        private fun readResource(path: String): ByteArray =
            OpenCvHandTracker::class.java.getResourceAsStream(path)?.use { it.readBytes() }
                ?: error("model $path not found in the app resources")
    }
}
