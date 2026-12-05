package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.MeyraLanguage
import com.example.ui.theme.*

private const val TAG = "CameraXCaptureView"

@Composable
fun CameraXCaptureDialog(
    selectedLang: MeyraLanguage,
    onDismiss: () -> Unit,
    onImageCaptured: (Bitmap) -> Unit,
    onSelectSample: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            color = Color.Black
        ) {
            if (hasCameraPermission) {
                CameraXLiveScannerContent(
                    selectedLang = selectedLang,
                    onDismiss = onDismiss,
                    onImageCaptured = onImageCaptured,
                    onSelectSample = onSelectSample
                )
            } else {
                CameraPermissionRequestContent(
                    selectedLang = selectedLang,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onDismiss = onDismiss,
                    onSelectSample = onSelectSample
                )
            }
        }
    }
}

@Composable
fun CameraXLiveScannerContent(
    selectedLang: MeyraLanguage,
    onDismiss: () -> Unit,
    onImageCaptured: (Bitmap) -> Unit,
    onSelectSample: ((Int) -> Unit)?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    var cameraControlInstance by remember { mutableStateOf<Camera?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        // CameraX Live PreviewView
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("camerax_preview_view"),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()

                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                        cameraControlInstance = camera
                    } catch (exc: Exception) {
                        Log.e(TAG, "Use case binding failed", exc)
                        captureError = "Camera init failed: ${exc.localizedMessage}"
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            update = { previewView ->
                // When lensFacing changes, re-bind
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()

                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                        cameraControlInstance = camera
                        if (isTorchEnabled && lensFacing == CameraSelector.LENS_FACING_BACK) {
                            camera.cameraControl.enableTorch(true)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Camera update failed", e)
                    }
                }, ContextCompat.getMainExecutor(context))
            }
        )

        // Top App Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .testTag("camerax_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Camera",
                    tint = Color.White
                )
            }

            // Lens & Torch Controls
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Torch toggle (only applicable to back camera)
                if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                    IconButton(
                        onClick = {
                            val nextTorch = !isTorchEnabled
                            isTorchEnabled = nextTorch
                            cameraControlInstance?.cameraControl?.enableTorch(nextTorch)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (isTorchEnabled) MeyraHarvestAmber else Color.Black.copy(alpha = 0.55f),
                                CircleShape
                            )
                            .testTag("camerax_torch_button")
                    ) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle Torch",
                            tint = if (isTorchEnabled) Color.Black else Color.White
                        )
                    }
                }

                // Switch Camera Lens Facing
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                        isTorchEnabled = false
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .testTag("camerax_switch_lens_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FlipCameraAndroid,
                        contentDescription = "Switch Camera",
                        tint = Color.White
                    )
                }
            }
        }

        // Center Leaf Target Viewfinder Reticle Overlay
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.5.dp, MeyraAccentHighlight, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                // Corner Guide Marks
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Default.CropSquare, contentDescription = null, tint = MeyraAccentHighlight.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
                        Icon(Icons.Default.CropSquare, contentDescription = null, tint = MeyraAccentHighlight.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Default.CropSquare, contentDescription = null, tint = MeyraAccentHighlight.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
                        Icon(Icons.Default.CropSquare, contentDescription = null, tint = MeyraAccentHighlight.copy(alpha = 0.7f), modifier = Modifier.size(24.dp))
                    }
                }

                // Crosshair Center
                Icon(
                    imageVector = Icons.Default.FilterCenterFocus,
                    contentDescription = null,
                    tint = MeyraAccentHighlight.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Text(
                    text = when (selectedLang) {
                        MeyraLanguage.AMHARIC -> "የተጎዳውን ቅጠል በካሬው ውስጥ ያስቀምጡ"
                        MeyraLanguage.OROMO -> "Baala miidhame sarara keessa galchaa"
                        else -> "Center leaf lesion or pest in viewfinder"
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Controls Bar (Shutter, Sample fallback, Error message)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Error notice if capture failed
            captureError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MeyraAlertRed.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Demo Sample Leaf Fallback Button
                if (onSelectSample != null) {
                    IconButton(
                        onClick = {
                            onSelectSample(R.drawable.img_hero_meyra_1786397995908)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            .testTag("camerax_sample_leaf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = "Use Demo Leaf Sample",
                            tint = MeyraAccentHighlight
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(50.dp))
                }

                // Shutter Button
                Surface(
                    shape = CircleShape,
                    color = if (isCapturing) Color.Gray else Color.White,
                    border = BorderStroke(4.dp, MeyraGreenPrimary),
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("camerax_shutter_button")
                ) {
                    IconButton(
                        onClick = {
                            if (isCapturing) return@IconButton
                            isCapturing = true
                            captureError = null

                            val executor = ContextCompat.getMainExecutor(context)
                            imageCapture.takePicture(
                                executor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        try {
                                            val rawBitmap = image.toBitmap()
                                            val rotation = image.imageInfo.rotationDegrees
                                            val finalBitmap = if (rotation != 0) {
                                                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                                Bitmap.createBitmap(
                                                    rawBitmap,
                                                    0,
                                                    0,
                                                    rawBitmap.width,
                                                    rawBitmap.height,
                                                    matrix,
                                                    true
                                                )
                                            } else {
                                                rawBitmap
                                            }
                                            image.close()
                                            isCapturing = false
                                            onImageCaptured(finalBitmap)
                                            onDismiss()
                                        } catch (e: Exception) {
                                            Log.e(TAG, "Bitmap processing error", e)
                                            image.close()
                                            isCapturing = false
                                            captureError = "Processing failed: ${e.localizedMessage}"
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e(TAG, "Photo capture failed", exception)
                                        isCapturing = false
                                        captureError = "Capture failed: ${exception.localizedMessage}"
                                    }
                                }
                            )
                        },
                        enabled = !isCapturing,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = MeyraGreenPrimary,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(MeyraGreenPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Capture Plant Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                // Placeholder to balance spacing
                Spacer(modifier = Modifier.size(50.dp))
            }
        }
    }
}

@Composable
fun CameraPermissionRequestContent(
    selectedLang: MeyraLanguage,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit,
    onSelectSample: ((Int) -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .padding(24.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MeyraLeafMint.copy(alpha = 0.25f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MeyraGreenPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Text(
                text = when (selectedLang) {
                    MeyraLanguage.AMHARIC -> "የካሜራ ፈቃድ ያስፈልጋል"
                    MeyraLanguage.OROMO -> "Eeyyama Kaameraa Barbaachisa"
                    else -> "Camera Access Required"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = when (selectedLang) {
                    MeyraLanguage.AMHARIC -> "የሰብል ቅጠሎችን፣ ግንዶችን እና ፍራፍሬዎችን በቀጥታ ፎቶ አንስተው የበሽታ ምርመራ ለማግኘት ካሜራውን ይፍቀዱ።"
                    MeyraLanguage.OROMO -> "Baala midhaanii fi mallattoolee dhukkubaa suuraan waraabanii qorachuuf kaameraa eeyyamaa."
                    else -> "Meyra Digital Plant Health Clinic uses CameraX to capture infected crop foliage, stems, and fruits for instant AI pathology diagnosis."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MeyraTextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("grant_camera_permission_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MeyraGreenPrimary)
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (selectedLang) {
                        MeyraLanguage.AMHARIC -> "ፈቃድ ስጥ"
                        MeyraLanguage.OROMO -> "Eeyyami"
                        else -> "Grant Camera Permission"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            if (onSelectSample != null) {
                OutlinedButton(
                    onClick = {
                        onSelectSample(R.drawable.img_hero_meyra_1786397995908)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Eco, contentDescription = null, tint = MeyraGreenPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use Demo Leaf Sample")
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel", color = MeyraTextMuted)
            }
        }
    }
}
