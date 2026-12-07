package com.experimental.robot.data.camera

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.bytedeco.opencv.global.opencv_core.flip
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2RGBA
import org.bytedeco.opencv.global.opencv_imgproc.cvtColor
import org.bytedeco.opencv.global.opencv_videoio.CAP_ANY
import org.bytedeco.opencv.global.opencv_videoio.CAP_DSHOW
import org.bytedeco.opencv.global.opencv_videoio.CAP_PROP_FRAME_HEIGHT
import org.bytedeco.opencv.global.opencv_videoio.CAP_PROP_FRAME_WIDTH
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_videoio.VideoCapture
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

/**
 * A webcam or USB camera read through OpenCV. Frames come out mirrored, like the Android front camera,
 * so moving a hand to the right moves it right on screen. Not thread-safe: use from one thread.
 */
class UsbCamera private constructor(private val capture: VideoCapture) : AutoCloseable {

    private val bgr = Mat()
    private val rgba = Mat()
    private var pixels = ByteArray(0)

    /**
     * Blocks until the next frame and returns it mirrored, as BGR pixels owned by this camera: valid until
     * the next call. Null when the camera returned nothing (unplugged, busy).
     */
    fun grab(): Mat? {
        if (!capture.read(bgr) || bgr.empty()) return null
        flip(bgr, bgr, 1)
        return bgr
    }

    /** The last frame from [grab], as an image Compose can draw. */
    fun lastFrameImage(): ImageBitmap {
        cvtColor(bgr, rgba, COLOR_BGR2RGBA)

        val width = rgba.cols()
        val height = rgba.rows()
        val size = width * height * 4
        if (pixels.size != size) pixels = ByteArray(size)
        rgba.data().get(pixels)

        val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
        return Image.makeRaster(info, pixels, width * 4).toComposeImageBitmap()
    }

    override fun close() {
        capture.release()
        bgr.release()
        rgba.release()
    }

    /** A camera found by [probe]: its OS number, frame size and one frame to recognise it by. */
    class Found(val index: Int, val width: Int, val height: Int, val snapshot: ImageBitmap?)

    companion object {
        /** Frames to skip before the snapshot: webcams start dark while auto-exposure settles. */
        private const val WARM_UP_FRAMES = 10

        /**
         * Opens cameras 0, 1, 2... until one is missing (the OS numbers them without gaps) and returns what it
         * found. Slow (about a second per camera) and must run on [CameraThread] while no camera is open there.
         */
        fun probe(maxCameras: Int = 6): List<Found> = buildList {
            for (index in 0 until maxCameras) {
                val camera = open(index) ?: break
                camera.use {
                    repeat(WARM_UP_FRAMES) { _ -> it.grab() }
                    // Only a frame that was just read successfully is safe to convert.
                    val frame = it.grab()
                    add(
                        Found(
                            index = index,
                            width = frame?.cols() ?: 0,
                            height = frame?.rows() ?: 0,
                            snapshot = if (frame != null) it.lastFrameImage() else null,
                        )
                    )
                }
            }
        }

        /** Opens camera number [index] (0 = first camera the OS lists), or null if there is none. */
        fun open(index: Int, width: Int = 640, height: Int = 480): UsbCamera? {
            // DirectShow opens USB cameras quickly on Windows; Media Foundation can take seconds.
            val api = if (System.getProperty("os.name").lowercase().contains("win")) CAP_DSHOW else CAP_ANY
            val capture = VideoCapture(index, api)
            if (!capture.isOpened) {
                capture.release()
                return null
            }
            capture.set(CAP_PROP_FRAME_WIDTH, width.toDouble())
            capture.set(CAP_PROP_FRAME_HEIGHT, height.toDouble())
            return UsbCamera(capture)
        }
    }
}
