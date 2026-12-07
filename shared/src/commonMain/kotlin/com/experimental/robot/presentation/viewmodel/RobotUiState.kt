package com.experimental.robot.presentation.viewmodel

import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.domain.calibration.CalibrationStep
import com.experimental.robot.domain.command.ControlVector
import com.experimental.robot.domain.gesture.ConfidenceTier
import com.experimental.robot.domain.gesture.GesturePhase
import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.Handedness
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.RobotState
import com.experimental.robot.domain.model.StopReason

object RobotStageCamera {
    const val DEFAULT_DISTANCE = 4.2f
    // Close enough to fill the stage with the robot's head and torso.
    const val MIN_DISTANCE = 0.9f
    // Far enough to frame the whole room (21 x 27 units) from outside its front wall.
    const val MAX_DISTANCE = 36f

    // Orbit angles in degrees around the robot. Pitch stays above the floor and short of straight down
    // so the camera can never flip over or end up under the floor.
    const val DEFAULT_YAW = 0f
    const val DEFAULT_PITCH = 7f
    const val MIN_PITCH = 2f
    const val MAX_PITCH = 80f
    const val DEGREES_PER_PX = 0.3f
}

data class FrameRates(
    val camera: Int = 0,
    val detection: Int = 0,
    val render: Int = 0,
    val commandHz: Int = 0,
)

data class CalibrationUiState(
    val step: CalibrationStep = CalibrationStep.CENTER,
    val progress: Float = 0f,
    val stepComplete: Boolean = false,
)

data class RobotUiState(
    val robot: RobotState = RobotState(),
    val command: RobotCommand = RobotCommand.STOP,
    val controlVector: ControlVector = ControlVector(),

    val rawAction: RobotAction = RobotAction.IDLE,
    val stableAction: RobotAction = RobotAction.IDLE,
    val confidence: Float = 0f,
    val confidenceTier: ConfidenceTier = ConfidenceTier.UNKNOWN,
    val stabilityMs: Long = 0L,
    val lockProgress: Float = 0f,

    val phase: GesturePhase = GesturePhase.NO_HAND,
    val halt: HaltMode = HaltMode.STOP,
    val stopReason: StopReason = StopReason.NO_HAND,
    val emergencyProgress: Float = 0f,
    val handLostMs: Long = 0L,

    val fingers: FingerState = FingerState.NONE,
    val handDetected: Boolean = false,
    val handedness: Handedness = Handedness.UNKNOWN,
    val landmarks: List<HandPoint> = emptyList(),

    val frameRates: FrameRates = FrameRates(),
    val trackerStatus: TrackerStatus = TrackerStatus.Idle,
    val manualOverride: Boolean = false,
    val calibration: CalibrationUiState? = null,
    val renderMode: RobotRenderMode = RobotRenderMode.THREE_D,
    val cameraDistance: Float = RobotStageCamera.DEFAULT_DISTANCE,
    val cameraYaw: Float = RobotStageCamera.DEFAULT_YAW,
    val cameraPitch: Float = RobotStageCamera.DEFAULT_PITCH,
    // Point the camera orbits, in robot motion units. It stays put while the robot walks and only
    // jumps to the robot on a pinch-zoom or a view reset.
    val cameraFocusX: Float = 0f,
    val cameraFocusZ: Float = 0f,
) {
    val locked: Boolean get() = confidenceTier == ConfidenceTier.LOCKED && !halt.blocksMovement

    val latched: Boolean get() = halt.isLatched

    val detectionFps: Int get() = frameRates.detection
}
