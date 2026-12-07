package com.njagakneai.velapdf.ui.screen

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.njagakneai.velapdf.ui.components.AnalysisProgressOverlay
import com.njagakneai.velapdf.ui.viewmodel.AnalysisTaskState
import com.njagakneai.velapdf.ui.viewmodel.DocumentAnalysisViewModel
import com.njagakneai.velapdf.ui.viewmodel.DocumentScanViewModel
import com.njagakneai.velapdf.ui.viewmodel.ScanPersistenceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.njagakneai.velapdf.R
import com.njagakneai.velapdf.ui.components.RenameFileDialog
import com.njagakneai.velapdf.ui.components.StoragePermissionDialog
import com.njagakneai.velapdf.ui.components.WhatsNewDialog
import com.njagakneai.velapdf.ui.viewmodel.SettingsViewModel
import com.njagakneai.velapdf.utils.PdfPageBuilder
import com.njagakneai.velapdf.utils.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToImageToPdf: () -> Unit = {},
    onNavigateToMergePdf: () -> Unit = {},
    onNavigateToPdfToImage: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToEditImage: (Uri) -> Unit = {},
    onNavigateToAnalysisResult: () -> Unit = {},
    onNavigateToAskVela: () -> Unit = {},
    onNavigateToArchiveSearch: () -> Unit = {},
    onNavigateToOcrPreview: () -> Unit = {},
    onNavigateToSuccess: (Uri) -> Unit = {},
    onNavigateToPdfViewer: (Uri, Boolean) -> Unit = { _, _ -> },
    analysisViewModel: DocumentAnalysisViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    scanViewModel: DocumentScanViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var showPermissionDialog by remember { mutableStateOf(!PermissionHelper.hasStoragePermission(context)) }
    var showDevelopmentDialog by remember { mutableStateOf(false) }
    val scanPersistenceState by scanViewModel.scanState.collectAsState()
    val isScanRenaming by scanViewModel.isRenaming.collectAsState()
    val scanRenameFeedback by scanViewModel.renameFeedback.collectAsState()
    var showScanRenameDialog by remember { mutableStateOf(false) }
    val analysisTaskState by analysisViewModel.taskState.collectAsState()

    LaunchedEffect(scanRenameFeedback) {
        scanRenameFeedback?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            scanViewModel.consumeRenameFeedback()
        }
    }
    val lastSeenVersionCode by settingsViewModel.lastSeenVersionCode.collectAsState()
    val shouldShowWhatsNew = !showPermissionDialog && settingsViewModel.shouldShowWhatsNew(lastSeenVersionCode)

    LaunchedEffect(analysisTaskState) {
        when (analysisTaskState) {
            is AnalysisTaskState.SuccessSummary -> {
                analysisViewModel.consumeTaskState()
                onNavigateToAnalysisResult()
            }
            is AnalysisTaskState.ReadyForOcrPreview -> {
                analysisViewModel.consumeTaskState()
                onNavigateToOcrPreview()
            }
            else -> Unit
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val storagePermissionsToRequest = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(android.Manifest.permission.READ_MEDIA_IMAGES)
            add(android.Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    val multiplePermissionsState = rememberMultiplePermissionsState(
        permissions = storagePermissionsToRequest
    ) {
        showPermissionDialog = !PermissionHelper.hasStoragePermission(context)
    }

    if (showPermissionDialog) {
        StoragePermissionDialog(
            onConfirm = {
                if (multiplePermissionsState.shouldShowRationale) {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                } else {
                    multiplePermissionsState.launchMultiplePermissionRequest()
                }
            },
            onDismiss = {
                showPermissionDialog = false
            }
        )
    }

    if (showDevelopmentDialog) {
        AlertDialog(
            onDismissRequest = {
                showDevelopmentDialog = false
            },
            title = {
                Text("Informasi Fitur")
            },
            text = {
                Text("Fitur masih dalam pengembangan.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDevelopmentDialog = false
                    }
                ) {
                    Text("Mengerti")
                }
            }
        )
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages?.mapNotNull { it.imageUri }.orEmpty()
            val pdfUri = scanResult?.pdf?.uri
            if (pdfUri != null || pages.isNotEmpty()) {
                scanViewModel.persistScanResult(
                    scannedPdfUri = pdfUri,
                    scannedPageUris = pages,
                    prefix = "Scan"
                )
            }
        }
    }

    val launchDocumentScanner = {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(35)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        val scanner = GmsDocumentScanning.getClient(options)
        val activity = context as? android.app.Activity
        if (activity != null) {
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                }
        }
    }

    when (val currentScanState = scanPersistenceState) {
        is ScanPersistenceState.Saving -> {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = "Menyimpan Hasil Pindai...",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text("Menyalin ${currentScanState.pageCount} halaman ke Documents/VelaPDF dan mencatat Riwayat...")
                    }
                },
                confirmButton = {}
            )
        }

        is ScanPersistenceState.Error -> {
            AlertDialog(
                onDismissRequest = { scanViewModel.consumeScanState() },
                title = {
                    Text(
                        text = "Gagal Menyimpan Pindaian",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = { Text(currentScanState.message) },
                confirmButton = {
                    TextButton(onClick = { scanViewModel.consumeScanState() }) {
                        Text("Tutup")
                    }
                }
            )
        }

        is ScanPersistenceState.Saved -> {
            val bundle = currentScanState.bundle
            AlertDialog(
                onDismissRequest = { scanViewModel.consumeScanState() },
                title = {
                    Text(
                        text = "Hasil Pindai Tersimpan (${bundle.pageCount} Halaman)",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Berkas \"${bundle.fileName}\" sudah tersimpan permanen di ${bundle.relativePath} " +
                                "dan otomatis masuk ke daftar Riwayat.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                scanViewModel.consumeScanState()
                                if (bundle.cachedPageUris.isNotEmpty()) {
                                    analysisViewModel.analyzeImages(
                                        imageUris = bundle.cachedPageUris,
                                        documentTitle = bundle.fileName.removeSuffix(".pdf"),
                                        previewOcrBeforeSummary = false,
                                        sourcePdfUri = bundle.permanentPdfUri
                                    )
                                } else {
                                    analysisViewModel.analyzePdf(
                                        pdfUri = bundle.permanentPdfUri,
                                        fileName = bundle.fileName,
                                        previewOcrBeforeSummary = false
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ringkasan AI (Offline)", maxLines = 1)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    scanViewModel.consumeScanState()
                                    onNavigateToPdfViewer(bundle.permanentPdfUri, false)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Buka PDF", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    scanViewModel.consumeScanState()
                                    onNavigateToPdfViewer(bundle.permanentPdfUri, true)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit PDF", maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scanViewModel.consumeScanState()
                                    if (bundle.cachedPageUris.isNotEmpty()) {
                                        analysisViewModel.analyzeImages(
                                            imageUris = bundle.cachedPageUris,
                                            documentTitle = bundle.fileName.removeSuffix(".pdf"),
                                            previewOcrBeforeSummary = true,
                                            sourcePdfUri = bundle.permanentPdfUri
                                        )
                                    } else {
                                        analysisViewModel.analyzePdf(
                                            pdfUri = bundle.permanentPdfUri,
                                            fileName = bundle.fileName,
                                            previewOcrBeforeSummary = true
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit OCR", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showScanRenameDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ubah Nama", maxLines = 1)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { scanViewModel.consumeScanState() }) {
                        Text("Selesai")
                    }
                }
            )
            if (showScanRenameDialog) {
                RenameFileDialog(
                    currentFileName = bundle.fileName,
                    title = "Ubah Nama Hasil Pindai",
                    isProcessing = isScanRenaming,
                    onDismiss = { showScanRenameDialog = false },
                    onConfirm = { newName ->
                        scanViewModel.renameSavedScan(newName) {
                            showScanRenameDialog = false
                        }
                    }
                )
            }
        }

        ScanPersistenceState.Idle -> Unit
    }

    AnalysisProgressOverlay(
        taskState = analysisTaskState,
        onRetry = { analysisViewModel.retryLastAnalysis() },
        onDismissError = { analysisViewModel.consumeTaskState() }
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "App Logo",
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "VelaPDF",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Beranda") },
                    selected = true,
                    onClick = { scope.launch { drawerState.close() } },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Star, contentDescription = null) },
                    label = { Text("Beri Rating") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        // Placeholder link to play store
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Share, contentDescription = null) },
                    label = { Text("Bagikan Aplikasi") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "VelaPDF: Pindai dan Analisis dokumen dengan AI, konversi gambar ke PDF & gabungkan dokumen dengan aman. Unduh di: https://play.google.com/store/apps/details?id=com.njagakneai.velapdf")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, null)
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
                    label = { Text("Kebijakan Privasi") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/velapdf-kebijakan-privasi/privacy-policy"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text("Tentang Kami") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://yogiario.my.id/pages/index.html"))
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Update, contentDescription = null) },
                    label = { Text("Check for Updates") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.njagakneai.velapdf"))
                        try { context.startActivity(intent) } catch (e: Exception) {}
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                
                Spacer(Modifier.weight(1f))
                val appVersionLabel = remember(context) {
                    runCatching {
                        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                        "VelaPDF v${pkgInfo.versionName ?: "1.0.0"}"
                    }.getOrDefault("VelaPDF")
                }
                Text(
                    text = appVersionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.logo),
                                contentDescription = "App Logo",
                                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "VelaPDF",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { onNavigateToArchiveSearch() }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Cari File & Arsip",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onNavigateToHistory() }) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "History",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(bottomStart = 0.dp, bottomEnd = 0.dp)
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = true,
                        onClick = { },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Beranda"
                            )
                        },
                        label = {
                            Text(
                                text = "Beranda",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onNavigateToArchiveSearch,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Cari File"
                            )
                        },
                        label = {
                            Text(
                                text = "Cari",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = launchDocumentScanner,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = "Scan"
                            )
                        },
                        label = {
                            Text(
                                text = "Scan",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onNavigateToAskVela,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "ASK Vela"
                            )
                        },
                        label = {
                            Text(
                                text = "ASK Vela",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { onNavigateToSettings() },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        },
                        label = {
                            Text(
                                text = "Settings",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                // Hero section
                Text(
                    text = "Pengelolaan dokumen Offline yang mudah bagi semua orang.",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 44.sp,
                        letterSpacing = (-1).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Text(
                    text = "Konversi, kelola, dan atur file Anda menggunakan Smartphone anda yang dirancang untuk kecepatan, kemudahan dan kejelasan.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 32.dp)
                )

                // Primary Card (Image to PDF)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { onNavigateToImageToPdf() }
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "Image to PDF",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Most Popular",
                                    color = MaterialTheme.colorScheme.secondary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Image to PDF",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Konversi file JPEG, PNG, dan HEIC secara massal menjadi PDF berkualitas tinggi dengan perataan dan pemotongan otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Get Started",
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Arrow",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Merge PDF Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { onNavigateToMergePdf() }
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MergeType,
                                    contentDescription = "Merge PDF",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "New",
                                    color = MaterialTheme.colorScheme.tertiary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Merge PDF",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Gabungkan beberapa file PDF dan gambar menjadi satu dokumen. Atur urutan halaman dengan cara seret dan lepas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Get Started",
                                color = MaterialTheme.colorScheme.tertiary,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Arrow",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // PDF to Image Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { onNavigateToPdfToImage() }
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "PDF to Image",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "New",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "PDF to Image",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ekstrak halaman dari dokumen PDF dan simpan sebagai gambar berkualitas tinggi (arsip .zip).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Get Started",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Arrow",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Fitur Utama: Cari File & Arsip Cerdas (Isi Dokumen)
                ComingSoonCard(
                    title = "Cari File & Arsip Cerdas (Isi Dokumen)",
                    description = "Cari berkas berdasarkan isi teks (mis. sertifikat, KTP, SK) di 6 folder arsip Documents/VelaPDF/, lalu buka file langsung secara offline.",
                    icon = Icons.Default.Search,
                    badgeText = "FTS4 LURING",
                    isActiveFeature = true,
                    onClick = onNavigateToArchiveSearch
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Fitur Utama: ASK Vela & Pindai Ringkas Offline
                ComingSoonCard(
                    title = "ASK Vela — Ringkasan Dokumen (AI Luring)",
                    description = "Unggah PDF (pilih semua atau rentang halaman mis. Hal. 23–35) atau gambar buku cetak untuk membuat ringkasan & kesimpulan Bahasa Indonesia secara offline.",
                    icon = Icons.Default.AutoAwesome,
                    badgeText = "SIAP LURING",
                    isActiveFeature = true,
                    onClick = onNavigateToAskVela
                )
                Spacer(modifier = Modifier.height(16.dp))
                ComingSoonCard(
                    title = "Pindai Kamera & Ekstrak Teks (OCR)",
                    description = "Foto langsung halaman buku/surat menggunakan kamera, edit hasil teks OCR jika perlu, lalu ringkas dengan Rule-Based Inference.",
                    icon = Icons.Default.DocumentScanner,
                    badgeText = "ML KIT OFFLINE",
                    isActiveFeature = true,
                    onClick = launchDocumentScanner
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Privacy Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(24.dp)
                ) {
                    Column {
                        // Assuming no image available currently, just text
                        Text(
                            text = "Smart Extraction, 100% Private.",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Seluruh proses OCR dan pengolahan dokumen dilakukan secara lokal di perangkat Anda. Kami tidak pernah mengunggah data akademik atau catatan pribadi Anda ke server kami.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/velapdf-kebijakan-privasi/privacy-policy"))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onSecondary,
                                contentColor = MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Learn Privacy Policy",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (shouldShowWhatsNew) {
        WhatsNewDialog(
            currentVersionCode = settingsViewModel.currentVersionCode,
            showFullHistory = false,
            onDismiss = { settingsViewModel.markWhatsNewSeen() }
        )
    }
}

@Composable
fun ComingSoonCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String = "(Tahap Pengembangan)",
    isActiveFeature: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val badgeBg = if (isActiveFeature) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color(0xFFFFF7ED)
    }
    val badgeFg = if (isActiveFeature) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        Color(0xFFB45309)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(24.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isActiveFeature) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isActiveFeature) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
