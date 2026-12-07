package com.experimental.robot.hand

import com.experimental.robot.data.hand.OpenCvHandTracker
import com.experimental.robot.domain.gesture.FingerExtensionDetector
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.Handedness
import java.io.File
import kotlin.math.hypot
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.bytedeco.opencv.global.opencv_core.CV_8UC3
import org.bytedeco.opencv.global.opencv_core.flip
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.Scalar

/**
 * Runs the real models on MediaPipe's own test photos and compares with the landmarks MediaPipe
 * publishes for them (mediapipe-assets, Apache 2.0).
 */
class OpenCvHandTrackerTest {

    private val tracker = OpenCvHandTracker.load()

    @AfterTest
    fun close() = tracker.close()

    private fun resourceFile(name: String) = File(javaClass.getResource("/hands/$name")!!.toURI())

    private fun expectedLandmarks(name: String): List<HandPoint> {
        val text = resourceFile(name).readText().substringAfter("landmarks {").substringBefore("world_landmarks")
        val number = "(-?[0-9.]+(?:e-?[0-9]+)?)"
        return Regex("""x: $number\s+y: $number\s+z: $number""").findAll(text)
            .map { HandPoint(it.groupValues[1].toFloat(), it.groupValues[2].toFloat(), it.groupValues[3].toFloat()) }
            .take(21).toList()
    }

    private fun detect(image: String): HandFrame? {
        tracker.reset()
        return tracker.track(imread(resourceFile(image).absolutePath), timestampMs = 0L)
    }

    private fun meanError(actual: HandFrame, expected: List<HandPoint>): Float =
        actual.landmarks.zip(expected).map { (a, e) -> hypot(a.x - e.x, a.y - e.y) }.average().toFloat()

    @Test
    fun titik_tangan_sama_dengan_hasil_resmi_mediapipe() {
        for (photo in listOf("thumb_up", "pointing_up", "victory", "fist", "pointing_up_rotated")) {
            val hand = assertNotNull(detect("$photo.jpg"), "no hand found in $photo")
            val error = meanError(hand, expectedLandmarks("${photo}_landmarks.pbtxt"))
            println("$photo: mean landmark error ${"%.4f".format(error)}, presence ${hand.confidence}")
            assertTrue(error < MAX_MEAN_ERROR, "$photo: landmarks are off by $error of the frame on average")
            val label = resourceFile("${photo}_landmarks.pbtxt").readText().substringAfter("label: \"").substringBefore('"')
            assertEquals(label.uppercase(), hand.handedness.name, "$photo handedness")
        }
    }

    @Test
    fun jumlah_jari_terbaca_benar_untuk_gestur_robot() {
        val fingers = FingerExtensionDetector()
        assertTrue(fingers.detect(assertNotNull(detect("fist.jpg"))).extendedCount == 0, "fist")
        assertTrue(fingers.detect(assertNotNull(detect("pointing_up.jpg"))).extendedCount == 1, "one finger")
        assertTrue(fingers.detect(assertNotNull(detect("victory.jpg"))).extendedCount == 2, "two fingers")
    }

    @Test
    fun foto_dicerminkan_terbaca_sebagai_tangan_kiri() {
        val mirrored = Mat()
        flip(imread(resourceFile("victory.jpg").absolutePath), mirrored, 1)
        tracker.reset()
        assertEquals(Handedness.LEFT, assertNotNull(tracker.track(mirrored, 0L)).handedness)
    }

    @Test
    fun frame_tanpa_tangan_tidak_menghasilkan_tangan() {
        val blank = Mat(480, 640, CV_8UC3, Scalar(128.0, 128.0, 128.0, 0.0))
        assertNull(tracker.track(blank, timestampMs = 0L))
    }

    @Test
    fun frame_berikutnya_dilacak_tanpa_kehilangan_tangan() {
        val image = imread(resourceFile("victory.jpg").absolutePath)
        tracker.reset()
        val first = assertNotNull(tracker.track(image, 0L))
        // Second call reuses the crop from the first frame's landmarks instead of the palm detector.
        val second = assertNotNull(tracker.track(image, 33L))
        val drift = meanError(second, first.landmarks)
        assertTrue(drift < 0.01f, "tracking drifted by $drift")
    }

    private companion object {
        /** 2% of the frame: a few pixels on these photos, well under one finger's width. */
        const val MAX_MEAN_ERROR = 0.02f
    }
}
