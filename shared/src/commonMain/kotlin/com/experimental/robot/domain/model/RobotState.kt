package com.experimental.robot.domain.model

data class RobotState(
    val positionX: Float = 0f,
    val positionZ: Float = 0f,
    val rotationY: Float = 0f,
    val scaleY: Float = 1f,
    val walkPhase: Float = 0f,
    val currentAction: RobotAction = RobotAction.IDLE,
)
