package com.experimental.robot.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.experimental.robot.data.camera.CameraPreference
import com.experimental.robot.data.camera.CameraThread
import com.experimental.robot.data.camera.UsbCamera
import com.experimental.robot.data.hand.OpenCvHandTracker
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.camera_unavailable
import theexcerimantal.shared.generated.resources.desktop_camera_not_found

private const val NO_FRAME_RETRY_MS = 200L

/** Loaded once, then reused by every camera panel; touched only on [CameraThread]. */
private var handTracker: Result<OpenCvHandTracker>? = null

/** The hand tracker, or null (with an error status published) if its models cannot be loaded. Call on [CameraThread]. */
private fun loadHandTracker(stream: HandLandmarkStream): OpenCvHandTracker? {
    stream.publishStatus(TrackerStatus.Initializing)
    val loaded = handTracker ?: runCatching { OpenCvHandTracker.load() }.also { handTracker = it }
    return loaded.fold(
        onSuccess = { tracker ->
            tracker.reset()
            stream.publishStatus(TrackerStatus.Running)
            tracker
        },
        onFailure = { error ->
            System.err.println("Hand tracker failed to load: $error")
            stream.publishStatus(TrackerStatus.Error(error.message ?: error.toString()))
            null
        },
    )
}

@Composable
actual fun CameraFeed(
    stream: HandLandmarkStream,
    modifier: Modifier,
) {
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var cameraMissing by remember { mutableStateOf(false) }
    val selectedCamera by CameraPreference.shared.selectedIndex.collectAsState()

    LaunchedEffect(stream, selectedCamera) {
        // Open, read and close all on the one camera thread: DirectShow objects must stay on the thread that
        // made them, and a panel recreated by a window resize then waits until the old capture is released.
        withContext(CameraThread) {
            val camera = CameraPreference.camerasToTry(selectedCamera).firstNotNullOfOrNull { UsbCamera.open(it) }
            if (camera == null) {
                cameraMissing = true
                stream.publishStatus(TrackerStatus.Unsupported(getString(Res.string.desktop_camera_not_found)))
                return@withContext
            }
            cameraMissing = false
            try {
                var tracker = loadHandTracker(stream)
                val rate = FrameRateMeter()
                val start = System.nanoTime()
                while (true) {
                    ensureActive()
                    val bgr = camera.grab()
                    if (bgr == null) {
                        // Unplugged or busy: grab() fails instantly, so back off instead of spinning a core.
                        // Sleep rather than delay(): suspending would let another panel open the camera meanwhile.
                        Thread.sleep(NO_FRAME_RETRY_MS)
                        continue
                    }
                    val nowMs = (System.nanoTime() - start) / 1_000_000
                    if (tracker != null) {
                        try {
                            stream.publish(tracker.track(bgr, nowMs))
                        } catch (e: RuntimeException) {
                            // A native OpenCV failure: keep the camera preview, drop gesture control.
                            System.err.println("Hand tracking stopped: $e")
                            stream.publish(null)
                            stream.publishStatus(TrackerStatus.Error(e.message ?: e.toString()))
                            tracker = null
                        }
                    }
                    val image = camera.lastFrameImage()
                    frame = image
                    stream.publishFrameAspect(image.width.toFloat() / image.height)
                    stream.publishCameraFps(rate.tick(nowMs))
                }
            } finally {
                camera.close()
                stream.reset()
                stream.publishStatus(TrackerStatus.Idle)
            }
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
