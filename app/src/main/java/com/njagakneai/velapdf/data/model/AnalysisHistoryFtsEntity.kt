package com.njagakneai.velapdf.data.model

import androidx.room.Entity
import androidx.room.Fts4

/**
 * Tabel virtual Room FTS4 untuk pencarian cepat berbasis isi teks hasil ekstraksi OCR/iText7,
 * kata kunci utama, judul dokumen, dan kategori folder arsip.
 */
@Fts4(contentEntity = AnalysisHistoryEntity::class)
@Entity(tableName = "analysis_history_fts")
data class AnalysisHistoryFtsEntity(
    val documentTitle: String,
    val documentType: String,
    val dominantTopic: String,
    val summaryText: String,
    val conclusionText: String,
    val cleanedContentText: String,
    val topKeywords: String,
    val archiveCategory: String
)
