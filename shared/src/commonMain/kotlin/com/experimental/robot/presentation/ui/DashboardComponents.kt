package com.experimental.robot.presentation.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.experimental.robot.domain.motion.RobotRoom
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.domain.model.HandLandmarkIndex
import com.experimental.robot.domain.model.HaltMode
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.presentation.viewmodel.RobotRenderMode
import com.experimental.robot.presentation.viewmodel.RobotUiState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.camera_preview_title
import theexcerimantal.shared.generated.resources.confidence_tier_locked
import theexcerimantal.shared.generated.resources.current_action_label
import theexcerimantal.shared.generated.resources.command_active
import theexcerimantal.shared.generated.resources.edit_label
import theexcerimantal.shared.generated.resources.emergency_stop_hint_active
import theexcerimantal.shared.generated.resources.emergency_stop_hint_locked
import theexcerimantal.shared.generated.resources.emergency_stop_title
import theexcerimantal.shared.generated.resources.gesture_hand_info_title
import theexcerimantal.shared.generated.resources.gesture_map_title
import theexcerimantal.shared.generated.resources.hand_detected
import theexcerimantal.shared.generated.resources.hand_not_detected
import theexcerimantal.shared.generated.resources.ic_gesture_backward
import theexcerimantal.shared.generated.resources.ic_gesture_crouch
import theexcerimantal.shared.generated.resources.ic_gesture_forward
import theexcerimantal.shared.generated.resources.ic_gesture_idle
import theexcerimantal.shared.generated.resources.ic_gesture_rotate_left
import theexcerimantal.shared.generated.resources.ic_gesture_rotate_right
import theexcerimantal.shared.generated.resources.label_confidence
import theexcerimantal.shared.generated.resources.label_fingers_open
import theexcerimantal.shared.generated.resources.label_gesture
import theexcerimantal.shared.generated.resources.label_stability
import theexcerimantal.shared.generated.resources.mode_view_title
import theexcerimantal.shared.generated.resources.nav_home
import theexcerimantal.shared.generated.resources.nav_calibration
import theexcerimantal.shared.generated.resources.nav_not_connected
import theexcerimantal.shared.generated.resources.nav_robot_label
import theexcerimantal.shared.generated.resources.nav_settings
import theexcerimantal.shared.generated.resources.real_robot_label
import theexcerimantal.shared.generated.resources.simulation_label
import theexcerimantal.shared.generated.resources.speed_label
import theexcerimantal.shared.generated.resources.standby_idle
import theexcerimantal.shared.generated.resources.status_connected
import theexcerimantal.shared.generated.resources.status_label
import theexcerimantal.shared.generated.resources.status_simulation_mode
import theexcerimantal.shared.generated.resources.status_system_ready
import theexcerimantal.shared.generated.resources.status_waiting_hand
import theexcerimantal.shared.generated.resources.telemetry_camera_fps
import theexcerimantal.shared.generated.resources.telemetry_detail
import theexcerimantal.shared.generated.resources.telemetry_detection_fps
import theexcerimantal.shared.generated.resources.telemetry_finger_count
import theexcerimantal.shared.generated.resources.telemetry_hand_position
import theexcerimantal.shared.generated.resources.telemetry_position
import theexcerimantal.shared.generated.resources.telemetry_render_fps
import theexcerimantal.shared.generated.resources.telemetry_rotation_y
import theexcerimantal.shared.generated.resources.telemetry_scale_y
import theexcerimantal.shared.generated.resources.telemetry_source
import theexcerimantal.shared.generated.resources.telemetry_title
import theexcerimantal.shared.generated.resources.tips_text
import theexcerimantal.shared.generated.resources.top_bar_subtitle
import theexcerimantal.shared.generated.resources.top_bar_title
import theexcerimantal.shared.generated.resources.view_2d_label
import theexcerimantal.shared.generated.resources.view_3d_label

@Composable
fun TopDashboardBar(
    state: RobotUiState,
    onSettingsClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (maxWidth >= 720.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TopBarBrand(modifier = Modifier.weight(1f))
                TopBarStatusPill(state = state)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    TopBarActions(onSettingsClick = onSettingsClick, onMenuClick = onMenuClick)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TopBarBrand(modifier = Modifier.weight(1f))
                    TopBarActions(onSettingsClick = onSettingsClick, onMenuClick = onMenuClick)
                }
                TopBarStatusPill(state = state, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TopBarBrand(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E1438))
                .border(1.dp, Color(0xFF8B5CF6), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            RobotLogoIcon(modifier = Modifier.size(24.dp), color = Color(0xFFA78BFA))
        }

        Column {
            Text(
                text = stringResource(Res.string.top_bar_title),
                color = RobotColors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.top_bar_subtitle),
                color = RobotColors.accentCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TopBarStatusPill(state: RobotUiState, modifier: Modifier = Modifier) {
    val ready = !state.halt.blocksMovement
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xEE0D172A))
            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (maxWidth >= 340.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                StatusReadyChip(state = state, ready = ready)
                Text(text = "|", color = Color(0xFF334155), fontSize = 12.sp)
                StatusHandLabel(
                    handDetected = state.handDetected,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(text = "|", color = Color(0xFF334155), fontSize = 12.sp)
                StatusSimModeChip(modifier = Modifier.weight(1f, fill = false))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    StatusReadyChip(state = state, ready = ready)
                    Text(text = "|", color = Color(0xFF334155), fontSize = 11.sp)
                    StatusHandLabel(
                        handDetected = state.handDetected,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                StatusSimModeChip()
            }
        }
    }
}

