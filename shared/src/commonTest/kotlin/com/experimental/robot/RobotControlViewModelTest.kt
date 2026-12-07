package com.experimental.robot

import com.experimental.robot.data.HandTrackingRepository
import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.domain.calibration.CalibrationProfile
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.Handedness
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.presentation.viewmodel.RobotControlViewModel
import com.experimental.robot.presentation.viewmodel.RobotRenderMode
import com.experimental.robot.presentation.viewmodel.RobotStageCamera
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RobotControlViewModelTest {

    private class FakeHandTrackingRepository : HandTrackingRepository {
        override val handFrames: Flow<HandFrame?> = MutableSharedFlow()
        override val status: StateFlow<TrackerStatus> = MutableStateFlow(TrackerStatus.Idle)
        override val cameraFps: StateFlow<Int> = MutableStateFlow(0)
    }

    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() {
        testScope.cancel()
    }

    private fun createViewModel(
        onCalibrationSaved: (CalibrationProfile) -> Unit = {},
    ): RobotControlViewModel = RobotControlViewModel(
        repository = FakeHandTrackingRepository(),
        onCalibrationSaved = onCalibrationSaved,
        scopeOverride = testScope,
    ).apply {
        setLoopPaused(true)
    }

    @Test
    fun klik_kartu_gestur_menjalankan_toggle_manual_override() {
        val vm = createViewModel()

        vm.onGestureCardClicked(RobotAction.MOVE_FORWARD)
        assertTrue(vm.uiState.value.manualOverride)
        assertEquals(RobotAction.MOVE_FORWARD, vm.uiState.value.stableAction)

        vm.onGestureCardClicked(RobotAction.MOVE_FORWARD)
        assertFalse(vm.uiState.value.manualOverride)
        assertEquals(RobotAction.IDLE, vm.uiState.value.stableAction)
    }

    @Test
    fun kalibrasi_menyimpan_profil_ke_callback_dan_menutup_overlay() {
        var saved: CalibrationProfile? = null
        val vm = createViewModel(onCalibrationSaved = { saved = it })

        vm.startCalibration()
        assertNotNull(vm.uiState.value.calibration)

        val dummyLandmarks = List(21) { HandPoint(0.5f, 0.5f, 0f) }
        val frame = HandFrame(dummyLandmarks, Handedness.RIGHT, confidence = 0.9f, timestampMs = 1L)
        repeat(15) { vm.onHandFrame(frame) }
        vm.finishCalibration()

        assertNull(vm.uiState.value.calibration)
        assertNotNull(saved)
        assertEquals(vm.calibrationProfile, saved)
    }

    @Test
    fun zoom_dan_render_mode_mengubah_ui_state_dalam_batas_aman() {
        val vm = createViewModel()

        vm.zoomBy(1.2f)
        assertTrue(vm.uiState.value.cameraDistance < RobotStageCamera.DEFAULT_DISTANCE)

        vm.zoomBy(0f)
        vm.zoomBy(Float.NaN)
        assertTrue(vm.uiState.value.cameraDistance < RobotStageCamera.DEFAULT_DISTANCE)

        repeat(20) { vm.zoomBy(1.5f) }
        assertEquals(RobotStageCamera.MIN_DISTANCE, vm.uiState.value.cameraDistance)

        repeat(30) { vm.zoomBy(0.6f) }
        assertEquals(RobotStageCamera.MAX_DISTANCE, vm.uiState.value.cameraDistance)

        vm.toggleRenderMode()
        assertEquals(RobotRenderMode.TWO_D, vm.uiState.value.renderMode)
    }

    @Test
    fun orbit_kamera_tidak_bisa_menembus_lantai_atau_terbalik() {
        val vm = createViewModel()

        vm.orbitBy(dragXPx = 100f, dragYPx = 0f)
        assertTrue(vm.uiState.value.cameraYaw != RobotStageCamera.DEFAULT_YAW, "geser horizontal memutar kamera")

        vm.orbitBy(dragXPx = 0f, dragYPx = 100_000f)
        assertEquals(RobotStageCamera.MAX_PITCH, vm.uiState.value.cameraPitch)

        vm.orbitBy(dragXPx = 0f, dragYPx = -100_000f)
        assertEquals(RobotStageCamera.MIN_PITCH, vm.uiState.value.cameraPitch)

        vm.orbitBy(dragXPx = Float.NaN, dragYPx = 10f)
        assertEquals(RobotStageCamera.MIN_PITCH, vm.uiState.value.cameraPitch)

        vm.resetRobot()
        assertEquals(RobotStageCamera.DEFAULT_YAW, vm.uiState.value.cameraYaw)
        assertEquals(RobotStageCamera.DEFAULT_PITCH, vm.uiState.value.cameraPitch)
    }

    @Test
    fun reset_tampilan_mengembalikan_kamera_tanpa_menyentuh_robot() {
        val vm = createViewModel()
        vm.orbitBy(dragXPx = 300f, dragYPx = 400f)
        vm.zoomBy(0.2f)
        val robotBefore = vm.uiState.value.robot

        vm.resetCameraView()

        val state = vm.uiState.value
        assertEquals(RobotStageCamera.DEFAULT_DISTANCE, state.cameraDistance)
        assertEquals(RobotStageCamera.DEFAULT_YAW, state.cameraYaw)
        assertEquals(RobotStageCamera.DEFAULT_PITCH, state.cameraPitch)
        assertEquals(robotBefore, state.robot)
    }

    @Test
    fun frame_kamera_lima_jari_nyata_terdeteksi_sebagai_jongkok_setelah_stabilisasi() {
        val vm = createViewModel()
        val landmarks = MutableList(21) { HandPoint(0.50f, 0.80f) }.apply {
            this[0] = HandPoint(0.50f, 0.80f)
            this[3] = HandPoint(0.32f, 0.64f)
            this[4] = HandPoint(0.29f, 0.61f)
            this[5] = HandPoint(0.42f, 0.58f)
            this[6] = HandPoint(0.42f, 0.47f)
            this[8] = HandPoint(0.42f, 0.37f)
            this[10] = HandPoint(0.47f, 0.45f)
            this[12] = HandPoint(0.47f, 0.34f)
            this[14] = HandPoint(0.53f, 0.47f)
            this[16] = HandPoint(0.53f, 0.37f)
            this[17] = HandPoint(0.58f, 0.60f)
            this[18] = HandPoint(0.58f, 0.51f)
            this[20] = HandPoint(0.58f, 0.43f)
        }
        val frame = HandFrame(landmarks, Handedness.RIGHT, confidence = 0.96f, timestampMs = 1L)

        vm.onHandFrame(frame)
        assertEquals(RobotAction.CROUCH, vm.uiState.value.rawAction)
        assertEquals(5, vm.uiState.value.fingers.totalExtendedCount)
        assertTrue(vm.uiState.value.confidence >= 0.85f, "confidence ${vm.uiState.value.confidence}")
    }

    @Test
    fun aksi_aktif_tidak_terkunci_safety_lock_atau_berhenti_karena_kedipan_frame() {
        val vm = createViewModel()
        val fiveFingers = MutableList(21) { HandPoint(0.50f, 0.80f) }.apply {
            this[0] = HandPoint(0.50f, 0.80f)
            this[3] = HandPoint(0.32f, 0.64f)
            this[4] = HandPoint(0.29f, 0.61f)
            this[5] = HandPoint(0.42f, 0.58f)
            this[6] = HandPoint(0.42f, 0.47f)
            this[8] = HandPoint(0.42f, 0.37f)
            this[10] = HandPoint(0.47f, 0.45f)
            this[12] = HandPoint(0.47f, 0.34f)
            this[14] = HandPoint(0.53f, 0.47f)
            this[16] = HandPoint(0.53f, 0.37f)
            this[17] = HandPoint(0.58f, 0.60f)
            this[18] = HandPoint(0.58f, 0.51f)
            this[20] = HandPoint(0.58f, 0.43f)
        }
        val goodFrame = HandFrame(fiveFingers, Handedness.RIGHT, confidence = 0.96f, timestampMs = 1L)

        vm.onHandFrame(goodFrame)
        assertFalse(vm.uiState.value.latched)

        // Even with a low-confidence single frame while holding the same pose, active state stays intact
        val blurryFrame = HandFrame(fiveFingers, Handedness.RIGHT, confidence = 0.25f, timestampMs = 2L)
        vm.onHandFrame(blurryFrame)
        assertEquals(RobotAction.CROUCH, vm.uiState.value.rawAction)
        assertFalse(vm.uiState.value.latched)
    }
}
