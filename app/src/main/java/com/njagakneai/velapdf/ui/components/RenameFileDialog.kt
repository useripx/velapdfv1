package com.njagakneai.velapdf.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.njagakneai.velapdf.utils.FileUriHelper

/**
 * Dialog reusable Material 3 untuk mengubah nama berkas dengan validasi real-time
 * (menolak nama kosong/karakter tidak valid dan menjaga ekstensi asli secara otomatis).
 */
@Composable
fun RenameFileDialog(
    currentFileName: String,
    title: String = "Ubah Nama File",
    isProcessing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialStem = remember(currentFileName) {
        currentFileName.substringBeforeLast('.', currentFileName)
    }
    var inputText by remember(currentFileName) { mutableStateOf(initialStem) }

    val validationResult = remember(inputText, currentFileName) {
        FileUriHelper.validateAndNormalizeRename(inputText, currentFileName)
    }
    val previewName = validationResult.getOrNull()
    val errorText = validationResult.exceptionOrNull()?.message

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Nama File Baru") },
                    singleLine = true,
                    isError = errorText != null,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (previewName != null) {
                    Text(
                        text = "Hasil: $previewName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(inputText) },
                enabled = !isProcessing && validationResult.isSuccess
            ) {
                Text(if (isProcessing) "Menyimpan..." else "Simpan Nama")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isProcessing
            ) {
                Text("Batal")
            }
        }
    )
}