@Composable
private fun StatusReadyChip(state: RobotUiState, ready: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (ready) Color(0xFF10B981) else Color(0xFFEF4444)),
        )
        Text(
            text = if (ready) stringResource(Res.string.status_system_ready) else stringResource(state.halt.labelRes()),
            color = if (ready) Color(0xFF10B981) else Color(0xFFEF4444),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusHandLabel(handDetected: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = if (handDetected) stringResource(Res.string.status_connected) else stringResource(Res.string.status_waiting_hand),
        color = if (handDetected) RobotColors.textPrimary else RobotColors.textSecondary,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun StatusSimModeChip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ScreenMonitorIcon(modifier = Modifier.size(13.dp), color = RobotColors.textSecondary)
        Text(
            text = stringResource(Res.string.status_simulation_mode),
            color = RobotColors.textSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopBarActions(onSettingsClick: () -> Unit, onMenuClick: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F1E36))
                .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(12.dp))
                .clickable { onSettingsClick() },
            contentAlignment = Alignment.Center,
        ) {
            GearIcon(modifier = Modifier.size(22.dp), color = RobotColors.textSecondary)
        }

        if (onMenuClick != null) Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F1E36))
                .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(12.dp))
                .clickable { onMenuClick() },
            contentAlignment = Alignment.Center,
        ) {
            HamburgerIcon(modifier = Modifier.size(22.dp), color = RobotColors.textSecondary)
        }
    }
}

@Composable
fun KameraPreviewCard(
    state: RobotUiState,
    stream: HandLandmarkStream,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surface)
            .border(1.dp, RobotColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981)),
            )
            Text(
                text = stringResource(Res.string.camera_preview_title),
                color = RobotColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF070D19))
                .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(10.dp)),
        ) {
            val frameAspect by stream.frameAspect.collectAsState()
            CameraFeed(stream = stream, modifier = Modifier.fillMaxSize())
            HandSkeletonOverlay(
                landmarks = state.landmarks,
                accent = RobotColors.forAction(state.stableAction),
                frameAspect = frameAspect,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC070D19))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "FPS ${state.frameRates.camera.coerceAtLeast(state.frameRates.detection)}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun TelemetryCard(
    state: RobotUiState,
    onDetailClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surface)
            .border(1.dp, RobotColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TelemetryHeaderIcon(modifier = Modifier.size(15.dp), color = Color(0xFF38BDF8))
                Text(
                    text = stringResource(Res.string.telemetry_title),
                    color = RobotColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (onDetailClick != null) Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F1E36))
                    .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(8.dp))
                    .clickable { onDetailClick() }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SlidersIcon(modifier = Modifier.size(11.dp), color = RobotColors.textSecondary)
                    Text(
                        text = stringResource(Res.string.telemetry_detail),
                        color = RobotColors.textSecondary,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        val wrist = state.landmarks.getOrNull(HandLandmarkIndex.WRIST)
        val posX = wrist?.let { (it.x * 100).toInt() / 100f } ?: 0.50f
        val posY = wrist?.let { (it.y * 100).toInt() / 100f } ?: 0.50f
        val robotX = (RobotRoom.toWorld(state.robot.positionX) * 100).toInt() / 100f
        val robotZ = (RobotRoom.toWorld(state.robot.positionZ) * 100).toInt() / 100f
        val rotY = state.robot.rotationY.toInt()
        val scaleY = (state.robot.scaleY * 100).toInt() / 100f

        Column(
            modifier = Modifier
                .heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            TelemetryItemRow(
                iconColor = Color(0xFF0284C7),
                label = stringResource(Res.string.telemetry_camera_fps),
                value = "${state.frameRates.camera.coerceAtLeast(state.frameRates.detection)} fps",
                iconType = TelemetryIconType.CAMERA,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF2563EB),
                label = stringResource(Res.string.telemetry_detection_fps),
                value = "${state.frameRates.detection} fps",
                iconType = TelemetryIconType.DETECTION,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF8B5CF6),
                label = stringResource(Res.string.telemetry_render_fps),
                value = "${state.frameRates.render} fps",
                iconType = TelemetryIconType.RENDER,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF0D9488),
                label = stringResource(Res.string.telemetry_hand_position),
                value = "$posX , $posY",
                iconType = TelemetryIconType.POSITION,
            )
            TelemetryItemRow(
                iconColor = Color(0xFFD97706),
                label = stringResource(Res.string.telemetry_rotation_y),
                value = "$rotY°",
                iconType = TelemetryIconType.ROTATION,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF3B82F6),
                label = stringResource(Res.string.telemetry_scale_y),
                value = "$scaleY",
                iconType = TelemetryIconType.SCALE,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF06B6D4),
                label = stringResource(Res.string.telemetry_position),
                value = "$robotX , $robotZ m",
                iconType = TelemetryIconType.DISTANCE,
            )
            TelemetryItemRow(
                iconColor = Color(0xFFEA580C),
                label = stringResource(Res.string.telemetry_finger_count),
                value = "${state.fingers.totalExtendedCount}",
                iconType = TelemetryIconType.FINGERS,
            )
            TelemetryItemRow(
                iconColor = Color(0xFF059669),
                label = stringResource(Res.string.telemetry_source),
                value = "MEDIAPIPE",
                iconType = TelemetryIconType.SOURCE,
            )
        }
    }
}

