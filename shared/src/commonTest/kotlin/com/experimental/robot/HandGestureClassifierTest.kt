package com.experimental.robot

import com.experimental.robot.domain.gesture.HandGestureClassifier
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.RobotAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class HandBuilder(
    private val wristX: Float = 0.5f,
    private val wristY: Float = 0.5f,
) {
    private val points = MutableList(L.TOTAL) { HandPoint(wristX, wristY) }

    init {
        points[L.WRIST] = HandPoint(wristX, wristY)
        thumb(extended = false)
    }

    fun finger(mcp: Int, pip: Int, tip: Int, extended: Boolean, offsetX: Float = 0f) = apply {
        val x = wristX + offsetX
        points[mcp] = HandPoint(x, wristY - 0.10f)
        if (extended) {
            points[pip] = HandPoint(x, wristY - 0.16f)
            points[tip] = HandPoint(x, wristY - 0.26f)
        } else {
            points[pip] = HandPoint(x, wristY - 0.16f)
            points[tip] = HandPoint(x, wristY - 0.08f)
        }
    }

    fun thumb(extended: Boolean) = apply {
        points[L.THUMB_IP] = HandPoint(wristX + 0.08f, wristY - 0.02f)
        points[L.THUMB_TIP] = if (extended) {
            HandPoint(wristX + 0.20f, wristY - 0.02f)
        } else {
            HandPoint(wristX + 0.04f, wristY - 0.01f)
        }
    }

    fun build() = HandFrame(landmarks = points.toList())
}

private fun handWithFingers(
    index: Boolean,
    middle: Boolean,
    ring: Boolean,
    pinky: Boolean,
    thumb: Boolean,
): HandFrame = HandBuilder()
    .finger(L.INDEX_MCP, L.INDEX_PIP, L.INDEX_TIP, extended = index, offsetX = -0.06f)
    .finger(L.MIDDLE_MCP, L.MIDDLE_PIP, L.MIDDLE_TIP, extended = middle, offsetX = -0.02f)
    .finger(L.RING_MCP, L.RING_PIP, L.RING_TIP, extended = ring, offsetX = 0.02f)
    .finger(L.PINKY_MCP, L.PINKY_PIP, L.PINKY_TIP, extended = pinky, offsetX = 0.06f)
    .thumb(extended = thumb)
    .build()

class HandGestureClassifierTest {

    private val classifier = HandGestureClassifier()

    @Test
    fun kepalan_tangan_menghasilkan_idle() {
        val hand = handWithFingers(index = false, middle = false, ring = false, pinky = false, thumb = false)
        assertEquals(RobotAction.IDLE, classifier.classify(hand).action)
    }

    @Test
    fun satu_jari_telunjuk_menghasilkan_maju() {
        val hand = handWithFingers(index = true, middle = false, ring = false, pinky = false, thumb = false)
        val result = classifier.classify(hand)
        assertEquals(RobotAction.MOVE_FORWARD, result.action)
        assertEquals(1, result.fingers.extendedCount)
    }

    @Test
    fun dua_jari_telunjuk_tengah_menghasilkan_mundur() {
        val hand = handWithFingers(index = true, middle = true, ring = false, pinky = false, thumb = false)
        assertEquals(RobotAction.MOVE_BACKWARD, classifier.classify(hand).action)
    }

    @Test
    fun tiga_jari_menghasilkan_putar_kiri() {
        val hand = handWithFingers(index = true, middle = true, ring = true, pinky = false, thumb = false)
        assertEquals(RobotAction.ROTATE_LEFT, classifier.classify(hand).action)
    }

