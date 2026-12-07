package com.experimental.robot.data.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.experimental.robot.data.FrameRateMeter
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandPoint
import com.experimental.robot.domain.model.Handedness
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class HandLandmarkerDetector(
    private val context: Context,
    private val stream: HandLandmarkStream,
) {

    @Volatile
    private var landmarker: HandLandmarker? = null

    @Volatile
    private var closed = false
    private val lifecycleLock = Any()
    private var lastTimestampMs = 0L

    private val cameraRate = FrameRateMeter()

    private var scratch: Bitmap? = null

    private fun nextTimestampMs(): Long {
        val now = SystemClock.uptimeMillis()
        lastTimestampMs = if (now > lastTimestampMs) now else lastTimestampMs + 1
        return lastTimestampMs
    }

    fun setup() {
        synchronized(lifecycleLock) {
            if (closed || landmarker != null) return
        }
        stream.publishStatus(TrackerStatus.Initializing)
        try {
            val baseOptions = BaseOptions.builder()
                .setDelegate(Delegate.CPU)
                .setModelAssetPath(MODEL_ASSET)
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, _ -> publishResult(result) }
                .setErrorListener { error ->
                    Log.e(TAG, "HandLandmarker error", error)
                    stream.publishStatus(TrackerStatus.Error(error.message ?: "kesalahan deteksi"))
                }
                .build()

            val created = HandLandmarker.createFromOptions(context, options)
            synchronized(lifecycleLock) {
                if (closed) {
                    created.close()
                    return
                }
                landmarker = created
            }
            stream.publishStatus(TrackerStatus.Running)
        } catch (t: Throwable) {
            Log.e(TAG, "Gagal memuat $MODEL_ASSET", t)
            stream.publishStatus(TrackerStatus.Error("model tidak dapat dimuat (${t.message})"))
        }
    }

    fun detect(imageProxy: ImageProxy, mirrorHorizontally: Boolean) {
        stream.publishCameraFps(cameraRate.tick(SystemClock.uptimeMillis()))

        val detector = landmarker
        if (detector == null) {
            imageProxy.close()
            return
        }
        val bitmap = try {
            imageProxy.toUprightBitmap(mirrorHorizontally)
        } catch (t: Throwable) {
            Log.w(TAG, "Konversi frame gagal", t)
            null
        } finally {
            imageProxy.close()
        }
        if (bitmap == null) return
        stream.publishFrameAspect(bitmap.width.toFloat() / bitmap.height)

        val mpImage: MPImage = BitmapImageBuilder(bitmap).build()
        detector.detectAsync(mpImage, nextTimestampMs())
    }

    fun close() {
        val toClose: HandLandmarker?
        synchronized(lifecycleLock) {
            closed = true
            toClose = landmarker
            landmarker = null
        }
        toClose?.close()
        scratch?.recycle()
        scratch = null
        cameraRate.reset()
        stream.reset()
        stream.publishStatus(TrackerStatus.Idle)
    }

    private fun ImageProxy.toUprightBitmap(mirrorHorizontally: Boolean): Bitmap {
        val plane = planes[0]
        val bufferWidth = plane.rowStride / plane.pixelStride

        val reusable = scratch?.takeIf { it.width == bufferWidth && it.height == height }
            ?: Bitmap.createBitmap(bufferWidth, height, Bitmap.Config.ARGB_8888).also {
                scratch?.recycle()
                scratch = it
            }
        reusable.copyPixelsFromBuffer(plane.buffer)

        val matrix = Matrix().apply {
            postRotate(imageInfo.rotationDegrees.toFloat())
            if (mirrorHorizontally) postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(reusable, 0, 0, width, height, matrix, true)
    }

    private fun publishResult(result: HandLandmarkerResult) {
        val hands = result.landmarks()
        if (hands.isEmpty() || hands[0].isEmpty()) {
            stream.publish(null)
            return
        }
        val points = hands[0].map { HandPoint(x = it.x(), y = it.y(), z = it.z()) }
        val category = result.handedness().firstOrNull()?.firstOrNull()
        stream.publish(
            HandFrame(
                landmarks = points,
                handedness = when (category?.categoryName()) {
                    "Left" -> Handedness.LEFT
                    "Right" -> Handedness.RIGHT
                    else -> Handedness.UNKNOWN
                },
                confidence = maxOf(category?.score() ?: 0f, MIN_DETECTED_HAND_CONFIDENCE),
                timestampMs = result.timestampMs(),
            )
        )
    }

    private companion object {
        const val TAG = "HandLandmarkerDetector"
        const val MODEL_ASSET = "hand_landmarker.task"
        // MediaPipe's handedness category score measures Left-vs-Right certainty, not hand presence;
        // once a hand passes minHandPresenceConfidence, don't let Left/Right ambiguity block locking.
        const val MIN_DETECTED_HAND_CONFIDENCE = 0.92f
    }
}
