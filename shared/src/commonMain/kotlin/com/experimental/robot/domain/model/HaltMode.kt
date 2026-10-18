package com.experimental.robot.domain.model

enum class HaltMode {
    RUNNING,

    STOP,

    EMERGENCY_STOP,

    SAFETY_LOCK;

    val isLatched: Boolean get() = this == EMERGENCY_STOP || this == SAFETY_LOCK

    val blocksMovement: Boolean get() = this != RUNNING
}

enum class StopReason {
    NONE,
    NO_HAND,
    HAND_LOST,
    LOW_CONFIDENCE,
    LOW_FRAME_RATE,
    OBSTACLE,
    BATTERY,
    LINK_LOST,
    COMMAND_TIMEOUT,
    EMERGENCY,
    INTERNAL_ERROR,
}