    @Test
    fun satu_dua_tiga_jari_tetap_terbaca_walau_jempol_ikut_terbaca_terbuka() {
        val maju = handWithFingers(index = true, middle = false, ring = false, pinky = false, thumb = true)
        val mundur = handWithFingers(index = true, middle = true, ring = false, pinky = false, thumb = true)
        val putarKiri = handWithFingers(index = true, middle = true, ring = true, pinky = false, thumb = true)

        assertEquals(RobotAction.MOVE_FORWARD, classifier.classify(maju).action)
        assertEquals(RobotAction.MOVE_BACKWARD, classifier.classify(mundur).action)
        assertEquals(RobotAction.ROTATE_LEFT, classifier.classify(putarKiri).action)
    }

    @Test
    fun empat_jari_tanpa_jempol_menghasilkan_putar_kanan() {
        val hand = handWithFingers(index = true, middle = true, ring = true, pinky = true, thumb = false)
        assertEquals(RobotAction.ROTATE_RIGHT, classifier.classify(hand).action)
    }

    @Test
    fun lima_jari_termasuk_jempol_menghasilkan_jongkok() {
        val hand = handWithFingers(index = true, middle = true, ring = true, pinky = true, thumb = true)
        assertEquals(RobotAction.CROUCH, classifier.classify(hand).action)
    }

    @Test
    fun kombinasi_jari_yang_tidak_dikenal_jatuh_ke_idle() {
        val hand = handWithFingers(index = true, middle = false, ring = true, pinky = false, thumb = false)
        assertEquals(RobotAction.IDLE, classifier.classify(hand).action)
    }

    @Test
    fun kepalan_dengan_jempol_terentang_tetap_idle() {
        val hand = handWithFingers(index = false, middle = false, ring = false, pinky = false, thumb = true)
        assertEquals(RobotAction.IDLE, classifier.classify(hand).action)
    }

    @Test
    fun landmark_tidak_lengkap_diabaikan() {
        val partial = HandFrame(landmarks = listOf(HandPoint(0.5f, 0.5f)))
        val result = classifier.classify(partial)
        assertEquals(RobotAction.IDLE, result.action)
        assertTrue(!result.handDetected)
    }

    @Test
    fun frame_null_diabaikan() {
        assertEquals(RobotAction.IDLE, classifier.classify(null).action)
    }

    @Test
    fun tangan_miring_ke_samping_tetap_terbaca_sesuai_jumlah_jari() {
        val upright = handWithFingers(index = true, middle = true, ring = false, pinky = false, thumb = false)

        val sideways = upright.rotatedAroundWrist(degrees = 90f)
        val result = classifier.classify(sideways)

        assertEquals(RobotAction.MOVE_BACKWARD, result.action)
        assertTrue(result.confidence >= 0.85f, "keyakinan ${result.confidence}")
    }

    @Test
    fun tangan_jauh_dari_kamera_tetap_terkunci() {
        val near = handWithFingers(index = true, middle = false, ring = false, pinky = false, thumb = false)

        val far = near.scaledAroundWrist(factor = 0.35f)
        val result = classifier.classify(far)

        assertEquals(RobotAction.MOVE_FORWARD, result.action)
        assertTrue(result.confidence >= 0.85f, "keyakinan ${result.confidence}")
    }
}

private fun HandFrame.transformedAroundWrist(transform: (dx: Float, dy: Float) -> Pair<Float, Float>): HandFrame {
    val wrist = landmarks[L.WRIST]
    return copy(
        landmarks = landmarks.map { point ->
            val (dx, dy) = transform(point.x - wrist.x, point.y - wrist.y)
            HandPoint(wrist.x + dx, wrist.y + dy, point.z)
        },
    )
}

private fun HandFrame.rotatedAroundWrist(degrees: Float): HandFrame {
    val radians = degrees * kotlin.math.PI.toFloat() / 180f
    val cos = kotlin.math.cos(radians)
    val sin = kotlin.math.sin(radians)
    return transformedAroundWrist { dx, dy -> (dx * cos - dy * sin) to (dx * sin + dy * cos) }
}

private fun HandFrame.scaledAroundWrist(factor: Float): HandFrame =
    transformedAroundWrist { dx, dy -> (dx * factor) to (dy * factor) }
