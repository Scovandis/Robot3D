package com.experimental.robot

import com.experimental.robot.domain.gesture.ConfidenceConfig
import com.experimental.robot.domain.gesture.ConfidenceTier
import com.experimental.robot.domain.gesture.GestureConfidenceScorer
import com.experimental.robot.domain.gesture.GestureConfig
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.RobotAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class Hand(wristY: Float = 0.4f, wristX: Float = 0.5f) {
    private val points = MutableList(L.TOTAL) { HandPoint(wristX, wristY) }
    private val thumbRatio = GestureConfig().thumbExtensionRatio

    init {
        points[L.WRIST] = HandPoint(wristX, wristY)
        points[L.INDEX_MCP] = HandPoint(wristX - 0.06f, wristY - 0.10f)
        points[L.PINKY_MCP] = HandPoint(wristX + 0.06f, wristY - 0.10f)
        thumb(margin = -0.08f)
    }

    fun finger(pip: Int, tip: Int, margin: Float, offsetX: Float = 0f) = apply {
        val x = points[L.WRIST].x + offsetX
        val pipY = points[L.WRIST].y - 0.16f
        points[pip] = HandPoint(x, pipY)
        points[tip] = HandPoint(x, pipY - 0.015f - margin)
    }

    fun longFingers(margin: Float) = apply {
        finger(L.INDEX_PIP, L.INDEX_TIP, margin, offsetX = -0.06f)
        finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin, offsetX = -0.02f)
        finger(L.RING_PIP, L.RING_TIP, margin, offsetX = 0.02f)
        finger(L.PINKY_PIP, L.PINKY_TIP, margin, offsetX = 0.06f)
    }

    fun thumb(margin: Float) = apply {
        val wrist = points[L.WRIST]
        val ipDistance = 0.08f
        points[L.THUMB_IP] = HandPoint(wrist.x + ipDistance, wrist.y)
        points[L.THUMB_TIP] = HandPoint(wrist.x + ipDistance * thumbRatio + margin, wrist.y)
    }

    fun build(confidence: Float = 0f) = HandFrame(landmarks = points.toList(), confidence = confidence)
}

class GestureConfidenceScorerTest {

    private val gestureConfig = GestureConfig()
    private val config = ConfidenceConfig()
    private val scorer = GestureConfidenceScorer(gestureConfig, config)

    @Test
    fun tangan_kosong_tidak_punya_keyakinan() {
        assertEquals(0f, scorer.score(null, RobotAction.MOVE_FORWARD))
        assertEquals(0f, scorer.score(HandFrame.EMPTY, RobotAction.MOVE_FORWARD))
    }

    @Test
    fun satu_jari_telunjuk_tegas_menghasilkan_keyakinan_tinggi_untuk_maju() {
        val hand = Hand()
            .finger(L.INDEX_PIP, L.INDEX_TIP, margin = 0.08f, offsetX = -0.06f)
            .finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin = -0.08f, offsetX = -0.02f)
            .finger(L.RING_PIP, L.RING_TIP, margin = -0.08f, offsetX = 0.02f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = -0.08f, offsetX = 0.06f)
            .build()

