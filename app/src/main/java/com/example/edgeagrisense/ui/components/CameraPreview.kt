package com.example.edgeagrisense.ui.components

import android.content.Context
import android.util.Log
import android.util.Rational
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Caches ProcessCameraProvider initialization so opening the scanner binds immediately. */
object CameraProviderCache {
    @Volatile
    private var cachedProvider: ProcessCameraProvider? = null

    fun warmup(context: Context) {
        if (cachedProvider != null) return
        val appContext = context.applicationContext
        val future = ProcessCameraProvider.getInstance(appContext)
        future.addListener({
            runCatching { cachedProvider = future.get() }
        }, ContextCompat.getMainExecutor(appContext))
    }

    suspend fun get(context: Context): ProcessCameraProvider {
        cachedProvider?.let { return it }
        return suspendCoroutine { continuation ->
            val appContext = context.applicationContext
            val future = ProcessCameraProvider.getInstance(appContext)
            future.addListener({
                val provider = future.get()
                cachedProvider = provider
                continuation.resume(provider)
            }, ContextCompat.getMainExecutor(appContext))
        }
    }
}

@Composable
fun CameraPreview(
    imageCapture: ImageCapture,
    torchEnabled: Boolean,
    onStreamingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(previewView, lifecycleOwner) {
        val observer = Observer<PreviewView.StreamState> { state ->
            onStreamingChanged(state == PreviewView.StreamState.STREAMING)
        }
        previewView.previewStreamState.observe(lifecycleOwner, observer)
        onDispose {
            previewView.previewStreamState.removeObserver(observer)
            onStreamingChanged(false)
        }
    }

    LaunchedEffect(imageCapture, lifecycleOwner) {
        val cameraProvider = CameraProviderCache.get(context)
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        try {
            val rotation = previewView.display?.rotation ?: view.display?.rotation ?: Surface.ROTATION_0
            imageCapture.targetRotation = rotation
            val squareViewPort = ViewPort.Builder(Rational(1, 1), rotation)
                .setScaleType(ViewPort.FILL_CENTER)
                .build()
            val group = UseCaseGroup.Builder()
                .setViewPort(squareViewPort)
                .addUseCase(preview)
                .addUseCase(imageCapture)
                .build()
            cameraProvider.unbindAll()
            boundCamera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                group
            )
        } catch (exc: Exception) {
            Log.e("CameraPreview", "Use case binding failed", exc)
        }
    }

    LaunchedEffect(boundCamera, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(torchEnabled)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}
