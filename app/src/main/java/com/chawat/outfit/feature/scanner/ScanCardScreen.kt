package com.chawat.outfit.feature.scanner

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.chawat.outfit.ui.screens.home.shimmer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chawat.outfit.data.preferences.SecurePreferencesManager
import com.chawat.outfit.data.remote.GroqRepository
import com.chawat.outfit.util.OcrHelper
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanCardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToReview: (String) -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    val viewModel: ScanViewModel = viewModel(
        factory = ScanViewModelFactory(
            application,
            GroqRepository(),
            SecurePreferencesManager(context)
        )
    )
    val uiState by viewModel.uiState.collectAsState()
    val ocrHelper = remember { OcrHelper() }
    
    var showCameraView by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val cameraPermissionGranted = remember { 
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) 
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        cameraPermissionGranted.value = isGranted
        if (isGranted) {
            showCameraView = true
        }
    }
    
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ocrHelper.processUri(context, uri, onSuccess = { text ->
                viewModel.processImageUri(context, uri, text, onNavigateToReview)
            }, onError = {
                viewModel.processOcrText("", onNavigateToReview)
            })
        }
    }

    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var dialogTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState) {
        if (uiState is UiState.Error) {
            dialogTitle = "Error Reading Card"
            dialogMessage = (uiState as UiState.Error).message
            viewModel.resetState()
        } else if (uiState is UiState.MissingApiKey) {
            dialogTitle = "API Key Missing"
            dialogMessage = "No API Key found. Please add it in Settings."
            viewModel.resetState()
        }
    }

    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = { dialogMessage = null },
            title = { Text(dialogTitle ?: "Message") },
            text = { Text(dialogMessage!!) },
            confirmButton = {
                TextButton(onClick = { dialogMessage = null }) { Text("OK") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan Business Card") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            
            if (uiState is UiState.Loading) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = (uiState as UiState.Loading).message,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 24.dp).align(Alignment.CenterHorizontally)
                    )
                    
                    // Skeleton fields mimicking ReviewCardScreen
                    // Shop Name
                    Box(modifier = Modifier.fillMaxWidth().height(35.dp).shimmer().background(Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(50)))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Contact Card Skeleton
                    Box(modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(12.dp)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Address
                    Box(modifier = Modifier.fillMaxWidth().height(35.dp).clip(RoundedCornerShape(50)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Area
                    Box(modifier = Modifier.fillMaxWidth().height(35.dp).clip(RoundedCornerShape(50)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // City & Pincode
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.weight(1f).height(35.dp).clip(RoundedCornerShape(50)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                        Box(modifier = Modifier.weight(1f).height(35.dp).clip(RoundedCornerShape(50)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // State
                    Box(modifier = Modifier.fillMaxWidth().height(35.dp).clip(RoundedCornerShape(50)).shimmer().background(Color.LightGray.copy(alpha = 0.5f)))
                }
            } else if (showCameraView && cameraPermissionGranted.value) {
                if (capturedBitmap != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = capturedBitmap!!.asImageBitmap(),
                            contentDescription = "Captured Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Button(onClick = { capturedBitmap = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                                Text("Retake")
                            }
                            Button(onClick = {
                                ocrHelper.processBitmap(
                                    bitmap = capturedBitmap!!,
                                    onSuccess = { text ->
                                        viewModel.processOcrText(text, onNavigateToReview)
                                    },
                                    onError = {
                                        Log.e("ScanCardScreen", "OCR Error", it)
                                    }
                                )
                            }) {
                                Text("Use Photo")
                            }
                        }
                    }
                } else {
                    CameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onImageCaptured = { bitmap ->
                            capturedBitmap = bitmap
                        }
                    )
                    
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        
                        val rectWidth = canvasWidth * 0.85f
                        val rectHeight = rectWidth * 0.6f
                        
                        val offsetX = (canvasWidth - rectWidth) / 2f
                        val offsetY = (canvasHeight - rectHeight) / 2f
                        
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.5f),
                            topLeft = Offset(offsetX, offsetY),
                            size = Size(rectWidth, rectHeight),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Choose an option to scan", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Button(
                        onClick = {
                            if (cameraPermissionGranted.value) {
                                showCameraView = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Take Photo")
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedButton(
                        onClick = {
                            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Choose from Gallery")
                    }
                }
            }
            
            if (uiState is UiState.MissingApiKey) {
                // Should also be handled by Snackbar, just in case keep it clear
            }
            
            if (uiState is UiState.Error) {
                val error = uiState as UiState.Error
                AlertDialog(
                    onDismissRequest = { viewModel.resetState() },
                    title = { Text("Card Unreadable") },
                    text = { Text(error.message) },
                    confirmButton = {
                        Button(onClick = { 
                            viewModel.resetState()
                            showCameraView = false
                        }) {
                            Text("Retake Photo")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            viewModel.resetState()
                            onNavigateBack()
                        }) {
                            Text("Enter Manually")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onImageCaptured: (android.graphics.Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    val cameraExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    
    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    
                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                        
                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    } catch (e: Exception) {
                        Log.e("CameraPreview", "Use case binding failed", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))
                
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )
        
        Button(
            onClick = {
                imageCapture?.takePicture(
                    cameraExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bitmap = image.toBitmap()
                            image.close()
                            onImageCaptured(bitmap)
                        }
                        override fun onError(exception: ImageCaptureException) {
                            Log.e("CameraPreview", "Capture failed", exception)
                        }
                    }
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .size(72.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {}
    }
}
