package com.njagakneai.velapdf.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.database.HistoryDao
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.data.model.SelectedImage
import com.njagakneai.velapdf.data.preferences.PreferencesManager
import com.njagakneai.velapdf.data.repository.PdfGenerationState
import com.njagakneai.velapdf.utils.FileUriHelper
import com.njagakneai.velapdf.utils.PdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ImageToPdfViewModel @Inject constructor(
    private val historyDao: HistoryDao,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _conversionState = MutableStateFlow<PdfGenerationState>(PdfGenerationState.Idle)
    val conversionState: StateFlow<PdfGenerationState> = _conversionState.asStateFlow()

    fun generatePdf(
        context: Context,
        images: List<SelectedImage>,
        outputFileName: String,
        saveAsUri: Uri?,
        compressionLevel: com.njagakneai.velapdf.data.model.CompressionLevel
    ) {
        _conversionState.value = PdfGenerationState.Loading(0)
        
        viewModelScope.launch {
            try {
                // Determine output destination
                val tempFile = File(context.cacheDir, "${outputFileName}_temp.pdf")
                
                PdfGenerator.generatePdfFromImages(
                    context = context,
                    images = images,
                    outputFile = tempFile,
                    compressionLevel = compressionLevel,
                    onProgress = { progress ->
                        _conversionState.value = PdfGenerationState.Loading(progress)
                    }
                )

                val finalUri: Uri
                val finalFileName: String
                val fileSize: Long = withContext(Dispatchers.IO) { tempFile.length() }
                if (saveAsUri != null) {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(saveAsUri)?.use { outStream ->
                            tempFile.inputStream().use { inStream ->
                                inStream.copyTo(outStream)
                            }
                        }
                    }
                    finalUri = saveAsUri
                    finalFileName = "$outputFileName.pdf"
                } else {
                    val persisted = withContext(Dispatchers.IO) {
                        FileUriHelper.persistTempFileToScopedStorage(
                            context = context,
                            tempFile = tempFile,
                            desiredFileName = "$outputFileName.pdf",
                            mimeType = "application/pdf"
                        )
                    } ?: throw IllegalStateException("Gagal menyimpan PDF ke Documents/VelaPDF.")
                    finalUri = persisted.uri
                    finalFileName = persisted.fileName
                }
                
                // Cleanup temp
                withContext(Dispatchers.IO) {
                    if (tempFile.exists()) tempFile.delete()
                    historyDao.insertHistory(
                        HistoryEntity(
                            fileName = finalFileName,
                            filePath = finalUri.toString(),
                            fileSize = fileSize,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }

                _conversionState.value = PdfGenerationState.Success(finalUri)
            } catch (e: Exception) {
                e.printStackTrace()
                _conversionState.value = PdfGenerationState.Error(e)
            }
        }
    }
    
    fun resetState() {
        _conversionState.value = PdfGenerationState.Idle
    }
}
