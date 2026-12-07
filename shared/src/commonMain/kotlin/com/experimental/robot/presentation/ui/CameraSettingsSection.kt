package com.experimental.robot.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Whether this platform lets the user pick the hand-tracking camera (desktop); phones always use the front camera. */
expect val hasCameraSettings: Boolean

/** The Settings section for choosing the hand-tracking camera; draws nothing where [hasCameraSettings] is false. */
@Composable
expect fun CameraSettingsSection(modifier: Modifier = Modifier)
