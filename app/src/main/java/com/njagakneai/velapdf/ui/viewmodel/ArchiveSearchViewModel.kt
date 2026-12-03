package com.njagakneai.velapdf.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.njagakneai.velapdf.data.model.AnalysisHistoryEntity
import com.njagakneai.velapdf.data.repository.DocumentAnalysisRepository
import com.njagakneai.velapdf.data.search.ContentSearchMatch
import com.njagakneai.velapdf.domain.archive.ArchiveCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel khusus layar Pencarian File & Arsip Berbasis Isi (ArchiveSearchScreen).
 * Mengelola kueri pencarian FTS4, filter 6 folder arsip, dan validasi Broken URI.
 */
@HiltViewModel
class ArchiveSearchViewModel @Inject constructor(
    private val repository: DocumentAnalysisRepository
) : ViewModel() {

    val allArchivedItems: StateFlow<List<AnalysisHistoryEntity>> =
        repository.analysisHistory
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ArchiveCategory?>(null)
    val selectedCategory: StateFlow<ArchiveCategory?> = _selectedCategory.asStateFlow()

    val categoryCounts: StateFlow<Map<ArchiveCategory, Int>> =
        allArchivedItems
            .map { items ->
                ArchiveCategory.entries.associateWith { category ->
                    items.count { ArchiveCategory.fromFolderName(it.archiveCategory) == category }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyMap()
            )

    val searchMatches: StateFlow<List<ContentSearchMatch>> =
        combine(allArchivedItems, _searchQuery, _selectedCategory) { items, query, category ->
            repository.searchHistoryByContent(query, items, category)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _brokenUriAlertItem = MutableStateFlow<AnalysisHistoryEntity?>(null)
    val brokenUriAlertItem: StateFlow<AnalysisHistoryEntity?> = _brokenUriAlertItem.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ArchiveCategory?) {
        _selectedCategory.value = category
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
    }

    fun checkAndOpenFile(
        entity: AnalysisHistoryEntity,
        onAccessible: (Uri) -> Unit
    ) {
        val targetUriStr = entity.archivedUri.ifBlank { entity.sourceUri }
        viewModelScope.launch {
            val isOk = repository.isArchivedFileAccessible(targetUriStr)
            if (isOk) {
                onAccessible(Uri.parse(targetUriStr))
            } else {
                _brokenUriAlertItem.value = entity
            }
        }
    }

    fun openSummary(historyId: Int, onLoaded: () -> Unit) {
        viewModelScope.launch {
            repository.loadSavedSummary(historyId).onSuccess {
                onLoaded()
            }
        }
    }

    fun dismissBrokenUriAlert() {
        _brokenUriAlertItem.value = null
    }

    fun removeBrokenEntry(historyId: Int) {
        _brokenUriAlertItem.value = null
        viewModelScope.launch {
            repository.deleteSavedAnalysis(historyId)
        }
    }
}