enum class TelemetryIconType { CAMERA, DETECTION, RENDER, POSITION, ROTATION, SCALE, DISTANCE, FINGERS, SOURCE }

@Composable
private fun TelemetryItemRow(
    iconColor: Color,
    label: String,
    value: String,
    iconType: TelemetryIconType,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(11.dp)) {
                drawCircle(color = iconColor, radius = size.minDimension / 2.6f)
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = label,
            color = RobotColors.textSecondary,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
        )

        Text(
            text = value,
            color = RobotColors.textPrimary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun TipsCard(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0F1E36))
            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LightbulbIcon(modifier = Modifier.size(20.dp), color = Color(0xFFFBBF24))
        Text(
            text = stringResource(Res.string.tips_text),
            color = Color(0xFFCBD5E1),
            fontSize = 10.sp,
            lineHeight = 14.sp,
        )
    }
}

@Composable
fun CenterActionDeck(
    state: RobotUiState,
    onEmergencyStop: () -> Unit,
    onReset: () -> Unit = {},
    showEmergencyStop: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xEE0D172A))
            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        if (maxWidth >= 460.dp && showEmergencyStop) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CurrentActionPanel(state = state, modifier = Modifier.weight(1.1f))
                CommandStatusPanel(state = state, modifier = Modifier.weight(1f))
                EmergencyStopPanel(
                    latched = state.latched,
                    onEmergencyStop = onEmergencyStop,
                    stacked = true,
                    modifier = Modifier.weight(1.05f).heightIn(min = 84.dp),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CurrentActionPanel(state = state, modifier = Modifier.weight(1f).fillMaxHeight())
                    CommandStatusPanel(state = state, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                if (showEmergencyStop) {
                    EmergencyStopPanel(
                        latched = state.latched,
                        onEmergencyStop = onEmergencyStop,
                        stacked = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrentActionPanel(state: RobotUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0B1426))
            .border(1.dp, Color(0xFF1A3258), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.current_action_label),
            color = RobotColors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val actionColor = if (state.halt.blocksMovement) RobotColors.danger else RobotColors.forAction(state.stableAction)

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(actionColor.copy(alpha = 0.18f))
                    .border(1.dp, actionColor.copy(alpha = 0.60f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                ActionDirectionIcon(action = state.stableAction, color = actionColor, modifier = Modifier.size(20.dp))
            }

            Text(
                text = if (state.halt.blocksMovement) stringResource(state.halt.labelRes()) else stringResource(state.stableAction.labelRes()),
                color = actionColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniProgressBar(
                progress = if (state.halt.blocksMovement) 0f else state.command.speed,
                barColor = if (state.halt.blocksMovement) RobotColors.danger else Color(0xFF00F5A0),
                modifier = Modifier.weight(1f).height(6.dp),
            )
            Text(
                text = "${((if (state.halt.blocksMovement) 0f else state.command.speed) * 100).toInt()}%",
                color = RobotColors.textPrimary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CommandStatusPanel(state: RobotUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0B1426))
            .border(1.dp, Color(0xFF1A3258), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.status_label),
            color = RobotColors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )

        val active = state.command.isMoving || state.command.isRotating
        val statusLabel = when {
            state.latched -> stringResource(state.halt.labelRes())
            state.halt == HaltMode.STOP -> stringResource(state.stopReason.labelRes())
            active -> stringResource(Res.string.command_active)
            else -> stringResource(Res.string.standby_idle)
        }
        val statusColor = when {
            state.halt.blocksMovement -> RobotColors.danger
            active -> Color(0xFF10B981)
            else -> Color(0xFF38BDF8)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor),
            )
            Text(
                text = statusLabel,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpeedometerIcon(modifier = Modifier.size(24.dp), color = Color(0xFF00E5FF))
            Column {
                Text(
                    text = stringResource(Res.string.speed_label),
                    color = RobotColors.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${(state.command.speed * 100).toInt()}%",
                    color = RobotColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun EmergencyStopPanel(
    latched: Boolean,
    onEmergencyStop: () -> Unit,
    stacked: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFDC2626), Color(0xFF991B1B)),
                ),
            )
            .border(1.5.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp))
            .clickable { onEmergencyStop() }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val title = stringResource(Res.string.emergency_stop_title)
        val hint = if (latched) stringResource(Res.string.emergency_stop_hint_locked) else stringResource(Res.string.emergency_stop_hint_active)
        if (stacked) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                WarningTriangleIcon(modifier = Modifier.size(24.dp), color = Color.White)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = hint,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WarningTriangleIcon(modifier = Modifier.size(24.dp), color = Color.White)
                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                    )
                    Text(
                        text = hint,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun PetaGesturGrid(
    activeAction: RobotAction,
    onGestureClick: (RobotAction) -> Unit = {},
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surface)
            .border(1.dp, RobotColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HandWaveHeaderIcon(modifier = Modifier.size(15.dp), color = Color(0xFF38BDF8))
                Text(
                    text = stringResource(Res.string.gesture_map_title),
                    color = RobotColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (onEditClick != null) Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F1E36))
                    .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(8.dp))
                    .clickable { onEditClick() }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PencilIcon(modifier = Modifier.size(11.dp), color = RobotColors.textSecondary)
                    Text(
                        text = stringResource(Res.string.edit_label),
                        color = RobotColors.textSecondary,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GestureCardItem(
                number = "1",
                action = RobotAction.IDLE,
                label = stringResource(RobotAction.IDLE.labelRes()),
                subtitle = stringResource(RobotAction.IDLE.subtitleRes()),
                isActive = activeAction == RobotAction.IDLE,
                onClick = { onGestureClick(RobotAction.IDLE) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            GestureCardItem(
                number = "2",
                action = RobotAction.MOVE_FORWARD,
                label = stringResource(RobotAction.MOVE_FORWARD.labelRes()),
                subtitle = stringResource(RobotAction.MOVE_FORWARD.subtitleRes()),
                isActive = activeAction == RobotAction.MOVE_FORWARD,
                onClick = { onGestureClick(RobotAction.MOVE_FORWARD) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            GestureCardItem(
                number = "3",
                action = RobotAction.MOVE_BACKWARD,
                label = stringResource(RobotAction.MOVE_BACKWARD.labelRes()),
                subtitle = stringResource(RobotAction.MOVE_BACKWARD.subtitleRes()),
                isActive = activeAction == RobotAction.MOVE_BACKWARD,
                onClick = { onGestureClick(RobotAction.MOVE_BACKWARD) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GestureCardItem(
                number = "4",
                action = RobotAction.ROTATE_LEFT,
                label = stringResource(RobotAction.ROTATE_LEFT.labelRes()),
                subtitle = stringResource(RobotAction.ROTATE_LEFT.subtitleRes()),
                isActive = activeAction == RobotAction.ROTATE_LEFT,
                onClick = { onGestureClick(RobotAction.ROTATE_LEFT) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            GestureCardItem(
                number = "5",
                action = RobotAction.ROTATE_RIGHT,
                label = stringResource(RobotAction.ROTATE_RIGHT.labelRes()),
                subtitle = stringResource(RobotAction.ROTATE_RIGHT.subtitleRes()),
                isActive = activeAction == RobotAction.ROTATE_RIGHT,
                onClick = { onGestureClick(RobotAction.ROTATE_RIGHT) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            GestureCardItem(
                number = "6",
                action = RobotAction.CROUCH,
                label = stringResource(RobotAction.CROUCH.labelRes()),
                subtitle = stringResource(RobotAction.CROUCH.subtitleRes()),
                isActive = activeAction == RobotAction.CROUCH,
                onClick = { onGestureClick(RobotAction.CROUCH) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

private fun gestureImageResFor(action: RobotAction): DrawableResource? = when (action) {
    RobotAction.IDLE -> Res.drawable.ic_gesture_idle
    RobotAction.MOVE_FORWARD -> Res.drawable.ic_gesture_forward
    RobotAction.MOVE_BACKWARD -> Res.drawable.ic_gesture_backward
    RobotAction.ROTATE_LEFT -> Res.drawable.ic_gesture_rotate_left
    RobotAction.ROTATE_RIGHT -> Res.drawable.ic_gesture_rotate_right
    RobotAction.CROUCH -> Res.drawable.ic_gesture_crouch
}

@Composable
private fun GestureCardItem(
    number: String,
    action: RobotAction,
    label: String,
    subtitle: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isActive) Color(0xFF00F5A0) else Color(0xFF1E3A5F)
    val bgColor = if (isActive) Color(0xFF0A2624) else Color(0xFF0B1426)

    Column(
        modifier = modifier
            .heightIn(min = 118.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isActive) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 15.dp, minHeight = 15.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isActive) Color(0xFF10B981) else Color(0xFF1E293B)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        val gestureImage = gestureImageResFor(action)
        if (gestureImage != null) {
            Image(
                painter = painterResource(gestureImage),
                contentDescription = label,
                modifier = Modifier.size(36.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            HandGestureSilhouette(
                action = action,
                color = if (isActive) Color(0xFF00F5A0) else Color(0xFFFDBA74),
                modifier = Modifier.size(36.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = if (isActive) Color(0xFF00F5A0) else RobotColors.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = RobotColors.textSecondary,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GestureAndHandInfoCard(
    state: RobotUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surface)
            .border(1.dp, RobotColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EyeHeaderIcon(modifier = Modifier.size(15.dp), color = Color(0xFF38BDF8))
            Text(
                text = stringResource(Res.string.gesture_hand_info_title),
                color = RobotColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val gestureImage = gestureImageResFor(state.stableAction)
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0B182B))
                    .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (gestureImage != null) {
                    Image(
                        painter = painterResource(gestureImage),
                        contentDescription = stringResource(state.stableAction.labelRes()),
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    HandSilhouetteIcon(modifier = Modifier.size(32.dp), color = Color(0xFF00F5A0))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 150.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = stringResource(Res.string.label_gesture), color = RobotColors.textSecondary, fontSize = 10.sp)
                    Text(
                        text = stringResource(state.stableAction.labelRes()),
                        color = Color(0xFF00F5A0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = stringResource(Res.string.label_confidence), color = RobotColors.textSecondary, fontSize = 10.sp)
                    Text(
                        text = "${(state.confidence * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                MiniProgressBar(
                    progress = state.confidence,
                    barColor = Color(0xFF00E5FF),
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                )

                val stabilitySec = (state.stabilityMs / 1000f * 100).toInt() / 100f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = stringResource(Res.string.label_stability), color = RobotColors.textSecondary, fontSize = 10.sp)
                    Text(
                        text = "$stabilitySec s",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                MiniProgressBar(
                    progress = (state.stabilityMs / 1000f).coerceIn(0f, 1f),
                    barColor = Color(0xFF10B981),
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                )

                val detected = state.handDetected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (detected) Color(0x2010B981) else Color(0x2064748B))
                        .border(1.dp, if (detected) Color(0x6010B981) else Color(0x4064748B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (detected) Color(0xFF10B981) else Color(0xFF64748B)),
                        )
                        Text(
                            text = if (detected) stringResource(Res.string.hand_detected) else stringResource(Res.string.hand_not_detected),
                            color = if (detected) Color(0xFF10B981) else Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = stringResource(Res.string.label_fingers_open), color = RobotColors.textSecondary, fontSize = 10.sp)
                    Text(
                        text = if (detected) "${state.fingers.totalExtendedCount}/5" else "0/5",
                        color = RobotColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            val locked = state.locked
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (locked) Color(0xFF064E3B) else Color(0xFF1E293B))
                    .border(1.dp, if (locked) Color(0xFF10B981) else Color(0xFF334155), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    text = if (locked) stringResource(Res.string.confidence_tier_locked) else stringResource(state.confidenceTier.labelRes()),
                    color = if (locked) Color(0xFF10B981) else Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
fun ModeAndViewCard(
    state: RobotUiState,
    onToggleRenderMode: () -> Unit,
    onSelectSimulation: (() -> Unit)? = null,
    onSelectRealRobot: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surface)
            .border(1.dp, RobotColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ModeHeaderIcon(modifier = Modifier.size(15.dp), color = Color(0xFF38BDF8))
            Text(
                text = stringResource(Res.string.mode_view_title),
                color = RobotColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        var isSimMode by remember { mutableStateOf(true) }
        if (onSelectSimulation != null && onSelectRealRobot != null) Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeTogglePill(
                icon = { GamepadIcon(modifier = Modifier.size(14.dp), color = if (isSimMode) Color.White else RobotColors.textSecondary) },
                title = stringResource(Res.string.simulation_label),
                isSelected = isSimMode,
                onClick = {
                    isSimMode = true
                    onSelectSimulation()
                },
                modifier = Modifier.weight(1f),
            )
            ModeTogglePill(
                icon = { RobotLogoIcon(modifier = Modifier.size(14.dp), color = if (!isSimMode) Color.White else RobotColors.textSecondary) },
                title = stringResource(Res.string.real_robot_label),
                isSelected = !isSimMode,
                onClick = {
                    isSimMode = false
                    onSelectRealRobot()
                },
                modifier = Modifier.weight(1f),
            )
        }

        val is3D = state.renderMode == RobotRenderMode.THREE_D
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeTogglePill(
                icon = { Grid2dIcon(modifier = Modifier.size(14.dp), color = if (!is3D) Color.White else RobotColors.textSecondary) },
                title = stringResource(Res.string.view_2d_label),
                isSelected = !is3D,
                onClick = { if (is3D) onToggleRenderMode() },
                modifier = Modifier.weight(1f),
            )
            ModeTogglePill(
                icon = { Cube3dIcon(modifier = Modifier.size(14.dp), color = if (is3D) Color.White else RobotColors.textSecondary) },
                title = stringResource(Res.string.view_3d_label),
                isSelected = is3D,
                onClick = { if (!is3D) onToggleRenderMode() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    icon: @Composable () -> Unit,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF0F1E36)
    val border = if (isSelected) Color(0xFF3B82F6) else Color(0xFF1E3A5F)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            icon()
            Text(
                text = title,
                color = if (isSelected) Color.White else RobotColors.textSecondary,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DockTab(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isActive) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1D4ED8))
                .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                icon(Color.White)
                Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Row(
            modifier = modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            icon(RobotColors.textSecondary)
            Text(text = label, color = RobotColors.textSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun BottomNavigationDock(
    currentTab: String = "Home",
    onTabSelect: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        DockItem("Home", stringResource(Res.string.nav_home)) { color -> HomeNavIcon(modifier = Modifier.size(15.dp), color = color) },
        DockItem("Calibration", stringResource(Res.string.nav_calibration)) { color -> CrosshairNavIcon(modifier = Modifier.size(15.dp), color = color) },
        DockItem("Settings", stringResource(Res.string.nav_settings)) { color -> GearIcon(modifier = Modifier.size(15.dp), color = color) },
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Color(0xFF070D19))
            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
    ) {
        if (maxWidth >= 720.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    tabs.forEach { tab ->
                        DockTab(
                            label = tab.label,
                            isActive = currentTab == tab.key,
                            onClick = { onTabSelect(tab.key) },
                            icon = tab.icon,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F1E36))
                            .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        RobotLogoIcon(modifier = Modifier.size(18.dp), color = RobotColors.textSecondary)
                    }
                    Column {
                        Text(text = stringResource(Res.string.nav_robot_label), color = RobotColors.textSecondary, fontSize = 10.sp)
                        Text(text = stringResource(Res.string.nav_not_connected), color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    CompactDockTab(
                        label = tab.label,
                        isActive = currentTab == tab.key,
                        onClick = { onTabSelect(tab.key) },
                        icon = tab.icon,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private class DockItem(
    val key: String,
    val label: String,
    val icon: @Composable (Color) -> Unit,
)

@Composable
private fun CompactDockTab(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (isActive) Color.White else RobotColors.textSecondary
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) Color(0xFF1D4ED8) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(modifier = Modifier.size(15.dp), contentAlignment = Alignment.Center) {
            icon(color)
        }
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun MiniProgressBar(
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF1E293B)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxSize()
                .clip(RoundedCornerShape(3.dp))
                .background(barColor),
        )
    }
}

@Composable
fun RobotLogoIcon(modifier: Modifier = Modifier, color: Color = Color(0xFFFA541C)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = Color(0xFF383E4B),
            topLeft = Offset(w * 0.04f, h * 0.36f),
            size = Size(w * 0.12f, h * 0.28f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
        )
        drawRoundRect(
            color = Color(0xFF383E4B),
            topLeft = Offset(w * 0.84f, h * 0.36f),
            size = Size(w * 0.12f, h * 0.28f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
        )

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f, h * 0.12f),
        )

        drawRoundRect(
            color = Color(0xFF141820),
            topLeft = Offset(w * 0.24f, h * 0.34f),
            size = Size(w * 0.22f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFF67E8F9),
            topLeft = Offset(w * 0.26f, h * 0.36f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f),
        )

        drawRoundRect(
            color = Color(0xFF141820),
            topLeft = Offset(w * 0.54f, h * 0.34f),
            size = Size(w * 0.22f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFF67E8F9),
            topLeft = Offset(w * 0.56f, h * 0.36f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f),
        )
    }
}

@Composable
fun ScreenMonitorIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.1f, h * 0.15f),
            size = Size(w * 0.8f, h * 0.55f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
            style = Stroke(width = 1.5f),
        )
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.70f), end = Offset(w * 0.5f, h * 0.85f), strokeWidth = 1.5f)
        drawLine(color = color, start = Offset(w * 0.3f, h * 0.85f), end = Offset(w * 0.7f, h * 0.85f), strokeWidth = 1.5f)
    }
}

@Composable
fun GearIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val r = w * 0.32f
        drawCircle(color = color, radius = r, center = c, style = Stroke(width = 2f))
        drawCircle(color = color, radius = r * 0.4f, center = c)
    }
}

@Composable
fun HamburgerIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val x1 = w * 0.2f
        val x2 = w * 0.8f
        drawLine(color = color, start = Offset(x1, h * 0.30f), end = Offset(x2, h * 0.30f), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(x1, h * 0.50f), end = Offset(x2, h * 0.50f), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(x1, h * 0.70f), end = Offset(x2, h * 0.70f), strokeWidth = 2f, cap = StrokeCap.Round)
    }
}

@Composable
fun SlidersIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(color = color, start = Offset(w * 0.3f, h * 0.15f), end = Offset(w * 0.3f, h * 0.85f), strokeWidth = 1.5f)
        drawLine(color = color, start = Offset(w * 0.7f, h * 0.15f), end = Offset(w * 0.7f, h * 0.85f), strokeWidth = 1.5f)
        drawCircle(color = color, radius = 2f, center = Offset(w * 0.3f, h * 0.40f))
        drawCircle(color = color, radius = 2f, center = Offset(w * 0.7f, h * 0.65f))
    }
}

@Composable
fun PencilIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(color = color, start = Offset(w * 0.8f, h * 0.2f), end = Offset(w * 0.25f, h * 0.75f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.25f, h * 0.75f), end = Offset(w * 0.20f, h * 0.80f), strokeWidth = 2f)
    }
}

@Composable
fun LightbulbIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h * 0.42f)
        drawCircle(color = color, radius = w * 0.30f, center = c, style = Stroke(width = 1.8f))
        drawLine(color = color, start = Offset(w * 0.38f, h * 0.74f), end = Offset(w * 0.62f, h * 0.74f), strokeWidth = 1.8f)
        drawLine(color = color, start = Offset(w * 0.42f, h * 0.84f), end = Offset(w * 0.58f, h * 0.84f), strokeWidth = 1.8f)
    }
}

@Composable
fun SpeedometerIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h * 0.60f)
        drawArc(
            color = color,
            startAngle = 160f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(w * 0.15f, h * 0.15f),
            size = Size(w * 0.7f, h * 0.7f),
            style = Stroke(width = 2f, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = c,
            end = Offset(w * 0.72f, h * 0.32f),
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun WarningTriangleIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.85f)
            lineTo(w * 0.12f, h * 0.85f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 2f, join = StrokeJoin.Round))
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.38f), end = Offset(w * 0.5f, h * 0.60f), strokeWidth = 2f, cap = StrokeCap.Round)
        drawCircle(color = color, radius = 1.5f, center = Offset(w * 0.5f, h * 0.72f))
    }
}

@Composable
fun TelemetryHeaderIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(color = color, start = Offset(w * 0.2f, h * 0.85f), end = Offset(w * 0.2f, h * 0.55f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.85f), end = Offset(w * 0.5f, h * 0.25f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.8f, h * 0.85f), end = Offset(w * 0.8f, h * 0.40f), strokeWidth = 2.5f, cap = StrokeCap.Round)
    }
}

