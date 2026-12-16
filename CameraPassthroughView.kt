package com.novaxr.os.core.camera

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

@Composable
fun CameraPassthroughView(
    modifier: Modifier = Modifier,
    resolutionLabel: String = "720p",
    onCameraBound: (Boolean, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, resolutionLabel) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                boundProvider = provider
                val targetSize = when (resolutionLabel) {
                    "1080p" -> Size(1920, 1080)
                    else -> Size(1280, 720)
                }
                val preview = Preview.Builder()
                    .setTargetResolution(targetSize)
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )
                onCameraBound(true, null)
            } catch (e: Exception) {
                onCameraBound(false, e.localizedMessage ?: "Camera unavailable")
            }
        }, executor)

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) { }
            onCameraBound(false, null)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
