package com.njagakneai.velapdf.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.ui.components.RenameFileDialog
import com.njagakneai.velapdf.ui.components.VelaBackButton
import com.njagakneai.velapdf.ui.viewmodel.HistoryViewModel
import com.njagakneai.velapdf.utils.FileShareHelper
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onOpenPdfViewer: ((uriString: String, editMode: Boolean) -> Unit)? = null,
    onSendToMergePdf: ((Uri) -> Unit)? = null,
    onSendToPdfToImage: ((Uri) -> Unit)? = null,
    onSendToAskVela: ((Uri) -> Unit)? = null
) {
    val context = LocalContext.current
    val historyList by viewModel.historyList.collectAsState()
    val brokenItem by viewModel.brokenHistoryItem.collectAsState()
    val isRenaming by viewModel.isRenaming.collectAsState()
    val renameMessage by viewModel.renameMessage.collectAsState()
    var itemToRename by remember { mutableStateOf<HistoryEntity?>(null) }

    LaunchedEffect(renameMessage) {
        renameMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeRenameMessage()
        }
    }

    val openNonPdfFallback: (Uri, String) -> Unit = { safeUri, fileName ->
        val mimeType = when {
            fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            fileName.endsWith(".zip", ignoreCase = true) -> "application/zip"
            fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            fileName.endsWith(".png", ignoreCase = true) -> "image/png"
            fileName.endsWith(".webp", ignoreCase = true) -> "image/webp"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(safeUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Tidak ada aplikasi untuk membuka berkas ini.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membuka berkas.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Riwayat Dokumen & Pindai", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tersimpan di Documents/VelaPDF/",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    VelaBackButton(
                        onClick = onBackClick,
                        contentDescription = "Kembali ke Beranda"
                    )
                }
            )
        }
    ) { paddingValues ->
        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Belum ada riwayat pindai atau konversi.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Setiap dokumen hasil Scan, Image to PDF, Edit PDF, maupun Merge PDF akan otomatis muncul di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(onClick = onBackClick) {
                        Text("Kembali ke Beranda")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = historyList,
                    key = { it.id }
                ) { item ->
                    val isPdf = item.fileName.endsWith(".pdf", ignoreCase = true)
                    HistoryItemCard(
                        item = item,
                        isPdf = isPdf,
                        onOpenPrimary = {
                            viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                if (isPdf && onOpenPdfViewer != null) {
                                    onOpenPdfViewer(safeUri.toString(), false)
                                } else {
                                    openNonPdfFallback(safeUri, item.fileName)
                                }
                            }
                        },
                        onEditPdf = if (isPdf && onOpenPdfViewer != null) {
                            {
                                viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                    onOpenPdfViewer(safeUri.toString(), true)
                                }
                            }
                        } else null,
                        onMergePdf = if (isPdf && onSendToMergePdf != null) {
                            {
                                viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                    onSendToMergePdf(safeUri)
                                }
                            }
                        } else null,
                        onPdfToImage = if (isPdf && onSendToPdfToImage != null) {
                            {
                                viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                    onSendToPdfToImage(safeUri)
                                }
                            }
                        } else null,
                        onAskVela = if (isPdf && onSendToAskVela != null) {
                            {
                                viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                    onSendToAskVela(safeUri)
                                }
                            }
                        } else null,
                        onShare = {
                            viewModel.checkAndOpenHistoryItem(item) { safeUri ->
                                FileShareHelper.shareFile(context, safeUri)
                            }
                        },
                        onRename = { itemToRename = item },
                        onDelete = { viewModel.deleteHistoryItem(item.id) }
                    )
                }
            }
        }
    }

    brokenItem?.let { missing ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissBrokenAlert() },
            title = {
                Text(
                    text = "Berkas Fisik Tidak Ditemukan",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Berkas \"${missing.fileName}\" sudah tidak tersedia di penyimpanan perangkat " +
                        "(kemungkinan dipindahkan atau dihapus lewat File Manager). " +
                        "Hapus entri ini dari daftar Riwayat?"
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteHistoryItem(missing.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Bersihkan Riwayat")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissBrokenAlert() }) {
                    Text("Tutup")
                }
            }
        )
    }

    itemToRename?.let { target ->
        RenameFileDialog(
            currentFileName = target.fileName,
            title = "Ubah Nama File",
            isProcessing = isRenaming,
            onDismiss = { itemToRename = null },
            onConfirm = { newName ->
                viewModel.renameHistoryItem(target, newName) {
                    itemToRename = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryItemCard(
    item: HistoryEntity,
    isPdf: Boolean,
    onOpenPrimary: () -> Unit,
    onEditPdf: (() -> Unit)? = null,
    onMergePdf: (() -> Unit)? = null,
    onPdfToImage: (() -> Unit)? = null,
    onAskVela: (() -> Unit)? = null,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val dateString = SimpleDateFormat("dd MMM yyyy, HH:mm", currentLocale).format(Date(item.timestamp))
    val sizeKb = (item.fileSize / 1024L).coerceAtLeast(1L)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPrimary),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$dateString • $sizeKb KB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenPrimary,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isPdf) "Buka PDF" else "Buka Berkas",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onEditPdf != null) {
                    OutlinedButton(
                        onClick = onEditPdf,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AssistChip(
                    onClick = onRename,
                    label = { Text("Ubah Nama", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DriveFileRenameOutline,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = onShare,
                    label = { Text("Bagikan", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
                if (isPdf && onAskVela != null) {
                    AssistChip(
                        onClick = onAskVela,
                        label = { Text("ASK Vela", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }
                if (isPdf && onMergePdf != null) {
                    AssistChip(
                        onClick = onMergePdf,
                        label = { Text("Merge PDF", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MergeType,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }
                if (isPdf && onPdfToImage != null) {
                    AssistChip(
                        onClick = onPdfToImage,
                        label = { Text("PDF to Image", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }
                AssistChip(
                    onClick = onDelete,
                    label = { Text("Hapus", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }
        }
    }
}
