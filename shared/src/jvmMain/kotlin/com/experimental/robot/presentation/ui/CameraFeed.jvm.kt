package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.data.TrackerStatus
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.camera_gesture_unsupported
import theexcerimantal.shared.generated.resources.camera_unavailable

@Composable
actual fun CameraFeed(
    stream: HandLandmarkStream,
    modifier: Modifier,
) {
    LaunchedEffect(Unit) {
        stream.publishStatus(
            TrackerStatus.Unsupported(getString(Res.string.camera_gesture_unsupported))
        )
    }
    Box(
        modifier = modifier.fillMaxSize().background(RobotColors.surfaceSolid),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.camera_unavailable),
            color = RobotColors.textSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(8.dp),
        )
    }
}
