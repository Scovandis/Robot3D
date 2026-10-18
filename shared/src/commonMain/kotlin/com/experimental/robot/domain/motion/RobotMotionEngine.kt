package com.experimental.robot.domain.motion

import com.experimental.robot.domain.model.Direction
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.RobotState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp

data class MotionConfig(
    val forwardSpeed: Float = 26f,
    val backwardSpeed: Float = 18f,
    val rotationSpeed: Float = 90f,
    val positionRange: ClosedFloatingPointRange<Float> = -90f..90f,
    val crouchScaleY: Float = 0.6f,
    val standScaleY: Float = 1.0f,
    val scaleStiffness: Float = 9f,
    val walkCadence: Float = 7.5f,
)

class RobotMotionEngine(private val config: MotionConfig = MotionConfig()) {

    fun step(state: RobotState, action: RobotAction, deltaSeconds: Float): RobotState {
        val dt = deltaSeconds.coerceIn(0f, 0.1f)

        val positionZ = when (action) {
            RobotAction.MOVE_FORWARD -> state.positionZ + config.forwardSpeed * dt
            RobotAction.MOVE_BACKWARD -> state.positionZ - config.backwardSpeed * dt
            else -> state.positionZ
        }.coerceIn(config.positionRange)

        val rotationY = when (action) {
            RobotAction.ROTATE_LEFT -> state.rotationY - config.rotationSpeed * dt
            RobotAction.ROTATE_RIGHT -> state.rotationY + config.rotationSpeed * dt
            else -> state.rotationY
        }

        val targetScaleY = if (action == RobotAction.CROUCH) config.crouchScaleY else config.standScaleY
        val scaleY = lerp(state.scaleY, targetScaleY, smoothingFactor(config.scaleStiffness, dt))

        val walkPhase = advanceWalkPhase(state, action, dt)

        return state.copy(
            positionZ = positionZ,
            rotationY = normalizeDegrees(rotationY),
            scaleY = scaleY,
            walkPhase = walkPhase,
            currentAction = action,
        )
    }

    fun step(state: RobotState, command: RobotCommand, deltaSeconds: Float): RobotState {
        val dt = deltaSeconds.coerceIn(0f, 0.1f)

        val speed = command.speed.coerceIn(0f, 1f)
        val positionZ = when (command.direction) {
            Direction.FORWARD -> state.positionZ + config.forwardSpeed * speed * dt
            Direction.BACKWARD -> state.positionZ - config.backwardSpeed * speed * dt
            else -> state.positionZ
        }.coerceIn(config.positionRange)

        val rotationY = normalizeDegrees(state.rotationY + command.rotation * dt)

        val targetScaleY = if (command.crouch) config.crouchScaleY else config.standScaleY
        val scaleY = lerp(state.scaleY, targetScaleY, smoothingFactor(config.scaleStiffness, dt))

        val moving = command.isMoving || command.isRotating
        val walkPhase = if (moving) {
            (state.walkPhase + config.walkCadence * speedForCadence(command) * dt) % TWO_PI
        } else {
            val decayed = lerp(state.walkPhase, 0f, smoothingFactor(config.scaleStiffness, dt))
            if (abs(decayed) < 0.001f) 0f else decayed
        }

        return state.copy(
            positionZ = positionZ,
            rotationY = rotationY,
            scaleY = scaleY,
            walkPhase = walkPhase,
            currentAction = command.toAction(),
        )
    }

    private fun speedForCadence(command: RobotCommand): Float = when {
        command.isMoving -> command.speed.coerceIn(0f, 1f)
        command.isRotating -> (abs(command.rotation) / config.rotationSpeed).coerceIn(0f, 1f)
        else -> 0f
    }

    private fun RobotCommand.toAction(): RobotAction = when {
        crouch -> RobotAction.CROUCH
        direction == Direction.FORWARD && speed > 0f -> RobotAction.MOVE_FORWARD
        direction == Direction.BACKWARD && speed > 0f -> RobotAction.MOVE_BACKWARD
        rotation < 0f -> RobotAction.ROTATE_LEFT
        rotation > 0f -> RobotAction.ROTATE_RIGHT
        else -> RobotAction.IDLE
    }

    private fun advanceWalkPhase(state: RobotState, action: RobotAction, dt: Float): Float =
        if (action.isMoving || action.isRotating) {
            (state.walkPhase + config.walkCadence * dt) % TWO_PI
        } else {
            val decayed = lerp(state.walkPhase, 0f, smoothingFactor(config.scaleStiffness, dt))
            if (abs(decayed) < 0.001f) 0f else decayed
        }

    companion object {
        private const val TWO_PI = (2 * PI).toFloat()

        fun smoothingFactor(stiffness: Float, dt: Float): Float = 1f - exp(-stiffness * dt)

        fun lerp(from: Float, to: Float, t: Float): Float = from + (to - from) * t.coerceIn(0f, 1f)

        fun normalizeDegrees(degrees: Float): Float {
            var value = degrees % 360f
            if (value > 180f) value -= 360f
            if (value < -180f) value += 360f
            return value
        }
    }
}
