package com.experimental.robot.presentation.viewmodel

import com.experimental.robot.domain.gesture.GestureMachineState
import com.experimental.robot.domain.gesture.GesturePhase
import com.experimental.robot.domain.model.Direction
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.StopReason
import com.experimental.robot.domain.safety.SafetyController
import com.experimental.robot.domain.safety.SafetyVerdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The robot must stop when hand tracking becomes unreliable while a gesture drives it. */
class UnstableDetectionSafetyTest {

    private val safety = SafetyController()

    private val walking = GestureMachineState(
        phase = GesturePhase.COMMAND_ACTIVE,
        halt = HaltMode.RUNNING,
        reason = StopReason.NONE,
        action = RobotAction.MOVE_FORWARD,
    )
    private val forward = RobotCommand(direction = Direction.FORWARD, speed = 0.6f)
    private val turning = RobotCommand(rotation = 0.5f)

    private fun verdict(command: RobotCommand, confidence: Float, fps: Int, manual: Boolean = false): SafetyVerdict =
        safety.evaluate(command, walking, safetySignals(confidence, fps, manual), nowMs = 1_000L)

    @Test
    fun gestur_dengan_deteksi_yakin_dan_lancar_tetap_jalan() {
        val result = verdict(forward, confidence = 0.92f, fps = 25)
        assertFalse(result.blocked)
        assertEquals(forward, result.command)
    }

    @Test
    fun keyakinan_deteksi_rendah_menghentikan_robot() {
        val result = verdict(forward, confidence = 0.30f, fps = 25)
        assertTrue(result.blocked)
        assertEquals(StopReason.LOW_CONFIDENCE, result.reason)
        assertFalse(result.command.isMoving)
    }

    @Test
    fun fps_deteksi_rendah_menghentikan_robot_yang_berjalan() {
        val result = verdict(forward, confidence = 0.92f, fps = 4)
        assertTrue(result.blocked)
        assertEquals(StopReason.LOW_FRAME_RATE, result.reason)
        assertFalse(result.command.isMoving)
    }

    @Test
    fun fps_deteksi_rendah_juga_menghentikan_robot_yang_berputar() {
        val result = verdict(turning, confidence = 0.92f, fps = 4)
        assertTrue(result.blocked)
        assertEquals(StopReason.LOW_FRAME_RATE, result.reason)
        assertTrue(result.command.isIdle)
    }

    @Test
    fun keyakinan_tepat_di_batas_dari_penahan_kedipan_tidak_menghentikan_robot() {
        // onHandFrame holds a locked pose at 0.50 through motion-blur dips; that must still pass.
        assertFalse(verdict(forward, confidence = 0.50f, fps = 25).blocked)
    }

    @Test
    fun tombol_manual_tidak_bergantung_pada_kamera() {
        // Manual buttons report full confidence; a slow or absent camera must not stop them.
        assertFalse(verdict(forward, confidence = 1f, fps = 3, manual = true).blocked)
        assertFalse(verdict(forward, confidence = 1f, fps = 0, manual = true).blocked)
    }
}
