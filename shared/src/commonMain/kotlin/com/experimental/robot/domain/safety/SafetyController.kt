package com.experimental.robot.domain.safety

import com.experimental.robot.domain.gesture.GestureMachineState
import com.experimental.robot.domain.model.Direction
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.StopReason

data class SafetyConfig(
    val minConfidence: Float = 0.50f,
    val minDetectionFps: Int = 8,
    val obstacleStopCm: Float = 25f,
    val batteryStopPercent: Int = 15,
    val commandTimeoutMs: Long = 500L,
)

data class SafetySignals(
    val confidence: Float = 0f,
    val detectionFps: Int = 0,
    val requireRobotLink: Boolean = false,
    val linkConnected: Boolean? = null,
    val obstacleDistanceCm: Float? = null,
    val batteryPercent: Int? = null,
    val lastAckAtMs: Long? = null,
)

data class SafetyVerdict(
    val command: RobotCommand,
    val halt: HaltMode,
    val reason: StopReason,
) {
    val blocked: Boolean get() = halt.blocksMovement
}

class SafetyController(private val config: SafetyConfig = SafetyConfig()) {

    fun evaluate(
        command: RobotCommand,
        machine: GestureMachineState,
        signals: SafetySignals,
        nowMs: Long,
    ): SafetyVerdict {
        if (machine.halt.blocksMovement) {
            return block(command, machine.halt, machine.reason)
        }

        if (signals.confidence < config.minConfidence) {
            return block(command, HaltMode.STOP, StopReason.LOW_CONFIDENCE)
        }

        // Turning on a stale picture of the hand is as unsafe as driving on one.
        if (!command.isIdle && signals.detectionFps in 1 until config.minDetectionFps) {
            return block(command, HaltMode.STOP, StopReason.LOW_FRAME_RATE)
        }

        if (!signals.requireRobotLink) {
            return SafetyVerdict(command, HaltMode.RUNNING, StopReason.NONE)
        }

        if (signals.linkConnected != true) {
            return block(command, HaltMode.STOP, StopReason.LINK_LOST)
        }

        val lastAck = signals.lastAckAtMs
        if (lastAck == null || nowMs - lastAck > config.commandTimeoutMs) {
            return block(command, HaltMode.STOP, StopReason.COMMAND_TIMEOUT)
        }

        val battery = signals.batteryPercent
        if (battery == null || battery < config.batteryStopPercent) {
            return block(command, HaltMode.STOP, StopReason.BATTERY)
        }

        if (command.direction == Direction.FORWARD) {
            val distance = signals.obstacleDistanceCm
            if (distance == null || distance < config.obstacleStopCm) {
                return block(command, HaltMode.STOP, StopReason.OBSTACLE)
            }
        }

        return SafetyVerdict(command, HaltMode.RUNNING, StopReason.NONE)
    }

    private fun block(command: RobotCommand, halt: HaltMode, reason: StopReason) =
        SafetyVerdict(command.halted(), halt, reason)
}
