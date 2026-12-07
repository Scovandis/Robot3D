package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import kotlin.math.pow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.robot_stage_view_hint
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.experimental.robot.di.RobotGraph
import com.experimental.robot.presentation.viewmodel.RobotControlViewModel
import com.experimental.robot.presentation.viewmodel.RobotRenderMode
import com.experimental.robot.presentation.viewmodel.RobotUiState

@Preview(device = "spec:width=1280dp,height=800dp,dpi=240")
@Composable
fun RobotControlScreen(
    modifier: Modifier = Modifier,
    viewModel: RobotControlViewModel = viewModel { RobotGraph.createRobotControlViewModel() },
    onNavigateToSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(RobotColors.background)
            .safeDrawingPadding(),
    ) {
        val isWideScreen = maxWidth >= 860.dp
        val stageHeight = (maxHeight * 0.45f).coerceIn(200.dp, 360.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            TopDashboardBar(
                state = state,
                onSettingsClick = onNavigateToSettings,
            )

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .width(280.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KameraPreviewCard(
                            state = state,
                            stream = RobotGraph.handLandmarkStream,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TelemetryCard(
                            state = state,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TipsCard(modifier = Modifier.fillMaxWidth())
                    }

                    RobotStage(
                        state = state,
                        onPinchZoom = viewModel::zoomBy,
                        onOrbit = viewModel::orbitBy,
                        onResetView = viewModel::resetCameraView,
                        onToggleRenderMode = viewModel::toggleRenderMode,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF070D19))
                            .border(1.dp, Color(0xFF162A48), RoundedCornerShape(16.dp)),
                    )

                    Column(
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PetaGesturGrid(
                            activeAction = state.stableAction,
                            onGestureClick = { action ->
                                viewModel.onGestureCardClicked(action)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GestureAndHandInfoCard(
                            state = state,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ModeAndViewCard(
                            state = state,
                            onToggleRenderMode = viewModel::toggleRenderMode,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RobotStage(
                        state = state,
                        onPinchZoom = viewModel::zoomBy,
                        onOrbit = viewModel::orbitBy,
                        onResetView = viewModel::resetCameraView,
                        onToggleRenderMode = viewModel::toggleRenderMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stageHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF070D19))
                            .border(1.dp, Color(0xFF162A48), RoundedCornerShape(16.dp)),
                    )

                    KameraPreviewCard(
                        state = state,
                        stream = RobotGraph.handLandmarkStream,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    PetaGesturGrid(
                        activeAction = state.stableAction,
                        onGestureClick = { action -> viewModel.onGestureCardClicked(action) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    GestureAndHandInfoCard(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    TelemetryCard(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    ModeAndViewCard(
                        state = state,
                        onToggleRenderMode = viewModel::toggleRenderMode,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    TipsCard(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        state.calibration?.let { calibration ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.70f))
                    // Consume all unconsumed taps and drags so underlying cards/stage cannot be triggered.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                CalibrationOverlay(
                    calibration = calibration,
                    onNext = viewModel::advanceCalibration,
                    onCancel = viewModel::cancelCalibration,
                )
            }
        }
    }
}

/** Zoom per wheel notch: 10%, so a few notches go from the robot to the whole room. */
private const val SCROLL_ZOOM_STEP = 1.1f

/** Largest scroll delta used from one event, so a fast-spinning or free-wheeling mouse cannot jump the camera. */
private const val MAX_SCROLL_NOTCHES = 5f

/**
 * Pinch-style zoom factor for a scroll of [deltaY] wheel notches: scrolling up (negative) zooms in (> 1),
 * scrolling down zooms out (< 1). Touchpads send fractions of a notch and zoom smoothly.
 */
internal fun scrollZoomScale(deltaY: Float): Float =
    SCROLL_ZOOM_STEP.pow(-deltaY.coerceIn(-MAX_SCROLL_NOTCHES, MAX_SCROLL_NOTCHES))

@Composable
private fun RobotStage(
    state: RobotUiState,
    onPinchZoom: (Float) -> Unit,
    onOrbit: (Float, Float) -> Unit,
    onResetView: () -> Unit,
    onToggleRenderMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveMode = if (LocalInspectionMode.current) RobotRenderMode.THREE_D else state.renderMode
    val currentOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val currentOnOrbit by rememberUpdatedState(onOrbit)
    val currentOnResetView by rememberUpdatedState(onResetView)

    Box(
        modifier = modifier
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { currentOnResetView() }) }
            .pointerInput(Unit) {
                // Mouse wheel / touchpad scroll zooms like a pinch, and is consumed so the page does not scroll.
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Scroll) continue
                        val deltaY = event.changes.sumOf { it.scrollDelta.y.toDouble() }.toFloat()
                        if (deltaY != 0f) currentOnPinchZoom(scrollZoomScale(deltaY))
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .pointerInput(Unit) {
            // Initial pass so the stage owns its drags and pinches before the page scroll sees them.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var pinched = false
                var dragging = false
                var travelled = 0f
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2) {
                        pinched = true
                        val scale = event.calculateZoom()
                        if (scale != 1f) currentOnPinchZoom(scale)
                        event.changes.forEach { it.consume() }
                    } else if (pressed.size == 1 && !pinched) {
                        // A finger left over after a pinch must not turn into a sudden orbit jump.
                        val change = pressed.first()
                        val delta = change.position - change.previousPosition
                        if (!dragging) {
                            travelled += delta.getDistance()
                            dragging = travelled > viewConfiguration.touchSlop || change.id != down.id
                        }
                        if (dragging && delta != Offset.Zero) {
                            currentOnOrbit(delta.x, delta.y)
                            change.consume()
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
    ) {
        when (effectiveMode) {
            RobotRenderMode.THREE_D -> Robot3dCanvas(
                state = state.robot,
                accent = RobotColors.forAction(state.stableAction),
                cameraDistance = state.cameraDistance,
                cameraYaw = state.cameraYaw,
                cameraPitch = state.cameraPitch,
                cameraFocusX = state.cameraFocusX,
                cameraFocusZ = state.cameraFocusZ,
                modifier = Modifier.fillMaxSize(),
            )

            RobotRenderMode.TWO_D -> RobotCanvas(
                state = state.robot,
                cameraDistance = state.cameraDistance,
                modifier = Modifier.fillMaxSize(),
            )
        }

        StageViewToggle(
            mode = effectiveMode,
            onSelect = { onToggleRenderMode() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp),
        )

        // Double-tap reset only exists for the 3D camera, and in 2D the hint would cover the heading arrow.
        if (effectiveMode == RobotRenderMode.THREE_D) {
            Text(
                text = stringResource(Res.string.robot_stage_view_hint),
                color = RobotColors.textSecondary,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
