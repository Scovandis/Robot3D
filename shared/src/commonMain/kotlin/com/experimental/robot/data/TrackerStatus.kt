package com.experimental.robot.data

sealed interface TrackerStatus {
    data object Idle : TrackerStatus

    data object PermissionRequired : TrackerStatus

    data object Initializing : TrackerStatus

    data object Running : TrackerStatus

    data class Unsupported(val reason: String) : TrackerStatus

    data class Error(val message: String) : TrackerStatus
}
