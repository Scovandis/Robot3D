package com.experimental.robot.presentation.ui

import com.experimental.robot.domain.calibration.CalibrationStep
import com.experimental.robot.domain.gesture.ConfidenceTier
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.StopReason
import org.jetbrains.compose.resources.StringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.action_backward
import theexcerimantal.shared.generated.resources.action_crouch
import theexcerimantal.shared.generated.resources.action_forward
import theexcerimantal.shared.generated.resources.action_idle
import theexcerimantal.shared.generated.resources.action_rotate_left
import theexcerimantal.shared.generated.resources.action_rotate_right
import theexcerimantal.shared.generated.resources.calibration_step_center
import theexcerimantal.shared.generated.resources.calibration_step_down
import theexcerimantal.shared.generated.resources.calibration_step_fist
import theexcerimantal.shared.generated.resources.calibration_step_left
import theexcerimantal.shared.generated.resources.calibration_step_right
import theexcerimantal.shared.generated.resources.calibration_step_up
import theexcerimantal.shared.generated.resources.confidence_tier_candidate
import theexcerimantal.shared.generated.resources.confidence_tier_detecting
import theexcerimantal.shared.generated.resources.confidence_tier_locked
import theexcerimantal.shared.generated.resources.confidence_tier_unknown
import theexcerimantal.shared.generated.resources.gesture_subtitle_backward
import theexcerimantal.shared.generated.resources.gesture_subtitle_crouch
import theexcerimantal.shared.generated.resources.gesture_subtitle_forward
import theexcerimantal.shared.generated.resources.gesture_subtitle_idle
import theexcerimantal.shared.generated.resources.gesture_subtitle_rotate_left
import theexcerimantal.shared.generated.resources.gesture_subtitle_rotate_right
import theexcerimantal.shared.generated.resources.halt_emergency_stop
import theexcerimantal.shared.generated.resources.halt_running
import theexcerimantal.shared.generated.resources.halt_safety_lock
import theexcerimantal.shared.generated.resources.halt_stop
import theexcerimantal.shared.generated.resources.stop_reason_battery
import theexcerimantal.shared.generated.resources.stop_reason_command_timeout
import theexcerimantal.shared.generated.resources.stop_reason_emergency
import theexcerimantal.shared.generated.resources.stop_reason_hand_lost
import theexcerimantal.shared.generated.resources.stop_reason_internal_error
import theexcerimantal.shared.generated.resources.stop_reason_link_lost
import theexcerimantal.shared.generated.resources.stop_reason_low_confidence
import theexcerimantal.shared.generated.resources.stop_reason_low_frame_rate
import theexcerimantal.shared.generated.resources.stop_reason_no_hand
import theexcerimantal.shared.generated.resources.stop_reason_none
import theexcerimantal.shared.generated.resources.stop_reason_obstacle

/**
 * Display text for domain enums lives here, not in `domain.model`/`domain.gesture` - those
 * layers stay free of any dependency on Compose resources. UI call sites resolve these with
 * `stringResource(...)`.
 */
fun RobotAction.labelRes(): StringResource = when (this) {
    RobotAction.IDLE -> Res.string.action_idle
    RobotAction.MOVE_FORWARD -> Res.string.action_forward
    RobotAction.MOVE_BACKWARD -> Res.string.action_backward
    RobotAction.ROTATE_LEFT -> Res.string.action_rotate_left
    RobotAction.ROTATE_RIGHT -> Res.string.action_rotate_right
    RobotAction.CROUCH -> Res.string.action_crouch
}

fun RobotAction.subtitleRes(): StringResource = when (this) {
    RobotAction.IDLE -> Res.string.gesture_subtitle_idle
    RobotAction.MOVE_FORWARD -> Res.string.gesture_subtitle_forward
    RobotAction.MOVE_BACKWARD -> Res.string.gesture_subtitle_backward
    RobotAction.ROTATE_LEFT -> Res.string.gesture_subtitle_rotate_left
    RobotAction.ROTATE_RIGHT -> Res.string.gesture_subtitle_rotate_right
    RobotAction.CROUCH -> Res.string.gesture_subtitle_crouch
}

fun StopReason.labelRes(): StringResource = when (this) {
    StopReason.NONE -> Res.string.stop_reason_none
    StopReason.NO_HAND -> Res.string.stop_reason_no_hand
    StopReason.HAND_LOST -> Res.string.stop_reason_hand_lost
    StopReason.LOW_CONFIDENCE -> Res.string.stop_reason_low_confidence
    StopReason.LOW_FRAME_RATE -> Res.string.stop_reason_low_frame_rate
    StopReason.OBSTACLE -> Res.string.stop_reason_obstacle
    StopReason.BATTERY -> Res.string.stop_reason_battery
    StopReason.LINK_LOST -> Res.string.stop_reason_link_lost
    StopReason.COMMAND_TIMEOUT -> Res.string.stop_reason_command_timeout
    StopReason.EMERGENCY -> Res.string.stop_reason_emergency
    StopReason.INTERNAL_ERROR -> Res.string.stop_reason_internal_error
}

fun ConfidenceTier.labelRes(): StringResource = when (this) {
    ConfidenceTier.UNKNOWN -> Res.string.confidence_tier_unknown
    ConfidenceTier.DETECTING -> Res.string.confidence_tier_detecting
    ConfidenceTier.CANDIDATE -> Res.string.confidence_tier_candidate
    ConfidenceTier.LOCKED -> Res.string.confidence_tier_locked
}

fun CalibrationStep.instructionRes(): StringResource = when (this) {
    CalibrationStep.CENTER -> Res.string.calibration_step_center
    CalibrationStep.UP -> Res.string.calibration_step_up
    CalibrationStep.DOWN -> Res.string.calibration_step_down
    CalibrationStep.LEFT -> Res.string.calibration_step_left
    CalibrationStep.RIGHT -> Res.string.calibration_step_right
    CalibrationStep.FIST -> Res.string.calibration_step_fist
}

fun HaltMode.labelRes(): StringResource = when (this) {
    HaltMode.RUNNING -> Res.string.halt_running
    HaltMode.STOP -> Res.string.halt_stop
    HaltMode.EMERGENCY_STOP -> Res.string.halt_emergency_stop
    HaltMode.SAFETY_LOCK -> Res.string.halt_safety_lock
}
