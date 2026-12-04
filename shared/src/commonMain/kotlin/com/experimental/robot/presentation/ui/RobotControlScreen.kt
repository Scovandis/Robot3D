package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.experimental.robot.di.RobotGraph
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.presentation.viewmodel.RobotControlViewModel
import com.experimental.robot.presentation.viewmodel.RobotRenderMode
import com.experimental.robot.presentation.viewmodel.RobotUiState
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.halt_active_format
import theexcerimantal.shared.generated.resources.reset_robot_button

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
        val stageHeight = (maxHeight * 0.38f).coerceIn(160.dp, 300.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            TopDashboardBar(
                state = state,
                onSettingsClick = onNavigateToSettings,
            )

            if (state.latched) {
                HaltBanner(
                    state = state,
                    onReset = viewModel::resetRobot,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RobotStage(
                            state = state,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF070D19))
                                .border(1.dp, Color(0xFF162A48), RoundedCornerShape(16.dp)),
                        )

                        CenterActionDeck(
                            state = state,
                            onEmergencyStop = viewModel::onEmergencyStop,
                            onReset = viewModel::resetRobot,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stageHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF070D19))
                            .border(1.dp, Color(0xFF162A48), RoundedCornerShape(16.dp)),
                    )

                    CenterActionDeck(
                        state = state,
                        onEmergencyStop = viewModel::onEmergencyStop,
                        onReset = viewModel::resetRobot,
                        showEmergencyStop = false,
                        modifier = Modifier.fillMaxWidth(),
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

                // Keep Emergency Stop pinned in the thumb zone so it never scrolls off-screen.
                EmergencyStopPanel(
                    latched = state.latched,
                    onEmergencyStop = viewModel::onEmergencyStop,
                    stacked = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .heightIn(min = 52.dp),
                )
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

@Composable
private fun HaltBanner(
    state: RobotUiState,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xEE7F1D1D))
            .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.halt_active_format, stringResource(state.halt.labelRes())),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = stringResource(state.stopReason.labelRes()),
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
            )
        }

        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEF4444))
                .clickable(onClick = onReset)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.reset_robot_button),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun RobotStage(state: RobotUiState, modifier: Modifier = Modifier) {
    val effectiveMode = if (LocalInspectionMode.current) RobotRenderMode.THREE_D else state.renderMode

    when (effectiveMode) {
        RobotRenderMode.THREE_D -> Robot3dCanvas(
            state = state.robot,
            accent = RobotColors.forAction(state.stableAction),
            cameraDistance = state.cameraDistance,
            modifier = modifier,
        )

        RobotRenderMode.TWO_D -> RobotCanvas(
            state = state.robot,
            modifier = modifier,
        )
    }
}
