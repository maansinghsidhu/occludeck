package io.appfactory.occludeck.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.occludeck.R
import io.appfactory.occludeck.platform.ImageStore
import java.io.File
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Full-screen CameraX diagram & lecture-note capture dialog with graceful permission fallback. */
@Composable
fun CameraCaptureDialog(imageStore: ImageStore, title: String, onCaptured: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasPermission = granted
        }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (!hasPermission) {
                PermissionFallbackBody(
                    title = title,
                    onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onDismiss = onDismiss,
                )
            } else {
                CameraPreviewBody(
                    title = title,
                    imageStore = imageStore,
                    errorMessage = cameraError,
                    onError = { cameraError = it },
                    onCaptured = onCaptured,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun PermissionFallbackBody(title: String, onRequest: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.camera_permission_rationale),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onRequest, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.camera_btn_grant))
            }
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun CameraPreviewBody(
    title: String,
    imageStore: ImageStore,
    errorMessage: String?,
    onError: (String) -> Unit,
    onCaptured: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(captureExecutor) {
        onDispose { captureExecutor.shutdown() }
    }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().apply { surfaceProvider = previewView.surfaceProvider }
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                }.onFailure {
                    onError(context.getString(R.string.camera_error_unavailable))
                }
            },
            executor,
        )
        onDispose {
            runCatching { future.get().unbindAll() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val overlayColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            Surface(shape = MaterialTheme.shapes.medium, color = overlayColor) {
                Text(title, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            Surface(shape = CircleShape, color = overlayColor) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.camera_cd_close))
                }
            }
        }
        if (errorMessage != null) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(errorMessage, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Box(modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp)) {
            FloatingActionButton(
                onClick = {
                    capturePhoto(
                        context = context,
                        imageCapture = imageCapture,
                        imageStore = imageStore,
                        captureExecutor = captureExecutor,
                        callbacks = CaptureCallbacks(onCaptured, onError),
                    )
                },
                modifier = Modifier.size(64.dp),
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = stringResource(R.string.camera_cd_capture))
            }
        }
    }
}

private data class CaptureCallbacks(val onCaptured: (String) -> Unit, val onError: (String) -> Unit)

private fun capturePhoto(
    context: android.content.Context,
    imageCapture: ImageCapture,
    imageStore: ImageStore,
    captureExecutor: ExecutorService,
    callbacks: CaptureCallbacks,
) {
    val temp = File(context.cacheDir, "cam-${UUID.randomUUID()}.jpg")
    val output = ImageCapture.OutputFileOptions.Builder(temp).build()
    val mainExecutor = ContextCompat.getMainExecutor(context)
    imageCapture.takePicture(
        output,
        captureExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                val saved = runCatching { imageStore.importFile(temp) }.getOrNull()
                temp.delete()
                mainExecutor.execute {
                    if (saved != null) {
                        callbacks.onCaptured(saved)
                    } else {
                        callbacks.onError(context.getString(R.string.camera_error_decode))
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                temp.delete()
                mainExecutor.execute {
                    callbacks.onError(exception.message ?: context.getString(R.string.camera_error_capture_failed))
                }
            }
        },
    )
}