@Composable
fun HandWaveHeaderIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    HandSilhouetteIcon(modifier = modifier, color = color)
}

@Composable
fun EyeHeaderIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val path = Path().apply {
            moveTo(w * 0.1f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.15f, w * 0.9f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.85f, w * 0.1f, h * 0.5f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 1.8f))
        drawCircle(color = color, radius = w * 0.18f, center = c)
    }
}

@Composable
fun ModeHeaderIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.15f, h * 0.2f),
            size = Size(w * 0.7f, h * 0.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
            style = Stroke(width = 1.5f),
        )
        drawLine(color = color, start = Offset(w * 0.15f, h * 0.5f), end = Offset(w * 0.85f, h * 0.5f), strokeWidth = 1.5f)
    }
}

@Composable
fun GamepadIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.28f),
            size = Size(w * 0.76f, h * 0.44f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.15f, h * 0.15f),
            style = Stroke(width = 1.5f),
        )
        drawLine(color = color, start = Offset(w * 0.28f, h * 0.5f), end = Offset(w * 0.40f, h * 0.5f), strokeWidth = 1.5f)
        drawLine(color = color, start = Offset(w * 0.34f, h * 0.42f), end = Offset(w * 0.34f, h * 0.58f), strokeWidth = 1.5f)
        drawCircle(color = color, radius = 1.5f, center = Offset(w * 0.65f, h * 0.45f))
        drawCircle(color = color, radius = 1.5f, center = Offset(w * 0.72f, h * 0.55f))
    }
}

