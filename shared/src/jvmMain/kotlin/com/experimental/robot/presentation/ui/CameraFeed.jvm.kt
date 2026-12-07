package com.experimental.robot.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.experimental.robot.data.FrameRateMeter
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.data.camera.UsbCamera
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.camera_unavailable
import theexcerimantal.shared.generated.resources.desktop_camera_not_found
import theexcerimantal.shared.generated.resources.desktop_gesture_pending

private const val NO_FRAME_RETRY_MS = 200L

@Composable
actual fun CameraFeed(
    stream: HandLandmarkStream,
    modifier: Modifier,
) {
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var cameraMissing by remember { mutableStateOf(false) }

    LaunchedEffect(stream) {
        val camera = withContext(Dispatchers.IO) { UsbCamera.open(index = 0) }
        if (camera == null) {
            cameraMissing = true
            stream.publishStatus(TrackerStatus.Unsupported(getString(Res.string.desktop_camera_not_found)))
            return@LaunchedEffect
        }
        // The camera works, but desktop hand detection is not built yet: say so instead of "waiting for hand".
        stream.publishStatus(TrackerStatus.Unsupported(getString(Res.string.desktop_gesture_pending)))

        val rate = FrameRateMeter()
        val start = System.nanoTime()
        try {
            withContext(Dispatchers.IO) {
                while (true) {
                    ensureActive()
                    val image = camera.read()
                    if (image == null) {
                        // Unplugged or busy: read() fails instantly, so back off instead of spinning a core.
                        delay(NO_FRAME_RETRY_MS)
                        continue
                    }
                    frame = image
                    stream.publishFrameAspect(image.width.toFloat() / image.height)
                    stream.publishCameraFps(rate.tick((System.nanoTime() - start) / 1_000_000))
                }
            }
        } finally {
            camera.close()
            stream.publishCameraFps(0)
        }
    }

    Box(
        modifier = modifier.fillMaxSize().background(RobotColors.surfaceSolid),
        contentAlignment = Alignment.Center,
    ) {
        val current = frame
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = stringResource(
                    if (cameraMissing) Res.string.desktop_camera_not_found else Res.string.camera_unavailable
                ),
                color = RobotColors.textSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
