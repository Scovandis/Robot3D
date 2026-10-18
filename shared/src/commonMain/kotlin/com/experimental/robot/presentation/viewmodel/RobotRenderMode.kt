package com.experimental.robot.presentation.viewmodel

enum class RobotRenderMode(val label: String) {
    THREE_D("3D"),

    TWO_D("2D");

    fun toggled(): RobotRenderMode = if (this == THREE_D) TWO_D else THREE_D
}
