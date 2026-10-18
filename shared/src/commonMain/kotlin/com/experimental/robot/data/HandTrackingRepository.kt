package com.experimental.robot.data

import com.experimental.robot.domain.model.HandFrame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface HandTrackingRepository {
    val handFrames: Flow<HandFrame?>
    val status: StateFlow<TrackerStatus>

    val cameraFps: StateFlow<Int>
}
