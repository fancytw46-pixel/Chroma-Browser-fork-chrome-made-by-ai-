package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lens.LensAnalysisResult
import com.example.lens.LensFollowUpState
import com.example.lens.LensMode
import com.example.lens.LensUiState
import com.example.lens.LensViewModel
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.ChromeCornerRadius
import java.net.URLEncoder
import kotlin.math.sin

private const val LENS_UI_TAG = "GoogleLensScreen"

private val LENS_TARGET_LANGUAGES = listOf(
    "English",
    "Spanish",
    "French",
    "German",
    "Italian",
    "Portuguese",
    "Turkish",
    "Azerbaijani",
    "Arabic",
    "Hindi",
    "Japanese",
    "Korean",
    "Chinese"
)

@Composable
fun GoogleLensScreen(
    lensViewModel: LensViewModel,
    initialImageUrl: String? = null,
    onConsumeInitialImageUrl: () -> Unit = {},
    onSearchGoogle: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val selectedMode by lensViewModel.selectedMode.collectAsStateWithLifecycle()
    val targetLanguage by lensViewModel.targetLanguageName.collectAsStateWithLifecycle()
    val capturedBitmap by lensViewModel.capturedBitmap.collectAsStateWithLifecycle()
    val sourceImageUrl by lensViewModel.sourceImageUrl.collectAsStateWithLifecycle()
    val uiState by lensViewModel.uiState.collectAsStateWithLifecycle()
    val followUpState by lensViewModel.followUpState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            lensViewModel.analyzeGalleryUri(uri)
        }
    }

    LaunchedEffect(initialImageUrl) {
        if (!initialImageUrl.isNullOrBlank()) {
            lensViewModel.analyzeImageUrl(initialImageUrl)
            onConsumeInitialImageUrl()
        }
    }

    LaunchedEffect(Unit) {
        if (initialImageUrl.isNullOrBlank() && !hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(flashEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(flashEnabled)
        }
    }

    BackHandler {
        if (capturedBitmap != null || uiState !is LensUiState.Idle) {
            lensViewModel.clearCapture()
        } else {
            onClose()
        }
    }

    val showingResultView = capturedBitmap != null || sourceImageUrl != null || uiState !is LensUiState.Idle

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F12))
            .testTag("google_lens_screen")
    ) {
        if (!showingResultView) {
            // Live Camera Viewfinder Mode
            if (hasCameraPermission && !cameraUnavailable) {
                LensCameraPreview(
                    onCameraBound = { camera, capture ->
                        boundCamera = camera
                        imageCapture = capture
                    },
                    onCameraError = {
                        cameraUnavailable = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
                LensViewfinderOverlay(
                    isScanning = isCapturing,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LensNoCameraPlaceholder(
                    hasPermission = hasCameraPermission,
                    cameraUnavailable = cameraUnavailable,
                    onRequestPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onPickFromGallery = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top Chrome Lens Header
            LensTopOverlayBar(
                showFlash = hasCameraPermission && !cameraUnavailable,
                flashEnabled = flashEnabled,
                showRetake = false,
                onToggleFlash = { flashEnabled = !flashEnabled },
                onRetake = {},
                onClose = onClose,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )

            // Bottom Controls (Target Language chip if Translate + Prompt pill + Shutter + Gallery + Mode strip)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp, top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (selectedMode == LensMode.TRANSLATE) {
                    TranslateTargetLanguageBar(
                        selectedLanguage = targetLanguage,
                        onSelectLanguage = { lensViewModel.setTargetLanguage(it) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = when (selectedMode) {
                                LensMode.SEARCH -> "Point camera or pick a photo to search"
                                LensMode.TEXT -> "Point at text to copy or search"
                                LensMode.HOMEWORK -> "Capture a math or study question"
                                LensMode.TRANSLATE -> "Point at foreign text to translate"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Shutter Row: Gallery button + Shutter button + Spacer/Spacer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("lens_gallery_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Pick photo from gallery",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Google Lens Shutter Button
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(3.dp, Color.White),
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = hasCameraPermission && !cameraUnavailable && imageCapture != null && !isCapturing
                            ) {
                                val capture = imageCapture ?: return@clickable
                                isCapturing = true
                                capture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val rotation = image.imageInfo.rotationDegrees
                                            val bitmap = imageProxyToBitmap(image)
                                            image.close()
                                            isCapturing = false
                                            if (bitmap != null) {
                                                lensViewModel.analyzeCapturedBitmap(bitmap, rotation)
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            Log.e(LENS_UI_TAG, "Photo capture failed", exception)
                                            isCapturing = false
                                        }
                                    }
                                )
                            }
                            .testTag("lens_shutter_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasCameraPermission && !cameraUnavailable) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.35f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = BrandBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search with camera",
                                    tint = Color(0xFF1F1F1F),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Placeholder symmetric slot or quick Switch to Translate / Gallery hint
                    Box(modifier = Modifier.size(52.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                LensModeSelectorRow(
                    selectedMode = selectedMode,
                    darkOverlay = true,
                    onSelectMode = { lensViewModel.selectMode(it) }
                )
            }
        } else {
            // Captured Image + Google Lens Results Sheet
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                // Top Image Preview Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(Color.Black)
                ) {
                    capturedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Captured visual search image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 56.dp, bottom = 12.dp, start = 16.dp, end = 16.dp)
                        )
                    }

                    if (uiState is LensUiState.Loading) {
                        LensScanningOverlay(modifier = Modifier.fillMaxSize())
                    }

                    LensTopOverlayBar(
                        showFlash = false,
                        flashEnabled = false,
                        showRetake = true,
                        onToggleFlash = {},
                        onRetake = { lensViewModel.clearCapture() },
                        onClose = onClose,
                        onPickAnother = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                    )
                }

                // Bottom Results Sheet (24dp rounded top corners)
                Surface(
                    shape = RoundedCornerShape(topStart = ChromeCornerRadius, topEnd = ChromeCornerRadius),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        // Drag indicator pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }

                        // Mode tabs inside results sheet
                        LensModeSelectorRow(
                            selectedMode = selectedMode,
                            darkOverlay = false,
                            onSelectMode = { lensViewModel.selectMode(it) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )

                        if (selectedMode == LensMode.TRANSLATE) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                TranslateTargetLanguageBar(
                                    selectedLanguage = targetLanguage,
                                    onSelectLanguage = { lensViewModel.setTargetLanguage(it) }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        LensResultsContent(
                            uiState = uiState,
                            followUpState = followUpState,
                            sourceImageUrl = sourceImageUrl,
                            targetLanguage = targetLanguage,
                            onAskFollowUp = { lensViewModel.askFollowUp(it) },
                            onRetry = { lensViewModel.retryAnalysis() },
                            onRetake = { lensViewModel.clearCapture() },
                            onSearchGoogle = onSearchGoogle,
                            onOpenUrl = onOpenUrl,
                            onCopyText = onCopyText,
                            onSwitchToTranslate = { lensViewModel.selectMode(LensMode.TRANSLATE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LensCameraPreview(
    onCameraBound: (Camera, ImageCapture) -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null

        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                providerRef = cameraProvider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val selector = when {
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> throw IllegalStateException("No camera available")
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    capture
                )
                onCameraBound(camera, capture)
            }.onFailure { err ->
                Log.w(LENS_UI_TAG, "Unable to bind CameraX preview", err)
                onCameraError()
            }
        }

        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            runCatching { providerRef?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun LensTopOverlayBar(
    showFlash: Boolean,
    flashEnabled: Boolean,
    showRetake: Boolean,
    onToggleFlash: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit,
    onPickAnother: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("lens_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Google Lens",
                    tint = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = Color.Black.copy(alpha = 0.48f)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = BrandBlue, fontWeight = FontWeight.Bold)) { append("G") }
                    withStyle(SpanStyle(color = BrandRed, fontWeight = FontWeight.Bold)) { append("o") }
                    withStyle(SpanStyle(color = BrandYellow, fontWeight = FontWeight.Bold)) { append("o") }
                    withStyle(SpanStyle(color = BrandBlue, fontWeight = FontWeight.Bold)) { append("g") }
                    withStyle(SpanStyle(color = BrandGreen, fontWeight = FontWeight.Bold)) { append("l") }
                    withStyle(SpanStyle(color = BrandRed, fontWeight = FontWeight.Bold)) { append("e") }
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Medium)) { append(" Lens") }
                },
                fontSize = 18.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showFlash) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    IconButton(
                        onClick = onToggleFlash,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                            contentDescription = if (flashEnabled) "Turn flash off" else "Turn flash on",
                            tint = if (flashEnabled) BrandYellow else Color.White
                        )
                    }
                }
            } else if (showRetake) {
                if (onPickAnother != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        IconButton(
                            onClick = onPickAnother,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Pick another photo",
                                tint = Color.White
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    IconButton(
                        onClick = onRetake,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lens_retake_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "New camera scan",
                            tint = Color.White
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun LensViewfinderOverlay(
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "lens_reticle")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val boxWidth = size.width * 0.68f
        val boxHeight = size.height * 0.34f
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - size.height * 0.04f
        val right = left + boxWidth
        val bottom = top + boxHeight
        val cornerLen = 36.dp.toPx()
        val radius = 24.dp.toPx()
        val strokeWidth = if (isScanning) 4.dp.toPx() else 3.dp.toPx()
        val bracketColor = Color.White.copy(alpha = 0.92f)

        // Subtle vignette outside viewfinder box
        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(radius, radius)
        )

        val corners = Path().apply {
            // Top-left
            moveTo(left, top + cornerLen)
            lineTo(left, top + radius)
            quadraticTo(left, top, left + radius, top)
            lineTo(left + cornerLen, top)

            // Top-right
            moveTo(right - cornerLen, top)
            lineTo(right - radius, top)
            quadraticTo(right, top, right, top + radius)
            lineTo(right, top + cornerLen)

            // Bottom-right
            moveTo(right, bottom - cornerLen)
            lineTo(right, bottom - radius)
            quadraticTo(right, bottom, right - radius, bottom)
            lineTo(right - cornerLen, bottom)

            // Bottom-left
            moveTo(left + cornerLen, bottom)
            lineTo(left + radius, bottom)
            quadraticTo(left, bottom, left, bottom - radius)
            lineTo(left, bottom - cornerLen)
        }
        drawPath(
            path = corners,
            color = bracketColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Google-colored floating sparkle dots inside frame
        val dotColors = listOf(BrandBlue, BrandRed, BrandYellow, BrandGreen)
        val dotPositions = listOf(
            Offset(left + boxWidth * 0.25f, top + boxHeight * 0.34f),
            Offset(left + boxWidth * 0.72f, top + boxHeight * 0.28f),
            Offset(left + boxWidth * 0.56f, top + boxHeight * 0.66f),
            Offset(left + boxWidth * 0.33f, top + boxHeight * 0.72f)
        )
        dotPositions.forEachIndexed { idx, pos ->
            val phase = (pulse + idx * 0.25f) * 2f * Math.PI.toFloat()
            val alpha = 0.35f + 0.55f * ((sin(phase) + 1f) / 2f)
            val r = (4.dp.toPx() + 2.dp.toPx() * ((sin(phase) + 1f) / 2f))
            drawCircle(
                color = dotColors[idx].copy(alpha = alpha),
                radius = r,
                center = pos
            )
        }
    }
}

@Composable
private fun LensScanningOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lens_scan_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_phase"
    )

    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = Color.Black.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(BrandBlue, BrandRed, BrandYellow, BrandGreen).forEachIndexed { idx, color ->
                    val wave = ((sin((phase * 2f * Math.PI + idx * 0.9).toDouble()) + 1.0) / 2.0).toFloat()
                    Box(
                        modifier = Modifier
                            .size((8 + wave * 4).dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Searching with Lens...",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun LensNoCameraPlaceholder(
    hasPermission: Boolean,
    cameraUnavailable: Boolean,
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF13161C), Color(0xFF1A2130), Color(0xFF101318))
                )
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = Color(0xFF1F242D),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BrandBlue.copy(alpha = 0.18f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = if (cameraUnavailable) "Choose a photo to search" else "Search what you see",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (cameraUnavailable) {
                        "Live camera preview is unavailable on this device. Select an image from your gallery to search, extract text, translate, or solve homework."
                    } else if (!hasPermission) {
                        "Allow camera permission to scan objects, translate signs, and solve problems live — or pick any photo from your gallery."
                    } else {
                        "Starting camera..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (!hasPermission && !cameraUnavailable) {
                    Button(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Allow camera")
                    }
                }

                OutlinedButton(
                    onClick = onPickFromGallery,
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Search from Gallery", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LensModeSelectorRow(
    selectedMode: LensMode,
    darkOverlay: Boolean,
    onSelectMode: (LensMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        LensMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val icon = when (mode) {
                LensMode.TRANSLATE -> Icons.Outlined.Translate
                LensMode.TEXT -> Icons.Outlined.TextFields
                LensMode.SEARCH -> Icons.Outlined.Search
                LensMode.HOMEWORK -> Icons.Outlined.School
            }
            FilterChip(
                selected = selected,
                onClick = { onSelectMode(mode) },
                label = { Text(mode.label) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                },
                shape = RoundedCornerShape(ChromeCornerRadius),
                colors = if (darkOverlay) {
                    FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        labelColor = Color.White,
                        iconColor = Color.White,
                        selectedContainerColor = Color(0xFFD3E3FD),
                        selectedLabelColor = Color(0xFF041E49),
                        selectedLeadingIconColor = Color(0xFF041E49)
                    )
                } else {
                    FilterChipDefaults.filterChipColors()
                },
                border = if (darkOverlay) null else FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected
                ),
                modifier = Modifier.testTag("lens_mode_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun TranslateTargetLanguageBar(
    selectedLanguage: String,
    onSelectLanguage: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .clip(RoundedCornerShape(ChromeCornerRadius))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Translate to: $selectedLanguage",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LENS_TARGET_LANGUAGES.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang) },
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LensResultsContent(
    uiState: LensUiState,
    followUpState: LensFollowUpState,
    sourceImageUrl: String?,
    targetLanguage: String,
    onAskFollowUp: (String) -> Unit,
    onRetry: () -> Unit,
    onRetake: () -> Unit,
    onSearchGoogle: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onSwitchToTranslate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var followUpInput by remember { mutableStateOf("") }

    when (uiState) {
        LensUiState.Idle -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Capture or pick a photo to search with Google Lens",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LensUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                    Text(
                        text = "Analyzing image with Google Lens...",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Identifying visual matches, text, and helpful results",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is LensUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Lens couldn’t complete search",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onRetake,
                                shape = RoundedCornerShape(ChromeCornerRadius),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("New photo")
                            }
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(ChromeCornerRadius),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                        if (!sourceImageUrl.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    val encoded = URLEncoder.encode(sourceImageUrl, "UTF-8")
                                    onOpenUrl("https://lens.google.com/uploadbyurl?url=$encoded")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open image on lens.google.com")
                            }
                        }
                    }
                }
            }
        }

        is LensUiState.Success -> {
            val res: LensAnalysisResult = uiState.result
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card: Category + Title + Search on Google
                item(key = "header") {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = res.category,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (res.detectedLanguage.isNotBlank() &&
                                    !res.detectedLanguage.equals("Unknown", ignoreCase = true)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(ChromeCornerRadius),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ) {
                                        Text(
                                            text = res.detectedLanguage,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = res.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (res.summary.isNotBlank()) {
                                Text(
                                    text = res.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSearchGoogle(res.searchQueries.firstOrNull() ?: res.title) },
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lens_search_google_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Search on Google", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                if (!sourceImageUrl.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val encoded = URLEncoder.encode(sourceImageUrl, "UTF-8")
                                            onOpenUrl("https://lens.google.com/uploadbyurl?url=$encoded")
                                        },
                                        shape = RoundedCornerShape(ChromeCornerRadius),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.OpenInBrowser,
                                            contentDescription = "Open web Google Lens",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // "Add to your search" Follow-up prompt (Google Lens Multisearch)
                item(key = "multisearch") {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ask about this image",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = followUpInput,
                                    onValueChange = { followUpInput = it },
                                    placeholder = { Text("Add to your search...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (followUpInput.isNotBlank()) {
                                                onAskFollowUp(followUpInput)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lens_followup_input")
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (followUpInput.isNotBlank()) {
                                                onAskFollowUp(followUpInput)
                                            }
                                        },
                                        enabled = followUpInput.isNotBlank() && followUpState !is LensFollowUpState.Loading
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Ask Lens",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }

                            when (followUpState) {
                                LensFollowUpState.Idle -> Unit
                                LensFollowUpState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Thinking...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                is LensFollowUpState.Streaming -> {
                                    Text(
                                        text = followUpState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                is LensFollowUpState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = followUpState.answer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                is LensFollowUpState.Error -> {
                                    Text(
                                        text = followUpState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // Translation Card
                if (res.translatedText.isNotBlank()) {
                    item(key = "translation_card") {
                        Surface(
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Translate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${res.detectedLanguage} → $targetLanguage",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onCopyText(res.translatedText, "Translation copied") }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                }
                                SelectionContainer {
                                    Text(
                                        text = res.translatedText,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val encoded = URLEncoder.encode(res.extractedText.ifBlank { res.translatedText }, "UTF-8")
                                        onOpenUrl("https://translate.google.com/?sl=auto&tl=en&text=$encoded")
                                    }
                                ) {
                                    Text("Open in Google Translate")
                                }
                            }
                        }
                    }
                }

                // Homework Step-by-Step Card
                if (res.homeworkSteps.isNotEmpty()) {
                    item(key = "homework_steps") {
                        Surface(
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Step-by-step solution",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                res.homeworkSteps.forEachIndexed { idx, step ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                            Text(
                                                text = step,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Extracted Text Card (OCR)
                if (res.extractedText.isNotBlank()) {
                    item(key = "extracted_text") {
                        Surface(
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.TextFields,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Text found in image",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SelectionContainer {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = res.extractedText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onCopyText(res.extractedText, "Text copied") },
                                        shape = RoundedCornerShape(ChromeCornerRadius),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy text")
                                    }
                                    OutlinedButton(
                                        onClick = { onSearchGoogle(res.extractedText.take(180)) },
                                        shape = RoundedCornerShape(ChromeCornerRadius),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Search")
                                    }
                                    if (res.mode != LensMode.TRANSLATE) {
                                        TextButton(onClick = onSwitchToTranslate) {
                                            Text("Translate")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Visual Matches Cards
                if (res.relatedMatches.isNotEmpty()) {
                    item(key = "visual_matches_title") {
                        Text(
                            text = "Visual matches & details",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    item(key = "visual_matches_list") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            res.relatedMatches.forEach { match ->
                                Surface(
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(ChromeCornerRadius))
                                        .clickable { onSearchGoogle(match.searchQuery) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = match.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (match.subtitle.isNotBlank()) {
                                                Text(
                                                    text = match.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Search match",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Suggested Google Search Queries
                if (res.searchQueries.isNotEmpty()) {
                    item(key = "search_queries") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Related searches on Google",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                res.searchQueries.forEach { query ->
                                    Surface(
                                        shape = RoundedCornerShape(ChromeCornerRadius),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(ChromeCornerRadius))
                                            .clickable { onSearchGoogle(query) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = query,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    return runCatching {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
