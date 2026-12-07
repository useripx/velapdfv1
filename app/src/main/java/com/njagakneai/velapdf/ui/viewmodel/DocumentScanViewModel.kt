package com.njagakneai.velapdf.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.repository.PersistedScanBundle
import com.njagakneai.velapdf.data.repository.ScannedDocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ScanPersistenceState {
    data object Idle : ScanPersistenceState
    data class Saving(val pageCount: Int) : ScanPersistenceState
    data class Saved(val bundle: PersistedScanBundle) : ScanPersistenceState
    data class Error(val message: String) : ScanPersistenceState
}

/**
 * ViewModel yang menjembatani hasil kembalian ML Kit Document Scanner ke ScannedDocumentRepository
 * sehingga UI tidak pernah memegang URI sementara dan hanya bereaksi setelah file permanen + Room siap.
 */
@HiltViewModel
class DocumentScanViewModel @Inject constructor(
    private val scannedDocumentRepository: ScannedDocumentRepository
) : ViewModel() {

    private val _scanState = MutableStateFlow<ScanPersistenceState>(ScanPersistenceState.Idle)
    val scanState: StateFlow<ScanPersistenceState> = _scanState.asStateFlow()

    fun persistScanResult(
        scannedPdfUri: Uri?,
        scannedPageUris: List<Uri>,
        prefix: String = "Scan"
    ) {
        if (scannedPdfUri == null && scannedPageUris.isEmpty()) return
        val estimatedPages = scannedPageUris.size.coerceAtLeast(1)
        _scanState.value = ScanPersistenceState.Saving(pageCount = estimatedPages)

        viewModelScope.launch {
            scannedDocumentRepository.persistMlKitScanResult(
                scannedPdfUri = scannedPdfUri,
                scannedPageUris = scannedPageUris,
                prefix = prefix
            ).onSuccess { bundle ->
                _scanState.value = ScanPersistenceState.Saved(bundle)
            }.onFailure { err ->
                _scanState.value = ScanPersistenceState.Error(
                    err.message ?: "Gagal menyimpan hasil pindai secara permanen."
                )
            }
        }
    }

    fun consumeScanState() {
        _scanState.value = ScanPersistenceState.Idle
    }
}