@Composable
fun Grid2dIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(color = color, topLeft = Offset(w * 0.15f, h * 0.15f), size = Size(w * 0.7f, h * 0.7f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f), style = Stroke(width = 1.5f))
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.15f), end = Offset(w * 0.5f, h * 0.85f), strokeWidth = 1.5f)
        drawLine(color = color, start = Offset(w * 0.15f, h * 0.5f), end = Offset(w * 0.85f, h * 0.5f), strokeWidth = 1.5f)
    }
}

@Composable
fun Cube3dIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val p1 = Offset(c.x, h * 0.15f)
        val p2 = Offset(w * 0.85f, h * 0.35f)
        val p3 = Offset(w * 0.85f, h * 0.75f)
        val p4 = Offset(c.x, h * 0.92f)
        val p5 = Offset(w * 0.15f, h * 0.75f)
        val p6 = Offset(w * 0.15f, h * 0.35f)

        val path = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            lineTo(p4.x, p4.y)
            lineTo(p5.x, p5.y)
            lineTo(p6.x, p6.y)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
        drawLine(color = color, start = c, end = p1, strokeWidth = 1.5f)
        drawLine(color = color, start = c, end = p3, strokeWidth = 1.5f)
        drawLine(color = color, start = c, end = p5, strokeWidth = 1.5f)
    }
}

