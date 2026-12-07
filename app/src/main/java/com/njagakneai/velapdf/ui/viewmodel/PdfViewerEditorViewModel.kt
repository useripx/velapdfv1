package com.njagakneai.velapdf.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.database.HistoryDao
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.utils.FileUriHelper
import com.njagakneai.velapdf.utils.PdfPageBuilder
import com.njagakneai.velapdf.utils.PdfPageBuilder.EditablePdfPage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * ViewModel untuk PDF Viewer & Editor bawaan VelaPDF (100% luring, ala CamScanner).
 */
@HiltViewModel
class PdfViewerEditorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyDao: HistoryDao
) : ViewModel() {

    private val idGenerator = AtomicLong(1L)

    private val _pages = MutableStateFlow<List<EditablePdfPage>>(emptyList())
    val pages: StateFlow<List<EditablePdfPage>> = _pages.asStateFlow()

    private val _documentName = MutableStateFlow("Dokumen_PDF")
    val documentName: StateFlow<String> = _documentName.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var loadedUriString: String = ""

    fun loadPdf(uriString: String) {
        if (uriString.isBlank()) {
            _isLoading.value = false
            _errorMessage.value = "URI berkas PDF tidak valid."
            return
        }
        if (loadedUriString == uriString && _pages.value.isNotEmpty()) return
        loadedUriString = uriString

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val uri = Uri.parse(uriString)
                val name = withContext(Dispatchers.IO) {
                    FileUriHelper.getFileName(context, uri)
                        .ifBlank { "Dokumen_PDF.pdf" }
                        .removeSuffix(".pdf")
                }
                _documentName.value = name

                val bitmaps = withContext(Dispatchers.IO) {
                    PdfPageBuilder.renderPdfPages(context, uri)
                }
                if (bitmaps.isEmpty()) {
                    _errorMessage.value = "Tidak dapat membaca halaman dari berkas PDF ini."
                } else {
                    _pages.value = bitmaps.map { bmp ->
                        EditablePdfPage(id = idGenerator.getAndIncrement(), bitmap = bmp)
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Gagal memuat berkas PDF."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun rotatePage(pageId: Long) {
        _pages.value = _pages.value.map { page ->
            if (page.id == pageId) {
                page.copy(rotationDegrees = (page.rotationDegrees + 90) % 360)
            } else {
                page
            }
        }
    }

    fun movePageUp(index: Int) {
        val current = _pages.value.toMutableList()
        if (index <= 0 || index >= current.size) return
        val item = current.removeAt(index)
        current.add(index - 1, item)
        _pages.value = current
    }

    fun movePageDown(index: Int) {
        val current = _pages.value.toMutableList()
        if (index < 0 || index >= current.size - 1) return
        val item = current.removeAt(index)
        current.add(index + 1, item)
        _pages.value = current
    }

    fun deletePage(pageId: Long) {
        if (_pages.value.size <= 1) return
        _pages.value = _pages.value.filterNot { it.id == pageId }
    }

    fun preparePageForImageEdit(pageId: Long, onReady: (Uri) -> Unit) {
        val index = _pages.value.indexOfFirst { it.id == pageId }
        if (index < 0) return
        val page = _pages.value[index]
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                PdfPageBuilder.saveBitmapToTempPngUri(context, page.bitmap, index + 1)
            }
            if (uri != null) {
                onReady(uri)
            } else {
                _errorMessage.value = "Gagal menyiapkan halaman untuk diedit."
            }
        }
    }

    fun replaceEditedPage(pageId: Long, newImageUri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                PdfPageBuilder.decodeScaledBitmap(context, newImageUri)
            } ?: return@launch
            _pages.value = _pages.value.map { page ->
                if (page.id == pageId) {
                    page.copy(bitmap = bmp, rotationDegrees = 0)
                } else {
                    page
                }
            }
        }
    }

    fun appendImages(imageUris: List<Uri>) {
        if (imageUris.isEmpty()) return
        viewModelScope.launch {
            val newPages = withContext(Dispatchers.IO) {
                imageUris.mapNotNull { uri ->
                    PdfPageBuilder.decodeScaledBitmap(context, uri)?.let { bmp ->
                        EditablePdfPage(id = idGenerator.getAndIncrement(), bitmap = bmp)
                    }
                }
            }
            if (newPages.isNotEmpty()) {
                _pages.value = _pages.value + newPages
            }
        }
    }

    fun saveEditedPdf(onSaved: (Uri) -> Unit) {
        val currentPages = _pages.value
        if (currentPages.isEmpty() || _isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val savedDoc = withContext(Dispatchers.IO) {
                    val persisted = PdfPageBuilder.saveEditedPagesToDocument(
                        context = context,
                        pages = currentPages.map { it.bitmap to it.rotationDegrees },
                        fileNamePrefix = "${_documentName.value}_Edited"
                    )
                    if (persisted != null) {
                        historyDao.insertHistory(
                            HistoryEntity(
                                fileName = persisted.fileName,
                                filePath = persisted.uri.toString(),
                                fileSize = persisted.fileSize,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                    persisted
                }
                if (savedDoc != null) {
                    onSaved(savedDoc.uri)
                } else {
                    _errorMessage.value = "Gagal menyimpan berkas PDF hasil edit."
                }
            } finally {
                _isSaving.value = false
            }
        }
    }
}
