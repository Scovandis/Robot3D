package com.experimental.robot.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.experimental.robot.data.FrameRateMeter
import com.experimental.robot.data.HandTrackingRepository
import com.experimental.robot.domain.calibration.CalibrationProfile
import com.experimental.robot.domain.calibration.CalibrationRecorder
import com.experimental.robot.domain.calibration.CalibrationStep
import com.experimental.robot.domain.command.CommandInterpreter
import com.experimental.robot.domain.gesture.ConfidenceTier
import com.experimental.robot.domain.gesture.EmergencyGestureDetector
import com.experimental.robot.domain.gesture.GestureClassifier
import com.experimental.robot.domain.gesture.GestureStateMachine
import com.experimental.robot.domain.gesture.HandGestureClassifier
import com.experimental.robot.domain.gesture.PerceptionSnapshot
import com.experimental.robot.domain.gesture.TemporalStabilizer
import com.experimental.robot.domain.model.FingerState
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex
import com.experimental.robot.domain.model.Handedness
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotCommand
import com.experimental.robot.domain.model.RobotState
import com.experimental.robot.domain.model.StopReason
import com.experimental.robot.domain.motion.RobotMotionEngine
import com.experimental.robot.domain.safety.SafetyController
import com.experimental.robot.domain.safety.SafetySignals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