        val score = scorer.score(hand, RobotAction.MOVE_FORWARD)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor $score")
    }

    @Test
    fun dua_jari_tegas_menghasilkan_keyakinan_tinggi_untuk_mundur() {
        val hand = Hand()
            .finger(L.INDEX_PIP, L.INDEX_TIP, margin = 0.08f, offsetX = -0.06f)
            .finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin = 0.08f, offsetX = -0.02f)
            .finger(L.RING_PIP, L.RING_TIP, margin = -0.08f, offsetX = 0.02f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = -0.08f, offsetX = 0.06f)
            .build()

        val score = scorer.score(hand, RobotAction.MOVE_BACKWARD)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor $score")
    }

    @Test
    fun kepalan_tegas_menghasilkan_keyakinan_tinggi_untuk_idle() {
        val hand = Hand().longFingers(margin = -0.08f).build()

        val score = scorer.score(hand, RobotAction.IDLE)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor $score")
    }

    @Test
    fun lima_jari_termasuk_jempol_tegas_menghasilkan_keyakinan_tinggi_untuk_jongkok() {
        val hand = Hand().longFingers(margin = 0.08f).thumb(margin = 0.08f).build()

        val score = scorer.score(hand, RobotAction.CROUCH)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor $score")
    }

    @Test
    fun jempol_tepat_di_ambang_ekstensi_membuat_jongkok_tidak_yakin() {
        val hand = Hand().longFingers(margin = 0.08f).thumb(margin = 0.001f).build()

        val score = scorer.score(hand, RobotAction.CROUCH)

        assertTrue(score < config.unknownCeiling, "jempol di perbatasan harus UNKNOWN, dapat $score")
    }

    @Test
    fun satu_jari_yang_ragu_ragu_menurunkan_seluruh_keyakinan() {
        val tegas = Hand().longFingers(margin = 0.08f).build()
        val ragu = Hand()
            .longFingers(margin = 0.08f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = 0.002f, offsetX = 0.06f)
            .build()

        val skorTegas = scorer.score(tegas, RobotAction.ROTATE_RIGHT)
        val skorRagu = scorer.score(ragu, RobotAction.ROTATE_RIGHT)

        assertTrue(skorRagu < skorTegas / 2f, "mata rantai terlemah: $skorRagu vs $skorTegas")
    }

    @Test
    fun kombinasi_jari_panjang_yang_tidak_cocok_pola_manapun_tidak_yakin_sebagai_idle() {
        val hand = Hand()
            .finger(L.INDEX_PIP, L.INDEX_TIP, margin = 0.08f, offsetX = -0.06f)
            .finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin = -0.08f, offsetX = -0.02f)
            .finger(L.RING_PIP, L.RING_TIP, margin = 0.08f, offsetX = 0.02f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = -0.08f, offsetX = 0.06f)
            .build()

        val score = scorer.score(hand, RobotAction.IDLE)

        assertTrue(score < config.unknownCeiling, "kombinasi jari acak harus UNKNOWN untuk IDLE, dapat $score")
    }

    @Test
    fun jempol_yang_salah_baca_tidak_menurunkan_keyakinan_maju() {
        val hand = Hand()
            .finger(L.INDEX_PIP, L.INDEX_TIP, margin = 0.08f, offsetX = -0.06f)
            .finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin = -0.08f, offsetX = -0.02f)
            .finger(L.RING_PIP, L.RING_TIP, margin = -0.08f, offsetX = 0.02f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = -0.08f, offsetX = 0.06f)
            .thumb(margin = 0.08f)
            .build()

        val score = scorer.score(hand, RobotAction.MOVE_FORWARD)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor $score")
    }

    @Test
    fun skor_kehadiran_dari_mediapipe_ikut_membatasi_hasil() {
        val hand = Hand()
            .finger(L.INDEX_PIP, L.INDEX_TIP, margin = 0.08f, offsetX = -0.06f)
            .finger(L.MIDDLE_PIP, L.MIDDLE_TIP, margin = -0.08f, offsetX = -0.02f)
            .finger(L.RING_PIP, L.RING_TIP, margin = -0.08f, offsetX = 0.02f)
            .finger(L.PINKY_PIP, L.PINKY_TIP, margin = -0.08f, offsetX = 0.06f)

        val yakin = scorer.score(hand.build(confidence = 0.99f), RobotAction.MOVE_FORWARD)
        val raguRagu = scorer.score(hand.build(confidence = 0.55f), RobotAction.MOVE_FORWARD)

        assertTrue(raguRagu < yakin, "$raguRagu harus di bawah $yakin")
        assertTrue(raguRagu < config.candidateFloor, "tangan yang tidak yakin tidak boleh mengunci")
    }

    @Test
    fun jempol_terlipat_melintang_telapak_memberi_keyakinan_tinggi_untuk_putar_kanan() {
        val points = MutableList(L.TOTAL) { HandPoint(0.50f, 0.80f) }
        points[L.WRIST] = HandPoint(0.50f, 0.80f)
        points[L.INDEX_MCP] = HandPoint(0.42f, 0.58f)
        points[L.INDEX_PIP] = HandPoint(0.42f, 0.47f)
        points[L.INDEX_TIP] = HandPoint(0.42f, 0.37f)
        points[L.MIDDLE_PIP] = HandPoint(0.47f, 0.45f)
        points[L.MIDDLE_TIP] = HandPoint(0.47f, 0.34f)
        points[L.RING_PIP] = HandPoint(0.53f, 0.47f)
        points[L.RING_TIP] = HandPoint(0.53f, 0.37f)
        points[L.PINKY_MCP] = HandPoint(0.58f, 0.60f)
        points[L.PINKY_PIP] = HandPoint(0.58f, 0.51f)
        points[L.PINKY_TIP] = HandPoint(0.58f, 0.43f)
        points[L.THUMB_IP] = HandPoint(0.37f, 0.66f)
        points[L.THUMB_TIP] = HandPoint(0.48f, 0.59f)

        val score = scorer.score(HandFrame(landmarks = points, confidence = 0.96f), RobotAction.ROTATE_RIGHT)

        assertEquals(ConfidenceTier.LOCKED, ConfidenceTier.of(score, config), "skor putar kanan $score")
    }
}
