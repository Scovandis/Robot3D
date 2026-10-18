package com.experimental.robot.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.experimental.robot.data.HandLandmarkStream

@Composable
expect fun CameraFeed(
    stream: HandLandmarkStream,
    modifier: Modifier = Modifier,
)
