package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "MonoCameraScreen"

private enum class CameraAspectPreset(val ratioValue: Int, val previewRatio: Float) {
    RATIO_4_3(AspectRatio.RATIO_4_3, 3f / 4f),
    RATIO_16_9(AspectRatio.RATIO_16_9, 9f / 16f),
}

private val ZOOM_PRESETS = listOf(0.5f, 1.0f, 2.0f)

@Composable
fun CameraScreen(
    latestLibraryThumbnail: Bitmap?,
    onClose: () -> Unit,
    onUsePhoto: (Bitmap) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var aspectPreset by remember { mutableStateOf(CameraAspectPreset.RATIO_16_9) }
    var selectedZoomPreset by remember { mutableFloatStateOf(1.0f) }
    var isCapturing by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraUnavailableError by remember { mutableStateOf<String?>(null) }
    var flipRotationTarget by remember { mutableFloatStateOf(0f) }

    val shutterFlashAlpha = remember { Animatable(0f) }

    BackHandler {
        if (capturedBitmap != null) {
            capturedBitmap = null
        } else {
            onClose()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = loadCameraPickedBitmap(context, uri)
                if (decoded != null) {
                    capturedBitmap = decoded
                } else {
                    onCameraError("Unable to load the selected photo.")
                }
            }
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Bind CameraX Preview + ImageCapture whenever camera state changes and live preview is active
    LaunchedEffect(hasCameraPermission, lensFacing, aspectPreset, capturedBitmap == null) {
        if (!hasCameraPermission || capturedBitmap != null) {
            return@LaunchedEffect
        }
        try {
            val cameraProvider = awaitCameraProvider(context)
            val desiredSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
            val fallbackSelector = if (cameraProvider.hasCamera(desiredSelector)) {
                desiredSelector
            } else {
                val alternateFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                }
                val alternateSelector = CameraSelector.Builder()
                    .requireLensFacing(alternateFacing)
                    .build()
                if (cameraProvider.hasCamera(alternateSelector)) {
                    lensFacing = alternateFacing
                    alternateSelector
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
            }

            val aspectStrategy = when (aspectPreset) {
                CameraAspectPreset.RATIO_4_3 -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                CameraAspectPreset.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            }
            val resolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(aspectStrategy)
                .build()

            val preview = Preview.Builder()
                .setResolutionSelector(resolutionSelector)
                .build()
                .also { it.surfaceProvider = previewView.surfaceProvider }

            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setResolutionSelector(resolutionSelector)
                .setFlashMode(flashMode)
                .build()

            cameraProvider.unbindAll()
            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                fallbackSelector,
                preview,
                imageCapture,
            )
            boundCamera = camera
            imageCaptureUseCase = imageCapture
            cameraUnavailableError = null

            // Apply current zoom preset clamped cleanly to the lens hardware zoom range
            val zoomState = camera.cameraInfo.zoomState.value
            val minZoom = zoomState?.minZoomRatio ?: 1.0f
            val maxZoom = zoomState?.maxZoomRatio ?: 4.0f
            camera.cameraControl.setZoomRatio(selectedZoomPreset.coerceIn(minZoom, maxZoom))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind CameraX use cases", e)
            cameraUnavailableError = e.localizedMessage ?: "Camera preview unavailable on this device."
        }
    }

    LaunchedEffect(flashMode, imageCaptureUseCase) {
        imageCaptureUseCase?.flashMode = flashMode
    }

    LaunchedEffect(selectedZoomPreset, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        val zoomState = cam.cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1.0f
        val maxZoom = zoomState?.maxZoomRatio ?: 4.0f
        cam.cameraControl.setZoomRatio(selectedZoomPreset.coerceIn(minZoom, maxZoom))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    val capturePhoto: () -> Unit = capture@{
        val imageCapture = imageCaptureUseCase ?: return@capture
        if (isCapturing) return@capture
        isCapturing = true
        val activeLens = lensFacing

        scope.launch {
            shutterFlashAlpha.snapTo(0.75f)
            shutterFlashAlpha.animateTo(0f, animationSpec = tween(220))
        }

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    scope.launch {
                        try {
                            val processed = withContext(Dispatchers.Default) {
                                imageProxyToOrientedBitmap(
                                    image = image,
                                    mirrorHorizontally = activeLens == CameraSelector.LENS_FACING_FRONT,
                                )
                            }
                            capturedBitmap = processed
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed processing captured image", e)
                            onCameraError("Could not process captured photo. Please try again.")
                        } finally {
                            isCapturing = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Image capture failed", exception)
                    isCapturing = false
                    onCameraError(exception.localizedMessage ?: "Photo capture failed.")
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            capturedBitmap != null -> {
                val previewPhoto = capturedBitmap!!
                Box(modifier = Modifier.fillMaxSize()) {
                    AuroraLiquidBackdrop()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 76.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            elevation = 16.dp,
                            customBorderColor = Color.White.copy(alpha = 0.65f),
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Image(
                                bitmap = previewPhoto.asImageBitmap(),
                                contentDescription = "Captured photo preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(28.dp)),
                            )
                        }
                    }
                }
            }

            hasCameraPermission && cameraUnavailableError == null -> {
                // Full-screen edge-to-edge live CameraX preview
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewModifier = if (aspectPreset == CameraAspectPreset.RATIO_16_9) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspectPreset.previewRatio)
                    }
                    AndroidView(
                        factory = { previewView },
                        modifier = previewModifier.testTag("camera_preview_view"),
                    )
                }
            }

            else -> {
                // Frosted Liquid Glass permission / unavailable fallback card
                AuroraLiquidBackdrop()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(30.dp),
                        elevation = 16.dp,
                        customShadowColor = glass.orbPrimary,
                        modifier = Modifier.widthIn(max = 420.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                        ),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = cameraUnavailableError
                                    ?: stringResource(R.string.camera_permission_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.camera_permission_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (!hasCameraPermission) {
                                LiquidGlassPressableSurface(
                                    onClick = {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = 10.dp,
                                    customFillBrush = Brush.linearGradient(
                                        colors = listOf(glass.userBubbleStart, glass.userBubbleEnd),
                                    ),
                                    customBorderColor = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("camera_grant_permission_button"),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.camera_permission_grant),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                            LiquidGlassPressableSurface(
                                onClick = {
                                    galleryPickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                                shape = RoundedCornerShape(24.dp),
                                elevation = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("camera_fallback_gallery_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        tint = glass.orbPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.camera_gallery),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle shutter flash overlay
        if (shutterFlashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = shutterFlashAlpha.value)),
            )
        }

        // 3D Liquid Glass Top Controls
        CameraTopLiquidBar(
            isPreviewMode = capturedBitmap != null,
            flashMode = flashMode,
            aspectPreset = aspectPreset,
            onClose = {
                if (capturedBitmap != null) {
                    capturedBitmap = null
                } else {
                    onClose()
                }
            },
            onCycleFlash = {
                flashMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                    else -> ImageCapture.FLASH_MODE_OFF
                }
            },
            onToggleAspectRatio = {
                aspectPreset = if (aspectPreset == CameraAspectPreset.RATIO_4_3) {
                    CameraAspectPreset.RATIO_16_9
                } else {
                    CameraAspectPreset.RATIO_4_3
                }
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // 3D Liquid Glass Bottom Controls (Live Capture vs Captured Photo Preview)
        AnimatedContent(
            targetState = capturedBitmap,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(160)) + scaleOut(targetScale = 0.96f))
            },
            label = "camera_bottom_controls",
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { photo ->
            if (photo == null) {
                if (hasCameraPermission && cameraUnavailableError == null) {
                    CameraLiveBottomDock(
                        selectedZoom = selectedZoomPreset,
                        isCapturing = isCapturing,
                        flipRotationTarget = flipRotationTarget,
                        latestLibraryThumbnail = latestLibraryThumbnail,
                        onSelectZoom = { selectedZoomPreset = it },
                        onOpenGallery = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onShutterClick = capturePhoto,
                        onFlipCamera = {
                            flipRotationTarget += 180f
                            selectedZoomPreset = 1.0f
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                    )
                }
            } else {
                CameraPreviewActionDock(
                    onRetake = { capturedBitmap = null },
                    onUsePhoto = { onUsePhoto(photo) },
                )
            }
        }
    }
}

@Composable
private fun CameraTopLiquidBar(
    isPreviewMode: Boolean,
    flashMode: Int,
    aspectPreset: CameraAspectPreset,
    onClose: () -> Unit,
    onCycleFlash: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val cameraHudBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Black.copy(alpha = 0.46f),
            Color.Black.copy(alpha = 0.28f),
        ),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlassIconButton(
            onClick = onClose,
            customFillBrush = cameraHudBrush,
            customBorderColor = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.testTag("camera_close_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.camera_close),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }

        AnimatedVisibility(
            visible = !isPreviewMode,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                elevation = 12.dp,
                customFillBrush = cameraHudBrush,
                customBorderColor = Color.White.copy(alpha = 0.45f),
                customShadowColor = Color.Black,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val isFlashActive = flashMode != ImageCapture.FLASH_MODE_OFF
                    val flashTint by animateColorAsState(
                        targetValue = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> glass.orbCoral
                            ImageCapture.FLASH_MODE_AUTO -> glass.orbSecondary
                            else -> Color.White
                        },
                        animationSpec = tween(200),
                        label = "flash_tint",
                    )
                    val flashLabel = when (flashMode) {
                        ImageCapture.FLASH_MODE_AUTO -> "Auto"
                        ImageCapture.FLASH_MODE_ON -> "On"
                        else -> "Off"
                    }
                    val flashContentDesc = when (flashMode) {
                        ImageCapture.FLASH_MODE_AUTO -> stringResource(R.string.camera_flash_auto)
                        ImageCapture.FLASH_MODE_ON -> stringResource(R.string.camera_flash_on)
                        else -> stringResource(R.string.camera_flash_off)
                    }
                    val flashIcon = when (flashMode) {
                        ImageCapture.FLASH_MODE_AUTO -> Icons.Filled.FlashAuto
                        ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                        else -> Icons.Filled.FlashOff
                    }

                    LiquidGlassPressableSurface(
                        onClick = onCycleFlash,
                        shape = RoundedCornerShape(22.dp),
                        elevation = 0.dp,
                        customFillBrush = Brush.verticalGradient(
                            colors = if (isFlashActive) {
                                listOf(
                                    flashTint.copy(alpha = 0.30f),
                                    flashTint.copy(alpha = 0.16f),
                                )
                            } else {
                                listOf(Color.Transparent, Color.Transparent)
                            },
                        ),
                        customBorderColor = if (isFlashActive) {
                            flashTint.copy(alpha = 0.72f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag("camera_flash_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = flashIcon,
                                contentDescription = flashContentDesc,
                                tint = flashTint,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = flashLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = flashTint,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(Color.White.copy(alpha = 0.25f)),
                    )

                    val aspectLabel = if (aspectPreset == CameraAspectPreset.RATIO_4_3) {
                        stringResource(R.string.camera_aspect_4_3)
                    } else {
                        stringResource(R.string.camera_aspect_16_9)
                    }
                    LiquidGlassPressableSurface(
                        onClick = onToggleAspectRatio,
                        shape = RoundedCornerShape(22.dp),
                        elevation = 0.dp,
                        customFillBrush = Brush.verticalGradient(
                            colors = listOf(
                                glass.orbPrimary.copy(alpha = 0.26f),
                                glass.orbSecondary.copy(alpha = 0.16f),
                            ),
                        ),
                        customBorderColor = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag("camera_aspect_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = "Aspect ratio $aspectLabel",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = aspectLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraLiveBottomDock(
    selectedZoom: Float,
    isCapturing: Boolean,
    flipRotationTarget: Float,
    latestLibraryThumbnail: Bitmap?,
    onSelectZoom: (Float) -> Unit,
    onOpenGallery: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val cameraHudBrush = Brush.verticalGradient(
        colors = listOf(
            Color.Black.copy(alpha = 0.50f),
            Color.Black.copy(alpha = 0.32f),
        ),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Floating Translucent Zoom Selector Pill ("0.5x", "1x", "2x")
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            elevation = 10.dp,
            customFillBrush = cameraHudBrush,
            customBorderColor = Color.White.copy(alpha = 0.44f),
            customShadowColor = Color.Black,
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ZOOM_PRESETS.forEach { zoom ->
                    val isSelected = selectedZoom == zoom
                    val label = if (zoom == 0.5f) "0.5x" else if (zoom == 1.0f) "1x" else "2x"
                    val tag = if (zoom == 0.5f) "camera_zoom_0_5x" else if (zoom == 1.0f) "camera_zoom_1x" else "camera_zoom_2x"
                    val zoomScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.04f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                        label = "zoom_pill_scale",
                    )

                    LiquidGlassPressableSurface(
                        onClick = { onSelectZoom(zoom) },
                        shape = RoundedCornerShape(24.dp),
                        elevation = if (isSelected) 6.dp else 0.dp,
                        customFillBrush = if (isSelected) {
                            Brush.linearGradient(
                                colors = listOf(
                                    glass.orbPrimary.copy(alpha = 0.92f),
                                    glass.orbSecondary.copy(alpha = 0.88f),
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Transparent),
                            )
                        },
                        customBorderColor = if (isSelected) {
                            Color.White.copy(alpha = 0.82f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .size(width = 56.dp, height = 48.dp)
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            }
                            .testTag(tag),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        // Bottom 3D Liquid Glass Shutter Dock
        LiquidGlassSurface(
            shape = RoundedCornerShape(36.dp),
            elevation = 16.dp,
            customFillBrush = cameraHudBrush,
            customBorderColor = Color.White.copy(alpha = 0.50f),
            customShadowColor = glass.orbPrimary,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Gallery Thumbnail Button
                LiquidGlassPressableSurface(
                    onClick = onOpenGallery,
                    shape = RoundedCornerShape(18.dp),
                    elevation = 6.dp,
                    customFillBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.12f),
                        ),
                    ),
                    customBorderColor = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("camera_gallery_button"),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (latestLibraryThumbnail != null) {
                            Image(
                                bitmap = latestLibraryThumbnail.asImageBitmap(),
                                contentDescription = stringResource(R.string.camera_gallery),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = stringResource(R.string.camera_gallery),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                // Center: Prominent 3D Liquid Glass Shutter Button
                LiquidGlassShutterButton(
                    isCapturing = isCapturing,
                    onClick = onShutterClick,
                )

                // Right: Camera Flip Button with smooth flip animation
                val flipDegrees by animateFloatAsState(
                    targetValue = flipRotationTarget,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
                    label = "camera_flip_rotation",
                )
                LiquidGlassPressableSurface(
                    onClick = onFlipCamera,
                    shape = CircleShape,
                    elevation = 6.dp,
                    customFillBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.12f),
                        ),
                    ),
                    customBorderColor = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("camera_flip_button"),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cameraswitch,
                            contentDescription = stringResource(R.string.camera_flip),
                            tint = Color.White,
                            modifier = Modifier
                                .size(25.dp)
                                .graphicsLayer {
                                    rotationZ = flipDegrees
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassShutterButton(
    isCapturing: Boolean,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val outerScale by animateFloatAsState(
        targetValue = if (isPressed || isCapturing) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 560f),
        label = "shutter_outer_scale",
    )
    val innerScale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 580f),
        label = "shutter_inner_scale",
    )

    Box(
        modifier = Modifier
            .size(82.dp)
            .graphicsLayer {
                scaleX = outerScale
                scaleY = outerScale
            }
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = glass.orbPrimary.copy(alpha = 0.45f),
                spotColor = glass.orbSecondary.copy(alpha = 0.55f),
            )
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.14f),
                    ),
                ),
            )
            .border(
                width = 2.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        glass.orbSecondary.copy(alpha = 0.78f),
                        Color.White.copy(alpha = 0.85f),
                    ),
                ),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                enabled = !isCapturing,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick()
                },
            )
            .testTag("camera_shutter_button"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    scaleX = innerScale
                    scaleY = innerScale
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            Color.White.copy(alpha = 0.92f),
                            glass.orbSecondary.copy(alpha = 0.32f),
                        ),
                    ),
                    shape = CircleShape,
                )
                .border(
                    width = 1.dp,
                    color = Color.White,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = glass.orbPrimary,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = stringResource(R.string.camera_shutter),
                    tint = glass.orbPrimary.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewActionDock(
    onRetake: () -> Unit,
    onUsePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            elevation = 16.dp,
            customShadowColor = glass.orbPrimary,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassPressableSurface(
                    onClick = onRetake,
                    shape = RoundedCornerShape(22.dp),
                    elevation = 4.dp,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("camera_retake_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.camera_retake),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                LiquidGlassPressableSurface(
                    onClick = onUsePhoto,
                    shape = RoundedCornerShape(22.dp),
                    elevation = 10.dp,
                    customFillBrush = Brush.linearGradient(
                        colors = listOf(glass.userBubbleStart, glass.userBubbleEnd),
                    ),
                    customBorderColor = Color.White.copy(alpha = 0.78f),
                    customShadowColor = glass.orbPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("camera_use_photo_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.camera_use_photo),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

private fun imageProxyToOrientedBitmap(
    image: ImageProxy,
    mirrorHorizontally: Boolean,
    maxDim: Int = 1600,
): Bitmap {
    try {
        val raw = image.toBitmap()
        val rotation = image.imageInfo.rotationDegrees.toFloat()
        val matrix = Matrix().apply {
            if (rotation != 0f) {
                postRotate(rotation)
            }
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }
        val transformed = if (rotation != 0f || mirrorHorizontally) {
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } else {
            raw
        }
        val currentMax = maxOf(transformed.width, transformed.height)
        return if (currentMax <= maxDim) {
            transformed
        } else {
            val scale = maxDim.toFloat() / currentMax.toFloat()
            Bitmap.createScaledBitmap(
                transformed,
                (transformed.width * scale).toInt().coerceAtLeast(1),
                (transformed.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
    } finally {
        image.close()
    }
}

private suspend fun loadCameraPickedBitmap(
    context: Context,
    uri: Uri,
    maxDim: Int = 1600,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > maxDim) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val orientation = context.contentResolver.openInputStream(uri)?.use { exifStream ->
                ExifInterface(exifStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            }
        }

        val currentMax = maxOf(rawBitmap.width, rawBitmap.height)
        if (currentMax <= maxDim) {
            rawBitmap
        } else {
            val scale = maxDim.toFloat() / currentMax.toFloat()
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
    }.getOrNull()
}
