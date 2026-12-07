package com.njagakneai.velapdf.data.repository

import com.njagakneai.velapdf.utils.FileUriHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannedDocumentPersistenceTest {

    @Test
    fun `sanitizeFileName strips unsafe characters and enforces pdf extension`() {
        val cleaned = FileUriHelper.sanitizeFileName(
            rawName = "Scan Dokumen: KTP/Sertifikat*2026?.pdf",
            defaultPrefix = "Scan",
            requiredExtension = "pdf"
        )
        assertEquals("Scan_Dokumen_KTP_Sertifikat_2026.pdf", cleaned)
    }

    @Test
    fun `sanitizeFileName falls back to prefix when blank and avoids double extension`() {
        val fallback = FileUriHelper.sanitizeFileName(
            rawName = "   ///   ",
            defaultPrefix = "Scan",
            requiredExtension = ".PDF"
        )
        assertTrue(fallback.startsWith("Scan_"))
        assertTrue(fallback.endsWith(".pdf"))
        assertTrue(!fallback.endsWith(".pdf.pdf"))
    }

    @Test
    fun `formatScanTimestamp produces compact numeric pattern`() {
        val formatted = ScannedDocumentRepository.formatScanTimestamp(1_765_070_000_000L)
        assertTrue(formatted.matches(Regex("\\d{8}_\\d{6}")))
    }
}
