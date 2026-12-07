package com.experimental.robot.presentation.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.experimental.robot.data.HandLandmarkStream
import com.experimental.robot.data.TrackerStatus
import com.experimental.robot.data.camera.HandLandmarkerDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.camera_bind_failed_format
import theexcerimantal.shared.generated.resources.camera_permission_denied
import theexcerimantal.shared.generated.resources.camera_preview_inspection
import java.util.concurrent.Executors

@Composable
actual fun CameraFeed(
    stream: HandLandmarkStream,
    modifier: Modifier,
) {
    val context = LocalContext.current
    if (LocalInspectionMode.current) {
        CameraPlaceholder(text = stringResource(Res.string.camera_preview_inspection), modifier = modifier)
        return
    }

    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (!granted) stream.publishStatus(TrackerStatus.PermissionRequired)
    }

    // Jaring pengaman: beberapa ROM (mis. MIUI/HyperOS) tidak selalu mengirim hasil dialog
    // izin kembali ke callback di atas - terutama ketika sistem sudah punya catatan izin
    // granted dari instalasi sebelumnya dan tidak benar-benar menampilkan dialog apa pun.
    // Tanpa ini, `hasPermission` bisa nyangkut di false selamanya walau OS sudah meng-grant
    // izinnya. Re-check status sebenarnya setiap kali Activity ini resume (termasuk sesaat
    // setelah dialog izin sistem ditutup, yang juga memicu ON_RESUME).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = context.hasCameraPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) {
            stream.publishStatus(TrackerStatus.PermissionRequired)
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasPermission) {
        CameraPipeline(stream = stream, modifier = modifier)
    } else {
        CameraPlaceholder(text = stringResource(Res.string.camera_permission_denied), modifier = modifier)
    }
}

@Composable
private fun CameraPipeline(stream: HandLandmarkStream, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val detector = remember { HandLandmarkerDetector(context.applicationContext, stream) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val boundProvider = remember { arrayOfNulls<ProcessCameraProvider>(1) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Release camera hardware immediately when leaving RobotControl (e.g. to Settings).
            boundProvider[0]?.unbindAll()
            boundProvider[0] = null
            runCatching { analysisExecutor.execute { detector.close() } }
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(previewView) {
        try {
            val provider = withContext(Dispatchers.IO) {
                detector.setup()
                ProcessCameraProvider.getInstance(context).get()
            }
            ensureActive()
            boundProvider[0] = provider
            val useFrontCamera = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            val selector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            val preview = Preview.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .build()
                )
                .build()
                .apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        )
                        .build()
                )
                .build()
                .apply {
                    setAnalyzer({ task -> runCatching { analysisExecutor.execute(task) } }) { imageProxy ->
                        if (analysisExecutor.isShutdown) {
                            imageProxy.close()
                        } else {
                            detector.detect(imageProxy, mirrorHorizontally = useFrontCamera)
                        }
                    }
                }

            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.e("CameraFeed", "Gagal mengikat kamera", t)
            stream.publishStatus(TrackerStatus.Error(getString(Res.string.camera_bind_failed_format, t.message ?: "")))
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun CameraPlaceholder(text: String, modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RobotColors.surfaceSolid),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = RobotColors.textSecondary,
            fontSize = 11.sp,
            modifier = Modifier.padding(8.dp),
        )
    }
}

private fun Context.hasCameraPermission(): Boolean =
    checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
