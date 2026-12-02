package com.njagakneai.velapdf.domain.archive

/**
 * 6 kategori folder arsip resmi VelaPDF di bawah `Documents/VelaPDF/<folderName>/`.
 */
enum class ArchiveCategory(
    val folderName: String,
    val displayLabel: String
) {
    ADMINISTRASI_SEKOLAH("Administrasi_Sekolah", "Administrasi Sekolah"),
    PERANGKAT_PEMBELAJARAN("Perangkat_Pembelajaran", "Perangkat Pembelajaran"),
    EVALUASI_DAN_ASESMEN("Evaluasi_dan_Asesmen", "Evaluasi & Asesmen"),
    IDENTITAS_DAN_SERTIFIKAT("Identitas_dan_Sertifikat", "Identitas & Sertifikat"),
    LAPORAN_KEGIATAN("Laporan_Kegiatan", "Laporan Kegiatan"),
    LAINNYA("Lainnya", "Lainnya");

    companion object {
        fun fromFolderName(folderName: String?): ArchiveCategory {
            if (folderName.isNullOrBlank()) return LAINNYA
            return entries.firstOrNull {
                it.folderName.equals(folderName.trim(), ignoreCase = true) ||
                    it.displayLabel.equals(folderName.trim(), ignoreCase = true)
            } ?: LAINNYA
        }
    }
}

data class ArchiveResult(
    val category: ArchiveCategory,
    val archivedUri: String?,
    val relativePath: String,
    val archivedFileName: String
)

/**
 * Pemeta deterministik hasil klasifikasi & aturan produksi ke 6 folder arsip VelaPDF.
 * Prioritas disusun eksplisit agar dokumen gabungan (mis. "Laporan Hasil Asesmen")
 * diselesaikan konsisten tanpa bentrokan kategori.
 */
object ArchiveCategoryMapper {

    fun resolveCategory(
        detectedDocumentType: String,
        firedRuleIds: Set<String> = emptySet(),
        textHint: String = ""
    ): ArchiveCategory {
        val typeLower = detectedDocumentType.lowercase()
        val hintLower = textHint.lowercase()

        // 1. Evaluasi & Asesmen (prioritas lebih tinggi dari Laporan Kegiatan untuk "Laporan Hasil Asesmen")
        if ("RULE_17" in firedRuleIds ||
            typeLower.contains("evaluasi") ||
            typeLower.contains("asesmen") ||
            typeLower.contains("rubrik") ||
            typeLower.contains("kisi-kisi") ||
            hintLower.contains("hasil asesmen") ||
            hintLower.contains("kartu hasil studi")
        ) {
            return ArchiveCategory.EVALUASI_DAN_ASESMEN
        }

        // 2. Identitas & Sertifikat
        if ("RULE_18" in firedRuleIds ||
            typeLower.contains("identitas") ||
            typeLower.contains("sertifikat") ||
            typeLower.contains("ijazah")
        ) {
            return ArchiveCategory.IDENTITAS_DAN_SERTIFIKAT
        }

        // 3. Administrasi Sekolah (SK, Edaran, SOP, Peraturan/Tata Tertib, Surat Dinas)
        if (firedRuleIds.any { it in setOf("RULE_01", "RULE_02", "RULE_03", "RULE_04") } ||
            typeLower.contains("surat keputusan") ||
            typeLower.contains("surat edaran") ||
            typeLower.contains("pedoman") ||
            typeLower.contains("sop") ||
            typeLower.contains("peraturan") ||
            typeLower.contains("regulasi") ||
            typeLower.contains("administrasi")
        ) {
            return ArchiveCategory.ADMINISTRASI_SEKOLAH
        }

        // 4. Perangkat Pembelajaran (RPP, Modul Ajar, Buku Ajar/Referensi, Jurnal Ilmiah)
        if (firedRuleIds.any { it in setOf("RULE_19", "RULE_09", "RULE_14") } ||
            typeLower.contains("perangkat pembelajaran") ||
            typeLower.contains("modul ajar") ||
            typeLower.contains("buku ajar") ||
            typeLower.contains("referensi teknis") ||
            typeLower.contains("artikel") ||
            typeLower.contains("jurnal")
        ) {
            return ArchiveCategory.PERANGKAT_PEMBELAJARAN
        }

        // 5. Laporan Kegiatan
        if ("RULE_08" in firedRuleIds ||
            typeLower.contains("laporan")
        ) {
            return ArchiveCategory.LAPORAN_KEGIATAN
        }

        // 6. Fallback aman
        return ArchiveCategory.LAINNYA
    }
}
