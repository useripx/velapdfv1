package com.njagakneai.velapdf.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.database.HistoryDao
import com.njagakneai.velapdf.data.model.HistoryEntity
import com.njagakneai.velapdf.data.repository.ScannedDocumentRepository
import com.njagakneai.velapdf.utils.FileUriHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyDao: HistoryDao,
    private val scannedDocumentRepository: ScannedDocumentRepository
) : ViewModel() {

    val historyList: StateFlow<List<HistoryEntity>> = historyDao.getAllHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _brokenHistoryItem = MutableStateFlow<HistoryEntity?>(null)
    val brokenHistoryItem: StateFlow<HistoryEntity?> = _brokenHistoryItem.asStateFlow()

    private val _isRenaming = MutableStateFlow(false)
    val isRenaming: StateFlow<Boolean> = _isRenaming.asStateFlow()

    private val _renameMessage = MutableStateFlow<String?>(null)
    val renameMessage: StateFlow<String?> = _renameMessage.asStateFlow()

    fun renameHistoryItem(
        item: HistoryEntity,
        newRawName: String,
        onRenamed: () -> Unit = {}
    ) {
        if (_isRenaming.value) return
        viewModelScope.launch {
            _isRenaming.value = true
            try {
                scannedDocumentRepository.renameHistoryDocument(
                    historyId = item.id,
                    currentUriString = item.filePath,
                    currentFileName = item.fileName,
                    newRawName = newRawName
                ).onSuccess { renamed ->
                    _renameMessage.value = "Nama file diubah menjadi ${renamed.fileName}"
                    onRenamed()
                }.onFailure { err ->
                    _renameMessage.value = err.message ?: "Gagal mengubah nama berkas."
                }
            } finally {
                _isRenaming.value = false
            }
        }
    }

    fun consumeRenameMessage() {
        _renameMessage.value = null
    }

    fun checkAndOpenHistoryItem(
        item: HistoryEntity,
        onAccessible: (Uri) -> Unit
    ) {
        viewModelScope.launch {
            val parsed = runCatching { Uri.parse(item.filePath) }.getOrNull()
            val readable = if (parsed != null) {
                withContext(Dispatchers.IO) {
                    FileUriHelper.isUriReadable(context, parsed)
                }
            } else {
                false
            }
            if (readable && parsed != null) {
                val safeUri = withContext(Dispatchers.IO) {
                    FileUriHelper.getSafeUri(context, parsed)
                }
                onAccessible(safeUri)
            } else {
                _brokenHistoryItem.value = item
            }
        }
    }

    fun dismissBrokenAlert() {
        _brokenHistoryItem.value = null
    }

    fun deleteHistoryItem(id: Int) {
        _brokenHistoryItem.value = null
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.deleteHistoryById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.deleteAllHistory()
        }
    }
}
