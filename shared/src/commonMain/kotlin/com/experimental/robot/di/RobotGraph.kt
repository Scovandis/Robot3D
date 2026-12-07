package com.experimental.robot.di

import com.experimental.robot.data.CalibrationStore
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.data.InMemoryKeyValueStore
import com.experimental.robot.data.HandTrackingRepository
import com.experimental.robot.domain.calibration.CalibrationProfile
import com.experimental.robot.domain.calibration.CalibrationRecorder
import com.experimental.robot.domain.command.CommandInterpreter
import com.experimental.robot.domain.command.ControlSpace
import com.experimental.robot.domain.command.ControlSpaceConfig
import com.experimental.robot.domain.command.SlewRateLimiter
import com.experimental.robot.domain.gesture.ConfidenceConfig
import com.experimental.robot.domain.gesture.EmergencyGestureDetector
import com.experimental.robot.domain.gesture.GestureConfig
import com.experimental.robot.domain.gesture.GestureStateMachine
import com.experimental.robot.domain.gesture.HandGestureClassifier
import com.experimental.robot.domain.gesture.TemporalStabilizer
import com.experimental.robot.domain.motion.MotionConfig
import com.experimental.robot.domain.motion.RobotMotionEngine
import com.experimental.robot.domain.safety.SafetyConfig
import com.experimental.robot.domain.safety.SafetyController
import com.experimental.robot.presentation.viewmodel.RobotControlViewModel

object RobotGraph {

    val handLandmarkStream: HandLandmarkStream by lazy { HandLandmarkStream() }

    private val repository: HandTrackingRepository get() = handLandmarkStream

    var calibration: CalibrationProfile = CalibrationProfile.DEFAULT

    fun createRobotControlViewModel(
        calibrationStore: CalibrationStore = CalibrationStore(InMemoryKeyValueStore()),
    ): RobotControlViewModel {
        calibrationStore.load()?.let { calibration = it }
        val gestureConfig = GestureConfig()
        val controlSpaceConfig = calibration.applyTo(ControlSpaceConfig())

        return RobotControlViewModel(
            repository = repository,
            classifier = HandGestureClassifier(gestureConfig),
            stabilizer = TemporalStabilizer(holdMs = 300L, config = ConfidenceConfig()),
            stateMachine = GestureStateMachine(),
            interpreter = CommandInterpreter(
                controlSpace = ControlSpace(controlSpaceConfig),
                speedLimiter = SlewRateLimiter(),
            ),
            safety = SafetyController(SafetyConfig()),
            motionEngine = RobotMotionEngine(MotionConfig()),
            emergencyDetector = EmergencyGestureDetector(holdMs = 1_000L),
            calibrationRecorder = CalibrationRecorder(),
            initialCalibration = calibration,
            onCalibrationSaved = {
                calibration = it
                calibrationStore.save(it)
            },
        )
    }
}
