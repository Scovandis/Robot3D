package com.experimental.robot

import com.experimental.robot.domain.motion.RobotRoom
import com.experimental.robot.domain.model.Direction
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.RobotState
import com.experimental.robot.domain.motion.MotionConfig
import com.experimental.robot.domain.motion.RobotMotionEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RobotMotionEngineTest {

    private val config = MotionConfig()
    private val engine = RobotMotionEngine(config)

    private fun run(action: RobotAction, ticks: Int, dt: Float = 0.016f): RobotState {
        var state = RobotState()
        repeat(ticks) { state = engine.step(state, action, dt) }
        return state
    }

    @Test
    fun maju_menambah_posisi_z_dan_mundur_menguranginya() {
        assertTrue(run(RobotAction.MOVE_FORWARD, ticks = 10).positionZ > 0f)
        assertTrue(run(RobotAction.MOVE_BACKWARD, ticks = 10).positionZ < 0f)
    }

    @Test
    fun posisi_z_dibatasi_rentang_konfigurasi() {
        val state = run(RobotAction.MOVE_FORWARD, ticks = 2000)
        assertEquals(config.positionRangeZ.endInclusive, state.positionZ)
    }

    @Test
    fun rotasi_mengikuti_arah_gestur() {
        assertTrue(run(RobotAction.ROTATE_LEFT, ticks = 10).rotationY < 0f)
        assertTrue(run(RobotAction.ROTATE_RIGHT, ticks = 10).rotationY > 0f)
    }

    @Test
    fun jongkok_menginterpolasi_skala_menuju_target_tanpa_melompat() {
        val afterOneTick = engine.step(RobotState(), RobotAction.CROUCH, 0.016f)
        assertTrue(afterOneTick.scaleY < config.standScaleY)
        assertTrue(afterOneTick.scaleY > config.crouchScaleY, "skala tidak boleh langsung melompat")

        val settled = run(RobotAction.CROUCH, ticks = 120)
        assertTrue(settled.scaleY - config.crouchScaleY < 0.01f)
    }

    @Test
    fun berdiri_kembali_setelah_jongkok_dilepas() {
        var state = run(RobotAction.CROUCH, ticks = 120)
        repeat(120) { state = engine.step(state, RobotAction.IDLE, 0.016f) }
        assertTrue(config.standScaleY - state.scaleY < 0.01f)
    }

    @Test
    fun fase_langkah_hanya_berjalan_saat_bergerak() {
        assertTrue(run(RobotAction.MOVE_FORWARD, ticks = 5).walkPhase > 0f)

        var state = run(RobotAction.MOVE_FORWARD, ticks = 5)
        repeat(200) { state = engine.step(state, RobotAction.IDLE, 0.016f) }
        assertEquals(0f, state.walkPhase)
    }

    @Test
    fun delta_waktu_besar_dibatasi_agar_tidak_teleport() {
        val jump = engine.step(RobotState(), RobotAction.MOVE_FORWARD, deltaSeconds = 5f)
        assertTrue(jump.positionZ <= config.forwardSpeed * 0.1f + 0.001f)
    }

    @Test
    fun derajat_dibungkus_ke_rentang_minus_180_sampai_180() {
        assertEquals(0f, RobotMotionEngine.normalizeDegrees(0f))
        assertEquals(90f, RobotMotionEngine.normalizeDegrees(90f))
        assertEquals(-90f, RobotMotionEngine.normalizeDegrees(270f))
        assertEquals(0f, RobotMotionEngine.normalizeDegrees(360f))
        assertEquals(-125f, RobotMotionEngine.normalizeDegrees(-485f), 0.001f)
    }

    @Test
    fun rotasi_tidak_pernah_lepas_dari_rentang_walau_diputar_terus() {
        var state = RobotState()
        repeat(500) { state = engine.step(state, RobotAction.ROTATE_RIGHT, 0.016f) }

        assertTrue(
            state.rotationY in -180f..180f,
            "rotasi setelah beberapa putaran penuh: ${state.rotationY}",
        )
    }

    private fun runCommand(command: RobotCommand, ticks: Int, dt: Float = 0.016f): RobotState {
        var state = RobotState()
        repeat(ticks) { state = engine.step(state, command, dt) }
        return state
    }

    @Test
    fun kecepatan_perintah_bersifat_proporsional() {
        val penuh = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 1f), ticks = 30)
        val separuh = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 0.5f), ticks = 30)

        assertTrue(penuh.positionZ > 0f)
        assertEquals(penuh.positionZ / 2f, separuh.positionZ, 0.01f)
    }

    @Test
    fun perintah_berhenti_tidak_menggerakkan_robot() {
        val state = runCommand(RobotCommand.STOP, ticks = 30)

        assertEquals(0f, state.positionZ)
        assertEquals(0f, state.rotationY)
        assertEquals(RobotAction.IDLE, state.currentAction)
    }

    @Test
    fun rotasi_perintah_dinyatakan_dalam_derajat_per_detik() {
        val state = runCommand(RobotCommand(rotation = -90f), ticks = 1, dt = 0.1f)

        assertEquals(-9f, state.rotationY, 0.001f)
        assertEquals(RobotAction.ROTATE_LEFT, state.currentAction)
    }

    @Test
    fun jongkok_dari_perintah_menginterpolasi_seperti_jalur_gestur() {
        val state = runCommand(RobotCommand(crouch = true), ticks = 120)

        assertTrue(state.scaleY - config.crouchScaleY < 0.01f)
        assertEquals(RobotAction.CROUCH, state.currentAction)
    }

    @Test
    fun fase_langkah_lebih_cepat_saat_kecepatan_lebih_tinggi() {
        val lambat = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 0.3f), ticks = 10)
        val cepat = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 1f), ticks = 10)

        assertTrue(cepat.walkPhase > lambat.walkPhase, "${cepat.walkPhase} vs ${lambat.walkPhase}")
    }

    @Test
    fun maju_tanpa_rotasi_hanya_bergerak_di_sumbu_z() {
        val state = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 1f), ticks = 30)

        assertTrue(state.positionZ > 0f)
        assertEquals(0f, state.positionX, 0.001f)
    }

    @Test
    fun maju_mengikuti_arah_hadap_setelah_diputar() {
        val turnedRight = RobotState(rotationY = 90f)
        var state = turnedRight
        repeat(30) { state = engine.step(state, RobotCommand(direction = Direction.FORWARD, speed = 1f), 0.016f) }

        assertTrue(state.positionX < 0f, "menghadap kanan robot = -X dunia, dapat ${state.positionX}")
        assertEquals(0f, state.positionZ, 0.001f, "tidak boleh tetap maju lurus ke kamera")
    }

    @Test
    fun mundur_berlawanan_dengan_arah_hadap() {
        var state = RobotState(rotationY = -90f)
        repeat(30) { state = engine.step(state, RobotCommand(direction = Direction.BACKWARD, speed = 1f), 0.016f) }

        assertTrue(state.positionX < 0f, "menghadap +X, mundur ke -X: ${state.positionX}")
    }

    @Test
    fun posisi_x_juga_dibatasi_rentang_konfigurasi() {
        var state = RobotState(rotationY = -90f)
        repeat(2000) { state = engine.step(state, RobotCommand(direction = Direction.FORWARD, speed = 1f), 0.016f) }

        assertEquals(config.positionRangeX.endInclusive, state.positionX)
    }

    @Test
    fun robot_berhenti_tepat_saat_tumpuannya_menyentuh_dinding_ruangan() {
        val engine = RobotMotionEngine()
        val forward = RobotCommand(direction = Direction.FORWARD, speed = 1f)
        val backward = RobotCommand(direction = Direction.BACKWARD, speed = 1f)

        var front = RobotState()
        repeat(5000) { front = engine.step(front, forward, 0.016f) }
        var back = RobotState()
        repeat(5000) { back = engine.step(back, backward, 0.016f) }
        var side = RobotState(rotationY = -90f)
        repeat(5000) { side = engine.step(side, forward, 0.016f) }

        val wallGap = 0.001f
        assertEquals(RobotRoom.FRONT_Z - RobotRoom.WALL_CLEARANCE, RobotRoom.toWorld(front.positionZ), wallGap)
        assertEquals(RobotRoom.BACK_Z + RobotRoom.WALL_CLEARANCE, RobotRoom.toWorld(back.positionZ), wallGap)
        assertEquals(RobotRoom.HALF_WIDTH - RobotRoom.WALL_CLEARANCE, RobotRoom.toWorld(side.positionX), wallGap)
    }

    @Test
    fun perintah_diam_mengembalikan_fase_langkah_ke_nol() {
        var state = runCommand(RobotCommand(direction = Direction.FORWARD, speed = 1f), ticks = 5)
        repeat(200) { state = engine.step(state, RobotCommand.STOP, 0.016f) }

        assertEquals(0f, state.walkPhase)
    }
}
