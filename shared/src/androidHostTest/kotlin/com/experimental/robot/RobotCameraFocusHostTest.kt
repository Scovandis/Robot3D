package com.experimental.robot

import com.experimental.robot.data.HandTrackingRepository
import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.presentation.viewmodel.RobotControlViewModel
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
import kotlin.test.assertTrue

/** Runs the real 60 Hz control loop on the JVM, so it lives here rather than in commonTest. */
class RobotCameraFocusHostTest {

    private class FakeHandTrackingRepository : HandTrackingRepository {
        override val handFrames: Flow<HandFrame?> = MutableSharedFlow()
        override val status: StateFlow<TrackerStatus> = MutableStateFlow(TrackerStatus.Idle)
        override val cameraFps: StateFlow<Int> = MutableStateFlow(0)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun kamera_diam_saat_robot_berjalan_dan_pindah_ke_robot_saat_reset_tampilan() {
        val vm = RobotControlViewModel(repository = FakeHandTrackingRepository(), scopeOverride = scope)

        vm.onManualActionPressed(RobotAction.MOVE_FORWARD)
        val deadline = System.currentTimeMillis() + 3_000
        while (vm.uiState.value.robot.positionZ < 5f && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        vm.onManualActionReleased()
        vm.setLoopPaused(true)
        Thread.sleep(50)

        val walked = vm.uiState.value
        assertTrue(walked.robot.positionZ >= 5f, "robot harus sudah berjalan: ${walked.robot.positionZ}")
        assertEquals(0f, walked.cameraFocusX)
        assertEquals(0f, walked.cameraFocusZ)

        vm.resetCameraView()

        val reset = vm.uiState.value
        assertEquals(reset.robot.positionX, reset.cameraFocusX)
        assertEquals(reset.robot.positionZ, reset.cameraFocusZ)
    }
}