@Composable
fun HomeNavIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.15f)
            lineTo(w * 0.88f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.88f)
            lineTo(w * 0.22f, h * 0.88f)
            lineTo(w * 0.22f, h * 0.48f)
            lineTo(w * 0.12f, h * 0.48f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
    }
}

@Composable
fun CrosshairNavIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        drawCircle(color = color, radius = w * 0.35f, center = c, style = Stroke(width = 1.5f))
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.05f), end = Offset(w * 0.5f, h * 0.95f), strokeWidth = 1.5f)
        drawLine(color = color, start = Offset(w * 0.05f, h * 0.5f), end = Offset(w * 0.95f, h * 0.5f), strokeWidth = 1.5f)
    }
}

@Composable
fun PlayNavIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        drawCircle(color = color, radius = w * 0.42f, center = c, style = Stroke(width = 1.5f))
        val path = Path().apply {
            moveTo(w * 0.42f, h * 0.32f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.68f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun HandSilhouetteIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.85f)
            lineTo(w * 0.20f, h * 0.55f)
            lineTo(w * 0.35f, h * 0.45f)
            lineTo(w * 0.38f, h * 0.15f)
            lineTo(w * 0.46f, h * 0.15f)
            lineTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.58f, h * 0.10f)
            lineTo(w * 0.62f, h * 0.18f)
            lineTo(w * 0.70f, h * 0.18f)
            lineTo(w * 0.74f, h * 0.32f)
            lineTo(w * 0.82f, h * 0.32f)
            lineTo(w * 0.80f, h * 0.65f)
            lineTo(w * 0.70f, h * 0.85f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
    }
}

