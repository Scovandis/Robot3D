package com.experimental.robot.data.camera

import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher

/**
 * The only thread that ever touches a [UsbCamera]: DirectShow objects must stay on the thread that made
 * them, and running everything here also means one user of the camera waits until the last one released it.
 */
internal val CameraThread = Executors.newSingleThreadExecutor { task ->
    Thread(task, "usb-camera").apply { isDaemon = true }
}.asCoroutineDispatcher()
