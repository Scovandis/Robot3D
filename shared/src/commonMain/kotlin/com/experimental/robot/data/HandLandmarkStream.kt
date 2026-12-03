package com.experimental.robot.data

import com.experimental.robot.domain.gesture.LandmarkSmoother
import com.experimental.robot.domain.model.HandFrame
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class HandLandmarkStream(
    private val smoother: LandmarkSmoother = LandmarkSmoother(alpha = 0.55f),
) : HandTrackingRepository {

    private val _frames = MutableSharedFlow<HandFrame?>(
        replay = 1,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private val _status = MutableStateFlow<TrackerStatus>(TrackerStatus.Idle)

    private val _cameraFps = MutableStateFlow(0)

    private val _frameAspect = MutableStateFlow(4f / 3f)

    val frameAspect: StateFlow<Float> = _frameAspect.asStateFlow()

    fun publishFrameAspect(aspect: Float) {
        if (aspect > 0f) _frameAspect.value = aspect
    }

    override val handFrames: Flow<HandFrame?> = _frames.asSharedFlow().map(smoother::smooth)

    override val status: StateFlow<TrackerStatus> = _status.asStateFlow()

    override val cameraFps: StateFlow<Int> = _cameraFps.asStateFlow()

    fun publish(frame: HandFrame?) {
        _frames.tryEmit(frame)
    }

    fun publishStatus(status: TrackerStatus) {
        _status.value = status
    }

    fun publishCameraFps(fps: Int) {
        _cameraFps.value = fps
    }

    fun reset() {
        smoother.reset()
        _frames.tryEmit(null)
        _cameraFps.value = 0
    }
}
