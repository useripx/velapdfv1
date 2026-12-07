package com.njagakneai.velapdf.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileRenameAndCropTest {

    @Test
    fun `validateAndNormalizeRename rejects blank or symbol-only names`() {
        assertTrue(FileUriHelper.validateAndNormalizeRename("   ", "Scan_01.pdf").isFailure)
        assertTrue(FileUriHelper.validateAndNormalizeRename("///***???", "Scan_01.pdf").isFailure)
    }

    @Test
    fun `validateAndNormalizeRename preserves pdf extension and prevents duplicate extension`() {
        val renamed1 = FileUriHelper.validateAndNormalizeRename("Laporan Kelas 7A", "Scan_01.pdf").getOrThrow()
        assertEquals("Laporan_Kelas_7A.pdf", renamed1)

        val renamed2 = FileUriHelper.validateAndNormalizeRename("Sertifikat/Guru.PDF", "Scan_01.pdf").getOrThrow()
        assertEquals("Sertifikat_Guru.pdf", renamed2)
    }

    @Test
    fun `computeSafeCropRect clamps fractions into valid non-zero bitmap bounds`() {
        val rect = BitmapProcessor.computeSafeCropRect(
            width = 1000,
            height = 2000,
            leftFrac = 0.1f,
            topFrac = 0.2f,
            rightFrac = 0.9f,
            bottomFrac = 0.8f
        )
        assertEquals(100, rect[0])
        assertEquals(400, rect[1])
        assertEquals(800, rect[2])
        assertEquals(1200, rect[3])

        val clamped = BitmapProcessor.computeSafeCropRect(
            width = 100,
            height = 100,
            leftFrac = -0.5f,
            topFrac = 0.98f,
            rightFrac = 1.5f,
            bottomFrac = 1.2f
        )
        assertTrue(clamped[0] >= 0 && clamped[1] >= 0)
        assertTrue(clamped[2] >= 1 && clamped[3] >= 1)
        assertTrue(clamped[0] + clamped[2] <= 100)
        assertTrue(clamped[1] + clamped[3] <= 100)
    }
}
