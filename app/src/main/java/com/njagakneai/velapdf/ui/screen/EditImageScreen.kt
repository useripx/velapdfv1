package com.njagakneai.velapdf.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.njagakneai.velapdf.ui.components.AnalysisProgressOverlay
import com.njagakneai.velapdf.ui.components.FormatSelectorChips
import com.njagakneai.velapdf.ui.components.VelaBackButton
import com.njagakneai.velapdf.ui.viewmodel.AnalysisTaskState
import com.njagakneai.velapdf.ui.viewmodel.DocumentAnalysisViewModel
import com.njagakneai.velapdf.ui.viewmodel.EditImageViewModel
import com.njagakneai.velapdf.ui.viewmodel.EditSaveState
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditImageScreen(
    imageUri: Uri,
    onNavigateBack: () -> Unit,
    onSaveSuccess: (originalUri: Uri, newUri: Uri) -> Unit,
    onNavigateToSummary: () -> Unit = {},
    onNavigateToOcrPreview: () -> Unit = {},
    viewModel: EditImageViewModel = hiltViewModel(),
    analysisViewModel: DocumentAnalysisViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(imageUri) {
        viewModel.initialize(imageUri)
    }

    val currentUri by viewModel.currentUri.collectAsState()
    val selectedFormat by viewModel.selectedFormat.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val isProcessingEdit by viewModel.isProcessingEdit.collectAsState()
    val analysisTaskState by analysisViewModel.taskState.collectAsState()

    var isCropMode by remember { mutableStateOf(false) }
    var pendingRotation by remember { mutableIntStateOf(0) }
    var cropLeft by remember { mutableFloatStateOf(0.08f) }
    var cropTop by remember { mutableFloatStateOf(0.08f) }
    var cropRight by remember { mutableFloatStateOf(0.92f) }
    var cropBottom by remember { mutableFloatStateOf(0.92f) }

    LaunchedEffect(analysisTaskState) {
        when (analysisTaskState) {
            is AnalysisTaskState.SuccessSummary -> {
                analysisViewModel.consumeTaskState()
                onNavigateToSummary()
            }
            is AnalysisTaskState.ReadyForOcrPreview -> {
                analysisViewModel.consumeTaskState()
                onNavigateToOcrPreview()
            }
            else -> Unit
        }
    }

    var fileName by remember { mutableStateOf("Edited_${System.currentTimeMillis()}") }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            scanResult?.pages?.firstOrNull()?.imageUri?.let { newUri ->
                pendingRotation = 0
                isCropMode = false
                viewModel.updateImageFromScanner(context, newUri)
            }
        }
    }

    LaunchedEffect(saveState) {
        when (val state = saveState) {
            is EditSaveState.Success -> {
                Toast.makeText(context, "Disimpan di: ${state.path}", Toast.LENGTH_SHORT).show()
                viewModel.resetState()
                onSaveSuccess(imageUri, state.uri)
            }
            is EditSaveState.Error -> {
                Toast.makeText(context, "Error: ${state.message}", Toast.LENGTH_LONG).show()
                viewModel.resetState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isCropMode) "Potong & Putar Halaman" else "Edit Dokumen",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    VelaBackButton(
                        onClick = onNavigateBack,
                        enabled = saveState !is EditSaveState.Saving && !isProcessingEdit
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            pendingRotation = 0
                            isCropMode = false
                            cropLeft = 0.08f
                            cropTop = 0.08f
                            cropRight = 0.92f
                            cropBottom = 0.92f
                            viewModel.resetToOriginal()
                        },
                        enabled = !isProcessingEdit
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Gambar")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveImage(context, fileName, null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = saveState !is EditSaveState.Saving && !isProcessingEdit
                    ) {
                        if (saveState is EditSaveState.Saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menyimpan...")
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan & Terapkan", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Image Preview + Interactive Crop Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                if (currentUri != null) {
                    AsyncImage(
                        model = currentUri,
                        contentDescription = "Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = pendingRotation.toFloat()
                            }
                    )
                }

                if (isCropMode) {
                    InteractiveCropOverlay(
                        left = cropLeft,
                        top = cropTop,
                        right = cropRight,
                        bottom = cropBottom,
                        onUpdate = { l, t, r, b ->
                            cropLeft = l
                            cropTop = t
                            cropRight = r
                            cropBottom = b
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isProcessingEdit) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Crop & Rotate Controls (works for both Gallery and Scanned images)
            if (isCropMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isCropMode = false
                            cropLeft = 0.08f
                            cropTop = 0.08f
                            cropRight = 0.92f
                            cropBottom = 0.92f
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isProcessingEdit
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Batal", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            viewModel.applyCropAndRotate(
                                context = context,
                                leftFrac = cropLeft,
                                topFrac = cropTop,
                                rightFrac = cropRight,
                                bottomFrac = cropBottom,
                                rotationDegrees = pendingRotation
                            ) { ok ->
                                if (ok) {
                                    pendingRotation = 0
                                    isCropMode = false
                                    cropLeft = 0.08f
                                    cropTop = 0.08f
                                    cropRight = 0.92f
                                    cropBottom = 0.92f
                                    Toast.makeText(context, "Potongan gambar diterapkan.", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Gagal memotong gambar.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isProcessingEdit
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Terapkan", maxLines = 1)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { isCropMode = true },
                        modifier = Modifier.weight(1f),
                        enabled = !isProcessingEdit
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Potong", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = {
                            val nextDeg = (pendingRotation + 90) % 360
                            viewModel.applyCropAndRotate(
                                context = context,
                                leftFrac = 0f,
                                topFrac = 0f,
                                rightFrac = 1f,
                                bottomFrac = 1f,
                                rotationDegrees = 90
                            ) { ok ->
                                if (ok) {
                                    pendingRotation = 0
                                } else {
                                    pendingRotation = nextDeg
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isProcessingEdit
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Putar 90°", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ML Kit Full Document Scanner Re-scan (SCANNER_MODE_FULL: crop, rotate, clean, filter)
            Button(
                onClick = {
                    val options = GmsDocumentScannerOptions.Builder()
                        .setGalleryImportAllowed(true)
                        .setPageLimit(1)
                        .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                        .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                        .build()

                    val scanner = GmsDocumentScanning.getClient(options)
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        scanner.getStartScanIntent(activity)
                            .addOnSuccessListener { intentSender ->
                                scannerLauncher.launch(
                                    IntentSenderRequest.Builder(intentSender).build()
                                )
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Gagal memulai ML Kit: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                enabled = !isProcessingEdit
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pindai / Filter ML Kit (Mode Penuh)")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val targetUri = currentUri ?: imageUri
                        analysisViewModel.analyzeImages(
                            imageUris = listOf(targetUri),
                            documentTitle = fileName.ifBlank { "Gambar_Pindai" },
                            previewOcrBeforeSummary = false
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ringkasan AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        val targetUri = currentUri ?: imageUri
                        analysisViewModel.analyzeImages(
                            imageUris = listOf(targetUri),
                            documentTitle = fileName.ifBlank { "Gambar_Pindai" },
                            previewOcrBeforeSummary = true
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Edit OCR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Format Selection
            Text("Format Output:", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            FormatSelectorChips(
                selectedFormat = selectedFormat,
                onFormatSelected = { viewModel.setFormat(it) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Nama File") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    AnalysisProgressOverlay(
        taskState = analysisTaskState,
        onRetry = { analysisViewModel.retryLastAnalysis() },
        onDismissError = { analysisViewModel.consumeTaskState() }
    )
}

private enum class CropHandle { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE }

@Composable
private fun InteractiveCropOverlay(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    onUpdate: (Float, Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeHandle by remember { mutableStateOf<CropHandle?>(null) }

    val currentLeft by rememberUpdatedState(left)
    val currentTop by rememberUpdatedState(top)
    val currentRight by rememberUpdatedState(right)
    val currentBottom by rememberUpdatedState(bottom)
    val currentOnUpdate by rememberUpdatedState(onUpdate)

    Canvas(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val w = boxSize.width.toFloat().coerceAtLeast(1f)
                        val h = boxSize.height.toFloat().coerceAtLeast(1f)
                        val lx = currentLeft * w
                        val ty = currentTop * h
                        val rx = currentRight * w
                        val by = currentBottom * h
                        val threshold = 64f
                        activeHandle = when {
                            hypot(offset.x - lx, offset.y - ty) <= threshold -> CropHandle.TOP_LEFT
                            hypot(offset.x - rx, offset.y - ty) <= threshold -> CropHandle.TOP_RIGHT
                            hypot(offset.x - lx, offset.y - by) <= threshold -> CropHandle.BOTTOM_LEFT
                            hypot(offset.x - rx, offset.y - by) <= threshold -> CropHandle.BOTTOM_RIGHT
                            offset.x in lx..rx && offset.y in ty..by -> CropHandle.MOVE
                            else -> null
                        }
                    },
                    onDragEnd = { activeHandle = null },
                    onDragCancel = { activeHandle = null },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val w = boxSize.width.toFloat().coerceAtLeast(1f)
                        val h = boxSize.height.toFloat().coerceAtLeast(1f)
                        val dx = dragAmount.x / w
                        val dy = dragAmount.y / h
                        val minSpan = 0.15f

                        var l = currentLeft
                        var t = currentTop
                        var r = currentRight
                        var b = currentBottom

                        when (activeHandle) {
                            CropHandle.TOP_LEFT -> {
                                l = (l + dx).coerceIn(0f, r - minSpan)
                                t = (t + dy).coerceIn(0f, b - minSpan)
                            }
                            CropHandle.TOP_RIGHT -> {
                                r = (r + dx).coerceIn(l + minSpan, 1f)
                                t = (t + dy).coerceIn(0f, b - minSpan)
                            }
                            CropHandle.BOTTOM_LEFT -> {
                                l = (l + dx).coerceIn(0f, r - minSpan)
                                b = (b + dy).coerceIn(t + minSpan, 1f)
                            }
                            CropHandle.BOTTOM_RIGHT -> {
                                r = (r + dx).coerceIn(l + minSpan, 1f)
                                b = (b + dy).coerceIn(t + minSpan, 1f)
                            }
                            CropHandle.MOVE -> {
                                val spanX = r - l
                                val spanY = b - t
                                val newL = (l + dx).coerceIn(0f, 1f - spanX)
                                val newT = (t + dy).coerceIn(0f, 1f - spanY)
                                l = newL
                                r = newL + spanX
                                t = newT
                                b = newT + spanY
                            }
                            null -> Unit
                        }
                        currentOnUpdate(l, t, r, b)
                    }
                )
            }
    ) {
        val lx = left * size.width
        val ty = top * size.height
        val rx = right * size.width
        val by = bottom * size.height
        val scrim = Color.Black.copy(alpha = 0.48f)

        // Dimmed regions outside crop area
        drawRect(scrim, topLeft = Offset.Zero, size = Size(size.width, ty))
        drawRect(scrim, topLeft = Offset(0f, by), size = Size(size.width, size.height - by))
        drawRect(scrim, topLeft = Offset(0f, ty), size = Size(lx, by - ty))
        drawRect(scrim, topLeft = Offset(rx, ty), size = Size(size.width - rx, by - ty))

        // Crop border & rule-of-thirds grid
        drawRect(
            color = Color.White,
            topLeft = Offset(lx, ty),
            size = Size(rx - lx, by - ty),
            style = Stroke(width = 3f)
        )
        val thirdW = (rx - lx) / 3f
        val thirdH = (by - ty) / 3f
        for (i in 1..2) {
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(lx + thirdW * i, ty),
                end = Offset(lx + thirdW * i, by),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(lx, ty + thirdH * i),
                end = Offset(rx, ty + thirdH * i),
                strokeWidth = 1.5f
            )
        }

        // Corner handles
        val handleRadius = 14f
        listOf(
            Offset(lx, ty),
            Offset(rx, ty),
            Offset(lx, by),
            Offset(rx, by)
        ).forEach { center ->
            drawCircle(color = Color.White, radius = handleRadius, center = center)
            drawCircle(color = Color(0xFF2563EB), radius = handleRadius - 4f, center = center)
        }
    }
}