class RobotControlViewModel(
    private val repository: HandTrackingRepository,
    private val classifier: GestureClassifier = HandGestureClassifier(),
    private val stabilizer: TemporalStabilizer = TemporalStabilizer(),
    private val stateMachine: GestureStateMachine = GestureStateMachine(),
    private val interpreter: CommandInterpreter = CommandInterpreter(),
    private val safety: SafetyController = SafetyController(),
    private val motionEngine: RobotMotionEngine = RobotMotionEngine(),
    private val emergencyDetector: EmergencyGestureDetector = EmergencyGestureDetector(),
    private val calibrationRecorder: CalibrationRecorder = CalibrationRecorder(),
    initialCalibration: CalibrationProfile = CalibrationProfile.DEFAULT,
    private val onCalibrationSaved: (CalibrationProfile) -> Unit = {},
    private val scopeOverride: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope get() = scopeOverride ?: viewModelScope

    private val _uiState = MutableStateFlow(RobotUiState())
    val uiState: StateFlow<RobotUiState> = _uiState.asStateFlow()

    // The interpreter's control space is already built from this profile by the caller (see RobotGraph).
    var calibrationProfile: CalibrationProfile = initialCalibration
        private set

    private val startMark = TimeSource.Monotonic.markNow()
    private fun nowMs(): Long = startMark.elapsedNow().inWholeMilliseconds

    private val detectionRate = FrameRateMeter()
    private val renderRate = FrameRateMeter()
    private val commandRate = FrameRateMeter()

    private var snapshot = PerceptionSnapshot()

    private var manualAction: RobotAction? = null

    private var emergencyRequested: Boolean = false

    private var calibrationStep: CalibrationStep? = null

    private var loopPaused: Boolean = false

    init {
        observeHandTracking()
        observeTrackerStatus()
        observeCameraFps()
        startControlLoop()
    }

    fun setLoopPaused(paused: Boolean) {
        loopPaused = paused
    }

    private fun observeHandTracking() {
        scope.launch {
            repository.handFrames.collect { frame -> onHandFrame(frame) }
        }
    }

    private fun observeTrackerStatus() {
        scope.launch {
            repository.status.collect { status ->
                _uiState.update { it.copy(trackerStatus = status) }
            }
        }
    }

    private fun observeCameraFps() {
        scope.launch {
            repository.cameraFps.collect { fps ->
                _uiState.update { it.copy(frameRates = it.frameRates.copy(camera = fps)) }
            }
        }
    }

    fun onHandFrame(frame: HandFrame?) {
        try {
            onHandFrameUnsafe(frame)
        } catch (t: Throwable) {
            println("RobotControlViewModel.onHandFrame gagal, frame dibuang: $t")
        }
    }

    private fun onHandFrameUnsafe(frame: HandFrame?) {
        val now = nowMs()
        val detectionFps = detectionRate.tick(now)
        val result = classifier.classify(frame)

        calibrationStep?.let { step ->
            recordCalibration(step, frame)
            _uiState.update {
                it.copy(
                    handDetected = result.handDetected,
                    landmarks = frame?.takeIf { f -> f.isValid }?.landmarks ?: emptyList(),
                    frameRates = it.frameRates.copy(detection = detectionFps),
                )
            }
            return
        }

        // Keep an already-locked gesture alive across brief motion-blur confidence dips while the same pose is still visible.
        val effectiveConfidence = if (
            result.handDetected &&
            stabilizer.current != RobotAction.IDLE &&
            result.action == stabilizer.current &&
            result.confidence < 0.50f
        ) {
            0.50f
        } else {
            result.confidence
        }

        val stabilized = stabilizer.submit(result.action, effectiveConfidence, now)

        snapshot = PerceptionSnapshot(
            handDetected = result.handDetected,
            action = stabilized.action,
            tier = stabilized.tier,
            confidence = stabilized.confidence,
            emergencyTriggered = false,
            frameAtMs = now,
        )

        _uiState.update { current ->
            current.copy(
                rawAction = result.action,
                stableAction = manualAction ?: stabilized.action,
                confidence = stabilized.confidence,
                confidenceTier = stabilized.tier,
                stabilityMs = stabilized.stableMs,
                lockProgress = stabilized.progress,
                emergencyProgress = 0f,
                fingers = if (result.handDetected) result.fingers else FingerState.NONE,
                handDetected = result.handDetected,
                handedness = frame?.handedness ?: Handedness.UNKNOWN,
                landmarks = frame?.takeIf { it.isValid }?.landmarks ?: emptyList(),
                frameRates = current.frameRates.copy(detection = detectionFps),
            )
        }
    }

    private fun startControlLoop() {
        scope.launch {
            var lastTick = nowMs()
            while (isActive) {
                delay(FRAME_INTERVAL_MS)
                val now = nowMs()
                if (loopPaused) {
                    lastTick = now
                    continue
                }
                val deltaSeconds = (now - lastTick) / 1000f
                lastTick = now
                tick(now, deltaSeconds)
            }
        }
    }

    private fun tick(now: Long, deltaSeconds: Float) {
        try {
            tickUnsafe(now, deltaSeconds)
        } catch (t: Throwable) {
            println("RobotControlViewModel.tick gagal, menghentikan sementara: $t")
            manualAction = null
            _uiState.update {
                it.copy(
                    command = RobotCommand.STOP,
                    halt = HaltMode.STOP,
                    stopReason = StopReason.INTERNAL_ERROR,
                    manualOverride = false,
                )
            }
        }
    }

    private fun tickUnsafe(now: Long, deltaSeconds: Float) {
        val perception = manualAction?.let { action ->
            PerceptionSnapshot(
                handDetected = true,
                action = action,
                tier = ConfidenceTier.LOCKED,
                confidence = 1f,
                emergencyTriggered = snapshot.emergencyTriggered,
                frameAtMs = now,
            )
        } ?: snapshot

        val requested = emergencyRequested
        emergencyRequested = false
        val machine = stateMachine.update(
            perception.copy(emergencyTriggered = perception.emergencyTriggered || requested),
            now,
        )
        val controlPoint = if (manualAction != null) {
            null
        } else {
            _uiState.value.landmarks.getOrNull(HandLandmarkIndex.WRIST)
        }

        val proposed = interpreter.interpret(machine, controlPoint, deltaSeconds, now)
        val verdict = safety.evaluate(
            command = proposed,
            machine = machine,
            signals = safetySignals(
                confidence = perception.confidence,
                detectionFps = _uiState.value.frameRates.detection,
                manual = manualAction != null,
            ),
            nowMs = now,
        )

        val commandHz = commandRate.tick(now)
        val renderFps = renderRate.tick(now)

        _uiState.update { current ->
            val nextRobot = motionEngine.step(current.robot, verdict.command, deltaSeconds)
            // Reuse existing command when motion fields are unchanged so idle ticks do not trigger 60Hz recomposition.
            val nextCommand = if (current.command.hasSameMotionAs(verdict.command)) {
                current.command
            } else {
                verdict.command
            }
            current.copy(
                robot = nextRobot,
                command = nextCommand,
                controlVector = interpreter.lastVector,
                phase = machine.phase,
                halt = verdict.halt,
                stopReason = verdict.reason,
                handLostMs = machine.handLostMs,
                frameRates = current.frameRates.copy(render = renderFps, commandHz = commandHz),
            )
        }
    }

    fun onGestureCardClicked(action: RobotAction) {
        if (action == RobotAction.IDLE || action == manualAction) {
            onManualActionReleased()
        } else {
            onManualActionPressed(action)
        }
    }

    fun onManualActionPressed(action: RobotAction) {
        manualAction = action
        _uiState.update { it.copy(manualOverride = true, stableAction = action) }
    }

    fun onManualActionReleased() {
        manualAction = null
        stateMachine.forgetHand()
        _uiState.update { it.copy(manualOverride = false, stableAction = RobotAction.IDLE) }
    }

    fun onEmergencyStop() {
        manualAction = null
        emergencyRequested = true
    }

    fun toggleRenderMode() {
        _uiState.update { it.copy(renderMode = it.renderMode.toggled()) }
    }

    /** [pinchScale] > 1 is a pinch-out (fingers apart) and moves the camera closer. */
    fun zoomBy(pinchScale: Float) {
        if (pinchScale <= 0f || !pinchScale.isFinite()) return
        _uiState.update {
            it.copy(
                cameraDistance = (it.cameraDistance / pinchScale)
                    .coerceIn(RobotStageCamera.MIN_DISTANCE, RobotStageCamera.MAX_DISTANCE),
                cameraFocusX = it.robot.positionX,
                cameraFocusZ = it.robot.positionZ,
            )
        }
    }

    /** One-finger drag on the stage, in px: horizontal turns around the robot, vertical tilts the view. */
    fun orbitBy(dragXPx: Float, dragYPx: Float) {
        if (!dragXPx.isFinite() || !dragYPx.isFinite()) return
        _uiState.update {
            it.copy(
                cameraYaw = (it.cameraYaw - dragXPx * RobotStageCamera.DEGREES_PER_PX) % 360f,
                cameraPitch = (it.cameraPitch + dragYPx * RobotStageCamera.DEGREES_PER_PX)
                    .coerceIn(RobotStageCamera.MIN_PITCH, RobotStageCamera.MAX_PITCH),
            )
        }
    }

    /** Back to the default framing (front, slightly above, default distance) around the robot's current spot. */
    fun resetCameraView() {
        _uiState.update {
            it.copy(
                cameraDistance = RobotStageCamera.DEFAULT_DISTANCE,
                cameraYaw = RobotStageCamera.DEFAULT_YAW,
                cameraPitch = RobotStageCamera.DEFAULT_PITCH,
                cameraFocusX = it.robot.positionX,
                cameraFocusZ = it.robot.positionZ,
            )
        }
    }

    fun resetRobot() {
        emergencyRequested = false
        stabilizer.reset()
        stateMachine.reset()
        interpreter.reset()
        emergencyDetector.reset()
        manualAction = null
        snapshot = PerceptionSnapshot()
        _uiState.update {
            it.copy(
                robot = RobotState(),
                command = RobotCommand.STOP,
                stableAction = RobotAction.IDLE,
                confidence = 0f,
                confidenceTier = ConfidenceTier.UNKNOWN,
                lockProgress = 0f,
                emergencyProgress = 0f,
                manualOverride = false,
                cameraDistance = RobotStageCamera.DEFAULT_DISTANCE,
                cameraYaw = RobotStageCamera.DEFAULT_YAW,
                cameraPitch = RobotStageCamera.DEFAULT_PITCH,
                cameraFocusX = 0f,
                cameraFocusZ = 0f,
            )
        }
    }

    fun startCalibration() {
        calibrationRecorder.reset()
        calibrationStep = CalibrationStep.CENTER
        manualAction = null
        snapshot = PerceptionSnapshot()
        _uiState.update {
            it.copy(calibration = CalibrationUiState(step = CalibrationStep.CENTER))
        }
    }

    fun advanceCalibration() {
        val step = calibrationStep ?: return
        val next = step.next
        if (next == null) {
            finishCalibration()
            return
        }
        calibrationStep = next
        _uiState.update { it.copy(calibration = CalibrationUiState(step = next)) }
    }

    fun finishCalibration() {
        calibrationProfile = calibrationRecorder.build(calibrationProfile)
        interpreter.reconfigureControlSpace(calibrationProfile::applyTo)
        onCalibrationSaved(calibrationProfile)
        calibrationStep = null
        _uiState.update { it.copy(calibration = null) }
    }

    fun cancelCalibration() {
        calibrationRecorder.reset()
        calibrationStep = null
        _uiState.update { it.copy(calibration = null) }
    }

    private fun recordCalibration(step: CalibrationStep, frame: HandFrame?) {
        val complete = calibrationRecorder.record(step, frame)
        _uiState.update {
            it.copy(
                calibration = CalibrationUiState(
                    step = step,
                    progress = calibrationRecorder.progress(step),
                    stepComplete = complete,
                ),
            )
        }
    }

    private fun RobotCommand.hasSameMotionAs(other: RobotCommand): Boolean =
        direction == other.direction &&
            speed == other.speed &&
            rotation == other.rotation &&
            crouch == other.crouch

    private companion object {
        const val FRAME_INTERVAL_MS = 16L
    }
}

/**
 * What the safety controller is told about hand tracking this tick.
 *
 * Gesture control passes the real detection confidence and frame rate, so the robot stops when tracking
 * becomes unreliable. Brief motion-blur dips while the same pose stays visible are already held at the
 * confidence floor upstream (see onHandFrame), so they do not stop it. A held manual button does not depend
 * on the camera at all: its confidence is 1 and the frame-rate check is skipped (0 = not applicable).
 */
internal fun safetySignals(confidence: Float, detectionFps: Int, manual: Boolean) = SafetySignals(
    confidence = confidence,
    detectionFps = if (manual) 0 else detectionFps,
    requireRobotLink = false,
)
