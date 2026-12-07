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
    // Multiplicative so each tap feels the same up close and across the room.
    const val ZOOM_FACTOR = 1.25f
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
) {
    val locked: Boolean get() = confidenceTier == ConfidenceTier.LOCKED && !halt.blocksMovement

    val latched: Boolean get() = halt.isLatched

    val detectionFps: Int get() = frameRates.detection
}
