package com.njagakneai.velapdf.ui.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.database.HistoryDao
import com.njagakneai.velapdf.data.model.EditOutputFormat
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.utils.BitmapProcessor
import com.njagakneai.velapdf.utils.FileUriHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

sealed class EditSaveState {
    object Idle : EditSaveState()
    object Saving : EditSaveState()
    data class Success(val uri: Uri, val path: String) : EditSaveState()
    data class Error(val message: String) : EditSaveState()
}

@HiltViewModel
class EditImageViewModel @Inject constructor(
    private val historyDao: HistoryDao
) : ViewModel() {

    private val _originalUri = MutableStateFlow<Uri?>(null)
    val originalUri: StateFlow<Uri?> = _originalUri.asStateFlow()

    private val _currentUri = MutableStateFlow<Uri?>(null)
    val currentUri: StateFlow<Uri?> = _currentUri.asStateFlow()

    private val _selectedFormat = MutableStateFlow(EditOutputFormat.JPG)
    val selectedFormat: StateFlow<EditOutputFormat> = _selectedFormat.asStateFlow()

    private val _saveState = MutableStateFlow<EditSaveState>(EditSaveState.Idle)
    val saveState: StateFlow<EditSaveState> = _saveState.asStateFlow()

    private val _isProcessingEdit = MutableStateFlow(false)
    val isProcessingEdit: StateFlow<Boolean> = _isProcessingEdit.asStateFlow()

    fun initialize(uri: Uri) {
        if (_originalUri.value == null) {
            _originalUri.value = uri
            _currentUri.value = uri
        }
    }

    fun updateImage(newUri: Uri) {
        _currentUri.value = newUri
    }

    fun updateImageFromScanner(context: Context, tempScannerUri: Uri) {
        viewModelScope.launch {
            val safeCached = withContext(Dispatchers.IO) {
                FileUriHelper.copyUriToCacheProviderUri(context, tempScannerUri, prefix = "edit_scan")
            }
            _currentUri.value = safeCached ?: tempScannerUri
        }
    }

    fun applyCropAndRotate(
        context: Context,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        rotationDegrees: Int,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val target = _currentUri.value ?: return
        if (_isProcessingEdit.value) return
        viewModelScope.launch {
            _isProcessingEdit.value = true
            try {
                val updated = BitmapProcessor.cropAndRotateBitmap(
                    context = context,
                    uri = target,
                    leftFrac = leftFrac,
                    topFrac = topFrac,
                    rightFrac = rightFrac,
                    bottomFrac = bottomFrac,
                    rotationDegrees = rotationDegrees
                )
                if (updated != null) {
                    _currentUri.value = updated
                    onComplete(true)
                } else {
                    onComplete(false)
                }
            } finally {
                _isProcessingEdit.value = false
            }
        }
    }

    fun resetToOriginal() {
        _originalUri.value?.let { _currentUri.value = it }
    }

    fun setFormat(format: EditOutputFormat) {
        _selectedFormat.value = format
    }

    fun saveImage(context: Context, fileName: String, saveAsUri: Uri?) {
        val uriToSave = _currentUri.value ?: return
        _saveState.value = EditSaveState.Saving

        viewModelScope.launch {
            try {
                val format = _selectedFormat.value
                val bitmap = withContext(Dispatchers.IO) {
                    FileUriHelper.openInputStreamSafe(context, uriToSave)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }

                if (bitmap == null) {
                    _saveState.value = EditSaveState.Error("Gagal membaca gambar")
                    return@launch
                }

                var finalUri: Uri? = null
                val fileExtension = if (format == EditOutputFormat.PDF) "pdf" else format.extension

                if (saveAsUri != null) {
                    // Save to user chosen location
                    val tempUri = if (format == EditOutputFormat.PDF) {
                        BitmapProcessor.saveBitmapAsPdf(context, bitmap, "${fileName}_temp")
                    } else {
                        BitmapProcessor.saveBitmapAs(context, bitmap, format, "${fileName}_temp")
                    }

                    if (tempUri != null) {
                        context.contentResolver.openOutputStream(saveAsUri)?.use { outStream ->
                            context.contentResolver.openInputStream(tempUri)?.use { inStream ->
                                inStream.copyTo(outStream)
                            }
                        }
                        // Delete temp
                        val tempFile = File(tempUri.path ?: "")
                        if (tempFile.exists()) tempFile.delete()
                    }
                    finalUri = saveAsUri
                    bitmap.recycle()
                } else {
                    val tempUri = if (format == EditOutputFormat.PDF) {
                        BitmapProcessor.saveBitmapAsPdf(context, bitmap, fileName)
                    } else {
                        BitmapProcessor.saveBitmapAs(context, bitmap, format, fileName)
                    }
                    bitmap.recycle()

                    val tempFile = tempUri?.path?.let { File(it) }
                    val mimeType = when (format) {
                        EditOutputFormat.PDF -> "application/pdf"
                        EditOutputFormat.PNG -> "image/png"
                        EditOutputFormat.WEBP -> "image/webp"
                        EditOutputFormat.JPG -> "image/jpeg"
                    }
                    val persisted = if (tempFile != null && tempFile.exists()) {
                        FileUriHelper.persistTempFileToScopedStorage(
                            context = context,
                            tempFile = tempFile,
                            desiredFileName = "$fileName.$fileExtension",
                            mimeType = mimeType
                        )
                    } else null

                    if (tempFile != null && tempFile.exists()) {
                        tempFile.delete()
                    }

                    if (persisted != null) {
                        finalUri = persisted.uri
                        historyDao.insertHistory(
                            HistoryEntity(
                                fileName = persisted.fileName,
                                filePath = persisted.uri.toString(),
                                fileSize = persisted.fileSize,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }

                val resolvedFinalUri = finalUri
                if (resolvedFinalUri != null) {
                    _saveState.value = EditSaveState.Success(resolvedFinalUri, "$fileName.$fileExtension")
                } else {
                    _saveState.value = EditSaveState.Error("Gagal menyimpan file")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _saveState.value = EditSaveState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetState() {
        _saveState.value = EditSaveState.Idle
    }
}
