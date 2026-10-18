package com.experimental.robot.domain.model

enum class Direction { NONE, FORWARD, BACKWARD, LEFT, RIGHT }

data class RobotCommand(
    val direction: Direction = Direction.NONE,
    val speed: Float = 0f,
    val rotation: Float = 0f,
    val crouch: Boolean = false,
    val durationMs: Long = 0L,
    val sequence: Long = 0L,
    val timestampMs: Long = 0L,
) {
    val isMoving: Boolean get() = direction != Direction.NONE && speed > 0f

    val isRotating: Boolean get() = rotation != 0f

    val isIdle: Boolean get() = !isMoving && !isRotating

    fun halted(): RobotCommand = copy(
        direction = Direction.NONE,
        speed = 0f,
        rotation = 0f,
        crouch = false,
        durationMs = 0L,
    )

    companion object {
        val STOP = RobotCommand()
    }
}
