package com.experimental.robot.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.experimental.robot.data.camera.CameraPreference
import com.experimental.robot.data.camera.CameraThread
import com.experimental.robot.data.camera.UsbCamera
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.settings_camera_in_use
import theexcerimantal.shared.generated.resources.settings_camera_item
import theexcerimantal.shared.generated.resources.settings_camera_none
import theexcerimantal.shared.generated.resources.settings_camera_rescan
import theexcerimantal.shared.generated.resources.settings_camera_searching
import theexcerimantal.shared.generated.resources.settings_camera_subtitle
import theexcerimantal.shared.generated.resources.settings_camera_title

actual val hasCameraSettings: Boolean = true

@Composable
actual fun CameraSettingsSection(modifier: Modifier) {
    val preference = CameraPreference.shared
    val selected by preference.selectedIndex.collectAsState()
    // null while searching. The camera panel is off-screen here, so the camera thread is free to probe.
    var cameras by remember { mutableStateOf<List<UsbCamera.Found>?>(null) }
    var scanRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(scanRequest) {
        cameras = null
        cameras = withContext(CameraThread) { UsbCamera.probe() }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RobotColors.surfaceCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.settings_camera_title),
                    color = RobotColors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(Res.string.settings_camera_subtitle),
                    color = RobotColors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            val searching = cameras == null
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, RobotColors.accent.copy(alpha = if (searching) 0.25f else 0.7f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !searching, role = Role.Button) { scanRequest++ }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.settings_camera_rescan),
                    color = RobotColors.accent.copy(alpha = if (searching) 0.4f else 1f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        val found = cameras
        when {
            found == null -> Message(stringResource(Res.string.settings_camera_searching))
            found.isEmpty() -> Message(stringResource(Res.string.settings_camera_none))
            else -> {
                // The camera panel falls back to the first camera when the chosen one is gone: show that one as in use.
                val inUse = found.firstOrNull { it.index == selected }?.index ?: found.first().index
                found.forEach { camera ->
                    CameraOption(
                        camera = camera,
                        inUse = camera.index == inUse,
                        onSelect = { preference.select(camera.index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text = text, color = RobotColors.textSecondary, fontSize = 12.sp)
}

@Composable
private fun CameraOption(camera: UsbCamera.Found, inUse: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (inUse) RobotColors.accent.copy(alpha = 0.10f) else RobotColors.surfaceSolid)
            .border(1.dp, if (inUse) RobotColors.accent else RobotColors.textSecondary.copy(alpha = 0.25f), shape)
            .selectable(selected = inUse, role = Role.RadioButton, onClick = onSelect)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 128.dp, height = 72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RobotColors.background),
        ) {
            camera.snapshot?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(width = 128.dp, height = 72.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(Res.string.settings_camera_item, camera.index + 1),
                color = RobotColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            if (camera.width > 0) {
                Text(
                    text = "${camera.width} × ${camera.height}",
                    color = RobotColors.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
        if (inUse) {
            Text(
                text = stringResource(Res.string.settings_camera_in_use),
                color = RobotColors.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
