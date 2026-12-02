package com.njagakneai.velapdf.data.search

import com.njagakneai.velapdf.data.model.AnalysisHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSearchManagerTest {

    private fun sampleEntity(
        id: Int,
        title: String,
        content: String,
        category: String = "Laporan_Kegiatan",
        documentType: String = "Laporan Resmi / Pertanggungjawaban",
        topKeywords: String = "laporan, kelas, semester"
    ) = AnalysisHistoryEntity(
        id = id,
        documentTitle = title,
        documentType = documentType,
        dominantTopic = "Evaluasi Semester",
        summaryText = "1. Ringkasan singkat.",
        conclusionText = "Kesimpulan umum.",
        pageRangeLabel = "Hal. 1",
        factsCount = 3,
        sourceUri = "content://media/external/file/10",
        timestamp = 1_700_000_000_000L,
        cleanedContentText = content,
        topKeywords = topKeywords,
        archiveCategory = category,
        archivedUri = "content://media/external/file/10"
    )

    @Test
    fun `buildFtsQuery sanitizes symbols and appends prefix wildcard`() {
        assertEquals("laporan* kelas*", ContentSearchManager.buildFtsQuery("  laporan, kelas! "))
        assertEquals("", ContentSearchManager.buildFtsQuery("   !!!   "))
    }

    @Test
    fun `finds document with random scan filename using content text`() {
        val docs = listOf(
            sampleEntity(1, "Scan_20261118_001.pdf", "Laporan kelas VII-A semester ganjil menunjukkan peningkatan."),
            sampleEntity(
                id = 2,
                title = "Scan_20261118_002.pdf",
                content = "Surat undangan rapat orang tua siswa.",
                category = "Administrasi_Sekolah",
                documentType = "Surat Edaran (SE)",
                topKeywords = "surat, undangan, rapat"
            )
        )

        val hits = ContentSearchManager.filterFallback(docs, "Laporan kelas")
        assertEquals(1, hits.size)
        assertEquals(1, hits.first().id)

        val (snippet, reason) = ContentSearchManager.extractMatchSnippet(hits.first(), "Laporan kelas")
        assertEquals("Cocok pada isi dokumen", reason)
        assertTrue(snippet.contains("Laporan kelas"))
    }
}
