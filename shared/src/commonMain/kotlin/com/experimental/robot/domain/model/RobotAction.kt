package com.experimental.robot.domain.model

enum class RobotAction(val gestureHint: String) {
    IDLE(gestureHint = "Kepalan tangan (0 jari)"),
    MOVE_FORWARD(gestureHint = "1 jari (telunjuk)"),
    MOVE_BACKWARD(gestureHint = "2 jari (telunjuk + tengah)"),
    ROTATE_LEFT(gestureHint = "3 jari (telunjuk + tengah + manis)"),
    ROTATE_RIGHT(gestureHint = "4 jari, tanpa jempol"),
    CROUCH(gestureHint = "5 jari, telapak terbuka penuh");

    val isMoving: Boolean get() = this == MOVE_FORWARD || this == MOVE_BACKWARD
    val isRotating: Boolean get() = this == ROTATE_LEFT || this == ROTATE_RIGHT
}