@Composable
fun ActionDirectionIcon(action: RobotAction, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (action) {
            RobotAction.MOVE_FORWARD -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.15f)
                    lineTo(w * 0.82f, h * 0.52f)
                    lineTo(w * 0.62f, h * 0.52f)
                    lineTo(w * 0.62f, h * 0.88f)
                    lineTo(w * 0.38f, h * 0.88f)
                    lineTo(w * 0.38f, h * 0.52f)
                    lineTo(w * 0.18f, h * 0.52f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.MOVE_BACKWARD -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.85f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.62f, h * 0.48f)
                    lineTo(w * 0.62f, h * 0.12f)
                    lineTo(w * 0.38f, h * 0.12f)
                    lineTo(w * 0.38f, h * 0.48f)
                    lineTo(w * 0.18f, h * 0.48f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.ROTATE_LEFT -> {
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.15f, h * 0.2f),
                    size = Size(w * 0.7f, h * 0.6f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
                val arrow = Path().apply {
                    moveTo(w * 0.15f, h * 0.5f)
                    lineTo(w * 0.05f, h * 0.35f)
                    lineTo(w * 0.28f, h * 0.35f)
                    close()
                }
                drawPath(arrow, color = color)
            }
            RobotAction.ROTATE_RIGHT -> {
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.15f, h * 0.2f),
                    size = Size(w * 0.7f, h * 0.6f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
                val arrow = Path().apply {
                    moveTo(w * 0.85f, h * 0.5f)
                    lineTo(w * 0.72f, h * 0.35f)
                    lineTo(w * 0.95f, h * 0.35f)
                    close()
                }
                drawPath(arrow, color = color)
            }
            RobotAction.CROUCH -> {
                drawLine(color = color, start = Offset(w * 0.15f, h * 0.88f), end = Offset(w * 0.85f, h * 0.88f), strokeWidth = 3f)
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.75f)
                    lineTo(w * 0.75f, h * 0.45f)
                    lineTo(w * 0.25f, h * 0.45f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.IDLE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.2f, h * 0.25f),
                    size = Size(w * 0.6f, h * 0.55f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.15f, h * 0.15f),
                )
            }
        }
    }
}

