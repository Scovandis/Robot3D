package com.experimental.robot.hand

import com.experimental.robot.data.hand.HandRoi
import com.experimental.robot.data.hand.Letterbox
import com.experimental.robot.data.hand.Palm
import com.experimental.robot.data.hand.PalmDecoder
import com.experimental.robot.domain.model.HandPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HandRoiTest {

    private fun near(expected: Float, actual: Float, tolerance: Float = 1e-3f) =
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected but was $actual")

    @Test
    fun detektor_telapak_punya_2016_anchor_seperti_mediapipe() {
        assertEquals(2016, PalmDecoder().anchorCount)
    }

    @Test
    fun telapak_terkuat_didekode_di_anchor_nya_dan_skor_lemah_diabaikan() {
        val decoder = PalmDecoder()
        val anchors = PalmDecoder.buildAnchors(192)
        val boxes = FloatArray(2016 * 18)
        val scores = FloatArray(2016) { -10f }
        assertNull(decoder.decodeBest(boxes, scores))

        val index = 100
        scores[index] = 5f
        boxes[index * 18 + 2] = 48f // width: a quarter of the input
        boxes[index * 18 + 3] = 48f
        val palm = assertNotNull(decoder.decodeBest(boxes, scores))
        near(anchors[index * 2], palm.centerX)
        near(anchors[index * 2 + 1], palm.centerY)
        near(0.25f, palm.width)
    }

    @Test
    fun letterbox_mengembalikan_titik_ke_piksel_gambar_asli() {
        val box = Letterbox(width = 640, height = 480, inputSize = 192)
        // The 480-high image sits in the middle of a 640 square: 80 px bars above and below.
        val corner = box.toImage(HandPoint(0f, 80f / 640f))
        near(0f, corner.x)
        near(0f, corner.y, 0.01f)
    }

    @Test
    fun rotasi_tegak_nol_saat_jari_ke_atas_dan_90_derajat_saat_ke_kanan() {
        val wrist = HandPoint(100f, 100f)
        near(0f, HandRoi.uprightRotation(wrist, HandPoint(100f, 50f)))
        near((PI / 2).toFloat(), HandRoi.uprightRotation(wrist, HandPoint(150f, 100f)))
    }

    @Test
    fun area_potong_bergeser_ke_arah_jari() {
        // Palm 40 px tall pointing right: the crop moves half its height towards the fingers (to the right).
        val palm = Palm(
            score = 1f, centerX = 200f, centerY = 100f, width = 40f, height = 40f,
            keypoints = listOf(HandPoint(180f, 100f), HandPoint(0f, 0f), HandPoint(220f, 100f)) +
                List(4) { HandPoint(0f, 0f) },
        )
        val roi = HandRoi.fromPalm(palm)
        near(220f, roi.centerX)
        near(100f, roi.centerY)
        near(104f, roi.size)
        // "Up" in the crop is "right" in the image.
        val top = roi.toImage(0.5f, 0f)
        near(220f + 52f, top.x)
        near(100f, top.y)
    }

    @Test
    fun matriks_warp_sama_dengan_pemetaan_titik() {
        val roi = HandRoi(centerX = 300f, centerY = 200f, size = 150f, rotation = 0.7f)
        val m = roi.cropToImageMatrix(224)
        for ((u, v) in listOf(0f to 0f, 224f to 0f, 112f to 112f, 30f to 190f)) {
            val expected = roi.toImage(u / 224f, v / 224f)
            near(expected.x, (m[0] * u + m[1] * v + m[2]).toFloat(), 0.01f)
            near(expected.y, (m[3] * u + m[4] * v + m[5]).toFloat(), 0.01f)
        }
    }
}