@Composable
fun HandGestureSilhouette(action: RobotAction, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (action) {
            RobotAction.IDLE -> {
                val path = Path().apply {
                    moveTo(w * 0.3f, h * 0.85f)
                    lineTo(w * 0.3f, h * 0.45f)
                    quadraticTo(w * 0.3f, h * 0.25f, w * 0.5f, h * 0.25f)
                    quadraticTo(w * 0.75f, h * 0.25f, w * 0.75f, h * 0.48f)
                    lineTo(w * 0.75f, h * 0.85f)
                    close()
                }
                drawPath(path, color = color)
                drawLine(color = Color.Black.copy(alpha = 0.3f), start = Offset(w * 0.35f, h * 0.45f), end = Offset(w * 0.70f, h * 0.45f), strokeWidth = 2f)
                drawLine(color = Color.Black.copy(alpha = 0.3f), start = Offset(w * 0.35f, h * 0.60f), end = Offset(w * 0.70f, h * 0.60f), strokeWidth = 2f)
            }
            RobotAction.MOVE_FORWARD -> {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.90f)
                    lineTo(w * 0.18f, h * 0.60f)
                    lineTo(w * 0.32f, h * 0.48f)
                    lineTo(w * 0.35f, h * 0.15f)
                    lineTo(w * 0.44f, h * 0.15f)
                    lineTo(w * 0.48f, h * 0.08f)
                    lineTo(w * 0.56f, h * 0.08f)
                    lineTo(w * 0.60f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.72f, h * 0.32f)
                    lineTo(w * 0.80f, h * 0.32f)
                    lineTo(w * 0.78f, h * 0.68f)
                    lineTo(w * 0.68f, h * 0.90f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.MOVE_BACKWARD -> {
                val path = Path().apply {
                    moveTo(w * 0.3f, h * 0.15f)
                    lineTo(w * 0.7f, h * 0.15f)
                    lineTo(w * 0.7f, h * 0.55f)
                    lineTo(w * 0.55f, h * 0.55f)
                    lineTo(w * 0.55f, h * 0.92f)
                    lineTo(w * 0.42f, h * 0.92f)
                    lineTo(w * 0.42f, h * 0.55f)
                    lineTo(w * 0.3f, h * 0.55f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.ROTATE_LEFT -> {
                val path = Path().apply {
                    moveTo(w * 0.32f, h * 0.90f)
                    lineTo(w * 0.70f, h * 0.90f)
                    lineTo(w * 0.70f, h * 0.55f)
                    lineTo(w * 0.65f, h * 0.15f)
                    lineTo(w * 0.52f, h * 0.15f)
                    lineTo(w * 0.48f, h * 0.42f)
                    lineTo(w * 0.30f, h * 0.18f)
                    lineTo(w * 0.20f, h * 0.24f)
                    lineTo(w * 0.32f, h * 0.55f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.ROTATE_RIGHT -> {
                val path = Path().apply {
                    moveTo(w * 0.30f, h * 0.90f)
                    lineTo(w * 0.68f, h * 0.90f)
                    lineTo(w * 0.68f, h * 0.55f)
                    lineTo(w * 0.80f, h * 0.24f)
                    lineTo(w * 0.70f, h * 0.18f)
                    lineTo(w * 0.52f, h * 0.42f)
                    lineTo(w * 0.48f, h * 0.15f)
                    lineTo(w * 0.35f, h * 0.15f)
                    lineTo(w * 0.30f, h * 0.55f)
                    close()
                }
                drawPath(path, color = color)
            }
            RobotAction.CROUCH -> {
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.35f)
                    lineTo(w * 0.85f, h * 0.35f)
                    lineTo(w * 0.78f, h * 0.65f)
                    lineTo(w * 0.22f, h * 0.65f)
                    close()
                }
                drawPath(path, color = color)
                drawLine(color = color, start = Offset(w * 0.15f, h * 0.78f), end = Offset(w * 0.85f, h * 0.78f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
        }
    }
}
